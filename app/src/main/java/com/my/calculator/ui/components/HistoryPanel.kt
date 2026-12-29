package com.my.calculator.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.my.calculator.R
import com.my.calculator.calculator.CalculatorMode
import com.my.calculator.calculator.HistoryEntry
import com.my.calculator.ui.theme.CalculatorTheme
import com.my.calculator.ui.theme.displayFontFor
import java.text.DateFormat
import java.util.Calendar
import java.util.Date

private data class GroupedHistory(
  val today: List<HistoryEntry>,
  val yesterday: List<HistoryEntry>,
  val earlier: List<HistoryEntry>,
)

@Composable
fun HistoryPanel(
  totalEntryCount: Int,
  entries: List<HistoryEntry>,
  searchQuery: String,
  onSearchQueryChange: (String) -> Unit,
  onReuseResult: (HistoryEntry) -> Unit,
  onReuseExpression: (HistoryEntry) -> Unit,
  onCopyResult: (HistoryEntry) -> Unit,
  onDeleteEntry: (HistoryEntry) -> Unit,
  onClearHistory: () -> Unit,
  modifier: Modifier = Modifier,
  onClose: (() -> Unit)? = null,
) {
  val colors = CalculatorTheme.colors
  var showClearDialog by remember { mutableStateOf(false) }

  // Refresh midnight boundaries whenever entries change or the panel re-enters composition
  var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
  LaunchedEffect(entries.size, totalEntryCount, searchQuery) {
    nowMillis = System.currentTimeMillis()
  }

  val grouped = remember(entries, nowMillis) {
    val startOfToday = Calendar.getInstance().apply {
      timeInMillis = nowMillis
      set(Calendar.HOUR_OF_DAY, 0)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    val startOfYesterday = Calendar.getInstance().apply {
      timeInMillis = startOfToday
      add(Calendar.DAY_OF_YEAR, -1)
    }.timeInMillis

    val todayEntries = mutableListOf<HistoryEntry>()
    val yesterdayEntries = mutableListOf<HistoryEntry>()
    val earlierEntries = mutableListOf<HistoryEntry>()

    for (entry in entries) {
      when {
        entry.timestampMillis >= startOfToday -> todayEntries.add(entry)
        entry.timestampMillis >= startOfYesterday -> yesterdayEntries.add(entry)
        else -> earlierEntries.add(entry)
      }
    }

    GroupedHistory(
      today = todayEntries,
      yesterday = yesterdayEntries,
      earlier = earlierEntries,
    )
  }

  Column(
    modifier = modifier.fillMaxSize(),
  ) {
    // Panel header
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = Icons.Outlined.History,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(20.dp),
      )
      Spacer(modifier = Modifier.width(10.dp))
      Text(
        text = stringResource(R.string.history_title),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.weight(1f),
      )

      AnimatedVisibility(
        visible = totalEntryCount > 0,
        enter = fadeIn(),
        exit = fadeOut(),
      ) {
        TextButton(
          onClick = { showClearDialog = true },
          modifier = Modifier.testTag("history_clear_button"),
        ) {
          Text(
            text = stringResource(R.string.history_clear),
            style = MaterialTheme.typography.labelLarge,
            color = colors.clearContent,
          )
        }
      }

      if (onClose != null) {
        IconButton(
          onClick = onClose,
          modifier = Modifier.testTag("history_close_button"),
        ) {
          Icon(
            imageVector = Icons.Outlined.Close,
            contentDescription = stringResource(R.string.cd_close_history),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }

    // Live search bar (visible whenever there is saved history or an active query)
    AnimatedVisibility(visible = totalEntryCount > 0 || searchQuery.isNotEmpty()) {
      OutlinedTextField(
        value = searchQuery,
        onValueChange = onSearchQueryChange,
        placeholder = {
          Text(
            text = stringResource(R.string.history_search_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.displayTertiary,
          )
        },
        leadingIcon = {
          Icon(
            imageVector = Icons.Outlined.Search,
            contentDescription = null,
            tint = colors.displayTertiary,
            modifier = Modifier.size(20.dp),
          )
        },
        trailingIcon = {
          if (searchQuery.isNotEmpty()) {
            IconButton(
              onClick = { onSearchQueryChange("") },
              modifier = Modifier.testTag("history_search_clear"),
            ) {
              Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = stringResource(R.string.cd_clear_search),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
              )
            }
          }
        },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
          focusedBorderColor = MaterialTheme.colorScheme.primary,
          unfocusedBorderColor = colors.dividerSubtle,
          focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
          unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.30f),
          focusedTextColor = MaterialTheme.colorScheme.onSurface,
          unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
          cursorColor = MaterialTheme.colorScheme.primary,
        ),
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 8.dp)
          .testTag("history_search_input"),
      )
    }

    HorizontalDivider(color = colors.dividerSubtle, thickness = 1.dp)

    when {
      totalEntryCount == 0 -> {
        HistoryStatusState(
          icon = Icons.Outlined.History,
          title = stringResource(R.string.history_empty_title),
          subtitle = stringResource(R.string.history_empty_subtitle),
          modifier = Modifier
            .fillMaxWidth()
            .weight(1f)
            .testTag("history_empty_state"),
        )
      }

      entries.isEmpty() -> {
        HistoryStatusState(
          icon = Icons.Outlined.SearchOff,
          title = stringResource(R.string.history_no_results_title),
          subtitle = stringResource(R.string.history_no_results_subtitle),
          modifier = Modifier
            .fillMaxWidth()
            .weight(1f)
            .testTag("history_no_results_state"),
        )
      }

      else -> {
        LazyColumn(
          modifier = Modifier
            .fillMaxWidth()
            .weight(1f)
            .testTag("history_list"),
          contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          if (grouped.today.isNotEmpty()) {
            item(key = "section_today") {
              HistorySectionHeader(text = stringResource(R.string.history_today))
            }
            items(grouped.today, key = { it.id }) { entry ->
              HistoryEntryCard(
                entry = entry,
                showDate = false,
                onReuseResult = { onReuseResult(entry) },
                onReuseExpression = { onReuseExpression(entry) },
                onCopyResult = { onCopyResult(entry) },
                onDelete = { onDeleteEntry(entry) },
              )
            }
          }

          if (grouped.yesterday.isNotEmpty()) {
            item(key = "section_yesterday") {
              HistorySectionHeader(
                text = stringResource(R.string.history_yesterday),
                modifier = Modifier.padding(top = if (grouped.today.isNotEmpty()) 8.dp else 0.dp),
              )
            }
            items(grouped.yesterday, key = { it.id }) { entry ->
              HistoryEntryCard(
                entry = entry,
                showDate = false,
                onReuseResult = { onReuseResult(entry) },
                onReuseExpression = { onReuseExpression(entry) },
                onCopyResult = { onCopyResult(entry) },
                onDelete = { onDeleteEntry(entry) },
              )
            }
          }

          if (grouped.earlier.isNotEmpty()) {
            item(key = "section_earlier") {
              HistorySectionHeader(
                text = stringResource(R.string.history_earlier),
                modifier = Modifier.padding(
                  top = if (grouped.today.isNotEmpty() || grouped.yesterday.isNotEmpty()) 8.dp else 0.dp,
                ),
              )
            }
            items(grouped.earlier, key = { it.id }) { entry ->
              HistoryEntryCard(
                entry = entry,
                showDate = true,
                onReuseResult = { onReuseResult(entry) },
                onReuseExpression = { onReuseExpression(entry) },
                onCopyResult = { onCopyResult(entry) },
                onDelete = { onDeleteEntry(entry) },
              )
            }
          }
        }
      }
    }
  }

  if (showClearDialog) {
    AlertDialog(
      onDismissRequest = { showClearDialog = false },
      containerColor = MaterialTheme.colorScheme.surfaceVariant,
      title = {
        Text(
          text = stringResource(R.string.history_clear_dialog_title),
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
      },
      text = {
        Text(
          text = stringResource(R.string.history_clear_dialog_message),
          style = MaterialTheme.typography.bodyLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            showClearDialog = false
            onClearHistory()
          },
          modifier = Modifier.testTag("history_clear_confirm"),
        ) {
          Text(
            text = stringResource(R.string.history_clear_confirm),
            color = colors.clearContent,
          )
        }
      },
      dismissButton = {
        TextButton(
          onClick = { showClearDialog = false },
          modifier = Modifier.testTag("history_clear_cancel"),
        ) {
          Text(
            text = stringResource(R.string.history_cancel),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      },
    )
  }
}

@Composable
private fun HistorySectionHeader(
  text: String,
  modifier: Modifier = Modifier,
) {
  Text(
    text = text.uppercase(),
    style = MaterialTheme.typography.labelSmall,
    color = CalculatorTheme.colors.displayTertiary,
    modifier = modifier.padding(start = 6.dp, bottom = 2.dp),
  )
}

@Composable
private fun HistoryEntryCard(
  entry: HistoryEntry,
  showDate: Boolean,
  onReuseResult: () -> Unit,
  onReuseExpression: () -> Unit,
  onCopyResult: () -> Unit,
  onDelete: () -> Unit,
) {
  val colors = CalculatorTheme.colors
  val displayFont = displayFontFor(colors.themeId)
  val formattedStamp = remember(entry.timestampMillis, showDate) {
    val date = Date(entry.timestampMillis)
    if (showDate) {
      val datePart = DateFormat.getDateInstance(DateFormat.MEDIUM).format(date)
      val timePart = DateFormat.getTimeInstance(DateFormat.SHORT).format(date)
      "$datePart · $timePart"
    } else {
      DateFormat.getTimeInstance(DateFormat.SHORT).format(date)
    }
  }
  val shape = RoundedCornerShape(colors.keyCornerRadius.coerceIn(10.dp, 20.dp))

  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .clip(shape)
      .clickable(onClick = onReuseResult)
      .testTag("history_item_${entry.id}"),
    shape = shape,
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (colors.isDark) 0.72f else 0.85f),
    border = if (colors.keyBorderWidth > 0.dp) {
      BorderStroke(colors.keyBorderWidth, colors.keyHairline)
    } else {
      null
    },
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 16.dp, top = 12.dp, bottom = 4.dp, end = 4.dp),
    ) {
      // Metadata row: timestamp + optional SCI badge + expression
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(end = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = formattedStamp,
            style = MaterialTheme.typography.labelSmall,
            color = colors.displayTertiary,
            maxLines = 1,
          )
          if (entry.mode == CalculatorMode.SCIENTIFIC) {
            Surface(
              shape = RoundedCornerShape(6.dp),
              color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
            ) {
              Text(
                text = stringResource(R.string.mode_scientific),
                style = MaterialTheme.typography.labelSmall.copy(
                  fontSize = 10.sp,
                  fontWeight = FontWeight.SemiBold,
                ),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(6.dp))

      // Expression & result readout
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(end = 12.dp),
        horizontalAlignment = Alignment.End,
      ) {
        Text(
          text = entry.expression,
          style = MaterialTheme.typography.bodyMedium.copy(
            fontFamily = displayFont,
            fontFeatureSettings = "tnum",
          ),
          color = colors.displaySecondary,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
          textAlign = TextAlign.End,
          modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = "= ${entry.result}",
          style = MaterialTheme.typography.headlineSmall.copy(
            fontFamily = displayFont,
            fontSize = 22.sp,
            fontWeight = FontWeight.SemiBold,
            fontFeatureSettings = "tnum",
          ),
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          textAlign = TextAlign.End,
          modifier = Modifier.fillMaxWidth(),
        )
      }

      // Action strip: reuse Result / Expression chips + Copy + Delete (all 48dp targets)
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          ReuseActionChip(
            label = stringResource(R.string.history_use_result),
            onClick = onReuseResult,
            testTag = "history_reuse_result_${entry.id}",
          )
          ReuseActionChip(
            label = stringResource(R.string.history_use_expression),
            onClick = onReuseExpression,
            testTag = "history_reuse_expr_${entry.id}",
          )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(
            onClick = onCopyResult,
            modifier = Modifier.testTag("history_copy_${entry.id}"),
          ) {
            Icon(
              imageVector = Icons.Outlined.ContentCopy,
              contentDescription = stringResource(R.string.cd_copy_history_item),
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(18.dp),
            )
          }
          IconButton(
            onClick = onDelete,
            modifier = Modifier.testTag("history_delete_${entry.id}"),
          ) {
            Icon(
              imageVector = Icons.Outlined.DeleteOutline,
              contentDescription = stringResource(R.string.cd_delete_history_item),
              tint = colors.displayTertiary,
              modifier = Modifier.size(19.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun ReuseActionChip(
  label: String,
  onClick: () -> Unit,
  testTag: String,
) {
  Box(
    modifier = Modifier
      .minimumInteractiveComponentSize()
      .clip(RoundedCornerShape(10.dp))
      .clickable(onClick = onClick)
      .testTag(testTag)
      .padding(horizontal = 8.dp, vertical = 6.dp),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
      color = MaterialTheme.colorScheme.primary,
      maxLines = 1,
    )
  }
}

@Composable
private fun HistoryStatusState(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  title: String,
  subtitle: String,
  modifier: Modifier = Modifier,
) {
  val colors = CalculatorTheme.colors
  Box(
    modifier = modifier.padding(32.dp),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.size(64.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.displayTertiary,
            modifier = Modifier.size(28.dp),
          )
        }
      }
      Spacer(modifier = Modifier.height(16.dp))
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center,
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = colors.displaySecondary,
        textAlign = TextAlign.Center,
      )
    }
  }
}
