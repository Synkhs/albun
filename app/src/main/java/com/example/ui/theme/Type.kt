package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.model.TextFontStyle

// 15 bundled Google Fonts for UI, book covers, and page typography
val PlayfairFontFamily = FontFamily(Font(R.font.playfair_display, FontWeight.Normal))
val CormorantFontFamily = FontFamily(Font(R.font.cormorant_garamond, FontWeight.Normal))
val LoraFontFamily = FontFamily(Font(R.font.lora, FontWeight.Normal))
val LibreBaskervilleFontFamily = FontFamily(Font(R.font.libre_baskerville, FontWeight.Normal))
val CinzelFontFamily = FontFamily(Font(R.font.cinzel, FontWeight.Normal))
val MerriweatherFontFamily = FontFamily(Font(R.font.merriweather, FontWeight.Normal))
val InterFontFamily = FontFamily(Font(R.font.inter, FontWeight.Normal))
val JakartaSansFontFamily = FontFamily(Font(R.font.plus_jakarta_sans, FontWeight.Normal))
val MontserratFontFamily = FontFamily(Font(R.font.montserrat, FontWeight.Normal))
val CaveatFontFamily = FontFamily(Font(R.font.caveat, FontWeight.Normal))
val DancingScriptFontFamily = FontFamily(Font(R.font.dancing_script, FontWeight.Normal))
val PacificoFontFamily = FontFamily(Font(R.font.pacifico, FontWeight.Normal))
val ShadowsIntoLightFontFamily = FontFamily(Font(R.font.shadows_into_light, FontWeight.Normal))
val AmaticScFontFamily = FontFamily(Font(R.font.amatic_sc, FontWeight.Normal))
val JetBrainsMonoFontFamily = FontFamily(Font(R.font.jetbrains_mono, FontWeight.Normal))

fun TextFontStyle.toFontFamily(): FontFamily =
  when (this) {
    TextFontStyle.PLAYFAIR -> PlayfairFontFamily
    TextFontStyle.CORMORANT -> CormorantFontFamily
    TextFontStyle.LORA -> LoraFontFamily
    TextFontStyle.BASKERVILLE -> LibreBaskervilleFontFamily
    TextFontStyle.CINZEL -> CinzelFontFamily
    TextFontStyle.MERRIWEATHER -> MerriweatherFontFamily
    TextFontStyle.SANS -> InterFontFamily
    TextFontStyle.JAKARTA -> JakartaSansFontFamily
    TextFontStyle.MONTSERRAT -> MontserratFontFamily
    TextFontStyle.CAVEAT -> CaveatFontFamily
    TextFontStyle.DANCING -> DancingScriptFontFamily
    TextFontStyle.PACIFICO -> PacificoFontFamily
    TextFontStyle.SHADOWS -> ShadowsIntoLightFontFamily
    TextFontStyle.AMATIC -> AmaticScFontFamily
    TextFontStyle.MONO -> JetBrainsMonoFontFamily
  }

val AlbumLibroTypography =
  Typography(
    displayLarge =
      TextStyle(
        fontFamily = PlayfairFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 36.sp,
        lineHeight = 42.sp,
      ),
    headlineLarge =
      TextStyle(
        fontFamily = PlayfairFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
      ),
    headlineMedium =
      TextStyle(
        fontFamily = PlayfairFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 24.sp,
        lineHeight = 30.sp,
      ),
    headlineSmall =
      TextStyle(
        fontFamily = CormorantFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
      ),
    titleLarge =
      TextStyle(
        fontFamily = PlayfairFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp,
        lineHeight = 25.sp,
      ),
    titleMedium =
      TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 21.sp,
      ),
    bodyLarge =
      TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
      ),
    bodyMedium =
      TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
      ),
    labelLarge =
      TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
      ),
    labelSmall =
      TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 15.sp,
      ),
  )
