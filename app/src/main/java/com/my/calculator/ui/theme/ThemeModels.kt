package com.my.calculator.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import com.my.calculator.data.ThemeId

enum class ThemeDecorationStyle {
  NONE,
  HALFTONE_DOTS,
  GLASS_LAYERED,
  DOT_MATRIX,
}

@Immutable
data class CalculatorExtendedColors(
  val isDark: Boolean,
  val themeId: ThemeId,
  val decorationStyle: ThemeDecorationStyle,
  val backgroundSecondary: Color,
  val digitKeySurface: Color,
  val digitKeyPressed: Color,
  val functionKeySurface: Color,
  val functionKeyPressed: Color,
  val operatorKeySurface: Color,
  val operatorKeyBorder: Color,
  val operatorKeyContent: Color,
  val scientificKeySurface: Color,
  val scientificKeyPressed: Color,
  val scientificKeyContent: Color,
  val keyHairline: Color,
  val keyHighlightEdge: Color,
  val accentKeySurface: Color,
  val accentKeyPressed: Color,
  val accentKeyContent: Color,
  val clearContent: Color,
  val dividerSubtle: Color,
  val displaySecondary: Color,
  val displayTertiary: Color,
  val patternDotColor: Color,
  val ambientGlowTop: Color,
  val ambientGlowBottom: Color,
  val keyCornerRadius: Dp,
  val keyBorderWidth: Dp,
  val keySpacing: Dp,
)

@Immutable
data class CalculatorThemeBundle(
  val colorScheme: ColorScheme,
  val extended: CalculatorExtendedColors,
)
