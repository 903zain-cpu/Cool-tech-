package com.example.utilities

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object Formatters {
    private val currencyFormat = DecimalFormat("#,##0.##", DecimalFormatSymbols(Locale.US))
    private val wholeCurrencyFormat = DecimalFormat("#,##0", DecimalFormatSymbols(Locale.US))
    private val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale.US)
    private val shortDateFormat = SimpleDateFormat("dd MMM", Locale.US)
    private val monthYearFormat = SimpleDateFormat("MMMM yyyy", Locale.US)
    private val dateTimeFormat = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US)
    private val fileTimestampFormat = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US)

    fun formatCurrency(amount: Double, symbol: String = "Rs."): String {
        val safe = if (amount.isNaN() || amount.isInfinite()) 0.0 else amount
        val sign = if (safe < -0.004) "-" else ""
        val absVal = abs(safe)
        val formatted = if (absVal % 1.0 < 0.005) {
            wholeCurrencyFormat.format(absVal)
        } else {
            currencyFormat.format(absVal)
        }
        return "$sign$symbol $formatted"
    }

    fun formatCompactNumber(amount: Double): String {
        val safe = if (amount.isNaN() || amount.isInfinite()) 0.0 else amount
        val absVal = abs(safe)
        val sign = if (safe < 0) "-" else ""
        return when {
            absVal >= 1_000_000 -> "${sign}${String.format(Locale.US, "%.1fM", absVal / 1_000_000)}"
            absVal >= 1_000 -> "${sign}${String.format(Locale.US, "%.0fk", absVal / 1_000)}"
            else -> "${sign}${wholeCurrencyFormat.format(absVal)}"
        }
    }

    fun formatDate(millis: Long): String = synchronized(dateFormat) {
        dateFormat.format(Date(millis))
    }

    fun formatShortDate(millis: Long): String = synchronized(shortDateFormat) {
        shortDateFormat.format(Date(millis))
    }

    fun formatMonthYear(millis: Long): String = synchronized(monthYearFormat) {
        monthYearFormat.format(Date(millis))
    }

    fun formatDateTime(millis: Long): String = synchronized(dateTimeFormat) {
        dateTimeFormat.format(Date(millis))
    }

    fun formatFileTimestamp(millis: Long = System.currentTimeMillis()): String =
        synchronized(fileTimestampFormat) {
            fileTimestampFormat.format(Date(millis))
        }

    fun parseNonNegativeDouble(text: String): Double {
        return text.trim().replace(",", "").toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    }

    fun formatEditableNumber(value: Double): String {
        if (value == 0.0) return "0"
        return if (value % 1.0 == 0.0) value.toLong().toString() else String.format(Locale.US, "%.2f", value)
    }

    fun formatDocNumber(prefix: String, number: Int): String {
        val safePrefix = prefix.ifBlank { "DOC-" }
        return "$safePrefix${number.toString().padStart(3, '0')}"
    }

    fun escapeCsv(value: String?): String {
        val raw = value.orEmpty()
        return if (raw.contains(",") || raw.contains("\"") || raw.contains("\n") || raw.contains("\r")) {
            "\"${raw.replace("\"", "\"\"")}\""
        } else {
            raw
        }
    }
}
