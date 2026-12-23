package com.mangotini.willow.domain

/** One fixed question with a short list of answers. The chosen answer is its index. */
data class GuideQuestion(
    val id: String,
    val text: String,
    val options: List<String>
)

/** The answer a guide flow gives: what it can mean, what to watch, and when to see a GP. */
data class GuideOutcome(
    val title: String,
    val meaning: List<String>,
    val watch: List<String>,
    val seeGp: List<String>,
    val source: HealthSource,
    val urgent: Boolean = false
)

/**
 * A fixed, rule-based question flow. It asks a few questions, then picks one of the outcomes
 * written in [answering]. No AI model is used and nothing goes over the network.
 */
data class GuideFlow(
    val id: String,
    val title: String,
    val summary: String,
    val questions: List<GuideQuestion>,
    val source: HealthSource,
    val answering: (Map<String, Int>) -> GuideOutcome
) {
    fun outcome(answers: Map<String, Int>): GuideOutcome = answering(answers)
}

/**
 * Four short question flows: late period, heavy bleeding, irregular cycle, bad period pain.
 * The rules are plain if/then checks, so the same answers always give the same answer, and the
 * logic can be unit tested. Every outcome is general information, not medical advice, and has
 * a link to NHS guidance.
 */
object GuideFlows {

    const val LATE_NOTE = "This guide is general information, not medical advice."

    val late: GuideFlow = GuideFlow(
        id = "late",
        title = "My period is late",
        summary = "A few questions about how late you are and what might be behind it.",
        source = HealthLibrary.nhsPeriods
    ) {
        it
    }

    val heavy: GuideFlow = GuideFlow(
        id = "heavy",
        title = "My bleeding is heavy",
        summary = "A few questions about how heavy the bleeding is and how it affects you.",
        source = HealthLibrary.nhsHeavyPeriods
    ) {
        it
    }

    val irregular: GuideFlow = GuideFlow(
        id = "irregular",
        title = "My cycle is irregular",
        summary = "A few questions about how much your cycle length moves.",
        source = HealthLibrary.nhsPeriods
    ) {
        it
    }

    val pain: GuideFlow = GuideFlow(
        id = "pain",
        title = "My period pain is bad",
        summary = "A few questions about how strong the pain is and what it stops you doing.",
        source = HealthLibrary.nhsPeriodPain
    ) {
        it
    }

    val flows: List<GuideFlow> = listOf(late, heavy, irregular, pain)

    fun flowById(id: String): GuideFlow? = flows.firstOrNull { it.id == id }
}
