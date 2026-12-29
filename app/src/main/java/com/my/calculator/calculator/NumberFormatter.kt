package com.my.calculator.calculator

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/**
 * Formats raw numeric strings, expressions, and high-precision [BigDecimal] results cleanly
 * without floating-point artifacts, honoring user formatting preferences.
 */
object NumberFormatter {
  private val MAX_PLAIN_VALUE = BigDecimal("1E12")
  private val MIN_PLAIN_VALUE = BigDecimal("1E-8")
  private val AUTO_DISPLAY_CONTEXT = MathContext(12, RoundingMode.HALF_UP)
  private val usSymbols = DecimalFormatSymbols(Locale.US)

  fun formatResult(
    value: BigDecimal,
    options: FormattingOptions = FormattingOptions(),
  ): String {
    if (value.compareTo(BigDecimal.ZERO) == 0) {
      return if (options.decimalPrecision != null && options.decimalPrecision > 0) {
        "0." + "0".repeat(options.decimalPrecision.coerceAtMost(12))
      } else {
        "0"
      }
    }

    val absRaw = value.abs()
    val useScientific = absRaw >= MAX_PLAIN_VALUE ||
      (options.decimalPrecision == null && absRaw < MIN_PLAIN_VALUE)

    return if (useScientific) {
      val pattern = if (options.decimalPrecision != null) {
        val p = options.decimalPrecision.coerceIn(0, 12)
        if (p == 0) "0E0" else "0.${"0".repeat(p)}E0"
      } else {
        "0.######E0"
      }
      val rounded = value.round(AUTO_DISPLAY_CONTEXT).stripTrailingZeros()
      DecimalFormat(pattern, usSymbols).format(rounded).replace("E", "×10^")
    } else if (options.decimalPrecision != null) {
      val precision = options.decimalPrecision.coerceIn(0, 12)
      val scaled = value.setScale(precision, RoundingMode.HALF_UP)
      val normalized = if (scaled.compareTo(BigDecimal.ZERO) == 0) {
        BigDecimal.ZERO.setScale(precision)
      } else {
        scaled
      }
      formatPlainNumberString(normalized.toPlainString(), options.useThousandsSeparator)
    } else {
      val rounded = value.round(AUTO_DISPLAY_CONTEXT).stripTrailingZeros()
      val plain = if (rounded.compareTo(BigDecimal.ZERO) == 0) "0" else rounded.toPlainString()
      formatPlainNumberString(plain, options.useThousandsSeparator)
    }
  }

  /**
   * Produces a clean ungrouped canonical numeric string suitable for engine reuse, clipboard raw
   * copy, or persistence.
   */
  fun toCanonicalString(value: BigDecimal): String {
    if (value.compareTo(BigDecimal.ZERO) == 0) return "0"
    val cleaned = value.stripTrailingZeros()
    val absVal = cleaned.abs()
    return if (absVal < MAX_PLAIN_VALUE && absVal >= MIN_PLAIN_VALUE) {
      cleaned.toPlainString()
    } else {
      cleaned.toString()
    }
  }

  /**
   * Formats an in-progress raw input string while strictly preserving trailing decimal points
   * and zeros the user is actively typing.
   */
  fun formatInput(
    rawInput: String,
    options: FormattingOptions = FormattingOptions(),
  ): String {
    if (rawInput.isEmpty()) return "0"
    if (rawInput.contains('E', ignoreCase = true)) {
      val parsed = rawInput.toBigDecimalOrNull() ?: return rawInput
      return formatResult(parsed, options)
    }
    return formatPlainNumberString(rawInput, options.useThousandsSeparator)
  }

  /**
   * Formats an expression string by adding readable spacing around binary operators and grouping
   * numeric literals according to [options].
   */
  fun formatExpressionForDisplay(
    expression: String,
    options: FormattingOptions = FormattingOptions(),
  ): String {
    if (expression.isEmpty()) return ""
    val sb = StringBuilder(expression.length + 12)
    var i = 0
    while (i < expression.length) {
      val ch = expression[i]
      when {
        ch.isDigit() || ch == '.' -> {
          val start = i
          while (i < expression.length && (expression[i].isDigit() || expression[i] == '.')) {
            i++
          }
          // Preserve scientific literal exponent like 1E+12
          if (i < expression.length && (expression[i] == 'E' || expression[i] == 'e')) {
            val expStart = i
            var j = i + 1
            if (j < expression.length && (expression[j] == '+' || expression[j] == '-')) j++
            val digitsStart = j
            while (j < expression.length && expression[j].isDigit()) j++
            if (j > digitsStart) {
              i = j
              val token = expression.substring(start, i)
              sb.append(formatInput(token, options))
              continue
            } else {
              i = expStart
            }
          }
          val literal = expression.substring(start, i)
          sb.append(formatPlainNumberString(literal, options.useThousandsSeparator))
        }
        ch == '+' || ch == '×' || ch == '÷' -> {
          trimTrailingSpace(sb)
          if (sb.isNotEmpty()) sb.append(' ')
          sb.append(ch)
          sb.append(' ')
          i++
        }
        ch == '−' || ch == '-' -> {
          // Unary minus if at start or preceded by '(' or binary operator or '^'
          val prev = findPreviousNonSpace(expression, i - 1)
          val isUnary = prev == null || prev == '(' || prev == '+' || prev == '−' ||
            prev == '-' || prev == '×' || prev == '÷' || prev == '^'
          if (isUnary) {
            sb.append('−')
          } else {
            trimTrailingSpace(sb)
            sb.append(" − ")
          }
          i++
        }
        else -> {
          sb.append(ch)
          i++
        }
      }
    }
    return sb.toString().trim()
  }

  private fun findPreviousNonSpace(s: String, fromIndex: Int): Char? {
    var idx = fromIndex
    while (idx >= 0) {
      if (s[idx] != ' ') return s[idx]
      idx--
    }
    return null
  }

  private fun trimTrailingSpace(sb: StringBuilder) {
    while (sb.isNotEmpty() && sb[sb.length - 1] == ' ') {
      sb.deleteCharAt(sb.length - 1)
    }
  }

  private fun formatPlainNumberString(raw: String, useGrouping: Boolean): String {
    val isNegative = raw.startsWith("-") || raw.startsWith("−")
    val unsigned = if (isNegative) raw.substring(1) else raw
    val parts = unsigned.split(".", limit = 2)
    val integerPart = parts[0].ifEmpty { "0" }
    val groupedInteger = if (useGrouping) addGroupingCommas(integerPart) else integerPart
    val hasDecimal = parts.size == 2
    val isPlainZero = integerPart == "0" && !hasDecimal
    val signPrefix = if (isNegative && !isPlainZero) "-" else ""
    return if (hasDecimal) {
      "$signPrefix$groupedInteger.${parts[1]}"
    } else {
      "$signPrefix$groupedInteger"
    }
  }

  private fun addGroupingCommas(digits: String): String {
    if (digits.length <= 3) return digits
    val sb = StringBuilder(digits.length + digits.length / 3)
    var count = 0
    for (i in digits.length - 1 downTo 0) {
      if (count > 0 && count % 3 == 0) {
        sb.append(',')
      }
      sb.append(digits[i])
      count++
    }
    return sb.reverse().toString()
  }
}
