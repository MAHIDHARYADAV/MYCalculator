package com.my.calculator.ui.theme

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Lightweight Compose [drawBehind] surface decorators for Dithering, Glass, and Nothing themes.
 * Avoids expensive RenderEffect blur passes so animations remain smooth across API 24–37.
 */
fun Modifier.calculatorBackdrop(colors: CalculatorExtendedColors, baseColor: Color): Modifier =
  drawBehind {
    drawRect(color = baseColor)
    when (colors.decorationStyle) {
      ThemeDecorationStyle.HALFTONE_DOTS -> {
        val spacing = 10.dp.toPx()
        val maxRadius = 1.65.dp.toPx()
        val dotColor = colors.patternDotColor
        var row = 0
        var y = spacing * 0.5f
        while (y < size.height) {
          // Subtle diagonal fade for Komi-store halftone print feel
          val yRatio = (1f - (y / size.height).coerceIn(0f, 1f))
          val xOffset = if (row % 2 == 0) 0f else spacing * 0.5f
          var x = xOffset + spacing * 0.5f
          while (x < size.width) {
            val weight = (0.35f + 0.65f * yRatio).coerceIn(0.2f, 1f)
            drawCircle(
              color = dotColor,
              radius = maxRadius * weight,
              center = Offset(x, y),
            )
            x += spacing
          }
          y += spacing
          row++
        }
      }

      ThemeDecorationStyle.GLASS_LAYERED -> {
        drawRect(
          brush = Brush.verticalGradient(
            colors = listOf(baseColor, colors.backgroundSecondary, baseColor),
          ),
        )
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(colors.ambientGlowTop, Color.Transparent),
            center = Offset(size.width * 0.16f, size.height * 0.14f),
            radius = size.maxDimension * 0.58f,
          ),
          center = Offset(size.width * 0.16f, size.height * 0.14f),
          radius = size.maxDimension * 0.58f,
        )
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(colors.ambientGlowBottom, Color.Transparent),
            center = Offset(size.width * 0.88f, size.height * 0.68f),
            radius = size.maxDimension * 0.54f,
          ),
          center = Offset(size.width * 0.88f, size.height * 0.68f),
          radius = size.maxDimension * 0.54f,
        )
      }

      ThemeDecorationStyle.DOT_MATRIX -> {
        val spacing = 16.dp.toPx()
        val radius = 1.0.dp.toPx()
        val dotColor = colors.patternDotColor
        val topAreaHeight = size.height * 0.36f
        var y = spacing
        while (y < topAreaHeight) {
          var x = spacing * 0.5f
          while (x < size.width) {
            drawCircle(
              color = dotColor,
              radius = radius,
              center = Offset(x, y),
            )
            x += spacing
          }
          y += spacing
        }
      }

      ThemeDecorationStyle.NONE -> Unit
    }
  }

/**
 * Adds a subtle inner top-edge sheen for the Glass theme and fine diagonal stipple for Dithering
 * function surfaces without affecting layout or hit-testing.
 */
fun Modifier.calculatorKeyDecoration(
  colors: CalculatorExtendedColors,
  isFunctionKey: Boolean,
  isHighlighted: Boolean,
): Modifier = drawBehind {
  when (colors.decorationStyle) {
    ThemeDecorationStyle.GLASS_LAYERED -> {
      if (!isHighlighted) {
        drawLine(
          color = colors.keyHighlightEdge,
          start = Offset(size.width * 0.14f, 1.dp.toPx()),
          end = Offset(size.width * 0.86f, 1.dp.toPx()),
          strokeWidth = 1.dp.toPx(),
        )
      }
    }

    ThemeDecorationStyle.HALFTONE_DOTS -> {
      if (isFunctionKey && !isHighlighted) {
        val step = 6.dp.toPx()
        val r = 0.75.dp.toPx()
        val c = colors.patternDotColor
        var y = step * 0.5f
        while (y < size.height) {
          var x = step * 0.5f
          while (x < size.width) {
            drawCircle(color = c, radius = r, center = Offset(x, y))
            x += step
          }
          y += step
        }
      }
    }

    else -> Unit
  }
}
