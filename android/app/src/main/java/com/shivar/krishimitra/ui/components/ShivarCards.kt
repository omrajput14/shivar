package com.shivar.krishimitra.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import com.shivar.krishimitra.core.i18n.AppLanguage
import com.shivar.krishimitra.ui.theme.LocalShivarColors
import com.shivar.krishimitra.ui.theme.ShivarMotion
import com.shivar.krishimitra.ui.theme.ShivarRadius
import com.shivar.krishimitra.ui.theme.fontFamilyFor
import com.shivar.krishimitra.ui.theme.shivarPressScale

@Composable
fun ShivarCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = ShivarRadius.card,
    backgroundColor: Color = LocalShivarColors.current.surface,
    borderColor: Color = LocalShivarColors.current.border,
    onClick: (() -> Unit)? = null,
    padding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = LocalShivarColors.current
    val shape = RoundedCornerShape(cornerRadius)
    val shadowColor = if (colors.isDark) {
        Color.Black.copy(alpha = 0.36f)
    } else {
        Color(0xFF163300).copy(alpha = 0.05f)
    }
    val interaction = remember { MutableInteractionSource() }
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier.shivarPressScale(enabled = true, interactionSource = interaction)
                } else {
                    Modifier
                },
            )
            .shadow(
                elevation = if (colors.isDark) 4.dp else 2.dp,
                shape = shape,
                ambientColor = shadowColor,
                spotColor = shadowColor,
            )
            .clip(shape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interaction,
                        indication = null,
                        onClick = onClick,
                    )
                } else {
                    Modifier
                },
            ),
        shape = shape,
        color = backgroundColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Column(modifier = Modifier.padding(padding), content = content)
    }
}

@Composable
fun ShivarHeroCard(
    modifier: Modifier = Modifier,
    backgroundColor: Color = LocalShivarColors.current.obsidian,
    onClick: (() -> Unit)? = null,
    padding: Dp = 20.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = LocalShivarColors.current
    val shape = RoundedCornerShape(ShivarRadius.hero)
    val shadowColor = colors.obsidian.copy(alpha = 0.24f)
    val interaction = remember { MutableInteractionSource() }
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier.shivarPressScale(enabled = true, interactionSource = interaction)
                } else {
                    Modifier
                },
            )
            .shadow(
                elevation = 12.dp,
                shape = shape,
                ambientColor = shadowColor,
                spotColor = shadowColor,
            )
            .clip(shape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interaction,
                        indication = null,
                        onClick = onClick,
                    )
                } else {
                    Modifier
                },
            ),
        shape = shape,
        color = backgroundColor,
        border = BorderStroke(1.dp, colors.obsidianBorder),
    ) {
        Column(modifier = Modifier.padding(padding), content = content)
    }
}

@Composable
fun StatusPill(
    label: String,
    textColor: Color,
    backgroundColor: Color,
    lang: AppLanguage,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(ShivarRadius.tag))
            .background(backgroundColor)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = textColor,
                modifier = Modifier.size(13.dp),
            )
        }
        Text(
            text = label,
            color = textColor,
            fontFamily = fontFamilyFor(lang),
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            lineHeight = 14.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun SectionHeader(
    title: String,
    lang: AppLanguage,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
) {
    val colors = LocalShivarColors.current
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = title,
            color = colors.text,
            fontFamily = fontFamilyFor(lang),
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            lineHeight = 22.sp,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (actionLabel != null && onActionClick != null) {
            Spacer(modifier = Modifier.width(8.dp))
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(ShivarRadius.pill))
                    .clickable(onClick = onActionClick)
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = actionLabel,
                    color = colors.accent,
                    fontFamily = fontFamilyFor(lang),
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.5.sp,
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
fun ActionChip(
    label: String,
    selected: Boolean,
    lang: AppLanguage,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
) {
    val colors = LocalShivarColors.current
    val interaction = remember { MutableInteractionSource() }
    val bg by animateColorAsState(
        targetValue = if (selected) colors.obsidian else colors.surface,
        animationSpec = tween(ShivarMotion.FastMs, easing = ShivarMotion.EaseOut),
        label = "actionChipBg",
    )
    val fg by animateColorAsState(
        targetValue = if (selected) colors.obsidianText else colors.text,
        animationSpec = tween(ShivarMotion.FastMs, easing = ShivarMotion.EaseOut),
        label = "actionChipFg",
    )
    val border by animateColorAsState(
        targetValue = if (selected) colors.obsidian else colors.border,
        animationSpec = tween(ShivarMotion.FastMs, easing = ShivarMotion.EaseOut),
        label = "actionChipBorder",
    )

    Surface(
        modifier = modifier
            .shivarPressScale(enabled = true, interactionSource = interaction)
            .clip(RoundedCornerShape(ShivarRadius.pill))
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            ),
        shape = RoundedCornerShape(ShivarRadius.pill),
        color = bg,
        border = BorderStroke(1.dp, border),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(14.dp),
                )
            }
            Text(
                text = label,
                color = fg,
                fontFamily = fontFamilyFor(lang),
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                fontSize = 12.5.sp,
                maxLines = 1,
            )
        }
    }
}
