package com.example.editor

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.Rotate90DegreesCw
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.CropAspectPreset
import com.example.domain.model.FilterCollection
import com.example.domain.model.PhotoEditConfig
import com.example.domain.model.PhotoFilter
import com.example.domain.model.PhotoFrame
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

val StudioGold = Color(0xFFC8A24B)
val StudioCream = Color(0xFFF6ECDD)
val StudioMuted = Color(0xFFB5A799)
val StudioCard = Color(0xFF26201D)

@Composable
fun StudioAdjustmentsPanel(
  config: PhotoEditConfig,
  onUpdate: ((PhotoEditConfig) -> PhotoEditConfig) -> Unit,
) {
  Column(
    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 10.dp),
    verticalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    Text("Luz y tono", color = StudioGold, fontSize = 12.sp)
    StudioSlider("Exposición", config.exposure, -1f..1f) { v -> onUpdate { it.copy(exposure = v) } }
    StudioSlider("Brillo", config.brightness, -0.8f..0.8f) { v -> onUpdate { it.copy(brightness = v) } }
    StudioSlider("Contraste", config.contrast, 0.5f..1.8f) { v -> onUpdate { it.copy(contrast = v) } }
    StudioSlider("Altas luces", config.highlights, -1f..1f) { v -> onUpdate { it.copy(highlights = v) } }
    StudioSlider("Sombras", config.shadows, -1f..1f) { v -> onUpdate { it.copy(shadows = v) } }
    StudioSlider("Blancos", config.whites, -1f..1f) { v -> onUpdate { it.copy(whites = v) } }
    StudioSlider("Negros", config.blacks, -1f..1f) { v -> onUpdate { it.copy(blacks = v) } }

    Spacer(Modifier.height(6.dp))
    Text("Color y calidez", color = StudioGold, fontSize = 12.sp)
    StudioSlider("Saturación", config.saturation, 0f..2f) { v -> onUpdate { it.copy(saturation = v) } }
    StudioSlider("Intensidad", config.vibrance, -1f..1f) { v -> onUpdate { it.copy(vibrance = v) } }
    StudioSlider("Calidez", config.warmth, -1f..1f) { v -> onUpdate { it.copy(warmth = v) } }
    StudioSlider("Matiz", config.tint, -1f..1f) { v -> onUpdate { it.copy(tint = v) } }

    Spacer(Modifier.height(6.dp))
    Text("Detalle y atmósfera", color = StudioGold, fontSize = 12.sp)
    StudioSlider("Nitidez", config.sharpness, 0f..1f) { v -> onUpdate { it.copy(sharpness = v) } }
    StudioSlider("Claridad", config.clarity, -0.5f..1f) { v -> onUpdate { it.copy(clarity = v) } }
    StudioSlider("Grano cine", config.grain, 0f..1f) { v -> onUpdate { it.copy(grain = v) } }
    StudioSlider("Viñeteado", config.vignette, 0f..1f) { v -> onUpdate { it.copy(vignette = v) } }
    StudioSlider("Red. ruido", config.noiseReduction, 0f..1f) { v -> onUpdate { it.copy(noiseReduction = v) } }
  }
}

@Composable
private fun StudioSlider(
  label: String,
  value: Float,
  range: ClosedFloatingPointRange<Float>,
  onValueChange: (Float) -> Unit,
) {
  Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
    Text(label, color = StudioCream, fontSize = 13.sp, modifier = Modifier.width(96.dp))
    Slider(
      value = value,
      onValueChange = onValueChange,
      valueRange = range,
      colors =
        SliderDefaults.colors(
          thumbColor = StudioGold,
          activeTrackColor = StudioGold,
          inactiveTrackColor = Color(0xFF423833),
        ),
      modifier = Modifier.weight(1f),
    )
  }
}

@Composable
fun StudioCurveAndWheelPanel(
  config: PhotoEditConfig,
  onUpdate: ((PhotoEditConfig) -> PhotoEditConfig) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxSize().padding(14.dp),
    horizontalArrangement = Arrangement.spacedBy(16.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    // Interactive Tone Curve Box
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      modifier = Modifier.weight(1f),
    ) {
      Text(
        "Curva tonal (${(config.toneCurveMid * 100).roundToInt()}%)",
        color = StudioCream,
        fontSize = 12.sp,
      )
      Spacer(Modifier.height(6.dp))
      Canvas(
        modifier =
          Modifier.size(145.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF1F1916))
            .border(1.dp, Color(0xFF4A3E37), RoundedCornerShape(10.dp))
            .pointerInput(Unit) {
              detectDragGestures { change, _ ->
                change.consume()
                val nextMid = (1f - (change.position.y / size.height)).coerceIn(0.1f, 0.9f)
                onUpdate { it.copy(toneCurveMid = nextMid) }
              }
            }
      ) {
        val w = size.width
        val h = size.height
        // Grid lines
        for (i in 1..3) {
          drawLine(Color.White.copy(alpha = 0.08f), Offset(w * i / 4f, 0f), Offset(w * i / 4f, h), 1f)
          drawLine(Color.White.copy(alpha = 0.08f), Offset(0f, h * i / 4f), Offset(w, h * i / 4f), 1f)
        }
        drawLine(Color.White.copy(alpha = 0.20f), Offset(0f, h), Offset(w, 0f), 1.5f)
        val midY = (1f - config.toneCurveMid) * h
        val path =
          Path().apply {
            moveTo(0f, h)
            quadraticTo(w * 0.5f, midY * 2f - h * 0.5f, w, 0f)
          }
        drawPath(path, StudioGold, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
        drawCircle(StudioCream, radius = 6.dp.toPx(), center = Offset(w * 0.5f, midY))
      }
    }

    // Interactive Color Wheel
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      modifier = Modifier.weight(1f),
    ) {
      Text(
        "Rueda de color (${(config.colorWheelStrength * 100).roundToInt()}%)",
        color = StudioCream,
        fontSize = 12.sp,
      )
      Spacer(Modifier.height(6.dp))
      Canvas(
        modifier =
          Modifier.size(145.dp)
            .pointerInput(Unit) {
              detectTapGestures { pos ->
                val cx = size.width / 2f
                val cy = size.height / 2f
                val dx = pos.x - cx
                val dy = pos.y - cy
                val maxR = minOf(cx, cy).coerceAtLeast(1f)
                val dist = (hypot(dx, dy) / maxR).coerceIn(0f, 1f)
                val deg = ((atan2(dy, dx) * 180.0 / PI).toFloat() + 360f) % 360f
                onUpdate { it.copy(colorWheelHue = deg, colorWheelStrength = dist) }
              }
            }
            .pointerInput(Unit) {
              detectDragGestures { change, _ ->
                change.consume()
                val cx = size.width / 2f
                val cy = size.height / 2f
                val dx = change.position.x - cx
                val dy = change.position.y - cy
                val maxR = minOf(cx, cy).coerceAtLeast(1f)
                val dist = (hypot(dx, dy) / maxR).coerceIn(0f, 1f)
                val deg = ((atan2(dy, dx) * 180.0 / PI).toFloat() + 360f) % 360f
                onUpdate { it.copy(colorWheelHue = deg, colorWheelStrength = dist) }
              }
            }
      ) {
        val r = size.minDimension / 2f - 4.dp.toPx()
        val center = Offset(size.width / 2f, size.height / 2f)
        drawCircle(
          brush =
            Brush.sweepGradient(
              listOf(
                Color.Red,
                Color.Yellow,
                Color.Green,
                Color.Cyan,
                Color.Blue,
                Color.Magenta,
                Color.Red,
              ),
              center = center,
            ),
          radius = r,
          center = center,
          alpha = 0.78f,
        )
        drawCircle(
          brush = Brush.radialGradient(listOf(Color.White.copy(alpha = 0.85f), Color.Transparent), center, r),
          radius = r,
          center = center,
        )
        drawCircle(Color(0xFF4A3E37), radius = r, center = center, style = Stroke(2.dp.toPx()))
        val rad = config.colorWheelHue * (PI / 180.0)
        val dotR = r * config.colorWheelStrength.coerceIn(0f, 1f)
        val dot = Offset(center.x + (cos(rad) * dotR).toFloat(), center.y + (sin(rad) * dotR).toFloat())
        drawCircle(Color.White, radius = 7.dp.toPx(), center = dot)
        drawCircle(Color.Black, radius = 7.dp.toPx(), center = dot, style = Stroke(2.dp.toPx()))
      }
    }
  }
}

@Composable
fun StudioFiltersPanel(
  previewBitmap: Bitmap?,
  selectedFilter: PhotoFilter,
  filterIntensity: Float,
  onSelectFilter: (PhotoFilter) -> Unit,
  onIntensityChange: (Float) -> Unit,
) {
  var activeCollection by remember(selectedFilter) { mutableStateOf(selectedFilter.collection) }
  val filtersInCollection =
    remember(activeCollection) { PhotoFilter.entries.filter { it.collection == activeCollection } }

  Column(modifier = Modifier.fillMaxSize().padding(vertical = 8.dp)) {
    LazyRow(
      contentPadding = PaddingValues(horizontal = 14.dp),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      items(FilterCollection.entries) { col ->
        FilterChip(
          selected = activeCollection == col,
          onClick = { activeCollection = col },
          label = { Text(col.labelEs, fontSize = 12.sp) },
          colors =
            FilterChipDefaults.filterChipColors(
              selectedContainerColor = StudioGold,
              selectedLabelColor = Color(0xFF1A1412),
              labelColor = StudioCream,
            ),
        )
      }
    }

    LazyRow(
      contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.weight(1f),
    ) {
      items(filtersInCollection, key = { it.name }) { filter ->
        val isSelected = selectedFilter == filter
        val thumbFilter =
          remember(filter) { PhotoFilterEngine.buildComposeColorFilter(PhotoEditConfig(filter = filter)) }
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          modifier = Modifier.clickable { onSelectFilter(filter) },
        ) {
          Box(
            modifier =
              Modifier.size(72.dp)
                .clip(RoundedCornerShape(10.dp))
                .border(
                  width = if (isSelected) 2.dp else 1.dp,
                  color = if (isSelected) StudioGold else Color(0xFF453A34),
                  shape = RoundedCornerShape(10.dp),
                )
          ) {
            if (previewBitmap != null) {
              Image(
                bitmap = previewBitmap.asImageBitmap(),
                contentDescription = filter.labelEs,
                contentScale = ContentScale.Crop,
                colorFilter = thumbFilter,
                modifier = Modifier.fillMaxSize(),
              )
            }
          }
          Spacer(Modifier.height(4.dp))
          Text(
            text = filter.labelEs,
            fontSize = 11.sp,
            color = if (isSelected) StudioGold else StudioCream,
          )
        }
      }
    }

    if (selectedFilter != PhotoFilter.NONE) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
      ) {
        Text("Intensidad ${(filterIntensity * 100).roundToInt()}%", color = StudioCream, fontSize = 12.sp)
        Spacer(Modifier.width(10.dp))
        Slider(
          value = filterIntensity,
          onValueChange = onIntensityChange,
          valueRange = 0f..1f,
          colors = SliderDefaults.colors(thumbColor = StudioGold, activeTrackColor = StudioGold),
          modifier = Modifier.weight(1f),
        )
      }
    }
  }
}

@Composable
fun StudioCropAndGeometryPanel(
  config: PhotoEditConfig,
  onSelectAspect: (CropAspectPreset) -> Unit,
  onRotate90: () -> Unit,
  onToggleMirror: () -> Unit,
  onUpdate: ((PhotoEditConfig) -> PhotoEditConfig) -> Unit,
) {
  Column(
    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
      Button(
        onClick = onRotate90,
        colors = ButtonDefaults.buttonColors(containerColor = StudioCard, contentColor = StudioCream),
        modifier = Modifier.weight(1f),
      ) {
        Icon(Icons.Default.Rotate90DegreesCw, null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text("Rotar 90°")
      }
      OutlinedButton(
        onClick = onToggleMirror,
        border = BorderStroke(1.dp, if (config.mirrorHorizontal) StudioGold else Color(0xFF4A3E37)),
        modifier = Modifier.weight(1f),
      ) {
        Icon(Icons.Default.Flip, null, tint = StudioCream, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text("Espejo", color = StudioCream)
      }
    }
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      items(CropAspectPreset.entries) { preset ->
        FilterChip(
          selected = config.aspectPreset == preset,
          onClick = { onSelectAspect(preset) },
          label = { Text(preset.label) },
          colors =
            FilterChipDefaults.filterChipColors(
              selectedContainerColor = StudioGold,
              selectedLabelColor = Color(0xFF1A1412),
              labelColor = StudioCream,
            ),
        )
      }
    }
    StudioSlider("Enderezar (${config.straightenDegrees.roundToInt()}°)", config.straightenDegrees, -15f..15f) { v ->
      onUpdate { it.copy(straightenDegrees = v) }
    }
    StudioSlider("Persp. Horiz.", config.perspectiveX, -0.22f..0.22f) { v ->
      onUpdate { it.copy(perspectiveX = v) }
    }
    StudioSlider("Persp. Vert.", config.perspectiveY, -0.22f..0.22f) { v ->
      onUpdate { it.copy(perspectiveY = v) }
    }
  }
}

@Composable
fun StudioLocalAndFramesPanel(
  config: PhotoEditConfig,
  onSelectFrame: (PhotoFrame) -> Unit,
  onUpdate: ((PhotoEditConfig) -> PhotoEditConfig) -> Unit,
) {
  Column(
    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Text("Marcos (${PhotoFrame.entries.size})", color = StudioGold, fontSize = 12.sp)
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      items(PhotoFrame.entries) { frame ->
        val isSelected = config.frame == frame
        Surface(
          onClick = { onSelectFrame(frame) },
          color = if (isSelected) StudioGold.copy(alpha = 0.20f) else StudioCard,
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, if (isSelected) StudioGold else Color(0xFF453A34)),
        ) {
          Column(
            modifier = Modifier.padding(10.dp).width(72.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Box(
              modifier =
                Modifier.size(34.dp)
                  .then(if (frame == PhotoFrame.SHADOW || frame == PhotoFrame.POLAROID) Modifier.shadow(4.dp) else Modifier)
                  .background(
                    when (frame) {
                      PhotoFrame.WOOD -> Color(0xFF6B4226)
                      PhotoFrame.GOLD -> StudioGold
                      PhotoFrame.FILM_35MM -> Color.Black
                      else -> Color.White
                    },
                    if (frame == PhotoFrame.ROUND || frame == PhotoFrame.OVAL) CircleShape else RoundedCornerShape(3.dp),
                  )
                  .padding(4.dp)
                  .background(
                    Color(0xFF8C6B53),
                    if (frame == PhotoFrame.ROUND || frame == PhotoFrame.OVAL) CircleShape else RoundedCornerShape(2.dp),
                  )
            )
            Text(frame.labelEs, color = StudioCream, fontSize = 11.sp, maxLines = 1)
          }
        }
      }
    }

    Text("Herramientas locales", color = StudioGold, fontSize = 12.sp)
    StudioSlider("Desenfoque", config.backgroundBlur, 0f..1f) { v -> onUpdate { it.copy(backgroundBlur = v) } }
    StudioSlider("Iluminar rostro", config.localBrushBright, 0f..1f) { v -> onUpdate { it.copy(localBrushBright = v) } }
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text("Corregir ojos rojos", color = StudioCream, fontSize = 13.sp)
      Switch(checked = config.redEyeFix, onCheckedChange = { v -> onUpdate { it.copy(redEyeFix = v) } })
    }

    Text("Texto y sello sobre la foto", color = StudioGold, fontSize = 12.sp)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
      OutlinedTextField(
        value = config.overlayCaption,
        onValueChange = { txt -> onUpdate { it.copy(overlayCaption = txt.take(40)) } },
        label = { Text("Texto corto") },
        singleLine = true,
        colors =
          OutlinedTextFieldDefaults.colors(
            focusedTextColor = StudioCream,
            unfocusedTextColor = StudioCream,
            focusedBorderColor = StudioGold,
            unfocusedBorderColor = Color(0xFF4A3E37),
          ),
        modifier = Modifier.weight(1f),
      )
      OutlinedTextField(
        value = config.overlaySticker,
        onValueChange = { st -> onUpdate { it.copy(overlaySticker = st.take(4)) } },
        label = { Text("Sello") },
        singleLine = true,
        colors =
          OutlinedTextFieldDefaults.colors(
            focusedTextColor = StudioCream,
            unfocusedTextColor = StudioCream,
            focusedBorderColor = StudioGold,
            unfocusedBorderColor = Color(0xFF4A3E37),
          ),
        modifier = Modifier.width(88.dp),
      )
    }
  }
}
