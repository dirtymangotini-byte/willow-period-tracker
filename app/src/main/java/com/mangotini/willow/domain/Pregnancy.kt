package com.mangotini.willow.domain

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
        week < 4 -> "The first weeks. Many people do not know they are pregnant yet."
        week < 9 -> "Early weeks. Tiredness and nausea are common. Rest when you can."
        week < 13 -> "Many people have their first antenatal appointment around now."
        week < 17 -> "Energy often starts to come back for some people. Keep meals and rest steady."
        week < 21 -> "Many people feel the baby move for the first time around this time."
        week < 25 -> "Your midwife checks your blood pressure and the baby's growth at appointments."
        week < 29 -> "Rest and sleep can get harder. Keep to a routine that helps you."
        week < 33 -> "The third trimester. Appointments become more frequent."
        week < 37 -> "Think about your birth plan and where you will give birth."
        week < 41 -> "The baby is due soon. Learn the signs of labour and contact your midwife with questions."
        else -> "Past the due date. Your midwife will check on you and the baby. Contact your maternity unit if you have concerns."
    }

    /** Plain label such as "Week 22 · day 3" or "Week 0". */
    fun weekLabel(progress: PregnancyProgress): String =
        if (progress.week <= 0) "Week 0" else "Week ${progress.week} · day ${progress.dayOfWeek + 1}"

    /** Days until the due date, in words. */
    fun dueText(progress: PregnancyProgress): String = when {
        progress.daysToGo > 1 -> "${progress.daysToGo} days to go"
        progress.daysToGo == 1L -> "Due tomorrow"
        progress.daysToGo == 0L -> "Due today"
        else -> "${-progress.daysToGo} ${if (-progress.daysToGo == 1L) "day" else "days"} past the due date"
    }

    /** The next logged antenatal appointment on or after [today], if one is logged. */
    fun nextAppointment(logs: Collection<DayLog>, today: LocalDate): DayLog? =
        logs.filter { !it.date.isBefore(today) && it.appointment?.isNotBlank() == true }
            .minByOrNull { it.date }
}
