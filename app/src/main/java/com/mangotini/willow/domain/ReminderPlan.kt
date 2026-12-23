package com.mangotini.willow.domain

import com.mangotini.willow.R
import com.mangotini.willow.data.ReminderSettings
import com.mangotini.willow.text.AppStrings
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.format.TextStyle

/**
 * Pure rules for reminders: quiet hours, days of the week, next trigger time, and a plain list
 * of what is set. Local only; no network is involved.
 */
object ReminderPlan {

    val ALL_DAYS: Set<DayOfWeek> = DayOfWeek.entries.toSet()
    val WEEKDAYS: Set<DayOfWeek> = setOf(
        DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY
    )
    val WEEKEND: Set<DayOfWeek> = setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)

    const val QUIET_START_MAX = 23 * 60 + 59

    /** True when [minutesOfDay] falls inside the quiet window. A window may cross midnight. */
    fun isQuiet(minutesOfDay: Int, quietStart: Int, quietEnd: Int): Boolean {
        if (quietStart == quietEnd) return false
        return if (quietStart < quietEnd) {
            minutesOfDay in quietStart until quietEnd
        } else {
            minutesOfDay >= quietStart || minutesOfDay < quietEnd
        }
    }

    /**
     * The moment a reminder at [minutesOfDay] should next fire, strictly after [after], on one of
     * [days], and outside quiet hours when [quietEnabled]. A time inside quiet hours moves to the
     * end of the quiet window. Returns null when no day is chosen.
     */
    fun nextTrigger(
        after: LocalDateTime,
        minutesOfDay: Int,
        days: Set<DayOfWeek>,
        quietStart: Int,
        quietEnd: Int,
        quietEnabled: Boolean
    ): LocalDateTime? {
        if (days.isEmpty()) return null
        val hour = (minutesOfDay / 60).coerceIn(0, 23)
        val minute = (minutesOfDay % 60).coerceIn(0, 59)
        var date = after.toLocalDate()
        for (step in 0..16) {
            var candidate = date.atTime(hour, minute)
            if (quietEnabled && isQuiet(hour * 60 + minute, quietStart, quietEnd)) {
                candidate = when {
                    // Overnight window (for example 22:00 to 07:00): a late time waits until the morning.
                    quietStart > quietEnd && hour * 60 + minute >= quietStart ->
                        date.plusDays(1).atTime((quietEnd / 60).coerceIn(0, 23), (quietEnd % 60).coerceIn(0, 59))
                    else -> date.atTime((quietEnd / 60).coerceIn(0, 23), (quietEnd % 60).coerceIn(0, 59))
                }
            }
            if (candidate.isAfter(after) && candidate.dayOfWeek in days) {
                val at = candidate.hour * 60 + candidate.minute
                if (!quietEnabled || !isQuiet(at, quietStart, quietEnd)) return candidate
            }
            date = date.plusDays(1)
        }
        return null
    }

    /** The time a reminder really fires at, after any quiet-hours shift. Shown in Settings. */
    fun effectiveMinutes(
        minutesOfDay: Int,
        quietStart: Int,
        quietEnd: Int,
        quietEnabled: Boolean
    ): Int {
        if (!quietEnabled) return minutesOfDay
        return if (isQuiet(minutesOfDay, quietStart, quietEnd)) quietEnd else minutesOfDay
    }

    /** Weekday part of a trigger: the clock time and the next date and time. */
    fun describeSchedule(
        minutesOfDay: Int,
        days: Set<DayOfWeek>,
        quietStart: Int,
        quietEnd: Int,
        quietEnabled: Boolean,
        now: LocalDateTime = LocalDateTime.now()
    ): String {
        val timeText = DateMath.formatTime(effectiveMinutes(minutesOfDay, quietStart, quietEnd, quietEnabled))
        val daysText = when {
            days.isEmpty() -> AppStrings.get(R.string.rplan_no_days)
            days.size == 7 -> AppStrings.get(R.string.rplan_every_day)
            days == WEEKDAYS -> AppStrings.get(R.string.rplan_weekdays)
            days == WEEKEND -> AppStrings.get(R.string.rplan_weekends)
            else -> days.sortedBy { it.value }.joinToString(", ") { dayShortName(it) }
        }
        val next = nextTrigger(now, minutesOfDay, days, quietStart, quietEnd, quietEnabled)
        val nextText = if (next != null && next.toLocalDate() != now.toLocalDate()) {
            AppStrings.get(
                R.string.rplan_next_suffix,
                DateMath.formatShort(next.toLocalDate()),
                DateMath.formatTime(next.hour * 60 + next.minute)
            )
        } else {
            ""
        }
        return AppStrings.get(R.string.rplan_schedule, timeText, daysText, nextText)
    }

    /** Plain list of every reminder that is set. Empty when none are on. */
    fun describe(settings: ReminderSettings, now: LocalDateTime = LocalDateTime.now()): List<String> {
        if (settings.silencedAll) return listOf(AppStrings.get(R.string.rplan_silenced))
        val lines = mutableListOf<String>()
        val quiet = AppStrings.get(
            R.string.rplan_quiet_range,
            DateMath.formatTime(settings.quietStartMinutes),
            DateMath.formatTime(settings.quietEndMinutes)
        )
        if (settings.periodEnabled) {
            val daysText = AppStrings.plural(R.plurals.reminder_days_before, settings.periodDaysBefore, settings.periodDaysBefore)
            lines += AppStrings.get(
                R.string.rplan_period_line,
                daysText,
                DateMath.formatTime(settings.periodMinutes),
                daysTextFor(settings.periodDays)
            )
        }
        if (settings.dailyLogEnabled) {
            val schedule = describeSchedule(settings.dailyLogMinutes, settings.dailyLogDays, settings.quietStartMinutes, settings.quietEndMinutes, settings.quietEnabled, now)
            val skip = if (settings.skipDailyWhenLogged) AppStrings.get(R.string.rplan_skipped_suffix) else ""
            lines += AppStrings.get(R.string.rplan_daily_line, schedule, skip)
        }
        if (settings.pillEnabled) {
            lines += AppStrings.get(
                R.string.rplan_pill_line,
                describeSchedule(settings.pillMinutes, settings.pillDays, settings.quietStartMinutes, settings.quietEndMinutes, settings.quietEnabled, now)
            )
        }
        if (settings.appointmentEnabled) {
            lines += AppStrings.get(
                R.string.rplan_appointment_line,
                describeSchedule(settings.appointmentMinutes, settings.appointmentDays, settings.quietStartMinutes, settings.quietEndMinutes, settings.quietEnabled, now)
            )
        }
        if (settings.backupEnabled) {
            lines += AppStrings.get(
                R.string.rplan_backup_line,
                describeSchedule(settings.backupMinutes, settings.backupDays, settings.quietStartMinutes, settings.quietEndMinutes, settings.quietEnabled, now)
            )
        }
        if (lines.isEmpty()) return listOf(AppStrings.get(R.string.rplan_none_on))
        if (settings.quietEnabled) lines += AppStrings.get(R.string.rplan_quiet_line, quiet)
        return lines
    }

    private fun dayShortName(day: DayOfWeek): String =
        day.getDisplayName(TextStyle.SHORT, DateMath.activeLocale())

    private fun daysTextFor(days: Set<DayOfWeek>): String = when {
        days.size == 7 -> AppStrings.get(R.string.rplan_every_day)
        days.isEmpty() -> AppStrings.get(R.string.rplan_no_days)
        else -> days.sortedBy { it.value }.joinToString(", ") { dayShortName(it) }
    }

    /** True when a daily-log nudge should show: it is on, not silenced, and not already logged. */
    fun shouldShowDaily(settings: ReminderSettings, loggedToday: Boolean): Boolean {
        if (!settings.dailyLogEnabled || settings.silencedAll) return false
        if (settings.skipDailyWhenLogged && loggedToday) return false
        return true
    }

    /** True when a pill or contraception reminder should show. */
    fun shouldShowPill(settings: ReminderSettings): Boolean = settings.pillEnabled && !settings.silencedAll

    /** True when an appointment reminder should show: at least one logged appointment within [withinDays]. */
    fun shouldShowAppointment(settings: ReminderSettings, appointmentWithinDays: Boolean): Boolean =
        settings.appointmentEnabled && !settings.silencedAll && appointmentWithinDays

    /** True when a backup reminder should show: backup reminder on, auto backup on, and it is due. */
    fun shouldShowBackup(settings: ReminderSettings, autoBackupEnabled: Boolean, dueForBackup: Boolean): Boolean =
        settings.backupEnabled && !settings.silencedAll && autoBackupEnabled && dueForBackup
}
