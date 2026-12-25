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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shivar.krishimitra.core.i18n.AppLanguage
import com.shivar.krishimitra.ui.theme.LocalShivarColors
import com.shivar.krishimitra.ui.theme.fontFamilyFor

/**
 * "The Sculpted Shivar Monogram":
 * Two 180-degree symmetric interlocking curved ribbons forming a crisp botanical 'S'
 * (evoking contoured terraced Jalgaon fields and folded leaves) split by a diagonal
 * negative-space furrow, accented by one Harvest Gold seed point.
 *
 * Progress parameters (0f..1f) drive the cold-start lock-in animation:
 *  - [lockProgress]: the two field ribbons converge symmetrically along the furrow
 *  - [seedProgress]: the Harvest Gold seed point settles into the negative-space pocket
 */
@Composable
fun ShivarLogoMark(
    modifier: Modifier = Modifier,
    sizeDp: Int = 36,
    showContainer: Boolean = true,
    cornerRadiusFraction: Float = 0.26f,
    lockProgress: Float = 1f,
    seedProgress: Float = 1f,
) {
    val lp = lockProgress.coerceIn(0f, 1f)
    val sp = seedProgress.coerceIn(0f, 1f)

    Canvas(modifier = modifier.size(sizeDp.dp)) {
        val w = size.width
        val h = size.height

        if (showContainer) {
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF132D1E), Color(0xFF0A1B12)),
                ),
                cornerRadius = CornerRadius(w * cornerRadiusFraction, h * cornerRadiusFraction),
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.14f),
                topLeft = Offset(w * 0.01f, h * 0.01f),
                size = Size(w * 0.98f, h * 0.98f),
                cornerRadius = CornerRadius(
                    w * (cornerRadiusFraction - 0.01f).coerceAtLeast(0f),
                    h * (cornerRadiusFraction - 0.01f).coerceAtLeast(0f),
                ),
                style = Stroke(width = (w * 0.02f).coerceAtLeast(1f)),
            )
        }

        val shift = (1f - lp) * w * 0.075f
        val ribbonAlpha = 0.55f + 0.45f * lp

        // Upper S-Ribbon (Warm Harvest Cream)
        val upperRibbon = Path().apply {
            moveTo(0.73f * w, 0.26f * h)
            cubicTo(0.61f * w, 0.17f * h, 0.35f * w, 0.17f * h, 0.25f * w, 0.29f * h)
            cubicTo(0.18f * w, 0.37f * h, 0.21f * w, 0.48f * h, 0.36f * w, 0.50f * h)
            cubicTo(0.47f * w, 0.51f * h, 0.56f * w, 0.47f * h, 0.62f * w, 0.43f * h)
            cubicTo(0.51f * w, 0.43f * h, 0.38f * w, 0.41f * h, 0.37f * w, 0.355f * h)
            cubicTo(0.36f * w, 0.295f * h, 0.49f * w, 0.27f * h, 0.61f * w, 0.285f * h)
            cubicTo(0.66f * w, 0.292f * h, 0.70f * w, 0.282f * h, 0.73f * w, 0.26f * h)
            close()
        }
        translate(left = -shift, top = -shift * 0.45f) {
            drawPath(
                path = upperRibbon,
                color = Color(0xFFF7F4EC).copy(alpha = ribbonAlpha),
            )
        }

        // Lower S-Ribbon (180-degree rotational twin, Monsoon Emerald gradient)
        val lowerRibbon = Path().apply {
            moveTo(0.27f * w, 0.74f * h)
            cubicTo(0.39f * w, 0.83f * h, 0.65f * w, 0.83f * h, 0.75f * w, 0.71f * h)
            cubicTo(0.82f * w, 0.63f * h, 0.79f * w, 0.52f * h, 0.64f * w, 0.50f * h)
            cubicTo(0.53f * w, 0.49f * h, 0.44f * w, 0.53f * h, 0.38f * w, 0.57f * h)
            cubicTo(0.49f * w, 0.57f * h, 0.62f * w, 0.59f * h, 0.63f * w, 0.645f * h)
            cubicTo(0.64f * w, 0.705f * h, 0.51f * w, 0.73f * h, 0.39f * w, 0.715f * h)
            cubicTo(0.34f * w, 0.708f * h, 0.30f * w, 0.718f * h, 0.27f * w, 0.74f * h)
            close()
        }
        translate(left = shift, top = shift * 0.45f) {
            drawPath(
                path = lowerRibbon,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF4ADE80).copy(alpha = ribbonAlpha),
                        Color(0xFF16A34A).copy(alpha = ribbonAlpha),
                    ),
                    start = Offset(0.76f * w, 0.50f * h),
                    end = Offset(0.26f * w, 0.80f * h),
                ),
            )
        }

        // Harvest Gold Seed Point in upper-right negative space pocket
        if (sp > 0f) {
            val seedCenter = Offset(w * 0.76f, h * 0.355f)
            val seedRadius = w * 0.046f * (0.85f + 0.15f * sp)
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFFFBBF24).copy(alpha = sp),
                        Color(0xFFF59E0B).copy(alpha = sp),
                    ),
                    start = Offset(seedCenter.x, seedCenter.y - seedRadius),
                    end = Offset(seedCenter.x, seedCenter.y + seedRadius),
                ),
                radius = seedRadius,
                center = seedCenter,
            )
        }
    }
}

/**
 * Editorial horizontal brand lockup for the top bar:
 * Sculpted Shivar Monogram + bold Shivar / शिवार wordmark + location subtitle.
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
        ShivarLogoMark(sizeDp = 36)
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
