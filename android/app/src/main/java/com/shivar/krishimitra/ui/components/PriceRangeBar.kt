package com.shivar.krishimitra.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.shivar.krishimitra.ui.theme.LocalShivarColors
import kotlin.math.max

/**
 * Fintech-style micro range visualizer placing today's modal rate
 * between the market's reported min and max prices.
 */
@Composable
fun PriceRangeBar(
    min: Double,
    max: Double,
    modal: Double,
    modifier: Modifier = Modifier,
    onDark: Boolean = false,
    tintColor: Color? = null,
) {
    val colors = LocalShivarColors.current
    val span = max(1.0, max - min)
    val fraction = if (max <= min) {
        0.5f
    } else {
        (((modal - min) / span).toFloat()).coerceIn(0.05f, 0.95f)
    }

    val trackBg = if (onDark) Color.White.copy(alpha = 0.16f) else colors.surfaceSubtle
    val fillColor = tintColor ?: if (onDark) colors.goldBright else colors.positive
    val dotFill = if (onDark) Color.White else (tintColor ?: colors.positive)
    val dotBorder = if (onDark) colors.accent else Color.White

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(12.dp),
    ) {
        val barHeight = 5.dp.toPx()
        val barTop = (size.height - barHeight) / 2f
        val radius = CornerRadius(barHeight / 2f, barHeight / 2f)

        drawRoundRect(
            color = trackBg,
            topLeft = Offset(0f, barTop),
            size = Size(size.width, barHeight),
            cornerRadius = radius,
        )

        val fillWidth = (size.width * fraction).coerceAtLeast(barHeight)
        drawRoundRect(
            color = fillColor.copy(alpha = if (onDark) 0.85f else 0.72f),
            topLeft = Offset(0f, barTop),
            size = Size(fillWidth, barHeight),
            cornerRadius = radius,
        )

        val centerX = (size.width * fraction).coerceIn(5.dp.toPx(), size.width - 5.dp.toPx())
        val centerY = size.height / 2f
        val dotRadius = 5.dp.toPx()

        drawCircle(
            color = dotFill,
            radius = dotRadius,
            center = Offset(centerX, centerY),
        )
        drawCircle(
            color = dotBorder,
            radius = dotRadius,
            center = Offset(centerX, centerY),
            style = Stroke(width = 2.dp.toPx()),
        )
    }
}
