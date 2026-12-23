package com.mangotini.willow.domain

import java.time.LocalDate

/**
 * Life-stage and goal mode. Changes what Today shows and which log fields are offered. It never
 * changes or hides the data already logged: every mode reads the same logs.
 */
enum class Goal(val title: String, val description: String) {
    TRACK_CYCLE("Track my cycle", "See your phases, period and fertile days."),
    TRYING_TO_CONCEIVE("Trying to conceive", "Focus on ovulation and your fertile window."),
    CONTRACEPTION_ONLY(
        "Contraception reminder only",
        "Track your periods and get reminders. No fertile window and no chance-of-pregnancy estimate."
    ),
    PREGNANCY("Pregnancy", "See your week of pregnancy, your due date and appointments."),
    PERIMENOPAUSE(
        "Perimenopause & menopause",
        "Track hot flushes, sleep, mood and changes to your cycle."
    );

    /** True when Today and the calendar show a fertile window and ovulation estimate. */
    val showsFertility: Boolean get() = this == TRACK_CYCLE || this == TRYING_TO_CONCEIVE

    /** True when the log offers discharge, ovulation test and sex. */
    val showsFertilityLog: Boolean get() = this == TRYING_TO_CONCEIVE

    companion object {
        fun fromName(name: String?): Goal = entries.firstOrNull { it.name == name } ?: TRACK_CYCLE
    }
}

/** Menstrual flow logged for one day. Spotting is logged but does not count as a period day. */
enum class FlowLevel(val label: String) {
    SPOTTING("Spotting"),
    LIGHT("Light"),
    MEDIUM("Medium"),
    HEAVY("Heavy");

    val isPeriod: Boolean get() = this != SPOTTING

    companion object {
        fun fromName(name: String?): FlowLevel? = entries.firstOrNull { it.name == name }
    }
}

enum class Phase(val label: String) {
    PERIOD("Period"),
    FOLLICULAR("Follicular"),
    OVULATION("Ovulation"),
    LUTEAL("Luteal")
}

enum class PregnancyChance(val label: String) {
    LOW("Low"),
    MEDIUM("Medium"),
    HIGH("High")
}

/** How much trust to put in a prediction, based on the logged history. */
enum class PredictionCertainty(val label: String) {
    SETTINGS("Based on your settings"),
    STEADY("Based on steady cycles"),
    VARIABLE("Based on cycles that vary"),
    IRREGULAR("History is too irregular to predict well")
}

/** How much a reminder shows on the lock screen and in the notification shade. */
enum class NotificationStyle(val label: String, val description: String) {
    HIDDEN("No details", "Shows only that there is a Willow reminder. Nothing about your cycle."),
    GENERIC("Generic", "Shows that it is a Willow reminder, with no cycle details."),
    FULL("Show details", "Shows period or log details in the notification.");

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
    val note: String = ""
) {
    val isPeriodDay: Boolean get() = flow?.isPeriod == true

    val hasAnything: Boolean
        get() = flow != null || symptoms.isNotEmpty() || moods.isNotEmpty() || discharge != null ||
            sex != null || ovulationTest != null || (waterMl ?: 0) > 0 || temperatureC != null ||
            weightKg != null || sleepHours != null || exerciseMinutes != null || cravings != null ||
            appetite != null || headache != null || backPain != null || breastTenderness != null ||
            skin != null || digestion != null || libido != null || medication != null ||
            temperatureEveningC != null || menopauseSigns.isNotEmpty() || appointment != null ||
            note.isNotBlank()
}

/** User-entered cycle settings. */
data class CycleProfile(
    val lastPeriodStart: LocalDate,
    val averageCycleLength: Int = 28,
    val periodLength: Int = 5,
    val lutealPhase: Int = 14,
    val learnFromHistory: Boolean = true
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
    val cycleDay: Int,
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
    val chance: PregnancyChance,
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
    val cyclesUsed: Int = 0
)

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
    val isFertileRange: Boolean = false
)
