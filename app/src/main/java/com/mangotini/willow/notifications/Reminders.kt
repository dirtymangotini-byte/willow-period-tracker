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
import com.mangotini.willow.data.ReminderSettings
import com.mangotini.willow.data.toDomain
import com.mangotini.willow.domain.CyclePredictor
import com.mangotini.willow.domain.DateMath
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/** Local reminders built on AlarmManager and NotificationManager. No server is involved. */
object Reminders {

    const val ACTION_DAILY = "com.mangotini.willow.action.DAILY_REMINDER"
    const val ACTION_PERIOD = "com.mangotini.willow.action.PERIOD_REMINDER"
    const val CHANNEL_DAILY = "daily_log"
    const val CHANNEL_PERIOD = "period_reminder"

    private const val REQUEST_DAILY = 4101
    private const val REQUEST_PERIOD = 4102
    private const val NOTIFICATION_DAILY = 4201
    private const val NOTIFICATION_PERIOD = 4202
    private const val PERIOD_CHECK_MINUTES = 9 * 60

    fun ensureChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val daily = NotificationChannel(
            CHANNEL_DAILY,
            "Daily log reminder",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply { description = "A gentle nudge to log how you feel." }
        val period = NotificationChannel(
            CHANNEL_PERIOD,
            "Period coming soon",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply { description = "A heads-up before your predicted period." }
        manager.createNotificationChannels(listOf(daily, period))
    }

    /** Sets or cancels both repeating alarms from the saved settings. */
    fun schedule(context: Context, settings: ReminderSettings) {
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(AlarmManager::class.java) ?: return
        setAlarm(appContext, alarmManager, ACTION_DAILY, REQUEST_DAILY, settings.dailyLogEnabled, settings.dailyLogMinutes)
        setAlarm(appContext, alarmManager, ACTION_PERIOD, REQUEST_PERIOD, settings.periodEnabled, PERIOD_CHECK_MINUTES)
    }

    fun cancelAll(context: Context) {
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(AlarmManager::class.java) ?: return
        alarmManager.cancel(pendingIntent(appContext, ACTION_DAILY, REQUEST_DAILY))
        alarmManager.cancel(pendingIntent(appContext, ACTION_PERIOD, REQUEST_PERIOD))
    }

    fun scheduleFromStore(context: Context) {
        val app = context.applicationContext as? WillowApp ?: return
        CoroutineScope(Dispatchers.IO).launch {
            val settings = app.container.repository.remindersFlow.first()
            schedule(app, settings)
        }
    }

    private fun setAlarm(
        context: Context,
        alarmManager: AlarmManager,
        action: String,
        requestCode: Int,
        enabled: Boolean,
        minutesOfDay: Int
    ) {
        val intent = pendingIntent(context, action, requestCode)
        alarmManager.cancel(intent)
        if (!enabled) return

        val now = LocalDateTime.now()
        var trigger = now.toLocalDate().atTime((minutesOfDay / 60).coerceIn(0, 23), (minutesOfDay % 60).coerceIn(0, 59))
        if (!trigger.isAfter(now)) trigger = trigger.plusDays(1)
        val triggerMillis = trigger.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        alarmManager.setInexactRepeating(AlarmManager.RTC_WAKEUP, triggerMillis, AlarmManager.INTERVAL_DAY, intent)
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

    /** Handles both repeating alarms. */
    class ReminderReceiver : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val action = intent.action ?: return
            if (action != ACTION_DAILY && action != ACTION_PERIOD) return
            val pending = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val app = context.applicationContext as? WillowApp ?: return@launch
                    val repo = app.container.repository
                    val dao = app.container.logDao
                    val settings = repo.remindersFlow.first()
                    val style = repo.privacyFlow.first().notificationStyle
                    val today = LocalDate.now()

                    if (action == ACTION_DAILY && settings.dailyLogEnabled) {
                        val loggedToday = dao.getAll().any { it.epochDay == today.toEpochDay() }
                        val content = NotificationText.daily(style, loggedToday)
                        if (content != null) {
                            notify(context, CHANNEL_DAILY, NOTIFICATION_DAILY, content)
                        }
                    }

                    if (action == ACTION_PERIOD && settings.periodEnabled) {
                        val profile = repo.profileFlow.first()
                        val periodDays = dao.getAll().map { it.toDomain() }.filter { it.isPeriodDay }.map { it.date }
                        val prediction = CyclePredictor.predict(profile.toCycleProfile(), periodDays, today)
                        val days = prediction.daysUntilNextPeriod
                        if (!prediction.isLate && days in 0..settings.periodDaysBefore.toLong()) {
                            val whenText = when (days) {
                                0L -> "today"
                                1L -> "tomorrow"
                                else -> "in $days days"
                            }
                            notify(
                                context, CHANNEL_PERIOD, NOTIFICATION_PERIOD,
                                NotificationText.period(style, whenText, DateMath.formatShortWithYear(prediction.nextPeriodStart))
                            )
                        }
                    }
                } catch (_: Exception) {
                    // A reminder must never crash the app.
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
