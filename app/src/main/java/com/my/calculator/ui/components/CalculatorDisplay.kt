package com.my.calculator.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Redo
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.my.calculator.R
import com.my.calculator.calculator.CalculatorError
import com.my.calculator.calculator.CalculatorState
import com.my.calculator.calculator.CopyFormat
import com.my.calculator.ui.theme.CalculatorTheme
import com.my.calculator.ui.theme.displayFontFor

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CalculatorDisplay(
  state: CalculatorState,
  copyFormat: CopyFormat,
  onCopyResult: (String) -> Unit,
  onPaste: () -> Unit,
  onUndo: () -> Unit,
  onRedo: () -> Unit,
  onMemoryRecall: () -> Unit,
  onFeedback: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
  showActionStrip: Boolean = true,
) {
  val colors = CalculatorTheme.colors
  val displayFont = displayFontFor(colors.themeId)
  val displayScroll = rememberScrollState()
  val expressionScroll = rememberScrollState()

  val resolvedText = when (state.error) {
    CalculatorError.DIVIDE_BY_ZERO -> stringResource(R.string.error_divide_by_zero)
    CalculatorError.OVERFLOW -> stringResource(R.string.error_overflow)
    CalculatorError.INVALID_OPERATION -> stringResource(R.string.error_invalid)
    CalculatorError.DOMAIN_ERROR -> stringResource(R.string.error_domain)
    CalculatorError.UNMATCHED_PARENTHESIS -> stringResource(R.string.error_parentheses)
    null -> state.displayText
  }

  val isError = state.error != null
  val isMono = colors.themeId == com.my.calculator.data.ThemeId.DITHERING ||
    colors.themeId == com.my.calculator.data.ThemeId.NOTHING
  val copyHint = stringResource(R.string.cd_copy_result)
  val copyPayload = if (copyFormat == CopyFormat.RAW && !isError) {
    state.rawDisplayValue.ifEmpty { resolvedText }
  } else {
    resolvedText
  }

  LaunchedEffect(resolvedText) {
    displayScroll.scrollTo(displayScroll.maxValue)
  }

  LaunchedEffect(state.expressionText) {
    expressionScroll.scrollTo(expressionScroll.maxValue)
  }

  BoxWithConstraints(
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = 20.dp),
    contentAlignment = Alignment.BottomEnd,
  ) {
    val compactHeight = maxHeight < 135.dp
    val maxDisplaySp = when {
      compactHeight -> if (isMono) 38f else 44f
      maxWidth < 340.dp -> if (isMono) 46f else 52f
      else -> if (isMono) 58f else 66f
    }

    val dynamicFontSize: TextUnit = remember(resolvedText, isError, maxDisplaySp) {
      if (isError) {
        (maxDisplaySp * 0.44f).coerceIn(20f, 30f).sp
      } else {
        val len = resolvedText.length
        when {
          len <= 7 -> maxDisplaySp.sp
          len <= 10 -> (maxDisplaySp * 0.80f).sp
          len <= 13 -> (maxDisplaySp * 0.65f).sp
          len <= 17 -> (maxDisplaySp * 0.54f).sp
          len <= 22 -> (maxDisplaySp * 0.45f).sp
          else -> (maxDisplaySp * 0.39f).sp
        }
      }
    }

    Column(
      modifier = Modifier.fillMaxWidth(),
      horizontalAlignment = Alignment.End,
      verticalArrangement = Arrangement.Bottom,
    ) {
      // Completed expression above the active result (with horizontal scroll)
      Text(
        text = state.expressionText.ifEmpty { " " },
        style = MaterialTheme.typography.headlineSmall.copy(
          fontFamily = displayFont,
          fontSize = if (compactHeight) 16.sp else 20.sp,
          fontWeight = FontWeight.Normal,
          letterSpacing = 0.2.sp,
          fontFeatureSettings = "tnum",
        ),
        color = colors.displaySecondary,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Clip,
        textAlign = TextAlign.End,
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(expressionScroll)
          .testTag("display_expression"),
      )

      Spacer(modifier = Modifier.height(if (compactHeight) 2.dp else 6.dp))

      // Primary readout — clear visual distinction between active input and calculated result
      val interactionSource = remember { MutableInteractionSource() }
      val primaryColor = when {
        isError -> MaterialTheme.colorScheme.error
        state.isResultDisplayed -> MaterialTheme.colorScheme.onBackground
        else -> MaterialTheme.colorScheme.onBackground.copy(alpha = 0.90f)
      }

      Text(
        text = resolvedText,
        style = MaterialTheme.typography.displayLarge.copy(
          fontFamily = displayFont,
          fontWeight = when {
            isError -> FontWeight.Medium
            state.isResultDisplayed -> FontWeight.SemiBold
            else -> FontWeight.Normal
          },
          fontSize = dynamicFontSize,
          lineHeight = dynamicFontSize * 1.12f,
          letterSpacing = if (isError) (-0.2).sp else if (isMono) (-1.5).sp else (-1.2).sp,
          fontFeatureSettings = "tnum",
        ),
        color = primaryColor,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Clip,
        textAlign = TextAlign.End,
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(displayScroll)
          .semantics { contentDescription = "$resolvedText. $copyHint" }
          .combinedClickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = {},
            onLongClick = {
              if (!isError) {
                onFeedback(true)
                onCopyResult(copyPayload)
              }
            },
          )
          .testTag("display_result"),
      )

      Spacer(modifier = Modifier.height(if (compactHeight) 2.dp else 4.dp))

      // Live result preview before pressing '='
      val previewLabel = if (state.previewText.isNotEmpty() && !isError) {
        "= ${state.previewText}"
      } else {
        " "
      }
      Text(
        text = previewLabel,
        style = MaterialTheme.typography.headlineSmall.copy(
          fontFamily = displayFont,
          fontSize = if (compactHeight) 15.sp else 18.sp,
          fontWeight = FontWeight.Medium,
          fontFeatureSettings = "tnum",
        ),
        color = if (state.previewText.isNotEmpty()) colors.displayTertiary else colors.displayTertiary.copy(alpha = 0f),
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.End,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("display_preview"),
      )

      if (showActionStrip && !compactHeight) {
        Spacer(modifier = Modifier.height(2.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          // Left: subtle memory badge when memory holds a non-zero value
          AnimatedVisibility(
            visible = state.hasMemory,
            enter = fadeIn(),
            exit = fadeOut(),
          ) {
            Surface(
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(10.dp))
                .clickable {
                  onFeedback(false)
                  onMemoryRecall()
                }
                .testTag("display_memory_badge"),
              color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
              shape = RoundedCornerShape(10.dp),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = stringResource(R.string.memory_badge),
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                  color = MaterialTheme.colorScheme.primary,
                )
                if (state.memoryDisplayText.isNotEmpty()) {
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = state.memoryDisplayText,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = displayFont),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }
          }

          if (!state.hasMemory) {
            Spacer(modifier = Modifier.width(1.dp))
          }

          // Right: Undo, Redo, Paste, Copy (all 48dp IconButtons)
          Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
              onClick = {
                onFeedback(false)
                onUndo()
              },
              enabled = state.canUndo,
              modifier = Modifier
                .alpha(if (state.canUndo) 0.9f else 0.3f)
                .testTag("action_undo"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Outlined.Undo,
                contentDescription = stringResource(R.string.cd_undo),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(19.dp),
              )
            }
            IconButton(
              onClick = {
                onFeedback(false)
                onRedo()
              },
              enabled = state.canRedo,
              modifier = Modifier
                .alpha(if (state.canRedo) 0.9f else 0.3f)
                .testTag("action_redo"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Outlined.Redo,
                contentDescription = stringResource(R.string.cd_redo),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(19.dp),
              )
            }
            IconButton(
              onClick = {
                onFeedback(false)
                onPaste()
              },
              modifier = Modifier.testTag("action_paste"),
            ) {
              Icon(
                imageVector = Icons.Outlined.ContentPaste,
                contentDescription = stringResource(R.string.cd_paste),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
              )
            }
            IconButton(
              onClick = {
                if (!isError) {
                  onFeedback(false)
                  onCopyResult(copyPayload)
                }
              },
              enabled = !isError,
              modifier = Modifier
                .alpha(if (isError) 0.3f else 0.9f)
                .testTag("action_copy"),
            ) {
              Icon(
                imageVector = Icons.Outlined.ContentCopy,
                contentDescription = stringResource(R.string.action_copy),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
              )
            }
          }
        }
      }
    }
  }
}
