package com.example.ui.components

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.rememberAsyncImagePainter
import com.example.domain.model.CoverDecorConfig
import com.example.domain.model.CoverStyle
import com.example.domain.model.EmbossStyle
import com.example.domain.model.TextFontStyle
import com.example.ui.theme.toFontFamily
import java.io.File
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun rememberGyroTilt(): Pair<Float, Float> {
  val context = LocalContext.current
  var tiltX by remember { mutableFloatStateOf(0.25f) }
  var tiltY by remember { mutableFloatStateOf(-0.20f) }

  DisposableEffect(context) {
    val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    val accel = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    val listener =
      object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
          val gx = (event.values.getOrNull(0) ?: 0f) / 9.81f
          val gy = (event.values.getOrNull(1) ?: 0f) / 9.81f
          tiltX = (tiltX * 0.85f + gx.coerceIn(-1f, 1f) * 0.15f)
          tiltY = (tiltY * 0.85f + gy.coerceIn(-1f, 1f) * 0.15f)
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
      }
    if (sensorManager != null && accel != null) {
      sensorManager.registerListener(listener, accel, SensorManager.SENSOR_DELAY_UI)
    }
    onDispose {
      sensorManager?.unregisterListener(listener)
    }
  }
  return tiltX to tiltY
}

@Composable
fun BookCoverView(
  title: String,
  subtitle: String,
  coverStyle: CoverStyle,
  coverColorHex: Long,
  embossStyle: EmbossStyle,
  titleFont: TextFontStyle,
  pageCount: Int,
  modifier: Modifier = Modifier,
  coverDecor: CoverDecorConfig = CoverDecorConfig(),
  coverPhotoFile: File? = null,
  showBookmarkRibbon: Boolean = coverDecor.hasRibbon,
  isReadOnly: Boolean = false,
  isLocked: Boolean = false,
  enableGyroSheen: Boolean = false,
) {
  val baseColor = Color(coverColorHex)
  val spineColor = coverDecor.spineColorHex?.let { Color(it) } ?: baseColor
  val isLightCover = baseColor.luminance() > 0.45f
  val fontFamily = titleFont.toFontFamily()
  val (tiltX, tiltY) = if (enableGyroSheen) rememberGyroTilt() else (0.25f to -0.2f)

  val titleColor =
    when (embossStyle) {
      EmbossStyle.DORADO -> Color(0xFFE6C674)
      EmbossStyle.PLATEADO -> Color(0xFFDDE2E8)
      EmbossStyle.RELIEVE -> if (isLightCover) Color(0xFF473A31) else Color(0xFFDFD5C6)
      EmbossStyle.TINTA_HUNDIDA -> if (isLightCover) Color(0xFF1D1511) else Color(0xFF140F0C)
      EmbossStyle.CLASICO -> if (isLightCover) Color(0xFF1F1814) else Color(0xFFFDF8F0)
    }

  val titleShadow =
    when (embossStyle) {
      EmbossStyle.DORADO, EmbossStyle.PLATEADO ->
        Shadow(color = Color.Black.copy(alpha = 0.58f), offset = Offset(1.2f, 2.2f), blurRadius = 4f)
      EmbossStyle.RELIEVE ->
        Shadow(
          color = if (isLightCover) Color.White.copy(alpha = 0.72f) else Color.Black.copy(alpha = 0.85f),
          offset = Offset(1.5f, 2.2f),
          blurRadius = 3f,
        )
      EmbossStyle.TINTA_HUNDIDA ->
        Shadow(
          color = Color.White.copy(alpha = if (isLightCover) 0.45f else 0.16f),
          offset = Offset(0f, 1.5f),
          blurRadius = 1.5f,
        )
      EmbossStyle.CLASICO -> null
    }

  val pageEdgeColor = Color(coverDecor.pageEdgeStyle.edgeColorHex)

  Box(
    modifier =
      modifier
        .aspectRatio(0.73f)
        .shadow(12.dp, RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp, topEnd = 10.dp, bottomEnd = 10.dp))
        .clip(RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp, topEnd = 10.dp, bottomEnd = 10.dp))
        .background(baseColor)
  ) {
    // Full-bleed background photo for TRANSPARENTE_FOTO
    if (coverStyle == CoverStyle.TRANSPARENTE_FOTO && coverPhotoFile != null && coverPhotoFile.exists()) {
      Image(
        painter = rememberAsyncImagePainter(coverPhotoFile),
        contentDescription = "Foto de portada",
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
      Box(
        modifier =
          Modifier.fillMaxSize().background(
            Brush.verticalGradient(
              listOf(
                Color.Black.copy(alpha = 0.25f),
                Color.Black.copy(alpha = 0.18f),
                Color.Black.copy(alpha = 0.52f),
              )
            )
          )
      )
    }

    // Procedural physical cover texture + bump sheen + decorations
    Canvas(modifier = Modifier.fillMaxSize()) {
      val w = size.width
      val h = size.height

      when (coverStyle) {
        CoverStyle.CUERO, CoverStyle.CUERO_MARRON, CoverStyle.CUERO_NEGRO, CoverStyle.CUERO_BURDEOS -> {
          var y = 6f
          var row = 0
          while (y < h) {
            var x = (row % 2) * 8f
            while (x < w) {
              val alpha = if (((x.toInt() * 13 + y.toInt() * 7) % 5) == 0) 0.08f else 0.03f
              drawCircle(
                color = Color.Black.copy(alpha = alpha),
                radius = 1.6f,
                center = Offset(x, y),
              )
              x += 12f
            }
            y += 11f
            row++
          }
          drawRoundRect(
            color = titleColor.copy(alpha = 0.44f),
            topLeft = Offset(w * 0.13f, h * 0.045f),
            size = Size(w * 0.81f, h * 0.91f),
            cornerRadius = CornerRadius(10f, 10f),
            style =
              Stroke(
                width = 2.0f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(9f, 6f), 0f),
              ),
          )
        }

        CoverStyle.TELA, CoverStyle.TELA_AZUL -> {
          val lineColor = if (isLightCover) Color.Black.copy(alpha = 0.06f) else Color.White.copy(alpha = 0.06f)
          var x = 0f
          while (x < w) {
            drawLine(lineColor, Offset(x, 0f), Offset(x, h), strokeWidth = 1f)
            x += 5f
          }
          var y = 0f
          while (y < h) {
            drawLine(lineColor, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
            y += 5f
          }
        }

        CoverStyle.TERCIOPELO_VERDE -> {
          drawRect(
            brush =
              Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = 0.14f), Color.Transparent, Color.Black.copy(alpha = 0.25f)),
                center = Offset(w * (0.5f + tiltX * 0.25f), h * (0.4f + tiltY * 0.2f)),
                radius = maxOf(w, h) * 0.85f,
              )
          )
        }

        CoverStyle.LINO, CoverStyle.LINO_BEIGE, CoverStyle.PAPEL_KRAFT -> {
          val slubColor = if (isLightCover) Color(0xFF6B5744).copy(alpha = 0.11f) else Color.White.copy(alpha = 0.08f)
          var y = 4f
          while (y < h) {
            drawLine(slubColor, Offset(0f, y), Offset(w, y), strokeWidth = 1.2f)
            y += 7f
          }
          var x = 4f
          while (x < w) {
            drawLine(slubColor.copy(alpha = 0.06f), Offset(x, 0f), Offset(x, h), strokeWidth = 1f)
            x += 9f
          }
        }

        CoverStyle.MADERA, CoverStyle.MADERA_CLARA, CoverStyle.MADERA_OSCURA -> {
          val grainColor = Color.Black.copy(alpha = 0.14f)
          for (i in 0..18) {
            val baseX = w * (i / 18f)
            var y = 0f
            var prev = Offset(baseX, 0f)
            while (y <= h) {
              val dx = sin((y / h) * 8f + i * 0.7f) * 6f
              val next = Offset(baseX + dx, y)
              drawLine(grainColor, prev, next, strokeWidth = 1.7f)
              prev = next
              y += 14f
            }
          }
        }

        CoverStyle.MARMOL_BLANCO -> {
          val veinColor = Color(0xFF8E8378).copy(alpha = 0.22f)
          val goldVein = Color(0xFFC8A24B).copy(alpha = 0.28f)
          for (v in 0..5) {
            val path = Path()
            val startX = w * (0.15f * v)
            path.moveTo(startX, 0f)
            path.cubicTo(startX + w * 0.22f, h * 0.3f, startX - w * 0.15f, h * 0.65f, startX + w * 0.12f, h)
            drawPath(path, if (v % 2 == 0) veinColor else goldVein, style = Stroke(width = 1.6f))
          }
        }

        CoverStyle.MINIMALISTA, CoverStyle.TAPA_BLANDA -> {
          drawRect(
            brush =
              Brush.verticalGradient(
                listOf(Color.White.copy(alpha = 0.08f), Color.Transparent, Color.Black.copy(alpha = 0.12f))
              )
          )
        }

        CoverStyle.TRANSPARENTE_FOTO -> {
          // Frosted specular sheen border
          drawRoundRect(
            color = Color.White.copy(alpha = 0.32f),
            topLeft = Offset(3f, 3f),
            size = Size(w - 6f, h - 6f),
            cornerRadius = CornerRadius(10f, 10f),
            style = Stroke(width = 2.5f),
          )
        }
      }

      // Dynamic gyroscope/ambient specular sheen across cover
      val sheenCenterX = w * (0.5f + tiltX * 0.45f)
      val sheenCenterY = h * (0.35f + tiltY * 0.35f)
      drawRect(
        brush =
          Brush.radialGradient(
            colors = listOf(Color.White.copy(alpha = 0.16f), Color.Transparent),
            center = Offset(sheenCenterX, sheenCenterY),
            radius = maxOf(w, h) * 0.72f,
          )
      )

      // Spine bar on left (possibly distinct color)
      val spineWidth = w * 0.115f
      if (coverDecor.spineColorHex != null) {
        drawRect(color = spineColor, topLeft = Offset.Zero, size = Size(spineWidth, h))
      }
      drawRect(
        brush =
          Brush.horizontalGradient(
            colors =
              listOf(
                Color.Black.copy(alpha = 0.38f),
                Color.White.copy(alpha = 0.14f),
                Color.Black.copy(alpha = 0.26f),
                Color.Transparent,
              ),
            startX = 0f,
            endX = spineWidth * 1.35f,
          ),
        size = Size(spineWidth * 1.35f, h),
      )
      drawLine(
        color = Color.Black.copy(alpha = 0.36f),
        start = Offset(spineWidth, 0f),
        end = Offset(spineWidth, h),
        strokeWidth = 2f,
      )

      // Page edges peeking on right (Natural / Gold / Crimson)
      drawRect(
        color = pageEdgeColor,
        topLeft = Offset(w - 5f, 6f),
        size = Size(5f, h - 12f),
      )

      // Decorative inner embossed frame
      if (coverDecor.hasFrame && coverStyle != CoverStyle.MINIMALISTA && coverStyle != CoverStyle.TAPA_BLANDA) {
        drawRect(
          color = titleColor.copy(alpha = 0.65f),
          topLeft = Offset(w * 0.17f, h * 0.09f),
          size = Size(w * 0.72f, h * 0.82f),
          style = Stroke(width = 1.6f),
        )
        drawRect(
          color = titleColor.copy(alpha = 0.32f),
          topLeft = Offset(w * 0.195f, h * 0.112f),
          size = Size(w * 0.67f, h * 0.776f),
          style = Stroke(width = 0.9f),
        )
      }

      // Metallic Brass/Silver Corner Protectors
      if (coverDecor.hasMetalCorners) {
        val cornerColor = if (embossStyle == EmbossStyle.PLATEADO) Color(0xFFD6DCE2) else Color(0xFFD4AE53)
        val cLen = w * 0.13f
        // Top-right
        val tr = Path().apply { moveTo(w - cLen, 0f); lineTo(w, 0f); lineTo(w, cLen); close() }
        // Bottom-right
        val br = Path().apply { moveTo(w - cLen, h); lineTo(w, h); lineTo(w, h - cLen); close() }
        drawPath(tr, cornerColor)
        drawPath(br, cornerColor)
        drawPath(tr, Color.Black.copy(alpha = 0.25f), style = Stroke(1f))
        drawPath(br, Color.Black.copy(alpha = 0.25f), style = Stroke(1f))
      }

      // Leather Strap Clasp + Metallic Buckle on right center
      if (coverDecor.hasStrapClasp) {
        val strapH = h * 0.11f
        val strapY = h * 0.445f
        val strapW = w * 0.20f
        drawRoundRect(
          color = spineColor.copy(alpha = 0.95f),
          topLeft = Offset(w - strapW, strapY),
          size = Size(strapW + 4f, strapH),
          cornerRadius = CornerRadius(8f, 8f),
        )
        val buckleColor = if (embossStyle == EmbossStyle.PLATEADO) Color(0xFFE0E5EC) else Color(0xFFDAB45A)
        drawRoundRect(
          color = buckleColor,
          topLeft = Offset(w - strapW * 0.72f, strapY + strapH * 0.18f),
          size = Size(strapW * 0.44f, strapH * 0.64f),
          cornerRadius = CornerRadius(4f, 4f),
          style = Stroke(width = 2.6f),
        )
      }

      // Wax Seal decoration at bottom-left/center of cover
      if (coverDecor.hasWaxSeal) {
        val sealCenter = Offset(w * 0.54f, h * 0.80f)
        val sealR = w * 0.068f
        drawCircle(color = Color(0xFF7D161E), radius = sealR * 1.12f, center = sealCenter)
        drawCircle(color = Color(0xFFA0202B), radius = sealR * 0.85f, center = sealCenter)
        drawCircle(
          color = Color(0xFF540D12),
          radius = sealR * 0.78f,
          center = sealCenter,
          style = Stroke(1.5f),
        )
      }
    }

    // Bookmark ribbon peeking at bottom-right
    if (showBookmarkRibbon) {
      Box(
        modifier =
          Modifier.align(Alignment.BottomEnd)
            .padding(end = 18.dp)
            .width(12.dp)
            .height(24.dp)
            .background(
              Color(coverDecor.bookmarkColorHex),
              RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp),
            )
      )
    }

    // Cover photo window (for non-transparent covers when a cover photo is picked)
    if (coverStyle != CoverStyle.TRANSPARENTE_FOTO && coverPhotoFile != null && coverPhotoFile.exists()) {
      Box(
        modifier =
          Modifier.align(Alignment.TopCenter)
            .padding(top = 28.dp, start = 24.dp, end = 16.dp)
            .fillMaxWidth(0.56f)
            .aspectRatio(1.25f)
            .shadow(4.dp, RoundedCornerShape(4.dp))
            .border(2.dp, titleColor.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
            .clip(RoundedCornerShape(4.dp))
      ) {
        Image(
          painter = rememberAsyncImagePainter(coverPhotoFile),
          contentDescription = "Ventana de foto de portada",
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
      }
    }

    // Embossed Title, Subtitle & Page Count
    Column(
      modifier =
        Modifier.fillMaxSize()
          .padding(start = 24.dp, end = 16.dp, top = 20.dp, bottom = 16.dp),
      verticalArrangement = Arrangement.SpaceBetween,
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (isReadOnly) {
          Text(
            text = "SOLO LECTURA",
            color = titleColor.copy(alpha = 0.85f),
            fontSize = 8.sp,
            letterSpacing = 1.4.sp,
            fontWeight = FontWeight.Bold,
          )
        } else {
          Spacer(Modifier.width(4.dp))
        }
        if (isLocked) {
          Icon(
            Icons.Default.Lock,
            contentDescription = "Álbum protegido",
            tint = titleColor.copy(alpha = 0.85f),
            modifier = Modifier.size(14.dp),
          )
        }
      }

      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier =
          Modifier.fillMaxWidth()
            .then(
              if (coverStyle != CoverStyle.TRANSPARENTE_FOTO && coverPhotoFile != null && coverPhotoFile.exists()) {
                Modifier.padding(top = 56.dp)
              } else {
                Modifier
              }
            ),
      ) {
        Text(
          text = title.ifBlank { "Sin título" },
          style =
            TextStyle(
              fontFamily = fontFamily,
              fontSize = 18.sp,
              fontWeight = FontWeight.SemiBold,
              color = titleColor,
              shadow = titleShadow,
              textAlign = TextAlign.Center,
              lineHeight = 22.sp,
            ),
          maxLines = 3,
          overflow = TextOverflow.Ellipsis,
        )
        if (subtitle.isNotBlank()) {
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = subtitle,
            style =
              TextStyle(
                fontFamily = fontFamily,
                fontSize = 11.sp,
                color = titleColor.copy(alpha = 0.84f),
                textAlign = TextAlign.Center,
              ),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      Text(
        text = "$pageCount pág.",
        color = titleColor.copy(alpha = 0.72f),
        fontSize = 10.sp,
        letterSpacing = 0.8.sp,
      )
    }
  }
}

/**
 * Interactive 3D rotatable closed-book preview that reveals spine, cover face, and gilded/colored edges.
 */
@Composable
fun Interactive3DBookPreview(
  title: String,
  subtitle: String,
  coverStyle: CoverStyle,
  coverColorHex: Long,
  embossStyle: EmbossStyle,
  titleFont: TextFontStyle,
  pageCount: Int,
  coverDecor: CoverDecorConfig,
  coverPhotoFile: File?,
  modifier: Modifier = Modifier,
) {
  var rotY by remember { mutableFloatStateOf(-14f) }
  var rotX by remember { mutableFloatStateOf(4f) }
  val density = LocalDensity.current.density
  val spineColor = Color(coverDecor.spineColorHex ?: coverColorHex)
  val edgeColor = Color(coverDecor.pageEdgeStyle.edgeColorHex)

  Box(
    contentAlignment = Alignment.Center,
    modifier =
      modifier
        .pointerInput(Unit) {
          detectDragGestures { change, dragAmount ->
            change.consume()
            rotY = (rotY + dragAmount.x * 0.45f).coerceIn(-62f, 62f)
            rotX = (rotX - dragAmount.y * 0.30f).coerceIn(-24f, 24f)
          }
        }
        .graphicsLayer {
          rotationY = rotY
          rotationX = rotX
          cameraDistance = 14f * density
        },
  ) {
    // 3D Spine thickness strip visible when rotated right (rotY > 0)
    if (rotY > 4f) {
      Box(
        modifier =
          Modifier.align(Alignment.CenterStart)
            .offset(x = (-10).dp)
            .width((abs(rotY) * 0.32f).coerceIn(8f, 24f).dp)
            .height(216.dp)
            .background(
              Brush.horizontalGradient(listOf(spineColor.copy(alpha = 0.7f), spineColor)),
              RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp),
            )
      )
    }
    // 3D Page block edge visible when rotated left (rotY < -4)
    if (rotY < -4f) {
      Box(
        modifier =
          Modifier.align(Alignment.CenterEnd)
            .offset(x = 8.dp)
            .width((abs(rotY) * 0.34f).coerceIn(8f, 22f).dp)
            .height(210.dp)
            .background(edgeColor, RoundedCornerShape(topEnd = 3.dp, bottomEnd = 3.dp))
            .border(1.dp, Color.Black.copy(alpha = 0.16f), RoundedCornerShape(topEnd = 3.dp, bottomEnd = 3.dp))
      )
    }

    BookCoverView(
      title = title,
      subtitle = subtitle,
      coverStyle = coverStyle,
      coverColorHex = coverColorHex,
      embossStyle = embossStyle,
      titleFont = titleFont,
      pageCount = pageCount,
      coverDecor = coverDecor,
      coverPhotoFile = coverPhotoFile,
      enableGyroSheen = true,
      modifier = Modifier.width(172.dp),
    )
  }
}

@Composable
fun BookSpineItem(
  title: String,
  coverColorHex: Long,
  embossStyle: EmbossStyle,
  titleFont: TextFontStyle,
  pageCount: Int = 0,
  isFavorite: Boolean = false,
  isLocked: Boolean = false,
  bookmarkColorHex: Long = 0xFF9E2228,
  modifier: Modifier = Modifier,
) {
  val baseColor = Color(coverColorHex)
  val isLight = baseColor.luminance() > 0.45f
  val textColor =
    when (embossStyle) {
      EmbossStyle.DORADO -> Color(0xFFE5C472)
      EmbossStyle.PLATEADO -> Color(0xFFDDE2E8)
      else -> if (isLight) Color(0xFF231B16) else Color(0xFFF6EFE5)
    }
  Box(
    modifier =
      modifier
        .width(48.dp)
        .fillMaxHeight()
        .shadow(8.dp, RoundedCornerShape(4.dp))
        .clip(RoundedCornerShape(4.dp))
        .background(
          Brush.horizontalGradient(
            listOf(
              baseColor.copy(alpha = 0.78f),
              baseColor,
              baseColor.copy(alpha = 0.68f),
            )
          )
        ),
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      // Top and bottom gold/ink spine bands
      drawLine(textColor.copy(alpha = 0.55f), Offset(4f, 18f), Offset(size.width - 4f, 18f), 2f)
      drawLine(textColor.copy(alpha = 0.55f), Offset(4f, 24f), Offset(size.width - 4f, 24f), 1f)
      drawLine(textColor.copy(alpha = 0.55f), Offset(4f, size.height - 22f), Offset(size.width - 4f, size.height - 22f), 2f)
      drawLine(textColor.copy(alpha = 0.55f), Offset(4f, size.height - 16f), Offset(size.width - 4f, size.height - 16f), 1f)
    }

    // Top tiny star/lock badge on spine
    if (isFavorite || isLocked) {
      Box(
        modifier =
          Modifier.align(Alignment.TopCenter)
            .padding(top = 6.dp)
            .size(8.dp)
            .clip(CircleShape)
            .background(if (isFavorite) Color(0xFFD8B258) else textColor.copy(alpha = 0.8f))
      )
    }

    // Vertical spine title rotated 90 degrees for true bookshelf feel
    Text(
      text = title,
      color = textColor,
      fontFamily = titleFont.toFontFamily(),
      fontSize = 11.sp,
      fontWeight = FontWeight.SemiBold,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.graphicsLayer { rotationZ = -90f }.width(120.dp),
      textAlign = TextAlign.Center,
    )

    // Bottom tiny ribbon & page count pill
    Box(
      modifier =
        Modifier.align(Alignment.BottomCenter)
          .padding(bottom = 26.dp)
          .background(Color.Black.copy(alpha = 0.25f), RoundedCornerShape(4.dp))
          .padding(horizontal = 4.dp, vertical = 1.dp)
    ) {
      Text(
        text = "${pageCount}p",
        color = textColor.copy(alpha = 0.9f),
        fontSize = 8.sp,
      )
    }

    Box(
      modifier =
        Modifier.align(Alignment.BottomCenter)
          .width(8.dp)
          .height(10.dp)
          .background(Color(bookmarkColorHex), RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp))
    )
  }
}
