package com.example.editor

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.FilterVintage
import androidx.compose.material.icons.filled.FlipToFront
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.PhotoEditConfig
import com.example.domain.model.PhotoFrame
import kotlin.math.abs

private val StudioBg = Color(0xFF141110)
private val StudioPanelBg = Color(0xFF1D1816)

private val StudioHeartShape: Shape = GenericShape { sz, _ ->
  val w = sz.width
  val h = sz.height
  moveTo(w * 0.5f, h * 0.90f)
  cubicTo(w * 0.06f, h * 0.62f, 0f, h * 0.24f, w * 0.27f, h * 0.14f)
  cubicTo(w * 0.42f, h * 0.08f, w * 0.5f, h * 0.24f, w * 0.5f, h * 0.28f)
  cubicTo(w * 0.5f, h * 0.24f, w * 0.58f, h * 0.08f, w * 0.73f, h * 0.14f)
  cubicTo(w, h * 0.24f, w * 0.94f, h * 0.62f, w * 0.5f, h * 0.90f)
  close()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoEditorScreen(
  onNavigateBack: () -> Unit,
  viewModel: PhotoEditorViewModel = hiltViewModel(),
) {
  val config by viewModel.config.collectAsStateWithLifecycle()
  val previewBitmap by viewModel.previewBitmap.collectAsStateWithLifecycle()
  val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
  val hasCopied by viewModel.hasCopiedAdjustments.collectAsStateWithLifecycle()

  var selectedTab by remember { mutableIntStateOf(0) } // 0=Luz, 1=Curva, 2=Filtros, 3=Recorte, 4=Marcos
  var isHoldingBefore by remember { mutableStateOf(false) }

  val liveColorFilter =
    remember(config, isHoldingBefore) {
      if (isHoldingBefore) null else PhotoFilterEngine.buildComposeColorFilter(config)
    }

  Scaffold(
    containerColor = StudioBg,
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    topBar = {
      TopAppBar(
        colors =
          TopAppBarDefaults.topAppBarColors(
            containerColor = StudioPanelBg,
            titleContentColor = StudioCream,
            navigationIconContentColor = StudioCream,
            actionIconContentColor = StudioCream,
          ),
        navigationIcon = {
          IconButton(onClick = onNavigateBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Cancelar edición")
          }
        },
        title = { Text("Estudio", fontSize = 18.sp, fontWeight = FontWeight.SemiBold) },
        actions = {
          IconButton(
            onClick = viewModel::autoEnhance,
            modifier = Modifier.testTag("auto_enhance_button"),
          ) {
            Icon(Icons.Default.AutoFixHigh, contentDescription = "Mejora automática", tint = StudioGold)
          }
          IconButton(onClick = viewModel::copyAdjustments, modifier = Modifier.testTag("copy_adjustments_button")) {
            Icon(Icons.Default.ContentCopy, contentDescription = "Copiar ajustes")
          }
          IconButton(
            onClick = viewModel::pasteAdjustments,
            enabled = hasCopied,
            modifier = Modifier.testTag("paste_adjustments_button"),
          ) {
            Icon(
              Icons.Default.ContentPaste,
              contentDescription = "Pegar ajustes",
              tint = if (hasCopied) StudioGold else StudioMuted.copy(alpha = 0.35f),
            )
          }
          TextButton(
            onClick = viewModel::revertToOriginal,
            enabled = config.isEdited && !isSaving,
            modifier = Modifier.testTag("revert_photo_button"),
          ) {
            Icon(Icons.Default.Restore, null, tint = StudioCream, modifier = Modifier.size(18.dp))
          }
          IconButton(
            onClick = { viewModel.saveChanges(onNavigateBack) },
            enabled = !isSaving,
            modifier = Modifier.testTag("save_photo_edits_button"),
          ) {
            if (isSaving) {
              CircularProgressIndicator(color = StudioGold, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
            } else {
              Icon(Icons.Default.Check, contentDescription = "Guardar cambios", tint = StudioGold)
            }
          }
        },
      )
    },
  ) { innerPadding ->
    Column(
      modifier =
        Modifier.fillMaxSize()
          .padding(innerPadding)
          .navigationBarsPadding()
          .background(StudioBg),
    ) {
      // Live Preview Area with Hold-to-Compare Before/After
      Box(
        modifier =
          Modifier.weight(1f)
            .fillMaxWidth()
            .background(StudioBg)
            .padding(18.dp)
            .pointerInput(selectedTab) {
              if (selectedTab != 3) {
                detectTapGestures(
                  onPress = {
                    isHoldingBefore = true
                    tryAwaitRelease()
                    isHoldingBefore = false
                  }
                )
              }
            },
        contentAlignment = Alignment.Center,
      ) {
        val bmp = previewBitmap
        if (bmp != null) {
          val frame = if (isHoldingBefore) PhotoFrame.NONE else config.frame
          val framePad =
            when (frame) {
              PhotoFrame.NONE, PhotoFrame.SHADOW, PhotoFrame.ROUND, PhotoFrame.OVAL, PhotoFrame.HEART -> 0.dp
              PhotoFrame.THIN -> 4.dp
              PhotoFrame.THICK, PhotoFrame.WOOD, PhotoFrame.GOLD -> 10.dp
              PhotoFrame.POLAROID -> 10.dp
              PhotoFrame.FILM_35MM -> 12.dp
            }
          val bottomPad = if (frame == PhotoFrame.POLAROID) 28.dp else framePad
          val frameBg =
            when (frame) {
              PhotoFrame.WOOD -> Color(0xFF6B4226)
              PhotoFrame.GOLD -> StudioGold
              PhotoFrame.FILM_35MM -> Color.Black
              else -> Color.White
            }
          val clipShape: Shape =
            when (frame) {
              PhotoFrame.ROUND -> CircleShape
              PhotoFrame.OVAL -> GenericShape { sz, _ -> addOval(Rect(0f, 0f, sz.width, sz.height)) }
              PhotoFrame.HEART -> StudioHeartShape
              else -> RoundedCornerShape(3.dp)
            }

          BoxWithConstraints(
            modifier =
              Modifier.then(
                  if (frame == PhotoFrame.SHADOW || frame == PhotoFrame.POLAROID || frame == PhotoFrame.WOOD || frame == PhotoFrame.GOLD) {
                    Modifier.shadow(14.dp, clipShape)
                  } else {
                    Modifier
                  }
                )
                .background(if (framePad > 0.dp || bottomPad > 0.dp) frameBg else Color.Transparent, clipShape)
                .padding(start = framePad, top = framePad, end = framePad, bottom = bottomPad)
                .clip(clipShape),
            contentAlignment = Alignment.Center,
          ) {
            Box(modifier = Modifier.fillMaxSize().clipToBounds(), contentAlignment = Alignment.Center) {
              Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = "Vista previa de foto",
                contentScale = ContentScale.Fit,
                colorFilter = liveColorFilter,
                modifier =
                  Modifier.fillMaxSize().graphicsLayer {
                    if (!isHoldingBefore) {
                      rotationZ = (config.rotationQuarterTurns * 90f) + config.straightenDegrees
                      if (config.mirrorHorizontal) scaleX = -1f
                      rotationY = config.perspectiveX * 40f
                      rotationX = config.perspectiveY * 40f
                    }
                  },
              )

              if (!isHoldingBefore && config.localBrushBright > 0.02f) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                  drawRect(
                    brush =
                      Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = config.localBrushBright * 0.25f), Color.Transparent),
                        center = Offset(size.width / 2f, size.height / 2f),
                        radius = maxOf(size.width, size.height) * 0.55f,
                      )
                  )
                }
              }

              if (!isHoldingBefore && config.vignette > 0.01f) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                  drawRect(
                    brush =
                      Brush.radialGradient(
                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = config.vignette * 0.78f)),
                        center = Offset(size.width / 2f, size.height / 2f),
                        radius = maxOf(size.width, size.height) * 0.7f,
                      )
                  )
                }
              }

              if (!isHoldingBefore && config.overlaySticker.isNotBlank()) {
                Text(
                  text = config.overlaySticker,
                  fontSize = 30.sp,
                  modifier = Modifier.align(Alignment.TopEnd).padding(16.dp),
                )
              }

              if (!isHoldingBefore && config.overlayCaption.isNotBlank()) {
                Box(
                  modifier =
                    Modifier.align(Alignment.BottomCenter)
                      .fillMaxWidth()
                      .background(Color.Black.copy(alpha = 0.55f))
                      .padding(vertical = 6.dp, horizontal = 12.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(config.overlayCaption, color = Color.White, fontSize = 13.sp)
                }
              }

              if (selectedTab == 3) {
                CropOverlayBox(
                  config = config,
                  onCropChanged = { l, t, r, b ->
                    viewModel.updateConfig {
                      it.copy(cropLeft = l, cropTop = t, cropRight = r, cropBottom = b)
                    }
                  },
                )
              }
            }
          }

          Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color.Black.copy(alpha = 0.62f),
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp),
          ) {
            Text(
              text =
                if (isHoldingBefore) "ORIGINAL (sin editar)"
                else "Mantén pulsado para comparar antes / después",
              color = if (isHoldingBefore) StudioGold else StudioCream.copy(alpha = 0.85f),
              fontSize = 11.sp,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
          }
        } else {
          CircularProgressIndicator(color = StudioGold)
        }
      }

      // Studio Tabs
      ScrollableTabRow(
        selectedTabIndex = selectedTab,
        containerColor = StudioPanelBg,
        contentColor = StudioGold,
        edgePadding = 8.dp,
      ) {
        Tab(
          selected = selectedTab == 0,
          onClick = { selectedTab = 0 },
          text = { Text("Luz y Color", color = if (selectedTab == 0) StudioGold else StudioCream) },
          icon = { Icon(Icons.Default.Tune, null, modifier = Modifier.size(18.dp)) },
        )
        Tab(
          selected = selectedTab == 1,
          onClick = { selectedTab = 1 },
          text = { Text("Curva y Rueda", color = if (selectedTab == 1) StudioGold else StudioCream) },
          icon = { Icon(Icons.Default.ShowChart, null, modifier = Modifier.size(18.dp)) },
        )
        Tab(
          selected = selectedTab == 2,
          onClick = { selectedTab = 2 },
          text = { Text("Filtros (34)", color = if (selectedTab == 2) StudioGold else StudioCream) },
          icon = { Icon(Icons.Default.FilterVintage, null, modifier = Modifier.size(18.dp)) },
        )
        Tab(
          selected = selectedTab == 3,
          onClick = { selectedTab = 3 },
          text = { Text("Recorte", color = if (selectedTab == 3) StudioGold else StudioCream) },
          icon = { Icon(Icons.Default.Crop, null, modifier = Modifier.size(18.dp)) },
        )
        Tab(
          selected = selectedTab == 4,
          onClick = { selectedTab = 4 },
          text = { Text("Local y Marcos", color = if (selectedTab == 4) StudioGold else StudioCream) },
          icon = { Icon(Icons.Default.FlipToFront, null, modifier = Modifier.size(18.dp)) },
        )
      }

      // Studio Controls Panel
      Surface(
        color = StudioPanelBg,
        modifier = Modifier.fillMaxWidth().height(255.dp),
      ) {
        when (selectedTab) {
          0 -> StudioAdjustmentsPanel(config = config, onUpdate = viewModel::updateConfig)
          1 -> StudioCurveAndWheelPanel(config = config, onUpdate = viewModel::updateConfig)
          2 -> StudioFiltersPanel(
            previewBitmap = previewBitmap,
            selectedFilter = config.filter,
            filterIntensity = config.filterIntensity,
            onSelectFilter = viewModel::setFilter,
            onIntensityChange = viewModel::setFilterIntensity,
          )
          3 -> StudioCropAndGeometryPanel(
            config = config,
            onSelectAspect = viewModel::applyAspectPreset,
            onRotate90 = viewModel::rotate90,
            onToggleMirror = viewModel::toggleMirror,
            onUpdate = viewModel::updateConfig,
          )
          4 -> StudioLocalAndFramesPanel(
            config = config,
            onSelectFrame = viewModel::setFrame,
            onUpdate = viewModel::updateConfig,
          )
        }
      }
    }
  }
}

@Composable
private fun CropOverlayBox(
  config: PhotoEditConfig,
  onCropChanged: (Float, Float, Float, Float) -> Unit,
) {
  Canvas(
    modifier =
      Modifier.fillMaxSize().pointerInput(config.cropLeft, config.cropTop, config.cropRight, config.cropBottom) {
        detectDragGestures { change, dragAmount ->
          change.consume()
          val w = size.width.toFloat().coerceAtLeast(1f)
          val h = size.height.toFloat().coerceAtLeast(1f)
          val dx = dragAmount.x / w
          val dy = dragAmount.y / h
          val pos = change.position
          val cx = pos.x / w
          val cy = pos.y / h

          val distLeft = abs(cx - config.cropLeft)
          val distRight = abs(cx - config.cropRight)
          val distTop = abs(cy - config.cropTop)
          val distBottom = abs(cy - config.cropBottom)

          var l = config.cropLeft
          var t = config.cropTop
          var r = config.cropRight
          var b = config.cropBottom

          if (distLeft < 0.16f) l = (l + dx).coerceIn(0f, r - 0.15f)
          else if (distRight < 0.16f) r = (r + dx).coerceIn(l + 0.15f, 1f)
          else if (distTop < 0.16f) t = (t + dy).coerceIn(0f, b - 0.15f)
          else if (distBottom < 0.16f) b = (b + dy).coerceIn(t + 0.15f, 1f)
          else {
            val boxW = r - l
            val boxH = b - t
            l = (l + dx).coerceIn(0f, 1f - boxW)
            r = l + boxW
            t = (t + dy).coerceIn(0f, 1f - boxH)
            b = t + boxH
          }
          onCropChanged(l, t, r, b)
        }
      }
  ) {
    val left = config.cropLeft * size.width
    val top = config.cropTop * size.height
    val right = config.cropRight * size.width
    val bottom = config.cropBottom * size.height
    val cropW = (right - left).coerceAtLeast(10f)
    val cropH = (bottom - top).coerceAtLeast(10f)

    val dim = Color.Black.copy(alpha = 0.50f)
    drawRect(dim, Offset.Zero, Size(size.width, top))
    drawRect(dim, Offset(0f, bottom), Size(size.width, size.height - bottom))
    drawRect(dim, Offset(0f, top), Size(left, cropH))
    drawRect(dim, Offset(right, top), Size(size.width - right, cropH))

    drawRect(StudioGold, Offset(left, top), Size(cropW, cropH), style = Stroke(width = 2.dp.toPx()))
    val gridPaint = Color.White.copy(alpha = 0.45f)
    drawLine(gridPaint, Offset(left + cropW / 3f, top), Offset(left + cropW / 3f, bottom), 1f)
    drawLine(gridPaint, Offset(left + cropW * 2f / 3f, top), Offset(left + cropW * 2f / 3f, bottom), 1f)
    drawLine(gridPaint, Offset(left, top + cropH / 3f), Offset(right, top + cropH / 3f), 1f)
    drawLine(gridPaint, Offset(left, top + cropH * 2f / 3f), Offset(right, top + cropH * 2f / 3f), 1f)
  }
}
