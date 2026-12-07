package org.umn.utsmap.util

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object DateTimeUtils {
    private val idLocale: Locale = Locale.forLanguageTag("id-ID")
    private val shortDateFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", idLocale)
    private val monthYearFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", idLocale)
    private val shortMonthYearFormatter = DateTimeFormatter.ofPattern("MMM yyyy", idLocale)
    private val shortMonthFormatter = DateTimeFormatter.ofPattern("MMM", idLocale)
    private val timestampFormatter = DateTimeFormatter.ofPattern("d MMM yyyy · HH:mm", idLocale)
    private val invoiceYearMonthFormatter = DateTimeFormatter.ofPattern("yyyyMM")

    fun today(): LocalDate = LocalDate.now()

    fun formatShortDate(date: LocalDate): String = date.format(shortDateFormatter)

    fun formatMonthYear(date: LocalDate): String = date.format(monthYearFormatter)

    fun formatShortMonthYear(date: LocalDate): String = date.format(shortMonthYearFormatter)

    fun formatShortMonth(date: LocalDate): String = date.format(shortMonthFormatter)

    fun formatCurrentTimestamp(): String = LocalDateTime.now().format(timestampFormatter)

    fun formatInvoiceYearMonth(date: LocalDate = LocalDate.now()): String = date.format(invoiceYearMonthFormatter)

    fun parseIsoDateOrToday(isoDate: String?): LocalDate {
        if (isoDate.isNullOrBlank()) return LocalDate.now()
        return runCatching { LocalDate.parse(isoDate) }.getOrElse { LocalDate.now() }
    }

    fun millisToLocalDate(millis: Long): LocalDate {
        return Instant.ofEpochMilli(millis)
            .atZone(ZoneId.of("UTC"))
            .toLocalDate()
    }

    fun localDateToUtcMillis(date: LocalDate): Long {
        return date.atStartOfDay(ZoneId.of("UTC")).toInstant().toEpochMilli()
    }
}
