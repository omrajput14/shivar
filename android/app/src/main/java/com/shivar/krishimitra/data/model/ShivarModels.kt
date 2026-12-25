package com.shivar.krishimitra.data.model

import com.shivar.krishimitra.core.i18n.AppLanguage
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

enum class CropType(val wireName: String) {
    BANANA("banana"),
    COTTON("cotton"),
    MAIZE("maize"),
    BAJRA("bajra"),
    JOWAR("jowar"),
    SOYBEAN("soybean"),
    GRAM("gram"),
    WHEAT("wheat"),
    TUR("tur"),
    ONION("onion"),
    TOMATO("tomato"),
    BRINJAL("brinjal");

    companion object {
        fun fromWire(value: String?): CropType =
            entries.firstOrNull { it.wireName.equals(value, ignoreCase = true) } ?: BANANA
    }
}

enum class PlannerCrop(val wireName: String) {
    BANANA("banana"),
    COTTON("cotton"),
    MAIZE("maize"),
    BAJRA("bajra"),
    JOWAR("jowar"),
    SOYBEAN("soybean"),
    GRAM("gram"),
    WHEAT("wheat"),
    TUR("tur"),
    ONION("onion"),
    TOMATO("tomato"),
    BRINJAL("brinjal");

    companion object {
        fun fromWire(value: String?): PlannerCrop =
            entries.firstOrNull { it.wireName.equals(value, ignoreCase = true) } ?: BANANA

        fun infer(text: String): PlannerCrop {
            val s = text.lowercase()
            return when {
                s.contains("banana") || s.contains("केळ") || s.contains("केल") -> BANANA
                s.contains("cotton") || s.contains("काप") || s.contains("कपास") -> COTTON
                s.contains("maize") || s.contains("corn") || s.contains("मक") -> MAIZE
                s.contains("bajra") || s.contains("millet") || s.contains("बाजर") -> BAJRA
                s.contains("jowar") || s.contains("sorghum") || s.contains("dadar") || s.contains("ज्वार") || s.contains("दादर") -> JOWAR
                s.contains("soybean") || s.contains("soyabean") || s.contains("सोयाबीन") -> SOYBEAN
                s.contains("gram") || s.contains("chickpea") || s.contains("harbhara") || s.contains("chana") || s.contains("हरभर") || s.contains("चना") -> GRAM
                s.contains("wheat") || s.contains("lokwan") || s.contains("गहू") || s.contains("गव्हा") || s.contains("गेहूं") -> WHEAT
                s.contains("tur") || s.contains("arhar") || s.contains("pigeon") || s.contains("तूर") || s.contains("तुरी") || s.contains("तुअर") || s.contains("अरहर") -> TUR
                s.contains("brinjal") || s.contains("eggplant") || s.contains("bharit") || s.contains("वांग") || s.contains("भरीत") || s.contains("बैंगन") -> BRINJAL
                s.contains("onion") || s.contains("कांद") || s.contains("प्याज") -> ONION
                s.contains("tomato") || s.contains("टोम") || s.contains("टमाट") -> TOMATO
                else -> BANANA
            }
        }
    }
}

enum class LogKind(val wireName: String) {
    WATER("water"),
    FERTILIZER("fertilizer"),
    SPRAY("spray"),
    LABOR("labor"),
    OTHER("other");

    companion object {
        fun fromWire(value: String?): LogKind =
            entries.firstOrNull { it.wireName.equals(value, ignoreCase = true) } ?: OTHER
    }
}

enum class SortMode(val wireName: String) {
    DISTANCE("distance"),
    PRICE("price"),
}

@Serializable
data class MandiRecord(
    val crop: String = "banana",
    val market: String = "",
    @SerialName("market_en") val marketEn: String = "",
    @SerialName("market_hi") val marketHi: String = "",
    @SerialName("market_mr") val marketMr: String = "",
    val state: String = "",
    @SerialName("state_en") val stateEn: String = "",
    @SerialName("state_hi") val stateHi: String = "",
    @SerialName("state_mr") val stateMr: String = "",
    val district: String? = null,
    val variety: String = "",
    @SerialName("variety_key") val varietyKey: String = "",
    @SerialName("variety_en") val varietyEn: String = "",
    @SerialName("variety_hi") val varietyHi: String = "",
    @SerialName("variety_mr") val varietyMr: String = "",
    val date: String = "",
    val unit: String = "qtl",
    val arrival: Double? = null,
    val min: Double = 0.0,
    val max: Double = 0.0,
    val modal: Double = 0.0,
    val source: String = "",
    @SerialName("age_days") val ageDays: Int = 0,
    val stale: Boolean = false,
    @SerialName("trend_pct") val trendPct: Double? = null,
    @SerialName("distance_km") val distanceKm: Double? = null,
    val lat: Double? = null,
    val lon: Double? = null,
    val sparkline: List<Double> = emptyList(),
) {
    fun localizedMarket(lang: AppLanguage): String = when (lang) {
        AppLanguage.MR -> marketMr.ifBlank { marketEn.ifBlank { market } }
        AppLanguage.HI -> marketHi.ifBlank { marketEn.ifBlank { market } }
        AppLanguage.EN -> marketEn.ifBlank { market }
    }

    fun localizedState(lang: AppLanguage): String = when (lang) {
        AppLanguage.MR -> stateMr.ifBlank { stateEn.ifBlank { state } }
        AppLanguage.HI -> stateHi.ifBlank { stateEn.ifBlank { state } }
        AppLanguage.EN -> stateEn.ifBlank { state }
    }

    fun localizedVariety(lang: AppLanguage): String = when (lang) {
        AppLanguage.MR -> varietyMr.ifBlank { varietyKey.ifBlank { variety } }
        AppLanguage.HI -> varietyHi.ifBlank { varietyKey.ifBlank { variety } }
        AppLanguage.EN -> varietyEn.ifBlank { varietyKey.ifBlank { variety } }
    }
}

@Serializable
data class MandiResponse(
    val crop: String = "banana",
    val count: Int = 0,
    @SerialName("fetched_at") val fetchedAt: Long? = null,
    val cached: Boolean = false,
    @SerialName("stale_cache") val staleCache: Boolean = false,
    val offline: Boolean = false,
    val error: Boolean = false,
    val notes: List<String> = emptyList(),
    val records: List<MandiRecord> = emptyList(),
)

@Serializable
data class MandiHistoryPoint(
    val date: String = "",
    val label: String = "",
    val min: Double = 0.0,
    val modal: Double = 0.0,
    val max: Double = 0.0,
    val arrival: Double? = null,
)

@Serializable
data class MandiHistoryResponse(
    val crop: String = "banana",
    val market: String = "",
    val state: String = "",
    val variety: String = "",
    val days: Int = 30,
    val points: List<MandiHistoryPoint> = emptyList(),
    @SerialName("min_modal") val minModal: Double? = null,
    @SerialName("max_modal") val maxModal: Double? = null,
    @SerialName("avg_modal") val avgModal: Double? = null,
    @SerialName("change_pct") val changePct: Double? = null,
)

data class PriceAlert(
    val id: String,
    val crop: CropType,
    val marketEn: String,
    val marketDisplay: String,
    val state: String,
    val targetModalInr: Double,
    val enabled: Boolean,
    val createdAt: Long,
    val lastTriggeredAt: Long? = null,
    val lastTriggeredPrice: Double? = null,
)

@Serializable
data class WeatherLocation(
    val lat: Double = 20.46,
    val lon: Double = 75.01,
)

@Serializable
data class WeatherDay(
    val date: String = "",
    @SerialName("temp_max") val tempMax: Double = 0.0,
    @SerialName("temp_min") val tempMin: Double = 0.0,
    @SerialName("rain_prob_pct") val rainProbPct: Int = 0,
    @SerialName("rain_mm") val rainMm: Double = 0.0,
    @SerialName("wind_max_kmh") val windMaxKmh: Double = 0.0,
    @SerialName("weather_code") val weatherCode: Int = 0,
    @SerialName("spray_status") val sprayStatus: String = "ok",
    val advisory: String = "",
    @SerialName("et0_mm") val et0Mm: Double = 0.0,
) {
    val isSpraySafe: Boolean get() = sprayStatus == "ok"
}

@Serializable
data class SprayWindowSlot(
    val slot: String = "",
    val label: String = "",
    @SerialName("time_range") val timeRange: String = "",
    val status: String = "ideal",
    @SerialName("temp_c") val tempC: Double = 0.0,
    @SerialName("wind_kmh") val windKmh: Double = 0.0,
    @SerialName("rain_prob_pct") val rainProbPct: Int = 0,
    @SerialName("humidity_pct") val humidityPct: Double = 0.0,
    val reason: String = "",
)

@Serializable
data class NasaAgroSnapshot(
    val source: String = "",
    @SerialName("obs_date") val obsDate: String = "",
    @SerialName("root_zone_wetness_pct") val rootZoneWetnessPct: Double? = null,
    @SerialName("topsoil_wetness_pct") val topsoilWetnessPct: Double? = null,
    @SerialName("solar_mj_m2") val solarMjM2: Double? = null,
    @SerialName("rain_30d_mm") val rain30dMm: Double = 0.0,
    @SerialName("imd_normal_30d_mm") val imdNormal30dMm: Double = 0.0,
    @SerialName("rh_pct") val rhPct: Double? = null,
)

@Serializable
data class WaterBudgetSummary(
    @SerialName("today_et0_mm") val todayEt0Mm: Double = 0.0,
    @SerialName("week_rain_mm") val weekRainMm: Double = 0.0,
    @SerialName("week_et0_mm") val weekEt0Mm: Double = 0.0,
    @SerialName("net_balance_mm") val netBalanceMm: Double = 0.0,
    @SerialName("drip_hours_today") val dripHoursToday: Double = 0.0,
    val advice: String = "",
)

@Serializable
data class DiseaseRadarAlert(
    @SerialName("risk_key") val riskKey: String = "favorable",
    val level: String = "low",
    val title: String = "",
    val crops: String = "",
    val summary: String = "",
    @SerialName("action_tip") val actionTip: String = "",
)

@Serializable
data class WeatherResponse(
    val location: WeatherLocation? = null,
    val timezone: String? = null,
    @SerialName("fetched_at") val fetchedAt: Long? = null,
    val cached: Boolean = false,
    @SerialName("stale_cache") val staleCache: Boolean = false,
    val offline: Boolean = false,
    val error: Boolean = false,
    val days: List<WeatherDay> = emptyList(),
    @SerialName("best_spray_summary") val bestSpraySummary: String = "",
    @SerialName("spray_windows") val sprayWindows: List<SprayWindowSlot> = emptyList(),
    val nasa: NasaAgroSnapshot? = null,
    @SerialName("water_budget") val waterBudget: WaterBudgetSummary? = null,
    @SerialName("disease_radar") val diseaseRadar: DiseaseRadarAlert? = null,
)

@Serializable
data class SourceCitation(
    @SerialName("doc_id") val docId: String = "",
    @SerialName("source_org") val sourceOrg: String = "",
    @SerialName("source_title") val sourceTitle: String = "",
    val title: String = "",
    val crop: String = "",
    val topic: String = "",
    val snippet: String = "",
    val url: String = "",
)

@Serializable
data class PlantScanResult(
    @SerialName("crop_name") val cropName: String = "",
    @SerialName("plant_health") val plantHealth: String = "Mild Issue",
    @SerialName("confidence_pct") val confidencePct: Int = 0,
    @SerialName("confidence_level") val confidenceLevel: String = "Medium",
    @SerialName("uncertainty_note") val uncertaintyNote: String = "",
    val diagnosis: String = "",
    @SerialName("why_it_happened") val whyItHappened: String = "",
    val problem: String = "",
    @SerialName("water_advice") val waterAdvice: String = "",
    @SerialName("fertilizer_advice") val fertilizerAdvice: String = "",
    @SerialName("treatment_steps") val treatmentSteps: List<String> = emptyList(),
    @SerialName("safety_note") val safetyNote: String = "",
    val citations: List<SourceCitation> = emptyList(),
) {
    val isHealthy: Boolean get() = plantHealth.equals("Healthy", ignoreCase = true)
    val isSerious: Boolean get() = plantHealth.equals("Serious Issue", ignoreCase = true)
    val normalizedConfidenceLevel: String
        get() = when {
            confidenceLevel in setOf("High", "Medium", "Low") -> confidenceLevel
            confidencePct >= 80 -> "High"
            confidencePct >= 55 -> "Medium"
            else -> "Low"
        }
}

@Serializable
data class ApiErrorPayload(
    val error: String = "scan_error",
    val message: String = "",
)

@Serializable
data class AskAgronomistResponse(
    val question: String = "",
    val crop: String? = null,
    val lang: String = "mr",
    val answer: String = "",
    @SerialName("action_steps") val actionSteps: List<String> = emptyList(),
    @SerialName("safety_note") val safetyNote: String = "",
    val citations: List<SourceCitation> = emptyList(),
    @SerialName("retrieval_mode") val retrievalMode: String = "hybrid",
)

@Serializable
data class KnowledgeArticle(
    val id: String = "",
    val crop: String = "banana",
    val topic: String = "",
    @SerialName("source_org") val sourceOrg: String = "",
    @SerialName("source_title") val sourceTitle: String = "",
    val title: String = "",
    val summary: String = "",
    val actions: List<String> = emptyList(),
    @SerialName("dosage_note") val dosageNote: String = "",
    val tags: List<String> = emptyList(),
    val url: String = "",
)

@Serializable
data class KnowledgePackResponse(
    val version: String = "1.0",
    @SerialName("corpus_hash") val corpusHash: String = "",
    val count: Int = 0,
    val articles: List<KnowledgeArticle> = emptyList(),
)

@Serializable
data class GovtScheme(
    val id: String = "",
    val category: String = "income",
    val level: String = "Maharashtra",
    val name: String = "",
    @SerialName("benefit_badge") val benefitBadge: String = "",
    val deadline: String = "",
    val summary: String = "",
    val eligibility: List<String> = emptyList(),
    val documents: List<String> = emptyList(),
    @SerialName("apply_steps") val applySteps: List<String> = emptyList(),
    @SerialName("portal_url") val portalUrl: String = "",
    val helpline: String = "",
    val tags: List<String> = emptyList(),
)

@Serializable
data class SchemesResponse(
    val version: String = "1.0",
    val count: Int = 0,
    val schemes: List<GovtScheme> = emptyList(),
)

@Serializable
data class MonthlyRainfallPoint(
    val month: Int = 1,
    val label: String = "",
    @SerialName("normal_mm") val normalMm: Double = 0.0,
    val season: String = "rabi",
)

@Serializable
data class SoilNutrientStatus(
    val nutrient: String = "",
    val level: String = "",
    val status: String = "medium",
)

@Serializable
data class SoilProfile(
    val region: String = "",
    @SerialName("soil_type") val soilType: String = "",
    @SerialName("ph_range") val phRange: String = "",
    val source: String = "",
    @SerialName("portal_url") val portalUrl: String = "",
    val nutrients: List<SoilNutrientStatus> = emptyList(),
    val tips: List<String> = emptyList(),
)

@Serializable
data class SoilRainfallResponse(
    val region: String = "",
    @SerialName("rain_30d_mm") val rain30dMm: Double = 0.0,
    @SerialName("annual_normal_mm") val annualNormalMm: Double = 680.0,
    @SerialName("soil_moisture_pct") val soilMoisturePct: Double? = null,
    @SerialName("soil_temp_c") val soilTempC: Double? = null,
    @SerialName("moisture_status") val moistureStatus: String = "optimal",
    @SerialName("field_advisory") val fieldAdvisory: String = "",
    @SerialName("current_month") val currentMonth: Int = 1,
    val soil: SoilProfile = SoilProfile(),
    @SerialName("monthly_normals") val monthlyNormals: List<MonthlyRainfallPoint> = emptyList(),
    val cached: Boolean = false,
    val offline: Boolean = false,
)

@Serializable
data class SavedScan(
    val id: String,
    val createdAt: Long,
    val imagePath: String?,
    val note: String,
    val lang: String,
    val result: PlantScanResult,
)

@Serializable
data class FarmPlot(
    val id: String,
    val crop: PlannerCrop,
    val name: String,
    val acres: Double,
    val sowingTs: Long,
    val doneStageIds: List<String> = emptyList(),
)

@Serializable
data class PlotLogEntry(
    val id: String,
    val plotId: String,
    val ts: Long,
    val kind: LogKind,
    val note: String,
    val costInr: Double,
)

@Serializable
data class PlotSaleEntry(
    val id: String,
    val plotId: String,
    val ts: Long,
    val qtlSold: Double,
    val ratePerQtl: Double,
    val marketName: String,
) {
    val totalInr: Double get() = qtlSold * ratePerQtl
}

@Serializable
data class CustomTask(
    val id: String,
    val plotId: String,
    val title: String,
    val dueTs: Long,
    val done: Boolean = false,
    val isSpray: Boolean = false,
    val notificationId: String? = null,
)

data class PlotFinance(
    val totalSpent: Double,
    val realizedRevenue: Double,
    val totalSoldQtl: Double,
    val estYieldQtl: Double,
    val estRevenue: Double?,
    val displayRevenue: Double?,
    val isRealized: Boolean,
    val netProfit: Double?,
    val breakEvenPerQtl: Double?,
)

private val INDIAN_LOCALE = Locale("en", "IN")

fun formatInr(value: Double): String {
    val fmt = NumberFormat.getIntegerInstance(INDIAN_LOCALE)
    val rounded = value.roundToLong()
    return if (rounded < 0) "-₹${fmt.format(abs(rounded))}" else "₹${fmt.format(rounded)}"
}

fun formatCompactInr(amount: Double): String {
    val neg = amount < 0
    val absAmt = abs(amount)
    val body = when {
        absAmt >= 100_000.0 -> String.format(Locale.US, "₹%.1fL", absAmt / 100_000.0)
        absAmt >= 1_000.0 -> "₹${NumberFormat.getIntegerInstance(INDIAN_LOCALE).format(absAmt.roundToLong())}"
        else -> "₹${absAmt.roundToLong()}"
    }
    return if (neg) "-$body" else body
}

fun normalizeQuery(s: String?): String =
    (s ?: "").lowercase().replace(Regex("[ंँ़\\s\\-]"), "")

@Serializable
data class ChatHistoryTurn(
    val role: String,
    val text: String,
)

@Serializable
data class FarmPlotContext(
    val name: String,
    val crop: String,
    val acres: Double,
    @SerialName("days_since_sowing") val daysSinceSowing: Int,
    @SerialName("spent_inr") val spentInr: Double,
    @SerialName("revenue_inr") val revenueInr: Double,
    @SerialName("sold_qtl") val soldQtl: Double,
    @SerialName("pending_tasks") val pendingTasks: List<String> = emptyList(),
    val irrigation: String = "",
    @SerialName("soil_type") val soilType: String = "",
    @SerialName("yield_goal") val yieldGoal: String = "",
)

@Serializable
data class FarmContextPayload(
    val plots: List<FarmPlotContext> = emptyList(),
    @SerialName("preferred_crop") val preferredCrop: String? = null,
)

@Serializable
data class ChatPlantAssessment(
    @SerialName("crop_name") val cropName: String = "",
    @SerialName("plant_health") val plantHealth: String = "Mild Issue",
    @SerialName("confidence_pct") val confidencePct: Int = 75,
    @SerialName("confidence_level") val confidenceLevel: String = "Medium",
    @SerialName("uncertainty_note") val uncertaintyNote: String = "",
    val diagnosis: String = "",
    @SerialName("why_it_happened") val whyItHappened: String = "",
    @SerialName("water_advice") val waterAdvice: String = "",
    @SerialName("fertilizer_advice") val fertilizerAdvice: String = "",
)

@Serializable
data class ChatLiveCard(
    val kind: String,
    val title: String,
    val value: String,
    val subtitle: String = "",
    val tone: String = "neutral",
)

@Serializable
data class ChatSuggestedAction(
    val type: String,
    val label: String,
    val crop: String = "",
    @SerialName("task_title") val taskTitle: String = "",
    @SerialName("days_offset") val daysOffset: Int = 1,
    @SerialName("is_spray") val isSpray: Boolean = false,
    @SerialName("scheme_id") val schemeId: String = "",
    val url: String = "",
)

@Serializable
data class ChatAssistantResponse(
    val message: String = "",
    val lang: String = "mr",
    val answer: String = "",
    @SerialName("action_steps") val actionSteps: List<String> = emptyList(),
    @SerialName("safety_note") val safetyNote: String = "",
    @SerialName("plant_assessment") val plantAssessment: ChatPlantAssessment? = null,
    @SerialName("live_cards") val liveCards: List<ChatLiveCard> = emptyList(),
    @SerialName("suggested_actions") val suggestedActions: List<ChatSuggestedAction> = emptyList(),
    @SerialName("follow_up_chips") val followUpChips: List<String> = emptyList(),
    val citations: List<SourceCitation> = emptyList(),
    @SerialName("used_sources") val usedSources: List<String> = emptyList(),
    @SerialName("retrieval_mode") val retrievalMode: String = "lexical",
)

data class ChatMessage(
    val id: String,
    val createdAt: Long,
    val role: String,
    val text: String,
    val imagePath: String? = null,
    val lang: String = "mr",
    val response: ChatAssistantResponse? = null,
    val offlineFallback: Boolean = false,
)
