package com.shivar.krishimitra.ui.schemes

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shivar.krishimitra.core.i18n.AppLanguage
import com.shivar.krishimitra.core.i18n.AppStrings
import com.shivar.krishimitra.core.tts.LocalShivarTts
import com.shivar.krishimitra.core.voice.VoiceMicButton
import com.shivar.krishimitra.core.voice.rememberVoiceInputLauncher
import com.shivar.krishimitra.data.model.GovtScheme
import com.shivar.krishimitra.data.model.MonthlyRainfallPoint
import com.shivar.krishimitra.data.model.SoilNutrientStatus
import com.shivar.krishimitra.data.model.SoilRainfallResponse
import com.shivar.krishimitra.data.repository.ShivarRepository
import com.shivar.krishimitra.ui.components.AppHeader
import com.shivar.krishimitra.ui.components.ShivarCard
import com.shivar.krishimitra.ui.theme.LexendFontFamily
import com.shivar.krishimitra.ui.theme.LocalShivarColors
import com.shivar.krishimitra.ui.theme.ShivarMotion
import com.shivar.krishimitra.ui.theme.ShivarRadius
import com.shivar.krishimitra.ui.theme.fontFamilyFor
import com.shivar.krishimitra.ui.theme.rememberReducedMotion
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SchemesAndSoilScreen(
    repo: ShivarRepository,
    lang: AppLanguage,
    onLangChange: (AppLanguage) -> Unit,
    onBack: () -> Unit,
    initialTab: Int = 0,
    highlightSchemeId: String? = null,
) {
    val colors = LocalShivarColors.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val tts = LocalShivarTts.current
    val isSpeaking by (tts?.isSpeaking?.collectAsState() ?: remember { mutableStateOf(false) })

    var activeTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 1)) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("all") }
    var expandedSchemeId by remember(highlightSchemeId) { mutableStateOf(highlightSchemeId) }
    var isRefreshing by remember { mutableStateOf(false) }

    val schemes by remember(repo, lang) { repo.observeSchemes(lang) }.collectAsState(initial = emptyList())
    val soilRainfall by remember(repo, lang) { repo.observeSoilRainfall(lang) }.collectAsState(initial = null)

    suspend fun refresh(force: Boolean) {
        if (force) isRefreshing = true
        val sJob = scope.async { repo.syncSchemes(lang, forceRefresh = force) }
        val srJob = scope.async { repo.syncSoilRainfall(lang, forceRefresh = force) }
        sJob.await()
        srJob.await()
        isRefreshing = false
    }

    LaunchedEffect(lang) {
        refresh(force = false)
    }

    val startVoiceSearch = rememberVoiceInputLauncher(
        lang = lang,
        prompt = when (lang) {
            AppLanguage.MR -> "योजना शोधा (उदा. ठिबक, पीक विमा)"
            AppLanguage.HI -> "योजना खोजें (उदा. ड्रिप, फसल बीमा)"
            AppLanguage.EN -> "Search schemes (e.g. drip, insurance)"
        },
    ) { spoken ->
        searchQuery = spoken
    }

    val screenTitle = when (lang) {
        AppLanguage.MR -> "योजना, माती व पाऊस"
        AppLanguage.HI -> "योजनाएं, मिट्टी व वर्षा"
        AppLanguage.EN -> "Schemes & Soil"
    }
    val tabSchemes = when (lang) {
        AppLanguage.MR -> "शासकीय योजना"
        AppLanguage.HI -> "सरकारी योजनाएं"
        AppLanguage.EN -> "Govt Schemes"
    }
    val tabSoil = when (lang) {
        AppLanguage.MR -> "माती व पाऊस"
        AppLanguage.HI -> "मिट्टी व वर्षा"
        AppLanguage.EN -> "Soil & Rainfall"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg),
    ) {
        AppHeader(
            lang = lang,
            onLangChange = onLangChange,
            title = screenTitle,
            onBack = onBack,
            bottomContent = {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(ShivarRadius.pill))
                        .background(colors.surfaceSubtle)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    listOf(
                        tabSchemes to Icons.Rounded.AccountBalance,
                        tabSoil to Icons.Rounded.Layers,
                    ).forEachIndexed { idx, (label, icon) ->
                        val active = activeTab == idx
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 44.dp)
                                .clip(RoundedCornerShape(ShivarRadius.pill))
                                .clickable {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    activeTab = idx
                                },
                            shape = RoundedCornerShape(ShivarRadius.pill),
                            color = if (active) colors.surface else Color.Transparent,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (active) colors.accent else colors.textMuted,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = label,
                                    color = if (active) colors.text else colors.textMuted,
                                    fontFamily = fontFamilyFor(lang),
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            },
        )

        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = { scope.launch { refresh(force = true) } },
            modifier = Modifier.fillMaxSize(),
        ) {
            if (activeTab == 0) {
                val filtered = remember(schemes, selectedCategory, searchQuery) {
                    SchemeFilter.filter(schemes, selectedCategory, searchQuery)
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 18.dp,
                        end = 18.dp,
                        top = 10.dp,
                        bottom = 32.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item(key = "scheme_controls") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(ShivarRadius.pill),
                                    color = colors.accentTint,
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CloudDone,
                                            contentDescription = null,
                                            tint = colors.accent,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Text(
                                            text = when (lang) {
                                                AppLanguage.MR -> "ऑफलाइन सेव्ह · ${schemes.size} योजना"
                                                AppLanguage.HI -> "ऑफ़लाइन सेव · ${schemes.size} योजनाएं"
                                                AppLanguage.EN -> "Saved Offline · ${schemes.size} schemes"
                                            },
                                            color = colors.accent,
                                            fontFamily = fontFamilyFor(lang),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.5.sp,
                                            style = TextStyle(fontFeatureSettings = "tnum"),
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                singleLine = true,
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Search,
                                        contentDescription = null,
                                        tint = colors.textMuted,
                                        modifier = Modifier.size(18.dp),
                                    )
                                },
                                trailingIcon = {
                                    VoiceMicButton(
                                        onClick = startVoiceSearch,
                                        contentDescription = "Voice search schemes",
                                        modifier = Modifier
                                            .padding(end = 6.dp)
                                            .size(36.dp),
                                    )
                                },
                                placeholder = {
                                    Text(
                                        text = when (lang) {
                                            AppLanguage.MR -> "ठिबक, सौर पंप, पीक विमा, PM-KISAN..."
                                            AppLanguage.HI -> "ड्रिप, सोलर पंप, फसल बीमा, PM-KISAN..."
                                            AppLanguage.EN -> "Search drip, solar pump, insurance..."
                                        },
                                        color = colors.textMuted,
                                        fontFamily = fontFamilyFor(lang),
                                        fontSize = 13.sp,
                                    )
                                },
                                shape = RoundedCornerShape(ShivarRadius.input),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = colors.surface,
                                    unfocusedContainerColor = colors.surface,
                                    focusedBorderColor = colors.accent,
                                    unfocusedBorderColor = colors.border,
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            )

                            SchemeCategoryChips(
                                selected = selectedCategory,
                                lang = lang,
                                onSelect = { selectedCategory = it },
                            )
                        }
                    }

                    if (filtered.isEmpty()) {
                        item(key = "empty") {
                            ShivarCard(cornerRadius = ShivarRadius.card, padding = 20.dp) {
                                Text(
                                    text = when (lang) {
                                        AppLanguage.MR -> "जुळणारी योजना सापडली नाही."
                                        AppLanguage.HI -> "कोई मिलती हुई योजना नहीं मिली।"
                                        AppLanguage.EN -> "No matching schemes found."
                                    },
                                    color = colors.textMuted,
                                    fontFamily = fontFamilyFor(lang),
                                    fontSize = 14.sp,
                                )
                            }
                        }
                    } else {
                        items(filtered, key = { it.id }) { scheme ->
                            SchemeCard(
                                scheme = scheme,
                                expanded = expandedSchemeId == scheme.id,
                                lang = lang,
                                isSpeaking = isSpeaking,
                                onToggleExpand = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    expandedSchemeId = if (expandedSchemeId == scheme.id) null else scheme.id
                                },
                                onSpeak = {
                                    if (isSpeaking) {
                                        tts?.stop()
                                    } else {
                                        val script = buildList {
                                            add(scheme.name)
                                            add(scheme.benefitBadge)
                                            add(scheme.summary)
                                            if (scheme.documents.isNotEmpty()) {
                                                add(scheme.documents.joinToString(", "))
                                            }
                                            if (scheme.applySteps.isNotEmpty()) {
                                                add(scheme.applySteps.joinToString(". "))
                                            }
                                        }.joinToString(". ")
                                        tts?.speak(script, lang)
                                    }
                                },
                                onShare = {
                                    val msg = buildString {
                                        append("${scheme.name} (${scheme.benefitBadge})\n")
                                        append("${scheme.summary}\n")
                                        if (scheme.portalUrl.isNotBlank()) append("\n${scheme.portalUrl}")
                                    }
                                    val send = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, msg)
                                    }
                                    runCatching {
                                        context.startActivity(Intent.createChooser(send, scheme.name))
                                    }
                                },
                                onOpenPortal = { url ->
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                    }
                                },
                            )
                        }
                    }

                    item(key = "nav_pad") { Spacer(modifier = Modifier.navigationBarsPadding()) }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 18.dp,
                        end = 18.dp,
                        top = 10.dp,
                        bottom = 32.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    val data = soilRainfall
                    if (data == null) {
                        item(key = "soil_loading") {
                            ShivarCard(cornerRadius = ShivarRadius.card, padding = 20.dp) {
                                Text(
                                    text = when (lang) {
                                        AppLanguage.MR -> "चाळीसगाव माती व पाऊस माहिती लोड होत आहे..."
                                        AppLanguage.HI -> "चालीसगांव मिट्टी और वर्षा डेटा लोड हो रहा है..."
                                        AppLanguage.EN -> "Loading Chalisgaon soil & rainfall data..."
                                    },
                                    color = colors.textMuted,
                                    fontFamily = fontFamilyFor(lang),
                                    fontSize = 14.sp,
                                )
                            }
                        }
                    } else {
                        item(key = "live_hero") {
                            SoilLiveHeroCard(
                                data = data,
                                lang = lang,
                                isSpeaking = isSpeaking,
                                onToggleSpeak = {
                                    if (isSpeaking) tts?.stop()
                                    else tts?.speak("${data.region}. ${data.soil.soilType}. ${data.fieldAdvisory}", lang)
                                },
                            )
                        }
                        item(key = "soil_profile") {
                            SoilHealthProfileCard(
                                data = data,
                                lang = lang,
                                onOpenPortal = { url ->
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                    }
                                },
                            )
                        }
                        item(key = "rainfall_chart") {
                            MonthlyRainfallChartCard(
                                normals = data.monthlyNormals,
                                currentMonth = data.currentMonth,
                                annualNormalMm = data.annualNormalMm,
                                lang = lang,
                            )
                        }
                    }
                    item(key = "soil_nav_pad") { Spacer(modifier = Modifier.navigationBarsPadding()) }
                }
            }
        }
    }
}

@Composable
private fun SchemeCategoryChips(
    selected: String,
    lang: AppLanguage,
    onSelect: (String) -> Unit,
) {
    val colors = LocalShivarColors.current
    val items = remember(lang) {
        listOf(
            "all" to when (lang) {
                AppLanguage.MR -> "सर्व"
                AppLanguage.HI -> "सभी"
                AppLanguage.EN -> "All"
            },
            "income" to when (lang) {
                AppLanguage.MR -> "आर्थिक मदत / कर्ज"
                AppLanguage.HI -> "आय / ऋण"
                AppLanguage.EN -> "Income / KCC"
            },
            "irrigation" to when (lang) {
                AppLanguage.MR -> "ठिबक / शेततळे"
                AppLanguage.HI -> "ड्रिप / तालाब"
                AppLanguage.EN -> "Irrigation"
            },
            "insurance" to when (lang) {
                AppLanguage.MR -> "पीक विमा"
                AppLanguage.HI -> "फसल बीमा"
                AppLanguage.EN -> "Insurance"
            },
            "machinery" to when (lang) {
                AppLanguage.MR -> "सौर पंप"
                AppLanguage.HI -> "सोलर पंप"
                AppLanguage.EN -> "Solar Pump"
            },
            "horticulture" to when (lang) {
                AppLanguage.MR -> "कांदा चाळ / मल्चिंग"
                AppLanguage.HI -> "चॉल / मल्चिंग"
                AppLanguage.EN -> "Horticulture"
            },
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items.forEach { (key, label) ->
            val active = selected == key
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(ShivarRadius.pill))
                    .clickable { onSelect(key) },
                shape = RoundedCornerShape(ShivarRadius.pill),
                color = if (active) colors.obsidian else colors.surface,
                border = BorderStroke(1.dp, if (active) colors.obsidian else colors.border),
            ) {
                Text(
                    text = label,
                    color = if (active) colors.obsidianText else colors.text,
                    fontFamily = fontFamilyFor(lang),
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 12.5.sp,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun SchemeCard(
    scheme: GovtScheme,
    expanded: Boolean,
    lang: AppLanguage,
    isSpeaking: Boolean,
    onToggleExpand: () -> Unit,
    onSpeak: () -> Unit,
    onShare: () -> Unit,
    onOpenPortal: (String) -> Unit,
) {
    val colors = LocalShivarColors.current
    val strings = AppStrings.forLang(lang)
    val levelLabel = when (scheme.level.lowercase()) {
        "central" -> when (lang) {
            AppLanguage.MR -> "केंद्र शासन"
            AppLanguage.HI -> "केंद्र सरकार"
            AppLanguage.EN -> "Central"
        }
        else -> when (lang) {
            AppLanguage.MR -> "महाराष्ट्र शासन"
            AppLanguage.HI -> "महाराष्ट्र सरकार"
            AppLanguage.EN -> "Maharashtra"
        }
    }

    ShivarCard(
        cornerRadius = ShivarRadius.xl,
        padding = 16.dp,
        onClick = onToggleExpand,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(ShivarRadius.pill))
                            .background(colors.accentTint)
                            .padding(horizontal = 9.dp, vertical = 3.dp),
                    ) {
                        Text(
                            text = scheme.benefitBadge,
                            color = colors.accent,
                            fontFamily = fontFamilyFor(lang),
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(ShivarRadius.tag))
                            .background(colors.surfaceSubtle)
                            .padding(horizontal = 7.dp, vertical = 3.dp),
                    ) {
                        Text(
                            text = levelLabel,
                            color = colors.textMuted,
                            fontFamily = fontFamilyFor(lang),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 10.5.sp,
                        )
                    }
                }
                val schemeReducedMotion = rememberReducedMotion()
                val schemeChevronRot by animateFloatAsState(
                    targetValue = if (expanded) 180f else 0f,
                    animationSpec = tween(
                        durationMillis = if (schemeReducedMotion) 0 else 200,
                        easing = ShivarMotion.EaseOut,
                    ),
                    label = "schemeChevronRot",
                )
                Icon(
                    imageVector = Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = colors.textMuted,
                    modifier = Modifier
                        .size(22.dp)
                        .graphicsLayer { rotationZ = schemeChevronRot },
                )
            }

            Text(
                text = scheme.name,
                color = colors.text,
                fontFamily = fontFamilyFor(lang),
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                lineHeight = 22.sp,
            )

            Text(
                text = scheme.summary,
                color = colors.textMuted,
                fontFamily = fontFamilyFor(lang),
                fontSize = 13.sp,
                lineHeight = 18.5.sp,
            )

            if (scheme.deadline.isNotBlank()) {
                Text(
                    text = scheme.deadline,
                    color = colors.gold,
                    fontFamily = fontFamilyFor(lang),
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.5.sp,
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(tween(ShivarMotion.MediumMs, easing = ShivarMotion.EaseOut)) +
                    fadeIn(tween(180, easing = ShivarMotion.EaseOut)),
                exit = shrinkVertically(tween(ShivarMotion.ExitMs, easing = ShivarMotion.EaseOut)) +
                    fadeOut(tween(140, easing = ShivarMotion.EaseOut)),
            ) {
                Column(
                    modifier = Modifier.padding(top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    HorizontalDivider(color = colors.border, thickness = 1.dp)

                    if (scheme.eligibility.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(
                                text = when (lang) {
                                    AppLanguage.MR -> "पात्रता"
                                    AppLanguage.HI -> "पात्रता"
                                    AppLanguage.EN -> "Eligibility"
                                },
                                color = colors.text,
                                fontFamily = fontFamilyFor(lang),
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                            )
                            scheme.eligibility.forEach { pt ->
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = colors.accent,
                                        modifier = Modifier
                                            .padding(top = 2.dp)
                                            .size(15.dp),
                                    )
                                    Text(
                                        text = pt,
                                        color = colors.textMuted,
                                        fontFamily = fontFamilyFor(lang),
                                        fontSize = 12.5.sp,
                                        lineHeight = 18.sp,
                                    )
                                }
                            }
                        }
                    }

                    if (scheme.documents.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = when (lang) {
                                    AppLanguage.MR -> "आवश्यक कागदपत्रे"
                                    AppLanguage.HI -> "आवश्यक दस्तावेज"
                                    AppLanguage.EN -> "Documents Needed"
                                },
                                color = colors.text,
                                fontFamily = fontFamilyFor(lang),
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                scheme.documents.forEach { doc ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(ShivarRadius.tag))
                                            .background(colors.surfaceSubtle)
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Description,
                                            contentDescription = null,
                                            tint = colors.accent,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Text(
                                            text = doc,
                                            color = colors.text,
                                            fontFamily = fontFamilyFor(lang),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (scheme.applySteps.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = when (lang) {
                                    AppLanguage.MR -> "अर्ज कसा करावा"
                                    AppLanguage.HI -> "आवेदन कैसे करें"
                                    AppLanguage.EN -> "How to Apply"
                                },
                                color = colors.text,
                                fontFamily = fontFamilyFor(lang),
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                            )
                            scheme.applySteps.forEachIndexed { idx, step ->
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(21.dp)
                                            .clip(CircleShape)
                                            .background(colors.obsidian),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = "${idx + 1}",
                                            color = colors.obsidianText,
                                            fontFamily = LexendFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.5.sp,
                                        )
                                    }
                                    Text(
                                        text = step,
                                        color = colors.text,
                                        fontFamily = fontFamilyFor(lang),
                                        fontSize = 12.5.sp,
                                        lineHeight = 18.sp,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }

                    if (scheme.helpline.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Call,
                                contentDescription = null,
                                tint = colors.textMuted,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "${
                                    when (lang) {
                                        AppLanguage.MR -> "हेल्पलाइन"
                                        AppLanguage.HI -> "हेल्पलाइन"
                                        AppLanguage.EN -> "Helpline"
                                    }
                                }: ${scheme.helpline}",
                                color = colors.textMuted,
                                fontFamily = fontFamilyFor(lang),
                                fontSize = 12.sp,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(ShivarRadius.pill))
                                .clickable(onClick = onSpeak),
                            shape = RoundedCornerShape(ShivarRadius.pill),
                            color = colors.surfaceSubtle,
                            border = BorderStroke(1.dp, colors.border),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isSpeaking) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = strings.listen,
                                    tint = colors.accent,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                        }
                        Surface(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(ShivarRadius.pill))
                                .clickable(onClick = onShare),
                            shape = RoundedCornerShape(ShivarRadius.pill),
                            color = colors.surfaceSubtle,
                            border = BorderStroke(1.dp, colors.border),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = "Share",
                                    tint = colors.text,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        if (scheme.portalUrl.isNotBlank()) {
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(ShivarRadius.pill))
                                    .clickable { onOpenPortal(scheme.portalUrl) },
                                shape = RoundedCornerShape(ShivarRadius.pill),
                                color = colors.accent,
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    Text(
                                        text = when (lang) {
                                            AppLanguage.MR -> "अधिकृत पोर्टल उघडा"
                                            AppLanguage.HI -> "आधिकारिक पोर्टल खोलें"
                                            AppLanguage.EN -> "Open Official Portal"
                                        },
                                        color = Color.White,
                                        fontFamily = fontFamilyFor(lang),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(15.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SoilLiveHeroCard(
    data: SoilRainfallResponse,
    lang: AppLanguage,
    isSpeaking: Boolean,
    onToggleSpeak: () -> Unit,
) {
    val colors = LocalShivarColors.current
    val statusColor = when (data.moistureStatus) {
        "dry" -> Color(0xFFFBBF24)
        "wet" -> Color(0xFF60A5FA)
        else -> colors.dockActiveDot
    }
    val statusLabel = when (data.moistureStatus) {
        "dry" -> when (lang) {
            AppLanguage.MR -> "कोरडी माती"
            AppLanguage.HI -> "सूखी मिट्टी"
            AppLanguage.EN -> "Dry Topsoil"
        }
        "wet" -> when (lang) {
            AppLanguage.MR -> "अधिक ओलावा"
            AppLanguage.HI -> "अधिक नमी"
            AppLanguage.EN -> "High Moisture"
        }
        else -> when (lang) {
            AppLanguage.MR -> "योग्य ओलावा"
            AppLanguage.HI -> "संतुलित नमी"
            AppLanguage.EN -> "Optimal Moisture"
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(ShivarRadius.hero))
            .background(
                Brush.linearGradient(
                    colors = listOf(colors.obsidian, colors.obsidianSoft),
                ),
            )
            .padding(18.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = data.region,
                        color = Color(0xFFB7DEC4),
                        fontFamily = fontFamilyFor(lang),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                    )
                    Text(
                        text = data.soil.soilType,
                        color = Color.White,
                        fontFamily = fontFamilyFor(lang),
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                    )
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.14f))
                        .clickable(onClick = onToggleSpeak),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isSpeaking) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                HeroMiniTile(
                    icon = Icons.Rounded.WaterDrop,
                    label = when (lang) {
                        AppLanguage.MR -> "माती ओलावा"
                        AppLanguage.HI -> "मिट्टी नमी"
                        AppLanguage.EN -> "Moisture"
                    },
                    value = data.soilMoisturePct?.let { "${it.roundToInt()}%" } ?: "—",
                    lang = lang,
                    modifier = Modifier.weight(1f),
                )
                HeroMiniTile(
                    icon = Icons.Rounded.Thermostat,
                    label = when (lang) {
                        AppLanguage.MR -> "माती तापमान"
                        AppLanguage.HI -> "मिट्टी तापमान"
                        AppLanguage.EN -> "Soil Temp"
                    },
                    value = data.soilTempC?.let { "${it.roundToInt()}°C" } ?: "—",
                    lang = lang,
                    modifier = Modifier.weight(1f),
                )
                HeroMiniTile(
                    icon = Icons.Rounded.Layers,
                    label = when (lang) {
                        AppLanguage.MR -> "मागील ३० दि."
                        AppLanguage.HI -> "पिछले 30 दि."
                        AppLanguage.EN -> "30d Rain"
                    },
                    value = "${data.rain30dMm.roundToInt()} mm",
                    lang = lang,
                    modifier = Modifier.weight(1f),
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(ShivarRadius.input))
                    .background(Color.White.copy(alpha = 0.1f))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .padding(top = 5.dp)
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(statusColor),
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = statusLabel,
                        color = statusColor,
                        fontFamily = fontFamilyFor(lang),
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp,
                    )
                    Text(
                        text = data.fieldAdvisory,
                        color = Color.White.copy(alpha = 0.92f),
                        fontFamily = fontFamilyFor(lang),
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroMiniTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    lang: AppLanguage,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(ShivarRadius.input))
            .background(Color.White.copy(alpha = 0.1f))
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        val colors = LocalShivarColors.current
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.brightAccent,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = value,
            style = TextStyle(
                fontFamily = LexendFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 17.sp,
                fontFeatureSettings = "tnum",
            ),
            color = Color.White,
            maxLines = 1,
        )
        Text(
            text = label,
            color = Color(0xFFB7DEC4),
            fontFamily = fontFamilyFor(lang),
            fontSize = 10.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SoilHealthProfileCard(
    data: SoilRainfallResponse,
    lang: AppLanguage,
    onOpenPortal: (String) -> Unit,
) {
    val colors = LocalShivarColors.current
    ShivarCard(cornerRadius = ShivarRadius.xl, padding = 16.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when (lang) {
                            AppLanguage.MR -> "जळगाव / चाळीसगाव माती आरोग्य"
                            AppLanguage.HI -> "जलगांव / चालीसगांव मृदा स्वास्थ्य"
                            AppLanguage.EN -> "Soil Health Card Profile"
                        },
                        color = colors.text,
                        fontFamily = fontFamilyFor(lang),
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.5.sp,
                    )
                    Text(
                        text = data.soil.source,
                        color = colors.textMuted,
                        fontFamily = fontFamilyFor(lang),
                        fontSize = 11.5.sp,
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(ShivarRadius.pill))
                        .background(colors.accentTint)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = "pH ${data.soil.phRange}",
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

            // 2-column nutrient status grid
            val rows = data.soil.nutrients.chunked(2)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                rows.forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        pair.forEach { n ->
                            NutrientChip(n = n, lang = lang, modifier = Modifier.weight(1f))
                        }
                        if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }

            HorizontalDivider(color = colors.border, thickness = 1.dp)

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = when (lang) {
                        AppLanguage.MR -> "माती सुधारणा सल्ला"
                        AppLanguage.HI -> "मिट्टी सुधार सुझाव"
                        AppLanguage.EN -> "Soil Care Recommendations"
                    },
                    color = colors.text,
                    fontFamily = fontFamilyFor(lang),
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                )
                data.soil.tips.forEach { tip ->
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(14.dp),
                        )
                        Text(
                            text = tip,
                            color = colors.textMuted,
                            fontFamily = fontFamilyFor(lang),
                            fontSize = 12.5.sp,
                            lineHeight = 18.sp,
                        )
                    }
                }
            }

            if (data.soil.portalUrl.isNotBlank()) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(RoundedCornerShape(ShivarRadius.pill))
                        .clickable { onOpenPortal(data.soil.portalUrl) },
                    shape = RoundedCornerShape(ShivarRadius.pill),
                    color = colors.surfaceSubtle,
                    border = BorderStroke(1.dp, colors.border),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = when (lang) {
                                AppLanguage.MR -> "Soil Health Card पोर्टल उघडा"
                                AppLanguage.HI -> "मृदा स्वास्थ्य कार्ड पोर्टल खोलें"
                                AppLanguage.EN -> "Open Soil Health Card Portal"
                            },
                            color = colors.text,
                            fontFamily = fontFamilyFor(lang),
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NutrientChip(
    n: SoilNutrientStatus,
    lang: AppLanguage,
    modifier: Modifier = Modifier,
) {
    val colors = LocalShivarColors.current
    val (bg, fg) = when (n.status) {
        "high" -> colors.positiveBg to colors.positive
        "low" -> colors.negBg to colors.neg
        else -> colors.warnBg to colors.warn
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(ShivarRadius.input),
        color = colors.surfaceSubtle,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = n.nutrient,
                color = colors.text,
                fontFamily = fontFamilyFor(lang),
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(ShivarRadius.pill))
                    .background(bg)
                    .padding(horizontal = 7.dp, vertical = 2.dp),
            ) {
                Text(
                    text = n.level,
                    color = fg,
                    fontFamily = fontFamilyFor(lang),
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.5.sp,
                )
            }
        }
    }
}

@Composable
private fun MonthlyRainfallChartCard(
    normals: List<MonthlyRainfallPoint>,
    currentMonth: Int,
    annualNormalMm: Double,
    lang: AppLanguage,
) {
    val colors = LocalShivarColors.current
    val maxMm = (normals.maxOfOrNull { it.normalMm } ?: 200.0).coerceAtLeast(1.0)

    ShivarCard(cornerRadius = ShivarRadius.xl, padding = 16.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when (lang) {
                            AppLanguage.MR -> "जळगाव वार्षिक पाऊस दिनदर्शिका (IMD)"
                            AppLanguage.HI -> "जलगांव वार्षिक वर्षा कैलेंडर (IMD)"
                            AppLanguage.EN -> "IMD Jalgaon Rainfall Calendar"
                        },
                        color = colors.text,
                        fontFamily = fontFamilyFor(lang),
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                    )
                    Text(
                        text = when (lang) {
                            AppLanguage.MR -> "जून–सप्टेंबर मुख्य खरीप पावसाळी काळ"
                            AppLanguage.HI -> "जून–सितंबर मुख्य खरीफ वर्षा अवधि"
                            AppLanguage.EN -> "Peak monsoon sowing: Jun–Sep"
                        },
                        color = colors.textMuted,
                        fontFamily = fontFamilyFor(lang),
                        fontSize = 11.5.sp,
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(ShivarRadius.pill))
                        .background(colors.accentTint)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = "${annualNormalMm.roundToInt()} mm/yr",
                        style = TextStyle(
                            fontFamily = LexendFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp,
                            fontFeatureSettings = "tnum",
                        ),
                        color = colors.accent,
                    )
                }
            }

            val barDefault = colors.accent.copy(alpha = 0.28f)
            val barKharif = colors.accent.copy(alpha = 0.65f)
            val barCurrent = colors.obsidian
            val baselineColor = colors.border

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(132.dp),
            ) {
                if (normals.isEmpty()) return@Canvas
                val slotW = size.width / normals.size
                val barW = (slotW * 0.56f).coerceAtLeast(8.dp.toPx())
                val chartH = size.height - 8.dp.toPx()

                drawLine(
                    color = baselineColor,
                    start = Offset(0f, chartH),
                    end = Offset(size.width, chartH),
                    strokeWidth = 1.dp.toPx(),
                )

                normals.forEachIndexed { idx, pt ->
                    val frac = (pt.normalMm / maxMm).toFloat().coerceIn(0.03f, 1f)
                    val bh = (frac * (chartH - 6.dp.toPx())).coerceAtLeast(4.dp.toPx())
                    val left = idx * slotW + (slotW - barW) / 2f
                    val color = when {
                        pt.month == currentMonth -> barCurrent
                        pt.season == "kharif" -> barKharif
                        else -> barDefault
                    }
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(left, chartH - bh),
                        size = Size(barW, bh),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                normals.forEach { pt ->
                    val isNow = pt.month == currentMonth
                    Text(
                        text = pt.label.take(3),
                        color = if (isNow) colors.text else colors.textMuted,
                        fontFamily = fontFamilyFor(lang),
                        fontWeight = if (isNow) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 9.5.sp,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}
