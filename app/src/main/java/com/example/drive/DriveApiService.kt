package com.example.drive

import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.net.URLEncoder
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okio.BufferedSink

@Serializable
data class DriveFileItem(
  val id: String,
  val name: String,
  val size: String? = null,
  val modifiedTime: String? = null,
  val webViewLink: String? = null,
  val appProperties: Map<String, String>? = null,
)

@Serializable
private data class DriveFileListResponse(
  val files: List<DriveFileItem> = emptyList(),
)

@Serializable
private data class DriveMetadataBody(
  val name: String,
  val mimeType: String? = null,
  val parents: List<String>? = null,
  val appProperties: Map<String, String>? = null,
)

@Serializable
private data class DrivePermissionBody(
  val role: String = "reader",
  val type: String,
  val emailAddress: String? = null,
)

@Singleton
class DriveApiService @Inject constructor(private val okHttpClient: OkHttpClient) {

  private val json = Json {
    ignoreUnknownKeys = true
    encodeDefaults = false
  }

  companion object {
    private const val APP_FOLDER_NAME = "Álbum Libro Backups"
    private const val MIME_FOLDER = "application/vnd.google-apps.folder"
    private const val MIME_ALBUM_PACKAGE = "application/vnd.albumlibro"
  }

  suspend fun findOrCreateAppFolder(accessToken: String): String =
    withContext(Dispatchers.IO) {
      val q = URLEncoder.encode(
        "name = '$APP_FOLDER_NAME' and mimeType = '$MIME_FOLDER' and trashed = false",
        "UTF-8",
      )
      val listReq =
        Request.Builder()
          .url("https://www.googleapis.com/drive/v3/files?q=$q&fields=files(id,name)&spaces=drive")
          .addHeader("Authorization", "Bearer $accessToken")
          .get()
          .build()

      okHttpClient.newCall(listReq).execute().use { resp ->
        val bodyStr = resp.body?.string().orEmpty()
        if (!resp.isSuccessful) {
          throw IOException("Error al consultar carpeta de Drive (${resp.code}): $bodyStr")
        }
        val list = json.decodeFromString<DriveFileListResponse>(bodyStr)
        val existing = list.files.firstOrNull()
        if (existing != null) return@withContext existing.id
      }

      val createMeta = DriveMetadataBody(name = APP_FOLDER_NAME, mimeType = MIME_FOLDER)
      val createReq =
        Request.Builder()
          .url("https://www.googleapis.com/drive/v3/files?fields=id")
          .addHeader("Authorization", "Bearer $accessToken")
          .post(json.encodeToString(createMeta).toRequestBody("application/json".toMediaType()))
          .build()

      okHttpClient.newCall(createReq).execute().use { resp ->
        val bodyStr = resp.body?.string().orEmpty()
        if (!resp.isSuccessful) {
          throw IOException("Error al crear carpeta en Drive (${resp.code}): $bodyStr")
        }
        val created = json.decodeFromString<DriveFileItem>(bodyStr)
        created.id
      }
    }

  suspend fun listAlbumBackups(accessToken: String): List<DriveFileItem> =
    withContext(Dispatchers.IO) {
      val folderId = findOrCreateAppFolder(accessToken)
      val q = URLEncoder.encode("'$folderId' in parents and trashed = false", "UTF-8")
      val req =
        Request.Builder()
          .url(
            "https://www.googleapis.com/drive/v3/files?q=$q&orderBy=modifiedTime desc&fields=files(id,name,size,modifiedTime,webViewLink,appProperties)"
          )
          .addHeader("Authorization", "Bearer $accessToken")
          .get()
          .build()

      okHttpClient.newCall(req).execute().use { resp ->
        val bodyStr = resp.body?.string().orEmpty()
        if (!resp.isSuccessful) {
          throw IOException("Error al listar copias en Drive (${resp.code}): $bodyStr")
        }
        json.decodeFromString<DriveFileListResponse>(bodyStr).files
      }
    }

  suspend fun uploadAlbumPackage(
    accessToken: String,
    albumId: String,
    albumTitle: String,
    packageFile: File,
    existingDriveFileId: String?,
    onProgress: (Float) -> Unit,
  ): DriveFileItem =
    withContext(Dispatchers.IO) {
      val folderId = findOrCreateAppFolder(accessToken)
      val safeFileName = "${albumTitle.replace(Regex("[^a-zA-Z0-9._-]"), "_")}_${albumId.take(6)}.albumlibro"
      val metadata =
        DriveMetadataBody(
          name = safeFileName,
          mimeType = MIME_ALBUM_PACKAGE,
          parents = if (existingDriveFileId == null) listOf(folderId) else null,
          appProperties = mapOf("albumId" to albumId, "albumTitle" to albumTitle),
        )
      val metaPart = json.encodeToString(metadata).toRequestBody("application/json; charset=UTF-8".toMediaType())

      val fileBody =
        object : RequestBody() {
          override fun contentType() = MIME_ALBUM_PACKAGE.toMediaType()
          override fun contentLength() = packageFile.length()
          override fun writeTo(sink: BufferedSink) {
            val total = packageFile.length().coerceAtLeast(1L)
            var uploaded = 0L
            val buffer = ByteArray(8192)
            FileInputStream(packageFile).use { fis ->
              var read = fis.read(buffer)
              while (read != -1) {
                sink.write(buffer, 0, read)
                uploaded += read
                onProgress((uploaded.toFloat() / total).coerceIn(0f, 1f))
                read = fis.read(buffer)
              }
            }
          }
        }

      val multipart =
        MultipartBody.Builder()
          .setType("multipart/related".toMediaType())
          .addPart(metaPart)
          .addPart(fileBody)
          .build()

      val url =
        if (existingDriveFileId != null) {
          "https://www.googleapis.com/upload/drive/v3/files/$existingDriveFileId?uploadType=multipart&fields=id,name,size,modifiedTime,webViewLink,appProperties"
        } else {
          "https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart&fields=id,name,size,modifiedTime,webViewLink,appProperties"
        }

      val builder = Request.Builder().url(url).addHeader("Authorization", "Bearer $accessToken")
      val request =
        if (existingDriveFileId != null) builder.patch(multipart).build()
        else builder.post(multipart).build()

      okHttpClient.newCall(request).execute().use { resp ->
        val bodyStr = resp.body?.string().orEmpty()
        if (!resp.isSuccessful) {
          throw IOException("Error al subir álbum a Drive (${resp.code}): $bodyStr")
        }
        onProgress(1f)
        json.decodeFromString<DriveFileItem>(bodyStr)
      }
    }

  suspend fun downloadFile(
    accessToken: String,
    fileId: String,
    destFile: File,
    onProgress: (Float) -> Unit,
  ) =
    withContext(Dispatchers.IO) {
      val req =
        Request.Builder()
          .url("https://www.googleapis.com/drive/v3/files/$fileId?alt=media")
          .addHeader("Authorization", "Bearer $accessToken")
          .get()
          .build()

      okHttpClient.newCall(req).execute().use { resp ->
        if (!resp.isSuccessful) {
          throw IOException("No se pudo descargar el archivo desde Drive (${resp.code}).")
        }
        val body = resp.body ?: throw IOException("Respuesta vacía de Google Drive.")
        val total = body.contentLength().coerceAtLeast(1L)
        var downloaded = 0L
        destFile.parentFile?.mkdirs()
        body.byteStream().use { input ->
          FileOutputStream(destFile).use { output ->
            val buf = ByteArray(8192)
            var read = input.read(buf)
            while (read != -1) {
              output.write(buf, 0, read)
              downloaded += read
              if (body.contentLength() > 0) {
                onProgress((downloaded.toFloat() / total).coerceIn(0f, 1f))
              }
              read = input.read(buf)
            }
          }
        }
        onProgress(1f)
      }
    }

  suspend fun grantReadPermission(
    accessToken: String,
    fileId: String,
    recipientEmail: String?,
    role: String = "reader",
  ): String =
    withContext(Dispatchers.IO) {
      val cleanEmail = recipientEmail?.trim()?.takeIf { it.isNotBlank() }
      val permBody =
        if (cleanEmail != null) {
          DrivePermissionBody(role = role, type = "user", emailAddress = cleanEmail)
        } else {
          DrivePermissionBody(role = role, type = "anyone")
        }

      val req =
        Request.Builder()
          .url("https://www.googleapis.com/drive/v3/files/$fileId/permissions?sendNotificationEmail=true")
          .addHeader("Authorization", "Bearer $accessToken")
          .post(json.encodeToString(permBody).toRequestBody("application/json".toMediaType()))
          .build()

      okHttpClient.newCall(req).execute().use { resp ->
        val bodyStr = resp.body?.string().orEmpty()
        if (!resp.isSuccessful) {
          throw IOException("Error al otorgar permisos en Drive (${resp.code}): $bodyStr")
        }
      }
      "https://drive.google.com/file/d/$fileId/view?usp=sharing"
    }
}
