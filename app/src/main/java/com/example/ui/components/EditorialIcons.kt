package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.LocalAlbumTokens
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.delay

/** Cohesive brand emblem for the app's header and editorial motifs. */
@Composable
fun EditorialBookEmblemIcon(
  @Suppress("UNUSED_PARAMETER") color: Color = LocalAlbumTokens.current.goldAccent,
  modifier: Modifier = Modifier.size(30.dp),
) {
  Image(
    painter = painterResource(id = R.drawable.ic_brand_logo),
    contentDescription = "Álbum Libro",
    modifier = modifier.clip(RoundedCornerShape(8.dp)),
  )
}

/** Warm editorial shimmer skeleton box for loading states instead of harsh spinning wheels. */
@Composable
fun EditorialShimmerBox(
  modifier: Modifier = Modifier,
  cornerRadius: Int = 14,
) {
  val tokens = LocalAlbumTokens.current
  val transition = rememberInfiniteTransition(label = "editorialShimmer")
  val shift by transition.animateFloat(
    initialValue = -300f,
    targetValue = 900f,
    animationSpec = infiniteRepeatable(tween(1350, easing = LinearEasing), RepeatMode.Restart),
    label = "shimmerX",
  )
  val base = MaterialTheme.colorScheme.surfaceContainerLow
  val highlight = tokens.goldHighlight.copy(alpha = 0.22f)
  Box(
    modifier =
      modifier
        .clip(RoundedCornerShape(cornerRadius.dp))
        .background(
          Brush.linearGradient(
            colors = listOf(base, highlight, base),
            start = Offset(shift, 0f),
            end = Offset(shift + 320f, 180f),
          )
        )
  )
}

/** Discreet golden confetti overlay celebrating completed backups or newly created albums. */
@Composable
fun GoldenConfettiBurst(
  visible: Boolean,
  onFinished: () -> Unit,
  modifier: Modifier = Modifier,
) {
  if (!visible) return
  var progress by remember { mutableFloatStateOf(0f) }
  val animatedProgress by animateFloatAsState(
    targetValue = progress,
    animationSpec = tween(durationMillis = 1500, easing = LinearEasing),
    label = "confettiProgress",
  )

  val particles =
    remember {
      List(46) { idx ->
        val rng = Random(idx * 37 + 13)
        Triple(
          rng.nextFloat(), // x fraction
          0.35f + rng.nextFloat() * 0.75f, // speed multiplier
          rng.nextFloat() * 6.28f, // angle phase
        )
      }
    }

  LaunchedEffect(visible) {
    progress = 1f
    delay(1600)
    onFinished()
  }

  val tokens = LocalAlbumTokens.current
  Canvas(modifier = modifier.fillMaxSize()) {
    val alpha = (1f - animatedProgress).coerceIn(0f, 1f)
    particles.forEachIndexed { idx, (xFrac, speed, phase) ->
      val px = size.width * xFrac + sin(animatedProgress * 8f + phase) * 26f
      val py = size.height * (0.08f + animatedProgress * speed * 0.78f)
      val color =
        when (idx % 3) {
          0 -> tokens.goldHighlight.copy(alpha = alpha)
          1 -> tokens.goldAccent.copy(alpha = alpha)
          else -> Color(0xFFB43B45).copy(alpha = alpha * 0.85f)
        }
      val r = 4.dp.toPx() * (0.7f + (idx % 3) * 0.25f)
      drawCircle(
        color = color,
        radius = r * (0.6f + 0.4f * cos(animatedProgress * 10f + phase)),
        center = Offset(px, py),
      )
    }
  }
}

/** Tactile bounce + optional subtle haptic feedback for key editorial buttons. */
fun Modifier.tactilePress(hapticsEnabled: Boolean = true): Modifier = composed {
  var pressed by remember { mutableStateOf(false) }
  val scale by animateFloatAsState(
    targetValue = if (pressed) 0.96f else 1f,
    animationSpec = spring(dampingRatio = 0.65f),
    label = "tactileScale",
  )
  val haptics = LocalHapticFeedback.current
  this
    .graphicsLayer {
      scaleX = scale
      scaleY = scale
    }
    .pointerInput(hapticsEnabled) {
      detectTapGestures(
        onPress = {
          pressed = true
          if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          tryAwaitRelease()
          pressed = false
        }
      )
    }
}

/** Contextual first-time helper tip pill shown gently above tools. */
@Composable
fun ContextualTipBanner(
  visible: Boolean,
  text: String,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalAlbumTokens.current
  AnimatedVisibility(
    visible = visible,
    enter = fadeIn(),
    exit = fadeOut(),
    modifier = modifier,
  ) {
    Surface(
      shape = RoundedCornerShape(14.dp),
      color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.92f),
      tonalElevation = 2.dp,
      modifier =
        Modifier.fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 6.dp)
          .border(1.dp, tokens.goldAccent.copy(alpha = 0.35f), RoundedCornerShape(14.dp)),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
      ) {
        Icon(
          Icons.Outlined.Lightbulb,
          contentDescription = null,
          tint = tokens.goldAccent,
          modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
          text = text,
          style = MaterialTheme.typography.bodyMedium,
          modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onDismiss) {
          Icon(Icons.Outlined.Close, contentDescription = "Entendido", modifier = Modifier.size(16.dp))
        }
      }
    }
  }
}
