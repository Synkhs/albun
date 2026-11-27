package com.example.editor

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.ui.graphics.ColorFilter
import com.example.domain.model.PhotoEditConfig
import com.example.domain.model.PhotoFilter
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

object PhotoFilterEngine {

  private fun identityMatrix(): FloatArray =
    floatArrayOf(
      1f, 0f, 0f, 0f, 0f,
      0f, 1f, 0f, 0f, 0f,
      0f, 0f, 1f, 0f, 0f,
      0f, 0f, 0f, 1f, 0f,
    )

  private fun blendMatrixWithIdentity(target: ColorMatrix, intensity: Float): ColorMatrix {
    val t = intensity.coerceIn(0f, 1f)
    if (t >= 0.999f) return target
    if (t <= 0.001f) return ColorMatrix()
    val id = identityMatrix()
    val arr = target.array
    val blended = FloatArray(20) { i -> id[i] + (arr[i] - id[i]) * t }
    return ColorMatrix(blended)
  }

  private fun presetColorMatrix(filter: PhotoFilter): ColorMatrix =
    when (filter) {
      PhotoFilter.NONE -> ColorMatrix()
      PhotoFilter.VIVID -> ColorMatrix().apply { setSaturation(1.42f) }
      PhotoFilter.WARM ->
        ColorMatrix(
          floatArrayOf(
            1.12f, 0f, 0f, 0f, 10f,
            0f, 1.02f, 0f, 0f, 4f,
            0f, 0f, 0.86f, 0f, -10f,
            0f, 0f, 0f, 1f, 0f,
          )
        )
      PhotoFilter.COOL ->
        ColorMatrix(
          floatArrayOf(
            0.92f, 0f, 0f, 0f, -6f,
            0f, 1.01f, 0f, 0f, 3f,
            0f, 0f, 1.15f, 0f, 14f,
            0f, 0f, 0f, 1f, 0f,
          )
        )
      PhotoFilter.CRISP_DAY ->
        ColorMatrix(
          floatArrayOf(
            1.08f, 0f, 0f, 0f, 6f,
            0f, 1.08f, 0f, 0f, 8f,
            0f, 0f, 1.10f, 0f, 10f,
            0f, 0f, 0f, 1f, 0f,
          )
        )
      PhotoFilter.SEPIA ->
        ColorMatrix(
          floatArrayOf(
            0.393f, 0.769f, 0.189f, 0f, 0f,
            0.349f, 0.686f, 0.168f, 0f, 0f,
            0.272f, 0.534f, 0.131f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f,
          )
        )
      PhotoFilter.VINTAGE ->
        ColorMatrix(
          floatArrayOf(
            0.92f, 0.10f, 0.05f, 0f, 14f,
            0.04f, 0.88f, 0.06f, 0f, 8f,
            0.02f, 0.08f, 0.72f, 0f, 14f,
            0f, 0f, 0f, 1f, 0f,
          )
        )
      PhotoFilter.RETRO_70 ->
        ColorMatrix(
          floatArrayOf(
            1.05f, 0.08f, 0f, 0f, 14f,
            0.04f, 0.96f, 0.02f, 0f, 6f,
            0f, 0.08f, 0.74f, 0f, 2f,
            0f, 0f, 0f, 1f, 0f,
          )
        )
      PhotoFilter.FADED_INK ->
        ColorMatrix(
          floatArrayOf(
            0.85f, 0.04f, 0.04f, 0f, 20f,
            0.03f, 0.85f, 0.04f, 0f, 20f,
            0.04f, 0.04f, 0.86f, 0f, 24f,
            0f, 0f, 0f, 1f, 0f,
          )
        )
      PhotoFilter.POLAROID_90 ->
        ColorMatrix(
          floatArrayOf(
            1.04f, 0f, 0.04f, 0f, 8f,
            0.02f, 1.02f, 0f, 0f, 10f,
            0f, 0.06f, 0.88f, 0f, 16f,
            0f, 0f, 0f, 1f, 0f,
          )
        )
      PhotoFilter.CINE_TEAL ->
        ColorMatrix(
          floatArrayOf(
            1.08f, 0f, -0.05f, 0f, 6f,
            0f, 1.02f, 0.04f, 0f, 2f,
            -0.06f, 0.08f, 1.08f, 0f, 8f,
            0f, 0f, 0f, 1f, 0f,
          )
        )
      PhotoFilter.NOCTURNE ->
        ColorMatrix(
          floatArrayOf(
            0.86f, 0f, 0.05f, 0f, -14f,
            0f, 0.92f, 0.06f, 0f, -8f,
            0.04f, 0.08f, 1.12f, 0f, 6f,
            0f, 0f, 0f, 1f, 0f,
          )
        )
      PhotoFilter.GOLDEN_HOUR ->
        ColorMatrix(
          floatArrayOf(
            1.18f, 0.06f, 0f, 0f, 14f,
            0.02f, 1.04f, 0f, 0f, 6f,
            0f, 0f, 0.78f, 0f, -12f,
            0f, 0f, 0f, 1f, 0f,
          )
        )
      PhotoFilter.DRAMATIC ->
        ColorMatrix(
          floatArrayOf(
            1.28f, 0f, 0f, 0f, -24f,
            0f, 1.24f, 0f, 0f, -22f,
            0f, 0f, 1.22f, 0f, -20f,
            0f, 0f, 0f, 1f, 0f,
          )
        )
      PhotoFilter.VELVET_NIGHT ->
        ColorMatrix(
          floatArrayOf(
            0.96f, 0f, 0.08f, 0f, -8f,
            0f, 0.88f, 0.05f, 0f, -10f,
            0.08f, 0f, 1.06f, 0f, 4f,
            0f, 0f, 0f, 1f, 0f,
          )
        )
      PhotoFilter.PORTRAIT_SOFT ->
        ColorMatrix(
          floatArrayOf(
            1.04f, 0.03f, 0f, 0f, 10f,
            0.02f, 1.01f, 0.02f, 0f, 8f,
            0f, 0.02f, 0.98f, 0f, 10f,
            0f, 0f, 0f, 1f, 0f,
          )
        )
      PhotoFilter.PORCELAIN ->
        ColorMatrix(
          floatArrayOf(
            1.02f, 0.04f, 0.02f, 0f, 14f,
            0.02f, 1.04f, 0.02f, 0f, 14f,
            0.02f, 0.02f, 1.06f, 0f, 16f,
            0f, 0f, 0f, 1f, 0f,
          )
        )
      PhotoFilter.SUN_KISSED ->
        ColorMatrix(
          floatArrayOf(
            1.14f, 0.04f, 0f, 0f, 10f,
            0.02f, 1.02f, 0f, 0f, 5f,
            0f, 0f, 0.84f, 0f, -6f,
            0f, 0f, 0f, 1f, 0f,
          )
        )
      PhotoFilter.STUDIO_GLOW ->
        ColorMatrix(
          floatArrayOf(
            1.09f, 0f, 0f, 0f, 8f,
            0f, 1.08f, 0f, 0f, 8f,
            0f, 0f, 1.06f, 0f, 8f,
            0f, 0f, 0f, 1f, 0f,
          )
        )
      PhotoFilter.ROSEWOOD ->
        ColorMatrix(
          floatArrayOf(
            1.10f, 0f, 0.05f, 0f, 6f,
            0f, 0.94f, 0.02f, 0f, -2f,
            0.04f, 0f, 0.96f, 0f, 4f,
            0f, 0f, 0f, 1f, 0f,
          )
        )
      PhotoFilter.ALPINE ->
        ColorMatrix(
          floatArrayOf(
            0.96f, 0f, 0.02f, 0f, 2f,
            0f, 1.05f, 0.02f, 0f, 4f,
            0f, 0.04f, 1.14f, 0f, 8f,
            0f, 0f, 0f, 1f, 0f,
          )
        )
      PhotoFilter.MEADOW ->
        ColorMatrix(
          floatArrayOf(
            1.02f, 0.02f, 0f, 0f, 2f,
            0f, 1.14f, 0f, 0f, 6f,
            0f, 0f, 0.92f, 0f, -2f,
            0f, 0f, 0f, 1f, 0f,
          )
        )
      PhotoFilter.MEDITERRANEAN ->
        ColorMatrix(
          floatArrayOf(
            1.10f, 0f, 0f, 0f, 6f,
            0f, 1.08f, 0.02f, 0f, 4f,
            0f, 0.04f, 1.18f, 0f, 8f,
            0f, 0f, 0f, 1f, 0f,
          )
        )
      PhotoFilter.AUTUMN_OAK ->
        ColorMatrix(
          floatArrayOf(
            1.18f, 0.06f, 0f, 0f, 10f,
            0.04f, 0.98f, 0f, 0f, 2f,
            0f, 0f, 0.74f, 0f, -10f,
            0f, 0f, 0f, 1f, 0f,
          )
        )
      PhotoFilter.HORIZON ->
        ColorMatrix(
          floatArrayOf(
            1.05f, 0f, 0f, 0f, 2f,
            0f, 1.06f, 0.04f, 0f, 4f,
            0.02f, 0.04f, 1.12f, 0f, 8f,
            0f, 0f, 0f, 1f, 0f,
          )
        )
      PhotoFilter.BW -> ColorMatrix().apply { setSaturation(0f) }
      PhotoFilter.NOIR ->
        ColorMatrix().apply { setSaturation(0f) }.apply {
          postConcat(
            ColorMatrix(
              floatArrayOf(
                1.42f, 0f, 0f, 0f, -45f,
                0f, 1.42f, 0f, 0f, -45f,
                0f, 0f, 1.42f, 0f, -45f,
                0f, 0f, 0f, 1f, 0f,
              )
            )
          )
        }
      PhotoFilter.SILVER_PRINT ->
        ColorMatrix().apply { setSaturation(0f) }.apply {
          postConcat(
            ColorMatrix(
              floatArrayOf(
                1.14f, 0f, 0f, 0f, -6f,
                0f, 1.14f, 0f, 0f, -6f,
                0f, 0f, 1.18f, 0f, -2f,
                0f, 0f, 0f, 1f, 0f,
              )
            )
          )
        }
      PhotoFilter.HIGH_KEY_BW ->
        ColorMatrix().apply { setSaturation(0f) }.apply {
          postConcat(
            ColorMatrix(
              floatArrayOf(
                1.15f, 0f, 0f, 0f, 22f,
                0f, 1.15f, 0f, 0f, 22f,
                0f, 0f, 1.15f, 0f, 22f,
                0f, 0f, 0f, 1f, 0f,
              )
            )
          )
        }
      PhotoFilter.CHARCOAL_BW ->
        ColorMatrix().apply { setSaturation(0f) }.apply {
          postConcat(
            ColorMatrix(
              floatArrayOf(
                1.28f, 0f, 0f, 0f, -26f,
                0f, 1.24f, 0f, 0f, -26f,
                0f, 0f, 1.18f, 0f, -28f,
                0f, 0f, 0f, 1f, 0f,
              )
            )
          )
        }
      PhotoFilter.KODAK_WARM ->
        ColorMatrix(
          floatArrayOf(
            1.08f, 0.04f, 0f, 0f, 10f,
            0.02f, 1.03f, 0.02f, 0f, 6f,
            0f, 0.04f, 0.88f, 0f, 4f,
            0f, 0f, 0f, 1f, 0f,
          )
        )
      PhotoFilter.FUJI_CHROMA ->
        ColorMatrix(
          floatArrayOf(
            1.14f, -0.02f, 0f, 0f, -4f,
            0f, 1.16f, 0f, 0f, -2f,
            0f, 0.02f, 1.18f, 0f, 2f,
            0f, 0f, 0f, 1f, 0f,
          )
        )
      PhotoFilter.KODACHROME ->
        ColorMatrix(
          floatArrayOf(
            1.16f, 0.02f, -0.02f, 0f, -4f,
            0.02f, 1.04f, 0f, 0f, -2f,
            -0.02f, 0.04f, 0.94f, 0f, -6f,
            0f, 0f, 0f, 1f, 0f,
          )
        )
      PhotoFilter.CINE_STILL ->
        ColorMatrix(
          floatArrayOf(
            1.06f, 0f, 0.04f, 0f, 6f,
            0f, 0.98f, 0.06f, 0f, 2f,
            0.02f, 0.06f, 1.16f, 0f, 10f,
            0f, 0f, 0f, 1f, 0f,
          )
        )
    }

  fun buildAndroidColorMatrix(config: PhotoEditConfig): ColorMatrix {
    val result = ColorMatrix()

    // 1. Filter preset blended by filterIntensity
    if (config.filter != PhotoFilter.NONE && config.filterIntensity > 0.001f) {
      val preset = blendMatrixWithIdentity(presetColorMatrix(config.filter), config.filterIntensity)
      result.postConcat(preset)
    }

    // 2. Saturation + Vibrance + Clarity subtle boost
    val totalSat = (config.saturation + config.vibrance * 0.45f + config.clarity * 0.12f).coerceIn(0f, 2.6f)
    if (totalSat != 1f) {
      result.postConcat(ColorMatrix().apply { setSaturation(totalSat) })
    }

    // 3. Warmth & Tint
    if (config.warmth != 0f || config.tint != 0f) {
      val w = config.warmth.coerceIn(-1f, 1f)
      val t = config.tint.coerceIn(-1f, 1f)
      val rScale = (1f + w * 0.18f + t * 0.08f).coerceAtLeast(0.45f)
      val gScale = (1f - t * 0.14f).coerceAtLeast(0.45f)
      val bScale = (1f - w * 0.18f + t * 0.08f).coerceAtLeast(0.45f)
      result.postConcat(
        ColorMatrix(
          floatArrayOf(
            rScale, 0f, 0f, 0f, w * 12f + t * 6f,
            0f, gScale, 0f, 0f, w * 2f - t * 10f,
            0f, 0f, bScale, 0f, -w * 12f + t * 6f,
            0f, 0f, 0f, 1f, 0f,
          )
        )
      )
    }

    // 4. Color wheel subtle tint
    if (config.colorWheelStrength > 0.01f) {
      val angle = config.colorWheelHue * (PI.toFloat() / 180f)
      val s = config.colorWheelStrength.coerceIn(0f, 1f) * 28f
      val dr = cos(angle) * s
      val dg = cos(angle - 2.094f) * s
      val db = cos(angle + 2.094f) * s
      result.postConcat(
        ColorMatrix(
          floatArrayOf(
            1f, 0f, 0f, 0f, dr,
            0f, 1f, 0f, 0f, dg,
            0f, 0f, 1f, 0f, db,
            0f, 0f, 0f, 1f, 0f,
          )
        )
      )
    }

    // 5. Exposure, Highlights/Shadows/Whites/Blacks preview approx, Contrast & Tone Curve
    val curveContrastDelta = (0.5f - config.toneCurveMid) * 0.45f
    val contrast =
      (config.contrast + config.clarity * 0.22f + curveContrastDelta + (config.whites - config.blacks) * 0.12f)
        .coerceIn(0.35f, 2.2f)
    val brightnessOffset =
      (config.brightness.coerceIn(-1f, 1f) * 85f) +
        (config.exposure.coerceIn(-1f, 1f) * 65f) +
        (config.shadows.coerceIn(-1f, 1f) * 26f) +
        (config.highlights.coerceIn(-1f, 1f) * 20f) +
        (config.whites.coerceIn(-1f, 1f) * 18f) +
        (config.blacks.coerceIn(-1f, 1f) * 18f) +
        (config.localBrushBright.coerceIn(-1f, 1f) * 22f)

    if (contrast != 1f || brightnessOffset != 0f) {
      val translate = (-0.5f * contrast + 0.5f) * 255f + brightnessOffset
      result.postConcat(
        ColorMatrix(
          floatArrayOf(
            contrast, 0f, 0f, 0f, translate,
            0f, contrast, 0f, 0f, translate,
            0f, 0f, contrast, 0f, translate,
            0f, 0f, 0f, 1f, 0f,
          )
        )
      )
    }

    return result
  }

  fun buildComposeColorFilter(config: PhotoEditConfig): ColorFilter? {
    val hasChanges =
      config.filter != PhotoFilter.NONE ||
        config.exposure != 0f ||
        config.brightness != 0f ||
        config.contrast != 1f ||
        config.highlights != 0f ||
        config.shadows != 0f ||
        config.whites != 0f ||
        config.blacks != 0f ||
        config.saturation != 1f ||
        config.vibrance != 0f ||
        config.warmth != 0f ||
        config.tint != 0f ||
        config.clarity != 0f ||
        config.toneCurveMid != 0.5f ||
        config.colorWheelStrength > 0.01f
    if (!hasChanges) return null
    val androidMatrix = buildAndroidColorMatrix(config)
    return ColorFilter.colorMatrix(
      androidx.compose.ui.graphics.ColorMatrix(androidMatrix.array)
    )
  }

  fun autoEnhance(current: PhotoEditConfig): PhotoEditConfig =
    current.copy(
      exposure = 0.08f,
      contrast = 1.14f,
      highlights = -0.10f,
      shadows = 0.18f,
      vibrance = 0.22f,
      clarity = 0.16f,
      sharpness = max(current.sharpness, 0.24f),
    )

  fun renderEditedBitmap(source: Bitmap, config: PhotoEditConfig, maxOutputDimension: Int = 2048): Bitmap {
    val left = (config.cropLeft.coerceIn(0f, 0.95f) * source.width).roundToInt()
    val top = (config.cropTop.coerceIn(0f, 0.95f) * source.height).roundToInt()
    val right = (config.cropRight.coerceIn(config.cropLeft + 0.05f, 1f) * source.width).roundToInt()
    val bottom = (config.cropBottom.coerceIn(config.cropTop + 0.05f, 1f) * source.height).roundToInt()
    val cropW = max(1, right - left)
    val cropH = max(1, bottom - top)

    val cropped = Bitmap.createBitmap(source, left, top, cropW, cropH)

    val totalDegrees = (config.rotationQuarterTurns * 90f) + config.straightenDegrees
    val transformMatrix = Matrix()
    if (config.mirrorHorizontal) {
      transformMatrix.postScale(-1f, 1f, cropped.width / 2f, cropped.height / 2f)
    }
    if (totalDegrees != 0f) {
      transformMatrix.postRotate(totalDegrees)
    }
    val transformed =
      if (config.mirrorHorizontal || totalDegrees != 0f) {
        Bitmap.createBitmap(cropped, 0, 0, cropped.width, cropped.height, transformMatrix, true)
      } else {
        cropped
      }

    // Perspective warp if requested
    val perspectived =
      if (kotlin.math.abs(config.perspectiveX) > 0.01f || kotlin.math.abs(config.perspectiveY) > 0.01f) {
        val w = transformed.width.toFloat()
        val h = transformed.height.toFloat()
        val dx = w * config.perspectiveX.coerceIn(-0.22f, 0.22f)
        val dy = h * config.perspectiveY.coerceIn(-0.22f, 0.22f)
        val srcPts = floatArrayOf(0f, 0f, w, 0f, w, h, 0f, h)
        val dstPts =
          floatArrayOf(
            max(0f, dx), max(0f, dy),
            w - max(0f, -dx), max(0f, -dy),
            w - max(0f, dx), h - max(0f, -dy),
            max(0f, -dx), h - max(0f, dy),
          )
        val pMatrix = Matrix().apply { setPolyToPoly(srcPts, 0, dstPts, 0, 4) }
        val warped = Bitmap.createBitmap(transformed.width, transformed.height, Bitmap.Config.ARGB_8888)
        val c = Canvas(warped)
        c.drawBitmap(transformed, pMatrix, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        warped
      } else {
        transformed
      }

    val maxSide = max(perspectived.width, perspectived.height)
    val scale = if (maxSide > maxOutputDimension) maxOutputDimension.toFloat() / maxSide else 1f
    val targetW = max(1, (perspectived.width * scale).roundToInt())
    val targetH = max(1, (perspectived.height * scale).roundToInt())

    val output = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(output)
    val paint =
      Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
        colorFilter = ColorMatrixColorFilter(buildAndroidColorMatrix(config))
      }

    val dstRect = RectF(0f, 0f, targetW.toFloat(), targetH.toFloat())
    canvas.drawBitmap(perspectived, null, dstRect, paint)

    // Vignette & local radial lift
    if (config.localBrushBright > 0.02f) {
      val cx = targetW / 2f
      val cy = targetH / 2f
      val radius = max(targetW, targetH) * 0.55f
      val alpha = (config.localBrushBright.coerceIn(0f, 1f) * 95).roundToInt()
      val brushPaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
          shader =
            RadialGradient(
              cx,
              cy,
              radius,
              intArrayOf(Color.argb(alpha, 255, 250, 240), 0x00000000),
              floatArrayOf(0f, 1f),
              Shader.TileMode.CLAMP,
            )
        }
      canvas.drawRect(dstRect, brushPaint)
    }

    if (config.vignette > 0.01f) {
      val cx = targetW / 2f
      val cy = targetH / 2f
      val radius = max(targetW, targetH) * 0.72f
      val edgeAlpha = (config.vignette.coerceIn(0f, 1f) * 195).roundToInt()
      val vignettePaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
          shader =
            RadialGradient(
              cx,
              cy,
              radius,
              intArrayOf(0x00000000, 0x00000000, (edgeAlpha shl 24)),
              floatArrayOf(0f, 0.52f, 1f),
              Shader.TileMode.CLAMP,
            )
        }
      canvas.drawRect(dstRect, vignettePaint)
    }

    if (perspectived !== transformed) perspectived.recycle()
    if (transformed !== cropped) transformed.recycle()
    if (cropped !== source) cropped.recycle()

    var current = output

    // Tone curve / Grain / Background blur / Red-eye pass if needed
    if (
      kotlin.math.abs(config.toneCurveMid - 0.5f) > 0.02f ||
      config.grain > 0.02f ||
      config.backgroundBlur > 0.02f ||
      config.redEyeFix
    ) {
      current = applyPixelEnhancements(current, config)
    }

    // Noise reduction (soft blur) before sharpening
    if (config.noiseReduction > 0.06f) {
      current = applySoftNoiseReduction(current, config.noiseReduction.coerceIn(0f, 1f))
    }

    // Sharpen / Clarity
    val totalSharp = (config.sharpness + config.clarity * 0.45f).coerceIn(0f, 1.2f)
    if (totalSharp > 0.05f) {
      current = applyFastSharpen(current, totalSharp)
    }

    // Burn in photo overlay sticker or caption if authored in Photo Editor
    if (config.overlaySticker.isNotBlank() || config.overlayCaption.isNotBlank()) {
      val overlayCanvas = Canvas(current)
      if (config.overlaySticker.isNotBlank()) {
        val stPaint =
          Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = minOf(targetW, targetH) * 0.12f
            textAlign = Paint.Align.RIGHT
          }
        overlayCanvas.drawText(
          config.overlaySticker,
          targetW - targetW * 0.06f,
          targetH * 0.16f,
          stPaint,
        )
      }
      if (config.overlayCaption.isNotBlank()) {
        val pillH = minOf(targetW, targetH) * 0.09f
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(145, 25, 19, 16) }
        overlayCanvas.drawRect(0f, targetH - pillH * 1.4f, targetW.toFloat(), targetH.toFloat(), barPaint)
        val txtPaint =
          Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = pillH * 0.55f
            textAlign = Paint.Align.CENTER
          }
        overlayCanvas.drawText(config.overlayCaption, targetW / 2f, targetH - pillH * 0.48f, txtPaint)
      }
    }

    return current
  }

  private fun applyPixelEnhancements(src: Bitmap, config: PhotoEditConfig): Bitmap {
    val w = src.width
    val h = src.height
    val pixels = IntArray(w * h)
    src.getPixels(pixels, 0, w, 0, 0, w, h)
    val gamma = (1f + (0.5f - config.toneCurveMid).coerceIn(-0.4f, 0.4f) * 1.4f).coerceIn(0.45f, 1.8f)
    val lut = IntArray(256) { v ->
      ((v / 255f).pow(gamma) * 255f).roundToInt().coerceIn(0, 255)
    }
    val applyGamma = kotlin.math.abs(config.toneCurveMid - 0.5f) > 0.02f
    val grainStrength = (config.grain.coerceIn(0f, 1f) * 34f).roundToInt()
    val rand = Random(42)

    val out = IntArray(w * h)
    val cx = w / 2f
    val cy = h / 2f
    val maxDist = kotlin.math.hypot(cx.toDouble(), cy.toDouble()).toFloat().coerceAtLeast(1f)

    for (y in 0 until h) {
      val row = y * w
      for (x in 0 until w) {
        val idx = row + x
        val c = pixels[idx]
        var r = (c shr 16) and 0xFF
        var g = (c shr 8) and 0xFF
        var b = c and 0xFF
        val a = (c ushr 24) and 0xFF

        if (applyGamma) {
          r = lut[r]
          g = lut[g]
          b = lut[b]
        }

        if (config.redEyeFix && r > 90 && r > g * 1.75f && r > b * 1.75f) {
          val avg = (g + b) / 2
          r = (avg * 0.9f).roundToInt().coerceIn(0, 255)
        }

        if (config.backgroundBlur > 0.03f && x in 1 until w - 1 && y in 1 until h - 1) {
          val distNorm = kotlin.math.hypot((x - cx).toDouble(), (y - cy).toDouble()).toFloat() / maxDist
          val edgeWeight = ((distNorm - 0.35f) / 0.65f).coerceIn(0f, 1f) * config.backgroundBlur
          if (edgeWeight > 0.05f) {
            val n1 = pixels[idx - 1]
            val n2 = pixels[idx + 1]
            val n3 = pixels[idx - w]
            val n4 = pixels[idx + w]
            val rBlur = (((n1 shr 16) and 0xFF) + ((n2 shr 16) and 0xFF) + ((n3 shr 16) and 0xFF) + ((n4 shr 16) and 0xFF)) / 4
            val gBlur = (((n1 shr 8) and 0xFF) + ((n2 shr 8) and 0xFF) + ((n3 shr 8) and 0xFF) + ((n4 shr 8) and 0xFF)) / 4
            val bBlur = ((n1 and 0xFF) + (n2 and 0xFF) + (n3 and 0xFF) + (n4 and 0xFF)) / 4
            r = (r + (rBlur - r) * edgeWeight).roundToInt().coerceIn(0, 255)
            g = (g + (gBlur - g) * edgeWeight).roundToInt().coerceIn(0, 255)
            b = (b + (bBlur - b) * edgeWeight).roundToInt().coerceIn(0, 255)
          }
        }

        if (grainStrength > 0) {
          val noise = rand.nextInt(-grainStrength, grainStrength + 1)
          r = (r + noise).coerceIn(0, 255)
          g = (g + noise).coerceIn(0, 255)
          b = (b + noise).coerceIn(0, 255)
        }

        out[idx] = (a shl 24) or (r shl 16) or (g shl 8) or b
      }
    }
    val res = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    res.setPixels(out, 0, w, 0, 0, w, h)
    src.recycle()
    return res
  }

  private fun applySoftNoiseReduction(src: Bitmap, amount: Float): Bitmap {
    val w = src.width
    val h = src.height
    if (w < 3 || h < 3) return src
    val pixels = IntArray(w * h)
    val out = IntArray(w * h)
    src.getPixels(pixels, 0, w, 0, 0, w, h)
    System.arraycopy(pixels, 0, out, 0, pixels.size)
    val mix = amount * 0.5f
    for (y in 1 until h - 1) {
      val row = y * w
      for (x in 1 until w - 1) {
        val idx = row + x
        val c = pixels[idx]
        val top = pixels[idx - w]
        val bottom = pixels[idx + w]
        val left = pixels[idx - 1]
        val right = pixels[idx + 1]
        val rAvg = (((top shr 16) and 0xFF) + ((bottom shr 16) and 0xFF) + ((left shr 16) and 0xFF) + ((right shr 16) and 0xFF)) / 4f
        val gAvg = (((top shr 8) and 0xFF) + ((bottom shr 8) and 0xFF) + ((left shr 8) and 0xFF) + ((right shr 8) and 0xFF)) / 4f
        val bAvg = ((top and 0xFF) + (bottom and 0xFF) + (left and 0xFF) + (right and 0xFF)) / 4f
        val r = (((c shr 16) and 0xFF) * (1f - mix) + rAvg * mix).roundToInt().coerceIn(0, 255)
        val g = (((c shr 8) and 0xFF) * (1f - mix) + gAvg * mix).roundToInt().coerceIn(0, 255)
        val b = ((c and 0xFF) * (1f - mix) + bAvg * mix).roundToInt().coerceIn(0, 255)
        val a = (c ushr 24) and 0xFF
        out[idx] = (a shl 24) or (r shl 16) or (g shl 8) or b
      }
    }
    val smooth = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    smooth.setPixels(out, 0, w, 0, 0, w, h)
    src.recycle()
    return smooth
  }

  private fun applyFastSharpen(src: Bitmap, amount: Float): Bitmap {
    val w = src.width
    val h = src.height
    if (w < 3 || h < 3) return src
    val pixels = IntArray(w * h)
    val out = IntArray(w * h)
    src.getPixels(pixels, 0, w, 0, 0, w, h)
    System.arraycopy(pixels, 0, out, 0, pixels.size)
    val k = amount * 0.65f
    for (y in 1 until h - 1) {
      val rowOffset = y * w
      for (x in 1 until w - 1) {
        val idx = rowOffset + x
        val c = pixels[idx]
        val top = pixels[idx - w]
        val bottom = pixels[idx + w]
        val left = pixels[idx - 1]
        val right = pixels[idx + 1]

        val rAvg = (((top shr 16) and 0xFF) + ((bottom shr 16) and 0xFF) + ((left shr 16) and 0xFF) + ((right shr 16) and 0xFF)) / 4f
        val gAvg = (((top shr 8) and 0xFF) + ((bottom shr 8) and 0xFF) + ((left shr 8) and 0xFF) + ((right shr 8) and 0xFF)) / 4f
        val bAvg = ((top and 0xFF) + (bottom and 0xFF) + (left and 0xFF) + (right and 0xFF)) / 4f

        val r = (((c shr 16) and 0xFF) + (((c shr 16) and 0xFF) - rAvg) * k).roundToInt().coerceIn(0, 255)
        val g = (((c shr 8) and 0xFF) + (((c shr 8) and 0xFF) - gAvg) * k).roundToInt().coerceIn(0, 255)
        val b = ((c and 0xFF) + ((c and 0xFF) - bAvg) * k).roundToInt().coerceIn(0, 255)
        val a = (c ushr 24) and 0xFF
        out[idx] = (a shl 24) or (r shl 16) or (g shl 8) or b
      }
    }
    val sharpened = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    sharpened.setPixels(out, 0, w, 0, 0, w, h)
    src.recycle()
    return sharpened
  }
}
