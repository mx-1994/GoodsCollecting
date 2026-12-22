package com.goodscollecting.app.model

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

/**
 * Date-only utilities (YYYY-MM-DD). No hours/minutes/seconds anywhere in the domain.
 */
object DateUtils {
    private val ISO_DATE: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    fun todayIso(): String = LocalDate.now().format(ISO_DATE)

    fun isValidIsoDate(value: String): Boolean = try {
        LocalDate.parse(value, ISO_DATE)
        true
    } catch (_: Exception) {
        false
    }

    fun parseOrToday(value: String?): LocalDate = try {
        if (value.isNullOrBlank()) LocalDate.now() else LocalDate.parse(value, ISO_DATE)
    } catch (_: Exception) {
        LocalDate.now()
    }

    fun daysInclusive(startIso: String, endIso: String): Long {
        val start = parseOrToday(startIso)
        val end = parseOrToday(endIso)
        val diff = ChronoUnit.DAYS.between(start, end)
        return (diff + 1L).coerceAtLeast(1L)
    }

    /**
     * Material 3 DatePicker uses UTC midnight epoch milliseconds for calendar dates.
     */
    fun utcMillisToIsoDate(utcMillis: Long): String =
        Instant.ofEpochMilli(utcMillis)
            .atZone(ZoneOffset.UTC)
            .toLocalDate()
            .format(ISO_DATE)

    fun isoDateToUtcMillis(isoDate: String): Long =
        parseOrToday(isoDate)
            .atStartOfDay(ZoneOffset.UTC)
            .toInstant()
            .toEpochMilli()
}
