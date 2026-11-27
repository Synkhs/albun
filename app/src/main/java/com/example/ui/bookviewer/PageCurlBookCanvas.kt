package com.example.ui.bookviewer

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.Album
import com.example.domain.model.BookPage
import com.example.domain.model.DrawingBrushTool
import com.example.domain.model.DrawingStroke
import com.example.domain.model.PageElement
import com.example.util.BookSoundEffects
import java.io.File
import kotlin.math.abs
import kotlin.math.sin
import kotlinx.coroutines.launch

@Composable
fun PageCurlBookCanvas(
  album: Album,
  currentPageIndex: Int,
  isDoubleSpread: Boolean,
  isEditMode: Boolean,
  selectedElementId: String?,
  resolveImageFile: (String?, String?) -> File?,
  onPageChanged: (Int) -> Unit,
  onSelectElement: (String?) -> Unit,
  onMoveResizeRotateElement: (PageElement) -> Unit,
  onTapPhotoInReadMode: (PageElement) -> Unit,
  onTapEmptySlotInEditMode: () -> Unit,
  onToggleBookmark: (Int) -> Unit,
  modifier: Modifier = Modifier,
  isDrawingMode: Boolean = false,
  activeBrushTool: DrawingBrushTool = DrawingBrushTool.BRUSH,
  activeBrushColorHex: Long = 0xFF5A181F,
  snapEnabled: Boolean = true,
  soundEnabled: Boolean = true,
  hapticsEnabled: Boolean = true,
  onAddDrawStroke: (DrawingStroke) -> Unit = {},
  onToggleImmersive: () -> Unit = {},
  onTwoFingerUndo: () -> Unit = {},
) {
  val pages = album.pages
  if (pages.isEmpty()) return

  val step = if (isDoubleSpread) 2 else 1
  val clampedIndex =
    if (isDoubleSpread) {
      (currentPageIndex / 2 * 2).coerceIn(0, (pages.size - 1).coerceAtLeast(0))
    } else {
      currentPageIndex.coerceIn(0, pages.lastIndex)
    }

  val scope = rememberCoroutineScope()
  val haptics = LocalHapticFeedback.current
  val curlAnim = remember { Animatable(0f) }
  var turnDirection by remember { mutableIntStateOf(0) } // 1 = forward, -1 = backward, 0 = idle
  var curlAnchorY by remember { mutableFloatStateOf(0.5f) } // 0f top -> 1f bottom grab point

  var zoomScale by remember(clampedIndex, isEditMode) { mutableFloatStateOf(1f) }
  var panOffset by remember(clampedIndex, isEditMode) { mutableFloatStateOf(0f) }
  var panOffsetY by remember(clampedIndex, isEditMode) { mutableFloatStateOf(0f) }

  val allAlbumElements = remember(album.pages) { album.pages.flatMap { it.elements } }

  LaunchedEffect(clampedIndex) {
    zoomScale = 1f
    panOffset = 0f
    panOffsetY = 0f
  }

  fun playFeedback() {
    if (soundEnabled) BookSoundEffects.playPageTurnSound()
    if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
  }

  fun animateTurn(direction: Int) {
    if (isEditMode) return
    val targetIndex = clampedIndex + (direction * step)
    if (targetIndex < 0 || targetIndex >= pages.size) return
    if (turnDirection != 0) return
    scope.launch {
      turnDirection = direction
      curlAnchorY = 0.5f
      curlAnim.snapTo(0f)
      playFeedback()
      curlAnim.animateTo(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing),
      )
      onPageChanged(targetIndex)
      curlAnim.snapTo(0f)
      turnDirection = 0
    }
  }

  val density = LocalDensity.current.density
  val pageEdgeColor = Color(album.coverDecor.pageEdgeStyle.edgeColorHex)
  val totalPages = pages.size.coerceAtLeast(1)
  val leftStackThicknessDp = (2f + (clampedIndex.toFloat() / totalPages) * 8f).dp
  val rightStackThicknessDp = (2f + ((totalPages - 1 - clampedIndex).toFloat() / totalPages) * 8f).dp

  BoxWithConstraints(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.Center,
  ) {
    val maxBookWidth = maxWidth - 16.dp
    val maxBookHeight = maxHeight - 12.dp
    val targetAspect = if (isDoubleSpread) 1.46f else 0.73f

    val bookContainerModifier =
      if (maxBookWidth / maxBookHeight > targetAspect) {
        Modifier.fillMaxHeight().padding(vertical = 6.dp).aspectRatio(targetAspect)
      } else {
        Modifier.fillMaxWidth().padding(horizontal = 8.dp).aspectRatio(targetAspect)
      }

    // Physical Hardcover Backdrop + Dynamic Left/Right Page Thickness + Paper Block
    Box(
      modifier =
        bookContainerModifier
          .shadow(20.dp, RoundedCornerShape(8.dp))
          .clip(RoundedCornerShape(8.dp))
          .background(Color(album.coverColorHex))
          .padding(horizontal = 5.dp, vertical = 5.dp)
          .graphicsLayer {
            scaleX = zoomScale
            scaleY = zoomScale
            translationX = panOffset
            translationY = panOffsetY
          }
          .then(
            if (isEditMode && !isDrawingMode) {
              // Two-finger quick tap gesture for Undo in Edit Mode
              Modifier.pointerInput(Unit) {
                awaitEachGesture {
                  val down1 = awaitFirstDown(requireUnconsumed = false)
                  val ev = awaitPointerEvent()
                  if (ev.changes.count { it.pressed } >= 2) {
                    onTwoFingerUndo()
                  }
                  down1.consume()
                }
              }
            } else if (!isEditMode) {
              Modifier.pointerInput(clampedIndex, zoomScale) {
                detectTransformGestures { _, pan, zoom, _ ->
                  val nextZoom = (zoomScale * zoom).coerceIn(1f, 3.2f)
                  zoomScale = nextZoom
                  if (nextZoom > 1.02f) {
                    panOffset = (panOffset + pan.x).coerceIn(-size.width * 0.6f, size.width * 0.6f)
                    panOffsetY = (panOffsetY + pan.y).coerceIn(-size.height * 0.6f, size.height * 0.6f)
                  } else {
                    panOffset = 0f
                    panOffsetY = 0f
                  }
                }
              }.pointerInput(clampedIndex, pages.size, isDoubleSpread) {
                val velocityTracker = VelocityTracker()
                detectHorizontalDragGestures(
                  onDragStart = { startOffset ->
                    if (zoomScale <= 1.05f) {
                      turnDirection = 0
                      curlAnchorY = (startOffset.y / size.height).coerceIn(0.12f, 0.88f)
                      velocityTracker.resetTracking()
                    }
                  },
                  onDragEnd = {
                    if (zoomScale <= 1.05f && turnDirection != 0) {
                      val dir = turnDirection
                      val progress = curlAnim.value
                      val velocityX = velocityTracker.calculateVelocity().x
                      val flickCommitted = (dir == 1 && velocityX < -650f) || (dir == -1 && velocityX > 650f)
                      scope.launch {
                        if (progress > 0.28f || flickCommitted) {
                          playFeedback()
                          curlAnim.animateTo(
                            targetValue = 1f,
                            animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMedium),
                          )
                          val nextIdx = (clampedIndex + dir * step).coerceIn(0, pages.lastIndex)
                          onPageChanged(nextIdx)
                        } else {
                          curlAnim.animateTo(
                            targetValue = 0f,
                            animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
                          )
                        }
                        curlAnim.snapTo(0f)
                        turnDirection = 0
                      }
                    }
                  },
                  onDragCancel = {
                    scope.launch {
                      curlAnim.animateTo(0f, tween(180))
                      turnDirection = 0
                    }
                  },
                  onHorizontalDrag = { change, dragAmount ->
                    if (zoomScale > 1.05f) return@detectHorizontalDragGestures
                    change.consume()
                    velocityTracker.addPosition(change.uptimeMillis, change.position)
                    if (turnDirection == 0) {
                      if (dragAmount < -4f && clampedIndex + step < pages.size) {
                        turnDirection = 1
                      } else if (dragAmount > 4f && clampedIndex - step >= 0) {
                        turnDirection = -1
                      }
                    }
                    if (turnDirection != 0) {
                      val delta = (-dragAmount * turnDirection) / (size.width * 0.52f)
                      val nextVal = (curlAnim.value + delta).coerceIn(0f, 1f)
                      scope.launch { curlAnim.snapTo(nextVal) }
                    }
                  },
                )
              }.pointerInput(clampedIndex) {
                detectTapGestures(
                  onDoubleTap = {
                    if (zoomScale > 1.1f) {
                      zoomScale = 1f
                      panOffset = 0f
                      panOffsetY = 0f
                    } else {
                      zoomScale = 2.0f
                    }
                  },
                  onTap = { onToggleImmersive() },
                )
              }
            } else {
              Modifier
            }
          )
    ) {
      // Dynamic stacked paper thickness edges reflecting reading progress + gilded/red/natural edges
      Box(
        modifier =
          Modifier.fillMaxSize()
            .background(pageEdgeColor, RoundedCornerShape(4.dp))
            .padding(
              start = if (isDoubleSpread) leftStackThicknessDp else 2.dp,
              end = rightStackThicknessDp,
              top = 2.dp,
              bottom = 2.dp,
            )
            .background(Color(0xFFF3EBDA), RoundedCornerShape(3.dp))
            .padding(horizontal = 2.dp)
            .clipToBounds()
      ) {
        if (isDoubleSpread) {
          DoublePageSpreadContent(
            album = album,
            pages = pages,
            leftPageIndex = clampedIndex,
            curlProgress = curlAnim.value,
            turnDirection = turnDirection,
            curlAnchorY = curlAnchorY,
            density = density,
            isEditMode = isEditMode,
            isDrawingMode = isDrawingMode,
            activeBrushTool = activeBrushTool,
            activeBrushColorHex = activeBrushColorHex,
            snapEnabled = snapEnabled,
            hapticsEnabled = hapticsEnabled,
            selectedElementId = selectedElementId,
            allAlbumElements = allAlbumElements,
            resolveImageFile = resolveImageFile,
            onSelectElement = onSelectElement,
            onMoveResizeRotateElement = onMoveResizeRotateElement,
            onAddDrawStroke = onAddDrawStroke,
            onTapPhotoInReadMode = onTapPhotoInReadMode,
            onTapEmptySlotInEditMode = onTapEmptySlotInEditMode,
            onToggleBookmark = onToggleBookmark,
            onTapTurnBackward = { animateTurn(-1) },
            onTapTurnForward = { animateTurn(1) },
            onTapBackgroundInReadMode = onToggleImmersive,
          )
        } else {
          SinglePageContent(
            album = album,
            pages = pages,
            currentIndex = clampedIndex,
            curlProgress = curlAnim.value,
            turnDirection = turnDirection,
            curlAnchorY = curlAnchorY,
            density = density,
            isEditMode = isEditMode,
            isDrawingMode = isDrawingMode,
            activeBrushTool = activeBrushTool,
            activeBrushColorHex = activeBrushColorHex,
            snapEnabled = snapEnabled,
            hapticsEnabled = hapticsEnabled,
            selectedElementId = selectedElementId,
            allAlbumElements = allAlbumElements,
            resolveImageFile = resolveImageFile,
            onSelectElement = onSelectElement,
            onMoveResizeRotateElement = onMoveResizeRotateElement,
            onAddDrawStroke = onAddDrawStroke,
            onTapPhotoInReadMode = onTapPhotoInReadMode,
            onTapEmptySlotInEditMode = onTapEmptySlotInEditMode,
            onToggleBookmark = onToggleBookmark,
            onTapTurnBackward = { animateTurn(-1) },
            onTapTurnForward = { animateTurn(1) },
            onTapBackgroundInReadMode = onToggleImmersive,
          )
        }
      }

      if (zoomScale > 1.08f && !isEditMode) {
        Surface(
          onClick = {
            zoomScale = 1f
            panOffset = 0f
            panOffsetY = 0f
          },
          color = Color.Black.copy(alpha = 0.65f),
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier.align(Alignment.BottomEnd).padding(12.dp),
        ) {
          Text(
            text = "Restablecer zoom (${String.format("%.1f", zoomScale)}x)",
            color = Color.White,
            fontSize = 11.sp,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun SinglePageContent(
  album: Album,
  pages: List<BookPage>,
  currentIndex: Int,
  curlProgress: Float,
  turnDirection: Int,
  curlAnchorY: Float,
  density: Float,
  isEditMode: Boolean,
  isDrawingMode: Boolean,
  activeBrushTool: DrawingBrushTool,
  activeBrushColorHex: Long,
  snapEnabled: Boolean,
  hapticsEnabled: Boolean,
  selectedElementId: String?,
  allAlbumElements: List<PageElement>,
  resolveImageFile: (String?, String?) -> File?,
  onSelectElement: (String?) -> Unit,
  onMoveResizeRotateElement: (PageElement) -> Unit,
  onAddDrawStroke: (DrawingStroke) -> Unit,
  onTapPhotoInReadMode: (PageElement) -> Unit,
  onTapEmptySlotInEditMode: () -> Unit,
  onToggleBookmark: (Int) -> Unit,
  onTapTurnBackward: () -> Unit,
  onTapTurnForward: () -> Unit,
  onTapBackgroundInReadMode: () -> Unit,
) {
  val currentPage = pages[currentIndex]
  val nextPage = pages.getOrNull(currentIndex + 1)
  val prevPage = pages.getOrNull(currentIndex - 1)

  Box(modifier = Modifier.fillMaxSize()) {
    if (turnDirection == 1 && nextPage != null) {
      BookPageRenderer(
        albumId = album.id,
        page = nextPage,
        isEditMode = false,
        selectedElementId = null,
        allAlbumElements = allAlbumElements,
        resolveImageFile = resolveImageFile,
        onSelectElement = {},
        onMoveResizeRotateElement = {},
        onTapPhotoInReadMode = {},
        onTapEmptySlotInEditMode = {},
      )
    } else if (turnDirection == -1 && prevPage != null) {
      BookPageRenderer(
        albumId = album.id,
        page = prevPage,
        isEditMode = false,
        selectedElementId = null,
        allAlbumElements = allAlbumElements,
        resolveImageFile = resolveImageFile,
        onSelectElement = {},
        onMoveResizeRotateElement = {},
        onTapPhotoInReadMode = {},
        onTapEmptySlotInEditMode = {},
      )
    }

    if (turnDirection != 0 && curlProgress > 0f) {
      val shadowIntensity = sin(curlProgress * Math.PI).toFloat() * 0.45f
      Canvas(modifier = Modifier.fillMaxSize()) {
        val axisX =
          if (turnDirection == 1) size.width * (1f - curlProgress)
          else size.width * curlProgress
        drawRect(
          brush =
            Brush.horizontalGradient(
              colors =
                listOf(
                  Color.Black.copy(alpha = shadowIntensity),
                  Color.Black.copy(alpha = shadowIntensity * 0.35f),
                  Color.Transparent,
                ),
              startX = (axisX - 64f).coerceAtLeast(0f),
              endX = (axisX + 94f).coerceAtMost(size.width),
            )
        )
      }
    }

    val pageToFlip = if (turnDirection == -1 && prevPage != null) prevPage else currentPage
    val effectiveAngle =
      when (turnDirection) {
        1 -> -168f * curlProgress
        -1 -> -168f * (1f - curlProgress)
        else -> 0f
      }
    val showReverseBack = abs(effectiveAngle) > 90f
    // Subtle curl vertical tilt derived from grab point Y
    val grabTiltX =
      if (turnDirection != 0) (0.5f - curlAnchorY) * 9f * sin(curlProgress * Math.PI).toFloat()
      else 0f

    Box(
      modifier =
        Modifier.fillMaxSize().graphicsLayer {
          transformOrigin = TransformOrigin(0f, curlAnchorY)
          rotationY = effectiveAngle
          rotationX = grabTiltX
          cameraDistance = 16f * density
        }
    ) {
      if (!showReverseBack) {
        BookPageRenderer(
          albumId = album.id,
          page = pageToFlip,
          isEditMode = isEditMode && turnDirection == 0,
          isDrawingMode = isDrawingMode && turnDirection == 0,
          activeBrushTool = activeBrushTool,
          activeBrushColorHex = activeBrushColorHex,
          snapEnabled = snapEnabled,
          hapticsEnabled = hapticsEnabled,
          selectedElementId = selectedElementId,
          allAlbumElements = allAlbumElements,
          resolveImageFile = resolveImageFile,
          onSelectElement = onSelectElement,
          onMoveResizeRotateElement = onMoveResizeRotateElement,
          onAddDrawStroke = onAddDrawStroke,
          onTapPhotoInReadMode = onTapPhotoInReadMode,
          onTapEmptySlotInEditMode = onTapEmptySlotInEditMode,
          onTapBackgroundInReadMode = onTapBackgroundInReadMode,
        )
      } else {
        PageBackSideOverlay(
          pageColor = Color(pageToFlip.backgroundColorHex),
          curlProgress = curlProgress,
        )
      }

      if (turnDirection != 0 && curlProgress > 0.01f) {
        PageCurlHighlightCanvas(curlProgress = curlProgress, isReverse = showReverseBack)
      }
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
      drawRect(
        brush =
          Brush.horizontalGradient(
            colors = listOf(Color.Black.copy(alpha = 0.24f), Color.White.copy(alpha = 0.08f), Color.Transparent),
            startX = 0f,
            endX = 28.dp.toPx(),
          ),
        size = Size(28.dp.toPx(), size.height),
      )
    }

    BookmarkRibbonButton(
      isBookmarked = album.bookmarkedPageIndex == currentIndex,
      ribbonColor = Color(album.coverDecor.bookmarkColorHex),
      onClick = { onToggleBookmark(currentIndex) },
      modifier = Modifier.align(Alignment.TopEnd).padding(end = 10.dp),
    )

    if (!isEditMode && turnDirection == 0) {
      if (currentIndex > 0) {
        Box(
          modifier =
            Modifier.align(Alignment.CenterStart)
              .fillMaxHeight(0.7f)
              .width(36.dp)
              .testTag("prev_page_tap")
              .clickable(onClick = onTapTurnBackward)
        )
      }
      if (currentIndex < pages.lastIndex) {
        Box(
          modifier =
            Modifier.align(Alignment.CenterEnd)
              .fillMaxHeight(0.7f)
              .width(36.dp)
              .testTag("next_page_tap")
              .clickable(onClick = onTapTurnForward)
        )
      }
    }
  }
}

@Composable
private fun DoublePageSpreadContent(
  album: Album,
  pages: List<BookPage>,
  leftPageIndex: Int,
  curlProgress: Float,
  turnDirection: Int,
  curlAnchorY: Float,
  density: Float,
  isEditMode: Boolean,
  isDrawingMode: Boolean,
  activeBrushTool: DrawingBrushTool,
  activeBrushColorHex: Long,
  snapEnabled: Boolean,
  hapticsEnabled: Boolean,
  selectedElementId: String?,
  allAlbumElements: List<PageElement>,
  resolveImageFile: (String?, String?) -> File?,
  onSelectElement: (String?) -> Unit,
  onMoveResizeRotateElement: (PageElement) -> Unit,
  onAddDrawStroke: (DrawingStroke) -> Unit,
  onTapPhotoInReadMode: (PageElement) -> Unit,
  onTapEmptySlotInEditMode: () -> Unit,
  onToggleBookmark: (Int) -> Unit,
  onTapTurnBackward: () -> Unit,
  onTapTurnForward: () -> Unit,
  onTapBackgroundInReadMode: () -> Unit,
) {
  val leftPage = pages.getOrNull(leftPageIndex)
  val rightPage = pages.getOrNull(leftPageIndex + 1)
  val nextLeftPage = pages.getOrNull(leftPageIndex + 2)
  val nextRightPage = pages.getOrNull(leftPageIndex + 3)
  val prevLeftPage = pages.getOrNull(leftPageIndex - 2)
  val prevRightPage = pages.getOrNull(leftPageIndex - 1)

  val grabTiltX =
    if (turnDirection != 0) (0.5f - curlAnchorY) * 8f * sin(curlProgress * Math.PI).toFloat()
    else 0f

  Box(modifier = Modifier.fillMaxSize()) {
    Row(modifier = Modifier.fillMaxSize()) {
      Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
        val visibleLeft =
          if (turnDirection == -1 && prevLeftPage != null) prevLeftPage else leftPage
        if (visibleLeft != null) {
          BookPageRenderer(
            albumId = album.id,
            page = visibleLeft,
            isEditMode = isEditMode && turnDirection == 0,
            isDrawingMode = isDrawingMode && turnDirection == 0,
            activeBrushTool = activeBrushTool,
            activeBrushColorHex = activeBrushColorHex,
            snapEnabled = snapEnabled,
            hapticsEnabled = hapticsEnabled,
            selectedElementId = selectedElementId,
            allAlbumElements = allAlbumElements,
            resolveImageFile = resolveImageFile,
            onSelectElement = onSelectElement,
            onMoveResizeRotateElement = onMoveResizeRotateElement,
            onAddDrawStroke = onAddDrawStroke,
            onTapPhotoInReadMode = onTapPhotoInReadMode,
            onTapEmptySlotInEditMode = onTapEmptySlotInEditMode,
            onTapBackgroundInReadMode = onTapBackgroundInReadMode,
          )
        } else {
          Box(modifier = Modifier.fillMaxSize().background(Color(0xFFF3EBDA)))
        }
      }

      Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
        val underRight =
          if (turnDirection == 1) nextRightPage else rightPage
        if (underRight != null) {
          BookPageRenderer(
            albumId = album.id,
            page = underRight,
            isEditMode = isEditMode && turnDirection == 0,
            isDrawingMode = isDrawingMode && turnDirection == 0,
            activeBrushTool = activeBrushTool,
            activeBrushColorHex = activeBrushColorHex,
            snapEnabled = snapEnabled,
            hapticsEnabled = hapticsEnabled,
            selectedElementId = selectedElementId,
            allAlbumElements = allAlbumElements,
            resolveImageFile = resolveImageFile,
            onSelectElement = onSelectElement,
            onMoveResizeRotateElement = onMoveResizeRotateElement,
            onAddDrawStroke = onAddDrawStroke,
            onTapPhotoInReadMode = onTapPhotoInReadMode,
            onTapEmptySlotInEditMode = onTapEmptySlotInEditMode,
            onTapBackgroundInReadMode = onTapBackgroundInReadMode,
          )
        } else {
          Box(
            modifier = Modifier.fillMaxSize().background(Color(0xFFF3EBDA)),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "Fin del álbum",
              color = Color(0xFF7B6B5C).copy(alpha = 0.65f),
              fontSize = 13.sp,
            )
          }
        }
      }
    }

    if (turnDirection == 1 && rightPage != null && curlProgress > 0f) {
      val angle = -180f * curlProgress
      val showBack = abs(angle) > 90f
      Row(modifier = Modifier.fillMaxSize()) {
        Spacer(modifier = Modifier.weight(1f))
        Box(
          modifier =
            Modifier.weight(1f).fillMaxHeight().graphicsLayer {
              transformOrigin = TransformOrigin(0f, curlAnchorY)
              rotationY = angle
              rotationX = grabTiltX
              cameraDistance = 18f * density
            }
        ) {
          if (!showBack) {
            BookPageRenderer(
              albumId = album.id,
              page = rightPage,
              isEditMode = false,
              selectedElementId = null,
              allAlbumElements = allAlbumElements,
              resolveImageFile = resolveImageFile,
              onSelectElement = {},
              onMoveResizeRotateElement = {},
              onTapPhotoInReadMode = {},
              onTapEmptySlotInEditMode = {},
            )
          } else if (nextLeftPage != null) {
            Box(modifier = Modifier.fillMaxSize().graphicsLayer { scaleX = -1f }) {
              BookPageRenderer(
                albumId = album.id,
                page = nextLeftPage,
                isEditMode = false,
                selectedElementId = null,
                allAlbumElements = allAlbumElements,
                resolveImageFile = resolveImageFile,
                onSelectElement = {},
                onMoveResizeRotateElement = {},
                onTapPhotoInReadMode = {},
                onTapEmptySlotInEditMode = {},
              )
            }
          } else {
            PageBackSideOverlay(pageColor = Color(rightPage.backgroundColorHex), curlProgress = curlProgress)
          }
          PageCurlHighlightCanvas(curlProgress = curlProgress, isReverse = showBack)
        }
      }
    } else if (turnDirection == -1 && leftPage != null && curlProgress > 0f) {
      val angle = 180f * curlProgress
      val showBack = abs(angle) > 90f
      Row(modifier = Modifier.fillMaxSize()) {
        Box(
          modifier =
            Modifier.weight(1f).fillMaxHeight().graphicsLayer {
              transformOrigin = TransformOrigin(1f, curlAnchorY)
              rotationY = angle
              rotationX = grabTiltX
              cameraDistance = 18f * density
            }
        ) {
          if (!showBack) {
            BookPageRenderer(
              albumId = album.id,
              page = leftPage,
              isEditMode = false,
              selectedElementId = null,
              allAlbumElements = allAlbumElements,
              resolveImageFile = resolveImageFile,
              onSelectElement = {},
              onMoveResizeRotateElement = {},
              onTapPhotoInReadMode = {},
              onTapEmptySlotInEditMode = {},
            )
          } else if (prevRightPage != null) {
            Box(modifier = Modifier.fillMaxSize().graphicsLayer { scaleX = -1f }) {
              BookPageRenderer(
                albumId = album.id,
                page = prevRightPage,
                isEditMode = false,
                selectedElementId = null,
                allAlbumElements = allAlbumElements,
                resolveImageFile = resolveImageFile,
                onSelectElement = {},
                onMoveResizeRotateElement = {},
                onTapPhotoInReadMode = {},
                onTapEmptySlotInEditMode = {},
              )
            }
          } else {
            PageBackSideOverlay(pageColor = Color(leftPage.backgroundColorHex), curlProgress = curlProgress)
          }
          PageCurlHighlightCanvas(curlProgress = curlProgress, isReverse = showBack)
        }
        Spacer(modifier = Modifier.weight(1f))
      }
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
      val mid = size.width / 2f
      val gutterW = 34.dp.toPx()
      drawRect(
        brush =
          Brush.horizontalGradient(
            colors =
              listOf(
                Color.Transparent,
                Color.Black.copy(alpha = 0.22f),
                Color.Black.copy(alpha = 0.36f),
                Color.Black.copy(alpha = 0.22f),
                Color.Transparent,
              ),
            startX = mid - gutterW,
            endX = mid + gutterW,
          ),
        topLeft = Offset(mid - gutterW, 0f),
        size = Size(gutterW * 2f, size.height),
      )
      drawLine(
        color = Color.Black.copy(alpha = 0.25f),
        start = Offset(mid, 0f),
        end = Offset(mid, size.height),
        strokeWidth = 1.5f,
      )
    }

    BookmarkRibbonButton(
      isBookmarked =
        album.bookmarkedPageIndex == leftPageIndex || album.bookmarkedPageIndex == leftPageIndex + 1,
      ribbonColor = Color(album.coverDecor.bookmarkColorHex),
      onClick = { onToggleBookmark(leftPageIndex) },
      modifier = Modifier.align(Alignment.TopEnd).padding(end = 12.dp),
    )

    if (!isEditMode && turnDirection == 0) {
      if (leftPageIndex - 2 >= 0) {
        Box(
          modifier =
            Modifier.align(Alignment.CenterStart)
              .fillMaxHeight(0.75f)
              .width(36.dp)
              .clickable(onClick = onTapTurnBackward)
        )
      }
      if (leftPageIndex + 2 < pages.size) {
        Box(
          modifier =
            Modifier.align(Alignment.CenterEnd)
              .fillMaxHeight(0.75f)
              .width(36.dp)
              .clickable(onClick = onTapTurnForward)
        )
      }
    }
  }
}

@Composable
private fun PageBackSideOverlay(
  pageColor: Color,
  curlProgress: Float,
) {
  Canvas(modifier = Modifier.fillMaxSize()) {
    drawRect(
      brush =
        Brush.horizontalGradient(
          colors =
            listOf(
              pageColor.copy(alpha = 0.94f),
              Color(0xFFE7DEC9),
              Color(0xFFD6CBB5),
            )
        )
    )
    val foldPeak = (1f - curlProgress).coerceIn(0.1f, 0.9f) * size.width
    val path =
      Path().apply {
        moveTo(foldPeak, 0f)
        quadraticTo(foldPeak - 24f, size.height * 0.5f, foldPeak, size.height)
        lineTo(size.width, size.height)
        lineTo(size.width, 0f)
        close()
      }
    drawPath(
      path = path,
      brush =
        Brush.horizontalGradient(
          colors = listOf(Color.White.copy(alpha = 0.24f), Color.Black.copy(alpha = 0.08f))
        ),
    )
  }
}

@Composable
private fun PageCurlHighlightCanvas(
  curlProgress: Float,
  isReverse: Boolean,
) {
  val shade = sin(curlProgress * Math.PI).toFloat()
  Canvas(modifier = Modifier.fillMaxSize()) {
    drawRect(
      brush =
        Brush.horizontalGradient(
          colors =
            if (!isReverse) {
              listOf(
                Color.Black.copy(alpha = shade * 0.14f),
                Color.White.copy(alpha = shade * 0.22f),
                Color.Black.copy(alpha = shade * 0.26f),
              )
            } else {
              listOf(
                Color.Black.copy(alpha = shade * 0.22f),
                Color.White.copy(alpha = shade * 0.18f),
                Color.Transparent,
              )
            }
        )
    )
  }
}

@Composable
private fun BookmarkRibbonButton(
  isBookmarked: Boolean,
  ribbonColor: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  IconButton(
    onClick = onClick,
    modifier = modifier.offset(y = (-4).dp).testTag("bookmark_button"),
  ) {
    Icon(
      imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
      contentDescription = if (isBookmarked) "Quitar marcapáginas" else "Marcar esta página",
      tint = if (isBookmarked) ribbonColor else Color(0xFF8C7A6B).copy(alpha = 0.72f),
    )
  }
}
