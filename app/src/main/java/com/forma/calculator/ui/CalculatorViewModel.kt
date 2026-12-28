package com.forma.calculator.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.forma.calculator.calculator.CalculatorEngine
import com.forma.calculator.calculator.CalculatorOperation
import com.forma.calculator.calculator.CalculatorState
import com.forma.calculator.calculator.HistoryEntry
import com.forma.calculator.data.CalculatorStorage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class CalculatorUiState(
  val calculator: CalculatorState = CalculatorState(),
  val history: List<HistoryEntry> = emptyList(),
  val isDarkTheme: Boolean = true,
  val isHistorySheetOpen: Boolean = false,
)

class CalculatorViewModel(
  private val storage: CalculatorStorage,
  private val engine: CalculatorEngine = CalculatorEngine(),
) : ViewModel() {

  private val _uiState = MutableStateFlow(
    CalculatorUiState(
      calculator = engine.currentState(),
      history = storage.loadHistory(),
      isDarkTheme = storage.loadIsDarkTheme(),
    )
  )
  val uiState: StateFlow<CalculatorUiState> = _uiState.asStateFlow()

  fun onDigit(digit: String) {
    val next = engine.inputDigit(digit)
    _uiState.update { it.copy(calculator = next) }
  }

  fun onDecimal() {
    val next = engine.inputDecimal()
    _uiState.update { it.copy(calculator = next) }
  }

  fun onOperation(operation: CalculatorOperation) {
    val next = engine.inputOperation(operation)
    _uiState.update { it.copy(calculator = next) }
  }

  fun onToggleSign() {
    val next = engine.toggleSign()
    _uiState.update { it.copy(calculator = next) }
  }

  fun onPercent() {
    val next = engine.applyPercent()
    _uiState.update { it.copy(calculator = next) }
  }

  fun onBackspace() {
    val next = engine.backspace()
    _uiState.update { it.copy(calculator = next) }
  }

  fun onClearAll() {
    val next = engine.clearAll()
    _uiState.update { it.copy(calculator = next) }
  }

  fun onEquals() {
    val outcome = engine.evaluate()
    val newEntry = outcome.historyEntry
    _uiState.update { current ->
      val updatedHistory = if (newEntry != null) {
        (listOf(newEntry) + current.history).take(MAX_HISTORY_ENTRIES)
      } else {
        current.history
      }
      if (newEntry != null) {
        storage.saveHistory(updatedHistory)
      }
      current.copy(
        calculator = outcome.state,
        history = updatedHistory,
      )
    }
  }

  fun onReuseHistoryEntry(entry: HistoryEntry) {
    val next = engine.loadValue(entry.rawResult)
    _uiState.update {
      it.copy(
        calculator = next,
        isHistorySheetOpen = false,
      )
    }
  }

  fun onDeleteHistoryEntry(id: String) {
    _uiState.update { current ->
      val updated = current.history.filterNot { it.id == id }
      storage.saveHistory(updated)
      current.copy(history = updated)
    }
  }

  fun onClearHistory() {
    storage.saveHistory(emptyList())
    _uiState.update { it.copy(history = emptyList()) }
  }

  fun onToggleTheme() {
    _uiState.update { current ->
      val nextDark = !current.isDarkTheme
      storage.saveIsDarkTheme(nextDark)
      current.copy(isDarkTheme = nextDark)
    }
  }

  fun onSetHistorySheetOpen(open: Boolean) {
    _uiState.update { it.copy(isHistorySheetOpen = open) }
  }

  companion object {
    private const val MAX_HISTORY_ENTRIES = 100

    fun factory(storage: CalculatorStorage): ViewModelProvider.Factory =
      object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
          return CalculatorViewModel(storage = storage) as T
        }
      }
  }
}
