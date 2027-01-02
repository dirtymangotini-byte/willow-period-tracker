package com.mangotini.willow.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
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
import com.mangotini.willow.domain.ContraceptionMethod
import com.mangotini.willow.domain.DateMath
import com.mangotini.willow.domain.HygienePlan
import com.mangotini.willow.domain.HygieneProduct
import com.mangotini.willow.domain.HygieneReminder
import com.mangotini.willow.domain.ReminderPlan
import com.mangotini.willow.domain.ReminderKind
import com.mangotini.willow.domain.needsTamponSafety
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
    const val ACTION_RENEWAL = "com.mangotini.willow.action.RENEWAL_REMINDER"
    const val ACTION_HYGIENE = "com.mangotini.willow.action.HYGIENE_REMINDER"
    const val ACTION_PILL_TAKEN = "com.mangotini.willow.action.PILL_TAKEN_REMINDER"
    const val ACTION_PACK_CHANGE = "com.mangotini.willow.action.PACK_CHANGE_REMINDER"
    const val ACTION_WEEKLY = "com.mangotini.willow.action.WEEKLY_CHECK_IN_REMINDER"
    const val ACTION_DONE = "com.mangotini.willow.action.REMINDER_DONE"
    const val ACTION_SNOOZE = "com.mangotini.willow.action.REMINDER_SNOOZE"
    const val EXTRA_SNOOZE_ACTION = "extra_snooze_action"
    const val EXTRA_SNOOZE_MINUTES = "extra_snooze_minutes"
    const val EXTRA_SNOOZE_NOTIFICATION = "extra_snooze_notification"
    const val EXTRA_DONE_KIND = "extra_done_kind"

    const val CHANNEL_DAILY = "daily_log"
    const val CHANNEL_PERIOD = "period_reminder"
    const val CHANNEL_PILL = "pill_reminder"
    const val CHANNEL_APPOINTMENT = "appointment_reminder"
    const val CHANNEL_BACKUP = "backup_reminder"
    const val CHANNEL_RENEWAL = "renewal_reminder"
    const val CHANNEL_HYGIENE = "hygiene_reminder"
    const val CHANNEL_PACK = "pack_change_reminder"
    const val CHANNEL_WEEKLY = "weekly_check_in_reminder"

    private const val REQUEST_DAILY = 4101
    private const val REQUEST_PERIOD = 4102
    private const val REQUEST_PILL = 4103
    private const val REQUEST_APPOINTMENT = 4104
    private const val REQUEST_BACKUP = 4105
    private const val REQUEST_RENEWAL = 4106
    private const val REQUEST_HYGIENE = 4107
    private const val NOTIFICATION_DAILY = 4201
    private const val NOTIFICATION_PERIOD = 4202
    private const val NOTIFICATION_PILL = 4203
    private const val NOTIFICATION_APPOINTMENT = 4204
    private const val NOTIFICATION_BACKUP = 4205
    private const val NOTIFICATION_RENEWAL = 4206
    private const val NOTIFICATION_HYGIENE = 4207
    private const val REQUEST_PILL_TAKEN = 4108
    private const val REQUEST_PACK_CHANGE = 4109
    private const val REQUEST_WEEKLY = 4110
    private const val NOTIFICATION_PILL_TAKEN = 4208
    private const val NOTIFICATION_PACK_CHANGE = 4209
    private const val NOTIFICATION_WEEKLY = 4210

    /** Reminder time for the daily renewal check. */
    private const val RENEWAL_CHECK_MINUTES = 9 * 60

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
                ),
                channel(
                    CHANNEL_RENEWAL,
                    AppStrings.get(R.string.chan_renewal_name),
                    AppStrings.get(R.string.chan_renewal_desc)
                ),
                channel(
                    CHANNEL_HYGIENE,
                    AppStrings.get(R.string.chan_hygiene_name),
                    AppStrings.get(R.string.chan_hygiene_desc)
                ),
                channel(
                    CHANNEL_PACK,
                    AppStrings.get(R.string.chan_pack_name),
                    AppStrings.get(R.string.chan_pack_desc)
                ),
                channel(
                    CHANNEL_WEEKLY,
                    AppStrings.get(R.string.chan_weekly_name),
                    AppStrings.get(R.string.chan_weekly_desc)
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
        Slot(ACTION_BACKUP, REQUEST_BACKUP, settings.backupEnabled, settings.backupMinutes, settings.backupDays),
        Slot(ACTION_PILL_TAKEN, REQUEST_PILL_TAKEN, settings.pillTakenEnabled, settings.pillTakenMinutes, settings.pillTakenDays),
        Slot(ACTION_PACK_CHANGE, REQUEST_PACK_CHANGE, settings.packChangeEnabled, settings.packChangeMinutes, settings.packChangeDays),
        Slot(ACTION_WEEKLY, REQUEST_WEEKLY, settings.weeklyCheckInEnabled, settings.weeklyCheckInMinutes, settings.weeklyCheckInDays)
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

    private fun kindForNotification(channelId: String, notificationId: Int): ReminderKind? = when (notificationId) {
        NOTIFICATION_DAILY -> ReminderKind.DAILY_LOG
        NOTIFICATION_PERIOD -> ReminderKind.PERIOD
        NOTIFICATION_PILL -> ReminderKind.PILL
        NOTIFICATION_PILL_TAKEN -> ReminderKind.PILL_TAKEN
        NOTIFICATION_PACK_CHANGE -> ReminderKind.PACK_CHANGE
        NOTIFICATION_WEEKLY -> ReminderKind.WEEKLY_CHECK_IN
        NOTIFICATION_APPOINTMENT -> ReminderKind.APPOINTMENT
        NOTIFICATION_BACKUP -> ReminderKind.BACKUP
        else -> null
    }

    private fun actionForKind(kind: ReminderKind): String = when (kind) {
        ReminderKind.DAILY_LOG -> ACTION_DAILY
        ReminderKind.PERIOD -> ACTION_PERIOD
        ReminderKind.PILL -> ACTION_PILL
        ReminderKind.PILL_TAKEN -> ACTION_PILL_TAKEN
        ReminderKind.PACK_CHANGE -> ACTION_PACK_CHANGE
        ReminderKind.WEEKLY_CHECK_IN -> ACTION_WEEKLY
        ReminderKind.APPOINTMENT -> ACTION_APPOINTMENT
        ReminderKind.BACKUP -> ACTION_BACKUP
    }

    private fun requestCodeForAction(action: String): Int = when (action) {
        ACTION_PERIOD -> REQUEST_PERIOD
        ACTION_DAILY -> REQUEST_DAILY
        ACTION_PILL -> REQUEST_PILL
        ACTION_APPOINTMENT -> REQUEST_APPOINTMENT
        ACTION_BACKUP -> REQUEST_BACKUP
        ACTION_PILL_TAKEN -> REQUEST_PILL_TAKEN
        ACTION_PACK_CHANGE -> REQUEST_PACK_CHANGE
        ACTION_WEEKLY -> REQUEST_WEEKLY
        else -> 4199
    }

    fun notify(context: Context, channelId: String, notificationId: Int, content: NotificationContent) {
        if (!canNotify(context)) return
        val kind = kindForNotification(channelId, notificationId)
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
        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_willow)
            .setContentTitle(content.title)
            .setContentText(content.text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(content.text))
            .setVisibility(visibility)
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
        // The locked-screen version never names a health term.
        val lockBuilder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_willow)
            .setContentTitle(content.lockTitle)
            .setContentText(content.lockText)
        builder.setPublicVersion(lockBuilder.build())
        if (kind != null) {
            val doneIntent = Intent(context, ReminderReceiver::class.java).apply {
                action = ACTION_DONE
                putExtra(EXTRA_DONE_KIND, kind.name)
                putExtra(EXTRA_SNOOZE_NOTIFICATION, notificationId)
            }
            val donePending = PendingIntent.getBroadcast(
                context,
                notificationId * 10 + 1,
                doneIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(0, AppStrings.get(R.string.notif_action_done), donePending)
            val reminderAction = actionForKind(kind)
            for (snooze in com.mangotini.willow.domain.SnoozeDuration.entries) {
                val snoozeIntent = Intent(context, ReminderReceiver::class.java).apply {
                    action = ACTION_SNOOZE
                    putExtra(EXTRA_SNOOZE_ACTION, reminderAction)
                    putExtra(EXTRA_SNOOZE_MINUTES, snooze.minutes)
                    putExtra(EXTRA_SNOOZE_NOTIFICATION, notificationId)
                }
                val snoozePending = PendingIntent.getBroadcast(
                    context,
                    notificationId * 10 + 2 + snooze.ordinal,
                    snoozeIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                builder.addAction(0, snooze.label, snoozePending)
            }
        }
        val linkUrl = content.linkUrl
        if (linkUrl != null) {
            val view = Intent(Intent.ACTION_VIEW, Uri.parse(linkUrl)).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            val linkIntent = PendingIntent.getActivity(
                context,
                1,
                view,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(0, content.linkLabel.orEmpty(), linkIntent)
        }
        val notification = builder.build()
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

    private val ALL_ACTIONS = setOf(
        ACTION_DAILY, ACTION_PERIOD, ACTION_PILL, ACTION_APPOINTMENT, ACTION_BACKUP,
        ACTION_PILL_TAKEN, ACTION_PACK_CHANGE, ACTION_WEEKLY
    )

    private const val HYGIENE_PREFIX = "$ACTION_HYGIENE."

    private fun hygieneAction(product: HygieneProduct): String = HYGIENE_PREFIX + product.name

    private fun hygieneProduct(action: String): HygieneProduct? =
        if (action.startsWith(HYGIENE_PREFIX)) HygieneProduct.fromName(action.removePrefix(HYGIENE_PREFIX)) else null

    private fun isKnownAction(action: String): Boolean =
        action in ALL_ACTIONS || hygieneProduct(action) != null || action == ACTION_RENEWAL ||
            action == ACTION_DONE || action == ACTION_SNOOZE

    /**
     * Reschedules the renewal and hygiene reminders from saved data. Called at app start, after
     * boot, and after the user changes a method, an interval or a mark.
     */
    fun syncBeyond(context: Context) {
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(AlarmManager::class.java) ?: return
        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                val app = appContext as? WillowApp ?: return@launch
                val repo = app.container.repository
                val settings = repo.remindersFlow.first()
                val methods = repo.contraceptionFlow.first()
                val hygiene = repo.hygieneFlow.first()
                val now = LocalDateTime.now()
                val nowMillis = System.currentTimeMillis()

                // Renewal check: one alarm a day at 09:00 while any method is saved.
                val renewalIntent = pendingIntent(appContext, ACTION_RENEWAL, REQUEST_RENEWAL)
                alarmManager.cancel(renewalIntent)
                if (!settings.silencedAll && methods.isNotEmpty()) {
                    val next = ReminderPlan.nextTrigger(
                        after = now,
                        minutesOfDay = RENEWAL_CHECK_MINUTES,
                        days = ReminderPlan.ALL_DAYS,
                        quietStart = settings.quietStartMinutes,
                        quietEnd = settings.quietEndMinutes,
                        quietEnabled = settings.quietEnabled
                    )
                    if (next != null) {
                        alarmManager.setAndAllowWhileIdle(
                            AlarmManager.RTC_WAKEUP,
                            next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(),
                            renewalIntent
                        )
                    }
                }

                // Hygiene: one alarm for each product that is on.
                for (product in HygieneProduct.entries) {
                    val reminder = hygiene.firstOrNull { it.product == product } ?: continue
                    val intent = pendingIntent(appContext, hygieneAction(product), REQUEST_HYGIENE + product.ordinal)
                    alarmManager.cancel(intent)
                    if (settings.silencedAll || !reminder.enabled) continue
                    val due = HygienePlan.nextDueMillis(reminder, nowMillis) ?: continue
                    val trigger = maxOf(due, nowMillis + 1000L)
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, intent)
                }
            }
        }
    }

    /** Handles all reminder alarms and sets the next one for the kind that fired. */
    class ReminderReceiver : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val action = intent.action ?: return
            if (!isKnownAction(action)) return
            val pending = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val app = context.applicationContext as? WillowApp ?: return@launch
                    val repo = app.container.repository
                    val dao = app.container.logDao
                    val settings = repo.remindersFlow.first()
                    val privacy = repo.privacyFlow.first()
                    val style = privacy.notificationStyle
                    val neutral = privacy.neutralNotifications
                    val hideLock = privacy.hideNotificationContentOnLockScreen
                    val today = LocalDate.now()

                    if (action == ACTION_DONE) {
                        val kind = com.mangotini.willow.domain.ReminderKind.fromName(intent.getStringExtra(EXTRA_DONE_KIND))
                        if (kind != null) {
                            repo.updateReminderHistory {
                                com.mangotini.willow.domain.ReminderHistory.markDone(it, kind, System.currentTimeMillis())
                            }
                        }
                        val id = intent.getIntExtra(EXTRA_SNOOZE_NOTIFICATION, 0)
                        if (id != 0) NotificationManagerCompat.from(context).cancel(id)
                        return@launch
                    }

                    if (action == ACTION_SNOOZE) {
                        val originalAction = intent.getStringExtra(EXTRA_SNOOZE_ACTION) ?: return@launch
                        val minutes = intent.getIntExtra(EXTRA_SNOOZE_MINUTES, 5)
                        val id = intent.getIntExtra(EXTRA_SNOOZE_NOTIFICATION, 0)
                        if (id != 0) NotificationManagerCompat.from(context).cancel(id)
                        val alarmManager = app.getSystemService(AlarmManager::class.java)
                        if (alarmManager != null) {
                            val at = com.mangotini.willow.domain.SnoozeRules.snoozeMillis(System.currentTimeMillis(), minutes)
                            val pi = pendingIntent(context, originalAction, requestCodeForAction(originalAction))
                            runCatching { alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi) }
                        }
                        return@launch
                    }

                    val slot = slots(settings).firstOrNull { it.action == action }
                    val hygieneProduct = hygieneProduct(action)

                    if (hygieneProduct != null) {
                        // Hygiene reminder: notify when the product is still on, then set the next one.
                        val reminder = repo.hygieneFlow.first().firstOrNull { it.product == hygieneProduct }
                        if (!settings.silencedAll && reminder != null && reminder.enabled) {
                            notify(
                                context,
                                CHANNEL_HYGIENE,
                                NOTIFICATION_HYGIENE + hygieneProduct.ordinal,
                                NotificationText.hygiene(
                                    style = style,
                                    productLabel = hygieneProduct.label,
                                    tampon = hygieneProduct.needsTamponSafety(),
                                    neutral = neutral,
                                    hideOnLockScreen = hideLock
                                )
                            )
                        }
                        val latest = repo.hygieneFlow.first().firstOrNull { it.product == hygieneProduct }
                        val alarmManager = app.getSystemService(AlarmManager::class.java)
                        if (latest != null && latest.enabled && alarmManager != null) {
                            val nowMillis = System.currentTimeMillis()
                            alarmManager.setAndAllowWhileIdle(
                                AlarmManager.RTC_WAKEUP,
                                HygienePlan.nextAfterFire(latest, nowMillis),
                                pendingIntent(app, hygieneAction(hygieneProduct), REQUEST_HYGIENE + hygieneProduct.ordinal)
                            )
                        }
                        return@launch
                    }

                    if (action == ACTION_RENEWAL) {
                        val methods = repo.contraceptionFlow.first()
                        if (!settings.silencedAll) {
                            val next = methods
                                .filter { it.isDueSoon(today) }
                                .minByOrNull { it.renewalDue }
                            if (next != null) {
                                val days = next.daysUntilDue(today)
                                val whenText = when {
                                    days < 0L -> AppStrings.get(R.string.notif_renewal_overdue, (-days).toInt())
                                    days == 0L -> AppStrings.get(R.string.rplan_when_today)
                                    days == 1L -> AppStrings.get(R.string.rplan_when_tomorrow)
                                    else -> AppStrings.plural(R.plurals.rplan_when_in_days, days.toInt(), days.toInt())
                                }
                                notify(
                                    context,
                                    CHANNEL_RENEWAL,
                                    NOTIFICATION_RENEWAL,
                                    NotificationText.contraceptionRenewal(
                                        style = style,
                                        kindLabel = next.kind.label,
                                        whenText = whenText,
                                        dateText = DateMath.formatShortWithYear(next.renewalDue),
                                        neutral = neutral,
                                        hideOnLockScreen = hideLock
                                    )
                                )
                            }
                        }
                        val alarmManager = app.getSystemService(AlarmManager::class.java)
                        if (alarmManager != null) {
                            setNext(
                                app, alarmManager, ACTION_RENEWAL, REQUEST_RENEWAL,
                                enabled = !settings.silencedAll,
                                minutesOfDay = RENEWAL_CHECK_MINUTES,
                                days = ReminderPlan.ALL_DAYS,
                                settings = settings,
                                now = LocalDateTime.now().plusSeconds(5)
                            )
                        }
                        return@launch
                    }

                    if (slot == null) return@launch
                    if (!settings.silencedAll && slot.enabled) {
                        when (action) {
                            ACTION_DAILY -> {
                                val loggedToday = dao.getAll().any { it.epochDay == today.toEpochDay() }
                                if (ReminderPlan.shouldShowDaily(settings, loggedToday)) {
                                    NotificationText.daily(
                                        style, logged = false, pronouns = privacy.pronouns,
                                        hideGendered = privacy.hideGenderedWords,
                                        neutral = neutral, hideOnLockScreen = hideLock
                                    )?.let { notify(context, CHANNEL_DAILY, NOTIFICATION_DAILY, it) }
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
                                            trackingFor = privacy.trackingFor,
                                            neutral = neutral,
                                            hideOnLockScreen = hideLock
                                        )
                                    )
                                }
                            }
                            ACTION_PILL -> {
                                if (ReminderPlan.shouldShowPill(settings)) {
                                    notify(
                                        context, CHANNEL_PILL, NOTIFICATION_PILL,
                                        NotificationText.pill(style, neutral = neutral, hideOnLockScreen = hideLock)
                                    )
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
                                            AppStrings.get(if (appointmentToday) R.string.rplan_when_today else R.string.rplan_when_tomorrow),
                                            neutral = neutral,
                                            hideOnLockScreen = hideLock
                                        )
                                    )
                                }
                            }
                            ACTION_BACKUP -> {
                                val last = privacy.autoBackupLastDay
                                val due = last == null || AutoBackup.isDue(last, today.toEpochDay(), privacy.autoBackupIntervalDays)
                                if (ReminderPlan.shouldShowBackup(settings, privacy.autoBackupEnabled, due)) {
                                    notify(
                                        context, CHANNEL_BACKUP, NOTIFICATION_BACKUP,
                                        NotificationText.backup(style, neutral = neutral, hideOnLockScreen = hideLock)
                                    )
                                }
                            }
                            ACTION_PILL_TAKEN -> {
                                notify(
                                    context, CHANNEL_PILL, NOTIFICATION_PILL_TAKEN,
                                    NotificationText.pillTaken(style, neutral = neutral, hideOnLockScreen = hideLock)
                                )
                            }
                            ACTION_PACK_CHANGE -> {
                                notify(
                                    context, CHANNEL_PACK, NOTIFICATION_PACK_CHANGE,
                                    NotificationText.packChange(style, neutral = neutral, hideOnLockScreen = hideLock)
                                )
                            }
                            ACTION_WEEKLY -> {
                                notify(
                                    context, CHANNEL_WEEKLY, NOTIFICATION_WEEKLY,
                                    NotificationText.weeklyCheckIn(style, neutral = neutral, hideOnLockScreen = hideLock)
                                )
                            }
                        }
                        val kind = when (action) {
                            ACTION_DAILY -> com.mangotini.willow.domain.ReminderKind.DAILY_LOG
                            ACTION_PERIOD -> com.mangotini.willow.domain.ReminderKind.PERIOD
                            ACTION_PILL -> com.mangotini.willow.domain.ReminderKind.PILL
                            ACTION_PILL_TAKEN -> com.mangotini.willow.domain.ReminderKind.PILL_TAKEN
                            ACTION_PACK_CHANGE -> com.mangotini.willow.domain.ReminderKind.PACK_CHANGE
                            ACTION_WEEKLY -> com.mangotini.willow.domain.ReminderKind.WEEKLY_CHECK_IN
                            ACTION_APPOINTMENT -> com.mangotini.willow.domain.ReminderKind.APPOINTMENT
                            ACTION_BACKUP -> com.mangotini.willow.domain.ReminderKind.BACKUP
                            else -> null
                        }
                        if (kind != null) {
                            repo.updateReminderHistory {
                                com.mangotini.willow.domain.ReminderHistory.markMissed(it, kind, System.currentTimeMillis())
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
                syncBeyond(context)
            }
        }
    }
}
