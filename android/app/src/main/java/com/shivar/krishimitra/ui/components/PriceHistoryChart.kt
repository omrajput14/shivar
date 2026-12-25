package com.shivar.krishimitra.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shivar.krishimitra.core.i18n.AppLanguage
import com.shivar.krishimitra.data.model.MandiHistoryPoint
import com.shivar.krishimitra.data.model.MandiHistoryResponse
import com.shivar.krishimitra.data.model.formatInr
import com.shivar.krishimitra.ui.theme.LexendFontFamily
import com.shivar.krishimitra.ui.theme.LocalShivarColors
import com.shivar.krishimitra.ui.theme.ShivarRadius
import com.shivar.krishimitra.ui.theme.fontFamilyFor
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Compact sparkline polyline rendered only when at least 2 points exist.
 */
@Composable
fun MiniSparkline(
    points: List<Double>,
    positive: Boolean,
    modifier: Modifier = Modifier.size(width = 48.dp, height = 20.dp),
) {
    if (points.size < 2) return
    val colors = LocalShivarColors.current
    val strokeColor = if (positive) colors.positive else colors.neg

    Canvas(modifier = modifier) {
        val minV = points.minOrNull() ?: return@Canvas
        val maxV = points.maxOrNull() ?: return@Canvas
        val span = (maxV - minV).takeIf { it > 0.001 } ?: 1.0
        val padX = 2.dp.toPx()
        val padY = 3.dp.toPx()
        val w = (size.width - padX * 2).coerceAtLeast(1f)
        val h = (size.height - padY * 2).coerceAtLeast(1f)
        val flat = abs(maxV - minV) <= 0.001

        val path = Path()
        var lastOffset = Offset.Zero
        points.forEachIndexed { idx, value ->
            val x = padX + (idx.toFloat() / (points.size - 1).coerceAtLeast(1)) * w
            val ratio = if (flat) 0.5f else ((value - minV) / span).toFloat()
            val y = padY + (1f - ratio) * h
            val pt = Offset(x, y)
            if (idx == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
            lastOffset = pt
        }

        drawPath(
            path = path,
            color = strokeColor,
            style = Stroke(
                width = 2.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            ),
        )
        drawCircle(
            color = strokeColor,
            radius = 2.6.dp.toPx(),
            center = lastOffset,
        )
    }
}

@Composable
fun PriceHistoryChartCard(
    history: MandiHistoryResponse?,
    fallbackSparkline: List<Double>,
    selectedDays: Int,
    onSelectDays: (Int) -> Unit,
    isLoading: Boolean,
    lang: AppLanguage,
    modifier: Modifier = Modifier,
) {
    val colors = LocalShivarColors.current
    var selectedIdx by remember(history?.points) { mutableStateOf<Int?>(null) }

    val points: List<MandiHistoryPoint> = remember(history, fallbackSparkline) {
        val fromApi = history?.points.orEmpty()
        if (fromApi.isNotEmpty()) {
            fromApi
        } else {
            fallbackSparkline.mapIndexed { idx, v ->
                MandiHistoryPoint(
                    date = "",
                    label = "#${idx + 1}",
                    min = v,
                    modal = v,
                    max = v,
                )
            }
        }
    }

    val titleText = when (lang) {
        AppLanguage.MR -> "भाव इतिहास"
        AppLanguage.HI -> "भाव इतिहास"
        AppLanguage.EN -> "Price Trend"
    }
    val lowLabel = when (lang) {
        AppLanguage.MR -> "किमान"
        AppLanguage.HI -> "न्यूनतम"
        AppLanguage.EN -> "Low"
    }
    val avgLabel = when (lang) {
        AppLanguage.MR -> "सरासरी"
        AppLanguage.HI -> "औसत"
        AppLanguage.EN -> "Avg"
    }
    val highLabel = when (lang) {
        AppLanguage.MR -> "कमाल"
        AppLanguage.HI -> "अधिकतम"
        AppLanguage.EN -> "High"
    }
    val firstDayNote = when (lang) {
        AppLanguage.MR -> "आजचा पहिला भाव नोंदवला आहे — दररोजचे भाव जमा झाल्यावर ट्रेंड आलेख दिसेल."
        AppLanguage.HI -> "आज का पहला भाव दर्ज हुआ है — रोज़ के भाव जुड़ने पर ट्रेंड ग्राफ़ दिखेगा।"
        AppLanguage.EN -> "First daily rate recorded — trend chart builds automatically as daily rates arrive."
    }
    val tapHint = when (lang) {
        AppLanguage.MR -> "तपशीलासाठी आलेखावर टॅप करा"
        AppLanguage.HI -> "विवरण के लिए ग्राफ़ पर टैप करें"
        AppLanguage.EN -> "Tap chart to inspect day"
    }

    val changePct = history?.changePct ?: run {
        if (points.size >= 2 && points.first().modal > 0) {
            ((points.last().modal - points.first().modal) / points.first().modal) * 100.0
        } else {
            null
        }
    }
    val isUp = (changePct ?: 0.0) >= 0.0
    val lineColor = if (isUp) colors.accent else colors.neg

    val modals = points.map { it.modal }
    val minModal = history?.minModal ?: modals.minOrNull()
    val maxModal = history?.maxModal ?: modals.maxOrNull()
    val avgModal = history?.avgModal ?: if (modals.isNotEmpty()) modals.average() else null

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(ShivarRadius.card),
        color = colors.surfaceSubtle,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Header row: title + delta badge + 7D / 30D toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = titleText,
                        color = colors.text,
                        fontFamily = fontFamilyFor(lang),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                    )
                    if (changePct != null) {
                        val sign = if (changePct > 0) "+" else ""
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(ShivarRadius.pill))
                                .background(if (isUp) colors.positiveBg else colors.negBg)
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = "$sign${changePct.roundToInt()}%",
                                style = TextStyle(
                                    fontFamily = LexendFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = if (isUp) colors.positive else colors.neg,
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(ShivarRadius.pill))
                        .background(colors.surface)
                        .padding(2.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    listOf(7, 30).forEach { daysOpt ->
                        val active = selectedDays == daysOpt
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(ShivarRadius.pill))
                                .background(if (active) colors.obsidian else Color.Transparent)
                                .clickable { onSelectDays(daysOpt) }
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = "${daysOpt}D",
                                style = TextStyle(
                                    fontFamily = LexendFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = if (active) colors.obsidianText else colors.textMuted,
                            )
                        }
                    }
                }
            }

            if (isLoading && points.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(
                        color = colors.accent,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(26.dp),
                    )
                }
            } else if (points.size <= 1) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(ShivarRadius.input),
                    color = colors.surface,
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        points.firstOrNull()?.let { pt ->
                            Text(
                                text = "${pt.label.ifBlank { "—" }} · ${formatInr(pt.modal)}/qtl",
                                style = TextStyle(
                                    fontFamily = LexendFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = colors.accent,
                            )
                        }
                        Text(
                            text = firstDayNote,
                            color = colors.textMuted,
                            fontFamily = fontFamilyFor(lang),
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                        )
                    }
                }
            } else {
                // Inspected day readout chip
                val inspected = selectedIdx?.let { points.getOrNull(it) }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    if (inspected != null) {
                        Surface(
                            shape = RoundedCornerShape(ShivarRadius.pill),
                            color = colors.obsidian,
                        ) {
                            Text(
                                text = "${inspected.label}: ${formatInr(inspected.modal)}  (${formatInr(inspected.min)}–${formatInr(inspected.max)})",
                                style = TextStyle(
                                    fontFamily = LexendFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.5.sp,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = colors.obsidianText,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    } else {
                        Text(
                            text = tapHint,
                            color = colors.textMuted,
                            fontFamily = fontFamilyFor(lang),
                            fontSize = 11.sp,
                        )
                    }
                    if (isLoading) {
                        CircularProgressIndicator(
                            color = colors.accent,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }

                // Interactive Canvas chart
                val gridColor = colors.border
                val avgLineColor = colors.amber
                val surfaceDot = colors.surface
                val activeIdx = selectedIdx

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(148.dp)
                        .pointerInput(points) {
                            detectTapGestures { offset ->
                                val padX = 10.dp.toPx()
                                val w = (size.width - padX * 2).coerceAtLeast(1f)
                                val frac = ((offset.x - padX) / w).coerceIn(0f, 1f)
                                val idx = (frac * (points.size - 1)).roundToInt()
                                    .coerceIn(0, points.lastIndex)
                                selectedIdx = idx
                            }
                        },
                ) {
                    val padX = 10.dp.toPx()
                    val padTop = 12.dp.toPx()
                    val padBottom = 10.dp.toPx()
                    val w = (size.width - padX * 2).coerceAtLeast(1f)
                    val h = (size.height - padTop - padBottom).coerceAtLeast(1f)

                    val rawMin = points.minOf { it.modal }
                    val rawMax = points.maxOf { it.modal }
                    val span = (rawMax - rawMin).takeIf { it > 1.0 } ?: (rawMax * 0.08).coerceAtLeast(10.0)
                    val yMin = rawMin - span * 0.14
                    val yMax = rawMax + span * 0.14
                    val yRange = (yMax - yMin).coerceAtLeast(1.0)

                    fun yFor(v: Double): Float =
                        padTop + (1f - ((v - yMin) / yRange).toFloat()) * h

                    // Subtle horizontal grid lines
                    listOf(0f, 0.5f, 1f).forEach { f ->
                        val gy = padTop + f * h
                        drawLine(
                            color = gridColor.copy(alpha = 0.7f),
                            start = Offset(padX, gy),
                            end = Offset(padX + w, gy),
                            strokeWidth = 1.dp.toPx(),
                        )
                    }

                    // Dashed average reference line
                    if (avgModal != null) {
                        val ay = yFor(avgModal)
                        drawLine(
                            color = avgLineColor.copy(alpha = 0.75f),
                            start = Offset(padX, ay),
                            end = Offset(padX + w, ay),
                            strokeWidth = 1.2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
                        )
                    }

                    val coords = points.mapIndexed { idx, pt ->
                        val x = padX + (idx.toFloat() / (points.size - 1).coerceAtLeast(1)) * w
                        Offset(x, yFor(pt.modal))
                    }

                    val linePath = Path().apply {
                        moveTo(coords.first().x, coords.first().y)
                        for (i in 1 until coords.size) {
                            val prev = coords[i - 1]
                            val curr = coords[i]
                            val midX = (prev.x + curr.x) / 2f
                            cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                        }
                    }

                    val fillPath = Path().apply {
                        addPath(linePath)
                        lineTo(coords.last().x, padTop + h)
                        lineTo(coords.first().x, padTop + h)
                        close()
                    }

                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                lineColor.copy(alpha = 0.24f),
                                lineColor.copy(alpha = 0.01f),
                            ),
                            startY = padTop,
                            endY = padTop + h,
                        ),
                    )

                    drawPath(
                        path = linePath,
                        color = lineColor,
                        style = Stroke(
                            width = 2.6.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round,
                        ),
                    )

                    // Point markers
                    coords.forEachIndexed { idx, pt ->
                        val isSelected = activeIdx == idx
                        if (isSelected) {
                            drawLine(
                                color = lineColor.copy(alpha = 0.35f),
                                start = Offset(pt.x, padTop),
                                end = Offset(pt.x, padTop + h),
                                strokeWidth = 1.2.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f),
                            )
                            drawCircle(color = lineColor, radius = 6.dp.toPx(), center = pt)
                            drawCircle(color = surfaceDot, radius = 3.dp.toPx(), center = pt)
                        } else if (points.size <= 16 || idx == 0 || idx == coords.lastIndex) {
                            drawCircle(color = lineColor, radius = 3.dp.toPx(), center = pt)
                        }
                    }
                }

                // Start / middle / end X labels
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = points.first().label,
                        style = TextStyle(
                            fontFamily = LexendFontFamily,
                            fontSize = 10.5.sp,
                            fontFeatureSettings = "tnum",
                        ),
                        color = colors.textMuted,
                    )
                    if (points.size >= 3) {
                        Text(
                            text = points[points.size / 2].label,
                            style = TextStyle(
                                fontFamily = LexendFontFamily,
                                fontSize = 10.5.sp,
                                fontFeatureSettings = "tnum",
                            ),
                            color = colors.textMuted,
                        )
                    }
                    Text(
                        text = points.last().label,
                        style = TextStyle(
                            fontFamily = LexendFontFamily,
                            fontSize = 10.5.sp,
                            fontFeatureSettings = "tnum",
                        ),
                        color = colors.textMuted,
                    )
                }
            }

            // 3 compact summary tiles: Period Low, Average, Period High
            if (minModal != null && maxModal != null && avgModal != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SummaryStatTile(
                        label = lowLabel,
                        value = formatInr(minModal),
                        lang = lang,
                        modifier = Modifier.weight(1f),
                    )
                    SummaryStatTile(
                        label = avgLabel,
                        value = formatInr(avgModal),
                        valueColor = colors.amber,
                        lang = lang,
                        modifier = Modifier.weight(1f),
                    )
                    SummaryStatTile(
                        label = highLabel,
                        value = formatInr(maxModal),
                        valueColor = colors.positive,
                        lang = lang,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryStatTile(
    label: String,
    value: String,
    lang: AppLanguage,
    modifier: Modifier = Modifier,
    valueColor: Color = LocalShivarColors.current.text,
) {
    val colors = LocalShivarColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(ShivarRadius.input),
        color = colors.surface,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                color = colors.textMuted,
                fontFamily = fontFamilyFor(lang),
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Medium,
            )
            Text(
                text = value,
                style = TextStyle(
                    fontFamily = LexendFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    fontFeatureSettings = "tnum",
                ),
                color = valueColor,
                maxLines = 1,
            )
        }
    }
}
