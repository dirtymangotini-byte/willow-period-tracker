package com.mangotini.willow.domain

import com.mangotini.willow.R
import com.mangotini.willow.text.AppStrings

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
        appendLine(AppStrings.get(R.string.diag_report_title))
        appendLine(AppStrings.get(R.string.diag_report_app_version, input.appVersion, input.buildNumber))
        appendLine(AppStrings.get(R.string.diag_report_android, input.androidVersion, input.sdkInt))
        appendLine(AppStrings.get(R.string.diag_report_device, input.device))
        appendLine(AppStrings.get(R.string.diag_report_db_version, input.databaseVersion))
        appendLine(AppStrings.get(R.string.diag_report_rows, input.totalRows))
        appendLine(AppStrings.get(R.string.diag_report_period_days, input.periodDays))
        appendLine(AppStrings.get(R.string.diag_report_simple_mode, onOff(input.simpleMode)))
        appendLine(AppStrings.get(R.string.diag_report_app_lock, onOff(input.lockEnabled)))
        appendLine(AppStrings.get(R.string.diag_report_auto_backup, onOff(input.autoBackupEnabled)))
        appendLine()
        appendLine(AppStrings.get(R.string.diag_report_health_connect))
        appendLine(AppStrings.get(R.string.diag_report_switch, onOff(input.healthConnectEnabled)))
        appendLine(AppStrings.get(R.string.diag_report_available, input.healthConnectAvailability))
        appendLine(AppStrings.get(R.string.diag_report_permission, yesNo(input.healthConnectGranted)))
        appendLine()
        appendLine(AppStrings.get(R.string.diag_report_reminders))
        input.reminderLines.forEach { appendLine(AppStrings.get(R.string.diag_report_bullet, it)) }
        appendLine()
        appendLine(AppStrings.get(R.string.diag_report_recent_errors))
        if (input.errorLines.isEmpty()) {
            appendLine(AppStrings.get(R.string.diag_report_none_recorded))
        } else {
            input.errorLines.forEach { appendLine(it) }
        }
        appendLine()
        appendLine(AppStrings.get(R.string.diag_report_footer))
    }.trimEnd()

    private fun onOff(value: Boolean): String =
        AppStrings.get(if (value) R.string.diag_on else R.string.diag_off)

    private fun yesNo(value: Boolean): String =
        AppStrings.get(if (value) R.string.diag_yes else R.string.diag_no)
}
