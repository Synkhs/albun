package com.example.ui.theme

import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.model.ThemeMode

@Immutable
data class AlbumDesignTokens(
  val isDark: Boolean,
  val goldAccent: Color,
  val goldHighlight: Color,
  val leatherAccent: Color,
  val shelfWoodTop: Color,
  val shelfWoodMid: Color,
  val shelfWoodBottom: Color,
  val frostedBackground: Color,
  val frostedBorder: Color,
  val shadowAmbient: Color,
  val spaceXs: Dp = 4.dp,
  val spaceSm: Dp = 8.dp,
  val spaceMd: Dp = 16.dp,
  val spaceLg: Dp = 24.dp,
  val spaceXl: Dp = 32.dp,
  val radiusSm: Dp = 8.dp,
  val radiusMd: Dp = 14.dp,
  val radiusLg: Dp = 22.dp,
)

val LocalAlbumTokens =
  staticCompositionLocalOf {
    AlbumDesignTokens(
      isDark = false,
      goldAccent = AgedGold,
      goldHighlight = AgedGoldBright,
      leatherAccent = LeatherBrown,
      shelfWoodTop = Color(0xFFA06C42),
      shelfWoodMid = Color(0xFF794C2B),
      shelfWoodBottom = Color(0xFF472A16),
      frostedBackground = PaperCream.copy(alpha = 0.86f),
      frostedBorder = AgedGold.copy(alpha = 0.30f),
      shadowAmbient = Color(0xFF2B1710).copy(alpha = 0.22f),
    )
  }

private val AlbumLightColorScheme =
  lightColorScheme(
    primary = BurgundyDeep,
    onPrimary = Color.White,
    primaryContainer = BurgundyContainer,
    onPrimaryContainer = Color(0xFF370A0F),
    secondary = LeatherBrown,
    onSecondary = Color.White,
    secondaryContainer = SoftLinen,
    onSecondaryContainer = LeatherDark,
    tertiary = AgedGold,
    onTertiary = InkCharcoal,
    tertiaryContainer = AgedGoldContainer,
    onTertiaryContainer = Color(0xFF3E2D06),
    background = PaperCream,
    onBackground = InkCharcoal,
    surface = PaperCream,
    onSurface = InkCharcoal,
    surfaceVariant = WarmParchment,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = Color(0xFFFFFDF9),
    surfaceContainerLow = WarmParchment,
    surfaceContainer = SoftLinen,
    surfaceContainerHigh = Color(0xFFE0D2C2),
    outline = Color(0xFFB5A291),
    outlineVariant = Color(0xFFDCD0C1),
  )

private val AlbumDarkColorScheme =
  darkColorScheme(
    primary = BurgundyLightDarkMode,
    onPrimary = Color(0xFF3B0C11),
    primaryContainer = BurgundyContainerDark,
    onPrimaryContainer = Color(0xFFF9DADE),
    secondary = AgedGoldBright,
    onSecondary = Color(0xFF2D2006),
    secondaryContainer = EspressoElevated,
    onSecondaryContainer = CreamText,
    tertiary = AgedGold,
    onTertiary = Color(0xFF281B04),
    tertiaryContainer = Color(0xFF463513),
    onTertiaryContainer = Color(0xFFF6E7C3),
    background = EspressoNight,
    onBackground = CreamText,
    surface = EspressoNight,
    onSurface = CreamText,
    surfaceVariant = EspressoSurface,
    onSurfaceVariant = CreamTextMuted,
    surfaceContainerLowest = Color(0xFF0E0A08),
    surfaceContainerLow = EspressoSurface,
    surfaceContainer = EspressoCard,
    surfaceContainerHigh = EspressoElevated,
    outline = Color(0xFF6F5C4E),
    outlineVariant = Color(0xFF44362C),
  )

val AlbumShapes =
  Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
  )

@Composable
fun Modifier.frostedEditorialBar(
  shape: Shape = RoundedCornerShape(0.dp),
  withBorder: Boolean = false,
): Modifier {
  val tokens = LocalAlbumTokens.current
  val base =
    this.background(
        brush =
          Brush.verticalGradient(
            listOf(
              tokens.frostedBackground,
              tokens.frostedBackground.copy(alpha = 0.94f),
            )
          ),
        shape = shape,
      )
      .let {
        if (withBorder) it.border(BorderStroke(0.75.dp, tokens.frostedBorder), shape) else it
      }
  return base
}

fun Modifier.layeredBookShadow(
  elevation: Dp = 10.dp,
  shape: Shape = RoundedCornerShape(12.dp),
  ambientColor: Color = Color(0xFF26120B),
): Modifier =
  this
    .shadow(
      elevation = elevation,
      shape = shape,
      ambientColor = ambientColor,
      spotColor = ambientColor,
    )
    .shadow(
      elevation = (elevation * 0.4f),
      shape = shape,
      ambientColor = ambientColor.copy(alpha = 0.4f),
      spotColor = ambientColor.copy(alpha = 0.4f),
    )

fun Modifier.softBlurIfSupported(radius: Float = 18f): Modifier =
  if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && radius > 0f) {
    this.graphicsLayer {
      renderEffect = RenderEffect.createBlurEffect(radius, radius, Shader.TileMode.CLAMP).asComposeRenderEffect()
    }
  } else {
    this
  }

@Composable
fun AlbumLibroTheme(
  themeMode: ThemeMode = ThemeMode.SYSTEM,
  content: @Composable () -> Unit,
) {
  val isDark =
    when (themeMode) {
      ThemeMode.SYSTEM -> isSystemInDarkTheme()
      ThemeMode.LIGHT -> false
      ThemeMode.DARK -> true
    }

  val tokens =
    if (isDark) {
      AlbumDesignTokens(
        isDark = true,
        goldAccent = AgedGoldBright,
        goldHighlight = Color(0xFFF3DCA0),
        leatherAccent = Color(0xFF8C5336),
        shelfWoodTop = Color(0xFF5D3A22),
        shelfWoodMid = Color(0xFF422817),
        shelfWoodBottom = Color(0xFF25160C),
        frostedBackground = EspressoSurface.copy(alpha = 0.88f),
        frostedBorder = AgedGold.copy(alpha = 0.25f),
        shadowAmbient = Color.Black.copy(alpha = 0.55f),
      )
    } else {
      AlbumDesignTokens(
        isDark = false,
        goldAccent = AgedGold,
        goldHighlight = AgedGoldBright,
        leatherAccent = LeatherBrown,
        shelfWoodTop = Color(0xFFA47047),
        shelfWoodMid = Color(0xFF7B4D2B),
        shelfWoodBottom = Color(0xFF4B2D18),
        frostedBackground = PaperCream.copy(alpha = 0.88f),
        frostedBorder = AgedGold.copy(alpha = 0.35f),
        shadowAmbient = Color(0xFF2B1710).copy(alpha = 0.22f),
      )
    }

  CompositionLocalProvider(LocalAlbumTokens provides tokens) {
    MaterialTheme(
      colorScheme = if (isDark) AlbumDarkColorScheme else AlbumLightColorScheme,
      typography = AlbumLibroTypography,
      shapes = AlbumShapes,
      content = content,
    )
  }
}
