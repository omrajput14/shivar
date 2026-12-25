package com.shivar.krishimitra

import com.shivar.krishimitra.data.model.CropType
import com.shivar.krishimitra.data.model.MandiRecord
import com.shivar.krishimitra.data.model.PriceAlert
import com.shivar.krishimitra.data.sync.PriceAlertChecker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PriceAlertCheckerTest {
    private val nowMs = 1_735_100_000_000L

    private fun sampleRecord(
        marketEn: String = "Yawal",
        state: String = "Maharashtra",
        modal: Double = 1450.0,
        stale: Boolean = false,
    ) = MandiRecord(
        crop = "banana",
        market = marketEn,
        marketEn = marketEn,
        marketMr = marketEn,
        state = state,
        stateEn = state,
        modal = modal,
        stale = stale,
    )

    private fun sampleAlert(
        id: String = "a1",
        crop: CropType = CropType.BANANA,
        marketEn: String = "Yawal",
        state: String = "Maharashtra",
        target: Double = 1400.0,
        enabled: Boolean = true,
        lastTriggeredAt: Long? = null,
    ) = PriceAlert(
        id = id,
        crop = crop,
        marketEn = marketEn,
        marketDisplay = marketEn,
        state = state,
        targetModalInr = target,
        enabled = enabled,
        createdAt = nowMs - 86_400_000L,
        lastTriggeredAt = lastTriggeredAt,
    )

    @Test
    fun exactMarketAlertMatchesWhenPriceHitsTarget() {
        val alert = sampleAlert(marketEn = "Yawal", target = 1400.0)
        val hits = PriceAlertChecker.evaluateMatches(
            alerts = listOf(alert),
            crop = CropType.BANANA,
            records = listOf(
                sampleRecord("Lasalgaon", modal = 2000.0),
                sampleRecord("Yawal", modal = 1450.0),
            ),
            nowMs = nowMs,
        )
        assertEquals(1, hits.size)
        assertEquals("Yawal", hits.first().record.marketEn)
        assertEquals(1450.0, hits.first().record.modal, 0.01)
    }

    @Test
    fun wildcardAlertPicksHighestModalAcrossMarkets() {
        val alert = sampleAlert(marketEn = "*", state = "", target = 1500.0)
        val hits = PriceAlertChecker.evaluateMatches(
            alerts = listOf(alert),
            crop = CropType.BANANA,
            records = listOf(
                sampleRecord("Yawal", modal = 1550.0),
                sampleRecord("Burhanpur", state = "Madhya Pradesh", modal = 1780.0),
                sampleRecord("Jalgaon", modal = 1420.0),
            ),
            nowMs = nowMs,
        )
        assertEquals(1, hits.size)
        assertEquals("Burhanpur", hits.first().record.marketEn)
        assertEquals(1780.0, hits.first().record.modal, 0.01)
    }

    @Test
    fun ignoresStaleRecordsAndDisabledAlerts() {
        val alerts = listOf(
            sampleAlert(id = "enabled", marketEn = "Yawal", target = 1400.0, enabled = true),
            sampleAlert(id = "disabled", marketEn = "Jalgaon", target = 1200.0, enabled = false),
        )
        val hits = PriceAlertChecker.evaluateMatches(
            alerts = alerts,
            crop = CropType.BANANA,
            records = listOf(
                sampleRecord("Yawal", modal = 1600.0, stale = true),
                sampleRecord("Jalgaon", modal = 1600.0, stale = false),
            ),
            nowMs = nowMs,
        )
        assertTrue(hits.isEmpty())
    }

    @Test
    fun suppressesAlertsDuringCooldownWindow() {
        val recent = sampleAlert(
            id = "recent",
            lastTriggeredAt = nowMs - 2L * 3600_000L, // 2h ago < 20h cooldown
        )
        val expired = sampleAlert(
            id = "expired",
            lastTriggeredAt = nowMs - 22L * 3600_000L, // 22h ago >= 20h cooldown
        )
        val hits = PriceAlertChecker.evaluateMatches(
            alerts = listOf(recent, expired),
            crop = CropType.BANANA,
            records = listOf(sampleRecord("Yawal", modal = 1500.0)),
            nowMs = nowMs,
        )
        assertEquals(1, hits.size)
        assertEquals("expired", hits.first().alert.id)
    }

    @Test
    fun ignoresDifferentCropAlerts() {
        val onionAlert = sampleAlert(crop = CropType.ONION, marketEn = "*", target = 1000.0)
        val hits = PriceAlertChecker.evaluateMatches(
            alerts = listOf(onionAlert),
            crop = CropType.BANANA,
            records = listOf(sampleRecord("Yawal", modal = 1500.0)),
            nowMs = nowMs,
        )
        assertTrue(hits.isEmpty())
    }
}
