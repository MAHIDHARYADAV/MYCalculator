package com.forma.calculator.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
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
import com.forma.calculator.R
import com.forma.calculator.calculator.CalculatorError
import com.forma.calculator.calculator.CalculatorState
import com.forma.calculator.ui.theme.FormaTheme
import com.forma.calculator.ui.theme.SpaceGroteskFontFamily

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CalculatorDisplay(
  state: CalculatorState,
  onCopyResult: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = FormaTheme.colors
  val haptics = LocalHapticFeedback.current
  val displayScroll = rememberScrollState()
  val expressionScroll = rememberScrollState()

  val resolvedText = when (state.error) {
    CalculatorError.DIVIDE_BY_ZERO -> stringResource(R.string.error_divide_by_zero)
    CalculatorError.OVERFLOW -> stringResource(R.string.error_overflow)
    CalculatorError.INVALID_OPERATION -> stringResource(R.string.error_invalid)
    null -> state.displayText
  }

  val isError = state.error != null
  val copyHint = stringResource(R.string.cd_copy_result)

  LaunchedEffect(resolvedText) {
    displayScroll.scrollTo(displayScroll.maxValue)
  }

  LaunchedEffect(state.expressionText) {
    expressionScroll.scrollTo(expressionScroll.maxValue)
  }

  BoxWithConstraints(
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = 24.dp),
    contentAlignment = Alignment.BottomEnd,
  ) {
    val compactHeight = maxHeight < 140.dp
    val maxDisplaySp = when {
      compactHeight -> 48f
      maxWidth < 340.dp -> 54f
      else -> 72f
    }

    val dynamicFontSize: TextUnit = remember(resolvedText, isError, maxDisplaySp) {
      if (isError) {
        (maxDisplaySp * 0.44f).coerceIn(22f, 32f).sp
      } else {
        val len = resolvedText.length
        when {
          len <= 7 -> maxDisplaySp.sp
          len <= 9 -> (maxDisplaySp * 0.84f).sp
          len <= 11 -> (maxDisplaySp * 0.70f).sp
          len <= 14 -> (maxDisplaySp * 0.58f).sp
          len <= 18 -> (maxDisplaySp * 0.48f).sp
          else -> (maxDisplaySp * 0.40f).sp
        }
      }
    }

    Column(
      modifier = Modifier.fillMaxWidth(),
      horizontalAlignment = Alignment.End,
      verticalArrangement = Arrangement.Bottom,
    ) {
      // Secondary expression history line
      Text(
        text = state.expressionText.ifEmpty { " " },
        style = MaterialTheme.typography.headlineSmall.copy(
          fontSize = if (compactHeight) 17.sp else 21.sp,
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

      Spacer(modifier = Modifier.height(if (compactHeight) 4.dp else 8.dp))

      // Primary large readout with long-press to copy
      val interactionSource = remember { MutableInteractionSource() }
      AnimatedContent(
        targetState = resolvedText,
        transitionSpec = {
          (fadeIn() + slideInVertically { it / 6 }) togetherWith
            (fadeOut() + slideOutVertically { -it / 6 })
        },
        label = "display_value",
      ) { valueText ->
        Text(
          text = valueText,
          style = MaterialTheme.typography.displayLarge.copy(
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = if (isError) FontWeight.Medium else FontWeight.Normal,
            fontSize = dynamicFontSize,
            lineHeight = dynamicFontSize * 1.12f,
            letterSpacing = if (isError) (-0.2).sp else (-1.8).sp,
            fontFeatureSettings = "tnum",
          ),
          color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onBackground,
          maxLines = 1,
          softWrap = false,
          overflow = TextOverflow.Clip,
          textAlign = TextAlign.End,
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(displayScroll)
            .semantics { contentDescription = "$valueText. $copyHint" }
            .combinedClickable(
              interactionSource = interactionSource,
              indication = null,
              onClick = {},
              onLongClick = {
                if (!isError) {
                  haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                  onCopyResult(valueText)
                }
              },
            )
            .testTag("display_result"),
        )
      }

      Spacer(modifier = Modifier.height(if (compactHeight) 2.dp else 6.dp))

      // Subtle live calculation preview before pressing '='
      val previewLabel = if (state.previewText.isNotEmpty() && !isError) {
        "= ${state.previewText}"
      } else {
        " "
      }
      Text(
        text = previewLabel,
        style = MaterialTheme.typography.headlineSmall.copy(
          fontSize = if (compactHeight) 16.sp else 19.sp,
          fontWeight = FontWeight.Medium,
          fontFeatureSettings = "tnum",
        ),
        color = colors.displayTertiary,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.End,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("display_preview"),
      )
    }
  }
}
