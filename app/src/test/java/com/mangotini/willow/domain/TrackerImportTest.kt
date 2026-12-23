package com.mangotini.willow.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Tests for reading CSVs from other trackers and mapping columns. */
class TrackerImportTest {

    private fun date(text: String): LocalDate = LocalDate.parse(text)

    private val today = date("2026-12-23")

    @Test
    fun parse_readsHeadersAndRowsWithQuotedValues() {
        val csv = "Date,Flow,Note\n" +
            "2026-12-01,Heavy,\"First day, cramps\"\n" +
            "2026-12-02,Light,\n" +
            "2026-12-03,Medium,\"Said \"\"tired\"\" ok\"\n"
        val table = TrackerImport.parse(csv)!!
        assertEquals(listOf("Date", "Flow", "Note"), table.headers)
        assertEquals(3, table.rows.size)
        assertEquals(listOf("2026-12-01", "Heavy", "First day, cramps"), table.rows[0])
        assertEquals("Said \"tired\" ok", table.rows[2][2])
        assertEquals(',', table.delimiter)
    }

    @Test
    fun parse_supportsSemicolonAndTabSeparators() {
        val semi = TrackerImport.parse("Date;Flow\n2026-12-01;Light")!!
        assertEquals(';', semi.delimiter)
        assertEquals(listOf("2026-12-01", "Light"), semi.rows[0])

        val tabs = TrackerImport.parse("Date\tFlow\n2026-12-01\tMedium")!!
        assertEquals('\t', tabs.delimiter)
        assertEquals(listOf("2026-12-01", "Medium"), tabs.rows[0])
    }

    @Test
    fun parse_withoutHeaderRow_makesColumnNamesAndKeepsRows() {
        val table = TrackerImport.parse("2026-12-01,Light\n2026-12-02,Medium")!!
        assertEquals(listOf("Column 1", "Column 2"), table.headers)
        assertEquals(2, table.rows.size)
    }

    @Test
    fun parse_emptyTextGivesNull() {
        assertNull(TrackerImport.parse("   "))
        assertNull(TrackerImport.parse(""))
    }

    @Test
    fun detectSource_usesHeaderWords() {
        fun source(header: String): ImportSource =
            TrackerImport.detectSource(TrackerImport.parse("$header\n")!!)
        assertEquals(ImportSource.FLO, source("Flo export date,Flow"))
        assertEquals(ImportSource.CLUE, source("Clue date,Flow"))
        assertEquals(ImportSource.APPLE_HEALTH, source("startDate,Apple Health flow"))
        assertEquals(ImportSource.GOOGLE_HEALTH, source("Date,Menstruation flow,Google Health"))
        assertEquals(ImportSource.GENERIC, source("When,Bleeding"))
    }

    @Test
    fun guessColumns_findDateFlowAndNote() {
        val table = TrackerImport.parse(
            "Day,Flow,Note\n2026-12-01,Light,ok\n2026-12-02,Heavy,tired"
        )!!
        assertEquals(0, TrackerImport.guessDateColumn(table))
        assertEquals(1, TrackerImport.guessFlowColumn(table))
        assertEquals(2, TrackerImport.guessNoteColumn(table))
    }

    @Test
    fun parseDate_readsExportShapes() {
        assertEquals(date("2026-12-01"), TrackerImport.parseDate("2026-12-01"))
        assertEquals(date("2026-12-01"), TrackerImport.parseDate("2026-12-01 00:00:00 +0000"))
        assertEquals(date("2026-12-01"), TrackerImport.parseDate("2026-12-01T08:30:00Z"))
        assertEquals(date("2026-12-01"), TrackerImport.parseDate("2026/12/01"))
        assertEquals(date("2026-12-01"), TrackerImport.parseDate("01/12/2026"))
        assertEquals(date("2026-12-01"), TrackerImport.parseDate("1 Dec 2026"))
        assertEquals(date("2026-12-01"), TrackerImport.parseDate("Dec 1, 2026"))
        assertEquals(date("2026-12-01"), TrackerImport.parseDate("\"2026-12-01\""))
        assertNull(TrackerImport.parseDate("not a date"))
        assertNull(TrackerImport.parseDate(""))
    }

    @Test
    fun parseFlow_mapsTheCommonWords() {
        assertEquals(FlowLevel.SPOTTING, TrackerImport.parseFlow("Spotting"))
        assertEquals(FlowLevel.LIGHT, TrackerImport.parseFlow("light"))
        assertEquals(FlowLevel.MEDIUM, TrackerImport.parseFlow("Medium"))
        assertEquals(FlowLevel.MEDIUM, TrackerImport.parseFlow("Moderate flow"))
        assertEquals(FlowLevel.HEAVY, TrackerImport.parseFlow("Heavy"))
        assertNull(TrackerImport.parseFlow("None"))
        assertNull(TrackerImport.parseFlow(""))
        assertNull(TrackerImport.parseFlow("?"))
    }

    @Test
    fun buildLogs_importsFlowDaysAndSkipsBadRows() {
        val table = TrackerImport.parse(
            """
            Date,Flow,Note
            2026-12-01,Heavy,First day
            2026-12-02,Light,
            2026-12-03,None,
            2026-12-04,Medium,
            not a date,Heavy,
            2027-01-05,Heavy,
            2026-12-01,Spotting,Later row
            """.trimIndent()
        )!!
        val preview = TrackerImport.buildLogs(table, 0, 1, 2, today)

        assertEquals(7, preview.totalRows)
        assertEquals(3, preview.skipped)
        assertEquals(3, preview.logs.size)
        assertEquals(date("2026-12-01"), preview.logs[0].date)
        assertEquals(FlowLevel.SPOTTING, preview.logs[0].flow)
        assertEquals("First day Later row", preview.logs[0].note)
        assertEquals(FlowLevel.LIGHT, preview.logs[1].flow)
        assertEquals(FlowLevel.MEDIUM, preview.logs[2].flow)
    }

    @Test
    fun buildLogs_allowsNoteOnlyRowsWhenNoteColumnIsMapped() {
        val table = TrackerImport.parse("Date,Flow,Note\n2026-12-01,None,Tired")!!
        val preview = TrackerImport.buildLogs(table, 0, 1, 2, today)
        assertEquals(1, preview.logs.size)
        assertEquals("Tired", preview.logs[0].note)
        assertNull(preview.logs[0].flow)
    }

    @Test
    fun buildLogs_withoutNoteColumnSkipsRowsWithNoFlow() {
        val table = TrackerImport.parse("Date,Flow\n2026-12-01,None\n2026-12-02,Light")!!
        val preview = TrackerImport.buildLogs(table, 0, 1, null, today)
        assertEquals(1, preview.skipped)
        assertEquals(1, preview.logs.size)
        assertEquals(FlowLevel.LIGHT, preview.logs[0].flow)
    }

    @Test
    fun merge_keepsExistingDetailsAndOnlyFillsMissingFlow() {
        val existing = mapOf(
            date("2026-12-02") to DayLog(
                date = date("2026-12-02"),
                symptoms = setOf("Cramps"),
                note = "My own note"
            ),
            date("2026-12-03") to DayLog(date = date("2026-12-03"), flow = FlowLevel.HEAVY)
        )
        val imported = listOf(
            DayLog(date = date("2026-12-01"), flow = FlowLevel.LIGHT),
            DayLog(date = date("2026-12-02"), flow = FlowLevel.MEDIUM, note = "From CSV"),
            DayLog(date = date("2026-12-03"), flow = FlowLevel.LIGHT)
        )

        val merged = TrackerImport.merge(existing, imported).associateBy { it.date }

        assertEquals(setOf(date("2026-12-01"), date("2026-12-02")), merged.keys)
        assertEquals(FlowLevel.LIGHT, merged[date("2026-12-01")]!!.flow)
        // Existing day keeps its symptoms and note, and gains the imported flow.
        val second = merged[date("2026-12-02")]!!
        assertEquals(FlowLevel.MEDIUM, second.flow)
        assertEquals(setOf("Cramps"), second.symptoms)
        assertEquals("My own note", second.note)
        // A day that already has a heavier flow is not overwritten, so it is not in the result.
        assertFalse(merged.containsKey(date("2026-12-03")))
        // Re-importing the same days changes nothing.
        val again = TrackerImport.merge(
            existing + merged,
            imported
        )
        assertTrue(again.isEmpty())
    }
}
