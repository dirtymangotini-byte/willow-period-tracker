package com.mangotini.willow.data

import com.mangotini.willow.domain.ClinicSummary
import com.mangotini.willow.domain.CyclePredictor
import com.mangotini.willow.domain.CycleProfile
import com.mangotini.willow.domain.CsvExport
import com.mangotini.willow.domain.DataSummary
import com.mangotini.willow.domain.DayLog
import com.mangotini.willow.domain.FlowLevel
import com.mangotini.willow.domain.Goal
import com.mangotini.willow.domain.LogGroup
import com.mangotini.willow.domain.LogOptions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Tests for life-stage modes, log groups and the rich optional log fields. */
class RichLogTest {

    private fun date(text: String): LocalDate = LocalDate.parse(text)

    private fun richLog(day: String = "2026-12-08") = DayLog(
        date = date(day),
        flow = FlowLevel.MEDIUM,
        sleepHours = 7.5,
        exerciseMinutes = 30,
        cravings = "Sweet",
        appetite = "High",
        headache = 2,
        backPain = 1,
        breastTenderness = 3,
        skin = "Spots",
        digestion = "Bloated",
        libido = "Low",
        medication = "Ibuprofen 200 mg",
        temperatureEveningC = 36.9,
        menopauseSigns = setOf("Hot flushes", "Night sweats"),
        appointment = "Midwife, 10:30",
        note = "Long day."
    )

    // ---------------------------------------------------------------- modes

    @Test
    fun fertilityWindowsShowOnlyInCycleAndTryingModes() {
        assertTrue(Goal.TRACK_CYCLE.showsFertility)
        assertTrue(Goal.TRYING_TO_CONCEIVE.showsFertility)
        assertFalse(Goal.CONTRACEPTION_ONLY.showsFertility)
        assertFalse(Goal.PREGNANCY.showsFertility)
        assertFalse(Goal.PERIMENOPAUSE.showsFertility)
    }

    @Test
    fun fertilityLogFieldsShowOnlyInTryingToConceive() {
        assertTrue(Goal.TRYING_TO_CONCEIVE.showsFertilityLog)
        for (goal in Goal.entries.filter { it != Goal.TRYING_TO_CONCEIVE }) {
            assertFalse("${goal.name} must not offer fertility log fields", goal.showsFertilityLog)
        }
    }

    @Test
    fun allFiveModesRoundTripFromTheirNames() {
        val expected = listOf("TRACK_CYCLE", "TRYING_TO_CONCEIVE", "CONTRACEPTION_ONLY", "PREGNANCY", "PERIMENOPAUSE")
        assertEquals(expected, Goal.entries.map { it.name })
        for (goal in Goal.entries) {
            assertEquals(goal, Goal.fromName(goal.name))
            assertTrue(goal.title.isNotBlank())
            assertTrue(goal.description.isNotBlank())
        }
        assertEquals(Goal.TRACK_CYCLE, Goal.fromName("OLD_MODE"))
        assertEquals(Goal.TRACK_CYCLE, Goal.fromName(null))
    }

    @Test
    fun switchingMode_neverLosesOrChangesTheLogs() {
        val logs = listOf(
            DayLog(date = date("2026-12-01"), flow = FlowLevel.HEAVY),
            richLog()
        )
        val profile = CycleProfile(date("2026-12-01"), 28, 5, 14)
        val periods = logs.filter { it.isPeriodDay }.map { it.date }
        for (goal in Goal.entries) {
            // Every mode can predict, summarise, chart and export the same logs.
            val prediction = CyclePredictor.predict(profile, periods, date("2026-12-08"))
            assertTrue(prediction.explanation.isNotBlank())
            val summary = DataSummary.build(goal, prediction, logs)
            assertTrue(summary.contains("Goal: ${goal.title}"))
            assertTrue(summary.contains("Daily logs (2)"))
            val report = ClinicSummary.build(goal, prediction, logs, date("2026-12-08"))
            assertTrue(report.sections.first().lines.joinToString(" ").contains("Goal in the app: ${goal.title}"))
            val csv = CsvExport.logsCsv(logs)
            assertTrue(csv.contains("2026-12-08"))
        }
        // The logs themselves are unchanged by building anything for a mode.
        assertEquals(2, logs.size)
        assertEquals(richLog().sleepHours, logs[1].sleepHours)
    }

    // ---------------------------------------------------------------- log groups

    @Test
    fun logGroups_parseNamesAndIgnoreUnknownOnes() {
        assertEquals(
            setOf(LogGroup.SLEEP, LogGroup.PAIN),
            LogGroup.fromNames(listOf("SLEEP", "PAIN", "NOPE", ""))
        )
        assertEquals(emptySet<LogGroup>(), LogGroup.fromNames(emptyList()))
        assertEquals(11, LogGroup.entries.size)
        for (group in LogGroup.entries) {
            assertTrue(group.label.isNotBlank())
            assertTrue(group.description.isNotBlank())
        }
    }

    @Test
    fun richFieldsAllCountAsLoggedContent() {
        for (field in listOf(
            richLog().copy(sleepHours = null).copy(exerciseMinutes = 0),
            DayLog(date = date("2026-12-01"), sleepHours = 8.0),
            DayLog(date = date("2026-12-01"), exerciseMinutes = 30),
            DayLog(date = date("2026-12-01"), cravings = "Sweet"),
            DayLog(date = date("2026-12-01"), appetite = "High"),
            DayLog(date = date("2026-12-01"), headache = 1),
            DayLog(date = date("2026-12-01"), backPain = 1),
            DayLog(date = date("2026-12-01"), breastTenderness = 1),
            DayLog(date = date("2026-12-01"), skin = "Dry"),
            DayLog(date = date("2026-12-01"), digestion = "Wind"),
            DayLog(date = date("2026-12-01"), libido = "High"),
            DayLog(date = date("2026-12-01"), medication = "Paracetamol"),
            DayLog(date = date("2026-12-01"), temperatureEveningC = 36.8),
            DayLog(date = date("2026-12-01"), menopauseSigns = setOf("Hot flushes")),
            DayLog(date = date("2026-12-01"), appointment = "Scan")
        )) {
            assertTrue("Expected hasAnything for $field", field.hasAnything)
        }
        assertFalse(DayLog(date = date("2026-12-01")).hasAnything)
    }

    @Test
    fun logOptions_labelsAreReadable() {
        assertTrue("Hot flushes" in LogOptions.menopauseSigns)
        assertEquals("Night sweats", LogOptions.menopauseSigns[1])
        assertEquals("None", LogOptions.exerciseLabel(0))
        assertEquals("90+ min", LogOptions.exerciseLabel(90))
        assertEquals("Mild", LogOptions.severityLabel(1))
        assertEquals("Severe", LogOptions.severityLabel(3))
        assertEquals("None", LogOptions.severityLabel(null))
    }

    // ---------------------------------------------------------------- storage, backup and export

    @Test
    fun entityRoundTrip_keepsEveryRichField() {
        val log = richLog()
        assertEquals(log, log.toEntity().toDomain())
    }

    @Test
    fun backupRoundTrip_keepsRichFieldsDueDateAndNewModes() {
        for (goal in Goal.entries) {
            val profile = UserProfile(
                onboarded = true,
                goal = goal,
                lastPeriodStart = date("2026-12-01"),
                pregnancyDueDate = date("2027-09-07")
            )
            val reminders = ReminderSettings(dailyLogEnabled = true, periodDaysBefore = 3)
            val logs = listOf(richLog())
            val decoded = BackupCodec.decode(BackupCodec.encode(profile, reminders, logs))
            assertTrue(decoded is BackupParseResult.Success)
            val data = (decoded as BackupParseResult.Success).data
            assertEquals(goal, data.profile.goal)
            assertEquals(date("2027-09-07"), data.profile.pregnancyDueDate)
            assertEquals(logs, data.logs)
        }
    }

    @Test
    fun backupWithoutNewFields_stillDecodesWithSafeDefaults() {
        // A backup file written before the rich log existed: no new keys and a plain goal.
        val old = """
            {
              "format": "willow-backup",
              "version": 1,
              "profile": { "goal": "TRYING_TO_CONCEIVE", "lastPeriodStart": "2026-12-01" },
              "reminders": { "dailyLogEnabled": false },
              "logs": [ { "date": "2026-12-01", "flow": "MEDIUM", "note": "Old note" } ]
            }
        """.trimIndent()
        val decoded = BackupCodec.decode(old)
        assertTrue(decoded is BackupParseResult.Success)
        val data = (decoded as BackupParseResult.Success).data
        assertEquals(Goal.TRYING_TO_CONCEIVE, data.profile.goal)
        assertNull(data.profile.pregnancyDueDate)
        assertEquals(1, data.logs.size)
        val log = data.logs[0]
        assertNull(log.sleepHours)
        assertNull(log.headache)
        assertNull(log.appointment)
        assertTrue(log.menopauseSigns.isEmpty())
        assertEquals("Old note", log.note)
    }

    @Test
    fun outOfRangeRichValuesInABackupAreClampedOrDropped() {
        val json = """
            {
              "format": "willow-backup",
              "version": 1,
              "profile": { "goal": "NOT_A_MODE", "lastPeriodStart": "2026-12-01" },
              "reminders": {},
              "logs": [ { "date": "2026-12-01", "sleepHours": 40, "headache": 9, "backPain": 0, "temperatureEveningC": -5 } ]
            }
        """.trimIndent()
        val data = (BackupCodec.decode(json) as BackupParseResult.Success).data
        assertEquals(Goal.TRACK_CYCLE, data.profile.goal)
        // Everything was invalid, so the empty day is not kept at all.
        assertTrue(data.logs.isEmpty())

        val mixed = """
            {
              "format": "willow-backup",
              "version": 1,
              "profile": { "goal": "PERIMENOPAUSE", "lastPeriodStart": "2026-12-01" },
              "reminders": {},
              "logs": [ { "date": "2026-12-01", "sleepHours": 40, "exerciseMinutes": 9999, "headache": 9, "backPain": 0, "temperatureEveningC": -5, "note": "kept" } ]
            }
        """.trimIndent()
        val kept = (BackupCodec.decode(mixed) as BackupParseResult.Success).data.logs.single()
        assertNull(kept.sleepHours)
        assertEquals(LogOptions.EXERCISE_MAX_MINUTES, kept.exerciseMinutes)
        assertNull(kept.headache)
        assertNull(kept.backPain)
        assertNull(kept.temperatureEveningC)
        assertEquals("kept", kept.note)
    }

    @Test
    fun summaryAndCsv_includeTheNewFields() {
        val log = richLog()
        val profile = CycleProfile(date("2026-12-01"), 28, 5, 14)
        val prediction = CyclePredictor.predict(profile, listOf(date("2026-12-01")), date("2026-12-08"))
        val summary = DataSummary.build(Goal.PERIMENOPAUSE, prediction, listOf(log))
        assertTrue(summary.contains("sleep: 7.5 h"))
        assertTrue(summary.contains("exercise: 30 min"))
        assertTrue(summary.contains("headache: Moderate"))
        assertTrue(summary.contains("perimenopause signs: Hot flushes, Night sweats"))
        assertTrue(summary.contains("appointment: Midwife, 10:30"))

        val csv = CsvExport.logsCsv(listOf(log))
        val row = csv.trimEnd('\n').split("\n")[1]
        assertTrue(row.contains("7.5"))
        assertTrue(row.contains("30"))
        assertTrue(row.contains("Moderate"))
        assertTrue(row.contains("Ibuprofen 200 mg"))
        assertTrue(row.contains("Hot flushes; Night sweats"))
        assertTrue(row.contains("Midwife, 10:30"))

        val report = ClinicSummary.build(Goal.PREGNANCY, prediction, listOf(log), date("2026-12-08"))
        val text = report.sections.joinToString("\n") { it.lines.joinToString("\n") }
        assertTrue(text.contains("Sleep logged on 1 days"))
        assertTrue(text.contains("Hot flushes 1"))
        assertTrue(text.contains("Medication logged on 1 day: Ibuprofen 200 mg"))
    }
}
