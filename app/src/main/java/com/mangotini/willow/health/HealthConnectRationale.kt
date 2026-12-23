package com.mangotini.willow.health

/** One Health Connect data type that Willow reads or writes, with a plain-English reason. */
data class HealthDataUse(
    val title: String,
    val dataType: String,
    val purpose: String
)

/**
 * Plain-English explanation of every Health Connect permission Willow asks for.
 * Shown in Settings before the permission screen, and from Health Connect's permission links.
 */
object HealthConnectRationale {

    /** One entry per Health Connect record type that Willow reads and writes. */
    val items: List<HealthDataUse> = listOf(
        HealthDataUse(
            title = "Period flow and period days",
            dataType = "Menstruation",
            purpose = "Willow shares the period days and flow you log. It reads period records to fill days you have not logged yet. Willow uses these to predict your next period and fertile window."
        ),
        HealthDataUse(
            title = "Spotting",
            dataType = "Intermenstrual bleeding",
            purpose = "Willow shares and reads spotting days, so a light bleed between periods shows up in your calendar."
        ),
        HealthDataUse(
            title = "Discharge",
            dataType = "Cervical mucus",
            purpose = "Willow shares and reads the discharge you log to show your fertile days."
        ),
        HealthDataUse(
            title = "Ovulation test",
            dataType = "Ovulation test",
            purpose = "Willow shares and reads negative and positive ovulation test results to check the ovulation date it predicts."
        ),
        HealthDataUse(
            title = "Sex",
            dataType = "Sexual activity",
            purpose = "Willow shares and reads whether you had protected, unprotected or solo sex, so the day stays in one place."
        ),
        HealthDataUse(
            title = "Temperature",
            dataType = "Basal body temperature",
            purpose = "Willow shares and reads the body temperature you log in degrees Celsius. A second reading on the same day (for example in the evening) is shared as its own record, so a re-sync replaces it instead of making a duplicate."
        ),
        HealthDataUse(
            title = "Weight",
            dataType = "Weight",
            purpose = "Willow shares and reads the weight you log in kilograms."
        ),
        HealthDataUse(
            title = "Water",
            dataType = "Hydration",
            purpose = "Willow shares and reads how much water you drink, in millilitres."
        ),
        HealthDataUse(
            title = "Sleep",
            dataType = "Sleep",
            purpose = "Willow shares the hours you sleep as a sleep session, and reads sleep sessions from other apps to fill days you have not logged yet. Repeated records from the same day are counted once."
        ),
        HealthDataUse(
            title = "Exercise",
            dataType = "Exercise",
            purpose = "Willow shares your exercise minutes as an exercise session, and reads exercise sessions from other apps to fill days you have not logged yet. Repeated records from the same day are counted once."
        )
    )

    /** One line on the data that stays in Willow. */
    const val NOT_SHARED =
        "Symptoms, moods and your notes are not shared with Health Connect. They stay in Willow only."

    /** One line on where the data is. */
    const val STAYS_ON_PHONE =
        "Health Connect is a health store on this phone. Willow has no internet permission, so nothing is sent to a server or anywhere else."

    /** Permission suffixes that have a plain-English explanation above. */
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
