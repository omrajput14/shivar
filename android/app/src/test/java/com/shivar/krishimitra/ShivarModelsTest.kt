package com.shivar.krishimitra

import com.shivar.krishimitra.data.model.AskAgronomistResponse
import com.shivar.krishimitra.data.model.FarmPlot
import com.shivar.krishimitra.data.model.KnowledgePackResponse
import com.shivar.krishimitra.data.model.LogKind
import com.shivar.krishimitra.data.model.MandiHistoryResponse
import com.shivar.krishimitra.data.model.MandiResponse
import com.shivar.krishimitra.data.model.PlannerCatalog
import com.shivar.krishimitra.data.model.PlannerCrop
import com.shivar.krishimitra.data.model.PlantScanResult
import com.shivar.krishimitra.data.model.PlotLogEntry
import com.shivar.krishimitra.data.model.PlotSaleEntry
import com.shivar.krishimitra.data.model.SchemesResponse
import com.shivar.krishimitra.data.model.SoilRainfallResponse
import com.shivar.krishimitra.data.model.WeatherResponse
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ShivarModelsTest {
    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        isLenient = true
    }

    @Test
    fun parsesMandiResponse() {
        val raw = """
            {
              "crop": "banana",
              "count": 1,
              "fetched_at": 1735000000,
              "cached": true,
              "stale_cache": false,
              "notes": [],
              "records": [
                {
                  "crop": "banana",
                  "market": "Yawal",
                  "market_en": "Yawal",
                  "market_hi": "यावल",
                  "market_mr": "यावल",
                  "state": "Maharashtra",
                  "state_en": "Maharashtra",
                  "state_hi": "महाराष्ट्र",
                  "state_mr": "महाराष्ट्र",
                  "district": "Jalgaon",
                  "variety": "Grand Naine",
                  "variety_key": "Grand Naine",
                  "variety_en": "Grand Naine",
                  "variety_hi": "ग्रैंड नैन",
                  "variety_mr": "ग्रँड नैन",
                  "date": "2026-12-24",
                  "unit": "qtl",
                  "arrival": 420.0,
                  "min": 1400,
                  "max": 1950,
                  "modal": 1750,
                  "source": "msamb",
                  "age_days": 0,
                  "stale": false,
                  "trend_pct": 4.2,
                  "distance_km": 62.5,
                  "lat": 21.17,
                  "lon": 75.70
                }
              ]
            }
        """.trimIndent()

        val parsed = json.decodeFromString<MandiResponse>(raw)
        assertEquals("banana", parsed.crop)
        assertEquals(1, parsed.count)
        assertEquals(1, parsed.records.size)
        val record = parsed.records.first()
        assertEquals("Yawal", record.marketEn)
        assertEquals("यावल", record.marketMr)
        assertEquals(1750.0, record.modal, 0.01)
        assertEquals(62.5, record.distanceKm ?: 0.0, 0.01)
        assertFalse(record.stale)
    }

    @Test
    fun parsesWeatherResponse() {
        val raw = """
            {
              "location": { "lat": 20.46, "lon": 75.01 },
              "timezone": "Asia/Kolkata",
              "fetched_at": 1735000000,
              "cached": false,
              "stale_cache": false,
              "days": [
                {
                  "date": "2026-12-24",
                  "temp_max": 30.5,
                  "temp_min": 14.2,
                  "rain_prob_pct": 10,
                  "rain_mm": 0.0,
                  "wind_max_kmh": 11.4,
                  "weather_code": 0,
                  "spray_status": "ok",
                  "advisory": "Safe window for spraying"
                },
                {
                  "date": "2026-12-25",
                  "temp_max": 28.0,
                  "temp_min": 15.0,
                  "rain_prob_pct": 70,
                  "rain_mm": 5.4,
                  "wind_max_kmh": 18.0,
                  "weather_code": 61,
                  "spray_status": "rain",
                  "advisory": "Skip spraying today"
                }
              ]
            }
        """.trimIndent()

        val parsed = json.decodeFromString<WeatherResponse>(raw)
        assertEquals(2, parsed.days.size)
        assertTrue(parsed.days[0].isSpraySafe)
        assertFalse(parsed.days[1].isSpraySafe)
        assertEquals(70, parsed.days[1].rainProbPct)
        assertEquals("Asia/Kolkata", parsed.timezone)
    }

    @Test
    fun parses12FieldPlantScanResult() {
        val raw = """
            {
              "crop_name": "केळी (Banana)",
              "plant_health": "Mild Issue",
              "confidence_pct": 84,
              "confidence_level": "High",
              "uncertainty_note": "Check underside of lower leaves for dark fungal streaks.",
              "diagnosis": "सिगाटोका करपा (Sigatoka Leaf Spot)",
              "why_it_happened": "Morning dew and wet foliage allowed fungal spores to spread.",
              "problem": "Reduces active green leaf area and shrinks bunch weight.",
              "water_advice": "Use drip irrigation only and avoid wetting leaves.",
              "fertilizer_advice": "Avoid excess Urea; boost Potash (00:00:50).",
              "treatment_steps": [
                "Cut and remove infected lower leaves away from the plot.",
                "Spray Propiconazole 25% EC with sticker on a calm morning.",
                "Follow up with Neem Oil 1500 PPM after 10 days."
              ],
              "safety_note": "Verify exact dose at Krishi Seva Kendra."
            }
        """.trimIndent()

        val parsed = json.decodeFromString<PlantScanResult>(raw)
        assertEquals("केळी (Banana)", parsed.cropName)
        assertEquals("Mild Issue", parsed.plantHealth)
        assertEquals(84, parsed.confidencePct)
        assertEquals("High", parsed.confidenceLevel)
        assertTrue(parsed.uncertaintyNote.contains("underside"))
        assertTrue(parsed.diagnosis.contains("Sigatoka"))
        assertTrue(parsed.whyItHappened.contains("dew"))
        assertTrue(parsed.problem.contains("bunch"))
        assertTrue(parsed.waterAdvice.contains("drip"))
        assertTrue(parsed.fertilizerAdvice.contains("Potash"))
        assertEquals(3, parsed.treatmentSteps.size)
        assertTrue(parsed.safetyNote.contains("Krishi Seva Kendra"))
    }

    @Test
    fun computesPlotFinanceBreakEvenAndNetProfit() {
        val plot = FarmPlot(
            id = "p1",
            crop = PlannerCrop.BANANA,
            name = "Wade 2 Acre",
            acres = 2.0,
            sowingTs = 0L,
        )
        val logs = listOf(
            PlotLogEntry("l1", "p1", 1L, LogKind.FERTILIZER, "Urea + MOP", 48_000.0),
        )
        val est = PlannerCatalog.computePlotFinance(plot, logs, emptyList(), liveModalRate = 1_500.0)
        assertEquals(480.0, est.estYieldQtl, 0.01)
        assertEquals(720_000.0, est.estRevenue ?: 0.0, 0.01)
        assertEquals(672_000.0, est.netProfit ?: 0.0, 0.01)
        assertEquals(100.0, est.breakEvenPerQtl ?: 0.0, 0.01)
        assertFalse(est.isRealized)

        val sales = listOf(
            PlotSaleEntry("s1", "p1", 2L, 100.0, 1_800.0, "Yawal"),
        )
        val realized = PlannerCatalog.computePlotFinance(plot, logs, sales, liveModalRate = 1_500.0)
        assertTrue(realized.isRealized)
        assertEquals(180_000.0, realized.realizedRevenue, 0.01)
        assertNotNull(realized.netProfit)
        assertEquals(132_000.0, realized.netProfit ?: 0.0, 0.01)
    }

    @Test
    fun parsesMandiHistoryAndSparkline() {
        val raw = """
            {
              "crop": "banana",
              "market": "Yawal",
              "state": "Maharashtra",
              "variety": "No. 1",
              "days": 30,
              "points": [
                { "date": "2026-12-20", "label": "20/12", "min": 1000, "modal": 1080, "max": 1250, "arrival": 320.0 },
                { "date": "2026-12-24", "label": "24/12", "min": 1075, "modal": 1150, "max": 1350, "arrival": 449.0 }
              ],
              "min_modal": 1080.0,
              "max_modal": 1150.0,
              "avg_modal": 1115.0,
              "change_pct": 6.5
            }
        """.trimIndent()
        val parsed = json.decodeFromString<MandiHistoryResponse>(raw)
        assertEquals("Yawal", parsed.market)
        assertEquals(2, parsed.points.size)
        assertEquals("20/12", parsed.points[0].label)
        assertEquals(1115.0, parsed.avgModal ?: 0.0, 0.01)
        assertEquals(6.5, parsed.changePct ?: 0.0, 0.01)

        val mandiRaw = """
            {
              "crop": "banana",
              "count": 1,
              "records": [
                { "market": "Yawal", "market_en": "Yawal", "modal": 1150, "sparkline": [1080.0, 1100.0, 1150.0] }
              ]
            }
        """.trimIndent()
        val mandi = json.decodeFromString<MandiResponse>(mandiRaw)
        assertEquals(listOf(1080.0, 1100.0, 1150.0), mandi.records.first().sparkline)
    }

    @Test
    fun parsesRagAskCitationsAndKnowledgePack() {
        val askRaw = """
            {
              "question": "केळी सिगाटोका उपाय",
              "crop": "banana",
              "lang": "mr",
              "answer": "ICAR-NRCB नुसार प्रोपिकोनाझोल फवारावे.",
              "action_steps": ["खालची पाने कापा.", "स्टिकरसह फवारा."],
              "safety_note": "कृषी सेवा केंद्रात तपासा.",
              "retrieval_mode": "hybrid",
              "citations": [
                {
                  "doc_id": "banana-sigatoka",
                  "source_org": "ICAR-NRCB",
                  "source_title": "Sigatoka Bulletin",
                  "title": "सिगाटोका करपा",
                  "crop": "banana",
                  "topic": "disease",
                  "snippet": "बुरशीजन्य करपा रोग",
                  "url": "https://nrcb.icar.gov.in/"
                }
              ]
            }
        """.trimIndent()
        val ask = json.decodeFromString<AskAgronomistResponse>(askRaw)
        assertEquals("hybrid", ask.retrievalMode)
        assertEquals(1, ask.citations.size)
        assertEquals("ICAR-NRCB", ask.citations.first().sourceOrg)

        val packRaw = """
            {
              "version": "1.0",
              "corpus_hash": "abc123",
              "count": 1,
              "articles": [
                {
                  "id": "banana-sigatoka",
                  "crop": "banana",
                  "topic": "disease",
                  "source_org": "ICAR-NRCB",
                  "title": "सिगाटोका करपा",
                  "summary": "बुरशीजन्य करपा",
                  "actions": ["पाने कापा"],
                  "dosage_note": "प्रमाण तपासा",
                  "tags": ["banana", "करपा"],
                  "url": "https://nrcb.icar.gov.in/"
                }
              ]
            }
        """.trimIndent()
        val pack = json.decodeFromString<KnowledgePackResponse>(packRaw)
        assertEquals(1, pack.count)
        assertEquals("abc123", pack.corpusHash)
        assertEquals("banana-sigatoka", pack.articles.first().id)
    }

    @Test
    fun parsesSchemesAndSoilRainfallResponses() {
        val schemesRaw = """
            {
              "version": "1.0",
              "count": 1,
              "schemes": [
                {
                  "id": "mahadbt-drip",
                  "category": "irrigation",
                  "level": "Maharashtra",
                  "name": "महाडीबीटी ठिबक",
                  "benefit_badge": "८०% अनुदान",
                  "deadline": "सुरू",
                  "summary": "ठिबक अनुदान",
                  "eligibility": ["स्वतःची जमीन"],
                  "documents": ["७/१२"],
                  "apply_steps": ["अर्ज करा"],
                  "portal_url": "https://mahadbt.maharashtra.gov.in/",
                  "helpline": "022-49150800",
                  "tags": ["drip"]
                }
              ]
            }
        """.trimIndent()
        val sr = json.decodeFromString<SchemesResponse>(schemesRaw)
        assertEquals(1, sr.count)
        assertEquals("mahadbt-drip", sr.schemes.first().id)

        val soilRaw = """
            {
              "region": "Wade",
              "rain_30d_mm": 12.5,
              "annual_normal_mm": 680.0,
              "soil_moisture_pct": 24.2,
              "soil_temp_c": 20.6,
              "moisture_status": "optimal",
              "field_advisory": "Good",
              "current_month": 12,
              "soil": {
                "region": "Chalisgaon",
                "soil_type": "Vertisol",
                "ph_range": "7.4 - 8.2",
                "source": "ICAR-NBSS&LUP",
                "portal_url": "https://soilhealth.dac.gov.in/",
                "nutrients": [{ "nutrient": "N", "level": "Low", "status": "low" }],
                "tips": ["Add FYM"]
              },
              "monthly_normals": [{ "month": 7, "label": "Jul", "normal_mm": 198.0, "season": "kharif" }]
            }
        """.trimIndent()
        val soil = json.decodeFromString<SoilRainfallResponse>(soilRaw)
        assertEquals(680.0, soil.annualNormalMm, 0.01)
        assertEquals("optimal", soil.moistureStatus)
        assertEquals(1, soil.monthlyNormals.size)
        assertEquals(1, soil.soil.nutrients.size)
    }

    @Test
    fun parsesWeatherV2WithNasaEt0SprayWindowsAndRadar() {
        val v2Raw = """
            {
              "location": { "lat": 20.46, "lon": 75.01 },
              "timezone": "Asia/Kolkata",
              "days": [
                {
                  "date": "2026-12-25",
                  "temp_max": 30.2,
                  "temp_min": 14.1,
                  "rain_prob_pct": 5,
                  "rain_mm": 0.0,
                  "wind_max_kmh": 9.5,
                  "weather_code": 0,
                  "spray_status": "ok",
                  "advisory": "Good window",
                  "et0_mm": 4.4
                }
              ],
              "best_spray_summary": "Best spray window today: Morning (6–10 AM)",
              "spray_windows": [
                {
                  "slot": "morning",
                  "label": "Morning",
                  "time_range": "6–10 AM",
                  "status": "ideal",
                  "temp_c": 21.5,
                  "wind_kmh": 6.4,
                  "rain_prob_pct": 5,
                  "humidity_pct": 62.0,
                  "reason": "Calm & best uptake"
                }
              ],
              "nasa": {
                "source": "NASA POWER · MERRA-2 / CERES",
                "obs_date": "2026-12-22",
                "root_zone_wetness_pct": 54.0,
                "topsoil_wetness_pct": 42.0,
                "solar_mj_m2": 16.0,
                "rain_30d_mm": 3.5,
                "imd_normal_30d_mm": 5.8,
                "rh_pct": 50.0
              },
              "water_budget": {
                "today_et0_mm": 4.4,
                "week_rain_mm": 0.0,
                "week_et0_mm": 29.7,
                "net_balance_mm": -29.7,
                "drip_hours_today": 2.0,
                "advice": "Run drip about 2.0 hrs."
              },
              "disease_radar": {
                "risk_key": "dew_mildew",
                "level": "moderate",
                "title": "Morning Dew & Mildew Watch",
                "crops": "Onion · Tomato · Banana",
                "summary": "Cool nights trigger morning dew.",
                "action_tip": "Spray after 7 AM with sticker."
              }
            }
        """.trimIndent()

        val parsed = json.decodeFromString<WeatherResponse>(v2Raw)
        assertEquals(4.4, parsed.days.first().et0Mm, 0.01)
        assertEquals(1, parsed.sprayWindows.size)
        assertEquals("ideal", parsed.sprayWindows.first().status)
        assertEquals(54.0, parsed.nasa?.rootZoneWetnessPct ?: 0.0, 0.01)
        assertEquals(2.0, parsed.waterBudget?.dripHoursToday ?: 0.0, 0.01)
        assertEquals("dew_mildew", parsed.diseaseRadar?.riskKey)
    }
}
