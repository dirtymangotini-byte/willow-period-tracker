package com.mangotini.willow.data

import com.mangotini.willow.domain.CyclePredictor
import com.mangotini.willow.domain.DayLog
import com.mangotini.willow.domain.FlowLevel
import com.mangotini.willow.domain.Goal
import com.mangotini.willow.domain.LogOptions
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/** Everything a backup file holds. */
data class BackupData(
    val profile: UserProfile,
    val reminders: ReminderSettings,
    val logs: List<DayLog>
)

sealed interface BackupParseResult {
    data class Success(val data: BackupData) : BackupParseResult
    data class Error(val message: String) : BackupParseResult
}

/**
 * Turns all local data into a readable JSON backup file, and reads it back again.
 * Restoring is a full replace: the caller decides when to apply [BackupData].
 */
object BackupCodec {

    const val FORMAT = "willow-backup"
    const val VERSION = 1

    /** Backups larger than this are refused. A few thousand logs stay far below it. */
    const val MAX_CHARS = 2_000_000

    private const val MAX_NOTE_LENGTH = 1000
    private const val DEFAULT_CYCLE_LENGTH = 28
    private const val DEFAULT_PERIOD_LENGTH = 5
    private const val DEFAULT_LUTEAL_PHASE = 14
    private const val DEFAULT_REMINDER_MINUTES = 20 * 60
    private const val DEFAULT_PERIOD_DAYS_BEFORE = 2

    fun encode(profile: UserProfile, reminders: ReminderSettings, logs: List<DayLog>): String {
        val root = JSONObject()
        root.put("format", FORMAT)
        root.put("version", VERSION)

        root.put(
            "profile",
            JSONObject().apply {
                put("goal", profile.goal.name)
                put("lastPeriodStart", profile.lastPeriodStart.toString())
                put("averageCycleLength", profile.averageCycleLength)
                put("periodLength", profile.periodLength)
                put("lutealPhase", profile.lutealPhase)
                put("learnFromHistory", profile.learnFromHistory)
                put("pregnancyDueDate", profile.pregnancyDueDate?.toString() ?: JSONObject.NULL)
            }
        )

        root.put(
            "reminders",
            JSONObject().apply {
                put("dailyLogEnabled", reminders.dailyLogEnabled)
                put("dailyLogMinutes", reminders.dailyLogMinutes)
                put("periodEnabled", reminders.periodEnabled)
                put("periodDaysBefore", reminders.periodDaysBefore)
            }
        )

        val logArray = JSONArray()
        for (log in logs.sortedBy { it.date }) {
            logArray.put(
                JSONObject().apply {
                    put("date", log.date.toString())
                    put("flow", log.flow?.name ?: JSONObject.NULL)
                    put("symptoms", JSONArray(log.symptoms.sorted().toList()))
                    put("moods", JSONArray(log.moods.sorted().toList()))
                    put("discharge", log.discharge ?: JSONObject.NULL)
                    put("sex", log.sex ?: JSONObject.NULL)
                    put("ovulationTest", log.ovulationTest ?: JSONObject.NULL)
                    put("waterMl", log.waterMl ?: JSONObject.NULL)
                    put("temperatureC", log.temperatureC?.takeIf { it.isFinite() } ?: JSONObject.NULL)
                    put("weightKg", log.weightKg?.takeIf { it.isFinite() } ?: JSONObject.NULL)
                    put("sleepHours", log.sleepHours?.takeIf { it.isFinite() } ?: JSONObject.NULL)
                    put("exerciseMinutes", log.exerciseMinutes ?: JSONObject.NULL)
                    put("cravings", log.cravings ?: JSONObject.NULL)
                    put("appetite", log.appetite ?: JSONObject.NULL)
                    put("headache", log.headache ?: JSONObject.NULL)
                    put("backPain", log.backPain ?: JSONObject.NULL)
                    put("breastTenderness", log.breastTenderness ?: JSONObject.NULL)
                    put("skin", log.skin ?: JSONObject.NULL)
                    put("digestion", log.digestion ?: JSONObject.NULL)
                    put("libido", log.libido ?: JSONObject.NULL)
                    put("medication", log.medication ?: JSONObject.NULL)
                    put("temperatureEveningC", log.temperatureEveningC?.takeIf { it.isFinite() } ?: JSONObject.NULL)
                    put("menopauseSigns", JSONArray(log.menopauseSigns.sorted().toList()))
                    put("appointment", log.appointment ?: JSONObject.NULL)
                    put("note", log.note)
                }
            )
        }
        root.put("logs", logArray)
        return root.toString(2)
    }

    fun backupFileName(today: LocalDate): String = "willow-backup-$today.json"

    /**
     * Reads a backup file. Returns an [BackupParseResult.Error] with a plain-English message
     * when the text is not a Willow backup. Missing or odd values fall back to safe defaults
     * and out-of-range numbers are clamped, so one bad field does not throw the whole file away.
     */
    fun decode(text: String): BackupParseResult {
        if (text.length > MAX_CHARS) {
            return BackupParseResult.Error("This file is too large to be a Willow backup.")
        }
        val trimmed = text.trim().removePrefix("\uFEFF")
        if (trimmed.isEmpty()) {
            return BackupParseResult.Error("This file is empty, so it is not a Willow backup.")
        }
        val root = try {
            JSONObject(trimmed)
        } catch (e: Exception) {
            return BackupParseResult.Error("This file is not a Willow backup. Choose a file saved by Willow.")
        }
        if (root.optString("format") != FORMAT) {
            return BackupParseResult.Error("This file is not a Willow backup. Choose a file saved by Willow.")
        }
        val version = root.optInt("version", 0)
        if (version < 1) {
            return BackupParseResult.Error("This backup file has no valid version number, so Willow cannot read it.")
        }
        if (version > VERSION) {
            return BackupParseResult.Error("This backup was made by a newer version of Willow. Update the app, then try again.")
        }

        val profileObj = root.optJSONObject("profile")
        val profile = UserProfile(
            onboarded = true,
            goal = Goal.fromName(profileObj?.stringOrNull("goal")),
            lastPeriodStart = profileObj?.stringOrNull("lastPeriodStart")
                ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                ?: LocalDate.now(),
            averageCycleLength = (profileObj?.intOrNull("averageCycleLength") ?: DEFAULT_CYCLE_LENGTH)
                .coerceIn(CyclePredictor.MIN_CYCLE_LENGTH, CyclePredictor.MAX_CYCLE_LENGTH),
            periodLength = (profileObj?.intOrNull("periodLength") ?: DEFAULT_PERIOD_LENGTH)
                .coerceIn(CyclePredictor.MIN_PERIOD_LENGTH, CyclePredictor.MAX_PERIOD_LENGTH),
            lutealPhase = (profileObj?.intOrNull("lutealPhase") ?: DEFAULT_LUTEAL_PHASE)
                .coerceIn(CyclePredictor.MIN_LUTEAL_PHASE, CyclePredictor.MAX_LUTEAL_PHASE),
            learnFromHistory = profileObj?.optBoolean("learnFromHistory", true) ?: true,
            pregnancyDueDate = profileObj?.stringOrNull("pregnancyDueDate")
                ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        )

        val remindersObj = root.optJSONObject("reminders")
        val reminders = ReminderSettings(
            dailyLogEnabled = remindersObj?.optBoolean("dailyLogEnabled", false) ?: false,
            dailyLogMinutes = (remindersObj?.intOrNull("dailyLogMinutes") ?: DEFAULT_REMINDER_MINUTES)
                .coerceIn(0, 23 * 60 + 59),
            periodEnabled = remindersObj?.optBoolean("periodEnabled", false) ?: false,
            periodDaysBefore = (remindersObj?.intOrNull("periodDaysBefore") ?: DEFAULT_PERIOD_DAYS_BEFORE)
                .coerceIn(1, 7)
        )

        val byDate = LinkedHashMap<LocalDate, DayLog>()
        val logArray = root.optJSONArray("logs")
        if (logArray != null) {
            for (i in 0 until logArray.length()) {
                val obj = logArray.optJSONObject(i) ?: continue
                val date = obj.stringOrNull("date")
                    ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                    ?: continue
                val log = DayLog(
                    date = date,
                    flow = FlowLevel.fromName(obj.stringOrNull("flow")),
                    symptoms = obj.stringSet("symptoms"),
                    moods = obj.stringSet("moods"),
                    discharge = obj.stringOrNull("discharge"),
                    sex = obj.stringOrNull("sex"),
                    ovulationTest = obj.stringOrNull("ovulationTest"),
                    waterMl = obj.intOrNull("waterMl")?.coerceIn(0, LogOptions.WATER_MAX_ML),
                    temperatureC = obj.doubleOrNull("temperatureC")?.takeIf { it.isFinite() && it > 0 },
                    weightKg = obj.doubleOrNull("weightKg")?.takeIf { it.isFinite() && it > 0 },
                    sleepHours = obj.doubleOrNull("sleepHours")?.takeIf { it.isFinite() && it in 0.0..24.0 },
                    exerciseMinutes = obj.intOrNull("exerciseMinutes")?.coerceIn(0, LogOptions.EXERCISE_MAX_MINUTES),
                    cravings = obj.stringOrNull("cravings")?.take(40),
                    appetite = obj.stringOrNull("appetite")?.take(40),
                    headache = obj.intOrNull("headache")?.takeIf { it in 1..3 },
                    backPain = obj.intOrNull("backPain")?.takeIf { it in 1..3 },
                    breastTenderness = obj.intOrNull("breastTenderness")?.takeIf { it in 1..3 },
                    skin = obj.stringOrNull("skin")?.take(40),
                    digestion = obj.stringOrNull("digestion")?.take(40),
                    libido = obj.stringOrNull("libido")?.take(40),
                    medication = obj.stringOrNull("medication")?.take(200),
                    temperatureEveningC = obj.doubleOrNull("temperatureEveningC")?.takeIf { it.isFinite() && it > 0 },
                    menopauseSigns = obj.stringSet("menopauseSigns"),
                    appointment = obj.stringOrNull("appointment")?.take(200),
                    note = (obj.stringOrNull("note") ?: "").take(MAX_NOTE_LENGTH)
                )
                if (log.hasAnything) byDate[date] = log
            }
        }

        return BackupParseResult.Success(
            BackupData(
                profile = profile,
                reminders = reminders,
                logs = byDate.values.sortedBy { it.date }
            )
        )
    }

    private fun JSONObject.stringOrNull(key: String): String? =
        if (!has(key) || isNull(key)) null else optString(key)

    private fun JSONObject.intOrNull(key: String): Int? =
        if (!has(key) || isNull(key)) null else optInt(key)

    private fun JSONObject.doubleOrNull(key: String): Double? =
        if (!has(key) || isNull(key)) null else optDouble(key)

    private fun JSONObject.stringSet(key: String): Set<String> {
        val array = optJSONArray(key) ?: return emptySet()
        val out = LinkedHashSet<String>()
        for (i in 0 until array.length()) {
            val value = if (array.isNull(i)) null else array.optString(i)
            if (!value.isNullOrBlank()) out += value
        }
        return out
    }
}
