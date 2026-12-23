package com.mangotini.willow

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.mangotini.willow.data.BackupCodec
import com.mangotini.willow.data.ReminderSettings
import com.mangotini.willow.data.UserProfile
import com.mangotini.willow.data.toDomain
import com.mangotini.willow.data.toEntity
import com.mangotini.willow.domain.CyclePrediction
import com.mangotini.willow.domain.CyclePredictor
import com.mangotini.willow.domain.DataSummary
import com.mangotini.willow.domain.DayLog
import com.mangotini.willow.domain.Goal
import com.mangotini.willow.notifications.Reminders
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class WillowUiState(
    val loaded: Boolean = false,
    val profile: UserProfile = UserProfile(),
    val reminders: ReminderSettings = ReminderSettings(),
    val logs: Map<LocalDate, DayLog> = emptyMap(),
    val prediction: CyclePrediction? = null
)

/** One view model for the whole app. The data set is small, so screens share one state. */
class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as WillowApp
    private val repo = app.container.repository
    private val dao = app.container.logDao
    private val todayFlow = MutableStateFlow(LocalDate.now())

    val state: StateFlow<WillowUiState> =
        combine(repo.profileFlow, repo.remindersFlow, dao.observeAll(), todayFlow) { profile, reminders, entities, today ->
            val logs = entities.map { it.toDomain() }.associateBy { it.date }
            val periodDays = logs.values.filter { it.isPeriodDay }.map { it.date }
            val prediction = CyclePredictor.predict(profile.toCycleProfile(), periodDays, today)
            WillowUiState(
                loaded = true,
                profile = profile,
                reminders = reminders,
                logs = logs,
                prediction = prediction
            )
        }.stateIn(viewModelScope, SharingStarted.Eagerly, WillowUiState())

    /** Call when the app comes back to the foreground, so "today" never goes stale. */
    fun refreshToday() {
        todayFlow.value = LocalDate.now()
    }

    fun completeOnboarding(goal: Goal, lastPeriodStart: LocalDate, cycleLength: Int, periodLength: Int) {
        viewModelScope.launch {
            repo.completeOnboarding(goal, lastPeriodStart, cycleLength, periodLength)
            Reminders.schedule(app, state.value.reminders)
        }
    }

    fun saveLog(log: DayLog) {
        viewModelScope.launch {
            val current = state.value
            val previousDay = current.logs[log.date.minusDays(1)]?.isPeriodDay == true
            dao.upsert(log.toEntity())
            // A new period run that starts after the saved start becomes the current cycle start.
            if (log.isPeriodDay && !previousDay && log.date.isAfter(current.profile.lastPeriodStart)) {
                repo.updateProfile { it.copy(lastPeriodStart = log.date) }
            }
        }
    }

    fun setGoal(goal: Goal) = updateProfile { it.copy(goal = goal) }

    fun setCycleLength(days: Int) = updateProfile {
        it.copy(averageCycleLength = days.coerceIn(CyclePredictor.MIN_CYCLE_LENGTH, CyclePredictor.MAX_CYCLE_LENGTH))
    }

    fun setPeriodLength(days: Int) = updateProfile {
        it.copy(periodLength = days.coerceIn(CyclePredictor.MIN_PERIOD_LENGTH, CyclePredictor.MAX_PERIOD_LENGTH))
    }

    fun setLutealPhase(days: Int) = updateProfile {
        it.copy(lutealPhase = days.coerceIn(CyclePredictor.MIN_LUTEAL_PHASE, CyclePredictor.MAX_LUTEAL_PHASE))
    }

    fun setLastPeriodStart(date: LocalDate) = updateProfile {
        val today = LocalDate.now()
        it.copy(lastPeriodStart = if (date.isAfter(today)) today else date)
    }

    private fun updateProfile(transform: (UserProfile) -> UserProfile) {
        viewModelScope.launch { repo.updateProfile(transform) }
    }

    fun setDailyLogEnabled(enabled: Boolean) = updateReminders { it.copy(dailyLogEnabled = enabled) }

    fun setDailyLogMinutes(minutes: Int) = updateReminders { it.copy(dailyLogMinutes = minutes.coerceIn(0, 23 * 60 + 59)) }

    fun setPeriodReminderEnabled(enabled: Boolean) = updateReminders { it.copy(periodEnabled = enabled) }

    fun setPeriodReminderDays(days: Int) = updateReminders { it.copy(periodDaysBefore = days.coerceIn(1, 7)) }

    private fun updateReminders(transform: (ReminderSettings) -> ReminderSettings) {
        viewModelScope.launch {
            repo.updateReminders(transform)
            Reminders.schedule(app, state.value.reminders)
        }
    }

    fun resetAllData() {
        viewModelScope.launch {
            dao.clear()
            repo.reset()
            Reminders.cancelAll(app)
        }
    }

    fun summaryText(): String {
        val current = state.value
        val prediction = current.prediction ?: return ""
        return DataSummary.build(current.profile.goal, prediction, current.logs.values.toList())
    }

    fun backupJson(): String {
        val current = state.value
        return BackupCodec.encode(current.profile, current.reminders, current.logs.values.toList())
    }

    companion object {
        fun factory(application: Application): ViewModelProvider.Factory = viewModelFactory {
            initializer { MainViewModel(application) }
        }
    }
}
