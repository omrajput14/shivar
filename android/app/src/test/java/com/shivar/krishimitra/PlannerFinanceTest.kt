package com.shivar.krishimitra

import com.shivar.krishimitra.core.i18n.AppLanguage
import com.shivar.krishimitra.core.i18n.AppStrings
import com.shivar.krishimitra.data.model.FarmPlot
import com.shivar.krishimitra.data.model.LogKind
import com.shivar.krishimitra.data.model.PlannerCrop
import com.shivar.krishimitra.data.model.PlotLogEntry
import com.shivar.krishimitra.data.model.PlotSaleEntry
import com.shivar.krishimitra.ui.planner.AgronomySchedules
import com.shivar.krishimitra.ui.planner.PlannerFinance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlannerFinanceTest {

    @Test
    fun allFiveJalgaonCropsHaveCompleteContiguousSchedules() {
        assertEquals(5, PlannerCrop.entries.size)
        PlannerCrop.entries.forEach { crop ->
            val profile = AgronomySchedules.profileFor(crop)
            assertTrue("Expected 5-6 stages for $crop", profile.stages.size in 5..6)
            assertEquals(0, profile.stages.first().fromDay)
            assertTrue(profile.expectedYieldQtlPerAcre > 0.0)
            assertTrue(profile.baselineRatePerQtl > 0.0)
            for (i in 0 until profile.stages.lastIndex) {
                val curr = profile.stages[i]
                val next = profile.stages[i + 1]
                assertEquals(
                    "Gap or overlap in $crop between ${curr.id} and ${next.id}",
                    curr.toDay + 1,
                    next.fromDay,
                )
            }
            profile.stages.forEach { stage ->
                assertTrue(stage.title.mr.isNotBlank())
                assertTrue(stage.title.hi.isNotBlank())
                assertTrue(stage.title.en.isNotBlank())
                assertTrue(stage.detail.en.isNotBlank())
            }
        }
    }

    @Test
    fun breakEvenPriceCalculatesAndRoundsUpPerQuintal() {
        val plot = FarmPlot(
            id = "p-onion",
            crop = PlannerCrop.ONION,
            name = "Rabi Onion Plot",
            acres = 2.0, // 85 * 2 = 170 qtl expected yield
            sowingTs = 0L,
        )
        val logs = listOf(
            PlotLogEntry("l1", "p-onion", 1L, LogKind.OTHER, "Seed", 12_000.0),
            PlotLogEntry("l2", "p-onion", 2L, LogKind.FERTILIZER, "DAP + Urea", 18_000.0),
            PlotLogEntry("l3", "p-onion", 3L, LogKind.LABOR, "Weeding", 10_000.0),
        )
        val summary = PlannerFinance.calculatePlotFinance(
            plot = plot,
            logs = logs,
            sales = emptyList(),
            liveModalRate = 1_800.0,
        )
        assertEquals(40_000.0, summary.totalSpent, 0.01)
        assertEquals(170.0, summary.estYieldQtl, 0.01)
        // 40000 / 170 = 235.294... -> ceil = 236
        assertEquals(236.0, summary.breakEvenPerQtl ?: 0.0, 0.01)
        assertEquals(306_000.0, summary.projectedRevenue, 0.01)
        assertEquals(266_000.0, summary.netProfit, 0.01)
        assertTrue(summary.isLiveRateUsed)
        assertFalse(summary.isRealized)
    }

    @Test
    fun breakEvenIsNullWhenTotalSpentIsZero() {
        val plot = FarmPlot("p1", PlannerCrop.TOMATO, "Tomato Plot", 1.5, 0L)
        val summary = PlannerFinance.calculatePlotFinance(plot, emptyList(), emptyList(), 1_500.0)
        assertEquals(0.0, summary.totalSpent, 0.01)
        assertNull(summary.breakEvenPerQtl)
        assertEquals(165.0, summary.estYieldQtl, 0.01)
        assertEquals(247_500.0, summary.netProfit, 0.01)
    }

    @Test
    fun usesBaselineRateWhenLiveMandiRateUnavailableAndShowsLossCorrectly() {
        val cottonPlot = FarmPlot("p-cotton", PlannerCrop.COTTON, "Bt Cotton", 2.0, 0L)
        // Cotton expected yield = 10 * 2 = 20 qtl, baseline rate = 7100 -> projected = 142,000
        val highExpenses = listOf(
            PlotLogEntry("l1", "p-cotton", 1L, LogKind.SPRAY, "Pest sprays", 160_000.0),
        )
        val summary = PlannerFinance.calculatePlotFinance(
            plot = cottonPlot,
            logs = highExpenses,
            sales = emptyList(),
            liveModalRate = null,
        )
        assertFalse(summary.isLiveRateUsed)
        assertEquals(7_100.0, summary.effectiveRatePerQtl, 0.01)
        assertEquals(142_000.0, summary.projectedRevenue, 0.01)
        assertEquals(-18_000.0, summary.netProfit, 0.01)
        assertEquals(8_000.0, summary.breakEvenPerQtl ?: 0.0, 0.01)
    }

    @Test
    fun actualSalesOverrideProjectedRevenueForNetProfit() {
        val bananaPlot = FarmPlot("p-ban", PlannerCrop.BANANA, "Wade Grand Naine", 2.0, 0L)
        val logs = listOf(
            PlotLogEntry("l1", "p-ban", 1L, LogKind.FERTILIZER, "NPK", 96_000.0),
            PlotLogEntry("l2", "p-ban", 2L, LogKind.LABOR, "Harvest labor", 24_000.0),
        )
        val sales = listOf(
            PlotSaleEntry("s1", "p-ban", 10L, 120.0, 1_900.0, "Yawal"),
            PlotSaleEntry("s2", "p-ban", 12L, 80.0, 2_000.0, "Burhanpur"),
        )
        val summary = PlannerFinance.calculatePlotFinance(
            plot = bananaPlot,
            logs = logs,
            sales = sales,
            liveModalRate = 1_600.0,
        )
        assertTrue(summary.isRealized)
        assertEquals(200.0, summary.totalSoldQtl, 0.01)
        // 120*1900 + 80*2000 = 228000 + 160000 = 388000
        assertEquals(388_000.0, summary.realizedRevenue, 0.01)
        assertEquals(388_000.0, summary.displayRevenue, 0.01)
        // Net profit = 388000 - 120000 = 268000
        assertEquals(268_000.0, summary.netProfit, 0.01)
        // Break-even still based on expected yield (480 qtl): 120000 / 480 = 250
        assertEquals(250.0, summary.breakEvenPerQtl ?: 0.0, 0.01)
    }

    @Test
    fun scalesFertilizerDosesAndBagsAccuratelyPerAcre() {
        val bananaStages = AgronomySchedules.stagesFor(PlannerCrop.BANANA)
        val stageB2 = bananaStages.first { it.id == "b2" } // urea 45 kg, mop 30 kg per acre

        val scaled = PlannerFinance.scaleDoseForPlot(stageB2, acres = 2.5, lang = AppLanguage.EN)
        assertNotNull(scaled)
        assertEquals(112.5, scaled!!.ureaKg, 0.01)
        assertEquals(75.0, scaled.mopKg, 0.01)
        assertEquals(2.3, scaled.ureaBags, 0.01) // 112.5 / 50 = 2.25 -> round1 = 2.3
        assertEquals(1.5, scaled.mopBags, 0.01)  // 75 / 50 = 1.5

        val formattedEn = PlannerFinance.formatScaledDoseText(scaled, AppLanguage.EN, includeBags = true)
        assertTrue(formattedEn.contains("Urea 112.5 kg"))
        assertTrue(formattedEn.contains("2.3 bags"))
        assertTrue(formattedEn.contains("MOP 75 kg"))
        assertTrue(formattedEn.contains("1.5 bags"))

        val stageB6 = bananaStages.first { it.id == "b6" } // custom harvest note
        val harvestDose = PlannerFinance.scaleDoseForPlot(stageB6, acres = 2.5, lang = AppLanguage.MR)
        assertNotNull(harvestDose?.customText)
        assertTrue(harvestDose!!.customText!!.contains("रासायनिक खते बंद"))
    }

    @Test
    fun formatsWhatsAppSeasonLedgerInAllThreeLanguages() {
        val plot = FarmPlot("p1", PlannerCrop.MAIZE, "North Field", 1.5, 0L)
        val logs = listOf(PlotLogEntry("l1", "p1", 1L, LogKind.FERTILIZER, "Urea", 12_000.0))
        val finance = PlannerFinance.calculatePlotFinance(plot, logs, emptyList(), liveModalRate = 2_300.0)

        val enText = PlannerFinance.buildWhatsAppLedgerText(
            plot = plot,
            finance = finance,
            currentStageTitle = "Fall armyworm check",
            ageDays = 32,
            harvestDateLabel = "Mar 2027",
            lang = AppLanguage.EN,
            strings = AppStrings.forLang(AppLanguage.EN),
        )
        assertTrue(enText.contains("Season Ledger"))
        assertTrue(enText.contains("North Field"))
        assertTrue(enText.contains("₹12,000"))
        assertTrue(enText.contains("Break-even"))

        val mrText = PlannerFinance.buildWhatsAppLedgerText(
            plot = plot,
            finance = finance,
            currentStageTitle = "लष्करी अळी (FAW) तपासणी",
            ageDays = 32,
            harvestDateLabel = "मार्च 27",
            lang = AppLanguage.MR,
            strings = AppStrings.forLang(AppLanguage.MR),
        )
        assertTrue(mrText.contains("पीक हिशोब"))
        assertTrue(mrText.contains("ना नफा ना तोटा भाव"))

        val hiText = PlannerFinance.buildWhatsAppLedgerText(
            plot = plot,
            finance = finance,
            currentStageTitle = "फॉल आर्मीवर्म (सुंडी) जांच",
            ageDays = 32,
            harvestDateLabel = "मार्च 27",
            lang = AppLanguage.HI,
            strings = AppStrings.forLang(AppLanguage.HI),
        )
        assertTrue(hiText.contains("फसल हिसाब"))
        assertTrue(hiText.contains("ब्रेक-ईवन भाव"))
    }
}
