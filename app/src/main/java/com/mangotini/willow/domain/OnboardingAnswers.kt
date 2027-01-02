package com.mangotini.willow.domain

import com.mangotini.willow.R
import com.mangotini.willow.text.AppStrings
import java.time.LocalDate

enum class CycleRegularity(private val labelRes: Int) {
    REGULAR(R.string.onboard_regularity_regular),
    IRREGULAR(R.string.onboard_regularity_irregular),
    UNSURE(R.string.onboard_regularity_unsure);

    val label: String get() = AppStrings.get(labelRes)
}

/** One condition choice from onboarding. PREFER_NOT_TO_SAY never changes the cycle context. */
enum class OnboardingCondition(val id: String, private val labelRes: Int) {
    PCOS("PCOS", R.string.onboard_condition_pcos),
    PERIMENOPAUSE("PERIMENOPAUSE", R.string.onboard_condition_perimenopause),
    IRREGULAR_CYCLES("IRREGULAR", R.string.onboard_condition_irregular),
    PREFER_NOT_TO_SAY("PREFER_NOT_TO_SAY", R.string.onboard_condition_prefer_not);

    val label: String get() = AppStrings.get(labelRes)
}

/** Onboarding contraception method choices. The label is the method shown. */
enum class OnboardingContraception(private val labelRes: Int) {
    NONE(R.string.onboard_contraception_none),
    PILL(R.string.onboard_contraception_pill),
    CONDOM(R.string.onboard_contraception_condom),
    IUD(R.string.onboard_contraception_iud),
    IMPLANT(R.string.onboard_contraception_implant),
    INJECTION(R.string.onboard_contraception_injection),
    RING(R.string.onboard_contraception_ring),
    OTHER(R.string.onboard_contraception_other),
    PREFER_NOT_TO_SAY(R.string.onboard_condition_prefer_not);

    val label: String get() = AppStrings.get(labelRes)

    companion object {
        fun fromName(name: String?): OnboardingContraception =
            entries.firstOrNull { it.name == name } ?: PREFER_NOT_TO_SAY
    }
}

/** Everything the onboarding steps collect. Baseline symptoms and answers feed the context layer. */
data class OnboardingAnswers(
    val goal: Goal = Goal.TRACK_CYCLE,
    val lastPeriodStart: LocalDate = LocalDate.now(),
    val cycleLength: Int = 28,
    val periodLength: Int = 5,
    /** Age gate: the person confirmed they are 18 or older. */
    val ageConfirmed: Boolean = false,
    val regularity: CycleRegularity = CycleRegularity.UNSURE,
    val contraception: OnboardingContraception = OnboardingContraception.PREFER_NOT_TO_SAY,
    val conditions: Set<OnboardingCondition> = emptySet(),
    val baselineSymptoms: Set<String> = emptySet()
) {
    /**
     * Maps the onboarding answers to the cycle context layer. PCOS, perimenopause and an
     * irregular pattern each widen the estimate range with a plain reason. Prefer not to say
     * and unsure keep the context neutral.
     */
    fun cycleContext(): CycleContext = when {
        OnboardingCondition.PCOS in conditions -> CycleContext.PCOS
        OnboardingCondition.PERIMENOPAUSE in conditions -> CycleContext.PERIMENOPAUSE
        regularity == CycleRegularity.IRREGULAR || OnboardingCondition.IRREGULAR_CYCLES in conditions ->
            CycleContext.IRREGULAR
        else -> CycleContext.NONE
    }

    val effectiveCycleLength: Int get() = cycleLength.coerceIn(15, 60)
    val effectivePeriodLength: Int get() = periodLength.coerceIn(1, 14)
}
