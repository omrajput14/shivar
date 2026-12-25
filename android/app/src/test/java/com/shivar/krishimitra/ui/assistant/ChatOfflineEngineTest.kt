package com.shivar.krishimitra.ui.assistant

import com.shivar.krishimitra.core.i18n.AppLanguage
import com.shivar.krishimitra.data.model.CropType
import com.shivar.krishimitra.data.model.GovtScheme
import com.shivar.krishimitra.data.model.KnowledgeArticle
import com.shivar.krishimitra.data.model.MandiRecord
import com.shivar.krishimitra.data.model.MandiResponse
import com.shivar.krishimitra.data.model.WeatherDay
import com.shivar.krishimitra.data.model.WeatherResponse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatOfflineEngineTest {
    private val sampleArticle = KnowledgeArticle(
        id = "banana-sigatoka",
        crop = "banana",
        topic = "disease",
        sourceOrg = "ICAR-NRCB",
        sourceTitle = "Sigatoka Leaf Spot",
        title = "केळी सिगाटोका करपा",
        summary = "पानावर पिवळे-काळे डाग दिसल्यास डागलेली पाने कापून टाका.",
        actions = listOf("प्रोपिकोनाझोल फवारा."),
        dosageNote = "कृषी सेवा केंद्रात तपासा.",
        tags = listOf("banana", "sigatoka", "करपा"),
        url = "https://nrcb.icar.gov.in/",
    )

    private val sampleScheme = GovtScheme(
        id = "mahadbt-drip",
        category = "irrigation",
        level = "Maharashtra",
        name = "महाडीबीटी ठिबक सिंचन अनुदान",
        benefitBadge = "७५–८०% अनुदान",
        deadline = "वर्षभर सुरू",
        summary = "लहान व अल्पभूधारक शेतकऱ्यांसाठी ठिबक अनुदान.",
        eligibility = listOf("७/१२ आवश्यक"),
        documents = listOf("आधार कार्ड"),
        applySteps = listOf("mahadbt.maharashtra.gov.in वर अर्ज करा."),
        portalUrl = "https://mahadbt.maharashtra.gov.in/",
        helpline = "022-49150800",
        tags = listOf("drip", "mahadbt", "ठिबक", "अनुदान"),
    )

    private val sampleWeather = WeatherResponse(
        days = listOf(
            WeatherDay(
                date = "2026-12-25",
                tempMax = 30.0,
                tempMin = 15.0,
                rainProbPct = 10,
                rainMm = 0.0,
                windMaxKmh = 9.0,
                weatherCode = 1,
                sprayStatus = "ok",
                advisory = "फवारणीसाठी योग्य",
            ),
        ),
    )

    private val sampleMandi = mapOf(
        CropType.BANANA to MandiResponse(
            crop = "banana",
            records = listOf(
                MandiRecord(
                    marketEn = "Yawal",
                    market = "Yawal",
                    marketMr = "यावल",
                    marketHi = "यावल",
                    state = "Maharashtra",
                    min = 1400.0,
                    modal = 1800.0,
                    max = 2100.0,
                    stale = false,
                ),
            ),
        ),
    )

    @Test
    fun offlineSchemeQueryReturnsSchemeCitationAndAction() {
        val res = ChatOfflineEngine.buildOfflineResponse(
            query = "महाडीबीटी ठिबक अनुदान",
            hasImage = false,
            lang = AppLanguage.MR,
            articles = listOf(sampleArticle),
            schemes = listOf(sampleScheme),
        )
        assertEquals("offline", res.retrievalMode)
        assertTrue(res.citations.any { it.docId == "scheme-mahadbt-drip" })
        assertTrue(res.suggestedActions.any { it.type == "open_schemes" && it.schemeId == "mahadbt-drip" })
    }

    @Test
    fun offlineDiseaseQueryReturnsIcarGuide() {
        val res = ChatOfflineEngine.buildOfflineResponse(
            query = "केळी करपा उपाय",
            hasImage = false,
            lang = AppLanguage.MR,
            articles = listOf(sampleArticle),
            schemes = listOf(sampleScheme),
        )
        assertTrue(res.citations.any { it.docId == "banana-sigatoka" })
        assertTrue(res.answer.contains("ICAR-NRCB"))
    }

    @Test
    fun offlineWeatherAndMandiAttachesCachedLiveCards() {
        val res = ChatOfflineEngine.buildOfflineResponse(
            query = "आज फवारणी हवामान आणि केळी बाजारभाव",
            hasImage = false,
            lang = AppLanguage.MR,
            articles = listOf(sampleArticle),
            schemes = listOf(sampleScheme),
            weather = sampleWeather,
            mandiByCrop = sampleMandi,
        )
        val kinds = res.liveCards.map { it.kind }.toSet()
        assertTrue("weather" in kinds)
        assertTrue("mandi" in kinds)
    }

    @Test
    fun offlinePhotoOnlyReturnsHelpfulConnectionMessage() {
        val res = ChatOfflineEngine.buildOfflineResponse(
            query = "",
            hasImage = true,
            lang = AppLanguage.EN,
            articles = emptyList(),
            schemes = emptyList(),
        )
        assertEquals("offline", res.retrievalMode)
        assertTrue(res.answer.contains("Internet", ignoreCase = true))
    }
}
