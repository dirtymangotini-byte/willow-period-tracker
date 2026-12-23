package com.mangotini.willow.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Tests for the date-ranged clinician summary (text and PDF report). */
class ClinicianSummaryTest {

    private fun date(text: String): LocalDate = LocalDate.parse(text)

    private val starts = listOf("2026-01-01", "2026-01-29", "2026-02-26", "2026-03-26", "2026-04-23")

    private fun logs(): List<DayLog> = buildList {
        for (start in starts.map { date(it) }) {
            for (d in 0 until 5) add(DayLog(date = start.plusDays(d.toLong()), flow = if (d == 0) FlowLevel.HEAVY else FlowLevel.MEDIUM))
        }
        add(DayLog(date = date("2026-02-24"), symptoms = setOf("Headache"), note = "Bad headache before period."))
        add(DayLog(date = date("2026-03-01"), symptoms = setOf("Cramps"), note = "Stayed home."))
        add(DayLog(date = date("2026-03-02"), headache = 2))
        add(DayLog(date = date("2026-03-03"), sleepHours = 7.5, exerciseMinutes = 30, menopauseSigns = setOf("Hot flushes")))
    }

    private fun prediction(): CyclePrediction {
        val periodDays = logs().filter { it.isPeriodDay }.map { it.date }
        val profile = CycleProfile(lastPeriodStart = date("2026-04-23"), averageCycleLength = 28, periodLength = 5, lutealPhase = 14)
        return CyclePredictor.predict(profile, periodDays, date("2026-05-10"))
    }

    @Test
    fun summary_hasTimelineAveragesPatternsInsightsAndFooter() {
        val data = ClinicianSummary.build(
            goal = Goal.TRACK_CYCLE,
            prediction = prediction(),
            logs = logs(),
            from = date("2026-01-01"),
            to = date("2026-04-30"),
            includeNotes = false
        )
        val headings = data.report.sections.map { it.heading }
        assertTrue(headings.any { it.startsWith("Summary") })
        assertTrue(headings.any { it.startsWith("Timeline") })
        assertTrue(headings.any { it == "Symptom patterns" })
        assertTrue(headings.any { it == "Cycle insights" })
        assertFalse("Notes are opt-in", headings.any { it.startsWith("Notes chosen") })

        val timeline = data.report.sections.first { it.heading.startsWith("Timeline") }.lines
        assertTrue(timeline.any { it.startsWith("Period") })
        assertTrue("Timeline has a P/. bar", timeline.any { it.trim().startsWith("PPPPP.") })

        val summary = data.report.sections.first().lines.joinToString("\n")
        assertTrue(summary.contains("Goal in the app: Track my cycle"))
        assertTrue(summary.contains("Cycles complete in range: 4"))
        assertTrue(summary.contains("Average cycle in range: 28.0 days"))
        assertTrue(summary.contains("shortest 28, longest 28"))

        val patterns = data.report.sections.first { it.heading == "Symptom patterns" }.lines.joinToString("\n")
        assertTrue(patterns.contains("Headache on 1 days"))
        assertTrue(patterns.contains("Sleep average 7.5 hours"))

        assertTrue(data.report.footer.joinToString(" ").contains("not medical advice"))
        assertTrue(data.text.startsWith("Willow clinician summary"))
    }

    @Test
    fun notes_areIncludedOnlyWhenChosen() {
        val without = ClinicianSummary.build(Goal.TRACK_CYCLE, prediction(), logs(), date("2026-01-01"), date("2026-04-30"), includeNotes = false)
        assertFalse(without.text.contains("Bad headache before period"))
        val with = ClinicianSummary.build(Goal.TRACK_CYCLE, prediction(), logs(), date("2026-01-01"), date("2026-04-30"), includeNotes = true)
        assertTrue(with.text.contains("Bad headache before period"))
        assertTrue(with.text.contains("Stayed home"))
    }

    @Test
    fun dateRange_limitsWhatIsCounted_andSwapsReversedDates() {
        val data = ClinicianSummary.build(Goal.TRACK_CYCLE, prediction(), logs(), date("2026-03-01"), date("2026-03-31"), includeNotes = true)
        assertEquals(date("2026-03-01"), data.from)
        assertEquals(date("2026-03-31"), data.to)
        assertFalse(data.text.contains("Bad headache before period"))
        val swapped = ClinicianSummary.build(Goal.TRACK_CYCLE, prediction(), logs(), date("2026-03-31"), date("2026-03-01"), includeNotes = false)
        assertEquals(date("2026-03-01"), swapped.from)
        assertEquals(date("2026-03-31"), swapped.to)
    }

    @Test
    fun emptyRange_saysSoPlainly() {
        val data = ClinicianSummary.build(Goal.TRACK_CYCLE, prediction(), emptyList(), date("2025-01-01"), date("2025-01-31"), includeNotes = false)
        assertTrue(data.text.contains("No periods logged in this date range."))
        assertTrue(data.text.contains("Not enough completed cycles"))
        assertTrue(data.text.contains("No symptoms or rich log fields in this range."))
        assertTrue(data.text.contains("not medical advice"))
    }
}
