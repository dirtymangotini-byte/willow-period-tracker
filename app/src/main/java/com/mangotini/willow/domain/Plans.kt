package com.mangotini.willow.domain

import com.mangotini.willow.R
import com.mangotini.willow.text.AppStrings
import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class PlanKind(private val labelRes: Int) {
    CONTRACEPTION(R.string.plan_kind_contraception),
    MEDICATION(R.string.plan_kind_medication);

    val label: String get() = AppStrings.get(labelRes)
}

/** One dose outcome for a dated plan. */
enum class DoseOutcome(private val labelRes: Int) {
    TAKEN(R.string.plan_dose_taken),
    LATE(R.string.plan_dose_late),
    MISSED(R.string.plan_dose_missed),
    NEXT_DAY(R.string.plan_dose_next_day);

    val label: String get() = AppStrings.get(labelRes)
}

/**
 * A dated contraception or medication plan. It has a start date, an optional stop date, a
 * repeating days-on / days-off pattern, an optional renewal interval in days, and the dose
 * outcome for each day it was due.
 */
data class DatedPlan(
    val id: String,
    val kind: PlanKind,
    val name: String,
    val start: LocalDate,
    val stop: LocalDate? = null,
    /** Days on the plan in each repeating cycle. */
    val daysOn: Int = 28,
    /** Days off the plan in each repeating cycle. Zero means every day. */
    val daysOff: Int = 0,
    /** Days between renewals, or null when the plan does not renew. */
    val renewalDays: Int? = null,
    /** Dose outcomes per day. A missing day is not marked. */
    val doses: Map<LocalDate, DoseOutcome> = emptyMap(),
    /** How many days a next-day dose may be taken after the missed day. */
    val nextDayWindowDays: Int = 1
) {
    val cycleDays: Int get() = (daysOn + daysOff).coerceAtLeast(1)
    val isStopped: Boolean get() = stop != null
}

/** A plan that was in effect on a day, and whether that day was a day on or a day off. */
data class PlanOnDay(
    val plan: DatedPlan,
    val dayOn: Boolean,
    val dayOfCycle: Int,
    val dose: DoseOutcome?
)

/** Counts of dose outcomes for reports. */
data class PlanSummary(
    val plan: DatedPlan,
    val inEffect: Boolean,
    val taken: Int,
    val late: Int,
    val missed: Int,
    val nextDay: Int,
    val markedDays: Int,
    val nextRenewal: LocalDate?
) {
    val missedOrLate: Int get() = late + missed
}

object Plans {

    /**
     * True when [date] falls inside the plan's start and stop dates, whatever the on/off
     * schedule says. The stop date is included.
     */
    fun isActiveOn(plan: DatedPlan, date: LocalDate): Boolean {
        if (date.isBefore(plan.start)) return false
        if (plan.stop != null && date.isAfter(plan.stop)) return false
        return true
    }

    /** Day number in the repeating schedule, 0-based. Negative when [date] is before the start. */
    fun dayOfCycle(plan: DatedPlan, date: LocalDate): Int =
        ChronoUnit.DAYS.between(plan.start, date).toInt().mod(plan.cycleDays)

    /** True when [date] is a day on according to the days-on / days-off schedule. */
    fun isOnDay(plan: DatedPlan, date: LocalDate): Boolean {
        if (!isActiveOn(plan, date)) return false
        return dayOfCycle(plan, date) < plan.daysOn.coerceAtLeast(1)
    }

    /** True when [date] is a scheduled day off inside the plan dates. */
    fun isOffDay(plan: DatedPlan, date: LocalDate): Boolean =
        isActiveOn(plan, date) && !isOnDay(plan, date)

    /** All plans in effect on [date], with day-on state and any recorded dose outcome. */
    fun inEffectOn(plans: List<DatedPlan>, date: LocalDate): List<PlanOnDay> =
        plans.filter { isActiveOn(it, date) }
            .sortedWith(compareBy<DatedPlan> { it.start }.thenBy { it.name })
            .map { plan ->
                PlanOnDay(
                    plan = plan,
                    dayOn = isOnDay(plan, date),
                    dayOfCycle = dayOfCycle(plan, date) + 1,
                    dose = plan.doses[date]
                )
            }

    /** Records a dose outcome, or clears it when [outcome] is null. */
    fun markDose(plan: DatedPlan, date: LocalDate, outcome: DoseOutcome?): DatedPlan {
        if (!isActiveOn(plan, date)) return plan
        val next = plan.doses.toMutableMap()
        if (outcome == null) next.remove(date) else next[date] = outcome
        return plan.copy(doses = next)
    }

    /** The next renewal date on or after [from], or null when the plan has no renewal interval. */
    fun nextRenewal(plan: DatedPlan, from: LocalDate): LocalDate? {
        val interval = plan.renewalDays ?: return null
        if (interval <= 0) return null
        if (!from.isAfter(plan.start)) return plan.start.plusDays(interval.toLong())
        val elapsed = ChronoUnit.DAYS.between(plan.start, from)
        val periods = (elapsed + interval - 1) / interval
        return plan.start.plusDays(periods * interval)
    }

    /** True when the next renewal falls within [withinDays] days after [today]. */
    fun renewalDueSoon(plan: DatedPlan, today: LocalDate, withinDays: Long = 7L): Boolean {
        if (!isActiveOn(plan, today)) return false
        val renewal = nextRenewal(plan, today) ?: return false
        if (plan.stop != null && renewal.isAfter(plan.stop)) return false
        return !renewal.isAfter(today.plusDays(withinDays))
    }

    /** Doses that are due on scheduled days on, up to and including [today]. */
    fun dosesDue(plan: DatedPlan, today: LocalDate): Int {
        val end = if (plan.stop != null && plan.stop.isBefore(today)) plan.stop else today
        if (end.isBefore(plan.start)) return 0
        val totalDays = ChronoUnit.DAYS.between(plan.start, end).toInt() + 1
        val fullCycles = totalDays / plan.cycleDays
        val remainder = totalDays % plan.cycleDays
        return fullCycles * plan.daysOn + minOf(remainder, plan.daysOn)
    }

    /** Outcome counts for reports. Only outcomes inside the plan dates are counted. */
    fun summarize(plan: DatedPlan, today: LocalDate): PlanSummary {
        val valid = plan.doses.filterKeys { isActiveOn(plan, it) }
        return PlanSummary(
            plan = plan,
            inEffect = isActiveOn(plan, today),
            taken = valid.values.count { it == DoseOutcome.TAKEN },
            late = valid.values.count { it == DoseOutcome.LATE },
            missed = valid.values.count { it == DoseOutcome.MISSED },
            nextDay = valid.values.count { it == DoseOutcome.NEXT_DAY },
            markedDays = valid.size,
            nextRenewal = nextRenewal(plan, today)
        )
    }

    /** Plain report line for one plan, used in the clinic summary and PDF. */
    fun reportLine(plan: DatedPlan, today: LocalDate): String {
        val summary = summarize(plan, today)
        return AppStrings.get(
            R.string.plan_report_line,
            plan.name.ifBlank { plan.kind.label },
            plan.start.toString(),
            plan.stop?.toString() ?: AppStrings.get(R.string.plan_no_stop),
            summary.taken,
            summary.late,
            summary.missed,
            summary.nextDay
        )
    }
}
