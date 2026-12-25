package com.shivar.krishimitra

import com.shivar.krishimitra.core.i18n.AppLanguage
import com.shivar.krishimitra.data.model.FarmPlot
import com.shivar.krishimitra.data.model.LogKind
import com.shivar.krishimitra.data.model.PlannerCrop
import com.shivar.krishimitra.data.model.PlotLogEntry
import com.shivar.krishimitra.data.model.PlotSaleEntry
import com.shivar.krishimitra.ui.planner.PlannerExporter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlannerExporterTest {
    @Test
    fun csvEscapeQuotesCommasQuotesAndNewlines() {
        assertEquals("plain", PlannerExporter.csvEscape("plain"))
        assertEquals("\"DAP, 50kg\"", PlannerExporter.csvEscape("DAP, 50kg"))
        assertEquals("\"he said \"\"ok\"\"\"", PlannerExporter.csvEscape("he said \"ok\""))
        assertEquals("\"line1\nline2\"", PlannerExporter.csvEscape("line1\nline2"))
    }

    @Test
    fun buildDiaryCsvIncludesBomDevanagariRowsAndTotals() {
        val plot = FarmPlot(
            id = "plot-1",
            name = "केळी, वाडे प्लॉट",
            crop = PlannerCrop.BANANA,
            acres = 2.5,
            sowingTs = 1_700_000_000_000L,
        )
        val logs = listOf(
            PlotLogEntry(
                id = "l1",
                plotId = "plot-1",
                ts = 1_700_086_400_000L,
                kind = LogKind.FERTILIZER,
                note = "युरिया, पोटॅश \"खास\"",
                costInr = 1250.5,
            ),
        )
        val sales = listOf(
            PlotSaleEntry(
                id = "s1",
                plotId = "plot-1",
                ts = 1_700_172_800_000L,
                qtlSold = 10.0,
                ratePerQtl = 1800.0,
                marketName = "Burhanpur",
            ),
        )

        val csv = PlannerExporter.buildDiaryCsv(
            plot = plot,
            logs = logs,
            sales = sales,
            lang = AppLanguage.MR,
            liveModalRate = 1750.0,
        )

        assertTrue("Expected UTF-8 BOM for Excel Devanagari support", csv.startsWith("\uFEFF"))
        assertTrue(csv.contains("Date,Type,Category,Note,Qty_Qtl,Rate_INR,Amount_INR"))
        assertTrue(csv.contains("\"युरिया, पोटॅश \"\"खास\"\"\""))
        assertTrue(csv.contains("-1250.50"))
        assertTrue(csv.contains("18000.00"))
        assertTrue(csv.contains("Summary,Total Spent,,,,,1250.50"))
        assertTrue(csv.contains("Summary,Total Sales,,,,,18000.00"))
        assertTrue(csv.contains("Summary,Net Profit/Loss,,,,,16749.50"))
        assertTrue(csv.contains("\"केळी, वाडे प्लॉट\""))
        assertTrue(csv.contains("Live Modal Rate/qtl"))
    }
}
