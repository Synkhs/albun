package com.example.ui.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.LocalAlbumTokens
import com.example.ui.theme.PlayfairFontFamily
import kotlinx.coroutines.delay

@Composable
fun AnimatedEditorialSplash(
  onSplashFinished: () -> Unit,
) {
  val openAnim = remember { Animatable(0f) }
  val titleAlpha = remember { Animatable(0f) }
  val glintProgress = remember { Animatable(0f) }

  LaunchedEffect(Unit) {
    openAnim.animateTo(1f, tween(durationMillis = 750, easing = FastOutSlowInEasing))
    titleAlpha.animateTo(1f, tween(durationMillis = 480))
    glintProgress.animateTo(1f, tween(durationMillis = 650, easing = FastOutSlowInEasing))
    delay(320)
    onSplashFinished()
  }

  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(
          Brush.radialGradient(
            colors = listOf(Color(0xFF6B1E26), Color(0xFF3E0F14), Color(0xFF1D1011)),
            radius = 1400f,
          )
        ),
    contentAlignment = Alignment.Center,
  ) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      Box(modifier = Modifier.size(164.dp), contentAlignment = Alignment.Center) {
        Canvas(
          modifier =
            Modifier.fillMaxSize().graphicsLayer {
              alpha = (1f - titleAlpha.value).coerceIn(0f, 1f)
            }
        ) {
          val w = size.width
          val h = size.height
          val spread = 0.2f + openAnim.value * 0.8f
          val gold = Color(0xFFE3C16E)
          val goldDark = Color(0xFFB38932)
          val stroke = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)

          // Left & right opening book wings
          val leftX = w * (0.5f - 0.40f * spread)
          val rightX = w * (0.5f + 0.40f * spread)

          val leftWing =
            Path().apply {
              moveTo(w * 0.5f, h * 0.28f)
              cubicTo(w * 0.35f, h * 0.18f, leftX + w * 0.08f, h * 0.20f, leftX, h * 0.28f)
              lineTo(leftX, h * 0.78f)
              cubicTo(leftX + w * 0.08f, h * 0.70f, w * 0.35f, h * 0.68f, w * 0.5f, h * 0.78f)
            }
          val rightWing =
            Path().apply {
              moveTo(w * 0.5f, h * 0.28f)
              cubicTo(w * 0.65f, h * 0.18f, rightX - w * 0.08f, h * 0.20f, rightX, h * 0.28f)
              lineTo(rightX, h * 0.78f)
              cubicTo(rightX - w * 0.08f, h * 0.70f, w * 0.65f, h * 0.68f, w * 0.5f, h * 0.78f)
            }

          drawPath(leftWing, Color(0xFFFAF2E3).copy(alpha = 0.94f))
          drawPath(rightWing, Color(0xFFF3E6CE).copy(alpha = 0.94f))
          drawPath(leftWing, gold, style = stroke)
          drawPath(rightWing, goldDark, style = stroke)
          drawLine(gold, Offset(w * 0.5f, h * 0.28f), Offset(w * 0.5f, h * 0.78f), strokeWidth = 3.dp.toPx())

          // Red silk bookmark ribbon unfurling
          val ribbonLen = h * 0.22f * openAnim.value
          val ribbonX = w * 0.63f
          drawLine(
            color = Color(0xFFB3242E),
            start = Offset(ribbonX, h * 0.23f),
            end = Offset(ribbonX, h * 0.74f + ribbonLen * 0.6f),
            strokeWidth = 5.dp.toPx(),
            cap = StrokeCap.Round,
          )
        }

        Image(
          painter = painterResource(id = R.drawable.ic_brand_logo),
          contentDescription = "Álbum Libro",
          modifier =
            Modifier.size(144.dp).graphicsLayer {
              alpha = titleAlpha.value
              val scale = 0.92f + 0.08f * titleAlpha.value
              scaleX = scale
              scaleY = scale
            },
        )

        if (glintProgress.value > 0.01f && glintProgress.value < 0.99f) {
          Canvas(modifier = Modifier.fillMaxSize()) {
            val gx = size.width * glintProgress.value
            drawCircle(
              brush =
                Brush.radialGradient(
                  listOf(Color.White.copy(alpha = 0.65f), Color.Transparent),
                  Offset(gx, size.height * 0.45f),
                  48f,
                ),
              radius = 48f,
              center = Offset(gx, size.height * 0.45f),
            )
          }
        }
      }

      Spacer(Modifier.height(18.dp))

      Text(
        text = "Álbum Libro",
        fontFamily = PlayfairFontFamily,
        fontSize = 34.sp,
        fontWeight = FontWeight.Bold,
        color = Color(0xFFE6C674),
        modifier = Modifier.graphicsLayer { alpha = titleAlpha.value },
      )
      Spacer(Modifier.height(6.dp))
      Text(
        text = "TUS RECUERDOS ENCUADERNADOS",
        fontSize = 11.sp,
        letterSpacing = 2.4.sp,
        color = Color(0xFFF6ECDD).copy(alpha = 0.78f * titleAlpha.value),
      )
    }
  }
}

private data class OnboardingSlide(
  val icon: ImageVector,
  val title: String,
  val subtitle: String,
  val accentColor: Color,
)

@Composable
fun OnboardingScreen(
  onFinishOnboarding: () -> Unit,
) {
  val tokens = LocalAlbumTokens.current
  val slides = remember {
    listOf(
      OnboardingSlide(
        icon = Icons.Default.MenuBook,
        title = "Tu biblioteca de recuerdos",
        subtitle = "Organiza tus viajes, bodas y momentos en libros físicos sobre estanterías de madera con tapas grabadas en oro.",
        accentColor = Color(0xFF5A181F),
      ),
      OnboardingSlide(
        icon = Icons.Default.AutoAwesome,
        title = "Maquetación editorial y física real",
        subtitle = "Elige entre 32 plantillas, papeles con textura, pegatinas, cintas washi y pasa cada hoja con curvatura realista.",
        accentColor = Color(0xFFC8A24B),
      ),
      OnboardingSlide(
        icon = Icons.Default.Tune,
        title = "Estudio fotográfico no destructivo",
        subtitle = "Edita luz, curvas, color, 34 filtros de película y marcos conservando siempre tu fotografía original.",
        accentColor = Color(0xFF1E3046),
      ),
      OnboardingSlide(
        icon = Icons.Default.CloudDone,
        title = "Respaldo y libros compartidos",
        subtitle = "Guarda cada libro completo en Google Drive o envía un paquete .albumlibro idéntico a quien más quieras.",
        accentColor = Color(0xFF214033),
      ),
    )
  }

  var currentSlide by remember { mutableIntStateOf(0) }
  val slide = slides[currentSlide]

  Column(
    modifier =
      Modifier.fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .statusBarsPadding()
        .navigationBarsPadding()
        .padding(24.dp),
    verticalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.End,
    ) {
      TextButton(
        onClick = onFinishOnboarding,
        modifier = Modifier.testTag("skip_onboarding_button"),
      ) {
        Text("Saltar")
      }
    }

    AnimatedContent(
      targetState = slide,
      label = "onboardingSlide",
      modifier = Modifier.weight(1f),
    ) { item ->
      Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Surface(
          shape = CircleShape,
          color = item.accentColor.copy(alpha = 0.14f),
          modifier = Modifier.size(132.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = item.icon,
              contentDescription = item.title,
              tint = item.accentColor,
              modifier = Modifier.size(62.dp),
            )
          }
        }
        Spacer(Modifier.height(34.dp))
        Text(
          text = item.title,
          style = MaterialTheme.typography.headlineMedium,
          textAlign = TextAlign.Center,
          color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(Modifier.height(14.dp))
        Text(
          text = item.subtitle,
          style = MaterialTheme.typography.bodyLarge,
          textAlign = TextAlign.Center,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(horizontal = 12.dp),
        )
      }
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        slides.indices.forEach { idx ->
          val active = idx == currentSlide
          Box(
            modifier =
              Modifier.height(8.dp)
                .width(if (active) 24.dp else 8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(if (active) tokens.goldAccent else MaterialTheme.colorScheme.outlineVariant)
          )
        }
      }
      Spacer(Modifier.height(22.dp))
      Button(
        onClick = {
          if (currentSlide < slides.lastIndex) currentSlide++ else onFinishOnboarding()
        },
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().height(54.dp).testTag("onboarding_next_button"),
      ) {
        Text(if (currentSlide < slides.lastIndex) "Continuar" else "Empezar mi biblioteca")
        Spacer(Modifier.width(8.dp))
        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
      }
    }
  }
}
