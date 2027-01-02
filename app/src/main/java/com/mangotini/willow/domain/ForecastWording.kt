package com.mangotini.willow.domain

import com.mangotini.willow.R
import com.mangotini.willow.text.AppStrings

/**
 * Plain-language wording for the honest forecast. Pure Kotlin so it can be unit tested and
 * reused by Today, the calendar, the cycle ring, the clinician summary and the PDF.
 *
 * Rules:
 * - Range first, then the single most likely date: "Likely between 12 and 16 January" then
 *   "Most likely 14 January".
 * - When the forecast is refused, no date is returned at all. [refusalReason] and [refusalHelp]
 *   say why and what will help.
 */
object ForecastWording {

    /** Why Willow cannot forecast yet, or null when [CyclePrediction.forecastable] is true. */
    fun refusalReason(prediction: CyclePrediction): String? {
        if (prediction.forecastable) return null
        if (prediction.staleHistory) return AppStrings.get(R.string.forecast_refused_stale)
        if (prediction.forecastExpired) return AppStrings.get(R.string.forecast_refused_expired)
        val logged = prediction.blockedCyclesLogged
        return when {
            logged <= 0 -> AppStrings.get(R.string.forecast_refused_no_history)
            logged < CyclePredictor.MIN_FORECAST_CYCLES ->
                AppStrings.get(R.string.forecast_refused_no_cycles, logged, CyclePredictor.MIN_FORECAST_CYCLES)
            else -> AppStrings.get(R.string.forecast_refused_varied, logged, prediction.variationDays)
        }
    }

    /** What will help reach the bar, or null when a forecast exists. */
    fun refusalHelp(prediction: CyclePrediction): String? {
        if (prediction.forecastable) return null
        if (prediction.staleHistory || prediction.forecastExpired) {
            return AppStrings.get(R.string.forecast_refused_stale_help)
        }
        return if (prediction.blockedCyclesLogged < CyclePredictor.MIN_FORECAST_CYCLES) {
            AppStrings.get(
                R.string.forecast_refused_help_cycles,
                prediction.blockedCyclesNeeded.coerceAtLeast(1)
            )
        } else {
            AppStrings.get(R.string.forecast_refused_help_varied, CyclePredictor.MAX_FORECAST_VARIATION_DAYS)
        }
    }

    /** "Likely between 12 and 16 January" or "Likely between 30 Dec and 3 Jan". */
    fun periodRangeLine(prediction: CyclePrediction): String {
        val earliest = prediction.nextPeriodEarliest
        val latest = prediction.nextPeriodLatest
        return if (earliest.year == latest.year && earliest.month == latest.month) {
            AppStrings.get(
                R.string.today_likely_between_same_month,
                earliest.dayOfMonth,
                latest.dayOfMonth,
                DateMath.formatMonthName(earliest)
            )
        } else {
            AppStrings.get(
                R.string.today_likely_between,
                DateMath.formatDayMonth(earliest),
                DateMath.formatDayMonth(latest)
            )
        }
    }

    /** "Most likely 14 January". Always shown after [periodRangeLine]. */
    fun mostLikelyLine(prediction: CyclePrediction): String =
        AppStrings.get(R.string.today_most_likely_date, DateMath.formatDayMonth(prediction.nextPeriodStart))

    /** Range-first line for the clinician summary and PDF, with the Estimated label. */
    fun clinicianNextPeriodLine(prediction: CyclePrediction): String =
        if (prediction.forecastable) {
            AppStrings.get(
                R.string.clinician_range_first,
                DateMath.formatDayMonth(prediction.nextPeriodEarliest),
                DateMath.formatDayMonth(prediction.nextPeriodLatest),
                DateMath.formatDayMonth(prediction.nextPeriodStart)
            )
        } else {
            AppStrings.get(R.string.clinician_refused, refusalReason(prediction).orEmpty())
        }
}
