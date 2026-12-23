package com.mangotini.willow.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CsvExportTest {

    private fun date(text: String): LocalDate = LocalDate.parse(text)

    private fun log(
        dateText: String,
        flow: FlowLevel? = null,
        symptoms: Set<String> = emptySet(),
        moods: Set<String> = emptySet(),
        discharge: String? = null,
        sex: String? = null,
        ovulationTest: String? = null,
        waterMl: Int? = null,
        temperatureC: Double? = null,
        weightKg: Double? = null,
        note: String = ""
    ) = DayLog(
        date = date(dateText),
        flow = flow,
        symptoms = symptoms,
        moods = moods,
        discharge = discharge,
        sex = sex,
        ovulationTest = ovulationTest,
        waterMl = waterMl,
        temperatureC = temperatureC,
        weightKg = weightKg,
        note = note
    )

    @Test
    fun escape_quotesOnlyWhenNeeded() {
        assertEquals("plain", CsvExport.escape("plain"))
        assertEquals("\"a, b\"", CsvExport.escape("a, b"))
        assertEquals("\"say \"\"hi\"\"\"", CsvExport.escape("say \"hi\""))
        assertEquals("\"line 1\nline 2\"", CsvExport.escape("line 1\nline 2"))
        assertEquals("\"line 1\rline 2\"", CsvExport.escape("line 1\rline 2"))
        assertEquals("", CsvExport.escape(""))
    }

    @Test
    fun logsCsv_emptyList_returnsHeaderOnly() {
        assertEquals(
            "date,flow,is_period_day,symptoms,moods,discharge,sex,ovulation_test,water_ml,temperature_c,weight_kg," +
                "sleep_hours,exercise_minutes,cravings,appetite,headache,back_pain,breast_tenderness,skin," +
                "digestion,libido,medication,temperature_evening_c,menopause_signs,appointment,note\n",
            CsvExport.logsCsv(emptyList())
        )
    }

    @Test
    fun logsCsv_writesAllColumnsForAFullDay() {
        val csv = CsvExport.logsCsv(
            listOf(
                log(
                    dateText = "2026-12-08",
                    flow = FlowLevel.MEDIUM,
                    symptoms = setOf("Cramps", "Bloating"),
                    moods = setOf("Calm", "Low energy"),
                    discharge = "Egg white",
                    sex = "Protected",
                    ovulationTest = "Positive",
                    waterMl = 1500,
                    temperatureC = 36.6,
                    weightKg = 61.8,
                    note = "Felt good"
                )
            )
        )
        val lines = csv.trimEnd('\n').split("\n")
        assertEquals(2, lines.size)
        assertEquals(
            "2026-12-08,Medium,yes,Bloating; Cramps,Calm; Low energy,Egg white,Protected,Positive,1500,36.6,61.8" +
                ",".repeat(15) + "Felt good",
            lines[1]
        )
    }

    @Test
    fun logsCsv_spottingIsNotAPeriodDay() {
        val csv = CsvExport.logsCsv(listOf(log("2026-12-10", flow = FlowLevel.SPOTTING)))
        val row = csv.trimEnd('\n').split("\n")[1]
        assertEquals("2026-12-10,Spotting,no" + ",".repeat(23), row)
    }

    @Test
    fun logsCsv_leavesMissingValuesEmpty() {
        val csv = CsvExport.logsCsv(listOf(log("2026-12-11", flow = FlowLevel.LIGHT)))
        val row = csv.trimEnd('\n').split("\n")[1]
        assertEquals("2026-12-11,Light,yes" + ",".repeat(23), row)
    }

    @Test
    fun logsCsv_quotesNotesWithCommasQuotesAndNewlines() {
        val csv = CsvExport.logsCsv(
            listOf(log("2026-12-12", note = "Tired, a bit \"off\".\nEarly night."))
        )
        assertTrue(csv.contains(",\"Tired, a bit \"\"off\"\".\nEarly night.\"\n"))
    }

    @Test
    fun logsCsv_sortsByDateOldestFirst() {
        val csv = CsvExport.logsCsv(
            listOf(
                log("2026-12-20", flow = FlowLevel.LIGHT),
                log("2026-12-01", flow = FlowLevel.HEAVY),
                log("2026-12-10", flow = FlowLevel.MEDIUM)
            )
        )
        val rows = csv.trimEnd('\n').split("\n").drop(1)
        assertEquals(listOf("2026-12-01", "2026-12-10", "2026-12-20"), rows.map { it.substringBefore(',') })
    }

    @Test
    fun cyclesCsv_writesCompleteAndCurrentCyclesOldestFirst() {
        val cycles = listOf(
            CycleRecord(date("2026-11-28"), 5, null, null),
            CycleRecord(date("2026-10-31"), 5, 28, date("2026-11-27")),
            CycleRecord(date("2026-10-03"), 4, 28, date("2026-10-30"))
        )
        val csv = CsvExport.cyclesCsv(cycles)
        val lines = csv.trimEnd('\n').split("\n")
        assertEquals("cycle_start,cycle_start_weekday,cycle_end,cycle_length_days,period_length_days,status", lines[0])
        // 3 Oct 2026 is a Saturday, 31 Oct 2026 is a Saturday, 28 Nov 2026 is a Saturday.
        assertEquals("2026-10-03,S,2026-10-30,28,4,complete", lines[1])
        assertEquals("2026-10-31,S,2026-11-27,28,5,complete", lines[2])
        assertEquals("2026-11-28,S,,,5,current", lines[3])
    }

    @Test
    fun cyclesCsv_emptyList_returnsHeaderOnly() {
        val csv = CsvExport.cyclesCsv(emptyList())
        assertEquals("cycle_start,cycle_start_weekday,cycle_end,cycle_length_days,period_length_days,status\n", csv)
        assertFalse(csv.contains("current"))
    }

    @Test
    fun fileNamesContainTheDate() {
        val today = date("2026-12-23")
        assertEquals("willow-daily-logs-2026-12-23.csv", CsvExport.logsFileName(today))
        assertEquals("willow-cycle-history-2026-12-23.csv", CsvExport.cyclesFileName(today))
    }
}
