package com.example.share

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.local.MediaStorageManager
import com.example.data.repository.AlbumRepository
import com.example.domain.model.BookPage
import com.example.domain.model.DrawingBrushTool
import com.example.domain.model.ElementTextAlign
import com.example.domain.model.ElementType
import com.example.domain.model.PageBackground
import com.example.domain.model.PageElement
import com.example.domain.model.PhotoCornerStyle
import com.example.domain.model.PhotoFrame
import com.example.domain.model.PrintPageSize
import com.example.domain.model.StickerCatalog
import com.example.domain.model.TextFontStyle
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.min
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Singleton
class PdfExporter @Inject constructor(
  @ApplicationContext private val context: Context,
  private val albumRepository: AlbumRepository,
  private val mediaStorageManager: MediaStorageManager,
) {
  suspend fun exportAlbumToPdf(
    albumId: String,
    printSize: PrintPageSize = PrintPageSize.A4,
  ): File =
    withContext(Dispatchers.IO) {
      val album = albumRepository.getAlbumOnce(albumId)
        ?: throw IllegalStateException("Álbum no encontrado para exportar a PDF.")

      val safeTitle = mediaStorageManager.sanitizeSegment(album.title)
      val outFile = File(mediaStorageManager.exportsDir, "${safeTitle}_${album.id.take(6)}.pdf")
      outFile.parentFile?.mkdirs()

      val pageW = printSize.widthPx
      val pageH = printSize.heightPx
      val pdf = PdfDocument()
      try {
        album.pages.sortedBy { it.pageIndex }.forEachIndexed { idx, page ->
          val pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, idx + 1).create()
          val pdfPage = pdf.startPage(pageInfo)
          drawBookPageToCanvas(album.id, page, pdfPage.canvas, pageW, pageH)
          pdf.finishPage(pdfPage)
        }
        FileOutputStream(outFile).use { fos -> pdf.writeTo(fos) }
      } finally {
        pdf.close()
      }
      outFile
    }

  suspend fun exportPagesAsImages(
    albumId: String,
    printSize: PrintPageSize = PrintPageSize.PHOTO_15X21,
  ): List<File> =
    withContext(Dispatchers.IO) {
      val album = albumRepository.getAlbumOnce(albumId)
        ?: throw IllegalStateException("Álbum no encontrado.")
      val safeTitle = mediaStorageManager.sanitizeSegment(album.title)
      val pageW = printSize.widthPx * 2
      val pageH = printSize.heightPx * 2
      album.pages.sortedBy { it.pageIndex }.mapIndexed { idx, page ->
        val bmp = Bitmap.createBitmap(pageW, pageH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawBookPageToCanvas(album.id, page, canvas, pageW, pageH)
        val outFile =
          File(mediaStorageManager.exportsDir, "${safeTitle}_p${idx + 1}_${album.id.take(4)}.jpg")
        FileOutputStream(outFile).use { fos ->
          bmp.compress(Bitmap.CompressFormat.JPEG, 94, fos)
        }
        bmp.recycle()
        outFile
      }
    }

  private suspend fun drawBookPageToCanvas(
    albumId: String,
    page: BookPage,
    canvas: Canvas,
    pageW: Int,
    pageH: Int,
  ) {
    val bgPaint = Paint().apply { color = page.backgroundColorHex.toInt() }
    canvas.drawRect(0f, 0f, pageW.toFloat(), pageH.toFloat(), bgPaint)

    when (page.background) {
      PageBackground.GRID -> {
        val gridPaint = Paint().apply {
          color = Color.argb(42, 120, 105, 92)
          strokeWidth = 1f
        }
        val step = pageW / 22f
        var x = step
        while (x < pageW) {
          canvas.drawLine(x, 0f, x, pageH.toFloat(), gridPaint)
          x += step
        }
        var y = step
        while (y < pageH) {
          canvas.drawLine(0f, y, pageW.toFloat(), y, gridPaint)
          y += step
        }
      }
      PageBackground.LINED -> {
        val linePaint = Paint().apply {
          color = Color.argb(46, 110, 96, 82)
          strokeWidth = 1.2f
        }
        val step = pageH / 24f
        var y = step * 2f
        while (y < pageH - step) {
          canvas.drawLine(pageW * 0.07f, y, pageW * 0.93f, y, linePaint)
          y += step
        }
      }
      PageBackground.WATERCOLOR -> {
        val washPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.argb(26, 178, 134, 122)
        }
        canvas.drawCircle(pageW * 0.2f, pageH * 0.18f, pageW * 0.35f, washPaint)
        washPaint.color = Color.argb(22, 132, 156, 142)
        canvas.drawCircle(pageW * 0.82f, pageH * 0.78f, pageW * 0.38f, washPaint)
      }
      else -> Unit
    }

    page.elements.sortedBy { it.zIndex }.forEach { element ->
      val centerX = element.xFraction * pageW
      val centerY = element.yFraction * pageH
      val width = element.widthFraction * pageW
      val height = element.heightFraction * pageH

      canvas.save()
      canvas.translate(centerX, centerY)
      canvas.rotate(element.rotationDegrees)

      when (element.type) {
        ElementType.PHOTO -> drawPhotoElement(albumId, element, width, height, canvas)
        ElementType.TEXT -> drawTextElement(element, width, height, pageW, canvas)
        ElementType.STICKER -> drawStickerElement(element, width, height, canvas)
        ElementType.WASHI_TAPE -> drawWashiTapeElement(element, width, height, canvas)
      }

      canvas.restore()
    }

    // Freehand drawing strokes
    page.drawStrokes.forEach { stroke ->
      if (stroke.points.size >= 2) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = stroke.colorHex.toInt()
          style = Paint.Style.STROKE
          strokeCap = Paint.Cap.ROUND
          strokeJoin = Paint.Join.ROUND
          strokeWidth = stroke.strokeWidthFraction * pageW
          alpha = if (stroke.tool == DrawingBrushTool.HIGHLIGHTER) 115 else 245
        }
        val path = Path()
        path.moveTo(stroke.points.first().x * pageW, stroke.points.first().y * pageH)
        for (i in 1 until stroke.points.size) {
          path.lineTo(stroke.points[i].x * pageW, stroke.points[i].y * pageH)
        }
        canvas.drawPath(path, p)
      }
    }

    val footerColor =
      if (page.background == PageBackground.BLACK_PAPER) Color.argb(140, 235, 224, 205)
      else Color.argb(130, 80, 68, 58)
    val pageNumPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = footerColor
      textSize = pageW * 0.024f
      textAlign = Paint.Align.CENTER
    }
    canvas.drawText("${page.pageIndex + 1}", pageW / 2f, pageH - pageH * 0.025f, pageNumPaint)
  }

  private suspend fun drawPhotoElement(
    albumId: String,
    element: PageElement,
    width: Float,
    height: Float,
    canvas: Canvas,
  ) {
    val rect = RectF(-width / 2f, -height / 2f, width / 2f, height / 2f)
    val frame = element.editConfig.frame
    if (frame == PhotoFrame.SHADOW || frame == PhotoFrame.POLAROID || frame == PhotoFrame.WOOD || frame == PhotoFrame.GOLD) {
      val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(58, 25, 18, 12) }
      canvas.drawRoundRect(
        RectF(rect.left + 6f, rect.top + 8f, rect.right + 6f, rect.bottom + 8f),
        6f,
        6f,
        shadowPaint,
      )
    }

    val padding =
      when (frame) {
        PhotoFrame.NONE, PhotoFrame.SHADOW, PhotoFrame.ROUND, PhotoFrame.OVAL, PhotoFrame.HEART -> 0f
        PhotoFrame.THIN -> 6f
        PhotoFrame.THICK, PhotoFrame.WOOD, PhotoFrame.GOLD -> 16f
        PhotoFrame.POLAROID -> 14f
        PhotoFrame.FILM_35MM -> 18f
      }
    val bottomExtra = if (frame == PhotoFrame.POLAROID) 34f else 0f

    when (frame) {
      PhotoFrame.WOOD -> {
        canvas.drawRect(rect, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF6B4226.toInt() })
      }
      PhotoFrame.GOLD -> {
        canvas.drawRect(rect, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFC8A24B.toInt() })
      }
      PhotoFrame.FILM_35MM -> {
        canvas.drawRect(rect, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF1A1715.toInt() })
      }
      else -> if (padding > 0f || bottomExtra > 0f) {
        canvas.drawRect(rect, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
      }
    }

    val imgRect = RectF(
      rect.left + padding,
      rect.top + padding,
      rect.right - padding,
      rect.bottom - padding - bottomExtra,
    )

    val bitmap = mediaStorageManager.loadBitmapForPdf(albumId, element.originalImageName, element.editConfig)
    if (bitmap != null) {
      val scale = maxOf(imgRect.width() / bitmap.width, imgRect.height() / bitmap.height)
      val drawW = bitmap.width * scale
      val drawH = bitmap.height * scale
      val drawRect = RectF(
        imgRect.centerX() - drawW / 2f,
        imgRect.centerY() - drawH / 2f,
        imgRect.centerX() + drawW / 2f,
        imgRect.centerY() + drawH / 2f,
      )
      canvas.save()
      val clipPath = Path()
      when (frame) {
        PhotoFrame.ROUND -> {
          val r = min(imgRect.width(), imgRect.height()) / 2f
          clipPath.addCircle(imgRect.centerX(), imgRect.centerY(), r, Path.Direction.CW)
          canvas.clipPath(clipPath)
        }
        PhotoFrame.OVAL -> {
          clipPath.addOval(imgRect, Path.Direction.CW)
          canvas.clipPath(clipPath)
        }
        PhotoFrame.HEART -> {
          val w = imgRect.width()
          val h = imgRect.height()
          val l = imgRect.left
          val t = imgRect.top
          clipPath.moveTo(l + w * 0.5f, t + h * 0.92f)
          clipPath.cubicTo(l + w * 0.05f, t + h * 0.62f, l, t + h * 0.24f, l + w * 0.27f, t + h * 0.14f)
          clipPath.cubicTo(l + w * 0.42f, t + h * 0.08f, l + w * 0.5f, t + h * 0.24f, l + w * 0.5f, t + h * 0.28f)
          clipPath.cubicTo(l + w * 0.5f, t + h * 0.24f, l + w * 0.58f, t + h * 0.08f, l + w * 0.73f, t + h * 0.14f)
          clipPath.cubicTo(l + w, t + h * 0.24f, l + w * 0.95f, t + h * 0.62f, l + w * 0.5f, t + h * 0.92f)
          clipPath.close()
          canvas.clipPath(clipPath)
        }
        else -> canvas.clipRect(imgRect)
      }
      canvas.drawBitmap(bitmap, null, drawRect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
      canvas.restore()
      bitmap.recycle()
    }

    if (element.photoCornerStyle == PhotoCornerStyle.PAPER_CORNERS) {
      val cornerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFD9C39E.toInt() }
      val sz = min(width, height) * 0.14f
      val tl = Path().apply { moveTo(rect.left, rect.top); lineTo(rect.left + sz, rect.top); lineTo(rect.left, rect.top + sz); close() }
      val tr = Path().apply { moveTo(rect.right, rect.top); lineTo(rect.right - sz, rect.top); lineTo(rect.right, rect.top + sz); close() }
      val bl = Path().apply { moveTo(rect.left, rect.bottom); lineTo(rect.left + sz, rect.bottom); lineTo(rect.left, rect.bottom - sz); close() }
      val br = Path().apply { moveTo(rect.right, rect.bottom); lineTo(rect.right - sz, rect.bottom); lineTo(rect.right, rect.bottom - sz); close() }
      canvas.drawPath(tl, cornerPaint)
      canvas.drawPath(tr, cornerPaint)
      canvas.drawPath(bl, cornerPaint)
      canvas.drawPath(br, cornerPaint)
    } else if (element.photoCornerStyle == PhotoCornerStyle.PUSHPIN) {
      val pinPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF9E2228.toInt() }
      canvas.drawCircle(0f, rect.top + 6f, 8f, pinPaint)
    }
  }

  private fun drawTextElement(
    element: PageElement,
    width: Float,
    height: Float,
    pageW: Int,
    canvas: Canvas,
  ) {
    val typeface = resolveTypeface(element.fontStyle)
    val scaleFactor = pageW / 410f
    val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = element.textColorHex.toInt()
      textSize = element.fontSizeSp * scaleFactor
      this.typeface = typeface
      if (element.textHasShadow) {
        setShadowLayer(4f, 2f, 2f, Color.argb(90, 0, 0, 0))
      }
    }
    val alignment =
      when (element.textAlign) {
        ElementTextAlign.START -> Layout.Alignment.ALIGN_NORMAL
        ElementTextAlign.CENTER -> Layout.Alignment.ALIGN_CENTER
        ElementTextAlign.END -> Layout.Alignment.ALIGN_OPPOSITE
      }
    val layout =
      StaticLayout.Builder.obtain(
          element.textContent,
          0,
          element.textContent.length,
          textPaint,
          width.toInt().coerceAtLeast(40),
        )
        .setAlignment(alignment)
        .setLineSpacing(0f, element.textLineHeightMultiplier)
        .build()

    canvas.save()
    canvas.translate(-width / 2f, -minOf(height, layout.height.toFloat()) / 2f)
    layout.draw(canvas)
    canvas.restore()
  }

  private fun drawStickerElement(
    element: PageElement,
    width: Float,
    height: Float,
    canvas: Canvas,
  ) {
    val item = StickerCatalog.stickers.find { it.id == element.stickerId } ?: return
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      textSize = min(width, height) * 0.78f
      textAlign = Paint.Align.CENTER
      item.tintHex?.let { color = it.toInt() }
    }
    val fm = paint.fontMetrics
    val baseline = -(fm.ascent + fm.descent) / 2f
    canvas.drawText(item.glyph, 0f, baseline, paint)
  }

  private fun drawWashiTapeElement(
    element: PageElement,
    width: Float,
    height: Float,
    canvas: Canvas,
  ) {
    val style = StickerCatalog.washiTapes.find { it.id == element.washiPattern }
      ?: StickerCatalog.washiTapes.first()
    val rect = RectF(-width / 2f, -height / 2f, width / 2f, height / 2f)
    val basePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = style.baseColorHex.toInt()
      alpha = 218
    }
    canvas.drawRect(rect, basePaint)
    val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = style.accentColorHex.toInt()
      alpha = 130
      strokeWidth = 3f
    }
    var x = rect.left + 10f
    while (x < rect.right) {
      canvas.drawLine(x, rect.top, x + height * 0.5f, rect.bottom, accentPaint)
      x += 16f
    }
  }

  private fun resolveTypeface(style: TextFontStyle): Typeface? {
    val resId =
      when (style) {
        TextFontStyle.PLAYFAIR -> R.font.playfair_display
        TextFontStyle.CORMORANT -> R.font.cormorant_garamond
        TextFontStyle.LORA -> R.font.lora
        TextFontStyle.BASKERVILLE -> R.font.libre_baskerville
        TextFontStyle.CINZEL -> R.font.cinzel
        TextFontStyle.MERRIWEATHER -> R.font.merriweather
        TextFontStyle.SANS -> R.font.inter
        TextFontStyle.JAKARTA -> R.font.plus_jakarta_sans
        TextFontStyle.MONTSERRAT -> R.font.montserrat
        TextFontStyle.CAVEAT -> R.font.caveat
        TextFontStyle.DANCING -> R.font.dancing_script
        TextFontStyle.PACIFICO -> R.font.pacifico
        TextFontStyle.SHADOWS -> R.font.shadows_into_light
        TextFontStyle.AMATIC -> R.font.amatic_sc
        TextFontStyle.MONO -> R.font.jetbrains_mono
      }
    return runCatching { ResourcesCompat.getFont(context, resId) }.getOrNull()
  }
}
