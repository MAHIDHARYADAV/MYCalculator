package com.forma.calculator

import com.forma.calculator.calculator.CalculatorEngine
import com.forma.calculator.calculator.CalculatorError
import com.forma.calculator.calculator.CalculatorOperation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class CalculatorEngineTest {
  private lateinit var engine: CalculatorEngine
  private var nextId = 1

  @Before
  fun setUp() {
    nextId = 1
    engine = CalculatorEngine(
      timeProvider = { 1_700_000_000_000L },
      idProvider = { "id-${nextId++}" },
    )
  }

  private fun enterNumber(raw: String) {
    raw.forEach { ch ->
      when (ch) {
        '.' -> engine.inputDecimal()
        '-' -> engine.toggleSign()
        else -> engine.inputDigit(ch.toString())
      }
    }
  }

  @Test
  fun addition_basicAndLargeFormatting() {
    enterNumber("1250")
    engine.inputOperation(CalculatorOperation.ADD)
    enterNumber("750")
    val outcome = engine.evaluate()

    assertEquals("2,000", outcome.state.displayText)
    assertEquals("1,250 + 750", outcome.state.expressionText)
    assertNotNull(outcome.historyEntry)
    assertEquals("2,000", outcome.historyEntry?.result)
    assertEquals("2000", outcome.historyEntry?.rawResult)
    assertNull(outcome.state.error)
  }

  @Test
  fun subtraction_supportsNegativeResult() {
    enterNumber("15")
    engine.inputOperation(CalculatorOperation.SUBTRACT)
    enterNumber("42")
    val outcome = engine.evaluate()

    assertEquals("-27", outcome.state.displayText)
    assertEquals("15 − 42", outcome.state.expressionText)
  }

  @Test
  fun multiplication_basicAndZero() {
    enterNumber("125")
    engine.inputOperation(CalculatorOperation.MULTIPLY)
    enterNumber("8")
    assertEquals("1,000", engine.evaluate().state.displayText)

    engine.inputOperation(CalculatorOperation.MULTIPLY)
    enterNumber("0")
    assertEquals("0", engine.evaluate().state.displayText)
  }

  @Test
  fun division_exactAndRepeatingDecimal() {
    enterNumber("144")
    engine.inputOperation(CalculatorOperation.DIVIDE)
    enterNumber("12")
    assertEquals("12", engine.evaluate().state.displayText)

    engine.clearAll()
    enterNumber("1")
    engine.inputOperation(CalculatorOperation.DIVIDE)
    enterNumber("3")
    val result = engine.evaluate().state.displayText
    assertTrue(result.startsWith("0.333333"))
  }

  @Test
  fun decimalCalculations_avoidFloatingPointArtifacts() {
    enterNumber("0.1")
    engine.inputOperation(CalculatorOperation.ADD)
    enterNumber("0.2")
    assertEquals("0.3", engine.evaluate().state.displayText)

    engine.clearAll()
    enterNumber("1.005")
    engine.inputOperation(CalculatorOperation.MULTIPLY)
    enterNumber("100")
    assertEquals("100.5", engine.evaluate().state.displayText)
  }

  @Test
  fun decimalInput_preventsDuplicatesAndPreservesTrailingZerosWhileTyping() {
    engine.inputDecimal()
    assertEquals("0.", engine.currentState().displayText)

    engine.inputDigit("5")
    engine.inputDecimal() // duplicate decimal ignored
    engine.inputDigit("0")
    assertEquals("0.50", engine.currentState().displayText)

    engine.inputOperation(CalculatorOperation.ADD)
    engine.inputDigit("0")
    val outcome = engine.evaluate()
    assertEquals("0.5", outcome.state.displayText)
  }

  @Test
  fun leadingZeros_areNotDuplicated() {
    engine.inputDigit("0")
    engine.inputDigit("0")
    engine.inputDigit("0")
    assertEquals("0", engine.currentState().displayText)

    engine.inputDigit("7")
    assertEquals("7", engine.currentState().displayText)
  }

  @Test
  fun percentage_standaloneAndArithmeticContexts() {
    enterNumber("50")
    assertEquals("0.5", engine.applyPercent().displayText)

    // 200 + 10% = 220
    engine.clearAll()
    enterNumber("200")
    engine.inputOperation(CalculatorOperation.ADD)
    enterNumber("10")
    engine.applyPercent()
    assertEquals("220", engine.currentState().previewText)
    assertEquals("220", engine.evaluate().state.displayText)

    // 200 - 10% = 180
    engine.clearAll()
    enterNumber("200")
    engine.inputOperation(CalculatorOperation.SUBTRACT)
    enterNumber("10")
    engine.applyPercent()
    assertEquals("180", engine.evaluate().state.displayText)

    // 200 * 10% = 20
    engine.clearAll()
    enterNumber("200")
    engine.inputOperation(CalculatorOperation.MULTIPLY)
    enterNumber("10")
    engine.applyPercent()
    assertEquals("20", engine.evaluate().state.displayText)

    // 200 / 50% = 400
    engine.clearAll()
    enterNumber("200")
    engine.inputOperation(CalculatorOperation.DIVIDE)
    enterNumber("50")
    engine.applyPercent()
    assertEquals("400", engine.evaluate().state.displayText)
  }

  @Test
  fun toggleSign_handlesZeroPositiveNegativeAndAfterResult() {
    assertEquals("0", engine.toggleSign().displayText)

    enterNumber("42")
    assertEquals("-42", engine.toggleSign().displayText)
    assertEquals("42", engine.toggleSign().displayText)

    engine.inputOperation(CalculatorOperation.ADD)
    enterNumber("8")
    assertEquals("50", engine.evaluate().state.displayText)
    assertEquals("-50", engine.toggleSign().displayText)
  }

  @Test
  fun repeatedEquals_repeatsLastOperation() {
    enterNumber("5")
    engine.inputOperation(CalculatorOperation.ADD)
    enterNumber("3")
    assertEquals("8", engine.evaluate().state.displayText)
    assertEquals("11", engine.evaluate().state.displayText)
    assertEquals("14", engine.evaluate().state.displayText)
  }

  @Test
  fun chainedOperationsAndOperatorReplacement() {
    enterNumber("5")
    engine.inputOperation(CalculatorOperation.ADD)
    enterNumber("3")
    engine.inputOperation(CalculatorOperation.MULTIPLY)
    assertEquals("8", engine.currentState().displayText)
    enterNumber("2")
    assertEquals("16", engine.evaluate().state.displayText)

    // Operator replacement before second operand
    engine.clearAll()
    enterNumber("10")
    engine.inputOperation(CalculatorOperation.ADD)
    engine.inputOperation(CalculatorOperation.SUBTRACT)
    enterNumber("4")
    assertEquals("6", engine.evaluate().state.displayText)
  }

  @Test
  fun backspace_handlesDigitsNegativeOperatorAndError() {
    enterNumber("123")
    assertEquals("12", engine.backspace().displayText)
    assertEquals("1", engine.backspace().displayText)
    assertEquals("0", engine.backspace().displayText)

    enterNumber("5")
    engine.toggleSign()
    assertEquals("-5", engine.currentState().displayText)
    assertEquals("0", engine.backspace().displayText)

    // Backspace cancels a pending operator
    enterNumber("24")
    engine.inputOperation(CalculatorOperation.ADD)
    assertEquals(CalculatorOperation.ADD, engine.currentState().activeOperation)
    assertNull(engine.backspace().activeOperation)
    assertEquals("2", engine.backspace().displayText)

    // Backspace clears division-by-zero error
    engine.clearAll()
    enterNumber("8")
    engine.inputOperation(CalculatorOperation.DIVIDE)
    enterNumber("0")
    assertEquals(CalculatorError.DIVIDE_BY_ZERO, engine.evaluate().state.error)
    val cleared = engine.backspace()
    assertNull(cleared.error)
    assertEquals("0", cleared.displayText)
  }

  @Test
  fun clearAll_resetsEverything() {
    enterNumber("99")
    engine.inputOperation(CalculatorOperation.MULTIPLY)
    enterNumber("99")
    engine.evaluate()

    val cleared = engine.clearAll()
    assertEquals("0", cleared.displayText)
    assertEquals("", cleared.expressionText)
    assertEquals("", cleared.previewText)
    assertNull(cleared.activeOperation)
    assertNull(cleared.error)
  }

  @Test
  fun divisionByZero_handledSafelyAndRecoversOnNextDigit() {
    enterNumber("10")
    engine.inputOperation(CalculatorOperation.DIVIDE)
    enterNumber("0")
    val outcome = engine.evaluate()

    assertEquals(CalculatorError.DIVIDE_BY_ZERO, outcome.state.error)
    assertEquals("10 ÷ 0", outcome.state.expressionText)
    assertNull(outcome.historyEntry)

    // Entering a digit recovers cleanly
    val recovered = engine.inputDigit("7")
    assertNull(recovered.error)
    assertEquals("7", recovered.displayText)
  }

  @Test
  fun loadValue_reusesHistoryResultAsFreshOrPendingOperand() {
    engine.loadValue("1234.5")
    assertEquals("1,234.5", engine.currentState().displayText)

    engine.inputOperation(CalculatorOperation.ADD)
    engine.loadValue("65.5")
    assertEquals("1,300", engine.evaluate().state.displayText)
  }

  @Test
  fun chainedDivisionByZero_preservesExpressionAndSetsError() {
    enterNumber("9")
    engine.inputOperation(CalculatorOperation.DIVIDE)
    enterNumber("0")
    val state = engine.inputOperation(CalculatorOperation.ADD)

    assertEquals(CalculatorError.DIVIDE_BY_ZERO, state.error)
    assertEquals("9 ÷ 0", state.expressionText)
  }

  @Test
  fun livePreview_updatesAsSecondOperandChanges() {
    enterNumber("40")
    engine.inputOperation(CalculatorOperation.MULTIPLY)
    assertEquals("", engine.currentState().previewText)

    enterNumber("5")
    assertEquals("200", engine.currentState().previewText)
  }

  @Test
  fun extremeValues_formatScientificallyWithoutCrashing() {
    enterNumber("999999999")
    engine.inputOperation(CalculatorOperation.MULTIPLY)
    enterNumber("999999999")
    val result = engine.evaluate().state.displayText
    assertTrue(result.contains("×10^"))
  }

  @Test
  fun overflow_isCaughtGracefully() {
    enterNumber("100000000000000")
    for (i in 0 until 10) {
      engine.inputOperation(CalculatorOperation.MULTIPLY)
      if (engine.currentState().error != null) break
      enterNumber("100000000000000")
    }
    assertEquals(CalculatorError.OVERFLOW, engine.currentState().error)
  }

  @Test
  fun invalidDigitInput_isIgnoredSafely() {
    engine.inputDigit("x")
    engine.inputDigit("")
    engine.inputDigit("12")
    assertEquals("0", engine.currentState().displayText)
  }
}
