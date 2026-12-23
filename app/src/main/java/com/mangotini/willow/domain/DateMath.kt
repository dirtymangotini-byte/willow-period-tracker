package com.mangotini.willow.domain

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

/** Date helpers that do not depend on Android. All week grids start on Monday. */
object DateMath {

    const val GRID_CELLS = 42

    private val shortDate = DateTimeFormatter.ofPattern("EEE d MMM", Locale.UK)
    private val longDate = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.UK)
    private val fullDate = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.UK)
    private val shortDateWithYear = DateTimeFormatter.ofPattern("EEE d MMM yyyy", Locale.UK)
    private val monthYear = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.UK)
    private val monthShort = DateTimeFormatter.ofPattern("MMM", Locale.UK)
    private val dayMonth = DateTimeFormatter.ofPattern("d MMM", Locale.UK)

    val weekdays: List<String> = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

    /** Monday-first weekday initials for column headers. */
    val weekdayInitials: List<String> = listOf(
        DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY,
        DayOfWeek.FRIDAY, DayOfWeek.SATURDAY, DayOfWeek.SUNDAY
    ).map { it.getDisplayName(java.time.format.TextStyle.NARROW, Locale.UK) }

    /**
     * A month laid out in [GRID_CELLS] cells (6 rows of 7, Monday first). Cells outside the
     * month are null, which keeps every month the same height in the calendar.
     */
    fun monthGrid(month: YearMonth): List<LocalDate?> {
        val first = month.atDay(1)
        val leading = first.dayOfWeek.value - DayOfWeek.MONDAY.value
        val days = month.lengthOfMonth()
        val cells = MutableList<LocalDate?>(GRID_CELLS) { null }
        for (day in 1..days) {
            cells[leading + day - 1] = month.atDay(day)
        }
        return cells
    }

    fun daysBetween(from: LocalDate, to: LocalDate): Long = ChronoUnit.DAYS.between(from, to)

    fun plusDays(date: LocalDate, days: Long): LocalDate = date.plusDays(days)

    fun formatShort(date: LocalDate): String = date.format(shortDate)

    fun formatLong(date: LocalDate): String = date.format(longDate)

    fun formatFull(date: LocalDate): String = date.format(fullDate)

    fun formatShortWithYear(date: LocalDate): String = date.format(shortDateWithYear)

    fun formatMonthYear(month: YearMonth): String = month.format(monthYear)

    fun formatMonthShort(month: YearMonth): String = month.format(monthShort)

    /** "3 Oct" – a compact day and month label. */
    fun formatDayMonth(date: LocalDate): String = date.format(dayMonth)

    fun formatWeekdayNarrow(day: DayOfWeek): String = day.getDisplayName(java.time.format.TextStyle.NARROW, Locale.UK)

    /** "Today", "Yesterday", "Tomorrow", "Wed 6 Jan" or "Wed 6 Jan 2025" for another year. */
    fun formatRelative(date: LocalDate, today: LocalDate): String = when (date) {
        today -> "Today"
        today.minusDays(1) -> "Yesterday"
        today.plusDays(1) -> "Tomorrow"
        else -> if (date.year == today.year) formatShort(date) else formatShortWithYear(date)
    }

    /** "in 5 days", "tomorrow", "today", "5 days late", "1 day late". */
    fun formatCountdown(days: Long): String = when {
        days > 1 -> "in $days days"
        days == 1L -> "tomorrow"
        days == 0L -> "today"
        days == -1L -> "1 day late"
        else -> "${-days} days late"
    }

    /** "5 days" or "1 day". */
    fun formatDays(days: Int): String = if (days == 1) "1 day" else "$days days"

    fun formatRange(start: LocalDate, endInclusive: LocalDate): String =
        if (start == endInclusive) formatShort(start) else "${formatShort(start)} – ${formatShort(endInclusive)}"

    fun formatTime(minutesOfDay: Int): String {
        val time = LocalTime.of((minutesOfDay / 60).coerceIn(0, 23), (minutesOfDay % 60).coerceIn(0, 59))
        return String.format(Locale.UK, "%02d:%02d", time.hour, time.minute)
    }

    /** Converts epoch-day millis at UTC midnight (as used by date pickers) to [LocalDate]. */
    fun fromUtcMillis(millis: Long): LocalDate =
        Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()

    /** Converts a date to epoch-day millis at UTC midnight. */
    fun toUtcMillis(date: LocalDate): Long =
        date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

    fun toEpochDay(date: LocalDate): Long = date.toEpochDay()

    fun fromEpochDay(epochDay: Long): LocalDate = LocalDate.ofEpochDay(epochDay)
}
