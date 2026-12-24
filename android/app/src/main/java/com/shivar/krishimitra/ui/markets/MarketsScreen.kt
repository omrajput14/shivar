package com.shivar.krishimitra.ui.markets

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shivar.krishimitra.core.i18n.AppLanguage
import com.shivar.krishimitra.core.i18n.AppStrings
import com.shivar.krishimitra.core.tts.LocalShivarTts
import com.shivar.krishimitra.core.voice.VoiceMicButton
import com.shivar.krishimitra.core.voice.rememberVoiceInputLauncher
import com.shivar.krishimitra.data.model.CropType
import com.shivar.krishimitra.data.model.MandiRecord
import com.shivar.krishimitra.data.model.MandiResponse
import com.shivar.krishimitra.data.model.PriceAlert
import com.shivar.krishimitra.data.model.SortMode
import com.shivar.krishimitra.data.model.formatInr
import com.shivar.krishimitra.data.repository.ShivarRepository
import com.shivar.krishimitra.ui.components.ActionChip
import com.shivar.krishimitra.ui.components.AppHeader
import com.shivar.krishimitra.ui.components.MiniSparkline
import com.shivar.krishimitra.ui.components.PriceRangeBar
import com.shivar.krishimitra.ui.components.ShivarCard
import com.shivar.krishimitra.ui.theme.LexendFontFamily
import com.shivar.krishimitra.ui.theme.LocalShivarColors
import com.shivar.krishimitra.ui.theme.ShivarRadius
import com.shivar.krishimitra.ui.theme.ShivarSpace
import com.shivar.krishimitra.ui.theme.fontFamilyFor
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

private sealed interface MarketListRow {
    val id: String

    data class GroupHeader(
        override val id: String,
        val title: String,
        val count: Int,
    ) : MarketListRow

    data class Item(
        override val id: String,
        val record: MandiRecord,
    ) : MarketListRow
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MarketsScreen(
    repo: ShivarRepository,
    lang: AppLanguage,
    onLangChange: (AppLanguage) -> Unit,
    initialCrop: CropType = CropType.BANANA,
) {
    val colors = LocalShivarColors.current
    val strings = AppStrings.forLang(lang)
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val haptics = LocalHapticFeedback.current
    val tts = LocalShivarTts.current
    val isSpeaking by (tts?.isSpeaking?.collectAsState() ?: remember { mutableStateOf(false) })
    val scope = rememberCoroutineScope()

    var activeCrop by remember { mutableStateOf(initialCrop) }
    var sortMode by remember { mutableStateOf(SortMode.DISTANCE) }
    var regionFilter by remember { mutableStateOf(RegionalFilter.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var response by remember { mutableStateOf<MandiResponse?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var isRefreshing by remember { mutableStateOf(false) }
    var hasError by remember { mutableStateOf(false) }
    var selectedRecord by remember { mutableStateOf<MandiRecord?>(null) }
    var showAlertsSheet by remember { mutableStateOf(false) }

    val priceAlerts by repo.observePriceAlerts().collectAsState(initial = emptyList())
    val activeAlertCount = priceAlerts.count { it.enabled }
    val hasRecentTrigger = remember(priceAlerts) {
        val cutoff = System.currentTimeMillis() - 24L * 3600_000L
        priceAlerts.any { (it.lastTriggeredAt ?: 0L) >= cutoff }
    }

    val startVoiceSearch = rememberVoiceInputLauncher(
        lang = lang,
        prompt = strings.searchPh,
    ) { spoken ->
        searchQuery = spoken
    }

    LaunchedEffect(initialCrop) {
        activeCrop = initialCrop
    }

    suspend fun loadMandi(crop: CropType, sort: SortMode, forceRefresh: Boolean) {
        if (forceRefresh) isRefreshing = true else if (response?.crop != crop.wireName) isLoading = true
        hasError = false
        val result = repo.getMandi(crop, sort, forceRefresh = forceRefresh)
        result.onSuccess { data ->
            response = data
            hasError = false
            if (!data.offline) {
                repo.checkAndNotifyPriceAlerts(crop, data.records, lang)
            }
        }.onFailure {
            if (response?.crop != crop.wireName) {
                response = null
            }
            hasError = true
        }
        isLoading = false
        isRefreshing = false
    }

    LaunchedEffect(activeCrop, sortMode) {
        regionFilter = if (response?.crop == activeCrop.wireName) regionFilter else RegionalFilter.ALL
        loadMandi(activeCrop, sortMode, forceRefresh = false)
    }

    val allRecords = response?.records.orEmpty()

    val (listRows, filteredCount, featuredRecord) = remember(
        allRecords,
        searchQuery,
        regionFilter,
        sortMode,
        lang,
        strings.variety,
    ) {
        val filtered = allRecords.filter { rec ->
            matchesRegionalFilter(rec, regionFilter) && matchesSearchQuery(rec, searchQuery)
        }

        val comparator = if (sortMode == SortMode.DISTANCE) {
            compareBy<MandiRecord>(
                { it.distanceKm ?: 99999.0 },
                { it.stale },
                { -it.modal },
            )
        } else {
            compareBy<MandiRecord>(
                { it.stale },
                { -it.modal },
            )
        }

        val rows = mutableListOf<MarketListRow>()
        if (sortMode == SortMode.DISTANCE) {
            filtered.sortedWith(comparator).forEachIndexed { idx, rec ->
                rows.add(
                    MarketListRow.Item(
                        id = "${rec.state}-${rec.market}-${rec.variety}-$idx",
                        record = rec,
                    ),
                )
            }
        } else {
            val grouped = filtered.groupBy { it.varietyKey.ifBlank { "Other" } }
            grouped.values.sortedByDescending { it.size }.forEach { group ->
                val sorted = group.sortedWith(comparator)
                val first = sorted.first()
                rows.add(
                    MarketListRow.GroupHeader(
                        id = "hdr-${first.varietyKey.ifBlank { "other" }}",
                        title = "${strings.variety}: ${first.localizedVariety(lang)}",
                        count = sorted.size,
                    ),
                )
                sorted.forEachIndexed { idx, rec ->
                    rows.add(
                        MarketListRow.Item(
                            id = "${rec.state}-${rec.market}-${rec.variety}-${first.varietyKey}-$idx",
                            record = rec,
                        ),
                    )
                }
            }
        }

        val hero = if (sortMode == SortMode.DISTANCE) {
            allRecords
                .filter { !it.stale && it.distanceKm != null }
                .minWithOrNull(
                    compareBy(
                        { if ((it.arrival ?: 100.0) >= 50.0) 0 else 1 },
                        { it.distanceKm ?: 9999.0 },
                        { -it.modal },
                    ),
                ) ?: allRecords.firstOrNull()
        } else {
            allRecords
                .filter { !it.stale }
                .maxByOrNull { it.modal } ?: allRecords.maxByOrNull { it.modal }
        }

        Triple(rows, filtered.size, hero)
    }

    val indianFmt = remember { NumberFormat.getIntegerInstance(Locale("en", "IN")) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg),
    ) {
        AppHeader(
            lang = lang,
            onLangChange = onLangChange,
            title = strings.tabMarkets,
            rightAction = {
                AlertsBellPill(
                    count = activeAlertCount,
                    hasRecentTrigger = hasRecentTrigger,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        showAlertsSheet = true
                    },
                )
            },
            bottomContent = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AnimatedCropSegmentedSwitcher(
                        selectedCrop = activeCrop,
                        lang = lang,
                        onSelect = { crop ->
                            if (crop != activeCrop) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                activeCrop = crop
                                regionFilter = RegionalFilter.ALL
                            }
                        },
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        MarketSearchBar(
                            query = searchQuery,
                            placeholder = strings.searchPh,
                            clearLabel = strings.clearSearch,
                            lang = lang,
                            onQueryChange = { searchQuery = it },
                            onVoiceClick = startVoiceSearch,
                            onSearch = { focusManager.clearFocus() },
                            modifier = Modifier.weight(1f),
                        )

                        SortTogglePill(
                            sortMode = sortMode,
                            lang = lang,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                sortMode = if (sortMode == SortMode.DISTANCE) SortMode.PRICE else SortMode.DISTANCE
                            },
                        )
                    }
                }
            },
        )

        if (isLoading && allRecords.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                MarketShimmerCard(height = 178.dp, cornerRadius = ShivarRadius.hero)
                MarketShimmerCard(height = 112.dp, cornerRadius = ShivarRadius.card)
                MarketShimmerCard(height = 112.dp, cornerRadius = ShivarRadius.card)
                MarketShimmerCard(height = 112.dp, cornerRadius = ShivarRadius.card)
            }
        } else if (hasError && allRecords.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp, vertical = 24.dp),
                contentAlignment = Alignment.TopCenter,
            ) {
                ShivarCard(cornerRadius = ShivarRadius.xl, padding = 24.dp) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CloudOff,
                            contentDescription = null,
                            tint = colors.textMuted,
                            modifier = Modifier.size(38.dp),
                        )
                        Text(
                            text = strings.networkError,
                            color = colors.text,
                            fontFamily = fontFamilyFor(lang),
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.5.sp,
                            textAlign = TextAlign.Center,
                        )
                        Surface(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(ShivarRadius.pill))
                                .clickable {
                                    scope.launch { loadMandi(activeCrop, sortMode, forceRefresh = true) }
                                },
                            shape = RoundedCornerShape(ShivarRadius.pill),
                            color = colors.accent,
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = strings.retry,
                                    color = colors.onAccent,
                                    fontFamily = fontFamilyFor(lang),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                )
                            }
                        }
                    }
                }
            }
        } else {
            PullToRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = {
                    scope.launch { loadMandi(activeCrop, sortMode, forceRefresh = true) }
                },
                modifier = Modifier.fillMaxSize(),
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 18.dp,
                        end = 18.dp,
                        top = 6.dp,
                        bottom = ShivarSpace.dockClearance,
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Regional filter chips + count pill
                    item(key = "region_filters") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            LazyRow(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                items(RegionalFilter.entries) { filter ->
                                    ActionChip(
                                        label = filter.label(lang),
                                        selected = filter == regionFilter,
                                        lang = lang,
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            regionFilter = if (regionFilter == filter && filter != RegionalFilter.ALL) {
                                                RegionalFilter.ALL
                                            } else {
                                                filter
                                            }
                                        },
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(ShivarRadius.pill))
                                    .background(colors.surfaceSubtle)
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                            ) {
                                Text(
                                    text = filteredCount.toString(),
                                    style = TextStyle(
                                        fontFamily = LexendFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = colors.textMuted,
                                )
                            }
                        }
                    }

                    // Offline cache banner with cached timestamp
                    if (response?.offline == true || response?.staleCache == true) {
                        item(key = "offline_banner") {
                            val cachedTime = formatCachedTimestamp(response?.fetchedAt, lang)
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
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = strings.offlineSaved,
                                            color = colors.warn,
                                            fontFamily = fontFamilyFor(lang),
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.sp,
                                        )
                                        if (cachedTime != null) {
                                            Text(
                                                text = "${strings.updated}: $cachedTime",
                                                color = colors.warn.copy(alpha = 0.85f),
                                                fontFamily = fontFamilyFor(lang),
                                                fontWeight = FontWeight.Normal,
                                                fontSize = 11.sp,
                                                style = TextStyle(fontFeatureSettings = "tnum"),
                                            )
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(ShivarRadius.pill))
                                            .clickable {
                                                scope.launch { loadMandi(activeCrop, sortMode, forceRefresh = true) }
                                            }
                                            .padding(horizontal = 8.dp, vertical = 4.dp),
                                    ) {
                                        Text(
                                            text = strings.retry,
                                            color = colors.warn,
                                            fontFamily = fontFamilyFor(lang),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Deep Botanical Pine Featured Hero Card
                    if (featuredRecord != null && searchQuery.isBlank() && regionFilter == RegionalFilter.ALL) {
                        item(key = "featured_hero") {
                            val topLabel = if (sortMode == SortMode.DISTANCE) {
                                strings.bestNearby
                            } else {
                                strings.sortPrice
                            }
                            BestMarketHeroCard(
                                record = featuredRecord,
                                eyebrow = topLabel,
                                lang = lang,
                                isSpeaking = isSpeaking,
                                indianFmt = indianFmt,
                                onShare = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    shareMarketToWhatsApp(
                                        context,
                                        formatMarketShareMessage(featuredRecord, activeCrop, lang),
                                    )
                                },
                                onOpenMaps = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    openMarketInMaps(context, featuredRecord, lang)
                                },
                                onToggleSpeak = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    if (isSpeaking) {
                                        tts?.stop()
                                    } else {
                                        tts?.speak(formatMarketVoiceText(featuredRecord, activeCrop, lang), lang)
                                    }
                                },
                                onClick = { selectedRecord = featuredRecord },
                            )
                        }
                    }

                    // Empty search/filter state
                    if (listRows.isEmpty()) {
                        item(key = "empty_state") {
                            ShivarCard(
                                cornerRadius = ShivarRadius.xl,
                                padding = 26.dp,
                                modifier = Modifier.padding(top = 8.dp),
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Search,
                                        contentDescription = null,
                                        tint = colors.textMuted,
                                        modifier = Modifier.size(36.dp),
                                    )
                                    Text(
                                        text = strings.emptyTitle,
                                        color = colors.text,
                                        fontFamily = fontFamilyFor(lang),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp,
                                        textAlign = TextAlign.Center,
                                    )
                                    Text(
                                        text = strings.emptyDesc,
                                        color = colors.textMuted,
                                        fontFamily = fontFamilyFor(lang),
                                        fontWeight = FontWeight.Normal,
                                        fontSize = 13.sp,
                                        textAlign = TextAlign.Center,
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Surface(
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(ShivarRadius.pill))
                                            .clickable {
                                                searchQuery = ""
                                                regionFilter = RegionalFilter.ALL
                                            },
                                        shape = RoundedCornerShape(ShivarRadius.pill),
                                        color = colors.accent,
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = strings.clearFilter,
                                                color = colors.onAccent,
                                                fontFamily = fontFamilyFor(lang),
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.5.sp,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        items(listRows, key = { it.id }) { row ->
                            when (row) {
                                is MarketListRow.GroupHeader -> {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 6.dp, bottom = 2.dp, start = 2.dp, end = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = row.title,
                                            color = colors.text,
                                            fontFamily = fontFamilyFor(lang),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(ShivarRadius.pill))
                                                .background(colors.surfaceSubtle)
                                                .padding(horizontal = 8.dp, vertical = 2.dp),
                                        ) {
                                            Text(
                                                text = row.count.toString(),
                                                style = TextStyle(
                                                    fontFamily = LexendFontFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.5.sp,
                                                    fontFeatureSettings = "tnum",
                                                ),
                                                color = colors.textMuted,
                                            )
                                        }
                                    }
                                }

                                is MarketListRow.Item -> {
                                    MandiLedgerCard(
                                        record = row.record,
                                        lang = lang,
                                        indianFmt = indianFmt,
                                        onClick = { selectedRecord = row.record },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    selectedRecord?.let { rec ->
        val recMarketKey = rec.marketEn.ifBlank { rec.market }
        val matchingAlert = priceAlerts.firstOrNull { alert ->
            alert.crop == activeCrop &&
                alert.marketEn.equals(recMarketKey, ignoreCase = true)
        }
        MarketDetailSheet(
            record = rec,
            crop = activeCrop,
            repo = repo,
            existingAlert = matchingAlert,
            lang = lang,
            onSaveAlert = { target ->
                scope.launch {
                    repo.upsertPriceAlert(
                        crop = activeCrop,
                        marketEn = recMarketKey,
                        marketDisplay = rec.localizedMarket(lang),
                        state = rec.state,
                        targetModalInr = target,
                        existingId = matchingAlert?.id,
                    )
                    response?.records?.let { recs ->
                        repo.checkAndNotifyPriceAlerts(activeCrop, recs, lang)
                    }
                }
            },
            onDeleteAlert = { id ->
                scope.launch { repo.deletePriceAlert(id) }
            },
            onDismiss = { selectedRecord = null },
        )
    }

    if (showAlertsSheet) {
        PriceAlertsSheet(
            alerts = priceAlerts,
            defaultCrop = activeCrop,
            lang = lang,
            onCreateAlert = { crop, mktEn, mktDisp, state, target ->
                scope.launch {
                    repo.upsertPriceAlert(crop, mktEn, mktDisp, state, target)
                    if (crop == activeCrop) {
                        response?.records?.let { recs ->
                            repo.checkAndNotifyPriceAlerts(crop, recs, lang)
                        }
                    }
                }
            },
            onToggleAlert = { id, enabled ->
                scope.launch { repo.togglePriceAlert(id, enabled) }
            },
            onDeleteAlert = { id ->
                scope.launch { repo.deletePriceAlert(id) }
            },
            onDismiss = { showAlertsSheet = false },
        )
    }
}

@Composable
private fun AlertsBellPill(
    count: Int,
    hasRecentTrigger: Boolean,
    onClick: () -> Unit,
) {
    val colors = LocalShivarColors.current
    Surface(
        modifier = Modifier
            .heightIn(min = 38.dp)
            .clip(RoundedCornerShape(ShivarRadius.pill))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(ShivarRadius.pill),
        color = if (hasRecentTrigger) colors.accentTint else colors.surface,
        border = BorderStroke(
            1.dp,
            if (hasRecentTrigger) colors.accent.copy(alpha = 0.4f) else colors.border,
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Box {
                Icon(
                    imageVector = if (count > 0) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsNone,
                    contentDescription = "Price Alerts",
                    tint = if (count > 0) colors.accent else colors.textMuted,
                    modifier = Modifier.size(18.dp),
                )
                if (hasRecentTrigger) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(colors.positive),
                    )
                }
            }
            if (count > 0) {
                Text(
                    text = count.toString(),
                    style = TextStyle(
                        fontFamily = LexendFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        fontFeatureSettings = "tnum",
                    ),
                    color = colors.accent,
                )
            }
        }
    }
}

@Composable
private fun AnimatedCropSegmentedSwitcher(
    selectedCrop: CropType,
    lang: AppLanguage,
    onSelect: (CropType) -> Unit,
) {
    val colors = LocalShivarColors.current
    val strings = AppStrings.forLang(lang)
    val crops = CropType.entries
    val selectedIndex = crops.indexOf(selectedCrop).coerceAtLeast(0)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(ShivarRadius.pill))
            .background(colors.surfaceSubtle)
            .padding(4.dp),
    ) {
        val segWidth = maxWidth / crops.size
        val indicatorOffset by animateDpAsState(
            targetValue = segWidth * selectedIndex,
            animationSpec = spring(
                stiffness = Spring.StiffnessMediumLow,
                dampingRatio = Spring.DampingRatioNoBouncy,
            ),
            label = "cropSegmentOffset",
        )

        Box(
            modifier = Modifier
                .offset(x = indicatorOffset)
                .width(segWidth)
                .fillMaxHeight()
                .shadow(
                    elevation = 3.dp,
                    shape = RoundedCornerShape(ShivarRadius.pill),
                    ambientColor = Color.Black.copy(alpha = 0.08f),
                    spotColor = Color.Black.copy(alpha = 0.08f),
                )
                .clip(RoundedCornerShape(ShivarRadius.pill))
                .background(colors.surface),
        )

        Row(modifier = Modifier.fillMaxSize()) {
            crops.forEach { crop ->
                val active = crop == selectedCrop
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(ShivarRadius.pill))
                        .clickable { onSelect(crop) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = strings.cropLabel(crop),
                        color = if (active) colors.text else colors.textMuted,
                        fontFamily = fontFamilyFor(lang),
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 14.sp,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun MarketSearchBar(
    query: String,
    placeholder: String,
    clearLabel: String,
    lang: AppLanguage,
    onQueryChange: (String) -> Unit,
    onVoiceClick: () -> Unit,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalShivarColors.current
    val shape = RoundedCornerShape(ShivarRadius.input)
    Surface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .shadow(
                elevation = 3.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = if (colors.isDark) 0.28f else 0.04f),
                spotColor = Color.Black.copy(alpha = if (colors.isDark) 0.28f else 0.04f),
            ),
        shape = shape,
        color = colors.surface,
        border = BorderStroke(1.dp, colors.border),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = colors.textMuted,
                modifier = Modifier.size(18.dp),
            )
            Box(modifier = Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        color = colors.textMuted,
                        fontFamily = fontFamilyFor(lang),
                        fontWeight = FontWeight.Normal,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        color = colors.text,
                        fontFamily = fontFamilyFor(lang),
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.5.sp,
                    ),
                    cursorBrush = SolidColor(colors.accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSearch() }),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (query.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable { onQueryChange("") },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = clearLabel,
                        tint = colors.textMuted,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
            VoiceMicButton(
                onClick = onVoiceClick,
                contentDescription = when (lang) {
                    AppLanguage.MR -> "बोलून शोधा"
                    AppLanguage.HI -> "बोलकर खोजें"
                    AppLanguage.EN -> "Voice search"
                },
                modifier = Modifier.size(36.dp),
            )
        }
    }
}

@Composable
private fun SortTogglePill(
    sortMode: SortMode,
    lang: AppLanguage,
    onClick: () -> Unit,
) {
    val colors = LocalShivarColors.current
    val strings = AppStrings.forLang(lang)
    Surface(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(ShivarRadius.input))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(ShivarRadius.input),
        color = colors.obsidian,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = if (sortMode == SortMode.DISTANCE) Icons.Rounded.LocationOn else Icons.Rounded.TrendingUp,
                contentDescription = null,
                tint = colors.goldBright,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = if (sortMode == SortMode.DISTANCE) strings.sortDistance else strings.sortPrice,
                color = colors.obsidianText,
                fontFamily = fontFamilyFor(lang),
                fontWeight = FontWeight.Bold,
                fontSize = 12.5.sp,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun BestMarketHeroCard(
    record: MandiRecord,
    eyebrow: String,
    lang: AppLanguage,
    isSpeaking: Boolean,
    indianFmt: NumberFormat,
    onShare: () -> Unit,
    onOpenMaps: () -> Unit,
    onToggleSpeak: () -> Unit,
    onClick: () -> Unit,
) {
    val colors = LocalShivarColors.current
    val strings = AppStrings.forLang(lang)
    val shape = RoundedCornerShape(ShivarRadius.hero)
    val gradient = Brush.verticalGradient(
        colors = if (colors.isDark) {
            listOf(colors.obsidianSoft, colors.obsidian)
        } else {
            listOf(Color(0xFF143523), colors.obsidian)
        },
    )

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
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = buildString {
                            append(eyebrow)
                            record.distanceKm?.let { append(" · ${it.roundToInt()} km") }
                            record.arrival?.let {
                                if (it >= 10.0) {
                                    append(" · ${String.format(Locale.US, "%.0f t", it / 10.0)}")
                                } else {
                                    append(" · ${indianFmt.format(it.roundToInt())} ${strings.qtl}")
                                }
                            }
                        },
                        color = colors.goldBright,
                        fontFamily = fontFamilyFor(lang),
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = record.localizedMarket(lang),
                        color = colors.obsidianText,
                        fontFamily = fontFamilyFor(lang),
                        fontWeight = FontWeight.Bold,
                        fontSize = 21.sp,
                        letterSpacing = (-0.3).sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                record.trendPct?.let { tr ->
                    Spacer(modifier = Modifier.width(8.dp))
                    val trPos = tr > 0
                    val trNeg = tr < 0
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(ShivarRadius.pill))
                            .background(
                                when {
                                    trNeg -> Color(0x33DC2626)
                                    trPos -> Color(0x3322C55E)
                                    else -> Color.White.copy(alpha = 0.14f)
                                },
                            )
                            .padding(horizontal = 9.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = formatTrendBadge(tr),
                            style = TextStyle(
                                fontFamily = LexendFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.5.sp,
                                fontFeatureSettings = "tnum",
                            ),
                            color = when {
                                trNeg -> Color(0xFFFECACA)
                                trPos -> Color(0xFF4ADE80)
                                else -> colors.obsidianMuted
                            },
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = formatInr(record.modal),
                    style = TextStyle(
                        fontFamily = LexendFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 34.sp,
                        lineHeight = 38.sp,
                        letterSpacing = (-0.9).sp,
                        fontFeatureSettings = "tnum",
                    ),
                    color = Color.White,
                )
                Text(
                    text = "/qtl · ${formatPerKg(record.modal)}",
                    style = TextStyle(
                        fontFamily = LexendFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp,
                        fontFeatureSettings = "tnum",
                    ),
                    color = colors.obsidianMuted,
                    modifier = Modifier.padding(bottom = 5.dp),
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                PriceRangeBar(
                    min = record.min,
                    max = record.max,
                    modal = record.modal,
                    onDark = true,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "${strings.min} ${formatInr(record.min)}",
                        style = TextStyle(
                            fontFamily = LexendFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.sp,
                            fontFeatureSettings = "tnum",
                        ),
                        color = colors.obsidianMuted,
                    )
                    Text(
                        text = "${record.localizedVariety(lang)} · ${record.date.take(5)}",
                        color = colors.obsidianMuted,
                        fontFamily = fontFamilyFor(lang),
                        fontWeight = FontWeight.Medium,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${strings.max} ${formatInr(record.max)}",
                        style = TextStyle(
                            fontFamily = LexendFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.sp,
                            fontFeatureSettings = "tnum",
                        ),
                        color = colors.obsidianMuted,
                    )
                }
            }

            // 1-tap Share / Maps / Read Aloud bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                HeroActionButton(
                    icon = Icons.Rounded.Share,
                    label = strings.shareShort,
                    lang = lang,
                    containerColor = colors.accent,
                    contentColor = Color.White,
                    onClick = onShare,
                    modifier = Modifier.weight(1.1f),
                )
                HeroActionButton(
                    icon = Icons.Rounded.Map,
                    label = when (lang) {
                        AppLanguage.MR -> "नकाशा"
                        AppLanguage.HI -> "मैप"
                        AppLanguage.EN -> "Maps"
                    },
                    lang = lang,
                    containerColor = Color.White.copy(alpha = 0.12f),
                    contentColor = Color.White,
                    onClick = onOpenMaps,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(ShivarRadius.pill))
                        .background(Color.White.copy(alpha = 0.12f))
                        .clickable(onClick = onToggleSpeak),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isSpeaking) Icons.Rounded.Stop else Icons.Rounded.VolumeUp,
                        contentDescription = if (isSpeaking) strings.stopReading else strings.listen,
                        tint = Color.White,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    lang: AppLanguage,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(ShivarRadius.pill))
            .background(containerColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(17.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            color = contentColor,
            fontFamily = fontFamilyFor(lang),
            fontWeight = FontWeight.Bold,
            fontSize = 12.5.sp,
            maxLines = 1,
        )
    }
}

@Composable
private fun MandiLedgerCard(
    record: MandiRecord,
    lang: AppLanguage,
    indianFmt: NumberFormat,
    onClick: () -> Unit,
) {
    val colors = LocalShivarColors.current
    val strings = AppStrings.forLang(lang)
    val isLowVol = record.arrival != null && record.arrival < 50.0
    val tr = record.trendPct
    val trPos = tr != null && tr > 0
    val trNeg = tr != null && tr < 0

    ShivarCard(
        cornerRadius = ShivarRadius.card,
        onClick = onClick,
        padding = 15.dp,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = record.localizedMarket(lang),
                        color = colors.text,
                        fontFamily = fontFamilyFor(lang),
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        letterSpacing = (-0.2).sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${record.localizedState(lang)} · ${record.localizedVariety(lang)}",
                        color = colors.textMuted,
                        fontFamily = fontFamilyFor(lang),
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = formatInr(record.modal),
                        style = TextStyle(
                            fontFamily = LexendFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 19.sp,
                            letterSpacing = (-0.4).sp,
                            fontFeatureSettings = "tnum",
                        ),
                        color = colors.text,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (record.sparkline.size >= 2) {
                            MiniSparkline(
                                points = record.sparkline,
                                positive = record.sparkline.last() >= record.sparkline.first(),
                                modifier = Modifier.size(width = 42.dp, height = 16.dp),
                            )
                        }
                        if (tr != null) {
                            Text(
                                text = formatTrendBadge(tr),
                                style = TextStyle(
                                    fontFamily = LexendFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.5.sp,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = when {
                                    trNeg -> colors.neg
                                    trPos -> colors.positive
                                    else -> colors.textMuted
                                },
                            )
                        } else {
                            Text(
                                text = formatPerKg(record.modal),
                                style = TextStyle(
                                    fontFamily = LexendFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 11.5.sp,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = colors.textMuted,
                            )
                        }
                    }
                }
            }

            PriceRangeBar(
                min = record.min,
                max = record.max,
                modal = record.modal,
                tintColor = if (trPos) colors.positive else colors.accent,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "${formatInr(record.min)} – ${formatInr(record.max)}",
                    style = TextStyle(
                        fontFamily = LexendFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 11.5.sp,
                        fontFeatureSettings = "tnum",
                    ),
                    color = colors.textMuted,
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    record.distanceKm?.let { dist ->
                        MetaTag(
                            text = "${dist.roundToInt()} km",
                            textColor = colors.text,
                            bgColor = colors.surfaceSubtle,
                        )
                    }
                    record.arrival?.let { arr ->
                        MetaTag(
                            text = "${indianFmt.format(arr.roundToInt())} ${strings.qtl}",
                            textColor = if (isLowVol) colors.warn else colors.textMuted,
                            bgColor = if (isLowVol) colors.warnBg else colors.surfaceSubtle,
                        )
                    }
                    if (record.stale) {
                        MetaTag(
                            text = if (record.ageDays > 0) "${record.ageDays}d · ${strings.oldData}" else strings.oldData,
                            textColor = colors.warn,
                            bgColor = colors.warnBg,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MetaTag(
    text: String,
    textColor: Color,
    bgColor: Color,
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(ShivarRadius.tag))
            .background(bgColor)
            .padding(horizontal = 7.dp, vertical = 3.dp),
    ) {
        Text(
            text = text,
            style = TextStyle(
                fontFamily = LexendFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 10.5.sp,
                fontFeatureSettings = "tnum",
            ),
            color = textColor,
            maxLines = 1,
        )
    }
}

@Composable
private fun MarketShimmerCard(
    height: Dp,
    cornerRadius: Dp = ShivarRadius.card,
) {
    val colors = LocalShivarColors.current
    val transition = rememberInfiniteTransition(label = "marketShimmer")
    val alpha by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.90f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "marketShimmerAlpha",
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(cornerRadius))
            .background(colors.surfaceSubtle.copy(alpha = alpha)),
    )
}
