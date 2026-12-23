package com.mangotini.willow.domain

import com.mangotini.willow.R
import com.mangotini.willow.text.AppStrings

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

    val LATE_NOTE: String
        get() = AppStrings.get(R.string.guide_late_note)

    private fun question(id: String, textRes: Int, vararg optionRes: Int): GuideQuestion =
        GuideQuestion(id, AppStrings.get(textRes), optionRes.map { AppStrings.get(it) })

    private fun buildLate(): GuideFlow = GuideFlow(
        id = "late",
        title = AppStrings.get(R.string.guide_late_title),
        summary = AppStrings.get(R.string.guide_late_summary),
        questions = listOf(
            question(
                "sex",
                R.string.guide_late_q_sex_text,
                R.string.guide_opt_yes,
                R.string.guide_opt_no,
                R.string.guide_opt_not_sure
            ),
            question(
                "test",
                R.string.guide_late_q_test_text,
                R.string.guide_late_q_test_opt1,
                R.string.guide_late_q_test_opt2,
                R.string.guide_late_q_test_opt3
            ),
            question(
                "late",
                R.string.guide_late_q_late_text,
                R.string.guide_late_q_late_opt1,
                R.string.guide_late_q_late_opt2,
                R.string.guide_late_q_late_opt3
            )
        ),
        source = HealthLibrary.nhsPeriods
    ) { answers ->
        val sex = answers["sex"] ?: 0
        val test = answers["test"] ?: 0
        val late = answers["late"] ?: 0

        val meaning = mutableListOf<String>()
        val watch = mutableListOf<String>()
        val seeGp = mutableListOf<String>()
        var urgent = false
        var title = AppStrings.get(R.string.guide_late_out_default_title)
        var source = HealthLibrary.nhsPeriods

        if (test == 2) {
            title = AppStrings.get(R.string.guide_late_out_positive_title)
            meaning += AppStrings.get(R.string.guide_late_out_positive_meaning1)
            watch += AppStrings.get(R.string.guide_late_out_positive_watch1)
            seeGp += AppStrings.get(R.string.guide_late_out_positive_seegp1)
            urgent = true
            source = HealthLibrary.nhsTrying
        } else if (sex != 1) {
            title = AppStrings.get(R.string.guide_late_out_possible_title)
            meaning += AppStrings.get(R.string.guide_late_out_possible_meaning1)
            watch += AppStrings.get(R.string.guide_late_out_possible_watch1)
            seeGp += AppStrings.get(R.string.guide_late_out_possible_seegp1)
            source = HealthLibrary.nhsTrying
        } else {
            title = AppStrings.get(R.string.guide_late_out_nopreg_title)
            meaning += AppStrings.get(R.string.guide_late_out_nopreg_meaning1)
            meaning += AppStrings.get(R.string.guide_late_out_nopreg_meaning2)
            watch += AppStrings.get(R.string.guide_late_out_nopreg_watch1)
            seeGp += AppStrings.get(R.string.guide_late_out_nopreg_seegp1)
            source = HealthLibrary.nhsPeriods
        }
        if (late == 2 && test != 2) {
            seeGp += AppStrings.get(R.string.guide_late_out_late_seegp_extra)
        }
        GuideOutcome(
            title = title,
            meaning = meaning,
            watch = watch,
            seeGp = seeGp,
            source = source,
            urgent = urgent
        )
    }

    private fun buildHeavy(): GuideFlow = GuideFlow(
        id = "heavy",
        title = AppStrings.get(R.string.guide_heavy_title),
        summary = AppStrings.get(R.string.guide_heavy_summary),
        questions = listOf(
            question(
                "change",
                R.string.guide_heavy_q_change_text,
                R.string.guide_heavy_q_change_opt1,
                R.string.guide_heavy_q_change_opt2,
                R.string.guide_heavy_q_change_opt3
            ),
            question(
                "length",
                R.string.guide_heavy_q_length_text,
                R.string.guide_heavy_q_length_opt1,
                R.string.guide_heavy_q_length_opt2
            ),
            question(
                "tired",
                R.string.guide_heavy_q_tired_text,
                R.string.guide_opt_no,
                R.string.guide_opt_yes
            )
        ),
        source = HealthLibrary.nhsHeavyPeriods
    ) { answers ->
        val change = answers["change"] ?: 0
        val length = answers["length"] ?: 0
        val tired = answers["tired"] ?: 0
        val heavy = change == 0 || length == 1

        val meaning = mutableListOf<String>()
        val watch = mutableListOf<String>()
        val seeGp = mutableListOf<String>()

        if (heavy) {
            meaning += AppStrings.get(R.string.guide_heavy_out_heavy_meaning1)
            seeGp += AppStrings.get(R.string.guide_heavy_out_heavy_seegp1)
            seeGp += AppStrings.get(R.string.guide_heavy_out_heavy_seegp2)
        } else {
            meaning += AppStrings.get(R.string.guide_heavy_out_usual_meaning1)
            watch += AppStrings.get(R.string.guide_heavy_out_usual_watch1)
            seeGp += AppStrings.get(R.string.guide_heavy_out_usual_seegp1)
        }
        if (tired == 1) {
            meaning += AppStrings.get(R.string.guide_heavy_out_tired_meaning1)
            seeGp += AppStrings.get(R.string.guide_heavy_out_tired_seegp1)
        }
        watch += AppStrings.get(R.string.guide_heavy_watch1)
        GuideOutcome(
            title = AppStrings.get(
                if (heavy) R.string.guide_heavy_out_heavy_title else R.string.guide_heavy_out_usual_title
            ),
            meaning = meaning,
            watch = watch,
            seeGp = seeGp,
            source = HealthLibrary.nhsHeavyPeriods
        )
    }

    private fun buildIrregular(): GuideFlow = GuideFlow(
        id = "irregular",
        title = AppStrings.get(R.string.guide_irregular_title),
        summary = AppStrings.get(R.string.guide_irregular_summary),
        questions = listOf(
            question(
                "spread",
                R.string.guide_irregular_q_spread_text,
                R.string.guide_irregular_q_spread_opt1,
                R.string.guide_irregular_q_spread_opt2,
                R.string.guide_irregular_q_spread_opt3
            ),
            question(
                "length",
                R.string.guide_irregular_q_length_text,
                R.string.guide_irregular_q_length_opt1,
                R.string.guide_irregular_q_length_opt2,
                R.string.guide_irregular_q_length_opt3
            ),
            question(
                "other",
                R.string.guide_irregular_q_other_text,
                R.string.guide_opt_no,
                R.string.guide_opt_yes
            )
        ),
        source = HealthLibrary.nhsPeriods
    ) { answers ->
        val spread = answers["spread"] ?: 0
        val length = answers["length"] ?: 0
        val other = answers["other"] ?: 0
        val irregular = spread >= 1 || length >= 1

        val meaning = mutableListOf<String>()
        val watch = mutableListOf<String>()
        val seeGp = mutableListOf<String>()

        if (irregular) {
            meaning += AppStrings.get(R.string.guide_irregular_out_varies_meaning1)
            meaning += AppStrings.get(R.string.guide_irregular_out_varies_meaning2)
            seeGp += AppStrings.get(R.string.guide_irregular_out_varies_seegp1)
        } else {
            meaning += AppStrings.get(R.string.guide_irregular_out_regular_meaning1)
            watch += AppStrings.get(R.string.guide_irregular_out_regular_watch1)
            seeGp += AppStrings.get(R.string.guide_irregular_out_regular_seegp1)
        }
        if (other == 1) {
            meaning += AppStrings.get(R.string.guide_irregular_out_pcos_meaning1)
            seeGp += AppStrings.get(R.string.guide_irregular_out_pcos_seegp1)
        }
        watch += AppStrings.get(R.string.guide_irregular_watch1)
        GuideOutcome(
            title = AppStrings.get(
                if (irregular) R.string.guide_irregular_out_varies_title else R.string.guide_irregular_out_regular_title
            ),
            meaning = meaning,
            watch = watch,
            seeGp = seeGp,
            source = HealthLibrary.nhsPeriods
        )
    }

    private fun buildPain(): GuideFlow = GuideFlow(
        id = "pain",
        title = AppStrings.get(R.string.guide_pain_title),
        summary = AppStrings.get(R.string.guide_pain_summary),
        questions = listOf(
            question(
                "stops",
                R.string.guide_pain_q_stops_text,
                R.string.guide_opt_yes,
                R.string.guide_opt_no
            ),
            question(
                "relief",
                R.string.guide_pain_q_relief_text,
                R.string.guide_pain_q_relief_opt1,
                R.string.guide_pain_q_relief_opt2,
                R.string.guide_pain_q_relief_opt3,
                R.string.guide_pain_q_relief_opt4
            ),
            question(
                "other",
                R.string.guide_pain_q_other_text,
                R.string.guide_opt_no,
                R.string.guide_opt_yes
            )
        ),
        source = HealthLibrary.nhsPeriodPain
    ) { answers ->
        val stops = answers["stops"] ?: 0
        val relief = answers["relief"] ?: 0
        val other = answers["other"] ?: 0
        val bad = stops == 0 || relief >= 1

        val meaning = mutableListOf<String>()
        val watch = mutableListOf<String>()
        val seeGp = mutableListOf<String>()

        if (bad) {
            meaning += AppStrings.get(R.string.guide_pain_out_bad_meaning1)
            seeGp += AppStrings.get(R.string.guide_pain_out_bad_seegp1)
        } else {
            meaning += AppStrings.get(R.string.guide_pain_out_mild_meaning1)
            watch += AppStrings.get(R.string.guide_pain_out_mild_watch1)
            seeGp += AppStrings.get(R.string.guide_pain_out_mild_seegp1)
        }
        if (other == 1) {
            meaning += AppStrings.get(R.string.guide_pain_out_other_meaning1)
            seeGp += AppStrings.get(R.string.guide_pain_out_other_seegp1)
        }
        watch += AppStrings.get(R.string.guide_pain_watch1)
        GuideOutcome(
            title = AppStrings.get(
                if (bad) R.string.guide_pain_out_bad_title else R.string.guide_pain_out_mild_title
            ),
            meaning = meaning,
            watch = watch,
            seeGp = seeGp,
            source = HealthLibrary.nhsPeriodPain
        )
    }

    val late: GuideFlow get() = buildLate()
    val heavy: GuideFlow get() = buildHeavy()
    val irregular: GuideFlow get() = buildIrregular()
    val pain: GuideFlow get() = buildPain()

    val flows: List<GuideFlow> get() = listOf(late, heavy, irregular, pain)

    fun flowById(id: String): GuideFlow? = flows.firstOrNull { it.id == id }

    /** True when every question in the flow has an answer inside the option range. */
    fun isComplete(flow: GuideFlow, answers: Map<String, Int>): Boolean =
        flow.questions.all { question ->
            val chosen = answers[question.id]
            chosen != null && chosen in question.options.indices
        }
}
