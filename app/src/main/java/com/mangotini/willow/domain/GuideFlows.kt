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
        questions = listOf(
            GuideQuestion(
                id = "sex",
                text = "Have you had sex without using contraception since your last period?",
                options = listOf("Yes", "No", "Not sure")
            ),
            GuideQuestion(
                id = "test",
                text = "Have you taken a pregnancy test?",
                options = listOf("Not yet", "Negative", "Positive")
            ),
            GuideQuestion(
                id = "late",
                text = "How late is your period?",
                options = listOf("A few days (up to 7)", "1 to 2 weeks", "More than 2 weeks")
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
        var title = "Your period is late"
        var source = HealthLibrary.nhsPeriods

        if (test == 2) {
            title = "A positive pregnancy test"
            meaning += "A positive test means you are pregnant. Home tests are very reliable when used on or after the first day of a missed period."
            watch += "Book an appointment with a GP or midwife to start antenatal care. In the UK you can also refer yourself to a local maternity service."
            seeGp += "See a GP or midwife to arrange care. Seek urgent help for heavy bleeding with pain, or if you feel faint."
            urgent = true
            source = HealthLibrary.nhsTrying
        } else if (sex != 1) {
            title = "Pregnancy is possible"
            meaning += "If you had sex without contraception, pregnancy is the first thing to check. A missed period is the most common early sign."
            watch += "Home pregnancy tests work best from the first day of a missed period. A negative test a few days late can become positive later, so retest in a few days if your period still does not come."
            seeGp += "See a GP if the test is positive, or if you have a negative test and still no period after 3 weeks, or pain in your lower belly or shoulder tip (seek urgent care for strong pain)."
            source = HealthLibrary.nhsTrying
        } else {
            title = "A late period without a pregnancy risk"
            meaning += "Periods can be a few days late for many reasons: stress, illness, travel, a change in sleep or weight, more exercise, or the start or end of your periods."
            meaning += "A cycle of up to 35 days is usually called regular, so a few days over your usual length can be normal."
            watch += "Log your next period start. Two or three cycles of dates help the app and your GP see the pattern."
            seeGp += "See a GP if your periods are regularly more than 35 days apart, if you have missed 3 months or more (and are not pregnant), or if the change is sudden and stays."
            source = HealthLibrary.nhsPeriods
        }
        if (late == 2 && test != 2) {
            seeGp += "You are more than 2 weeks late. If a pregnancy test is negative, book a GP appointment to talk about it."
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

    val heavy: GuideFlow = GuideFlow(
        id = "heavy",
        title = "My bleeding is heavy",
        summary = "A few questions about how heavy the bleeding is and how it affects you.",
        questions = listOf(
            GuideQuestion(
                id = "change",
                text = "How often do you need to change a pad or tampon?",
                options = listOf("Every 1 to 2 hours", "Every 3 to 4 hours", "Less often")
            ),
            GuideQuestion(
                id = "length",
                text = "How long does the bleeding last?",
                options = listOf("Up to 7 days", "More than 7 days")
            ),
            GuideQuestion(
                id = "tired",
                text = "Do you feel very tired or short of breath with your periods?",
                options = listOf("No", "Yes")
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
            meaning += "Your answers suggest heavy menstrual bleeding. That is bleeding heavy enough to affect your daily life. It is common and treatable, and it is not something you have to put up with."
            seeGp += "Book a GP appointment. Guidance says to seek help if you change pads or tampons every 1 to 2 hours, pass clots larger than a 10 pence coin, or bleed for more than 7 days."
            seeGp += "Ask about a blood test for iron levels."
        } else {
            meaning += "Your answers do not clearly suggest heavy bleeding, but only you know what is normal for you. If bleeding is heavier than your usual pattern, that still matters."
            watch += "Keep logging flow each day. If you need to change protection more often, or the bleeding gets longer, answer these questions again."
            seeGp += "See a GP if the bleeding changes suddenly, if it lasts more than 7 days, or if it becomes heavier than your usual."
        }
        if (tired == 1) {
            meaning += "Feeling very tired or short of breath during a period can be a sign of low iron from blood loss."
            seeGp += "Tell your GP about the tiredness so they can check your iron levels."
        }
        watch += "Note any large clots, and any bleeding between periods or after sex."
        GuideOutcome(
            title = if (heavy) "Your bleeding may be heavy" else "Your bleeding may be in the usual range",
            meaning = meaning,
            watch = watch,
            seeGp = seeGp,
            source = HealthLibrary.nhsHeavyPeriods
        )
    }

    val irregular: GuideFlow = GuideFlow(
        id = "irregular",
        title = "My cycle is irregular",
        summary = "A few questions about how much your cycle length moves.",
        questions = listOf(
            GuideQuestion(
                id = "spread",
                text = "How much does your cycle length move from one period to the next?",
                options = listOf("Up to 7 days", "8 to 14 days", "More than 14 days")
            ),
            GuideQuestion(
                id = "length",
                text = "How far apart are your periods, on average?",
                options = listOf("21 to 35 days (typical)", "Longer than 35 days", "Shorter than 21 days")
            ),
            GuideQuestion(
                id = "other",
                text = "Do you also have acne, extra hair growth, or weight changes?",
                options = listOf("No", "Yes")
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
            meaning += "Your answers suggest cycles that vary more than usual. Cycles often vary in the first years after periods start, in the years before menopause, after pregnancy, and during stress, illness or weight change."
            meaning += "Other causes include PCOS and thyroid problems. These can be checked."
            seeGp += "See a GP if the pattern stays for several months, if your periods are more than 35 days apart or less than 21 days apart, or if they are missing for 3 months or more."
        } else {
            meaning += "Your cycle length looks close to the typical 21 to 35 day range and moves by 7 days or less. That is usually called regular."
            watch += "Keep logging your period starts. The app uses the last few cycles to show a range instead of a single day."
            seeGp += "See a GP if the pattern changes, or if you have bleeding between periods."
        }
        if (other == 1) {
            meaning += "Acne, extra hair growth or weight changes together with irregular periods can happen with PCOS. Only a GP can check for it."
            seeGp += "Mention these signs to your GP. A blood test and a talk about your periods can help."
        }
        watch += "Use the Cycles screen to see your variation and the length of each cycle."
        GuideOutcome(
            title = if (irregular) "Your cycles vary more than usual" else "Your cycle looks fairly regular",
            meaning = meaning,
            watch = watch,
            seeGp = seeGp,
            source = HealthLibrary.nhsPeriods
        )
    }

    val pain: GuideFlow = GuideFlow(
        id = "pain",
        title = "My period pain is bad",
        summary = "A few questions about how strong the pain is and what it stops you doing.",
        questions = listOf(
            GuideQuestion(
                id = "stops",
                text = "Does the pain stop you working, studying or sleeping?",
                options = listOf("Yes", "No")
            ),
            GuideQuestion(
                id = "relief",
                text = "Do painkillers such as ibuprofen or paracetamol help?",
                options = listOf("Yes, enough", "A little", "Not at all", "I have not tried them")
            ),
            GuideQuestion(
                id = "other",
                text = "Do you also have pain during or after sex, or pain going to the toilet?",
                options = listOf("No", "Yes")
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
            meaning += "Period cramps are common, but pain that stops you doing normal things is not something you just have to accept. There are treatments that can help."
            seeGp += "See a GP if the pain is very strong, gets worse each month, or painkillers do not help enough. Endometriosis and fibroids are among the conditions a GP may check for."
        } else {
            meaning += "Mild cramps that ease with simple measures are common. A warm bath, a hot water bottle and gentle movement help many people."
            watch += "Log pain each month. A pattern over 2 to 3 cycles is useful if you do decide to see a GP."
            seeGp += "See a GP if the pain changes, gets stronger, or starts to stop you doing normal things."
        }
        if (other == 1) {
            meaning += "Pain during or after sex, or pain when going to the toilet, is worth mentioning to a GP. It can be a sign of conditions such as endometriosis."
            seeGp += "Tell your GP about this pain, even if your periods are not very painful."
        }
        watch += "Note which painkillers you tried, how much they helped, and what else eased the pain."
        GuideOutcome(
            title = if (bad) "Your period pain deserves a check" else "Your period pain sounds manageable",
            meaning = meaning,
            watch = watch,
            seeGp = seeGp,
            source = HealthLibrary.nhsPeriodPain
        )
    }

    val flows: List<GuideFlow> = listOf(late, heavy, irregular, pain)

    fun flowById(id: String): GuideFlow? = flows.firstOrNull { it.id == id }

    /** True when every question in the flow has an answer inside the option range. */
    fun isComplete(flow: GuideFlow, answers: Map<String, Int>): Boolean =
        flow.questions.all { question ->
            val chosen = answers[question.id]
            chosen != null && chosen in question.options.indices
        }
}
