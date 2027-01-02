package com.mangotini.willow.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class PlansTest {

    private val start = LocalDate.of(2026, 1, 1)

    private fun plan(
        daysOn: Int = 21,
        daysOff: Int = 7,
        stop: LocalDate? = null,
        renewalDays: Int? = null,
        doses: Map<LocalDate, DoseOutcome> = emptyMap(),
        kind: PlanKind = PlanKind.CONTRACEPTION,
        name: String = "Pill"
    ) = DatedPlan(
        id = "p1", kind = kind, name = name, start = start, stop = stop,
        daysOn = daysOn, daysOff = daysOff, renewalDays = renewalDays, doses = doses
    )

    @Test
    fun planIsActiveFromStartToStopInclusive() {
        val p = plan(stop = start.plusDays(10))
        assertFalse(Plans.isActiveOn(p, start.minusDays(1)))
        assertTrue(Plans.isActiveOn(p, start))
        assertTrue(Plans.isActiveOn(p, start.plusDays(10)))
        assertFalse(Plans.isActiveOn(p, start.plusDays(11)))
    }

    @Test
    fun daysOnAndDaysOffFollowTheRepeatingSchedule() {
        val p = plan(daysOn = 21, daysOff = 7)
        assertEquals(0, Plans.dayOfCycle(p, start))
        assertTrue(Plans.isOnDay(p, start))
        assertTrue(Plans.isOnDay(p, start.plusDays(20)))
        assertTrue(Plans.isOffDay(p, start.plusDays(21)))
        assertTrue(Plans.isOffDay(p, start.plusDays(27)))
        assertTrue(Plans.isOnDay(p, start.plusDays(28)))
        assertFalse(Plans.isOnDay(p, start.minusDays(1)))
        assertFalse(Plans.isOffDay(p, start.minusDays(1)))
    }

    @Test
    fun planWithZeroDaysOffIsEveryDay() {
        val p = plan(daysOn = 28, daysOff = 0)
        assertTrue(Plans.isOnDay(p, start))
        assertTrue(Plans.isOnDay(p, start.plusDays(27)))
        assertTrue(Plans.isOnDay(p, start.plusDays(28)))
        assertFalse(Plans.isOffDay(p, start.plusDays(5)))
    }

    @Test
    fun pastDayShowsThePlanThatWasInEffect() {
        val pill = plan(stop = start.plusDays(30), name = "Pill")
        val med = DatedPlan(
            id = "p2", kind = PlanKind.MEDICATION, name = "Iron", start = start.plusDays(20),
            stop = null, daysOn = 28, daysOff = 0, doses = mapOf(start.plusDays(25) to DoseOutcome.TAKEN)
        )
        val onlyPill = Plans.inEffectOn(listOf(pill, med), start.plusDays(5))
        assertEquals(listOf("p1"), onlyPill.map { it.plan.id })
        val both = Plans.inEffectOn(listOf(pill, med), start.plusDays(25))
        assertEquals(listOf("p1", "p2"), both.map { it.plan.id })
        assertEquals(DoseOutcome.TAKEN, both[1].dose)
        assertTrue(Plans.inEffectOn(listOf(pill, med), start.minusDays(1)).isEmpty())
        assertTrue(Plans.inEffectOn(listOf(pill, med), start.plusDays(31)).map { it.plan.id } == listOf("p2"))
    }

    @Test
    fun markDoseRecordsClearsAndIgnoresInactiveDays() {
        val p = plan(stop = start.plusDays(9))
        val marked = Plans.markDose(p, start.plusDays(2), DoseOutcome.LATE)
        assertEquals(DoseOutcome.LATE, marked.doses[start.plusDays(2)])
        val cleared = Plans.markDose(marked, start.plusDays(2), null)
        assertNull(cleared.doses[start.plusDays(2)])
        val before = Plans.markDose(p, start.minusDays(1), DoseOutcome.TAKEN)
        assertTrue(before.doses.isEmpty())
        val after = Plans.markDose(p, start.plusDays(10), DoseOutcome.MISSED)
        assertTrue(after.doses.isEmpty())
    }

    @Test
    fun nextRenewalFindsTheNextIntervalDate() {
        val p = plan(renewalDays = 28)
        assertEquals(start.plusDays(28), Plans.nextRenewal(p, start))
        assertEquals(start.plusDays(28), Plans.nextRenewal(p, start.minusDays(3)))
        assertEquals(start.plusDays(28), Plans.nextRenewal(p, start.plusDays(28)))
        assertEquals(start.plusDays(56), Plans.nextRenewal(p, start.plusDays(29)))
        assertNull(Plans.nextRenewal(plan(renewalDays = null), start))
        assertNull(Plans.nextRenewal(plan(renewalDays = 0), start))
    }

    @Test
    fun renewalDueSoonChecksWindowAndStopDate() {
        val p = plan(renewalDays = 28)
        assertTrue(Plans.renewalDueSoon(p, start.plusDays(22), 7))
        assertFalse(Plans.renewalDueSoon(p, start.plusDays(20), 7))
        val stopped = plan(renewalDays = 28, stop = start.plusDays(20))
        assertFalse(Plans.renewalDueSoon(stopped, start.plusDays(22), 7))
    }

    @Test
    fun dosesDueCountsOnlyScheduledDaysOnUpToToday() {
        val p = plan(daysOn = 21, daysOff = 7)
        assertEquals(0, Plans.dosesDue(p, start.minusDays(1)))
        assertEquals(21, Plans.dosesDue(p, start.plusDays(27)))
        assertEquals(22, Plans.dosesDue(p, start.plusDays(28)))
        val stopped = plan(daysOn = 21, daysOff = 7, stop = start.plusDays(23))
        assertEquals(21, Plans.dosesDue(stopped, start.plusDays(100)))
    }

    @Test
    fun doseOutcomesAreAllSupportedAndSummarised() {
        val doses = mapOf(
            start to DoseOutcome.TAKEN,
            start.plusDays(1) to DoseOutcome.TAKEN,
            start.plusDays(2) to DoseOutcome.LATE,
            start.plusDays(3) to DoseOutcome.MISSED,
            start.plusDays(4) to DoseOutcome.NEXT_DAY,
            start.minusDays(1) to DoseOutcome.TAKEN,
            start.plusDays(30) to DoseOutcome.MISSED
        )
        val p = plan(stop = start.plusDays(29), doses = doses, kind = PlanKind.MEDICATION, name = "Iron")
        assertEquals(4, DoseOutcome.entries.size)
        assertTrue(DoseOutcome.entries.all { it.label.isNotBlank() })
        val summary = Plans.summarize(p, start.plusDays(5))
        assertEquals(2, summary.taken)
        assertEquals(1, summary.late)
        assertEquals(1, summary.missed)
        assertEquals(1, summary.nextDay)
        assertEquals(5, summary.markedDays)
        assertEquals(2, summary.missedOrLate)
        assertTrue(summary.inEffect)
    }

    @Test
    fun reportLineUsesNameDatesAndDoseCounts() {
        val p = plan(
            stop = start.plusDays(9),
            doses = mapOf(start to DoseOutcome.TAKEN, start.plusDays(1) to DoseOutcome.LATE),
            name = "Daily pill"
        )
        val line = Plans.reportLine(p, start.plusDays(2))
        assertTrue(line.contains("Daily pill"))
        assertTrue(line.contains("2026-01-01"))
        assertTrue(line.contains("2026-01-10"))
        assertTrue(line.contains("1 taken"))
        assertTrue(line.contains("1 late"))
        assertTrue(line.contains("0 missed"))
        assertTrue(line.contains("0 next day"))
        val open = Plans.reportLine(plan(stop = null), start)
        assertTrue(open.contains("no stop date"))
        assertTrue(PlanKind.entries.all { it.label.isNotBlank() })
    }
}
