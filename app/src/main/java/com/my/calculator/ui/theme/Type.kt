package com.my.calculator.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.my.calculator.R
import com.my.calculator.data.ThemeId

val SpaceGroteskFontFamily = FontFamily(
  Font(R.font.space_grotesk, FontWeight.Normal),
  Font(R.font.space_grotesk, FontWeight.Medium),
  Font(R.font.space_grotesk, FontWeight.SemiBold),
  Font(R.font.space_grotesk, FontWeight.Bold),
)

val PlusJakartaSansFontFamily = FontFamily(
  Font(R.font.plus_jakarta_sans, FontWeight.Normal),
  Font(R.font.plus_jakarta_sans, FontWeight.Medium),
  Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
  Font(R.font.plus_jakarta_sans, FontWeight.Bold),
)

val JetBrainsMonoFontFamily = FontFamily(
  Font(R.font.jetbrains_mono, FontWeight.Normal),
  Font(R.font.jetbrains_mono, FontWeight.Medium),
  Font(R.font.jetbrains_mono, FontWeight.SemiBold),
  Font(R.font.jetbrains_mono, FontWeight.Bold),
)

fun displayFontFor(themeId: ThemeId): FontFamily = when (themeId) {
  ThemeId.DITHERING -> JetBrainsMonoFontFamily
  ThemeId.GLASS -> PlusJakartaSansFontFamily
  ThemeId.NOTHING -> JetBrainsMonoFontFamily
  ThemeId.PIXEL -> SpaceGroteskFontFamily
  ThemeId.MINIMAL -> SpaceGroteskFontFamily
}

fun uiFontFor(themeId: ThemeId): FontFamily = when (themeId) {
  ThemeId.DITHERING -> JetBrainsMonoFontFamily
  ThemeId.GLASS -> PlusJakartaSansFontFamily
  ThemeId.NOTHING -> SpaceGroteskFontFamily
  ThemeId.PIXEL -> PlusJakartaSansFontFamily
  ThemeId.MINIMAL -> PlusJakartaSansFontFamily
}

fun typographyForTheme(themeId: ThemeId): Typography {
  val display = displayFontFor(themeId)
  val ui = uiFontFor(themeId)
  val isMono = display == JetBrainsMonoFontFamily

  return Typography(
    displayLarge = TextStyle(
      fontFamily = display,
      fontWeight = if (isMono) FontWeight.Normal else FontWeight.Medium,
      fontSize = if (isMono) 60.sp else 68.sp,
      lineHeight = if (isMono) 68.sp else 76.sp,
      letterSpacing = if (isMono) (-2.0).sp else (-1.5).sp,
      fontFeatureSettings = "tnum",
    ),
    displayMedium = TextStyle(
      fontFamily = display,
      fontWeight = FontWeight.Medium,
      fontSize = 44.sp,
      lineHeight = 52.sp,
      letterSpacing = (-1.0).sp,
      fontFeatureSettings = "tnum",
    ),
    headlineMedium = TextStyle(
      fontFamily = display,
      fontWeight = FontWeight.Medium,
      fontSize = 26.sp,
      lineHeight = 32.sp,
      letterSpacing = (-0.3).sp,
      fontFeatureSettings = "tnum",
    ),
    headlineSmall = TextStyle(
      fontFamily = display,
      fontWeight = FontWeight.Normal,
      fontSize = 21.sp,
      lineHeight = 27.sp,
      letterSpacing = 0.sp,
      fontFeatureSettings = "tnum",
    ),
    titleMedium = TextStyle(
      fontFamily = ui,
      fontWeight = FontWeight.SemiBold,
      fontSize = 16.sp,
      lineHeight = 22.sp,
      letterSpacing = if (themeId == ThemeId.NOTHING) 0.8.sp else 0.1.sp,
    ),
    titleSmall = TextStyle(
      fontFamily = display,
      fontWeight = FontWeight.SemiBold,
      fontSize = 13.sp,
      lineHeight = 18.sp,
      letterSpacing = if (themeId == ThemeId.NOTHING || themeId == ThemeId.DITHERING) 2.2.sp else 1.8.sp,
    ),
    bodyLarge = TextStyle(
      fontFamily = ui,
      fontWeight = FontWeight.Normal,
      fontSize = 15.sp,
      lineHeight = 22.sp,
      letterSpacing = 0.1.sp,
    ),
    bodyMedium = TextStyle(
      fontFamily = ui,
      fontWeight = FontWeight.Normal,
      fontSize = 13.sp,
      lineHeight = 18.sp,
      letterSpacing = 0.15.sp,
    ),
    labelLarge = TextStyle(
      fontFamily = ui,
      fontWeight = FontWeight.SemiBold,
      fontSize = 14.sp,
      lineHeight = 20.sp,
      letterSpacing = if (themeId == ThemeId.DITHERING) 0.5.sp else 0.1.sp,
    ),
    labelSmall = TextStyle(
      fontFamily = display,
      fontWeight = FontWeight.Medium,
      fontSize = 11.sp,
      lineHeight = 14.sp,
      letterSpacing = if (themeId == ThemeId.NOTHING || themeId == ThemeId.DITHERING) 1.0.sp else 0.6.sp,
    ),
  )
}
