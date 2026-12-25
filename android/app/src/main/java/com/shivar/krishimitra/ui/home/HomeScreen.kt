package com.shivar.krishimitra.ui.home

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shivar.krishimitra.core.auth.LocalShivarUser
import com.shivar.krishimitra.core.i18n.AppLanguage
import com.shivar.krishimitra.core.i18n.AppStrings
import com.shivar.krishimitra.core.tts.LocalShivarTts
import com.shivar.krishimitra.data.model.CropType
import com.shivar.krishimitra.data.model.FarmPlot
import com.shivar.krishimitra.data.model.MandiRecord
import com.shivar.krishimitra.data.model.MandiResponse
import com.shivar.krishimitra.data.model.PlannerCatalog
import com.shivar.krishimitra.data.model.PlannerCrop
import com.shivar.krishimitra.data.model.SortMode
import com.shivar.krishimitra.data.model.WeatherDay
import com.shivar.krishimitra.data.model.WeatherResponse
import com.shivar.krishimitra.data.model.formatCompactInr
import com.shivar.krishimitra.data.model.formatInr
import com.shivar.krishimitra.data.repository.ShivarRepository
import com.shivar.krishimitra.ui.components.AppHeader
import com.shivar.krishimitra.ui.components.PriceRangeBar
import com.shivar.krishimitra.ui.components.SectionHeader
import com.shivar.krishimitra.ui.components.ShivarCard
import com.shivar.krishimitra.ui.components.StatusPill
import com.shivar.krishimitra.ui.knowledge.AskAgronomistSheet
import com.shivar.krishimitra.ui.navigation.ShivarTab
import com.shivar.krishimitra.ui.theme.AnimatedStateIcon
import com.shivar.krishimitra.ui.theme.LexendFontFamily
import com.shivar.krishimitra.ui.theme.LocalShivarColors
import com.shivar.krishimitra.ui.theme.ShivarRadius
import com.shivar.krishimitra.ui.theme.ShivarSpace
import com.shivar.krishimitra.ui.theme.fontFamilyFor
import com.shivar.krishimitra.ui.theme.shivarPressScale
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private const val DAY_MS = 86_400_000L

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    repo: ShivarRepository,
    lang: AppLanguage,
    onLangChange: (AppLanguage) -> Unit,
    onNavigateTab: (ShivarTab) -> Unit,
    onSelectMarketCrop: (CropType) -> Unit,
    onOpenAssistant: (launchCamera: Boolean) -> Unit = { _ -> },
    onOpenSchemes: (initialTab: Int, schemeId: String?) -> Unit = { _, _ -> },
) {
    val colors = LocalShivarColors.current
    val strings = AppStrings.forLang(lang)
    val tts = LocalShivarTts.current
    val isSpeaking by (tts?.isSpeaking?.collectAsState() ?: remember { mutableStateOf(false) })
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var weatherResponse by remember { mutableStateOf<WeatherResponse?>(null) }
    var weatherLoading by remember { mutableStateOf(true) }
    var mandiByCrop by remember { mutableStateOf<Map<CropType, MandiResponse>>(emptyMap()) }
    var mandiLoading by remember { mutableStateOf(true) }
    var isRefreshing by remember { mutableStateOf(false) }
    var showAskSheet by remember { mutableStateOf(false) }
    var askSheetInitialTab by remember { mutableStateOf(0) }

    val knowledgePack by remember(repo, lang) {
        repo.observeKnowledgePack(lang)
    }.collectAsState(initial = emptyList())
    val schemes by remember(repo, lang) {
        repo.observeSchemes(lang)
    }.collectAsState(initial = emptyList())
    val soilRainfall by remember(repo, lang) {
        repo.observeSoilRainfall(lang)
    }.collectAsState(initial = null)

    val plots by remember(repo) { repo.observePlots() }.collectAsState(initial = emptyList())
    val activePlot = plots.firstOrNull()

    val activeLogs by remember(repo, activePlot?.id) {
        if (activePlot != null) repo.observeLogs(activePlot.id) else flowOf(emptyList())
    }.collectAsState(initial = emptyList())

    val activeSales by remember(repo, activePlot?.id) {
        if (activePlot != null) repo.observeSales(activePlot.id) else flowOf(emptyList())
    }.collectAsState(initial = emptyList())

    val activeTasks by remember(repo, activePlot?.id) {
        if (activePlot != null) repo.observeCustomTasks(activePlot.id) else flowOf(emptyList())
    }.collectAsState(initial = emptyList())

    suspend fun loadAll(forceRefresh: Boolean) = coroutineScope {
        if (forceRefresh) isRefreshing = true
        val weatherJob = async { repo.getWeather(lang, forceRefresh = forceRefresh) }
        val priorityCrops = buildList {
            add(CropType.BANANA)
            add(CropType.COTTON)
            add(CropType.ONION)
            add(CropType.MAIZE)
            add(CropType.BAJRA)
            add(CropType.SOYBEAN)
            activePlot?.crop?.let { add(CropType.fromWire(it.wireName)) }
        }.distinct()
        val mandiJobs = priorityCrops.map { crop ->
            async { crop to repo.getMandi(crop, SortMode.DISTANCE, forceRefresh = forceRefresh) }
        }
        val knowledgeJob = async { repo.syncKnowledgePack(lang, forceRefresh = forceRefresh) }
        val schemesJob = async { repo.syncSchemes(lang, forceRefresh = forceRefresh) }
        val soilJob = async { repo.syncSoilRainfall(lang, forceRefresh = forceRefresh) }

        val wRes = weatherJob.await()
        wRes.getOrNull()?.let { weatherResponse = it }
        weatherLoading = false

        val nextMandi = mandiByCrop.toMutableMap()
        mandiJobs.awaitAll().forEach { (crop, res) ->
            res.getOrNull()?.let { nextMandi[crop] = it }
        }
        knowledgeJob.await()
        schemesJob.await()
        soilJob.await()
        mandiByCrop = nextMandi
        mandiLoading = false
        isRefreshing = false
    }

    LaunchedEffect(lang) {
        weatherLoading = weatherResponse == null
        mandiLoading = mandiByCrop.isEmpty()
        repo.ensureDefaultPlotSeeded(lang)
        loadAll(forceRefresh = false)
    }

    val currentUser = LocalShivarUser.current
    val hour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    val baseGreeting = when {
        hour < 12 -> strings.greetingMorning
        hour < 17 -> strings.greetingAfternoon
        else -> strings.greetingEvening
    }
    val greeting = if (currentUser != null && currentUser.firstName.isNotBlank()) {
        when (lang) {
            AppLanguage.MR -> "नमस्कार, ${currentUser.firstName}"
            AppLanguage.HI -> "नमस्ते, ${currentUser.firstName}"
            AppLanguage.EN -> "$baseGreeting, ${currentUser.firstName}"
        }
    } else {
        baseGreeting
    }
    val dateLine = remember(lang) {
        val fmt = SimpleDateFormat("EEEE, d MMMM", lang.locale)
        fmt.format(Date())
    }

    val today = weatherResponse?.days?.firstOrNull()
    val hasOfflineCache = (weatherResponse?.offline == true || weatherResponse?.staleCache == true) ||
        mandiByCrop.values.any { it.offline || it.staleCache }

    val tickerRecords = remember(mandiByCrop) {
        CropType.entries.associateWith { crop ->
            nearestRecord(mandiByCrop[crop]?.records)
        }
    }

    val activePlotLiveRate = remember(activePlot?.crop, tickerRecords) {
        activePlot?.crop?.let { plotCrop ->
            tickerRecords[CropType.fromWire(plotCrop.wireName)]?.modal
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg),
    ) {
        AppHeader(
            lang = lang,
            onLangChange = onLangChange,
            title = greeting,
            subtitle = dateLine,
        )

        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = {
                scope.launch { loadAll(forceRefresh = true) }
            },
            modifier = Modifier.fillMaxSize(),
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 18.dp,
                    end = 18.dp,
                    top = 8.dp,
                    bottom = ShivarSpace.dockClearance,
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                if (hasOfflineCache) {
                    item(key = "offline_badge") {
                        OfflineCacheBanner(
                            lang = lang,
                            message = strings.offlineSaved,
                            retryLabel = strings.retry,
                            onRetry = { scope.launch { loadAll(forceRefresh = true) } },
                        )
                    }
                }

                // 1. Editorial Field Briefing Hero Card (Deep Botanical Pine)
                item(key = "weather_hero") {
                    if (weatherLoading && today == null) {
                        HomeShimmerCard(height = 172.dp, cornerRadius = ShivarRadius.hero)
                    } else {
                        FieldBriefingHeroCard(
                            today = today,
                            lang = lang,
                            isSpeaking = isSpeaking,
                            onToggleSpeak = {
                                val d = today ?: return@FieldBriefingHeroCard
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (isSpeaking) {
                                    tts?.stop()
                                } else {
                                    val cond = conditionLabel(d, strings)
                                    val sprayLine = if (d.isSpraySafe) strings.sprayOkLong else strings.sprayAvoidLong
                                    val text = "$greeting. ${strings.weatherLoc}. " +
                                        "${d.tempMax.roundToInt()} °C, $cond. $sprayLine. ${d.advisory}"
                                    tts?.speak(text, lang)
                                }
                            },
                            onClick = { onNavigateTab(ShivarTab.WEATHER) },
                        )
                    }
                }

                // 2. Unified Flagship KrishiMitra AI Companion Hero Card + Active Plot Snapshot
                item(key = "quick_actions") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        KrishiMitraHeroCard(
                            lang = lang,
                            offlineGuidesCount = knowledgePack.size,
                            onAskClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenAssistant(false)
                            },
                            onScanPhotoClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenAssistant(true)
                            },
                            onGuidesClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                askSheetInitialTab = 1
                                showAskSheet = true
                            },
                        )

                        ActivePlotSnapshotCard(
                            plot = activePlot,
                            liveModalRate = activePlotLiveRate,
                            spentInr = activeLogs.sumOf { it.costInr },
                            salesRevenueInr = activeSales.sumOf { it.totalInr },
                            soldQtl = activeSales.sumOf { it.qtlSold },
                            pendingTaskTitle = activeTasks
                                .filter { !it.done }
                                .minByOrNull { it.dueTs }
                                ?.title,
                            pendingCount = activeTasks.count { !it.done },
                            lang = lang,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onNavigateTab(ShivarTab.PLANNER)
                            },
                        )
                    }
                }

                // 3. Live Mandi Ticker Section
                item(key = "mandi_ticker_section") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeader(
                            title = strings.homeMandiSection,
                            lang = lang,
                            actionLabel = strings.seeAll,
                            onActionClick = { onNavigateTab(ShivarTab.MARKETS) },
                        )

                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            contentPadding = PaddingValues(end = 4.dp, top = 2.dp, bottom = 4.dp),
                        ) {
                            items(CropType.entries, key = { it.wireName }) { crop ->
                                val rec = tickerRecords[crop]
                                if (mandiLoading && rec == null) {
                                    HomeShimmerCard(
                                        height = 158.dp,
                                        width = 212.dp,
                                        cornerRadius = ShivarRadius.xl,
                                    )
                                } else {
                                    MandiTickerCard(
                                        crop = crop,
                                        record = rec,
                                        lang = lang,
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSelectMarketCrop(crop)
                                        },
                                    )
                                }
                            }
                        }
                    }
                }

                // 4. Dedicated Govt Schemes & Jalgaon Soil/Rainfall Section
                item(key = "schemes_soil_section") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeader(
                            title = when (lang) {
                                AppLanguage.MR -> "शासकीय योजना व जळगाव माती"
                                AppLanguage.HI -> "सरकारी योजनाएं व मिट्टी"
                                AppLanguage.EN -> "Govt Schemes & Soil"
                            },
                            lang = lang,
                            actionLabel = strings.seeAll,
                            onActionClick = { onOpenSchemes(0, null) },
                        )

                        if (schemes.isNotEmpty()) {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                contentPadding = PaddingValues(end = 4.dp, top = 2.dp, bottom = 2.dp),
                            ) {
                                items(schemes.take(5), key = { it.id }) { scheme ->
                                    ShivarCard(
                                        cornerRadius = ShivarRadius.xl,
                                        padding = 14.dp,
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onOpenSchemes(0, scheme.id)
                                        },
                                        modifier = Modifier.width(228.dp),
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(ShivarRadius.pill))
                                                        .background(colors.accentTint)
                                                        .padding(horizontal = 8.dp, vertical = 3.dp),
                                                ) {
                                                    Text(
                                                        text = scheme.benefitBadge,
                                                        color = colors.accent,
                                                        fontFamily = fontFamilyFor(lang),
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 11.sp,
                                                        style = TextStyle(fontFeatureSettings = "tnum"),
                                                        maxLines = 1,
                                                    )
                                                }
                                            }
                                            Text(
                                                text = scheme.name,
                                                color = colors.text,
                                                fontFamily = fontFamilyFor(lang),
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp,
                                                lineHeight = 19.sp,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = scheme.deadline,
                                                color = colors.textMuted,
                                                fontFamily = fontFamilyFor(lang),
                                                fontSize = 11.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Chalisgaon Soil & Rainfall Summary Entry Card
                        ShivarCard(
                            cornerRadius = ShivarRadius.xl,
                            padding = 15.dp,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenSchemes(1, null)
                            },
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(RoundedCornerShape(ShivarRadius.input))
                                        .background(colors.obsidian),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Layers,
                                        contentDescription = null,
                                        tint = colors.dockActiveDot,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = when (lang) {
                                            AppLanguage.MR -> "चाळीसगाव माती व पाऊस प्रोफाइल"
                                            AppLanguage.HI -> "चालीसगांव मिट्टी व वर्षा प्रोफ़ाइल"
                                            AppLanguage.EN -> "Chalisgaon Soil & Rainfall"
                                        },
                                        color = colors.text,
                                        fontFamily = fontFamilyFor(lang),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                    )
                                    val subText = soilRainfall?.let { sr ->
                                        val mText = sr.soilMoisturePct?.let { "${it.roundToInt()}%" } ?: "—"
                                        "pH ${sr.soil.phRange} · ${sr.rain30dMm.roundToInt()} mm (30d) · $mText"
                                    } ?: when (lang) {
                                        AppLanguage.MR -> "काळी कसदार माती · pH 7.4–8.2 · IMD"
                                        AppLanguage.HI -> "काली मिट्टी · pH 7.4–8.2 · IMD"
                                        AppLanguage.EN -> "Black Vertisol · pH 7.4–8.2 · IMD"
                                    }
                                    Text(
                                        text = subText,
                                        color = colors.textMuted,
                                        fontFamily = fontFamilyFor(lang),
                                        fontSize = 12.sp,
                                        style = TextStyle(fontFeatureSettings = "tnum"),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.AccountBalance,
                                    contentDescription = null,
                                    tint = colors.accent,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAskSheet) {
        AskAgronomistSheet(
            repo = repo,
            lang = lang,
            initialTab = askSheetInitialTab,
            onDismiss = { showAskSheet = false },
        )
    }
}

@Composable
private fun KrishiMitraHeroCard(
    lang: AppLanguage,
    offlineGuidesCount: Int,
    onAskClick: () -> Unit,
    onScanPhotoClick: () -> Unit,
    onGuidesClick: () -> Unit,
) {
    val colors = LocalShivarColors.current
    val title = when (lang) {
        AppLanguage.MR -> "कृषी मित्र AI सल्लागार"
        AppLanguage.HI -> "कृषि मित्र AI सलाहकार"
        AppLanguage.EN -> "KrishiMitra AI Companion"
    }
    val sub = when (lang) {
        AppLanguage.MR -> "रोग तपासणी · बाजारभाव · हवामान · योजना · तुमचे प्लॉट्स — एकाच ठिकाणी"
        AppLanguage.HI -> "रोग जांच · मंडी भाव · मौसम · योजनाएं · आपके प्लॉट — एक ही जगह"
        AppLanguage.EN -> "Plant diagnosis · Live rates · Weather · Schemes · Your plots"
    }
    val askLabel = when (lang) {
        AppLanguage.MR -> "विचारा / बोला"
        AppLanguage.HI -> "पूछें / बोलें"
        AppLanguage.EN -> "Ask / Voice"
    }
    val scanLabel = when (lang) {
        AppLanguage.MR -> "फोटो तपासा"
        AppLanguage.HI -> "फोटो जांचें"
        AppLanguage.EN -> "Scan Photo"
    }
    val guidesLabel = when (lang) {
        AppLanguage.MR -> if (offlineGuidesCount > 0) "मार्गदर्शिका ($offlineGuidesCount)" else "मार्गदर्शिका"
        AppLanguage.HI -> if (offlineGuidesCount > 0) "गाइड ($offlineGuidesCount)" else "गाइड"
        AppLanguage.EN -> if (offlineGuidesCount > 0) "Guides ($offlineGuidesCount)" else "Guides"
    }

    val interaction = remember { MutableInteractionSource() }
    val heroShape = RoundedCornerShape(ShivarRadius.hero)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shivarPressScale(enabled = true, interactionSource = interaction)
            .shadow(
                elevation = 4.dp,
                shape = heroShape,
                ambientColor = colors.obsidian.copy(alpha = 0.16f),
                spotColor = colors.obsidian.copy(alpha = 0.16f),
            )
            .clip(heroShape)
            .background(colors.obsidian)
            .border(1.dp, colors.obsidianBorder, heroShape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onAskClick,
            )
            .padding(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(13.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.brightAccent),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = colors.onBrightAccent,
                        modifier = Modifier.size(25.dp),
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = title,
                        color = colors.obsidianText,
                        fontFamily = fontFamilyFor(lang),
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.5.sp,
                        lineHeight = 22.sp,
                    )
                    Text(
                        text = sub,
                        color = colors.obsidianMuted,
                        fontFamily = fontFamilyFor(lang),
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        maxLines = 2,
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = colors.brightAccent,
                    modifier = Modifier.size(20.dp),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                HeroActionChip(
                    icon = Icons.Rounded.AutoAwesome,
                    label = askLabel,
                    lang = lang,
                    isPrimary = true,
                    onClick = onAskClick,
                    modifier = Modifier.weight(1f),
                )
                HeroActionChip(
                    icon = Icons.Rounded.CameraAlt,
                    label = scanLabel,
                    lang = lang,
                    isPrimary = false,
                    onClick = onScanPhotoClick,
                    modifier = Modifier.weight(1f),
                )
                HeroActionChip(
                    icon = Icons.AutoMirrored.Rounded.MenuBook,
                    label = guidesLabel,
                    lang = lang,
                    isPrimary = false,
                    onClick = onGuidesClick,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun HeroActionChip(
    icon: ImageVector,
    label: String,
    lang: AppLanguage,
    isPrimary: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalShivarColors.current
    Surface(
        modifier = modifier
            .heightIn(min = 40.dp)
            .clip(RoundedCornerShape(ShivarRadius.pill))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(ShivarRadius.pill),
        color = if (isPrimary) colors.brightAccent else Color.White.copy(alpha = 0.12f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isPrimary) colors.onBrightAccent else Color.White,
                modifier = Modifier.size(14.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                color = if (isPrimary) colors.onBrightAccent else Color.White,
                fontFamily = fontFamilyFor(lang),
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun OfflineCacheBanner(
    lang: AppLanguage,
    message: String,
    retryLabel: String,
    onRetry: () -> Unit,
) {
    val colors = LocalShivarColors.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(ShivarRadius.input),
        color = colors.warnBg,
        border = BorderStroke(1.dp, colors.warn.copy(alpha = 0.28f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.CloudOff,
                contentDescription = null,
                tint = colors.warn,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = message,
                color = colors.warn,
                fontFamily = fontFamilyFor(lang),
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
                modifier = Modifier.weight(1f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(ShivarRadius.pill))
                    .clickable(onClick = onRetry)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            ) {
                Text(
                    text = retryLabel,
                    color = colors.warn,
                    fontFamily = fontFamilyFor(lang),
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                )
            }
        }
    }
}

@Composable
private fun FieldBriefingHeroCard(
    today: WeatherDay?,
    lang: AppLanguage,
    isSpeaking: Boolean,
    onToggleSpeak: () -> Unit,
    onClick: () -> Unit,
) {
    val colors = LocalShivarColors.current
    val strings = AppStrings.forLang(lang)
    val shape = RoundedCornerShape(ShivarRadius.hero)

    val gradient = Brush.verticalGradient(
        colors = listOf(colors.obsidianSoft, colors.obsidian),
    )

    val (sprayDotColor, sprayPillBg, sprayPillTextColor) = when (today?.sprayStatus) {
        "rain" -> Triple(Color(0xFFF87171), Color(0x33DC2626), Color(0xFFFECACA))
        "wind" -> Triple(Color(0xFFFBBF24), Color(0x33D97706), Color(0xFFFDE68A))
        else -> Triple(colors.brightAccent, Color(0x2E9FE870), Color(0xFFECFCE2))
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 14.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.24f),
                spotColor = Color.Black.copy(alpha = 0.24f),
            )
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, colors.obsidianBorder),
    ) {
        Column(
            modifier = Modifier
                .background(gradient)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = if (today != null) "${today.tempMax.roundToInt()}°" else "—",
                        style = TextStyle(
                            fontFamily = LexendFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 48.sp,
                            lineHeight = 52.sp,
                            letterSpacing = (-1.5).sp,
                            fontFeatureSettings = "tnum",
                        ),
                        color = colors.obsidianText,
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = if (today != null) conditionLabel(today, strings) else strings.weatherClear,
                            color = colors.obsidianText,
                            fontFamily = fontFamilyFor(lang),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (today != null) {
                            Text(
                                text = "${today.tempMin.roundToInt()}° / ${today.tempMax.roundToInt()}°C · ${strings.origin}",
                                style = TextStyle(
                                    fontFamily = LexendFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 12.5.sp,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = colors.obsidianMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (today != null) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.12f))
                                .clickable(onClick = onToggleSpeak),
                            contentAlignment = Alignment.Center,
                        ) {
                            AnimatedStateIcon(targetState = isSpeaking, label = "homeSpeakIcon") { speaking ->
                                Icon(
                                    imageVector = if (speaking) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = if (speaking) strings.stopReading else strings.readAloud,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                    Icon(
                        imageVector = weatherIconFor(today?.weatherCode ?: 0),
                        contentDescription = null,
                        tint = if (today?.isSpraySafe != false) Color(0xFFFCD34D) else Color(0xFFFBBF24),
                        modifier = Modifier.size(36.dp),
                    )
                }
            }

            HorizontalDivider(color = colors.obsidianBorder, thickness = 1.dp)

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .clip(RoundedCornerShape(ShivarRadius.pill))
                        .background(sprayPillBg)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(sprayDotColor),
                    )
                    Text(
                        text = if (today?.isSpraySafe != false) strings.sprayOkLong else strings.sprayAvoidLong,
                        color = sprayPillTextColor,
                        fontFamily = fontFamilyFor(lang),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (today != null) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WaterDrop,
                            contentDescription = null,
                            tint = colors.obsidianMuted,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = "${today.rainProbPct}%",
                            style = TextStyle(
                                fontFamily = LexendFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                fontFeatureSettings = "tnum",
                            ),
                            color = colors.obsidianMuted,
                        )
                        Icon(
                            imageVector = Icons.Rounded.Air,
                            contentDescription = null,
                            tint = colors.obsidianMuted,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = "${today.windMaxKmh.roundToInt()} km/h",
                            style = TextStyle(
                                fontFamily = LexendFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                fontFeatureSettings = "tnum",
                            ),
                            color = colors.obsidianMuted,
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = colors.obsidianMuted,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ScanQuickActionCard(
    lang: AppLanguage,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    val colors = LocalShivarColors.current
    val shape = RoundedCornerShape(ShivarRadius.xl)
    val gradient = Brush.horizontalGradient(
        colors = listOf(colors.accent, colors.accentDark),
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 10.dp,
                shape = shape,
                ambientColor = colors.accent.copy(alpha = 0.25f),
                spotColor = colors.accent.copy(alpha = 0.25f),
            )
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
    ) {
        Row(
            modifier = Modifier
                .background(gradient)
                .heightIn(min = 84.dp)
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(ShivarRadius.card))
                    .background(Color.White.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.DocumentScanner,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(26.dp),
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = title,
                    color = Color.White,
                    fontFamily = fontFamilyFor(lang),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp,
                    lineHeight = 22.sp,
                    letterSpacing = (-0.3).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    color = Color.White.copy(alpha = 0.90f),
                    fontFamily = fontFamilyFor(lang),
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.5.sp,
                    lineHeight = 17.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(Color.White),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(19.dp),
                )
            }
        }
    }
}

@Composable
private fun ActivePlotSnapshotCard(
    plot: FarmPlot?,
    liveModalRate: Double?,
    spentInr: Double,
    salesRevenueInr: Double,
    soldQtl: Double,
    pendingTaskTitle: String?,
    pendingCount: Int,
    lang: AppLanguage,
    onClick: () -> Unit,
) {
    val colors = LocalShivarColors.current
    val strings = AppStrings.forLang(lang)

    ShivarCard(
        cornerRadius = ShivarRadius.xl,
        onClick = onClick,
        padding = 16.dp,
    ) {
        if (plot == null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(ShivarRadius.input))
                        .background(colors.accentTint),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = strings.plannerEmptyTitle,
                        color = colors.text,
                        fontFamily = fontFamilyFor(lang),
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = strings.homeStartPlotSub,
                        color = colors.textMuted,
                        fontFamily = fontFamilyFor(lang),
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.5.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(colors.obsidian),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            return@ShivarCard
        }

        val stages = remember(plot.crop) { PlannerCatalog.stagesFor(plot.crop) }
        val totalDays = stages.lastOrNull()?.toDay ?: 120
        val plotAge = max(0, ((System.currentTimeMillis() - plot.sowingTs) / DAY_MS).toInt())
        val currentStage = stages.firstOrNull { plotAge in it.fromDay..it.toDay }
            ?: stages.lastOrNull()
        val progress = (plotAge.toFloat() / max(1, totalDays)).coerceIn(0.06f, 1f)
        val stageCount = max(1, stages.size)
        val filledStages = (progress * stageCount).roundToInt().coerceIn(1, stageCount)

        val estYieldQtl = (PlannerCatalog.estYieldQtlPerAcre[plot.crop] ?: 0.0) * plot.acres
        val estRevenue = liveModalRate?.takeIf { it > 0 }?.let { it * estYieldQtl }
        val displayRev = if (salesRevenueInr > 0) salesRevenueInr else estRevenue
        val netProfit = displayRev?.let { it - spentInr }

        Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(ShivarRadius.input))
                        .background(colors.positiveSoft),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Eco,
                        contentDescription = null,
                        tint = colors.positive,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = plot.name,
                        color = colors.text,
                        fontFamily = fontFamilyFor(lang),
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${strings.plannerCropLabel(plot.crop)} · ${formatAcres(plot.acres)} ${strings.acresUnit} · $plotAge/${totalDays}d",
                        style = TextStyle(
                            fontFamily = fontFamilyFor(lang),
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                            fontFeatureSettings = "tnum",
                        ),
                        color = colors.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = colors.textMuted,
                    modifier = Modifier.size(20.dp),
                )
            }

            // Stage progress segments
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                repeat(stageCount) { idx ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(if (idx < filledStages) colors.positive else colors.surfaceSubtle),
                    )
                }
            }

            // Stage / Next Task + Net Profit preview row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    val stageText = currentStage?.title?.get(lang) ?: strings.todayTask
                    Text(
                        text = pendingTaskTitle ?: stageText,
                        color = colors.text,
                        fontFamily = fontFamilyFor(lang),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val metaLabel = if (pendingCount > 0) {
                        "$pendingCount ${strings.pendingTasksShort}"
                    } else if (soldQtl > 0) {
                        "${strings.soldLabel}: ${formatAcres(soldQtl)} ${strings.qtl}"
                    } else {
                        "${strings.todayTask}: $stageText"
                    }
                    Text(
                        text = metaLabel,
                        color = colors.textMuted,
                        fontFamily = fontFamilyFor(lang),
                        fontWeight = FontWeight.Medium,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                if (netProfit != null) {
                    val isPos = netProfit >= 0
                    val profitPrefix = if (isPos) "+" else ""
                    Surface(
                        shape = RoundedCornerShape(ShivarRadius.input),
                        color = if (isPos) colors.positiveBg else colors.negBg,
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.End,
                        ) {
                            Text(
                                text = strings.estNetProfit,
                                color = if (isPos) colors.positive else colors.neg,
                                fontFamily = fontFamilyFor(lang),
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 10.sp,
                                maxLines = 1,
                            )
                            Text(
                                text = "$profitPrefix${formatCompactInr(netProfit)}",
                                style = TextStyle(
                                    fontFamily = LexendFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = if (isPos) colors.positive else colors.neg,
                            )
                        }
                    }
                } else if (spentInr > 0) {
                    StatusPill(
                        label = "${strings.totalSpent}: ${formatCompactInr(spentInr)}",
                        textColor = colors.text,
                        backgroundColor = colors.surfaceSubtle,
                        lang = lang,
                    )
                }
            }
        }
    }
}

@Composable
private fun MandiTickerCard(
    crop: CropType,
    record: MandiRecord?,
    lang: AppLanguage,
    onClick: () -> Unit,
) {
    val colors = LocalShivarColors.current
    val strings = AppStrings.forLang(lang)
    val shape = RoundedCornerShape(ShivarRadius.xl)
    val shadowAlpha = if (colors.isDark) 0.36f else 0.06f

    Surface(
        modifier = Modifier
            .width(214.dp)
            .shadow(
                elevation = 6.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = shadowAlpha),
                spotColor = Color.Black.copy(alpha = shadowAlpha),
            )
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = colors.surface,
        border = BorderStroke(1.dp, colors.border),
    ) {
        Column(
            modifier = Modifier.padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(ShivarRadius.pill))
                        .background(colors.accentTint)
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = strings.cropLabel(crop),
                        color = colors.accent,
                        fontFamily = fontFamilyFor(lang),
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp,
                        maxLines = 1,
                    )
                }
                record?.distanceKm?.let { dist ->
                    Text(
                        text = "${dist.roundToInt()} km",
                        style = TextStyle(
                            fontFamily = LexendFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.5.sp,
                            fontFeatureSettings = "tnum",
                        ),
                        color = colors.textMuted,
                    )
                }
            }

            Text(
                text = record?.localizedMarket(lang) ?: "—",
                color = colors.textMuted,
                fontFamily = fontFamilyFor(lang),
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        text = if (record != null) formatInr(record.modal) else "—",
                        style = TextStyle(
                            fontFamily = LexendFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 22.sp,
                            lineHeight = 26.sp,
                            letterSpacing = (-0.5).sp,
                            fontFeatureSettings = "tnum",
                        ),
                        color = colors.text,
                    )
                    Text(
                        text = "/qtl",
                        style = TextStyle(
                            fontFamily = LexendFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 10.5.sp,
                        ),
                        color = colors.textMuted,
                    )
                }

                val tr = record?.trendPct
                if (tr != null) {
                    val trPos = tr > 0
                    val trNeg = tr < 0
                    val bg = when {
                        trNeg -> colors.negBg
                        trPos -> colors.positiveBg
                        else -> colors.surfaceSubtle
                    }
                    val fg = when {
                        trNeg -> colors.neg
                        trPos -> colors.positive
                        else -> colors.textMuted
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(ShivarRadius.pill))
                            .background(bg)
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    ) {
                        Text(
                            text = formatTrend(tr),
                            style = TextStyle(
                                fontFamily = LexendFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                fontFeatureSettings = "tnum",
                            ),
                            color = fg,
                        )
                    }
                }
            }

            if (record != null) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    PriceRangeBar(
                        min = record.min,
                        max = record.max,
                        modal = record.modal,
                        tintColor = if ((record.trendPct ?: 0.0) > 0) colors.positive else colors.accent,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = formatInr(record.min),
                            style = TextStyle(
                                fontFamily = LexendFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 10.5.sp,
                                fontFeatureSettings = "tnum",
                            ),
                            color = colors.textMuted,
                        )
                        Text(
                            text = "₹${(record.modal / 100.0).roundToInt()}/kg",
                            style = TextStyle(
                                fontFamily = LexendFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 10.5.sp,
                                fontFeatureSettings = "tnum",
                            ),
                            color = colors.textMuted,
                        )
                        Text(
                            text = formatInr(record.max),
                            style = TextStyle(
                                fontFamily = LexendFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 10.5.sp,
                                fontFeatureSettings = "tnum",
                            ),
                            color = colors.textMuted,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeShimmerCard(
    height: Dp,
    width: Dp? = null,
    cornerRadius: Dp = ShivarRadius.card,
) {
    val colors = LocalShivarColors.current
    val transition = rememberInfiniteTransition(label = "homeShimmer")
    val alpha by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.90f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "homeShimmerAlpha",
    )
    Box(
        modifier = Modifier
            .then(if (width != null) Modifier.width(width) else Modifier.fillMaxWidth())
            .height(height)
            .clip(RoundedCornerShape(cornerRadius))
            .background(colors.surfaceSubtle.copy(alpha = alpha)),
    )
}

private fun nearestRecord(records: List<MandiRecord>?): MandiRecord? {
    if (records.isNullOrEmpty()) return null
    val fresh = records.filter { !it.stale && it.distanceKm != null }
    val pool = fresh.ifEmpty { records }
    return pool.minWithOrNull(
        compareBy(
            { it.distanceKm ?: 9999.0 },
            { -it.modal },
        ),
    )
}

private fun conditionLabel(day: WeatherDay, strings: com.shivar.krishimitra.core.i18n.ShivarStrings): String = when {
    day.rainProbPct >= 50 || day.weatherCode >= 51 -> strings.weatherRain
    day.tempMax >= 37.0 -> strings.weatherHot
    day.weatherCode >= 2 -> strings.weatherCloudy
    else -> strings.weatherClear
}

private fun weatherIconFor(code: Int): ImageVector = when {
    code >= 95 -> Icons.Rounded.Thunderstorm
    code >= 61 -> Icons.Rounded.WaterDrop
    code >= 51 -> Icons.Rounded.Grain
    code >= 2 -> Icons.Rounded.Cloud
    else -> Icons.Rounded.WbSunny
}

private fun formatTrend(value: Double): String {
    val rounded = if (abs(value - value.roundToInt()) < 0.05) {
        value.roundToInt().toString()
    } else {
        String.format(Locale.US, "%.1f", value)
    }
    return if (value > 0) "+$rounded%" else "$rounded%"
}

private fun formatAcres(value: Double): String {
    val rounded = value.roundToInt()
    return if (abs(value - rounded) < 0.05) rounded.toString() else String.format(Locale.US, "%.1f", value)
}
