package com.my.calculator.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.my.calculator.R
import com.my.calculator.calculator.AngleUnit
import com.my.calculator.calculator.CalculatorMode
import com.my.calculator.calculator.CalculatorOperation
import com.my.calculator.calculator.ScientificFunction
import com.my.calculator.ui.theme.CalculatorTheme
import com.my.calculator.ui.theme.calculatorKeyDecoration
import com.my.calculator.ui.theme.displayFontFor

private enum class KeyStyle {
  DIGIT,
  FUNCTION,
  CLEAR,
  OPERATOR,
  SCIENTIFIC,
  EQUALS,
}

@Composable
fun CalculatorKeypad(
  mode: CalculatorMode,
  angleUnit: AngleUnit,
  isInverse: Boolean,
  hasMemory: Boolean,
  activeOperation: CalculatorOperation?,
  onDigit: (String) -> Unit,
  onDecimal: () -> Unit,
  onOperation: (CalculatorOperation) -> Unit,
  onParenthesisSmart: () -> Unit,
  onOpenParen: () -> Unit,
  onCloseParen: () -> Unit,
  onToggleSign: () -> Unit,
  onPercent: () -> Unit,
  onFunction: (ScientificFunction) -> Unit,
  onConstant: (String) -> Unit,
  onPower: () -> Unit,
  onSquare: () -> Unit,
  onReciprocal: () -> Unit,
  onFactorial: () -> Unit,
  onToggleInverse: () -> Unit,
  onToggleAngleUnit: () -> Unit,
  onMemoryClear: () -> Unit,
  onMemoryRecall: () -> Unit,
  onMemoryAdd: () -> Unit,
  onMemorySubtract: () -> Unit,
  onBackspace: () -> Unit,
  onClearAll: () -> Unit,
  onEquals: () -> Unit,
  onFeedback: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
  compact: Boolean = false,
) {
  val colors = CalculatorTheme.colors
  val spacing = if (compact) (colors.keySpacing - 2.dp).coerceAtLeast(6.dp) else colors.keySpacing
  val cornerRadius = if (compact) (colors.keyCornerRadius - 4.dp).coerceAtLeast(6.dp) else colors.keyCornerRadius
  val isScientific = mode == CalculatorMode.SCIENTIFIC

  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(spacing),
  ) {
    // Slim Memory Row (MC  MR  M+  M−)
    MemoryStrip(
      hasMemory = hasMemory,
      spacing = spacing,
      cornerRadius = (cornerRadius * 0.65f).coerceAtLeast(6.dp),
      height = 48.dp,
      onMemoryClear = onMemoryClear,
      onMemoryRecall = onMemoryRecall,
      onMemoryAdd = onMemoryAdd,
      onMemorySubtract = onMemorySubtract,
      onFeedback = onFeedback,
    )

    // Collapsible Scientific Panel (4 × 5 ergonomic grid)
    AnimatedVisibility(
      visible = isScientific,
      enter = expandVertically() + fadeIn(tween(180)),
      exit = shrinkVertically() + fadeOut(tween(140)),
      modifier = Modifier
        .fillMaxWidth()
        .then(if (isScientific) Modifier.weight(0.42f) else Modifier),
    ) {
      ScientificKeypadGrid(
        angleUnit = angleUnit,
        isInverse = isInverse,
        spacing = if (compact) 5.dp else 7.dp,
        cornerRadius = (cornerRadius * 0.68f).coerceAtLeast(6.dp),
        onToggleInverse = onToggleInverse,
        onToggleAngleUnit = onToggleAngleUnit,
        onFunction = onFunction,
        onConstant = onConstant,
        onPower = onPower,
        onSquare = onSquare,
        onReciprocal = onReciprocal,
        onFactorial = onFactorial,
        onToggleSign = onToggleSign,
        onOpenParen = onOpenParen,
        onCloseParen = onCloseParen,
        onFeedback = onFeedback,
        modifier = Modifier.fillMaxSize(),
      )
    }

    // Standard 5 × 4 Keypad
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .weight(if (isScientific) 0.58f else 1f),
      verticalArrangement = Arrangement.spacedBy(spacing),
    ) {
      // Row 1: AC  ()  %  ÷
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
          onFeedback = onFeedback,
          isStrongHaptic = true,
          compact = compact || isScientific,
          modifier = Modifier.weight(1f).fillMaxHeight(),
        )
        KeypadButton(
          label = "( )",
          style = KeyStyle.FUNCTION,
          cornerRadius = cornerRadius,
          contentDescriptionText = stringResource(R.string.cd_parentheses),
          testTag = "key_parentheses",
          onClick = onParenthesisSmart,
          onFeedback = onFeedback,
          compact = compact || isScientific,
          modifier = Modifier.weight(1f).fillMaxHeight(),
        )
        KeypadButton(
          label = "%",
          style = KeyStyle.FUNCTION,
          cornerRadius = cornerRadius,
          contentDescriptionText = stringResource(R.string.cd_percent),
          testTag = "key_percent",
          onClick = onPercent,
          onFeedback = onFeedback,
          compact = compact || isScientific,
          modifier = Modifier.weight(1f).fillMaxHeight(),
        )
        KeypadButton(
          label = CalculatorOperation.DIVIDE.symbol,
          style = KeyStyle.OPERATOR,
          isSelected = activeOperation == CalculatorOperation.DIVIDE,
          cornerRadius = cornerRadius,
          contentDescriptionText = stringResource(R.string.cd_divide),
          testTag = "key_divide",
          onClick = { onOperation(CalculatorOperation.DIVIDE) },
          onFeedback = onFeedback,
          compact = compact || isScientific,
          modifier = Modifier.weight(1f).fillMaxHeight(),
        )
      }

      // Row 2: 7  8  9  ×
      Row(
        modifier = Modifier.fillMaxWidth().weight(1f),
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
            onFeedback = onFeedback,
            compact = compact || isScientific,
            modifier = Modifier.weight(1f).fillMaxHeight(),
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
          onFeedback = onFeedback,
          compact = compact || isScientific,
          modifier = Modifier.weight(1f).fillMaxHeight(),
        )
      }

      // Row 3: 4  5  6  −
      Row(
        modifier = Modifier.fillMaxWidth().weight(1f),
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
            onFeedback = onFeedback,
            compact = compact || isScientific,
            modifier = Modifier.weight(1f).fillMaxHeight(),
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
          onFeedback = onFeedback,
          compact = compact || isScientific,
          modifier = Modifier.weight(1f).fillMaxHeight(),
        )
      }

      // Row 4: 1  2  3  +
      Row(
        modifier = Modifier.fillMaxWidth().weight(1f),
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
            onFeedback = onFeedback,
            compact = compact || isScientific,
            modifier = Modifier.weight(1f).fillMaxHeight(),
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
          onFeedback = onFeedback,
          compact = compact || isScientific,
          modifier = Modifier.weight(1f).fillMaxHeight(),
        )
      }

      // Row 5: 0 (long-press ±)  .  ⌫ (long-press AC)  =
      Row(
        modifier = Modifier.fillMaxWidth().weight(1f),
        horizontalArrangement = Arrangement.spacedBy(spacing),
      ) {
        KeypadButton(
          label = "0",
          subLabel = if (isScientific) null else "±",
          style = KeyStyle.DIGIT,
          cornerRadius = cornerRadius,
          contentDescriptionText = "0",
          testTag = "key_digit_0",
          onClick = { onDigit("0") },
          onLongClick = onToggleSign,
          onFeedback = onFeedback,
          compact = compact || isScientific,
          modifier = Modifier.weight(1f).fillMaxHeight(),
        )
        KeypadButton(
          label = ".",
          style = KeyStyle.DIGIT,
          cornerRadius = cornerRadius,
          contentDescriptionText = stringResource(R.string.cd_decimal),
          testTag = "key_decimal",
          onClick = onDecimal,
          onFeedback = onFeedback,
          compact = compact || isScientific,
          modifier = Modifier.weight(1f).fillMaxHeight(),
        )
        KeypadButton(
          label = null,
          style = KeyStyle.FUNCTION,
          cornerRadius = cornerRadius,
          contentDescriptionText = stringResource(R.string.cd_backspace),
          testTag = "key_backspace",
          onClick = onBackspace,
          onLongClick = onClearAll,
          onFeedback = onFeedback,
          compact = compact || isScientific,
          modifier = Modifier.weight(1f).fillMaxHeight(),
          iconContent = { tint ->
            Icon(
              imageVector = Icons.AutoMirrored.Outlined.Backspace,
              contentDescription = null,
              tint = tint,
              modifier = Modifier.size(if (compact || isScientific) 20.dp else 23.dp),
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
          onFeedback = onFeedback,
          isStrongHaptic = true,
          compact = compact || isScientific,
          modifier = Modifier.weight(1f).fillMaxHeight(),
        )
      }
    }
  }
}

@Composable
private fun MemoryStrip(
  hasMemory: Boolean,
  spacing: Dp,
  cornerRadius: Dp,
  height: Dp,
  onMemoryClear: () -> Unit,
  onMemoryRecall: () -> Unit,
  onMemoryAdd: () -> Unit,
  onMemorySubtract: () -> Unit,
  onFeedback: (Boolean) -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .height(height),
    horizontalArrangement = Arrangement.spacedBy(spacing),
  ) {
    KeypadButton(
      label = stringResource(R.string.memory_clear),
      style = KeyStyle.SCIENTIFIC,
      cornerRadius = cornerRadius,
      contentDescriptionText = stringResource(R.string.cd_memory_clear),
      testTag = "key_mc",
      onClick = onMemoryClear,
      onFeedback = onFeedback,
      compact = true,
      enabled = hasMemory,
      modifier = Modifier.weight(1f).fillMaxHeight(),
    )
    KeypadButton(
      label = stringResource(R.string.memory_recall),
      style = KeyStyle.SCIENTIFIC,
      isSelected = hasMemory,
      cornerRadius = cornerRadius,
      contentDescriptionText = stringResource(R.string.cd_memory_recall),
      testTag = "key_mr",
      onClick = onMemoryRecall,
      onFeedback = onFeedback,
      compact = true,
      enabled = hasMemory,
      modifier = Modifier.weight(1f).fillMaxHeight(),
    )
    KeypadButton(
      label = stringResource(R.string.memory_add),
      style = KeyStyle.SCIENTIFIC,
      cornerRadius = cornerRadius,
      contentDescriptionText = stringResource(R.string.cd_memory_add),
      testTag = "key_m_plus",
      onClick = onMemoryAdd,
      onFeedback = onFeedback,
      compact = true,
      modifier = Modifier.weight(1f).fillMaxHeight(),
    )
    KeypadButton(
      label = stringResource(R.string.memory_subtract),
      style = KeyStyle.SCIENTIFIC,
      cornerRadius = cornerRadius,
      contentDescriptionText = stringResource(R.string.cd_memory_subtract),
      testTag = "key_m_minus",
      onClick = onMemorySubtract,
      onFeedback = onFeedback,
      compact = true,
      modifier = Modifier.weight(1f).fillMaxHeight(),
    )
  }
}

@Composable
private fun ScientificKeypadGrid(
  angleUnit: AngleUnit,
  isInverse: Boolean,
  spacing: Dp,
  cornerRadius: Dp,
  onToggleInverse: () -> Unit,
  onToggleAngleUnit: () -> Unit,
  onFunction: (ScientificFunction) -> Unit,
  onConstant: (String) -> Unit,
  onPower: () -> Unit,
  onSquare: () -> Unit,
  onReciprocal: () -> Unit,
  onFactorial: () -> Unit,
  onToggleSign: () -> Unit,
  onOpenParen: () -> Unit,
  onCloseParen: () -> Unit,
  onFeedback: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier,
    verticalArrangement = Arrangement.spacedBy(spacing),
  ) {
    // Row 1: 2nd | DEG/RAD | sin/sin⁻¹ | cos/cos⁻¹ | tan/tan⁻¹
    Row(
      modifier = Modifier.fillMaxWidth().weight(1f),
      horizontalArrangement = Arrangement.spacedBy(spacing),
    ) {
      KeypadButton(
        label = "2nd",
        style = KeyStyle.SCIENTIFIC,
        isSelected = isInverse,
        cornerRadius = cornerRadius,
        contentDescriptionText = stringResource(R.string.cd_inverse_toggle),
        testTag = "key_sci_inv",
        onClick = onToggleInverse,
        onFeedback = onFeedback,
        compact = true,
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
      KeypadButton(
        label = angleUnit.label,
        style = KeyStyle.SCIENTIFIC,
        cornerRadius = cornerRadius,
        contentDescriptionText = stringResource(R.string.cd_angle_toggle),
        testTag = "key_sci_angle",
        onClick = onToggleAngleUnit,
        onFeedback = onFeedback,
        compact = true,
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
      val sinFn = if (isInverse) ScientificFunction.ASIN else ScientificFunction.SIN
      val cosFn = if (isInverse) ScientificFunction.ACOS else ScientificFunction.COS
      val tanFn = if (isInverse) ScientificFunction.ATAN else ScientificFunction.TAN
      KeypadButton(
        label = sinFn.displayLabel,
        style = KeyStyle.SCIENTIFIC,
        cornerRadius = cornerRadius,
        contentDescriptionText = sinFn.displayLabel,
        testTag = "key_sci_sin",
        onClick = { onFunction(sinFn) },
        onFeedback = onFeedback,
        compact = true,
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
      KeypadButton(
        label = cosFn.displayLabel,
        style = KeyStyle.SCIENTIFIC,
        cornerRadius = cornerRadius,
        contentDescriptionText = cosFn.displayLabel,
        testTag = "key_sci_cos",
        onClick = { onFunction(cosFn) },
        onFeedback = onFeedback,
        compact = true,
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
      KeypadButton(
        label = tanFn.displayLabel,
        style = KeyStyle.SCIENTIFIC,
        cornerRadius = cornerRadius,
        contentDescriptionText = tanFn.displayLabel,
        testTag = "key_sci_tan",
        onClick = { onFunction(tanFn) },
        onFeedback = onFeedback,
        compact = true,
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
    }

    // Row 2: ln | log | √ | ∛ | |x|
    Row(
      modifier = Modifier.fillMaxWidth().weight(1f),
      horizontalArrangement = Arrangement.spacedBy(spacing),
    ) {
      KeypadButton(
        label = "ln",
        style = KeyStyle.SCIENTIFIC,
        cornerRadius = cornerRadius,
        contentDescriptionText = "Natural logarithm",
        testTag = "key_sci_ln",
        onClick = { onFunction(ScientificFunction.LN) },
        onFeedback = onFeedback,
        compact = true,
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
      KeypadButton(
        label = "log",
        style = KeyStyle.SCIENTIFIC,
        cornerRadius = cornerRadius,
        contentDescriptionText = "Logarithm base 10",
        testTag = "key_sci_log",
        onClick = { onFunction(ScientificFunction.LOG) },
        onFeedback = onFeedback,
        compact = true,
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
      KeypadButton(
        label = "√",
        style = KeyStyle.SCIENTIFIC,
        cornerRadius = cornerRadius,
        contentDescriptionText = "Square root",
        testTag = "key_sci_sqrt",
        onClick = { onFunction(ScientificFunction.SQRT) },
        onFeedback = onFeedback,
        compact = true,
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
      KeypadButton(
        label = "∛",
        style = KeyStyle.SCIENTIFIC,
        cornerRadius = cornerRadius,
        contentDescriptionText = "Cube root",
        testTag = "key_sci_cbrt",
        onClick = { onFunction(ScientificFunction.CBRT) },
        onFeedback = onFeedback,
        compact = true,
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
      KeypadButton(
        label = "|x|",
        style = KeyStyle.SCIENTIFIC,
        cornerRadius = cornerRadius,
        contentDescriptionText = "Absolute value",
        testTag = "key_sci_abs",
        onClick = { onFunction(ScientificFunction.ABS) },
        onFeedback = onFeedback,
        compact = true,
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
    }

    // Row 3: π | e | x² | xʸ | n!
    Row(
      modifier = Modifier.fillMaxWidth().weight(1f),
      horizontalArrangement = Arrangement.spacedBy(spacing),
    ) {
      KeypadButton(
        label = "π",
        style = KeyStyle.SCIENTIFIC,
        cornerRadius = cornerRadius,
        contentDescriptionText = "Pi constant",
        testTag = "key_sci_pi",
        onClick = { onConstant("π") },
        onFeedback = onFeedback,
        compact = true,
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
      KeypadButton(
        label = "e",
        style = KeyStyle.SCIENTIFIC,
        cornerRadius = cornerRadius,
        contentDescriptionText = "Euler constant",
        testTag = "key_sci_e",
        onClick = { onConstant("e") },
        onFeedback = onFeedback,
        compact = true,
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
      KeypadButton(
        label = "x²",
        style = KeyStyle.SCIENTIFIC,
        cornerRadius = cornerRadius,
        contentDescriptionText = "Square",
        testTag = "key_sci_square",
        onClick = onSquare,
        onFeedback = onFeedback,
        compact = true,
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
      KeypadButton(
        label = "xʸ",
        style = KeyStyle.SCIENTIFIC,
        cornerRadius = cornerRadius,
        contentDescriptionText = "Power",
        testTag = "key_sci_power",
        onClick = onPower,
        onFeedback = onFeedback,
        compact = true,
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
      KeypadButton(
        label = "n!",
        style = KeyStyle.SCIENTIFIC,
        cornerRadius = cornerRadius,
        contentDescriptionText = "Factorial",
        testTag = "key_sci_factorial",
        onClick = onFactorial,
        onFeedback = onFeedback,
        compact = true,
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
    }

    // Row 4: 1/x | ± | ( | )
    Row(
      modifier = Modifier.fillMaxWidth().weight(1f),
      horizontalArrangement = Arrangement.spacedBy(spacing),
    ) {
      KeypadButton(
        label = "1/x",
        style = KeyStyle.SCIENTIFIC,
        cornerRadius = cornerRadius,
        contentDescriptionText = "Reciprocal",
        testTag = "key_sci_reciprocal",
        onClick = onReciprocal,
        onFeedback = onFeedback,
        compact = true,
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
      KeypadButton(
        label = "±",
        style = KeyStyle.SCIENTIFIC,
        cornerRadius = cornerRadius,
        contentDescriptionText = stringResource(R.string.cd_toggle_sign),
        testTag = "key_sci_sign",
        onClick = onToggleSign,
        onFeedback = onFeedback,
        compact = true,
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
      KeypadButton(
        label = "(",
        style = KeyStyle.SCIENTIFIC,
        cornerRadius = cornerRadius,
        contentDescriptionText = stringResource(R.string.cd_open_paren),
        testTag = "key_sci_open_paren",
        onClick = onOpenParen,
        onFeedback = onFeedback,
        compact = true,
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
      KeypadButton(
        label = ")",
        style = KeyStyle.SCIENTIFIC,
        cornerRadius = cornerRadius,
        contentDescriptionText = stringResource(R.string.cd_close_paren),
        testTag = "key_sci_close_paren",
        onClick = onCloseParen,
        onFeedback = onFeedback,
        compact = true,
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun KeypadButton(
  label: String?,
  style: KeyStyle,
  cornerRadius: Dp,
  contentDescriptionText: String,
  testTag: String,
  onClick: () -> Unit,
  onFeedback: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
  subLabel: String? = null,
  onLongClick: (() -> Unit)? = null,
  isSelected: Boolean = false,
  isStrongHaptic: Boolean = false,
  compact: Boolean = false,
  enabled: Boolean = true,
  iconContent: (@Composable (Color) -> Unit)? = null,
) {
  val colors = CalculatorTheme.colors
  val displayFont = displayFontFor(colors.themeId)
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val shape = RoundedCornerShape(cornerRadius)

  val scale by animateFloatAsState(
    targetValue = if (isPressed && enabled) 0.94f else 1f,
    animationSpec = spring(
      dampingRatio = Spring.DampingRatioMediumBouncy,
      stiffness = Spring.StiffnessHigh,
    ),
    label = "key_scale",
  )

  val targetContainerColor = when {
    !enabled -> colors.scientificKeySurface.copy(alpha = 0.45f)
    style == KeyStyle.EQUALS -> if (isPressed) colors.accentKeyPressed else colors.accentKeySurface
    style == KeyStyle.OPERATOR && isSelected -> colors.accentKeySurface
    style == KeyStyle.OPERATOR -> if (isPressed) colors.functionKeyPressed else colors.operatorKeySurface
    style == KeyStyle.SCIENTIFIC && isSelected -> colors.accentKeySurface.copy(alpha = 0.22f)
    style == KeyStyle.SCIENTIFIC -> if (isPressed) colors.scientificKeyPressed else colors.scientificKeySurface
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
      !enabled -> colors.displayTertiary.copy(alpha = 0.45f)
      style == KeyStyle.EQUALS -> colors.accentKeyContent
      style == KeyStyle.OPERATOR && isSelected -> colors.accentKeyContent
      style == KeyStyle.OPERATOR -> colors.operatorKeyContent
      style == KeyStyle.SCIENTIFIC && isSelected -> MaterialTheme.colorScheme.primary
      style == KeyStyle.SCIENTIFIC -> colors.scientificKeyContent
      style == KeyStyle.CLEAR -> colors.clearContent
      else -> MaterialTheme.colorScheme.onBackground
    },
    animationSpec = tween(durationMillis = 120),
    label = "key_fg",
  )

  val border = when {
    style == KeyStyle.EQUALS || (style == KeyStyle.OPERATOR && isSelected) -> null
    style == KeyStyle.OPERATOR && colors.keyBorderWidth > 0.dp -> BorderStroke(colors.keyBorderWidth, colors.operatorKeyBorder)
    colors.keyBorderWidth > 0.dp -> BorderStroke(colors.keyBorderWidth, colors.keyHairline)
    else -> null
  }

  val fontSize = when {
    style == KeyStyle.SCIENTIFIC -> if (label != null && label.length >= 4) 12.sp else 14.sp
    compact -> when (style) {
      KeyStyle.OPERATOR, KeyStyle.EQUALS -> 22.sp
      KeyStyle.CLEAR -> 16.sp
      KeyStyle.FUNCTION -> 17.sp
      else -> 20.sp
    }
    else -> when (style) {
      KeyStyle.OPERATOR, KeyStyle.EQUALS -> 28.sp
      KeyStyle.CLEAR -> 19.sp
      KeyStyle.FUNCTION -> 21.sp
      else -> 26.sp
    }
  }

  val fontWeight = when (style) {
    KeyStyle.EQUALS, KeyStyle.OPERATOR -> FontWeight.Medium
    KeyStyle.CLEAR -> FontWeight.SemiBold
    KeyStyle.SCIENTIFIC -> FontWeight.Medium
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
      .combinedClickable(
        enabled = enabled,
        interactionSource = interactionSource,
        indication = ripple(
          bounded = true,
          color = if (style == KeyStyle.EQUALS) colors.accentKeyContent else MaterialTheme.colorScheme.primary,
        ),
        role = Role.Button,
        onClick = {
          onFeedback(isStrongHaptic)
          onClick()
        },
        onLongClick = onLongClick?.let { longAction ->
          {
            onFeedback(true)
            longAction()
          }
        },
      )
      .testTag(testTag),
    shape = shape,
    color = containerColor,
    border = border,
    tonalElevation = 0.dp,
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .calculatorKeyDecoration(
          colors = colors,
          isFunctionKey = style == KeyStyle.FUNCTION || style == KeyStyle.CLEAR || style == KeyStyle.SCIENTIFIC,
          isHighlighted = style == KeyStyle.EQUALS || isSelected,
        ),
      contentAlignment = Alignment.Center,
    ) {
      if (iconContent != null) {
        iconContent(contentColor)
      } else if (label != null) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text(
            text = label,
            style = MaterialTheme.typography.headlineMedium.copy(
              fontFamily = displayFont,
              fontSize = fontSize,
              fontWeight = fontWeight,
              letterSpacing = if (style == KeyStyle.CLEAR) 0.5.sp else 0.sp,
              fontFeatureSettings = "tnum",
            ),
            color = contentColor,
            maxLines = 1,
          )
          if (subLabel != null) {
            Text(
              text = subLabel,
              style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 9.sp,
                lineHeight = 10.sp,
              ),
              color = colors.displayTertiary,
              maxLines = 1,
            )
          }
        }
      }
    }
  }
}
