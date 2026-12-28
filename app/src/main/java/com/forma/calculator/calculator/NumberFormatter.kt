package com.forma.calculator.calculator

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/**
 * Formats raw numeric inputs and high-precision [BigDecimal] results for display without
 * introducing floating-point artifacts.
 */
object NumberFormatter {
  private val MAX_PLAIN_VALUE = BigDecimal("1E12")
  private val MIN_PLAIN_VALUE = BigDecimal("1E-8")
  private val DISPLAY_CONTEXT = MathContext(12, RoundingMode.HALF_UP)

  private val usSymbols = DecimalFormatSymbols(Locale.US)

  /**
   * Formats a [BigDecimal] result cleanly: strips trailing zeros, adds thousands separators,
   * and switches to clean scientific notation for very large or very small magnitudes.
   */
  fun formatResult(value: BigDecimal): String {
    if (value.compareTo(BigDecimal.ZERO) == 0) {
      return "0"
    }

    val rounded = value.round(DISPLAY_CONTEXT).stripTrailingZeros()
    val absValue = rounded.abs()

    val useScientific = absValue >= MAX_PLAIN_VALUE || absValue < MIN_PLAIN_VALUE
    return if (useScientific) {
      val sciFormatter = DecimalFormat("0.######E0", usSymbols)
      val formatted = sciFormatter.format(rounded)
      formatted.replace("E", "×10^")
    } else {
      val plain = rounded.toPlainString()
      formatPlainNumberString(plain)
    }
  }

  /**
   * Converts a [BigDecimal] into an ungrouped plain or standard-exponent string suitable for
   * storing as the engine's canonical value or reusing from history.
   */
  fun toCanonicalString(value: BigDecimal): String {
    if (value.compareTo(BigDecimal.ZERO) == 0) {
      return "0"
    }
    val cleaned = value.stripTrailingZeros()
    return if (cleaned.scale() < 0 && cleaned.abs() < BigDecimal("1E15")) {
      cleaned.toPlainString()
    } else if (cleaned.abs() < MAX_PLAIN_VALUE && cleaned.abs() >= MIN_PLAIN_VALUE) {
      cleaned.toPlainString()
    } else {
      cleaned.toString()
    }
  }

  /**
   * Formats an in-progress raw input string (such as `"-1234.50"` or `"12."`) while strictly
   * preserving trailing decimal points and trailing zeros typed by the user.
   */
  fun formatInput(rawInput: String): String {
    if (rawInput.isEmpty()) return "0"
    if (rawInput.contains("E", ignoreCase = true)) {
      val parsed = rawInput.toBigDecimalOrNull() ?: return rawInput
      return formatResult(parsed)
    }
    return formatPlainNumberString(rawInput)
  }

  private fun formatPlainNumberString(raw: String): String {
    val isNegative = raw.startsWith("-")
    val unsigned = if (isNegative) raw.substring(1) else raw
    val parts = unsigned.split(".", limit = 2)
    val integerPart = parts[0].ifEmpty { "0" }
    val groupedInteger = addGroupingCommas(integerPart)
    val signPrefix = if (isNegative && !(integerPart == "0" && (parts.size == 1 || parts[1].isEmpty()))) {
      "-"
    } else if (isNegative && unsigned.startsWith("0.")) {
      "-"
    } else {
      ""
    }
    return if (parts.size == 2) {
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
