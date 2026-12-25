package com.shivar.krishimitra

import com.shivar.krishimitra.core.i18n.AppLanguage
import com.shivar.krishimitra.core.i18n.AppStrings
import com.shivar.krishimitra.data.model.FarmPlot
import com.shivar.krishimitra.data.model.LogKind
import com.shivar.krishimitra.data.model.PlannerCrop
import com.shivar.krishimitra.data.model.PlotLogEntry
import com.shivar.krishimitra.data.model.PlotSaleEntry
import com.shivar.krishimitra.data.sync.ReminderKind
import com.shivar.krishimitra.data.sync.ReminderMeta
import com.shivar.krishimitra.data.sync.ReminderScheduler
import com.shivar.krishimitra.ui.planner.AgronomySchedules
import com.shivar.krishimitra.ui.planner.IrrigationMode
import com.shivar.krishimitra.ui.planner.PlannerFilters
import com.shivar.krishimitra.ui.planner.PlannerFinance
import com.shivar.krishimitra.ui.planner.PlotPlanFilters
import com.shivar.krishimitra.ui.planner.SoilProfileType
import com.shivar.krishimitra.ui.planner.YieldGoalMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlannerFinanceTest {

    @Test
    fun allTwelveJalgaonCropsHaveCompleteContiguousSchedulesAndHeritage() {
        assertEquals(12, PlannerCrop.entries.size)
        PlannerCrop.entries.forEach { crop ->
            val profile = AgronomySchedules.profileFor(crop)
            assertTrue("Expected 5-6 stages for $crop", profile.stages.size in 5..6)
            assertEquals(0, profile.stages.first().fromDay)
            assertTrue(profile.expectedYieldQtlPerAcre > 0.0)
            assertTrue(profile.baselineRatePerQtl > 0.0)
            assertTrue("Missing MR heritage for $crop", profile.jalgaonHeritage.mr.isNotBlank())
            assertTrue("Missing HI heritage for $crop", profile.jalgaonHeritage.hi.isNotBlank())
            assertTrue("Missing EN heritage for $crop", profile.jalgaonHeritage.en.isNotBlank())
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
        assertEquals(PlannerCrop.BAJRA, PlannerCrop.infer("चाळीसगाव बाजरी"))
        assertEquals(PlannerCrop.JOWAR, PlannerCrop.infer("दादर ज्वारी"))
        assertEquals(PlannerCrop.SOYBEAN, PlannerCrop.infer("सोयाबीन KDS-726"))
        assertEquals(PlannerCrop.GRAM, PlannerCrop.infer("हरभरा दिग्विजय"))
        assertEquals(PlannerCrop.WHEAT, PlannerCrop.infer("लोकवन गहू"))
        assertEquals(PlannerCrop.TUR, PlannerCrop.infer("तूर BDN-716"))
        assertEquals(PlannerCrop.BRINJAL, PlannerCrop.infer("जळगाव भरीत वांगी"))
    }

    @Test
    fun verifiesMpkvIcarKvkJalgaonAgronomyInvariants() {
        // Banana G-9 full duration is 340 days
        assertEquals(340, AgronomySchedules.totalDurationDays(PlannerCrop.BANANA))
        val bananaBasal = AgronomySchedules.stagesFor(PlannerCrop.BANANA).first { it.id == "b1" }
        assertEquals(150.0, bananaBasal.dosePerAcre?.sspKg ?: 0.0, 0.01)

        // Onion: Sulphur basal + strictly ZERO Urea after Day 48 (stages o4, o5)
        val onionStages = AgronomySchedules.stagesFor(PlannerCrop.ONION)
        assertEquals(10.0, onionStages.first { it.id == "o1" }.dosePerAcre?.sulphurKg ?: 0.0, 0.01)
        assertNull("Onion o4 must not recommend Urea", onionStages.first { it.id == "o4" }.dosePerAcre?.ureaKg)
        assertNull("Onion o5 must not recommend Urea", onionStages.first { it.id == "o5" }.dosePerAcre?.ureaKg)
        assertNotNull(onionStages.first { it.id == "o3" }.dosePerAcre?.cautionNote)

        // Tomato: Calcium Nitrate + Blossom End Rot spray guide in t3
        val tomatoT3 = AgronomySchedules.stagesFor(PlannerCrop.TOMATO).first { it.id == "t3" }
        assertEquals(10.0, tomatoT3.dosePerAcre?.calciumNitrateKg ?: 0.0, 0.01)
        assertTrue(tomatoT3.sprayGuide?.en?.contains("Calcium + Boron") == true)

        // Cotton: KVK Jalgaon Laleya (MgSO4 + Urea) spray in c4
        val cottonC4 = AgronomySchedules.stagesFor(PlannerCrop.COTTON).first { it.id == "c4" }
        assertTrue(cottonC4.sprayGuide?.en?.contains("MgSO4") == true)
        assertTrue(cottonC4.sprayGuide?.mr?.contains("मॅग्नेशियम सल्फेट") == true)

        // Maize: Basal Zinc Sulphate + caution not to mix directly with DAP
        val maizeM1 = AgronomySchedules.stagesFor(PlannerCrop.MAIZE).first { it.id == "m1" }
        assertEquals(10.0, maizeM1.dosePerAcre?.zincSulphateKg ?: 0.0, 0.01)
        assertTrue(maizeM1.dosePerAcre?.cautionNote?.en?.contains("DAP") == true)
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
        assertEquals(388_000.0, summary.realizedRevenue, 0.01)
        assertEquals(388_000.0, summary.displayRevenue, 0.01)
        assertEquals(268_000.0, summary.netProfit, 0.01)
        assertEquals(250.0, summary.breakEvenPerQtl ?: 0.0, 0.01)
    }

    @Test
    fun scalesFertilizerDosesWith45KgUreaAnd50KgStandardBags() {
        val bananaStages = AgronomySchedules.stagesFor(PlannerCrop.BANANA)
        val stageB1 = bananaStages.first { it.id == "b1" } // 150 kg SSP / acre
        val scaledB1 = PlannerFinance.scaleDoseForPlot(stageB1, acres = 1.0, lang = AppLanguage.EN)
        assertNotNull(scaledB1)
        assertEquals(3.0, scaledB1!!.sspBags, 0.01) // 150 / 50 = 3.0 bags

        val stageB3 = bananaStages.first { it.id == "b3" } // urea 90, dap 50, mop 65 per acre
        val scaled1 = PlannerFinance.scaleDoseForPlot(stageB3, acres = 1.0, lang = AppLanguage.EN)
        assertNotNull(scaled1)
        assertEquals(2.0, scaled1!!.ureaBags, 0.01) // 90 / 45 = 2.0 bags (statutory 45 kg!)
        assertEquals(1.0, scaled1.dapBags, 0.01)   // 50 / 50 = 1.0 bag
        assertEquals(1.3, scaled1.mopBags, 0.01)   // 65 / 50 = 1.3 bags

        val scaledHalf = PlannerFinance.scaleDoseForPlot(stageB3, acres = 0.5, lang = AppLanguage.EN)
        assertNotNull(scaledHalf)
        assertEquals(45.0, scaledHalf!!.ureaKg, 0.01)
        assertEquals(1.0, scaledHalf.ureaBags, 0.01) // 45 / 45 = 1.0 bag

        val formattedEn = PlannerFinance.formatScaledDoseText(scaled1, AppLanguage.EN, includeBags = true)
        assertTrue(formattedEn.contains("Urea 90 kg (2 bags · 45kg)"))
        assertTrue(formattedEn.contains("DAP 50 kg (1 bag · 50kg)"))
        assertTrue(formattedEn.contains("MOP 65 kg (1.3 bags · 50kg)"))

        val stageB6 = bananaStages.first { it.id == "b6" } // custom harvest note
        val harvestDose = PlannerFinance.scaleDoseForPlot(stageB6, acres = 2.5, lang = AppLanguage.MR)
        assertNotNull(harvestDose?.customText)
        assertTrue(harvestDose!!.customText!!.contains("रासायनिक खते बंद"))
    }

    @Test
    fun estimatesSprayPumpsPer15LPump() {
        val textEn = PlannerFinance.estimatedSprayPumpsText(2.0, AppLanguage.EN)
        assertTrue(textEn.contains("16–20 pumps (15 L)"))
        assertTrue(textEn.contains("240–300 L"))
        val textMr = PlannerFinance.estimatedSprayPumpsText(1.0, AppLanguage.MR)
        assertTrue(textMr.contains("8–10 पंप (15 लि.)"))
    }

    @Test
    fun reminderMetaRoundTripsAndHandlesLegacyUuids() {
        val meta = ReminderMeta(alarmCode = 4242, kind = ReminderKind.SPRAY, repeatDays = 14, alertsEnabled = true)
        val encoded = meta.encode()
        assertTrue(encoded.startsWith("v2|"))
        val decoded = ReminderScheduler.parseMeta(encoded, fallbackIsSpray = false)
        assertEquals(4242, decoded.alarmCode)
        assertEquals(ReminderKind.SPRAY, decoded.kind)
        assertEquals(14, decoded.repeatDays)
        assertTrue(decoded.alertsEnabled)

        val legacy = ReminderScheduler.parseMeta("550e8400-e29b-41d4-a716-446655440000", fallbackIsSpray = true)
        assertEquals(ReminderKind.SPRAY, legacy.kind)
        assertEquals(0, legacy.repeatDays)
        assertTrue(legacy.alertsEnabled)

        val empty = ReminderScheduler.parseMeta(null, fallbackIsSpray = false)
        assertEquals(ReminderKind.OTHER, empty.kind)
        assertFalse(empty.alertsEnabled)
    }

    @Test
    fun filtersAdaptDripVsFurrowAndLightVsBlackSoil() {
        val bananaB2 = AgronomySchedules.stagesFor(PlannerCrop.BANANA).first { it.id == "b2" }
        val bananaB1 = AgronomySchedules.stagesFor(PlannerCrop.BANANA).first { it.id == "b1" }
        val bananaB5 = AgronomySchedules.stagesFor(PlannerCrop.BANANA).first { it.id == "b5" }

        // Furrow irrigation converts drip-only water-soluble grade guidance
        val furrowFilters = PlotPlanFilters(
            irrigation = IrrigationMode.FURROW,
            soil = SoilProfileType.LIGHT,
            goal = YieldGoalMode.PROGRESSIVE_HIGH,
        )
        val furrowB2 = PlannerFilters.adaptDoseForFilters(bananaB2, 1.0, furrowFilters, AppLanguage.EN)
        assertTrue(furrowB2.methodNote?.contains("Furrow alternative") == true)
        assertTrue(furrowB2.waterRuleText?.contains("Furrow watering") == true)
        assertTrue(furrowB2.soilNote?.contains("Light soil tip") == true)

        // Light soil boosts basal FYM by +25% (8.0 -> 10.0 t/acre)
        val lightB1 = PlannerFilters.adaptDoseForFilters(bananaB1, 1.0, furrowFilters, AppLanguage.EN)
        assertEquals(10.0, lightB1.scaledDose?.compostTons ?: 0.0, 0.01)

        // Progressive high-yield tip appears for Banana b5 (denavelling/hands/skirting)
        val progB5 = PlannerFilters.adaptDoseForFilters(
            bananaB5,
            1.0,
            PlotPlanFilters(goal = YieldGoalMode.PROGRESSIVE_HIGH),
            AppLanguage.MR,
        )
        assertTrue(progB5.progressiveTip?.contains("कमळ") == true)
        assertTrue(progB5.progressiveTip?.contains("स्कर्टिंग") == true)

        // Balanced goal suppresses progressive tip
        val balB5 = PlannerFilters.adaptDoseForFilters(
            bananaB5,
            1.0,
            PlotPlanFilters(goal = YieldGoalMode.BALANCED_COST),
            AppLanguage.MR,
        )
        assertNull(balB5.progressiveTip)
    }

    @Test
    fun seasonTotalChecklistSums45KgUreaAnd50KgStandardBagsAcrossAllStages() {
        // Banana G-9 per acre across b1..b6: Urea = 90+90+90+45 = 315 kg -> 7 bags (45 kg)
        // For 2.0 acres: Urea = 630 kg -> 14 bags (45 kg), SSP = 300 kg -> 6 bags (50 kg)
        val filters = PlotPlanFilters(
            irrigation = IrrigationMode.DRIP,
            soil = SoilProfileType.BLACK_HEAVY,
            goal = YieldGoalMode.PROGRESSIVE_HIGH,
        )
        val summary = PlannerFilters.computeSeasonTotalChecklist(
            crop = PlannerCrop.BANANA,
            acres = 2.0,
            filters = filters,
            lang = AppLanguage.EN,
        )
        assertEquals(630.0, summary.totalScaled.ureaKg, 0.01)
        assertEquals(14.0, summary.totalScaled.ureaBags, 0.01)
        assertEquals(300.0, summary.totalScaled.sspKg, 0.01)
        assertEquals(6.0, summary.totalScaled.sspBags, 0.01)
        assertEquals(100.0, summary.totalScaled.dapKg, 0.01)
        assertEquals(2.0, summary.totalScaled.dapBags, 0.01)
        // 240 * 2.0 * 1.15 = 552 qtl target yield
        assertEquals(552.0, summary.targetYieldQtl, 0.01)
        assertTrue(summary.lines.any { it.second.contains("14 bags · 45kg") })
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
