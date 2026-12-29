package com.my.calculator.calculator

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.util.UUID

/**
 * Pure Kotlin calculator engine managing both Standard and Scientific expression evaluation,
 * undo/redo history snapshots, memory register (MC/MR/M+/M−), repeated equals, formatting
 * preferences, and error recovery without any Android dependencies.
 */
class CalculatorEngine(
  private val timeProvider: () -> Long = { System.currentTimeMillis() },
  private val idProvider: () -> String = { UUID.randomUUID().toString() },
) {
  companion object {
    const val MAX_INPUT_DIGITS = 15
    private const val MAX_UNDO_STEPS = 50
    private val MC = MathContext(34, RoundingMode.HALF_UP)

    private val FUNCTION_TOKENS = listOf(
      "sin⁻¹(", "cos⁻¹(", "tan⁻¹(",
      "sin(", "cos(", "tan(",
      "log(", "ln(", "abs(", "√(", "∛(",
    )
    private val BINARY_OPERATORS = setOf('+', '−', '×', '÷')
  }

  private var expression: String = ""
  private var isResultDisplayed: Boolean = false
  private var completedExpression: String = ""
  private var lastRepeatOp: CalculatorOperation? = null
  private var lastRepeatRight: String? = null
  private var lastEvaluatedRaw: String? = null
  private var memoryValue: BigDecimal? = null
  private var error: CalculatorError? = null

  private var angleUnit: AngleUnit = AngleUnit.DEG
  private var formattingOptions: FormattingOptions = FormattingOptions()

  private val undoStack = ArrayDeque<CalculatorSnapshot>()
  private val redoStack = ArrayDeque<CalculatorSnapshot>()

  fun currentState(): CalculatorState = buildState()

  fun updateAngleUnit(unit: AngleUnit): CalculatorState {
    angleUnit = unit
    return buildState()
  }

  fun updateFormattingOptions(options: FormattingOptions): CalculatorState {
    formattingOptions = options
    return buildState()
  }

  fun inputDigit(digit: String): CalculatorState {
    if (digit.length != 1 || digit[0] !in '0'..'9') return buildState()
    pushUndo()

    if (error != null || isResultDisplayed) {
      resetExpressionState()
      expression = digit
      return buildState()
    }

    val currentAtom = extractTrailingNumber(expression)
    if (currentAtom != null) {
      val digitCount = currentAtom.count { it.isDigit() }
      if (digitCount >= MAX_INPUT_DIGITS) {
        undoStack.removeLastOrNull()
        return buildState()
      }
      if (currentAtom == "0") {
        expression = expression.dropLast(1) + digit
        return buildState()
      }
    }

    expression += digit
    return buildState()
  }

  fun inputDecimal(): CalculatorState {
    pushUndo()

    if (error != null || isResultDisplayed) {
      resetExpressionState()
      expression = "0."
      return buildState()
    }

    val currentAtom = extractTrailingNumber(expression)
    if (currentAtom != null && currentAtom.contains('.')) {
      undoStack.removeLastOrNull()
      return buildState()
    }

    expression += if (currentAtom == null) {
      if (expression.endsWith(")") || expression.endsWith("π") ||
        expression.endsWith("e") || expression.endsWith("!") || expression.endsWith("%")
      ) {
        "×0."
      } else {
        "0."
      }
    } else {
      "."
    }
    return buildState()
  }

  fun inputOperation(operation: CalculatorOperation): CalculatorState {
    if (error != null) {
      // Allow recovering gracefully from an error by starting fresh with 0 + op? Better: reset to 0.
      pushUndo()
      resetExpressionState()
      expression = "0${operation.symbol}"
      return buildState()
    }

    pushUndo()

    if (isResultDisplayed) {
      isResultDisplayed = false
      completedExpression = ""
      lastRepeatOp = null
      lastRepeatRight = null
      expression = (lastEvaluatedRaw ?: expression.ifEmpty { "0" }) + operation.symbol
      return buildState()
    }

    if (expression.isEmpty()) {
      expression = "0${operation.symbol}"
      return buildState()
    }

    val lastChar = expression.last()
    when {
      lastChar in BINARY_OPERATORS -> {
        // Swap operator seamlessly without accidental duplicates (5 + − -> 5 −)
        expression = expression.dropLast(1) + operation.symbol
      }
      lastChar == '^' -> {
        if (operation == CalculatorOperation.SUBTRACT) {
          expression += "−"
        } else {
          expression = expression.dropLast(1) + operation.symbol
        }
      }
      lastChar == '(' -> {
        if (operation == CalculatorOperation.SUBTRACT) {
          expression += "−"
        } else {
          undoStack.removeLastOrNull()
          return buildState()
        }
      }
      else -> {
        expression += operation.symbol
      }
    }

    return buildState()
  }

  fun inputParenthesisSmart(): CalculatorState {
    pushUndo()
    if (error != null || isResultDisplayed) {
      resetExpressionState()
      expression = "("
      return buildState()
    }

    val openCount = countUnclosedParens(expression)
    val last = expression.lastOrNull()
    val canClose = openCount > 0 && last != null &&
      last !in BINARY_OPERATORS && last != '(' && last != '^'

    expression += if (canClose) ")" else "("
    return buildState()
  }

  fun inputOpenParen(): CalculatorState {
    pushUndo()
    if (error != null || isResultDisplayed) {
      resetExpressionState()
    }
    expression += "("
    return buildState()
  }

  fun inputCloseParen(): CalculatorState {
    val openCount = countUnclosedParens(expression)
    if (openCount <= 0 || error != null) return buildState()
    val last = expression.lastOrNull() ?: return buildState()
    if (last in BINARY_OPERATORS || last == '(' || last == '^') return buildState()
    pushUndo()
    expression += ")"
    return buildState()
  }

  fun inputFunction(function: ScientificFunction): CalculatorState {
    pushUndo()
    if (error != null) {
      resetExpressionState()
    } else if (isResultDisplayed) {
      val prior = lastEvaluatedRaw ?: expression
      resetExpressionState()
      expression = if (prior.isNotEmpty() && prior != "0") {
        "${function.token}$prior)"
      } else {
        function.token
      }
      return buildState()
    }
    expression += function.token
    return buildState()
  }

  fun inputConstant(symbol: String): CalculatorState {
    if (symbol != "π" && symbol != "e") return buildState()
    pushUndo()
    if (error != null || isResultDisplayed) {
      resetExpressionState()
    }
    expression += symbol
    return buildState()
  }

  fun inputPower(): CalculatorState {
    if (error != null) return buildState()
    pushUndo()
    if (isResultDisplayed) {
      isResultDisplayed = false
      completedExpression = ""
      expression = "${lastEvaluatedRaw ?: expression.ifEmpty { "0" }}^"
      return buildState()
    }
    if (expression.isEmpty()) {
      expression = "0^"
      return buildState()
    }
    val last = expression.last()
    if (last in BINARY_OPERATORS || last == '(') {
      undoStack.removeLastOrNull()
      return buildState()
    }
    if (last == '^') {
      undoStack.removeLastOrNull()
      return buildState()
    }
    expression += "^"
    return buildState()
  }

  fun inputSquare(): CalculatorState {
    if (error != null) return buildState()
    pushUndo()
    if (isResultDisplayed) {
      isResultDisplayed = false
      completedExpression = ""
      expression = "${lastEvaluatedRaw ?: expression.ifEmpty { "0" }}^2"
      return buildState()
    }
    if (expression.isEmpty()) {
      expression = "0^2"
      return buildState()
    }
    val last = expression.last()
    if (last in BINARY_OPERATORS || last == '(' || last == '^') {
      undoStack.removeLastOrNull()
      return buildState()
    }
    expression += "^2"
    return buildState()
  }

  fun inputReciprocal(): CalculatorState {
    if (error != null) return buildState()
    pushUndo()
    if (isResultDisplayed) {
      val base = lastEvaluatedRaw ?: expression.ifEmpty { "0" }
      isResultDisplayed = false
      completedExpression = ""
      expression = "1÷($base)"
      return buildState()
    }
    if (expression.isEmpty()) {
      expression = "1÷("
      return buildState()
    }
    expression = "1÷($expression)"
    return buildState()
  }

  fun inputFactorial(): CalculatorState {
    if (error != null) return buildState()
    pushUndo()
    if (isResultDisplayed) {
      val base = lastEvaluatedRaw ?: expression.ifEmpty { "0" }
      isResultDisplayed = false
      completedExpression = ""
      expression = "$base!"
      return buildState()
    }
    if (expression.isEmpty()) {
      undoStack.removeLastOrNull()
      return buildState()
    }
    val last = expression.last()
    if (last in BINARY_OPERATORS || last == '(' || last == '^' || last == '!') {
      undoStack.removeLastOrNull()
      return buildState()
    }
    expression += "!"
    return buildState()
  }

  fun toggleSign(): CalculatorState {
    if (error != null) return buildState()
    pushUndo()

    if (isResultDisplayed) {
      val raw = lastEvaluatedRaw ?: expression
      val parsed = raw.toBigDecimalOrNull() ?: run {
        undoStack.removeLastOrNull()
        return buildState()
      }
      if (parsed.compareTo(BigDecimal.ZERO) == 0) {
        undoStack.removeLastOrNull()
        return buildState()
      }
      val toggled = parsed.negate()
      resetExpressionState()
      expression = NumberFormatter.toCanonicalString(toggled)
      return buildState()
    }

    if (expression.isEmpty() || expression == "0") {
      undoStack.removeLastOrNull()
      return buildState()
    }

    // Never mutate left operand when awaiting the second operand; start a wrapped negative prefix
    val lastChar = expression.last()
    if (lastChar in BINARY_OPERATORS) {
      expression += "(−"
      return buildState()
    }
    if (lastChar == '(' || lastChar == '^') {
      expression += "−"
      return buildState()
    }
    if (lastChar == '−' && expression.length >= 2 &&
      (expression[expression.length - 2] == '(' || expression[expression.length - 2] == '^')
    ) {
      expression = expression.dropLast(1)
      return buildState()
    }

    // If trailing number is wrapped as `(-123` or `(-123)`, unwrap cleanly
    val wrappedNegRegex = Regex("""\(−(\d*\.?\d*)\)?$""")
    val wrappedMatch = wrappedNegRegex.find(expression)
    if (wrappedMatch != null) {
      val digits = wrappedMatch.groupValues[1]
      expression = expression.removeRange(wrappedMatch.range) + digits
      return buildState()
    }

    // If entire expression is just `-123` or `−123`, remove leading minus
    val leadingNegRegex = Regex("""^[−-](\d+\.?\d*)$""")
    val leadMatch = leadingNegRegex.find(expression)
    if (leadMatch != null) {
      expression = leadMatch.groupValues[1]
      return buildState()
    }

    // Wrap the trailing numeric literal with `(−...)` so operator precedence stays clean
    val atomStart = findTrailingAtomStart(expression)
    if (atomStart == 0) {
      val value = expression
      if (value == "0" || value == "0.") {
        undoStack.removeLastOrNull()
        return buildState()
      }
      expression = "−$value"
    } else if (atomStart > 0) {
      val atom = expression.substring(atomStart)
      if (atom == "0") {
        undoStack.removeLastOrNull()
        return buildState()
      }
      val prefix = expression.substring(0, atomStart)
      expression = "$prefix(−$atom)"
    } else {
      undoStack.removeLastOrNull()
    }

    return buildState()
  }

  fun applyPercent(): CalculatorState {
    if (error != null) return buildState()
    pushUndo()

    if (isResultDisplayed) {
      val raw = lastEvaluatedRaw ?: expression
      val parsed = raw.toBigDecimalOrNull() ?: run {
        undoStack.removeLastOrNull()
        return buildState()
      }
      val divided = parsed.divide(BigDecimal("100"), MC)
      resetExpressionState()
      expression = NumberFormatter.toCanonicalString(divided)
      return buildState()
    }

    if (expression.isEmpty()) {
      undoStack.removeLastOrNull()
      return buildState()
    }
    val last = expression.last()
    // Do not corrupt left operand if user just pressed a binary operator
    if (last in BINARY_OPERATORS || last == '(' || last == '^' || last == '%') {
      undoStack.removeLastOrNull()
      return buildState()
    }
    expression += "%"
    return buildState()
  }

  fun backspace(): CalculatorState {
    if (error != null) {
      pushUndo()
      resetExpressionState()
      return buildState()
    }

    if (expression.isEmpty()) return buildState()
    pushUndo()

    if (isResultDisplayed) {
      val raw = lastEvaluatedRaw ?: expression
      isResultDisplayed = false
      completedExpression = ""
      lastRepeatOp = null
      lastRepeatRight = null
      expression = if (raw.contains('E', ignoreCase = true)) {
        ""
      } else {
        raw.dropLast(1).let { if (it == "-" || it == "−" || it.isEmpty()) "" else it }
      }
      return buildState()
    }

    // Delete multi-character function tokens atomically (e.g., "sin(", "sin⁻¹(")
    val matchingFunc = FUNCTION_TOKENS.firstOrNull { expression.endsWith(it) }
    expression = if (matchingFunc != null) {
      expression.dropLast(matchingFunc.length)
    } else {
      expression.dropLast(1)
    }
    if (expression == "-" || expression == "−") {
      expression = ""
    }
    return buildState()
  }

  fun clearAll(): CalculatorState {
    if (expression.isNotEmpty() || error != null || isResultDisplayed) {
      pushUndo()
    }
    resetExpressionState()
    return buildState()
  }

  fun evaluate(mode: CalculatorMode = CalculatorMode.STANDARD): EvaluationOutcome {
    if (error != null) {
      return EvaluationOutcome(state = buildState(), historyEntry = null)
    }

    // Repeated '=' press (e.g., 5 + 3 = 8, = 11, = 14)
    val repeatOp = lastRepeatOp
    val repeatRight = lastRepeatRight
    if (isResultDisplayed && repeatOp != null && repeatRight != null && lastEvaluatedRaw != null) {
      val rawExpr = "${lastEvaluatedRaw}${repeatOp.symbol}$repeatRight"
      return finalizeEvaluation(rawExpr, mode, preserveRepeat = true)
    }

    if (expression.isEmpty()) {
      return EvaluationOutcome(state = buildState(), historyEntry = null)
    }

    // Friendly UX: if user enters `5+` and taps `=`, evaluate `5+5`
    val trimmed = expression.trim()
    val effectiveExpr = if (trimmed.last() in BINARY_OPERATORS) {
      val leftPart = trimmed.dropLast(1)
      "$leftPart${trimmed.last()}$leftPart"
    } else {
      trimmed
    }

    val isPlainLiteral = isSingleNumberLiteral(effectiveExpr)
    if (isPlainLiteral) {
      return when (val eval = ExpressionEvaluator.evaluate(effectiveExpr, angleUnit)) {
        is EvalResult.Success -> {
          val canonical = NumberFormatter.toCanonicalString(eval.value)
          expression = canonical
          lastEvaluatedRaw = canonical
          isResultDisplayed = false
          EvaluationOutcome(state = buildState(), historyEntry = null)
        }
        is EvalResult.Failure -> {
          error = eval.error
          completedExpression = NumberFormatter.formatExpressionForDisplay(effectiveExpr, formattingOptions)
          EvaluationOutcome(state = buildState(), historyEntry = null)
        }
      }
    }

    return finalizeEvaluation(effectiveExpr, mode, preserveRepeat = false)
  }

  private fun finalizeEvaluation(
    rawExpr: String,
    mode: CalculatorMode,
    preserveRepeat: Boolean,
  ): EvaluationOutcome {
    pushUndo()
    val displayExpr = NumberFormatter.formatExpressionForDisplay(rawExpr, formattingOptions)
    return when (val eval = ExpressionEvaluator.evaluate(rawExpr, angleUnit, autoCloseParens = true)) {
      is EvalResult.Success -> {
        val formattedResult = NumberFormatter.formatResult(eval.value, formattingOptions)
        val rawResult = NumberFormatter.toCanonicalString(eval.value)

        if (!preserveRepeat) {
          val extracted = extractTrailingBinaryOperation(rawExpr)
          lastRepeatOp = extracted?.first
          lastRepeatRight = extracted?.second
        }

        completedExpression = displayExpr
        lastEvaluatedRaw = rawResult
        expression = rawResult
        isResultDisplayed = true
        error = null

        val entry = HistoryEntry(
          id = idProvider(),
          expression = displayExpr,
          result = formattedResult,
          rawResult = rawResult,
          timestampMillis = timeProvider(),
          mode = mode,
        )
        EvaluationOutcome(state = buildState(), historyEntry = entry)
      }
      is EvalResult.Failure -> {
        undoStack.removeLastOrNull()
        error = eval.error
        completedExpression = displayExpr
        EvaluationOutcome(state = buildState(), historyEntry = null)
      }
    }
  }

  fun undo(): CalculatorState {
    val previous = undoStack.removeLastOrNull() ?: return buildState()
    redoStack.addLast(exportSnapshot())
    if (redoStack.size > MAX_UNDO_STEPS) redoStack.removeFirst()
    applySnapshot(previous)
    return buildState()
  }

  fun redo(): CalculatorState {
    val next = redoStack.removeLastOrNull() ?: return buildState()
    undoStack.addLast(exportSnapshot())
    if (undoStack.size > MAX_UNDO_STEPS) undoStack.removeFirst()
    applySnapshot(next)
    return buildState()
  }

  // Memory register operations (MC, MR, M+, M−)
  fun memoryClear(): CalculatorState {
    memoryValue = null
    return buildState()
  }

  fun memoryRecall(): CalculatorState {
    val mem = memoryValue ?: return buildState()
    val raw = NumberFormatter.toCanonicalString(mem)
    return loadValue(raw)
  }

  fun memoryAdd(): Pair<CalculatorState, Boolean> {
    val value = resolveCurrentNumericValue() ?: return buildState() to false
    val updated = (memoryValue ?: BigDecimal.ZERO).add(value, MC).stripTrailingZeros()
    memoryValue = updated
    return buildState() to true
  }

  fun memorySubtract(): Pair<CalculatorState, Boolean> {
    val value = resolveCurrentNumericValue() ?: return buildState() to false
    val updated = (memoryValue ?: BigDecimal.ZERO).subtract(value, MC).stripTrailingZeros()
    memoryValue = updated
    return buildState() to true
  }

  /**
   * Loads a numeric result (from history or clipboard paste). If the expression ends with an
   * operator or open parenthesis, appends the value; otherwise starts cleanly with it.
   */
  fun loadValue(rawValue: String): CalculatorState {
    val sanitized = rawValue.trim()
      .replace(",", "")
      .replace("−", "-")
      .replace("×10^", "E")
    val parsed = sanitized.toBigDecimalOrNull() ?: return buildState()
    val canonical = NumberFormatter.toCanonicalString(parsed)

    pushUndo()
    error = null

    val last = expression.lastOrNull()
    if (!isResultDisplayed && last != null && (last in BINARY_OPERATORS || last == '(' || last == '^')) {
      expression += if (canonical.startsWith("-")) "(−${canonical.substring(1)})" else canonical
    } else {
      resetExpressionState()
      expression = canonical
    }
    return buildState()
  }

  /**
   * Loads a full expression string (e.g., tapping "Use expression" from a history card).
   */
  fun loadExpression(expr: String): CalculatorState {
    val cleaned = expr.replace(",", "").replace(" ", "").trim()
    if (cleaned.isEmpty()) return buildState()
    pushUndo()
    resetExpressionState()
    expression = cleaned
    return buildState()
  }

  fun exportSnapshot(): CalculatorSnapshot = CalculatorSnapshot(
    expression = expression,
    isResultDisplayed = isResultDisplayed,
    completedExpression = completedExpression,
    lastRepeatOp = lastRepeatOp,
    lastRepeatRight = lastRepeatRight,
    lastEvaluatedRaw = lastEvaluatedRaw,
    memoryRaw = memoryValue?.let { NumberFormatter.toCanonicalString(it) },
    error = error,
  )

  fun restoreSnapshot(snapshot: CalculatorSnapshot): CalculatorState {
    applySnapshot(snapshot)
    undoStack.clear()
    redoStack.clear()
    return buildState()
  }

  private fun applySnapshot(snapshot: CalculatorSnapshot) {
    expression = snapshot.expression
    isResultDisplayed = snapshot.isResultDisplayed
    completedExpression = snapshot.completedExpression
    lastRepeatOp = snapshot.lastRepeatOp
    lastRepeatRight = snapshot.lastRepeatRight
    lastEvaluatedRaw = snapshot.lastEvaluatedRaw
    memoryValue = snapshot.memoryRaw?.toBigDecimalOrNull()
    error = snapshot.error
  }

  private fun pushUndo() {
    undoStack.addLast(exportSnapshot())
    if (undoStack.size > MAX_UNDO_STEPS) undoStack.removeFirst()
    redoStack.clear()
  }

  private fun resetExpressionState() {
    expression = ""
    isResultDisplayed = false
    completedExpression = ""
    lastRepeatOp = null
    lastRepeatRight = null
    lastEvaluatedRaw = null
    error = null
  }

  private fun resolveCurrentNumericValue(): BigDecimal? {
    if (error != null) return null
    val expr = expression.ifEmpty { return BigDecimal.ZERO }
    val eval = ExpressionEvaluator.evaluate(expr, angleUnit, autoCloseParens = true)
    return (eval as? EvalResult.Success)?.value
  }

  private fun computePreview(): String {
    if (error != null || isResultDisplayed || expression.isEmpty()) return ""
    if (isSingleNumberLiteral(expression)) return ""
    val last = expression.last()
    if (last in BINARY_OPERATORS || last == '(' || last == '^') return ""
    val eval = ExpressionEvaluator.evaluate(expression, angleUnit, autoCloseParens = true)
    return if (eval is EvalResult.Success) {
      NumberFormatter.formatResult(eval.value, formattingOptions)
    } else {
      ""
    }
  }

  private fun buildState(): CalculatorState {
    val activeOp = if (!isResultDisplayed && error == null) {
      expression.lastOrNull()?.let { ch -> CalculatorOperation.entries.firstOrNull { it.symbol[0] == ch } }
    } else {
      null
    }

    val display = when {
      error != null -> ""
      isResultDisplayed -> {
        val raw = lastEvaluatedRaw ?: expression
        val parsed = raw.toBigDecimalOrNull()
        if (parsed != null) NumberFormatter.formatResult(parsed, formattingOptions)
        else NumberFormatter.formatExpressionForDisplay(expression, formattingOptions)
      }
      expression.isEmpty() -> "0"
      isSingleNumberLiteral(expression) -> NumberFormatter.formatInput(expression, formattingOptions)
      else -> NumberFormatter.formatExpressionForDisplay(expression, formattingOptions)
    }

    val rawDisplay = when {
      error != null -> ""
      isResultDisplayed -> lastEvaluatedRaw ?: expression
      expression.isEmpty() -> "0"
      else -> expression
    }

    val expressionLine = when {
      error != null -> completedExpression
      isResultDisplayed -> completedExpression
      else -> ""
    }

    val memoryDisplay = memoryValue?.let {
      NumberFormatter.formatResult(it, formattingOptions)
    } ?: ""

    return CalculatorState(
      displayText = display,
      rawDisplayValue = rawDisplay,
      expressionText = expressionLine,
      rawExpression = expression,
      previewText = computePreview(),
      activeOperation = activeOp,
      error = error,
      hasPendingOperation = activeOp != null,
      isResultDisplayed = isResultDisplayed,
      hasMemory = memoryValue != null && memoryValue!!.compareTo(BigDecimal.ZERO) != 0,
      memoryDisplayText = memoryDisplay,
      canUndo = undoStack.isNotEmpty(),
      canRedo = redoStack.isNotEmpty(),
      openParenCount = countUnclosedParens(expression),
      angleUnit = angleUnit,
    )
  }

  private fun isSingleNumberLiteral(expr: String): Boolean {
    return Regex("""^[−-]?(\d+\.?\d*|\.\d+)([eE][+-]?\d+)?$""").matches(expr)
  }

  private fun extractTrailingNumber(expr: String): String? {
    val match = Regex("""(\d*\.?\d*)$""").find(expr) ?: return null
    val value = match.value
    return value.ifEmpty { null }
  }

  private fun findTrailingAtomStart(expr: String): Int {
    val match = Regex("""(\d+\.?\d*|\.\d+|π|e)$""").find(expr) ?: return -1
    return match.range.first
  }

  private fun countUnclosedParens(expr: String): Int {
    var depth = 0
    for (ch in expr) {
      when (ch) {
        '(' -> depth++
        ')' -> if (depth > 0) depth--
      }
    }
    return depth
  }

  private fun extractTrailingBinaryOperation(expr: String): Pair<CalculatorOperation, String>? {
    // Only capture clean simple `A <op> B` expressions for intuitive repeated '=' behavior
    val match = Regex("""^[−-]?(\d+\.?\d*([eE][+-]?\d+)?|\.\d+)([+−×÷])(\d+\.?\d*([eE][+-]?\d+)?|\.\d+)$""")
      .matchEntire(expr) ?: return null
    val opChar = match.groupValues[3].first()
    val right = match.groupValues[4]
    val op = CalculatorOperation.entries.firstOrNull { it.symbol.first() == opChar } ?: return null
    return op to right
  }
}
