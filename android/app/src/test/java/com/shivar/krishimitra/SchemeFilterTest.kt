package com.shivar.krishimitra

import com.shivar.krishimitra.data.model.GovtScheme
import com.shivar.krishimitra.ui.schemes.SchemeFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SchemeFilterTest {
    private val sample = listOf(
        GovtScheme(
            id = "pm-kisan",
            category = "income",
            level = "Central",
            name = "पीएम-किसान सन्मान निधी",
            benefitBadge = "₹६,००० / वर्ष",
            summary = "दरवर्षी थेट बँक खात्यात जमा",
            tags = listOf("pm kisan", "6000", "पीएम किसान"),
        ),
        GovtScheme(
            id = "mahadbt-drip",
            category = "irrigation",
            level = "Maharashtra",
            name = "महाडीबीटी ठिबक सिंचन",
            benefitBadge = "८०% अनुदान",
            summary = "केळी व कांद्यासाठी ठिबक संच अनुदान",
            tags = listOf("drip", "mahadbt", "ठिबक"),
        ),
        GovtScheme(
            id = "pm-kusum-solar",
            category = "machinery",
            level = "Maharashtra",
            name = "मागेल त्याला सौर कृषी पंप",
            benefitBadge = "९०% अनुदान",
            summary = "सौर ऊर्जेवर चालणारे कृषी पंप",
            tags = listOf("solar", "kusum", "सौर पंप"),
        ),
    )

    @Test
    fun filtersByCategory() {
        assertEquals(3, SchemeFilter.filter(sample, "all", "").size)
        val irr = SchemeFilter.filter(sample, "irrigation", "")
        assertEquals(1, irr.size)
        assertEquals("mahadbt-drip", irr.first().id)
    }

    @Test
    fun filtersByMarathiAndEnglishQueries() {
        assertEquals("mahadbt-drip", SchemeFilter.filter(sample, "all", "ठिबक").first().id)
        assertEquals("pm-kusum-solar", SchemeFilter.filter(sample, "all", "solar").first().id)
        assertTrue(SchemeFilter.filter(sample, "income", "solar").isEmpty())
    }
}
