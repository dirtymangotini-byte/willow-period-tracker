package com.mangotini.willow.data

import com.mangotini.willow.domain.DayLog
import com.mangotini.willow.domain.FlowLevel
import com.mangotini.willow.domain.Goal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class BackupCodecTest {

    private val profile = UserProfile(
        onboarded = true,
        goal = Goal.PREGNANCY,
        lastPeriodStart = LocalDate.of(2026, 2, 20),
        averageCycleLength = 30,
        periodLength = 5,
        lutealPhase = 13
    )

    private val reminders = ReminderSettings(
        dailyLogEnabled = true,
        dailyLogMinutes = 21 * 60 + 30,
        periodEnabled = true,
        periodDaysBefore = 3
    )

    private val logs = listOf(
        DayLog(
            date = LocalDate.of(2026, 2, 20),
            flow = FlowLevel.MEDIUM,
            symptoms = setOf("Cramps", "Headache"),
            moods = setOf("Low"),
            discharge = "Creamy",
            sex = "Protected",
            ovulationTest = "Negative",
            waterMl = 1500,
            temperatureC = 36.55,
            weightKg = 62.4,
            note = "Day one, " + "\"quoted\""
        ),
        DayLog(date = LocalDate.of(2026, 2, 21), flow = FlowLevel.SPOTTING, note = "Light spotting")
    )

    @Test
    fun roundTripKeepsEverything() {
        val text = BackupCodec.encode(profile, reminders, logs)
        val result = BackupCodec.decode(text)
        assertTrue(result is BackupParseResult.Success)
        val data = (result as BackupParseResult.Success).data
        assertEquals(profile, data.profile)
        assertEquals(reminders, data.reminders)
        assertEquals(logs, data.logs)
    }

    @Test
    fun encodedTextNamesFormatAndVersion() {
        val text = BackupCodec.encode(profile, reminders, logs)
        assertTrue(text.contains("\"format\": \"willow-backup\""))
        assertTrue(text.contains("\"version\": 1"))
    }

    @Test
    fun backupFileNameUsesDate() {
        assertEquals("willow-backup-2026-03-01.json", BackupCodec.backupFileName(LocalDate.of(2026, 3, 1)))
    }

    @Test
    fun emptyBackupRoundTrips() {
        val text = BackupCodec.encode(profile, reminders, emptyList())
        val data = (BackupCodec.decode(text) as BackupParseResult.Success).data
        assertEquals(emptyList<DayLog>(), data.logs)
    }

    @Test
    fun logsAreSortedByDate() {
        val text = BackupCodec.encode(profile, reminders, logs.reversed())
        val data = (BackupCodec.decode(text) as BackupParseResult.Success).data
        assertEquals(listOf(LocalDate.of(2026, 2, 20), LocalDate.of(2026, 2, 21)), data.logs.map { it.date })
    }

    @Test
    fun plainTextIsRefused() {
        val result = BackupCodec.decode("hello, this is not a backup")
        assertTrue(result is BackupParseResult.Error)
        assertTrue((result as BackupParseResult.Error).message.contains("not a Willow backup"))
    }

    @Test
    fun emptyTextIsRefused() {
        val result = BackupCodec.decode("   \n  ")
        assertTrue(result is BackupParseResult.Error)
        assertTrue((result as BackupParseResult.Error).message.contains("empty"))
    }

    @Test
    fun otherJsonIsRefused() {
        val result = BackupCodec.decode("{\"format\":\"something-else\",\"version\":1}")
        assertTrue(result is BackupParseResult.Error)
    }

    @Test
    fun futureVersionIsRefused() {
        val result = BackupCodec.decode("{\"format\":\"willow-backup\",\"version\":99}")
        assertTrue(result is BackupParseResult.Error)
        assertTrue((result as BackupParseResult.Error).message.contains("newer version"))
    }

    @Test
    fun missingVersionIsRefused() {
        val result = BackupCodec.decode("{\"format\":\"willow-backup\"}")
        assertTrue(result is BackupParseResult.Error)
    }

    @Test
    fun tooLargeTextIsRefused() {
        val result = BackupCodec.decode("x".repeat(BackupCodec.MAX_CHARS + 1))
        assertTrue(result is BackupParseResult.Error)
        assertTrue((result as BackupParseResult.Error).message.contains("too large"))
    }

    @Test
    fun badLogRowsAreSkipped() {
        val text = """
            {"format":"willow-backup","version":1,"logs":[
              {"date":"not-a-date","flow":"LIGHT"},
              42,
              {"date":"2026-02-20","flow":"MEDIUM"},
              {"date":"2026-02-21"}
            ]}
        """.trimIndent()
        val data = (BackupCodec.decode(text) as BackupParseResult.Success).data
        assertEquals(1, data.logs.size)
        assertEquals(LocalDate.of(2026, 2, 20), data.logs[0].date)
        assertEquals(FlowLevel.MEDIUM, data.logs[0].flow)
    }

    @Test
    fun missingProfileAndRemindersUseDefaults() {
        val text = "{\"format\":\"willow-backup\",\"version\":1}"
        val data = (BackupCodec.decode(text) as BackupParseResult.Success).data
        assertTrue(data.profile.onboarded)
        assertEquals(28, data.profile.averageCycleLength)
        assertEquals(5, data.profile.periodLength)
        assertEquals(14, data.profile.lutealPhase)
        assertFalse(data.reminders.dailyLogEnabled)
        assertEquals(20 * 60, data.reminders.dailyLogMinutes)
        assertFalse(data.reminders.periodEnabled)
        assertEquals(2, data.reminders.periodDaysBefore)
    }

    @Test
    fun outOfRangeNumbersAreClamped() {
        val text = """
            {"format":"willow-backup","version":1,
             "profile":{"averageCycleLength":500,"periodLength":-3,"lutealPhase":99},
             "reminders":{"dailyLogMinutes":99999,"periodDaysBefore":40},
             "logs":[{"date":"2026-02-20","waterMl":9999999,"temperatureC":-5,"weightKg":0}]}
        """.trimIndent()
        val data = (BackupCodec.decode(text) as BackupParseResult.Success).data
        assertTrue(data.profile.averageCycleLength <= 90)
        assertTrue(data.profile.periodLength >= 1)
        assertTrue(data.profile.lutealPhase <= 20)
        assertTrue(data.reminders.dailyLogMinutes in 0..(23 * 60 + 59))
        assertTrue(data.reminders.periodDaysBefore in 1..7)
        val log = data.logs.single()
        assertEquals(5000, log.waterMl)
        assertEquals(null, log.temperatureC)
        assertEquals(null, log.weightKg)
    }

    @Test
    fun duplicateDatesKeepTheLastRow() {
        val text = """
            {"format":"willow-backup","version":1,"logs":[
              {"date":"2026-02-20","flow":"LIGHT"},
              {"date":"2026-02-20","flow":"HEAVY"}
            ]}
        """.trimIndent()
        val data = (BackupCodec.decode(text) as BackupParseResult.Success).data
        assertEquals(FlowLevel.HEAVY, data.logs.single().flow)
    }

    @Test
    fun bomAndWhitespaceAreAccepted() {
        val text = "\uFEFF" + BackupCodec.encode(profile, reminders, logs) + "\n"
        assertTrue(BackupCodec.decode(text) is BackupParseResult.Success)
    }
}
