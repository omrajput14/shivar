package com.shivar.krishimitra.ui.weather

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbCloudy
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shivar.krishimitra.core.i18n.AppLanguage
import com.shivar.krishimitra.core.i18n.AppStrings
import com.shivar.krishimitra.core.tts.LocalShivarTts
import com.shivar.krishimitra.data.model.DiseaseRadarAlert
import com.shivar.krishimitra.data.model.NasaAgroSnapshot
import com.shivar.krishimitra.data.model.SprayWindowSlot
import com.shivar.krishimitra.data.model.WaterBudgetSummary
import com.shivar.krishimitra.data.model.WeatherDay
import com.shivar.krishimitra.data.model.WeatherResponse
import com.shivar.krishimitra.data.repository.ShivarRepository
import com.shivar.krishimitra.ui.components.AppHeader
import com.shivar.krishimitra.ui.components.ShivarCard
import com.shivar.krishimitra.ui.theme.AnimatedStateIcon
import com.shivar.krishimitra.ui.theme.LexendFontFamily
import com.shivar.krishimitra.ui.theme.LocalShivarColors
import com.shivar.krishimitra.ui.theme.ShivarRadius
import com.shivar.krishimitra.ui.theme.ShivarSpace
import com.shivar.krishimitra.ui.theme.fontFamilyFor
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeatherScreen(
    repo: ShivarRepository,
    lang: AppLanguage,
    onLangChange: (AppLanguage) -> Unit,
    onAskAssistant: ((String) -> Unit)? = null,
) {
    val colors = LocalShivarColors.current
    val strings = AppStrings.forLang(lang)
    val tts = LocalShivarTts.current
    val scope = rememberCoroutineScope()

    var weather by remember { mutableStateOf<WeatherResponse?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var isRefreshing by remember { mutableStateOf(false) }
    var hasError by remember { mutableStateOf(false) }

    val ttsSpeakingFlow = tts?.isSpeaking
    val ttsSpeaking by ttsSpeakingFlow?.collectAsState() ?: remember { mutableStateOf(false) }
    var requestedSpeech by remember { mutableStateOf(false) }
    val isSpeakingHere = ttsSpeaking && requestedSpeech

    LaunchedEffect(ttsSpeaking) {
        if (!ttsSpeaking) requestedSpeech = false
    }
    DisposableEffect(Unit) {
        onDispose {
            if (requestedSpeech) {
                tts?.stop()
                requestedSpeech = false
            }
        }
    }

    suspend fun loadWeather(force: Boolean) {
        if (force) {
            isRefreshing = true
        } else if (weather == null) {
            isLoading = true
        }
        val res = repo.getWeather(lang = lang, forceRefresh = force)
        res.onSuccess { data ->
            weather = data
            hasError = false
        }.onFailure {
            if (weather == null) hasError = true
        }
        isLoading = false
        isRefreshing = false
    }

    LaunchedEffect(lang) {
        loadWeather(force = false)
    }

    val days = weather?.days.orEmpty()
    val today = days.firstOrNull()
    val isOffline = weather?.offline == true || weather?.staleCache == true

    val minAll = remember(days) { days.minOfOrNull { it.tempMin } ?: 0.0 }
    val maxAll = remember(days) { days.maxOfOrNull { it.tempMax } ?: 1.0 }
    val span = max(1.0, maxAll - minAll)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg),
    ) {
        AppHeader(
            lang = lang,
            onLangChange = onLangChange,
            title = strings.weatherTitle,
            subtitle = strings.weatherLoc,
        )

        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = { scope.launch { loadWeather(force = true) } },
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
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (isOffline) {
                    item(key = "offline_pill") {
                        Surface(
                            shape = RoundedCornerShape(ShivarRadius.pill),
                            color = colors.warnBg,
                            border = BorderStroke(1.dp, colors.amber.copy(alpha = 0.35f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CloudOff,
                                    contentDescription = null,
                                    tint = colors.warn,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = strings.offlineBadge,
                                    color = colors.warn,
                                    fontFamily = fontFamilyFor(lang),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.5.sp,
                                )
                            }
                        }
                    }
                }

                when {
                    isLoading && days.isEmpty() -> {
                        item(key = "skeleton") {
                            WeatherSkeleton()
                        }
                    }

                    hasError && days.isEmpty() -> {
                        item(key = "error") {
                            ShivarCard(cornerRadius = ShivarRadius.xl, padding = 28.dp) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CloudOff,
                                        contentDescription = null,
                                        tint = colors.textMuted,
                                        modifier = Modifier.size(40.dp),
                                    )
                                    Text(
                                        text = strings.networkError,
                                        color = colors.text,
                                        fontFamily = fontFamilyFor(lang),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        textAlign = TextAlign.Center,
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(ShivarRadius.pill),
                                        color = colors.accent,
                                        modifier = Modifier
                                            .heightIn(min = 46.dp)
                                            .clip(RoundedCornerShape(ShivarRadius.pill))
                                            .clickable {
                                                scope.launch { loadWeather(force = true) }
                                            },
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Refresh,
                                                contentDescription = null,
                                                tint = colors.onAccent,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Text(
                                                text = strings.retry,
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
                    }

                    today != null -> {
                        // 1. Dynamic Editorial Hero Card
                        item(key = "hero") {
                            WeatherHeroCard(
                                today = today,
                                lang = lang,
                                isSpeaking = isSpeakingHere,
                                onToggleSpeech = {
                                    if (isSpeakingHere) {
                                        tts?.stop()
                                        requestedSpeech = false
                                    } else {
                                        val extraSpray = weather?.bestSpraySummary?.takeIf { it.isNotBlank() }?.let { " $it." }.orEmpty()
                                        val extraWater = weather?.waterBudget?.advice?.takeIf { it.isNotBlank() }?.let { " $it" }.orEmpty()
                                        val msg = "${strings.weatherLoc}. ${strings.today} " +
                                            "${today.tempMin.roundToInt()} ${strings.rangeTo} " +
                                            "${today.tempMax.roundToInt()} °C. ${strings.rain} " +
                                            "${today.rainProbPct}%. ${strings.wind} " +
                                            "${today.windMaxKmh.roundToInt()} km/h. ${today.advisory}.$extraSpray$extraWater"
                                        requestedSpeech = true
                                        tts?.speak(msg, lang)
                                    }
                                },
                            )
                        }

                        // 2. 3-Column Bento Metrics Strip
                        item(key = "metrics") {
                            WeatherMetricsStrip(today = today, lang = lang)
                        }

                        // 3. Today's 3-Shift Spray Window Clock
                        val sprayWindows = weather?.sprayWindows.orEmpty()
                        if (sprayWindows.isNotEmpty()) {
                            item(key = "spray_clock") {
                                SprayWindowClockCard(
                                    slots = sprayWindows,
                                    bestSummary = weather?.bestSpraySummary.orEmpty(),
                                    lang = lang,
                                )
                            }
                        }

                        // 4. NASA POWER Satellite Soil, Solar & ET0 Drip Water Budget
                        val nasa = weather?.nasa
                        val waterBudget = weather?.waterBudget
                        if (nasa != null || waterBudget != null) {
                            item(key = "nasa_agro") {
                                NasaAgroIntelligenceCard(
                                    nasa = nasa,
                                    waterBudget = waterBudget,
                                    lang = lang,
                                )
                            }
                        }

                        // 5. Microclimate Pest & Fungal Risk Radar
                        val radar = weather?.diseaseRadar
                        if (radar != null) {
                            item(key = "disease_radar") {
                                MicroclimateRadarCard(
                                    radar = radar,
                                    nasa = nasa,
                                    waterBudget = waterBudget,
                                    lang = lang,
                                    onAskAssistant = onAskAssistant,
                                )
                            }
                        }

                        // 6. 7-Day Thermal Forecast Ledger
                        item(key = "forecast") {
                            ShivarCard(cornerRadius = ShivarRadius.xl, padding = 16.dp) {
                                Column {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(bottom = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = when (lang) {
                                                AppLanguage.MR -> "७-दिवस हवामान अंदाज"
                                                AppLanguage.HI -> "7-दिन मौसम अनुमान"
                                                AppLanguage.EN -> "7-Day Forecast"
                                            },
                                            color = colors.text,
                                            fontFamily = fontFamilyFor(lang),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.5.sp,
                                        )
                                        if (waterBudget != null) {
                                            Text(
                                                text = String.format(
                                                    Locale.US,
                                                    "%s %.0f · ET₀ %.0f mm",
                                                    when (lang) {
                                                        AppLanguage.MR -> "पाऊस"
                                                        AppLanguage.HI -> "बारिश"
                                                        AppLanguage.EN -> "Rain"
                                                    },
                                                    waterBudget.weekRainMm,
                                                    waterBudget.weekEt0Mm,
                                                ),
                                                color = colors.textMuted,
                                                style = TextStyle(
                                                    fontFamily = LexendFontFamily,
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = 11.sp,
                                                    fontFeatureSettings = "tnum",
                                                ),
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                    HorizontalDivider(
                                        thickness = 0.75.dp,
                                        color = colors.border,
                                    )
                                    days.forEachIndexed { index, day ->
                                        ForecastDayRow(
                                            day = day,
                                            isToday = index == 0,
                                            minAll = minAll,
                                            span = span,
                                            lang = lang,
                                        )
                                        if (index != days.lastIndex) {
                                            HorizontalDivider(
                                                thickness = 0.75.dp,
                                                color = colors.border,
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
    }
}

@Composable
private fun WeatherHeroCard(
    today: WeatherDay,
    lang: AppLanguage,
    isSpeaking: Boolean,
    onToggleSpeech: () -> Unit,
) {
    val strings = AppStrings.forLang(lang)
    val isRainy = today.rainProbPct >= 50 || today.weatherCode >= 51 || today.sprayStatus == "rain"
    val isWindy = today.sprayStatus == "wind"
    val isHot = today.tempMax >= 37.0

    val colors = LocalShivarColors.current
    // Gradient adapts to today's spray status & atmospheric condition
    val gradientColors = when {
        isRainy -> listOf(Color(0xFF1E293B), Color(0xFF284252)) // Deep Slate-Pine
        isWindy || isHot -> listOf(Color(0xFF5C280D), Color(0xFF92400E)) // Warm Amber-Pine
        else -> listOf(colors.obsidian, colors.obsidianSoft)
    }

    val conditionLabel = when {
        isRainy -> strings.weatherRain
        isHot -> strings.weatherHot
        today.weatherCode >= 2 -> strings.weatherCloudy
        else -> strings.weatherClear
    }

    val formattedDate = remember(today.date, lang) {
        runCatching {
            val d = LocalDate.parse(today.date)
            d.format(DateTimeFormatter.ofPattern("EEEE, d MMM", lang.locale))
        }.getOrDefault(today.date)
    }

    val verdictDotColor = when {
        today.isSpraySafe -> colors.brightAccent
        isRainy -> Color(0xFF60A5FA)
        else -> Color(0xFFFBBF24)
    }

    val iconTint = if (isRainy) Color(0xFF93C5FD) else Color(0xFFFCD34D)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 14.dp,
                shape = RoundedCornerShape(ShivarRadius.hero),
                ambientColor = Color.Black.copy(alpha = 0.24f),
                spotColor = Color.Black.copy(alpha = 0.24f),
            )
            .clip(RoundedCornerShape(ShivarRadius.hero))
            .background(Brush.linearGradient(gradientColors))
            .padding(20.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = formattedDate,
                        color = Color.White.copy(alpha = 0.76f),
                        fontFamily = fontFamilyFor(lang),
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = conditionLabel,
                        color = Color.White,
                        fontFamily = fontFamilyFor(lang),
                        fontWeight = FontWeight.Bold,
                        fontSize = 19.sp,
                    )
                }

                // Read Aloud circular button
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(
                            if (isSpeaking) Color(0xFFDC2626)
                            else Color.White.copy(alpha = 0.92f),
                        )
                        .clickable(onClick = onToggleSpeech),
                    contentAlignment = Alignment.Center,
                ) {
                    AnimatedStateIcon(targetState = isSpeaking, label = "weatherSpeakIcon") { speaking ->
                        Icon(
                            imageVector = if (speaking) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = if (speaking) strings.stopReading else strings.readAloud,
                            tint = if (speaking) Color.White else colors.onBrightAccent,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            // Huge tabular Lexend temp display + weather icon
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "${today.tempMax.roundToInt()}°",
                        color = Color.White,
                        style = TextStyle(
                            fontFamily = LexendFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 58.sp,
                            lineHeight = 60.sp,
                            letterSpacing = (-2).sp,
                            fontFeatureSettings = "tnum",
                        ),
                    )
                    Text(
                        text = "${strings.minMaxLabel} ${today.tempMin.roundToInt()}° – ${today.tempMax.roundToInt()}°C",
                        color = Color.White.copy(alpha = 0.8f),
                        style = TextStyle(
                            fontFamily = LexendFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.sp,
                            fontFeatureSettings = "tnum",
                        ),
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${strings.rain} ${today.rainProbPct}%  ·  ${strings.wind} ${today.windMaxKmh.roundToInt()} km/h",
                        color = Color.White.copy(alpha = 0.72f),
                        style = TextStyle(
                            fontFamily = LexendFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.5.sp,
                            fontFeatureSettings = "tnum",
                        ),
                    )
                }

                Icon(
                    imageVector = weatherIconFor(today.weatherCode, today.rainProbPct),
                    contentDescription = conditionLabel,
                    tint = iconTint,
                    modifier = Modifier.size(62.dp),
                )
            }

            // Glassy Spray Window & Irrigation Advisory banner
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(ShivarRadius.input))
                    .background(Color.White.copy(alpha = 0.14f))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                Box(
                    modifier = Modifier
                        .padding(top = 5.dp)
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(verdictDotColor),
                )
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = if (today.isSpraySafe) strings.sprayOkLong else strings.sprayAvoidLong,
                        color = Color.White,
                        fontFamily = fontFamilyFor(lang),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp,
                    )
                    if (today.advisory.isNotBlank()) {
                        Text(
                            text = today.advisory,
                            color = Color.White.copy(alpha = 0.88f),
                            fontFamily = fontFamilyFor(lang),
                            fontWeight = FontWeight.Normal,
                            fontSize = 12.5.sp,
                            lineHeight = 17.5.sp,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WeatherMetricsStrip(
    today: WeatherDay,
    lang: AppLanguage,
) {
    val colors = LocalShivarColors.current
    val strings = AppStrings.forLang(lang)

    val verdictLabel = when (today.sprayStatus) {
        "rain" -> when (lang) {
            AppLanguage.MR -> "थांबा - पाऊस"
            AppLanguage.HI -> "रोकें - बारिश"
            AppLanguage.EN -> "Hold - Rain"
        }
        "wind" -> when (lang) {
            AppLanguage.MR -> "थांबा - वारा"
            AppLanguage.HI -> "रोकें - हवा"
            AppLanguage.EN -> "Hold - Wind"
        }
        else -> when (lang) {
            AppLanguage.MR -> "सुरक्षित"
            AppLanguage.HI -> "सुरक्षित"
            AppLanguage.EN -> "Safe"
        }
    }
    val verdictColor = if (today.isSpraySafe) colors.positive else colors.warn
    val verdictBg = if (today.isSpraySafe) colors.positiveBg else colors.warnBg

    val rainMmText = String.format(Locale.US, "%.1f mm", today.rainMm)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Rain Tile
        ShivarCard(
            cornerRadius = ShivarRadius.card,
            padding = 12.dp,
            modifier = Modifier.weight(1f),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(ShivarRadius.tag))
                        .background(colors.infoBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WaterDrop,
                        contentDescription = null,
                        tint = colors.info,
                        modifier = Modifier.size(17.dp),
                    )
                }
                Text(
                    text = "${today.rainProbPct}%",
                    color = colors.text,
                    style = TextStyle(
                        fontFamily = LexendFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp,
                        fontFeatureSettings = "tnum",
                    ),
                )
                Text(
                    text = "${strings.rain} · $rainMmText",
                    color = colors.textMuted,
                    style = TextStyle(
                        fontFamily = LexendFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 10.5.sp,
                        fontFeatureSettings = "tnum",
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // Wind Tile
        ShivarCard(
            cornerRadius = ShivarRadius.card,
            padding = 12.dp,
            modifier = Modifier.weight(1f),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(ShivarRadius.tag))
                        .background(colors.surfaceSubtle),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Air,
                        contentDescription = null,
                        tint = colors.text,
                        modifier = Modifier.size(17.dp),
                    )
                }
                Text(
                    text = "${today.windMaxKmh.roundToInt()}",
                    color = colors.text,
                    style = TextStyle(
                        fontFamily = LexendFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp,
                        fontFeatureSettings = "tnum",
                    ),
                )
                Text(
                    text = "km/h ${strings.wind}",
                    color = colors.textMuted,
                    fontFamily = fontFamilyFor(lang),
                    fontWeight = FontWeight.Medium,
                    fontSize = 10.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // Spray Verdict Tile
        ShivarCard(
            cornerRadius = ShivarRadius.card,
            padding = 12.dp,
            modifier = Modifier.weight(1f),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(ShivarRadius.tag))
                        .background(verdictBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (today.isSpraySafe) Icons.Rounded.Verified else Icons.Rounded.Warning,
                        contentDescription = null,
                        tint = verdictColor,
                        modifier = Modifier.size(17.dp),
                    )
                }
                Text(
                    text = verdictLabel,
                    color = verdictColor,
                    fontFamily = fontFamilyFor(lang),
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.5.sp,
                    lineHeight = 16.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 3.dp),
                )
                Text(
                    text = strings.sprayLabel,
                    color = colors.textMuted,
                    fontFamily = fontFamilyFor(lang),
                    fontWeight = FontWeight.Medium,
                    fontSize = 10.5.sp,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun SprayWindowClockCard(
    slots: List<SprayWindowSlot>,
    bestSummary: String,
    lang: AppLanguage,
) {
    val colors = LocalShivarColors.current
    ShivarCard(cornerRadius = ShivarRadius.xl, padding = 16.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(ShivarRadius.tag))
                        .background(colors.positiveBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = colors.positive,
                        modifier = Modifier.size(16.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when (lang) {
                            AppLanguage.MR -> "आजची फवारणी वेळपत्रिका"
                            AppLanguage.HI -> "आज की छिड़काव समय-सारणी"
                            AppLanguage.EN -> "Today's Spray Window Clock"
                        },
                        color = colors.text,
                        fontFamily = fontFamilyFor(lang),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp,
                    )
                    if (bestSummary.isNotBlank()) {
                        Text(
                            text = bestSummary,
                            color = colors.textMuted,
                            fontFamily = fontFamilyFor(lang),
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                slots.take(3).forEach { slot ->
                    val statusColor = when (slot.status) {
                        "ideal" -> colors.positive
                        "avoid" -> Color(0xFFB91C1C)
                        else -> colors.warn
                    }
                    val statusBg = when (slot.status) {
                        "ideal" -> colors.positiveBg
                        "avoid" -> Color(0xFFFEE2E2)
                        else -> colors.warnBg
                    }
                    val badgeText = when (slot.status) {
                        "ideal" -> when (lang) {
                            AppLanguage.MR -> "योग्य"
                            AppLanguage.HI -> "उत्तम"
                            AppLanguage.EN -> "Ideal"
                        }
                        "avoid" -> when (lang) {
                            AppLanguage.MR -> "टाळा"
                            AppLanguage.HI -> "टालें"
                            AppLanguage.EN -> "Avoid"
                        }
                        else -> when (lang) {
                            AppLanguage.MR -> "सावध"
                            AppLanguage.HI -> "सावधान"
                            AppLanguage.EN -> "Caution"
                        }
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 114.dp)
                            .clip(RoundedCornerShape(ShivarRadius.card))
                            .background(colors.surfaceSubtle)
                            .padding(horizontal = 9.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = slot.label,
                            color = colors.text,
                            fontFamily = fontFamilyFor(lang),
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = slot.timeRange,
                            color = colors.textMuted,
                            style = TextStyle(
                                fontFamily = LexendFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 10.sp,
                                fontFeatureSettings = "tnum",
                            ),
                            maxLines = 1,
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(ShivarRadius.pill))
                                .background(statusBg)
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                        ) {
                            Text(
                                text = badgeText,
                                color = statusColor,
                                fontFamily = fontFamilyFor(lang),
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.5.sp,
                                maxLines = 1,
                            )
                        }
                        Text(
                            text = "${slot.tempC.roundToInt()}° · ${slot.windKmh.roundToInt()} km/h",
                            color = colors.text,
                            style = TextStyle(
                                fontFamily = LexendFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 10.5.sp,
                                fontFeatureSettings = "tnum",
                            ),
                            maxLines = 1,
                        )
                        Text(
                            text = slot.reason,
                            color = colors.textMuted,
                            fontFamily = fontFamilyFor(lang),
                            fontWeight = FontWeight.Normal,
                            fontSize = 10.sp,
                            lineHeight = 13.5.sp,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NasaAgroIntelligenceCard(
    nasa: NasaAgroSnapshot?,
    waterBudget: WaterBudgetSummary?,
    lang: AppLanguage,
) {
    val colors = LocalShivarColors.current
    ShivarCard(cornerRadius = ShivarRadius.xl, padding = 16.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(ShivarRadius.tag))
                            .background(colors.infoBg),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Public,
                            contentDescription = null,
                            tint = colors.info,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    Column {
                        Text(
                            text = when (lang) {
                                AppLanguage.MR -> "NASA उपग्रह माती व पाणी अंदाज"
                                AppLanguage.HI -> "NASA सैटेलाइट मिट्टी व पानी अनुमान"
                                AppLanguage.EN -> "NASA Satellite Soil & Water"
                            },
                            color = colors.text,
                            fontFamily = fontFamilyFor(lang),
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                        )
                        Text(
                            text = if (nasa != null && nasa.obsDate.isNotBlank()) {
                                "${nasa.source.ifBlank { "NASA POWER" }} · ${nasa.obsDate}"
                            } else {
                                "FAO-56 ET₀ Evapotranspiration"
                            },
                            color = colors.textMuted,
                            style = TextStyle(
                                fontFamily = LexendFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 10.5.sp,
                                fontFeatureSettings = "tnum",
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            if (nasa != null) {
                val topPct = nasa.topsoilWetnessPct?.toFloat()?.coerceIn(0f, 100f) ?: 0f
                val rootPct = nasa.rootZoneWetnessPct?.toFloat()?.coerceIn(0f, 100f) ?: 0f

                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    MoistureBarRow(
                        label = when (lang) {
                            AppLanguage.MR -> "वरचा थर ओलावा (0–5 cm)"
                            AppLanguage.HI -> "ऊपरी मिट्टी नमी (0–5 cm)"
                            AppLanguage.EN -> "Topsoil Wetness (0–5 cm)"
                        },
                        pct = topPct,
                        barColor = colors.info,
                        lang = lang,
                    )
                    MoistureBarRow(
                        label = when (lang) {
                            AppLanguage.MR -> "खोल मुळांचा ओलावा (0–100 cm)"
                            AppLanguage.HI -> "गहरी जड़ नमी (0–100 cm)"
                            AppLanguage.EN -> "Root-Zone Wetness (0–100 cm)"
                        },
                        pct = rootPct,
                        barColor = colors.positive,
                        lang = lang,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (waterBudget != null) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(ShivarRadius.card))
                            .background(colors.positiveBg)
                            .padding(11.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Text(
                            text = when (lang) {
                                AppLanguage.MR -> "आजची ठिबक वेळ"
                                AppLanguage.HI -> "आज की ड्रिप अवधि"
                                AppLanguage.EN -> "Drip Runtime"
                            },
                            color = colors.positive,
                            fontFamily = fontFamilyFor(lang),
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                        )
                        Text(
                            text = if (waterBudget.dripHoursToday <= 0.0) {
                                when (lang) {
                                    AppLanguage.MR -> "थांबवा"
                                    AppLanguage.HI -> "रोकें"
                                    AppLanguage.EN -> "Pause"
                                }
                            } else {
                                String.format(Locale.US, "%.1f hrs", waterBudget.dripHoursToday)
                            },
                            color = colors.text,
                            style = TextStyle(
                                fontFamily = LexendFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 17.sp,
                                fontFeatureSettings = "tnum",
                            ),
                        )
                        Text(
                            text = String.format(Locale.US, "ET₀ %.1f mm/day", waterBudget.todayEt0Mm),
                            color = colors.textMuted,
                            style = TextStyle(
                                fontFamily = LexendFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 10.5.sp,
                                fontFeatureSettings = "tnum",
                            ),
                        )
                    }
                }

                if (nasa != null) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(ShivarRadius.card))
                            .background(colors.surfaceSubtle)
                            .padding(11.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Text(
                            text = when (lang) {
                                AppLanguage.MR -> "सूर्यप्रकाश ऊर्जा"
                                AppLanguage.HI -> "सौर प्रकाश ऊर्जा"
                                AppLanguage.EN -> "Solar Energy"
                            },
                            color = colors.textMuted,
                            fontFamily = fontFamilyFor(lang),
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                        )
                        Text(
                            text = nasa.solarMjM2?.let { String.format(Locale.US, "%.1f MJ", it) } ?: "—",
                            color = colors.text,
                            style = TextStyle(
                                fontFamily = LexendFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 17.sp,
                                fontFeatureSettings = "tnum",
                            ),
                        )
                        Text(
                            text = String.format(
                                Locale.US,
                                "30d %.0f / %.0f mm",
                                nasa.rain30dMm,
                                nasa.imdNormal30dMm,
                            ),
                            color = colors.textMuted,
                            style = TextStyle(
                                fontFamily = LexendFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 10.5.sp,
                                fontFeatureSettings = "tnum",
                            ),
                            maxLines = 1,
                        )
                    }
                }
            }

            if (waterBudget != null && waterBudget.advice.isNotBlank()) {
                Text(
                    text = waterBudget.advice,
                    color = colors.text,
                    fontFamily = fontFamilyFor(lang),
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp,
                )
            }
        }
    }
}

@Composable
private fun MoistureBarRow(
    label: String,
    pct: Float,
    barColor: Color,
    lang: AppLanguage,
) {
    val colors = LocalShivarColors.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                color = colors.textMuted,
                fontFamily = fontFamilyFor(lang),
                fontWeight = FontWeight.Medium,
                fontSize = 11.5.sp,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "${pct.roundToInt()}%",
                color = colors.text,
                style = TextStyle(
                    fontFamily = LexendFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    fontFeatureSettings = "tnum",
                ),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(colors.surfaceSubtle),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth((pct / 100f).coerceIn(0.03f, 1f))
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(4.dp))
                    .background(barColor),
            )
        }
    }
}

@Composable
private fun MicroclimateRadarCard(
    radar: DiseaseRadarAlert,
    nasa: NasaAgroSnapshot?,
    waterBudget: WaterBudgetSummary?,
    lang: AppLanguage,
    onAskAssistant: ((String) -> Unit)?,
) {
    val colors = LocalShivarColors.current
    val badgeColor = when (radar.level) {
        "high" -> Color(0xFFB91C1C)
        "moderate" -> colors.warn
        else -> colors.positive
    }
    val badgeBg = when (radar.level) {
        "high" -> Color(0xFFFEE2E2)
        "moderate" -> colors.warnBg
        else -> colors.positiveBg
    }
    val levelLabel = when (radar.level) {
        "high" -> when (lang) {
            AppLanguage.MR -> "उच्च धोका"
            AppLanguage.HI -> "उच्च खतरा"
            AppLanguage.EN -> "High Risk"
        }
        "moderate" -> when (lang) {
            AppLanguage.MR -> "मध्यम लक्ष"
            AppLanguage.HI -> "मध्यम निगरानी"
            AppLanguage.EN -> "Watch"
        }
        else -> when (lang) {
            AppLanguage.MR -> "सुरक्षित"
            AppLanguage.HI -> "सुरक्षित"
            AppLanguage.EN -> "Low Risk"
        }
    }

    ShivarCard(cornerRadius = ShivarRadius.xl, padding = 16.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(ShivarRadius.tag))
                            .background(badgeBg),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = badgeColor,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    Text(
                        text = radar.title,
                        color = colors.text,
                        fontFamily = fontFamilyFor(lang),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(ShivarRadius.pill))
                        .background(badgeBg)
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = levelLabel,
                        color = badgeColor,
                        fontFamily = fontFamilyFor(lang),
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        maxLines = 1,
                    )
                }
            }

            if (radar.crops.isNotBlank()) {
                Text(
                    text = radar.crops,
                    color = badgeColor,
                    fontFamily = fontFamilyFor(lang),
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.5.sp,
                )
            }
            if (radar.summary.isNotBlank()) {
                Text(
                    text = radar.summary,
                    color = colors.text,
                    fontFamily = fontFamilyFor(lang),
                    fontWeight = FontWeight.Normal,
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp,
                )
            }
            if (radar.actionTip.isNotBlank()) {
                Text(
                    text = radar.actionTip,
                    color = colors.textMuted,
                    fontFamily = fontFamilyFor(lang),
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                )
            }

            if (onAskAssistant != null) {
                val rootTxt = nasa?.rootZoneWetnessPct?.let { "${it.roundToInt()}%" } ?: ""
                val dripTxt = waterBudget?.dripHoursToday?.let { String.format(Locale.US, "%.1f hrs", it) } ?: ""
                val prompt = when (lang) {
                    AppLanguage.MR -> "आजच्या हवामानानुसार (${radar.title}, मुळांचा ओलावा $rootTxt, ठिबक $dripTxt) माझ्या पिकांसाठी फवारणी व पाण्याचे नियोजन सांगा."
                    AppLanguage.HI -> "आज के मौसम (${radar.title}, जड़ नमी $rootTxt, ड्रिप $dripTxt) के अनुसार मेरी फसलों के लिए छिड़काव और सिंचाई योजना बताएं।"
                    AppLanguage.EN -> "Based on today's weather (${radar.title}, root-zone wetness $rootTxt, drip $dripTxt), give me a spray and irrigation plan for my crops."
                }
                Surface(
                    shape = RoundedCornerShape(ShivarRadius.pill),
                    color = colors.obsidian,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 44.dp)
                        .clip(RoundedCornerShape(ShivarRadius.pill))
                        .clickable { onAskAssistant(prompt) },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = colors.brightAccent,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = when (lang) {
                                AppLanguage.MR -> "कृषिमित्र AI फवारणी व पाणी प्लॅन घ्या"
                                AppLanguage.HI -> "कृषिमित्र AI छिड़काव व सिंचाई प्लान लें"
                                AppLanguage.EN -> "Ask KrishiMitra Spray & Drip Plan"
                            },
                            color = Color.White,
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
}

@Composable
private fun ForecastDayRow(
    day: WeatherDay,
    isToday: Boolean,
    minAll: Double,
    span: Double,
    lang: AppLanguage,
) {
    val colors = LocalShivarColors.current
    val strings = AppStrings.forLang(lang)

    val parsedDate = remember(day.date) {
        runCatching { LocalDate.parse(day.date) }.getOrNull()
    }
    val dayLabel = remember(parsedDate, isToday, lang) {
        when {
            isToday -> strings.today
            parsedDate != null -> parsedDate.format(DateTimeFormatter.ofPattern("EEE", lang.locale))
            else -> day.date
        }
    }
    val shortDate = remember(parsedDate, lang) {
        parsedDate?.format(DateTimeFormatter.ofPattern("d MMM", lang.locale)).orEmpty()
    }

    val startFraction = ((day.tempMin - minAll) / span).toFloat().coerceIn(0f, 0.86f)
    val widthFraction = ((day.tempMax - day.tempMin) / span).toFloat().coerceIn(0.14f, 1f - startFraction)
    val ok = day.isSpraySafe

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Day name + date
        Column(modifier = Modifier.width(56.dp)) {
            Text(
                text = dayLabel,
                color = colors.text,
                fontFamily = fontFamilyFor(lang),
                fontWeight = if (isToday) FontWeight.Bold else FontWeight.SemiBold,
                fontSize = 13.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (shortDate.isNotEmpty()) {
                Text(
                    text = shortDate,
                    color = colors.textMuted,
                    style = TextStyle(
                        fontFamily = LexendFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 10.5.sp,
                        fontFeatureSettings = "tnum",
                    ),
                    maxLines = 1,
                )
            }
        }

        // Weather icon
        Icon(
            imageVector = weatherIconFor(day.weatherCode, day.rainProbPct),
            contentDescription = null,
            tint = if (day.rainProbPct >= 40 || day.weatherCode >= 51) colors.info else colors.goldBright,
            modifier = Modifier.size(20.dp),
        )

        // Proportional thermal range bar with tabular min/max
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = "${day.tempMin.roundToInt()}°",
                color = colors.textMuted,
                style = TextStyle(
                    fontFamily = LexendFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.sp,
                    fontFeatureSettings = "tnum",
                ),
                textAlign = TextAlign.End,
                modifier = Modifier.width(26.dp),
            )

            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(colors.surfaceSubtle),
            ) {
                val barStart = maxWidth * startFraction
                val barWidth = maxWidth * widthFraction
                val barBrush = if (ok) {
                    Brush.horizontalGradient(listOf(colors.accent, colors.dockActiveDot))
                } else {
                    Brush.horizontalGradient(listOf(colors.goldBright, colors.amber))
                }
                Box(
                    modifier = Modifier
                        .offset(x = barStart)
                        .width(barWidth)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(3.dp))
                        .background(barBrush),
                )
            }

            Text(
                text = "${day.tempMax.roundToInt()}°",
                color = colors.text,
                style = TextStyle(
                    fontFamily = LexendFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.5.sp,
                    fontFeatureSettings = "tnum",
                ),
                modifier = Modifier.width(26.dp),
            )
        }

        // Rain probability + spray dot badge
        Column(
            modifier = Modifier.width(52.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = "${day.rainProbPct}%",
                color = colors.info,
                style = TextStyle(
                    fontFamily = LexendFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.sp,
                    fontFeatureSettings = "tnum",
                ),
            )
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(ShivarRadius.tag))
                    .background(if (ok) colors.positiveBg else colors.warnBg)
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(if (ok) colors.positive else colors.warn),
                )
                Text(
                    text = if (ok) strings.sprayOkShort else strings.sprayWarnShort,
                    color = if (ok) colors.positive else colors.warn,
                    fontFamily = fontFamilyFor(lang),
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.5.sp,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun WeatherSkeleton() {
    val colors = LocalShivarColors.current
    val pulse by rememberInfiniteTransition(label = "weatherPulse").animateFloat(
        initialValue = 0.45f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(tween(750), RepeatMode.Reverse),
        label = "weatherAlpha",
    )
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(216.dp)
                .alpha(pulse)
                .clip(RoundedCornerShape(ShivarRadius.hero))
                .background(colors.surfaceSubtle),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(98.dp)
                .alpha(pulse)
                .clip(RoundedCornerShape(ShivarRadius.card))
                .background(colors.surfaceSubtle),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(330.dp)
                .alpha(pulse)
                .clip(RoundedCornerShape(ShivarRadius.xl))
                .background(colors.surfaceSubtle),
        )
    }
}

private fun weatherIconFor(code: Int, rainProbPct: Int): ImageVector = when {
    code >= 95 -> Icons.Rounded.Thunderstorm
    code >= 61 -> Icons.Rounded.Grain
    code >= 51 || rainProbPct >= 50 -> Icons.Rounded.WaterDrop
    code >= 2 -> Icons.Rounded.WbCloudy
    else -> Icons.Rounded.WbSunny
}
