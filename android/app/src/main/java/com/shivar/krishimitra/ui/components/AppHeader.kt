package com.shivar.krishimitra.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shivar.krishimitra.core.auth.LocalOnOpenAccount
import com.shivar.krishimitra.core.auth.LocalShivarUser
import com.shivar.krishimitra.core.i18n.AppLanguage
import com.shivar.krishimitra.core.i18n.AppStrings
import com.shivar.krishimitra.ui.auth.UserAvatarButton
import com.shivar.krishimitra.ui.theme.LocalShivarColors
import com.shivar.krishimitra.ui.theme.ShivarMotion
import com.shivar.krishimitra.ui.theme.ShivarRadius
import com.shivar.krishimitra.ui.theme.fontFamilyFor

/** Legacy alias delegating to the unified Dawn Sprout [ShivarLogoMark]. */
@Composable
fun ShivarMark(
    modifier: Modifier = Modifier,
    sizeDp: Int = 34,
) {
    ShivarLogoMark(modifier = modifier, sizeDp = sizeDp)
}

/**
 * Borderless editorial top bar resting directly on Warm Harvest Cream (light) / Pine Night (dark).
 */
@Composable
fun AppHeader(
    lang: AppLanguage,
    onLangChange: (AppLanguage) -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    rightAction: (@Composable () -> Unit)? = null,
    bottomContent: (@Composable () -> Unit)? = null,
) {
    val colors = LocalShivarColors.current
    val strings = AppStrings.forLang(lang)
    val haptics = LocalHapticFeedback.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.bg)
            .statusBarsPadding()
            .padding(horizontal = 18.dp)
            .padding(top = 10.dp, bottom = 6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                if (onBack != null) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceSubtle)
                            .clickable(onClick = onBack),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = when (lang) {
                                AppLanguage.MR -> "मागे"
                                AppLanguage.HI -> "पीछे"
                                AppLanguage.EN -> "Back"
                            },
                            tint = colors.text,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(ShivarRadius.pill))
                            .background(colors.surfaceSubtle)
                            .padding(horizontal = 9.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(12.dp),
                        )
                        Text(
                            text = strings.subtitle,
                            color = colors.text,
                            fontFamily = fontFamilyFor(lang),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.5.sp,
                            lineHeight = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                } else {
                    ShivarBrandLockup(
                        lang = lang,
                        locationText = strings.subtitle,
                    )
                }
            }

            Spacer(modifier = Modifier.size(8.dp))

            val currentUser = LocalShivarUser.current
            val onOpenAccount = LocalOnOpenAccount.current

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(ShivarRadius.pill))
                        .background(colors.surfaceSubtle)
                        .padding(2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AppLanguage.entries.forEach { code ->
                        val active = code == lang
                        val pillBg by animateColorAsState(
                            targetValue = if (active) colors.surface else Color.Transparent,
                            animationSpec = tween(180, easing = ShivarMotion.EaseInOut),
                            label = "headerLangPillBg",
                        )
                        val pillText by animateColorAsState(
                            targetValue = if (active) colors.text else colors.textMuted,
                            animationSpec = tween(180, easing = ShivarMotion.EaseInOut),
                            label = "headerLangPillText",
                        )
                        Box(
                            modifier = Modifier
                                .heightIn(min = 32.dp)
                                .widthIn(min = 38.dp)
                                .then(
                                    if (active) {
                                        Modifier.shadow(
                                            elevation = 2.dp,
                                            shape = RoundedCornerShape(ShivarRadius.pill),
                                            ambientColor = colors.obsidian.copy(alpha = 0.08f),
                                            spotColor = colors.obsidian.copy(alpha = 0.08f),
                                        )
                                    } else {
                                        Modifier
                                    },
                                )
                                .clip(RoundedCornerShape(ShivarRadius.pill))
                                .background(pillBg, RoundedCornerShape(ShivarRadius.pill))
                                .semantics { selected = active }
                                .clickable(role = Role.Tab) {
                                    if (!active) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onLangChange(code)
                                    }
                                }
                                .padding(horizontal = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = code.compactLabel,
                                color = pillText,
                                fontFamily = fontFamilyFor(code),
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 11.5.sp,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }

                if (currentUser != null && onOpenAccount != null) {
                    UserAvatarButton(
                        user = currentUser,
                        onClick = onOpenAccount,
                        size = 34.dp,
                    )
                }
            }
        }

        if (title != null || rightAction != null) {
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    if (title != null) {
                        val isLargeFont = LocalDensity.current.fontScale > 1.35f
                        Text(
                            text = title,
                            modifier = Modifier.fillMaxWidth(),
                            color = colors.text,
                            fontFamily = fontFamilyFor(lang),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 27.sp,
                            lineHeight = 33.sp,
                            letterSpacing = if (lang == AppLanguage.EN) (-0.6).sp else 0.sp,
                            maxLines = if (isLargeFont) 3 else 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (subtitle != null) {
                        Spacer(modifier = Modifier.height(1.dp))
                        Text(
                            text = subtitle,
                            color = colors.textMuted,
                            fontFamily = fontFamilyFor(lang),
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (rightAction != null) {
                    Spacer(modifier = Modifier.size(10.dp))
                    Box(modifier = Modifier.padding(bottom = 2.dp)) {
                        rightAction()
                    }
                }
            }
        }

        if (bottomContent != null) {
            Spacer(modifier = Modifier.height(12.dp))
            bottomContent()
        }
    }
}
