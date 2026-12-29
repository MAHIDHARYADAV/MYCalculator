package com.my.calculator.calculator

enum class CalculatorMode {
  STANDARD,
  SCIENTIFIC,
}

enum class AngleUnit(val label: String) {
  DEG("DEG"),
  RAD("RAD"),
}

enum class CalculatorOperation(val symbol: String) {
  ADD("+"),
  SUBTRACT("−"),
  MULTIPLY("×"),
  DIVIDE("÷"),
}

enum class ScientificFunction(val token: String, val displayLabel: String) {
  SIN("sin(", "sin"),
  COS("cos(", "cos"),
  TAN("tan(", "tan"),
  ASIN("sin⁻¹(", "sin⁻¹"),
  ACOS("cos⁻¹(", "cos⁻¹"),
  ATAN("tan⁻¹(", "tan⁻¹"),
  LOG("log(", "log"),
  LN("ln(", "ln"),
  SQRT("√(", "√"),
  CBRT("∛(", "∛"),
  ABS("abs(", "|x|"),
}

enum class CalculatorError {
  DIVIDE_BY_ZERO,
  OVERFLOW,
  INVALID_OPERATION,
  DOMAIN_ERROR,
  UNMATCHED_PARENTHESIS,
}

enum class CopyFormat {
  FORMATTED,
  RAW,
}

data class FormattingOptions(
  val decimalPrecision: Int? = null, // null = Auto (up to 12 significant digits)
  val useThousandsSeparator: Boolean = true,
)

data class HistoryEntry(
  val id: String,
  val expression: String,
  val result: String,
  val rawResult: String,
  val timestampMillis: Long,
  val mode: CalculatorMode = CalculatorMode.STANDARD,
)

data class CalculatorSnapshot(
  val expression: String = "",
  val isResultDisplayed: Boolean = false,
  val completedExpression: String = "",
  val lastRepeatOp: CalculatorOperation? = null,
  val lastRepeatRight: String? = null,
  val lastEvaluatedRaw: String? = null,
  val memoryRaw: String? = null,
  val error: CalculatorError? = null,
)

data class CalculatorState(
  val displayText: String = "0",
  val rawDisplayValue: String = "0",
  val expressionText: String = "",
  val rawExpression: String = "",
  val previewText: String = "",
  val activeOperation: CalculatorOperation? = null,
  val error: CalculatorError? = null,
  val hasPendingOperation: Boolean = false,
  val isResultDisplayed: Boolean = false,
  val hasMemory: Boolean = false,
  val memoryDisplayText: String = "",
  val canUndo: Boolean = false,
  val canRedo: Boolean = false,
  val openParenCount: Int = 0,
  val angleUnit: AngleUnit = AngleUnit.DEG,
)

data class EvaluationOutcome(
  val state: CalculatorState,
  val historyEntry: HistoryEntry? = null,
)
