package com.mangotini.willow.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.view.View
import android.widget.RemoteViews
import com.mangotini.willow.MainActivity
import com.mangotini.willow.R
import com.mangotini.willow.WillowApp
import com.mangotini.willow.data.toDomain
import com.mangotini.willow.domain.CalendarWidgetModel
import com.mangotini.willow.domain.CyclePredictor
import com.mangotini.willow.domain.NotificationStyle
import com.mangotini.willow.domain.WidgetMark
import com.mangotini.willow.domain.WidgetMonth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * Home screen calendar widget. It is local only: it reads the encrypted database on the phone
 * and shows this month with recorded period days, the predicted period and fertile days.
 * The honest rules apply: no predicted marks when a forecast is refused, and no period or
 * fertile words when discreet notification wording is on (or the notification style is Hidden).
 * One tap opens Willow.
 */
class CalendarWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        if (appWidgetIds.isEmpty()) return
        val pending = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val model = loadModel(appContext)
                for (widgetId in appWidgetIds) {
                    runCatching { appWidgetManager.updateAppWidget(widgetId, buildRemoteViews(appContext, model, widgetId)) }
                }
            } finally {
                pending.finish()
            }
        }
    }

    companion object {

        private val dayIds = intArrayOf(
            R.id.widget_day_0, R.id.widget_day_1, R.id.widget_day_2, R.id.widget_day_3, R.id.widget_day_4, R.id.widget_day_5, R.id.widget_day_6,
            R.id.widget_day_7, R.id.widget_day_8, R.id.widget_day_9, R.id.widget_day_10, R.id.widget_day_11, R.id.widget_day_12, R.id.widget_day_13,
            R.id.widget_day_14, R.id.widget_day_15, R.id.widget_day_16, R.id.widget_day_17, R.id.widget_day_18, R.id.widget_day_19, R.id.widget_day_20,
            R.id.widget_day_21, R.id.widget_day_22, R.id.widget_day_23, R.id.widget_day_24, R.id.widget_day_25, R.id.widget_day_26, R.id.widget_day_27,
            R.id.widget_day_28, R.id.widget_day_29, R.id.widget_day_30, R.id.widget_day_31, R.id.widget_day_32, R.id.widget_day_33, R.id.widget_day_34,
            R.id.widget_day_35, R.id.widget_day_36, R.id.widget_day_37, R.id.widget_day_38, R.id.widget_day_39, R.id.widget_day_40, R.id.widget_day_41
        )

        private val weekdayIds = intArrayOf(
            R.id.widget_weekday_0, R.id.widget_weekday_1, R.id.widget_weekday_2, R.id.widget_weekday_3,
            R.id.widget_weekday_4, R.id.widget_weekday_5, R.id.widget_weekday_6
        )

        /** Asks every placed widget to refresh after data or settings change. */
        fun updateAll(context: Context) {
            val appContext = context.applicationContext
            runCatching {
                val manager = AppWidgetManager.getInstance(appContext) ?: return
                val ids = manager.getAppWidgetIds(ComponentName(appContext, CalendarWidgetProvider::class.java))
                if (ids.isEmpty()) return
                val intent = Intent(appContext, CalendarWidgetProvider::class.java).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                }
                appContext.sendBroadcast(intent)
            }
        }

        /** Reads the saved data and builds the widget month. Falls back to an empty month on any error. */
        suspend fun loadModel(context: Context): WidgetMonth {
            val today = LocalDate.now()
            val app = context.applicationContext as? WillowApp
                ?: return CalendarWidgetModel.build(today, emptyMap(), null, showFertility = true, discreet = false)
            return runCatching {
                val repo = app.container.repository
                val profile = repo.profileFlow.first()
                val privacy = repo.privacyFlow.first()
                val pregnant = repo.pregnantRangesFlow.first()
                val logs = runCatching { app.container.openDatabase().logDao().getAll() }
                    .getOrDefault(emptyList())
                    .map { it.toDomain() }
                    .associateBy { it.date }
                val periodDays = logs.values.filter { it.isPeriodDay }.map { it.date }
                val prediction = CyclePredictor.predict(profile.toCycleProfile(), periodDays, today, pregnant)
                val discreet = privacy.neutralNotifications || privacy.notificationStyle == NotificationStyle.HIDDEN
                CalendarWidgetModel.build(
                    today = today,
                    logs = logs,
                    prediction = prediction,
                    showFertility = profile.goal.showsFertility,
                    discreet = discreet
                )
            }.getOrElse {
                CalendarWidgetModel.build(today, emptyMap(), null, showFertility = true, discreet = false)
            }
        }

        /** Builds the RemoteViews for one widget from [model]. Pure apart from resource lookup. */
        fun buildRemoteViews(context: Context, model: WidgetMonth, widgetId: Int): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_calendar)
            views.setTextViewText(R.id.widget_title, model.title)
            model.weekdays.forEachIndexed { index, label ->
                views.setTextViewText(weekdayIds[index], label)
            }
            model.days.forEachIndexed { index, day ->
                val id = dayIds[index]
                views.setTextViewText(id, day.dayOfMonth?.toString().orEmpty())
                if (day.dayOfMonth == null) {
                    views.setInt(id, "setBackgroundResource", android.R.color.transparent)
                    views.setTextColor(id, Color.parseColor("#2A1B22"))
                    return@forEachIndexed
                }
                val background = when {
                    day.isToday && day.mark == WidgetMark.NONE -> R.drawable.widget_day_today
                    day.mark == WidgetMark.RECORDED -> R.drawable.widget_day_period
                    day.mark == WidgetMark.ESTIMATED_PERIOD -> R.drawable.widget_day_estimated
                    day.mark == WidgetMark.ESTIMATED_FERTILE -> R.drawable.widget_day_fertile
                    else -> android.R.color.transparent
                }
                views.setInt(id, "setBackgroundResource", background)
                val textColor = when (day.mark) {
                    WidgetMark.RECORDED -> Color.WHITE
                    WidgetMark.ESTIMATED_PERIOD -> Color.parseColor("#A8234F")
                    WidgetMark.ESTIMATED_FERTILE -> Color.parseColor("#236454")
                    WidgetMark.NONE -> if (day.isToday) Color.parseColor("#7B2D5E") else Color.parseColor("#2A1B22")
                }
                views.setTextColor(id, textColor)
            }
            val legend = model.legend
            if (legend == null) {
                views.setViewVisibility(R.id.widget_legend, View.GONE)
            } else {
                views.setViewVisibility(R.id.widget_legend, View.VISIBLE)
                views.setTextViewText(R.id.widget_legend, legend)
            }
            val openApp = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val contentIntent = PendingIntent.getActivity(
                context,
                widgetId,
                openApp,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, contentIntent)
            return views
        }
    }
}
