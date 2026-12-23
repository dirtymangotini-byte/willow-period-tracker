package com.mangotini.willow.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.mangotini.willow.MainActivity
import com.mangotini.willow.R
import com.mangotini.willow.WillowApp
import com.mangotini.willow.data.AutoBackup
import com.mangotini.willow.data.ReminderSettings
import com.mangotini.willow.data.toDomain
import com.mangotini.willow.domain.CyclePredictor
import com.mangotini.willow.domain.DateMath
import com.mangotini.willow.domain.ReminderPlan
import com.mangotini.willow.text.AppStrings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/**
 * Local reminders built on AlarmManager and NotificationManager. No server is involved.
 *
 * Each reminder (period, daily log, pill, appointment, backup) has its own alarm, time and
 * days of the week. One-shot alarms are used instead of repeating ones so quiet hours and
 * chosen days are respected; after each alarm fires the receiver sets the next one.
 */
object Reminders {

    const val ACTION_DAILY = "com.mangotini.willow.action.DAILY_REMINDER"
    const val ACTION_PERIOD = "com.mangotini.willow.action.PERIOD_REMINDER"
    const val ACTION_PILL = "com.mangotini.willow.action.PILL_REMINDER"
    const val ACTION_APPOINTMENT = "com.mangotini.willow.action.APPOINTMENT_REMINDER"
    const val ACTION_BACKUP = "com.mangotini.willow.action.BACKUP_REMINDER"

    const val CHANNEL_DAILY = "daily_log"
    const val CHANNEL_PERIOD = "period_reminder"
    const val CHANNEL_PILL = "pill_reminder"
    const val CHANNEL_APPOINTMENT = "appointment_reminder"
    const val CHANNEL_BACKUP = "backup_reminder"

    private const val REQUEST_DAILY = 4101
    private const val REQUEST_PERIOD = 4102
    private const val REQUEST_PILL = 4103
    private const val REQUEST_APPOINTMENT = 4104
    private const val REQUEST_BACKUP = 4105
    private const val NOTIFICATION_DAILY = 4201
    private const val NOTIFICATION_PERIOD = 4202
    private const val NOTIFICATION_PILL = 4203
    private const val NOTIFICATION_APPOINTMENT = 4204
    private const val NOTIFICATION_BACKUP = 4205

    fun ensureChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        fun channel(id: String, name: String, description: String) =
            NotificationChannel(id, name, NotificationManager.IMPORTANCE_DEFAULT).apply { this.description = description }
        manager.createNotificationChannels(
            listOf(
                channel(
                    CHANNEL_DAILY,
                    AppStrings.get(R.string.chan_daily_name),
                    AppStrings.get(R.string.chan_daily_desc)
                ),
                channel(
                    CHANNEL_PERIOD,
                    AppStrings.get(R.string.chan_period_name),
                    AppStrings.get(R.string.chan_period_desc)
                ),
                channel(
                    CHANNEL_PILL,
                    AppStrings.get(R.string.chan_pill_name),
                    AppStrings.get(R.string.chan_pill_desc)
                ),
                channel(
                    CHANNEL_APPOINTMENT,
                    AppStrings.get(R.string.chan_appointment_name),
                    AppStrings.get(R.string.chan_appointment_desc)
                ),
                channel(
                    CHANNEL_BACKUP,
                    AppStrings.get(R.string.chan_backup_name),
                    AppStrings.get(R.string.chan_backup_desc)
                )
            )
        )
    }

    private data class Slot(val action: String, val requestCode: Int, val enabled: Boolean, val minutes: Int, val days: Set<java.time.DayOfWeek>)

    private fun slots(settings: ReminderSettings): List<Slot> = listOf(
        Slot(ACTION_PERIOD, REQUEST_PERIOD, settings.periodEnabled, settings.periodMinutes, settings.periodDays),
        Slot(ACTION_DAILY, REQUEST_DAILY, settings.dailyLogEnabled, settings.dailyLogMinutes, settings.dailyLogDays),
        Slot(ACTION_PILL, REQUEST_PILL, settings.pillEnabled, settings.pillMinutes, settings.pillDays),
        Slot(ACTION_APPOINTMENT, REQUEST_APPOINTMENT, settings.appointmentEnabled, settings.appointmentMinutes, settings.appointmentDays),
        Slot(ACTION_BACKUP, REQUEST_BACKUP, settings.backupEnabled, settings.backupMinutes, settings.backupDays)
    )

    /** Sets or cancels every reminder alarm from the saved settings. */
    fun schedule(context: Context, settings: ReminderSettings) {
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(AlarmManager::class.java) ?: return
        for (slot in slots(settings)) {
            setNext(
                appContext, alarmManager, slot.action, slot.requestCode,
                enabled = slot.enabled && !settings.silencedAll,
                minutesOfDay = slot.minutes,
                days = slot.days,
                settings = settings
            )
        }
    }

    fun cancelAll(context: Context) {
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(AlarmManager::class.java) ?: return
        for (slot in slots(ReminderSettings())) {
            alarmManager.cancel(pendingIntent(appContext, slot.action, slot.requestCode))
        }
    }

    fun scheduleFromStore(context: Context) {
        val app = context.applicationContext as? WillowApp ?: return
        CoroutineScope(Dispatchers.IO).launch {
            val settings = app.container.repository.remindersFlow.first()
            schedule(app, settings)
        }
    }

    private fun setNext(
        context: Context,
        alarmManager: AlarmManager,
        action: String,
        requestCode: Int,
        enabled: Boolean,
        minutesOfDay: Int,
        days: Set<java.time.DayOfWeek>,
        settings: ReminderSettings,
        now: LocalDateTime = LocalDateTime.now()
    ) {
        val intent = pendingIntent(context, action, requestCode)
        alarmManager.cancel(intent)
        if (!enabled) return
        val next = ReminderPlan.nextTrigger(
            after = now,
            minutesOfDay = minutesOfDay,
            days = days,
            quietStart = settings.quietStartMinutes,
            quietEnd = settings.quietEndMinutes,
            quietEnabled = settings.quietEnabled
        ) ?: return
        val triggerMillis = next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        try {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, intent)
        } catch (_: SecurityException) {
            // Exact alarms are not requested; if the system refuses, the reminder is skipped.
        }
    }

    private fun pendingIntent(context: Context, action: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).setAction(action)
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun notify(context: Context, channelId: String, notificationId: Int, content: NotificationContent) {
        if (!canNotify(context)) return
        val openApp = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            0,
            openApp,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        // Discreet styles hide the text on the lock screen. Only "Show details" lets the
        // lock screen show what the reminder is about.
        val visibility = if (content.showOnLockScreen) {
            NotificationCompat.VISIBILITY_PRIVATE
        } else {
            NotificationCompat.VISIBILITY_SECRET
        }
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_willow)
            .setContentTitle(content.title)
            .setContentText(content.text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(content.text))
            .setVisibility(visibility)
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        } catch (_: SecurityException) {
            // Permission was revoked between the check and the call. Nothing to do.
        }
    }

    private fun canNotify(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    private val ALL_ACTIONS = setOf(ACTION_DAILY, ACTION_PERIOD, ACTION_PILL, ACTION_APPOINTMENT, ACTION_BACKUP)

    /** Handles all reminder alarms and sets the next one for the kind that fired. */
    class ReminderReceiver : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val action = intent.action ?: return
            if (action !in ALL_ACTIONS) return
            val pending = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val app = context.applicationContext as? WillowApp ?: return@launch
                    val repo = app.container.repository
                    val dao = app.container.logDao
                    val settings = repo.remindersFlow.first()
                    val privacy = repo.privacyFlow.first()
                    val style = privacy.notificationStyle
                    val today = LocalDate.now()
                    val slot = slots(settings).firstOrNull { it.action == action } ?: return@launch

                    if (!settings.silencedAll && slot.enabled) {
                        when (action) {
                            ACTION_DAILY -> {
                                val loggedToday = dao.getAll().any { it.epochDay == today.toEpochDay() }
                                if (ReminderPlan.shouldShowDaily(settings, loggedToday)) {
                                    NotificationText.daily(style, logged = false, pronouns = privacy.pronouns, hideGendered = privacy.hideGenderedWords)
                                        ?.let { notify(context, CHANNEL_DAILY, NOTIFICATION_DAILY, it) }
                                }
                            }
                            ACTION_PERIOD -> {
                                val profile = repo.profileFlow.first()
                                val periodDays = dao.getAll().map { it.toDomain() }.filter { it.isPeriodDay }.map { it.date }
                                val prediction = CyclePredictor.predict(profile.toCycleProfile(), periodDays, today)
                                val days = prediction.daysUntilNextPeriod
                                if (!prediction.isLate && days in 0..settings.periodDaysBefore.toLong()) {
                                    val whenText = when (days) {
                                        0L -> AppStrings.get(R.string.rplan_when_today)
                                        1L -> AppStrings.get(R.string.rplan_when_tomorrow)
                                        else -> AppStrings.plural(R.plurals.rplan_when_in_days, days.toInt(), days.toInt())
                                    }
                                    notify(
                                        context, CHANNEL_PERIOD, NOTIFICATION_PERIOD,
                                        NotificationText.period(
                                            style, whenText, DateMath.formatShortWithYear(prediction.nextPeriodStart),
                                            pronouns = privacy.pronouns,
                                            hideGendered = privacy.hideGenderedWords,
                                            trackingFor = privacy.trackingFor
                                        )
                                    )
                                }
                            }
                            ACTION_PILL -> {
                                if (ReminderPlan.shouldShowPill(settings)) {
                                    notify(context, CHANNEL_PILL, NOTIFICATION_PILL, NotificationText.pill(style))
                                }
                            }
                            ACTION_APPOINTMENT -> {
                                val allLogs = dao.getAll().map { it.toDomain() }
                                val appointmentSoon = allLogs.any { log ->
                                    val text = log.appointment
                                    !text.isNullOrBlank() && !log.date.isBefore(today) &&
                                        ChronoUnit.DAYS.between(today, log.date) <= 1
                                }
                                if (ReminderPlan.shouldShowAppointment(settings, appointmentSoon)) {
                                    val appointmentToday = allLogs.any { log ->
                                        val text = log.appointment
                                        !text.isNullOrBlank() && log.date == today
                                    }
                                    notify(
                                        context, CHANNEL_APPOINTMENT, NOTIFICATION_APPOINTMENT,
                                        NotificationText.appointment(
                                            style,
                                            AppStrings.get(if (appointmentToday) R.string.rplan_when_today else R.string.rplan_when_tomorrow)
                                        )
                                    )
                                }
                            }
                            ACTION_BACKUP -> {
                                val last = privacy.autoBackupLastDay
                                val due = last == null || AutoBackup.isDue(last, today.toEpochDay(), privacy.autoBackupIntervalDays)
                                if (ReminderPlan.shouldShowBackup(settings, privacy.autoBackupEnabled, due)) {
                                    notify(context, CHANNEL_BACKUP, NOTIFICATION_BACKUP, NotificationText.backup(style))
                                }
                            }
                        }
                    }

                    // Set the next one-shot alarm for this kind. If the settings changed, the
                    // newest values win.
                    val latest = repo.remindersFlow.first()
                    val latestSlot = slots(latest).firstOrNull { it.action == action }
                    val alarmManager = app.getSystemService(AlarmManager::class.java)
                    if (latestSlot != null && alarmManager != null) {
                        setNext(
                            app, alarmManager, action, slot.requestCode,
                            enabled = latestSlot.enabled && !latest.silencedAll,
                            minutesOfDay = latestSlot.minutes,
                            days = latestSlot.days,
                            settings = latest,
                            now = LocalDateTime.now().plusSeconds(5)
                        )
                    }
                } catch (error: Exception) {
                    // A reminder must never crash the app.
                    com.mangotini.willow.data.ErrorLog.record(context, "Reminder failed: ${error.javaClass.simpleName}")
                } finally {
                    pending.finish()
                }
            }
        }
    }

    /** Puts alarms back after a phone restart or an app update. */
    class BootReceiver : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == Intent.ACTION_BOOT_COMPLETED ||
                intent.action == Intent.ACTION_MY_PACKAGE_REPLACED
            ) {
                scheduleFromStore(context)
            }
        }
    }
}
