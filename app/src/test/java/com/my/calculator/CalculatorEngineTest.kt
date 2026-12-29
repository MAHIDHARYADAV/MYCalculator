package com.my.calculator

import com.my.calculator.calculator.AngleUnit
import com.my.calculator.calculator.CalculatorEngine
import com.my.calculator.calculator.CalculatorError
import com.my.calculator.calculator.CalculatorMode
import com.my.calculator.calculator.CalculatorOperation
import com.my.calculator.calculator.FormattingOptions
import com.my.calculator.calculator.ScientificFunction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
    assertEquals(CalculatorMode.STANDARD, outcome.historyEntry?.mode)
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
  fun operatorPrecedence_andParentheses() {
    enterNumber("2")
    engine.inputOperation(CalculatorOperation.ADD)
    enterNumber("3")
    engine.inputOperation(CalculatorOperation.MULTIPLY)
    enterNumber("4")
    assertEquals("14", engine.evaluate().state.displayText)

    engine.clearAll()
    engine.inputOpenParen()
    enterNumber("2")
    engine.inputOperation(CalculatorOperation.ADD)
    enterNumber("3")
    engine.inputCloseParen()
    engine.inputOperation(CalculatorOperation.MULTIPLY)
    enterNumber("4")
    assertEquals("20", engine.evaluate().state.displayText)
  }

  @Test
  fun implicitMultiplication_withConstantsAndParentheses() {
    enterNumber("2")
    engine.inputConstant("π")
    val piResult = engine.evaluate(mode = CalculatorMode.SCIENTIFIC)
    assertTrue(piResult.state.displayText.startsWith("6.283185"))
    assertEquals(CalculatorMode.SCIENTIFIC, piResult.historyEntry?.mode)

    engine.clearAll()
    enterNumber("2")
    engine.inputOpenParen()
    enterNumber("3")
    engine.inputOperation(CalculatorOperation.ADD)
    enterNumber("4")
    engine.inputCloseParen()
    assertEquals("14", engine.evaluate().state.displayText)
  }

  @Test
  fun percentage_standaloneAndArithmeticContexts() {
    enterNumber("50")
    val pctState = engine.applyPercent()
    assertEquals("0.5", pctState.previewText)
    assertEquals("0.5", engine.evaluate().state.displayText)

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
  fun applyPercent_afterOperatorDoesNotMutateLeftOperand() {
    enterNumber("200")
    engine.inputOperation(CalculatorOperation.ADD)
    val state = engine.applyPercent()
    assertEquals("200+", state.rawExpression)
  }

  @Test
  fun toggleSign_doesNotMutateLeftOperandAfterOperator() {
    enterNumber("10")
    engine.inputOperation(CalculatorOperation.ADD)
    val state = engine.toggleSign()
    assertEquals("10+(−", state.rawExpression)
    enterNumber("4")
    assertEquals("6", engine.evaluate().state.displayText)
  }

  @Test
  fun scientificTrigAndInverseTrig_inDegreesAndRadians() {
    engine.updateAngleUnit(AngleUnit.DEG)
    engine.inputFunction(ScientificFunction.SIN)
    enterNumber("30")
    engine.inputCloseParen()
    assertEquals("0.5", engine.evaluate(CalculatorMode.SCIENTIFIC).state.displayText)

    engine.clearAll()
    engine.inputFunction(ScientificFunction.COS)
    enterNumber("60")
    engine.inputCloseParen()
    assertEquals("0.5", engine.evaluate(CalculatorMode.SCIENTIFIC).state.displayText)

    engine.clearAll()
    engine.inputFunction(ScientificFunction.TAN)
    enterNumber("45")
    engine.inputCloseParen()
    assertEquals("1", engine.evaluate(CalculatorMode.SCIENTIFIC).state.displayText)

    engine.clearAll()
    engine.inputFunction(ScientificFunction.ASIN)
    enterNumber("0.5")
    engine.inputCloseParen()
    assertEquals("30", engine.evaluate(CalculatorMode.SCIENTIFIC).state.displayText)

    engine.clearAll()
    engine.inputFunction(ScientificFunction.ACOS)
    enterNumber("0.5")
    engine.inputCloseParen()
    assertEquals("60", engine.evaluate(CalculatorMode.SCIENTIFIC).state.displayText)

    engine.clearAll()
    engine.inputFunction(ScientificFunction.ATAN)
    enterNumber("1")
    engine.inputCloseParen()
    assertEquals("45", engine.evaluate(CalculatorMode.SCIENTIFIC).state.displayText)

    // Radians check: sin(pi/2) = 1
    engine.clearAll()
    engine.updateAngleUnit(AngleUnit.RAD)
    engine.inputFunction(ScientificFunction.SIN)
    engine.inputConstant("π")
    engine.inputOperation(CalculatorOperation.DIVIDE)
    enterNumber("2")
    engine.inputCloseParen()
    assertEquals("1", engine.evaluate(CalculatorMode.SCIENTIFIC).state.displayText)
  }

  @Test
  fun scientificLogsRootsPowersAbsReciprocal() {
    engine.inputFunction(ScientificFunction.LOG)
    enterNumber("100")
    engine.inputCloseParen()
    assertEquals("2", engine.evaluate(CalculatorMode.SCIENTIFIC).state.displayText)

    engine.clearAll()
    engine.inputFunction(ScientificFunction.LN)
    engine.inputConstant("e")
    engine.inputCloseParen()
    assertEquals("1", engine.evaluate(CalculatorMode.SCIENTIFIC).state.displayText)

    engine.clearAll()
    engine.inputFunction(ScientificFunction.SQRT)
    enterNumber("144")
    engine.inputCloseParen()
    assertEquals("12", engine.evaluate(CalculatorMode.SCIENTIFIC).state.displayText)

    engine.clearAll()
    engine.inputFunction(ScientificFunction.CBRT)
    enterNumber("27")
    engine.inputCloseParen()
    assertEquals("3", engine.evaluate(CalculatorMode.SCIENTIFIC).state.displayText)

    engine.clearAll()
    enterNumber("5")
    engine.inputSquare()
    assertEquals("25", engine.evaluate(CalculatorMode.SCIENTIFIC).state.displayText)

    engine.clearAll()
    enterNumber("2")
    engine.inputPower()
    enterNumber("10")
    assertEquals("1,024", engine.evaluate(CalculatorMode.SCIENTIFIC).state.displayText)

    engine.clearAll()
    enterNumber("4")
    engine.inputReciprocal()
    assertEquals("0.25", engine.evaluate(CalculatorMode.SCIENTIFIC).state.displayText)

    engine.clearAll()
    engine.inputFunction(ScientificFunction.ABS)
    enterNumber("-19")
    engine.inputCloseParen()
    assertEquals("19", engine.evaluate(CalculatorMode.SCIENTIFIC).state.displayText)
  }

  @Test
  fun factorial_handlesZeroValidDomainAndOverflow() {
    enterNumber("0")
    engine.inputFactorial()
    assertEquals("1", engine.evaluate(CalculatorMode.SCIENTIFIC).state.displayText)

    engine.clearAll()
    enterNumber("5")
    engine.inputFactorial()
    assertEquals("120", engine.evaluate(CalculatorMode.SCIENTIFIC).state.displayText)

    engine.clearAll()
    enterNumber("1.5")
    engine.inputFactorial()
    assertEquals(CalculatorError.DOMAIN_ERROR, engine.evaluate(CalculatorMode.SCIENTIFIC).state.error)

    engine.clearAll()
    enterNumber("171")
    engine.inputFactorial()
    assertEquals(CalculatorError.OVERFLOW, engine.evaluate(CalculatorMode.SCIENTIFIC).state.error)
  }

  @Test
  fun domainErrors_andUnmatchedParenthesisHandledSafely() {
    engine.inputFunction(ScientificFunction.SQRT)
    enterNumber("-4")
    engine.inputCloseParen()
    assertEquals(CalculatorError.DOMAIN_ERROR, engine.evaluate(CalculatorMode.SCIENTIFIC).state.error)

    engine.clearAll()
    engine.inputFunction(ScientificFunction.LOG)
    enterNumber("0")
    engine.inputCloseParen()
    assertEquals(CalculatorError.DOMAIN_ERROR, engine.evaluate(CalculatorMode.SCIENTIFIC).state.error)

    // Unmatched closing parenthesis via loaded expression returns clean error
    engine.loadExpression("2+3)")
    assertEquals(
      CalculatorError.UNMATCHED_PARENTHESIS,
      engine.evaluate(CalculatorMode.SCIENTIFIC).state.error,
    )
  }

  @Test
  fun backspace_deletesFunctionTokensAtomically() {
    engine.inputFunction(ScientificFunction.SIN)
    assertEquals("sin(", engine.currentState().rawExpression)
    assertEquals("", engine.backspace().rawExpression)

    engine.inputFunction(ScientificFunction.ASIN)
    assertEquals("sin⁻¹(", engine.currentState().rawExpression)
    assertEquals("", engine.backspace().rawExpression)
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
  fun undoAndRedo_restorePriorStates() {
    enterNumber("12")
    engine.inputOperation(CalculatorOperation.ADD)
    enterNumber("3")
    assertEquals("15", engine.currentState().previewText)

    assertTrue(engine.currentState().canUndo)
    val undone = engine.undo()
    assertEquals("12+", undone.rawExpression)
    assertTrue(undone.canRedo)

    val redone = engine.redo()
    assertEquals("12+3", redone.rawExpression)
  }

  @Test
  fun memoryRegister_supportsAddSubtractRecallAndClear() {
    enterNumber("25")
    val (_, saved1) = engine.memoryAdd()
    assertTrue(saved1)
    assertTrue(engine.currentState().hasMemory)
    assertEquals("25", engine.currentState().memoryDisplayText)

    engine.clearAll()
    enterNumber("10")
    val (_, saved2) = engine.memorySubtract()
    assertTrue(saved2)
    assertEquals("15", engine.currentState().memoryDisplayText)

    engine.clearAll()
    assertEquals("15", engine.memoryRecall().displayText)

    val cleared = engine.memoryClear()
    assertFalse(cleared.hasMemory)
    assertEquals("", cleared.memoryDisplayText)
  }

  @Test
  fun formattingOptions_controlPrecisionAndThousandsSeparator() {
    engine.updateFormattingOptions(FormattingOptions(decimalPrecision = 2, useThousandsSeparator = false))
    enterNumber("1234.5")
    engine.inputOperation(CalculatorOperation.ADD)
    enterNumber("0.05")
    assertEquals("1234.55", engine.evaluate().state.displayText)

    engine.updateFormattingOptions(FormattingOptions(decimalPrecision = 4, useThousandsSeparator = true))
    assertEquals("1,234.5500", engine.currentState().displayText)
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

    val recovered = engine.inputDigit("7")
    assertNull(recovered.error)
    assertEquals("7", recovered.displayText)
  }

  @Test
  fun snapshotExportAndRestore_preservesExpressionAndMemory() {
    enterNumber("42")
    engine.memoryAdd()
    engine.inputOperation(CalculatorOperation.ADD)
    enterNumber("8")
    val snapshot = engine.exportSnapshot()

    val fresh = CalculatorEngine()
    val restored = fresh.restoreSnapshot(snapshot)
    assertEquals("42+8", restored.rawExpression)
    assertTrue(restored.hasMemory)
    assertEquals("42", restored.memoryDisplayText)
    assertEquals("50", restored.previewText)
  }

  @Test
  fun loadValue_andLoadExpression_workCleanly() {
    engine.loadValue("1234.5")
    assertEquals("1,234.5", engine.currentState().displayText)

    engine.inputOperation(CalculatorOperation.ADD)
    engine.loadValue("65.5")
    assertEquals("1,300", engine.evaluate().state.displayText)

    engine.loadExpression("(2 + 3) × 4")
    assertEquals("20", engine.evaluate().state.displayText)
  }

  @Test
  fun invalidDigitInput_isIgnoredSafely() {
    engine.inputDigit("x")
    engine.inputDigit("")
    engine.inputDigit("12")
    assertEquals("0", engine.currentState().displayText)
  }
}
