package com.my.calculator.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.my.calculator.calculator.AngleUnit
import com.my.calculator.calculator.CalculatorEngine
import com.my.calculator.calculator.CalculatorMode
import com.my.calculator.calculator.CalculatorOperation
import com.my.calculator.calculator.CalculatorState
import com.my.calculator.calculator.CopyFormat
import com.my.calculator.calculator.HistoryEntry
import com.my.calculator.calculator.ScientificFunction
import com.my.calculator.data.AppearanceMode
import com.my.calculator.data.CalculatorPreferences
import com.my.calculator.data.CalculatorRepository
import com.my.calculator.data.ThemeId
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CalculatorUiState(
  val calculator: CalculatorState = CalculatorState(),
  val history: List<HistoryEntry> = emptyList(),
  val filteredHistory: List<HistoryEntry> = emptyList(),
  val historySearchQuery: String = "",
  val preferences: CalculatorPreferences = CalculatorPreferences(),
  val isInverseFunctions: Boolean = false,
  val isHistorySheetOpen: Boolean = false,
  val isSettingsSheetOpen: Boolean = false,
  val isLoaded: Boolean = false,
)

class CalculatorViewModel(
  private val repository: CalculatorRepository,
  private val engine: CalculatorEngine = CalculatorEngine(),
) : ViewModel() {

  private val _uiState = MutableStateFlow(
    CalculatorUiState(calculator = engine.currentState())
  )
  val uiState: StateFlow<CalculatorUiState> = _uiState.asStateFlow()

  private var sessionSaveJob: Job? = null
  private var lastDeletedEntry: Pair<Int, HistoryEntry>? = null

  init {
    viewModelScope.launch {
      val loaded = repository.loadAll()
      engine.updateAngleUnit(loaded.preferences.angleUnit)
      engine.updateFormattingOptions(loaded.preferences.toFormattingOptions())
      val restoredState = engine.restoreSnapshot(loaded.session)

      _uiState.update { current ->
        val mergedHistory = if (current.history.isEmpty()) loaded.history else current.history
        current.copy(
          calculator = restoredState,
          history = mergedHistory,
          filteredHistory = filterEntries(mergedHistory, current.historySearchQuery),
          preferences = loaded.preferences,
          isLoaded = true,
        )
      }
    }
  }

  // --- Standard & Scientific Input Handlers ---

  fun onDigit(digit: String) {
    applyCalculatorState(engine.inputDigit(digit))
  }

  fun onDecimal() {
    applyCalculatorState(engine.inputDecimal())
  }

  fun onOperation(operation: CalculatorOperation) {
    applyCalculatorState(engine.inputOperation(operation))
  }

  fun onParenthesisSmart() {
    applyCalculatorState(engine.inputParenthesisSmart())
  }

  fun onOpenParen() {
    applyCalculatorState(engine.inputOpenParen())
  }

  fun onCloseParen() {
    applyCalculatorState(engine.inputCloseParen())
  }

  fun onToggleSign() {
    applyCalculatorState(engine.toggleSign())
  }

  fun onPercent() {
    applyCalculatorState(engine.applyPercent())
  }

  fun onFunction(function: ScientificFunction) {
    applyCalculatorState(engine.inputFunction(function))
  }

  fun onConstant(symbol: String) {
    applyCalculatorState(engine.inputConstant(symbol))
  }

  fun onPower() {
    applyCalculatorState(engine.inputPower())
  }

  fun onSquare() {
    applyCalculatorState(engine.inputSquare())
  }

  fun onReciprocal() {
    applyCalculatorState(engine.inputReciprocal())
  }

  fun onFactorial() {
    applyCalculatorState(engine.inputFactorial())
  }

  fun onToggleInverse() {
    _uiState.update { it.copy(isInverseFunctions = !it.isInverseFunctions) }
  }

  fun onBackspace() {
    applyCalculatorState(engine.backspace())
  }

  fun onClearAll() {
    applyCalculatorState(engine.clearAll())
  }

  fun onUndo() {
    applyCalculatorState(engine.undo())
  }

  fun onRedo() {
    applyCalculatorState(engine.redo())
  }

  fun onEquals() {
    val activeMode = _uiState.value.preferences.calculatorMode
    val outcome = engine.evaluate(mode = activeMode)
    val newEntry = outcome.historyEntry
    var historyToPersist: List<HistoryEntry>? = null

    _uiState.update { current ->
      val updatedHistory = if (newEntry != null) {
        (listOf(newEntry) + current.history).take(CalculatorRepository.MAX_HISTORY_ENTRIES)
      } else {
        current.history
      }
      if (newEntry != null) {
        historyToPersist = updatedHistory
      }
      current.copy(
        calculator = outcome.state,
        history = updatedHistory,
        filteredHistory = filterEntries(updatedHistory, current.historySearchQuery),
      )
    }

    historyToPersist?.let { entries ->
      viewModelScope.launch { repository.saveHistory(entries) }
    }
    scheduleSessionSave()
  }

  // --- Memory Register (MC / MR / M+ / M−) ---

  fun onMemoryClear() {
    applyCalculatorState(engine.memoryClear())
  }

  fun onMemoryRecall() {
    applyCalculatorState(engine.memoryRecall())
  }

  fun onMemoryAdd(): Boolean {
    val (next, saved) = engine.memoryAdd()
    applyCalculatorState(next)
    return saved
  }

  fun onMemorySubtract(): Boolean {
    val (next, saved) = engine.memorySubtract()
    applyCalculatorState(next)
    return saved
  }

  // --- Clipboard Paste ---

  fun onPaste(rawText: String): Boolean {
    val before = _uiState.value.calculator.rawExpression
    val cleaned = rawText.trim()
      .replace(",", "")
      .replace("−", "-")
      .replace("×10^", "E")
    if (cleaned.toBigDecimalOrNull() == null) return false
    val next = engine.loadValue(cleaned)
    applyCalculatorState(next)
    return next.rawExpression != before || next.displayText != "0"
  }

  // --- History Management ---

  fun onHistorySearchChange(query: String) {
    _uiState.update { current ->
      current.copy(
        historySearchQuery = query,
        filteredHistory = filterEntries(current.history, query),
      )
    }
  }

  fun onReuseHistoryResult(entry: HistoryEntry) {
    val next = engine.loadValue(entry.rawResult)
    _uiState.update {
      it.copy(
        calculator = next,
        isHistorySheetOpen = false,
      )
    }
    scheduleSessionSave()
  }

  fun onReuseHistoryExpression(entry: HistoryEntry) {
    val next = engine.loadExpression(entry.expression)
    _uiState.update {
      it.copy(
        calculator = next,
        isHistorySheetOpen = false,
      )
    }
    scheduleSessionSave()
  }

  fun onDeleteHistoryEntry(id: String): HistoryEntry? {
    var removed: HistoryEntry? = null
    var updatedList: List<HistoryEntry>? = null

    _uiState.update { current ->
      val index = current.history.indexOfFirst { it.id == id }
      if (index == -1) return@update current
      val entry = current.history[index]
      removed = entry
      lastDeletedEntry = index to entry
      val nextList = current.history.filterNot { it.id == id }
      updatedList = nextList
      current.copy(
        history = nextList,
        filteredHistory = filterEntries(nextList, current.historySearchQuery),
      )
    }

    updatedList?.let { entries ->
      viewModelScope.launch { repository.saveHistory(entries) }
    }
    return removed
  }

  fun onUndoDeleteHistory() {
    val (originalIndex, entry) = lastDeletedEntry ?: return
    lastDeletedEntry = null
    var updatedList: List<HistoryEntry>? = null

    _uiState.update { current ->
      if (current.history.any { it.id == entry.id }) return@update current
      val mutable = current.history.toMutableList()
      val safeIndex = originalIndex.coerceIn(0, mutable.size)
      mutable.add(safeIndex, entry)
      val trimmed = mutable.take(CalculatorRepository.MAX_HISTORY_ENTRIES)
      updatedList = trimmed
      current.copy(
        history = trimmed,
        filteredHistory = filterEntries(trimmed, current.historySearchQuery),
      )
    }

    updatedList?.let { entries ->
      viewModelScope.launch { repository.saveHistory(entries) }
    }
  }

  fun onClearHistory() {
    lastDeletedEntry = null
    _uiState.update {
      it.copy(
        history = emptyList(),
        filteredHistory = emptyList(),
        historySearchQuery = "",
      )
    }
    viewModelScope.launch { repository.saveHistory(emptyList()) }
  }

  // --- Preferences & Appearance ---

  fun onSelectTheme(themeId: ThemeId) {
    updatePreferences { it.copy(themeId = themeId) }
  }

  fun onSelectAppearanceMode(mode: AppearanceMode) {
    updatePreferences { it.copy(appearanceMode = mode) }
  }

  fun onSetDynamicColor(enabled: Boolean) {
    updatePreferences { it.copy(dynamicColorEnabled = enabled) }
  }

  fun onSetCalculatorMode(mode: CalculatorMode) {
    updatePreferences { it.copy(calculatorMode = mode) }
  }

  fun onToggleCalculatorMode() {
    val nextMode = if (_uiState.value.preferences.calculatorMode == CalculatorMode.STANDARD) {
      CalculatorMode.SCIENTIFIC
    } else {
      CalculatorMode.STANDARD
    }
    updatePreferences { it.copy(calculatorMode = nextMode) }
  }

  fun onSetAngleUnit(unit: AngleUnit) {
    val nextCalc = engine.updateAngleUnit(unit)
    updatePreferences(updatedCalc = nextCalc) { it.copy(angleUnit = unit) }
  }

  fun onToggleAngleUnit() {
    val next = if (_uiState.value.preferences.angleUnit == AngleUnit.DEG) {
      AngleUnit.RAD
    } else {
      AngleUnit.DEG
    }
    onSetAngleUnit(next)
  }

  fun onSetDecimalPrecision(precision: Int?) {
    val current = _uiState.value.preferences
    val nextPrefs = current.copy(decimalPrecision = precision?.coerceIn(0, 12))
    val nextCalc = engine.updateFormattingOptions(nextPrefs.toFormattingOptions())
    updatePreferences(updatedCalc = nextCalc) { nextPrefs }
  }

  fun onSetThousandsSeparator(enabled: Boolean) {
    val current = _uiState.value.preferences
    val nextPrefs = current.copy(useThousandsSeparator = enabled)
    val nextCalc = engine.updateFormattingOptions(nextPrefs.toFormattingOptions())
    updatePreferences(updatedCalc = nextCalc) { nextPrefs }
  }

  fun onSetCopyFormat(format: CopyFormat) {
    updatePreferences { it.copy(copyFormat = format) }
  }

  fun onSetHapticsEnabled(enabled: Boolean) {
    updatePreferences { it.copy(hapticsEnabled = enabled) }
  }

  fun onSetSoundEnabled(enabled: Boolean) {
    updatePreferences { it.copy(soundEnabled = enabled) }
  }

  // --- Sheet Controls ---

  fun onSetHistorySheetOpen(open: Boolean) {
    _uiState.update { it.copy(isHistorySheetOpen = open) }
  }

  fun onSetSettingsSheetOpen(open: Boolean) {
    _uiState.update { it.copy(isSettingsSheetOpen = open) }
  }

  // --- Helpers ---

  private fun applyCalculatorState(nextState: CalculatorState) {
    _uiState.update { it.copy(calculator = nextState) }
    scheduleSessionSave()
  }

  private fun updatePreferences(
    updatedCalc: CalculatorState? = null,
    transform: (CalculatorPreferences) -> CalculatorPreferences,
  ) {
    var savedPrefs: CalculatorPreferences? = null
    _uiState.update { current ->
      val nextPrefs = transform(current.preferences)
      savedPrefs = nextPrefs
      current.copy(
        preferences = nextPrefs,
        calculator = updatedCalc ?: current.calculator,
      )
    }
    savedPrefs?.let { prefs ->
      viewModelScope.launch { repository.savePreferences(prefs) }
    }
  }

  private fun scheduleSessionSave() {
    val snapshot = engine.exportSnapshot()
    sessionSaveJob?.cancel()
    sessionSaveJob = viewModelScope.launch {
      delay(SESSION_SAVE_DEBOUNCE_MS)
      repository.saveSession(snapshot)
    }
  }

  private fun filterEntries(entries: List<HistoryEntry>, query: String): List<HistoryEntry> {
    val trimmed = query.trim()
    if (trimmed.isEmpty()) return entries
    return entries.filter { entry ->
      entry.expression.contains(trimmed, ignoreCase = true) ||
        entry.result.contains(trimmed, ignoreCase = true) ||
        entry.rawResult.contains(trimmed, ignoreCase = true)
    }
  }

  companion object {
    private const val SESSION_SAVE_DEBOUNCE_MS = 250L

    fun factory(repository: CalculatorRepository): ViewModelProvider.Factory =
      object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
          return CalculatorViewModel(repository = repository) as T
        }
      }
  }
}
