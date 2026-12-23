package com.mangotini.willow.domain

import com.mangotini.willow.data.ReminderSettings
import java.time.DayOfWeek
import java.time.LocalDateTime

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
            days.isEmpty() -> "no days chosen"
            days.size == 7 -> "every day"
            days == WEEKDAYS -> "weekdays"
            days == WEEKEND -> "weekends"
            else -> days.sortedBy { it.value }.joinToString(", ") { it.name.take(3).lowercase().replaceFirstChar { c -> c.uppercase() } }
        }
        val next = nextTrigger(now, minutesOfDay, days, quietStart, quietEnd, quietEnabled)
        val nextText = if (next != null && next.toLocalDate() != now.toLocalDate()) {
            ", next ${DateMath.formatShort(next.toLocalDate())} at ${DateMath.formatTime(next.hour * 60 + next.minute)}"
        } else {
            ""
        }
        return "$timeText, $daysText$nextText"
    }

    /** Plain list of every reminder that is set. Empty when none are on. */
    fun describe(settings: ReminderSettings, now: LocalDateTime = LocalDateTime.now()): List<String> {
        if (settings.silencedAll) return listOf("All reminders are silenced. Nothing will ring until you turn them back on.")
        val lines = mutableListOf<String>()
        val quiet = "${DateMath.formatTime(settings.quietStartMinutes)} to ${DateMath.formatTime(settings.quietEndMinutes)}"
        if (settings.periodEnabled) {
            val daysText = if (settings.periodDaysBefore == 1) "1 day before" else "${settings.periodDaysBefore} days before"
            lines += "Period expected: $daysText, at ${DateMath.formatTime(settings.periodMinutes)} (checked each morning) \u00b7 " + daysTextFor(settings.periodDays)
        }
        if (settings.dailyLogEnabled) {
            lines += "Daily log nudge: " + describeSchedule(settings.dailyLogMinutes, settings.dailyLogDays, settings.quietStartMinutes, settings.quietEndMinutes, settings.quietEnabled, now) +
                if (settings.skipDailyWhenLogged) " \u00b7 skipped when you already logged" else ""
        }
        if (settings.pillEnabled) {
            lines += "Pill or contraception: " + describeSchedule(settings.pillMinutes, settings.pillDays, settings.quietStartMinutes, settings.quietEndMinutes, settings.quietEnabled, now)
        }
        if (settings.appointmentEnabled) {
            lines += "Appointment: " + describeSchedule(settings.appointmentMinutes, settings.appointmentDays, settings.quietStartMinutes, settings.quietEndMinutes, settings.quietEnabled, now)
        }
        if (settings.backupEnabled) {
            lines += "Backup reminder: " + describeSchedule(settings.backupMinutes, settings.backupDays, settings.quietStartMinutes, settings.quietEndMinutes, settings.quietEnabled, now)
        }
        if (lines.isEmpty()) return listOf("No reminders are on.")
        if (settings.quietEnabled) lines += "Quiet hours: $quiet. Reminders during quiet hours move to the end of the window."
        return lines
    }

    private fun daysTextFor(days: Set<DayOfWeek>): String = when {
        days.size == 7 -> "every day"
        days.isEmpty() -> "no days chosen"
        else -> days.sortedBy { it.value }.joinToString(", ") { it.name.take(3).lowercase().replaceFirstChar { c -> c.uppercase() } }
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
