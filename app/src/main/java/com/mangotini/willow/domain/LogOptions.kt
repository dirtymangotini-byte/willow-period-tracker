package com.mangotini.willow.domain

import com.mangotini.willow.R
import com.mangotini.willow.text.AppStrings
import java.util.Locale

/**
 * Groups of optional log fields for the detailed log. The user picks which groups show in
 * Settings; favourites show first. None of these fields are needed for the quick log.
 */
enum class LogGroup(private val labelRes: Int, private val descriptionRes: Int) {
    SLEEP(R.string.opt_group_sleep_label, R.string.opt_group_sleep_desc),
    FOOD(R.string.opt_group_food_label, R.string.opt_group_food_desc),
    PAIN(R.string.opt_group_pain_label, R.string.opt_group_pain_desc),
    BODY(R.string.opt_group_body_label, R.string.opt_group_body_desc),
    MEDICATION(R.string.opt_group_medication_label, R.string.opt_group_medication_desc),
    PERIMENOPAUSE(R.string.opt_group_perimenopause_label, R.string.opt_group_perimenopause_desc);

    val label: String get() = AppStrings.get(labelRes)
    val description: String get() = AppStrings.get(descriptionRes)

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
    const val SEX_NOTE_MAX = 200

    private val symptomLabels = mapOf(
        "Cramps" to R.string.opt_symptom_cramps,
        "Headache" to R.string.opt_symptom_headache,
        "Bloating" to R.string.opt_symptom_bloating,
        "Tender breasts" to R.string.opt_symptom_tender_breasts,
        "Backache" to R.string.opt_symptom_backache,
        "Fatigue" to R.string.opt_symptom_fatigue,
        "Acne" to R.string.opt_symptom_acne,
        "Cravings" to R.string.opt_symptom_cravings,
        "Nausea" to R.string.opt_symptom_nausea,
        "Dizziness" to R.string.opt_symptom_dizziness,
        "Diarrhea" to R.string.opt_symptom_diarrhea,
        "Constipation" to R.string.opt_symptom_constipation,
        "Insomnia" to R.string.opt_symptom_insomnia
    )

    private val moodLabels = mapOf(
        "Calm" to R.string.opt_mood_calm,
        "Happy" to R.string.opt_mood_happy,
        "Sad" to R.string.opt_mood_sad,
        "Anxious" to R.string.opt_mood_anxious,
        "Irritable" to R.string.opt_mood_irritable,
        "Mood swings" to R.string.opt_mood_mood_swings,
        "Low energy" to R.string.opt_mood_low_energy,
        "Energetic" to R.string.opt_mood_energetic
    )

    private val dischargeLabels = mapOf(
        "None" to R.string.opt_none,
        "Sticky" to R.string.opt_discharge_sticky,
        "Creamy" to R.string.opt_discharge_creamy,
        "Watery" to R.string.opt_discharge_watery,
        "Egg white" to R.string.opt_discharge_egg_white
    )

    private val sexLabels = mapOf(
        "Protected" to R.string.opt_sex_protected,
        "Unprotected" to R.string.opt_sex_unprotected,
        "Solo" to R.string.opt_sex_solo
    )

    private val ovulationTestLabels = mapOf(
        "Negative" to R.string.opt_test_negative,
        "Positive" to R.string.opt_test_positive
    )

    private val cravingsLabels = mapOf(
        "Sweet" to R.string.opt_craving_sweet,
        "Salty" to R.string.opt_craving_salty,
        "Carbs" to R.string.opt_craving_carbs,
        "Chocolate" to R.string.opt_craving_chocolate,
        "Dairy" to R.string.opt_craving_dairy,
        "None" to R.string.opt_none
    )

    private val appetiteLabels = mapOf(
        "Low" to R.string.opt_appetite_low,
        "Usual" to R.string.opt_appetite_usual,
        "High" to R.string.opt_appetite_high,
        "Very high" to R.string.opt_appetite_very_high
    )

    private val skinLabels = mapOf(
        "Clear" to R.string.opt_skin_clear,
        "Oily" to R.string.opt_skin_oily,
        "Dry" to R.string.opt_skin_dry,
        "Spots" to R.string.opt_skin_spots,
        "Sensitive" to R.string.opt_skin_sensitive
    )

    private val digestionLabels = mapOf(
        "Normal" to R.string.opt_digestion_normal,
        "Bloated" to R.string.opt_digestion_bloated,
        "Constipated" to R.string.opt_digestion_constipated,
        "Loose" to R.string.opt_digestion_loose,
        "Wind" to R.string.opt_digestion_wind
    )

    private val libidoLabels = mapOf(
        "Low" to R.string.opt_libido_low,
        "Medium" to R.string.opt_libido_medium,
        "High" to R.string.opt_libido_high
    )

    private val menopauseSignLabels = mapOf(
        "Hot flushes" to R.string.opt_sign_hot_flushes,
        "Night sweats" to R.string.opt_sign_night_sweats,
        "Brain fog" to R.string.opt_sign_brain_fog,
        "Poor sleep" to R.string.opt_sign_poor_sleep,
        "Low mood" to R.string.opt_sign_low_mood,
        "Irritable" to R.string.opt_sign_irritable,
        "Vaginal dryness" to R.string.opt_sign_vaginal_dryness,
        "Irregular periods" to R.string.opt_sign_irregular_periods,
        "Palpitations" to R.string.opt_sign_palpitations
    )

    private val severityLabels = listOf(
        R.string.opt_severity_mild,
        R.string.opt_severity_moderate,
        R.string.opt_severity_severe
    )

    private fun label(labels: Map<String, Int>, value: String): String =
        labels[value]?.let { AppStrings.get(it) } ?: value

    fun symptomLabel(value: String): String = label(symptomLabels, value)
    fun moodLabel(value: String): String = label(moodLabels, value)
    fun dischargeLabel(value: String): String = label(dischargeLabels, value)
    fun sexLabel(value: String): String = label(sexLabels, value)
    fun ovulationTestLabel(value: String): String = label(ovulationTestLabels, value)
    fun cravingsLabel(value: String): String = label(cravingsLabels, value)
    fun appetiteLabel(value: String): String = label(appetiteLabels, value)
    fun skinLabel(value: String): String = label(skinLabels, value)
    fun digestionLabel(value: String): String = label(digestionLabels, value)
    fun libidoLabel(value: String): String = label(libidoLabels, value)
    fun menopauseSignLabel(value: String): String = label(menopauseSignLabels, value)

    fun waterLitres(ml: Int?): String {
        val number = String.format(Locale.getDefault(), "%.2f", (ml ?: 0) / 1000.0)
        return AppStrings.get(R.string.opt_water_litres, number)
    }

    fun exerciseLabel(minutes: Int?): String = when {
        minutes == null -> AppStrings.get(R.string.opt_not_logged)
        minutes <= 0 -> AppStrings.get(R.string.opt_none)
        minutes >= 90 -> AppStrings.get(R.string.opt_exercise_90plus)
        else -> AppStrings.get(R.string.opt_exercise_minutes, minutes)
    }

    fun severityLabel(level: Int?): String =
        if (level == null || level !in 1..3) AppStrings.get(R.string.opt_none) else AppStrings.get(severityLabels[level - 1])

    /** One chip choice in the log: either a built-in option or a user-defined custom entry. */
    data class LogChoice(
        val value: String,
        val label: String,
        val icon: String? = null,
        val colorHex: String? = null,
        val custom: Boolean = false
    )

    /** Built-in symptoms first, then the visible custom symptoms in the user's order. */
    fun symptomChoices(customEntries: List<CustomEntry>): List<LogChoice> =
        symptoms.map { LogChoice(value = it, label = symptomLabel(it)) } +
            customEntries
                .filter { it.kind == CustomKind.SYMPTOM && !it.hidden }
                .sortedWith(compareBy<CustomEntry> { it.position }.thenBy { it.id })
                .map { LogChoice(value = it.name, label = it.name, icon = it.icon, colorHex = it.colorHex, custom = true) }

    /** Built-in moods first, then the visible custom moods in the user's order. */
    fun moodChoices(customEntries: List<CustomEntry>): List<LogChoice> =
        moods.map { LogChoice(value = it, label = moodLabel(it)) } +
            customEntries
                .filter { it.kind == CustomKind.MOOD && !it.hidden }
                .sortedWith(compareBy<CustomEntry> { it.position }.thenBy { it.id })
                .map { LogChoice(value = it.name, label = it.name, icon = it.icon, colorHex = it.colorHex, custom = true) }
}
