package com.mangotini.willow.domain

import com.mangotini.willow.R
import com.mangotini.willow.text.AppStrings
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

    /**
     * The locale for date and number text. The default locale is used so dates follow the
     * phone's language. The root or an empty locale falls back to UK English.
     */
    fun activeLocale(locale: Locale = Locale.getDefault()): Locale =
        if (locale.language.isNullOrEmpty()) Locale.UK else locale

    private fun formatter(pattern: String, locale: Locale): DateTimeFormatter =
        DateTimeFormatter.ofPattern(pattern, activeLocale(locale))

    /** Short weekday names, Monday first, in the current locale. */
    val weekdays: List<String>
        get() = listOf(
            DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY,
            DayOfWeek.FRIDAY, DayOfWeek.SATURDAY, DayOfWeek.SUNDAY
        ).map { it.getDisplayName(java.time.format.TextStyle.SHORT, activeLocale()) }

    /** Monday-first weekday initials for column headers, in the current locale. */
    val weekdayInitials: List<String>
        get() = listOf(
            DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY,
            DayOfWeek.FRIDAY, DayOfWeek.SATURDAY, DayOfWeek.SUNDAY
        ).map { it.getDisplayName(java.time.format.TextStyle.NARROW, activeLocale()) }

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

    fun formatShort(date: LocalDate, locale: Locale = Locale.getDefault()): String =
        date.format(formatter("EEE d MMM", locale))

    fun formatLong(date: LocalDate, locale: Locale = Locale.getDefault()): String =
        date.format(formatter("EEEE d MMMM", locale))

    fun formatFull(date: LocalDate, locale: Locale = Locale.getDefault()): String =
        date.format(formatter("d MMMM yyyy", locale))

    fun formatShortWithYear(date: LocalDate, locale: Locale = Locale.getDefault()): String =
        date.format(formatter("EEE d MMM yyyy", locale))

    fun formatMonthYear(month: YearMonth, locale: Locale = Locale.getDefault()): String =
        month.format(formatter("MMMM yyyy", locale))

    fun formatMonthShort(month: YearMonth, locale: Locale = Locale.getDefault()): String =
        month.format(formatter("MMM", locale))

    /** "3 Oct" – a compact day and month label. */
    fun formatDayMonth(date: LocalDate, locale: Locale = Locale.getDefault()): String =
        date.format(formatter("d MMM", locale))

    /** "October" – the month name alone, used in range sentences like "between 12 and 16 January". */
    fun formatMonthName(date: LocalDate, locale: Locale = Locale.getDefault()): String =
        date.format(formatter("MMMM", locale))

    fun formatWeekdayNarrow(day: DayOfWeek, locale: Locale = Locale.getDefault()): String =
        day.getDisplayName(java.time.format.TextStyle.NARROW, activeLocale(locale))

    /** Full weekday name in the current locale, used for screen-reader labels. */
    fun formatWeekdayFull(day: DayOfWeek, locale: Locale = Locale.getDefault()): String =
        day.getDisplayName(java.time.format.TextStyle.FULL, activeLocale(locale))

    /** "Today", "Yesterday", "Tomorrow", "Wed 6 Jan" or "Wed 6 Jan 2025" for another year. */
    fun formatRelative(date: LocalDate, today: LocalDate): String = when (date) {
        today -> AppStrings.get(R.string.datemath_today)
        today.minusDays(1) -> AppStrings.get(R.string.datemath_yesterday)
        today.plusDays(1) -> AppStrings.get(R.string.datemath_tomorrow)
        else -> if (date.year == today.year) formatShort(date) else formatShortWithYear(date)
    }

    /** "in 5 days", "tomorrow", "today", "5 days late", "1 day late". */
    fun formatCountdown(days: Long): String = when {
        days > 1 -> AppStrings.plural(R.plurals.datemath_in_days, days.toInt(), days)
        days == 1L -> AppStrings.get(R.string.datemath_tomorrow).lowercase(activeLocale())
        days == 0L -> AppStrings.get(R.string.datemath_today).lowercase(activeLocale())
        else -> AppStrings.plural(R.plurals.datemath_days_late, (-days).toInt(), -days)
    }

    /** "5 days" or "1 day". */
    fun formatDays(days: Int): String = AppStrings.plural(R.plurals.datemath_days, days, days)

    fun formatRange(start: LocalDate, endInclusive: LocalDate): String =
        if (start == endInclusive) {
            formatShort(start)
        } else {
            AppStrings.get(R.string.datemath_range, formatShort(start), formatShort(endInclusive))
        }

    fun formatTime(minutesOfDay: Int, locale: Locale = Locale.getDefault()): String {
        val time = LocalTime.of((minutesOfDay / 60).coerceIn(0, 23), (minutesOfDay % 60).coerceIn(0, 59))
        return String.format(activeLocale(locale), "%02d:%02d", time.hour, time.minute)
    }

    /** One decimal place in the current locale (for example "7.5" or "7,5"). */
    fun formatOneDecimal(value: Double, locale: Locale = Locale.getDefault()): String =
        String.format(activeLocale(locale), "%.1f", value)

    /** Converts epoch-day millis at UTC midnight (as used by date pickers) to [LocalDate]. */
    fun fromUtcMillis(millis: Long): LocalDate =
        Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()

    /** Converts a date to epoch-day millis at UTC midnight. */
    fun toUtcMillis(date: LocalDate): Long =
        date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

    fun toEpochDay(date: LocalDate): Long = date.toEpochDay()

    fun fromEpochDay(epochDay: Long): LocalDate = LocalDate.ofEpochDay(epochDay)
}
