package com.my.calculator.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.view.SoundEffectConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.utf16CodePoint
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.my.calculator.R
import com.my.calculator.calculator.AngleUnit
import com.my.calculator.calculator.CalculatorMode
import com.my.calculator.calculator.CalculatorOperation
import com.my.calculator.calculator.CopyFormat
import com.my.calculator.calculator.HistoryEntry
import com.my.calculator.ui.components.CalculatorDisplay
import com.my.calculator.ui.components.CalculatorKeypad
import com.my.calculator.ui.components.HistoryPanel
import com.my.calculator.ui.components.SettingsPanel
import com.my.calculator.ui.theme.CalculatorTheme
import com.my.calculator.ui.theme.calculatorBackdrop
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalculatorScreen(
  uiState: CalculatorUiState,
  viewModel: CalculatorViewModel,
) {
  val context = LocalContext.current
  val view = LocalView.current
  val haptic = LocalHapticFeedback.current
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()
  val colors = CalculatorTheme.colors
  val focusRequester = remember { FocusRequester() }

  LaunchedEffect(Unit) {
    focusRequester.requestFocus()
  }

  val appName = stringResource(R.string.app_name)
  val copyTextTemplate = stringResource(R.string.label_result_copied_value)
  val reusedTextTemplate = stringResource(R.string.label_entry_reused)
  val expressionReusedText = stringResource(R.string.label_expression_reused)
  val pastedTextTemplate = stringResource(R.string.label_pasted)
  val pasteInvalidText = stringResource(R.string.label_paste_invalid)
  val deletedMessage = stringResource(R.string.history_deleted_message)
  val undoLabel = stringResource(R.string.action_undo)
  val memorySavedText = stringResource(R.string.label_memory_saved)
  val memoryClearedText = stringResource(R.string.label_memory_cleared)

  val showSnackbarMessage: (String) -> Unit = { message ->
    scope.launch {
      snackbarHostState.currentSnackbarData?.dismiss()
      snackbarHostState.showSnackbar(message = message, duration = SnackbarDuration.Short)
    }
  }

  val handleFeedback: (Boolean) -> Unit = { isStrong ->
    if (uiState.preferences.hapticsEnabled) {
      haptic.performHapticFeedback(
        if (isStrong) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove,
      )
    }
    if (uiState.preferences.soundEnabled) {
      view.playSoundEffect(SoundEffectConstants.CLICK)
    }
  }

  val handleCopyResult: (String) -> Unit = { value ->
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val clip = ClipData.newPlainText(appName, value)
    clipboard.setPrimaryClip(clip)
    showSnackbarMessage(copyTextTemplate.format(value))
  }

  val handleCopyHistoryEntry: (HistoryEntry) -> Unit = { entry ->
    val payload = if (uiState.preferences.copyFormat == CopyFormat.RAW) {
      entry.rawResult
    } else {
      entry.result
    }
    handleCopyResult(payload)
  }

  val handlePaste: () -> Unit = {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val text = clipboard.primaryClip?.takeIf { it.itemCount > 0 }
      ?.getItemAt(0)
      ?.coerceToText(context)
      ?.toString()
      .orEmpty()
    if (text.isNotBlank() && viewModel.onPaste(text)) {
      showSnackbarMessage(pastedTextTemplate.format(text.trim()))
    } else {
      showSnackbarMessage(pasteInvalidText)
    }
  }

  val handleReuseResult: (HistoryEntry) -> Unit = { entry ->
    viewModel.onReuseHistoryResult(entry)
    showSnackbarMessage(reusedTextTemplate.format(entry.result))
  }

  val handleReuseExpression: (HistoryEntry) -> Unit = { entry ->
    viewModel.onReuseHistoryExpression(entry)
    showSnackbarMessage(expressionReusedText)
  }

  val handleDeleteHistory: (HistoryEntry) -> Unit = { entry ->
    val removed = viewModel.onDeleteHistoryEntry(entry.id)
    if (removed != null) {
      scope.launch {
        snackbarHostState.currentSnackbarData?.dismiss()
        val result = snackbarHostState.showSnackbar(
          message = deletedMessage,
          actionLabel = undoLabel,
          duration = SnackbarDuration.Short,
        )
        if (result == SnackbarResult.ActionPerformed) {
          viewModel.onUndoDeleteHistory()
        }
      }
    }
  }

  val handleMemoryAdd: () -> Unit = {
    if (viewModel.onMemoryAdd()) {
      showSnackbarMessage(memorySavedText)
    }
  }

  val handleMemorySubtract: () -> Unit = {
    if (viewModel.onMemorySubtract()) {
      showSnackbarMessage(memorySavedText)
    }
  }

  val handleMemoryClear: () -> Unit = {
    viewModel.onMemoryClear()
    showSnackbarMessage(memoryClearedText)
  }

  val handleHardwareKey: (KeyEvent) -> Boolean = { event ->
    if (event.type != KeyEventType.KeyDown) {
      false
    } else if (uiState.isHistorySheetOpen || uiState.isSettingsSheetOpen) {
      false
    } else {
      when {
        event.isCtrlPressed && event.key == Key.C -> {
          if (uiState.calculator.error == null) {
            val payload = if (uiState.preferences.copyFormat == CopyFormat.RAW) {
              uiState.calculator.rawDisplayValue.ifEmpty { uiState.calculator.displayText }
            } else {
              uiState.calculator.displayText
            }
            handleCopyResult(payload)
          }
          true
        }
        event.isCtrlPressed && event.key == Key.V -> {
          handlePaste()
          true
        }
        event.isCtrlPressed && event.key == Key.Z -> {
          if (event.isShiftPressed) viewModel.onRedo() else viewModel.onUndo()
          true
        }
        event.isCtrlPressed && event.key == Key.Y -> {
          viewModel.onRedo()
          true
        }
        event.key == Key.Enter || event.key == Key.NumPadEnter || event.key == Key.Equals -> {
          viewModel.onEquals()
          true
        }
        event.key == Key.Backspace -> {
          viewModel.onBackspace()
          true
        }
        event.key == Key.Escape || event.key == Key.Delete -> {
          viewModel.onClearAll()
          true
        }
        else -> {
          val ch = event.utf16CodePoint.toChar()
          when (ch) {
            in '0'..'9' -> { viewModel.onDigit(ch.toString()); true }
            '.' -> { viewModel.onDecimal(); true }
            '+' -> { viewModel.onOperation(CalculatorOperation.ADD); true }
            '-' -> { viewModel.onOperation(CalculatorOperation.SUBTRACT); true }
            '*' -> { viewModel.onOperation(CalculatorOperation.MULTIPLY); true }
            '/' -> { viewModel.onOperation(CalculatorOperation.DIVIDE); true }
            '(' -> { viewModel.onOpenParen(); true }
            ')' -> { viewModel.onCloseParen(); true }
            '^' -> { viewModel.onPower(); true }
            '%' -> { viewModel.onPercent(); true }
            '!' -> { viewModel.onFactorial(); true }
            '=' -> { viewModel.onEquals(); true }
            else -> false
          }
        }
      }
    }
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .calculatorBackdrop(colors, MaterialTheme.colorScheme.background)
      .focusRequester(focusRequester)
      .focusable()
      .onPreviewKeyEvent(handleHardwareKey),
  ) {
    Scaffold(
      modifier = Modifier.fillMaxSize(),
      containerColor = androidx.compose.ui.graphics.Color.Transparent,
      contentWindowInsets = WindowInsets.safeDrawing,
      snackbarHost = {
        SnackbarHost(
          hostState = snackbarHostState,
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
      },
    ) { innerPadding ->
      BoxWithConstraints(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding),
      ) {
        val useTwoPaneLayout = maxWidth >= 640.dp || (maxWidth > maxHeight && maxWidth >= 560.dp)
        val isShortLandscape = maxHeight < 460.dp
        val isScientific = uiState.preferences.calculatorMode == CalculatorMode.SCIENTIFIC

        if (useTwoPaneLayout) {
          // Adaptive Tablet / Landscape: Calculator + persistent searchable History pane
          Row(modifier = Modifier.fillMaxSize()) {
            Column(
              modifier = Modifier
                .weight(1.25f)
                .fillMaxHeight()
                .padding(horizontal = 14.dp, vertical = 6.dp),
            ) {
              CalculatorTopBar(
                calculatorMode = uiState.preferences.calculatorMode,
                angleUnit = uiState.preferences.angleUnit,
                historyCount = uiState.history.size,
                showHistoryButton = false,
                onToggleMode = {
                  handleFeedback(false)
                  viewModel.onToggleCalculatorMode()
                },
                onToggleAngleUnit = {
                  handleFeedback(false)
                  viewModel.onToggleAngleUnit()
                },
                onOpenHistory = {},
                onOpenSettings = {
                  handleFeedback(false)
                  viewModel.onSetSettingsSheetOpen(true)
                },
              )

              CalculatorDisplay(
                state = uiState.calculator,
                copyFormat = uiState.preferences.copyFormat,
                onCopyResult = handleCopyResult,
                onPaste = handlePaste,
                onUndo = viewModel::onUndo,
                onRedo = viewModel::onRedo,
                onMemoryRecall = viewModel::onMemoryRecall,
                onFeedback = handleFeedback,
                showActionStrip = !isShortLandscape,
                modifier = Modifier
                  .fillMaxWidth()
                  .weight(if (isShortLandscape) 0.28f else if (isScientific) 0.25f else 0.34f),
              )

              Spacer(modifier = Modifier.height(6.dp))
              HorizontalDivider(
                color = colors.dividerSubtle,
                modifier = Modifier.padding(horizontal = 8.dp),
              )
              Spacer(modifier = Modifier.height(8.dp))

              CalculatorKeypad(
                mode = uiState.preferences.calculatorMode,
                angleUnit = uiState.preferences.angleUnit,
                isInverse = uiState.isInverseFunctions,
                hasMemory = uiState.calculator.hasMemory,
                activeOperation = uiState.calculator.activeOperation,
                onDigit = viewModel::onDigit,
                onDecimal = viewModel::onDecimal,
                onOperation = viewModel::onOperation,
                onParenthesisSmart = viewModel::onParenthesisSmart,
                onOpenParen = viewModel::onOpenParen,
                onCloseParen = viewModel::onCloseParen,
                onToggleSign = viewModel::onToggleSign,
                onPercent = viewModel::onPercent,
                onFunction = viewModel::onFunction,
                onConstant = viewModel::onConstant,
                onPower = viewModel::onPower,
                onSquare = viewModel::onSquare,
                onReciprocal = viewModel::onReciprocal,
                onFactorial = viewModel::onFactorial,
                onToggleInverse = viewModel::onToggleInverse,
                onToggleAngleUnit = viewModel::onToggleAngleUnit,
                onMemoryClear = handleMemoryClear,
                onMemoryRecall = viewModel::onMemoryRecall,
                onMemoryAdd = handleMemoryAdd,
                onMemorySubtract = handleMemorySubtract,
                onBackspace = viewModel::onBackspace,
                onClearAll = viewModel::onClearAll,
                onEquals = viewModel::onEquals,
                onFeedback = handleFeedback,
                compact = isShortLandscape,
                modifier = Modifier
                  .fillMaxWidth()
                  .weight(if (isShortLandscape) 0.72f else if (isScientific) 0.75f else 0.66f)
                  .padding(bottom = 6.dp),
              )
            }

            VerticalDivider(color = colors.dividerSubtle, thickness = 1.dp)

            Surface(
              modifier = Modifier
                .weight(0.75f)
                .fillMaxHeight(),
              color = MaterialTheme.colorScheme.surface.copy(alpha = if (colors.isDark) 0.88f else 0.92f),
            ) {
              HistoryPanel(
                totalEntryCount = uiState.history.size,
                entries = uiState.filteredHistory,
                searchQuery = uiState.historySearchQuery,
                onSearchQueryChange = viewModel::onHistorySearchChange,
                onReuseResult = handleReuseResult,
                onReuseExpression = handleReuseExpression,
                onCopyResult = handleCopyHistoryEntry,
                onDeleteEntry = handleDeleteHistory,
                onClearHistory = viewModel::onClearHistory,
              )
            }
          }
        } else {
          // Compact Portrait One-Handed Phone Layout
          Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
          ) {
            Column(
              modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp),
            ) {
              CalculatorTopBar(
                calculatorMode = uiState.preferences.calculatorMode,
                angleUnit = uiState.preferences.angleUnit,
                historyCount = uiState.history.size,
                showHistoryButton = true,
                onToggleMode = {
                  handleFeedback(false)
                  viewModel.onToggleCalculatorMode()
                },
                onToggleAngleUnit = {
                  handleFeedback(false)
                  viewModel.onToggleAngleUnit()
                },
                onOpenHistory = {
                  handleFeedback(false)
                  viewModel.onSetHistorySheetOpen(true)
                },
                onOpenSettings = {
                  handleFeedback(false)
                  viewModel.onSetSettingsSheetOpen(true)
                },
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
              )

              CalculatorDisplay(
                state = uiState.calculator,
                copyFormat = uiState.preferences.copyFormat,
                onCopyResult = handleCopyResult,
                onPaste = handlePaste,
                onUndo = viewModel::onUndo,
                onRedo = viewModel::onRedo,
                onMemoryRecall = viewModel::onMemoryRecall,
                onFeedback = handleFeedback,
                modifier = Modifier
                  .fillMaxWidth()
                  .weight(if (isScientific) 0.25f else 0.35f)
                  .padding(bottom = 8.dp),
              )

              HorizontalDivider(
                color = colors.dividerSubtle,
                thickness = 1.dp,
                modifier = Modifier.padding(horizontal = 20.dp),
              )

              Spacer(modifier = Modifier.height(10.dp))

              CalculatorKeypad(
                mode = uiState.preferences.calculatorMode,
                angleUnit = uiState.preferences.angleUnit,
                isInverse = uiState.isInverseFunctions,
                hasMemory = uiState.calculator.hasMemory,
                activeOperation = uiState.calculator.activeOperation,
                onDigit = viewModel::onDigit,
                onDecimal = viewModel::onDecimal,
                onOperation = viewModel::onOperation,
                onParenthesisSmart = viewModel::onParenthesisSmart,
                onOpenParen = viewModel::onOpenParen,
                onCloseParen = viewModel::onCloseParen,
                onToggleSign = viewModel::onToggleSign,
                onPercent = viewModel::onPercent,
                onFunction = viewModel::onFunction,
                onConstant = viewModel::onConstant,
                onPower = viewModel::onPower,
                onSquare = viewModel::onSquare,
                onReciprocal = viewModel::onReciprocal,
                onFactorial = viewModel::onFactorial,
                onToggleInverse = viewModel::onToggleInverse,
                onToggleAngleUnit = viewModel::onToggleAngleUnit,
                onMemoryClear = handleMemoryClear,
                onMemoryRecall = viewModel::onMemoryRecall,
                onMemoryAdd = handleMemoryAdd,
                onMemorySubtract = handleMemorySubtract,
                onBackspace = viewModel::onBackspace,
                onClearAll = viewModel::onClearAll,
                onEquals = viewModel::onEquals,
                onFeedback = handleFeedback,
                modifier = Modifier
                  .fillMaxWidth()
                  .weight(if (isScientific) 0.75f else 0.65f)
                  .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
              )
            }
          }
        }
      }

      if (uiState.isHistorySheetOpen) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
          onDismissRequest = { viewModel.onSetHistorySheetOpen(false) },
          sheetState = sheetState,
          containerColor = MaterialTheme.colorScheme.surface,
          contentColor = MaterialTheme.colorScheme.onSurface,
          shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
          modifier = Modifier.testTag("history_modal_sheet"),
        ) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .fillMaxHeight(0.84f)
              .heightIn(max = 700.dp)
              .navigationBarsPadding(),
          ) {
            HistoryPanel(
              totalEntryCount = uiState.history.size,
              entries = uiState.filteredHistory,
              searchQuery = uiState.historySearchQuery,
              onSearchQueryChange = viewModel::onHistorySearchChange,
              onReuseResult = handleReuseResult,
              onReuseExpression = handleReuseExpression,
              onCopyResult = handleCopyHistoryEntry,
              onDeleteEntry = handleDeleteHistory,
              onClearHistory = viewModel::onClearHistory,
              onClose = { viewModel.onSetHistorySheetOpen(false) },
            )
          }
        }
      }

      if (uiState.isSettingsSheetOpen) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
          onDismissRequest = { viewModel.onSetSettingsSheetOpen(false) },
          sheetState = sheetState,
          containerColor = MaterialTheme.colorScheme.surface,
          contentColor = MaterialTheme.colorScheme.onSurface,
          shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
          modifier = Modifier.testTag("settings_modal_sheet"),
        ) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .fillMaxHeight(0.88f)
              .heightIn(max = 760.dp)
              .navigationBarsPadding(),
          ) {
            SettingsPanel(
              preferences = uiState.preferences,
              historyCount = uiState.history.size,
              onSelectAppearanceMode = viewModel::onSelectAppearanceMode,
              onSelectTheme = viewModel::onSelectTheme,
              onSetDynamicColor = viewModel::onSetDynamicColor,
              onSetAngleUnit = viewModel::onSetAngleUnit,
              onSetDecimalPrecision = viewModel::onSetDecimalPrecision,
              onSetThousandsSeparator = viewModel::onSetThousandsSeparator,
              onSetCopyFormat = viewModel::onSetCopyFormat,
              onSetHapticsEnabled = viewModel::onSetHapticsEnabled,
              onSetSoundEnabled = viewModel::onSetSoundEnabled,
              onClearHistory = viewModel::onClearHistory,
              onClose = { viewModel.onSetSettingsSheetOpen(false) },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun CalculatorTopBar(
  calculatorMode: CalculatorMode,
  angleUnit: AngleUnit,
  historyCount: Int,
  showHistoryButton: Boolean,
  onToggleMode: () -> Unit,
  onToggleAngleUnit: () -> Unit,
  onOpenHistory: () -> Unit,
  onOpenSettings: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = CalculatorTheme.colors
  val isScientific = calculatorMode == CalculatorMode.SCIENTIFIC
  val historyCountDesc = stringResource(R.string.history_count_desc, historyCount)
  val historyLabel = stringResource(R.string.cd_history)
  val modeToggleLabel = stringResource(R.string.cd_mode_toggle)
  val angleToggleLabel = stringResource(R.string.cd_angle_toggle)
  val settingsLabel = stringResource(R.string.cd_settings)

  Row(
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    // Left: Mode toggle pill (STD / SCI) + quick angle badge in SCI mode
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Surface(
        modifier = Modifier
          .minimumInteractiveComponentSize()
          .clip(RoundedCornerShape(14.dp))
          .clickable(role = Role.Button, onClick = onToggleMode)
          .semantics { contentDescription = modeToggleLabel }
          .testTag("top_mode_toggle"),
        shape = RoundedCornerShape(14.dp),
        color = if (isScientific) {
          MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
        } else {
          MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
        },
        border = if (colors.keyBorderWidth > 0.dp) {
          BorderStroke(
            colors.keyBorderWidth,
            if (isScientific) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else colors.keyHairline,
          )
        } else {
          null
        },
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Box(
            modifier = Modifier
              .size(6.dp)
              .background(
                color = if (isScientific) MaterialTheme.colorScheme.primary else colors.displayTertiary,
                shape = CircleShape,
              ),
          )
          Text(
            text = stringResource(if (isScientific) R.string.mode_scientific else R.string.mode_standard),
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = if (isScientific) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
          )
        }
      }

      AnimatedVisibility(
        visible = isScientific,
        enter = fadeIn(),
        exit = fadeOut(),
      ) {
        Surface(
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onToggleAngleUnit)
            .semantics { contentDescription = angleToggleLabel }
            .testTag("top_angle_chip"),
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
          border = if (colors.keyBorderWidth > 0.dp) {
            BorderStroke(colors.keyBorderWidth, colors.keyHairline)
          } else {
            null
          },
        ) {
          Text(
            text = angleUnit.label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
          )
        }
      }
    }

    // Right: History (compact) + Settings
    Row(verticalAlignment = Alignment.CenterVertically) {
      if (showHistoryButton) {
        IconButton(
          onClick = onOpenHistory,
          modifier = Modifier
            .semantics {
              contentDescription = if (historyCount > 0) {
                "$historyLabel, $historyCountDesc"
              } else {
                historyLabel
              }
            }
            .testTag("top_history_button"),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Outlined.History,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(22.dp),
            )
            if (historyCount > 0) {
              Box(
                modifier = Modifier
                  .align(Alignment.TopEnd)
                  .offset(x = 3.dp, y = (-2).dp)
                  .size(7.dp)
                  .background(MaterialTheme.colorScheme.primary, CircleShape),
              )
            }
          }
        }
      }

      IconButton(
        onClick = onOpenSettings,
        modifier = Modifier
          .semantics { contentDescription = settingsLabel }
          .testTag("top_settings_button"),
      ) {
        Icon(
          imageVector = Icons.Outlined.Settings,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(22.dp),
        )
      }
    }
  }
}
