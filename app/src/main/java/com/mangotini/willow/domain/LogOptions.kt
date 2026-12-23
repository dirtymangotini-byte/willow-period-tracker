package com.mangotini.willow.domain

/**
 * Groups of optional log fields for the detailed log. The user picks which groups show in
 * Settings; favourites show first. None of these fields are needed for the quick log.
 */
enum class LogGroup(val label: String, val description: String) {
    SLEEP("Sleep & movement", "Sleep hours and exercise."),
    FOOD("Cravings & appetite", "Cravings and how hungry you felt."),
    PAIN("Pain & headaches", "Headache, back pain and breast tenderness, with severity."),
    BODY("Skin, digestion & libido", "Skin, digestion and sex drive."),
    MEDICATION("Medication & evening temperature", "Medicine taken and a second temperature reading."),
    PERIMENOPAUSE("Perimenopause signs", "Hot flushes, night sweats and other signs.");

    companion object {
        fun fromNames(names: Collection<String>): Set<LogGroup> =
            names.mapNotNull { name -> entries.firstOrNull { it.name == name } }.toSet()
    }
}

/** Fixed options for the daily log. Labels contain no commas or separators. */
object LogOptions {
    val symptoms = listOf(
        "Cramps", "Headache", "Bloating", "Tender breasts", "Backache", "Fatigue",
        "Acne", "Cravings", "Nausea", "Dizziness", "Diarrhea", "Constipation", "Insomnia"
    )

    val moods = listOf(
        "Calm", "Happy", "Sad", "Anxious", "Irritable", "Mood swings", "Low energy", "Energetic"
    )

    val discharge = listOf("None", "Sticky", "Creamy", "Watery", "Egg white")

    val sex = listOf("Protected", "Unprotected", "Solo")

    val ovulationTest = listOf("Negative", "Positive")

    /** Exercise choices in minutes. "None" clears the field. */
    val exerciseChoices = listOf("15 min", "30 min", "45 min", "60 min", "90+ min")

    val cravings = listOf("Sweet", "Salty", "Carbs", "Chocolate", "Dairy", "None")

    val appetite = listOf("Low", "Usual", "High", "Very high")

    /** Severity labels for headache, back pain and breast tenderness, index 0 is mild. */
    val severity = listOf("Mild", "Moderate", "Severe")

    val skin = listOf("Clear", "Oily", "Dry", "Spots", "Sensitive")

    val digestion = listOf("Normal", "Bloated", "Constipated", "Loose", "Wind")

    val libido = listOf("Low", "Medium", "High")

    val menopauseSigns = listOf(
        "Hot flushes", "Night sweats", "Brain fog", "Poor sleep", "Low mood",
        "Irritable", "Vaginal dryness", "Irregular periods", "Palpitations"
    )

    const val WATER_STEP_ML = 250
    const val WATER_MAX_ML = 5000
    const val EXERCISE_MAX_MINUTES = 300

    fun waterLitres(ml: Int?): String =
        String.format(java.util.Locale.UK, "%.2f L", (ml ?: 0) / 1000.0)

    fun exerciseLabel(minutes: Int?): String = when {
        minutes == null -> "Not logged"
        minutes <= 0 -> "None"
        minutes >= 90 -> "90+ min"
        else -> "$minutes min"
    }

    fun severityLabel(level: Int?): String =
        if (level == null || level !in 1..3) "None" else severity[level - 1]
}
