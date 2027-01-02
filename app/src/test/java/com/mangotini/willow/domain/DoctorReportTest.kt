package com.mangotini.willow.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Tests for doctor report date ranges, per-section toggles and omitted-section preview. */
class DoctorReportTest {

    private val today = LocalDate.parse("2026-12-20")
    private val profile = CycleProfile(LocalDate.parse("2026-01-01"), 28, 5, 14)
    private val periodDays = setOf(
        "2026-12-05", "2026-12-06", "2026-12-07", "2026-11-07", "2026-10-10", "2026-09-12",
        "2026-06-01", "2026-01-15"
    ).map { LocalDate.parse(it) }
    private val logs = periodDays.map { DayLog(date = it, flow = FlowLevel.MEDIUM) } + listOf(
        DayLog(
            date = LocalDate.parse("2026-12-10"),
            symptoms = setOf("Cramps"),
            moods = setOf("Anxious"),
            sex = "Protected",
            sexNote = "private note",
            libido = "High",
            intimacyEvents = setOf("Partner"),
            ovulationTest = "Positive",
            clots = "Small",
            waterMl = 1500,
            note = "A personal note"
        )
    )
    private val prediction = CyclePredictor.predict(profile, periodDays, today)
    private val plans = listOf(
        DatedPlan(id = "p1", kind = PlanKind.CONTRACEPTION, name = "Pill", start = LocalDate.parse("2026-11-01"))
    )

    private fun result(range: ReportRange = ReportRange.LAST_3_MONTHS, sections: Set<ReportSection> = ReportSection.entries.toSet(), start: LocalDate? = null, end: LocalDate? = null): DoctorReportResult? =
        DoctorReportBuilder.build(Goal.TRACK_CYCLE, prediction, logs, today, plans, DoctorReportOptions(range, start, end, sections))

    @Test
    fun date_presets_resolve_to_expected_windows() {
        assertEquals(LocalDate.parse("2026-09-21"), result(ReportRange.LAST_3_MONTHS)!!.window.start)
        assertEquals(today, result(ReportRange.LAST_3_MONTHS)!!.window.end)
        assertEquals(LocalDate.parse("2026-06-21"), result(ReportRange.LAST_6_MONTHS)!!.window.start)
        assertEquals(LocalDate.parse("2025-12-21"), result(ReportRange.LAST_12_MONTHS)!!.window.start)
        assertEquals(LocalDate.parse("2026-01-01"), result(ReportRange.THIS_YEAR)!!.window.start)
        val custom = result(ReportRange.CUSTOM, start = LocalDate.parse("2026-11-01"), end = LocalDate.parse("2026-11-30"))!!
        assertEquals(LocalDate.parse("2026-11-01"), custom.window.start)
        assertEquals(LocalDate.parse("2026-11-30"), custom.window.end)
    }

    @Test
    fun custom_range_is_invalid_when_missing_or_reversed() {
        assertNull(result(ReportRange.CUSTOM))
        assertNull(result(ReportRange.CUSTOM, start = LocalDate.parse("2026-11-30"), end = LocalDate.parse("2026-11-01")))
    }

    @Test
    fun logs_outside_the_range_are_left_out() {
        val short = result(ReportRange.LAST_3_MONTHS)!!
        val text = short.report.sections.joinToString("\n") { it.lines.joinToString("\n") }
        // January and June logs are outside the last 3 months.
        assertFalse(text.contains("2026-01-15"))
        assertFalse(text.contains("2026-06-01"))
        val year = result(ReportRange.THIS_YEAR)!!
        assertTrue(year.report.sections.joinToString("\n") { it.lines.joinToString("\n") }.contains("A personal note") || year.report.sections.any { it.heading == ReportSection.SYMPTOMS.label })
    }

    @Test
    fun each_toggle_removes_its_section_and_is_named_as_omitted() {
        ReportSection.entries.forEach { off ->
            val built = result(sections = ReportSection.entries.toSet() - off)!!
            assertTrue(off in built.omitted)
            assertTrue(off !in built.included)
            val headings = built.report.sections.map { it.heading }
            assertFalse(headings.contains(off.label))
            assertEquals(ReportSection.entries.size - 1, built.included.size)
        }
    }

    @Test
    fun sensitive_content_disappears_when_its_section_is_off() {
        val withoutMood = result(sections = setOf(ReportSection.SYMPTOMS))!!
        val moodText = withoutMood.report.sections.joinToString("\n") { it.lines.joinToString("\n") }
        assertFalse(moodText.contains("Anxious"))
        val withoutSexual = result(sections = setOf(ReportSection.SYMPTOMS))!!
        assertFalse(withoutSexual.report.sections.joinToString("\n") { it.lines.joinToString("\n") }.contains("private note"))
        val withoutTests = result(sections = setOf(ReportSection.SYMPTOMS))!!
        assertFalse(withoutTests.report.sections.joinToString("\n") { it.lines.joinToString("\n") }.contains("Positive"))
        val withoutPlans = result(sections = setOf(ReportSection.SYMPTOMS))!!
        assertFalse(withoutPlans.report.sections.any { it.heading == ReportSection.PLANS.label })
    }

    @Test
    fun all_sections_off_reports_nothing_omitted_as_empty() {
        val built = result(sections = emptySet())!!
        assertTrue(built.included.isEmpty())
        assertEquals(ReportSection.entries.toList(), built.omitted)
        // Summary and footer stay, sensitive sections do not.
        assertEquals(1, built.report.sections.size)
    }

    @Test
    fun options_are_not_changed_by_building() {
        val options = DoctorReportOptions(ReportRange.LAST_3_MONTHS)
        val before = options.copy()
        DoctorReportBuilder.build(Goal.TRACK_CYCLE, prediction, logs, today, plans, options)
        assertEquals(before, options)
    }
}
