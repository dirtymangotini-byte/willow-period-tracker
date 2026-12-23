package com.mangotini.willow.ui

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.FileProvider
import com.mangotini.willow.MainViewModel
import com.mangotini.willow.R
import com.mangotini.willow.WillowUiState
import com.mangotini.willow.domain.DateMath
import com.mangotini.willow.ui.components.ChoiceChip
import com.mangotini.willow.ui.components.PickerCalendar
import com.mangotini.willow.ui.components.SectionLabel
import com.mangotini.willow.ui.components.WillowCard
import com.mangotini.willow.ui.theme.WillowColors
import java.time.LocalDate
import java.time.YearMonth

/**
 * Clinician summary: pick a date range, choose whether to include notes, then share a compact
 * timeline, averages, symptom patterns and the cycle insight cards as text or as the existing
 * one-page PDF. Built on the phone; shared only by the user.
 */
@Composable
fun ClinicianSummaryScreen(
    state: WillowUiState,
    viewModel: MainViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val today = state.prediction?.today ?: LocalDate.now()
    var from by remember { mutableStateOf(today.minusMonths(6)) }
    var to by remember { mutableStateOf(today) }
    var includeNotes by remember { mutableStateOf(false) }
    var pickerTarget by remember { mutableStateOf<String?>(null) }
    var pickerMonth by remember { mutableStateOf(YearMonth.from(today)) }
    var draft by remember { mutableStateOf(today) }

    val data = viewModel.clinicianSummary(from, to, includeNotes)

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(WillowColors.Cream),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.width(48.dp).height(48.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back), tint = WillowColors.Ink)
                }
                Spacer(modifier = Modifier.width(4.dp))
                Column {
                    Text(
                        text = stringResource(R.string.clinician_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = WillowColors.Ink,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = stringResource(R.string.clinician_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = WillowColors.Muted
                    )
                }
            }
        }

        // ---------------------------------------------------------------- Date range
        item {
            WillowCard {
                SectionLabel(text = "Date range", color = WillowColors.Plum)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    RangeDateBox(
                        label = "From",
                        date = from,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            draft = from
                            pickerMonth = YearMonth.from(from)
                            pickerTarget = "from"
                        }
                    )
                    RangeDateBox(
                        label = "To",
                        date = to,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            draft = to
                            pickerMonth = YearMonth.from(to)
                            pickerTarget = "to"
                        }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ChoiceChip(label = "3 months", selected = from == today.minusMonths(3) && to == today, onClick = {
                        from = today.minusMonths(3); to = today
                    })
                    ChoiceChip(label = "6 months", selected = from == today.minusMonths(6) && to == today, onClick = {
                        from = today.minusMonths(6); to = today
                    })
                    ChoiceChip(label = "12 months", selected = from == today.minusMonths(12) && to == today, onClick = {
                        from = today.minusMonths(12); to = today
                    })
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Include my notes", style = MaterialTheme.typography.titleMedium, color = WillowColors.Ink)
                        Text(
                            text = "Notes are only added when you turn this on.",
                            style = MaterialTheme.typography.bodySmall,
                            color = WillowColors.Muted
                        )
                    }
                    Switch(checked = includeNotes, onCheckedChange = { includeNotes = it })
                }
            }
        }

        if (data == null) {
            item {
                WillowCard {
                    Text("Not enough data yet", style = MaterialTheme.typography.titleMedium, color = WillowColors.Ink)
                    Text(
                        "Log a few days first, then come back to make a summary for your GP.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = WillowColors.Muted,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }
        } else {
            item {
                WillowCard {
                    SectionLabel(text = "Share", color = WillowColors.Plum)
                    Text(
                        text = "Share as text",
                        style = MaterialTheme.typography.titleMedium,
                        color = WillowColors.Ink,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                    Text(
                        text = "Sends the summary as plain text through the share sheet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = WillowColors.Muted
                    )
                    Button(
                        onClick = {
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "Willow clinician summary")
                                putExtra(Intent.EXTRA_TEXT, data.text)
                            }
                            runCatching { context.startActivity(Intent.createChooser(intent, "Share clinician summary")) }
                                .onFailure { Toast.makeText(context, "Could not open the share sheet", Toast.LENGTH_SHORT).show() }
                        },
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(48.dp)
                    ) {
                        Text("Share text")
                    }
                    OutlinedButton(
                        onClick = {
                            val file = ClinicPdf.write(context, data.report, today)
                            val shared = if (file == null) {
                                false
                            } else {
                                runCatching {
                                    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "application/pdf"
                                        putExtra(Intent.EXTRA_STREAM, uri)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(Intent.createChooser(intent, "Share clinician summary"))
                                }.isSuccess
                            }
                            if (!shared) Toast.makeText(context, "Could not make the PDF", Toast.LENGTH_SHORT).show()
                        },
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(48.dp)
                    ) {
                        Text("Share PDF")
                    }
                }
            }
            item {
                WillowCard {
                    SectionLabel(text = "Preview", color = WillowColors.Plum)
                    data.report.sections.forEach { section ->
                        Text(
                            text = section.heading,
                            style = MaterialTheme.typography.titleSmall,
                            color = WillowColors.Ink,
                            modifier = Modifier.padding(top = 10.dp).semantics { heading() }
                        )
                        section.lines.forEach { line ->
                            Text(
                                text = line,
                                style = MaterialTheme.typography.bodySmall,
                                color = WillowColors.Ink,
                                modifier = Modifier.padding(top = 3.dp)
                            )
                        }
                    }
                    data.report.footer.forEach { line ->
                        Text(
                            text = line,
                            style = MaterialTheme.typography.bodySmall,
                            color = WillowColors.Muted,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
            }
        }
    }

    if (pickerTarget != null) {
        Dialog(onDismissRequest = { pickerTarget = null }) {
            Surface(shape = MaterialTheme.shapes.extraLarge, color = androidx.compose.ui.graphics.Color.White) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = if (pickerTarget == "from") "Summary starts on" else "Summary ends on",
                        style = MaterialTheme.typography.titleLarge,
                        color = WillowColors.Ink
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    PickerCalendar(
                        month = YearMonth.from(pickerMonth),
                        onMonthChange = { pickerMonth = it },
                        selected = draft,
                        onSelect = { draft = it },
                        maxDate = today
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { pickerTarget = null }) { Text("Cancel") }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                if (pickerTarget == "from") {
                                    from = draft
                                    if (to.isBefore(from)) to = from
                                } else {
                                    to = draft
                                    if (from.isAfter(to)) from = to
                                }
                                pickerTarget = null
                            },
                            shape = CircleShape
                        ) {
                            Text("Save")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RangeDateBox(label: String, date: LocalDate, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        color = WillowColors.Sand,
        shape = MaterialTheme.shapes.medium,
        modifier = modifier.clip(MaterialTheme.shapes.medium).clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(text = label, style = MaterialTheme.typography.labelMedium, color = WillowColors.Muted)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = DateMath.formatShortWithYear(date),
                    style = MaterialTheme.typography.titleSmall,
                    color = WillowColors.Ink,
                    modifier = Modifier.weight(1f)
                )
                Icon(Icons.Rounded.Edit, contentDescription = "Change $label date", tint = WillowColors.Plum)
            }
        }
    }
}
