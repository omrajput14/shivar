package com.shivar.krishimitra.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import com.shivar.krishimitra.core.i18n.AppLanguage
import com.shivar.krishimitra.data.model.CropType
import com.shivar.krishimitra.data.repository.ShivarRepository
import com.shivar.krishimitra.ui.assistant.KrishiMitraScreen
import com.shivar.krishimitra.ui.components.FloatingDock
import com.shivar.krishimitra.ui.home.HomeScreen
import com.shivar.krishimitra.ui.markets.MarketsScreen
import com.shivar.krishimitra.ui.planner.PlannerScreen
import com.shivar.krishimitra.ui.schemes.SchemesAndSoilScreen
import com.shivar.krishimitra.ui.theme.LocalShivarColors
import com.shivar.krishimitra.ui.theme.ShivarMotion
import com.shivar.krishimitra.ui.theme.rememberReducedMotion
import com.shivar.krishimitra.ui.weather.WeatherScreen

enum class ShivarTab(val route: String) {
    HOME("home"),
    MARKETS("markets"),
    ASSISTANT("assistant"),
    WEATHER("weather"),
    PLANNER("planner"),
}

private data class SchemesRoute(
    val initialTab: Int = 0,
    val highlightSchemeId: String? = null,
)

@Composable
fun ShivarNavGraph(
    repo: ShivarRepository,
    lang: AppLanguage,
    onLangChange: (AppLanguage) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalShivarColors.current
    val density = LocalDensity.current
    val reducedMotion = rememberReducedMotion()
    val isImeVisible = WindowInsets.ime.getBottom(density) > 0
    var activeTab by rememberSaveable { mutableStateOf(ShivarTab.HOME) }
    var selectedMarketCrop by remember { mutableStateOf(CropType.BANANA) }
    var schemesRoute by remember { mutableStateOf<SchemesRoute?>(null) }
    var lastSchemesRoute by remember { mutableStateOf(SchemesRoute()) }
    var launchCameraOnAssistant by remember { mutableStateOf(false) }
    var pendingAssistantPrompt by remember { mutableStateOf<String?>(null) }

    if (schemesRoute != null) {
        lastSchemesRoute = schemesRoute!!
    }

    BackHandler(enabled = schemesRoute != null) {
        schemesRoute = null
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bg),
    ) {
        Crossfade(
            targetState = activeTab,
            animationSpec = tween(ShivarMotion.TabSwapMs, easing = ShivarMotion.EaseOut),
            modifier = Modifier.fillMaxSize(),
            label = "shivarTabTransition",
        ) { tab ->
            when (tab) {
                ShivarTab.HOME -> HomeScreen(
                    repo = repo,
                    lang = lang,
                    onLangChange = onLangChange,
                    onNavigateTab = { activeTab = it },
                    onSelectMarketCrop = { crop ->
                        selectedMarketCrop = crop
                        activeTab = ShivarTab.MARKETS
                    },
                    onOpenAssistant = { launchCamera ->
                        launchCameraOnAssistant = launchCamera
                        activeTab = ShivarTab.ASSISTANT
                    },
                    onOpenSchemes = { initialTab, schemeId ->
                        schemesRoute = SchemesRoute(initialTab = initialTab, highlightSchemeId = schemeId)
                    },
                )

                ShivarTab.MARKETS -> MarketsScreen(
                    repo = repo,
                    lang = lang,
                    onLangChange = onLangChange,
                    initialCrop = selectedMarketCrop,
                )

                ShivarTab.ASSISTANT -> KrishiMitraScreen(
                    repo = repo,
                    lang = lang,
                    onLangChange = onLangChange,
                    onNavigateTab = { activeTab = it },
                    onSelectMarketCrop = { crop ->
                        selectedMarketCrop = crop
                        activeTab = ShivarTab.MARKETS
                    },
                    onOpenSchemes = { initialTab, schemeId ->
                        schemesRoute = SchemesRoute(initialTab = initialTab, highlightSchemeId = schemeId)
                    },
                    initialLaunchCamera = launchCameraOnAssistant,
                    onConsumedLaunchCamera = { launchCameraOnAssistant = false },
                    initialAutoPrompt = pendingAssistantPrompt,
                    onConsumedAutoPrompt = { pendingAssistantPrompt = null },
                )

                ShivarTab.WEATHER -> WeatherScreen(
                    repo = repo,
                    lang = lang,
                    onLangChange = onLangChange,
                    onAskAssistant = { prompt ->
                        pendingAssistantPrompt = prompt
                        activeTab = ShivarTab.ASSISTANT
                    },
                )

                ShivarTab.PLANNER -> PlannerScreen(
                    repo = repo,
                    lang = lang,
                    onLangChange = onLangChange,
                    onAskAiPlan = { prompt ->
                        pendingAssistantPrompt = prompt
                        activeTab = ShivarTab.ASSISTANT
                    },
                )
            }
        }

        AnimatedVisibility(
            visible = !(activeTab == ShivarTab.ASSISTANT && isImeVisible) && schemesRoute == null,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = if (reducedMotion) {
                fadeIn(tween(ShivarMotion.FastMs, easing = ShivarMotion.EaseOut))
            } else {
                slideInVertically(tween(200, easing = ShivarMotion.EaseOut)) { it } +
                    fadeIn(tween(ShivarMotion.FastMs, easing = ShivarMotion.EaseOut))
            },
            exit = if (reducedMotion) {
                fadeOut(tween(120, easing = ShivarMotion.EaseOut))
            } else {
                slideOutVertically(tween(ShivarMotion.ExitMs, easing = ShivarMotion.EaseOut)) { it } +
                    fadeOut(tween(120, easing = ShivarMotion.EaseOut))
            },
        ) {
            FloatingDock(
                activeTab = activeTab,
                lang = lang,
                onSelectTab = { activeTab = it },
            )
        }

        AnimatedVisibility(
            visible = schemesRoute != null,
            enter = if (reducedMotion) {
                fadeIn(tween(200, easing = ShivarMotion.EaseOut))
            } else {
                slideInHorizontally(tween(ShivarMotion.RouteEnterMs, easing = ShivarMotion.EaseOut)) { it / 8 } +
                    fadeIn(tween(200, easing = ShivarMotion.EaseOut))
            },
            exit = if (reducedMotion) {
                fadeOut(tween(ShivarMotion.ExitMs, easing = ShivarMotion.EaseOut))
            } else {
                slideOutHorizontally(tween(ShivarMotion.ExitMs, easing = ShivarMotion.EaseOut)) { it / 8 } +
                    fadeOut(tween(ShivarMotion.ExitMs, easing = ShivarMotion.EaseOut))
            },
        ) {
            SchemesAndSoilScreen(
                repo = repo,
                lang = lang,
                onLangChange = onLangChange,
                onBack = { schemesRoute = null },
                initialTab = lastSchemesRoute.initialTab,
                highlightSchemeId = lastSchemesRoute.highlightSchemeId,
            )
        }
    }
}
