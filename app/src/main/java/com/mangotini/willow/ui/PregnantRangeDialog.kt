package com.mangotini.willow.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.mangotini.willow.R
import com.mangotini.willow.domain.DateMath
import com.mangotini.willow.domain.PregnantRange
import com.mangotini.willow.ui.components.PickerCalendar
import com.mangotini.willow.ui.components.WillowSwitch
import com.mangotini.willow.ui.theme.WillowColors
import java.time.LocalDate
import java.time.YearMonth

/**
 * Dialog to add or edit a pregnant date range. [initialEnd] null means "ongoing" (no end date).
 * Shared by the Calendar screen and the log day sheet.
 */
@Composable
fun PregnantRangeDialog(
    initialStart: LocalDate,
    initialEnd: LocalDate?,
    existing: PregnantRange? = null,
    onDismiss: () -> Unit,
    onSave: (PregnantRange?, LocalDate, LocalDate?) -> Unit,
    onRemove: (PregnantRange) -> Unit = {}
) {
    var start by remember(existing, initialStart) { mutableStateOf(initialStart) }
    var end by remember(existing, initialEnd, initialStart) { mutableStateOf(initialEnd ?: initialStart) }
    var ongoing by remember(existing, initialEnd) { mutableStateOf(initialEnd == null) }
    var startMonth by remember(existing, initialStart) { mutableStateOf(YearMonth.from(initialStart).toString()) }
    var endMonth by remember(existing, initialEnd, initialStart) { mutableStateOf(YearMonth.from(initialEnd ?: initialStart).toString()) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = Color.White,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                Text(
                    text = stringResource(R.string.pregnant_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = WillowColors.Ink
                )
                Text(
                    text = stringResource(R.string.pregnant_dialog_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted,
                    modifier = Modifier.padding(top = 4.dp)
                )

                Text(
                    text = stringResource(R.string.pregnant_start),
                    style = MaterialTheme.typography.titleSmall,
                    color = WillowColors.Ink,
                    modifier = Modifier.padding(top = 10.dp)
                )
                Text(
                    text = DateMath.formatFull(start),
                    style = MaterialTheme.typography.bodyMedium,
                    color = WillowColors.Plum,
                    fontWeight = FontWeight.SemiBold
                )
                PickerCalendar(
                    month = YearMonth.parse(startMonth),
                    onMonthChange = { startMonth = it.toString() },
                    selected = start,
                    onSelect = { picked ->
                        start = picked
                        if (end.isBefore(picked)) end = picked
                    }
                )

                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.pregnant_ongoing),
                        style = MaterialTheme.typography.titleSmall,
                        color = WillowColors.Ink,
                        modifier = Modifier.weight(1f)
                    )
                    WillowSwitch(checked = ongoing, onCheckedChange = { ongoing = it })
                }

                if (!ongoing) {
                    Text(
                        text = stringResource(R.string.pregnant_end),
                        style = MaterialTheme.typography.titleSmall,
                        color = WillowColors.Ink,
                        modifier = Modifier.padding(top = 10.dp)
                    )
                    Text(
                        text = DateMath.formatFull(end),
                        style = MaterialTheme.typography.bodyMedium,
                        color = WillowColors.Plum,
                        fontWeight = FontWeight.SemiBold
                    )
                    PickerCalendar(
                        month = YearMonth.parse(endMonth),
                        onMonthChange = { endMonth = it.toString() },
                        selected = end,
                        onSelect = { picked -> end = picked }
                    )
                }

                Text(
                    text = stringResource(R.string.pregnant_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted,
                    modifier = Modifier.padding(top = 8.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.End
                ) {
                    if (existing != null) {
                        TextButton(onClick = { onRemove(existing) }) {
                            Text(stringResource(R.string.pregnant_remove), color = MaterialTheme.colorScheme.error)
                        }
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onSave(existing, start, if (ongoing) null else end) },
                        shape = CircleShape
                    ) { Text(stringResource(R.string.action_save)) }
                }
            }
        }
    }
}

/** Small card that lists pregnant date ranges with edit and remove actions. */
@Composable
fun PregnantRangesCard(
    ranges: List<PregnantRange>,
    onEdit: (PregnantRange) -> Unit,
    onRemove: (PregnantRange) -> Unit,
    modifier: Modifier = Modifier
) {
    com.mangotini.willow.ui.components.WillowCard(modifier = modifier) {
        com.mangotini.willow.ui.components.SectionLabel(
            text = stringResource(R.string.pregnant_title),
            color = WillowColors.Pregnancy
        )
        val largeText = androidx.compose.ui.platform.LocalDensity.current.fontScale >= 1.5f
        ranges.sortedBy { it.start }.forEach { range ->
            val summary = if (range.end == null) {
                stringResource(
                    R.string.pregnant_range_ongoing_summary,
                    DateMath.formatFull(range.start)
                )
            } else {
                stringResource(
                    R.string.pregnant_range_summary,
                    DateMath.formatFull(range.start),
                    DateMath.formatFull(range.end)
                )
            }
            if (largeText) {
                // At large font sizes the date needs the full card width, with actions below it.
                Column(modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = WillowColors.Ink
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = { onEdit(range) }) {
                            Text(stringResource(R.string.pregnant_edit), color = WillowColors.Plum)
                        }
                        TextButton(onClick = { onRemove(range) }) {
                            Text(stringResource(R.string.pregnant_remove), color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = WillowColors.Ink,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { onEdit(range) }) {
                        Text(stringResource(R.string.pregnant_edit), color = WillowColors.Plum)
                    }
                    TextButton(onClick = { onRemove(range) }) {
                        Text(stringResource(R.string.pregnant_remove), color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}
