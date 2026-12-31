package com.example.pdf

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.core.content.FileProvider
import com.example.database.BusinessSettingsEntity
import com.example.models.InvoiceWithItems
import com.example.models.PaymentStatus
import com.example.utilities.Formatters
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

object InvoicePdfGenerator {

    private const val PAGE_WIDTH = 595 // A4 @ 72 DPI
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 36f

    fun generateInvoicePdf(
        context: Context,
        invoiceWithItems: InvoiceWithItems,
        settings: BusinessSettingsEntity
    ): File {
        val dir = File(context.cacheDir, "pdfs").apply { mkdirs() }
        val safeName = invoiceWithItems.invoice.invoiceNumber.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val outFile = File(dir, "CoolTech_${safeName}.pdf")

        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas

        val accentColor = parseAccentColor(settings.pdfAccentColorHex)
        val darkText = Color.parseColor("#172B4D")
        val mutedText = Color.parseColor("#68778A")
        val lightBg = Color.parseColor("#EAF3FC")
        val borderColor = Color.parseColor("#D8E2EE")

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val invoice = invoiceWithItems.invoice
        val currency = settings.currencySymbol.ifBlank { "Rs." }

        // Top accent bar
        paint.color = accentColor
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 8f, paint)

        var y = 32f

        // Logo / Brand Mark
        var textStartX = MARGIN
        if (settings.pdfShowLogo) {
            val customLogo = loadLogoBitmap(context, settings.logoUri)
            if (customLogo != null) {
                val dest = RectF(MARGIN, y, MARGIN + 52f, y + 52f)
                canvas.drawBitmap(customLogo, null, dest, paint)
                customLogo.recycle()
            } else {
                drawCoolTechVectorLogo(canvas, MARGIN, y, 52f, accentColor)
            }
            textStartX = MARGIN + 64f
        }

        // Business Name
        paint.color = darkText
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.textSize = 22f
        canvas.drawText(settings.businessName.ifBlank { "Cool Tech" }, textStartX, y + 24f, paint)

        if (settings.pdfShowTagline && settings.tagline.isNotBlank()) {
            paint.color = mutedText
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            paint.textSize = 10.5f
            canvas.drawText(settings.tagline, textStartX, y + 40f, paint)
        }

        // Right-aligned INVOICE badge
        paint.color = accentColor
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.textSize = 20f
        paint.textAlign = Paint.Align.RIGHT
        canvas.drawText("INVOICE", PAGE_WIDTH - MARGIN, y + 22f, paint)

        paint.color = darkText
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.textSize = 11f
        canvas.drawText(invoice.invoiceNumber, PAGE_WIDTH - MARGIN, y + 38f, paint)

        paint.color = mutedText
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        paint.textSize = 9.5f
        canvas.drawText("Date: ${Formatters.formatDate(invoice.invoiceDate)}", PAGE_WIDTH - MARGIN, y + 52f, paint)
        paint.textAlign = Paint.Align.LEFT

        y += 68f

        // Business Contact Line
        val contactParts = buildList {
            if (settings.pdfShowPhone && settings.phone.isNotBlank()) add("Phone: ${settings.phone}")
            if (settings.pdfShowPhone && settings.whatsapp.isNotBlank() && settings.whatsapp != settings.phone) {
                add("WhatsApp: ${settings.whatsapp}")
            }
            if (settings.pdfShowAddress && settings.address.isNotBlank()) add(settings.address)
        }
        if (contactParts.isNotEmpty()) {
            paint.color = mutedText
            paint.textSize = 9.5f
            paint.typeface = Typeface.DEFAULT
            canvas.drawText(contactParts.joinToString("  •  ").take(95), MARGIN, y, paint)
            y += 14f
        }

        // Divider
        paint.color = borderColor
        paint.strokeWidth = 1f
        canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, paint)
        y += 18f

        // Bill To Box + Payment Status Pill
        val boxRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 74f)
        paint.color = Color.parseColor("#F7F9FC")
        paint.style = Paint.Style.FILL
        canvas.drawRoundRect(boxRect, 8f, 8f, paint)
        paint.color = borderColor
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1f
        canvas.drawRoundRect(boxRect, 8f, 8f, paint)
        paint.style = Paint.Style.FILL

        paint.color = accentColor
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.textSize = 9.5f
        canvas.drawText("BILL TO", MARGIN + 14f, y + 18f, paint)

        paint.color = darkText
        paint.textSize = 13f
        canvas.drawText(invoice.customerName.ifBlank { "Walk-in Customer" }, MARGIN + 14f, y + 36f, paint)

        paint.color = mutedText
        paint.typeface = Typeface.DEFAULT
        paint.textSize = 10f
        if (invoice.customerPhone.isNotBlank()) {
            canvas.drawText("Phone: ${invoice.customerPhone}", MARGIN + 14f, y + 51f, paint)
        }
        if (invoice.customerAddress.isNotBlank()) {
            canvas.drawText(invoice.customerAddress.take(65), MARGIN + 14f, y + 65f, paint)
        }

        // Payment Status Badge inside Bill To box (right side)
        val status = PaymentStatus.fromString(invoice.paymentStatus)
        val (badgeBg, badgeFg) = when (status) {
            PaymentStatus.PAID -> Color.parseColor("#E6F4EA") to Color.parseColor("#1B873F")
            PaymentStatus.PARTIALLY_PAID -> Color.parseColor("#FFF4E0") to Color.parseColor("#B26A00")
            PaymentStatus.UNPAID -> Color.parseColor("#FDEAEA") to Color.parseColor("#C62828")
        }
        val badgeText = status.displayName.uppercase()
        paint.textSize = 9.5f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        val badgeW = paint.measureText(badgeText) + 24f
        val badgeRect = RectF(PAGE_WIDTH - MARGIN - 14f - badgeW, y + 16f, PAGE_WIDTH - MARGIN - 14f, y + 38f)
        paint.color = badgeBg
        canvas.drawRoundRect(badgeRect, 11f, 11f, paint)
        paint.color = badgeFg
        paint.textAlign = Paint.Align.CENTER
        canvas.drawText(badgeText, badgeRect.centerX(), badgeRect.centerY() + 3.5f, paint)
        paint.textAlign = Paint.Align.LEFT

        y += 94f

        // Table Header
        val colDesc = MARGIN + 10f
        val colQty = 345f
        val colPrice = 445f
        val colTotal = PAGE_WIDTH - MARGIN - 10f

        paint.color = accentColor
        canvas.drawRoundRect(RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 26f), 5f, 5f, paint)
        paint.color = Color.WHITE
        paint.textSize = 10f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("Service / Description", colDesc, y + 16.5f, paint)
        paint.textAlign = Paint.Align.RIGHT
        canvas.drawText("Qty", colQty, y + 16.5f, paint)
        canvas.drawText("Unit Price", colPrice, y + 16.5f, paint)
        canvas.drawText("Total", colTotal, y + 16.5f, paint)
        paint.textAlign = Paint.Align.LEFT
        y += 30f

        // Line Items
        val maxYBeforeSummary = 570f
        if (invoiceWithItems.items.isEmpty()) {
            paint.color = mutedText
            paint.typeface = Typeface.DEFAULT
            paint.textSize = 10f
            canvas.drawText("No itemized services listed.", colDesc, y + 16f, paint)
            y += 28f
        } else {
            invoiceWithItems.items.forEachIndexed { idx, item ->
                if (y > maxYBeforeSummary) return@forEachIndexed
                if (idx % 2 == 1) {
                    paint.color = Color.parseColor("#F7F9FC")
                    canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 24f, paint)
                }
                paint.color = darkText
                paint.typeface = Typeface.DEFAULT
                paint.textSize = 10f
                canvas.drawText(item.description.take(44), colDesc, y + 16f, paint)
                paint.textAlign = Paint.Align.RIGHT
                canvas.drawText(Formatters.formatEditableNumber(item.quantity), colQty, y + 16f, paint)
                canvas.drawText(Formatters.formatCurrency(item.unitPrice, currency), colPrice, y + 16f, paint)
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                canvas.drawText(Formatters.formatCurrency(item.lineTotal, currency), colTotal, y + 16f, paint)
                paint.textAlign = Paint.Align.LEFT
                y += 24f
                paint.color = Color.parseColor("#EDF1F5")
                canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, paint)
            }
        }

        y = maxOf(y + 18f, 440f)

        // Totals Summary Box (right aligned)
        val summaryX = 315f
        val summaryRight = PAGE_WIDTH - MARGIN

        fun drawSummaryRow(label: String, value: String, isMuted: Boolean = false, colorOverride: Int? = null) {
            paint.color = if (isMuted) mutedText else darkText
            paint.typeface = Typeface.DEFAULT
            paint.textSize = 10.5f
            canvas.drawText(label, summaryX + 10f, y, paint)
            paint.textAlign = Paint.Align.RIGHT
            paint.color = colorOverride ?: darkText
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            canvas.drawText(value, summaryRight - 10f, y, paint)
            paint.textAlign = Paint.Align.LEFT
            y += 19f
        }

        drawSummaryRow("Subtotal", Formatters.formatCurrency(invoice.subtotal, currency), isMuted = true)
        if (invoice.labourCharges > 0.0) {
            drawSummaryRow("Labour Charges", Formatters.formatCurrency(invoice.labourCharges, currency), isMuted = true)
        }
        if (invoice.partsCharges > 0.0) {
            drawSummaryRow("Spare Parts / Materials", Formatters.formatCurrency(invoice.partsCharges, currency), isMuted = true)
        }
        if (invoice.additionalCharges > 0.0) {
            drawSummaryRow("Additional Charges", Formatters.formatCurrency(invoice.additionalCharges, currency), isMuted = true)
        }
        if (invoice.discount > 0.0) {
            drawSummaryRow("Discount", "- ${Formatters.formatCurrency(invoice.discount, currency)}", isMuted = true, colorOverride = Color.parseColor("#1B873F"))
        }

        // Grand Total Highlight Band
        val grandRect = RectF(summaryX, y - 6f, summaryRight, y + 26f)
        paint.color = lightBg
        canvas.drawRoundRect(grandRect, 6f, 6f, paint)
        paint.color = accentColor
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.textSize = 12.5f
        canvas.drawText("Grand Total", summaryX + 10f, y + 14f, paint)
        paint.textAlign = Paint.Align.RIGHT
        canvas.drawText(Formatters.formatCurrency(invoice.grandTotal, currency), summaryRight - 10f, y + 14f, paint)
        paint.textAlign = Paint.Align.LEFT
        y += 42f

        drawSummaryRow(
            "Amount Received",
            Formatters.formatCurrency(invoice.amountReceived, currency),
            isMuted = true,
            colorOverride = Color.parseColor("#1B873F")
        )
        drawSummaryRow(
            "Remaining Balance",
            Formatters.formatCurrency(invoice.remainingBalance, currency),
            isMuted = false,
            colorOverride = if (invoice.remainingBalance > 0.009) Color.parseColor("#C62828") else Color.parseColor("#1B873F")
        )

        // Notes on left side if present
        if (invoice.notes.isNotBlank()) {
            val noteY = 665f
            paint.color = darkText
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            paint.textSize = 10f
            canvas.drawText("Notes:", MARGIN, noteY, paint)
            paint.color = mutedText
            paint.typeface = Typeface.DEFAULT
            paint.textSize = 9.5f
            canvas.drawText(invoice.notes.take(80), MARGIN, noteY + 14f, paint)
        }

        // Footer
        val footerY = PAGE_HEIGHT - 54f
        paint.color = borderColor
        canvas.drawLine(MARGIN, footerY - 14f, PAGE_WIDTH - MARGIN, footerY - 14f, paint)
        paint.color = accentColor
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.textSize = 10.5f
        paint.textAlign = Paint.Align.CENTER
        canvas.drawText(
            settings.invoiceFooter.ifBlank { "Thank you for choosing ${settings.businessName.ifBlank { "Cool Tech" }}!" },
            PAGE_WIDTH / 2f,
            footerY + 4f,
            paint
        )
        paint.color = mutedText
        paint.typeface = Typeface.DEFAULT
        paint.textSize = 8.5f
        canvas.drawText(
            "Generated by ${settings.businessName.ifBlank { "Cool Tech" }} Business Manager • Currency: ${settings.currencyCode}",
            PAGE_WIDTH / 2f,
            footerY + 18f,
            paint
        )
        paint.textAlign = Paint.Align.LEFT

        document.finishPage(page)
        FileOutputStream(outFile).use { document.writeTo(it) }
        document.close()
        return outFile
    }

    private fun drawCoolTechVectorLogo(canvas: Canvas, left: Float, top: Float, size: Float, accentColor: Int) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        // Rounded tinted badge
        paint.color = Color.parseColor("#EAF3FC")
        canvas.drawRoundRect(RectF(left, top, left + size, top + size), size * 0.22f, size * 0.22f, paint)

        val scale = size / 108f
        canvas.save()
        canvas.translate(left, top)
        canvas.scale(scale, scale)

        // Roof
        paint.color = accentColor
        paint.style = Paint.Style.FILL
        val roof = Path().apply {
            moveTo(54f, 18f)
            lineTo(18f, 48f)
            lineTo(25f, 55f)
            lineTo(54f, 30f)
            lineTo(83f, 55f)
            lineTo(90f, 48f)
            close()
        }
        canvas.drawPath(roof, paint)

        // Walls
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 7f
        paint.strokeJoin = Paint.Join.ROUND
        val walls = Path().apply {
            moveTo(31f, 49f)
            lineTo(31f, 84f)
            lineTo(77f, 84f)
            lineTo(77f, 49f)
        }
        canvas.drawPath(walls, paint)

        // Snowflake inside house
        paint.strokeWidth = 4.2f
        paint.strokeCap = Paint.Cap.ROUND
        canvas.drawLine(54f, 45f, 54f, 73f, paint)
        canvas.drawLine(42f, 52f, 66f, 66f, paint)
        canvas.drawLine(66f, 52f, 42f, 66f, paint)
        paint.style = Paint.Style.FILL
        canvas.drawCircle(54f, 59f, 4.2f, paint)
        canvas.restore()
    }

    private fun loadLogoBitmap(context: Context, uriString: String): Bitmap? {
        if (uriString.isBlank()) return null
        return try {
            val uri = Uri.parse(uriString)
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            }
        } catch (_: Exception) {
            null
        }
    }

    fun parseAccentColor(hex: String): Int {
        return try {
            Color.parseColor(hex)
        } catch (_: Exception) {
            Color.parseColor("#1565C0")
        }
    }

    fun renderPdfPageToBitmap(file: File, pageIndex: Int = 0, scale: Int = 2): Bitmap? {
        return try {
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    if (pageIndex >= renderer.pageCount) return null
                    renderer.openPage(pageIndex).use { page ->
                        val bitmap = Bitmap.createBitmap(
                            page.width * scale,
                            page.height * scale,
                            Bitmap.Config.ARGB_8888
                        )
                        bitmap.eraseColor(Color.WHITE)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bitmap
                    }
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    fun sharePdf(context: Context, pdfFile: File, title: String = "Share PDF") {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, pdfFile.nameWithoutExtension)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, title))
    }

    fun printPdf(context: Context, pdfFile: File, jobName: String) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder(pdfFile.name)
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                try {
                    FileInputStream(pdfFile).use { input ->
                        FileOutputStream(destination.fileDescriptor).use { output ->
                            input.copyTo(output)
                        }
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.message)
                }
            }
        }
        printManager.print(jobName, adapter, PrintAttributes.Builder().build())
    }
}
