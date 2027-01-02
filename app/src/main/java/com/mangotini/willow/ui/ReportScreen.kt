package com.mangotini.willow.ui

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.mangotini.willow.MainViewModel
import com.mangotini.willow.R
import com.mangotini.willow.data.BackupService
import com.mangotini.willow.domain.DoctorReportOptions
import com.mangotini.willow.domain.ReportRange
import com.mangotini.willow.domain.ReportSection
import com.mangotini.willow.ui.components.ChoiceChip
import com.mangotini.willow.ui.components.SectionLabel
import com.mangotini.willow.ui.components.WillowCard
import com.mangotini.willow.ui.theme.WillowColors
import java.time.LocalDate

/**
 * Builds a doctor report with a date range and per-section opt-in toggles. Choices live only
 * in this screen's state and are never stored with the report or in settings.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DoctorReportScreen(viewModel: MainViewModel, onClose: () -> Unit) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsState()
    val today = state.prediction?.today ?: LocalDate.now()
    var range by remember { mutableStateOf(ReportRange.LAST_3_MONTHS) }
    var customStart by remember { mutableStateOf("") }
    var customEnd by remember { mutableStateOf("") }
    var sections by remember { mutableStateOf(ReportSection.entries.toSet()) }
    val startDate = runCatching { LocalDate.parse(customStart.trim()) }.getOrNull()
    val endDate = runCatching { LocalDate.parse(customEnd.trim()) }.getOrNull()
    val options = DoctorReportOptions(range, startDate, endDate, sections)
    val result = viewModel.doctorReport(options)

    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(modifier = Modifier.fillMaxSize(), color = WillowColors.Cream) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(top = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onClose) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back), tint = WillowColors.Ink)
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.report_screen_title), style = MaterialTheme.typography.headlineMedium, color = WillowColors.Ink)
                    }
                }
                item {
                    WillowCard {
                        SectionLabel(text = stringResource(R.string.report_date_range), color = WillowColors.Plum)
                        FlowRow(
                            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ReportRange.entries.forEach { option ->
                                ChoiceChip(label = option.label, selected = range == option, onClick = { range = option })
                            }
                        }
                        if (range == ReportRange.CUSTOM) {
                            Text(
                                text = stringResource(R.string.report_custom_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = WillowColors.Muted,
                                modifier = Modifier.padding(top = 10.dp)
                            )
                            OutlinedTextField(
                                value = customStart,
                                onValueChange = { customStart = it },
                                label = { Text(stringResource(R.string.report_custom_start)) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                            )
                            OutlinedTextField(
                                value = customEnd,
                                onValueChange = { customEnd = it },
                                label = { Text(stringResource(R.string.report_custom_end)) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                            )
                            if (startDate == null || endDate == null || startDate.isAfter(endDate)) {
                                Text(
                                    text = stringResource(R.string.report_custom_invalid),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = WillowColors.AmberText,
                                    modifier = Modifier.padding(top = 6.dp)
                                )
                            }
                        }
                    }
                }
                item {
                    WillowCard {
                        SectionLabel(text = stringResource(R.string.report_choose_sections), color = WillowColors.Plum)
                        Text(
                            text = stringResource(R.string.report_choose_sections_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = WillowColors.Muted,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                        FlowRow(
                            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ReportSection.entries.forEach { section ->
                                ChoiceChip(
                                    label = section.label,
                                    selected = section in sections,
                                    onClick = {
                                        sections = if (section in sections) sections - section else sections + section
                                    }
                                )
                            }
                        }
                        Text(
                            text = stringResource(R.string.report_choices_not_saved),
                            style = MaterialTheme.typography.bodySmall,
                            color = WillowColors.Muted,
                            modifier = Modifier.padding(top = 10.dp)
                        )
                    }
                }
                if (result == null) {
                    item {
                        Surface(color = WillowColors.AmberSoft, shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = stringResource(R.string.report_custom_invalid),
                                style = MaterialTheme.typography.bodyMedium,
                                color = WillowColors.Ink,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                } else {
                    item {
                        WillowCard {
                            SectionLabel(text = stringResource(R.string.report_preview), color = WillowColors.Plum)
                            Text(result.report.subtitle, style = MaterialTheme.typography.titleSmall, color = WillowColors.Ink, modifier = Modifier.padding(top = 6.dp))
                            result.report.sections.forEach { section ->
                                Text(
                                    text = "• ${section.heading}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = WillowColors.Ink,
                                    modifier = Modifier.padding(top = 6.dp)
                                )
                            }
                        }
                    }
                    item {
                        Surface(color = WillowColors.AmberSoft, shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                SectionLabel(text = stringResource(R.string.report_left_out), color = WillowColors.Plum)
                                if (result.omitted.isEmpty()) {
                                    Text(
                                        text = stringResource(R.string.report_left_out_none),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = WillowColors.Ink,
                                        modifier = Modifier.padding(top = 6.dp)
                                    )
                                } else {
                                    result.omitted.forEach { section ->
                                        Text(
                                            text = "• ${section.label}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = WillowColors.Ink,
                                            modifier = Modifier.padding(top = 6.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = stringResource(R.string.report_left_out_note),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = WillowColors.Muted,
                                    modifier = Modifier.padding(top = 8.dp)
                                )
                            }
                        }
                    }
                    item {
                        Button(
                            onClick = {
                                val current = viewModel.doctorReport(options)
                                val file = current?.let { ClinicPdf.write(context, it.report, today) }
                                if (file == null) {
                                    Toast.makeText(context, context.getString(R.string.set_clinic_pdf_failed), Toast.LENGTH_SHORT).show()
                                } else {
                                    val ok = BackupService.shareFile(
                                        context,
                                        file,
                                        "application/pdf",
                                        context.getString(R.string.set_share_clinic_summary_title)
                                    )
                                    if (!ok) Toast.makeText(context, context.getString(R.string.set_share_failed), Toast.LENGTH_SHORT).show()
                                }
                            },
                            enabled = result != null,
                            shape = CircleShape,
                            modifier = Modifier.fillMaxWidth().height(50.dp)
                        ) {
                            Text(stringResource(R.string.report_export))
                        }
                    }
                }
            }
        }
    }
}
