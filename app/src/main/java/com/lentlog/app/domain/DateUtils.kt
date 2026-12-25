package com.lentlog.app.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

object DateUtils {
    private val shortDateFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)
    private val compactDateFormatter = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)
    private val isoDateFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    fun todayEpochDay(today: LocalDate = LocalDate.now()): Long = today.toEpochDay()

    fun formatEpochDay(epochDay: Long, currentYear: Int = LocalDate.now().year): String {
        val date = LocalDate.ofEpochDay(epochDay)
        return if (date.year == currentYear) {
            date.format(compactDateFormatter)
        } else {
            date.format(shortDateFormatter)
        }
    }

    fun formatEpochDayFull(epochDay: Long): String {
        return LocalDate.ofEpochDay(epochDay).format(shortDateFormatter)
    }

    fun toIsoString(epochDay: Long): String {
        return LocalDate.ofEpochDay(epochDay).format(isoDateFormatter)
    }

    fun parseIsoToEpochDay(raw: String): Long? {
        return try {
            LocalDate.parse(raw.trim(), isoDateFormatter).toEpochDay()
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Converts epoch day to UTC start-of-day millis as expected by Material 3 DatePicker.
     */
    fun epochDayToPickerMillis(epochDay: Long): Long {
        return LocalDate.ofEpochDay(epochDay)
            .atStartOfDay(ZoneOffset.UTC)
            .toInstant()
            .toEpochMilli()
    }

    /**
     * Converts Material 3 DatePicker UTC millis back to local calendar epoch day.
     */
    fun pickerMillisToEpochDay(millis: Long): Long {
        return Instant.ofEpochMilli(millis)
            .atZone(ZoneOffset.UTC)
            .toLocalDate()
            .toEpochDay()
    }

    fun formatRelativeDue(dueDateEpochDay: Long, todayEpochDay: Long): String {
        val daysDelta = ChronoUnit.DAYS.between(
            LocalDate.ofEpochDay(todayEpochDay),
            LocalDate.ofEpochDay(dueDateEpochDay)
        )
        return when {
            daysDelta < -1L -> "${-daysDelta} days overdue"
            daysDelta == -1L -> "1 day overdue"
            daysDelta == 0L -> "Due today"
            daysDelta == 1L -> "Due tomorrow"
            daysDelta <= 14L -> "Due in $daysDelta days"
            else -> "Due ${formatEpochDay(dueDateEpochDay)}"
        }
    }
}

enum class DueDatePreset(val label: String) {
    PLUS_7_DAYS("+7d"),
    PLUS_15_DAYS("+15d"),
    PLUS_30_DAYS("+30d"),
    PLUS_1_MONTH("+1 month");

    /** Computes the resulting epoch day relative to [baseEpochDay] (handles month-end & leap years). */
    fun applyTo(baseEpochDay: Long): Long {
        val base = LocalDate.ofEpochDay(baseEpochDay)
        return when (this) {
            PLUS_7_DAYS -> base.plusDays(7).toEpochDay()
            PLUS_15_DAYS -> base.plusDays(15).toEpochDay()
            PLUS_30_DAYS -> base.plusDays(30).toEpochDay()
            PLUS_1_MONTH -> base.plusMonths(1).toEpochDay()
        }
    }
}
