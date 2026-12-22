package com.example.util

import com.google.firebase.Timestamp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object Formatters {
    private val indianLocale = Locale("en", "IN")
    private val monthsShort = arrayOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    )

    private fun newInrFormatter(): NumberFormat =
        NumberFormat.getNumberInstance(indianLocale).apply {
            maximumFractionDigits = 2
            minimumFractionDigits = 0
        }

    fun formatINR(value: Double): String {
        val formatter = newInrFormatter()
        return if (value < 0) {
            "-₹${formatter.format(kotlin.math.abs(value))}"
        } else {
            "₹${formatter.format(value)}"
        }
    }

    fun formatCompactINR(value: Double): String {
        return when {
            value >= 100_000 -> "${"%.1f".format(value / 100_000.0).removeSuffix(".0")}L"
            value >= 1_000 -> "${(value / 1_000.0).toInt()}k"
            else -> value.toInt().toString()
        }
    }

    fun parseDate(dateStr: String?, fallbackTimestamp: Timestamp? = null): Date? {
        if (!dateStr.isNullOrBlank()) {
            val trimmed = dateStr.trim()
            val match = Regex("^(\\d{4})-(\\d{2})-(\\d{2})$").find(trimmed)
            if (match != null) {
                val (y, m, d) = match.destructured
                val cal = Calendar.getInstance()
                cal.clear()
                cal.set(y.toInt(), m.toInt() - 1, d.toInt())
                return cal.time
            }
            try {
                return SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(trimmed)
            } catch (_: Exception) {
                // Fall back to timestamp below
            }
        }
        return fallbackTimestamp?.toDate()
    }

    fun formatDate(dateStr: String?, fallbackTimestamp: Timestamp? = null): String {
        val date = parseDate(dateStr, fallbackTimestamp) ?: return "—"
        val cal = Calendar.getInstance().apply { time = date }
        val day = cal.get(Calendar.DAY_OF_MONTH).toString().padStart(2, '0')
        val month = monthsShort[cal.get(Calendar.MONTH)]
        val year = cal.get(Calendar.YEAR)
        return "$day-$month-$year"
    }

    fun todayInputDate(): String {
        val cal = Calendar.getInstance()
        val y = cal.get(Calendar.YEAR)
        val m = (cal.get(Calendar.MONTH) + 1).toString().padStart(2, '0')
        val d = cal.get(Calendar.DAY_OF_MONTH).toString().padStart(2, '0')
        return "$y-$m-$d"
    }

    fun dateFromMillis(millis: Long): String {
        val cal = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = millis
        }
        val y = cal.get(Calendar.YEAR)
        val m = (cal.get(Calendar.MONTH) + 1).toString().padStart(2, '0')
        val d = cal.get(Calendar.DAY_OF_MONTH).toString().padStart(2, '0')
        return "$y-$m-$d"
    }

    fun toMonthKey(dateStr: String?, fallbackTimestamp: Timestamp? = null): String? {
        val date = parseDate(dateStr, fallbackTimestamp) ?: return null
        val cal = Calendar.getInstance().apply { time = date }
        val y = cal.get(Calendar.YEAR)
        val m = (cal.get(Calendar.MONTH) + 1).toString().padStart(2, '0')
        return "$y-$m"
    }

    fun formatMonthLabel(monthKey: String): String {
        val match = Regex("^(\\d{4})-(\\d{2})$").find(monthKey) ?: return monthKey
        val (y, m) = match.destructured
        val monthIndex = m.toInt() - 1
        if (monthIndex !in monthsShort.indices) return monthKey
        return "${monthsShort[monthIndex]} ${y.takeLast(2)}"
    }

    fun formatAmountInput(value: Double): String {
        return if (value == 0.0) "" else if (value % 1.0 == 0.0) value.toLong().toString() else value.toString()
    }
}
