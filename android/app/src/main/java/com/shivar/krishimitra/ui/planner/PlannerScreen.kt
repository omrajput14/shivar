package com.shivar.krishimitra.ui.planner

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddAlarm
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Umbrella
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
import com.shivar.krishimitra.data.sync.ReminderKind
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

private enum class PlannerSubTab { SCHEDULE, REMINDERS, LEDGER }

private data class TaskPrefill(
    val title: String = "",
    val kind: ReminderKind = ReminderKind.SPRAY,
    val dueTs: Long? = null,
)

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
    onAskAiPlan: (String) -> Unit = {},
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
    var activeSubTab by remember { mutableStateOf(PlannerSubTab.SCHEDULE) }
    var expandedStageIds by remember { mutableStateOf(setOf<String>()) }
    var showSeasonChecklist by remember { mutableStateOf(false) }

    // Android 13+ notification permission state
    var hasNotifPermission by remember {
        mutableStateOf(ReminderScheduler.hasNotificationPermission(context))
    }
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasNotifPermission = granted
    }

    // Live weather & mandi rates
    var weather by remember { mutableStateOf<WeatherResponse?>(null) }
    var liveRates by remember { mutableStateOf<Map<PlannerCrop, Double>>(emptyMap()) }

    // Sheet states
    var showPlotFormSheet by remember { mutableStateOf(false) }
    var plotFormInitialCrop by remember { mutableStateOf(PlannerCrop.BANANA) }
    var plotBeingEdited by remember { mutableStateOf<FarmPlot?>(null) }
    var showLogExpenseSheet by remember { mutableStateOf(false) }
    var showLogSaleSheet by remember { mutableStateOf(false) }
    var taskPrefill by remember { mutableStateOf<TaskPrefill?>(null) }
    var plotPendingDelete by remember { mutableStateOf<FarmPlot?>(null) }

    LaunchedEffect(lang) {
        weather = repo.getWeather(lang).getOrNull()
    }

    LaunchedEffect(plots) {
        val rateMap = mutableMapOf<PlannerCrop, Double>()
        val targetCrops = plots.map { it.crop }.distinct().ifEmpty {
            listOf(PlannerCrop.BANANA, PlannerCrop.COTTON, PlannerCrop.ONION)
        }
        targetCrops.forEach { plannerCrop ->
            val cropType = CropType.fromWire(plannerCrop.wireName)
            repo.getMandi(cropType, SortMode.DISTANCE).getOrNull()?.records
                ?.let { nearestModalRate(it) }
                ?.let { rateMap[plannerCrop] = it }
        }
        liveRates = rateMap
    }

    val activePlot = remember(plots, selectedPlotId) {
        plots.firstOrNull { it.id == selectedPlotId } ?: plots.firstOrNull()
    }
    LaunchedEffect(activePlot?.id) {
        if (activePlot != null && selectedPlotId != activePlot.id) {
            selectedPlotId = activePlot.id
        }
    }

    val logsFlow = remember(activePlot?.id) { activePlot?.let { repo.observeLogs(it.id) } }
    val salesFlow = remember(activePlot?.id) { activePlot?.let { repo.observeSales(it.id) } }
    val tasksFlow = remember(activePlot?.id) { activePlot?.let { repo.observeCustomTasks(it.id) } }

    val logs by (logsFlow?.collectAsState(initial = emptyList()) ?: remember { mutableStateOf(emptyList()) })
    val sales by (salesFlow?.collectAsState(initial = emptyList()) ?: remember { mutableStateOf(emptyList()) })
    val tasks by (tasksFlow?.collectAsState(initial = emptyList()) ?: remember { mutableStateOf(emptyList()) })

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
    val pendingTasks = remember(tasks) { tasks.filter { !it.done }.sortedBy { it.dueTs } }
    val completedTasks = remember(tasks) { tasks.filter { it.done }.sortedByDescending { it.dueTs } }
    val upcoming48hTask = remember(pendingTasks) {
        val cutoff = System.currentTimeMillis() + 48L * 3_600_000L
        pendingTasks.firstOrNull { it.dueTs <= cutoff }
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
                        .clickable {
                            plotBeingEdited = null
                            plotFormInitialCrop = PlannerCrop.BANANA
                            showPlotFormSheet = true
                        },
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
                        onAddPlot = {
                            plotBeingEdited = null
                            plotFormInitialCrop = PlannerCrop.BANANA
                            showPlotFormSheet = true
                        },
                    )
                }
            } else null,
        )

        if (activePlot == null) {
            EmptyPlannerView(
                lang = lang,
                strings = strings,
                onPickCrop = { crop ->
                    plotBeingEdited = null
                    plotFormInitialCrop = crop
                    showPlotFormSheet = true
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

            val activePlotFiltersInitial = remember(activePlot.id) {
                PlotFilterStore.load(context, activePlot.id)
            }
            var plotFilters by remember(activePlot.id) {
                mutableStateOf(activePlotFiltersInitial)
            }
            val updatePlotFilters: (PlotPlanFilters) -> Unit = { next ->
                plotFilters = next
                PlotFilterStore.save(context, activePlot.id, next)
            }
            val seasonSummary = remember(activePlot.crop, activePlot.acres, plotFilters, lang) {
                PlannerFilters.computeSeasonTotalChecklist(activePlot.crop, activePlot.acres, plotFilters, lang)
            }

            // Collapse non-active stages when switching plots so Schedule stays calm & readable
            LaunchedEffect(activePlot.id, currentStage.id) {
                expandedStageIds = setOf(currentStage.id)
                showSeasonChecklist = false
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
                // Calm, focused Plot Header (financial clutter moved cleanly to Ledger tab)
                item(key = "hero-${activePlot.id}") {
                    CompactPlotHeaderCard(
                        plot = activePlot,
                        stages = stages,
                        currentStageIdx = currentStageIdx,
                        currentStage = currentStage,
                        ageDays = ageDays,
                        totalDays = totalDays,
                        sowingDateLabel = sowingDateLabel,
                        harvestDateLabel = harvestDateLabel,
                        hasWeather = todayWeather != null,
                        sprayRiskToday = sprayRiskToday,
                        rainNext48h = rainNext48h,
                        nextSafeDayLabel = nextSafeDayLabel,
                        isSpeaking = isSpeaking,
                        lang = lang,
                        strings = strings,
                        onEditPlot = {
                            plotBeingEdited = activePlot
                            showPlotFormSheet = true
                        },
                        onDeletePlot = { plotPendingDelete = activePlot },
                        onQuickAddReminder = {
                            taskPrefill = TaskPrefill(
                                title = currentStage.title.get(lang),
                                kind = if (currentStage.isSpray) ReminderKind.SPRAY else ReminderKind.FERTILIZER,
                            )
                        },
                        onListenToggle = {
                            if (isSpeaking) {
                                tts?.stop()
                            } else {
                                val scaled = PlannerFinance.scaleDoseForPlot(currentStage, activePlot.acres, lang)
                                val doseSpeech = scaled?.let {
                                    "${strings.doseForPlot}: ${PlannerFinance.formatScaledDoseText(it, lang, includeBags = true)}."
                                }.orEmpty()
                                val spraySpeech = currentStage.sprayGuide?.get(lang).orEmpty()
                                val speech = "${activePlot.name}. ${currentStage.title.get(lang)}. ${currentStage.detail.get(lang)}. $doseSpeech $spraySpeech"
                                tts?.speak(speech, lang)
                            }
                        },
                    )
                }

                // 3-Way Sub-Tab Bar: Schedule | Reminders | Ledger
                item(key = "subtabs") {
                    PlannerSubTabBar(
                        active = activeSubTab,
                        pendingTaskCount = pendingTasks.size,
                        diaryCount = diaryRows.size,
                        lang = lang,
                        onSelect = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            activeSubTab = it
                        },
                    )
                }

                when (activeSubTab) {
                    PlannerSubTab.SCHEDULE -> {
                        item(key = "plan-filters") {
                            PlotPlanFilterRow(
                                filters = plotFilters,
                                lang = lang,
                                onToggleIrrigation = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    updatePlotFilters(plotFilters.copy(irrigation = plotFilters.irrigation.next()))
                                },
                                onToggleSoil = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    updatePlotFilters(plotFilters.copy(soil = plotFilters.soil.next()))
                                },
                                onToggleGoal = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    updatePlotFilters(plotFilters.copy(goal = plotFilters.goal.next()))
                                },
                            )
                        }

                        item(key = "jalgaon-heritage") {
                            val profile = remember(activePlot.crop) { AgronomySchedules.profileFor(activePlot.crop) }
                            ShivarCard(cornerRadius = ShivarRadius.card, padding = 14.dp) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = LocalizedText(
                                            "जळगाव जिल्हा पीक इतिहास व वैशिष्ट्य",
                                            "जलगांव जिला फसल इतिहास व विशेषता",
                                            "Jalgaon District Crop Heritage",
                                        ).get(lang),
                                        color = colors.accent,
                                        fontFamily = fontFamilyFor(lang),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.5.sp,
                                    )
                                    Text(
                                        text = profile.jalgaonHeritage.get(lang),
                                        color = colors.text,
                                        fontFamily = fontFamilyFor(lang),
                                        fontWeight = FontWeight.Normal,
                                        fontSize = 12.5.sp,
                                        lineHeight = 18.sp,
                                    )
                                }
                            }
                        }

                        item(key = "season-checklist") {
                            SeasonBagChecklistCard(
                                summary = seasonSummary,
                                acres = activePlot.acres,
                                filters = plotFilters,
                                expanded = showSeasonChecklist,
                                lang = lang,
                                strings = strings,
                                onToggleExpand = { showSeasonChecklist = !showSeasonChecklist },
                                onAskAiPlan = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    val prompt = PlannerFilters.buildAiMasterplanPrompt(
                                        plot = activePlot,
                                        ageDays = ageDays,
                                        currentStage = currentStage,
                                        filters = plotFilters,
                                        lang = lang,
                                    )
                                    onAskAiPlan(prompt)
                                },
                            )
                        }

                        if (upcoming48hTask != null) {
                            item(key = "upcoming-banner") {
                                UpcomingReminderStrip(
                                    task = upcoming48hTask,
                                    sprayRiskToday = sprayRiskToday,
                                    lang = lang,
                                    strings = strings,
                                    onClick = { activeSubTab = PlannerSubTab.REMINDERS },
                                )
                            }
                        }
                        items(stages, key = { "stage-${it.id}" }) { stage ->
                            val isDone = stage.id in activePlot.doneStageIds
                            val isActive = stage.id == currentStage.id
                            val isExpanded = stage.id in expandedStageIds
                            StageCard(
                                stage = stage,
                                acres = activePlot.acres,
                                filters = plotFilters,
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
                                onSetReminder = {
                                    taskPrefill = TaskPrefill(
                                        title = stage.title.get(lang),
                                        kind = if (stage.isSpray) ReminderKind.SPRAY else ReminderKind.FERTILIZER,
                                    )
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

                    PlannerSubTab.REMINDERS -> {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPermission) {
                            item(key = "notif-perm-banner") {
                                NotificationPermissionBanner(
                                    lang = lang,
                                    onRequestPermission = {
                                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    },
                                )
                            }
                        }

                        item(key = "task-add-btn") {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(ShivarRadius.card))
                                    .clickable {
                                        taskPrefill = TaskPrefill(kind = ReminderKind.SPRAY)
                                    },
                                shape = RoundedCornerShape(ShivarRadius.card),
                                color = colors.accentTint,
                                border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.28f)),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .heightIn(min = 50.dp)
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AddAlarm,
                                        contentDescription = null,
                                        tint = colors.accent,
                                        modifier = Modifier.size(19.dp),
                                    )
                                    Spacer(modifier = Modifier.width(7.dp))
                                    Text(
                                        text = LocalizedText(
                                            "फवारणी / खत रिमाइंडर लावा",
                                            "छिड़काव / खाद रिमाइंडर लगाएं",
                                            "Add Spray / Farm Reminder",
                                        ).get(lang),
                                        color = colors.accent,
                                        fontFamily = fontFamilyFor(lang),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.5.sp,
                                    )
                                }
                            }
                        }

                        if (pendingTasks.isEmpty() && completedTasks.isEmpty()) {
                            item(key = "tasks-empty") {
                                ShivarCard {
                                    Column(
                                        modifier = Modifier.padding(vertical = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Text(
                                            text = strings.noTasksYet,
                                            color = colors.text,
                                            fontFamily = fontFamilyFor(lang),
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 13.5.sp,
                                        )
                                        Text(
                                            text = LocalizedText(
                                                "वेळापत्रकातील कोणत्याही टप्प्यावरून किंवा वरच्या बटणाने फवारणीची आठवण लावा.",
                                                "शेड्यूल के किसी भी चरण से या ऊपर बटन दबाकर छिड़काव रिमाइंडर जोड़ें।",
                                                "Tap Set Reminder on any schedule stage or use the button above.",
                                            ).get(lang),
                                            color = colors.textMuted,
                                            fontFamily = fontFamilyFor(lang),
                                            fontSize = 12.sp,
                                        )
                                    }
                                }
                            }
                        } else {
                            if (pendingTasks.isNotEmpty()) {
                                items(pendingTasks, key = { "task-${it.id}" }) { task ->
                                    CustomTaskRow(
                                        task = task,
                                        sprayRiskToday = sprayRiskToday,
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
                            if (completedTasks.isNotEmpty()) {
                                item(key = "done-header") {
                                    Text(
                                        text = LocalizedText("पूर्ण झालेली कामे", "पूर्ण कार्य", "Completed").get(lang),
                                        color = colors.textMuted,
                                        fontFamily = fontFamilyFor(lang),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        modifier = Modifier.padding(top = 6.dp, start = 4.dp),
                                    )
                                }
                                items(completedTasks, key = { "done-${it.id}" }) { task ->
                                    CustomTaskRow(
                                        task = task,
                                        sprayRiskToday = sprayRiskToday,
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

                    PlannerSubTab.LEDGER -> {
                        item(key = "finance-summary") {
                            PlotFinanceSummaryCard(
                                finance = finance,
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
                            )
                        }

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
                }
            }
        }
    }

    // Add / Edit Plot Modal Sheet
    if (showPlotFormSheet) {
        val editing = plotBeingEdited
        val editFilters = remember(editing?.id) {
            if (editing != null) PlotFilterStore.load(context, editing.id) else PlotPlanFilters()
        }
        AddPlotSheet(
            lang = lang,
            existingPlotCount = plots.size,
            initialCrop = editing?.crop ?: plotFormInitialCrop,
            initialFilters = editFilters,
            editingPlot = editing,
            onDismiss = {
                showPlotFormSheet = false
                plotBeingEdited = null
            },
            onSave = { crop, name, acres, sowingTs, savedFilters ->
                showPlotFormSheet = false
                plotBeingEdited = null
                scope.launch {
                    if (editing != null) {
                        repo.updatePlot(editing.id, crop, name, acres, sowingTs)
                        PlotFilterStore.save(context, editing.id, savedFilters)
                        selectedPlotId = editing.id
                    } else {
                        val created = repo.addPlot(crop = crop, name = name, acres = acres, sowingTs = sowingTs)
                        PlotFilterStore.save(context, created.id, savedFilters)
                        selectedPlotId = created.id
                        activeSubTab = PlannerSubTab.SCHEDULE
                    }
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

    val prefill = taskPrefill
    if (prefill != null && activePlot != null) {
        AddTaskSheet(
            lang = lang,
            crop = activePlot.crop,
            prefillTitle = prefill.title,
            prefillKind = prefill.kind,
            prefillDueTs = prefill.dueTs,
            sprayRiskToday = sprayRiskToday,
            nextSafeDayLabel = nextSafeDayLabel,
            onDismiss = { taskPrefill = null },
            onSave = { title, dueTs, kind, repeatDays, scheduleReminder ->
                taskPrefill = null
                if (scheduleReminder && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPermission) {
                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                val body = "${activePlot.name} (${strings.plannerCropLabel(activePlot.crop)})"
                scope.launch {
                    repo.addCustomTask(
                        plotId = activePlot.id,
                        title = title,
                        dueTs = dueTs,
                        isSpray = kind == ReminderKind.SPRAY,
                        reminderBody = body,
                        kind = kind,
                        repeatDays = repeatDays,
                        alertsEnabled = scheduleReminder,
                    )
                    activeSubTab = PlannerSubTab.REMINDERS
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
private fun CompactPlotHeaderCard(
    plot: FarmPlot,
    stages: List<CropStage>,
    currentStageIdx: Int,
    currentStage: CropStage,
    ageDays: Int,
    totalDays: Int,
    sowingDateLabel: String,
    harvestDateLabel: String,
    hasWeather: Boolean,
    sprayRiskToday: Boolean,
    rainNext48h: Boolean,
    nextSafeDayLabel: String,
    isSpeaking: Boolean,
    lang: AppLanguage,
    strings: ShivarStrings,
    onEditPlot: () -> Unit,
    onDeletePlot: () -> Unit,
    onQuickAddReminder: () -> Unit,
    onListenToggle: () -> Unit,
) {
    val colors = LocalShivarColors.current
    val profile = remember(plot.crop) { AgronomySchedules.profileFor(plot.crop) }
    val heroBg = if (currentStage.isSpray && sprayRiskToday) colors.heroWarnBg else colors.obsidian

    ShivarHeroCard(backgroundColor = heroBg, padding = 16.dp) {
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
                    fontSize = 18.5.sp,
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
                Text(
                    text = "${PlannerFinance.formatQty(plot.acres)} ${strings.acresUnit} · $sowingDateLabel · $ageDays/${totalDays}d",
                    color = colors.obsidianMuted.copy(alpha = 0.9f),
                    fontFamily = LexendFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 11.5.sp,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(
                    onClick = onEditPlot,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.14f)),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = LocalizedText("प्लॉट बदला", "खेत संपादित करें", "Edit Plot").get(lang),
                        tint = colors.obsidianText,
                        modifier = Modifier.size(16.dp),
                    )
                }
                IconButton(
                    onClick = onDeletePlot,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.10f)),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = strings.deletePlot,
                        tint = colors.obsidianMuted,
                        modifier = Modifier.size(17.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Compact Lifecycle Progress Dots
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            stages.forEachIndexed { idx, st ->
                val done = st.id in plot.doneStageIds || idx < currentStageIdx
                val active = idx == currentStageIdx
                Box(
                    modifier = Modifier
                        .size(if (active) 20.dp else 15.dp)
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
                            modifier = Modifier.size(11.dp),
                        )
                    } else if (active) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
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

        // Active Stage Line
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${strings.todayTask} · DAY ${currentStage.fromDay}–${currentStage.toDay}",
                    color = colors.goldBright,
                    fontFamily = fontFamilyFor(lang),
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.5.sp,
                )
                Text(
                    text = currentStage.title.get(lang),
                    color = colors.obsidianText,
                    fontFamily = fontFamilyFor(lang),
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.5.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = "${strings.estHarvest}: $harvestDateLabel",
                color = colors.obsidianMuted,
                fontFamily = fontFamilyFor(lang),
                fontSize = 10.5.sp,
                maxLines = 1,
                modifier = Modifier.padding(start = 8.dp),
            )
        }

        if (hasWeather) {
            Spacer(modifier = Modifier.height(9.dp))
            val isCaution = rainNext48h || sprayRiskToday
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(ShivarRadius.input))
                    .background(if (isCaution) Color(0x33F59E0B) else Color(0x2E4ADE80))
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Icon(
                    imageVector = when {
                        rainNext48h -> Icons.Rounded.Umbrella
                        sprayRiskToday -> Icons.Rounded.WarningAmber
                        else -> Icons.Rounded.Shield
                    },
                    contentDescription = null,
                    tint = if (isCaution) Color(0xFFFDE68A) else colors.dockActiveDot,
                    modifier = Modifier.size(15.dp),
                )
                Text(
                    text = "${strings.nextSafeSpray}: $nextSafeDayLabel",
                    color = if (isCaution) Color(0xFFFDE68A) else colors.dockActiveDot,
                    fontFamily = fontFamilyFor(lang),
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Quick Action Row: + Reminder | Listen
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(ShivarRadius.pill))
                    .clickable(onClick = onQuickAddReminder),
                shape = RoundedCornerShape(ShivarRadius.pill),
                color = colors.brightAccent,
            ) {
                Row(
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddAlarm,
                        contentDescription = null,
                        tint = colors.onBrightAccent,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = LocalizedText("रिमाइंडर लावा", "रिमाइंडर लगाएं", "Set Reminder").get(lang),
                        color = colors.onBrightAccent,
                        fontFamily = fontFamilyFor(lang),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp,
                        maxLines = 1,
                    )
                }
            }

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
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun UpcomingReminderStrip(
    task: CustomTask,
    sprayRiskToday: Boolean,
    lang: AppLanguage,
    strings: ShivarStrings,
    onClick: () -> Unit,
) {
    val colors = LocalShivarColors.current
    val timeFmt = remember(lang) { SimpleDateFormat("d MMM · h:mm a", lang.locale) }
    val warn = task.isSpray && sprayRiskToday
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(ShivarRadius.card))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(ShivarRadius.card),
        color = if (warn) colors.warnBg else colors.accentTint,
        border = BorderStroke(1.dp, if (warn) colors.amber.copy(alpha = 0.45f) else colors.accent.copy(alpha = 0.25f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 13.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = if (warn) Icons.Rounded.WarningAmber else Icons.Rounded.NotificationsActive,
                contentDescription = null,
                tint = if (warn) colors.warn else colors.accent,
                modifier = Modifier.size(18.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = LocalizedText("पुढील रिमाइंडर", "अगला रिमाइंडर", "Upcoming reminder").get(lang),
                    color = if (warn) colors.warn else colors.accentDark,
                    fontFamily = fontFamilyFor(lang),
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.5.sp,
                )
                Text(
                    text = "${task.title} · ${timeFmt.format(Date(task.dueTs))}",
                    color = colors.text,
                    fontFamily = fontFamilyFor(lang),
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (warn) {
                StatusPill(
                    label = strings.sprayRiskBadge,
                    textColor = colors.warn,
                    backgroundColor = colors.surface,
                    lang = lang,
                )
            }
        }
    }
}

@Composable
private fun NotificationPermissionBanner(
    lang: AppLanguage,
    onRequestPermission: () -> Unit,
) {
    val colors = LocalShivarColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(ShivarRadius.card))
            .clickable(onClick = onRequestPermission),
        shape = RoundedCornerShape(ShivarRadius.card),
        color = colors.warnBg,
        border = BorderStroke(1.dp, colors.amber.copy(alpha = 0.45f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 13.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.NotificationsOff,
                contentDescription = null,
                tint = colors.warn,
                modifier = Modifier.size(20.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = LocalizedText(
                        "रिमाइंडर सूचना बंद आहेत",
                        "रिमाइंडर सूचना बंद हैं",
                        "Notification alerts are off",
                    ).get(lang),
                    color = colors.warn,
                    fontFamily = fontFamilyFor(lang),
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.5.sp,
                )
                Text(
                    text = LocalizedText(
                        "फवारणीच्या वेळी सूचना मिळण्यासाठी येथे टॅप करून परवानगी द्या",
                        "छिड़काव अलर्ट पाने के लिए यहां टैप कर अनुमति दें",
                        "Tap here to allow spray & farm alerts",
                    ).get(lang),
                    color = colors.text,
                    fontFamily = fontFamilyFor(lang),
                    fontSize = 11.5.sp,
                )
            }
        }
    }
}

@Composable
private fun PlotFinanceSummaryCard(
    finance: PlannerFinanceSummary,
    lang: AppLanguage,
    strings: ShivarStrings,
    onShareLedger: () -> Unit,
) {
    val colors = LocalShivarColors.current
    val profitPositive = finance.netProfit >= 0.0
    val rateSourceTag = when {
        finance.isRealized -> strings.realizedRevenue
        finance.isLiveRateUsed -> LocalizedText("लाइव्ह भाव", "लाइव भाव", "Live mandi").get(lang)
        else -> LocalizedText("सरासरी अंदाज", "औसत अनुमान", "Baseline est.").get(lang)
    }

    ShivarCard(padding = 14.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LedgerKpiTile(
                    label = strings.totalSpent,
                    value = formatCompactInr(finance.totalSpent),
                    valueColor = colors.text,
                    lang = lang,
                    modifier = Modifier.weight(1f),
                )
                LedgerKpiTile(
                    label = LocalizedText("अंदाजे उत्पादन", "अनुमानित उपज", "Est. Yield").get(lang),
                    value = "${PlannerFinance.formatQty(finance.estYieldQtl)} ${strings.qtl}",
                    valueColor = colors.text,
                    lang = lang,
                    modifier = Modifier.weight(1f),
                )
                LedgerKpiTile(
                    label = if (finance.isRealized) strings.realizedRevenue else strings.estRevenue,
                    value = formatCompactInr(finance.displayRevenue),
                    valueColor = colors.positive,
                    lang = lang,
                    modifier = Modifier.weight(1f),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(ShivarRadius.input))
                        .background(if (profitPositive) colors.positiveSoft else colors.negBg)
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
                            tint = if (profitPositive) colors.positive else colors.neg,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = strings.estNetProfit,
                            color = if (profitPositive) colors.positive else colors.neg,
                            fontFamily = fontFamilyFor(lang),
                            fontWeight = FontWeight.Medium,
                            fontSize = 10.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = PlannerFinance.formatSignedInr(finance.netProfit),
                        color = if (profitPositive) colors.positive else colors.neg,
                        fontFamily = LexendFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        maxLines = 1,
                    )
                    Text(
                        text = rateSourceTag,
                        color = colors.textMuted,
                        fontFamily = fontFamilyFor(lang),
                        fontSize = 10.sp,
                        maxLines = 1,
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(ShivarRadius.input))
                        .background(colors.surfaceSubtle)
                        .padding(horizontal = 11.dp, vertical = 9.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = strings.breakEvenRate,
                        color = colors.textMuted,
                        fontFamily = fontFamilyFor(lang),
                        fontWeight = FontWeight.Medium,
                        fontSize = 10.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = finance.breakEvenPerQtl?.let { "₹${it.toInt()}/qtl" } ?: "—",
                        color = colors.text,
                        fontFamily = LexendFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        maxLines = 1,
                    )
                    Text(
                        text = "₹${finance.effectiveRatePerQtl.toInt()}/qtl",
                        color = colors.textMuted,
                        fontFamily = LexendFontFamily,
                        fontSize = 10.sp,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                    )
                }
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(ShivarRadius.pill))
                    .clickable(onClick = onShareLedger),
                shape = RoundedCornerShape(ShivarRadius.pill),
                color = colors.obsidian,
            ) {
                Row(
                    modifier = Modifier
                        .heightIn(min = 42.dp)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = null,
                        tint = colors.obsidianText,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = strings.sharePlotSummary,
                        color = colors.obsidianText,
                        fontFamily = fontFamilyFor(lang),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun LedgerKpiTile(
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
            .background(colors.surfaceSubtle)
            .padding(horizontal = 9.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = label,
            color = colors.textMuted,
            fontFamily = fontFamilyFor(lang),
            fontSize = 10.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = value,
            color = valueColor,
            fontFamily = LexendFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 13.5.sp,
            maxLines = 1,
            style = TextStyle(fontFeatureSettings = "tnum"),
        )
    }
}

@Composable
private fun PlannerSubTabBar(
    active: PlannerSubTab,
    pendingTaskCount: Int,
    diaryCount: Int,
    lang: AppLanguage,
    onSelect: (PlannerSubTab) -> Unit,
) {
    val colors = LocalShivarColors.current
    val schedLbl = LocalizedText("वेळापत्रक", "शेड्यूल", "Schedule").get(lang)
    val remBase = LocalizedText("रिमाइंडर", "रिमाइंडर", "Reminders").get(lang)
    val ledBase = LocalizedText("हिशोब", "हिसाब", "Ledger").get(lang)
    val tabs = listOf(
        PlannerSubTab.SCHEDULE to schedLbl,
        PlannerSubTab.REMINDERS to if (pendingTaskCount > 0) "$remBase ($pendingTaskCount)" else remBase,
        PlannerSubTab.LEDGER to if (diaryCount > 0) "$ledBase ($diaryCount)" else ledBase,
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(ShivarRadius.pill))
            .background(colors.surfaceSubtle)
            .padding(4.dp),
    ) {
        tabs.forEach { (tab, label) ->
            val selected = tab == active
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 40.dp)
                    .clip(RoundedCornerShape(ShivarRadius.pill))
                    .background(if (selected) colors.surface else Color.Transparent)
                    .clickable { onSelect(tab) }
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    color = if (selected) colors.text else colors.textMuted,
                    fontFamily = fontFamilyFor(lang),
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 12.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun PlotPlanFilterRow(
    filters: PlotPlanFilters,
    lang: AppLanguage,
    onToggleIrrigation: () -> Unit,
    onToggleSoil: () -> Unit,
    onToggleGoal: () -> Unit,
) {
    val colors = LocalShivarColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FilterTogglePill(
            label = filters.irrigation.label.get(lang),
            icon = Icons.Rounded.WaterDrop,
            highlighted = filters.irrigation == IrrigationMode.DRIP,
            lang = lang,
            onClick = onToggleIrrigation,
        )
        FilterTogglePill(
            label = filters.soil.label.get(lang),
            icon = Icons.Rounded.Science,
            highlighted = filters.soil == SoilProfileType.BLACK_HEAVY,
            lang = lang,
            onClick = onToggleSoil,
        )
        FilterTogglePill(
            label = filters.goal.label.get(lang),
            icon = Icons.Rounded.AutoAwesome,
            highlighted = filters.goal == YieldGoalMode.PROGRESSIVE_HIGH,
            lang = lang,
            onClick = onToggleGoal,
        )
        Text(
            text = LocalizedText("(बदलण्यासाठी टॅप)", "(बदलें)", "(tap to change)").get(lang),
            color = colors.textMuted,
            fontFamily = fontFamilyFor(lang),
            fontSize = 10.5.sp,
            modifier = Modifier.padding(start = 2.dp),
        )
    }
}

@Composable
private fun FilterTogglePill(
    label: String,
    icon: ImageVector,
    highlighted: Boolean,
    lang: AppLanguage,
    onClick: () -> Unit,
) {
    val colors = LocalShivarColors.current
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(ShivarRadius.pill))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(ShivarRadius.pill),
        color = if (highlighted) colors.accentTint else colors.surface,
        border = BorderStroke(1.dp, if (highlighted) colors.accent.copy(alpha = 0.35f) else colors.border),
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 34.dp)
                .padding(horizontal = 11.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (highlighted) colors.accent else colors.textMuted,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = label,
                color = if (highlighted) colors.accentDark else colors.text,
                fontFamily = fontFamilyFor(lang),
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.5.sp,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun SeasonBagChecklistCard(
    summary: SeasonInputSummary,
    acres: Double,
    filters: PlotPlanFilters,
    expanded: Boolean,
    lang: AppLanguage,
    strings: ShivarStrings,
    onToggleExpand: () -> Unit,
    onAskAiPlan: () -> Unit,
) {
    val colors = LocalShivarColors.current
    val reducedMotion = rememberReducedMotion()
    val rot by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(if (reducedMotion) 0 else 200, easing = ShivarMotion.EaseOut),
        label = "checklistChevron",
    )

    ShivarCard(
        backgroundColor = colors.surface,
        borderColor = colors.accent.copy(alpha = 0.25f),
        padding = 13.dp,
        onClick = onToggleExpand,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(ShivarRadius.tag))
                    .background(colors.accentTint),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Checklist,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(18.dp),
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = LocalizedText(
                        "संपूर्ण हंगाम खत गोणी यादी (${PlannerFinance.formatQty(acres)} ${strings.acresUnit})",
                        "पूरी फसल खाद बोरी सूची (${PlannerFinance.formatQty(acres)} ${strings.acresUnit})",
                        "Full-Season Bag Checklist (${PlannerFinance.formatQty(acres)} ${strings.acresUnit})",
                    ).get(lang),
                    color = colors.text,
                    fontFamily = fontFamilyFor(lang),
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                )
                Text(
                    text = LocalizedText(
                        "लक्ष्य उत्पादन: ~${PlannerFinance.formatQty(summary.targetYieldQtl)} ${strings.qtl} · ${filters.irrigation.label.get(lang)} + ${filters.goal.label.get(lang)}",
                        "लक्ष्य उपज: ~${PlannerFinance.formatQty(summary.targetYieldQtl)} ${strings.qtl} · ${filters.irrigation.label.get(lang)}",
                        "Target: ~${PlannerFinance.formatQty(summary.targetYieldQtl)} ${strings.qtl} · ${filters.irrigation.label.get(lang)} + ${filters.goal.label.get(lang)}",
                    ).get(lang),
                    color = colors.textMuted,
                    fontFamily = fontFamilyFor(lang),
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = Icons.Rounded.ExpandMore,
                contentDescription = null,
                tint = colors.textMuted,
                modifier = Modifier.size(20.dp).graphicsLayer { rotationZ = rot },
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(tween(ShivarMotion.MediumMs, easing = ShivarMotion.EaseOut)) + fadeIn(),
            exit = shrinkVertically(tween(ShivarMotion.ExitMs, easing = ShivarMotion.EaseOut)) + fadeOut(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                summary.lines.forEach { (label, value) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(ShivarRadius.tag))
                            .background(colors.surfaceSubtle)
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = label,
                            color = colors.text,
                            fontFamily = fontFamilyFor(lang),
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                        )
                        Text(
                            text = value,
                            color = colors.accentDark,
                            fontFamily = fontFamilyFor(lang),
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(ShivarRadius.pill))
                        .clickable(onClick = onAskAiPlan),
                    shape = RoundedCornerShape(ShivarRadius.pill),
                    color = colors.obsidian,
                ) {
                    Row(
                        modifier = Modifier
                            .heightIn(min = 42.dp)
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = colors.dockActiveDot,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = LocalizedText(
                                "कृषिमित्र AI सविस्तर प्लॅन घ्या",
                                "कृषिमित्र AI विस्तृत योजना लें",
                                "Get Tailored AI Plan in KrishiMitra",
                            ).get(lang),
                            color = colors.obsidianText,
                            fontFamily = fontFamilyFor(lang),
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StageCard(
    stage: CropStage,
    acres: Double,
    filters: PlotPlanFilters,
    isDone: Boolean,
    isActive: Boolean,
    isExpanded: Boolean,
    sprayBlocked: Boolean,
    lang: AppLanguage,
    strings: ShivarStrings,
    onToggleDone: () -> Unit,
    onToggleExpand: () -> Unit,
    onSetReminder: () -> Unit,
) {
    val colors = LocalShivarColors.current
    val guidance = remember(stage, acres, filters, lang) {
        PlannerFilters.adaptDoseForFilters(stage, acres, filters, lang)
    }
    val scaled = guidance.scaledDose
    val pumpsText = remember(acres, lang) { PlannerFinance.estimatedSprayPumpsText(acres, lang) }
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

                // Soil / Drip Fertilizer Dose (with accurate 45kg Urea & 50kg DAP/SSP/MOP bag math)
                if (scaled != null) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(ShivarRadius.input))
                            .background(colors.accentTint)
                            .padding(horizontal = 11.dp, vertical = 9.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Row(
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

                        scaled.cautionText?.let { caution ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(ShivarRadius.tag))
                                    .background(colors.warnBg)
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    tint = colors.warn,
                                    modifier = Modifier.size(14.dp).padding(top = 1.dp),
                                )
                                Text(
                                    text = caution,
                                    color = colors.warn,
                                    fontFamily = fontFamilyFor(lang),
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.5.sp,
                                    lineHeight = 16.sp,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }

                        guidance.methodNote?.let { mNote ->
                            Text(
                                text = mNote,
                                color = colors.text.copy(alpha = 0.85f),
                                fontFamily = fontFamilyFor(lang),
                                fontSize = 11.5.sp,
                                lineHeight = 16.sp,
                            )
                        }

                        guidance.soilNote?.let { sNote ->
                            Text(
                                text = sNote,
                                color = colors.accentDark,
                                fontFamily = fontFamilyFor(lang),
                                fontWeight = FontWeight.Medium,
                                fontSize = 11.5.sp,
                                lineHeight = 16.sp,
                            )
                        }
                    }
                }

                // Progressive High-Yield Farmer Practice Tip (ICAR / MPKV / Agrowon growers)
                guidance.progressiveTip?.let { tip ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(ShivarRadius.input))
                            .background(colors.positiveSoft)
                            .padding(horizontal = 11.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = colors.positive,
                            modifier = Modifier.size(16.dp).padding(top = 1.dp),
                        )
                        Text(
                            text = tip,
                            color = colors.positive,
                            fontFamily = fontFamilyFor(lang),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            lineHeight = 17.5.sp,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                // Separate Spray Guide per 15L pump (never falsely multiplies concentration by acres!)
                stage.sprayGuide?.let { guide ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(ShivarRadius.input))
                            .background(if (sprayBlocked) colors.warnBg else colors.surfaceSubtle)
                            .padding(horizontal = 11.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = if (sprayBlocked) colors.warn else colors.info,
                            modifier = Modifier.size(16.dp).padding(top = 1.dp),
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = LocalizedText(
                                    "फवारणी प्रमाण (प्रति १५ लि. पंप)",
                                    "छिड़काव मात्रा (प्रति 15 ली. पंप)",
                                    "Spray Guide (per 15L pump)",
                                ).get(lang),
                                color = if (sprayBlocked) colors.warn else colors.info,
                                fontFamily = fontFamilyFor(lang),
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                            )
                            Text(
                                text = guide.get(lang),
                                color = colors.text,
                                fontFamily = fontFamilyFor(lang),
                                fontWeight = FontWeight.Medium,
                                fontSize = 12.sp,
                                lineHeight = 17.5.sp,
                            )
                            Text(
                                text = pumpsText,
                                color = colors.textMuted,
                                fontFamily = fontFamilyFor(lang),
                                fontSize = 11.sp,
                            )
                        }
                    }
                }

                guidance.waterRuleText?.let { ruleText ->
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
                            text = ruleText,
                            color = colors.text,
                            fontFamily = fontFamilyFor(lang),
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                // 1-Tap Set Reminder button directly inside stage card
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(ShivarRadius.pill))
                        .clickable(onClick = onSetReminder),
                    shape = RoundedCornerShape(ShivarRadius.pill),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.4f)),
                ) {
                    Row(
                        modifier = Modifier
                            .heightIn(min = 38.dp)
                            .padding(horizontal = 13.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AddAlarm,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = LocalizedText(
                                "या टप्प्याचा रिमाइंडर लावा",
                                "इस चरण का रिमाइंडर लगाएं",
                                "Set Reminder for this Stage",
                            ).get(lang),
                            color = colors.accent,
                            fontFamily = fontFamilyFor(lang),
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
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
    lang: AppLanguage,
    strings: ShivarStrings,
    onToggleDone: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = LocalShivarColors.current
    val meta = remember(task.notificationId, task.isSpray) {
        ReminderScheduler.parseMeta(task.notificationId, task.isSpray)
    }
    val dateFmt = remember(lang) { SimpleDateFormat("EEE, d MMM · h:mm a", lang.locale) }
    val isSpray = task.isSpray || meta.kind == ReminderKind.SPRAY
    val riskFlag = !task.done && isSpray && sprayRiskToday &&
        (task.dueTs <= System.currentTimeMillis() + 86_400_000L)

    ShivarCard(
        borderColor = if (riskFlag) colors.amber.copy(alpha = 0.6f) else colors.border,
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
                contentDescription = if (task.done) strings.done else strings.markDone,
                tint = if (task.done) colors.positive else colors.accent,
                modifier = Modifier.size(22.dp),
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                ) {
                    Text(
                        text = dateFmt.format(Date(task.dueTs)),
                        color = colors.textMuted,
                        fontFamily = fontFamilyFor(lang),
                        fontWeight = FontWeight.Medium,
                        fontSize = 11.sp,
                    )
                    StatusPill(
                        label = if (riskFlag) strings.sprayRiskBadge else reminderKindLabel(meta.kind, lang),
                        textColor = if (riskFlag) colors.warn else if (isSpray) colors.info else colors.accent,
                        backgroundColor = if (riskFlag) colors.warnBg else if (isSpray) colors.infoBg else colors.accentTint,
                        lang = lang,
                        icon = if (riskFlag) Icons.Rounded.WarningAmber else reminderKindIcon(meta.kind),
                    )
                    if (meta.repeatDays > 0) {
                        StatusPill(
                            label = LocalizedText(
                                "दर ${meta.repeatDays} दि.",
                                "हर ${meta.repeatDays} दि.",
                                "${meta.repeatDays}d",
                            ).get(lang),
                            textColor = colors.textMuted,
                            backgroundColor = colors.surfaceSubtle,
                            lang = lang,
                            icon = Icons.Rounded.Repeat,
                        )
                    }
                    if (!task.done && meta.alertsEnabled) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(14.dp),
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
    onPickCrop: (PlannerCrop) -> Unit,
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
            ShivarCard(onClick = { onPickCrop(crop) }) {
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
                            text = "${profile.variety.get(lang)} · ${profile.seasonNote.get(lang)}",
                            color = colors.textMuted,
                            fontFamily = fontFamilyFor(lang),
                            fontSize = 11.5.sp,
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
