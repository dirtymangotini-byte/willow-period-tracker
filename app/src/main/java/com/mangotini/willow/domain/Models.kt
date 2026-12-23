package com.mangotini.willow.domain

import java.time.LocalDate

/** Why the person is using Willow. Changes the home screen focus, not the predictions. */
enum class Goal(val title: String, val description: String) {
    TRACK_CYCLE("Track my cycle", "See your phases, period and fertile days."),
    TRYING_TO_CONCEIVE("Trying to conceive", "Focus on ovulation and your fertile window.");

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

/** Everything logged for one calendar day. */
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
    val note: String = ""
) {
    val isPeriodDay: Boolean get() = flow?.isPeriod == true

    val hasAnything: Boolean
        get() = flow != null || symptoms.isNotEmpty() || moods.isNotEmpty() || discharge != null ||
            sex != null || ovulationTest != null || (waterMl ?: 0) > 0 || temperatureC != null ||
            weightKg != null || note.isNotBlank()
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
    val cycles: List<CycleRecord>
)

/** Predicted state of one calendar day. Logged data is applied on top in the UI layer. */
data class DayStatus(
    val isPredictedPeriod: Boolean = false,
    val isFertile: Boolean = false,
    val isPredictedOvulation: Boolean = false,
    val cycleDay: Int? = null,
    val phase: Phase? = null
)
