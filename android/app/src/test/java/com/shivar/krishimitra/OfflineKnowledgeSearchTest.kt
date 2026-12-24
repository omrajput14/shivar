package com.shivar.krishimitra

import com.shivar.krishimitra.data.model.KnowledgeArticle
import com.shivar.krishimitra.ui.knowledge.OfflineKnowledgeSearch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OfflineKnowledgeSearchTest {
    private val sampleArticles = listOf(
        KnowledgeArticle(
            id = "banana-sigatoka",
            crop = "banana",
            topic = "disease",
            sourceOrg = "ICAR-NRCB",
            title = "केळीवरील सिगाटोका करपा नियंत्रण",
            summary = "सकाळच्या दवामुळे होणारा बुरशीजन्य करपा.",
            actions = listOf("Propiconazole 25% EC फवारा."),
            tags = listOf("banana", "sigatoka", "करपा", "केळी"),
        ),
        KnowledgeArticle(
            id = "onion-thrips",
            crop = "onion",
            topic = "pest",
            sourceOrg = "ICAR-DOGR",
            title = "कांद्यावरील फुलकिडे नियंत्रण",
            summary = "पातीवर चंदेरी चट्टे पडतात.",
            actions = listOf("Fipronil 5% SC फवारा."),
            tags = listOf("onion", "thrips", "फुलकिडे", "कांदा"),
        ),
        KnowledgeArticle(
            id = "cotton-reddening",
            crop = "cotton",
            topic = "nutrition",
            sourceOrg = "KVK Jalgaon",
            title = "कापसावरील लाल्या नियंत्रण",
            summary = "मॅग्नेशियम कमतरतेमुळे पाने लाल होतात.",
            actions = listOf("MgSO4 10 g/L फवारा."),
            tags = listOf("cotton", "reddening", "लाल्या", "कापूस"),
        ),
    )

    @Test
    fun filtersByCropAndReturnsAllWhenBlank() {
        assertEquals(3, OfflineKnowledgeSearch.filterArticles(sampleArticles, "all", "").size)
        val onionOnly = OfflineKnowledgeSearch.filterArticles(sampleArticles, "onion", "")
        assertEquals(1, onionOnly.size)
        assertEquals("onion-thrips", onionOnly.first().id)
    }

    @Test
    fun matchesMarathiAndEnglishKeywords() {
        val sigatoka = OfflineKnowledgeSearch.filterArticles(sampleArticles, "all", "करपा")
        assertEquals("banana-sigatoka", sigatoka.first().id)

        val thrips = OfflineKnowledgeSearch.filterArticles(sampleArticles, "all", "thrips")
        assertEquals("onion-thrips", thrips.first().id)

        val laleya = OfflineKnowledgeSearch.filterArticles(sampleArticles, "all", "लाल्या")
        assertEquals("cotton-reddening", laleya.first().id)
    }

    @Test
    fun returnsEmptyWhenNoMatch() {
        val res = OfflineKnowledgeSearch.filterArticles(sampleArticles, "banana", "thrips")
        assertTrue(res.isEmpty())
    }
}
