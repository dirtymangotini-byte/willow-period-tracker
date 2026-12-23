package com.mangotini.willow.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tests for the shareable diagnostics text. */
class DiagnosticsReportTest {

    private fun input(
        healthConnectGranted: Boolean = false,
        errorLines: List<String> = emptyList()
    ) = DiagnosticsInput(
        appVersion = "1.4.0",
        buildNumber = 70,
        androidVersion = "15",
        sdkInt = 35,
        device = "Google Pixel 8",
        databaseVersion = 3,
        totalRows = 120,
        periodDays = 34,
        healthConnectEnabled = true,
        healthConnectGranted = healthConnectGranted,
        healthConnectAvailability = "AVAILABLE",
        reminderLines = listOf("Daily log nudge: 20:00, every day"),
        simpleMode = false,
        lockEnabled = true,
        autoBackupEnabled = false,
        errorLines = errorLines
    )

    @Test
    fun report_hasEveryRequestedFact() {
        val text = DiagnosticsReport.build(input())
        assertTrue(text.startsWith("Willow diagnostics"))
        assertTrue(text.contains("App version: 1.4.0 (build 70)"))
        assertTrue(text.contains("Android: 15 (SDK 35)"))
        assertTrue(text.contains("Device: Google Pixel 8"))
        assertTrue(text.contains("Database version: 3"))
        assertTrue(text.contains("Daily log rows: 120"))
        assertTrue(text.contains("Period days logged: 34"))
        assertTrue(text.contains("Switch: on"))
        assertTrue(text.contains("Available: AVAILABLE"))
        assertTrue(text.contains("Permission granted: no"))
        assertTrue(text.contains("- Daily log nudge: 20:00, every day"))
        assertTrue(text.contains("App lock: on"))
        assertTrue(text.contains("Automatic encrypted backup: off"))
        assertTrue(text.contains("None recorded."))
    }

    @Test
    fun report_showsRecentErrorsAndGrantedPermission() {
        val text = DiagnosticsReport.build(
            input(healthConnectGranted = true, errorLines = listOf("2026-12-23 10:00 \u00b7 Reminder failed: SecurityException"))
        )
        assertTrue(text.contains("Permission granted: yes"))
        assertTrue(text.contains("Reminder failed: SecurityException"))
        assertFalse(text.contains("None recorded."))
    }

    @Test
    fun report_saysItHasNoCycleDetails() {
        val text = DiagnosticsReport.build(input())
        assertTrue(text.contains("This report has no cycle details"))
        assertFalse(text.contains("flow"))
        assertFalse(text.contains("symptom"))
    }
}
