package com.forma.calculator.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.forma.calculator.R
import com.forma.calculator.ui.components.CalculatorDisplay
import com.forma.calculator.ui.components.CalculatorKeypad
import com.forma.calculator.ui.components.HistoryPanel
import com.forma.calculator.ui.theme.FormaTheme
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalculatorScreen(
  uiState: CalculatorUiState,
  viewModel: CalculatorViewModel,
) {
  val context = LocalContext.current
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()
  val colors = FormaTheme.colors

  val copyTextTemplate = stringResource(R.string.label_result_copied_value)
  val reusedTextTemplate = stringResource(R.string.label_entry_reused)

  val handleCopyResult: (String) -> Unit = { value ->
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val clip = ClipData.newPlainText("Forma Calculator", value)
    clipboard.setPrimaryClip(clip)
    scope.launch {
      snackbarHostState.currentSnackbarData?.dismiss()
      snackbarHostState.showSnackbar(copyTextTemplate.format(value))
    }
  }

  val handleReuseEntry: (com.forma.calculator.calculator.HistoryEntry) -> Unit = { entry ->
    viewModel.onReuseHistoryEntry(entry)
    scope.launch {
      snackbarHostState.currentSnackbarData?.dismiss()
      snackbarHostState.showSnackbar(reusedTextTemplate.format(entry.result))
    }
  }

  Scaffold(
    modifier = Modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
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

      if (useTwoPaneLayout) {
        // Expanded / Tablet / Landscape: Calculator + persistent History side pane
        Row(modifier = Modifier.fillMaxSize()) {
          Column(
            modifier = Modifier
              .weight(1.25f)
              .fillMaxHeight()
              .padding(horizontal = 16.dp, vertical = 8.dp),
          ) {
            FormaTopBar(
              isDarkTheme = uiState.isDarkTheme,
              historyCount = uiState.history.size,
              showHistoryButton = false,
              onToggleTheme = viewModel::onToggleTheme,
              onOpenHistory = {},
            )

            CalculatorDisplay(
              state = uiState.calculator,
              onCopyResult = handleCopyResult,
              modifier = Modifier
                .fillMaxWidth()
                .weight(0.32f),
            )

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(
              color = colors.dividerSubtle,
              modifier = Modifier.padding(horizontal = 8.dp),
            )
            Spacer(modifier = Modifier.height(12.dp))

            CalculatorKeypad(
              activeOperation = uiState.calculator.activeOperation,
              onDigit = viewModel::onDigit,
              onDecimal = viewModel::onDecimal,
              onOperation = viewModel::onOperation,
              onToggleSign = viewModel::onToggleSign,
              onPercent = viewModel::onPercent,
              onBackspace = viewModel::onBackspace,
              onClearAll = viewModel::onClearAll,
              onEquals = viewModel::onEquals,
              spacing = if (isShortLandscape) 7.dp else 10.dp,
              cornerRadius = if (isShortLandscape) 16.dp else 20.dp,
              modifier = Modifier
                .fillMaxWidth()
                .weight(0.68f)
                .padding(bottom = 8.dp),
            )
          }

          VerticalDivider(color = colors.dividerSubtle, thickness = 1.dp)

          Surface(
            modifier = Modifier
              .weight(0.75f)
              .fillMaxHeight(),
            color = MaterialTheme.colorScheme.surface,
          ) {
            HistoryPanel(
              entries = uiState.history,
              onReuseEntry = handleReuseEntry,
              onDeleteEntry = viewModel::onDeleteHistoryEntry,
              onClearHistory = viewModel::onClearHistory,
            )
          }
        }
      } else {
        // Compact Portrait Phone Layout
        Box(
          modifier = Modifier.fillMaxSize(),
          contentAlignment = Alignment.Center,
        ) {
          Column(
            modifier = Modifier
              .fillMaxSize()
              .widthIn(max = 520.dp),
          ) {
            FormaTopBar(
              isDarkTheme = uiState.isDarkTheme,
              historyCount = uiState.history.size,
              showHistoryButton = true,
              onToggleTheme = viewModel::onToggleTheme,
              onOpenHistory = { viewModel.onSetHistorySheetOpen(true) },
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            )

            CalculatorDisplay(
              state = uiState.calculator,
              onCopyResult = handleCopyResult,
              modifier = Modifier
                .fillMaxWidth()
                .weight(0.36f)
                .padding(bottom = 14.dp),
            )

            HorizontalDivider(
              color = colors.dividerSubtle,
              thickness = 1.dp,
              modifier = Modifier.padding(horizontal = 20.dp),
            )

            Spacer(modifier = Modifier.height(14.dp))

            CalculatorKeypad(
              activeOperation = uiState.calculator.activeOperation,
              onDigit = viewModel::onDigit,
              onDecimal = viewModel::onDecimal,
              onOperation = viewModel::onOperation,
              onToggleSign = viewModel::onToggleSign,
              onPercent = viewModel::onPercent,
              onBackspace = viewModel::onBackspace,
              onClearAll = viewModel::onClearAll,
              onEquals = viewModel::onEquals,
              spacing = 11.dp,
              cornerRadius = 24.dp,
              modifier = Modifier
                .fillMaxWidth()
                .weight(0.64f)
                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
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
            .height(520.dp)
            .navigationBarsPadding(),
        ) {
          HistoryPanel(
            entries = uiState.history,
            onReuseEntry = handleReuseEntry,
            onDeleteEntry = viewModel::onDeleteHistoryEntry,
            onClearHistory = viewModel::onClearHistory,
            onClose = { viewModel.onSetHistorySheetOpen(false) },
          )
        }
      }
    }
  }
}

@Composable
private fun FormaTopBar(
  isDarkTheme: Boolean,
  historyCount: Int,
  showHistoryButton: Boolean,
  onToggleTheme: () -> Unit,
  onOpenHistory: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val historyCountDesc = stringResource(R.string.history_count_desc, historyCount)
  val historyLabel = stringResource(R.string.cd_history)
  val themeToggleLabel = stringResource(
    if (isDarkTheme) R.string.cd_theme_toggle_light else R.string.cd_theme_toggle_dark
  )

  Row(
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    // Minimal geometric wordmark with single amber accent dot
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.padding(start = 8.dp),
    ) {
      Box(
        modifier = Modifier
          .size(8.dp)
          .background(color = MaterialTheme.colorScheme.primary, shape = CircleShape),
      )
      Spacer(modifier = Modifier.width(10.dp))
      Text(
        text = stringResource(R.string.brand_wordmark),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.85f),
      )
    }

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
              modifier = Modifier.size(23.dp),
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
        onClick = onToggleTheme,
        modifier = Modifier
          .semantics { contentDescription = themeToggleLabel }
          .testTag("top_theme_toggle_button"),
      ) {
        AnimatedContent(
          targetState = isDarkTheme,
          transitionSpec = {
            (fadeIn(tween(180)) + scaleIn(initialScale = 0.8f)) togetherWith
              (fadeOut(tween(150)) + scaleOut(targetScale = 0.8f))
          },
          label = "theme_icon",
        ) { dark ->
          Icon(
            imageVector = if (dark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp),
          )
        }
      }
    }
  }
}
