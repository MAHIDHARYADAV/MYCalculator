package com.my.calculator.data

import com.my.calculator.calculator.AngleUnit
import com.my.calculator.calculator.CalculatorMode
import com.my.calculator.calculator.CalculatorSnapshot
import com.my.calculator.calculator.CopyFormat
import com.my.calculator.calculator.FormattingOptions
import com.my.calculator.calculator.HistoryEntry

enum class ThemeId {
  DITHERING,
  GLASS,
  NOTHING,
  PIXEL,
  MINIMAL,
}

enum class AppearanceMode {
  DEVICE,
  LIGHT,
  DARK,
}

data class CalculatorPreferences(
  val themeId: ThemeId = ThemeId.MINIMAL,
  val appearanceMode: AppearanceMode = AppearanceMode.DEVICE,
  val dynamicColorEnabled: Boolean = true,
  val angleUnit: AngleUnit = AngleUnit.DEG,
  val decimalPrecision: Int? = null, // null = Auto
  val useThousandsSeparator: Boolean = true,
  val copyFormat: CopyFormat = CopyFormat.FORMATTED,
  val hapticsEnabled: Boolean = true,
  val soundEnabled: Boolean = false,
  val calculatorMode: CalculatorMode = CalculatorMode.STANDARD,
) {
  fun toFormattingOptions(): FormattingOptions = FormattingOptions(
    decimalPrecision = decimalPrecision,
    useThousandsSeparator = useThousandsSeparator,
  )
}

data class LoadedAppData(
  val preferences: CalculatorPreferences = CalculatorPreferences(),
  val history: List<HistoryEntry> = emptyList(),
  val session: CalculatorSnapshot = CalculatorSnapshot(),
)
