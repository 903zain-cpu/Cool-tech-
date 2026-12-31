package com.example.pdf

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.database.BusinessSettingsEntity
import com.example.models.FinancialSummary
import com.example.models.TransactionRow
import com.example.utilities.Formatters
import java.io.File
import java.io.FileOutputStream

object ReportPdfGenerator {
    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 36f

    fun generateReportPdf(
        context: Context,
        title: String,
        periodLabel: String,
        summary: FinancialSummary,
        transactions: List<TransactionRow>,
        settings: BusinessSettingsEntity
    ): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val fileName = "CoolTech_Report_${Formatters.formatFileTimestamp()}.pdf"
        val outFile = File(dir, fileName)

        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas

        val accent = InvoicePdfGenerator.parseAccentColor(settings.pdfAccentColorHex)
        val darkText = Color.parseColor("#172B4D")
        val mutedText = Color.parseColor("#68778A")
        val lightBg = Color.parseColor("#F0F5FC")
        val currency = settings.currencySymbol.ifBlank { "Rs." }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // Header bar
        paint.color = accent
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 66f, paint)
        paint.color = Color.WHITE
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.textSize = 18f
        canvas.drawText("${settings.businessName.ifBlank { "Cool Tech" }} — $title", MARGIN, 34f, paint)
        paint.typeface = Typeface.DEFAULT
        paint.textSize = 10.5f
        canvas.drawText("Period: $periodLabel  •  Generated ${Formatters.formatDateTime(System.currentTimeMillis())}", MARGIN, 52f, paint)

        var y = 88f

        // 2x2 Summary boxes
        val boxW = (PAGE_WIDTH - MARGIN * 2 - 14f) / 2f
        val boxH = 54f
        val metrics = listOf(
            "Invoiced Sales" to Formatters.formatCurrency(summary.totalInvoicedSales, currency),
            "Cash Received" to Formatters.formatCurrency(summary.cashReceived, currency),
            "Total Expenses" to Formatters.formatCurrency(summary.totalRecordedExpenses, currency),
            "Est. Net Profit" to Formatters.formatCurrency(summary.estimatedNetProfit, currency),
            "Outstanding Balances" to Formatters.formatCurrency(summary.outstandingBalances, currency),
            "Jobs (Done / Active)" to "${summary.completedJobsCount} / ${summary.pendingJobsCount}"
        )

        metrics.chunked(2).forEach { pair ->
            pair.forEachIndexed { idx, (label, value) ->
                val x = MARGIN + idx * (boxW + 14f)
                paint.color = lightBg
                canvas.drawRoundRect(RectF(x, y, x + boxW, y + boxH), 8f, 8f, paint)
                paint.color = mutedText
                paint.textSize = 9.5f
                paint.typeface = Typeface.DEFAULT
                canvas.drawText(label, x + 12f, y + 20f, paint)
                paint.color = darkText
                paint.textSize = 13.5f
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                canvas.drawText(value, x + 12f, y + 40f, paint)
            }
            y += boxH + 10f
        }

        y += 8f
        paint.color = darkText
        paint.textSize = 12f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("Recent Transactions (${transactions.size})", MARGIN, y, paint)
        y += 12f

        paint.color = accent
        canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 22f, paint)
        paint.color = Color.WHITE
        paint.textSize = 9.5f
        canvas.drawText("Date", MARGIN + 8f, y + 14.5f, paint)
        canvas.drawText("Description", MARGIN + 88f, y + 14.5f, paint)
        canvas.drawText("Type", 400f, y + 14.5f, paint)
        paint.textAlign = Paint.Align.RIGHT
        canvas.drawText("Amount", PAGE_WIDTH - MARGIN - 8f, y + 14.5f, paint)
        paint.textAlign = Paint.Align.LEFT
        y += 24f

        transactions.take(18).forEachIndexed { idx, row ->
            if (idx % 2 == 1) {
                paint.color = Color.parseColor("#F7F9FC")
                canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 20f, paint)
            }
            paint.color = mutedText
            paint.typeface = Typeface.DEFAULT
            paint.textSize = 8.8f
            canvas.drawText(Formatters.formatShortDate(row.timestamp), MARGIN + 8f, y + 13.5f, paint)
            paint.color = darkText
            canvas.drawText(row.title.take(38), MARGIN + 88f, y + 13.5f, paint)
            paint.color = mutedText
            canvas.drawText(row.badgeText.take(14), 400f, y + 13.5f, paint)
            paint.textAlign = Paint.Align.RIGHT
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            paint.color = if (row.isIncome) Color.parseColor("#1B873F") else Color.parseColor("#C62828")
            val sign = if (row.isIncome) "+" else "-"
            canvas.drawText("$sign${Formatters.formatCurrency(row.amount, currency)}", PAGE_WIDTH - MARGIN - 8f, y + 13.5f, paint)
            paint.textAlign = Paint.Align.LEFT
            y += 20f
        }

        if (summary.hasIncompleteCosts) {
            paint.color = mutedText
            paint.textSize = 8.5f
            paint.typeface = Typeface.DEFAULT
            canvas.drawText(
                "* Profit figures are labeled as estimates because some service or material costs are incomplete.",
                MARGIN,
                PAGE_HEIGHT - 44f,
                paint
            )
        }

        document.finishPage(page)
        FileOutputStream(outFile).use { document.writeTo(it) }
        document.close()
        return outFile
    }
}
