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
import com.mangotini.willow.domain.CycleProfile
import com.mangotini.willow.domain.Goal
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.time.LocalDate

private val Context.willowDataStore: DataStore<Preferences> by preferencesDataStore(name = "willow_profile")

data class UserProfile(
    val onboarded: Boolean = false,
    val goal: Goal = Goal.TRACK_CYCLE,
    val lastPeriodStart: LocalDate = LocalDate.now(),
    val averageCycleLength: Int = 28,
    val periodLength: Int = 5,
    val lutealPhase: Int = 14,
    val learnFromHistory: Boolean = true
) {
    fun toCycleProfile(): CycleProfile =
        CycleProfile(lastPeriodStart, averageCycleLength, periodLength, lutealPhase, learnFromHistory)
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
    val periodDaysBefore: Int = 2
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
            learnFromHistory = prefs[LEARN_FROM_HISTORY] ?: true
        )
    }

    val remindersFlow: Flow<ReminderSettings> = safeData.map { prefs ->
        ReminderSettings(
            dailyLogEnabled = prefs[DAILY_ENABLED] ?: false,
            dailyLogMinutes = prefs[DAILY_MINUTES] ?: (20 * 60),
            periodEnabled = prefs[PERIOD_ENABLED] ?: false,
            periodDaysBefore = prefs[PERIOD_DAYS_BEFORE] ?: 2
        )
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
                learnFromHistory = prefs[LEARN_FROM_HISTORY] ?: true
            )
            val next = transform(current)
            prefs[ONBOARDED] = next.onboarded
            prefs[GOAL] = next.goal.name
            prefs[LAST_PERIOD_START] = next.lastPeriodStart.toEpochDay()
            prefs[CYCLE_LENGTH] = next.averageCycleLength
            prefs[PERIOD_LENGTH] = next.periodLength
            prefs[LUTEAL_PHASE] = next.lutealPhase
            prefs[LEARN_FROM_HISTORY] = next.learnFromHistory
        }
    }

    suspend fun updateReminders(transform: (ReminderSettings) -> ReminderSettings) {
        dataStore.edit { prefs ->
            val current = ReminderSettings(
                dailyLogEnabled = prefs[DAILY_ENABLED] ?: false,
                dailyLogMinutes = prefs[DAILY_MINUTES] ?: (20 * 60),
                periodEnabled = prefs[PERIOD_ENABLED] ?: false,
                periodDaysBefore = prefs[PERIOD_DAYS_BEFORE] ?: 2
            )
            val next = transform(current)
            prefs[DAILY_ENABLED] = next.dailyLogEnabled
            prefs[DAILY_MINUTES] = next.dailyLogMinutes
            prefs[PERIOD_ENABLED] = next.periodEnabled
            prefs[PERIOD_DAYS_BEFORE] = next.periodDaysBefore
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
    suspend fun restore(profile: UserProfile, reminders: ReminderSettings) {
        dataStore.edit { prefs ->
            prefs[ONBOARDED] = true
            prefs[GOAL] = profile.goal.name
            prefs[LAST_PERIOD_START] = profile.lastPeriodStart.toEpochDay()
            prefs[CYCLE_LENGTH] = profile.averageCycleLength
            prefs[PERIOD_LENGTH] = profile.periodLength
            prefs[LUTEAL_PHASE] = profile.lutealPhase
            prefs[LEARN_FROM_HISTORY] = profile.learnFromHistory
            prefs[DAILY_ENABLED] = reminders.dailyLogEnabled
            prefs[DAILY_MINUTES] = reminders.dailyLogMinutes
            prefs[PERIOD_ENABLED] = reminders.periodEnabled
            prefs[PERIOD_DAYS_BEFORE] = reminders.periodDaysBefore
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

    private companion object {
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
        val HEALTH_CONNECT_ENABLED = booleanPreferencesKey("health_connect_enabled")
        val LEARN_FROM_HISTORY = booleanPreferencesKey("learn_from_history")
        val UPDATE_LAST_CHECK_DAY = longPreferencesKey("update_last_check_day")
        val UPDATE_DISMISSED_KEY = stringPreferencesKey("update_dismissed_key")
    }
}
