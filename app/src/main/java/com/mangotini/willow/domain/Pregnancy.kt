package com.mangotini.willow.domain

import com.mangotini.willow.R
import com.mangotini.willow.text.AppStrings
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Simple week-by-week pregnancy progress. Not medical advice. */
data class PregnancyProgress(
    val today: LocalDate,
    val dueDate: LocalDate,
    /** Completed weeks of pregnancy, 0 or more. */
    val week: Int,
    /** Days into the current week, 0 to 6. */
    val dayOfWeek: Int,
    val trimester: Int,
    /** Days until the due date. Negative when the due date has passed. */
    val daysToGo: Long,
    val weekNote: String
)

/**
 * Pregnancy dates use the standard rule: the due date is 280 days (40 weeks) after the first
 * day of the last period. Pure Kotlin so the maths can be unit tested.
 */
object Pregnancy {

    const val DAYS = 280L
    const val LATE_LIMIT_DAYS = 14L

    fun dueDateFor(lastPeriodStart: LocalDate): LocalDate =
        lastPeriodStart.plusDays(DAYS)

    /** Progress for [today], or null when [dueDate] is missing. */
    fun progress(dueDate: LocalDate?, today: LocalDate): PregnancyProgress? {
        if (dueDate == null) return null
        val daysSinceStart = (DAYS - ChronoUnit.DAYS.between(today, dueDate)).toInt()
        val clamped = daysSinceStart.coerceAtLeast(0)
        val week = clamped / 7
        val dayOfWeek = clamped % 7
        val daysToGo = ChronoUnit.DAYS.between(today, dueDate)
        val trimester = when {
            week < 14 -> 1
            week < 28 -> 2
            else -> 3
        }
        return PregnancyProgress(
            today = today,
            dueDate = dueDate,
            week = week,
            dayOfWeek = dayOfWeek,
            trimester = trimester,
            daysToGo = daysToGo,
            weekNote = weekNote(week)
        )
    }

    /** Short plain-English note for each stage. General information only. */
    fun weekNote(week: Int): String = when {
        week < 4 -> AppStrings.get(R.string.preg_note_1)
        week < 9 -> AppStrings.get(R.string.preg_note_2)
        week < 13 -> AppStrings.get(R.string.preg_note_3)
        week < 17 -> AppStrings.get(R.string.preg_note_4)
        week < 21 -> AppStrings.get(R.string.preg_note_5)
        week < 25 -> AppStrings.get(R.string.preg_note_6)
        week < 29 -> AppStrings.get(R.string.preg_note_7)
        week < 33 -> AppStrings.get(R.string.preg_note_8)
        week < 37 -> AppStrings.get(R.string.preg_note_9)
        week < 41 -> AppStrings.get(R.string.preg_note_10)
        else -> AppStrings.get(R.string.preg_note_11)
    }

    /** Plain label such as "Week 22 · day 3" or "Week 0". */
    fun weekLabel(progress: PregnancyProgress): String =
        if (progress.week <= 0) {
            AppStrings.get(R.string.preg_week_zero)
        } else {
            AppStrings.get(R.string.preg_week_day, progress.week, progress.dayOfWeek + 1)
        }

    /** Days until the due date, in words. */
    fun dueText(progress: PregnancyProgress): String = when {
        progress.daysToGo > 1 -> AppStrings.plural(R.plurals.preg_days_to_go, progress.daysToGo.toInt(), progress.daysToGo.toInt())
        progress.daysToGo == 1L -> AppStrings.get(R.string.preg_due_tomorrow)
        progress.daysToGo == 0L -> AppStrings.get(R.string.preg_due_today)
        else -> {
            val days = (-progress.daysToGo).toInt()
            AppStrings.plural(R.plurals.preg_days_overdue, days, days)
        }
    }

    /** The next logged antenatal appointment on or after [today], if one is logged. */
    fun nextAppointment(logs: Collection<DayLog>, today: LocalDate): DayLog? =
        logs.filter { !it.date.isBefore(today) && it.appointment?.isNotBlank() == true }
            .minByOrNull { it.date }
}
