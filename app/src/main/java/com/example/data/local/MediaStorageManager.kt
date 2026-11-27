package com.example.data.local

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import com.example.domain.model.PhotoEditConfig
import com.example.domain.model.PhotoQuality
import com.example.editor.PhotoFilterEngine
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs
import kotlin.math.max
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class ImportedPhotoResult(
  val fileName: String,
  val exifLat: Double? = null,
  val exifLon: Double? = null,
  val dateTakenMillis: Long? = null,
  val perceptualHash: Long = 0L,
  val blurScore: Float = 100f,
)

@Singleton
class MediaStorageManager @Inject constructor(@ApplicationContext private val context: Context) {

  private val albumsRootDir: File
    get() = File(context.filesDir, "albums").apply { mkdirs() }

  private val thumbsCacheDir: File
    get() = File(context.cacheDir, "thumbs").apply { mkdirs() }

  val exportsDir: File
    get() = File(context.cacheDir, "exports").apply { mkdirs() }

  fun originalsDir(albumId: String): File {
    val safeAlbumId = sanitizeSegment(albumId)
    return File(File(albumsRootDir, safeAlbumId), "originals").apply { mkdirs() }
  }

  fun editedDir(albumId: String): File {
    val safeAlbumId = sanitizeSegment(albumId)
    return File(File(albumsRootDir, safeAlbumId), "edited").apply { mkdirs() }
  }

  fun getOriginalFile(albumId: String, fileName: String): File {
    val base = originalsDir(albumId)
    return resolveConfined(base, fileName)
  }

  fun getEditedFile(albumId: String, fileName: String): File {
    val base = editedDir(albumId)
    return resolveConfined(base, fileName)
  }

  fun getBestDisplayFile(albumId: String, originalName: String?, editedName: String?): File? {
    if (!editedName.isNullOrBlank()) {
      val edited = getEditedFile(albumId, editedName)
      if (edited.exists()) return edited
    }
    if (!originalName.isNullOrBlank()) {
      val original = getOriginalFile(albumId, originalName)
      if (original.exists()) return original
    }
    return null
  }

  suspend fun importPhotoFromUri(
    albumId: String,
    sourceUri: Uri,
    quality: PhotoQuality,
  ): String = importPhotoWithMetadata(albumId, sourceUri, quality).fileName

  suspend fun importCoverPhoto(
    albumId: String,
    sourceUri: Uri,
    quality: PhotoQuality,
  ): String =
    withContext(Dispatchers.IO) {
      val bitmap = decodeOrientedScaledBitmap(sourceUri, minOf(1600, quality.maxDimensionPx))
        ?: throw IllegalArgumentException("No se pudo decodificar la imagen de portada.")
      val fileName = "cover_${UUID.randomUUID()}.jpg"
      val targetFile = getOriginalFile(albumId, fileName)
      FileOutputStream(targetFile).use { fos ->
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality.jpegQuality, fos)
      }
      saveThumbnail(albumId, fileName, bitmap)
      bitmap.recycle()
      fileName
    }

  suspend fun importPhotoWithMetadata(
    albumId: String,
    sourceUri: Uri,
    quality: PhotoQuality,
  ): ImportedPhotoResult =
    withContext(Dispatchers.IO) {
      val (lat, lon, dateMillis) = extractExifMetadata(sourceUri)
      val bitmap = decodeOrientedScaledBitmap(sourceUri, quality.maxDimensionPx)
        ?: throw IllegalArgumentException("No se pudo decodificar la imagen seleccionada.")
      val pHash = computeDHash(bitmap)
      val blurScore = computeSharpnessVariance(bitmap)

      val fileName = "orig_${UUID.randomUUID()}.jpg"
      val targetFile = getOriginalFile(albumId, fileName)
      FileOutputStream(targetFile).use { fos ->
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality.jpegQuality, fos)
      }
      saveThumbnail(albumId, fileName, bitmap)
      bitmap.recycle()

      ImportedPhotoResult(
        fileName = fileName,
        exifLat = lat,
        exifLon = lon,
        dateTakenMillis = dateMillis,
        perceptualHash = pHash,
        blurScore = blurScore,
      )
    }

  suspend fun inspectUriMetadataOnly(sourceUri: Uri): Triple<Long?, Long, Float> =
    withContext(Dispatchers.IO) {
      val (_, _, dateMillis) = extractExifMetadata(sourceUri)
      val tiny = decodeOrientedScaledBitmap(sourceUri, 192)
      val hash = tiny?.let { computeDHash(it) } ?: 0L
      val blur = tiny?.let { computeSharpnessVariance(it) } ?: 100f
      tiny?.recycle()
      Triple(dateMillis, hash, blur)
    }

  fun hammingDistance(a: Long, b: Long): Int = java.lang.Long.bitCount(a xor b)

  private fun extractExifMetadata(uri: Uri): Triple<Double?, Double?, Long?> {
    return runCatching {
      context.contentResolver.openInputStream(uri)?.use { stream ->
        val exif = ExifInterface(stream)
        val latLong = exif.latLong
        val lat = latLong?.getOrNull(0)
        val lon = latLong?.getOrNull(1)
        val dateStr =
          exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL)
            ?: exif.getAttribute(ExifInterface.TAG_DATETIME)
        val parsedMillis =
          dateStr?.let {
            runCatching {
              SimpleDateFormat("yyyy:MM:dd HH:mm:ss", Locale.US).parse(it)?.time
            }.getOrNull()
          }
        Triple(lat, lon, parsedMillis)
      } ?: Triple(null, null, null)
    }.getOrDefault(Triple(null, null, null))
  }

  private fun computeDHash(bitmap: Bitmap): Long {
    val scaled = Bitmap.createScaledBitmap(bitmap, 9, 8, true)
    var hash = 0L
    var bit = 0
    for (y in 0 until 8) {
      for (x in 0 until 8) {
        val left = luminance(scaled.getPixel(x, y))
        val right = luminance(scaled.getPixel(x + 1, y))
        if (left > right) {
          hash = hash or (1L shl bit)
        }
        bit++
      }
    }
    if (scaled !== bitmap) scaled.recycle()
    return hash
  }

  private fun computeSharpnessVariance(bitmap: Bitmap): Float {
    val w = 96
    val h = 96
    val scaled = Bitmap.createScaledBitmap(bitmap, w, h, true)
    var sumAbsLap = 0.0
    var count = 0
    for (y in 1 until h - 1) {
      for (x in 1 until w - 1) {
        val c = luminance(scaled.getPixel(x, y))
        val l = luminance(scaled.getPixel(x - 1, y))
        val r = luminance(scaled.getPixel(x + 1, y))
        val t = luminance(scaled.getPixel(x, y - 1))
        val b = luminance(scaled.getPixel(x, y + 1))
        val lap = abs(4 * c - l - r - t - b)
        sumAbsLap += lap
        count++
      }
    }
    if (scaled !== bitmap) scaled.recycle()
    return if (count > 0) (sumAbsLap / count).toFloat() else 100f
  }

  private fun luminance(pixel: Int): Int {
    val r = (pixel shr 16) and 0xFF
    val g = (pixel shr 8) and 0xFF
    val b = pixel and 0xFF
    return (r * 299 + g * 587 + b * 114) / 1000
  }

  suspend fun renderEditedCopy(
    albumId: String,
    originalName: String,
    editConfig: PhotoEditConfig,
    quality: PhotoQuality,
  ): String? =
    withContext(Dispatchers.IO) {
      if (!editConfig.isEdited) return@withContext null
      val originalFile = getOriginalFile(albumId, originalName)
      if (!originalFile.exists()) return@withContext null
      val source = BitmapFactory.decodeFile(originalFile.absolutePath) ?: return@withContext null
      val rendered = PhotoFilterEngine.renderEditedBitmap(source, editConfig, quality.maxDimensionPx)
      if (rendered !== source) source.recycle()
      val editedName = "edit_${UUID.randomUUID()}.jpg"
      val outFile = getEditedFile(albumId, editedName)
      FileOutputStream(outFile).use { fos ->
        rendered.compress(Bitmap.CompressFormat.JPEG, quality.jpegQuality, fos)
      }
      rendered.recycle()
      editedName
    }

  suspend fun deleteAlbumMedia(albumId: String) =
    withContext(Dispatchers.IO) {
      val safeId = sanitizeSegment(albumId)
      File(albumsRootDir, safeId).deleteRecursively()
      File(thumbsCacheDir, safeId).deleteRecursively()
    }

  suspend fun copyAlbumMedia(fromAlbumId: String, toAlbumId: String) =
    withContext(Dispatchers.IO) {
      val srcOrig = originalsDir(fromAlbumId)
      val dstOrig = originalsDir(toAlbumId)
      if (srcOrig.exists()) {
        srcOrig.listFiles()?.forEach { file ->
          if (file.isFile) file.copyTo(resolveConfined(dstOrig, file.name), overwrite = true)
        }
      }
      val srcEdit = editedDir(fromAlbumId)
      val dstEdit = editedDir(toAlbumId)
      if (srcEdit.exists()) {
        srcEdit.listFiles()?.forEach { file ->
          if (file.isFile) file.copyTo(resolveConfined(dstEdit, file.name), overwrite = true)
        }
      }
    }

  suspend fun loadBitmapForPdf(albumId: String, originalName: String?, editConfig: PhotoEditConfig): Bitmap? =
    withContext(Dispatchers.IO) {
      val name = originalName ?: return@withContext null
      val orig = getOriginalFile(albumId, name)
      if (!orig.exists()) return@withContext null
      val opts = BitmapFactory.Options().apply { inSampleSize = 1 }
      val decoded = BitmapFactory.decodeFile(orig.absolutePath, opts) ?: return@withContext null
      if (!editConfig.isEdited) {
        decoded
      } else {
        val edited = PhotoFilterEngine.renderEditedBitmap(decoded, editConfig, 1800)
        if (edited !== decoded) decoded.recycle()
        edited
      }
    }

  private fun saveThumbnail(albumId: String, fileName: String, source: Bitmap) {
    val thumbDir = File(thumbsCacheDir, sanitizeSegment(albumId)).apply { mkdirs() }
    val thumbFile = resolveConfined(thumbDir, fileName)
    val maxSide = max(source.width, source.height)
    val scale = if (maxSide > 360) 360f / maxSide else 1f
    val thumb =
      Bitmap.createScaledBitmap(
        source,
        max(1, (source.width * scale).toInt()),
        max(1, (source.height * scale).toInt()),
        true,
      )
    FileOutputStream(thumbFile).use { fos ->
      thumb.compress(Bitmap.CompressFormat.JPEG, 82, fos)
    }
    if (thumb !== source) thumb.recycle()
  }

  private fun decodeOrientedScaledBitmap(uri: Uri, maxDim: Int): Bitmap? {
    val resolver = context.contentResolver
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

    var sampleSize = 1
    while (bounds.outWidth / sampleSize > maxDim * 2 || bounds.outHeight / sampleSize > maxDim * 2) {
      sampleSize *= 2
    }
    val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
    val raw = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, decodeOpts) }
      ?: return null

    val rotationDegrees =
      resolver.openInputStream(uri)?.use { input ->
        val exif = ExifInterface(input)
        when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
          ExifInterface.ORIENTATION_ROTATE_90 -> 90f
          ExifInterface.ORIENTATION_ROTATE_180 -> 180f
          ExifInterface.ORIENTATION_ROTATE_270 -> 270f
          else -> 0f
        }
      } ?: 0f

    val maxSide = max(raw.width, raw.height)
    val scale = if (maxSide > maxDim) maxDim.toFloat() / maxSide else 1f
    if (rotationDegrees == 0f && scale == 1f) return raw

    val matrix = Matrix().apply {
      if (scale != 1f) postScale(scale, scale)
      if (rotationDegrees != 0f) postRotate(rotationDegrees)
    }
    val transformed = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
    if (transformed !== raw) raw.recycle()
    return transformed
  }

  fun sanitizeSegment(segment: String): String =
    segment.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "default" }

  fun resolveConfined(baseDir: File, untrustedName: String): File {
    val cleanName = File(untrustedName).name.replace(Regex("[^a-zA-Z0-9._-]"), "_")
    val target = File(baseDir, cleanName)
    val baseCanonical = baseDir.canonicalPath
    val targetCanonical = target.canonicalPath
    require(targetCanonical.startsWith(baseCanonical + File.separator)) {
      "Ruta fuera del directorio permitido"
    }
    return target
  }
}
