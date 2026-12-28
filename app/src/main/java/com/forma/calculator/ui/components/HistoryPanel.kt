package com.forma.calculator.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.forma.calculator.R
import com.forma.calculator.calculator.HistoryEntry
import com.forma.calculator.ui.theme.FormaTheme
import com.forma.calculator.ui.theme.SpaceGroteskFontFamily
import java.text.DateFormat
import java.util.Calendar
import java.util.Date

@Composable
fun HistoryPanel(
  entries: List<HistoryEntry>,
  onReuseEntry: (HistoryEntry) -> Unit,
  onDeleteEntry: (String) -> Unit,
  onClearHistory: () -> Unit,
  modifier: Modifier = Modifier,
  onClose: (() -> Unit)? = null,
) {
  val colors = FormaTheme.colors
  var showClearDialog by remember { mutableStateOf(false) }

  val grouped = remember(entries) {
    val startOfToday = Calendar.getInstance().apply {
      set(Calendar.HOUR_OF_DAY, 0)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    val todayEntries = entries.filter { it.timestampMillis >= startOfToday }
    val earlierEntries = entries.filter { it.timestampMillis < startOfToday }
    todayEntries to earlierEntries
  }

  Column(
    modifier = modifier.fillMaxSize(),
  ) {
    // Panel header
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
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
        visible = entries.isNotEmpty(),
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

    HorizontalDivider(color = colors.dividerSubtle, thickness = 1.dp)

    if (entries.isEmpty()) {
      HistoryEmptyState(
        modifier = Modifier
          .fillMaxWidth()
          .weight(1f),
      )
    } else {
      LazyColumn(
        modifier = Modifier
          .fillMaxWidth()
          .weight(1f)
          .testTag("history_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        val (todayEntries, earlierEntries) = grouped

        if (todayEntries.isNotEmpty()) {
          item(key = "section_today") {
            HistorySectionHeader(text = stringResource(R.string.history_today))
          }
          items(todayEntries, key = { it.id }) { entry ->
            HistoryEntryCard(
              entry = entry,
              onReuse = { onReuseEntry(entry) },
              onDelete = { onDeleteEntry(entry.id) },
            )
          }
        }

        if (earlierEntries.isNotEmpty()) {
          item(key = "section_earlier") {
            HistorySectionHeader(
              text = stringResource(R.string.history_earlier),
              modifier = Modifier.padding(top = if (todayEntries.isNotEmpty()) 8.dp else 0.dp),
            )
          }
          items(earlierEntries, key = { it.id }) { entry ->
            HistoryEntryCard(
              entry = entry,
              onReuse = { onReuseEntry(entry) },
              onDelete = { onDeleteEntry(entry.id) },
            )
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
    color = FormaTheme.colors.displayTertiary,
    modifier = modifier.padding(start = 6.dp, bottom = 2.dp),
  )
}

@Composable
private fun HistoryEntryCard(
  entry: HistoryEntry,
  onReuse: () -> Unit,
  onDelete: () -> Unit,
) {
  val colors = FormaTheme.colors
  val formattedTime = remember(entry.timestampMillis) {
    DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(entry.timestampMillis))
  }
  val shape = RoundedCornerShape(16.dp)

  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .clip(shape)
      .clickable(onClick = onReuse)
      .testTag("history_item_${entry.id}"),
    shape = shape,
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (colors.isDark) 0.72f else 0.85f),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(
        modifier = Modifier.weight(1f),
        horizontalAlignment = Alignment.End,
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = formattedTime,
            style = MaterialTheme.typography.labelSmall,
            color = colors.displayTertiary,
          )
          Text(
            text = entry.expression,
            style = MaterialTheme.typography.bodyMedium.copy(
              fontFamily = SpaceGroteskFontFamily,
              fontFeatureSettings = "tnum",
            ),
            color = colors.displaySecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.End,
            modifier = Modifier
              .weight(1f)
              .padding(start = 12.dp),
          )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = "= ${entry.result}",
          style = MaterialTheme.typography.headlineSmall.copy(
            fontFamily = SpaceGroteskFontFamily,
            fontSize = 23.sp,
            fontWeight = FontWeight.Medium,
            fontFeatureSettings = "tnum",
          ),
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          textAlign = TextAlign.End,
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

@Composable
private fun HistoryEmptyState(modifier: Modifier = Modifier) {
  val colors = FormaTheme.colors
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
            imageVector = Icons.Outlined.History,
            contentDescription = null,
            tint = colors.displayTertiary,
            modifier = Modifier.size(28.dp),
          )
        }
      }
      Spacer(modifier = Modifier.height(16.dp))
      Text(
        text = stringResource(R.string.history_empty_title),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center,
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = stringResource(R.string.history_empty_subtitle),
        style = MaterialTheme.typography.bodyMedium,
        color = colors.displaySecondary,
        textAlign = TextAlign.Center,
      )
    }
  }
}
