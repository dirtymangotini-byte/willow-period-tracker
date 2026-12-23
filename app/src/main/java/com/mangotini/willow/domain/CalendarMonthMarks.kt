package com.mangotini.willow.domain

import java.time.LocalDate
import java.time.YearMonth

/**
 * What the calendar shows for one day. Logged history comes from that day's own log, so every
 * month shows every period day, flow level, spotting day, symptom or mood day and other log,
 * even when the prediction is anchored to a later cycle.
 */
data class CalendarDayMarks(
    val loggedPeriod: Boolean = false,
    val flow: FlowLevel? = null,
    val spotting: Boolean = false,
    val hasSymptoms: Boolean = false,
    val hasMoods: Boolean = false,
    /** True when the day has a log that is not period, spotting, symptoms or moods (a dot). */
    val hasOtherLog: Boolean = false,
    val predictedPeriod: Boolean = false,
    val predictedOvulation: Boolean = false,
    val pregnant: Boolean = false
)

/** Pure helper that turns logs and pregnancy ranges into calendar marks for any month. */
object CalendarMonthMarks {

    /** Marks for one day, from that day's log and its prediction status. */
    fun forDay(date: LocalDate, log: DayLog?, status: DayStatus): CalendarDayMarks {
        val flow = log?.flow
        val loggedPeriod = log?.isPeriodDay == true
        val spotting = flow == FlowLevel.SPOTTING
        val hasSymptoms = !log?.symptoms.isNullOrEmpty()
        val hasMoods = !log?.moods.isNullOrEmpty()
        val hasOtherLog = log?.hasAnything == true && !loggedPeriod && !spotting && !hasSymptoms && !hasMoods
        return CalendarDayMarks(
            loggedPeriod = loggedPeriod,
            flow = flow,
            spotting = spotting,
            hasSymptoms = hasSymptoms,
            hasMoods = hasMoods,
            hasOtherLog = hasOtherLog,
            predictedPeriod = status.isPredictedPeriod,
            predictedOvulation = status.isPredictedOvulation,
            pregnant = status.isPregnant
        )
    }

    /**
     * Marks for every day in [month]. Every month reads the logs for its own dates, so older
     * logged history is shown in the same way as the latest month. [statusFor] gives the
     * prediction status for a date, including pregnant days.
     */
    fun forMonth(
        month: YearMonth,
        logs: Map<LocalDate, DayLog>,
        statusFor: (LocalDate) -> DayStatus
    ): Map<LocalDate, CalendarDayMarks> =
        DateMath.monthGrid(month).filterNotNull().associateWith { date ->
            forDay(date, logs[date], statusFor(date))
        }
}
