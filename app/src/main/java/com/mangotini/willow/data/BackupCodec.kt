package com.mangotini.willow.data

import com.mangotini.willow.R
import com.mangotini.willow.domain.ContraceptionMethod
import com.mangotini.willow.domain.CycleContext
import com.mangotini.willow.domain.CyclePredictor
import com.mangotini.willow.domain.CycleRegularity
import com.mangotini.willow.domain.DatingMethod
import com.mangotini.willow.domain.OnboardingContraception
import com.mangotini.willow.domain.DayLog
import com.mangotini.willow.domain.FlowLevel
import com.mangotini.willow.domain.Goal
import com.mangotini.willow.domain.HygieneReminder
import com.mangotini.willow.domain.LogOptions
import com.mangotini.willow.domain.PillMark
import com.mangotini.willow.domain.PillPack
import com.mangotini.willow.domain.PregnantRange
import com.mangotini.willow.text.AppStrings
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/** Everything a backup file holds. */
data class BackupData(
    val profile: UserProfile,
    val reminders: ReminderSettings,
    val logs: List<DayLog>,
    /** Pregnant date ranges. Empty for older backup files that do not hold them. */
    val pregnantRanges: List<PregnantRange> = emptyList(),
    /** Pill pack, pill marks, contraception methods and hygiene reminders (1.8.0). */
    val pillPack: PillPack? = null,
    val pillMarks: Map<LocalDate, PillMark> = emptyMap(),
    val contraception: List<ContraceptionMethod> = emptyList(),
    val hygiene: List<HygieneReminder> = HygieneReminder.defaults()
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

    fun encode(
        profile: UserProfile,
        reminders: ReminderSettings,
        logs: List<DayLog>,
        pregnantRanges: List<PregnantRange> = emptyList(),
        pillPack: PillPack? = null,
        pillMarks: Map<LocalDate, PillMark> = emptyMap(),
        contraception: List<ContraceptionMethod> = emptyList(),
        hygiene: List<HygieneReminder> = HygieneReminder.defaults()
    ): String {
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
                put("cycleContext", profile.cycleContext.name)
                put("pregnancyDueDate", profile.pregnancyDueDate?.toString() ?: JSONObject.NULL)
                put("pregnancyDatingMethod", profile.pregnancyDatingMethod)
                put("pregnancyDatingInput", profile.pregnancyDatingInput?.toString() ?: JSONObject.NULL)
                put("plans", ProfileRepository.encodePlans(profile.plans))
                put("reliefEntries", ProfileRepository.encodeRelief(profile.reliefEntries))
                put("people", ProfileRepository.encodePeople(profile.people))
                put("activePersonId", profile.activePersonId ?: JSONObject.NULL)
                put("regularity", profile.regularity)
                put("onboardingContraception", profile.onboardingContraception)
                put("onboardingConditions", JSONArray(profile.onboardingConditions.sorted().toList()))
                put("baselineSymptoms", JSONArray(profile.baselineSymptoms.sorted().toList()))
                put("ageConfirmed", profile.ageConfirmed)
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
                    put("sexNote", log.sexNote)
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
                    put("clots", log.clots ?: JSONObject.NULL)
                    put("symptomDetails", JSONObject().apply {
                        for ((name, d) in log.symptomDetails) {
                            if (d.isEmpty) continue
                            put(name, JSONObject().apply {
                                put("severity", d.severity ?: JSONObject.NULL)
                                put("limited", d.limitedRoutine)
                            })
                        }
                    })
                    put("intimacyEvents", JSONArray(log.intimacyEvents.sorted().toList()))
                    put("movementTypes", JSONArray(log.movementTypes.sorted().toList()))
                    put("lifestyle", JSONArray(log.lifestyle.sorted().toList()))
                    put("sleepQuality", log.sleepQuality ?: JSONObject.NULL)
                    put("contraception", JSONArray(log.contraception.sorted().toList()))
                    put("care", JSONArray(log.care.sorted().toList()))
                    put("completeCheckIn", log.completeCheckIn)
                    put("author", log.author)
                    put("provenance", com.mangotini.willow.domain.ProvenanceRules.encode(log.provenance))
                }
            )
        }
        root.put("logs", logArray)

        val rangeArray = JSONArray()
        for (range in pregnantRanges.filter { it.isValid }.sortedBy { it.start }) {
            rangeArray.put(
                JSONObject().apply {
                    put("start", range.start.toString())
                    put("end", range.end?.toString() ?: JSONObject.NULL)
                }
            )
        }
        root.put("pregnantRanges", rangeArray)
        root.put("pillPack", pillPack?.let { pack ->
            JSONObject().apply {
                put("start", pack.startDate.toString())
                put("size", pack.packSize)
            }
        } ?: JSONObject.NULL)
        root.put("pillMarks", ProfileRepository.encodePillMarks(pillMarks))
        root.put("contraception", ProfileRepository.encodeContraception(contraception))
        root.put("hygiene", ProfileRepository.encodeHygiene(hygiene))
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
            return BackupParseResult.Error(AppStrings.get(R.string.backup_too_large))
        }
        val trimmed = text.trim().removePrefix("\uFEFF")
        if (trimmed.isEmpty()) {
            return BackupParseResult.Error(AppStrings.get(R.string.backup_empty))
        }
        val root = try {
            JSONObject(trimmed)
        } catch (e: Exception) {
            return BackupParseResult.Error(AppStrings.get(R.string.backup_not_backup))
        }
        if (root.optString("format") != FORMAT) {
            return BackupParseResult.Error(AppStrings.get(R.string.backup_not_backup))
        }
        val version = root.optInt("version", 0)
        if (version < 1) {
            return BackupParseResult.Error(AppStrings.get(R.string.backup_no_version))
        }
        if (version > VERSION) {
            return BackupParseResult.Error(AppStrings.get(R.string.backup_newer_version))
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
            cycleContext = CycleContext.entries.firstOrNull { it.name == profileObj?.stringOrNull("cycleContext") } ?: CycleContext.NONE,
            pregnancyDueDate = profileObj?.stringOrNull("pregnancyDueDate")
                ?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
            pregnancyDatingMethod = profileObj?.stringOrNull("pregnancyDatingMethod") ?: DatingMethod.LMP.name,
            pregnancyDatingInput = profileObj?.stringOrNull("pregnancyDatingInput")
                ?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
            plans = ProfileRepository.decodePlans(profileObj?.optString("plans").orEmpty()),
            reliefEntries = ProfileRepository.decodeRelief(profileObj?.optString("reliefEntries").orEmpty()),
            people = ProfileRepository.decodePeople(profileObj?.optString("people").orEmpty()),
            activePersonId = profileObj?.stringOrNull("activePersonId"),
            regularity = profileObj?.stringOrNull("regularity") ?: CycleRegularity.UNSURE.name,
            onboardingContraception = profileObj?.stringOrNull("onboardingContraception")
                ?: OnboardingContraception.PREFER_NOT_TO_SAY.name,
            onboardingConditions = profileObj?.stringSet("onboardingConditions") ?: emptySet(),
            baselineSymptoms = profileObj?.stringSet("baselineSymptoms") ?: emptySet(),
            ageConfirmed = profileObj?.optBoolean("ageConfirmed", false) ?: false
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
                    sexNote = (obj.stringOrNull("sexNote") ?: "").take(LogOptions.SEX_NOTE_MAX),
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
                    note = (obj.stringOrNull("note") ?: "").take(MAX_NOTE_LENGTH),
                    clots = obj.stringOrNull("clots")?.take(40),
                    symptomDetails = obj.optJSONObject("symptomDetails")?.let { details ->
                        val out = linkedMapOf<String, com.mangotini.willow.domain.SymptomDetail>()
                        val keys = details.keys()
                        while (keys.hasNext()) {
                            val name = keys.next()
                            val d = details.optJSONObject(name) ?: continue
                            val severity = d.optInt("severity", 0).takeIf { it in 1..3 }
                            val limited = d.optBoolean("limited", false)
                            out[name.take(60)] = com.mangotini.willow.domain.SymptomDetail(severity, limited)
                        }
                        out
                    } ?: emptyMap(),
                    intimacyEvents = obj.stringSet("intimacyEvents"),
                    movementTypes = obj.stringSet("movementTypes"),
                    lifestyle = obj.stringSet("lifestyle"),
                    sleepQuality = obj.stringOrNull("sleepQuality")?.take(40),
                    contraception = obj.stringSet("contraception"),
                    care = obj.stringSet("care"),
                    completeCheckIn = obj.optBoolean("completeCheckIn", false),
                    author = (obj.stringOrNull("author") ?: "").take(40),
                    provenance = com.mangotini.willow.domain.ProvenanceRules.decode(obj.stringOrNull("provenance"))
                )
                if (log.hasAnything) byDate[date] = log
            }
        }

        val pregnantRanges = mutableListOf<PregnantRange>()
        val rangeArray = root.optJSONArray("pregnantRanges")
        if (rangeArray != null) {
            for (i in 0 until rangeArray.length()) {
                val obj = rangeArray.optJSONObject(i) ?: continue
                val start = obj.stringOrNull("start")
                    ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                    ?: continue
                val end = obj.stringOrNull("end")
                    ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                PregnantRange.of(start, end)?.let { pregnantRanges += it }
            }
        }

        val pillPack = root.optJSONObject("pillPack")?.let { obj ->
            val start = obj.stringOrNull("start")?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            val size = obj.optInt("size", 28).coerceIn(PillPack.MIN_SIZE, PillPack.MAX_SIZE)
            if (start == null) null else PillPack(start, size)
        }

        return BackupParseResult.Success(
            BackupData(
                profile = profile,
                reminders = reminders,
                logs = byDate.values.sortedBy { it.date },
                pregnantRanges = pregnantRanges.sortedBy { it.start },
                pillPack = pillPack,
                pillMarks = ProfileRepository.decodePillMarks(root.optString("pillMarks")),
                contraception = ProfileRepository.decodeContraception(root.optString("contraception")),
                hygiene = ProfileRepository.decodeHygiene(root.optString("hygiene"))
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
