package com.mangotini.willow.domain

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

    const val WATER_STEP_ML = 250
    const val WATER_MAX_ML = 5000

    fun waterLitres(ml: Int?): String =
        String.format(java.util.Locale.UK, "%.2f L", (ml ?: 0) / 1000.0)
}
