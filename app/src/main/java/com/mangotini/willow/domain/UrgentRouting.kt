package com.mangotini.willow.domain

import com.mangotini.willow.R
import com.mangotini.willow.text.AppStrings

/** Care level for an urgent-symptom match. Always shown as a calm banner, never a red alarm. */
enum class CareLevel { EMERGENCY, SAME_DAY, CRISIS_SUPPORT }

/** What the person ticked in the safety check on the log screen. */
data class UrgentInput(
    val veryHeavyBleeding: Boolean = false,
    val dizziness: Boolean = false,
    val chestPain: Boolean = false,
    val breathlessness: Boolean = false,
    val possiblePregnancy: Boolean = false,
    val pregnancyBleedingOrPain: Boolean = false,
    val fainting: Boolean = false,
    val shoulderPain: Boolean = false,
    val suddenSeverePain: Boolean = false,
    val selfHarmThoughts: Boolean = false
) {
    val hasAny: Boolean
        get() = veryHeavyBleeding || dizziness || chestPain || breathlessness || possiblePregnancy ||
            pregnancyBleedingOrPain || fainting || shoulderPain || suddenSeverePain || selfHarmThoughts
}

/** One matched urgent rule, with the care level and the named source. */
data class UrgentMatch(
    val topic: UrgentTopic,
    val level: CareLevel,
    val title: String,
    val advice: String,
    val sourceName: String,
    val sourceUrl: String
)

enum class UrgentTopic { HEAVY_BLEEDING, POSSIBLE_PREGNANCY, SELF_HARM }

data class UrgentAssessment(
    val matches: List<UrgentMatch>,
    val caveat: String = AppStrings.get(R.string.urgent_caveat)
) {
    val hasMatch: Boolean get() = matches.isNotEmpty()
    val highestLevel: CareLevel?
        get() = matches.minByOrNull { levelOrder(it.level) }?.level

    private fun levelOrder(level: CareLevel): Int = when (level) {
        CareLevel.EMERGENCY -> 0
        CareLevel.CRISIS_SUPPORT -> 1
        CareLevel.SAME_DAY -> 2
    }
}

/**
 * Routes urgent symptoms to the right care level and names the source. It is a simple rule
 * list, not a diagnosis. A missing match does not mean the person is safe, so every result
 * carries the caveat. It never stores anything and never blocks logging.
 */
object UrgentRouting {

    fun evaluate(input: UrgentInput): UrgentAssessment {
        val matches = mutableListOf<UrgentMatch>()

        if (input.veryHeavyBleeding && (input.dizziness || input.chestPain || input.breathlessness)) {
            matches += UrgentMatch(
                topic = UrgentTopic.HEAVY_BLEEDING,
                level = CareLevel.EMERGENCY,
                title = AppStrings.get(R.string.urgent_bleeding_title),
                advice = AppStrings.get(R.string.urgent_bleeding_advice),
                sourceName = AppStrings.get(R.string.urgent_source_nhs_heavy_periods),
                sourceUrl = "https://www.nhs.uk/conditions/heavy-periods/"
            )
        }

        if (input.possiblePregnancy && input.pregnancyBleedingOrPain) {
            val redFlags = input.fainting || input.shoulderPain || input.suddenSeverePain
            matches += if (redFlags) {
                UrgentMatch(
                    topic = UrgentTopic.POSSIBLE_PREGNANCY,
                    level = CareLevel.EMERGENCY,
                    title = AppStrings.get(R.string.urgent_pregnancy_red_flag_title),
                    advice = AppStrings.get(R.string.urgent_pregnancy_red_flag_advice),
                    sourceName = AppStrings.get(R.string.urgent_source_nhs_ectopic),
                    sourceUrl = "https://www.nhs.uk/conditions/ectopic-pregnancy/"
                )
            } else {
                UrgentMatch(
                    topic = UrgentTopic.POSSIBLE_PREGNANCY,
                    level = CareLevel.SAME_DAY,
                    title = AppStrings.get(R.string.urgent_pregnancy_title),
                    advice = AppStrings.get(R.string.urgent_pregnancy_advice),
                    sourceName = AppStrings.get(R.string.urgent_source_nhs_ectopic),
                    sourceUrl = "https://www.nhs.uk/conditions/ectopic-pregnancy/"
                )
            }
        }

        if (input.selfHarmThoughts) {
            matches += UrgentMatch(
                topic = UrgentTopic.SELF_HARM,
                level = CareLevel.CRISIS_SUPPORT,
                title = AppStrings.get(R.string.urgent_self_harm_title),
                advice = AppStrings.get(R.string.urgent_self_harm_advice),
                sourceName = AppStrings.get(R.string.urgent_source_nhs_mental_health),
                sourceUrl = "https://www.nhs.uk/mental-health/feelings-symptoms-behaviours/behaviours/help-for-suicidal-thoughts/"
            )
        }

        return UrgentAssessment(matches)
    }

    /** Calm banner text for the no-match case. No match is not proof of safety. */
    fun noMatchNote(): String = AppStrings.get(R.string.urgent_no_match)
}
