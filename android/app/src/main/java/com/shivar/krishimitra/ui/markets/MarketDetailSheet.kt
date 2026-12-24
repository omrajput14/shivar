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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shivar.krishimitra.core.i18n.AppLanguage
import com.shivar.krishimitra.core.i18n.AppStrings
import com.shivar.krishimitra.core.tts.LocalShivarTts
import com.shivar.krishimitra.data.model.CropType
import com.shivar.krishimitra.data.model.MandiRecord
import com.shivar.krishimitra.data.model.formatInr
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
    lang: AppLanguage,
    onDismiss: () -> Unit,
) {
    val colors = LocalShivarColors.current
    val strings = AppStrings.forLang(lang)
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val tts = LocalShivarTts.current
    val isSpeaking by (tts?.isSpeaking?.collectAsState() ?: remember { mutableStateOf(false) })
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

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
                            imageVector = if (isSpeaking) Icons.Rounded.Stop else Icons.Rounded.VolumeUp,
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
