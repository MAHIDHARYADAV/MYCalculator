package com.my.calculator.ui.theme

import android.content.Context
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.my.calculator.data.AppearanceMode
import com.my.calculator.data.ThemeId

val LocalCalculatorColors = staticCompositionLocalOf {
  resolveThemeBundle(ThemeId.MINIMAL, isDark = true, dynamicColor = false, context = null).extended
}

object CalculatorTheme {
  val colors: CalculatorExtendedColors
    @Composable get() = LocalCalculatorColors.current
}

@Composable
fun resolveIsDark(appearanceMode: AppearanceMode): Boolean {
  val systemDark = isSystemInDarkTheme()
  return when (appearanceMode) {
    AppearanceMode.DEVICE -> systemDark
    AppearanceMode.LIGHT -> false
    AppearanceMode.DARK -> true
  }
}

fun resolveThemeBundle(
  themeId: ThemeId,
  isDark: Boolean,
  dynamicColor: Boolean,
  context: Context?,
): CalculatorThemeBundle {
  return when (themeId) {
    ThemeId.DITHERING -> if (isDark) ditherDarkBundle() else ditherLightBundle()
    ThemeId.GLASS -> if (isDark) glassDarkBundle() else glassLightBundle()
    ThemeId.NOTHING -> if (isDark) nothingDarkBundle() else nothingLightBundle()
    ThemeId.PIXEL -> pixelBundle(isDark = isDark, dynamicColor = dynamicColor, context = context)
    ThemeId.MINIMAL -> if (isDark) minimalDarkBundle() else minimalLightBundle()
  }
}

@Composable
fun MYCalculatorTheme(
  themeId: ThemeId = ThemeId.MINIMAL,
  appearanceMode: AppearanceMode = AppearanceMode.DEVICE,
  dynamicColor: Boolean = true,
  content: @Composable () -> Unit,
) {
  val context = LocalContext.current
  val isDark = resolveIsDark(appearanceMode)
  val bundle = remember(themeId, isDark, dynamicColor, context) {
    resolveThemeBundle(themeId, isDark, dynamicColor, context)
  }
  val typography = remember(themeId) { typographyForTheme(themeId) }
  val shapes = remember(themeId) { shapesForTheme(themeId) }

  CompositionLocalProvider(LocalCalculatorColors provides bundle.extended) {
    MaterialTheme(
      colorScheme = bundle.colorScheme,
      typography = typography,
      shapes = shapes,
      content = content,
    )
  }
}

private fun ditherDarkBundle() = CalculatorThemeBundle(
  colorScheme = darkColorScheme(
    primary = DitherDarkText,
    onPrimary = DitherDarkBg,
    primaryContainer = DitherDarkOp,
    onPrimaryContainer = DitherDarkText,
    secondary = DitherDarkFunc,
    onSecondary = DitherDarkText,
    background = DitherDarkBg,
    onBackground = DitherDarkText,
    surface = DitherDarkSurface,
    onSurface = DitherDarkText,
    surfaceVariant = DitherDarkSurfaceVar,
    onSurfaceVariant = DitherDarkTextSec,
    outline = DitherDarkBorder,
    outlineVariant = DitherDarkBorder,
    error = DitherDarkText,
    onError = DitherDarkBg,
  ),
  extended = CalculatorExtendedColors(
    isDark = true,
    themeId = ThemeId.DITHERING,
    decorationStyle = ThemeDecorationStyle.HALFTONE_DOTS,
    backgroundSecondary = DitherDarkBg2,
    digitKeySurface = DitherDarkDigit,
    digitKeyPressed = DitherDarkDigitPressed,
    functionKeySurface = DitherDarkFunc,
    functionKeyPressed = DitherDarkFuncPressed,
    operatorKeySurface = DitherDarkOp,
    operatorKeyBorder = DitherDarkBorder,
    operatorKeyContent = DitherDarkText,
    scientificKeySurface = DitherDarkSci,
    scientificKeyPressed = DitherDarkFuncPressed,
    scientificKeyContent = DitherDarkTextSec,
    keyHairline = DitherDarkBorder,
    keyHighlightEdge = Color.Transparent,
    accentKeySurface = DitherDarkText,
    accentKeyPressed = DitherDarkTextSec,
    accentKeyContent = DitherDarkBg,
    clearContent = DitherDarkText,
    dividerSubtle = DitherDarkBorder,
    displaySecondary = DitherDarkTextSec,
    displayTertiary = DitherDarkTextTer,
    patternDotColor = DitherDarkDot,
    ambientGlowTop = Color.Transparent,
    ambientGlowBottom = Color.Transparent,
    keyCornerRadius = 8.dp,
    keyBorderWidth = 1.dp,
    keySpacing = 8.dp,
  ),
)

private fun ditherLightBundle() = CalculatorThemeBundle(
  colorScheme = lightColorScheme(
    primary = DitherLightText,
    onPrimary = DitherLightSurface,
    primaryContainer = DitherLightOp,
    onPrimaryContainer = DitherLightText,
    secondary = DitherLightFunc,
    onSecondary = DitherLightText,
    background = DitherLightBg,
    onBackground = DitherLightText,
    surface = DitherLightSurface,
    onSurface = DitherLightText,
    surfaceVariant = DitherLightSurfaceVar,
    onSurfaceVariant = DitherLightTextSec,
    outline = DitherLightBorder,
    outlineVariant = DitherLightBorder,
    error = DitherLightText,
    onError = DitherLightSurface,
  ),
  extended = CalculatorExtendedColors(
    isDark = false,
    themeId = ThemeId.DITHERING,
    decorationStyle = ThemeDecorationStyle.HALFTONE_DOTS,
    backgroundSecondary = DitherLightBg2,
    digitKeySurface = DitherLightDigit,
    digitKeyPressed = DitherLightDigitPressed,
    functionKeySurface = DitherLightFunc,
    functionKeyPressed = DitherLightFuncPressed,
    operatorKeySurface = DitherLightOp,
    operatorKeyBorder = DitherLightBorder,
    operatorKeyContent = DitherLightText,
    scientificKeySurface = DitherLightSci,
    scientificKeyPressed = DitherLightFuncPressed,
    scientificKeyContent = DitherLightTextSec,
    keyHairline = DitherLightBorder,
    keyHighlightEdge = Color.Transparent,
    accentKeySurface = DitherLightText,
    accentKeyPressed = DitherLightTextSec,
    accentKeyContent = DitherLightSurface,
    clearContent = DitherLightText,
    dividerSubtle = DitherLightBorder,
    displaySecondary = DitherLightTextSec,
    displayTertiary = DitherLightTextTer,
    patternDotColor = DitherLightDot,
    ambientGlowTop = Color.Transparent,
    ambientGlowBottom = Color.Transparent,
    keyCornerRadius = 8.dp,
    keyBorderWidth = 1.25.dp,
    keySpacing = 8.dp,
  ),
)

private fun glassDarkBundle() = CalculatorThemeBundle(
  colorScheme = darkColorScheme(
    primary = GlassDarkAccent,
    onPrimary = GlassDarkOnAccent,
    primaryContainer = GlassDarkOp,
    onPrimaryContainer = GlassDarkText,
    secondary = GlassDarkFunc,
    onSecondary = GlassDarkText,
    background = GlassDarkBg,
    onBackground = GlassDarkText,
    surface = GlassDarkSurface,
    onSurface = GlassDarkText,
    surfaceVariant = GlassDarkSurfaceVar,
    onSurfaceVariant = GlassDarkTextSec,
    outline = GlassDarkBorder,
    outlineVariant = GlassDarkBorder,
    error = Color(0xFFFF8A9B),
    onError = GlassDarkOnAccent,
  ),
  extended = CalculatorExtendedColors(
    isDark = true,
    themeId = ThemeId.GLASS,
    decorationStyle = ThemeDecorationStyle.GLASS_LAYERED,
    backgroundSecondary = GlassDarkBg2,
    digitKeySurface = GlassDarkDigitKey,
    digitKeyPressed = GlassDarkDigitPressed,
    functionKeySurface = GlassDarkFunc,
    functionKeyPressed = GlassDarkFuncPressed,
    operatorKeySurface = GlassDarkOp,
    operatorKeyBorder = GlassDarkHighlight,
    operatorKeyContent = GlassDarkAccent,
    scientificKeySurface = GlassDarkSci,
    scientificKeyPressed = GlassDarkDigitPressed,
    scientificKeyContent = GlassDarkTextSec,
    keyHairline = GlassDarkBorder,
    keyHighlightEdge = GlassDarkHighlight,
    accentKeySurface = GlassDarkAccent,
    accentKeyPressed = GlassDarkAccentPressed,
    accentKeyContent = GlassDarkOnAccent,
    clearContent = Color(0xFFFF9AA8),
    dividerSubtle = GlassDarkBorder,
    displaySecondary = GlassDarkTextSec,
    displayTertiary = GlassDarkTextTer,
    patternDotColor = Color.Transparent,
    ambientGlowTop = GlassDarkGlowTop,
    ambientGlowBottom = GlassDarkGlowBottom,
    keyCornerRadius = 20.dp,
    keyBorderWidth = 1.dp,
    keySpacing = 10.dp,
  ),
)

private fun glassLightBundle() = CalculatorThemeBundle(
  colorScheme = lightColorScheme(
    primary = GlassLightAccent,
    onPrimary = GlassLightOnAccent,
    primaryContainer = GlassLightOp,
    onPrimaryContainer = GlassLightText,
    secondary = GlassLightFunc,
    onSecondary = GlassLightText,
    background = GlassLightBg,
    onBackground = GlassLightText,
    surface = GlassLightSurface,
    onSurface = GlassLightText,
    surfaceVariant = GlassLightSurfaceVar,
    onSurfaceVariant = GlassLightTextSec,
    outline = GlassLightBorder,
    outlineVariant = GlassLightBorder,
    error = Color(0xFFC2304C),
    onError = GlassLightOnAccent,
  ),
  extended = CalculatorExtendedColors(
    isDark = false,
    themeId = ThemeId.GLASS,
    decorationStyle = ThemeDecorationStyle.GLASS_LAYERED,
    backgroundSecondary = GlassLightBg2,
    digitKeySurface = GlassLightDigitKey,
    digitKeyPressed = GlassLightDigitPressed,
    functionKeySurface = GlassLightFunc,
    functionKeyPressed = GlassLightFuncPressed,
    operatorKeySurface = GlassLightOp,
    operatorKeyBorder = GlassLightHighlight,
    operatorKeyContent = GlassLightAccent,
    scientificKeySurface = GlassLightSci,
    scientificKeyPressed = GlassLightDigitPressed,
    scientificKeyContent = GlassLightTextSec,
    keyHairline = GlassLightBorder,
    keyHighlightEdge = GlassLightHighlight,
    accentKeySurface = GlassLightAccent,
    accentKeyPressed = GlassLightAccentPressed,
    accentKeyContent = GlassLightOnAccent,
    clearContent = Color(0xFFC2304C),
    dividerSubtle = GlassLightBorder,
    displaySecondary = GlassLightTextSec,
    displayTertiary = GlassLightTextTer,
    patternDotColor = Color.Transparent,
    ambientGlowTop = GlassLightGlowTop,
    ambientGlowBottom = GlassLightGlowBottom,
    keyCornerRadius = 20.dp,
    keyBorderWidth = 1.dp,
    keySpacing = 10.dp,
  ),
)

private fun nothingDarkBundle() = CalculatorThemeBundle(
  colorScheme = darkColorScheme(
    primary = NothingRed,
    onPrimary = Color.White,
    primaryContainer = NothingDarkFunc,
    onPrimaryContainer = NothingDarkText,
    secondary = NothingDarkFunc,
    onSecondary = NothingDarkText,
    background = NothingDarkBg,
    onBackground = NothingDarkText,
    surface = NothingDarkSurface,
    onSurface = NothingDarkText,
    surfaceVariant = NothingDarkSurfaceVar,
    onSurfaceVariant = NothingDarkTextSec,
    outline = NothingDarkBorder,
    outlineVariant = NothingDarkBorder,
    error = NothingRed,
    onError = Color.White,
  ),
  extended = CalculatorExtendedColors(
    isDark = true,
    themeId = ThemeId.NOTHING,
    decorationStyle = ThemeDecorationStyle.DOT_MATRIX,
    backgroundSecondary = NothingDarkBg2,
    digitKeySurface = NothingDarkDigit,
    digitKeyPressed = NothingDarkDigitPressed,
    functionKeySurface = NothingDarkFunc,
    functionKeyPressed = NothingDarkFuncPressed,
    operatorKeySurface = NothingDarkOp,
    operatorKeyBorder = NothingDarkOpBorder,
    operatorKeyContent = NothingDarkBg,
    scientificKeySurface = NothingDarkSci,
    scientificKeyPressed = NothingDarkDigitPressed,
    scientificKeyContent = NothingDarkTextSec,
    keyHairline = NothingDarkBorder,
    keyHighlightEdge = Color.Transparent,
    accentKeySurface = NothingRed,
    accentKeyPressed = NothingRedPressed,
    accentKeyContent = Color.White,
    clearContent = NothingRed,
    dividerSubtle = NothingDarkBorder,
    displaySecondary = NothingDarkTextSec,
    displayTertiary = NothingDarkTextTer,
    patternDotColor = NothingDarkDot,
    ambientGlowTop = Color.Transparent,
    ambientGlowBottom = Color.Transparent,
    keyCornerRadius = 32.dp,
    keyBorderWidth = 0.75.dp,
    keySpacing = 10.dp,
  ),
)

private fun nothingLightBundle() = CalculatorThemeBundle(
  colorScheme = lightColorScheme(
    primary = NothingRedLight,
    onPrimary = Color.White,
    primaryContainer = NothingLightFunc,
    onPrimaryContainer = NothingLightText,
    secondary = NothingLightFunc,
    onSecondary = NothingLightText,
    background = NothingLightBg,
    onBackground = NothingLightText,
    surface = NothingLightSurface,
    onSurface = NothingLightText,
    surfaceVariant = NothingLightSurfaceVar,
    onSurfaceVariant = NothingLightTextSec,
    outline = NothingLightBorder,
    outlineVariant = NothingLightBorder,
    error = NothingRedLight,
    onError = Color.White,
  ),
  extended = CalculatorExtendedColors(
    isDark = false,
    themeId = ThemeId.NOTHING,
    decorationStyle = ThemeDecorationStyle.DOT_MATRIX,
    backgroundSecondary = NothingLightBg2,
    digitKeySurface = NothingLightDigit,
    digitKeyPressed = NothingLightDigitPressed,
    functionKeySurface = NothingLightFunc,
    functionKeyPressed = NothingLightFuncPressed,
    operatorKeySurface = NothingLightOp,
    operatorKeyBorder = NothingLightOp,
    operatorKeyContent = Color.White,
    scientificKeySurface = NothingLightSci,
    scientificKeyPressed = NothingLightDigitPressed,
    scientificKeyContent = NothingLightTextSec,
    keyHairline = NothingLightBorder,
    keyHighlightEdge = Color.Transparent,
    accentKeySurface = NothingRedLight,
    accentKeyPressed = NothingRedPressed,
    accentKeyContent = Color.White,
    clearContent = NothingRedLight,
    dividerSubtle = NothingLightBorder,
    displaySecondary = NothingLightTextSec,
    displayTertiary = NothingLightTextTer,
    patternDotColor = NothingLightDot,
    ambientGlowTop = Color.Transparent,
    ambientGlowBottom = Color.Transparent,
    keyCornerRadius = 32.dp,
    keyBorderWidth = 0.75.dp,
    keySpacing = 10.dp,
  ),
)

private fun pixelBundle(
  isDark: Boolean,
  dynamicColor: Boolean,
  context: Context?,
): CalculatorThemeBundle {
  val scheme = if (dynamicColor && context != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
    if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
  } else if (isDark) {
    darkColorScheme(
      primary = PixelDarkAccent,
      onPrimary = PixelDarkOnAccent,
      primaryContainer = PixelDarkOp,
      onPrimaryContainer = PixelDarkText,
      secondary = PixelDarkFunc,
      onSecondary = PixelDarkText,
      background = PixelDarkBg,
      onBackground = PixelDarkText,
      surface = PixelDarkSurface,
      onSurface = PixelDarkText,
      surfaceVariant = PixelDarkSurfaceVar,
      onSurfaceVariant = PixelDarkTextSec,
      outline = PixelDarkOpBorder,
      outlineVariant = PixelDarkSurfaceVar,
      error = PixelDarkError,
      onError = PixelDarkOnAccent,
    )
  } else {
    lightColorScheme(
      primary = PixelLightAccent,
      onPrimary = PixelLightOnAccent,
      primaryContainer = PixelLightOp,
      onPrimaryContainer = PixelLightText,
      secondary = PixelLightFunc,
      onSecondary = PixelLightText,
      background = PixelLightBg,
      onBackground = PixelLightText,
      surface = PixelLightSurface,
      onSurface = PixelLightText,
      surfaceVariant = PixelLightSurfaceVar,
      onSurfaceVariant = PixelLightTextSec,
      outline = PixelLightOpBorder,
      outlineVariant = PixelLightSurfaceVar,
      error = PixelLightError,
      onError = PixelLightOnAccent,
    )
  }

  return CalculatorThemeBundle(
    colorScheme = scheme,
    extended = CalculatorExtendedColors(
      isDark = isDark,
      themeId = ThemeId.PIXEL,
      decorationStyle = ThemeDecorationStyle.NONE,
      backgroundSecondary = scheme.surfaceContainerLow,
      digitKeySurface = scheme.surfaceContainerHigh,
      digitKeyPressed = scheme.surfaceContainerHighest,
      functionKeySurface = scheme.secondaryContainer,
      functionKeyPressed = scheme.secondary.copy(alpha = if (isDark) 0.35f else 0.25f),
      operatorKeySurface = scheme.primaryContainer,
      operatorKeyBorder = Color.Transparent,
      operatorKeyContent = scheme.onPrimaryContainer,
      scientificKeySurface = scheme.surfaceContainer,
      scientificKeyPressed = scheme.surfaceContainerHighest,
      scientificKeyContent = scheme.onSurfaceVariant,
      keyHairline = Color.Transparent,
      keyHighlightEdge = Color.Transparent,
      accentKeySurface = scheme.primary,
      accentKeyPressed = scheme.primary.copy(alpha = 0.84f),
      accentKeyContent = scheme.onPrimary,
      clearContent = scheme.error,
      dividerSubtle = scheme.outlineVariant,
      displaySecondary = scheme.onSurfaceVariant,
      displayTertiary = scheme.onSurfaceVariant.copy(alpha = 0.72f),
      patternDotColor = Color.Transparent,
      ambientGlowTop = Color.Transparent,
      ambientGlowBottom = Color.Transparent,
      keyCornerRadius = 28.dp,
      keyBorderWidth = 0.dp,
      keySpacing = 10.dp,
    ),
  )
}

private fun minimalDarkBundle() = CalculatorThemeBundle(
  colorScheme = darkColorScheme(
    primary = MinimalDarkAmber,
    onPrimary = MinimalDarkOnAmber,
    primaryContainer = MinimalDarkOp,
    onPrimaryContainer = MinimalDarkAmber,
    secondary = MinimalDarkFunc,
    onSecondary = MinimalDarkText,
    background = MinimalDarkBg,
    onBackground = MinimalDarkText,
    surface = MinimalDarkSurface,
    onSurface = MinimalDarkText,
    surfaceVariant = MinimalDarkSurfaceVar,
    onSurfaceVariant = MinimalDarkTextSec,
    outline = MinimalDarkBorder,
    outlineVariant = MinimalDarkDivider,
    error = MinimalDarkError,
    onError = MinimalDarkOnAmber,
  ),
  extended = CalculatorExtendedColors(
    isDark = true,
    themeId = ThemeId.MINIMAL,
    decorationStyle = ThemeDecorationStyle.NONE,
    backgroundSecondary = MinimalDarkBg2,
    digitKeySurface = MinimalDarkDigit,
    digitKeyPressed = MinimalDarkDigitPressed,
    functionKeySurface = MinimalDarkFunc,
    functionKeyPressed = MinimalDarkFuncPressed,
    operatorKeySurface = MinimalDarkOp,
    operatorKeyBorder = MinimalDarkOpBorder,
    operatorKeyContent = MinimalDarkAmber,
    scientificKeySurface = MinimalDarkSci,
    scientificKeyPressed = MinimalDarkDigitPressed,
    scientificKeyContent = MinimalDarkTextSec,
    keyHairline = MinimalDarkBorder,
    keyHighlightEdge = Color.Transparent,
    accentKeySurface = MinimalDarkAmber,
    accentKeyPressed = MinimalDarkAmberPressed,
    accentKeyContent = MinimalDarkOnAmber,
    clearContent = MinimalDarkError,
    dividerSubtle = MinimalDarkDivider,
    displaySecondary = MinimalDarkTextSec,
    displayTertiary = MinimalDarkTextTer,
    patternDotColor = Color.Transparent,
    ambientGlowTop = Color.Transparent,
    ambientGlowBottom = Color.Transparent,
    keyCornerRadius = 22.dp,
    keyBorderWidth = 0.75.dp,
    keySpacing = 10.dp,
  ),
)

private fun minimalLightBundle() = CalculatorThemeBundle(
  colorScheme = lightColorScheme(
    primary = MinimalLightAmber,
    onPrimary = MinimalLightOnAmber,
    primaryContainer = MinimalLightOp,
    onPrimaryContainer = MinimalLightAmber,
    secondary = MinimalLightFunc,
    onSecondary = MinimalLightText,
    background = MinimalLightBg,
    onBackground = MinimalLightText,
    surface = MinimalLightSurface,
    onSurface = MinimalLightText,
    surfaceVariant = MinimalLightSurfaceVar,
    onSurfaceVariant = MinimalLightTextSec,
    outline = MinimalLightBorder,
    outlineVariant = MinimalLightDivider,
    error = MinimalLightError,
    onError = MinimalLightOnAmber,
  ),
  extended = CalculatorExtendedColors(
    isDark = false,
    themeId = ThemeId.MINIMAL,
    decorationStyle = ThemeDecorationStyle.NONE,
    backgroundSecondary = MinimalLightBg2,
    digitKeySurface = MinimalLightDigit,
    digitKeyPressed = MinimalLightDigitPressed,
    functionKeySurface = MinimalLightFunc,
    functionKeyPressed = MinimalLightFuncPressed,
    operatorKeySurface = MinimalLightOp,
    operatorKeyBorder = MinimalLightOpBorder,
    operatorKeyContent = MinimalLightAmber,
    scientificKeySurface = MinimalLightSci,
    scientificKeyPressed = MinimalLightDigitPressed,
    scientificKeyContent = MinimalLightTextSec,
    keyHairline = MinimalLightBorder,
    keyHighlightEdge = Color.Transparent,
    accentKeySurface = MinimalLightAmber,
    accentKeyPressed = MinimalLightAmberPressed,
    accentKeyContent = MinimalLightOnAmber,
    clearContent = MinimalLightError,
    dividerSubtle = MinimalLightDivider,
    displaySecondary = MinimalLightTextSec,
    displayTertiary = MinimalLightTextTer,
    patternDotColor = Color.Transparent,
    ambientGlowTop = Color.Transparent,
    ambientGlowBottom = Color.Transparent,
    keyCornerRadius = 22.dp,
    keyBorderWidth = 0.75.dp,
    keySpacing = 10.dp,
  ),
)
