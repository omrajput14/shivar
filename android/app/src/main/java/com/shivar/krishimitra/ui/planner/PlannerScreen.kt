package com.shivar.krishimitra.ui.planner

import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Umbrella
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shivar.krishimitra.core.i18n.AppLanguage
import com.shivar.krishimitra.core.i18n.AppStrings
import com.shivar.krishimitra.core.i18n.ShivarStrings
import com.shivar.krishimitra.core.tts.LocalShivarTts
import com.shivar.krishimitra.data.model.CropStage
import com.shivar.krishimitra.data.model.CropType
import com.shivar.krishimitra.data.model.CustomTask
import com.shivar.krishimitra.data.model.FarmPlot
import com.shivar.krishimitra.data.model.LocalizedText
import com.shivar.krishimitra.data.model.LogKind
import com.shivar.krishimitra.data.model.MandiRecord
import com.shivar.krishimitra.data.model.PlannerCrop
import com.shivar.krishimitra.data.model.PlotLogEntry
import com.shivar.krishimitra.data.model.PlotSaleEntry
import com.shivar.krishimitra.data.model.SortMode
import com.shivar.krishimitra.data.model.WeatherResponse
import com.shivar.krishimitra.data.model.formatCompactInr
import com.shivar.krishimitra.data.model.formatInr
import com.shivar.krishimitra.data.repository.ShivarRepository
import com.shivar.krishimitra.data.sync.ReminderScheduler
import com.shivar.krishimitra.ui.components.AppHeader
import com.shivar.krishimitra.ui.components.ShivarCard
import com.shivar.krishimitra.ui.components.ShivarHeroCard
import com.shivar.krishimitra.ui.components.StatusPill
import com.shivar.krishimitra.ui.theme.LexendFontFamily
import com.shivar.krishimitra.ui.theme.LocalShivarColors
import com.shivar.krishimitra.ui.theme.ShivarMotion
import com.shivar.krishimitra.ui.theme.ShivarRadius
import com.shivar.krishimitra.ui.theme.ShivarSpace
import com.shivar.krishimitra.ui.theme.fontFamilyFor
import com.shivar.krishimitra.ui.theme.rememberReducedMotion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date

private enum class PlannerSubTab { STAGES, DIARY, TASKS }

private sealed interface DiaryRow {
    val id: String
    val ts: Long

    data class Expense(val entry: PlotLogEntry) : DiaryRow {
        override val id: String = "log-${entry.id}"
        override val ts: Long = entry.ts
    }

    data class Sale(val entry: PlotSaleEntry) : DiaryRow {
        override val id: String = "sale-${entry.id}"
        override val ts: Long = entry.ts
    }
}

@Composable
fun PlannerScreen(
    repo: ShivarRepository,
    lang: AppLanguage,
    onLangChange: (AppLanguage) -> Unit,
) {
    val colors = LocalShivarColors.current
    val strings = AppStrings.forLang(lang)
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val tts = LocalShivarTts.current
    val isSpeaking by (tts?.isSpeaking?.collectAsState() ?: remember { mutableStateOf(false) })

    val plots by repo.observePlots().collectAsState(initial = emptyList())
    var selectedPlotId by remember { mutableStateOf<String?>(null) }
    var activeSubTab by remember { mutableStateOf(PlannerSubTab.STAGES) }
    var expandedStageIds by remember { mutableStateOf(setOf<String>()) }
    val reminderPrefs = remember(context) {
        context.getSharedPreferences("shivar_planner_prefs", Context.MODE_PRIVATE)
    }
    var disabledReminderIds by remember {
        mutableStateOf(reminderPrefs.getStringSet("disabled_reminders", emptySet())?.toSet().orEmpty())
    }

    // Live weather & mandi rates for spray strip + revenue projection
    var weather by remember { mutableStateOf<WeatherResponse?>(null) }
    var liveRates by remember { mutableStateOf<Map<PlannerCrop, Double>>(emptyMap()) }

    // Modal sheet states
    var showAddPlotSheet by remember { mutableStateOf(false) }
    var showLogExpenseSheet by remember { mutableStateOf(false) }
    var showLogSaleSheet by remember { mutableStateOf(false) }
    var showAddTaskSheet by remember { mutableStateOf(false) }
    var plotPendingDelete by remember { mutableStateOf<FarmPlot?>(null) }

    LaunchedEffect(lang) {
        weather = repo.getWeather(lang).getOrNull()
    }

    LaunchedEffect(Unit) {
        val rateMap = mutableMapOf<PlannerCrop, Double>()
        listOf(
            CropType.BANANA to PlannerCrop.BANANA,
            CropType.ONION to PlannerCrop.ONION,
            CropType.TOMATO to PlannerCrop.TOMATO,
        ).forEach { (cropType, plannerCrop) ->
            repo.getMandi(cropType, SortMode.DISTANCE).getOrNull()?.records
                ?.let { nearestModalRate(it) }
                ?.let { rateMap[plannerCrop] = it }
        }
        liveRates = rateMap
    }

    // Ensure selectedPlotId always tracks a valid plot
    val activePlot = remember(plots, selectedPlotId) {
        plots.firstOrNull { it.id == selectedPlotId } ?: plots.firstOrNull()
    }
    LaunchedEffect(activePlot?.id) {
        if (activePlot != null && selectedPlotId != activePlot.id) {
            selectedPlotId = activePlot.id
        }
    }

    val logsFlow = remember(activePlot?.id) {
        activePlot?.let { repo.observeLogs(it.id) }
    }
    val salesFlow = remember(activePlot?.id) {
        activePlot?.let { repo.observeSales(it.id) }
    }
    val tasksFlow = remember(activePlot?.id) {
        activePlot?.let { repo.observeCustomTasks(it.id) }
    }

    val logs by (logsFlow?.collectAsState(initial = emptyList()) ?: remember { mutableStateOf(emptyList()) })
    val sales by (salesFlow?.collectAsState(initial = emptyList()) ?: remember { mutableStateOf(emptyList()) })
    val tasks by (tasksFlow?.collectAsState(initial = emptyList()) ?: remember { mutableStateOf(emptyList()) })

    // Weather spray derivation
    val weatherDays = weather?.days.orEmpty()
    val todayWeather = weatherDays.firstOrNull()
    val sprayRiskToday = todayWeather != null && !todayWeather.isSpraySafe
    val rainNext48h = weatherDays.take(2).any { it.rainMm >= 5.0 || it.rainProbPct >= 60 }
    val nextSafeDayIdx = weatherDays.indexOfFirst { it.isSpraySafe }
    val dateShortFmt = remember(lang) { SimpleDateFormat("EEE, d MMM", lang.locale) }
    val nextSafeDayLabel = remember(nextSafeDayIdx, weatherDays, lang) {
        when (nextSafeDayIdx) {
            0 -> strings.today
            1 -> strings.tomorrow
            in 2..Int.MAX_VALUE -> parseDateLabel(weatherDays[nextSafeDayIdx].date, dateShortFmt)
            else -> "—"
        }
    }

    val diaryRows = remember(logs, sales) {
        (logs.map { DiaryRow.Expense(it) } + sales.map { DiaryRow.Sale(it) })
            .sortedByDescending { it.ts }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg),
    ) {
        AppHeader(
            lang = lang,
            onLangChange = onLangChange,
            title = strings.plannerTitle,
            rightAction = {
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(ShivarRadius.pill))
                        .clickable { showAddPlotSheet = true },
                    shape = RoundedCornerShape(ShivarRadius.pill),
                    color = colors.accent,
                ) {
                    Row(
                        modifier = Modifier
                            .heightIn(min = 38.dp)
                            .padding(horizontal = 13.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = LocalizedText("नवीन प्लॉट", "नया खेत", "New Plot").get(lang),
                            color = Color.White,
                            fontFamily = fontFamilyFor(lang),
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp,
                            maxLines = 1,
                        )
                    }
                }
            },
            bottomContent = if (plots.isNotEmpty()) {
                {
                    PlotSwitcherStrip(
                        plots = plots,
                        activePlotId = activePlot?.id,
                        lang = lang,
                        strings = strings,
                        onSelectPlot = { plot ->
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            selectedPlotId = plot.id
                            expandedStageIds = emptySet()
                        },
                        onAddPlot = { showAddPlotSheet = true },
                    )
                }
            } else null,
        )

        if (activePlot == null) {
            EmptyPlannerView(
                lang = lang,
                strings = strings,
                onQuickStart = { crop ->
                    scope.launch {
                        val created = repo.addPlot(
                            crop = crop,
                            name = AgronomySchedules.defaultPlotName(crop, plots.size, lang),
                            acres = 1.0,
                            sowingTs = System.currentTimeMillis() - 15L * 86_400_000L,
                        )
                        selectedPlotId = created.id
                    }
                },
            )
        } else {
            val stages = remember(activePlot.crop) { AgronomySchedules.stagesFor(activePlot.crop) }
            val ageDays = remember(activePlot.sowingTs) { PlannerFinance.daysSinceSowing(activePlot.sowingTs) }
            val totalDays = remember(activePlot.crop) { AgronomySchedules.totalDurationDays(activePlot.crop) }
            val currentStageIdx = remember(activePlot.crop, ageDays) {
                AgronomySchedules.activeStageIndex(activePlot.crop, ageDays)
            }
            val currentStage = stages[currentStageIdx]
            LaunchedEffect(activePlot.id, currentStage.id) {
                expandedStageIds = expandedStageIds + currentStage.id
            }
            val harvestTs = remember(activePlot.sowingTs, totalDays) {
                activePlot.sowingTs + totalDays.toLong() * 86_400_000L
            }
            val harvestMonthFmt = remember(lang) { SimpleDateFormat("MMM yy", lang.locale) }
            val harvestDateLabel = remember(harvestTs, lang) { harvestMonthFmt.format(Date(harvestTs)) }
            val sowingFmt = remember(lang) { SimpleDateFormat("d MMM yy", lang.locale) }
            val sowingDateLabel = remember(activePlot.sowingTs, lang) { sowingFmt.format(Date(activePlot.sowingTs)) }

            val finance = remember(activePlot, logs, sales, liveRates) {
                PlannerFinance.calculatePlotFinance(
                    plot = activePlot,
                    logs = logs,
                    sales = sales,
                    liveModalRate = liveRates[activePlot.crop],
                )
            }
            val pendingTaskCount = remember(tasks) { tasks.count { !it.done } }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 18.dp,
                    end = 18.dp,
                    top = 8.dp,
                    bottom = ShivarSpace.dockClearance + 24.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Deep Botanical Pine Flight-Tracker Plot Hero Card
                item(key = "hero-${activePlot.id}") {
                    PlotFlightTrackerHero(
                        plot = activePlot,
                        stages = stages,
                        currentStageIdx = currentStageIdx,
                        currentStage = currentStage,
                        ageDays = ageDays,
                        totalDays = totalDays,
                        sowingDateLabel = sowingDateLabel,
                        harvestDateLabel = harvestDateLabel,
                        finance = finance,
                        hasWeather = todayWeather != null,
                        sprayRiskToday = sprayRiskToday,
                        rainNext48h = rainNext48h,
                        nextSafeDayLabel = nextSafeDayLabel,
                        isSpeaking = isSpeaking,
                        lang = lang,
                        strings = strings,
                        onShareLedger = {
                            val text = PlannerFinance.buildWhatsAppLedgerText(
                                plot = activePlot,
                                finance = finance,
                                currentStageTitle = currentStage.title.get(lang),
                                ageDays = ageDays,
                                harvestDateLabel = harvestDateLabel,
                                lang = lang,
                                strings = strings,
                            )
                            sharePlotLedger(context, text)
                        },
                        onListenToggle = {
                            if (isSpeaking) {
                                tts?.stop()
                            } else {
                                val scaled = PlannerFinance.scaleDoseForPlot(currentStage, activePlot.acres, lang)
                                val doseSpeech = scaled?.let {
                                    "${strings.doseForPlot}: ${PlannerFinance.formatScaledDoseText(it, lang, includeBags = true)}."
                                }.orEmpty()
                                val speech = "${activePlot.name}. ${currentStage.title.get(lang)}. ${currentStage.detail.get(lang)}. $doseSpeech"
                                tts?.speak(speech, lang)
                            }
                        },
                        onDeletePlot = { plotPendingDelete = activePlot },
                    )
                }

                // 3-Way Segmented Sub-Tab Switcher
                item(key = "subtabs") {
                    PlannerSubTabBar(
                        active = activeSubTab,
                        diaryCount = diaryRows.size,
                        pendingTaskCount = pendingTaskCount,
                        lang = lang,
                        strings = strings,
                        onSelect = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            activeSubTab = it
                        },
                    )
                }

                // Sub-Tab Body
                when (activeSubTab) {
                    PlannerSubTab.STAGES -> {
                        items(stages, key = { "stage-${it.id}" }) { stage ->
                            val isDone = stage.id in activePlot.doneStageIds
                            val isActive = stage.id == currentStage.id
                            val isExpanded = stage.id in expandedStageIds
                            StageCard(
                                stage = stage,
                                acres = activePlot.acres,
                                isDone = isDone,
                                isActive = isActive,
                                isExpanded = isExpanded,
                                sprayBlocked = stage.isSpray && sprayRiskToday,
                                lang = lang,
                                strings = strings,
                                onToggleDone = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    scope.launch { repo.toggleStageComplete(activePlot.id, stage.id) }
                                },
                                onToggleExpand = {
                                    expandedStageIds = if (stage.id in expandedStageIds) {
                                        expandedStageIds - stage.id
                                    } else {
                                        expandedStageIds + stage.id
                                    }
                                },
                            )
                        }
                        item(key = "ksk-hint") {
                            Text(
                                text = strings.kskDoseHint,
                                color = colors.textMuted,
                                fontFamily = fontFamilyFor(lang),
                                fontSize = 11.5.sp,
                                fontStyle = FontStyle.Italic,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                            )
                        }
                    }

                    PlannerSubTab.DIARY -> {
                        item(key = "diary-actions") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(ShivarRadius.card))
                                        .clickable { showLogExpenseSheet = true },
                                    shape = RoundedCornerShape(ShivarRadius.card),
                                    color = colors.accentTint,
                                    border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.28f)),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = null,
                                            tint = colors.accent,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = LocalizedText("खर्च नोंद", "खर्च जोड़ें", "Log Expense").get(lang),
                                            color = colors.accent,
                                            fontFamily = fontFamilyFor(lang),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }

                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(ShivarRadius.card))
                                        .clickable { showLogSaleSheet = true },
                                    shape = RoundedCornerShape(ShivarRadius.card),
                                    color = colors.positiveSoft,
                                    border = BorderStroke(1.dp, colors.positive.copy(alpha = 0.30f)),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Payments,
                                            contentDescription = null,
                                            tint = colors.positive,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = strings.logSaleBtn,
                                            color = colors.positive,
                                            fontFamily = fontFamilyFor(lang),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }

                        if (diaryRows.isNotEmpty()) {
                            item(key = "diary-exports") {
                                var exporting by remember { mutableStateOf(false) }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(ShivarRadius.input))
                                            .clickable(enabled = !exporting) {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                exporting = true
                                                scope.launch {
                                                    runCatching {
                                                        val file = withContext(Dispatchers.IO) {
                                                            PlannerExporter.exportDiaryCsv(
                                                                context = context,
                                                                plot = activePlot,
                                                                logs = logs,
                                                                sales = sales,
                                                                lang = lang,
                                                                liveModalRate = liveRates[activePlot.crop],
                                                            )
                                                        }
                                                        PlannerExporter.shareExportFile(
                                                            context = context,
                                                            file = file,
                                                            mimeType = "text/csv",
                                                            chooserTitle = LocalizedText(
                                                                "CSV शेअर करा",
                                                                "CSV शेयर करें",
                                                                "Share CSV Ledger",
                                                            ).get(lang),
                                                        )
                                                    }
                                                    exporting = false
                                                }
                                            },
                                        shape = RoundedCornerShape(ShivarRadius.input),
                                        color = colors.surface,
                                        border = BorderStroke(1.dp, colors.border),
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .heightIn(min = 42.dp)
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Download,
                                                contentDescription = null,
                                                tint = colors.text,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = LocalizedText("CSV काढा", "CSV निर्यात", "Export CSV").get(lang),
                                                color = colors.text,
                                                fontFamily = fontFamilyFor(lang),
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 12.5.sp,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }

                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(ShivarRadius.input))
                                            .clickable(enabled = !exporting) {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                exporting = true
                                                scope.launch {
                                                    runCatching {
                                                        val file = withContext(Dispatchers.IO) {
                                                            PlannerExporter.exportDiaryPdf(
                                                                context = context,
                                                                plot = activePlot,
                                                                logs = logs,
                                                                sales = sales,
                                                                lang = lang,
                                                                liveModalRate = liveRates[activePlot.crop],
                                                            )
                                                        }
                                                        PlannerExporter.shareExportFile(
                                                            context = context,
                                                            file = file,
                                                            mimeType = "application/pdf",
                                                            chooserTitle = LocalizedText(
                                                                "PDF शेअर करा",
                                                                "PDF शेयर करें",
                                                                "Share PDF Ledger",
                                                            ).get(lang),
                                                        )
                                                    }
                                                    exporting = false
                                                }
                                            },
                                        shape = RoundedCornerShape(ShivarRadius.input),
                                        color = colors.surface,
                                        border = BorderStroke(1.dp, colors.border),
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .heightIn(min = 42.dp)
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.PictureAsPdf,
                                                contentDescription = null,
                                                tint = colors.accent,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = LocalizedText("PDF काढा", "PDF निर्यात", "Export PDF").get(lang),
                                                color = colors.text,
                                                fontFamily = fontFamilyFor(lang),
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 12.5.sp,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (diaryRows.isEmpty()) {
                            item(key = "diary-empty") {
                                ShivarCard {
                                    Text(
                                        text = strings.noLogsYet,
                                        color = colors.textMuted,
                                        fontFamily = fontFamilyFor(lang),
                                        fontSize = 13.sp,
                                        modifier = Modifier.padding(vertical = 8.dp),
                                    )
                                }
                            }
                        } else {
                            items(diaryRows, key = { it.id }) { row ->
                                when (row) {
                                    is DiaryRow.Sale -> SaleLedgerRow(
                                        sale = row.entry,
                                        lang = lang,
                                        strings = strings,
                                        onDelete = {
                                            scope.launch { repo.deleteSale(row.entry.id) }
                                        },
                                    )
                                    is DiaryRow.Expense -> ExpenseLedgerRow(
                                        log = row.entry,
                                        lang = lang,
                                        strings = strings,
                                        onDelete = {
                                            scope.launch { repo.deleteLog(row.entry.id) }
                                        },
                                    )
                                }
                            }
                        }
                    }

                    PlannerSubTab.TASKS -> {
                        item(key = "task-add-btn") {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(ShivarRadius.card))
                                    .clickable { showAddTaskSheet = true },
                                shape = RoundedCornerShape(ShivarRadius.card),
                                color = colors.accentTint,
                                border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.28f)),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.NotificationsActive,
                                        contentDescription = null,
                                        tint = colors.accent,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = LocalizedText(
                                            "रिमाइंडर काम जोडा (स. ७ वा.)",
                                            "रिमाइंडर काम जोड़ें (सुबह 7 बजे)",
                                            "Add Reminder Task (7 AM)",
                                        ).get(lang),
                                        color = colors.accent,
                                        fontFamily = fontFamilyFor(lang),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                    )
                                }
                            }
                        }

                        if (tasks.isEmpty()) {
                            item(key = "tasks-empty") {
                                ShivarCard {
                                    Text(
                                        text = strings.noTasksYet,
                                        color = colors.textMuted,
                                        fontFamily = fontFamilyFor(lang),
                                        fontSize = 13.sp,
                                        modifier = Modifier.padding(vertical = 8.dp),
                                    )
                                }
                            }
                        } else {
                            items(tasks, key = { "task-${it.id}" }) { task ->
                                CustomTaskRow(
                                    task = task,
                                    sprayRiskToday = sprayRiskToday,
                                    reminderEnabled = task.id !in disabledReminderIds,
                                    lang = lang,
                                    strings = strings,
                                    onToggleDone = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        scope.launch { repo.toggleCustomTask(task.id) }
                                    },
                                    onDelete = {
                                        scope.launch { repo.deleteCustomTask(task.id) }
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Sheets
    if (showAddPlotSheet) {
        AddPlotSheet(
            lang = lang,
            existingPlotCount = plots.size,
            onDismiss = { showAddPlotSheet = false },
            onSave = { crop, name, acres, sowingTs ->
                showAddPlotSheet = false
                scope.launch {
                    val created = repo.addPlot(crop = crop, name = name, acres = acres, sowingTs = sowingTs)
                    selectedPlotId = created.id
                    activeSubTab = PlannerSubTab.STAGES
                }
            },
        )
    }

    if (showLogExpenseSheet && activePlot != null) {
        LogExpenseSheet(
            lang = lang,
            onDismiss = { showLogExpenseSheet = false },
            onSave = { category, note, costInr ->
                showLogExpenseSheet = false
                scope.launch {
                    repo.addLog(
                        plotId = activePlot.id,
                        kind = category.logKind,
                        note = note,
                        costInr = costInr,
                    )
                }
            },
        )
    }

    if (showLogSaleSheet && activePlot != null) {
        LogSaleSheet(
            lang = lang,
            suggestedRatePerQtl = liveRates[activePlot.crop],
            onDismiss = { showLogSaleSheet = false },
            onSave = { qtlSold, ratePerQtl, marketName ->
                showLogSaleSheet = false
                scope.launch {
                    repo.addSale(
                        plotId = activePlot.id,
                        qtlSold = qtlSold,
                        ratePerQtl = ratePerQtl,
                        marketName = marketName,
                    )
                }
            },
        )
    }

    if (showAddTaskSheet && activePlot != null) {
        AddTaskSheet(
            lang = lang,
            onDismiss = { showAddTaskSheet = false },
            onSave = { title, dueTs, isSpray, scheduleReminder ->
                showAddTaskSheet = false
                val body = if (scheduleReminder) {
                    "${activePlot.name} (${strings.plannerCropLabel(activePlot.crop)})"
                } else {
                    ""
                }
                scope.launch {
                    val created = repo.addCustomTask(
                        plotId = activePlot.id,
                        title = title,
                        dueTs = dueTs,
                        isSpray = isSpray,
                        reminderBody = body,
                    )
                    // Note: WorkManager reminder is automatically scheduled by ShivarRepository.addCustomTask.
                    // If user explicitly turned off reminder toggle, nothing extra is needed unless cancelled.
                    if (!scheduleReminder && created.notificationId != null) {
                        ReminderScheduler.cancelFarmReminder(context, created.notificationId)
                        val updated = disabledReminderIds + created.id
                        disabledReminderIds = updated
                        reminderPrefs.edit().putStringSet("disabled_reminders", updated).apply()
                    }
                }
            },
        )
    }

    plotPendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { plotPendingDelete = null },
            containerColor = colors.surface,
            title = {
                Text(
                    text = target.name,
                    color = colors.text,
                    fontFamily = fontFamilyFor(lang),
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Text(
                    text = "${strings.deletePlot}?",
                    color = colors.textMuted,
                    fontFamily = fontFamilyFor(lang),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        plotPendingDelete = null
                        scope.launch { repo.deletePlot(target.id) }
                    },
                ) {
                    Text(
                        text = strings.deletePlot,
                        color = colors.neg,
                        fontFamily = fontFamilyFor(lang),
                        fontWeight = FontWeight.Bold,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { plotPendingDelete = null }) {
                    Text(
                        text = strings.cancel,
                        color = colors.textMuted,
                        fontFamily = fontFamilyFor(lang),
                    )
                }
            },
        )
    }
}

@Composable
private fun PlotSwitcherStrip(
    plots: List<FarmPlot>,
    activePlotId: String?,
    lang: AppLanguage,
    strings: ShivarStrings,
    onSelectPlot: (FarmPlot) -> Unit,
    onAddPlot: () -> Unit,
) {
    val colors = LocalShivarColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        plots.forEach { plot ->
            val selected = plot.id == activePlotId
            val age = PlannerFinance.daysSinceSowing(plot.sowingTs)
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(ShivarRadius.pill))
                    .clickable { onSelectPlot(plot) },
                shape = RoundedCornerShape(ShivarRadius.pill),
                color = if (selected) colors.obsidian else colors.surface,
                border = BorderStroke(1.dp, if (selected) colors.obsidian else colors.border),
            ) {
                Row(
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .padding(horizontal = 13.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = cropIconFor(plot.crop),
                        contentDescription = null,
                        tint = if (selected) colors.dockActiveDot else colors.accent,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = strings.plannerCropLabel(plot.crop),
                        color = if (selected) colors.obsidianText else colors.text,
                        fontFamily = fontFamilyFor(lang),
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                        fontSize = 12.5.sp,
                        maxLines = 1,
                    )
                    Text(
                        text = "${PlannerFinance.formatQty(plot.acres)}ac · ${age}d",
                        color = if (selected) colors.obsidianMuted else colors.textMuted,
                        fontFamily = LexendFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 11.sp,
                        maxLines = 1,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                    )
                }
            }
        }

        Surface(
            modifier = Modifier
                .clip(RoundedCornerShape(ShivarRadius.pill))
                .clickable(onClick = onAddPlot),
            shape = RoundedCornerShape(ShivarRadius.pill),
            color = colors.accentTint,
            border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.3f)),
        ) {
            Row(
                modifier = Modifier
                    .heightIn(min = 40.dp)
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(15.dp),
                )
                Text(
                    text = strings.addPlot,
                    color = colors.accent,
                    fontFamily = fontFamilyFor(lang),
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun PlotFlightTrackerHero(
    plot: FarmPlot,
    stages: List<CropStage>,
    currentStageIdx: Int,
    currentStage: CropStage,
    ageDays: Int,
    totalDays: Int,
    sowingDateLabel: String,
    harvestDateLabel: String,
    finance: PlannerFinanceSummary,
    hasWeather: Boolean,
    sprayRiskToday: Boolean,
    rainNext48h: Boolean,
    nextSafeDayLabel: String,
    isSpeaking: Boolean,
    lang: AppLanguage,
    strings: ShivarStrings,
    onShareLedger: () -> Unit,
    onListenToggle: () -> Unit,
    onDeletePlot: () -> Unit,
) {
    val colors = LocalShivarColors.current
    val profile = remember(plot.crop) { AgronomySchedules.profileFor(plot.crop) }
    val scaledDose = remember(currentStage, plot.acres, lang) {
        PlannerFinance.scaleDoseForPlot(currentStage, plot.acres, lang)
    }
    val heroBg = if (currentStage.isSpray && sprayRiskToday) colors.heroWarnBg else colors.obsidian
    val profitPositive = finance.netProfit >= 0.0
    val rateSourceTag = when {
        finance.isRealized -> strings.realizedRevenue
        finance.isLiveRateUsed -> LocalizedText("लाइव्ह भाव", "लाइव भाव", "Live mandi").get(lang)
        else -> LocalizedText("सरासरी अंदाज", "औसत अनुमान", "Baseline est.").get(lang)
    }

    ShivarHeroCard(backgroundColor = heroBg, padding = 18.dp) {
        // Plot Title + Actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = plot.name,
                    color = colors.obsidianText,
                    fontFamily = fontFamilyFor(lang),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 19.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${strings.plannerCropLabel(plot.crop)} · ${profile.variety.get(lang)}",
                    color = colors.obsidianMuted,
                    fontFamily = fontFamilyFor(lang),
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "${PlannerFinance.formatQty(plot.acres)} ${strings.acresUnit} · $sowingDateLabel · $ageDays/${totalDays}d",
                        color = colors.obsidianMuted.copy(alpha = 0.9f),
                        fontFamily = LexendFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 11.5.sp,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(
                    onClick = onShareLedger,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.12f)),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = strings.sharePlotSummary,
                        tint = colors.obsidianText,
                        modifier = Modifier.size(17.dp),
                    )
                }
                IconButton(
                    onClick = onDeletePlot,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.10f)),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = strings.deletePlot,
                        tint = colors.obsidianMuted,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Horizontal Flight-Tracker Lifecycle Progress Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            stages.forEachIndexed { idx, st ->
                val done = st.id in plot.doneStageIds || idx < currentStageIdx
                val active = idx == currentStageIdx
                Box(
                    modifier = Modifier
                        .size(if (active) 22.dp else 17.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                done -> colors.dockActiveDot
                                active -> colors.goldBright
                                else -> Color.White.copy(alpha = 0.18f)
                            }
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (done) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = colors.obsidian,
                            modifier = Modifier.size(12.dp),
                        )
                    } else if (active) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(colors.obsidian),
                        )
                    }
                }
                if (idx < stages.lastIndex) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(3.dp)
                            .background(
                                if (done) colors.dockActiveDot.copy(alpha = 0.85f)
                                else Color.White.copy(alpha = 0.16f),
                            ),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Active Stage Banner inside Hero
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(ShivarRadius.card))
                .background(Color.White.copy(alpha = 0.08f))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${strings.todayTask.uppercase()} · DAY ${currentStage.fromDay}–${currentStage.toDay}",
                    color = colors.goldBright,
                    fontFamily = LexendFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    letterSpacing = 0.5.sp,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                )
                Text(
                    text = "${strings.estHarvest}: $harvestDateLabel",
                    color = colors.obsidianMuted,
                    fontFamily = fontFamilyFor(lang),
                    fontSize = 10.5.sp,
                )
            }
            Text(
                text = currentStage.title.get(lang),
                color = colors.obsidianText,
                fontFamily = fontFamilyFor(lang),
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
            )
            if (scaledDose != null) {
                Text(
                    text = "${strings.doseForPlot}: ${PlannerFinance.formatScaledDoseText(scaledDose, lang, includeBags = true)}",
                    color = Color(0xFFFDE68A),
                    fontFamily = fontFamilyFor(lang),
                    fontWeight = FontWeight.Medium,
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp,
                )
            }
        }

        // Live Weather Spray Strip
        if (hasWeather) {
            Spacer(modifier = Modifier.height(10.dp))
            val isCaution = rainNext48h || sprayRiskToday
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(ShivarRadius.input))
                    .background(
                        if (isCaution) Color(0x33F59E0B) else Color(0x2E4ADE80),
                    )
                    .padding(horizontal = 11.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = when {
                        rainNext48h -> Icons.Rounded.Umbrella
                        sprayRiskToday -> Icons.Rounded.WarningAmber
                        else -> Icons.Rounded.Shield
                    },
                    contentDescription = null,
                    tint = if (isCaution) Color(0xFFFDE68A) else colors.dockActiveDot,
                    modifier = Modifier.size(16.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${strings.nextSafeSpray}: $nextSafeDayLabel",
                        color = if (isCaution) Color(0xFFFDE68A) else colors.dockActiveDot,
                        fontFamily = fontFamilyFor(lang),
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (rainNext48h) {
                        Text(
                            text = strings.rainSaveWater,
                            color = colors.obsidianText.copy(alpha = 0.85f),
                            fontFamily = fontFamilyFor(lang),
                            fontSize = 10.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // 3-Tile KPI Strip: Total Spent | Est. Yield | Est./Actual Revenue
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            HeroKpiTile(
                label = strings.totalSpent,
                value = formatCompactInr(finance.totalSpent),
                valueColor = colors.obsidianText,
                modifier = Modifier.weight(1f),
                lang = lang,
            )
            HeroKpiTile(
                label = LocalizedText("अंदाजे उत्पादन", "अनुमानित उपज", "Est. Yield").get(lang),
                value = "${PlannerFinance.formatQty(finance.estYieldQtl)} ${strings.qtl}",
                valueColor = colors.obsidianText,
                modifier = Modifier.weight(1f),
                lang = lang,
            )
            HeroKpiTile(
                label = if (finance.isRealized) strings.realizedRevenue else strings.estRevenue,
                value = formatCompactInr(finance.displayRevenue),
                valueColor = colors.dockActiveDot,
                modifier = Modifier.weight(1f),
                lang = lang,
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // 2-Column Net Profit & Break-Even Strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(ShivarRadius.input))
                    .background(
                        if (profitPositive) Color(0x284ADE80) else Color(0x33DC2626),
                    )
                    .padding(horizontal = 11.dp, vertical = 9.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = if (profitPositive) Icons.AutoMirrored.Rounded.TrendingUp else Icons.AutoMirrored.Rounded.TrendingDown,
                        contentDescription = null,
                        tint = if (profitPositive) colors.dockActiveDot else Color(0xFFFCA5A5),
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        text = strings.estNetProfit,
                        color = if (profitPositive) colors.dockActiveDot else Color(0xFFFCA5A5),
                        fontFamily = fontFamilyFor(lang),
                        fontWeight = FontWeight.Medium,
                        fontSize = 10.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = PlannerFinance.formatSignedInr(finance.netProfit),
                    color = if (profitPositive) colors.dockActiveDot else Color(0xFFFCA5A5),
                    fontFamily = LexendFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    maxLines = 1,
                )
                Text(
                    text = rateSourceTag,
                    color = colors.obsidianMuted,
                    fontFamily = fontFamilyFor(lang),
                    fontSize = 9.5.sp,
                    maxLines = 1,
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(ShivarRadius.input))
                    .background(Color.White.copy(alpha = 0.09f))
                    .padding(horizontal = 11.dp, vertical = 9.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = strings.breakEvenRate,
                    color = colors.obsidianMuted,
                    fontFamily = fontFamilyFor(lang),
                    fontWeight = FontWeight.Medium,
                    fontSize = 10.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = finance.breakEvenPerQtl?.let { "₹${it.toInt()}/qtl" } ?: "—",
                    color = colors.obsidianText,
                    fontFamily = LexendFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    maxLines = 1,
                )
                Text(
                    text = "₹${finance.effectiveRatePerQtl.toInt()}/qtl ${LocalizedText("दर", "दर", "rate").get(lang)}",
                    color = colors.obsidianMuted,
                    fontFamily = LexendFontFamily,
                    fontSize = 9.5.sp,
                    maxLines = 1,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Action Buttons Row: Listen + Share Plot Ledger
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(ShivarRadius.pill))
                    .clickable(onClick = onListenToggle),
                shape = RoundedCornerShape(ShivarRadius.pill),
                color = Color.White.copy(alpha = 0.14f),
            ) {
                Row(
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = if (isSpeaking) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = null,
                        tint = colors.obsidianText,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = if (isSpeaking) strings.stopReading else strings.listen,
                        color = colors.obsidianText,
                        fontFamily = fontFamilyFor(lang),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.5.sp,
                    )
                }
            }

            Surface(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(ShivarRadius.pill))
                    .clickable(onClick = onShareLedger),
                shape = RoundedCornerShape(ShivarRadius.pill),
                color = Color.White,
            ) {
                Row(
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = null,
                        tint = colors.obsidian,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = strings.sharePlotSummary,
                        color = colors.obsidian,
                        fontFamily = fontFamilyFor(lang),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroKpiTile(
    label: String,
    value: String,
    valueColor: Color,
    lang: AppLanguage,
    modifier: Modifier = Modifier,
) {
    val colors = LocalShivarColors.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(ShivarRadius.input))
            .background(Color.White.copy(alpha = 0.08f))
            .padding(horizontal = 9.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = label,
            color = colors.obsidianMuted,
            fontFamily = fontFamilyFor(lang),
            fontWeight = FontWeight.Medium,
            fontSize = 10.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = value,
            color = valueColor,
            fontFamily = LexendFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 13.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = TextStyle(fontFeatureSettings = "tnum"),
        )
    }
}

@Composable
private fun PlannerSubTabBar(
    active: PlannerSubTab,
    diaryCount: Int,
    pendingTaskCount: Int,
    lang: AppLanguage,
    strings: ShivarStrings,
    onSelect: (PlannerSubTab) -> Unit,
) {
    val colors = LocalShivarColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(ShivarRadius.pill))
            .background(colors.surfaceSubtle)
            .padding(4.dp),
    ) {
        val tabs = listOf(
            PlannerSubTab.STAGES to strings.tabStages,
            PlannerSubTab.DIARY to if (diaryCount > 0) "${strings.tabDiary} ($diaryCount)" else strings.tabDiary,
            PlannerSubTab.TASKS to if (pendingTaskCount > 0) "${strings.tabTasks} ($pendingTaskCount)" else strings.tabTasks,
        )
        tabs.forEach { (tab, label) ->
            val selected = tab == active
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 38.dp)
                    .clip(RoundedCornerShape(ShivarRadius.pill))
                    .background(if (selected) colors.surface else Color.Transparent)
                    .clickable { onSelect(tab) }
                    .padding(horizontal = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    color = if (selected) colors.text else colors.textMuted,
                    fontFamily = fontFamilyFor(lang),
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 12.5.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun StageCard(
    stage: CropStage,
    acres: Double,
    isDone: Boolean,
    isActive: Boolean,
    isExpanded: Boolean,
    sprayBlocked: Boolean,
    lang: AppLanguage,
    strings: ShivarStrings,
    onToggleDone: () -> Unit,
    onToggleExpand: () -> Unit,
) {
    val colors = LocalShivarColors.current
    val scaled = remember(stage, acres, lang) { PlannerFinance.scaleDoseForPlot(stage, acres, lang) }
    val borderColor = when {
        sprayBlocked -> colors.amber.copy(alpha = 0.65f)
        isActive -> colors.accent.copy(alpha = 0.55f)
        else -> colors.border
    }

    ShivarCard(
        borderColor = borderColor,
        padding = 14.dp,
        onClick = onToggleExpand,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            IconButton(
                onClick = onToggleDone,
                modifier = Modifier.size(34.dp),
            ) {
                Icon(
                    imageVector = if (isDone) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = if (isDone) strings.done else strings.markDone,
                    tint = when {
                        isDone -> colors.positive
                        isActive -> colors.accent
                        else -> colors.textMuted
                    },
                    modifier = Modifier.size(22.dp),
                )
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "${stage.fromDay}–${stage.toDay}d",
                        color = if (isActive) colors.accent else colors.textMuted,
                        fontFamily = LexendFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                    )
                    if (stage.isSpray) {
                        StatusPill(
                            label = if (sprayBlocked) strings.sprayRiskBadge else strings.sprayLabel,
                            textColor = if (sprayBlocked) colors.warn else colors.info,
                            backgroundColor = if (sprayBlocked) colors.warnBg else colors.infoBg,
                            lang = lang,
                            icon = if (sprayBlocked) Icons.Rounded.WarningAmber else Icons.Rounded.Shield,
                        )
                    }
                    if (isActive && !isDone) {
                        StatusPill(
                            label = strings.todayTask,
                            textColor = colors.accent,
                            backgroundColor = colors.accentTint,
                            lang = lang,
                        )
                    }
                }
                Text(
                    text = stage.title.get(lang),
                    color = if (isDone) colors.textMuted else colors.text,
                    fontFamily = fontFamilyFor(lang),
                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold,
                    fontSize = 14.5.sp,
                    textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None,
                )
            }

            val stageReducedMotion = rememberReducedMotion()
            val stageChevronRot by animateFloatAsState(
                targetValue = if (isExpanded) 180f else 0f,
                animationSpec = tween(
                    durationMillis = if (stageReducedMotion) 0 else 200,
                    easing = ShivarMotion.EaseOut,
                ),
                label = "stageChevronRot",
            )
            Icon(
                imageVector = Icons.Rounded.ExpandMore,
                contentDescription = null,
                tint = colors.textMuted,
                modifier = Modifier
                    .size(20.dp)
                    .graphicsLayer { rotationZ = stageChevronRot },
            )
        }

        AnimatedVisibility(
            visible = isExpanded,
            enter = expandVertically(tween(ShivarMotion.MediumMs, easing = ShivarMotion.EaseOut)) +
                fadeIn(tween(180, easing = ShivarMotion.EaseOut)),
            exit = shrinkVertically(tween(ShivarMotion.ExitMs, easing = ShivarMotion.EaseOut)) +
                fadeOut(tween(140, easing = ShivarMotion.EaseOut)),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stage.detail.get(lang),
                    color = colors.text.copy(alpha = 0.88f),
                    fontFamily = fontFamilyFor(lang),
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                )

                if (scaled != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(ShivarRadius.input))
                            .background(colors.accentTint)
                            .padding(horizontal = 11.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Science,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(16.dp).padding(top = 1.dp),
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "${strings.doseForPlot} (${PlannerFinance.formatQty(acres)} ${strings.acresUnit})",
                                color = colors.accentDark,
                                fontFamily = fontFamilyFor(lang),
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                            )
                            Text(
                                text = PlannerFinance.formatScaledDoseText(scaled, lang, includeBags = true),
                                color = colors.text,
                                fontFamily = fontFamilyFor(lang),
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.5.sp,
                                lineHeight = 18.sp,
                            )
                        }
                    }
                }

                stage.waterRule?.let { rule ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(ShivarRadius.input))
                            .background(colors.infoSoft)
                            .padding(horizontal = 11.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WaterDrop,
                            contentDescription = null,
                            tint = colors.info,
                            modifier = Modifier.size(15.dp).padding(top = 1.dp),
                        )
                        Text(
                            text = rule.get(lang),
                            color = colors.text,
                            fontFamily = fontFamilyFor(lang),
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SaleLedgerRow(
    sale: PlotSaleEntry,
    lang: AppLanguage,
    strings: ShivarStrings,
    onDelete: () -> Unit,
) {
    val colors = LocalShivarColors.current
    val dateFmt = remember(lang) { SimpleDateFormat("d MMM", lang.locale) }

    ShivarCard(
        backgroundColor = colors.positiveSoft,
        borderColor = colors.positive.copy(alpha = 0.25f),
        padding = 12.dp,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(ShivarRadius.tag))
                    .background(colors.surface),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Payments,
                    contentDescription = null,
                    tint = colors.positive,
                    modifier = Modifier.size(18.dp),
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (sale.marketName.isNotBlank()) "${strings.soldLabel}: ${sale.marketName}" else strings.soldLabel,
                    color = colors.text,
                    fontFamily = fontFamilyFor(lang),
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${PlannerFinance.formatQty(sale.qtlSold)} ${strings.qtl} × ₹${sale.ratePerQtl.toInt()} · ${dateFmt.format(Date(sale.ts))}",
                    color = colors.textMuted,
                    fontFamily = LexendFontFamily,
                    fontSize = 11.5.sp,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                )
            }
            Text(
                text = "+${formatInr(sale.totalInr)}",
                color = colors.positive,
                fontFamily = LexendFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 13.5.sp,
                style = TextStyle(fontFeatureSettings = "tnum"),
            )
            IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = strings.deletePlot,
                    tint = colors.textMuted,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun ExpenseLedgerRow(
    log: PlotLogEntry,
    lang: AppLanguage,
    strings: ShivarStrings,
    onDelete: () -> Unit,
) {
    val colors = LocalShivarColors.current
    val dateFmt = remember(lang) { SimpleDateFormat("d MMM", lang.locale) }

    ShivarCard(padding = 12.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(ShivarRadius.tag))
                    .background(colors.surfaceSubtle),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = logKindIcon(log.kind),
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(18.dp),
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = log.note.ifBlank { strings.logKindLabel(log.kind) },
                    color = colors.text,
                    fontFamily = fontFamilyFor(lang),
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.5.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${strings.logKindLabel(log.kind)} · ${dateFmt.format(Date(log.ts))}",
                    color = colors.textMuted,
                    fontFamily = fontFamilyFor(lang),
                    fontSize = 11.5.sp,
                )
            }
            if (log.costInr > 0.0) {
                Text(
                    text = formatInr(log.costInr),
                    color = colors.text,
                    fontFamily = LexendFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                )
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = strings.deletePlot,
                    tint = colors.textMuted,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun CustomTaskRow(
    task: CustomTask,
    sprayRiskToday: Boolean,
    reminderEnabled: Boolean,
    lang: AppLanguage,
    strings: ShivarStrings,
    onToggleDone: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = LocalShivarColors.current
    val dateFmt = remember(lang) { SimpleDateFormat("d MMM", lang.locale) }
    val diffDays = ((task.dueTs - System.currentTimeMillis()) / 86_400_000L).toInt()
    val dueLabel = when {
        diffDays <= 0 -> strings.today
        diffDays == 1 -> strings.tomorrow
        else -> dateFmt.format(Date(task.dueTs))
    }

    ShivarCard(
        borderColor = if (!task.done && task.isSpray && sprayRiskToday) colors.amber.copy(alpha = 0.6f) else colors.border,
        padding = 12.dp,
        onClick = onToggleDone,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = if (task.done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (task.done) colors.positive else colors.accent,
                modifier = Modifier.size(22.dp),
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = task.title,
                    color = if (task.done) colors.textMuted else colors.text,
                    fontFamily = fontFamilyFor(lang),
                    fontWeight = if (task.done) FontWeight.Medium else FontWeight.SemiBold,
                    fontSize = 13.5.sp,
                    textDecoration = if (task.done) TextDecoration.LineThrough else TextDecoration.None,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = dueLabel,
                        color = colors.textMuted,
                        fontFamily = LexendFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 11.5.sp,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                    )
                    if (task.isSpray) {
                        StatusPill(
                            label = if (!task.done && sprayRiskToday) strings.sprayRiskBadge else strings.sprayLabel,
                            textColor = if (!task.done && sprayRiskToday) colors.warn else colors.info,
                            backgroundColor = if (!task.done && sprayRiskToday) colors.warnBg else colors.infoBg,
                            lang = lang,
                        )
                    }
                    if (!task.done && reminderEnabled && !task.notificationId.isNullOrBlank()) {
                        StatusPill(
                            label = "7 AM",
                            textColor = colors.accent,
                            backgroundColor = colors.accentTint,
                            lang = AppLanguage.EN,
                            icon = Icons.Rounded.NotificationsActive,
                        )
                    }
                }
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = strings.deletePlot,
                    tint = colors.textMuted,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun EmptyPlannerView(
    lang: AppLanguage,
    strings: ShivarStrings,
    onQuickStart: (PlannerCrop) -> Unit,
) {
    val colors = LocalShivarColors.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = 12.dp,
            bottom = ShivarSpace.dockClearance + 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = strings.plannerQuickTitle,
                    color = colors.text,
                    fontFamily = fontFamilyFor(lang),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp,
                )
                Text(
                    text = strings.plannerEmptyDesc,
                    color = colors.textMuted,
                    fontFamily = fontFamilyFor(lang),
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp,
                )
            }
        }
        items(PlannerCrop.entries, key = { "quick-${it.wireName}" }) { crop ->
            val profile = AgronomySchedules.profileFor(crop)
            ShivarCard(onClick = { onQuickStart(crop) }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(ShivarRadius.input))
                            .background(colors.accentTint),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = cropIconFor(crop),
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = strings.plannerCropLabel(crop),
                            color = colors.text,
                            fontFamily = fontFamilyFor(lang),
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.5.sp,
                        )
                        Text(
                            text = profile.variety.get(lang),
                            color = colors.textMuted,
                            fontFamily = fontFamilyFor(lang),
                            fontSize = 12.sp,
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = strings.addPlot,
                        tint = colors.accent,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
    }
}

private fun logKindIcon(kind: LogKind): ImageVector = when (kind) {
    LogKind.WATER -> Icons.Rounded.WaterDrop
    LogKind.FERTILIZER -> Icons.Rounded.Science
    LogKind.SPRAY -> Icons.Rounded.BugReport
    LogKind.LABOR -> Icons.Rounded.People
    LogKind.OTHER -> Icons.AutoMirrored.Rounded.ReceiptLong
}

private fun nearestModalRate(records: List<MandiRecord>): Double? {
    if (records.isEmpty()) return null
    val fresh = records.filter { !it.stale && it.distanceKm != null }
    val pool = fresh.ifEmpty { records }
    val best = pool.sortedWith(
        compareBy<MandiRecord> { it.distanceKm ?: 9999.0 }.thenByDescending { it.modal },
    ).firstOrNull()
    return best?.modal?.takeIf { it > 0.0 }
}

private fun parseDateLabel(isoDate: String, fmt: SimpleDateFormat): String {
    return runCatching {
        val parser = SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
        val parsed = parser.parse(isoDate) ?: return isoDate
        fmt.format(parsed)
    }.getOrDefault(isoDate)
}

private fun sharePlotLedger(context: Context, text: String) {
    val whatsappIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
        setPackage("com.whatsapp")
    }
    try {
        context.startActivity(whatsappIntent)
    } catch (_: Exception) {
        val chooser = Intent.createChooser(
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, text)
            },
            null,
        )
        context.startActivity(chooser)
    }
}
