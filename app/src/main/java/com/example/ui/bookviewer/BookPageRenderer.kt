package com.example.ui.bookviewer

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.rememberAsyncImagePainter
import coil.request.ImageRequest
import com.example.domain.model.BookPage
import com.example.domain.model.DrawingBrushTool
import com.example.domain.model.DrawingPoint
import com.example.domain.model.DrawingStroke
import com.example.domain.model.ElementTextAlign
import com.example.domain.model.ElementType
import com.example.domain.model.PageBackground
import com.example.domain.model.PageElement
import com.example.domain.model.PageTemplateDefaults
import com.example.domain.model.PhotoCornerStyle
import com.example.domain.model.PhotoFrame
import com.example.domain.model.StickerCatalog
import com.example.editor.PhotoFilterEngine
import com.example.ui.theme.toFontFamily
import java.io.File
import java.util.UUID
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val HeartShape: Shape = GenericShape { size, _ ->
  val w = size.width
  val h = size.height
  moveTo(w * 0.5f, h * 0.90f)
  cubicTo(w * 0.06f, h * 0.62f, 0f, h * 0.24f, w * 0.27f, h * 0.14f)
  cubicTo(w * 0.42f, h * 0.08f, w * 0.5f, h * 0.24f, w * 0.5f, h * 0.28f)
  cubicTo(w * 0.5f, h * 0.24f, w * 0.58f, h * 0.08f, w * 0.73f, h * 0.14f)
  cubicTo(w, h * 0.24f, w * 0.94f, h * 0.62f, w * 0.5f, h * 0.90f)
  close()
}

@Composable
fun BookPageRenderer(
  albumId: String,
  page: BookPage,
  isEditMode: Boolean,
  selectedElementId: String?,
  resolveImageFile: (String?, String?) -> File?,
  onSelectElement: (String?) -> Unit,
  onMoveResizeRotateElement: (PageElement) -> Unit,
  onTapPhotoInReadMode: (PageElement) -> Unit,
  onTapEmptySlotInEditMode: () -> Unit,
  modifier: Modifier = Modifier,
  allAlbumElements: List<PageElement> = emptyList(),
  isDrawingMode: Boolean = false,
  activeBrushTool: DrawingBrushTool = DrawingBrushTool.BRUSH,
  activeBrushColorHex: Long = 0xFF5A181F,
  snapEnabled: Boolean = true,
  hapticsEnabled: Boolean = true,
  onAddDrawStroke: (DrawingStroke) -> Unit = {},
  onTapBackgroundInReadMode: () -> Unit = {},
) {
  val bgColor = Color(page.backgroundColorHex)
  val density = LocalDensity.current
  val haptics = LocalHapticFeedback.current

  var snapGuideX by remember { mutableStateOf<Float?>(null) }
  var snapGuideY by remember { mutableStateOf<Float?>(null) }
  val activeStrokePoints = remember { mutableStateListOf<DrawingPoint>() }

  BoxWithConstraints(
    modifier =
      modifier
        .fillMaxSize()
        .background(bgColor)
        .clipToBounds()
        .pointerInput(isEditMode, isDrawingMode) {
          if (!isDrawingMode) {
            detectTapGestures(
              onTap = {
                if (isEditMode) {
                  onSelectElement(null)
                } else {
                  onTapBackgroundInReadMode()
                }
              }
            )
          }
        }
  ) {
    val pageWidthPx = with(density) { maxWidth.toPx() }
    val pageHeightPx = with(density) { maxHeight.toPx() }

    // 1. Textured paper canvas (9 realistic paper styles)
    Canvas(modifier = Modifier.fillMaxSize()) {
      when (page.background) {
        PageBackground.GRID -> {
          val step = 20.dp.toPx()
          val lineColor = Color(0xFF8B7B6B).copy(alpha = 0.16f)
          var x = step
          while (x < size.width) {
            drawLine(lineColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
            x += step
          }
          var y = step
          while (y < size.height) {
            drawLine(lineColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
            y += step
          }
        }

        PageBackground.LINED -> {
          val step = 26.dp.toPx()
          val marginX = size.width * 0.11f
          drawLine(Color(0xFFA0323B).copy(alpha = 0.25f), Offset(marginX, 0f), Offset(marginX, size.height), 1.5f)
          val lineColor = Color(0xFF7B6B5C).copy(alpha = 0.20f)
          var y = step * 1.5f
          while (y < size.height - step) {
            drawLine(lineColor, Offset(size.width * 0.06f, y), Offset(size.width * 0.94f, y), 1.1f)
            y += step
          }
        }

        PageBackground.KRAFT, PageBackground.PARCHMENT -> {
          val speckColor =
            if (page.background == PageBackground.KRAFT) Color(0xFF5A4028).copy(alpha = 0.09f)
            else Color(0xFF7E613E).copy(alpha = 0.07f)
          var y = 12f
          while (y < size.height) {
            var x = ((y.toInt() * 7) % 19).toFloat()
            while (x < size.width) {
              drawCircle(color = speckColor, radius = 1.4f, center = Offset(x, y))
              x += 23f
            }
            y += 17f
          }
          drawRect(
            brush =
              Brush.radialGradient(
                colors = listOf(Color.Transparent, Color(0xFF4D3822).copy(alpha = 0.09f)),
                center = Offset(size.width * 0.5f, size.height * 0.5f),
                radius = maxOf(size.width, size.height) * 0.72f,
              )
          )
        }

        PageBackground.WATERCOLOR -> {
          drawCircle(
            brush =
              Brush.radialGradient(
                listOf(Color(0xFFD9B2A8).copy(alpha = 0.28f), Color.Transparent),
                center = Offset(size.width * 0.22f, size.height * 0.20f),
                radius = size.width * 0.45f,
              ),
            radius = size.width * 0.45f,
            center = Offset(size.width * 0.22f, size.height * 0.20f),
          )
          drawCircle(
            brush =
              Brush.radialGradient(
                listOf(Color(0xFFA8BEB0).copy(alpha = 0.24f), Color.Transparent),
                center = Offset(size.width * 0.80f, size.height * 0.76f),
                radius = size.width * 0.48f,
              ),
            radius = size.width * 0.48f,
            center = Offset(size.width * 0.80f, size.height * 0.76f),
          )
        }

        PageBackground.BLACK_PAPER -> {
          drawRect(
            brush =
              Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = 0.03f), Color.Transparent),
                center = Offset(size.width * 0.5f, size.height * 0.45f),
                radius = maxOf(size.width, size.height) * 0.75f,
              )
          )
        }

        PageBackground.CREAM, PageBackground.WHITE_PAPER -> {
          // Subtle paper tooth + edge warmth
          drawRect(
            brush =
              Brush.radialGradient(
                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.035f)),
                center = Offset(size.width * 0.5f, size.height * 0.5f),
                radius = maxOf(size.width, size.height) * 0.78f,
              )
          )
        }

        PageBackground.SOLID_COLOR -> Unit
      }
    }

    // 2. Special Map Page plotting EXIF GPS pins across album
    if (page.isMapPage) {
      AlbumGpsMapOverlay(
        elements = allAlbumElements,
        resolveImageFile = resolveImageFile,
        onTapPhoto = onTapPhotoInReadMode,
        modifier = Modifier.fillMaxSize(),
      )
    }

    // 3. Empty template slots in Edit Mode
    if (isEditMode && !page.isMapPage) {
      val slots = PageTemplateDefaults.photoSlotsFor(page.template)
      val photoCount = page.elements.count { it.type == ElementType.PHOTO }
      slots.drop(photoCount).forEach { slot ->
        val slotW = maxWidth * slot.widthFraction
        val slotH = maxHeight * slot.heightFraction
        val slotLeft = maxWidth * (slot.xFraction - slot.widthFraction / 2f)
        val slotTop = maxHeight * (slot.yFraction - slot.heightFraction / 2f)
        Box(
          modifier =
            Modifier.offset(x = slotLeft, y = slotTop)
              .size(slotW, slotH)
              .border(
                width = 1.5.dp,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                shape = RoundedCornerShape(8.dp),
              )
              .background(
                MaterialTheme.colorScheme.primary.copy(alpha = 0.06f),
                RoundedCornerShape(8.dp),
              )
              .clickable { onTapEmptySlotInEditMode() },
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Outlined.AddPhotoAlternate,
            contentDescription = "Añadir foto a la plantilla",
            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
            modifier = Modifier.size(30.dp),
          )
        }
      }
    }

    // 4. Page elements sorted by zIndex
    page.elements.sortedBy { it.zIndex }.forEach { element ->
      val isSelected = isEditMode && selectedElementId == element.id
      val elWidthDp = maxWidth * element.widthFraction
      val elHeightDp = maxHeight * element.heightFraction
      val elLeftPx = (element.xFraction - element.widthFraction / 2f) * pageWidthPx
      val elTopPx = (element.yFraction - element.heightFraction / 2f) * pageHeightPx

      var dragOffsetX by remember(element.id, element.xFraction) { mutableFloatStateOf(0f) }
      var dragOffsetY by remember(element.id, element.yFraction) { mutableFloatStateOf(0f) }
      var liveScale by remember(element.id, element.widthFraction) { mutableFloatStateOf(1f) }
      var liveRotation by remember(element.id, element.rotationDegrees) {
        mutableFloatStateOf(element.rotationDegrees)
      }

      // Drop-and-bounce entrance microinteraction when element is newly added
      var appeared by remember(element.id) { mutableStateOf(false) }
      LaunchedEffect(element.id) { appeared = true }
      val appearScale by animateFloatAsState(
        targetValue = if (appeared) 1f else 0.92f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMediumLow),
        label = "elementAppear",
      )

      val elementModifier =
        Modifier.offset {
            IntOffset((elLeftPx + dragOffsetX).roundToInt(), (elTopPx + dragOffsetY).roundToInt())
          }
          .size(elWidthDp, elHeightDp)
          .graphicsLayer {
            rotationZ = liveRotation
            scaleX = liveScale * appearScale
            scaleY = liveScale * appearScale
          }
          .then(
            if (isEditMode && !isDrawingMode && !element.isLocked) {
              Modifier.pointerInput(element.id, pageWidthPx, pageHeightPx, snapEnabled) {
                detectTransformGestures { _, pan, zoom, rotation ->
                  onSelectElement(element.id)
                  dragOffsetX += pan.x
                  dragOffsetY += pan.y
                  liveScale = (liveScale * zoom).coerceIn(0.35f, 2.5f)
                  liveRotation = (liveRotation + rotation) % 360f
                }
              }.pointerInput(element.id, isSelected, snapEnabled) {
                detectDragGestures(
                  onDragStart = { onSelectElement(element.id) },
                  onDragEnd = {
                    var newX = (element.xFraction + dragOffsetX / pageWidthPx).coerceIn(0.08f, 0.92f)
                    var newY = (element.yFraction + dragOffsetY / pageHeightPx).coerceIn(0.08f, 0.92f)
                    if (snapEnabled) {
                      listOf(0.25f, 0.5f, 0.75f).forEach { target ->
                        if (abs(newX - target) < 0.025f) newX = target
                        if (abs(newY - target) < 0.025f) newY = target
                      }
                    }
                    val newW = (element.widthFraction * liveScale).coerceIn(0.10f, 0.96f)
                    val newH = (element.heightFraction * liveScale).coerceIn(0.04f, 0.96f)
                    dragOffsetX = 0f
                    dragOffsetY = 0f
                    liveScale = 1f
                    snapGuideX = null
                    snapGuideY = null
                    onMoveResizeRotateElement(
                      element.copy(
                        xFraction = newX,
                        yFraction = newY,
                        widthFraction = newW,
                        heightFraction = newH,
                        rotationDegrees = liveRotation,
                      )
                    )
                  },
                  onDragCancel = {
                    dragOffsetX = 0f
                    dragOffsetY = 0f
                    snapGuideX = null
                    snapGuideY = null
                  },
                  onDrag = { change, dragAmount ->
                    change.consume()
                    dragOffsetX += dragAmount.x
                    dragOffsetY += dragAmount.y
                    if (snapEnabled) {
                      val candX = element.xFraction + dragOffsetX / pageWidthPx
                      val candY = element.yFraction + dragOffsetY / pageHeightPx
                      val hitX = listOf(0.25f, 0.5f, 0.75f).firstOrNull { abs(candX - it) < 0.024f }
                      val hitY = listOf(0.25f, 0.5f, 0.75f).firstOrNull { abs(candY - it) < 0.024f }
                      if (hitX != null && hitX != snapGuideX && hapticsEnabled) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                      }
                      if (hitY != null && hitY != snapGuideY && hapticsEnabled) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                      }
                      snapGuideX = hitX
                      snapGuideY = hitY
                    }
                  },
                )
              }
            } else {
              Modifier
            }
          )
          .clickable(enabled = !isDrawingMode) {
            if (isEditMode) {
              onSelectElement(element.id)
            } else if (element.type == ElementType.PHOTO) {
              onTapPhotoInReadMode(element)
            }
          }
          .then(
            if (isSelected) {
              Modifier.border(
                width = 2.dp,
                color = if (element.isLocked) Color(0xFFC8A24B) else MaterialTheme.colorScheme.primary,
                shape = RoundedCornerShape(4.dp),
              )
            } else {
              Modifier
            }
          )

      Box(modifier = elementModifier) {
        when (element.type) {
          ElementType.PHOTO -> {
            val imageFile = resolveImageFile(element.originalImageName, element.editedImageName)
            PhotoElementView(
              imageFile = imageFile,
              element = element,
              modifier = Modifier.fillMaxSize(),
            )
          }

          ElementType.TEXT -> {
            StyledPageTextElement(element = element, modifier = Modifier.fillMaxSize())
          }

          ElementType.STICKER -> {
            StickerElementView(stickerId = element.stickerId, modifier = Modifier.fillMaxSize())
          }

          ElementType.WASHI_TAPE -> {
            WashiTapeElementView(washiId = element.washiPattern, modifier = Modifier.fillMaxSize())
          }
        }

        if (isSelected && element.isLocked) {
          Surface(
            shape = CircleShape,
            color = Color(0xFFC8A24B),
            modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(20.dp),
          ) {
            Icon(
              Icons.Default.Lock,
              contentDescription = "Bloqueado",
              tint = Color(0xFF1F1814),
              modifier = Modifier.padding(3.dp),
            )
          }
        }
      }
    }

    // 5. Committed Freehand Drawing Strokes + Active Drawing Layer
    Canvas(
      modifier =
        Modifier.fillMaxSize().let { base ->
          if (isEditMode && isDrawingMode) {
            base.pointerInput(activeBrushTool, activeBrushColorHex) {
              detectDragGestures(
                onDragStart = { offset ->
                  activeStrokePoints.clear()
                  activeStrokePoints.add(
                    DrawingPoint(
                      (offset.x / pageWidthPx).coerceIn(0f, 1f),
                      (offset.y / pageHeightPx).coerceIn(0f, 1f),
                    )
                  )
                },
                onDrag = { change, _ ->
                  change.consume()
                  activeStrokePoints.add(
                    DrawingPoint(
                      (change.position.x / pageWidthPx).coerceIn(0f, 1f),
                      (change.position.y / pageHeightPx).coerceIn(0f, 1f),
                    )
                  )
                },
                onDragEnd = {
                  if (activeStrokePoints.size >= 2) {
                    val widthFrac =
                      when (activeBrushTool) {
                        DrawingBrushTool.PENCIL -> 0.004f
                        DrawingBrushTool.BRUSH -> 0.009f
                        DrawingBrushTool.MARKER -> 0.015f
                        DrawingBrushTool.HIGHLIGHTER -> 0.028f
                      }
                    onAddDrawStroke(
                      DrawingStroke(
                        id = UUID.randomUUID().toString(),
                        tool = activeBrushTool,
                        colorHex = activeBrushColorHex,
                        strokeWidthFraction = widthFrac,
                        points = activeStrokePoints.toList(),
                      )
                    )
                  }
                  activeStrokePoints.clear()
                },
                onDragCancel = { activeStrokePoints.clear() },
              )
            }
          } else {
            base
          }
        }
    ) {
      page.drawStrokes.forEach { stroke ->
        drawSingleStroke(stroke, size.width, size.height)
      }
      if (activeStrokePoints.size >= 2) {
        val previewStroke =
          DrawingStroke(
            id = "live",
            tool = activeBrushTool,
            colorHex = activeBrushColorHex,
            strokeWidthFraction =
              when (activeBrushTool) {
                DrawingBrushTool.PENCIL -> 0.004f
                DrawingBrushTool.BRUSH -> 0.009f
                DrawingBrushTool.MARKER -> 0.015f
                DrawingBrushTool.HIGHLIGHTER -> 0.028f
              },
            points = activeStrokePoints,
          )
        drawSingleStroke(previewStroke, size.width, size.height)
      }

      // 6. Visible magnetic snap alignment guides during element drag
      val dashEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
      snapGuideX?.let { gx ->
        drawLine(
          color = Color(0xFFC8A24B),
          start = Offset(gx * size.width, 0f),
          end = Offset(gx * size.width, size.height),
          strokeWidth = 2f,
          pathEffect = dashEffect,
        )
      }
      snapGuideY?.let { gy ->
        drawLine(
          color = Color(0xFFC8A24B),
          start = Offset(0f, gy * size.height),
          end = Offset(size.width, gy * size.height),
          strokeWidth = 2f,
          pathEffect = dashEffect,
        )
      }
    }

    // Page number in bottom margin
    val numColor =
      if (page.background == PageBackground.BLACK_PAPER) Color(0xFFEBE0CD).copy(alpha = 0.72f)
      else Color(0xFF6B5C53).copy(alpha = 0.65f)
    Text(
      text = "${page.pageIndex + 1}",
      style = MaterialTheme.typography.labelSmall,
      color = numColor,
      modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp).testTag("page_number_${page.pageIndex}"),
    )
  }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSingleStroke(
  stroke: DrawingStroke,
  w: Float,
  h: Float,
) {
  if (stroke.points.size < 2) return
  val path = Path().apply {
    moveTo(stroke.points.first().x * w, stroke.points.first().y * h)
    for (i in 1 until stroke.points.size) {
      lineTo(stroke.points[i].x * w, stroke.points[i].y * h)
    }
  }
  val alpha =
    when (stroke.tool) {
      DrawingBrushTool.HIGHLIGHTER -> 0.42f
      DrawingBrushTool.PENCIL -> 0.78f
      else -> 0.96f
    }
  drawPath(
    path = path,
    color = Color(stroke.colorHex).copy(alpha = alpha),
    style =
      Stroke(
        width = (stroke.strokeWidthFraction * w).coerceAtLeast(1.5f),
        cap = StrokeCap.Round,
        join = StrokeJoin.Round,
      ),
  )
}

@Composable
private fun StyledPageTextElement(
  element: PageElement,
  modifier: Modifier = Modifier,
) {
  val textColor = Color(element.textColorHex)
  val fontFamily = element.fontStyle.toFontFamily()
  val shadow =
    if (element.textHasShadow) {
      Shadow(color = Color.Black.copy(alpha = 0.42f), offset = Offset(1.5f, 2f), blurRadius = 4f)
    } else null

  Box(modifier = modifier.padding(6.dp), contentAlignment = Alignment.Center) {
    if (abs(element.textCurveAmount) > 0.05f && element.textContent.length in 2..48) {
      // Gentle arched/curved editorial text
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
        modifier = Modifier.fillMaxWidth(),
      ) {
        val chars = element.textContent.toList()
        val mid = (chars.size - 1) / 2f
        chars.forEachIndexed { idx, ch ->
          val norm = if (mid > 0f) (idx - mid) / mid else 0f
          val yOffset = (norm * norm) * 14f * element.textCurveAmount
          val rot = norm * 16f * element.textCurveAmount
          Text(
            text = ch.toString(),
            style =
              TextStyle(
                fontFamily = fontFamily,
                fontSize = element.fontSizeSp.sp,
                color = textColor,
                shadow = shadow,
              ),
            modifier = Modifier.graphicsLayer {
              translationY = yOffset
              rotationZ = rot
            },
          )
        }
      }
    } else {
      Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
        if (element.textHasOutline) {
          Text(
            text = element.textContent,
            style =
              TextStyle(
                fontFamily = fontFamily,
                fontSize = element.fontSizeSp.sp,
                color = Color.White.copy(alpha = 0.85f),
                textAlign =
                  when (element.textAlign) {
                    ElementTextAlign.START -> TextAlign.Start
                    ElementTextAlign.CENTER -> TextAlign.Center
                    ElementTextAlign.END -> TextAlign.End
                  },
                lineHeight = (element.fontSizeSp * element.textLineHeightMultiplier).sp,
              ),
            modifier = Modifier.fillMaxWidth().offset(x = 1.dp, y = 1.dp),
          )
        }
        Text(
          text = element.textContent,
          style =
            TextStyle(
              fontFamily = fontFamily,
              fontSize = element.fontSizeSp.sp,
              color = textColor,
              shadow = shadow,
              textAlign =
                when (element.textAlign) {
                  ElementTextAlign.START -> TextAlign.Start
                  ElementTextAlign.CENTER -> TextAlign.Center
                  ElementTextAlign.END -> TextAlign.End
                },
              lineHeight = (element.fontSizeSp * element.textLineHeightMultiplier).sp,
            ),
          modifier = Modifier.fillMaxWidth(),
        )
      }
    }
  }
}

@Composable
private fun StickerElementView(stickerId: String?, modifier: Modifier = Modifier) {
  val item = StickerCatalog.stickers.find { it.id == stickerId }
  Box(modifier = modifier, contentAlignment = Alignment.Center) {
    Text(
      text = item?.glyph ?: "✨",
      fontSize = 36.sp,
      color = item?.tintHex?.let { Color(it) } ?: Color.Unspecified,
    )
  }
}

@Composable
private fun WashiTapeElementView(washiId: String?, modifier: Modifier = Modifier) {
  val style = StickerCatalog.washiTapes.find { it.id == washiId } ?: StickerCatalog.washiTapes.first()
  Canvas(modifier = modifier) {
    val base = Color(style.baseColorHex).copy(alpha = 0.85f)
    val accent = Color(style.accentColorHex).copy(alpha = 0.65f)
    drawRect(color = base)
    when (style.patternType) {
      "STRIPES", "GOLD_FOIL" -> {
        var x = -size.height
        while (x < size.width + size.height) {
          drawLine(accent, Offset(x, size.height), Offset(x + size.height, 0f), strokeWidth = 3f)
          x += 12.dp.toPx()
        }
      }
      "DOTS" -> {
        var x = 8.dp.toPx()
        while (x < size.width) {
          drawCircle(accent, radius = 2.5.dp.toPx(), center = Offset(x, size.height * 0.5f))
          x += 12.dp.toPx()
        }
      }
      "CHECKER" -> {
        var x = 0f
        var col = 0
        val step = size.height / 2f
        while (x < size.width) {
          if (col % 2 == 0) drawRect(accent.copy(alpha = 0.35f), Offset(x, 0f), Size(step, step))
          else drawRect(accent.copy(alpha = 0.35f), Offset(x, step), Size(step, step))
          x += step
          col++
        }
      }
      else -> {
        drawLine(accent.copy(alpha = 0.4f), Offset(0f, 3f), Offset(size.width, 3f), 1.5f)
        drawLine(accent.copy(alpha = 0.4f), Offset(0f, size.height - 3f), Offset(size.width, size.height - 3f), 1.5f)
      }
    }
  }
}

@Composable
fun PhotoElementView(
  imageFile: File?,
  element: PageElement,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val editConfig = element.editConfig
  val frame = editConfig.frame

  val usePreRenderedEdited = !element.editedImageName.isNullOrBlank() && imageFile?.name == element.editedImageName
  val liveColorFilter =
    remember(editConfig, usePreRenderedEdited) {
      if (usePreRenderedEdited) null else PhotoFilterEngine.buildComposeColorFilter(editConfig)
    }

  val frameShadow =
    when (frame) {
      PhotoFrame.SHADOW, PhotoFrame.POLAROID, PhotoFrame.WOOD, PhotoFrame.GOLD -> 7.dp
      else -> 0.dp
    }
  val framePadStartTopEnd =
    when (frame) {
      PhotoFrame.NONE, PhotoFrame.SHADOW, PhotoFrame.ROUND, PhotoFrame.OVAL, PhotoFrame.HEART -> 0.dp
      PhotoFrame.THIN -> 3.dp
      PhotoFrame.THICK, PhotoFrame.WOOD, PhotoFrame.GOLD -> 8.dp
      PhotoFrame.POLAROID -> 6.dp
      PhotoFrame.FILM_35MM -> 9.dp
    }
  val framePadBottom =
    when (frame) {
      PhotoFrame.POLAROID -> 18.dp
      else -> framePadStartTopEnd
    }
  val frameBgColor =
    when (frame) {
      PhotoFrame.WOOD -> Color(0xFF6B4226)
      PhotoFrame.GOLD -> Color(0xFFC8A24B)
      PhotoFrame.FILM_35MM -> Color(0xFF1A1715)
      else -> Color.White
    }
  val clipShape: Shape =
    when (frame) {
      PhotoFrame.ROUND -> CircleShape
      PhotoFrame.OVAL -> GenericShape { sz, _ -> addOval(androidx.compose.ui.geometry.Rect(0f, 0f, sz.width, sz.height)) }
      PhotoFrame.HEART -> HeartShape
      else -> RoundedCornerShape(3.dp)
    }

  Box(modifier = modifier) {
    Box(
      modifier =
        Modifier.fillMaxSize()
          .then(if (frameShadow > 0.dp) Modifier.shadow(frameShadow, clipShape) else Modifier)
          .then(
            if (framePadStartTopEnd > 0.dp || framePadBottom > 0.dp) {
              Modifier.background(frameBgColor, clipShape)
                .padding(
                  start = framePadStartTopEnd,
                  top = framePadStartTopEnd,
                  end = framePadStartTopEnd,
                  bottom = framePadBottom,
                )
            } else {
              Modifier.clip(clipShape)
            }
          )
          .clip(clipShape)
    ) {
      if (imageFile != null && imageFile.exists()) {
        val painter =
          rememberAsyncImagePainter(
            model = ImageRequest.Builder(context).data(imageFile).crossfade(false).build()
          )
        Image(
          painter = painter,
          contentDescription = "Fotografía del álbum",
          contentScale = ContentScale.Crop,
          colorFilter = liveColorFilter,
          modifier =
            Modifier.fillMaxSize().let { base ->
              if (!usePreRenderedEdited) {
                base.graphicsLayer {
                  rotationZ = (editConfig.rotationQuarterTurns * 90f) + editConfig.straightenDegrees
                  if (editConfig.mirrorHorizontal) scaleX = -1f
                }
              } else {
                base
              }
            },
        )
        if (!usePreRenderedEdited && editConfig.vignette > 0.02f) {
          Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
              brush =
                Brush.radialGradient(
                  colors = listOf(Color.Transparent, Color.Black.copy(alpha = editConfig.vignette * 0.72f)),
                  center = Offset(size.width / 2f, size.height / 2f),
                  radius = maxOf(size.width, size.height) * 0.7f,
                )
            )
          }
        }
        // 35mm film perforations overlay
        if (frame == PhotoFrame.FILM_35MM) {
          Canvas(modifier = Modifier.fillMaxSize()) {
            var y = 6.dp.toPx()
            while (y < size.height - 6.dp.toPx()) {
              drawRoundRect(
                color = Color(0xFFF3EBDD).copy(alpha = 0.85f),
                topLeft = Offset(2.dp.toPx(), y),
                size = Size(4.dp.toPx(), 6.dp.toPx()),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(1.dp.toPx()),
              )
              drawRoundRect(
                color = Color(0xFFF3EBDD).copy(alpha = 0.85f),
                topLeft = Offset(size.width - 6.dp.toPx(), y),
                size = Size(4.dp.toPx(), 6.dp.toPx()),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(1.dp.toPx()),
              )
              y += 12.dp.toPx()
            }
          }
        }
      } else {
        Box(
          modifier = Modifier.fillMaxSize().background(Color(0xFFE5DDD2)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Outlined.AddPhotoAlternate,
            contentDescription = "Foto no disponible",
            tint = Color(0xFF8B7B6B),
          )
        }
      }
    }

    // Corner attachments overlay
    when (element.photoCornerStyle) {
      PhotoCornerStyle.PAPER_CORNERS -> {
        Canvas(modifier = Modifier.fillMaxSize()) {
          val c = minOf(size.width, size.height) * 0.14f
          val pColor = Color(0xFFD9C39E)
          drawPath(Path().apply { moveTo(0f, 0f); lineTo(c, 0f); lineTo(0f, c); close() }, pColor)
          drawPath(Path().apply { moveTo(size.width, 0f); lineTo(size.width - c, 0f); lineTo(size.width, c); close() }, pColor)
          drawPath(Path().apply { moveTo(0f, size.height); lineTo(c, size.height); lineTo(0f, size.height - c); close() }, pColor)
          drawPath(Path().apply { moveTo(size.width, size.height); lineTo(size.width - c, size.height); lineTo(size.width, size.height - c); close() }, pColor)
        }
      }
      PhotoCornerStyle.WASHI_TOP -> {
        Box(
          modifier =
            Modifier.align(Alignment.TopCenter)
              .offset(y = (-6).dp)
              .width(46.dp)
              .height(14.dp)
              .graphicsLayer { rotationZ = -4f }
              .background(Color(0xFFD9BC72).copy(alpha = 0.88f))
        )
      }
      PhotoCornerStyle.PUSHPIN -> {
        Box(
          modifier =
            Modifier.align(Alignment.TopCenter)
              .offset(y = (-5).dp)
              .size(12.dp)
              .shadow(3.dp, CircleShape)
              .background(Color(0xFF9E2228), CircleShape)
              .border(1.5.dp, Color(0xFFE5C472), CircleShape)
        )
      }
      PhotoCornerStyle.PAPERCLIP -> {
        Box(
          modifier =
            Modifier.align(Alignment.TopEnd)
              .padding(end = 10.dp)
              .offset(y = (-6).dp)
              .width(8.dp)
              .height(20.dp)
              .border(1.8.dp, Color(0xFFC2C8D1), RoundedCornerShape(4.dp))
        )
      }
      PhotoCornerStyle.NONE -> Unit
    }
  }
}

@Composable
private fun AlbumGpsMapOverlay(
  elements: List<PageElement>,
  resolveImageFile: (String?, String?) -> File?,
  onTapPhoto: (PageElement) -> Unit,
  modifier: Modifier = Modifier,
) {
  val geoPhotos = elements.filter { it.type == ElementType.PHOTO && it.exifLat != null && it.exifLon != null }
  BoxWithConstraints(modifier = modifier.padding(18.dp)) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      // Vintage cartographic graticule grid & compass rose
      val lineColor = Color(0xFF7B634A).copy(alpha = 0.24f)
      for (i in 1..4) {
        val x = size.width * (i / 5f)
        drawLine(lineColor, Offset(x, 0f), Offset(x, size.height), 1f)
        val y = size.height * (i / 5f)
        drawLine(lineColor, Offset(0f, y), Offset(size.width, y), 1f)
      }
      drawRect(
        color = Color(0xFF6B4F35).copy(alpha = 0.45f),
        style = Stroke(2f),
      )
    }

    Column(modifier = Modifier.align(Alignment.TopStart).padding(10.dp)) {
      Text(
        text = "MAPA DE RECUERDOS",
        fontWeight = FontWeight.Bold,
        fontSize = 12.sp,
        letterSpacing = 1.4.sp,
        color = Color(0xFF5A181F),
      )
      Text(
        text = "${geoPhotos.size} ubicaciones GPS",
        fontSize = 11.sp,
        color = Color(0xFF6B5344),
      )
    }

    if (geoPhotos.isEmpty()) {
      Text(
        text = "Las fotos con coordenadas GPS aparecerán situadas aquí automáticamente.",
        color = Color(0xFF6B5344),
        fontSize = 13.sp,
        textAlign = TextAlign.Center,
        modifier = Modifier.align(Alignment.Center).padding(24.dp),
      )
    } else {
      val minLat = geoPhotos.minOf { it.exifLat!! }
      val maxLat = geoPhotos.maxOf { it.exifLat!! }
      val minLon = geoPhotos.minOf { it.exifLon!! }
      val maxLon = geoPhotos.maxOf { it.exifLon!! }
      val spanLat = (maxLat - minLat).coerceAtLeast(0.01)
      val spanLon = (maxLon - minLon).coerceAtLeast(0.01)

      geoPhotos.forEachIndexed { idx, el ->
        val normX =
          if (maxLon == minLon) 0.25f + (idx % 3) * 0.22f
          else (0.14f + ((el.exifLon!! - minLon) / spanLon).toFloat() * 0.72f)
        val normY =
          if (maxLat == minLat) 0.35f + (idx / 3) * 0.20f
          else (0.80f - ((el.exifLat!! - minLat) / spanLat).toFloat() * 0.58f)

        val thumb = resolveImageFile(el.originalImageName, el.editedImageName)
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          modifier =
            Modifier.offset(
              x = (maxWidth * normX) - 24.dp,
              y = (maxHeight * normY) - 28.dp,
            ).clickable { onTapPhoto(el) },
        ) {
          Surface(
            shape = CircleShape,
            shadowElevation = 4.dp,
            border = androidx.compose.foundation.BorderStroke(2.dp, Color(0xFFC8A24B)),
            modifier = Modifier.size(44.dp),
          ) {
            if (thumb != null && thumb.exists()) {
              Image(
                painter = rememberAsyncImagePainter(thumb),
                contentDescription = "Foto geolocalizada",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
              )
            }
          }
          Icon(
            Icons.Default.LocationOn,
            contentDescription = null,
            tint = Color(0xFF5A181F),
            modifier = Modifier.size(16.dp),
          )
        }
      }
    }
  }
}
