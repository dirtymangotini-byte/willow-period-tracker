package com.mangotini.willow.domain

import com.mangotini.willow.R
import com.mangotini.willow.text.AppStrings
import java.time.LocalDate

/**
 * Life-stage and goal mode. Changes what Today shows and which log fields are offered. It never
 * changes or hides the data already logged: every mode reads the same logs.
 */
enum class Goal(private val titleRes: Int, private val descriptionRes: Int) {
    TRACK_CYCLE(R.string.model_goal_track_title, R.string.model_goal_track_desc),
    TRYING_TO_CONCEIVE(R.string.model_goal_trying_title, R.string.model_goal_trying_desc),
    CONTRACEPTION_ONLY(R.string.model_goal_contraception_title, R.string.model_goal_contraception_desc),
    PREGNANCY(R.string.model_goal_pregnancy_title, R.string.model_goal_pregnancy_desc),
    PERIMENOPAUSE(R.string.model_goal_perimenopause_title, R.string.model_goal_perimenopause_desc);

    val title: String get() = AppStrings.get(titleRes)
    val description: String get() = AppStrings.get(descriptionRes)

    /** True when Today and the calendar show a fertile window and ovulation estimate. */
    val showsFertility: Boolean get() = this == TRACK_CYCLE || this == TRYING_TO_CONCEIVE

    /** True when the log offers discharge, ovulation test and sex. */
    val showsFertilityLog: Boolean get() = this == TRYING_TO_CONCEIVE

    companion object {
        fun fromName(name: String?): Goal = entries.firstOrNull { it.name == name } ?: TRACK_CYCLE
    }
}

/** Menstrual flow logged for one day. Spotting is logged but does not count as a period day. */
enum class FlowLevel(private val labelRes: Int) {
    SPOTTING(R.string.model_flow_spotting),
    LIGHT(R.string.model_flow_light),
    MEDIUM(R.string.model_flow_medium),
    HEAVY(R.string.model_flow_heavy);

    val label: String get() = AppStrings.get(labelRes)

    val isPeriod: Boolean get() = this != SPOTTING

    companion object {
        fun fromName(name: String?): FlowLevel? = entries.firstOrNull { it.name == name }
    }
}

enum class Phase(private val labelRes: Int) {
    PERIOD(R.string.model_phase_period),
    FOLLICULAR(R.string.model_phase_follicular),
    OVULATION(R.string.model_phase_ovulation),
    LUTEAL(R.string.model_phase_luteal);

    val label: String get() = AppStrings.get(labelRes)
}

/**
 * Qualitative fertility band shown in place of a numeric chance of pregnancy. It is an estimate
 * from logged dates only: it never confirms ovulation and is never contraception.
 */
enum class FertilityBand(private val labelRes: Int) {
    /** Today is in the core estimated fertile window (higher-fertility estimate). */
    HIGHER_ESTIMATE(R.string.model_fertility_higher),

    /** Today is in the outer range of the estimated fertile window (possible). */
    POSSIBLE(R.string.model_fertility_possible),

    /** Today is outside the estimated fertile window. */
    OUTSIDE_WINDOW(R.string.model_fertility_outside);

    val label: String get() = AppStrings.get(labelRes)
}

enum class PredictionCertainty(private val labelRes: Int) {
    SETTINGS(R.string.model_certainty_settings),
    STEADY(R.string.model_certainty_steady),
    VARIABLE(R.string.model_certainty_variable),
    IRREGULAR(R.string.model_certainty_irregular);

    val label: String get() = AppStrings.get(labelRes)
}

/** How much a reminder shows on the lock screen and in the notification shade. */
enum class NotificationStyle(private val labelRes: Int, private val descriptionRes: Int) {
    HIDDEN(R.string.model_style_hidden_label, R.string.model_style_hidden_desc),
    GENERIC(R.string.model_style_generic_label, R.string.model_style_generic_desc),
    FULL(R.string.model_style_full_label, R.string.model_style_full_desc);

    val label: String get() = AppStrings.get(labelRes)
    val description: String get() = AppStrings.get(descriptionRes)

    companion object {
        fun fromName(name: String?): NotificationStyle = entries.firstOrNull { it.name == name } ?: HIDDEN
    }
}

/** Everything logged for one calendar day. Every field is optional. */
data class DayLog(
    val date: LocalDate,
    val flow: FlowLevel? = null,
    val symptoms: Set<String> = emptySet(),
    val moods: Set<String> = emptySet(),
    val discharge: String? = null,
    val sex: String? = null,
    /** Free note about sex for this day. Empty when not written. */
    val sexNote: String = "",
    val ovulationTest: String? = null,
    val waterMl: Int? = null,
    val temperatureC: Double? = null,
    val weightKg: Double? = null,
    val sleepHours: Double? = null,
    val exerciseMinutes: Int? = null,
    val cravings: String? = null,
    val appetite: String? = null,
    /** Headache severity: 1 mild, 2 moderate, 3 severe. Null when not logged. */
    val headache: Int? = null,
    /** Back pain severity: 1 mild, 2 moderate, 3 severe. Null when not logged. */
    val backPain: Int? = null,
    /** Breast tenderness severity: 1 mild, 2 moderate, 3 severe. Null when not logged. */
    val breastTenderness: Int? = null,
    val skin: String? = null,
    val digestion: String? = null,
    val libido: String? = null,
    val medication: String? = null,
    /** A second temperature reading for the same day, for example in the evening. */
    val temperatureEveningC: Double? = null,
    /** Perimenopause signs logged for this day, such as hot flushes or night sweats. */
    val menopauseSigns: Set<String> = emptySet(),
    /** Antenatal appointment or other pregnancy note for this day. */
    val appointment: String? = null,
    val note: String = "",
    /** Flow clots, when flow is logged: none, small, medium, large or with clots. */
    val clots: String? = null,
    /** Optional severity and routine flag per selected symptom. Never required. */
    val symptomDetails: Map<String, SymptomDetail> = emptyMap(),
    /** Intimacy events and drive levels for the day. Offered in every mode. */
    val intimacyEvents: Set<String> = emptySet(),
    /** Types of movement logged for the day. */
    val movementTypes: Set<String> = emptySet(),
    /** Lifestyle factors logged for the day. */
    val lifestyle: Set<String> = emptySet(),
    /** Sleep quality for the day: poor, fair, good or restful. */
    val sleepQuality: String? = null,
    /** Contraception used or noted for the day. */
    val contraception: Set<String> = emptySet(),
    /** Care, supplements and medication taken for the day. */
    val care: Set<String> = emptySet(),
    /** True when the user marked this day as a complete check-in. Only complete days count in patterns. */
    val completeCheckIn: Boolean = false,
    /** Name of the person who wrote this entry. Kept when logs are merged or transferred. */
    val author: String = "",
    /** Where each field came from when it was imported. Empty after a manual edit. */
    val provenance: Map<String, FieldProvenance> = emptyMap()
) {
    val isPeriodDay: Boolean get() = flow?.isPeriod == true

    val hasAnything: Boolean
        get() = flow != null || symptoms.isNotEmpty() || moods.isNotEmpty() || discharge != null ||
            sex != null || sexNote.isNotBlank() || ovulationTest != null || (waterMl ?: 0) > 0 || temperatureC != null ||
            weightKg != null || sleepHours != null || exerciseMinutes != null || cravings != null ||
            appetite != null || headache != null || backPain != null || breastTenderness != null ||
            skin != null || digestion != null || libido != null || medication != null ||
            temperatureEveningC != null || menopauseSigns.isNotEmpty() || appointment != null ||
            note.isNotBlank() || clots != null || symptomDetails.isNotEmpty() || intimacyEvents.isNotEmpty() ||
            movementTypes.isNotEmpty() || lifestyle.isNotEmpty() || sleepQuality != null ||
            contraception.isNotEmpty() || care.isNotEmpty() || provenance.isNotEmpty()
}

/**
 * Health context the user chooses for forecasts. It only widens the estimate range and adds a
 * plain reason; it never changes logged data and it is not a diagnosis.
 */
enum class CycleContext {
    NONE, IRREGULAR, PCOS, PERIMENOPAUSE
}

/** User-entered cycle settings. */
data class CycleProfile(
    val lastPeriodStart: LocalDate,
    val averageCycleLength: Int = 28,
    val periodLength: Int = 5,
    val lutealPhase: Int = 14,
    val learnFromHistory: Boolean = true,
    val cycleContext: CycleContext = CycleContext.NONE
)

/** One menstrual cycle, from the first period day to the day before the next period starts. */
data class CycleRecord(
    val start: LocalDate,
    val periodLengthDays: Int,
    val cycleLengthDays: Int?,
    val endInclusive: LocalDate?
)

data class CycleInsights(
    val averageCycleLength: Int?,
    val averagePeriodLength: Int?,
    val variationDays: Int?,
    val isRegular: Boolean?,
    val cycleCount: Int
)

data class CyclePrediction(
    val today: LocalDate,
    val cycleStart: LocalDate,
    /** Cycle day, or null when the history is stale and the day is withheld. */
    val cycleDay: Int?,
    val phase: Phase,
    val effectiveCycleLength: Int,
    val effectivePeriodLength: Int,
    val currentPeriodEnd: LocalDate,
    val fertileStart: LocalDate,
    val fertileEnd: LocalDate,
    val ovulation: LocalDate,
    val nextPeriodStart: LocalDate,
    val nextPeriodEnd: LocalDate,
    val daysUntilNextPeriod: Long,
    val daysUntilOvulation: Long,
    val isLate: Boolean,
    val lateDays: Int,
    /** Qualitative fertility band for today. Never a numeric chance of pregnancy. */
    val fertilityBand: FertilityBand,
    /** True when the effective lengths above come from logged history instead of settings. */
    val usingHistory: Boolean,
    val insights: CycleInsights,
    val cycles: List<CycleRecord>,
    /** Shortest and longest cycle length used for the estimate range. */
    val cycleLengthEarliest: Int = effectiveCycleLength,
    val cycleLengthLatest: Int = effectiveCycleLength,
    /** Possible start days of the next period. [nextPeriodStart] is the middle estimate. */
    val nextPeriodEarliest: LocalDate = nextPeriodStart,
    val nextPeriodLatest: LocalDate = nextPeriodStart,
    /** Possible ovulation days around [ovulation]. */
    val ovulationEarliest: LocalDate = ovulation,
    val ovulationLatest: LocalDate = ovulation,
    /** Possible fertile window around [fertileStart]..[fertileEnd]. Always an estimate. */
    val fertileEarliest: LocalDate = fertileStart,
    val fertileLatest: LocalDate = fertileEnd,
    val certainty: PredictionCertainty = PredictionCertainty.SETTINGS,
    /** Plain-English reason for this prediction, for example "Based on your last 6 cycles, averaging 29 days." */
    val explanation: String = "",
    /** Set when the history is too irregular for a reliable prediction. */
    val irregularNote: String? = null,
    /** Number of complete cycle lengths used for the learned average. */
    val cyclesUsed: Int = 0,
    /** Pregnant date ranges. Predictions stay off inside them. */
    val pregnantRanges: List<PregnantRange> = emptyList(),
    /**
     * True only when the honest-forecast rule allows a predicted date:
     * at least [CyclePredictor.MIN_FORECAST_CYCLES] complete cycles are logged and the spread of
     * their lengths is at most [CyclePredictor.MAX_FORECAST_VARIATION_DAYS] days.
     * When false, no predicted date may be shown anywhere; the UI explains why instead.
     */
    val forecastable: Boolean = true,
    /** Complete cycles used for the forecast rule, shown in the refusal sentence. */
    val blockedCyclesLogged: Int = 0,
    /** How many more complete cycles are needed to reach [CyclePredictor.MIN_FORECAST_CYCLES]. */
    val blockedCyclesNeeded: Int = 0,
    /** Spread in days between the shortest and longest recent complete cycle lengths. */
    val variationDays: Int = 0,
    /**
     * True when the last period start is more than [CyclePredictor.STALE_HISTORY_DAYS] days ago.
     * No cycle day or predicted date is shown; the user is asked for a new period date.
     */
    val staleHistory: Boolean = false,
    /**
     * True when the last predicted period window ended more than
     * [CyclePredictor.FORECAST_GRACE_DAYS] days ago. The forecast is withdrawn until a new period
     * date is logged.
     */
    val forecastExpired: Boolean = false
)

/**
 * A date range when the user was pregnant. [end] is null when the pregnancy is ongoing.
 * Pregnant days stay in the data. No period, fertile window or ovulation is predicted inside
 * them, and they are never counted as late or missed.
 */
data class PregnantRange(val start: LocalDate, val end: LocalDate? = null) {
    fun contains(date: LocalDate): Boolean =
        !date.isBefore(start) && (end == null || !date.isAfter(end))

    val isValid: Boolean get() = end == null || !end.isBefore(start)

    companion object {
        fun of(start: LocalDate, end: LocalDate?): PregnantRange? {
            val range = PregnantRange(start, end)
            return if (range.isValid) range else null
        }

        fun anyContains(ranges: Collection<PregnantRange>, date: LocalDate): Boolean =
            ranges.any { it.contains(date) }
    }
}

/** Predicted state of one calendar day. Logged data is applied on top in the UI layer. */
data class DayStatus(
    val isPredictedPeriod: Boolean = false,
    val isFertile: Boolean = false,
    val isPredictedOvulation: Boolean = false,
    val cycleDay: Int? = null,
    val phase: Phase? = null,
    /** True inside the wider estimate range for a predicted period. */
    val isPeriodRange: Boolean = false,
    /** True inside the wider estimate range for the fertile window. */
    val isFertileRange: Boolean = false,
    /** True when the day is inside a pregnant date range. */
    val isPregnant: Boolean = false
)
