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
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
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
                                        val msg = "${strings.weatherLoc}. ${strings.today} " +
                                            "${today.tempMin.roundToInt()} ${strings.rangeTo} " +
                                            "${today.tempMax.roundToInt()} °C. ${strings.rain} " +
                                            "${today.rainProbPct}%. ${strings.wind} " +
                                            "${today.windMaxKmh.roundToInt()} km/h. ${today.advisory}"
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

                        // 3. 7-Day Thermal Forecast Ledger
                        item(key = "forecast") {
                            ShivarCard(cornerRadius = ShivarRadius.xl, padding = 16.dp) {
                                Column {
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
