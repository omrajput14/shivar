package com.shivar.krishimitra.ui.planner

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.shivar.krishimitra.core.i18n.AppLanguage
import com.shivar.krishimitra.data.model.FarmPlot
import com.shivar.krishimitra.data.model.PlotLogEntry
import com.shivar.krishimitra.data.model.PlotSaleEntry
import com.shivar.krishimitra.data.model.formatInr
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PlannerExporter {
    private const val UTF8_BOM = "\uFEFF"

    private data class LedgerExportRow(
        val ts: Long,
        val dateStr: String,
        val type: String,
        val category: String,
        val note: String,
        val qtyQtl: String,
        val rateInr: String,
        val amountInr: Double,
    )

    internal fun csvEscape(value: String): String {
        val needsQuoting = value.contains(',') ||
            value.contains('"') ||
            value.contains('\n') ||
            value.contains('\r')
        if (!needsQuoting) return value
        return "\"" + value.replace("\"", "\"\"") + "\""
    }

    private fun slugify(name: String): String {
        val cleaned = name.lowercase(Locale.US)
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
        return cleaned.ifBlank { "plot" }.take(28)
    }

    private fun collectRows(
        logs: List<PlotLogEntry>,
        sales: List<PlotSaleEntry>,
        lang: AppLanguage,
    ): List<LedgerExportRow> {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val expenseRows = logs.map { log ->
            LedgerExportRow(
                ts = log.ts,
                dateStr = fmt.format(Date(log.ts)),
                type = "Expense",
                category = log.kind.name,
                note = log.note,
                qtyQtl = "",
                rateInr = "",
                amountInr = -log.costInr,
            )
        }
        val saleRows = sales.map { sale ->
            val noteText = sale.marketName.trim()
            LedgerExportRow(
                ts = sale.ts,
                dateStr = fmt.format(Date(sale.ts)),
                type = "Sale",
                category = "HARVEST",
                note = noteText.ifBlank {
                    when (lang) {
                        AppLanguage.MR -> "विक्री नोंद"
                        AppLanguage.HI -> "बिक्री प्रविष्टि"
                        AppLanguage.EN -> "Harvest sale"
                    }
                },
                qtyQtl = String.format(Locale.US, "%.2f", sale.qtlSold),
                rateInr = String.format(Locale.US, "%.2f", sale.ratePerQtl),
                amountInr = sale.totalInr,
            )
        }
        return (expenseRows + saleRows).sortedBy { it.ts }
    }

    fun buildDiaryCsv(
        plot: FarmPlot,
        logs: List<PlotLogEntry>,
        sales: List<PlotSaleEntry>,
        lang: AppLanguage,
        liveModalRate: Double? = null,
    ): String {
        val rows = collectRows(logs, sales, lang)
        val totalSpent = logs.sumOf { it.costInr }
        val totalSales = sales.sumOf { it.totalInr }
        val netProfit = totalSales - totalSpent

        val sb = StringBuilder(UTF8_BOM)
        sb.appendLine("Date,Type,Category,Note,Qty_Qtl,Rate_INR,Amount_INR")
        rows.forEach { row ->
            sb.appendLine(
                listOf(
                    row.dateStr,
                    row.type,
                    row.category,
                    row.note,
                    row.qtyQtl,
                    row.rateInr,
                    String.format(Locale.US, "%.2f", row.amountInr),
                ).joinToString(",") { csvEscape(it) },
            )
        }
        sb.appendLine()
        sb.appendLine("Summary,Total Spent,,,,${""},${String.format(Locale.US, "%.2f", totalSpent)}")
        sb.appendLine("Summary,Total Sales,,,,${""},${String.format(Locale.US, "%.2f", totalSales)}")
        sb.appendLine("Summary,Net Profit/Loss,,,,${""},${String.format(Locale.US, "%.2f", netProfit)}")
        sb.appendLine("Plot,${csvEscape(plot.name)},${csvEscape(plot.crop.name)},${String.format(Locale.US, "%.2f", plot.acres)} acres,,,")
        if (liveModalRate != null && liveModalRate > 0.0) {
            sb.appendLine("Reference,Live Modal Rate/qtl,,,,${String.format(Locale.US, "%.2f", liveModalRate)},")
        }
        return sb.toString()
    }

    fun exportDiaryCsv(
        context: Context,
        plot: FarmPlot,
        logs: List<PlotLogEntry>,
        sales: List<PlotSaleEntry>,
        lang: AppLanguage,
        liveModalRate: Double? = null,
    ): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "shivar_${slugify(plot.name)}_ledger.csv")
        val content = buildDiaryCsv(plot, logs, sales, lang, liveModalRate)
        file.writeText(content, Charsets.UTF_8)
        return file
    }

    fun exportDiaryPdf(
        context: Context,
        plot: FarmPlot,
        logs: List<PlotLogEntry>,
        sales: List<PlotSaleEntry>,
        lang: AppLanguage,
        liveModalRate: Double? = null,
    ): File {
        val pageWidth = 595
        val pageHeight = 842
        val margin = 36f
        val contentWidth = pageWidth - margin * 2

        val rows = collectRows(logs, sales, lang)
        val totalSpent = logs.sumOf { it.costInr }
        val totalSales = sales.sumOf { it.totalInr }
        val netProfit = totalSales - totalSpent

        val doc = PdfDocument()
        val deepForest = Color.parseColor("#163300")
        val brightLeaf = Color.parseColor("#9FE870")
        val subtleBg = Color.parseColor("#F2F5F7")
        val borderColor = Color.parseColor("#E2E8E4")
        val textPrimary = Color.parseColor("#0E0F0C")
        val textMuted = Color.parseColor("#454745")
        val negColor = Color.parseColor("#DC2626")

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1f
            color = borderColor
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = brightLeaf
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textMuted
            textSize = 9.5f
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textPrimary
            textSize = 13.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val cellPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textPrimary
            textSize = 9.5f
        }
        val cellBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textPrimary
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        fun drawHeader(canvas: Canvas, pageNum: Int): Float {
            fillPaint.color = deepForest
            canvas.drawRect(0f, 0f, pageWidth.toFloat(), 84f, fillPaint)
            fillPaint.color = brightLeaf
            canvas.drawRect(0f, 84f, pageWidth.toFloat(), 89f, fillPaint)
            canvas.drawText("Shivar (KrishiMitra) — Crop Ledger", margin, 40f, titlePaint)
            val plotLine = "${plot.name}  ·  ${plot.crop.name}  ·  ${String.format(Locale.US, "%.2f", plot.acres)} acres  ·  Page $pageNum"
            canvas.drawText(plotLine, margin, 62f, subtitlePaint)
            return 108f
        }

        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var canvas = page.canvas
        var y = drawHeader(canvas, pageNum)

        // Summary boxes row
        val boxGap = 10f
        val boxW = (contentWidth - boxGap * 2) / 3f
        val boxH = 54f
        val summaries = listOf(
            Triple("Total Spent", formatInr(totalSpent), negColor),
            Triple("Total Sales", formatInr(totalSales), deepForest),
            Triple(if (netProfit >= 0) "Net Profit" else "Net Loss", formatInr(netProfit), if (netProfit >= 0) deepForest else negColor),
        )
        summaries.forEachIndexed { idx, (lbl, valStr, accentCol) ->
            val left = margin + idx * (boxW + boxGap)
            val rect = RectF(left, y, left + boxW, y + boxH)
            fillPaint.color = subtleBg
            canvas.drawRoundRect(rect, 8f, 8f, fillPaint)
            canvas.drawRoundRect(rect, 8f, 8f, strokePaint)
            canvas.drawText(lbl, left + 12f, y + 20f, labelPaint)
            valuePaint.color = accentCol
            canvas.drawText(valStr, left + 12f, y + 40f, valuePaint)
        }
        y += boxH + 14f

        if (liveModalRate != null && liveModalRate > 0.0) {
            canvas.drawText(
                "Reference live mandi modal rate: ${formatInr(liveModalRate)}/qtl",
                margin,
                y + 10f,
                labelPaint,
            )
            y += 22f
        }

        fun drawTableHeader(c: Canvas, topY: Float): Float {
            fillPaint.color = subtleBg
            c.drawRect(margin, topY, pageWidth - margin, topY + 22f, fillPaint)
            c.drawLine(margin, topY + 22f, pageWidth - margin, topY + 22f, strokePaint)
            c.drawText("Date", margin + 6f, topY + 14f, cellBoldPaint)
            c.drawText("Type", margin + 74f, topY + 14f, cellBoldPaint)
            c.drawText("Category", margin + 126f, topY + 14f, cellBoldPaint)
            c.drawText("Note", margin + 206f, topY + 14f, cellBoldPaint)
            cellBoldPaint.textAlign = Paint.Align.RIGHT
            c.drawText("Amount", pageWidth - margin - 6f, topY + 14f, cellBoldPaint)
            cellBoldPaint.textAlign = Paint.Align.LEFT
            return topY + 26f
        }

        y = drawTableHeader(canvas, y)
        val generatedFmt = SimpleDateFormat("d MMM yyyy, h:mm a", Locale.US)

        rows.forEach { row ->
            if (y > pageHeight - 54f) {
                canvas.drawText("Generated by Shivar on ${generatedFmt.format(Date())}", margin, pageHeight - 24f, labelPaint)
                doc.finishPage(page)
                pageNum += 1
                page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                canvas = page.canvas
                y = drawHeader(canvas, pageNum)
                y = drawTableHeader(canvas, y)
            }

            canvas.drawText(row.dateStr, margin + 6f, y + 12f, cellPaint)
            canvas.drawText(row.type, margin + 74f, y + 12f, cellPaint)
            canvas.drawText(row.category.take(12), margin + 126f, y + 12f, cellPaint)
            val noteTrunc = if (row.note.length > 36) row.note.take(35) + "…" else row.note
            canvas.drawText(noteTrunc, margin + 206f, y + 12f, cellPaint)

            cellBoldPaint.color = if (row.amountInr < 0) negColor else deepForest
            cellBoldPaint.textAlign = Paint.Align.RIGHT
            val prefix = if (row.amountInr < 0) "-" else "+"
            canvas.drawText(
                "$prefix${formatInr(kotlin.math.abs(row.amountInr))}",
                pageWidth - margin - 6f,
                y + 12f,
                cellBoldPaint,
            )
            cellBoldPaint.textAlign = Paint.Align.LEFT
            cellBoldPaint.color = textPrimary

            canvas.drawLine(margin, y + 18f, pageWidth - margin, y + 18f, strokePaint)
            y += 22f
        }

        canvas.drawText(
            "Generated by Shivar (KrishiMitra) on ${generatedFmt.format(Date())}",
            margin,
            pageHeight - 24f,
            labelPaint,
        )
        doc.finishPage(page)

        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "shivar_${slugify(plot.name)}_ledger.pdf")
        FileOutputStream(file).use { out ->
            doc.writeTo(out)
        }
        doc.close()
        return file
    }

    fun shareExportFile(
        context: Context,
        file: File,
        mimeType: String,
        chooserTitle: String,
    ) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, file.nameWithoutExtension)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(sendIntent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(chooser)
    }
}
