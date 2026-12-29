package com.my.calculator

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.my.calculator.calculator.AngleUnit
import com.my.calculator.calculator.CalculatorMode
import com.my.calculator.calculator.CalculatorOperation
import com.my.calculator.calculator.CalculatorSnapshot
import com.my.calculator.calculator.CopyFormat
import com.my.calculator.calculator.HistoryEntry
import com.my.calculator.data.AppearanceMode
import com.my.calculator.data.CalculatorPreferences
import com.my.calculator.data.CalculatorRepository
import com.my.calculator.data.SharedPreferencesCalculatorRepository
import com.my.calculator.data.ThemeId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CalculatorRepositoryTest {
  private lateinit var context: Context

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    context.getSharedPreferences(SharedPreferencesCalculatorRepository.PREFS_NAME, Context.MODE_PRIVATE)
      .edit().clear().commit()
    context.getSharedPreferences(SharedPreferencesCalculatorRepository.LEGACY_PREFS_NAME, Context.MODE_PRIVATE)
      .edit().clear().commit()
  }

  @Test
  fun defaults_selectDeviceAppearanceOnFreshInstall() = runTest {
    val repo = SharedPreferencesCalculatorRepository(context, Dispatchers.Unconfined)
    val loaded = repo.loadAll()

    assertEquals(AppearanceMode.DEVICE, loaded.preferences.appearanceMode)
    assertEquals(ThemeId.MINIMAL, loaded.preferences.themeId)
    assertEquals(AngleUnit.DEG, loaded.preferences.angleUnit)
    assertTrue(loaded.history.isEmpty())
    assertEquals(
      CalculatorRepository.SCHEMA_VERSION,
      context.getSharedPreferences(SharedPreferencesCalculatorRepository.PREFS_NAME, Context.MODE_PRIVATE)
        .getInt("schema_version", -1),
    )
  }

  @Test
  fun preferencesAndSession_roundTripCleanly() = runTest {
    val repo = SharedPreferencesCalculatorRepository(context, Dispatchers.Unconfined)
    val prefs = CalculatorPreferences(
      themeId = ThemeId.NOTHING,
      appearanceMode = AppearanceMode.LIGHT,
      dynamicColorEnabled = false,
      angleUnit = AngleUnit.RAD,
      decimalPrecision = 4,
      useThousandsSeparator = false,
      copyFormat = CopyFormat.RAW,
      hapticsEnabled = false,
      soundEnabled = true,
      calculatorMode = CalculatorMode.SCIENTIFIC,
    )
    val session = CalculatorSnapshot(
      expression = "12+5",
      isResultDisplayed = true,
      completedExpression = "12 + 5",
      lastRepeatOp = CalculatorOperation.ADD,
      lastRepeatRight = "5",
      lastEvaluatedRaw = "17",
      memoryRaw = "99",
    )

    repo.savePreferences(prefs)
    repo.saveSession(session)

    val loaded = repo.loadAll()
    assertEquals(prefs, loaded.preferences)
    assertEquals(session, loaded.session)
  }

  @Test
  fun invalidEnums_fallBackSafelyToDefaults() = runTest {
    context.getSharedPreferences(SharedPreferencesCalculatorRepository.PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .putInt("schema_version", CalculatorRepository.SCHEMA_VERSION)
      .putString("theme_id", "UNKNOWN_THEME")
      .putString("appearance_mode", "SPACE_MODE")
      .putString("angle_unit", "GRAD")
      .putString("copy_format", "XML")
      .putString("calculator_mode", "GRAPHING")
      .commit()

    val repo = SharedPreferencesCalculatorRepository(context, Dispatchers.Unconfined)
    val loaded = repo.loadAll()

    assertEquals(ThemeId.MINIMAL, loaded.preferences.themeId)
    assertEquals(AppearanceMode.DEVICE, loaded.preferences.appearanceMode)
    assertEquals(AngleUnit.DEG, loaded.preferences.angleUnit)
    assertEquals(CopyFormat.FORMATTED, loaded.preferences.copyFormat)
    assertEquals(CalculatorMode.STANDARD, loaded.preferences.calculatorMode)
  }

  @Test
  fun corruptHistoryEntry_isSkippedWhileValidRecordsSurvive() = runTest {
    val mixedJson = """
      [
        {"id":"ok-1","expression":"2 + 2","result":"4","raw_result":"4","timestamp":2000,"mode":"STANDARD"},
        "not-an-object",
        {"id":"","expression":"broken","raw_result":""},
        {"id":"ok-2","expression":"sin(30)","result":"0.5","raw_result":"0.5","timestamp":3000,"mode":"SCIENTIFIC"}
      ]
    """.trimIndent()
    context.getSharedPreferences(SharedPreferencesCalculatorRepository.PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .putInt("schema_version", CalculatorRepository.SCHEMA_VERSION)
      .putString("calculation_history", mixedJson)
      .commit()

    val repo = SharedPreferencesCalculatorRepository(context, Dispatchers.Unconfined)
    val history = repo.loadAll().history

    assertEquals(2, history.size)
    assertEquals("ok-2", history[0].id)
    assertEquals(CalculatorMode.SCIENTIFIC, history[0].mode)
    assertEquals("ok-1", history[1].id)
  }

  @Test
  fun migratesLegacyFormaCalculatorPreferences() = runTest {
    val legacyJson = """[{"id":"leg-1","expression":"1 + 1","result":"2","raw_result":"2","timestamp":1000}]"""
    context.getSharedPreferences(SharedPreferencesCalculatorRepository.LEGACY_PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .putBoolean("is_dark_theme", false)
      .putString("calculation_history", legacyJson)
      .commit()

    val repo = SharedPreferencesCalculatorRepository(context, Dispatchers.Unconfined)
    val loaded = repo.loadAll()

    assertEquals(AppearanceMode.LIGHT, loaded.preferences.appearanceMode)
    assertEquals(1, loaded.history.size)
    assertEquals("leg-1", loaded.history[0].id)
    assertEquals(CalculatorMode.STANDARD, loaded.history[0].mode)
  }

  @Test
  fun history_isCappedAndOrderedNewestFirst() = runTest {
    val repo = SharedPreferencesCalculatorRepository(context, Dispatchers.Unconfined)
    val entries = (1..120).map { idx ->
      HistoryEntry(
        id = "h-$idx",
        expression = "$idx + 1",
        result = "${idx + 1}",
        rawResult = "${idx + 1}",
        timestampMillis = idx * 1000L,
      )
    }
    repo.saveHistory(entries)
    val loaded = repo.loadAll().history
    assertEquals(CalculatorRepository.MAX_HISTORY_ENTRIES, loaded.size)
    assertEquals("h-100", loaded.first().id)
  }
}
