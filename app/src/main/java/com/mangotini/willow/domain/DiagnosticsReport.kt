package com.mangotini.willow.domain

/** Plain facts about this install, gathered on the phone. No cycle details are included. */
data class DiagnosticsInput(
    val appVersion: String,
    val buildNumber: Int,
    val androidVersion: String,
    val sdkInt: Int,
    val device: String,
    val databaseVersion: Int,
    val totalRows: Int,
    val periodDays: Int,
    val healthConnectEnabled: Boolean,
    val healthConnectGranted: Boolean,
    val healthConnectAvailability: String,
    val reminderLines: List<String>,
    val simpleMode: Boolean,
    val lockEnabled: Boolean,
    val autoBackupEnabled: Boolean,
    val errorLines: List<String>
)

/** Builds the shareable diagnostics text. It never includes log content, notes or symptoms. */
object DiagnosticsReport {

    fun build(input: DiagnosticsInput): String = buildString {
        appendLine("Willow diagnostics")
        appendLine("App version: ${input.appVersion} (build ${input.buildNumber})")
        appendLine("Android: ${input.androidVersion} (SDK ${input.sdkInt})")
        appendLine("Device: ${input.device}")
        appendLine("Database version: ${input.databaseVersion}")
        appendLine("Daily log rows: ${input.totalRows}")
        appendLine("Period days logged: ${input.periodDays}")
        appendLine("Simple mode: ${onOff(input.simpleMode)}")
        appendLine("App lock: ${onOff(input.lockEnabled)}")
        appendLine("Automatic encrypted backup: ${onOff(input.autoBackupEnabled)}")
        appendLine()
        appendLine("Health Connect")
        appendLine("Switch: ${onOff(input.healthConnectEnabled)}")
        appendLine("Available: ${input.healthConnectAvailability}")
        appendLine("Permission granted: ${yesNo(input.healthConnectGranted)}")
        appendLine()
        appendLine("Reminders")
        input.reminderLines.forEach { appendLine("- $it") }
        appendLine()
        appendLine("Recent errors (kept on this phone only)")
        if (input.errorLines.isEmpty()) {
            appendLine("None recorded.")
        } else {
            input.errorLines.forEach { appendLine(it) }
        }
        appendLine()
        appendLine("This report has no cycle details. It was made on the phone and shared only by you.")
    }.trimEnd()

    private fun onOff(value: Boolean): String = if (value) "on" else "off"
    private fun yesNo(value: Boolean): String = if (value) "yes" else "no"
}
