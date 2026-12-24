package com.shivar.krishimitra.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.shivar.krishimitra.core.i18n.AppLanguage
import com.shivar.krishimitra.data.model.CropType
import com.shivar.krishimitra.data.repository.ShivarRepository
import com.shivar.krishimitra.ui.components.FloatingDock
import com.shivar.krishimitra.ui.home.HomeScreen
import com.shivar.krishimitra.ui.markets.MarketsScreen
import com.shivar.krishimitra.ui.planner.PlannerScreen
import com.shivar.krishimitra.ui.scan.ScanScreen
import com.shivar.krishimitra.ui.schemes.SchemesAndSoilScreen
import com.shivar.krishimitra.ui.theme.LocalShivarColors
import com.shivar.krishimitra.ui.weather.WeatherScreen

enum class ShivarTab(val route: String) {
    HOME("home"),
    MARKETS("markets"),
    SCAN("scan"),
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
    var activeTab by rememberSaveable { mutableStateOf(ShivarTab.HOME) }
    var selectedMarketCrop by remember { mutableStateOf(CropType.BANANA) }
    var schemesRoute by remember { mutableStateOf<SchemesRoute?>(null) }

    BackHandler(enabled = schemesRoute != null) {
        schemesRoute = null
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bg),
    ) {
        val currentSchemesRoute = schemesRoute
        if (currentSchemesRoute != null) {
            SchemesAndSoilScreen(
                repo = repo,
                lang = lang,
                onLangChange = onLangChange,
                onBack = { schemesRoute = null },
                initialTab = currentSchemesRoute.initialTab,
                highlightSchemeId = currentSchemesRoute.highlightSchemeId,
            )
        } else {
            Crossfade(
                targetState = activeTab,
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

                    ShivarTab.SCAN -> ScanScreen(
                        repo = repo,
                        lang = lang,
                        onLangChange = onLangChange,
                        onNavigateToPlanner = { activeTab = ShivarTab.PLANNER },
                    )

                    ShivarTab.WEATHER -> WeatherScreen(
                        repo = repo,
                        lang = lang,
                        onLangChange = onLangChange,
                    )

                    ShivarTab.PLANNER -> PlannerScreen(
                        repo = repo,
                        lang = lang,
                        onLangChange = onLangChange,
                    )
                }
            }

            FloatingDock(
                activeTab = activeTab,
                lang = lang,
                onSelectTab = { activeTab = it },
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}
