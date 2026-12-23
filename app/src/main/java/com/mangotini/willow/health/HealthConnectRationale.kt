package com.mangotini.willow.health

import com.mangotini.willow.R
import com.mangotini.willow.text.AppStrings

/** One Health Connect data type that Willow reads or writes, with a plain-language reason. */
data class HealthDataUse(
    val title: String,
    val dataType: String,
    val purpose: String
)

/**
 * Plain-language explanation of every Health Connect permission Willow asks for.
 * Shown in Settings before the permission screen, and from Health Connect's permission links.
 */
object HealthConnectRationale {

    private fun item(titleRes: Int, typeRes: Int, purposeRes: Int): HealthDataUse =
        HealthDataUse(AppStrings.get(titleRes), AppStrings.get(typeRes), AppStrings.get(purposeRes))

    /** One entry per Health Connect record type that Willow reads and writes. */
    val items: List<HealthDataUse>
        get() = listOf(
            item(R.string.hc_item_menstruation_title, R.string.hc_item_menstruation_type, R.string.hc_item_menstruation_purpose),
            item(R.string.hc_item_spotting_title, R.string.hc_item_spotting_type, R.string.hc_item_spotting_purpose),
            item(R.string.hc_item_discharge_title, R.string.hc_item_discharge_type, R.string.hc_item_discharge_purpose),
            item(R.string.hc_item_ovulation_title, R.string.hc_item_ovulation_type, R.string.hc_item_ovulation_purpose),
            item(R.string.hc_item_sex_title, R.string.hc_item_sex_type, R.string.hc_item_sex_purpose),
            item(R.string.hc_item_temperature_title, R.string.hc_item_temperature_type, R.string.hc_item_temperature_purpose),
            item(R.string.hc_item_weight_title, R.string.hc_item_weight_type, R.string.hc_item_weight_purpose),
            item(R.string.hc_item_water_title, R.string.hc_item_water_type, R.string.hc_item_water_purpose),
            item(R.string.hc_item_sleep_title, R.string.hc_item_sleep_type, R.string.hc_item_sleep_purpose),
            item(R.string.hc_item_exercise_title, R.string.hc_item_exercise_type, R.string.hc_item_exercise_purpose)
        )

    /** One line on the data that stays in Willow. */
    val NOT_SHARED: String
        get() = AppStrings.get(R.string.hc_not_shared)

    /** One line on where the data is. */
    val STAYS_ON_PHONE: String
        get() = AppStrings.get(R.string.hc_stays_on_phone)

    /** Permission suffixes that have a plain-language explanation above. */
    val explainedPermissionSuffixes: Set<String> = setOf(
        "MENSTRUATION",
        "INTERMENSTRUAL_BLEEDING",
        "CERVICAL_MUCUS",
        "OVULATION_TEST",
        "SEXUAL_ACTIVITY",
        "BASAL_BODY_TEMPERATURE",
        "WEIGHT",
        "HYDRATION",
        "SLEEP",
        "EXERCISE"
    )

    /**
     * Turns Health Connect permission names into their type suffix, for example
     * "android.permission.health.READ_WEIGHT" becomes "WEIGHT".
     */
    fun permissionSuffix(permission: String): String {
        val name = permission.substringAfterLast('.')
        return name.removePrefix("READ_").removePrefix("WRITE_")
    }

    /** Returns the permission suffixes that have no explanation. Should always be empty. */
    fun unexplained(permissions: Set<String>): Set<String> =
        permissions.map(::permissionSuffix).filterNot { it in explainedPermissionSuffixes }.toSet()
}
