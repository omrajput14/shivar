package com.shivar.krishimitra.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.WbSunny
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shivar.krishimitra.core.i18n.AppLanguage
import com.shivar.krishimitra.core.i18n.AppStrings
import com.shivar.krishimitra.ui.navigation.ShivarTab
import com.shivar.krishimitra.ui.theme.LocalShivarColors
import com.shivar.krishimitra.ui.theme.ShivarMotion
import com.shivar.krishimitra.ui.theme.ShivarRadius
import com.shivar.krishimitra.ui.theme.fontFamilyFor
import com.shivar.krishimitra.ui.theme.shivarPressScale

private data class DockIconPair(val active: ImageVector, val idle: ImageVector)

private fun iconForTab(tab: ShivarTab): DockIconPair = when (tab) {
    ShivarTab.HOME -> DockIconPair(Icons.Rounded.Home, Icons.Outlined.Home)
    ShivarTab.MARKETS -> DockIconPair(Icons.Rounded.BarChart, Icons.Outlined.BarChart)
    ShivarTab.ASSISTANT -> DockIconPair(Icons.Rounded.AutoAwesome, Icons.Rounded.AutoAwesome)
    ShivarTab.WEATHER -> DockIconPair(Icons.Rounded.WbSunny, Icons.Outlined.WbSunny)
    ShivarTab.PLANNER -> DockIconPair(Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth)
}

/**
 * Floating Deep Botanical Pine pill dock with an elevated circular Monsoon Emerald KrishiMitra AI trigger.
 */
@Composable
fun FloatingDock(
    activeTab: ShivarTab,
    lang: AppLanguage,
    onSelectTab: (ShivarTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalShivarColors.current
    val strings = AppStrings.forLang(lang)
    val haptics = LocalHapticFeedback.current
    val fontScale = LocalDensity.current.fontScale
    val dockLabelSize = (10f / (fontScale.coerceAtLeast(1f) / 1.3f).coerceAtLeast(1f)).coerceAtLeast(7.5f).sp

    fun labelFor(tab: ShivarTab): String = when (tab) {
        ShivarTab.HOME -> strings.tabHome
        ShivarTab.MARKETS -> strings.tabMarkets
        ShivarTab.ASSISTANT -> strings.tabAssistant
        ShivarTab.WEATHER -> strings.tabWeather
        ShivarTab.PLANNER -> strings.tabPlanner
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .shadow(
                    elevation = 16.dp,
                    shape = RoundedCornerShape(ShivarRadius.pill),
                    ambientColor = Color.Black.copy(alpha = 0.28f),
                    spotColor = Color.Black.copy(alpha = 0.28f),
                ),
            shape = RoundedCornerShape(ShivarRadius.pill),
            color = colors.obsidian,
            border = BorderStroke(0.5.dp, colors.obsidianBorder),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceAround,
            ) {
                ShivarTab.entries.forEach { tab ->
                    if (tab == ShivarTab.ASSISTANT) {
                        // Reserve center slot so the floating KrishiMitra AI button sits visually above
                        Spacer(modifier = Modifier.width(66.dp))
                    } else {
                        val focused = activeTab == tab
                        val iconPair = iconForTab(tab)
                        val tint by animateColorAsState(
                            targetValue = if (focused) Color.White else Color(0xFF8E95A0),
                            animationSpec = tween(ShivarMotion.FastMs, easing = ShivarMotion.EaseOut),
                            label = "dockIconTint",
                        )
                        val dotColor by animateColorAsState(
                            targetValue = if (focused) colors.dockActiveDot else Color.Transparent,
                            animationSpec = tween(ShivarMotion.FastMs, easing = ShivarMotion.EaseOut),
                            label = "dockActiveDotColor",
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 54.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .semantics {
                                    selected = focused
                                    contentDescription = labelFor(tab)
                                }
                                .clickable(role = Role.Tab) {
                                    if (!focused) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSelectTab(tab)
                                    }
                                },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = if (focused) iconPair.active else iconPair.idle,
                                contentDescription = null,
                                tint = tint,
                                modifier = Modifier.size(21.dp),
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = labelFor(tab),
                                color = tint,
                                fontFamily = fontFamilyFor(lang),
                                fontWeight = if (focused) FontWeight.Bold else FontWeight.Medium,
                                fontSize = dockLabelSize,
                                lineHeight = (dockLabelSize.value + 3f).sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Box(
                                modifier = Modifier
                                    .size(4.dp)
                                    .clip(CircleShape)
                                    .background(dotColor),
                            )
                        }
                    }
                }
            }
        }

        // Raised circular Monsoon Emerald KrishiMitra AI button
        val assistantFocused = activeTab == ShivarTab.ASSISTANT
        val interaction = remember { MutableInteractionSource() }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .offset(y = (-22).dp)
                .size(64.dp)
                .shivarPressScale(enabled = true, interactionSource = interaction)
                .clip(CircleShape)
                .background(colors.bg)
                .semantics {
                    selected = assistantFocused
                    contentDescription = strings.tabAssistant
                }
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    role = Role.Button,
                ) {
                    if (!assistantFocused) {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onSelectTab(ShivarTab.ASSISTANT)
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .shadow(
                        elevation = 8.dp,
                        shape = CircleShape,
                        ambientColor = colors.obsidian.copy(alpha = 0.25f),
                        spotColor = colors.obsidian.copy(alpha = 0.25f),
                    )
                    .clip(CircleShape)
                    .background(if (assistantFocused) colors.brightAccentPressed else colors.brightAccent)
                    .border(1.dp, Color.White.copy(alpha = 0.28f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = strings.tabAssistant,
                    tint = colors.onBrightAccent,
                    modifier = Modifier.size(25.dp),
                )
            }
        }
    }
}
