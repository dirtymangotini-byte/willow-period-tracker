package com.mangotini.willow.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.mangotini.willow.domain.ContraceptionKind
import com.mangotini.willow.domain.ContraceptionMethod
import com.mangotini.willow.domain.CycleContext
import com.mangotini.willow.domain.CycleProfile
import com.mangotini.willow.domain.DatedPlan
import com.mangotini.willow.domain.DatingMethod
import com.mangotini.willow.domain.DoseOutcome
import com.mangotini.willow.domain.OnboardingContraception
import com.mangotini.willow.domain.Person
import com.mangotini.willow.domain.PlanKind
import com.mangotini.willow.domain.ReliefEntry
import com.mangotini.willow.domain.ReliefOutcome
import com.mangotini.willow.domain.Goal
import com.mangotini.willow.domain.HygienePlan
import com.mangotini.willow.domain.HygieneProduct
import com.mangotini.willow.domain.HygieneReminder
import com.mangotini.willow.domain.LogGroup
import com.mangotini.willow.domain.PillMark
import com.mangotini.willow.domain.PillPack
import com.mangotini.willow.domain.NotificationStyle
import com.mangotini.willow.domain.PregnantRange
import com.mangotini.willow.domain.Pronouns
import com.mangotini.willow.domain.ReminderPlan
import com.mangotini.willow.domain.TrackingFor
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.time.DayOfWeek
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

private val Context.willowDataStore: DataStore<Preferences> by preferencesDataStore(name = "willow_profile")

data class UserProfile(
    val onboarded: Boolean = false,
    val goal: Goal = Goal.TRACK_CYCLE,
    val lastPeriodStart: LocalDate = LocalDate.now(),
    val averageCycleLength: Int = 28,
    val periodLength: Int = 5,
    val lutealPhase: Int = 14,
    val learnFromHistory: Boolean = true,
    /** Health context that widens the forecast range by a few days. Never a diagnosis. */
    val cycleContext: CycleContext = CycleContext.NONE,
    /** Due date for pregnancy mode. Null until the user sets one (or it is made from the last period). */
    val pregnancyDueDate: LocalDate? = null,
    /** How the pregnancy due date was dated, and the date it was worked out from. */
    val pregnancyDatingMethod: String = DatingMethod.LMP.name,
    val pregnancyDatingInput: LocalDate? = null,
    /** Dated contraception and medication plans. */
    val plans: List<DatedPlan> = emptyList(),
    /** Relief notebook entries. */
    val reliefEntries: List<ReliefEntry> = emptyList(),
    /** People who share this phone and the active person. */
    val people: List<Person> = emptyList(),
    val activePersonId: String? = null,
    /** Onboarding depth answers. They feed the cycle context layer. */
    val regularity: String = "UNSURE",
    val onboardingContraception: String = OnboardingContraception.PREFER_NOT_TO_SAY.name,
    val onboardingConditions: Set<String> = emptySet(),
    val baselineSymptoms: Set<String> = emptySet(),
    val ageConfirmed: Boolean = false
) {
    val activePerson: Person? get() = people.firstOrNull { it.id == activePersonId } ?: people.firstOrNull()
    val activeAuthor: String get() = activePerson?.name ?: ""

    fun toCycleProfile(): CycleProfile =
        CycleProfile(lastPeriodStart, averageCycleLength, periodLength, lutealPhase, learnFromHistory, cycleContext)
}

/** Saved state of the in-app updater: last check day and the dismissed version name. */
data class UpdatePreferences(
    val lastCheckDay: Long?,
    val dismissedKey: String?
)

data class ReminderSettings(
    val dailyLogEnabled: Boolean = false,
    val dailyLogMinutes: Int = 20 * 60,
    val periodEnabled: Boolean = false,
    val periodDaysBefore: Int = 2,
    /** Morning check time for the period reminder. */
    val periodMinutes: Int = 9 * 60,
    /** Days of the week each reminder may ring. Empty means none. */
    val dailyLogDays: Set<DayOfWeek> = ReminderPlan.ALL_DAYS,
    val periodDays: Set<DayOfWeek> = ReminderPlan.ALL_DAYS,
    val pillEnabled: Boolean = false,
    val pillMinutes: Int = 20 * 60,
    val pillDays: Set<DayOfWeek> = ReminderPlan.ALL_DAYS,
    val appointmentEnabled: Boolean = false,
    val appointmentMinutes: Int = 9 * 60,
    val appointmentDays: Set<DayOfWeek> = ReminderPlan.ALL_DAYS,
    val backupEnabled: Boolean = false,
    val backupMinutes: Int = 10 * 60,
    val backupDays: Set<DayOfWeek> = ReminderPlan.ALL_DAYS,
    /** Quiet hours: reminders inside the window move to the end of it. */
    val quietEnabled: Boolean = true,
    val quietStartMinutes: Int = 22 * 60,
    val quietEndMinutes: Int = 7 * 60,
    /** Skip the daily log nudge when that day already has a log. */
    val skipDailyWhenLogged: Boolean = true,
    /** One-tap silence: no reminder rings until this is turned off. */
    val silencedAll: Boolean = false,
    val pillTakenEnabled: Boolean = false,
    val pillTakenMinutes: Int = 21 * 60,
    val pillTakenDays: Set<DayOfWeek> = ReminderPlan.ALL_DAYS,
    val packChangeEnabled: Boolean = false,
    val packChangeMinutes: Int = 21 * 60,
    val packChangeDays: Set<DayOfWeek> = ReminderPlan.ALL_DAYS,
    val weeklyCheckInEnabled: Boolean = false,
    val weeklyCheckInMinutes: Int = 19 * 60,
    val weeklyCheckInDays: Set<DayOfWeek> = setOf(DayOfWeek.SUNDAY)
) {
    companion object {
        fun daysFromText(text: String?): Set<DayOfWeek> =
            if (text == null) ReminderPlan.ALL_DAYS else text.split(",").mapNotNull { name ->
                DayOfWeek.entries.firstOrNull { it.name == name }
            }.toSet()

        fun daysToText(days: Set<DayOfWeek>): String = days.sortedBy { it.value }.joinToString(",") { it.name }
    }
}

/**
 * Privacy and protection settings: optional app lock, notification detail and the scheduled
 * encrypted local backup. The backup passphrase itself is never stored here; only the day of
 * the last automatic backup and the settings live in DataStore.
 */
data class PrivacySettings(
    val lockEnabled: Boolean = false,
    val pinSalt: String? = null,
    val pinHash: String? = null,
    val biometricEnabled: Boolean = false,
    val lockAfterMinutes: Int = 1,
    val notificationStyle: NotificationStyle = NotificationStyle.HIDDEN,
    val autoBackupEnabled: Boolean = false,
    val autoBackupIntervalDays: Int = AutoBackup.DEFAULT_INTERVAL_DAYS,
    val autoBackupLastDay: Long? = null,
    /** Which optional log groups show in the detailed log. Empty means none were chosen. */
    val logGroups: Set<LogGroup> = LogGroup.entries.toSet(),
    /** Log groups the user marked as favourites. These show first. */
    val favouriteLogGroups: Set<LogGroup> = emptySet(),
    /** How Willow refers to the user in pronouns and gendered words. */
    val pronouns: Pronouns = Pronouns.NEUTRAL,
    val hideGenderedWords: Boolean = false,
    /** Who is tracking, so wording on Today and in Learn can fit. */
    val trackingFor: TrackingFor = TrackingFor.MYSELF,
    /** Simple mode: bigger text, fewer cards, extra screens behind one button. */
    val simpleMode: Boolean = false,
    /** Reduced motion: stop animations and transitions. */
    val reducedMotion: Boolean = false,
    /** Hides Willow in the app switcher and blocks screenshots on sensitive screens. On by default. */
    val blockScreenshots: Boolean = true,
    /** Days since the last Health Connect sync, 0 when never. Not a log; only a sync marker. */
    val healthConnectLastSyncDay: Long? = null,
    /** Neutral wording for every notification: no period, fertile or health words. */
    val neutralNotifications: Boolean = false,
    /** Hide notification content on the lock screen for every notification. */
    val hideNotificationContentOnLockScreen: Boolean = true
)

/** Stores profile settings and reminder settings in DataStore. No account, no ads. */
class ProfileRepository(context: Context) {

    private val dataStore = context.applicationContext.willowDataStore

    private val safeData: Flow<Preferences> = dataStore.data.catch { error ->
        if (error is IOException) emit(emptyPreferences()) else throw error
    }

    val profileFlow: Flow<UserProfile> = safeData.map { prefs ->
        UserProfile(
            onboarded = prefs[ONBOARDED] ?: false,
            goal = Goal.fromName(prefs[GOAL]),
            lastPeriodStart = prefs[LAST_PERIOD_START]?.let { LocalDate.ofEpochDay(it) } ?: LocalDate.now(),
            averageCycleLength = prefs[CYCLE_LENGTH] ?: 28,
            periodLength = prefs[PERIOD_LENGTH] ?: 5,
            lutealPhase = prefs[LUTEAL_PHASE] ?: 14,
            learnFromHistory = prefs[LEARN_FROM_HISTORY] ?: true,
            cycleContext = CycleContext.entries.firstOrNull { it.name == prefs[CYCLE_CONTEXT] } ?: CycleContext.NONE,
            pregnancyDueDate = prefs[PREGNANCY_DUE_DATE]?.let { LocalDate.ofEpochDay(it) },
            pregnancyDatingMethod = prefs[PREGNANCY_METHOD] ?: DatingMethod.LMP.name,
            pregnancyDatingInput = prefs[PREGNANCY_INPUT]?.let { LocalDate.ofEpochDay(it) },
            plans = decodePlans(prefs[PLANS]),
            reliefEntries = decodeRelief(prefs[RELIEF]),
            people = decodePeople(prefs[PEOPLE]),
            activePersonId = prefs[ACTIVE_PERSON],
            regularity = prefs[REGULARITY] ?: "UNSURE",
            onboardingContraception = prefs[ONBOARD_CONTRACEPTION] ?: OnboardingContraception.PREFER_NOT_TO_SAY.name,
            onboardingConditions = prefs[ONBOARD_CONDITIONS]?.split(",")?.filter { it.isNotEmpty() }?.toSet() ?: emptySet(),
            baselineSymptoms = prefs[BASELINE_SYMPTOMS]?.split(",")?.filter { it.isNotEmpty() }?.toSet() ?: emptySet(),
            ageConfirmed = prefs[AGE_CONFIRMED] ?: false
        )
    }

    val remindersFlow: Flow<ReminderSettings> = safeData.map { prefs ->
        ReminderSettings(
            dailyLogEnabled = prefs[DAILY_ENABLED] ?: false,
            dailyLogMinutes = prefs[DAILY_MINUTES] ?: (20 * 60),
            periodEnabled = prefs[PERIOD_ENABLED] ?: false,
            periodDaysBefore = prefs[PERIOD_DAYS_BEFORE] ?: 2,
            periodMinutes = prefs[PERIOD_MINUTES] ?: (9 * 60),
            dailyLogDays = ReminderSettings.daysFromText(prefs[DAILY_DAYS]),
            periodDays = ReminderSettings.daysFromText(prefs[PERIOD_DAYS]),
            pillEnabled = prefs[PILL_ENABLED] ?: false,
            pillMinutes = prefs[PILL_MINUTES] ?: (20 * 60),
            pillDays = ReminderSettings.daysFromText(prefs[PILL_DAYS]),
            appointmentEnabled = prefs[APPOINTMENT_ENABLED] ?: false,
            appointmentMinutes = prefs[APPOINTMENT_MINUTES] ?: (9 * 60),
            appointmentDays = ReminderSettings.daysFromText(prefs[APPOINTMENT_DAYS]),
            backupEnabled = prefs[BACKUP_ENABLED] ?: false,
            backupMinutes = prefs[BACKUP_MINUTES] ?: (10 * 60),
            backupDays = ReminderSettings.daysFromText(prefs[BACKUP_DAYS]),
            quietEnabled = prefs[QUIET_ENABLED] ?: true,
            quietStartMinutes = prefs[QUIET_START] ?: (22 * 60),
            quietEndMinutes = prefs[QUIET_END] ?: (7 * 60),
            skipDailyWhenLogged = prefs[SKIP_LOGGED] ?: true,
            silencedAll = prefs[SILENCED_ALL] ?: false,
            pillTakenEnabled = prefs[PILL_TAKEN_ENABLED] ?: false,
            pillTakenMinutes = prefs[PILL_TAKEN_MINUTES] ?: (21 * 60),
            pillTakenDays = ReminderSettings.daysFromText(prefs[PILL_TAKEN_DAYS]),
            packChangeEnabled = prefs[PACK_CHANGE_ENABLED] ?: false,
            packChangeMinutes = prefs[PACK_CHANGE_MINUTES] ?: (21 * 60),
            packChangeDays = ReminderSettings.daysFromText(prefs[PACK_CHANGE_DAYS]),
            weeklyCheckInEnabled = prefs[WEEKLY_CHECK_IN_ENABLED] ?: false,
            weeklyCheckInMinutes = prefs[WEEKLY_CHECK_IN_MINUTES] ?: (19 * 60),
            weeklyCheckInDays = ReminderSettings.daysFromText(prefs[WEEKLY_CHECK_IN_DAYS])
        )
    }

    /** Saved Learn articles in save order. Unknown article ids are dropped. */
    val savedArticlesFlow: Flow<List<String>> = safeData.map { prefs ->
        com.mangotini.willow.domain.LearnBookmarks.decode(
            prefs[SAVED_ARTICLES],
            com.mangotini.willow.domain.HealthLibrary.articles.map { it.id }.toSet()
        )
    }

    /** Done and missed records for reminders. Local only. */
    val reminderHistoryFlow: Flow<List<com.mangotini.willow.domain.ReminderRecord>> = safeData.map { prefs ->
        com.mangotini.willow.domain.ReminderHistory.decode(prefs[REMINDER_HISTORY])
    }

    val privacyFlow: Flow<PrivacySettings> = safeData.map { prefs ->
        PrivacySettings(
            lockEnabled = prefs[LOCK_ENABLED] ?: false,
            pinSalt = prefs[PIN_SALT],
            pinHash = prefs[PIN_HASH],
            biometricEnabled = prefs[BIOMETRIC_ENABLED] ?: false,
            lockAfterMinutes = prefs[LOCK_AFTER_MINUTES] ?: 1,
            notificationStyle = NotificationStyle.fromName(prefs[NOTIFICATION_STYLE]),
            autoBackupEnabled = prefs[AUTO_BACKUP_ENABLED] ?: false,
            autoBackupIntervalDays = prefs[AUTO_BACKUP_INTERVAL_DAYS] ?: AutoBackup.DEFAULT_INTERVAL_DAYS,
            autoBackupLastDay = prefs[AUTO_BACKUP_LAST_DAY],
            logGroups = prefs[LOG_GROUPS]?.let { LogGroup.fromNames(it.split(",")) } ?: LogGroup.entries.toSet(),
            favouriteLogGroups = prefs[FAVOURITE_LOG_GROUPS]?.let { LogGroup.fromNames(it.split(",")) } ?: emptySet(),
            pronouns = Pronouns.fromName(prefs[PRONOUNS]),
            hideGenderedWords = prefs[HIDE_GENDERED] ?: false,
            trackingFor = TrackingFor.fromName(prefs[TRACKING_FOR]),
            simpleMode = prefs[SIMPLE_MODE] ?: false,
            reducedMotion = prefs[REDUCED_MOTION] ?: false,
            blockScreenshots = prefs[BLOCK_SCREENSHOTS] ?: true,
            healthConnectLastSyncDay = prefs[HC_LAST_SYNC],
            neutralNotifications = prefs[NEUTRAL_NOTIFICATIONS] ?: false,
            hideNotificationContentOnLockScreen = prefs[HIDE_LOCK_SCREEN] ?: true
        )
    }

    /** Pregnant date ranges, oldest first. They stay in the data and switch predictions off. */
    val pregnantRangesFlow: Flow<List<PregnantRange>> = safeData.map { prefs ->
        decodePregnantRanges(prefs[PREGNANT_RANGES])
    }

    /** The pill pack the user set up, or null when they have not set one. */
    val pillPackFlow: Flow<PillPack?> = safeData.map { prefs ->
        val start = prefs[PILL_START]?.let { LocalDate.ofEpochDay(it) }
        if (start == null) null else PillPack(start, (prefs[PILL_SIZE] ?: 28).coerceIn(PillPack.MIN_SIZE, PillPack.MAX_SIZE))
    }

    /** One taken or skipped mark per day for the pill. */
    val pillMarksFlow: Flow<Map<LocalDate, PillMark>> = safeData.map { prefs ->
        decodePillMarks(prefs[PILL_MARKS])
    }

    val contraceptionFlow: Flow<List<ContraceptionMethod>> = safeData.map { prefs ->
        decodeContraception(prefs[CONTRACEPTION])
    }

    val hygieneFlow: Flow<List<HygieneReminder>> = safeData.map { prefs ->
        decodeHygiene(prefs[HYGIENE])
    }

    suspend fun setPillPack(pack: PillPack?) {
        dataStore.edit { prefs ->
            if (pack == null) {
                prefs.remove(PILL_START)
                prefs.remove(PILL_SIZE)
            } else {
                prefs[PILL_START] = pack.startDate.toEpochDay()
                prefs[PILL_SIZE] = pack.packSize.coerceIn(PillPack.MIN_SIZE, PillPack.MAX_SIZE)
            }
        }
    }

    suspend fun setPillMark(date: LocalDate, mark: PillMark?) {
        dataStore.edit { prefs ->
            val marks = decodePillMarks(prefs[PILL_MARKS]).toMutableMap()
            if (mark == null) marks.remove(date) else marks[date] = mark
            prefs[PILL_MARKS] = encodePillMarks(marks)
        }
    }

    suspend fun clearPillMarks() {
        dataStore.edit { prefs -> prefs.remove(PILL_MARKS) }
    }

    suspend fun setContraception(methods: List<ContraceptionMethod>) {
        dataStore.edit { prefs ->
            val clean = methods.filter { it.isValid }.sortedBy { it.renewalDue }
            if (clean.isEmpty()) prefs.remove(CONTRACEPTION) else prefs[CONTRACEPTION] = encodeContraception(clean)
        }
    }

    suspend fun setHygiene(reminders: List<HygieneReminder>) {
        dataStore.edit { prefs ->
            prefs[HYGIENE] = encodeHygiene(reminders)
        }
    }

    suspend fun setPregnantRanges(ranges: List<PregnantRange>) {
        dataStore.edit { prefs ->
            val clean = ranges.filter { it.isValid }.sortedBy { it.start }
            if (clean.isEmpty()) prefs.remove(PREGNANT_RANGES) else prefs[PREGNANT_RANGES] = encodePregnantRanges(clean)
        }
    }

    suspend fun updatePrivacy(transform: (PrivacySettings) -> PrivacySettings) {
        dataStore.edit { prefs ->
            val current = PrivacySettings(
                lockEnabled = prefs[LOCK_ENABLED] ?: false,
                pinSalt = prefs[PIN_SALT],
                pinHash = prefs[PIN_HASH],
                biometricEnabled = prefs[BIOMETRIC_ENABLED] ?: false,
                lockAfterMinutes = prefs[LOCK_AFTER_MINUTES] ?: 1,
                notificationStyle = NotificationStyle.fromName(prefs[NOTIFICATION_STYLE]),
                autoBackupEnabled = prefs[AUTO_BACKUP_ENABLED] ?: false,
                autoBackupIntervalDays = prefs[AUTO_BACKUP_INTERVAL_DAYS] ?: AutoBackup.DEFAULT_INTERVAL_DAYS,
                autoBackupLastDay = prefs[AUTO_BACKUP_LAST_DAY],
                logGroups = prefs[LOG_GROUPS]?.let { LogGroup.fromNames(it.split(",")) } ?: LogGroup.entries.toSet(),
                favouriteLogGroups = prefs[FAVOURITE_LOG_GROUPS]?.let { LogGroup.fromNames(it.split(",")) } ?: emptySet(),
                pronouns = Pronouns.fromName(prefs[PRONOUNS]),
                hideGenderedWords = prefs[HIDE_GENDERED] ?: false,
                trackingFor = TrackingFor.fromName(prefs[TRACKING_FOR]),
                simpleMode = prefs[SIMPLE_MODE] ?: false,
                reducedMotion = prefs[REDUCED_MOTION] ?: false,
                blockScreenshots = prefs[BLOCK_SCREENSHOTS] ?: true,
                healthConnectLastSyncDay = prefs[HC_LAST_SYNC],
                neutralNotifications = prefs[NEUTRAL_NOTIFICATIONS] ?: false,
                hideNotificationContentOnLockScreen = prefs[HIDE_LOCK_SCREEN] ?: true
            )
            val next = transform(current)
            prefs[LOCK_ENABLED] = next.lockEnabled
            if (next.pinSalt == null) prefs.remove(PIN_SALT) else prefs[PIN_SALT] = next.pinSalt
            if (next.pinHash == null) prefs.remove(PIN_HASH) else prefs[PIN_HASH] = next.pinHash
            prefs[BIOMETRIC_ENABLED] = next.biometricEnabled
            prefs[LOCK_AFTER_MINUTES] = next.lockAfterMinutes
            prefs[NOTIFICATION_STYLE] = next.notificationStyle.name
            prefs[AUTO_BACKUP_ENABLED] = next.autoBackupEnabled
            prefs[AUTO_BACKUP_INTERVAL_DAYS] = next.autoBackupIntervalDays
            if (next.autoBackupLastDay == null) prefs.remove(AUTO_BACKUP_LAST_DAY) else prefs[AUTO_BACKUP_LAST_DAY] = next.autoBackupLastDay
            prefs[LOG_GROUPS] = next.logGroups.joinToString(",") { it.name }
            prefs[FAVOURITE_LOG_GROUPS] = next.favouriteLogGroups.joinToString(",") { it.name }
            prefs[PRONOUNS] = next.pronouns.name
            prefs[HIDE_GENDERED] = next.hideGenderedWords
            prefs[TRACKING_FOR] = next.trackingFor.name
            prefs[SIMPLE_MODE] = next.simpleMode
            prefs[REDUCED_MOTION] = next.reducedMotion
            prefs[BLOCK_SCREENSHOTS] = next.blockScreenshots
            if (next.healthConnectLastSyncDay == null) prefs.remove(HC_LAST_SYNC) else prefs[HC_LAST_SYNC] = next.healthConnectLastSyncDay
            prefs[NEUTRAL_NOTIFICATIONS] = next.neutralNotifications
            prefs[HIDE_LOCK_SCREEN] = next.hideNotificationContentOnLockScreen
        }
    }

    suspend fun completeOnboarding(
        goal: Goal,
        lastPeriodStart: LocalDate,
        cycleLength: Int,
        periodLength: Int
    ) {
        dataStore.edit { prefs ->
            prefs[ONBOARDED] = true
            prefs[GOAL] = goal.name
            prefs[LAST_PERIOD_START] = lastPeriodStart.toEpochDay()
            prefs[CYCLE_LENGTH] = cycleLength
            prefs[PERIOD_LENGTH] = periodLength
        }
    }

    suspend fun updateProfile(transform: (UserProfile) -> UserProfile) {
        dataStore.edit { prefs ->
            val current = UserProfile(
                onboarded = prefs[ONBOARDED] ?: false,
                goal = Goal.fromName(prefs[GOAL]),
                lastPeriodStart = prefs[LAST_PERIOD_START]?.let { LocalDate.ofEpochDay(it) } ?: LocalDate.now(),
                averageCycleLength = prefs[CYCLE_LENGTH] ?: 28,
                periodLength = prefs[PERIOD_LENGTH] ?: 5,
                lutealPhase = prefs[LUTEAL_PHASE] ?: 14,
                learnFromHistory = prefs[LEARN_FROM_HISTORY] ?: true,
                cycleContext = CycleContext.entries.firstOrNull { it.name == prefs[CYCLE_CONTEXT] } ?: CycleContext.NONE,
                pregnancyDueDate = prefs[PREGNANCY_DUE_DATE]?.let { LocalDate.ofEpochDay(it) },
                pregnancyDatingMethod = prefs[PREGNANCY_METHOD] ?: DatingMethod.LMP.name,
                pregnancyDatingInput = prefs[PREGNANCY_INPUT]?.let { LocalDate.ofEpochDay(it) },
                plans = decodePlans(prefs[PLANS]),
                reliefEntries = decodeRelief(prefs[RELIEF]),
                people = decodePeople(prefs[PEOPLE]),
                activePersonId = prefs[ACTIVE_PERSON],
                regularity = prefs[REGULARITY] ?: "UNSURE",
                onboardingContraception = prefs[ONBOARD_CONTRACEPTION] ?: OnboardingContraception.PREFER_NOT_TO_SAY.name,
                onboardingConditions = prefs[ONBOARD_CONDITIONS]?.split(",")?.filter { it.isNotEmpty() }?.toSet() ?: emptySet(),
                baselineSymptoms = prefs[BASELINE_SYMPTOMS]?.split(",")?.filter { it.isNotEmpty() }?.toSet() ?: emptySet(),
                ageConfirmed = prefs[AGE_CONFIRMED] ?: false
            )
            val next = transform(current)
            prefs[ONBOARDED] = next.onboarded
            prefs[GOAL] = next.goal.name
            prefs[LAST_PERIOD_START] = next.lastPeriodStart.toEpochDay()
            prefs[CYCLE_LENGTH] = next.averageCycleLength
            prefs[PERIOD_LENGTH] = next.periodLength
            prefs[LUTEAL_PHASE] = next.lutealPhase
            prefs[LEARN_FROM_HISTORY] = next.learnFromHistory
            prefs[CYCLE_CONTEXT] = next.cycleContext.name
            if (next.pregnancyDueDate == null) prefs.remove(PREGNANCY_DUE_DATE) else prefs[PREGNANCY_DUE_DATE] = next.pregnancyDueDate.toEpochDay()
            writeExtendedProfile(prefs, next)
        }
    }

    private fun writeExtendedProfile(prefs: androidx.datastore.preferences.core.MutablePreferences, next: UserProfile) {
        prefs[PREGNANCY_METHOD] = next.pregnancyDatingMethod
        if (next.pregnancyDatingInput == null) prefs.remove(PREGNANCY_INPUT) else prefs[PREGNANCY_INPUT] = next.pregnancyDatingInput.toEpochDay()
        if (next.plans.isEmpty()) prefs.remove(PLANS) else prefs[PLANS] = encodePlans(next.plans)
        if (next.reliefEntries.isEmpty()) prefs.remove(RELIEF) else prefs[RELIEF] = encodeRelief(next.reliefEntries)
        if (next.people.isEmpty()) prefs.remove(PEOPLE) else prefs[PEOPLE] = encodePeople(next.people)
        if (next.activePersonId == null) prefs.remove(ACTIVE_PERSON) else prefs[ACTIVE_PERSON] = next.activePersonId
        prefs[REGULARITY] = next.regularity
        prefs[ONBOARD_CONTRACEPTION] = next.onboardingContraception
        prefs[ONBOARD_CONDITIONS] = next.onboardingConditions.joinToString(",")
        prefs[BASELINE_SYMPTOMS] = next.baselineSymptoms.joinToString(",")
        prefs[AGE_CONFIRMED] = next.ageConfirmed
    }

    /** Saves completed onboarding with all goal-conditioned answers and the context layer result. */
    suspend fun completeOnboardingAnswers(answers: com.mangotini.willow.domain.OnboardingAnswers) {
        dataStore.edit { prefs ->
            prefs[ONBOARDED] = true
            prefs[GOAL] = answers.goal.name
            prefs[LAST_PERIOD_START] = answers.lastPeriodStart.toEpochDay()
            prefs[CYCLE_LENGTH] = answers.effectiveCycleLength
            prefs[PERIOD_LENGTH] = answers.effectivePeriodLength
            prefs[CYCLE_CONTEXT] = answers.cycleContext().name
            prefs[REGULARITY] = answers.regularity.name
            prefs[ONBOARD_CONTRACEPTION] = answers.contraception.name
            prefs[ONBOARD_CONDITIONS] = answers.conditions.joinToString(",") { it.id }
            prefs[BASELINE_SYMPTOMS] = answers.baselineSymptoms.joinToString(",")
            prefs[AGE_CONFIRMED] = answers.ageConfirmed
        }
    }

    suspend fun updateReminders(transform: (ReminderSettings) -> ReminderSettings) {
        dataStore.edit { prefs ->
            val current = ReminderSettings(
                dailyLogEnabled = prefs[DAILY_ENABLED] ?: false,
                dailyLogMinutes = prefs[DAILY_MINUTES] ?: (20 * 60),
                periodEnabled = prefs[PERIOD_ENABLED] ?: false,
                periodDaysBefore = prefs[PERIOD_DAYS_BEFORE] ?: 2,
                periodMinutes = prefs[PERIOD_MINUTES] ?: (9 * 60),
                dailyLogDays = ReminderSettings.daysFromText(prefs[DAILY_DAYS]),
                periodDays = ReminderSettings.daysFromText(prefs[PERIOD_DAYS]),
                pillEnabled = prefs[PILL_ENABLED] ?: false,
                pillMinutes = prefs[PILL_MINUTES] ?: (20 * 60),
                pillDays = ReminderSettings.daysFromText(prefs[PILL_DAYS]),
                appointmentEnabled = prefs[APPOINTMENT_ENABLED] ?: false,
                appointmentMinutes = prefs[APPOINTMENT_MINUTES] ?: (9 * 60),
                appointmentDays = ReminderSettings.daysFromText(prefs[APPOINTMENT_DAYS]),
                backupEnabled = prefs[BACKUP_ENABLED] ?: false,
                backupMinutes = prefs[BACKUP_MINUTES] ?: (10 * 60),
                backupDays = ReminderSettings.daysFromText(prefs[BACKUP_DAYS]),
                quietEnabled = prefs[QUIET_ENABLED] ?: true,
                quietStartMinutes = prefs[QUIET_START] ?: (22 * 60),
                quietEndMinutes = prefs[QUIET_END] ?: (7 * 60),
                skipDailyWhenLogged = prefs[SKIP_LOGGED] ?: true,
                silencedAll = prefs[SILENCED_ALL] ?: false,
                pillTakenEnabled = prefs[PILL_TAKEN_ENABLED] ?: false,
                pillTakenMinutes = prefs[PILL_TAKEN_MINUTES] ?: (21 * 60),
                pillTakenDays = ReminderSettings.daysFromText(prefs[PILL_TAKEN_DAYS]),
                packChangeEnabled = prefs[PACK_CHANGE_ENABLED] ?: false,
                packChangeMinutes = prefs[PACK_CHANGE_MINUTES] ?: (21 * 60),
                packChangeDays = ReminderSettings.daysFromText(prefs[PACK_CHANGE_DAYS]),
                weeklyCheckInEnabled = prefs[WEEKLY_CHECK_IN_ENABLED] ?: false,
                weeklyCheckInMinutes = prefs[WEEKLY_CHECK_IN_MINUTES] ?: (19 * 60),
                weeklyCheckInDays = ReminderSettings.daysFromText(prefs[WEEKLY_CHECK_IN_DAYS])
            )
            val next = transform(current)
            prefs[DAILY_ENABLED] = next.dailyLogEnabled
            prefs[DAILY_MINUTES] = next.dailyLogMinutes
            prefs[PERIOD_ENABLED] = next.periodEnabled
            prefs[PERIOD_DAYS_BEFORE] = next.periodDaysBefore
            prefs[PERIOD_MINUTES] = next.periodMinutes
            prefs[DAILY_DAYS] = ReminderSettings.daysToText(next.dailyLogDays)
            prefs[PERIOD_DAYS] = ReminderSettings.daysToText(next.periodDays)
            prefs[PILL_ENABLED] = next.pillEnabled
            prefs[PILL_MINUTES] = next.pillMinutes
            prefs[PILL_DAYS] = ReminderSettings.daysToText(next.pillDays)
            prefs[APPOINTMENT_ENABLED] = next.appointmentEnabled
            prefs[APPOINTMENT_MINUTES] = next.appointmentMinutes
            prefs[APPOINTMENT_DAYS] = ReminderSettings.daysToText(next.appointmentDays)
            prefs[BACKUP_ENABLED] = next.backupEnabled
            prefs[BACKUP_MINUTES] = next.backupMinutes
            prefs[BACKUP_DAYS] = ReminderSettings.daysToText(next.backupDays)
            prefs[QUIET_ENABLED] = next.quietEnabled
            prefs[QUIET_START] = next.quietStartMinutes
            prefs[QUIET_END] = next.quietEndMinutes
            prefs[SKIP_LOGGED] = next.skipDailyWhenLogged
            prefs[SILENCED_ALL] = next.silencedAll
            prefs[PILL_TAKEN_ENABLED] = next.pillTakenEnabled
            prefs[PILL_TAKEN_MINUTES] = next.pillTakenMinutes
            prefs[PILL_TAKEN_DAYS] = ReminderSettings.daysToText(next.pillTakenDays)
            prefs[PACK_CHANGE_ENABLED] = next.packChangeEnabled
            prefs[PACK_CHANGE_MINUTES] = next.packChangeMinutes
            prefs[PACK_CHANGE_DAYS] = ReminderSettings.daysToText(next.packChangeDays)
            prefs[WEEKLY_CHECK_IN_ENABLED] = next.weeklyCheckInEnabled
            prefs[WEEKLY_CHECK_IN_MINUTES] = next.weeklyCheckInMinutes
            prefs[WEEKLY_CHECK_IN_DAYS] = ReminderSettings.daysToText(next.weeklyCheckInDays)
        }
    }

    /** True when the user turned Health Connect sync on. It is off by default. */
    val healthConnectEnabledFlow: Flow<Boolean> = safeData.map { prefs ->
        prefs[HEALTH_CONNECT_ENABLED] ?: false
    }

    suspend fun setHealthConnectEnabled(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[HEALTH_CONNECT_ENABLED] = enabled }
    }

    /** Replaces the profile and reminder settings with the contents of a backup file. */
    suspend fun restore(
        profile: UserProfile,
        reminders: ReminderSettings,
        pillPack: PillPack? = null,
        pillMarks: Map<LocalDate, PillMark> = emptyMap(),
        contraception: List<ContraceptionMethod> = emptyList(),
        hygiene: List<HygieneReminder> = HygieneReminder.defaults()
    ) {
        dataStore.edit { prefs ->
            if (pillPack == null) {
                prefs.remove(PILL_START)
                prefs.remove(PILL_SIZE)
            } else {
                prefs[PILL_START] = pillPack.startDate.toEpochDay()
                prefs[PILL_SIZE] = pillPack.packSize
            }
            prefs[PILL_MARKS] = encodePillMarks(pillMarks)
            prefs[CONTRACEPTION] = encodeContraception(contraception)
            prefs[HYGIENE] = encodeHygiene(hygiene)
            prefs[ONBOARDED] = true
            prefs[GOAL] = profile.goal.name
            prefs[LAST_PERIOD_START] = profile.lastPeriodStart.toEpochDay()
            prefs[CYCLE_LENGTH] = profile.averageCycleLength
            prefs[PERIOD_LENGTH] = profile.periodLength
            prefs[LUTEAL_PHASE] = profile.lutealPhase
            prefs[LEARN_FROM_HISTORY] = profile.learnFromHistory
            prefs[CYCLE_CONTEXT] = profile.cycleContext.name
            if (profile.pregnancyDueDate == null) prefs.remove(PREGNANCY_DUE_DATE) else prefs[PREGNANCY_DUE_DATE] = profile.pregnancyDueDate.toEpochDay()
            writeExtendedProfile(prefs, profile)
            prefs[DAILY_ENABLED] = reminders.dailyLogEnabled
            prefs[DAILY_MINUTES] = reminders.dailyLogMinutes
            prefs[PERIOD_ENABLED] = reminders.periodEnabled
            prefs[PERIOD_DAYS_BEFORE] = reminders.periodDaysBefore
        }
    }

    suspend fun updateSavedArticles(transform: (List<String>) -> List<String>) {
        dataStore.edit { prefs ->
            val available = com.mangotini.willow.domain.HealthLibrary.articles.map { it.id }.toSet()
            val current = com.mangotini.willow.domain.LearnBookmarks.decode(prefs[SAVED_ARTICLES], available)
            val next = com.mangotini.willow.domain.LearnBookmarks.normalize(transform(current), available)
            prefs[SAVED_ARTICLES] = com.mangotini.willow.domain.LearnBookmarks.encode(next)
        }
    }

    suspend fun updateReminderHistory(transform: (List<com.mangotini.willow.domain.ReminderRecord>) -> List<com.mangotini.willow.domain.ReminderRecord>) {
        dataStore.edit { prefs ->
            val current = com.mangotini.willow.domain.ReminderHistory.decode(prefs[REMINDER_HISTORY])
            prefs[REMINDER_HISTORY] = com.mangotini.willow.domain.ReminderHistory.encode(transform(current))
        }
    }

    suspend fun reset() {
        dataStore.edit { it.clear() }
    }

    /** State of the updater: the last day a check ran and the version the user dismissed. */
    suspend fun readUpdatePreferences(): UpdatePreferences {
        val prefs = safeData.first()
        return UpdatePreferences(
            lastCheckDay = prefs[UPDATE_LAST_CHECK_DAY],
            dismissedKey = prefs[UPDATE_DISMISSED_KEY]
        )
    }

    suspend fun setUpdateLastCheckDay(epochDay: Long) {
        dataStore.edit { prefs -> prefs[UPDATE_LAST_CHECK_DAY] = epochDay }
    }

    suspend fun setDismissedUpdateKey(key: String) {
        dataStore.edit { prefs -> prefs[UPDATE_DISMISSED_KEY] = key }
    }

    suspend fun clearDismissedUpdateKey() {
        dataStore.edit { prefs -> prefs.remove(UPDATE_DISMISSED_KEY) }
    }

    internal companion object {
        val ONBOARDED = booleanPreferencesKey("onboarded")
        val GOAL = stringPreferencesKey("goal")
        val LAST_PERIOD_START = longPreferencesKey("last_period_start")
        val CYCLE_LENGTH = intPreferencesKey("cycle_length")
        val PERIOD_LENGTH = intPreferencesKey("period_length")
        val LUTEAL_PHASE = intPreferencesKey("luteal_phase")
        val DAILY_ENABLED = booleanPreferencesKey("daily_log_enabled")
        val DAILY_MINUTES = intPreferencesKey("daily_log_minutes")
        val PERIOD_ENABLED = booleanPreferencesKey("period_reminder_enabled")
        val PERIOD_DAYS_BEFORE = intPreferencesKey("period_days_before")
        val PERIOD_MINUTES = intPreferencesKey("period_minutes")
        val HEALTH_CONNECT_ENABLED = booleanPreferencesKey("health_connect_enabled")
        val LEARN_FROM_HISTORY = booleanPreferencesKey("learn_from_history")
        val CYCLE_CONTEXT = stringPreferencesKey("cycle_context")
        val UPDATE_LAST_CHECK_DAY = longPreferencesKey("update_last_check_day")
        val UPDATE_DISMISSED_KEY = stringPreferencesKey("update_dismissed_key")
        val LOCK_ENABLED = booleanPreferencesKey("lock_enabled")
        val PIN_SALT = stringPreferencesKey("pin_salt")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val LOCK_AFTER_MINUTES = intPreferencesKey("lock_after_minutes")
        val NOTIFICATION_STYLE = stringPreferencesKey("notification_style")
        val AUTO_BACKUP_ENABLED = booleanPreferencesKey("auto_backup_enabled")
        val AUTO_BACKUP_INTERVAL_DAYS = intPreferencesKey("auto_backup_interval_days")
        val AUTO_BACKUP_LAST_DAY = longPreferencesKey("auto_backup_last_day")
        val LOG_GROUPS = stringPreferencesKey("log_groups")
        val FAVOURITE_LOG_GROUPS = stringPreferencesKey("favourite_log_groups")
        val PREGNANCY_DUE_DATE = longPreferencesKey("pregnancy_due_date")
        val PREGNANCY_METHOD = stringPreferencesKey("pregnancy_dating_method")
        val PREGNANCY_INPUT = longPreferencesKey("pregnancy_dating_input")
        val PLANS = stringPreferencesKey("dated_plans")
        val RELIEF = stringPreferencesKey("relief_notebook")
        val PEOPLE = stringPreferencesKey("household_people")
        val ACTIVE_PERSON = stringPreferencesKey("active_person_id")
        val REGULARITY = stringPreferencesKey("onboarding_regularity")
        val ONBOARD_CONTRACEPTION = stringPreferencesKey("onboarding_contraception")
        val ONBOARD_CONDITIONS = stringPreferencesKey("onboarding_conditions")
        val BASELINE_SYMPTOMS = stringPreferencesKey("baseline_symptoms")
        val AGE_CONFIRMED = booleanPreferencesKey("age_confirmed")
        val DAILY_DAYS = stringPreferencesKey("daily_log_days")
        val PERIOD_DAYS = stringPreferencesKey("period_days")
        val PILL_ENABLED = booleanPreferencesKey("pill_enabled")
        val PILL_MINUTES = intPreferencesKey("pill_minutes")
        val PILL_DAYS = stringPreferencesKey("pill_days")
        val APPOINTMENT_ENABLED = booleanPreferencesKey("appointment_enabled")
        val APPOINTMENT_MINUTES = intPreferencesKey("appointment_minutes")
        val APPOINTMENT_DAYS = stringPreferencesKey("appointment_days")
        val BACKUP_ENABLED = booleanPreferencesKey("backup_reminder_enabled")
        val BACKUP_MINUTES = intPreferencesKey("backup_reminder_minutes")
        val BACKUP_DAYS = stringPreferencesKey("backup_reminder_days")
        val QUIET_ENABLED = booleanPreferencesKey("quiet_enabled")
        val QUIET_START = intPreferencesKey("quiet_start")
        val QUIET_END = intPreferencesKey("quiet_end")
        val SKIP_LOGGED = booleanPreferencesKey("skip_logged")
        val SILENCED_ALL = booleanPreferencesKey("silenced_all")
        val PRONOUNS = stringPreferencesKey("pronouns")
        val HIDE_GENDERED = booleanPreferencesKey("hide_gendered")
        val TRACKING_FOR = stringPreferencesKey("tracking_for")
        val SIMPLE_MODE = booleanPreferencesKey("simple_mode")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
        val BLOCK_SCREENSHOTS = booleanPreferencesKey("block_screenshots")
        val HC_LAST_SYNC = longPreferencesKey("health_connect_last_sync_day")
        val PREGNANT_RANGES = stringPreferencesKey("pregnant_ranges")
        val PILL_START = longPreferencesKey("pill_pack_start")
        val PILL_SIZE = intPreferencesKey("pill_pack_size")
        val PILL_MARKS = stringPreferencesKey("pill_marks")
        val CONTRACEPTION = stringPreferencesKey("contraception_methods")
        val HYGIENE = stringPreferencesKey("hygiene_reminders")
        val NEUTRAL_NOTIFICATIONS = booleanPreferencesKey("neutral_notifications")
        val HIDE_LOCK_SCREEN = booleanPreferencesKey("hide_notification_content_lock_screen")
        val SAVED_ARTICLES = stringPreferencesKey("learn_saved_articles")
        val REMINDER_HISTORY = stringPreferencesKey("reminder_history")
        val PILL_TAKEN_ENABLED = booleanPreferencesKey("pill_taken_enabled")
        val PILL_TAKEN_MINUTES = intPreferencesKey("pill_taken_minutes")
        val PILL_TAKEN_DAYS = stringPreferencesKey("pill_taken_days")
        val PACK_CHANGE_ENABLED = booleanPreferencesKey("pack_change_enabled")
        val PACK_CHANGE_MINUTES = intPreferencesKey("pack_change_minutes")
        val PACK_CHANGE_DAYS = stringPreferencesKey("pack_change_days")
        val WEEKLY_CHECK_IN_ENABLED = booleanPreferencesKey("weekly_check_in_enabled")
        val WEEKLY_CHECK_IN_MINUTES = intPreferencesKey("weekly_check_in_minutes")
        val WEEKLY_CHECK_IN_DAYS = stringPreferencesKey("weekly_check_in_days")

        /** Encodes pill marks as "epochDay:T" or "epochDay:S", comma separated. */
        fun encodePlans(plans: List<DatedPlan>): String {
            val array = JSONArray()
            for (plan in plans) {
                array.put(JSONObject().apply {
                    put("id", plan.id)
                    put("kind", plan.kind.name)
                    put("name", plan.name)
                    put("start", plan.start.toString())
                    put("stop", plan.stop?.toString() ?: JSONObject.NULL)
                    put("daysOn", plan.daysOn)
                    put("daysOff", plan.daysOff)
                    put("renewalDays", plan.renewalDays ?: JSONObject.NULL)
                    put("nextDayWindowDays", plan.nextDayWindowDays)
                    put("doses", JSONObject().apply {
                        for ((date, outcome) in plan.doses) put(date.toString(), outcome.name)
                    })
                })
            }
            return array.toString()
        }

        fun decodePlans(text: String?): List<DatedPlan> {
            if (text.isNullOrBlank()) return emptyList()
            return runCatching {
                val array = JSONArray(text)
                (0 until array.length()).mapNotNull { i ->
                    val obj = array.optJSONObject(i) ?: return@mapNotNull null
                    val start = runCatching { LocalDate.parse(obj.optString("start")) }.getOrNull() ?: return@mapNotNull null
                    val kind = PlanKind.entries.firstOrNull { it.name == obj.optString("kind") } ?: PlanKind.MEDICATION
                    val stop = obj.optString("stop").takeIf { it.isNotBlank() && it != "null" }
                        ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                    val dosesObj = obj.optJSONObject("doses")
                    val doses = linkedMapOf<LocalDate, DoseOutcome>()
                    if (dosesObj != null) {
                        for (key in dosesObj.keys()) {
                            val date = runCatching { LocalDate.parse(key) }.getOrNull() ?: continue
                            val outcome = DoseOutcome.entries.firstOrNull { it.name == dosesObj.optString(key) } ?: continue
                            doses[date] = outcome
                        }
                    }
                    DatedPlan(
                        id = obj.optString("id").ifBlank { "plan-$i" },
                        kind = kind,
                        name = obj.optString("name").take(80),
                        start = start,
                        stop = stop,
                        daysOn = obj.optInt("daysOn", 28).coerceIn(1, 400),
                        daysOff = obj.optInt("daysOff", 0).coerceIn(0, 400),
                        renewalDays = if (obj.has("renewalDays") && !obj.isNull("renewalDays")) obj.optInt("renewalDays").takeIf { it > 0 } else null,
                        doses = doses,
                        nextDayWindowDays = obj.optInt("nextDayWindowDays", 1).coerceIn(0, 7)
                    )
                }
            }.getOrDefault(emptyList())
        }

        fun encodeRelief(entries: List<ReliefEntry>): String {
            val array = JSONArray()
            for (entry in entries) array.put(JSONObject().apply {
                put("date", entry.date.toString())
                put("tried", entry.tried)
                put("outcome", entry.outcome.name)
            })
            return array.toString()
        }

        fun decodeRelief(text: String?): List<ReliefEntry> {
            if (text.isNullOrBlank()) return emptyList()
            return runCatching {
                val array = JSONArray(text)
                (0 until array.length()).mapNotNull { i ->
                    val obj = array.optJSONObject(i) ?: return@mapNotNull null
                    val date = runCatching { LocalDate.parse(obj.optString("date")) }.getOrNull() ?: return@mapNotNull null
                    val tried = obj.optString("tried").trim().take(120).ifEmpty { return@mapNotNull null }
                    val outcome = ReliefOutcome.entries.firstOrNull { it.name == obj.optString("outcome") } ?: ReliefOutcome.UNSURE
                    ReliefEntry(date, tried, outcome)
                }
            }.getOrDefault(emptyList())
        }

        fun encodePeople(people: List<Person>): String {
            val array = JSONArray()
            for (person in people) array.put(JSONObject().apply {
                put("id", person.id)
                put("name", person.name)
                put("logsCode", person.logsCode)
            })
            return array.toString()
        }

        fun decodePeople(text: String?): List<Person> {
            if (text.isNullOrBlank()) return emptyList()
            return runCatching {
                val array = JSONArray(text)
                (0 until array.length()).mapNotNull { i ->
                    val obj = array.optJSONObject(i) ?: return@mapNotNull null
                    val id = obj.optString("id").ifBlank { return@mapNotNull null }
                    Person(id, obj.optString("name").take(40).ifBlank { "Me" }, obj.optString("logsCode"))
                }
            }.getOrDefault(emptyList())
        }

        fun encodePillMarks(marks: Map<LocalDate, PillMark>): String =
            marks.entries.sortedBy { it.key }.joinToString(",") { (date, mark) ->
                "${date.toEpochDay()}:${if (mark == PillMark.TAKEN) "T" else "S"}"
            }

        fun decodePillMarks(text: String?): Map<LocalDate, PillMark> {
            if (text.isNullOrBlank()) return emptyMap()
            return text.split(",").mapNotNull { part ->
                val bits = part.split(":")
                val epoch = bits.getOrNull(0)?.toLongOrNull() ?: return@mapNotNull null
                val mark = when (bits.getOrNull(1)) {
                    "T" -> PillMark.TAKEN
                    "S" -> PillMark.SKIPPED
                    else -> return@mapNotNull null
                }
                LocalDate.ofEpochDay(epoch) to mark
            }.toMap()
        }

        /** Encodes contraception methods as "id|KIND|sinceEpoch|dueEpoch", semicolon separated. */
        fun encodeContraception(methods: List<ContraceptionMethod>): String =
            methods.joinToString(";") { method ->
                "${method.id}|${method.kind.name}|${method.inUseSince.toEpochDay()}|${method.renewalDue.toEpochDay()}"
            }

        fun decodeContraception(text: String?): List<ContraceptionMethod> {
            if (text.isNullOrBlank()) return emptyList()
            return text.split(";").mapNotNull { part ->
                val bits = part.split("|")
                val id = bits.getOrNull(0)?.toLongOrNull() ?: return@mapNotNull null
                val kind = ContraceptionKind.fromName(bits.getOrNull(1)) ?: return@mapNotNull null
                val since = bits.getOrNull(2)?.toLongOrNull() ?: return@mapNotNull null
                val due = bits.getOrNull(3)?.toLongOrNull() ?: return@mapNotNull null
                ContraceptionMethod(id, kind, LocalDate.ofEpochDay(since), LocalDate.ofEpochDay(due))
                    .takeIf { it.isValid }
            }.sortedBy { it.renewalDue }
        }

        /** Encodes hygiene reminders as "PRODUCT|enabled|hours|lastChangedMillis", semicolon separated. */
        fun encodeHygiene(reminders: List<HygieneReminder>): String =
            reminders.joinToString(";") { reminder ->
                "${reminder.product.name}|${if (reminder.enabled) 1 else 0}|${reminder.intervalHours}|${reminder.lastChangedMillis ?: ""}"
            }

        fun decodeHygiene(text: String?): List<HygieneReminder> {
            if (text.isNullOrBlank()) return HygieneReminder.defaults()
            val saved = text.split(";").mapNotNull { part ->
                val bits = part.split("|")
                val product = HygieneProduct.fromName(bits.getOrNull(0)) ?: return@mapNotNull null
                val enabled = bits.getOrNull(1) == "1"
                val hours = (bits.getOrNull(2)?.toIntOrNull() ?: HygieneReminder.DEFAULT_HOURS)
                    .coerceIn(HygieneReminder.MIN_HOURS, HygieneReminder.MAX_HOURS)
                val last = bits.getOrNull(3)?.toLongOrNull()
                HygieneReminder(product, enabled, hours, last)
            }.associateBy { it.product }
            return HygieneProduct.entries.map { product -> saved[product] ?: HygieneReminder(product) }
        }

        /** Encodes ranges as "start|end" pairs, comma separated. An empty end means ongoing. */
        fun encodePregnantRanges(ranges: List<PregnantRange>): String =
            ranges.joinToString(",") { range ->
                "${range.start.toEpochDay()}|${range.end?.toEpochDay()?.toString().orEmpty()}"
            }

        fun decodePregnantRanges(text: String?): List<PregnantRange> {
            if (text.isNullOrBlank()) return emptyList()
            return text.split(",").mapNotNull { part ->
                val bits = part.split("|")
                val start = bits.getOrNull(0)?.toLongOrNull() ?: return@mapNotNull null
                val end = bits.getOrNull(1)?.toLongOrNull()
                PregnantRange(
                    start = LocalDate.ofEpochDay(start),
                    end = end?.let { LocalDate.ofEpochDay(it) }
                ).takeIf { it.isValid }
            }.sortedBy { it.start }
        }
    }
}
