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
    DIGESTION(R.string.opt_group_digestion_label, R.string.opt_group_digestion_desc),
    MOVEMENT(R.string.opt_group_movement_label, R.string.opt_group_movement_desc),
    LIFESTYLE(R.string.opt_group_lifestyle_label, R.string.opt_group_lifestyle_desc),
    CONTRACEPTION(R.string.opt_group_contraception_label, R.string.opt_group_contraception_desc),
    CARE(R.string.opt_group_care_label, R.string.opt_group_care_desc),
    MEDICATION(R.string.opt_group_medication_label, R.string.opt_group_medication_desc),
    PERIMENOPAUSE(R.string.opt_group_perimenopause_label, R.string.opt_group_perimenopause_desc);

    val label: String get() = AppStrings.get(labelRes)
    val description: String get() = AppStrings.get(descriptionRes)

    companion object {
        fun fromNames(names: Collection<String>): Set<LogGroup> =
            names.mapNotNull { name -> entries.firstOrNull { it.name == name } }.toSet()
    }
}

/** Optional detail for one selected symptom. A symptom without a detail row is still valid. */
data class SymptomDetail(
    /** 1 mild, 2 moderate, 3 severe. Null when no severity was chosen. */
    val severity: Int? = null,
    /** True when the symptom limited the user's usual routine. */
    val limitedRoutine: Boolean = false
) {
    val isEmpty: Boolean get() = severity == null && !limitedRoutine
}

/** Fixed options for the daily log. Labels contain no commas or separators. */
object LogOptions {
    /** 32 built-in symptoms. Every one accepts an optional severity and routine flag. */
    val symptoms = listOf(
        "Cramps", "Headache", "Bloating", "Tender breasts", "Backache", "Fatigue",
        "Acne", "Cravings", "Nausea", "Dizziness", "Diarrhea", "Constipation", "Insomnia",
        "Hot flushes", "Night sweats", "Chills", "Fever", "Sore throat", "Runny nose",
        "Itchy skin", "Dry skin", "Hair loss", "Joint pain", "Muscle pain", "Swollen fingers",
        "Leg cramps", "Restless legs", "Brain fog", "Breast swelling", "Vaginal dryness",
        "Pelvic pain", "Mouth sores"
    )

    /** 14 built-in moods. */
    val moods = listOf(
        "Calm", "Happy", "Sad", "Anxious", "Irritable", "Mood swings", "Low energy", "Energetic",
        "Hopeful", "Overwhelmed", "Sensitive", "Confident", "Excited", "Content"
    )

    /** 9 discharge states, offered in every mode. */
    val discharge = listOf("None", "Dry", "Sticky", "Creamy", "Milky", "Watery", "Egg white", "Thick", "Clumpy")

    /** Legacy single intimacy value kept for older logs and TTC evidence. */
    val sex = listOf("Protected", "Unprotected", "Solo")

    /** 12 intimacy events, including drive levels. Offered in every mode. */
    val intimacyEvents = listOf(
        "Protected sex", "Unprotected sex", "Solo", "Oral sex", "Anal sex", "Masturbation",
        "Toys", "Orgasm", "High drive", "Medium drive", "Low drive", "No drive"
    )

    /** Intimacy events that count as sex for the TTC overview. Drive levels do not. */
    val sexLikeIntimacy: Set<String> = setOf(
        "Protected sex", "Unprotected sex", "Solo", "Oral sex", "Anal sex", "Masturbation", "Toys", "Orgasm"
    )

    /** Flow clots: none, small, medium, large or with clots. */
    val clots = listOf("None", "Small", "Medium", "Large", "With clots")

    val movementTypes = listOf("Walking", "Running", "Strength", "Yoga", "Swimming", "Cycling", "Rest day")

    val lifestyle = listOf("Alcohol", "Caffeine", "Smoking", "Stress", "Travel", "Screen time")

    val sleepQuality = listOf("Poor", "Fair", "Good", "Restful")

    val contraception = listOf(
        "None", "Pill", "Condom", "IUD", "Implant", "Injection", "Ring", "Other"
    )

    val care = listOf("Pain reliever", "Antihistamine", "Supplement", "Prenatal vitamin", "Appointment")

    val ovulationTest = listOf("Negative", "Positive")

    /** Exercise choices in minutes. "None" clears the field. */
    val exerciseChoices = listOf("15 min", "30 min", "45 min", "60 min", "90+ min")

    val cravings = listOf("Sweet", "Salty", "Carbs", "Chocolate", "Dairy", "None")

    val appetite = listOf("Low", "Usual", "High", "Very high")

    /** Severity labels, index 0 is mild. */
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
        "Insomnia" to R.string.opt_symptom_insomnia,
        "Hot flushes" to R.string.opt_symptom_hot_flushes,
        "Night sweats" to R.string.opt_symptom_night_sweats,
        "Chills" to R.string.opt_symptom_chills,
        "Fever" to R.string.opt_symptom_fever,
        "Sore throat" to R.string.opt_symptom_sore_throat,
        "Runny nose" to R.string.opt_symptom_runny_nose,
        "Itchy skin" to R.string.opt_symptom_itchy_skin,
        "Dry skin" to R.string.opt_symptom_dry_skin,
        "Hair loss" to R.string.opt_symptom_hair_loss,
        "Joint pain" to R.string.opt_symptom_joint_pain,
        "Muscle pain" to R.string.opt_symptom_muscle_pain,
        "Swollen fingers" to R.string.opt_symptom_swollen_fingers,
        "Leg cramps" to R.string.opt_symptom_leg_cramps,
        "Restless legs" to R.string.opt_symptom_restless_legs,
        "Brain fog" to R.string.opt_symptom_brain_fog,
        "Breast swelling" to R.string.opt_symptom_breast_swelling,
        "Vaginal dryness" to R.string.opt_symptom_vaginal_dryness,
        "Pelvic pain" to R.string.opt_symptom_pelvic_pain,
        "Mouth sores" to R.string.opt_symptom_mouth_sores
    )

    private val moodLabels = mapOf(
        "Calm" to R.string.opt_mood_calm,
        "Happy" to R.string.opt_mood_happy,
        "Sad" to R.string.opt_mood_sad,
        "Anxious" to R.string.opt_mood_anxious,
        "Irritable" to R.string.opt_mood_irritable,
        "Mood swings" to R.string.opt_mood_mood_swings,
        "Low energy" to R.string.opt_mood_low_energy,
        "Energetic" to R.string.opt_mood_energetic,
        "Hopeful" to R.string.opt_mood_hopeful,
        "Overwhelmed" to R.string.opt_mood_overwhelmed,
        "Sensitive" to R.string.opt_mood_sensitive,
        "Confident" to R.string.opt_mood_confident,
        "Excited" to R.string.opt_mood_excited,
        "Content" to R.string.opt_mood_content
    )

    private val dischargeLabels = mapOf(
        "None" to R.string.opt_none,
        "Dry" to R.string.opt_discharge_dry,
        "Sticky" to R.string.opt_discharge_sticky,
        "Creamy" to R.string.opt_discharge_creamy,
        "Milky" to R.string.opt_discharge_milky,
        "Watery" to R.string.opt_discharge_watery,
        "Egg white" to R.string.opt_discharge_egg_white,
        "Thick" to R.string.opt_discharge_thick,
        "Clumpy" to R.string.opt_discharge_clumpy
    )

    private val sexLabels = mapOf(
        "Protected" to R.string.opt_sex_protected,
        "Unprotected" to R.string.opt_sex_unprotected,
        "Solo" to R.string.opt_sex_solo
    )

    private val intimacyLabels = mapOf(
        "Protected sex" to R.string.opt_intimacy_protected_sex,
        "Unprotected sex" to R.string.opt_intimacy_unprotected_sex,
        "Solo" to R.string.opt_intimacy_solo,
        "Oral sex" to R.string.opt_intimacy_oral,
        "Anal sex" to R.string.opt_intimacy_anal,
        "Masturbation" to R.string.opt_intimacy_masturbation,
        "Toys" to R.string.opt_intimacy_toys,
        "Orgasm" to R.string.opt_intimacy_orgasm,
        "High drive" to R.string.opt_intimacy_high_drive,
        "Medium drive" to R.string.opt_intimacy_medium_drive,
        "Low drive" to R.string.opt_intimacy_low_drive,
        "No drive" to R.string.opt_intimacy_no_drive
    )

    private val clotsLabels = mapOf(
        "None" to R.string.opt_none,
        "Small" to R.string.opt_clots_small,
        "Medium" to R.string.opt_clots_medium,
        "Large" to R.string.opt_clots_large,
        "With clots" to R.string.opt_clots_with_clots
    )

    private val movementLabels = mapOf(
        "Walking" to R.string.opt_movement_walking,
        "Running" to R.string.opt_movement_running,
        "Strength" to R.string.opt_movement_strength,
        "Yoga" to R.string.opt_movement_yoga,
        "Swimming" to R.string.opt_movement_swimming,
        "Cycling" to R.string.opt_movement_cycling,
        "Rest day" to R.string.opt_movement_rest
    )

    private val lifestyleLabels = mapOf(
        "Alcohol" to R.string.opt_lifestyle_alcohol,
        "Caffeine" to R.string.opt_lifestyle_caffeine,
        "Smoking" to R.string.opt_lifestyle_smoking,
        "Stress" to R.string.opt_lifestyle_stress,
        "Travel" to R.string.opt_lifestyle_travel,
        "Screen time" to R.string.opt_lifestyle_screen_time
    )

    private val sleepQualityLabels = mapOf(
        "Poor" to R.string.opt_sleep_quality_poor,
        "Fair" to R.string.opt_sleep_quality_fair,
        "Good" to R.string.opt_sleep_quality_good,
        "Restful" to R.string.opt_sleep_quality_restful
    )

    private val contraceptionLabels = mapOf(
        "None" to R.string.opt_none,
        "Pill" to R.string.opt_contra_pill,
        "Condom" to R.string.opt_contra_condom,
        "IUD" to R.string.opt_contra_iud,
        "Implant" to R.string.opt_contra_implant,
        "Injection" to R.string.opt_contra_injection,
        "Ring" to R.string.opt_contra_ring,
        "Other" to R.string.opt_contra_other
    )

    private val careLabels = mapOf(
        "Pain reliever" to R.string.opt_care_pain_reliever,
        "Antihistamine" to R.string.opt_care_antihistamine,
        "Supplement" to R.string.opt_care_supplement,
        "Prenatal vitamin" to R.string.opt_care_prenatal_vitamin,
        "Appointment" to R.string.opt_care_appointment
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
    fun intimacyLabel(value: String): String = label(intimacyLabels, value)
    fun clotsLabel(value: String): String = label(clotsLabels, value)
    fun movementLabel(value: String): String = label(movementLabels, value)
    fun lifestyleLabel(value: String): String = label(lifestyleLabels, value)
    fun sleepQualityLabel(value: String): String = label(sleepQualityLabels, value)
    fun contraceptionLabel(value: String): String = label(contraceptionLabels, value)
    fun careLabel(value: String): String = label(careLabels, value)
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

    /** Adds or removes a symptom. Removing also drops its optional detail row. */
    fun toggleSymptom(
        symptoms: Set<String>,
        details: Map<String, SymptomDetail>,
        name: String
    ): Pair<Set<String>, Map<String, SymptomDetail>> =
        if (name in symptoms) {
            (symptoms - name) to (details - name)
        } else {
            (symptoms + name) to details
        }

    /** Legacy sex value derived from the new intimacy events, for TTC evidence and old screens. */
    fun sexFromIntimacy(events: Set<String>): String? = when {
        "Unprotected sex" in events -> "Unprotected"
        "Protected sex" in events -> "Protected"
        "Solo" in events -> "Solo"
        else -> null
    }

    /** Intimacy events for an older log that only had the single sex value. */
    fun intimacyFromSex(sex: String?, existing: Set<String>): Set<String> = when {
        existing.isNotEmpty() -> existing
        sex == "Protected" -> setOf("Protected sex")
        sex == "Unprotected" -> setOf("Unprotected sex")
        sex == "Solo" -> setOf("Solo")
        else -> emptySet()
    }
}
