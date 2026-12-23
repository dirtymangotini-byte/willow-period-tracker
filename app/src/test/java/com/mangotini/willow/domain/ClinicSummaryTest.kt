package com.mangotini.willow.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Tests for the one-page clinic summary content. */
class ClinicSummaryTest {

    private fun date(text: String): LocalDate = LocalDate.parse(text)

    private fun run(start: LocalDate, length: Int): List<LocalDate> =
        (0 until length).map { start.plusDays(it.toLong()) }

    private val profile = CycleProfile(date("2026-01-01"), 28, 5, 14)

    @Test
    fun summary_hasCycleHistoryAveragesSymptomsAndNotes() {
        // Four steady starts (three complete 28-day cycles) so the honest forecast rule allows a date.
        val periodDays = (run(date("2026-09-05"), 5) + run(date("2026-10-03"), 5) + run(date("2026-10-31"), 5) + run(date("2026-11-28"), 5)).toSet()
        val logs = periodDays.map { DayLog(date = it, flow = FlowLevel.MEDIUM) } + listOf(
            DayLog(date = date("2026-12-08"), symptoms = setOf("Cramps", "Bloating"), moods = setOf("Irritable"), note = "Twinge on the right side."),
            DayLog(date = date("2026-12-09"), symptoms = setOf("Cramps"), discharge = "Egg white", temperatureC = 36.6),
            DayLog(date = date("2026-12-10"), symptoms = setOf("Cramps"), note = "Long note " + "x".repeat(300))
        )
        val prediction = CyclePredictor.predict(profile, periodDays, date("2026-12-23"))
        val report = ClinicSummary.build(Goal.TRACK_CYCLE, prediction, logs, date("2026-12-23"))

        val text = report.title + "\n" + report.subtitle + "\n" +
            report.sections.joinToString("\n") { it.heading + "\n" + it.lines.joinToString("\n") } + "\n" +
            report.footer.joinToString("\n")

        assertTrue(text.contains("Willow cycle summary"))
        assertTrue(text.contains("GP or gynaecologist"))
        assertTrue(text.contains("Average cycle:"))
        assertTrue(text.contains("Average period:"))
        assertTrue(text.contains("Cycle variation:"))
        // Range first, then the single most likely date, labelled Estimated.
        assertTrue(text.contains("Next period: likely between "))
        assertTrue(text.contains(". Most likely "))
        assertTrue(text.contains("Estimated."))
        assertTrue(text.contains("Estimate confidence:"))
        // Logged period starts are labelled Recorded.
        assertTrue(text.contains("(Recorded)"))
        // Cycle history lists the logged starts.
        assertTrue(text.contains("Started 3 October 2026"))
        // Symptoms are counted over time, most frequent first.
        assertTrue(text.contains("Cramps 3"))
        assertTrue(text.contains("Bloating 1"))
        assertTrue(text.contains("Irritable 1"))
        assertTrue(text.contains("Discharge: Egg white 1"))
        // Recent notes are included and long notes are clipped.
        assertTrue(text.contains("Twinge on the right side."))
        assertTrue(text.contains("Long note"))
        assertFalse(text.contains("x".repeat(250)))
        // The disclaimer is always there.
        assertTrue(text.contains("not medical advice"))
        assertTrue(text.contains("not be used as contraception"))
        assertTrue(text.contains("No data was sent anywhere"))
    }

    @Test
    fun summary_withNoLogsSaysSoPlainly() {
        val prediction = CyclePredictor.predict(profile, emptyList(), date("2026-01-10"))
        val report = ClinicSummary.build(Goal.TRYING_TO_CONCEIVE, prediction, emptyList(), date("2026-01-10"))
        val body = report.sections.joinToString("\n") { it.lines.joinToString("\n") }
        assertTrue(body.contains("No cycles logged yet."))
        assertTrue(body.contains("No symptoms or moods logged."))
        assertTrue(body.contains("No notes logged."))
        assertTrue(body.contains("app setting"))
    }

    @Test
    fun summary_includesTheIrregularHistoryNote() {
        val periodDays = (run(date("2026-01-01"), 5) + run(date("2026-01-22"), 5) + run(date("2026-02-24"), 5)).toSet()
        val prediction = CyclePredictor.predict(profile, periodDays, date("2026-03-01"))
        val report = ClinicSummary.build(Goal.TRACK_CYCLE, prediction, emptyList(), date("2026-03-01"))
        val summaryLines = report.sections.first { it.heading == "Summary" }.lines.joinToString("\n")
        assertTrue(summaryLines.contains("varied by 12 days"))
        assertTrue(summaryLines.contains("History is too irregular"))
        // Only two complete cycles were logged, so no predicted date is written at all.
        assertTrue(summaryLines.contains("Willow cannot predict it yet"))
        assertFalse(summaryLines.contains("likely between"))
    }
}
