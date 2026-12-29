package com.my.calculator.calculator

enum class CalculatorOperation(val symbol: String) {
  ADD("+"),
  SUBTRACT("âˆ’"),
  MULTIPLY("Ã—"),
  DIVIDE("Ã·"),
}

enum class CalculatorError {
  DIVIDE_BY_ZERO,
  OVERFLOW,
  INVALID_OPERATION,
}

data class HistoryEntry(
  val id: String,
  val expression: String,
  val result: String,
  val rawResult: String,
  val timestampMillis: Long,
)

data class CalculatorState(
  val displayText: String = "0",
  val expressionText: String = "",
  val previewText: String = "",
  val activeOperation: CalculatorOperation? = null,
  val error: CalculatorError? = null,
  val hasPendingOperation: Boolean = false,
  val isResultDisplayed: Boolean = false,
)

data class EvaluationOutcome(
  val state: CalculatorState,
  val historyEntry: HistoryEntry? = null,
)

