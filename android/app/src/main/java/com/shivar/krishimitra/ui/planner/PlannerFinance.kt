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
 * Scaled fertilizer quantities for a specific plot area in acres, including practical
 * 50 kg bag counts for Urea, DAP, and MOP.
 */
data class ScaledFertilizerDose(
    val ureaKg: Double = 0.0,
    val dapKg: Double = 0.0,
    val mopKg: Double = 0.0,
    val potashSprayKg: Double = 0.0,
    val compostTons: Double = 0.0,
    val ureaBags: Double = 0.0,
    val dapBags: Double = 0.0,
    val mopBags: Double = 0.0,
    val customText: String? = null,
) {
    val hasAnyDose: Boolean
        get() = customText != null ||
            ureaKg > 0.0 ||
            dapKg > 0.0 ||
            mopKg > 0.0 ||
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
            return ScaledFertilizerDose(customText = it.get(lang))
        }
        val urea = round1((dose.ureaKg ?: 0.0) * safeAcres)
        val dap = round1((dose.dapKg ?: 0.0) * safeAcres)
        val mop = round1((dose.mopKg ?: 0.0) * safeAcres)
        val potashSpray = round1((dose.potashSprayKg ?: 0.0) * safeAcres)
        val compost = round1((dose.compostTons ?: 0.0) * safeAcres)

        val result = ScaledFertilizerDose(
            ureaKg = urea,
            dapKg = dap,
            mopKg = mop,
            potashSprayKg = potashSpray,
            compostTons = compost,
            ureaBags = round1(urea / AgronomySchedules.BAG_WEIGHT_KG),
            dapBags = round1(dap / AgronomySchedules.BAG_WEIGHT_KG),
            mopBags = round1(mop / AgronomySchedules.BAG_WEIGHT_KG),
        )
        return if (result.hasAnyDose) result else null
    }

    /**
     * Returns a compact single-line summary like `Urea 90 kg (1.8 bags) + MOP 60 kg (1.2 bags)`.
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

        fun bagSuffix(bags: Double): String {
            if (!includeBags || bags <= 0.0) return ""
            return " (${formatQty(bags)} $bagLbl)"
        }

        if (scaled.compostTons > 0.0) {
            val lbl = LocalizedText("शेणखत", "गोबर खाद", "FYM").get(lang)
            parts.add("$lbl ${formatQty(scaled.compostTons)} $tonLbl")
        }
        if (scaled.dapKg > 0.0) {
            val lbl = if (lang == AppLanguage.EN) "DAP" else "डीएपी"
            parts.add("$lbl ${formatQty(scaled.dapKg)} $kgLbl${bagSuffix(scaled.dapBags)}")
        }
        if (scaled.ureaKg > 0.0) {
            val lbl = LocalizedText("युरिया", "यूरिया", "Urea").get(lang)
            parts.add("$lbl ${formatQty(scaled.ureaKg)} $kgLbl${bagSuffix(scaled.ureaBags)}")
        }
        if (scaled.mopKg > 0.0) {
            val lbl = LocalizedText("पालाश", "पोटाश", "MOP").get(lang)
            parts.add("$lbl ${formatQty(scaled.mopKg)} $kgLbl${bagSuffix(scaled.mopBags)}")
        }
        if (scaled.potashSprayKg > 0.0) {
            parts.add("00:00:50 ${formatQty(scaled.potashSprayKg)} $kgLbl")
        }
        return parts.joinToString(" + ")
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
