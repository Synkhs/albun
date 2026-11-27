package com.example.share

import android.content.Context
import android.net.Uri
import com.example.data.local.MediaStorageManager
import com.example.data.repository.AlbumRepository
import com.example.domain.model.Album
import com.example.domain.model.ElementType
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class AlbumPackageManifest(
  val formatVersion: Int = 1,
  val exportedAt: Long = System.currentTimeMillis(),
  val album: Album,
)

enum class ImportConflictResolution {
  REPLACE_EXISTING,
  CREATE_COPY,
}

data class StagedImportAlbum(
  val stagingDir: File,
  val album: Album,
  val hasExistingDuplicate: Boolean,
)

@Singleton
class AlbumPackageManager @Inject constructor(
  @ApplicationContext private val context: Context,
  private val mediaStorageManager: MediaStorageManager,
  private val albumRepository: AlbumRepository,
) {
  private val json = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
    prettyPrint = true
  }

  suspend fun exportAlbumPackage(
    albumId: String,
    targetFile: File? = null,
    overrideCreatedBy: String? = null,
  ): File =
    withContext(Dispatchers.IO) {
      val album = albumRepository.getAlbumOnce(albumId)
        ?: throw IllegalStateException("No se encontró el álbum para exportar.")
      val effectiveAlbum =
        if (!overrideCreatedBy.isNullOrBlank() && album.createdBy.isBlank()) {
          album.copy(createdBy = overrideCreatedBy)
        } else {
          album
        }

      val safeTitle = mediaStorageManager.sanitizeSegment(effectiveAlbum.title)
      val outFile =
        targetFile
          ?: File(mediaStorageManager.exportsDir, "${safeTitle}_${effectiveAlbum.id.take(6)}.albumlibro")
      outFile.parentFile?.mkdirs()

      val manifest = AlbumPackageManifest(album = effectiveAlbum)
      val manifestBytes = json.encodeToString(manifest).toByteArray(Charsets.UTF_8)

      ZipOutputStream(BufferedOutputStream(FileOutputStream(outFile))).use { zos ->
        zos.putNextEntry(ZipEntry("album.json"))
        zos.write(manifestBytes)
        zos.closeEntry()

        val writtenEntries = HashSet<String>()
        effectiveAlbum.coverDecor.coverPhotoName?.let { coverName ->
          val coverFile = mediaStorageManager.getOriginalFile(albumId, coverName)
          val entryPath = "originals/${coverFile.name}"
          if (coverFile.exists() && writtenEntries.add(entryPath)) {
            writeFileToZip(zos, coverFile, entryPath)
          }
        }
        effectiveAlbum.pages.flatMap { it.elements }.filter { it.type == ElementType.PHOTO }.forEach { el ->
          el.originalImageName?.let { origName ->
            val origFile = mediaStorageManager.getOriginalFile(albumId, origName)
            val entryPath = "originals/${origFile.name}"
            if (origFile.exists() && writtenEntries.add(entryPath)) {
              writeFileToZip(zos, origFile, entryPath)
            }
          }
          el.editedImageName?.let { editName ->
            val editFile = mediaStorageManager.getEditedFile(albumId, editName)
            val entryPath = "edited/${editFile.name}"
            if (editFile.exists() && writtenEntries.add(entryPath)) {
              writeFileToZip(zos, editFile, entryPath)
            }
          }
        }
      }
      outFile
    }

  suspend fun stageImportFromUri(uri: Uri): StagedImportAlbum =
    withContext(Dispatchers.IO) {
      val stream = context.contentResolver.openInputStream(uri)
        ?: throw IllegalArgumentException("No se pudo abrir el archivo .albumlibro.")
      stream.use { stageImportFromStream(it) }
    }

  suspend fun stageImportFromFile(file: File): StagedImportAlbum =
    withContext(Dispatchers.IO) {
      FileInputStream(file).use { stageImportFromStream(it) }
    }

  suspend fun stageImportFromStream(inputStream: InputStream): StagedImportAlbum =
    withContext(Dispatchers.IO) {
      val stagingDir = File(context.cacheDir, "import_stage_${UUID.randomUUID()}").apply { mkdirs() }
      val stagingCanonical = stagingDir.canonicalPath
      val maxTotalBytes = 512L * 1024L * 1024L // 512 MB safety cap
      var totalBytesRead = 0L

      ZipInputStream(BufferedInputStream(inputStream)).use { zis ->
        var entry = zis.nextEntry
        while (entry != null) {
          if (!entry.isDirectory) {
            val cleanRelative = entry.name.replace('\\', '/')
            require(!cleanRelative.startsWith("/") && !cleanRelative.contains("..")) {
              "Entrada de paquete inválida: ${entry.name}"
            }
            val destFile = File(stagingDir, cleanRelative)
            val destCanonical = destFile.canonicalPath
            require(destCanonical.startsWith(stagingCanonical + File.separator)) {
              "Ruta fuera del directorio seguro: ${entry.name}"
            }
            destFile.parentFile?.mkdirs()
            FileOutputStream(destFile).use { fos ->
              val buffer = ByteArray(8192)
              var count = zis.read(buffer)
              while (count != -1) {
                totalBytesRead += count
                require(totalBytesRead <= maxTotalBytes) {
                  "El paquete excede el tamaño máximo permitido."
                }
                fos.write(buffer, 0, count)
                count = zis.read(buffer)
              }
            }
          }
          zis.closeEntry()
          entry = zis.nextEntry
        }
      }

      val jsonFile = File(stagingDir, "album.json")
      require(jsonFile.exists()) { "El archivo no contiene un álbum válido (falta album.json)." }
      val manifest = json.decodeFromString<AlbumPackageManifest>(jsonFile.readText(Charsets.UTF_8))
      val existing = albumRepository.getAlbumOnce(manifest.album.id)
      StagedImportAlbum(
        stagingDir = stagingDir,
        album = manifest.album,
        hasExistingDuplicate = existing != null,
      )
    }

  suspend fun finalizeImport(
    staged: StagedImportAlbum,
    resolution: ImportConflictResolution,
    importAsReadOnly: Boolean,
  ): String =
    withContext(Dispatchers.IO) {
      try {
        val sourceAlbum = staged.album
        val targetAlbumId =
          when {
            !staged.hasExistingDuplicate -> sourceAlbum.id
            resolution == ImportConflictResolution.REPLACE_EXISTING -> sourceAlbum.id
            else -> UUID.randomUUID().toString()
          }

        val targetTitle =
          if (staged.hasExistingDuplicate && resolution == ImportConflictResolution.CREATE_COPY) {
            "${sourceAlbum.title} (Importado)"
          } else {
            sourceAlbum.title
          }

        val remappedPages =
          if (targetAlbumId == sourceAlbum.id) {
            sourceAlbum.pages
          } else {
            sourceAlbum.pages.map { page ->
              val newPageId = UUID.randomUUID().toString()
              page.copy(
                id = newPageId,
                albumId = targetAlbumId,
                elements = page.elements.map { el -> el.copy(id = UUID.randomUUID().toString(), pageId = newPageId) },
              )
            }
          }

        val finalAlbum =
          sourceAlbum.copy(
            id = targetAlbumId,
            title = targetTitle,
            isReadOnly = importAsReadOnly,
            driveFileId = null,
            lastModifiedAt = System.currentTimeMillis(),
            needsBackup = true,
            pages = remappedPages,
          )

        val stagedOrigDir = File(staged.stagingDir, "originals")
        val targetOrigDir = mediaStorageManager.originalsDir(targetAlbumId)
        if (stagedOrigDir.exists()) {
          stagedOrigDir.listFiles()?.forEach { file ->
            if (file.isFile) {
              val dest = mediaStorageManager.resolveConfined(targetOrigDir, file.name)
              file.copyTo(dest, overwrite = true)
            }
          }
        }

        val stagedEditDir = File(staged.stagingDir, "edited")
        val targetEditDir = mediaStorageManager.editedDir(targetAlbumId)
        if (stagedEditDir.exists()) {
          stagedEditDir.listFiles()?.forEach { file ->
            if (file.isFile) {
              val dest = mediaStorageManager.resolveConfined(targetEditDir, file.name)
              file.copyTo(dest, overwrite = true)
            }
          }
        }

        albumRepository.saveImportedAlbum(finalAlbum)
        targetAlbumId
      } finally {
        staged.stagingDir.deleteRecursively()
      }
    }

  fun discardStaged(staged: StagedImportAlbum) {
    staged.stagingDir.deleteRecursively()
  }

  private fun writeFileToZip(zos: ZipOutputStream, file: File, entryPath: String) {
    zos.putNextEntry(ZipEntry(entryPath))
    FileInputStream(file).use { fis ->
      fis.copyTo(zos, bufferSize = 8192)
    }
    zos.closeEntry()
  }
}
