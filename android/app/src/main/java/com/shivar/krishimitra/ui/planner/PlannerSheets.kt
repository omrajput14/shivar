package com.shivar.krishimitra.ui.planner

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Agriculture
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CalendarMonth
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
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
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
import com.shivar.krishimitra.data.model.FarmPlot
import com.shivar.krishimitra.data.model.LocalizedText
import com.shivar.krishimitra.data.model.PlannerCrop
import com.shivar.krishimitra.data.model.formatInr
import com.shivar.krishimitra.data.sync.ReminderKind
import com.shivar.krishimitra.data.sync.ReminderScheduler
import com.shivar.krishimitra.ui.theme.LexendFontFamily
import com.shivar.krishimitra.ui.theme.LocalShivarColors
import com.shivar.krishimitra.ui.theme.ShivarRadius
import com.shivar.krishimitra.ui.theme.fontFamilyFor
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private const val DAY_MS = 86_400_000L
private val ACRE_PRESETS = listOf(0.5, 1.0, 2.0, 3.0, 5.0)
private val SOWING_PRESETS_DAYS = listOf(0, 15, 30, 60, 120, 180)
private val DUE_IN_PRESETS = listOf(0, 1, 3, 7, 10, 14)
private val REPEAT_PRESETS_DAYS = listOf(0, 7, 10, 14)

private enum class TimeSlot(val hour: Int, val minute: Int, val label: LocalizedText) {
    MORNING_SPRAY(6, 30, LocalizedText("स. ६:३०", "सु. 6:30", "6:30 AM")),
    FIELD_WORK(8, 0, LocalizedText("स. ८:००", "सु. 8:00", "8:00 AM")),
    EVENING_SPRAY(17, 0, LocalizedText("सायं. ५:००", "शाम 5:00", "5:00 PM")),
}

private data class QuickTaskSuggestion(
    val text: String,
    val preferredSlot: TimeSlot? = null,
)

fun cropIconFor(crop: PlannerCrop): ImageVector = when (crop) {
    PlannerCrop.BANANA -> Icons.Rounded.Eco
    PlannerCrop.COTTON -> Icons.Rounded.Cloud
    PlannerCrop.MAIZE -> Icons.Rounded.Grass
    PlannerCrop.BAJRA -> Icons.Rounded.Grain
    PlannerCrop.JOWAR -> Icons.Rounded.Grass
    PlannerCrop.SOYBEAN -> Icons.Rounded.Spa
    PlannerCrop.GRAM -> Icons.Rounded.Grain
    PlannerCrop.WHEAT -> Icons.Rounded.Grass
    PlannerCrop.TUR -> Icons.Rounded.Eco
    PlannerCrop.ONION -> Icons.Rounded.Grain
    PlannerCrop.TOMATO -> Icons.Rounded.LocalFlorist
    PlannerCrop.BRINJAL -> Icons.Rounded.LocalFlorist
}

fun reminderKindIcon(kind: ReminderKind): ImageVector = when (kind) {
    ReminderKind.SPRAY -> Icons.Rounded.Shield
    ReminderKind.FERTILIZER -> Icons.Rounded.Science
    ReminderKind.WATER -> Icons.Rounded.WaterDrop
    ReminderKind.OTHER -> Icons.Rounded.NotificationsActive
}

fun reminderKindLabel(kind: ReminderKind, lang: AppLanguage): String = when (kind) {
    ReminderKind.SPRAY -> LocalizedText("फवारणी", "छिड़काव", "Spray").get(lang)
    ReminderKind.FERTILIZER -> LocalizedText("खत", "खाद", "Fertilizer").get(lang)
    ReminderKind.WATER -> LocalizedText("पाणी", "सिंचाई", "Water").get(lang)
    ReminderKind.OTHER -> LocalizedText("इतर काम", "अन्य काम", "Other").get(lang)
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

private fun quickSuggestionsFor(
    crop: PlannerCrop,
    kind: ReminderKind,
    lang: AppLanguage,
): List<QuickTaskSuggestion> = when (kind) {
    ReminderKind.SPRAY -> when (crop) {
        PlannerCrop.BANANA -> listOf(
            QuickTaskSuggestion(LocalizedText("सिगाटोका करपा फवारणी", "सिगाटोका फफूंदनाशक स्प्रे", "Sigatoka fungicide spray").get(lang), TimeSlot.MORNING_SPRAY),
            QuickTaskSuggestion(LocalizedText("00:00:50 घड फवारणी", "00:00:50 घड़ स्प्रे", "00:00:50 bunch spray").get(lang), TimeSlot.MORNING_SPRAY),
            QuickTaskSuggestion(LocalizedText("निंबोळी तेल फवारणी", "नीम तेल छिड़काव", "Neem oil spray").get(lang), TimeSlot.EVENING_SPRAY),
        )
        PlannerCrop.ONION -> listOf(
            QuickTaskSuggestion(LocalizedText("थ्रिप्स फवारणी (संध्याकाळी)", "थ्रिप्स स्प्रे (शाम को)", "Thrips spray (evening)").get(lang), TimeSlot.EVENING_SPRAY),
            QuickTaskSuggestion(LocalizedText("जांभळा करपा फवारणी", "बैंगनी धब्बा स्प्रे", "Purple blotch spray").get(lang), TimeSlot.MORNING_SPRAY),
            QuickTaskSuggestion(LocalizedText("00:52:34 / 00:00:50 फवारणी", "00:52:34 / 00:00:50 स्प्रे", "00:52:34 / 00:00:50 spray").get(lang), TimeSlot.MORNING_SPRAY),
        )
        PlannerCrop.TOMATO -> listOf(
            QuickTaskSuggestion(LocalizedText("पांढरी माशी / निंबोळी तेल", "सफेद मक्खी / नीम तेल", "Whitefly / Neem oil").get(lang), TimeSlot.EVENING_SPRAY),
            QuickTaskSuggestion(LocalizedText("कॅल्शियम + बोरॉन फवारणी", "कैल्शियम + बोरॉन स्प्रे", "Calcium + Boron spray").get(lang), TimeSlot.MORNING_SPRAY),
            QuickTaskSuggestion(LocalizedText("फळ पोखरणारी अळी फवारणी", "फल छेदक स्प्रे", "Fruit borer spray").get(lang), TimeSlot.EVENING_SPRAY),
        )
        PlannerCrop.COTTON -> listOf(
            QuickTaskSuggestion(LocalizedText("लाल्या प्रतिबंध MgSO₄ फवारणी", "लाल पत्ता MgSO₄ स्प्रे", "Laleya MgSO₄ + Urea spray").get(lang), TimeSlot.MORNING_SPRAY),
            QuickTaskSuggestion(LocalizedText("रसशोषक कीड फवारणी", "रस चूसक कीट स्प्रे", "Sucking pest spray").get(lang), TimeSlot.EVENING_SPRAY),
            QuickTaskSuggestion(LocalizedText("गुलाबी बोंड अळी फवारणी", "गुलाबी सुंडी स्प्रे", "Pink bollworm spray").get(lang), TimeSlot.EVENING_SPRAY),
        )
        PlannerCrop.MAIZE -> listOf(
            QuickTaskSuggestion(LocalizedText("लष्करी अळी (FAW) पोंग्यात फवारणी", "FAW पोंगे में स्प्रे", "Fall armyworm whorl spray").get(lang), TimeSlot.EVENING_SPRAY),
            QuickTaskSuggestion(LocalizedText("00:52:34 दाणे भरणे फवारणी", "00:52:34 दाना भराव स्प्रे", "00:52:34 grain-fill spray").get(lang), TimeSlot.MORNING_SPRAY),
        )
        PlannerCrop.BAJRA -> listOf(
            QuickTaskSuggestion(LocalizedText("मॅन्कोझेब अर्गट/गोसावी प्रतिबंध", "मैंकोज़ेब अरगट बचाव", "Mancozeb Ergot/Gosavi shield").get(lang), TimeSlot.MORNING_SPRAY),
            QuickTaskSuggestion(LocalizedText("00:52:34 दाणे भरणे फवारणी", "00:52:34 दाना भराव स्प्रे", "00:52:34 grain-fill spray").get(lang), TimeSlot.MORNING_SPRAY),
        )
        PlannerCrop.JOWAR -> listOf(
            QuickTaskSuggestion(LocalizedText("खोडमाशी/खोडकिडा पोंगा फवारणी", "तना छेदक पोंगा स्प्रे", "Stem borer whorl spray").get(lang), TimeSlot.EVENING_SPRAY),
            QuickTaskSuggestion(LocalizedText("00:52:34 पोटरी फवारणी", "00:52:34 गभोट स्प्रे", "00:52:34 boot-stage spray").get(lang), TimeSlot.MORNING_SPRAY),
        )
        PlannerCrop.SOYBEAN -> listOf(
            QuickTaskSuggestion(LocalizedText("उंटअळी / खोडमाशी फवारणी", "सेमीलूपर / तना मक्खी स्प्रे", "Semilooper / stem fly spray").get(lang), TimeSlot.EVENING_SPRAY),
            QuickTaskSuggestion(LocalizedText("तांबेरा फवारणी (टेब्युकोनाझोल)", "रतुआ स्प्रे (टेब्यूकोनाज़ोल)", "Rust spray (Tebuconazole)").get(lang), TimeSlot.MORNING_SPRAY),
        )
        PlannerCrop.GRAM -> listOf(
            QuickTaskSuggestion(LocalizedText("घाटे अळी फवारणी (इमामेक्टिन)", "फली छेदक स्प्रे (इमामेक्टिन)", "Pod borer spray (Emamectin)").get(lang), TimeSlot.EVENING_SPRAY),
            QuickTaskSuggestion(LocalizedText("00:52:34 घाटे भरणे फवारणी", "00:52:34 फली भराव स्प्रे", "00:52:34 pod-fill spray").get(lang), TimeSlot.MORNING_SPRAY),
        )
        PlannerCrop.WHEAT -> listOf(
            QuickTaskSuggestion(LocalizedText("तांबेरा फवारणी (प्रोपिकोनाझोल)", "रतुआ स्प्रे (प्रोपिकोनाज़ोल)", "Rust spray (Propiconazole)").get(lang), TimeSlot.MORNING_SPRAY),
            QuickTaskSuggestion(LocalizedText("ओंबी मावा नियंत्रण फवारणी", "माहू नियंत्रण स्प्रे", "Earhead aphid spray").get(lang), TimeSlot.EVENING_SPRAY),
        )
        PlannerCrop.TUR -> listOf(
            QuickTaskSuggestion(LocalizedText("फुलगळ 00:52:34 + बोरॉन फवारणी", "फूल झड़ना रोकथाम स्प्रे", "00:52:34 + Boron bloom spray").get(lang), TimeSlot.MORNING_SPRAY),
            QuickTaskSuggestion(LocalizedText("मारुका / शेंगा अळी फवारणी", "मारुका / फली छेदक स्प्रे", "Maruca / pod borer spray").get(lang), TimeSlot.EVENING_SPRAY),
        )
        PlannerCrop.BRINJAL -> listOf(
            QuickTaskSuggestion(LocalizedText("शेंडा अळी स्पिनोसॅड फवारणी", "तना छेदक स्पिनोसैड स्प्रे", "BSFB Spinosad spray").get(lang), TimeSlot.EVENING_SPRAY),
            QuickTaskSuggestion(LocalizedText("कॅल्शियम + बोरॉन भरीत चमक", "कैल्शियम + बोरॉन चमक स्प्रे", "Calcium + Boron fruit gloss").get(lang), TimeSlot.MORNING_SPRAY),
        )
    }
    ReminderKind.FERTILIZER -> when (crop) {
        PlannerCrop.BANANA -> listOf(
            QuickTaskSuggestion(LocalizedText("ठिबक खत हप्ता (युरिया/पालाश)", "ड्रिप खाद खुराक", "Drip fertigation split").get(lang), TimeSlot.FIELD_WORK),
            QuickTaskSuggestion(LocalizedText("विद्राव्य 19:19:19 / 12:61:00", "घुलनशील 19:19:19 / 12:61:00", "Water-soluble NPK feed").get(lang), TimeSlot.FIELD_WORK),
            QuickTaskSuggestion(LocalizedText("00:00:50 ठिबक हप्ता", "00:00:50 ड्रिप खुराक", "00:00:50 drip dose").get(lang), TimeSlot.FIELD_WORK),
        )
        PlannerCrop.ONION -> listOf(
            QuickTaskSuggestion(LocalizedText("युरिया हप्ता (45 दिवसांपूर्वी)", "यूरिया खुराक (45 दिन पूर्व)", "Urea split (before Day 45)").get(lang), TimeSlot.FIELD_WORK),
            QuickTaskSuggestion(LocalizedText("00:00:50 पालाश हप्ता", "00:00:50 पोटाश खुराक", "00:00:50 potash feed").get(lang), TimeSlot.FIELD_WORK),
        )
        else -> listOf(
            QuickTaskSuggestion(LocalizedText("युरिया खत हप्ता", "यूरिया खाद खुराक", "Urea top-dress").get(lang), TimeSlot.FIELD_WORK),
            QuickTaskSuggestion(LocalizedText("पालाश / 00:00:50 हप्ता", "पोटाश / 00:00:50 खुराक", "Potash / 00:00:50 feed").get(lang), TimeSlot.FIELD_WORK),
        )
    }
    ReminderKind.WATER -> listOf(
        QuickTaskSuggestion(LocalizedText("ठिबक पाणी देणे", "ड्रिप सिंचाई चालू करें", "Run drip irrigation").get(lang), TimeSlot.FIELD_WORK),
        QuickTaskSuggestion(LocalizedText("ठिबक फिल्टर / लाईन फ्लश", "ड्रिप फिल्टर / लाइन सफाई", "Flush drip filter & lines").get(lang), TimeSlot.FIELD_WORK),
        QuickTaskSuggestion(LocalizedText("पाण्याचा निचरा तपासणे", "जल निकासी जांचें", "Check furrow drainage").get(lang), TimeSlot.FIELD_WORK),
    )
    ReminderKind.OTHER -> listOf(
        QuickTaskSuggestion(LocalizedText("तण काढणी / कोळपणी", "निराई / गुड़ाई", "Weeding / interculture").get(lang), TimeSlot.FIELD_WORK),
        QuickTaskSuggestion(LocalizedText("फेरोमोन / चिकट सापळे तपासणी", "ट्रैप जांच", "Check sticky/pheromone traps").get(lang), TimeSlot.FIELD_WORK),
        QuickTaskSuggestion(LocalizedText("पिल्ले काढणे / बांधणी", "कल्ले हटाना / बांधाई", "Desuckering / staking").get(lang), TimeSlot.FIELD_WORK),
    )
}

/** Converts UTC midnight millis from Material3 DatePicker to local-timezone date millis. */
private fun utcPickerMillisToLocalDay(utcMillis: Long): Long {
    val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        timeInMillis = utcMillis
    }
    return Calendar.getInstance().apply {
        set(Calendar.YEAR, utcCal.get(Calendar.YEAR))
        set(Calendar.MONTH, utcCal.get(Calendar.MONTH))
        set(Calendar.DAY_OF_MONTH, utcCal.get(Calendar.DAY_OF_MONTH))
        set(Calendar.HOUR_OF_DAY, 12)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}

private fun localDayToUtcPickerMillis(localMillis: Long): Long {
    val localCal = Calendar.getInstance().apply { timeInMillis = localMillis }
    return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(
            localCal.get(Calendar.YEAR),
            localCal.get(Calendar.MONTH),
            localCal.get(Calendar.DAY_OF_MONTH),
            0,
            0,
            0,
        )
    }.timeInMillis
}

private fun isSameLocalDay(aMs: Long, bMs: Long): Boolean {
    val a = Calendar.getInstance().apply { timeInMillis = aMs }
    val b = Calendar.getInstance().apply { timeInMillis = bMs }
    return a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
        a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddPlotSheet(
    lang: AppLanguage,
    existingPlotCount: Int,
    initialCrop: PlannerCrop = PlannerCrop.BANANA,
    initialFilters: PlotPlanFilters = PlotPlanFilters(),
    editingPlot: FarmPlot? = null,
    onDismiss: () -> Unit,
    onSave: (crop: PlannerCrop, name: String, acres: Double, sowingTs: Long, filters: PlotPlanFilters) -> Unit,
) {
    val colors = LocalShivarColors.current
    val strings = AppStrings.forLang(lang)
    val haptics = LocalHapticFeedback.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val isEditing = editingPlot != null
    var selectedCrop by remember { mutableStateOf(editingPlot?.crop ?: initialCrop) }
    var plotName by remember { mutableStateOf(editingPlot?.name.orEmpty()) }
    var acresText by remember {
        mutableStateOf(
            PlannerFinance.formatQty(editingPlot?.acres ?: 1.5),
        )
    }
    var sowingTs by remember {
        mutableLongStateOf(
            editingPlot?.sowingTs ?: (System.currentTimeMillis() - 15L * DAY_MS),
        )
    }
    var selectedFilters by remember { mutableStateOf(initialFilters) }
    var showDatePicker by remember { mutableStateOf(false) }

    val parsedAcres = acresText.toDoubleOrNull()?.takeIf { it > 0.0 }
    val ageDays = PlannerFinance.daysSinceSowing(sowingTs)
    val profile = AgronomySchedules.profileFor(selectedCrop)
    val activeStage = AgronomySchedules.activeStage(selectedCrop, ageDays)
    val totalDays = AgronomySchedules.totalDurationDays(selectedCrop)
    val estHarvestTs = sowingTs + totalDays.toLong() * DAY_MS
    val dateFmt = remember(lang) { SimpleDateFormat("d MMM yyyy", lang.locale) }
    val harvestFmt = remember(lang) { SimpleDateFormat("MMM yyyy", lang.locale) }

    val sheetTitle = if (isEditing) {
        LocalizedText("प्लॉट बदला", "खेत संपादित करें", "Edit Plot").get(lang)
    } else {
        strings.addPlot
    }
    val saveLabel = if (isEditing) {
        LocalizedText("बदल जतन करा", "बदलाव सहेजें", "Save Changes").get(lang)
    } else {
        strings.addPlot
    }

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

            // Crop selector strip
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
                            modifier = Modifier
                                .heightIn(min = 38.dp)
                                .padding(horizontal = 13.dp, vertical = 8.dp),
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

            // Live crop stage & harvest preview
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
                        text = "${profile.variety.get(lang)} · ${totalDays}d",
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

            // Exact Decimal Acres input + Quick chips
            FieldLabel(text = "${strings.plotAreaLabel} (${strings.acresUnit})", lang = lang)
            OutlinedTextField(
                value = acresText,
                onValueChange = { raw ->
                    val filtered = raw.filter { it.isDigit() || it == '.' }
                    if (filtered.count { it == '.' } <= 1) {
                        acresText = filtered
                    }
                },
                placeholder = {
                    Text(
                        text = "1.5 / 2.25 / 4",
                        color = colors.textMuted,
                        fontFamily = LexendFontFamily,
                    )
                },
                suffix = {
                    Text(
                        text = strings.acresUnit,
                        color = colors.textMuted,
                        fontFamily = fontFamilyFor(lang),
                        fontSize = 13.sp,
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ACRE_PRESETS.forEach { ac ->
                    PresetPill(
                        label = PlannerFinance.formatQty(ac),
                        selected = parsedAcres != null && kotlin.math.abs(parsedAcres - ac) < 0.001,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            acresText = PlannerFinance.formatQty(ac)
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Planting Date Picker + Quick presets (including 2m / 4m / 6m for Banana & Cotton)
            FieldLabel(
                text = "${strings.sowingDate}: ${dateFmt.format(Date(sowingTs))} (${if (ageDays == 0) strings.today else "$ageDays ${strings.daysAgo}"})",
                lang = lang,
            )
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(ShivarRadius.input))
                    .clickable { showDatePicker = true },
                shape = RoundedCornerShape(ShivarRadius.input),
                color = colors.surfaceSubtle,
                border = BorderStroke(1.dp, colors.border),
            ) {
                Row(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = dateFmt.format(Date(sowingTs)),
                            color = colors.text,
                            fontFamily = fontFamilyFor(lang),
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                        )
                    }
                    Text(
                        text = LocalizedText("तारीख बदला", "तारीख बदलें", "Pick date").get(lang),
                        color = colors.accent,
                        fontFamily = fontFamilyFor(lang),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp,
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                SOWING_PRESETS_DAYS.forEach { d ->
                    val label = when (d) {
                        0 -> strings.today
                        30 -> "1m"
                        60 -> "2m"
                        120 -> "4m"
                        180 -> "6m"
                        else -> "${d}d"
                    }
                    PresetPill(
                        label = label,
                        selected = kotlin.math.abs(ageDays - d) <= 1,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            sowingTs = System.currentTimeMillis() - d.toLong() * DAY_MS
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Field Filters: Irrigation | Soil | Goal (tailors fertilizer & AI plan!)
            FieldLabel(
                text = LocalizedText("सिंचन पद्धत", "सिंचाई प्रणाली", "Irrigation mode").get(lang),
                lang = lang,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                IrrigationMode.entries.forEach { mode ->
                    PresetPill(
                        label = mode.label.get(lang),
                        selected = selectedFilters.irrigation == mode,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            selectedFilters = selectedFilters.copy(irrigation = mode)
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            FieldLabel(
                text = LocalizedText("जमीन प्रकार", "मिट्टी का प्रकार", "Soil type").get(lang),
                lang = lang,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                SoilProfileType.entries.forEach { soil ->
                    PresetPill(
                        label = soil.label.get(lang),
                        selected = selectedFilters.soil == soil,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            selectedFilters = selectedFilters.copy(soil = soil)
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            FieldLabel(
                text = LocalizedText("प्लॅन उद्दिष्ट", "योजना लक्ष्य", "Plan goal").get(lang),
                lang = lang,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                YieldGoalMode.entries.forEach { goal ->
                    PresetPill(
                        label = goal.label.get(lang),
                        selected = selectedFilters.goal == goal,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            selectedFilters = selectedFilters.copy(goal = goal)
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            Button(
                onClick = {
                    val safeAcres = (parsedAcres ?: 1.0).coerceAtLeast(0.1)
                    val cleanName = plotName.trim().ifBlank {
                        AgronomySchedules.defaultPlotName(selectedCrop, existingPlotCount, lang)
                    }
                    onSave(selectedCrop, cleanName, safeAcres, sowingTs, selectedFilters)
                },
                enabled = parsedAcres != null,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = Color.White,
                    disabledContainerColor = colors.surfaceSubtle,
                    disabledContentColor = colors.textMuted,
                ),
                shape = RoundedCornerShape(ShivarRadius.pill),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp),
            ) {
                Text(
                    text = saveLabel,
                    fontFamily = fontFamilyFor(lang),
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                )
            }
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = localDayToUtcPickerMillis(sowingTs),
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { utcMs ->
                            val localMs = utcPickerMillisToLocalDay(utcMs)
                            sowingTs = localMs.coerceAtMost(System.currentTimeMillis())
                        }
                        showDatePicker = false
                    },
                ) {
                    Text(
                        text = LocalizedText("निवडा", "चुनें", "OK").get(lang),
                        color = colors.accent,
                        fontFamily = fontFamilyFor(lang),
                        fontWeight = FontWeight.Bold,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(
                        text = strings.cancel,
                        color = colors.textMuted,
                        fontFamily = fontFamilyFor(lang),
                    )
                }
            },
        ) {
            DatePicker(state = pickerState)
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
                            modifier = Modifier
                                .heightIn(min = 38.dp)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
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
                    .heightIn(min = 52.dp),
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
                    .heightIn(min = 52.dp),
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
    crop: PlannerCrop = PlannerCrop.BANANA,
    prefillTitle: String = "",
    prefillKind: ReminderKind = ReminderKind.SPRAY,
    prefillDueTs: Long? = null,
    sprayRiskToday: Boolean = false,
    nextSafeDayLabel: String = "",
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        dueTs: Long,
        kind: ReminderKind,
        repeatDays: Int,
        scheduleReminder: Boolean,
    ) -> Unit,
) {
    val colors = LocalShivarColors.current
    val strings = AppStrings.forLang(lang)
    val haptics = LocalHapticFeedback.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedKind by remember { mutableStateOf(prefillKind) }
    var title by remember { mutableStateOf(prefillTitle) }
    var selectedDateMs by remember {
        mutableLongStateOf(prefillDueTs ?: (System.currentTimeMillis() + DAY_MS))
    }
    var selectedSlot by remember {
        mutableStateOf(
            if (prefillKind == ReminderKind.SPRAY) TimeSlot.MORNING_SPRAY else TimeSlot.FIELD_WORK,
        )
    }
    var repeatDays by remember { mutableIntStateOf(0) }
    var scheduleReminder by remember { mutableStateOf(true) }
    var showDatePicker by remember { mutableStateOf(false) }

    val quickSuggestions = remember(crop, selectedKind, lang) {
        quickSuggestionsFor(crop, selectedKind, lang)
    }
    val dateFmt = remember(lang) { SimpleDateFormat("EEE, d MMM", lang.locale) }
    val isTodaySelected = isSameLocalDay(selectedDateMs, System.currentTimeMillis())

    val sheetTitle = LocalizedText(
        "फवारणी / काम रिमाइंडर",
        "छिड़काव / काम रिमाइंडर",
        "Add Farm Reminder",
    ).get(lang)
    val timeLabel = LocalizedText("वेळ निवडा", "समय चुनें", "Reminder time").get(lang)
    val repeatLabel = LocalizedText("पुन्हा आठवण (Repeat)", "दोहराएं (Repeat)", "Repeat cycle").get(lang)
    val reminderLabel = LocalizedText(
        "वेळेवर फोन सूचना चालू ठेवा",
        "समय पर फोन अलर्ट चालू रखें",
        "Phone notification alert",
    ).get(lang)
    val reminderSub = LocalizedText(
        "इंटरनेट बंद किंवा फोन रीस्टार्ट झाल्यावरही सूचना मिळेल",
        "इंटरनेट बंद या फोन रीस्टार्ट होने पर भी अलर्ट मिलेगा",
        "Fires reliably even offline or after reboot",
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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SheetTitleRow(title = sheetTitle, lang = lang, onDismiss = onDismiss)

            // 4 Category pills: Spray | Fertilizer | Water | Other
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ReminderKind.entries.forEach { kind ->
                    val active = kind == selectedKind
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(ShivarRadius.pill))
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedKind = kind
                                selectedSlot = if (kind == ReminderKind.SPRAY) {
                                    TimeSlot.MORNING_SPRAY
                                } else {
                                    TimeSlot.FIELD_WORK
                                }
                            },
                        shape = RoundedCornerShape(ShivarRadius.pill),
                        color = if (active) colors.obsidian else colors.surfaceSubtle,
                    ) {
                        Row(
                            modifier = Modifier
                                .heightIn(min = 38.dp)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = reminderKindIcon(kind),
                                contentDescription = null,
                                tint = if (active) colors.dockActiveDot else colors.accent,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = reminderKindLabel(kind, lang),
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

            // Title input + voice mic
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

            // Crop & category aware 1-tap quick chips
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
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                title = sug.text
                                sug.preferredSlot?.let { selectedSlot = it }
                            },
                        shape = RoundedCornerShape(ShivarRadius.pill),
                        color = colors.surfaceSubtle,
                        border = BorderStroke(1.dp, colors.border),
                    ) {
                        Text(
                            text = sug.text,
                            color = colors.text,
                            fontFamily = fontFamilyFor(lang),
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                        )
                    }
                }
            }

            // Date selector + Calendar picker
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FieldLabel(text = "${strings.dueInLabel} (${dateFmt.format(Date(selectedDateMs))})", lang = lang)
                TextButton(onClick = { showDatePicker = true }) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = " ${LocalizedText("तारीख निवडा", "तारीख चुनें", "Pick date").get(lang)}",
                        color = colors.accent,
                        fontFamily = fontFamilyFor(lang),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val now = System.currentTimeMillis()
                DUE_IN_PRESETS.forEach { d ->
                    val targetMs = now + d.toLong() * DAY_MS
                    val label = when (d) {
                        0 -> strings.today
                        1 -> strings.tomorrow
                        else -> "+${d}d"
                    }
                    PresetPill(
                        label = label,
                        selected = isSameLocalDay(selectedDateMs, targetMs),
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            selectedDateMs = targetMs
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Spray weather warning if scheduling spray on a risky day
            if (selectedKind == ReminderKind.SPRAY && isTodaySelected && sprayRiskToday) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(ShivarRadius.input))
                        .background(colors.warnBg)
                        .padding(horizontal = 11.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = colors.warn,
                        modifier = Modifier.size(17.dp),
                    )
                    Text(
                        text = if (nextSafeDayLabel.isNotBlank()) {
                            "${strings.sprayRiskBadge} · ${strings.nextSafeSpray}: $nextSafeDayLabel"
                        } else {
                            strings.sprayRiskBadge
                        },
                        color = colors.warn,
                        fontFamily = fontFamilyFor(lang),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                    )
                }
            }

            // Time Slot selector (6:30 AM, 8:00 AM, 5:00 PM)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Schedule,
                    contentDescription = null,
                    tint = colors.textMuted,
                    modifier = Modifier.size(15.dp),
                )
                FieldLabel(text = timeLabel, lang = lang)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                TimeSlot.entries.forEach { slot ->
                    PresetPill(
                        label = slot.label.get(lang),
                        selected = selectedSlot == slot,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            selectedSlot = slot
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Repeat cycle selector (Once, 7d, 10d, 14d)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Repeat,
                    contentDescription = null,
                    tint = colors.textMuted,
                    modifier = Modifier.size(15.dp),
                )
                FieldLabel(text = repeatLabel, lang = lang)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                REPEAT_PRESETS_DAYS.forEach { rep ->
                    val label = if (rep == 0) {
                        LocalizedText("एकदाच", "एक बार", "Once").get(lang)
                    } else {
                        LocalizedText("दर $rep दि.", "हर $rep दि.", "${rep}d").get(lang)
                    }
                    PresetPill(
                        label = label,
                        selected = repeatDays == rep,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            repeatDays = rep
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Notification alert toggle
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
                        val triggerTs = ReminderScheduler.computeTriggerTimestamp(
                            baseDateMs = selectedDateMs,
                            hourOfDay = selectedSlot.hour,
                            minute = selectedSlot.minute,
                        )
                        onSave(clean, triggerTs, selectedKind, repeatDays, scheduleReminder)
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
                    .heightIn(min = 52.dp),
            ) {
                Text(
                    text = LocalizedText("रिमाइंडर जतन करा", "रिमाइंडर सहेजें", "Save Reminder").get(lang),
                    fontFamily = fontFamilyFor(lang),
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                )
            }
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = localDayToUtcPickerMillis(selectedDateMs),
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { utcMs ->
                            selectedDateMs = utcPickerMillisToLocalDay(utcMs)
                        }
                        showDatePicker = false
                    },
                ) {
                    Text(
                        text = LocalizedText("निवडा", "चुनें", "OK").get(lang),
                        color = colors.accent,
                        fontFamily = fontFamilyFor(lang),
                        fontWeight = FontWeight.Bold,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(
                        text = strings.cancel,
                        color = colors.textMuted,
                        fontFamily = fontFamilyFor(lang),
                    )
                }
            },
        ) {
            DatePicker(state = pickerState)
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
            .padding(horizontal = 4.dp, vertical = 6.dp),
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
