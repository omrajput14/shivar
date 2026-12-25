package com.shivar.krishimitra.ui.planner

import com.shivar.krishimitra.core.i18n.AppLanguage
import com.shivar.krishimitra.core.i18n.ShivarStrings
import com.shivar.krishimitra.data.model.CropStage
import com.shivar.krishimitra.data.model.FarmPlot
import com.shivar.krishimitra.data.model.LocalizedText
import com.shivar.krishimitra.data.model.LogKind
import com.shivar.krishimitra.data.model.PlotLogEntry
import com.shivar.krishimitra.data.model.PlotSaleEntry
import com.shivar.krishimitra.data.model.StageDose
import com.shivar.krishimitra.data.model.formatCompactInr
import com.shivar.krishimitra.data.model.formatInr
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.round

/**
 * Expense categories shown in the Diary Log Expense sheet.
 * Maps cleanly onto the existing Room [LogKind] enum without changing the database schema.
 */
enum class ExpenseCategory(
    val logKind: LogKind,
    val label: LocalizedText,
) {
    SEED(LogKind.OTHER, LocalizedText("बियाणे / रोपे", "बीज / पौध", "Seed")),
    FERTILIZER(LogKind.FERTILIZER, LocalizedText("खत", "खाद", "Fertilizer")),
    PESTICIDE(LogKind.SPRAY, LocalizedText("कीटकनाशक / फवारणी", "कीटनाशक / छिड़काव", "Pesticide")),
    LABOR(LogKind.LABOR, LocalizedText("मजुरी", "मजदूरी", "Labor")),
    IRRIGATION(LogKind.WATER, LocalizedText("सिंचन / पाणी", "सिंचाई / पानी", "Irrigation")),
    TRANSPORT(LogKind.OTHER, LocalizedText("वाहतूक", "परिवहन", "Transport")),
    OTHER(LogKind.OTHER, LocalizedText("इतर", "अन्य", "Other")),
}

/**
 * Scaled fertilizer quantities for a specific plot area in acres, using Indian statutory
 * bag weights: 45 kg for Urea, 50 kg for DAP, SSP, and MOP.
 */
data class ScaledFertilizerDose(
    val ureaKg: Double = 0.0,
    val dapKg: Double = 0.0,
    val sspKg: Double = 0.0,
    val mopKg: Double = 0.0,
    val neemCakeKg: Double = 0.0,
    val sulphurKg: Double = 0.0,
    val zincSulphateKg: Double = 0.0,
    val calciumNitrateKg: Double = 0.0,
    val wsGradeLabel: String? = null,
    val wsGradeKg: Double = 0.0,
    val potashSprayKg: Double = 0.0,
    val compostTons: Double = 0.0,
    val ureaBags: Double = 0.0,
    val dapBags: Double = 0.0,
    val sspBags: Double = 0.0,
    val mopBags: Double = 0.0,
    val cautionText: String? = null,
    val customText: String? = null,
) {
    val hasAnyDose: Boolean
        get() = customText != null ||
            ureaKg > 0.0 ||
            dapKg > 0.0 ||
            sspKg > 0.0 ||
            mopKg > 0.0 ||
            neemCakeKg > 0.0 ||
            sulphurKg > 0.0 ||
            zincSulphateKg > 0.0 ||
            calciumNitrateKg > 0.0 ||
            wsGradeKg > 0.0 ||
            potashSprayKg > 0.0 ||
            compostTons > 0.0
}

/**
 * Pure financial breakdown for a plot, combining logged expenses, realized harvest sales,
 * and live mandi (or Jalgaon baseline) projected revenue.
 */
data class PlannerFinanceSummary(
    val totalSpent: Double,
    val realizedRevenue: Double,
    val totalSoldQtl: Double,
    val estYieldQtl: Double,
    val effectiveRatePerQtl: Double,
    val isLiveRateUsed: Boolean,
    val projectedRevenue: Double,
    val displayRevenue: Double,
    val isRealized: Boolean,
    val netProfit: Double,
    val breakEvenPerQtl: Double?,
)

object PlannerFinance {

    private const val DAY_MS = 86_400_000L

    fun round1(value: Double): Double =
        if (!value.isFinite()) 0.0
        else java.math.BigDecimal.valueOf(value)
            .setScale(1, java.math.RoundingMode.HALF_UP)
            .toDouble()

    fun formatQty(value: Double): String {
        val r = round1(value)
        return if (floor(r) == r) r.toInt().toString() else String.format(java.util.Locale.US, "%.1f", r)
    }

    /**
     * Scales per-acre stage fertilizer recommendation for the given [acres].
     */
    fun scaleDoseForPlot(
        stage: CropStage,
        acres: Double,
        lang: AppLanguage,
    ): ScaledFertilizerDose? {
        val dose = stage.dosePerAcre ?: return null
        return scaleRawDose(dose, acres, lang)
    }

    fun scaleRawDose(
        dose: StageDose,
        acres: Double,
        lang: AppLanguage,
    ): ScaledFertilizerDose? {
        val safeAcres = acres.coerceAtLeast(0.0)
        dose.custom?.let {
            return ScaledFertilizerDose(
                customText = it.get(lang),
                cautionText = dose.cautionNote?.get(lang),
            )
        }
        val urea = round1((dose.ureaKg ?: 0.0) * safeAcres)
        val dap = round1((dose.dapKg ?: 0.0) * safeAcres)
        val ssp = round1((dose.sspKg ?: 0.0) * safeAcres)
        val mop = round1((dose.mopKg ?: 0.0) * safeAcres)
        val neemCake = round1((dose.neemCakeKg ?: 0.0) * safeAcres)
        val sulphur = round1((dose.sulphurKg ?: 0.0) * safeAcres)
        val zinc = round1((dose.zincSulphateKg ?: 0.0) * safeAcres)
        val caNitrate = round1((dose.calciumNitrateKg ?: 0.0) * safeAcres)
        val wsKg = round1((dose.wsGradeKg ?: 0.0) * safeAcres)
        val potashSpray = round1((dose.potashSprayKg ?: 0.0) * safeAcres)
        val compost = round1((dose.compostTons ?: 0.0) * safeAcres)

        val result = ScaledFertilizerDose(
            ureaKg = urea,
            dapKg = dap,
            sspKg = ssp,
            mopKg = mop,
            neemCakeKg = neemCake,
            sulphurKg = sulphur,
            zincSulphateKg = zinc,
            calciumNitrateKg = caNitrate,
            wsGradeLabel = dose.wsGradeLabel?.takeIf { wsKg > 0.0 },
            wsGradeKg = wsKg,
            potashSprayKg = potashSpray,
            compostTons = compost,
            ureaBags = round1(urea / AgronomySchedules.UREA_BAG_WEIGHT_KG),
            dapBags = round1(dap / AgronomySchedules.STD_BAG_WEIGHT_KG),
            sspBags = round1(ssp / AgronomySchedules.STD_BAG_WEIGHT_KG),
            mopBags = round1(mop / AgronomySchedules.STD_BAG_WEIGHT_KG),
            cautionText = dose.cautionNote?.get(lang),
        )
        return if (result.hasAnyDose) result else null
    }

    /**
     * Formats scaled soil/drip fertilizer quantities including Indian statutory bag counts
     * (45 kg for Urea, 50 kg for DAP/SSP/MOP).
     */
    fun formatScaledDoseText(
        scaled: ScaledFertilizerDose,
        lang: AppLanguage,
        includeBags: Boolean = true,
    ): String {
        scaled.customText?.let { return it }
        val parts = mutableListOf<String>()
        val kgLbl = if (lang == AppLanguage.EN) "kg" else "किलो"
        val tonLbl = if (lang == AppLanguage.EN) "t" else "टन"
        val bagLbl = when (lang) {
            AppLanguage.MR -> "गोणी"
            AppLanguage.HI -> "बोरी"
            AppLanguage.EN -> "bags"
        }

        fun bagSuffix(bags: Double, bagWeightKg: Int): String {
            if (!includeBags || bags <= 0.0) return ""
            val unit = if (lang == AppLanguage.EN && round1(bags) == 1.0) "bag" else bagLbl
            return " (${formatQty(bags)} $unit · ${bagWeightKg}kg)"
        }

        if (scaled.compostTons > 0.0) {
            val lbl = LocalizedText("शेणखत", "गोबर खाद", "FYM").get(lang)
            parts.add("$lbl ${formatQty(scaled.compostTons)} $tonLbl")
        }
        if (scaled.neemCakeKg > 0.0) {
            val lbl = LocalizedText("निंबोळी पेंड", "नीम खली", "Neem cake").get(lang)
            parts.add("$lbl ${formatQty(scaled.neemCakeKg)} $kgLbl")
        }
        if (scaled.sspKg > 0.0) {
            parts.add("SSP ${formatQty(scaled.sspKg)} $kgLbl${bagSuffix(scaled.sspBags, 50)}")
        }
        if (scaled.dapKg > 0.0) {
            val lbl = if (lang == AppLanguage.EN) "DAP" else "डीएपी"
            parts.add("$lbl ${formatQty(scaled.dapKg)} $kgLbl${bagSuffix(scaled.dapBags, 50)}")
        }
        if (scaled.ureaKg > 0.0) {
            val lbl = LocalizedText("युरिया", "यूरिया", "Urea").get(lang)
            parts.add("$lbl ${formatQty(scaled.ureaKg)} $kgLbl${bagSuffix(scaled.ureaBags, 45)}")
        }
        if (scaled.mopKg > 0.0) {
            val lbl = LocalizedText("पालाश", "पोटाश", "MOP").get(lang)
            parts.add("$lbl ${formatQty(scaled.mopKg)} $kgLbl${bagSuffix(scaled.mopBags, 50)}")
        }
        if (scaled.sulphurKg > 0.0) {
            val lbl = LocalizedText("गंधक", "सल्फर", "Sulphur").get(lang)
            parts.add("$lbl ${formatQty(scaled.sulphurKg)} $kgLbl")
        }
        if (scaled.zincSulphateKg > 0.0) {
            val lbl = LocalizedText("झिंक सल्फेट", "जिंक सल्फेट", "ZnSO₄").get(lang)
            parts.add("$lbl ${formatQty(scaled.zincSulphateKg)} $kgLbl")
        }
        if (scaled.calciumNitrateKg > 0.0) {
            val lbl = LocalizedText("कॅल्शियम नायट्रेट", "कैल्शियम नाइट्रेट", "CaNO₃").get(lang)
            parts.add("$lbl ${formatQty(scaled.calciumNitrateKg)} $kgLbl")
        }
        if (scaled.wsGradeLabel != null && scaled.wsGradeKg > 0.0) {
            parts.add("${scaled.wsGradeLabel} ${formatQty(scaled.wsGradeKg)} $kgLbl")
        }
        if (scaled.potashSprayKg > 0.0) {
            parts.add("00:00:50 ${formatQty(scaled.potashSprayKg)} $kgLbl")
        }
        return parts.joinToString(" + ")
    }

    /**
     * Estimates how many 15 L knapsack spray pumps (and total liters of water) a plot needs.
     * Standard Indian field spray volume: ~120–150 L water/acre (8–10 pumps of 15 L/acre).
     */
    fun estimatedSprayPumpsText(acres: Double, lang: AppLanguage): String {
        val safeAcres = acres.coerceAtLeast(0.1)
        val minPumps = max(1, round(safeAcres * 8.0).toInt())
        val maxPumps = max(minPumps, round(safeAcres * 10.0).toInt())
        val minWater = minPumps * 15
        val maxWater = maxPumps * 15
        val pumpRange = if (minPumps == maxPumps) "$minPumps" else "$minPumps–$maxPumps"
        val waterRange = if (minWater == maxWater) "$minWater" else "$minWater–$maxWater"
        return when (lang) {
            AppLanguage.MR -> "अंदाजे $pumpRange पंप (15 लि.) / $waterRange लि. पाणी"
            AppLanguage.HI -> "अनुमानित $pumpRange पंप (15 ली.) / $waterRange ली. पानी"
            AppLanguage.EN -> "Est. $pumpRange pumps (15 L) / $waterRange L water"
        }
    }

    /**
     * Computes complete plot finances including total expenses, actual sales revenue,
     * projected harvest revenue (preferring live mandi modal price, falling back to
     * Jalgaon regional baseline), net profit, and break-even price per quintal.
     */
    fun calculatePlotFinance(
        plot: FarmPlot,
        logs: List<PlotLogEntry>,
        sales: List<PlotSaleEntry>,
        liveModalRate: Double?,
    ): PlannerFinanceSummary {
        val totalSpent = round(logs.sumOf { it.costInr.coerceAtLeast(0.0) })
        val realizedRevenue = round(sales.sumOf { (it.qtlSold * it.ratePerQtl).coerceAtLeast(0.0) })
        val totalSoldQtl = round1(sales.sumOf { it.qtlSold.coerceAtLeast(0.0) })

        val estYieldQtl = round1(
            AgronomySchedules.expectedYieldPerAcre(plot.crop) * plot.acres.coerceAtLeast(0.0)
        )
        val hasLiveRate = liveModalRate != null && liveModalRate > 0.0
        val effectiveRate = if (hasLiveRate) {
            liveModalRate!!
        } else {
            AgronomySchedules.baselineRatePerQtl(plot.crop)
        }
        val projectedRevenue = round(estYieldQtl * effectiveRate)
        val isRealized = realizedRevenue > 0.0
        val displayRevenue = if (isRealized) realizedRevenue else projectedRevenue
        val netProfit = round(displayRevenue - totalSpent)
        val breakEvenPerQtl = if (totalSpent > 0.0 && estYieldQtl > 0.0) {
            ceil(totalSpent / estYieldQtl)
        } else {
            null
        }

        return PlannerFinanceSummary(
            totalSpent = totalSpent,
            realizedRevenue = realizedRevenue,
            totalSoldQtl = totalSoldQtl,
            estYieldQtl = estYieldQtl,
            effectiveRatePerQtl = effectiveRate,
            isLiveRateUsed = hasLiveRate,
            projectedRevenue = projectedRevenue,
            displayRevenue = displayRevenue,
            isRealized = isRealized,
            netProfit = netProfit,
            breakEvenPerQtl = breakEvenPerQtl,
        )
    }

    fun daysSinceSowing(sowingTs: Long, nowTs: Long = System.currentTimeMillis()): Int =
        ((nowTs - sowingTs) / DAY_MS).toInt().coerceAtLeast(0)

    fun formatSignedInr(amount: Double): String {
        val prefix = if (amount > 0) "+" else ""
        return "$prefix${formatCompactInr(amount)}"
    }

    /**
     * Builds a clean, trilingual WhatsApp Season Ledger summary for a plot.
     * Uses plain text (zero emojis in UI chrome; crisp structured formatting).
     */
    fun buildWhatsAppLedgerText(
        plot: FarmPlot,
        finance: PlannerFinanceSummary,
        currentStageTitle: String,
        ageDays: Int,
        harvestDateLabel: String,
        lang: AppLanguage,
        strings: ShivarStrings,
    ): String {
        val profile = AgronomySchedules.profileFor(plot.crop)
        val totalDays = AgronomySchedules.totalDurationDays(plot.crop)
        val header = when (lang) {
            AppLanguage.MR -> "शिवार (कृषि मित्र) — पीक हिशोब"
            AppLanguage.HI -> "शिवार (कृषि मित्र) — फसल हिसाब"
            AppLanguage.EN -> "Shivar (KrishiMitra) — Season Ledger"
        }
        val stageLbl = when (lang) {
            AppLanguage.MR -> "सध्याचा टप्पा"
            AppLanguage.HI -> "वर्तमान चरण"
            AppLanguage.EN -> "Active stage"
        }
        val yieldLbl = when (lang) {
            AppLanguage.MR -> "अंदाजे उत्पादन"
            AppLanguage.HI -> "अनुमानित उपज"
            AppLanguage.EN -> "Est. yield"
        }
        val rateSourceLbl = when {
            finance.isRealized -> when (lang) {
                AppLanguage.MR -> "प्रत्यक्ष विक्री"
                AppLanguage.HI -> "वास्तविक बिक्री"
                AppLanguage.EN -> "Actual sales"
            }
            finance.isLiveRateUsed -> when (lang) {
                AppLanguage.MR -> "लाइव्ह बाजार भाव"
                AppLanguage.HI -> "लाइव मंडी भाव"
                AppLanguage.EN -> "Live mandi rate"
            }
            else -> when (lang) {
                AppLanguage.MR -> "जळगाव सरासरी भाव"
                AppLanguage.HI -> "जलगांव औसत भाव"
                AppLanguage.EN -> "Jalgaon baseline"
            }
        }
        val soldSummary = if (finance.totalSoldQtl > 0.0) {
            "${strings.soldLabel}: ${formatQty(finance.totalSoldQtl)} ${strings.qtl} (${formatInr(finance.realizedRevenue)})"
        } else {
            null
        }

        return buildList {
            add(header)
            add("${plot.name} — ${strings.plannerCropLabel(plot.crop)} (${profile.variety.get(lang)})")
            add("${strings.plotAreaLabel}: ${formatQty(plot.acres)} ${strings.acresUnit} | $ageDays/${totalDays}d")
            add("$stageLbl: $currentStageTitle")
            add("---")
            add("${strings.totalSpent}: ${formatInr(finance.totalSpent)}")
            add("$yieldLbl: ${formatQty(finance.estYieldQtl)} ${strings.qtl}")
            add(
                "${if (finance.isRealized) strings.realizedRevenue else strings.estRevenue}: " +
                    "${formatInr(finance.displayRevenue)} ($rateSourceLbl)"
            )
            if (soldSummary != null && !finance.isRealized) {
                add(soldSummary)
            }
            add(
                "${strings.estNetProfit}: " +
                    "${if (finance.netProfit >= 0) "+" else ""}${formatInr(finance.netProfit)}"
            )
            finance.breakEvenPerQtl?.let {
                add("${strings.breakEvenRate}: ₹${it.toInt()}/qtl")
            }
            add("${strings.estHarvest}: $harvestDateLabel")
        }.joinToString("\n")
    }
}
