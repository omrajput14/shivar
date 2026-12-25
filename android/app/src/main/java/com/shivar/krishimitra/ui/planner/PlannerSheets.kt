package com.shivar.krishimitra.ui.planner

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Agriculture
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.Grass
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shivar.krishimitra.core.i18n.AppLanguage
import com.shivar.krishimitra.core.i18n.AppStrings
import com.shivar.krishimitra.core.voice.VoiceMicButton
import com.shivar.krishimitra.core.voice.rememberVoiceInputLauncher
import com.shivar.krishimitra.data.model.LocalizedText
import com.shivar.krishimitra.data.model.PlannerCrop
import com.shivar.krishimitra.data.model.formatInr
import com.shivar.krishimitra.ui.theme.LexendFontFamily
import com.shivar.krishimitra.ui.theme.LocalShivarColors
import com.shivar.krishimitra.ui.theme.ShivarRadius
import com.shivar.krishimitra.ui.theme.fontFamilyFor
import java.text.SimpleDateFormat
import java.util.Date

private val ACRE_PRESETS = listOf(0.5, 1.0, 1.5, 2.0, 3.0, 5.0)
private val SOWING_DAYS_PRESETS = listOf(0, 7, 15, 30, 60, 90)
private val DUE_IN_PRESETS = listOf(0, 1, 3, 7, 10, 14)

fun cropIconFor(crop: PlannerCrop): ImageVector = when (crop) {
    PlannerCrop.BANANA -> Icons.Rounded.Eco
    PlannerCrop.ONION -> Icons.Rounded.Grain
    PlannerCrop.TOMATO -> Icons.Rounded.LocalFlorist
    PlannerCrop.COTTON -> Icons.Rounded.Cloud
    PlannerCrop.MAIZE -> Icons.Rounded.Grass
}

fun expenseCategoryIcon(category: ExpenseCategory): ImageVector = when (category) {
    ExpenseCategory.SEED -> Icons.Rounded.Spa
    ExpenseCategory.FERTILIZER -> Icons.Rounded.Science
    ExpenseCategory.PESTICIDE -> Icons.Rounded.BugReport
    ExpenseCategory.LABOR -> Icons.Rounded.People
    ExpenseCategory.IRRIGATION -> Icons.Rounded.WaterDrop
    ExpenseCategory.TRANSPORT -> Icons.Rounded.LocalShipping
    ExpenseCategory.OTHER -> Icons.AutoMirrored.Rounded.ReceiptLong
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddPlotSheet(
    lang: AppLanguage,
    existingPlotCount: Int,
    onDismiss: () -> Unit,
    onSave: (crop: PlannerCrop, name: String, acres: Double, sowingTs: Long) -> Unit,
) {
    val colors = LocalShivarColors.current
    val strings = AppStrings.forLang(lang)
    val haptics = LocalHapticFeedback.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedCrop by remember { mutableStateOf(PlannerCrop.BANANA) }
    var plotName by remember { mutableStateOf("") }
    var selectedAcres by remember { mutableDoubleStateOf(1.5) }
    var daysAgo by remember { mutableIntStateOf(15) }

    val profile = AgronomySchedules.profileFor(selectedCrop)
    val activeStage = AgronomySchedules.activeStage(selectedCrop, daysAgo)
    val estHarvestTs = remember(selectedCrop, daysAgo) {
        System.currentTimeMillis() + (AgronomySchedules.totalDurationDays(selectedCrop) - daysAgo).coerceAtLeast(0).toLong() * 86_400_000L
    }
    val harvestFmt = remember(lang) { SimpleDateFormat("MMM yyyy", lang.locale) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        shape = RoundedCornerShape(topStart = ShivarRadius.hero, topEnd = ShivarRadius.hero),
        dragHandle = { SheetDragHandle() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            SheetTitleRow(
                title = strings.addPlot,
                lang = lang,
                onDismiss = onDismiss,
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PlannerCrop.entries.forEach { crop ->
                    val active = crop == selectedCrop
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(ShivarRadius.pill))
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedCrop = crop
                            },
                        shape = RoundedCornerShape(ShivarRadius.pill),
                        color = if (active) colors.obsidian else colors.surfaceSubtle,
                        border = if (active) BorderStroke(1.dp, colors.obsidian) else null,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = cropIconFor(crop),
                                contentDescription = null,
                                tint = if (active) colors.dockActiveDot else colors.accent,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = strings.plannerCropLabel(crop),
                                color = if (active) colors.obsidianText else colors.text,
                                fontFamily = fontFamilyFor(lang),
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            // Variety badge preview
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(ShivarRadius.input))
                    .background(colors.accentTint)
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Agriculture,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(16.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = profile.variety.get(lang),
                        color = colors.text,
                        fontFamily = fontFamilyFor(lang),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.5.sp,
                    )
                    Text(
                        text = "${activeStage.title.get(lang)} · ${strings.estHarvest}: ${harvestFmt.format(Date(estHarvestTs))}",
                        color = colors.textMuted,
                        fontFamily = fontFamilyFor(lang),
                        fontSize = 11.5.sp,
                    )
                }
            }

            OutlinedTextField(
                value = plotName,
                onValueChange = { plotName = it },
                placeholder = {
                    Text(
                        text = strings.plotNamePh,
                        color = colors.textMuted,
                        fontFamily = fontFamilyFor(lang),
                    )
                },
                singleLine = true,
                textStyle = TextStyle(
                    fontFamily = fontFamilyFor(lang),
                    fontSize = 14.5.sp,
                    color = colors.text,
                ),
                shape = RoundedCornerShape(ShivarRadius.input),
                colors = shivarTextFieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )

            FieldLabel(
                text = "${strings.plotAreaLabel}: ${PlannerFinance.formatQty(selectedAcres)} ${strings.acresUnit}",
                lang = lang,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ACRE_PRESETS.forEach { ac ->
                    val active = ac == selectedAcres
                    PresetPill(
                        label = PlannerFinance.formatQty(ac),
                        selected = active,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            selectedAcres = ac
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            FieldLabel(
                text = "${strings.sowingDate}: ${if (daysAgo == 0) strings.today else "$daysAgo ${strings.daysAgo}"}",
                lang = lang,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                SOWING_DAYS_PRESETS.forEach { d ->
                    val active = d == daysAgo
                    PresetPill(
                        label = if (d == 0) strings.today else "${d}d",
                        selected = active,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            daysAgo = d
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            Button(
                onClick = {
                    val cleanName = plotName.trim().ifBlank {
                        AgronomySchedules.defaultPlotName(selectedCrop, existingPlotCount, lang)
                    }
                    val sowingTs = System.currentTimeMillis() - daysAgo.toLong() * 86_400_000L
                    onSave(selectedCrop, cleanName, selectedAcres, sowingTs)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = Color.White,
                ),
                shape = RoundedCornerShape(ShivarRadius.pill),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) {
                Text(
                    text = strings.addPlot,
                    fontFamily = fontFamilyFor(lang),
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogExpenseSheet(
    lang: AppLanguage,
    onDismiss: () -> Unit,
    onSave: (category: ExpenseCategory, note: String, costInr: Double) -> Unit,
) {
    val colors = LocalShivarColors.current
    val strings = AppStrings.forLang(lang)
    val haptics = LocalHapticFeedback.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedCategory by remember { mutableStateOf(ExpenseCategory.FERTILIZER) }
    var note by remember { mutableStateOf("") }
    var costText by remember { mutableStateOf("") }

    val sheetTitle = LocalizedText("खर्च नोंदवा", "खर्च जोड़ें", "Log Expense").get(lang)
    val costLabel = LocalizedText("रक्कम (₹)", "राशि (₹)", "Amount (₹)").get(lang)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        shape = RoundedCornerShape(topStart = ShivarRadius.hero, topEnd = ShivarRadius.hero),
        dragHandle = { SheetDragHandle() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            SheetTitleRow(title = sheetTitle, lang = lang, onDismiss = onDismiss)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ExpenseCategory.entries.forEach { cat ->
                    val active = cat == selectedCategory
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(ShivarRadius.pill))
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedCategory = cat
                            },
                        shape = RoundedCornerShape(ShivarRadius.pill),
                        color = if (active) colors.obsidian else colors.surfaceSubtle,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = expenseCategoryIcon(cat),
                                contentDescription = null,
                                tint = if (active) colors.dockActiveDot else colors.accent,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = cat.label.get(lang),
                                color = if (active) colors.obsidianText else colors.text,
                                fontFamily = fontFamilyFor(lang),
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 12.5.sp,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            val startVoiceExpenseNote = rememberVoiceInputLauncher(
                lang = lang,
                prompt = strings.logNotePh,
            ) { spoken ->
                note = if (note.isBlank()) spoken else "$note, $spoken"
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                placeholder = {
                    Text(
                        text = strings.logNotePh,
                        color = colors.textMuted,
                        fontFamily = fontFamilyFor(lang),
                    )
                },
                trailingIcon = {
                    VoiceMicButton(
                        onClick = startVoiceExpenseNote,
                        contentDescription = when (lang) {
                            AppLanguage.MR -> "बोलून खर्च नोंदवा"
                            AppLanguage.HI -> "बोलकर खर्च लिखें"
                            AppLanguage.EN -> "Voice note"
                        },
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .size(36.dp),
                    )
                },
                singleLine = true,
                textStyle = TextStyle(
                    fontFamily = fontFamilyFor(lang),
                    fontSize = 14.5.sp,
                    color = colors.text,
                ),
                shape = RoundedCornerShape(ShivarRadius.input),
                colors = shivarTextFieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = costText,
                onValueChange = { costText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                label = {
                    Text(
                        text = costLabel,
                        fontFamily = fontFamilyFor(lang),
                    )
                },
                placeholder = {
                    Text(
                        text = strings.logCostPh,
                        color = colors.textMuted,
                        fontFamily = fontFamilyFor(lang),
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                textStyle = TextStyle(
                    fontFamily = LexendFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = colors.text,
                    fontFeatureSettings = "tnum",
                ),
                shape = RoundedCornerShape(ShivarRadius.input),
                colors = shivarTextFieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )

            Button(
                onClick = {
                    val cost = costText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                    val catPrefix = selectedCategory.label.get(lang)
                    val cleanNote = note.trim()
                    val finalNote = when {
                        cleanNote.isEmpty() -> catPrefix
                        selectedCategory == ExpenseCategory.SEED ||
                            selectedCategory == ExpenseCategory.TRANSPORT -> "$catPrefix: $cleanNote"
                        else -> cleanNote
                    }
                    onSave(selectedCategory, finalNote, cost)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = Color.White,
                ),
                shape = RoundedCornerShape(ShivarRadius.pill),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) {
                Text(
                    text = strings.addLogEntry,
                    fontFamily = fontFamilyFor(lang),
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogSaleSheet(
    lang: AppLanguage,
    suggestedRatePerQtl: Double?,
    onDismiss: () -> Unit,
    onSave: (qtlSold: Double, ratePerQtl: Double, marketName: String) -> Unit,
) {
    val colors = LocalShivarColors.current
    val strings = AppStrings.forLang(lang)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var qtlText by remember { mutableStateOf("") }
    var rateText by remember {
        mutableStateOf(
            if (suggestedRatePerQtl != null && suggestedRatePerQtl > 0) {
                suggestedRatePerQtl.toInt().toString()
            } else {
                ""
            }
        )
    }
    var marketName by remember { mutableStateOf("") }

    val qtl = qtlText.toDoubleOrNull() ?: 0.0
    val rate = rateText.toDoubleOrNull() ?: 0.0
    val computedTotal = qtl * rate
    val canSave = qtl > 0.0 && rate > 0.0

    val totalLbl = LocalizedText("एकूण विक्री रक्कम", "कुल बिक्री राशि", "Total Sale Revenue").get(lang)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        shape = RoundedCornerShape(topStart = ShivarRadius.hero, topEnd = ShivarRadius.hero),
        dragHandle = { SheetDragHandle() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(13.dp),
        ) {
            SheetTitleRow(title = strings.logSaleBtn, lang = lang, onDismiss = onDismiss)

            OutlinedTextField(
                value = qtlText,
                onValueChange = { qtlText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                label = { Text(strings.saleQtlPh, fontFamily = fontFamilyFor(lang)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                textStyle = TextStyle(
                    fontFamily = LexendFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = colors.text,
                    fontFeatureSettings = "tnum",
                ),
                shape = RoundedCornerShape(ShivarRadius.input),
                colors = shivarTextFieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = rateText,
                onValueChange = { rateText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                label = { Text(strings.saleRatePh, fontFamily = fontFamilyFor(lang)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                textStyle = TextStyle(
                    fontFamily = LexendFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = colors.text,
                    fontFeatureSettings = "tnum",
                ),
                shape = RoundedCornerShape(ShivarRadius.input),
                colors = shivarTextFieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = marketName,
                onValueChange = { marketName = it },
                placeholder = {
                    Text(
                        text = strings.saleMarketPh,
                        color = colors.textMuted,
                        fontFamily = fontFamilyFor(lang),
                    )
                },
                singleLine = true,
                textStyle = TextStyle(
                    fontFamily = fontFamilyFor(lang),
                    fontSize = 14.5.sp,
                    color = colors.text,
                ),
                shape = RoundedCornerShape(ShivarRadius.input),
                colors = shivarTextFieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )

            // Live auto-computed total preview
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(ShivarRadius.input))
                    .background(colors.positiveSoft)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Payments,
                        contentDescription = null,
                        tint = colors.positive,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = totalLbl,
                        color = colors.positive,
                        fontFamily = fontFamilyFor(lang),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                    )
                }
                Text(
                    text = if (computedTotal > 0.0) formatInr(computedTotal) else "₹0",
                    color = colors.positive,
                    fontFamily = LexendFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                )
            }

            Button(
                onClick = { onSave(qtl, rate, marketName.trim()) },
                enabled = canSave,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.positive,
                    contentColor = Color.White,
                    disabledContainerColor = colors.surfaceSubtle,
                    disabledContentColor = colors.textMuted,
                ),
                shape = RoundedCornerShape(ShivarRadius.pill),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) {
                Text(
                    text = strings.logSaleBtn,
                    fontFamily = fontFamilyFor(lang),
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTaskSheet(
    lang: AppLanguage,
    onDismiss: () -> Unit,
    onSave: (title: String, dueTs: Long, isSpray: Boolean, scheduleReminder: Boolean) -> Unit,
) {
    val colors = LocalShivarColors.current
    val strings = AppStrings.forLang(lang)
    val haptics = LocalHapticFeedback.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var title by remember { mutableStateOf("") }
    var dueInDays by remember { mutableIntStateOf(3) }
    var isSpray by remember { mutableStateOf(false) }
    var scheduleReminder by remember { mutableStateOf(true) }

    val quickSuggestions = remember(lang) {
        when (lang) {
            AppLanguage.MR -> listOf("पालाश खत हप्ता", "करपा प्रतिबंधक फवारणी", "ठिबक फिल्टर स्वच्छता")
            AppLanguage.HI -> listOf("पोटाश खाद खुराक", "झुलसा फफूंदनाशक स्प्रे", "ड्रिप फिल्टर सफाई")
            AppLanguage.EN -> listOf("Potash top-dress", "Fungicide spray check", "Flush drip lines")
        }
    }
    val reminderLabel = LocalizedText(
        "सकाळी ७:०० वाजता रिमाइंडर सूचना",
        "सुबह 7:00 बजे रिमाइंडर सूचना",
        "7:00 AM local reminder alert",
    ).get(lang)
    val reminderSub = LocalizedText(
        "ऑफलाइन असतानाही वेळेवर सूचना मिळेल",
        "ऑफ़लाइन होने पर भी समय पर अलर्ट मिलेगा",
        "Delivered via WorkManager even offline",
    ).get(lang)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        shape = RoundedCornerShape(topStart = ShivarRadius.hero, topEnd = ShivarRadius.hero),
        dragHandle = { SheetDragHandle() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(13.dp),
        ) {
            SheetTitleRow(title = strings.addCustomTask, lang = lang, onDismiss = onDismiss)

            val startVoiceTaskTitle = rememberVoiceInputLauncher(
                lang = lang,
                prompt = strings.taskTitlePh,
            ) { spoken ->
                title = spoken
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                placeholder = {
                    Text(
                        text = strings.taskTitlePh,
                        color = colors.textMuted,
                        fontFamily = fontFamilyFor(lang),
                    )
                },
                trailingIcon = {
                    VoiceMicButton(
                        onClick = startVoiceTaskTitle,
                        contentDescription = when (lang) {
                            AppLanguage.MR -> "बोलून काम लिहा"
                            AppLanguage.HI -> "बोलकर काम लिखें"
                            AppLanguage.EN -> "Voice task"
                        },
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .size(36.dp),
                    )
                },
                singleLine = true,
                textStyle = TextStyle(
                    fontFamily = fontFamilyFor(lang),
                    fontSize = 14.5.sp,
                    color = colors.text,
                ),
                shape = RoundedCornerShape(ShivarRadius.input),
                colors = shivarTextFieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                quickSuggestions.forEach { sug ->
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(ShivarRadius.pill))
                            .clickable { title = sug },
                        shape = RoundedCornerShape(ShivarRadius.pill),
                        color = colors.surfaceSubtle,
                    ) {
                        Text(
                            text = sug,
                            color = colors.textMuted,
                            fontFamily = fontFamilyFor(lang),
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                        )
                    }
                }
            }

            FieldLabel(text = strings.dueInLabel, lang = lang)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                DUE_IN_PRESETS.forEach { d ->
                    val label = when (d) {
                        0 -> strings.today
                        1 -> strings.tomorrow
                        else -> "+${d}d"
                    }
                    PresetPill(
                        label = label,
                        selected = d == dueInDays,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            dueInDays = d
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Spray weather alert toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(ShivarRadius.input))
                    .background(if (isSpray) colors.warnBg else colors.surfaceSubtle)
                    .clickable { isSpray = !isSpray }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = if (isSpray) colors.warn else colors.textMuted,
                    modifier = Modifier.size(19.dp),
                )
                Text(
                    text = strings.sprayTaskToggle,
                    color = colors.text,
                    fontFamily = fontFamilyFor(lang),
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.5.sp,
                    modifier = Modifier.weight(1f),
                )
                Switch(
                    checked = isSpray,
                    onCheckedChange = { isSpray = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = colors.amber,
                    ),
                )
            }

            // 7 AM WorkManager reminder toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(ShivarRadius.input))
                    .background(if (scheduleReminder) colors.accentTint else colors.surfaceSubtle)
                    .clickable { scheduleReminder = !scheduleReminder }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = if (scheduleReminder) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsNone,
                    contentDescription = null,
                    tint = if (scheduleReminder) colors.accent else colors.textMuted,
                    modifier = Modifier.size(19.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = reminderLabel,
                        color = colors.text,
                        fontFamily = fontFamilyFor(lang),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.5.sp,
                    )
                    Text(
                        text = reminderSub,
                        color = colors.textMuted,
                        fontFamily = fontFamilyFor(lang),
                        fontSize = 11.sp,
                    )
                }
                Switch(
                    checked = scheduleReminder,
                    onCheckedChange = { scheduleReminder = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = colors.accent,
                    ),
                )
            }

            Button(
                onClick = {
                    val clean = title.trim()
                    if (clean.isNotEmpty()) {
                        val dueTs = System.currentTimeMillis() + dueInDays.toLong() * 86_400_000L
                        onSave(clean, dueTs, isSpray, scheduleReminder)
                    }
                },
                enabled = title.trim().isNotEmpty(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = Color.White,
                    disabledContainerColor = colors.surfaceSubtle,
                    disabledContentColor = colors.textMuted,
                ),
                shape = RoundedCornerShape(ShivarRadius.pill),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) {
                Text(
                    text = strings.addCustomTask,
                    fontFamily = fontFamilyFor(lang),
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                )
            }
        }
    }
}

@Composable
private fun SheetDragHandle() {
    val colors = LocalShivarColors.current
    Box(
        modifier = Modifier
            .padding(top = 10.dp, bottom = 4.dp)
            .width(38.dp)
            .height(4.dp)
            .clip(CircleShape)
            .background(colors.border),
    )
}

@Composable
private fun SheetTitleRow(
    title: String,
    lang: AppLanguage,
    onDismiss: () -> Unit,
) {
    val colors = LocalShivarColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = title,
            color = colors.text,
            fontFamily = fontFamilyFor(lang),
            fontWeight = FontWeight.ExtraBold,
            fontSize = 20.sp,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        IconButton(
            onClick = onDismiss,
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(colors.surfaceSubtle),
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = AppStrings.forLang(lang).close,
                tint = colors.text,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun FieldLabel(
    text: String,
    lang: AppLanguage,
) {
    val colors = LocalShivarColors.current
    Text(
        text = text,
        color = colors.textMuted,
        fontFamily = fontFamilyFor(lang),
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.5.sp,
    )
}

@Composable
private fun PresetPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalShivarColors.current
    Box(
        modifier = modifier
            .heightIn(min = 38.dp)
            .clip(RoundedCornerShape(ShivarRadius.pill))
            .background(if (selected) colors.accent else colors.surfaceSubtle)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (selected) Color.White else colors.text,
            fontFamily = LexendFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 11.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = TextStyle(fontFeatureSettings = "tnum"),
        )
    }
}

@Composable
private fun shivarTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = LocalShivarColors.current.accent,
    unfocusedBorderColor = LocalShivarColors.current.border,
    focusedContainerColor = LocalShivarColors.current.surfaceSubtle,
    unfocusedContainerColor = LocalShivarColors.current.surfaceSubtle,
    cursorColor = LocalShivarColors.current.accent,
    focusedLabelColor = LocalShivarColors.current.accent,
    unfocusedLabelColor = LocalShivarColors.current.textMuted,
)
