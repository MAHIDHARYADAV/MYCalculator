package com.my.calculator.data

import android.content.Context
import com.my.calculator.calculator.AngleUnit
import com.my.calculator.calculator.CalculatorError
import com.my.calculator.calculator.CalculatorMode
import com.my.calculator.calculator.CalculatorOperation
import com.my.calculator.calculator.CalculatorSnapshot
import com.my.calculator.calculator.CopyFormat
import com.my.calculator.calculator.HistoryEntry
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

interface CalculatorRepository {
  suspend fun loadAll(): LoadedAppData
  suspend fun savePreferences(preferences: CalculatorPreferences)
  suspend fun saveHistory(entries: List<HistoryEntry>)
  suspend fun saveSession(snapshot: CalculatorSnapshot)

  companion object {
    const val MAX_HISTORY_ENTRIES = 100
    const val SCHEMA_VERSION = 2
  }
}

/**
 * Hardened offline [CalculatorRepository] backed by SharedPreferences and org.json.
 * Features:
 * - All reads and writes run off the main thread via [ioDispatcher].
 * - Schema versioning (v2) with automatic backward-compatible migration from legacy preferences.
 * - Per-entry fault-tolerant JSON parsing so one corrupt record never wipes valid history.
 * - Safe enum fallback for missing or unrecognized preference values.
 */
class SharedPreferencesCalculatorRepository(
  context: Context,
  private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : CalculatorRepository {
  private val appContext = context.applicationContext
  private val prefs by lazy {
    appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
  }

  override suspend fun loadAll(): LoadedAppData = withContext(ioDispatcher) {
    migrateIfNeeded()
    LoadedAppData(
      preferences = readPreferences(),
      history = readHistory(),
      session = readSession(),
    )
  }

  override suspend fun savePreferences(preferences: CalculatorPreferences) = withContext(ioDispatcher) {
    prefs.edit()
      .putInt(KEY_SCHEMA_VERSION, CalculatorRepository.SCHEMA_VERSION)
      .putString(KEY_THEME_ID, preferences.themeId.name)
      .putString(KEY_APPEARANCE_MODE, preferences.appearanceMode.name)
      .putBoolean(KEY_DYNAMIC_COLOR, preferences.dynamicColorEnabled)
      .putString(KEY_ANGLE_UNIT, preferences.angleUnit.name)
      .putInt(KEY_DECIMAL_PRECISION, preferences.decimalPrecision ?: PRECISION_AUTO_SENTINEL)
      .putBoolean(KEY_THOUSANDS_SEPARATOR, preferences.useThousandsSeparator)
      .putString(KEY_COPY_FORMAT, preferences.copyFormat.name)
      .putBoolean(KEY_HAPTICS_ENABLED, preferences.hapticsEnabled)
      .putBoolean(KEY_SOUND_ENABLED, preferences.soundEnabled)
      .putString(KEY_CALCULATOR_MODE, preferences.calculatorMode.name)
      .apply()
  }

  override suspend fun saveHistory(entries: List<HistoryEntry>) = withContext(ioDispatcher) {
    val trimmed = entries.take(CalculatorRepository.MAX_HISTORY_ENTRIES)
    val array = JSONArray()
    trimmed.forEach { entry ->
      val obj = JSONObject().apply {
        put(FIELD_ID, entry.id)
        put(FIELD_EXPRESSION, entry.expression)
        put(FIELD_RESULT, entry.result)
        put(FIELD_RAW_RESULT, entry.rawResult)
        put(FIELD_TIMESTAMP, entry.timestampMillis)
        put(FIELD_MODE, entry.mode.name)
      }
      array.put(obj)
    }
    prefs.edit()
      .putInt(KEY_SCHEMA_VERSION, CalculatorRepository.SCHEMA_VERSION)
      .putString(KEY_HISTORY, array.toString())
      .apply()
  }

  override suspend fun saveSession(snapshot: CalculatorSnapshot) = withContext(ioDispatcher) {
    val json = JSONObject().apply {
      put(SESSION_EXPRESSION, snapshot.expression)
      put(SESSION_RESULT_DISPLAYED, snapshot.isResultDisplayed)
      put(SESSION_COMPLETED_EXPR, snapshot.completedExpression)
      put(SESSION_REPEAT_OP, snapshot.lastRepeatOp?.name ?: "")
      put(SESSION_REPEAT_RIGHT, snapshot.lastRepeatRight ?: "")
      put(SESSION_LAST_EVAL_RAW, snapshot.lastEvaluatedRaw ?: "")
      put(SESSION_MEMORY_RAW, snapshot.memoryRaw ?: "")
      put(SESSION_ERROR, snapshot.error?.name ?: "")
    }
    prefs.edit()
      .putInt(KEY_SCHEMA_VERSION, CalculatorRepository.SCHEMA_VERSION)
      .putString(KEY_SESSION_STATE, json.toString())
      .apply()
  }

  private fun migrateIfNeeded() {
    val currentVersion = prefs.getInt(KEY_SCHEMA_VERSION, 0)
    if (currentVersion >= CalculatorRepository.SCHEMA_VERSION) return

    val editor = prefs.edit()
    if (currentVersion == 0) {
      // Check legacy Forma Calculator preferences inside the same app sandbox
      val legacyPrefs = appContext.getSharedPreferences(LEGACY_PREFS_NAME, Context.MODE_PRIVATE)
      if (legacyPrefs.contains(LEGACY_KEY_HISTORY) && !prefs.contains(KEY_HISTORY)) {
        editor.putString(KEY_HISTORY, legacyPrefs.getString(LEGACY_KEY_HISTORY, null))
      }
      if (legacyPrefs.contains(LEGACY_KEY_DARK_THEME) && !prefs.contains(KEY_APPEARANCE_MODE)) {
        val wasDark = legacyPrefs.getBoolean(LEGACY_KEY_DARK_THEME, true)
        editor.putString(
          KEY_APPEARANCE_MODE,
          if (wasDark) AppearanceMode.DARK.name else AppearanceMode.LIGHT.name,
        )
      }
    }

    editor.putInt(KEY_SCHEMA_VERSION, CalculatorRepository.SCHEMA_VERSION).apply()
  }

  private fun readPreferences(): CalculatorPreferences {
    val themeId = safeEnumValue(prefs.getString(KEY_THEME_ID, null), ThemeId.MINIMAL)
    val appearanceMode = safeEnumValue(
      prefs.getString(KEY_APPEARANCE_MODE, null),
      AppearanceMode.DEVICE,
    )
    val angleUnit = safeEnumValue(prefs.getString(KEY_ANGLE_UNIT, null), AngleUnit.DEG)
    val copyFormat = safeEnumValue(prefs.getString(KEY_COPY_FORMAT, null), CopyFormat.FORMATTED)
    val calculatorMode = safeEnumValue(
      prefs.getString(KEY_CALCULATOR_MODE, null),
      CalculatorMode.STANDARD,
    )
    val rawPrecision = prefs.getInt(KEY_DECIMAL_PRECISION, PRECISION_AUTO_SENTINEL)
    val decimalPrecision = if (rawPrecision in 0..12) rawPrecision else null

    return CalculatorPreferences(
      themeId = themeId,
      appearanceMode = appearanceMode,
      dynamicColorEnabled = prefs.getBoolean(KEY_DYNAMIC_COLOR, true),
      angleUnit = angleUnit,
      decimalPrecision = decimalPrecision,
      useThousandsSeparator = prefs.getBoolean(KEY_THOUSANDS_SEPARATOR, true),
      copyFormat = copyFormat,
      hapticsEnabled = prefs.getBoolean(KEY_HAPTICS_ENABLED, true),
      soundEnabled = prefs.getBoolean(KEY_SOUND_ENABLED, false),
      calculatorMode = calculatorMode,
    )
  }

  private fun readHistory(): List<HistoryEntry> {
    val rawJson = prefs.getString(KEY_HISTORY, null) ?: return emptyList()
    val array = try {
      JSONArray(rawJson)
    } catch (_: Exception) {
      return emptyList()
    }

    return buildList(array.length()) {
      for (i in 0 until array.length()) {
        try {
          val obj = array.optJSONObject(i) ?: continue
          val id = obj.optString(FIELD_ID)
          val expression = obj.optString(FIELD_EXPRESSION)
          val result = obj.optString(FIELD_RESULT)
          val rawResult = obj.optString(FIELD_RAW_RESULT)
          val timestamp = obj.optLong(FIELD_TIMESTAMP, 0L)
          val mode = safeEnumValue(obj.optString(FIELD_MODE, ""), CalculatorMode.STANDARD)
          if (id.isNotBlank() && expression.isNotBlank() && rawResult.isNotBlank()) {
            add(
              HistoryEntry(
                id = id,
                expression = expression,
                result = result.ifBlank { rawResult },
                rawResult = rawResult,
                timestampMillis = timestamp,
                mode = mode,
              )
            )
          }
        } catch (_: Exception) {
          // Skip only malformed record while keeping valid history intact
          continue
        }
      }
    }
      .sortedByDescending { it.timestampMillis }
      .take(CalculatorRepository.MAX_HISTORY_ENTRIES)
  }

  private fun readSession(): CalculatorSnapshot {
    val rawJson = prefs.getString(KEY_SESSION_STATE, null) ?: return CalculatorSnapshot()
    return try {
      val obj = JSONObject(rawJson)
      val repeatOpName = obj.optString(SESSION_REPEAT_OP)
      val repeatRight = obj.optString(SESSION_REPEAT_RIGHT)
      val lastEval = obj.optString(SESSION_LAST_EVAL_RAW)
      val memoryRaw = obj.optString(SESSION_MEMORY_RAW)
      val errorName = obj.optString(SESSION_ERROR)

      CalculatorSnapshot(
        expression = obj.optString(SESSION_EXPRESSION),
        isResultDisplayed = obj.optBoolean(SESSION_RESULT_DISPLAYED, false),
        completedExpression = obj.optString(SESSION_COMPLETED_EXPR),
        lastRepeatOp = repeatOpName.takeIf { it.isNotBlank() }?.let { safeEnumOrNull<CalculatorOperation>(it) },
        lastRepeatRight = repeatRight.takeIf { it.isNotBlank() },
        lastEvaluatedRaw = lastEval.takeIf { it.isNotBlank() },
        memoryRaw = memoryRaw.takeIf { it.isNotBlank() },
        error = errorName.takeIf { it.isNotBlank() }?.let { safeEnumOrNull<CalculatorError>(it) },
      )
    } catch (_: Exception) {
      CalculatorSnapshot()
    }
  }

  private inline fun <reified T : Enum<T>> safeEnumValue(raw: String?, default: T): T {
    if (raw.isNullOrBlank()) return default
    return enumValues<T>().firstOrNull { it.name == raw } ?: default
  }

  private inline fun <reified T : Enum<T>> safeEnumOrNull(raw: String): T? {
    return enumValues<T>().firstOrNull { it.name == raw }
  }

  companion object {
    const val PREFS_NAME = "my_calculator_prefs"
    const val LEGACY_PREFS_NAME = "forma_calculator_prefs"

    private const val KEY_SCHEMA_VERSION = "schema_version"
    private const val KEY_THEME_ID = "theme_id"
    private const val KEY_APPEARANCE_MODE = "appearance_mode"
    private const val KEY_DYNAMIC_COLOR = "dynamic_color_enabled"
    private const val KEY_ANGLE_UNIT = "angle_unit"
    private const val KEY_DECIMAL_PRECISION = "decimal_precision"
    private const val KEY_THOUSANDS_SEPARATOR = "thousands_separator"
    private const val KEY_COPY_FORMAT = "copy_format"
    private const val KEY_HAPTICS_ENABLED = "haptics_enabled"
    private const val KEY_SOUND_ENABLED = "sound_enabled"
    private const val KEY_CALCULATOR_MODE = "calculator_mode"
    private const val KEY_HISTORY = "calculation_history"
    private const val KEY_SESSION_STATE = "active_session_state"

    private const val LEGACY_KEY_DARK_THEME = "is_dark_theme"
    private const val LEGACY_KEY_HISTORY = "calculation_history"

    private const val PRECISION_AUTO_SENTINEL = -1

    private const val FIELD_ID = "id"
    private const val FIELD_EXPRESSION = "expression"
    private const val FIELD_RESULT = "result"
    private const val FIELD_RAW_RESULT = "raw_result"
    private const val FIELD_TIMESTAMP = "timestamp"
    private const val FIELD_MODE = "mode"

    private const val SESSION_EXPRESSION = "expression"
    private const val SESSION_RESULT_DISPLAYED = "result_displayed"
    private const val SESSION_COMPLETED_EXPR = "completed_expr"
    private const val SESSION_REPEAT_OP = "repeat_op"
    private const val SESSION_REPEAT_RIGHT = "repeat_right"
    private const val SESSION_LAST_EVAL_RAW = "last_eval_raw"
    private const val SESSION_MEMORY_RAW = "memory_raw"
    private const val SESSION_ERROR = "error"
  }
}
