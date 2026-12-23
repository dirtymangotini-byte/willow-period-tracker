package com.mangotini.willow.health

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HealthConnectRationaleTest {

    @Test
    fun everyPermissionWillowAsksForHasAPlainEnglishExplanation() {
        assertEquals(emptySet<String>(), HealthConnectRationale.unexplained(HealthConnectManager.permissions))
    }

    @Test
    fun permissionSuffixStripsTypePrefix() {
        assertEquals("WEIGHT", HealthConnectRationale.permissionSuffix("android.permission.health.READ_WEIGHT"))
        assertEquals("WEIGHT", HealthConnectRationale.permissionSuffix("android.permission.health.WRITE_WEIGHT"))
        assertEquals(
            "BASAL_BODY_TEMPERATURE",
            HealthConnectRationale.permissionSuffix("android.permission.health.READ_BASAL_BODY_TEMPERATURE")
        )
    }

    @Test
    fun unexplainedReportsAMissingExplanation() {
        assertEquals(
            setOf("STEPS"),
            HealthConnectRationale.unexplained(setOf("android.permission.health.READ_STEPS"))
        )
    }

    @Test
    fun everyItemHasATitleAndAPurpose() {
        // 8 original data types plus sleep and exercise.
        assertEquals(10, HealthConnectRationale.items.size)
        assertTrue(HealthConnectRationale.items.all { it.title.isNotBlank() && it.purpose.isNotBlank() })
        assertTrue(HealthConnectRationale.NOT_SHARED.isNotBlank())
        assertTrue(HealthConnectRationale.STAYS_ON_PHONE.isNotBlank())
    }
}
