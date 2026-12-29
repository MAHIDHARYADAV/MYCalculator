package com.my.calculator

import com.my.calculator.calculator.AngleUnit
import com.my.calculator.calculator.CalculatorMode
import com.my.calculator.calculator.CalculatorOperation
import com.my.calculator.calculator.CalculatorSnapshot
import com.my.calculator.calculator.CopyFormat
import com.my.calculator.calculator.HistoryEntry
import com.my.calculator.data.AppearanceMode
import com.my.calculator.data.CalculatorPreferences
import com.my.calculator.data.CalculatorRepository
import com.my.calculator.data.LoadedAppData
import com.my.calculator.data.ThemeId
import com.my.calculator.ui.CalculatorViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private class FakeCalculatorRepository(
  var data: LoadedAppData = LoadedAppData(),
) : CalculatorRepository {
  var savedPreferences: CalculatorPreferences? = null
  var savedHistory: List<HistoryEntry>? = null
  var savedSession: CalculatorSnapshot? = null

  override suspend fun loadAll(): LoadedAppData = data

  override suspend fun savePreferences(preferences: CalculatorPreferences) {
    savedPreferences = preferences
    data = data.copy(preferences = preferences)
  }

  override suspend fun saveHistory(entries: List<HistoryEntry>) {
    savedHistory = entries
    data = data.copy(history = entries)
  }

  override suspend fun saveSession(snapshot: CalculatorSnapshot) {
    savedSession = snapshot
    data = data.copy(session = snapshot)
  }
}

@OptIn(ExperimentalCoroutinesApi::class)
class CalculatorViewModelTest {
  private val testDispatcher = StandardTestDispatcher()

  @Before
  fun setUp() {
    Dispatchers.setMain(testDispatcher)
  }

  @After
  fun tearDown() {
    Dispatchers.resetMain()
  }

  @Test
  fun init_loadsRepositoryStateAsync() = runTest {
    val initialPrefs = CalculatorPreferences(
      themeId = ThemeId.GLASS,
      appearanceMode = AppearanceMode.DARK,
      angleUnit = AngleUnit.RAD,
    )
    val initialHistory = listOf(
      HistoryEntry("e1", "2 + 3", "5", "5", 1_000L),
    )
    val repo = FakeCalculatorRepository(
      LoadedAppData(
        preferences = initialPrefs,
        history = initialHistory,
        session = CalculatorSnapshot(expression = "10+2"),
      ),
    )

    val viewModel = CalculatorViewModel(repo)
    assertFalse(viewModel.uiState.value.isLoaded)

    advanceUntilIdle()
    val state = viewModel.uiState.value
    assertTrue(state.isLoaded)
    assertEquals(ThemeId.GLASS, state.preferences.themeId)
    assertEquals(AppearanceMode.DARK, state.preferences.appearanceMode)
    assertEquals(1, state.history.size)
    assertEquals("10+2", state.calculator.rawExpression)
  }

  @Test
  fun themeAndSettingsUpdates_persistToRepository() = runTest {
    val repo = FakeCalculatorRepository()
    val viewModel = CalculatorViewModel(repo)
    advanceUntilIdle()

    viewModel.onSelectTheme(ThemeId.DITHERING)
    viewModel.onSelectAppearanceMode(AppearanceMode.LIGHT)
    viewModel.onSetCalculatorMode(CalculatorMode.SCIENTIFIC)
    viewModel.onSetAngleUnit(AngleUnit.RAD)
    viewModel.onSetDecimalPrecision(3)
    viewModel.onSetThousandsSeparator(false)
    viewModel.onSetCopyFormat(CopyFormat.RAW)
    viewModel.onSetHapticsEnabled(false)
    viewModel.onSetSoundEnabled(true)
    advanceUntilIdle()

    val saved = repo.savedPreferences
    assertEquals(ThemeId.DITHERING, saved?.themeId)
    assertEquals(AppearanceMode.LIGHT, saved?.appearanceMode)
    assertEquals(CalculatorMode.SCIENTIFIC, saved?.calculatorMode)
    assertEquals(AngleUnit.RAD, saved?.angleUnit)
    assertEquals(3, saved?.decimalPrecision)
    assertEquals(false, saved?.useThousandsSeparator)
    assertEquals(CopyFormat.RAW, saved?.copyFormat)
    assertEquals(false, saved?.hapticsEnabled)
    assertEquals(true, saved?.soundEnabled)
  }

  @Test
  fun historySearchDeleteAndUndo_workProperly() = runTest {
    val repo = FakeCalculatorRepository()
    val viewModel = CalculatorViewModel(repo)
    advanceUntilIdle()

    viewModel.onDigit("1")
    viewModel.onDigit("0")
    viewModel.onOperation(CalculatorOperation.ADD)
    viewModel.onDigit("5")
    viewModel.onEquals()

    viewModel.onDigit("9")
    viewModel.onOperation(CalculatorOperation.MULTIPLY)
    viewModel.onDigit("9")
    viewModel.onEquals()
    advanceUntilIdle()

    assertEquals(2, viewModel.uiState.value.history.size)

    viewModel.onHistorySearchChange("9 × 9")
    assertEquals(1, viewModel.uiState.value.filteredHistory.size)
    assertEquals("81", viewModel.uiState.value.filteredHistory[0].result)

    val toDelete = viewModel.uiState.value.filteredHistory[0]
    viewModel.onDeleteHistoryEntry(toDelete.id)
    advanceUntilIdle()
    assertEquals(1, viewModel.uiState.value.history.size)
    assertTrue(viewModel.uiState.value.filteredHistory.isEmpty())

    viewModel.onUndoDeleteHistory()
    advanceUntilIdle()
    assertEquals(2, viewModel.uiState.value.history.size)
    assertEquals(1, viewModel.uiState.value.filteredHistory.size)
  }

  @Test
  fun memoryAndPaste_behaveCorrectly() = runTest {
    val repo = FakeCalculatorRepository()
    val viewModel = CalculatorViewModel(repo)
    advanceUntilIdle()

    assertFalse(viewModel.onPaste("not a number"))
    assertTrue(viewModel.onPaste("1,250.5"))
    assertEquals("1,250.5", viewModel.uiState.value.calculator.displayText)

    assertTrue(viewModel.onMemoryAdd())
    assertTrue(viewModel.uiState.value.calculator.hasMemory)
    viewModel.onClearAll()
    viewModel.onMemoryRecall()
    assertEquals("1,250.5", viewModel.uiState.value.calculator.displayText)
  }
}
