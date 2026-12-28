package com.forma.calculator.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.forma.calculator.R
import com.forma.calculator.calculator.CalculatorOperation
import com.forma.calculator.ui.theme.FormaTheme
import com.forma.calculator.ui.theme.SpaceGroteskFontFamily

private enum class KeyStyle {
  DIGIT,
  FUNCTION,
  CLEAR,
  OPERATOR,
  EQUALS,
}

@Composable
fun CalculatorKeypad(
  activeOperation: CalculatorOperation?,
  onDigit: (String) -> Unit,
  onDecimal: () -> Unit,
  onOperation: (CalculatorOperation) -> Unit,
  onToggleSign: () -> Unit,
  onPercent: () -> Unit,
  onBackspace: () -> Unit,
  onClearAll: () -> Unit,
  onEquals: () -> Unit,
  modifier: Modifier = Modifier,
  spacing: Dp = 10.dp,
  cornerRadius: Dp = 22.dp,
) {
  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(spacing),
  ) {
    // Row 1: AC  ±  %  ÷
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .weight(1f),
      horizontalArrangement = Arrangement.spacedBy(spacing),
    ) {
      KeypadButton(
        label = "AC",
        style = KeyStyle.CLEAR,
        cornerRadius = cornerRadius,
        contentDescriptionText = stringResource(R.string.cd_clear_all),
        testTag = "key_clear_all",
        onClick = onClearAll,
        isStrongHaptic = true,
        modifier = Modifier
          .weight(1f)
          .fillMaxHeight(),
      )
      KeypadButton(
        label = "±",
        style = KeyStyle.FUNCTION,
        cornerRadius = cornerRadius,
        contentDescriptionText = stringResource(R.string.cd_toggle_sign),
        testTag = "key_toggle_sign",
        onClick = onToggleSign,
        modifier = Modifier
          .weight(1f)
          .fillMaxHeight(),
      )
      KeypadButton(
        label = "%",
        style = KeyStyle.FUNCTION,
        cornerRadius = cornerRadius,
        contentDescriptionText = stringResource(R.string.cd_percent),
        testTag = "key_percent",
        onClick = onPercent,
        modifier = Modifier
          .weight(1f)
          .fillMaxHeight(),
      )
      KeypadButton(
        label = CalculatorOperation.DIVIDE.symbol,
        style = KeyStyle.OPERATOR,
        isSelected = activeOperation == CalculatorOperation.DIVIDE,
        cornerRadius = cornerRadius,
        contentDescriptionText = stringResource(R.string.cd_divide),
        testTag = "key_divide",
        onClick = { onOperation(CalculatorOperation.DIVIDE) },
        modifier = Modifier
          .weight(1f)
          .fillMaxHeight(),
      )
    }

    // Row 2: 7  8  9  ×
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .weight(1f),
      horizontalArrangement = Arrangement.spacedBy(spacing),
    ) {
      for (d in listOf("7", "8", "9")) {
        KeypadButton(
          label = d,
          style = KeyStyle.DIGIT,
          cornerRadius = cornerRadius,
          contentDescriptionText = d,
          testTag = "key_digit_$d",
          onClick = { onDigit(d) },
          modifier = Modifier
            .weight(1f)
            .fillMaxHeight(),
        )
      }
      KeypadButton(
        label = CalculatorOperation.MULTIPLY.symbol,
        style = KeyStyle.OPERATOR,
        isSelected = activeOperation == CalculatorOperation.MULTIPLY,
        cornerRadius = cornerRadius,
        contentDescriptionText = stringResource(R.string.cd_multiply),
        testTag = "key_multiply",
        onClick = { onOperation(CalculatorOperation.MULTIPLY) },
        modifier = Modifier
          .weight(1f)
          .fillMaxHeight(),
      )
    }

    // Row 3: 4  5  6  −
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .weight(1f),
      horizontalArrangement = Arrangement.spacedBy(spacing),
    ) {
      for (d in listOf("4", "5", "6")) {
        KeypadButton(
          label = d,
          style = KeyStyle.DIGIT,
          cornerRadius = cornerRadius,
          contentDescriptionText = d,
          testTag = "key_digit_$d",
          onClick = { onDigit(d) },
          modifier = Modifier
            .weight(1f)
            .fillMaxHeight(),
        )
      }
      KeypadButton(
        label = CalculatorOperation.SUBTRACT.symbol,
        style = KeyStyle.OPERATOR,
        isSelected = activeOperation == CalculatorOperation.SUBTRACT,
        cornerRadius = cornerRadius,
        contentDescriptionText = stringResource(R.string.cd_subtract),
        testTag = "key_subtract",
        onClick = { onOperation(CalculatorOperation.SUBTRACT) },
        modifier = Modifier
          .weight(1f)
          .fillMaxHeight(),
      )
    }

    // Row 4: 1  2  3  +
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .weight(1f),
      horizontalArrangement = Arrangement.spacedBy(spacing),
    ) {
      for (d in listOf("1", "2", "3")) {
        KeypadButton(
          label = d,
          style = KeyStyle.DIGIT,
          cornerRadius = cornerRadius,
          contentDescriptionText = d,
          testTag = "key_digit_$d",
          onClick = { onDigit(d) },
          modifier = Modifier
            .weight(1f)
            .fillMaxHeight(),
        )
      }
      KeypadButton(
        label = CalculatorOperation.ADD.symbol,
        style = KeyStyle.OPERATOR,
        isSelected = activeOperation == CalculatorOperation.ADD,
        cornerRadius = cornerRadius,
        contentDescriptionText = stringResource(R.string.cd_add),
        testTag = "key_add",
        onClick = { onOperation(CalculatorOperation.ADD) },
        modifier = Modifier
          .weight(1f)
          .fillMaxHeight(),
      )
    }

    // Row 5: 0  .  ⌫  =
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .weight(1f),
      horizontalArrangement = Arrangement.spacedBy(spacing),
    ) {
      KeypadButton(
        label = "0",
        style = KeyStyle.DIGIT,
        cornerRadius = cornerRadius,
        contentDescriptionText = "0",
        testTag = "key_digit_0",
        onClick = { onDigit("0") },
        modifier = Modifier
          .weight(1f)
          .fillMaxHeight(),
      )
      KeypadButton(
        label = ".",
        style = KeyStyle.DIGIT,
        cornerRadius = cornerRadius,
        contentDescriptionText = stringResource(R.string.cd_decimal),
        testTag = "key_decimal",
        onClick = onDecimal,
        modifier = Modifier
          .weight(1f)
          .fillMaxHeight(),
      )
      KeypadButton(
        label = null,
        style = KeyStyle.FUNCTION,
        cornerRadius = cornerRadius,
        contentDescriptionText = stringResource(R.string.cd_backspace),
        testTag = "key_backspace",
        onClick = onBackspace,
        modifier = Modifier
          .weight(1f)
          .fillMaxHeight(),
        iconContent = { tint ->
          Icon(
            imageVector = Icons.AutoMirrored.Outlined.Backspace,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(23.dp),
          )
        },
      )
      KeypadButton(
        label = "=",
        style = KeyStyle.EQUALS,
        cornerRadius = cornerRadius,
        contentDescriptionText = stringResource(R.string.cd_equals),
        testTag = "key_equals",
        onClick = onEquals,
        isStrongHaptic = true,
        modifier = Modifier
          .weight(1f)
          .fillMaxHeight(),
      )
    }
  }
}

@Composable
private fun KeypadButton(
  label: String?,
  style: KeyStyle,
  cornerRadius: Dp,
  contentDescriptionText: String,
  testTag: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  isSelected: Boolean = false,
  isStrongHaptic: Boolean = false,
  iconContent: (@Composable (Color) -> Unit)? = null,
) {
  val colors = FormaTheme.colors
  val haptics = LocalHapticFeedback.current
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val shape = RoundedCornerShape(cornerRadius)

  val scale by animateFloatAsState(
    targetValue = if (isPressed) 0.94f else 1f,
    animationSpec = spring(
      dampingRatio = Spring.DampingRatioMediumBouncy,
      stiffness = Spring.StiffnessHigh,
    ),
    label = "key_scale",
  )

  val targetContainerColor = when {
    style == KeyStyle.EQUALS -> if (isPressed) colors.accentKeyPressed else colors.accentKeySurface
    style == KeyStyle.OPERATOR && isSelected -> colors.accentKeySurface
    style == KeyStyle.OPERATOR -> if (isPressed) colors.functionKeyPressed else colors.operatorKeySurface
    style == KeyStyle.FUNCTION || style == KeyStyle.CLEAR -> {
      if (isPressed) colors.functionKeyPressed else colors.functionKeySurface
    }
    else -> if (isPressed) colors.digitKeyPressed else colors.digitKeySurface
  }

  val containerColor by animateColorAsState(
    targetValue = targetContainerColor,
    animationSpec = tween(durationMillis = 120),
    label = "key_bg",
  )

  val contentColor by animateColorAsState(
    targetValue = when {
      style == KeyStyle.EQUALS -> colors.accentKeyContent
      style == KeyStyle.OPERATOR && isSelected -> colors.accentKeyContent
      style == KeyStyle.OPERATOR -> colors.operatorKeyContent
      style == KeyStyle.CLEAR -> colors.clearContent
      else -> MaterialTheme.colorScheme.onBackground
    },
    animationSpec = tween(durationMillis = 120),
    label = "key_fg",
  )

  val border = when {
    style == KeyStyle.EQUALS || (style == KeyStyle.OPERATOR && isSelected) -> null
    style == KeyStyle.OPERATOR -> BorderStroke(1.dp, colors.operatorKeyBorder)
    else -> BorderStroke(0.75.dp, colors.keyHairline)
  }

  val fontSize = when (style) {
    KeyStyle.OPERATOR, KeyStyle.EQUALS -> 30.sp
    KeyStyle.CLEAR -> 20.sp
    KeyStyle.FUNCTION -> 24.sp
    KeyStyle.DIGIT -> 27.sp
  }

  val fontWeight = when (style) {
    KeyStyle.EQUALS, KeyStyle.OPERATOR -> FontWeight.Medium
    KeyStyle.CLEAR -> FontWeight.SemiBold
    else -> FontWeight.Normal
  }

  Surface(
    modifier = modifier
      .graphicsLayer {
        scaleX = scale
        scaleY = scale
      }
      .clip(shape)
      .semantics { contentDescription = contentDescriptionText }
      .clickable(
        interactionSource = interactionSource,
        indication = ripple(
          bounded = true,
          color = if (style == KeyStyle.EQUALS) colors.accentKeyContent else MaterialTheme.colorScheme.primary,
        ),
        role = Role.Button,
        onClick = {
          haptics.performHapticFeedback(
            if (isStrongHaptic) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove
          )
          onClick()
        },
      )
      .testTag(testTag),
    shape = shape,
    color = containerColor,
    border = border,
    tonalElevation = 0.dp,
  ) {
    Box(
      modifier = Modifier.fillMaxSize(),
      contentAlignment = Alignment.Center,
    ) {
      if (iconContent != null) {
        iconContent(contentColor)
      } else if (label != null) {
        Text(
          text = label,
          style = MaterialTheme.typography.headlineMedium.copy(
            fontFamily = SpaceGroteskFontFamily,
            fontSize = fontSize,
            fontWeight = fontWeight,
            letterSpacing = if (style == KeyStyle.CLEAR) 0.5.sp else 0.sp,
            fontFeatureSettings = "tnum",
          ),
          color = contentColor,
          maxLines = 1,
        )
      }
    }
  }
}
