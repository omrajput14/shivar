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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shivar.krishimitra.core.i18n.AppLanguage
import com.shivar.krishimitra.ui.theme.LocalShivarColors
import com.shivar.krishimitra.ui.theme.fontFamilyFor

/**
 * Razor-sharp monochrome architectural Shivar brand mark:
 * Single-color slanted terraced-furrow 'S' glyph (#163300 Deep Forest ink on #9FE870 Bright Leaf).
 * Exact 180-degree rotational symmetry split by a clean 7% horizontal negative-space furrow.
 */
@Composable
fun ShivarLogoMark(
    modifier: Modifier = Modifier,
    sizeDp: Int = 36,
    showContainer: Boolean = true,
    containerColor: Color = Color(0xFF9FE870),
    inkColor: Color = Color(0xFF163300),
    cornerRadiusFraction: Float = 0.28f,
    lockProgress: Float = 1f,
) {
    val lp = lockProgress.coerceIn(0f, 1f)

    Canvas(modifier = modifier.size(sizeDp.dp)) {
        val w = size.width
        val h = size.height

        if (showContainer) {
            drawRoundRect(
                color = containerColor,
                cornerRadius = CornerRadius(w * cornerRadiusFraction, h * cornerRadiusFraction),
            )
        }

        val shift = (1f - lp) * w * 0.06f
        val glyphAlpha = 0.72f + 0.28f * lp
        val fill = inkColor.copy(alpha = glyphAlpha)

        // Upper terrace wing
        val upperWing = Path().apply {
            moveTo(0.28f * w, 0.22f * h)
            lineTo(0.78f * w, 0.22f * h)
            lineTo(0.73f * w, 0.35f * h)
            lineTo(0.445f * w, 0.35f * h)
            lineTo(0.56f * w, 0.465f * h)
            lineTo(0.34f * w, 0.465f * h)
            lineTo(0.23f * w, 0.35f * h)
            close()
        }
        translate(left = -shift, top = 0f) {
            drawPath(path = upperWing, color = fill)
        }

        // Lower terrace wing (exact 180-degree rotational twin: 1 - x, 1 - y)
        val lowerWing = Path().apply {
            moveTo(0.72f * w, 0.78f * h)
            lineTo(0.22f * w, 0.78f * h)
            lineTo(0.27f * w, 0.65f * h)
            lineTo(0.555f * w, 0.65f * h)
            lineTo(0.44f * w, 0.535f * h)
            lineTo(0.66f * w, 0.535f * h)
            lineTo(0.77f * w, 0.65f * h)
            close()
        }
        translate(left = shift, top = 0f) {
            drawPath(path = lowerWing, color = fill)
        }
    }
}

/**
 * Editorial horizontal brand lockup for the top bar:
 * Monochrome Shivar mark + bold Shivar / शिवार wordmark + location subtitle.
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
        ShivarLogoMark(
            sizeDp = 36,
            containerColor = colors.brightAccent,
            inkColor = colors.onBrightAccent,
        )
        Column(verticalArrangement = Arrangement.Center) {
            Text(
                text = brandName,
                color = colors.text,
                fontFamily = fontFamilyFor(lang),
                fontWeight = FontWeight.ExtraBold,
                fontSize = 18.sp,
                lineHeight = 20.sp,
                letterSpacing = if (lang == AppLanguage.EN) (-0.5).sp else 0.sp,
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
