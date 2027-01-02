package com.mangotini.willow.domain

import java.time.LocalDate

/**
 * What a partner share card can show. The user chooses each optional part.
 * Cycle summary and fertility for today are always shown; symptoms, intimacy and notes are off
 * by default and only appear when the user ticks them on.
 */
data class PartnerShareOptions(
    val includeSymptoms: Boolean = false,
    val includeIntimacy: Boolean = false,
    val includeNotes: Boolean = false,
    val passphrase: String? = null
)

/** A plain-text partner share card. Nothing is uploaded; it is generated on the phone. */
object PartnerShareContent {

    /** Builds the text the card shows. Pure: safe to test without Android. */
    fun buildText(
        prediction: CyclePrediction,
        logs: Map<LocalDate, DayLog>,
        today: LocalDate,
        options: PartnerShareOptions,
        fertilityLabel: String = prediction.fertilityBand.name
    ): String {
        val lines = mutableListOf<String>()
        lines.add("Willow partner view")
        lines.add("Generated on the phone. Not medical advice.")
        lines.add("")
        // Cycle summary
        lines.add("Cycle summary")
        lines.add("Cycle start: ${prediction.cycleStart}")
        lines.add("Cycle day: ${prediction.cycleDay}")
        lines.add("Next period estimate: ${prediction.nextPeriodStart}")
        lines.add("Phase: ${prediction.phase}")
        lines.add("")
        // Fertility today
        lines.add("Fertility today")
        lines.add("Band: $fertilityLabel")
        lines.add("")
        if (options.includeSymptoms) {
            val todayLog = logs[today]
            val symptoms = todayLog?.symptoms?.joinToString(", ") ?: "none logged"
            lines.add("Symptoms today: $symptoms")
        }
        if (options.includeIntimacy) {
            val todayLog = logs[today]
            val intimacy = todayLog?.sex ?: "none logged"
            lines.add("Intimacy today: $intimacy")
        }
        if (options.includeNotes) {
            val todayLog = logs[today]
            val note = todayLog?.note?.takeIf { it.isNotBlank() } ?: "none"
            lines.add("Notes today: $note")
        }
        if (options.includeSymptoms || options.includeIntimacy || options.includeNotes) {
            lines.add("")
        }
        lines.add("Limits: this card shows only what the user chose to include. It is an estimate, not contraception.")
        return lines.joinToString("\n")
    }

    /** True when the card may be shared (content is never empty). */
    fun canShare(text: String): Boolean = text.isNotBlank()
}
