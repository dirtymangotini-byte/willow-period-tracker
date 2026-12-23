package com.mangotini.willow.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.mangotini.willow.domain.DateMath
import com.mangotini.willow.ui.components.PickerCalendar
import com.mangotini.willow.ui.theme.WillowColors
import java.time.LocalDate
import java.time.YearMonth

/**
 * Picks the first day of a period from the past (or today) and logs it. The calendar can go
 * back any number of years. The selected day and the following period-length days become
 * period days.
 */
@Composable
fun LogPastPeriodDialog(
    today: LocalDate,
    onDismiss: () -> Unit,
    onConfirm: (LocalDate) -> Unit
) {
    val initial = remember(today) { today.minusDays(7) }
    var draftDate by remember { mutableStateOf(initial) }
    var monthText by remember { mutableStateOf(YearMonth.from(initial).toString()) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = androidx.compose.ui.graphics.Color.White,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                Text(
                    text = "Log a past period",
                    style = MaterialTheme.typography.titleLarge,
                    color = WillowColors.Ink
                )
                Text(
                    text = "Pick the first day of the period. Willow marks that day and the next days up to your period length as period days. You can change or delete them later.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = WillowColors.Muted,
                    modifier = Modifier.padding(top = 8.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextButton(onClick = {
                        draftDate = today.minusMonths(1)
                        monthText = YearMonth.from(draftDate).toString()
                    }) { Text("1 month ago") }
                    TextButton(onClick = {
                        draftDate = today.minusYears(1)
                        monthText = YearMonth.from(draftDate).toString()
                    }) { Text("1 year ago") }
                }
                PickerCalendar(
                    month = YearMonth.parse(monthText),
                    onMonthChange = { monthText = it.toString() },
                    selected = draftDate,
                    onSelect = { draftDate = it },
                    maxDate = today
                )
                Text(
                    text = "Start date: ${DateMath.formatFull(draftDate)}",
                    style = MaterialTheme.typography.titleSmall,
                    color = WillowColors.Plum,
                    modifier = Modifier.padding(top = 6.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onConfirm(draftDate) },
                        shape = CircleShape
                    ) {
                        Text("Log period")
                    }
                }
            }
        }
    }
}
