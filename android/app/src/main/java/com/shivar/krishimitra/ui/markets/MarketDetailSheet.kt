package com.shivar.krishimitra.ui.markets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shivar.krishimitra.core.i18n.AppLanguage
import com.shivar.krishimitra.core.i18n.AppStrings
import com.shivar.krishimitra.core.tts.LocalShivarTts
import com.shivar.krishimitra.data.model.CropType
import com.shivar.krishimitra.data.model.MandiHistoryResponse
import com.shivar.krishimitra.data.model.MandiRecord
import com.shivar.krishimitra.data.model.PriceAlert
import com.shivar.krishimitra.data.model.formatInr
import com.shivar.krishimitra.data.repository.ShivarRepository
import com.shivar.krishimitra.ui.components.ActionChip
import com.shivar.krishimitra.ui.components.PriceHistoryChartCard
import com.shivar.krishimitra.ui.components.PriceRangeBar
import com.shivar.krishimitra.ui.theme.LexendFontFamily
import com.shivar.krishimitra.ui.theme.LocalShivarColors
import com.shivar.krishimitra.ui.theme.ShivarRadius
import com.shivar.krishimitra.ui.theme.fontFamilyFor
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MarketDetailSheet(
    record: MandiRecord,
    crop: CropType,
    repo: ShivarRepository,
    existingAlert: PriceAlert?,
    lang: AppLanguage,
    onSaveAlert: (Double) -> Unit,
    onDeleteAlert: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LocalShivarColors.current
    val strings = AppStrings.forLang(lang)
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val tts = LocalShivarTts.current
    val isSpeaking by (tts?.isSpeaking?.collectAsState() ?: remember { mutableStateOf(false) })
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedDays by remember { mutableIntStateOf(30) }
    var history by remember(record) { mutableStateOf<MandiHistoryResponse?>(null) }
    var historyLoading by remember(record) { mutableStateOf(true) }

    val defaultTarget = remember(record.modal, existingAlert?.targetModalInr) {
        val raw = existingAlert?.targetModalInr ?: (record.modal + 100.0)
        ((raw / 50.0).roundToInt() * 50).coerceAtLeast(50)
    }
    var alertTargetText by remember(record, existingAlert?.id) {
        mutableStateOf(defaultTarget.toString())
    }

    LaunchedEffect(record.marketEn, record.state, record.varietyKey, crop, selectedDays) {
        historyLoading = true
        repo.getMandiHistory(
            crop = crop,
            marketEn = record.marketEn.ifBlank { record.market },
            state = record.state.ifBlank { null },
            varietyKey = record.varietyKey.ifBlank { null },
            days = selectedDays,
        ).onSuccess { data ->
            history = data
        }
        historyLoading = false
    }

    val marketName = record.localizedMarket(lang)
    val stateName = record.localizedState(lang)
    val varietyName = record.localizedVariety(lang)
    val perKgText = String.format(Locale.US, "₹%.2f", record.modal / 100.0)
    val indianFmt = remember { NumberFormat.getIntegerInstance(Locale("en", "IN")) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        contentColor = colors.text,
        shape = RoundedCornerShape(topStart = ShivarRadius.hero, topEnd = ShivarRadius.hero),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 6.dp)
                    .size(width = 40.dp, height = 5.dp)
                    .clip(RoundedCornerShape(ShivarRadius.pill))
                    .background(colors.border),
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = marketName,
                        color = colors.text,
                        fontFamily = fontFamilyFor(lang),
                        fontWeight = FontWeight.Bold,
                        fontSize = 21.sp,
                        lineHeight = 27.sp,
                        letterSpacing = (-0.4).sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "$stateName · $varietyName",
                        color = colors.textMuted,
                        fontFamily = fontFamilyFor(lang),
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Spacer(modifier = Modifier.size(10.dp))

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceSubtle)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = strings.close,
                        tint = colors.text,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            HorizontalDivider(color = colors.border, thickness = 1.dp)

            // Primary modal price box
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(ShivarRadius.card),
                color = colors.accentTint,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "${strings.modal} (${strings.perQtl})",
                            color = colors.textMuted,
                            fontFamily = fontFamilyFor(lang),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = formatInr(record.modal),
                                style = TextStyle(
                                    fontFamily = LexendFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 31.sp,
                                    lineHeight = 36.sp,
                                    letterSpacing = (-0.7).sp,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = colors.accent,
                            )
                            record.trendPct?.let { tr ->
                                val trPos = tr > 0
                                val trNeg = tr < 0
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(ShivarRadius.pill))
                                        .background(
                                            when {
                                                trNeg -> colors.negBg
                                                trPos -> colors.positiveBg
                                                else -> colors.surface
                                            },
                                        )
                                        .padding(horizontal = 8.dp, vertical = 3.dp),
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
                                            trNeg -> colors.neg
                                            trPos -> colors.positive
                                            else -> colors.textMuted
                                        },
                                    )
                                }
                            }
                        }
                    }

                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = strings.perKg,
                            color = colors.textMuted,
                            fontFamily = fontFamilyFor(lang),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                        )
                        Text(
                            text = perKgText,
                            style = TextStyle(
                                fontFamily = LexendFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 19.sp,
                                fontFeatureSettings = "tnum",
                            ),
                            color = colors.text,
                        )
                    }
                }
            }

            // Min & Max boxes
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                RangeMetricBox(
                    label = strings.min,
                    value = formatInr(record.min),
                    lang = lang,
                    modifier = Modifier.weight(1f),
                )
                RangeMetricBox(
                    label = strings.max,
                    value = formatInr(record.max),
                    lang = lang,
                    modifier = Modifier.weight(1f),
                )
            }

            PriceRangeBar(
                min = record.min,
                max = record.max,
                modal = record.modal,
                tintColor = colors.accent,
                modifier = Modifier.padding(vertical = 2.dp),
            )

            // Transport-Adjusted Net Take-Home Estimator (round-trip tempo freight from Wade)
            val distKm = record.distanceKm
            if (distKm != null && distKm > 0.0) {
                var selectedLoad by remember(record.marketEn) { mutableIntStateOf(10) }
                val estimate = remember(record.modal, distKm, selectedLoad) {
                    estimateTransportNetRate(
                        modalInrPerQtl = record.modal,
                        distanceKm = distKm,
                        loadQtl = selectedLoad,
                    )
                }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(ShivarRadius.card),
                    color = colors.surfaceSubtle,
                    border = BorderStroke(1.dp, colors.border),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = when (lang) {
                                        AppLanguage.MR -> "वाहतूक वजा निव्वळ भाव"
                                        AppLanguage.HI -> "भाड़ा घटाकर शुद्ध भाव"
                                        AppLanguage.EN -> "Net After Transport"
                                    },
                                    color = colors.text,
                                    fontFamily = fontFamilyFor(lang),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                )
                                Text(
                                    text = when (lang) {
                                        AppLanguage.MR -> "जाऊन-येऊन ${distKm.roundToInt()}×2 किमी · ₹22/किमी अंदाज"
                                        AppLanguage.HI -> "आना-जाना ${distKm.roundToInt()}×2 किमी · ₹22/किमी अनुमान"
                                        AppLanguage.EN -> "Round trip ${distKm.roundToInt()}×2 km · ₹22/km est."
                                    },
                                    color = colors.textMuted,
                                    style = TextStyle(
                                        fontFamily = fontFamilyFor(lang),
                                        fontSize = 11.5.sp,
                                        fontFeatureSettings = "tnum",
                                    ),
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(5, 10, 20).forEach { qtl ->
                                ActionChip(
                                    label = "$qtl ${strings.qtl}",
                                    selected = selectedLoad == qtl,
                                    lang = lang,
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        selectedLoad = qtl
                                    },
                                )
                            }
                        }

                        HorizontalDivider(color = colors.border, thickness = 1.dp)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = when (lang) {
                                        AppLanguage.MR -> "अंदाजित भाडे"
                                        AppLanguage.HI -> "अनुमानित भाड़ा"
                                        AppLanguage.EN -> "Est. Freight"
                                    },
                                    color = colors.textMuted,
                                    fontFamily = fontFamilyFor(lang),
                                    fontSize = 11.5.sp,
                                )
                                Text(
                                    text = "−${formatInr(estimate.transportCostInr)} (${formatInr(estimate.transportPerQtlInr)}/${strings.qtl})",
                                    color = colors.neg,
                                    style = TextStyle(
                                        fontFamily = LexendFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.5.sp,
                                        fontFeatureSettings = "tnum",
                                    ),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = when (lang) {
                                        AppLanguage.MR -> "हातात मिळेल"
                                        AppLanguage.HI -> "हाथ में मिलेगा"
                                        AppLanguage.EN -> "Net Take-Home"
                                    },
                                    color = colors.textMuted,
                                    fontFamily = fontFamilyFor(lang),
                                    fontSize = 11.5.sp,
                                )
                                Text(
                                    text = "${formatInr(estimate.netPerQtlInr)}/${strings.qtl}",
                                    color = colors.positive,
                                    style = TextStyle(
                                        fontFamily = LexendFontFamily,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 16.sp,
                                        fontFeatureSettings = "tnum",
                                    ),
                                )
                                Text(
                                    text = "${when (lang) { AppLanguage.MR -> "एकूण"; AppLanguage.HI -> "कुल"; AppLanguage.EN -> "Total" }} ${formatInr(estimate.netTotalInr)}",
                                    color = colors.text,
                                    style = TextStyle(
                                        fontFamily = LexendFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.sp,
                                        fontFeatureSettings = "tnum",
                                    ),
                                )
                            }
                        }
                    }
                }
            }

            // Price History Chart (7D / 30D interactive)
            PriceHistoryChartCard(
                history = history,
                fallbackSparkline = record.sparkline,
                selectedDays = selectedDays,
                onSelectDays = { days ->
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    selectedDays = days
                },
                isLoading = historyLoading,
                lang = lang,
            )

            // Detail breakdown rows
            Column(modifier = Modifier.fillMaxWidth()) {
                HorizontalDivider(color = colors.border, thickness = 1.dp)
                DetailRow(
                    label = strings.distance,
                    value = if (record.distanceKm != null) {
                        "${strings.approx} ${record.distanceKm.roundToInt()} km"
                    } else {
                        "—"
                    },
                    sub = if (record.distanceKm != null) strings.straightLine else null,
                    lang = lang,
                )
                DetailRow(
                    label = strings.arrival,
                    value = if (record.arrival != null) {
                        "${indianFmt.format(record.arrival.roundToInt())} ${strings.qtl}"
                    } else {
                        "—"
                    },
                    sub = if (record.arrival != null && record.arrival >= 10.0) {
                        String.format(Locale.US, "≈ %.1f t", record.arrival / 10.0)
                    } else {
                        null
                    },
                    lang = lang,
                )
                DetailRow(
                    label = strings.variety,
                    value = varietyName,
                    lang = lang,
                )
                DetailRow(
                    label = strings.updated,
                    value = if (record.stale) "${record.date} · ${strings.oldData}" else record.date.ifBlank { "—" },
                    warn = record.stale,
                    lang = lang,
                )
                DetailRow(
                    label = strings.source,
                    value = record.source.ifBlank { "Agmarknet" },
                    lang = lang,
                    showDivider = false,
                )
            }

            // Smart Price Alert Section
            val alertSectionTitle = when (lang) {
                AppLanguage.MR -> "भाव अलर्ट"
                AppLanguage.HI -> "भाव अलर्ट"
                AppLanguage.EN -> "Price Alert"
            }
            val alertBtnLabel = when (lang) {
                AppLanguage.MR -> if (existingAlert != null) "अलर्ट अपडेट करा" else "भाव अलर्ट लावा"
                AppLanguage.HI -> if (existingAlert != null) "अलर्ट अपडेट करें" else "भाव अलर्ट लगाएं"
                AppLanguage.EN -> if (existingAlert != null) "Update Alert" else "Set Price Alert"
            }
            val activeAlertBadge = when (lang) {
                AppLanguage.MR -> "सुरू: ≥ ${formatInr(existingAlert?.targetModalInr ?: 0.0)}/qtl"
                AppLanguage.HI -> "चालू: ≥ ${formatInr(existingAlert?.targetModalInr ?: 0.0)}/qtl"
                AppLanguage.EN -> "Active: ≥ ${formatInr(existingAlert?.targetModalInr ?: 0.0)}/qtl"
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(ShivarRadius.card),
                color = colors.surfaceSubtle,
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = alertSectionTitle,
                                color = colors.text,
                                fontFamily = fontFamilyFor(lang),
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                            )
                        }
                        if (existingAlert != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = activeAlertBadge,
                                    color = colors.positive,
                                    fontFamily = fontFamilyFor(lang),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.5.sp,
                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                )
                                IconButton(
                                    onClick = { onDeleteAlert(existingAlert.id) },
                                    modifier = Modifier.size(30.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = null,
                                        tint = colors.neg,
                                        modifier = Modifier.size(17.dp),
                                    )
                                }
                            }
                        }
                    }

                    // 1-tap target pills relative to current modal rate
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(50, 100, 200).forEach { delta ->
                            val targetVal = (((record.modal + delta) / 50.0).roundToInt() * 50).coerceAtLeast(50)
                            val isSelected = alertTargetText == targetVal.toString()
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 38.dp)
                                    .clip(RoundedCornerShape(ShivarRadius.pill))
                                    .clickable {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        alertTargetText = targetVal.toString()
                                    },
                                shape = RoundedCornerShape(ShivarRadius.pill),
                                color = if (isSelected) colors.obsidian else colors.surface,
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 5.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Text(
                                        text = "+₹$delta",
                                        style = TextStyle(
                                            fontFamily = LexendFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.5.sp,
                                            fontFeatureSettings = "tnum",
                                        ),
                                        color = if (isSelected) colors.dockActiveDot else colors.accent,
                                    )
                                    Text(
                                        text = formatInr(targetVal.toDouble()),
                                        style = TextStyle(
                                            fontFamily = LexendFontFamily,
                                            fontWeight = FontWeight.Medium,
                                            fontSize = 10.5.sp,
                                            fontFeatureSettings = "tnum",
                                        ),
                                        color = if (isSelected) colors.obsidianText else colors.textMuted,
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = alertTargetText,
                            onValueChange = { alertTargetText = it.filter { ch -> ch.isDigit() } },
                            singleLine = true,
                            prefix = {
                                Text(
                                    text = "₹",
                                    fontFamily = LexendFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textMuted,
                                )
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            textStyle = TextStyle(
                                color = colors.text,
                                fontFamily = LexendFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                fontFeatureSettings = "tnum",
                            ),
                            shape = RoundedCornerShape(ShivarRadius.input),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = colors.surface,
                                unfocusedContainerColor = colors.surface,
                                focusedBorderColor = colors.accent,
                                unfocusedBorderColor = colors.border,
                            ),
                            modifier = Modifier.weight(1f),
                        )

                        Button(
                            onClick = {
                                val target = alertTargetText.toDoubleOrNull() ?: return@Button
                                if (target > 0.0) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSaveAlert(target)
                                }
                            },
                            enabled = (alertTargetText.toDoubleOrNull() ?: 0.0) > 0.0,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.accent,
                                contentColor = Color.White,
                            ),
                            shape = RoundedCornerShape(ShivarRadius.pill),
                            modifier = Modifier.height(50.dp),
                        ) {
                            Text(
                                text = alertBtnLabel,
                                fontFamily = fontFamilyFor(lang),
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            // Action Buttons (>= 48dp touch target)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp)
                        .clip(RoundedCornerShape(ShivarRadius.pill))
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (isSpeaking) {
                                tts?.stop()
                            } else {
                                tts?.speak(formatMarketVoiceText(record, crop, lang), lang)
                            }
                        },
                    shape = RoundedCornerShape(ShivarRadius.pill),
                    color = colors.surfaceSubtle,
                    border = BorderStroke(1.dp, colors.border),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = if (isSpeaking) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = null,
                            tint = colors.text,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.size(7.dp))
                        Text(
                            text = if (isSpeaking) strings.stopReading else strings.listen,
                            color = colors.text,
                            fontFamily = fontFamilyFor(lang),
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            maxLines = 1,
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .weight(1.25f)
                        .heightIn(min = 50.dp)
                        .clip(RoundedCornerShape(ShivarRadius.pill))
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            shareMarketToWhatsApp(
                                context,
                                formatMarketShareMessage(record, crop, lang),
                            )
                        },
                    shape = RoundedCornerShape(ShivarRadius.pill),
                    color = colors.accent,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = null,
                            tint = colors.onAccent,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.size(7.dp))
                        Text(
                            text = strings.shareShort,
                            color = colors.onAccent,
                            fontFamily = fontFamilyFor(lang),
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            maxLines = 1,
                        )
                    }
                }
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(ShivarRadius.pill))
                    .clickable {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        openMarketInMaps(context, record, lang)
                    },
                shape = RoundedCornerShape(ShivarRadius.pill),
                color = colors.obsidian,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Map,
                        contentDescription = null,
                        tint = colors.goldBright,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = strings.openInMaps,
                        color = colors.obsidianText,
                        fontFamily = fontFamilyFor(lang),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun RangeMetricBox(
    label: String,
    value: String,
    lang: AppLanguage,
    modifier: Modifier = Modifier,
) {
    val colors = LocalShivarColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(ShivarRadius.input),
        color = colors.surfaceSubtle,
    ) {
        Column(
            modifier = Modifier.padding(13.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                color = colors.textMuted,
                fontFamily = fontFamilyFor(lang),
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
            )
            Text(
                text = value,
                style = TextStyle(
                    fontFamily = LexendFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    fontFeatureSettings = "tnum",
                ),
                color = colors.text,
            )
        }
    }
}

@Composable
private fun DetailRow(
    label: String,
    value: String,
    lang: AppLanguage,
    sub: String? = null,
    warn: Boolean = false,
    showDivider: Boolean = true,
) {
    val colors = LocalShivarColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            color = colors.textMuted,
            fontFamily = fontFamilyFor(lang),
            fontWeight = FontWeight.Medium,
            fontSize = 13.5.sp,
        )
        Spacer(modifier = Modifier.size(12.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = value,
                color = if (warn) colors.warn else colors.text,
                fontFamily = fontFamilyFor(lang),
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.5.sp,
                style = TextStyle(fontFeatureSettings = "tnum"),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (sub != null) {
                Text(
                    text = sub,
                    color = colors.textMuted,
                    fontFamily = fontFamilyFor(lang),
                    fontWeight = FontWeight.Normal,
                    fontSize = 11.sp,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                )
            }
        }
    }
    if (showDivider) {
        HorizontalDivider(color = colors.border, thickness = 1.dp)
    }
}
