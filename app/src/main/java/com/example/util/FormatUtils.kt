package com.example.util

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.abs

/**
 * Pure API-24+ calendar date value representing a Gregorian day without timezone drift.
 */
data class KoraDate(
    val year: Int,
    val month: Int, // 1..12
    val day: Int    // 1..31
) : Comparable<KoraDate> {
    override fun compareTo(other: KoraDate): Int {
        if (year != other.year) return year.compareTo(other.year)
        if (month != other.month) return month.compareTo(other.month)
        return day.compareTo(other.day)
    }

    fun toEpochDay(): Long = ymdToEpochDay(year, month, day)

    fun plusDays(days: Int): KoraDate = fromEpochDay(toEpochDay() + days)

    fun plusMonths(months: Int): KoraDate {
        val totalMonths = (year * 12 + (month - 1)) + months
        val newYear = Math.floorDiv(totalMonths, 12)
        val newMonth = Math.floorMod(totalMonths, 12) + 1
        val maxDay = daysInMonth(newYear, newMonth)
        return KoraDate(newYear, newMonth, day.coerceAtMost(maxDay))
    }

    fun plusYears(years: Int): KoraDate {
        val newYear = year + years
        val maxDay = daysInMonth(newYear, month)
        return KoraDate(newYear, month, day.coerceAtMost(maxDay))
    }

    fun formatShortFr(): String = "%02d %s %d".format(day, MONTH_SHORT_FR[month - 1], year)

    fun formatDayMonthFr(): String = "%02d %s".format(day, MONTH_SHORT_FR[month - 1])

    fun formatMonthYearFr(): String = "${MONTH_FULL_FR[month - 1]} $year"

    fun formatIso(): String = "%04d-%02d-%02d".format(year, month, day)

    companion object {
        val MONTH_FULL_FR = listOf(
            "Janvier", "Février", "Mars", "Avril", "Mai", "Juin",
            "Juillet", "Août", "Septembre", "Octobre", "Novembre", "Décembre"
        )
        val MONTH_SHORT_FR = listOf(
            "Jan", "Fév", "Mar", "Avr", "Mai", "Juin",
            "Juil", "Août", "Sep", "Oct", "Nov", "Déc"
        )

        fun today(): KoraDate {
            val cal = Calendar.getInstance()
            return KoraDate(
                year = cal.get(Calendar.YEAR),
                month = cal.get(Calendar.MONTH) + 1,
                day = cal.get(Calendar.DAY_OF_MONTH)
            )
        }

        fun fromEpochDay(epochDay: Long): KoraDate {
            // Howard Hinnant civil_from_days algorithm (exact, API 24+ safe)
            val z = epochDay + 719468L
            val era = (if (z >= 0) z else z - 146096L) / 146097L
            val doe = (z - era * 146097L).toInt()
            val yoe = (doe - doe / 1460 + doe / 36524 - doe / 146096) / 365
            val y = yoe + era * 400L
            val doy = doe - (365 * yoe + yoe / 4 - yoe / 100)
            val mp = (5 * doy + 2) / 153
            val d = doy - (153 * mp + 2) / 5 + 1
            val m = mp + (if (mp < 10) 3 else -9)
            val finalYear = (y + if (m <= 2) 1 else 0).toInt()
            return KoraDate(finalYear, m, d)
        }

        fun fromUtcMillis(millis: Long): KoraDate {
            val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
            cal.timeInMillis = millis
            return KoraDate(
                year = cal.get(Calendar.YEAR),
                month = cal.get(Calendar.MONTH) + 1,
                day = cal.get(Calendar.DAY_OF_MONTH)
            )
        }

        fun toUtcMillis(date: KoraDate): Long {
            val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
            cal.clear()
            cal.set(date.year, date.month - 1, date.day, 0, 0, 0)
            return cal.timeInMillis
        }

        fun ymdToEpochDay(year: Int, month: Int, day: Int): Long {
            val y = (year - if (month <= 2) 1 else 0).toLong()
            val era = (if (y >= 0) y else y - 399L) / 400L
            val yoe = (y - era * 400L).toInt()
            val m = month
            val doy = (153 * (m + if (m > 2) -3 else 9) + 2) / 5 + day - 1
            val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
            return era * 146097L + doe.toLong() - 719468L
        }

        fun daysInMonth(year: Int, month: Int): Int = when (month) {
            1, 3, 5, 7, 8, 10, 12 -> 31
            4, 6, 9, 11 -> 30
            2 -> if ((year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)) 29 else 28
            else -> 30
        }
    }
}

object XofFormatter {
    fun format(amount: Long, showSign: Boolean = false, includeCurrency: Boolean = true): String {
        val sign = when {
            amount < 0 -> "-"
            showSign && amount > 0 -> "+"
            else -> ""
        }
        val digits = abs(amount).toString()
        val grouped = buildString {
            val len = digits.length
            for (i in digits.indices) {
                append(digits[i])
                val remaining = len - 1 - i
                if (remaining > 0 && remaining % 3 == 0) {
                    append('\u202F') // narrow non-breaking space
                }
            }
        }
        return if (includeCurrency) "$sign$grouped FCFA" else "$sign$grouped"
    }

    fun formatOrMask(
        amount: Long,
        hideBalances: Boolean,
        showSign: Boolean = false,
        includeCurrency: Boolean = true
    ): String {
        if (hideBalances) {
            return if (includeCurrency) "•••••• FCFA" else "••••••"
        }
        return format(amount = amount, showSign = showSign, includeCurrency = includeCurrency)
    }

    fun formatCompactOrMask(amount: Long, hideBalances: Boolean, suffix: String = ""): String {
        if (hideBalances) return "••••"
        return formatCompact(amount) + suffix
    }

    fun formatCompact(amount: Long): String {
        val absVal = abs(amount)
        val sign = if (amount < 0) "-" else ""
        return when {
            absVal >= 1_000_000_000L -> "${sign}${formatOneDecimal(absVal / 1_000_000_000.0)}Md"
            absVal >= 1_000_000L -> "${sign}${formatOneDecimal(absVal / 1_000_000.0)}M"
            absVal >= 1_000L -> "${sign}${formatOneDecimal(absVal / 1_000.0)}k"
            else -> "$sign$absVal"
        }
    }

    private fun formatOneDecimal(value: Double): String {
        val rounded = kotlin.math.round(value * 10.0) / 10.0
        return if (rounded % 1.0 == 0.0) {
            rounded.toLong().toString()
        } else {
            String.format(java.util.Locale.FRANCE, "%.1f", rounded)
        }
    }
}
