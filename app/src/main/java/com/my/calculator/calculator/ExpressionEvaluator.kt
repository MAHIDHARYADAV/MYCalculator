package com.my.calculator.calculator

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.cbrt
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

sealed class EvalResult {
  data class Success(val value: BigDecimal) : EvalResult()
  data class Failure(val error: CalculatorError) : EvalResult()
}

/**
 * Pure Kotlin precedence-aware expression evaluator supporting exact [BigDecimal] arithmetic,
 * contextual percentage, implicit multiplication, parentheses, scientific functions (DEG/RAD),
 * constants (π, e), powers, roots, logs, and factorials.
 */
object ExpressionEvaluator {
  private const val MAX_EXPONENT_MAGNITUDE = 99
  private const val MAX_FACTORIAL = 170
  private const val ZERO_SNAP_EPSILON = 1e-13
  private const val MAX_INT_POWER = 1000
  private val MC = MathContext(34, RoundingMode.HALF_UP)
  private val ONE_HUNDRED = BigDecimal("100")
  private val PI_DEC = BigDecimal("3.141592653589793238462643383279503")
  private val E_DEC = BigDecimal("2.718281828459045235360287471352662")

  private sealed class Token {
    data class Number(val value: BigDecimal) : Token()
    data class Op(val symbol: Char) : Token() // +, -, *, /, ^
    data class Func(val name: String) : Token()
    object LParen : Token()
    object RParen : Token()
    object Factorial : Token()
    object Percent : Token()
  }

  fun evaluate(
    rawExpression: String,
    angleUnit: AngleUnit = AngleUnit.DEG,
    autoCloseParens: Boolean = true,
  ): EvalResult {
    val cleaned = rawExpression.trim()
    if (cleaned.isEmpty()) return EvalResult.Success(BigDecimal.ZERO)

    val tokenized = tokenize(cleaned) ?: return EvalResult.Failure(CalculatorError.INVALID_OPERATION)
    if (tokenized.isEmpty()) return EvalResult.Success(BigDecimal.ZERO)

    val withImplicit = insertImplicitMultiplication(tokenized)
    val balanced = if (autoCloseParens) {
      balanceParentheses(withImplicit) ?: return EvalResult.Failure(CalculatorError.UNMATCHED_PARENTHESIS)
    } else {
      if (!areParenthesesBalanced(withImplicit)) {
        return EvalResult.Failure(CalculatorError.UNMATCHED_PARENTHESIS)
      }
      withImplicit
    }

    val parser = Parser(balanced, angleUnit)
    return try {
      val result = parser.parseExpression()
      if (!parser.isAtEnd()) {
        EvalResult.Failure(CalculatorError.INVALID_OPERATION)
      } else {
        normalizeResult(result)
      }
    } catch (e: EvalException) {
      EvalResult.Failure(e.error)
    } catch (_: ArithmeticException) {
      EvalResult.Failure(CalculatorError.OVERFLOW)
    } catch (_: NumberFormatException) {
      EvalResult.Failure(CalculatorError.INVALID_OPERATION)
    }
  }

  private class EvalException(val error: CalculatorError) : RuntimeException()

  private fun tokenize(input: String): List<Token>? {
    val tokens = mutableListOf<Token>()
    var i = 0
    while (i < input.length) {
      val ch = input[i]
      when {
        ch.isWhitespace() || ch == ',' -> i++
        ch.isDigit() || ch == '.' -> {
          val start = i
          var dotCount = 0
          while (i < input.length && (input[i].isDigit() || input[i] == '.')) {
            if (input[i] == '.') dotCount++
            if (dotCount > 1) return null
            i++
          }
          // Support scientific literal e.g. 1.2E+15 or 3.4e-5
          if (i < input.length && (input[i] == 'E' || input[i] == 'e')) {
            val expMarker = i
            var j = i + 1
            if (j < input.length && (input[j] == '+' || input[j] == '-')) j++
            val digitStart = j
            while (j < input.length && input[j].isDigit()) j++
            if (j > digitStart) {
              i = j
            } else {
              i = expMarker
            }
          }
          val literal = input.substring(start, i)
          if (literal == ".") return null
          val num = literal.toBigDecimalOrNull() ?: return null
          tokens.add(Token.Number(num))
        }
        ch == '+' -> { tokens.add(Token.Op('+')); i++ }
        ch == '-' || ch == '−' -> { tokens.add(Token.Op('-')); i++ }
        ch == '*' || ch == '×' -> { tokens.add(Token.Op('*')); i++ }
        ch == '/' || ch == '÷' -> { tokens.add(Token.Op('/')); i++ }
        ch == '^' -> { tokens.add(Token.Op('^')); i++ }
        ch == '(' -> { tokens.add(Token.LParen); i++ }
        ch == ')' -> { tokens.add(Token.RParen); i++ }
        ch == '!' -> { tokens.add(Token.Factorial); i++ }
        ch == '%' -> { tokens.add(Token.Percent); i++ }
        ch == 'π' -> { tokens.add(Token.Number(PI_DEC)); i++ }
        ch == '√' -> { tokens.add(Token.Func("sqrt")); i++ }
        ch == '∛' -> { tokens.add(Token.Func("cbrt")); i++ }
        ch.isLetter() -> {
          val start = i
          while (i < input.length && (input[i].isLetter() || input[i] == '⁻' || input[i] == '¹')) {
            i++
          }
          val word = input.substring(start, i)
          when (word.lowercase()) {
            "e" -> tokens.add(Token.Number(E_DEC))
            "pi" -> tokens.add(Token.Number(PI_DEC))
            "sin", "cos", "tan", "log", "ln", "abs", "sqrt", "cbrt", "asin", "acos", "atan" -> {
              tokens.add(Token.Func(word.lowercase()))
            }
            "sin⁻¹" -> tokens.add(Token.Func("asin"))
            "cos⁻¹" -> tokens.add(Token.Func("acos"))
            "tan⁻¹" -> tokens.add(Token.Func("atan"))
            else -> return null
          }
        }
        else -> return null
      }
    }
    return tokens
  }

  private fun insertImplicitMultiplication(tokens: List<Token>): List<Token> {
    if (tokens.size <= 1) return tokens
    val out = ArrayList<Token>(tokens.size + 4)
    for (i in tokens.indices) {
      val curr = tokens[i]
      if (i > 0) {
        val prev = tokens[i - 1]
        val prevEndsValue = prev is Token.Number ||
          prev is Token.RParen ||
          prev is Token.Factorial ||
          prev is Token.Percent
        val currStartsValue = curr is Token.Number ||
          curr is Token.LParen ||
          curr is Token.Func
        if (prevEndsValue && currStartsValue) {
          out.add(Token.Op('*'))
        }
      }
      out.add(curr)
    }
    return out
  }

  private fun areParenthesesBalanced(tokens: List<Token>): Boolean {
    var depth = 0
    for (t in tokens) {
      when (t) {
        Token.LParen -> depth++
        Token.RParen -> {
          depth--
          if (depth < 0) return false
        }
        else -> Unit
      }
    }
    return depth == 0
  }

  private fun balanceParentheses(tokens: List<Token>): List<Token>? {
    var depth = 0
    val out = tokens.toMutableList()
    for (t in tokens) {
      when (t) {
        Token.LParen -> depth++
        Token.RParen -> {
          if (depth > 0) depth-- else return null
        }
        else -> Unit
      }
    }
    repeat(depth) { out.add(Token.RParen) }
    return out
  }

  private class Parser(
    private val tokens: List<Token>,
    private val angleUnit: AngleUnit,
  ) {
    private var pos = 0

    fun isAtEnd(): Boolean = pos >= tokens.size
    private fun peek(): Token? = tokens.getOrNull(pos)
    private fun consume(): Token = tokens[pos++]

    fun parseExpression(): BigDecimal {
      var left = parseTerm()
      while (true) {
        val next = peek()
        if (next is Token.Op && (next.symbol == '+' || next.symbol == '-')) {
          consume()
          val (right, isPercent) = parseTermWithPercentFlag()
          val effectiveRight = if (isPercent) {
            // Contextual calculator percentage: 200 + 10% = 200 + (200 * 0.10) = 220
            left.multiply(right, MC)
          } else {
            right
          }
          left = if (next.symbol == '+') left.add(effectiveRight, MC) else left.subtract(effectiveRight, MC)
          checkRange(left)
        } else {
          break
        }
      }
      return left
    }

    private fun parseTerm(): BigDecimal = parseTermWithPercentFlag().first

    private fun parseTermWithPercentFlag(): Pair<BigDecimal, Boolean> {
      var (left, lastWasDirectPercent) = parsePowerWithPercentFlag()
      var multiplicativeCount = 0
      while (true) {
        val next = peek()
        if (next is Token.Op && (next.symbol == '*' || next.symbol == '/')) {
          consume()
          multiplicativeCount++
          val right = parsePower()
          left = if (next.symbol == '*') {
            left.multiply(right, MC)
          } else {
            if (right.compareTo(BigDecimal.ZERO) == 0) {
              throw EvalException(CalculatorError.DIVIDE_BY_ZERO)
            }
            left.divide(right, MC)
          }
          checkRange(left)
        } else {
          break
        }
      }
      return left to (multiplicativeCount == 0 && lastWasDirectPercent)
    }

    private fun parsePower(): BigDecimal = parsePowerWithPercentFlag().first

    private fun parsePowerWithPercentFlag(): Pair<BigDecimal, Boolean> {
      val (base, isDirectPercent) = parseUnaryWithPercentFlag()
      val next = peek()
      if (next is Token.Op && next.symbol == '^') {
        consume()
        val exponent = parsePower() // Right-associative: 2^3^2 = 2^(3^2) = 512
        return pow(base, exponent) to false
      }
      return base to isDirectPercent
    }

    private fun parseUnaryWithPercentFlag(): Pair<BigDecimal, Boolean> {
      val next = peek()
      if (next is Token.Op && (next.symbol == '+' || next.symbol == '-')) {
        consume()
        val (value, isPercent) = parseUnaryWithPercentFlag()
        return (if (next.symbol == '-') value.negate() else value) to isPercent
      }
      return parsePostfixWithPercentFlag()
    }

    private fun parsePostfixWithPercentFlag(): Pair<BigDecimal, Boolean> {
      var value = parsePrimary()
      var endedWithPercent = false
      while (true) {
        when (peek()) {
          Token.Factorial -> {
            consume()
            endedWithPercent = false
            value = factorial(value)
          }
          Token.Percent -> {
            consume()
            endedWithPercent = true
            value = value.divide(ONE_HUNDRED, MC)
            checkRange(value)
          }
          else -> break
        }
      }
      return value to endedWithPercent
    }

    private fun parsePrimary(): BigDecimal {
      val token = peek() ?: throw EvalException(CalculatorError.INVALID_OPERATION)
      return when (token) {
        is Token.Number -> {
          consume()
          token.value
        }
        is Token.Func -> {
          consume()
          val arg = if (peek() == Token.LParen) {
            consume()
            val inner = parseExpression()
            if (peek() != Token.RParen) {
              throw EvalException(CalculatorError.UNMATCHED_PARENTHESIS)
            }
            consume()
            inner
          } else {
            parsePower()
          }
          applyFunction(token.name, arg)
        }
        Token.LParen -> {
          consume()
          if (peek() == Token.RParen) {
            throw EvalException(CalculatorError.INVALID_OPERATION)
          }
          val inner = parseExpression()
          if (peek() != Token.RParen) {
            throw EvalException(CalculatorError.UNMATCHED_PARENTHESIS)
          }
          consume()
          inner
        }
        else -> throw EvalException(CalculatorError.INVALID_OPERATION)
      }
    }

    private fun applyFunction(name: String, arg: BigDecimal): BigDecimal {
      val x = arg.toDouble()
      if (!x.isFinite()) throw EvalException(CalculatorError.OVERFLOW)

      val doubleResult = when (name) {
        "sin" -> {
          if (angleUnit == AngleUnit.DEG) {
            val mod = ((x % 360.0) + 360.0) % 360.0
            if (abs(mod - 0.0) < ZERO_SNAP_EPSILON || abs(mod - 180.0) < ZERO_SNAP_EPSILON || abs(mod - 360.0) < ZERO_SNAP_EPSILON) {
              0.0
            } else {
              sin(Math.toRadians(x))
            }
          } else {
            snapZero(sin(x))
          }
        }
        "cos" -> {
          if (angleUnit == AngleUnit.DEG) {
            val mod = ((x % 360.0) + 360.0) % 360.0
            if (abs(mod - 90.0) < ZERO_SNAP_EPSILON || abs(mod - 270.0) < ZERO_SNAP_EPSILON) {
              0.0
            } else {
              cos(Math.toRadians(x))
            }
          } else {
            snapZero(cos(x))
          }
        }
        "tan" -> {
          if (angleUnit == AngleUnit.DEG) {
            val mod = ((x % 180.0) + 180.0) % 180.0
            if (abs(mod - 90.0) < ZERO_SNAP_EPSILON) {
              throw EvalException(CalculatorError.DOMAIN_ERROR)
            }
            if (abs(mod) < ZERO_SNAP_EPSILON || abs(mod - 180.0) < ZERO_SNAP_EPSILON) {
              0.0
            } else {
              tan(Math.toRadians(x))
            }
          } else {
            val c = cos(x)
            if (abs(c) < ZERO_SNAP_EPSILON) {
              throw EvalException(CalculatorError.DOMAIN_ERROR)
            }
            snapZero(tan(x))
          }
        }
        "asin" -> {
          if (x < -1.0 || x > 1.0) throw EvalException(CalculatorError.DOMAIN_ERROR)
          val rad = asin(x)
          if (angleUnit == AngleUnit.DEG) Math.toDegrees(rad) else rad
        }
        "acos" -> {
          if (x < -1.0 || x > 1.0) throw EvalException(CalculatorError.DOMAIN_ERROR)
          val rad = acos(x)
          if (angleUnit == AngleUnit.DEG) Math.toDegrees(rad) else rad
        }
        "atan" -> {
          val rad = atan(x)
          if (angleUnit == AngleUnit.DEG) Math.toDegrees(rad) else rad
        }
        "log" -> {
          if (x <= 0.0) throw EvalException(CalculatorError.DOMAIN_ERROR)
          log10(x)
        }
        "ln" -> {
          if (x <= 0.0) throw EvalException(CalculatorError.DOMAIN_ERROR)
          ln(x)
        }
        "sqrt" -> {
          if (arg.compareTo(BigDecimal.ZERO) < 0) throw EvalException(CalculatorError.DOMAIN_ERROR)
          if (arg.compareTo(BigDecimal.ZERO) == 0) return BigDecimal.ZERO
          // Use exact BigDecimal sqrt when available (Android API 33+/JVM 9+), fallback safe Double
          sqrt(x)
        }
        "cbrt" -> {
          if (arg.compareTo(BigDecimal.ZERO) == 0) return BigDecimal.ZERO
          cbrt(x)
        }
        "abs" -> return arg.abs()
        else -> throw EvalException(CalculatorError.INVALID_OPERATION)
      }

      return doubleToBigDecimal(doubleResult)
    }

    private fun pow(base: BigDecimal, exponent: BigDecimal): BigDecimal {
      // Exact BigDecimal path for manageable integer exponents
      if (exponent.stripTrailingZeros().scale() <= 0) {
        val intExp = try {
          exponent.intValueExact()
        } catch (_: ArithmeticException) {
          null
        }
        if (intExp != null && abs(intExp) <= MAX_INT_POWER) {
          if (intExp == 0) {
            return BigDecimal.ONE
          }
          if (base.compareTo(BigDecimal.ZERO) == 0 && intExp < 0) {
            throw EvalException(CalculatorError.DIVIDE_BY_ZERO)
          }
          val result = base.pow(intExp, MC)
          checkRange(result)
          return result
        }
      }

      val b = base.toDouble()
      val e = exponent.toDouble()
      if (b < 0.0) throw EvalException(CalculatorError.DOMAIN_ERROR)
      if (b == 0.0 && e < 0.0) throw EvalException(CalculatorError.DIVIDE_BY_ZERO)
      if (b == 0.0 && e == 0.0) return BigDecimal.ONE

      return doubleToBigDecimal(b.pow(e))
    }

    private fun factorial(value: BigDecimal): BigDecimal {
      if (value.compareTo(BigDecimal.ZERO) < 0) {
        throw EvalException(CalculatorError.DOMAIN_ERROR)
      }
      if (value.stripTrailingZeros().scale() > 0) {
        throw EvalException(CalculatorError.DOMAIN_ERROR)
      }
      val n = try {
        value.intValueExact()
      } catch (_: ArithmeticException) {
        throw EvalException(CalculatorError.OVERFLOW)
      }
      if (n > MAX_FACTORIAL) {
        throw EvalException(CalculatorError.OVERFLOW)
      }
      var acc = BigDecimal.ONE
      for (k in 2..n) {
        acc = acc.multiply(BigDecimal.valueOf(k.toLong()), MC)
        checkRange(acc)
      }
      return acc
    }

    private fun doubleToBigDecimal(d: Double): BigDecimal {
      if (d.isNaN()) throw EvalException(CalculatorError.DOMAIN_ERROR)
      if (d.isInfinite()) throw EvalException(CalculatorError.OVERFLOW)
      val snapped = snapZero(d)
      if (snapped == 0.0) return BigDecimal.ZERO
      val bd = BigDecimal.valueOf(snapped).round(MathContext(15, RoundingMode.HALF_UP))
      checkRange(bd)
      return bd
    }

    private fun snapZero(d: Double): Double = if (abs(d) < ZERO_SNAP_EPSILON) 0.0 else d

    private fun checkRange(value: BigDecimal) {
      if (value.compareTo(BigDecimal.ZERO) == 0) return
      val orderOfMagnitude = value.precision() - value.scale() - 1
      if (abs(orderOfMagnitude) > MAX_EXPONENT_MAGNITUDE) {
        throw EvalException(CalculatorError.OVERFLOW)
      }
    }
  }

  private fun normalizeResult(value: BigDecimal): EvalResult {
    if (value.compareTo(BigDecimal.ZERO) == 0) return EvalResult.Success(BigDecimal.ZERO)
    val orderOfMagnitude = value.precision() - value.scale() - 1
    if (abs(orderOfMagnitude) > MAX_EXPONENT_MAGNITUDE) {
      return EvalResult.Failure(CalculatorError.OVERFLOW)
    }
    return EvalResult.Success(value.stripTrailingZeros())
  }
}
