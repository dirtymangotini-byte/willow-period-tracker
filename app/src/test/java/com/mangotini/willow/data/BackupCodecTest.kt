package com.mangotini.willow.data

import com.mangotini.willow.domain.DayLog
import com.mangotini.willow.domain.FlowLevel
import com.mangotini.willow.domain.Goal
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class BackupCodecTest {

    private fun date(text: String): LocalDate = LocalDate.parse(text)

    private val profile = UserProfile(
        onboarded = true,
        goal = Goal.TRYING_TO_CONCEIVE,
        lastPeriodStart = date("2026-11-28"),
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
            date = date("2026-11-28"),
            flow = FlowLevel.HEAVY,
            symptoms = setOf("Cramps", "Bloating"),
            moods = setOf("Low energy"),
            waterMl = 1250,
            note = "First day"
        ),
        DayLog(
            date = date("2026-12-08"),
            discharge = "Egg white",
            sex = "Protected",
            ovulationTest = "Positive",
            temperatureC = 36.6,
            weightKg = 61.8,
            note = "Tired, a bit \"off\".\nEarly night – café"
        ),
        DayLog(
            date = date("2026-12-10"),
            flow = FlowLevel.SPOTTING,
            symptoms = setOf("Headache"),
            moods = setOf("Calm", "Irritable")
        )
    )

    private fun success(result: BackupParseResult): BackupData {
        assertTrue("Expected success but got $result", result is BackupParseResult.Success)
        return (result as BackupParseResult.Success).data
    }

    private fun errorText(result: BackupParseResult): String {
        assertTrue("Expected an error but got $result", result is BackupParseResult.Error)
        return (result as BackupParseResult.Error).message
    }

    // ---------------------------------------------------------------- encode / decode

    @Test
    fun encode_thenDecode_roundTripsEverything() {
        val text = BackupCodec.encode(profile, reminders, logs)

        val data = success(BackupCodec.decode(text))

        assertEquals(profile, data.profile)
        assertEquals(reminders, data.reminders)
        assertEquals(logs.sortedBy { it.date }, data.logs)
    }

    @Test
    fun encode_hasFormatAndVersion() {
        val root = JSONObject(BackupCodec.encode(profile, reminders, logs))
        assertEquals("willow-backup", root.getString("format"))
        assertEquals(1, root.getInt("version"))
        assertEquals(3, root.getJSONArray("logs").length())
    }

    @Test
    fun encode_sortsLogsByDate() {
        val reversed = logs.reversed()
        val data = success(BackupCodec.decode(BackupCodec.encode(profile, reminders, reversed)))
        assertEquals(listOf(date("2026-11-28"), date("2026-12-08"), date("2026-12-10")), data.logs.map { it.date })
    }

    @Test
    fun decode_setsOnboardedTrue() {
        val data = success(BackupCodec.decode(BackupCodec.encode(profile, reminders, logs)))
        assertTrue(data.profile.onboarded)
    }

    @Test
    fun backupFileName_containsDate() {
        assertEquals("willow-backup-2026-12-23.json", BackupCodec.backupFileName(date("2026-12-23")))
    }

    // ---------------------------------------------------------------- bad input

    @Test
    fun decode_rejectsPlainText() {
        val message = errorText(BackupCodec.decode("hello, this is not json"))
        assertTrue(message.contains("not a Willow backup"))
    }

    @Test
    fun decode_rejectsEmptyText() {
        assertTrue(errorText(BackupCodec.decode("   ")).contains("empty"))
    }

    @Test
    fun decode_rejectsJsonFromAnotherApp() {
        val message = errorText(BackupCodec.decode("{\"format\":\"other-app\",\"version\":1,\"logs\":[]}"))
        assertTrue(message.contains("not a Willow backup"))
    }

    @Test
    fun decode_rejectsMissingVersion() {
        val message = errorText(BackupCodec.decode("{\"format\":\"willow-backup\",\"logs\":[]}"))
        assertTrue(message.contains("version"))
    }

    @Test
    fun decode_rejectsNewerVersion() {
        val newer = BackupCodec.encode(profile, reminders, logs)
            .replaceFirst("\"version\": 1", "\"version\": 99")
        val message = errorText(BackupCodec.decode(newer))
        assertTrue(message.contains("newer version"))
    }

    @Test
    fun decode_rejectsTooLargeFile() {
        val message = errorText(BackupCodec.decode("x".repeat(BackupCodec.MAX_CHARS + 1)))
        assertTrue(message.contains("too large"))
    }

    // ---------------------------------------------------------------- forgiving decoding

    @Test
    fun decode_missingSections_usesSafeDefaults() {
        val data = success(BackupCodec.decode("{\"format\":\"willow-backup\",\"version\":1}"))
        assertTrue(data.logs.isEmpty())
        assertTrue(data.profile.onboarded)
        assertEquals(Goal.TRACK_CYCLE, data.profile.goal)
        assertEquals(28, data.profile.averageCycleLength)
        assertEquals(5, data.profile.periodLength)
        assertEquals(14, data.profile.lutealPhase)
        assertEquals(ReminderSettings(), data.reminders)
    }

    @Test
    fun decode_clampsOutOfRangeNumbers() {
        val json = """
            {
              "format": "willow-backup",
              "version": 1,
              "profile": {
                "goal": "TRYING_TO_CONCEIVE",
                "lastPeriodStart": "2026-11-28",
                "averageCycleLength": 999,
                "periodLength": 0,
                "lutealPhase": 99
              },
              "reminders": {
                "dailyLogEnabled": true,
                "dailyLogMinutes": 99999,
                "periodEnabled": true,
                "periodDaysBefore": 50
              },
              "logs": []
            }
        """.trimIndent()
        val data = success(BackupCodec.decode(json))
        assertEquals(45, data.profile.averageCycleLength)
        assertEquals(1, data.profile.periodLength)
        assertEquals(16, data.profile.lutealPhase)
        assertEquals(23 * 60 + 59, data.reminders.dailyLogMinutes)
        assertEquals(7, data.reminders.periodDaysBefore)
        assertTrue(data.reminders.dailyLogEnabled)
    }

    @Test
    fun decode_skipsBadRowsAndUnknownValues() {
        val json = """
            {
              "format": "willow-backup",
              "version": 1,
              "profile": { "lastPeriodStart": "not-a-date", "goal": "SOMETHING_ELSE" },
              "logs": [
                { "date": "not-a-date", "flow": "LIGHT" },
                "not an object",
                { "date": "2026-12-01", "flow": "SUPER_HEAVY", "waterMl": 999999, "symptoms": ["Cramps", "", null] },
                { "date": "2026-12-02", "note": "Only a note" },
                { "date": "2026-12-03" }
              ]
            }
        """.trimIndent()
        val data = success(BackupCodec.decode(json))
        assertEquals(Goal.TRACK_CYCLE, data.profile.goal)
        assertEquals(2, data.logs.size)
        val first = data.logs[0]
        assertEquals(date("2026-12-01"), first.date)
        assertEquals(null, first.flow)
        assertEquals(5000, first.waterMl)
        assertEquals(setOf("Cramps"), first.symptoms)
        assertEquals("Only a note", data.logs[1].note)
    }

    @Test
    fun decode_duplicateDates_lastOneWins() {
        val json = """
            {
              "format": "willow-backup",
              "version": 1,
              "profile": { "lastPeriodStart": "2026-11-28" },
              "logs": [
                { "date": "2026-12-01", "flow": "LIGHT", "note": "first" },
                { "date": "2026-12-01", "flow": "HEAVY", "note": "second" }
              ]
            }
        """.trimIndent()
        val data = success(BackupCodec.decode(json))
        assertEquals(1, data.logs.size)
        assertEquals(FlowLevel.HEAVY, data.logs[0].flow)
        assertEquals("second", data.logs[0].note)
    }
}
