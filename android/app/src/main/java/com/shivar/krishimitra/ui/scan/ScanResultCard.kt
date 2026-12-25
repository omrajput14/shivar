package com.shivar.krishimitra.ui.scan

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.shivar.krishimitra.core.i18n.AppLanguage
import com.shivar.krishimitra.core.i18n.AppStrings
import com.shivar.krishimitra.core.tts.LocalShivarTts
import com.shivar.krishimitra.data.model.SavedScan
import com.shivar.krishimitra.ui.components.ShivarCard
import com.shivar.krishimitra.ui.theme.LexendFontFamily
import com.shivar.krishimitra.ui.theme.LocalShivarColors
import com.shivar.krishimitra.ui.theme.ShivarRadius
import com.shivar.krishimitra.ui.theme.fontFamilyFor
import java.io.File
import java.text.DateFormat
import java.util.Date

/**
 * Full 12-field Agronomy Dossier card rendered after an AI plant scan or when opening
 * an offline scan record from Room history.
 */
@Composable
fun ScanResultCard(
    scan: SavedScan,
    lang: AppLanguage,
    offlineSaved: Boolean,
    addedToPlanner: Boolean,
    onAddToPlanner: () -> Unit,
    onNavigateToPlanner: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalShivarColors.current
    val strings = AppStrings.forLang(lang)
    val tts = LocalShivarTts.current
    val haptics = LocalHapticFeedback.current
    val result = scan.result
    val speechLang = AppLanguage.fromCode(scan.lang)

    val ttsSpeakingFlow = tts?.isSpeaking
    val ttsSpeaking by ttsSpeakingFlow?.collectAsState() ?: remember { mutableStateOf(false) }
    var cardRequestedSpeech by remember(scan.id) { mutableStateOf(false) }
    val isSpeakingHere = ttsSpeaking && cardRequestedSpeech

    LaunchedEffect(ttsSpeaking) {
        if (!ttsSpeaking) cardRequestedSpeech = false
    }

    DisposableEffect(scan.id) {
        onDispose {
            if (cardRequestedSpeech) {
                tts?.stop()
                cardRequestedSpeech = false
            }
        }
    }

    val statusColor = when {
        result.isHealthy -> colors.positive
        result.isSerious -> colors.neg
        else -> colors.amber
    }
    val statusIcon = when {
        result.isHealthy -> Icons.Rounded.CheckCircle
        result.isSerious -> Icons.Rounded.Error
        else -> Icons.Rounded.Warning
    }

    val confLevel = result.normalizedConfidenceLevel
    val confColor = when (confLevel) {
        "High" -> colors.positive
        "Medium" -> colors.amber
        else -> colors.neg
    }
    val isUncertain = confLevel != "High"

    val formattedDate = remember(scan.createdAt, lang) {
        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, lang.locale)
            .format(Date(scan.createdAt))
    }

    val toggleSpeech = {
        if (isSpeakingHere) {
            tts?.stop()
            cardRequestedSpeech = false
        } else {
            val lbl = strings.scanSpeechLabels
            val script = buildList {
                add("${lbl.crop}: ${result.cropName}")
                add("${lbl.status}: ${strings.healthLabel(result.plantHealth)}")
                if (result.diagnosis.isNotBlank()) add("${lbl.diagnosis}: ${result.diagnosis}")
                if (result.whyItHappened.isNotBlank()) add("${lbl.why}: ${result.whyItHappened}")
                if (isUncertain && result.uncertaintyNote.isNotBlank()) add(result.uncertaintyNote)
                if (result.problem.isNotBlank()) add("${lbl.problem}: ${result.problem}")
                if (result.waterAdvice.isNotBlank()) add("${lbl.water}: ${result.waterAdvice}")
                if (result.fertilizerAdvice.isNotBlank()) add("${lbl.fertilizer}: ${result.fertilizerAdvice}")
                if (result.treatmentSteps.isNotEmpty()) add("${lbl.steps}: ${result.treatmentSteps.joinToString(". ")}")
                if (result.safetyNote.isNotBlank()) add("${lbl.safety}: ${result.safetyNote}")
            }.joinToString(". ")
            cardRequestedSpeech = true
            tts?.speak(script, speechLang)
        }
    }

    val openPlannerLabel = when (lang) {
        AppLanguage.MR -> "नियोजन पहा"
        AppLanguage.HI -> "योजना देखें"
        AppLanguage.EN -> "Open Planner"
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // 1. Full-Bleed Photo Hero Card with Health Badge & Read Aloud button
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(212.dp)
                .shadow(
                    elevation = 10.dp,
                    shape = RoundedCornerShape(ShivarRadius.hero),
                    ambientColor = Color.Black.copy(alpha = 0.2f),
                    spotColor = Color.Black.copy(alpha = 0.2f),
                )
                .clip(RoundedCornerShape(ShivarRadius.hero))
                .background(colors.obsidian),
        ) {
            val imageFile = scan.imagePath?.let { File(it) }?.takeIf { it.exists() }
            if (imageFile != null) {
                AsyncImage(
                    model = imageFile,
                    contentDescription = result.cropName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Eco,
                        contentDescription = null,
                        tint = colors.obsidianMuted.copy(alpha = 0.4f),
                        modifier = Modifier.size(64.dp),
                    )
                }
            }

            // Editorial scrim gradient for crisp typography over plant photo
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to colors.obsidian.copy(alpha = 0.34f),
                                0.45f to Color.Transparent,
                                1.0f to colors.obsidian.copy(alpha = 0.88f),
                            ),
                        ),
                    ),
            )

            // Top overlay: Health pill + Read Aloud button
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(ShivarRadius.pill))
                        .background(statusColor)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        imageVector = statusIcon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = strings.healthLabel(result.plantHealth),
                        color = Color.White,
                        fontFamily = fontFamilyFor(lang),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        maxLines = 1,
                    )
                }

                // Read Aloud pill/circle
                Surface(
                    shape = RoundedCornerShape(ShivarRadius.pill),
                    color = if (isSpeakingHere) colors.neg else Color.White.copy(alpha = 0.94f),
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .clip(RoundedCornerShape(ShivarRadius.pill))
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            toggleSpeech()
                        },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = if (isSpeakingHere) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = if (isSpeakingHere) strings.stopReading else strings.readAloud,
                            tint = if (isSpeakingHere) Color.White else colors.onBrightAccent,
                            modifier = Modifier.size(17.dp),
                        )
                        Text(
                            text = if (isSpeakingHere) strings.stopReading else strings.readAloud,
                            color = if (isSpeakingHere) Color.White else colors.onBrightAccent,
                            fontFamily = fontFamilyFor(lang),
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                        )
                    }
                }
            }

            // Bottom overlay: Crop name, timestamp, offline badge
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = result.cropName.ifBlank { strings.scanTitle },
                        color = Color.White,
                        fontFamily = fontFamilyFor(lang),
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 22.sp,
                        lineHeight = 26.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = formattedDate,
                        color = Color.White.copy(alpha = 0.8f),
                        style = TextStyle(
                            fontFamily = LexendFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                            fontFeatureSettings = "tnum",
                        ),
                    )
                }
                if (offlineSaved) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(ShivarRadius.pill))
                            .background(Color.White.copy(alpha = 0.2f))
                            .padding(horizontal = 9.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = strings.offlineBadge,
                            color = Color.White,
                            fontFamily = fontFamilyFor(lang),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 10.5.sp,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        // 2. Editorial Diagnosis, Confidence, Uncertainty, Why & Problem Dossier Card
        ShivarCard(cornerRadius = ShivarRadius.xl, padding = 18.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                if (scan.note.isNotBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(ShivarRadius.input))
                            .background(colors.surfaceSubtle)
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Description,
                            contentDescription = null,
                            tint = colors.textMuted,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "${strings.scanSavedNote}: ${scan.note}",
                            color = colors.textMuted,
                            fontFamily = fontFamilyFor(lang),
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                // Diagnosis Headline
                if (result.diagnosis.isNotBlank()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        MicroSectionLabel(text = strings.diagnosisTitle, color = statusColor, lang = lang)
                        SelectionContainer {
                            Text(
                                text = result.diagnosis,
                                color = colors.text,
                                fontFamily = fontFamilyFor(lang),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 20.sp,
                                lineHeight = 26.sp,
                                letterSpacing = (-0.3).sp,
                            )
                        }
                    }
                }

                // Confidence Progress Bar & Pill
                if (result.confidencePct > 0 || result.confidenceLevel.isNotBlank()) {
                    val pct = result.confidencePct.coerceIn(0, 100)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(ShivarRadius.tag))
                                    .background(confColor.copy(alpha = 0.14f))
                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                            ) {
                                Text(
                                    text = strings.confidenceLabel(confLevel),
                                    color = confColor,
                                    fontFamily = fontFamilyFor(lang),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.5.sp,
                                )
                            }
                            Text(
                                text = "$pct%",
                                color = colors.text,
                                style = TextStyle(
                                    fontFamily = LexendFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    fontFeatureSettings = "tnum",
                                ),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(ShivarRadius.pill))
                                .background(colors.surfaceSubtle),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(fraction = (pct / 100f).coerceIn(0.06f, 1f))
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(ShivarRadius.pill))
                                    .background(confColor),
                            )
                        }
                    }
                }

                // Field Check / Uncertainty Note (highlighted in amber when Medium/Low confidence)
                if (result.uncertaintyNote.isNotBlank()) {
                    val uncBg = if (isUncertain) colors.warnBg else colors.surfaceSubtle
                    val uncAccent = if (isUncertain) colors.warn else colors.textMuted
                    val uncBorder = if (isUncertain) colors.amber.copy(alpha = 0.45f) else Color.Transparent

                    Surface(
                        shape = RoundedCornerShape(ShivarRadius.input),
                        color = uncBg,
                        border = if (isUncertain) BorderStroke(1.dp, uncBorder) else null,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = if (isUncertain) Icons.Rounded.Warning else Icons.Rounded.Info,
                                contentDescription = null,
                                tint = uncAccent,
                                modifier = Modifier
                                    .padding(top = 1.dp)
                                    .size(16.dp),
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                MicroSectionLabel(
                                    text = strings.fieldCheckTitle,
                                    color = uncAccent,
                                    lang = lang,
                                )
                                Text(
                                    text = result.uncertaintyNote,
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

                // Why It Happened callout with Monsoon Emerald left bar
                if (result.whyItHappened.isNotBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min)
                            .clip(RoundedCornerShape(ShivarRadius.input))
                            .background(colors.surfaceSubtle),
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.5.dp)
                                .fillMaxHeight()
                                .background(colors.accent),
                        )
                        Column(
                            modifier = Modifier.padding(13.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            MicroSectionLabel(
                                text = strings.whyHappenedTitle,
                                color = colors.accent,
                                lang = lang,
                            )
                            Text(
                                text = result.whyItHappened,
                                color = colors.text,
                                fontFamily = fontFamilyFor(lang),
                                fontWeight = FontWeight.Normal,
                                fontSize = 14.sp,
                                lineHeight = 20.5.sp,
                            )
                        }
                    }
                }

                // Plain-language impact summary
                if (result.problem.isNotBlank()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        MicroSectionLabel(
                            text = strings.problemTitle,
                            color = colors.textMuted,
                            lang = lang,
                        )
                        Text(
                            text = result.problem,
                            color = colors.text,
                            fontFamily = fontFamilyFor(lang),
                            fontWeight = FontWeight.Normal,
                            fontSize = 14.sp,
                            lineHeight = 21.sp,
                        )
                    }
                }
            }
        }

        // 3. 2-Column Bento Water & Fertilizer Advice Cards
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            AdviceBentoCard(
                title = strings.waterTitle,
                body = result.waterAdvice,
                icon = Icons.Rounded.WaterDrop,
                cardBg = colors.infoSoft,
                iconBg = colors.infoBg,
                iconTint = colors.info,
                lang = lang,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
            AdviceBentoCard(
                title = strings.fertilizerTitle,
                body = result.fertilizerAdvice,
                icon = Icons.Rounded.Spa,
                cardBg = colors.positiveSoft,
                iconBg = colors.positiveBg,
                iconTint = colors.positive,
                lang = lang,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
        }

        // 4. Connected Vertical Treatment Protocol Timeline
        if (result.treatmentSteps.isNotEmpty()) {
            ShivarCard(cornerRadius = ShivarRadius.xl, padding = 18.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = strings.treatmentTitle,
                            color = colors.text,
                            fontFamily = fontFamilyFor(lang),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 17.sp,
                        )
                        Text(
                            text = strings.protocolSubtitle,
                            color = colors.textMuted,
                            fontFamily = fontFamilyFor(lang),
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                        )
                    }

                    Column {
                        result.treatmentSteps.forEachIndexed { index, step ->
                            val isLast = index == result.treatmentSteps.lastIndex
                            val nodeBg = if (index == 1) colors.accent else colors.obsidian
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .width(28.dp)
                                        .fillMaxHeight(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(nodeBg),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = "${index + 1}",
                                            color = Color.White,
                                            style = TextStyle(
                                                fontFamily = LexendFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                fontFeatureSettings = "tnum",
                                            ),
                                        )
                                    }
                                    if (!isLast) {
                                        Box(
                                            modifier = Modifier
                                                .width(2.dp)
                                                .weight(1f)
                                                .padding(vertical = 3.dp)
                                                .clip(RoundedCornerShape(1.dp))
                                                .background(colors.border),
                                        )
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(top = 3.dp, bottom = if (isLast) 0.dp else 16.dp),
                                ) {
                                    SelectionContainer {
                                        Text(
                                            text = step,
                                            color = colors.text,
                                            fontFamily = fontFamilyFor(lang),
                                            fontWeight = FontWeight.Medium,
                                            fontSize = 14.sp,
                                            lineHeight = 20.5.sp,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4b. Grounded Institutional Citations (ICAR / MPKV Rahuri / KVK Jalgaon)
        if (result.citations.isNotEmpty()) {
            val ctx = LocalContext.current
            val refsTitle = when (lang) {
                AppLanguage.MR -> "अधिकृत कृषी संदर्भ (ICAR / MPKV / KVK)"
                AppLanguage.HI -> "आधिकारिक कृषि संदर्भ (ICAR / MPKV / KVK)"
                AppLanguage.EN -> "Official References (ICAR / MPKV / KVK)"
            }
            ShivarCard(cornerRadius = ShivarRadius.xl, padding = 16.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(17.dp),
                        )
                        MicroSectionLabel(
                            text = refsTitle,
                            color = colors.accent,
                            lang = lang,
                        )
                    }
                    result.citations.forEach { cite ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(ShivarRadius.input))
                                .clickable(enabled = cite.url.isNotBlank()) {
                                    runCatching {
                                        ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(cite.url)))
                                    }
                                },
                            shape = RoundedCornerShape(ShivarRadius.input),
                            color = colors.surfaceSubtle,
                            border = BorderStroke(1.dp, colors.border),
                        ) {
                            Column(
                                modifier = Modifier.padding(11.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(ShivarRadius.tag))
                                            .background(colors.accentTint)
                                            .padding(horizontal = 7.dp, vertical = 2.dp),
                                    ) {
                                        Text(
                                            text = cite.sourceOrg,
                                            color = colors.accent,
                                            fontFamily = LexendFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp,
                                        )
                                    }
                                    if (cite.url.isNotBlank()) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                            contentDescription = null,
                                            tint = colors.textMuted,
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                }
                                Text(
                                    text = cite.title,
                                    color = colors.text,
                                    fontFamily = fontFamilyFor(lang),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    lineHeight = 18.sp,
                                )
                                if (cite.snippet.isNotBlank()) {
                                    Text(
                                        text = cite.snippet,
                                        color = colors.textMuted,
                                        fontFamily = fontFamilyFor(lang),
                                        fontSize = 12.sp,
                                        lineHeight = 17.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. Safety Note Footer (Krishi Seva Kendra dosage check)
        if (result.safetyNote.isNotBlank()) {
            Surface(
                shape = RoundedCornerShape(ShivarRadius.card),
                color = colors.warnBg,
                border = BorderStroke(1.dp, colors.amber.copy(alpha = 0.25f)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = null,
                        tint = colors.warn,
                        modifier = Modifier
                            .padding(top = 1.dp)
                            .size(19.dp),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        MicroSectionLabel(
                            text = strings.safetyTitle,
                            color = colors.warn,
                            lang = lang,
                        )
                        Text(
                            text = result.safetyNote,
                            color = colors.text,
                            fontFamily = fontFamilyFor(lang),
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.sp,
                            lineHeight = 18.5.sp,
                        )
                    }
                }
            }
        }

        // 6. 1-Tap "Add 10-Day Spray Reminder to Planner" CTA
        if (!result.isHealthy) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(ShivarRadius.pill),
                    color = if (addedToPlanner) colors.positiveSoft else colors.surface,
                    border = BorderStroke(1.2.dp, colors.positive),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp)
                        .clip(RoundedCornerShape(ShivarRadius.pill))
                        .clickable(enabled = !addedToPlanner) {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onAddToPlanner()
                        },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = if (addedToPlanner) Icons.Rounded.CheckCircle else Icons.Rounded.CalendarToday,
                            contentDescription = null,
                            tint = colors.positive,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (addedToPlanner) strings.addedToPlanner else strings.addScanToPlanner,
                            color = colors.positive,
                            fontFamily = fontFamilyFor(lang),
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                if (addedToPlanner) {
                    Surface(
                        shape = RoundedCornerShape(ShivarRadius.pill),
                        color = colors.accent,
                        modifier = Modifier
                            .heightIn(min = 50.dp)
                            .clip(RoundedCornerShape(ShivarRadius.pill))
                            .clickable(onClick = onNavigateToPlanner),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = openPlannerLabel,
                                color = colors.onAccent,
                                fontFamily = fontFamilyFor(lang),
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp,
                                maxLines = 1,
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = colors.onAccent,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdviceBentoCard(
    title: String,
    body: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    cardBg: Color,
    iconBg: Color,
    iconTint: Color,
    lang: AppLanguage,
    modifier: Modifier = Modifier,
) {
    val colors = LocalShivarColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(ShivarRadius.xl),
        color = cardBg,
        border = BorderStroke(1.dp, iconTint.copy(alpha = 0.16f)),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(ShivarRadius.input))
                    .background(iconBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(18.dp),
                )
            }
            Text(
                text = title,
                color = colors.text,
                fontFamily = fontFamilyFor(lang),
                fontWeight = FontWeight.Bold,
                fontSize = 13.5.sp,
                lineHeight = 18.sp,
            )
            Text(
                text = body.ifBlank { "—" },
                color = colors.textMuted,
                fontFamily = fontFamilyFor(lang),
                fontWeight = FontWeight.Normal,
                fontSize = 12.5.sp,
                lineHeight = 18.sp,
            )
        }
    }
}

@Composable
private fun MicroSectionLabel(
    text: String,
    color: Color,
    lang: AppLanguage,
) {
    Text(
        text = text.uppercase(),
        color = color,
        fontFamily = fontFamilyFor(lang),
        fontWeight = FontWeight.Bold,
        fontSize = 10.5.sp,
        letterSpacing = 0.5.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}
