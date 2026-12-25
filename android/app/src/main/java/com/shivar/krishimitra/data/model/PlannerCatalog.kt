package com.shivar.krishimitra.data.model

import com.shivar.krishimitra.core.i18n.AppLanguage
import com.shivar.krishimitra.ui.planner.AgronomySchedules
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.round

data class LocalizedText(
    val mr: String,
    val hi: String,
    val en: String,
) {
    fun get(lang: AppLanguage): String = when (lang) {
        AppLanguage.MR -> mr
        AppLanguage.HI -> hi
        AppLanguage.EN -> en
    }
}

data class StageDose(
    val ureaKg: Double? = null,
    val dapKg: Double? = null,
    val sspKg: Double? = null,
    val mopKg: Double? = null,
    val neemCakeKg: Double? = null,
    val sulphurKg: Double? = null,
    val zincSulphateKg: Double? = null,
    val calciumNitrateKg: Double? = null,
    val wsGradeLabel: String? = null,
    val wsGradeKg: Double? = null,
    val potashSprayKg: Double? = null,
    val compostTons: Double? = null,
    val cautionNote: LocalizedText? = null,
    val custom: LocalizedText? = null,
)

data class CropStage(
    val id: String,
    val fromDay: Int,
    val toDay: Int,
    val isSpray: Boolean = false,
    val title: LocalizedText,
    val detail: LocalizedText,
    val dosePerAcre: StageDose? = null,
    val sprayGuide: LocalizedText? = null,
    val waterRule: LocalizedText? = null,
)

/**
 * Single-source bridge delegating schedules and yields to [AgronomySchedules]
 * so Home and Planner never drift apart.
 */
object PlannerCatalog {
    /** Typical Jalgaon/Maharashtra irrigated yield (qtl / acre) for mandi harvest estimate */
    val estYieldQtlPerAcre: Map<PlannerCrop, Double>
        get() = PlannerCrop.entries.associateWith { AgronomySchedules.expectedYieldPerAcre(it) }

    val schedules: Map<PlannerCrop, List<CropStage>>
        get() = PlannerCrop.entries.associateWith { AgronomySchedules.stagesFor(it) }

    fun stagesFor(crop: PlannerCrop): List<CropStage> = AgronomySchedules.stagesFor(crop)

    fun defaultPlotName(crop: PlannerCrop, lang: AppLanguage): String =
        AgronomySchedules.defaultPlotName(crop, 0, lang)

    private fun fmtNum(n: Double): String {
        val r = round(n * 10.0) / 10.0
        return if (floor(r) == r) r.toInt().toString() else String.format(java.util.Locale.US, "%.1f", r)
    }

    fun formatScaledDose(stage: CropStage, acres: Double, lang: AppLanguage): String? {
        val d = stage.dosePerAcre ?: return null
        d.custom?.let { return it.get(lang) }

        val parts = mutableListOf<String>()
        val kg = if (lang == AppLanguage.EN) "kg" else "किलो"
        val ton = if (lang == AppLanguage.EN) "t" else "टन"

        d.compostTons?.let {
            val lbl = LocalizedText("शेणखत", "गोबर खाद", "FYM").get(lang)
            parts.add("$lbl ${fmtNum(it * acres)} $ton")
        }
        d.neemCakeKg?.let {
            val lbl = LocalizedText("निंबोळी पेंड", "नीम खली", "Neem cake").get(lang)
            parts.add("$lbl ${fmtNum(it * acres)} $kg")
        }
        d.sspKg?.let {
            parts.add("SSP ${fmtNum(it * acres)} $kg")
        }
        d.dapKg?.let {
            val lbl = if (lang == AppLanguage.EN) "DAP" else "डीएपी"
            parts.add("$lbl ${fmtNum(it * acres)} $kg")
        }
        d.ureaKg?.let {
            val lbl = LocalizedText("युरिया", "यूरिया", "Urea").get(lang)
            parts.add("$lbl ${fmtNum(it * acres)} $kg")
        }
        d.mopKg?.let {
            val lbl = LocalizedText("पालाश", "पोटाश", "MOP").get(lang)
            parts.add("$lbl ${fmtNum(it * acres)} $kg")
        }
        d.sulphurKg?.let {
            val lbl = LocalizedText("गंधक", "सल्फर", "Sulphur").get(lang)
            parts.add("$lbl ${fmtNum(it * acres)} $kg")
        }
        d.zincSulphateKg?.let {
            val lbl = LocalizedText("झिंक सल्फेट", "जिंक सल्फेट", "ZnSO₄").get(lang)
            parts.add("$lbl ${fmtNum(it * acres)} $kg")
        }
        d.calciumNitrateKg?.let {
            val lbl = LocalizedText("कॅल्शियम नायट्रेट", "कैल्शियम नाइट्रेट", "CaNO₃").get(lang)
            parts.add("$lbl ${fmtNum(it * acres)} $kg")
        }
        if (d.wsGradeLabel != null && d.wsGradeKg != null) {
            parts.add("${d.wsGradeLabel} ${fmtNum(d.wsGradeKg * acres)} $kg")
        }
        d.potashSprayKg?.let {
            parts.add("00:00:50 ${fmtNum(it * acres)} $kg")
        }
        return parts.takeIf { it.isNotEmpty() }?.joinToString(" + ")
    }

    fun computePlotFinance(
        plot: FarmPlot,
        logs: List<PlotLogEntry>,
        sales: List<PlotSaleEntry>,
        liveModalRate: Double?,
    ): PlotFinance {
        val totalSpent = logs.sumOf { it.costInr }
        val realizedRevenue = sales.sumOf { it.qtlSold * it.ratePerQtl }
        val totalSoldQtl = round(sales.sumOf { it.qtlSold } * 10.0) / 10.0
        val estYieldQtl = AgronomySchedules.expectedYieldPerAcre(plot.crop) * plot.acres
        val estRevenue = if (liveModalRate != null && liveModalRate > 0 && estYieldQtl > 0) {
            round(liveModalRate * estYieldQtl)
        } else {
            null
        }
        val isRealized = realizedRevenue > 0
        val displayRevenue = if (isRealized) realizedRevenue else estRevenue
        val netProfit = displayRevenue?.let { it - totalSpent }
        val breakEvenPerQtl = if (totalSpent > 0 && estYieldQtl > 0) {
            ceil(totalSpent / estYieldQtl)
        } else {
            null
        }
        return PlotFinance(
            totalSpent = totalSpent,
            realizedRevenue = realizedRevenue,
            totalSoldQtl = totalSoldQtl,
            estYieldQtl = estYieldQtl,
            estRevenue = estRevenue,
            displayRevenue = displayRevenue,
            isRealized = isRealized,
            netProfit = netProfit,
            breakEvenPerQtl = breakEvenPerQtl,
        )
    }
}
