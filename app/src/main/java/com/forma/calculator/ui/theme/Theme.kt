package com.forma.calculator.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class FormaExtendedColors(
  val isDark: Boolean,
  val digitKeySurface: Color,
  val digitKeyPressed: Color,
  val functionKeySurface: Color,
  val functionKeyPressed: Color,
  val operatorKeySurface: Color,
  val operatorKeyBorder: Color,
  val operatorKeyContent: Color,
  val keyHairline: Color,
  val accentKeySurface: Color,
  val accentKeyPressed: Color,
  val accentKeyContent: Color,
  val clearContent: Color,
  val dividerSubtle: Color,
  val displaySecondary: Color,
  val displayTertiary: Color,
)

private val DarkExtendedColors = FormaExtendedColors(
  isDark = true,
  digitKeySurface = DarkDigitKey,
  digitKeyPressed = DarkDigitKeyPressed,
  functionKeySurface = DarkFunctionKey,
  functionKeyPressed = DarkFunctionKeyPressed,
  operatorKeySurface = DarkOperatorKey,
  operatorKeyBorder = DarkOperatorKeyBorder,
  operatorKeyContent = AmberAccentDark,
  keyHairline = DarkKeyHairline,
  accentKeySurface = AmberAccentDark,
  accentKeyPressed = AmberAccentDarkPressed,
  accentKeyContent = OnAmberDark,
  clearContent = ErrorDark,
  dividerSubtle = DarkDivider,
  displaySecondary = DarkTextSecondary,
  displayTertiary = DarkTextTertiary,
)

private val LightExtendedColors = FormaExtendedColors(
  isDark = false,
  digitKeySurface = LightDigitKey,
  digitKeyPressed = LightDigitKeyPressed,
  functionKeySurface = LightFunctionKey,
  functionKeyPressed = LightFunctionKeyPressed,
  operatorKeySurface = LightOperatorKey,
  operatorKeyBorder = LightOperatorKeyBorder,
  operatorKeyContent = AmberAccentLight,
  keyHairline = LightKeyHairline,
  accentKeySurface = AmberAccentLight,
  accentKeyPressed = AmberAccentLightPressed,
  accentKeyContent = OnAmberLight,
  clearContent = ErrorLight,
  dividerSubtle = LightDivider,
  displaySecondary = LightTextSecondary,
  displayTertiary = LightTextTertiary,
)

private val FormaDarkColorScheme = darkColorScheme(
  primary = AmberAccentDark,
  onPrimary = OnAmberDark,
  primaryContainer = DarkOperatorKey,
  onPrimaryContainer = AmberAccentDark,
  secondary = DarkFunctionKey,
  onSecondary = DarkTextPrimary,
  background = ObsidianBackground,
  onBackground = DarkTextPrimary,
  surface = ObsidianSurface,
  onSurface = DarkTextPrimary,
  surfaceVariant = ObsidianSurfaceElevated,
  onSurfaceVariant = DarkTextSecondary,
  outline = DarkKeyHairline,
  outlineVariant = DarkDivider,
  error = ErrorDark,
  onError = OnAmberDark,
)

private val FormaLightColorScheme = lightColorScheme(
  primary = AmberAccentLight,
  onPrimary = OnAmberLight,
  primaryContainer = LightOperatorKey,
  onPrimaryContainer = AmberAccentLight,
  secondary = LightFunctionKey,
  onSecondary = LightTextPrimary,
  background = AlabasterBackground,
  onBackground = LightTextPrimary,
  surface = AlabasterSurface,
  onSurface = LightTextPrimary,
  surfaceVariant = AlabasterSurfaceElevated,
  onSurfaceVariant = LightTextSecondary,
  outline = LightKeyHairline,
  outlineVariant = LightDivider,
  error = ErrorLight,
  onError = OnAmberLight,
)

val LocalFormaColors = staticCompositionLocalOf { DarkExtendedColors }

object FormaTheme {
  val colors: FormaExtendedColors
    @Composable get() = LocalFormaColors.current
}

@Composable
fun FormaCalculatorTheme(
  darkTheme: Boolean = true,
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) FormaDarkColorScheme else FormaLightColorScheme
  val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

  CompositionLocalProvider(LocalFormaColors provides extendedColors) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = FormaTypography,
      shapes = FormaShapes,
      content = content,
    )
  }
}
