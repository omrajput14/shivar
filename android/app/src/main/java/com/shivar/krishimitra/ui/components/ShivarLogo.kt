package com.shivar.krishimitra.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shivar.krishimitra.core.i18n.AppLanguage
import com.shivar.krishimitra.ui.theme.LocalShivarColors
import com.shivar.krishimitra.ui.theme.fontFamilyFor

/**
 * Tasteful geometric Shivar emblem: "Dawn Sprout Over Terraced Furrows".
 *
 * Designed as a clean, scalable vector mark across launcher icon, launch splash,
 * Login screen, and Home header lockup.
 *
 * Progress parameters (0f..1f) drive the choreographed cold-start animation:
 *  - [furrowProgress]: terraced soil furrows sweep in
 *  - [sproutProgress]: twin botanical sprout leaves unfurl upward
 *  - [sunProgress]: golden harvest sun rises with soft dawn halo
 */
@Composable
fun ShivarLogoMark(
    modifier: Modifier = Modifier,
    sizeDp: Int = 36,
    showContainer: Boolean = true,
    furrowProgress: Float = 1f,
    sproutProgress: Float = 1f,
    sunProgress: Float = 1f,
) {
    val fp = furrowProgress.coerceIn(0f, 1f)
    val sp = sproutProgress.coerceIn(0f, 1f)
    val up = sunProgress.coerceIn(0f, 1f)

    Canvas(modifier = modifier.size(sizeDp.dp)) {
        val w = size.width
        val h = size.height

        if (showContainer) {
            // Deep Botanical Pine squircle with subtle inner emerald depth
            drawRoundRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF1A462C), Color(0xFF0E2317)),
                    center = Offset(w * 0.50f, h * 0.28f),
                    radius = w * 0.85f,
                ),
                cornerRadius = CornerRadius(w * 0.27f, h * 0.27f),
            )
            // Subtle crisp hairline rim
            drawRoundRect(
                color = Color(0xFF4ADE80).copy(alpha = 0.26f),
                topLeft = Offset(w * 0.015f, h * 0.015f),
                size = Size(w * 0.97f, h * 0.97f),
                cornerRadius = CornerRadius(w * 0.26f, h * 0.26f),
                style = Stroke(width = (w * 0.024f).coerceAtLeast(1f)),
            )
        }

        // 1) Golden Harvest Rising Sun + soft radial dawn halo
        if (up > 0f) {
            val sunRiseY = w * (0.37f - 0.105f * up) // rises cleanly from behind sprout crown
            val sunCenter = Offset(w * 0.50f, sunRiseY)
            val sunScale = 0.86f + 0.14f * up
            val sunRadius = w * 0.125f * sunScale

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFCD34D).copy(alpha = 0.34f * up),
                        Color(0xFFF59E0B).copy(alpha = 0.08f * up),
                        Color.Transparent,
                    ),
                    center = sunCenter,
                    radius = sunRadius * 2.5f,
                ),
                radius = sunRadius * 2.5f,
                center = sunCenter,
            )

            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFFFDE68A).copy(alpha = up),
                        Color(0xFFF59E0B).copy(alpha = up),
                    ),
                    start = Offset(sunCenter.x, sunCenter.y - sunRadius),
                    end = Offset(sunCenter.x, sunCenter.y + sunRadius),
                ),
                radius = sunRadius,
                center = sunCenter,
            )
        }

        // 2) Central Botanical Sprout (twin leaves + curved stem)
        if (sp > 0f) {
            // Stem rising cleanly from the soil crease
            val stem = Path().apply {
                moveTo(w * 0.50f, h * 0.675f)
                cubicTo(w * 0.498f, h * 0.57f, w * 0.50f, h * 0.47f, w * 0.50f, h * 0.415f)
            }
            drawTrimmedPath(
                path = stem,
                progress = sp,
                color = Color(0xFFFAF8F2),
                width = (w * 0.052f).coerceAtLeast(1.4f),
            )

            // Unfurling factor for leaf fills (gentle opacity + scale from 0.82 -> 1.0)
            val leafAlpha = ((sp - 0.18f) / 0.82f).coerceIn(0f, 1f)
            if (leafAlpha > 0f) {
                // Left leaf (Monsoon Emerald)
                val leftLeaf = Path().apply {
                    moveTo(w * 0.495f, h * 0.56f)
                    cubicTo(w * 0.35f, h * 0.555f, w * 0.255f, h * 0.46f, w * 0.245f, h * 0.335f)
                    cubicTo(w * 0.365f, h * 0.33f, w * 0.465f, h * 0.415f, w * 0.495f, h * 0.54f)
                    close()
                }
                drawPath(
                    path = leftLeaf,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF4ADE80).copy(alpha = leafAlpha),
                            Color(0xFF16A34A).copy(alpha = leafAlpha),
                        ),
                        start = Offset(w * 0.25f, h * 0.34f),
                        end = Offset(w * 0.50f, h * 0.56f),
                    ),
                )
                // Delicate left midrib vein
                val leftVein = Path().apply {
                    moveTo(w * 0.475f, h * 0.53f)
                    quadraticTo(w * 0.38f, h * 0.46f, w * 0.30f, h * 0.39f)
                }
                drawTrimmedPath(
                    path = leftVein,
                    progress = leafAlpha,
                    color = Color(0xFF0E2317).copy(alpha = 0.28f * leafAlpha),
                    width = (w * 0.022f).coerceAtLeast(0.8f),
                )

                // Right leaf (Warm Harvest Cream)
                val rightLeaf = Path().apply {
                    moveTo(w * 0.505f, h * 0.54f)
                    cubicTo(w * 0.645f, h * 0.535f, w * 0.74f, h * 0.45f, w * 0.755f, h * 0.355f)
                    cubicTo(w * 0.645f, h * 0.35f, w * 0.545f, h * 0.415f, w * 0.505f, h * 0.52f)
                    close()
                }
                drawPath(
                    path = rightLeaf,
                    color = Color(0xFFFAF8F2).copy(alpha = 0.96f * leafAlpha),
                )
                // Delicate right midrib vein
                val rightVein = Path().apply {
                    moveTo(w * 0.525f, h * 0.51f)
                    quadraticTo(w * 0.62f, h * 0.45f, w * 0.695f, h * 0.40f)
                }
                drawTrimmedPath(
                    path = rightVein,
                    progress = leafAlpha,
                    color = Color(0xFF15803D).copy(alpha = 0.36f * leafAlpha),
                    width = (w * 0.022f).coerceAtLeast(0.8f),
                )
            }
        }

        // 3) Two Terraced Plough Furrow Arcs cradling the sprout
        if (fp > 0f) {
            val upperFurrow = Path().apply {
                moveTo(w * 0.20f, h * 0.71f)
                cubicTo(w * 0.37f, h * 0.625f, w * 0.63f, h * 0.625f, w * 0.80f, h * 0.71f)
            }
            drawTrimmedPath(
                path = upperFurrow,
                progress = fp,
                color = Color(0xFFFAF8F2).copy(alpha = 0.92f),
                width = (w * 0.056f).coerceAtLeast(1.6f),
            )

            val lowerFurrow = Path().apply {
                moveTo(w * 0.28f, h * 0.805f)
                cubicTo(w * 0.41f, h * 0.74f, w * 0.59f, h * 0.74f, w * 0.72f, h * 0.805f)
            }
            drawTrimmedPath(
                path = lowerFurrow,
                progress = ((fp - 0.12f) / 0.88f).coerceIn(0f, 1f),
                color = Color(0xFF4ADE80).copy(alpha = 0.78f),
                width = (w * 0.048f).coerceAtLeast(1.4f),
            )
        }
    }
}

private fun DrawScope.drawTrimmedPath(
    path: Path,
    progress: Float,
    color: Color,
    width: Float,
) {
    if (progress <= 0f) return
    if (progress >= 0.999f) {
        drawPath(path = path, color = color, style = Stroke(width = width, cap = StrokeCap.Round))
        return
    }
    val pm = PathMeasure()
    pm.setPath(path, false)
    val dst = Path()
    pm.getSegment(0f, pm.length * progress.coerceIn(0f, 1f), dst, true)
    drawPath(path = dst, color = color, style = Stroke(width = width, cap = StrokeCap.Round))
}

/**
 * Editorial horizontal brand lockup for the top bar:
 * Dawn Sprout mark + bold Shivar / शिवार wordmark + location subtitle.
 */
@Composable
fun ShivarBrandLockup(
    lang: AppLanguage,
    locationText: String,
    modifier: Modifier = Modifier,
) {
    val colors = LocalShivarColors.current
    val brandName = when (lang) {
        AppLanguage.MR -> "शिवार"
        AppLanguage.HI -> "शिवार"
        AppLanguage.EN -> "Shivar"
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        ShivarLogoMark(sizeDp = 38)
        Column(verticalArrangement = Arrangement.Center) {
            Text(
                text = brandName,
                color = colors.text,
                fontFamily = fontFamilyFor(lang),
                fontWeight = FontWeight.ExtraBold,
                fontSize = 18.sp,
                lineHeight = 20.sp,
                letterSpacing = if (lang == AppLanguage.EN) (-0.4).sp else 0.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.LocationOn,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(10.5.dp),
                )
                Text(
                    text = locationText,
                    color = colors.textMuted,
                    fontFamily = fontFamilyFor(lang),
                    fontWeight = FontWeight.Medium,
                    fontSize = 11.sp,
                    lineHeight = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
