package com.shivar.krishimitra

import com.shivar.krishimitra.ui.markets.estimateTransportNetRate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MarketTransportNetTest {
    @Test
    fun chalisgaonBeatsLasalgaonAfterTempoFreightForTenQuintals() {
        val chalisgaon = estimateTransportNetRate(modalInrPerQtl = 1720.0, distanceKm = 14.0, loadQtl = 10)
        val lasalgaon = estimateTransportNetRate(modalInrPerQtl = 1850.0, distanceKm = 85.0, loadQtl = 10)

        assertEquals(616.0, chalisgaon.transportCostInr, 0.01)
        assertEquals(1658.4, chalisgaon.netPerQtlInr, 0.01)
        assertEquals(3740.0, lasalgaon.transportCostInr, 0.01)
        assertEquals(1476.0, lasalgaon.netPerQtlInr, 0.01)
        assertTrue(chalisgaon.netPerQtlInr > lasalgaon.netPerQtlInr)
    }

    @Test
    fun zeroDistanceAndMinimumLoadClamping() {
        val local = estimateTransportNetRate(modalInrPerQtl = 1500.0, distanceKm = 0.0, loadQtl = 0)
        assertEquals(1, local.loadQtl)
        assertEquals(0.0, local.transportCostInr, 0.01)
        assertEquals(1500.0, local.netPerQtlInr, 0.01)
        assertEquals(1500.0, local.netTotalInr, 0.01)
    }

    @Test
    fun negativeNetClampedToZero() {
        val far = estimateTransportNetRate(modalInrPerQtl = 200.0, distanceKm = 100.0, loadQtl = 5)
        assertEquals(4400.0, far.transportCostInr, 0.01)
        assertEquals(0.0, far.netPerQtlInr, 0.01)
        assertEquals(0.0, far.netTotalInr, 0.01)
    }

    @Test
    fun largerLoadReducesFreightPerQuintal() {
        val small = estimateTransportNetRate(modalInrPerQtl = 1800.0, distanceKm = 50.0, loadQtl = 5)
        val medium = estimateTransportNetRate(modalInrPerQtl = 1800.0, distanceKm = 50.0, loadQtl = 10)
        val large = estimateTransportNetRate(modalInrPerQtl = 1800.0, distanceKm = 50.0, loadQtl = 20)

        assertEquals(440.0, small.transportPerQtlInr, 0.01)
        assertEquals(220.0, medium.transportPerQtlInr, 0.01)
        assertEquals(110.0, large.transportPerQtlInr, 0.01)
        assertTrue(large.netPerQtlInr > medium.netPerQtlInr && medium.netPerQtlInr > small.netPerQtlInr)
    }
}
