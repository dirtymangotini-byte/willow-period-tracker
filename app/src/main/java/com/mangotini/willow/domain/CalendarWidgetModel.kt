package com.mangotini.willow.domain

import com.mangotini.willow.R
import com.mangotini.willow.text.AppStrings
import java.time.LocalDate
import java.time.YearMonth

/** How one day looks in the calendar widget. */
enum class WidgetMark { NONE, RECORDED, ESTIMATED_PERIOD, ESTIMATED_FERTILE }

data class WidgetDay(
    val date: LocalDate?,
    /** Day number to draw, or null for padding cells. */
    val dayOfMonth: Int?,
    val mark: WidgetMark,
    val isToday: Boolean
)

/**
 * What the home screen widget shows for one month. [legend] is null in discreet mode, and
 * [title] is neutral there. Predicted marks only appear when the honest forecast rule allows
 * a forecast, and recorded period days always win over estimates.
 */
data class WidgetMonth(
    val month: YearMonth,
    val title: String,
    val weekdays: List<String>,
    val days: List<WidgetDay>,
    val legend: String?,
    val discreet: Boolean,
    val hasForecast: Boolean
)

object CalendarWidgetModel {

    fun build(
        today: LocalDate,
        logs: Map<LocalDate, DayLog>,
        prediction: CyclePrediction?,
        showFertility: Boolean,
        discreet: Boolean
    ): WidgetMonth {
        val month = YearMonth.from(today)
        val forecastable = prediction?.forecastable == true
        val title = if (discreet) {
            AppStrings.get(R.string.widget_title_discreet)
        } else {
            AppStrings.get(R.string.widget_title) + " · " + DateMath.formatMonthYear(month)
        }
        val legend = if (discreet) {
            null
        } else {
            AppStrings.get(R.string.widget_legend)
        }
        val cells = DateMath.monthGrid(month).map { date ->
            if (date == null) {
                WidgetDay(null, null, WidgetMark.NONE, false)
            } else {
                val recorded = logs[date]?.isPeriodDay == true
                val status = if (prediction != null) CyclePredictor.statusFor(prediction, date) else DayStatus()
                val mark = when {
                    recorded -> WidgetMark.RECORDED
                    !forecastable -> WidgetMark.NONE
                    status.isPredictedPeriod -> WidgetMark.ESTIMATED_PERIOD
                    showFertility && status.isFertile -> WidgetMark.ESTIMATED_FERTILE
                    else -> WidgetMark.NONE
                }
                WidgetDay(date, date.dayOfMonth, mark, date == today)
            }
        }
        return WidgetMonth(
            month = month,
            title = title,
            weekdays = DateMath.weekdayInitials,
            days = cells,
            legend = legend,
            discreet = discreet,
            hasForecast = forecastable && prediction != null
        )
    }
}
