package com.mangotini.willow.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CsvExportTest {

    private val day = LocalDate.of(2026, 3, 1)

    @Test
    fun logsFileNameUsesDate() {
        assertEquals("willow-logs-2026-03-01.csv", CsvExport.logsFileName(day))
    }

    @Test
    fun cyclesFileNameUsesDate() {
        assertEquals("willow-cycles-2026-03-01.csv", CsvExport.cyclesFileName(day))
    }

    @Test
    fun logsCsvStartsWithHeader() {
        val csv = CsvExport.logsCsv(emptyList())
        assertEquals(CsvExport.LOGS_HEADER, csv.lineSequence().first())
    }

    @Test
    fun logsCsvHasOneRowPerLogSortedByDate() {
        val logs = listOf(
            DayLog(date = LocalDate.of(2026, 3, 2), flow = FlowLevel.MEDIUM),
            DayLog(date = LocalDate.of(2026, 3, 1), flow = FlowLevel.LIGHT)
        )
        val lines = CsvExport.logsCsv(logs).trim().lines()
        assertEquals(3, lines.size)
        assertTrue(lines[1].startsWith("2026-03-01,Light,"))
        assertTrue(lines[2].startsWith("2026-03-02,Medium,"))
    }

    @Test
    fun logsCsvWritesAllFields() {
        val log = DayLog(
            date = day,
            flow = FlowLevel.HEAVY,
            symptoms = setOf("Cramps", "Headache"),
            moods = setOf("Calm"),
            discharge = "Egg white",
            sex = "Protected",
            ovulationTest = "Positive",
            waterMl = 1500,
            temperatureC = 36.6,
            weightKg = 62.5,
            note = "Felt good"
        )
        val row = CsvExport.logsCsv(listOf(log)).trim().lines()[1]
        val cells = row.split(",")
        assertEquals("2026-03-01", cells[0])
        assertEquals("Heavy", cells[1])
        assertEquals("Cramps; Headache", cells[2])
        assertEquals("Calm", cells[3])
        assertEquals("Egg white", cells[4])
        assertEquals("Protected", cells[5])
        assertEquals("Positive", cells[6])
        assertEquals("1500", cells[7])
        assertEquals("36.6", cells[8])
        assertEquals("62.5", cells[9])
        assertEquals("Felt good", cells[10])
    }

    @Test
    fun logsCsvLeavesEmptyFieldsBlank() {
        val log = DayLog(date = day)
        val cells = CsvExport.logsCsv(listOf(log)).trim().lines()[1].split(",")
        assertEquals(11, cells.size)
        assertEquals("", cells[1])
        assertEquals("", cells[6])
        assertEquals("", cells[9])
    }

    @Test
    fun csvEscapesCommasQuotesAndNewlines() {
        val log = DayLog(date = day, note = "a,b \"quoted\"\nnext line")
        val row = CsvExport.logsCsv(listOf(log)).trim().lines().last()
        assertTrue(row.endsWith(",\"a,b \"\"quoted\"\"\nnext line\""))
    }

    @Test
    fun csvQuotesFieldWithLeadingOrTrailingSpace() {
        val log = DayLog(date = day, note = " padded ")
        val row = CsvExport.logsCsv(listOf(log)).trim().lines().last()
        assertTrue(row.endsWith(",\" padded \""))
    }

    @Test
    fun cyclesCsvStartsWithHeader() {
        val csv = CsvExport.cyclesCsv(emptyList(), day)
        assertEquals(CsvExport.CYCLES_HEADER, csv.lineSequence().first())
    }

    @Test
    fun cyclesCsvListsEachCycle() {
        val cycles = listOf(
            CycleRecord(
                start = LocalDate.of(2026, 1, 1),
                end = LocalDate.of(2026, 1, 29),
                periodLength = 5,
                cycleLength = 28,
                ovulated = true
            ),
            CycleRecord(
                start = LocalDate.of(2026, 1, 29),
                end = null,
                periodLength = 4,
                cycleLength = null,
                ovulated = true
            )
        )
        val lines = CsvExport.cyclesCsv(cycles, day).trim().lines()
        assertEquals(3, lines.size)
        assertEquals("2026-01-01,2026-01-29,5,28,Yes", lines[1])
        assertEquals("2026-01-29,,4,,Yes", lines[2])
    }

    @Test
    fun cyclesCsvUsesNoForMissingOvulation() {
        val cycles = listOf(
            CycleRecord(
                start = LocalDate.of(2026, 1, 1),
                end = LocalDate.of(2026, 1, 29),
                periodLength = 5,
                cycleLength = 28,
                ovulated = false
            )
        )
        assertEquals("2026-01-01,2026-01-29,5,28,No", CsvExport.cyclesCsv(cycles, day).trim().lines()[1])
    }
}
