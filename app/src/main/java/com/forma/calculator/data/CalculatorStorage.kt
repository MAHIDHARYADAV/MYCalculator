package com.forma.calculator.data

import android.content.Context
import com.forma.calculator.calculator.HistoryEntry
import org.json.JSONArray
import org.json.JSONObject

/**
 * Lightweight, fully offline local storage backed by Android SharedPreferences and org.json.
 * Stores dark/light theme preference and calculation history with zero external dependencies.
 */
class CalculatorStorage(context: Context) {
  private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  fun loadIsDarkTheme(): Boolean = prefs.getBoolean(KEY_DARK_THEME, true)

  fun saveIsDarkTheme(isDark: Boolean) {
    prefs.edit().putBoolean(KEY_DARK_THEME, isDark).apply()
  }

  fun loadHistory(): List<HistoryEntry> {
    val rawJson = prefs.getString(KEY_HISTORY, null) ?: return emptyList()
    return try {
      val array = JSONArray(rawJson)
      buildList(array.length()) {
        for (i in 0 until array.length()) {
          val obj = array.optJSONObject(i) ?: continue
          val id = obj.optString(FIELD_ID)
          val expression = obj.optString(FIELD_EXPRESSION)
          val result = obj.optString(FIELD_RESULT)
          val rawResult = obj.optString(FIELD_RAW_RESULT)
          val timestamp = obj.optLong(FIELD_TIMESTAMP)
          if (id.isNotBlank() && expression.isNotBlank() && rawResult.isNotBlank()) {
            add(
              HistoryEntry(
                id = id,
                expression = expression,
                result = result,
                rawResult = rawResult,
                timestampMillis = timestamp,
              )
            )
          }
        }
      }
    } catch (_: Exception) {
      emptyList()
    }
  }

  fun saveHistory(entries: List<HistoryEntry>) {
    val trimmed = entries.take(MAX_HISTORY_ITEMS)
    val array = JSONArray()
    trimmed.forEach { entry ->
      val obj = JSONObject().apply {
        put(FIELD_ID, entry.id)
        put(FIELD_EXPRESSION, entry.expression)
        put(FIELD_RESULT, entry.result)
        put(FIELD_RAW_RESULT, entry.rawResult)
        put(FIELD_TIMESTAMP, entry.timestampMillis)
      }
      array.put(obj)
    }
    prefs.edit().putString(KEY_HISTORY, array.toString()).apply()
  }

  companion object {
    private const val PREFS_NAME = "forma_calculator_prefs"
    private const val KEY_DARK_THEME = "is_dark_theme"
    private const val KEY_HISTORY = "calculation_history"
    private const val MAX_HISTORY_ITEMS = 100

    private const val FIELD_ID = "id"
    private const val FIELD_EXPRESSION = "expression"
    private const val FIELD_RESULT = "result"
    private const val FIELD_RAW_RESULT = "raw_result"
    private const val FIELD_TIMESTAMP = "timestamp"
  }
}
