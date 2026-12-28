package com.forma.calculator.calculator

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.util.UUID

/**
 * Pure Kotlin calculator state machine backed by [BigDecimal] (IEEE 754 decimal128 precision).
 * Keeps all arithmetic, input sanitization, percentage semantics, repeated equals, and error
 * handling completely decoupled from Android and UI code.
 */
class CalculatorEngine(
  private val timeProvider: () -> Long = { System.currentTimeMillis() },
  private val idProvider: () -> String = { UUID.randomUUID().toString() },
) {
  companion object {
    const val MAX_INPUT_DIGITS = 15
    private const val MAX_EXPONENT_MAGNITUDE = 99
    private val MATH_CONTEXT = MathContext(34, RoundingMode.HALF_UP)
    private val ONE_HUNDRED = BigDecimal("100")
  }

  private var currentInput: String = "0"
  private var leftOperand: BigDecimal? = null
  private var pendingOperation: CalculatorOperation? = null
  private var awaitingSecondOperand: Boolean = false
  private var isResultDisplayed: Boolean = false
  private var lastOperation: CalculatorOperation? = null
  private var lastRightOperand: BigDecimal? = null
  private var error: CalculatorError? = null
  private var completedExpression: String = ""
  private var percentDisplayLabel: String? = null

  fun currentState(): CalculatorState = buildState()

  fun inputDigit(digit: String): CalculatorState {
    if (digit.length != 1 || digit[0] !in '0'..'9') {
      return buildState()
    }

    if (error != null) {
      resetInternals()
    }

    percentDisplayLabel = null

    if (isResultDisplayed) {
      resetInternals()
      currentInput = digit
      return buildState()
    }

    if (awaitingSecondOperand) {
      awaitingSecondOperand = false
      currentInput = digit
      return buildState()
    }

    // If current input was formatted scientifically, start a new number on digit press
    if (currentInput.contains("E", ignoreCase = true)) {
      currentInput = digit
      return buildState()
    }

    val digitCount = currentInput.count { it.isDigit() }
    if (digitCount >= MAX_INPUT_DIGITS) {
      return buildState()
    }

    currentInput = when {
      currentInput == "0" -> digit
      currentInput == "-0" -> "-$digit"
      else -> currentInput + digit
    }

    return buildState()
  }

  fun inputDecimal(): CalculatorState {
    if (error != null) {
      resetInternals()
      currentInput = "0."
      return buildState()
    }

    percentDisplayLabel = null

    if (isResultDisplayed) {
      resetInternals()
      currentInput = "0."
      return buildState()
    }

    if (awaitingSecondOperand) {
      awaitingSecondOperand = false
      currentInput = "0."
      return buildState()
    }

    if (currentInput.contains("E", ignoreCase = true)) {
      currentInput = "0."
      return buildState()
    }

    if (!currentInput.contains('.')) {
      currentInput += "."
    }

    return buildState()
  }

  fun inputOperation(operation: CalculatorOperation): CalculatorState {
    if (error != null) {
      return buildState()
    }

    val currentValue = parseCurrentValue() ?: run {
      error = CalculatorError.INVALID_OPERATION
      return buildState()
    }

    if (pendingOperation != null && !awaitingSecondOperand) {
      val left = leftOperand ?: currentValue
      val result = compute(left, currentValue, pendingOperation!!)
      if (result == null) {
        completedExpression = formatExpression(left, pendingOperation!!, currentValue, percentDisplayLabel)
        return buildState()
      }
      leftOperand = result
      currentInput = NumberFormatter.toCanonicalString(result)
      percentDisplayLabel = null
    } else if (leftOperand == null || isResultDisplayed) {
      leftOperand = currentValue
    }

    pendingOperation = operation
    awaitingSecondOperand = true
    isResultDisplayed = false
    completedExpression = ""
    lastOperation = null
    lastRightOperand = null
    percentDisplayLabel = null

    return buildState()
  }

  fun toggleSign(): CalculatorState {
    if (error != null) {
      return buildState()
    }

    if (currentInput == "0" || currentInput == "-0") {
      return buildState()
    }

    val parsed = parseCurrentValue() ?: return buildState()
    if (parsed.compareTo(BigDecimal.ZERO) == 0 && !currentInput.contains('.')) {
      currentInput = "0"
      return buildState()
    }

    percentDisplayLabel = null
    currentInput = if (currentInput.startsWith("-")) {
      currentInput.substring(1)
    } else {
      "-$currentInput"
    }

    if (awaitingSecondOperand) {
      leftOperand = parseCurrentValue()
    } else if (isResultDisplayed) {
      completedExpression = ""
      leftOperand = parseCurrentValue()
    }

    return buildState()
  }

  fun applyPercent(): CalculatorState {
    if (error != null) {
      return buildState()
    }

    val currentValue = parseCurrentValue() ?: run {
      error = CalculatorError.INVALID_OPERATION
      return buildState()
    }

    val pending = pendingOperation
    val left = leftOperand

    val computed = when {
      pending != null && left != null && !awaitingSecondOperand &&
        (pending == CalculatorOperation.ADD || pending == CalculatorOperation.SUBTRACT) -> {
        val label = "${NumberFormatter.formatResult(currentValue)}%"
        percentDisplayLabel = label
        left.multiply(currentValue, MATH_CONTEXT).divide(ONE_HUNDRED, MATH_CONTEXT)
      }
      else -> {
        percentDisplayLabel = null
        currentValue.divide(ONE_HUNDRED, MATH_CONTEXT)
      }
    }

    if (isOutOfRange(computed)) {
      error = CalculatorError.OVERFLOW
      return buildState()
    }

    currentInput = NumberFormatter.toCanonicalString(computed)
    if (awaitingSecondOperand) {
      // Applying % right after pressing an operator transforms the held operand
      leftOperand = computed
    }
    if (isResultDisplayed) {
      completedExpression = ""
      leftOperand = computed
    }

    return buildState()
  }

  fun backspace(): CalculatorState {
    if (error != null) {
      resetInternals()
      return buildState()
    }

    percentDisplayLabel = null

    if (awaitingSecondOperand) {
      // Allow stepping back out of a freshly chosen operator
      pendingOperation = null
      awaitingSecondOperand = false
      leftOperand = null
      return buildState()
    }

    if (isResultDisplayed) {
      completedExpression = ""
      isResultDisplayed = false
      lastOperation = null
      lastRightOperand = null
      if (currentInput.contains("E", ignoreCase = true)) {
        currentInput = "0"
        return buildState()
      }
    }

    if (currentInput.contains("E", ignoreCase = true)) {
      currentInput = "0"
      return buildState()
    }

    val trimmed = when {
      currentInput.length <= 1 -> "0"
      currentInput.length == 2 && currentInput.startsWith("-") -> "0"
      else -> currentInput.dropLast(1)
    }

    currentInput = if (trimmed == "-" || trimmed.isEmpty()) "0" else trimmed
    return buildState()
  }

  fun clearAll(): CalculatorState {
    resetInternals()
    return buildState()
  }

  fun evaluate(): EvaluationOutcome {
    if (error != null) {
      return EvaluationOutcome(state = buildState(), historyEntry = null)
    }

    val currentVal = parseCurrentValue() ?: run {
      error = CalculatorError.INVALID_OPERATION
      return EvaluationOutcome(state = buildState(), historyEntry = null)
    }

    // Case 1: Active pending operation (e.g., 5 + 3 =, or 5 + = -> 5 + 5 =)
    val activeOp = pendingOperation
    if (activeOp != null) {
      val left = leftOperand ?: currentVal
      val right = if (awaitingSecondOperand) left else currentVal
      val expression = formatExpression(left, activeOp, right, percentDisplayLabel)
      val result = compute(left, right, activeOp)
        ?: run {
          completedExpression = expression
          return EvaluationOutcome(state = buildState(), historyEntry = null)
        }

      val formattedResult = NumberFormatter.formatResult(result)
      val rawResult = NumberFormatter.toCanonicalString(result)

      lastOperation = activeOp
      lastRightOperand = right
      leftOperand = result
      pendingOperation = null
      awaitingSecondOperand = false
      isResultDisplayed = true
      completedExpression = expression
      currentInput = rawResult
      percentDisplayLabel = null

      val historyEntry = HistoryEntry(
        id = idProvider(),
        expression = expression,
        result = formattedResult,
        rawResult = rawResult,
        timestampMillis = timeProvider(),
      )
      return EvaluationOutcome(state = buildState(), historyEntry = historyEntry)
    }

    // Case 2: Repeated '=' press (e.g., 5 + 3 = 8, = 11, = 14)
    val repeatOp = lastOperation
    val repeatRight = lastRightOperand
    if (repeatOp != null && repeatRight != null && isResultDisplayed) {
      val expression = formatExpression(currentVal, repeatOp, repeatRight, null)
      val result = compute(currentVal, repeatRight, repeatOp)
        ?: run {
          completedExpression = expression
          return EvaluationOutcome(state = buildState(), historyEntry = null)
        }

      val formattedResult = NumberFormatter.formatResult(result)
      val rawResult = NumberFormatter.toCanonicalString(result)

      leftOperand = result
      completedExpression = expression
      currentInput = rawResult
      isResultDisplayed = true

      val historyEntry = HistoryEntry(
        id = idProvider(),
        expression = expression,
        result = formattedResult,
        rawResult = rawResult,
        timestampMillis = timeProvider(),
      )
      return EvaluationOutcome(state = buildState(), historyEntry = historyEntry)
    }

    // Case 3: No pending or repeated operation
    val normalized = NumberFormatter.toCanonicalString(currentVal)
    currentInput = normalized
    return EvaluationOutcome(state = buildState(), historyEntry = null)
  }

  /**
   * Loads a value (such as a tapped history entry result) into the calculator.
   * If an operator is currently pending and awaiting a second operand, it fills that operand;
   * otherwise it starts cleanly with the loaded value.
   */
  fun loadValue(rawValue: String): CalculatorState {
    val parsed = rawValue.replace(",", "").toBigDecimalOrNull() ?: return buildState()
    if (isOutOfRange(parsed)) return buildState()

    val canonical = NumberFormatter.toCanonicalString(parsed)
    error = null
    percentDisplayLabel = null

    if (pendingOperation != null && awaitingSecondOperand) {
      currentInput = canonical
      awaitingSecondOperand = false
      isResultDisplayed = false
    } else {
      resetInternals()
      currentInput = canonical
    }

    return buildState()
  }

  private fun compute(
    left: BigDecimal,
    right: BigDecimal,
    operation: CalculatorOperation,
  ): BigDecimal? {
    return try {
      val raw = when (operation) {
        CalculatorOperation.ADD -> left.add(right, MATH_CONTEXT)
        CalculatorOperation.SUBTRACT -> left.subtract(right, MATH_CONTEXT)
        CalculatorOperation.MULTIPLY -> left.multiply(right, MATH_CONTEXT)
        CalculatorOperation.DIVIDE -> {
          if (right.compareTo(BigDecimal.ZERO) == 0) {
            error = CalculatorError.DIVIDE_BY_ZERO
            return null
          }
          left.divide(right, MATH_CONTEXT)
        }
      }
      if (isOutOfRange(raw)) {
        error = CalculatorError.OVERFLOW
        return null
      }
      if (raw.compareTo(BigDecimal.ZERO) == 0) BigDecimal.ZERO else raw.stripTrailingZeros()
    } catch (_: ArithmeticException) {
      error = CalculatorError.OVERFLOW
      null
    }
  }

  private fun computePreview(): String {
    val activeOp = pendingOperation ?: return ""
    if (awaitingSecondOperand || error != null) return ""
    val left = leftOperand ?: return ""
    val right = parseCurrentValue() ?: return ""

    return try {
      val previewVal = when (activeOp) {
        CalculatorOperation.ADD -> left.add(right, MATH_CONTEXT)
        CalculatorOperation.SUBTRACT -> left.subtract(right, MATH_CONTEXT)
        CalculatorOperation.MULTIPLY -> left.multiply(right, MATH_CONTEXT)
        CalculatorOperation.DIVIDE -> {
          if (right.compareTo(BigDecimal.ZERO) == 0) return ""
          left.divide(right, MATH_CONTEXT)
        }
      }
      if (isOutOfRange(previewVal)) return ""
      NumberFormatter.formatResult(previewVal)
    } catch (_: ArithmeticException) {
      ""
    }
  }

  private fun formatExpression(
    left: BigDecimal,
    op: CalculatorOperation,
    right: BigDecimal,
    rightLabelOverride: String?,
  ): String {
    val leftFormatted = NumberFormatter.formatResult(left)
    val rightFormatted = rightLabelOverride ?: NumberFormatter.formatResult(right)
    return "$leftFormatted ${op.symbol} $rightFormatted"
  }

  private fun parseCurrentValue(): BigDecimal? {
    val sanitized = if (currentInput.endsWith(".")) {
      currentInput.dropLast(1).ifEmpty { "0" }
    } else {
      currentInput
    }
    return sanitized.toBigDecimalOrNull()
  }

  private fun isOutOfRange(value: BigDecimal): Boolean {
    if (value.compareTo(BigDecimal.ZERO) == 0) return false
    val orderOfMagnitude = value.precision() - value.scale() - 1
    return kotlin.math.abs(orderOfMagnitude) > MAX_EXPONENT_MAGNITUDE
  }

  private fun resetInternals() {
    currentInput = "0"
    leftOperand = null
    pendingOperation = null
    awaitingSecondOperand = false
    isResultDisplayed = false
    lastOperation = null
    lastRightOperand = null
    error = null
    completedExpression = ""
    percentDisplayLabel = null
  }

  private fun buildState(): CalculatorState {
    val activeOp = pendingOperation
    val display = if (isResultDisplayed || currentInput.contains("E", ignoreCase = true)) {
      val parsed = parseCurrentValue()
      if (parsed != null) NumberFormatter.formatResult(parsed) else currentInput
    } else {
      NumberFormatter.formatInput(currentInput)
    }

    val expression = when {
      error != null -> completedExpression
      isResultDisplayed -> completedExpression
      activeOp != null && leftOperand != null -> {
        val leftFormatted = NumberFormatter.formatResult(leftOperand!!)
        if (awaitingSecondOperand) {
          "$leftFormatted ${activeOp.symbol}"
        } else {
          val rightPart = percentDisplayLabel ?: NumberFormatter.formatInput(currentInput)
          "$leftFormatted ${activeOp.symbol} $rightPart"
        }
      }
      else -> ""
    }

    return CalculatorState(
      displayText = display,
      expressionText = expression,
      previewText = computePreview(),
      activeOperation = if (awaitingSecondOperand) activeOp else null,
      error = error,
      hasPendingOperation = activeOp != null,
      isResultDisplayed = isResultDisplayed,
    )
  }
}
