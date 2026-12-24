package com.mangotini.willow.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.mangotini.willow.MainViewModel
import com.mangotini.willow.R
import com.mangotini.willow.WillowUiState
import com.mangotini.willow.domain.ContraceptionMethod
import com.mangotini.willow.domain.DateMath
import com.mangotini.willow.domain.HygienePlan
import com.mangotini.willow.domain.HygieneProduct
import com.mangotini.willow.domain.HygieneReminder
import com.mangotini.willow.domain.PillAdherence
import com.mangotini.willow.domain.PillMark
import com.mangotini.willow.domain.PillPack
import com.mangotini.willow.domain.formatReminderTime
import com.mangotini.willow.domain.needsTamponSafety
import com.mangotini.willow.ui.components.ChoiceChip
import com.mangotini.willow.ui.components.PickerCalendar
import com.mangotini.willow.ui.components.SectionLabel
import com.mangotini.willow.ui.components.Stepper
import com.mangotini.willow.ui.components.WillowCard
import com.mangotini.willow.ui.components.WillowSwitch
import com.mangotini.willow.ui.theme.WillowColors
import java.time.LocalDate
import java.time.YearMonth

/**
 * Settings cards for the "Beyond periods" group (1.8.0): pill pack, contraception renewal
 * dates, hygiene reminders and the calendar widget. All cards work at 390dp and large fonts
 * and use 48dp or larger touch targets.
 */
@OptIn(ExperimentalLayoutApi::class)
fun LazyListScope.beyondPeriodsSettingsItems(
    section: String?,
    state: WillowUiState,
    viewModel: MainViewModel
) {
    if (section != "BEYOND_PERIODS") return

    item(key = "beyond_pill") {
        PillPackCard(state = state, viewModel = viewModel, full = true)
    }
    item(key = "beyond_contraception") {
        ContraceptionCard(state = state, viewModel = viewModel)
    }
    item(key = "beyond_hygiene") {
        HygieneCard(state = state, viewModel = viewModel)
    }
    item(key = "beyond_widget") {
        WillowCard {
            SectionLabel(text = stringResource(R.string.beyond_widget_label), color = WillowColors.Plum)
            Text(
                text = stringResource(R.string.beyond_widget_title),
                style = MaterialTheme.typography.titleMedium,
                color = WillowColors.Ink,
                modifier = Modifier.padding(top = 8.dp).semantics { heading() }
            )
            Text(
                text = stringResource(R.string.beyond_widget_body),
                style = MaterialTheme.typography.bodySmall,
                color = WillowColors.Muted,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

// ====================================================================== Pill pack

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PillPackCard(
    state: WillowUiState,
    viewModel: MainViewModel,
    full: Boolean,
    onOpenPillPack: (() -> Unit)? = null
) {
    val today = state.prediction?.today ?: LocalDate.now()
    val pack = state.pillPack
    WillowCard(modifier = Modifier.testTag("beyond_pill_card")) {
        SectionLabel(text = stringResource(R.string.beyond_pill_label), color = WillowColors.Plum)
        if (pack == null) {
            Text(
                text = stringResource(R.string.beyond_pill_setup_title),
                style = MaterialTheme.typography.titleMedium,
                color = WillowColors.Ink,
                modifier = Modifier.padding(top = 8.dp).semantics { heading() }
            )
            Text(
                text = stringResource(R.string.beyond_pill_explainer),
                style = MaterialTheme.typography.bodySmall,
                color = WillowColors.Muted,
                modifier = Modifier.padding(top = 2.dp)
            )
            if (full) {
                var start by remember { mutableStateOf(today) }
                var size by remember { mutableStateOf(28) }
                var monthText by remember { mutableStateOf(YearMonth.from(today).toString()) }
                Text(
                    text = stringResource(R.string.beyond_pill_start) + ": " + DateMath.formatFull(start),
                    style = MaterialTheme.typography.bodyMedium,
                    color = WillowColors.Plum,
                    modifier = Modifier.padding(top = 8.dp)
                )
                PickerCalendar(
                    month = YearMonth.parse(monthText),
                    onMonthChange = { monthText = it.toString() },
                    selected = start,
                    maxDate = today,
                    onSelect = { start = it }
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.beyond_pill_size),
                        style = MaterialTheme.typography.titleSmall,
                        color = WillowColors.Ink,
                        modifier = Modifier.weight(1f)
                    )
                    Stepper(
                        value = size.toString(),
                        onDecrease = { size = (size - 1).coerceAtLeast(PillPack.MIN_SIZE) },
                        onIncrease = { size = (size + 1).coerceAtMost(PillPack.MAX_SIZE) },
                        canDecrease = size > PillPack.MIN_SIZE,
                        canIncrease = size < PillPack.MAX_SIZE,
                        decreaseDescription = stringResource(R.string.beyond_pill_size) + " −",
                        increaseDescription = stringResource(R.string.beyond_pill_size) + " +"
                    )
                }
                Button(
                    onClick = { viewModel.setPillPack(start, size) },
                    shape = CircleShape,
                    modifier = Modifier.padding(top = 8.dp).heightIn(min = 48.dp).testTag("beyond_pill_save")
                ) { Text(stringResource(R.string.beyond_pill_save)) }
                Text(
                    text = stringResource(R.string.beyond_pill_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted,
                    modifier = Modifier.padding(top = 8.dp)
                )
            } else if (onOpenPillPack != null) {
                OutlinedButton(
                    onClick = onOpenPillPack,
                    shape = CircleShape,
                    modifier = Modifier.padding(top = 10.dp).heightIn(min = 48.dp)
                ) { Text(stringResource(R.string.beyond_pill_open)) }
            }
            return@WillowCard
        }
        val activePack = pack ?: return@WillowCard

        val summary = remember(activePack, state.pillMarks, today) { PillAdherence.summarize(activePack, state.pillMarks, today) }
        Text(
            text = stringResource(R.string.beyond_pill_day, summary.dayInPack, summary.packIndex + 1),
            style = MaterialTheme.typography.titleMedium,
            color = WillowColors.Ink,
            modifier = Modifier.padding(top = 8.dp)
        )
        Text(
            text = when (summary.todayMark) {
                PillMark.TAKEN -> stringResource(R.string.beyond_pill_today_taken)
                PillMark.SKIPPED -> stringResource(R.string.beyond_pill_today_skipped)
                null -> stringResource(R.string.beyond_pill_today_none)
            },
            style = MaterialTheme.typography.bodyMedium,
            color = WillowColors.Ink,
            modifier = Modifier.padding(top = 2.dp).testTag("beyond_pill_today")
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = { viewModel.markPill(today, PillMark.TAKEN) },
                shape = CircleShape,
                modifier = Modifier.heightIn(min = 48.dp).testTag("beyond_pill_took")
            ) { Text(stringResource(R.string.beyond_pill_taken_button)) }
            OutlinedButton(
                onClick = { viewModel.markPill(today, PillMark.SKIPPED) },
                shape = CircleShape,
                modifier = Modifier.heightIn(min = 48.dp).testTag("beyond_pill_skipped")
            ) { Text(stringResource(R.string.beyond_pill_skipped_button)) }
        }
        Text(
            text = if (summary.hasData) {
                stringResource(R.string.beyond_pill_summary, summary.taken, summary.skipped, summary.unmarked) + "\n" +
                    (if (summary.streak == 1) stringResource(R.string.beyond_pill_streak_one)
                    else stringResource(R.string.beyond_pill_streak, summary.streak))
            } else {
                stringResource(R.string.beyond_pill_no_data)
            },
            style = MaterialTheme.typography.bodySmall,
            color = WillowColors.Muted,
            modifier = Modifier.padding(top = 10.dp).testTag("beyond_pill_summary")
        )
        Text(
            text = stringResource(R.string.beyond_pill_note),
            style = MaterialTheme.typography.bodySmall,
            color = WillowColors.Muted,
            modifier = Modifier.padding(top = 6.dp)
        )
        if (full) {
            var editing by remember { mutableStateOf(false) }
            var start by remember(activePack) { mutableStateOf(activePack.startDate) }
            var size by remember(activePack) { mutableStateOf(activePack.packSize) }
            var monthText by remember(activePack) { mutableStateOf(YearMonth.from(activePack.startDate).toString()) }
            if (editing) {
                Text(
                    text = stringResource(R.string.beyond_pill_start),
                    style = MaterialTheme.typography.titleSmall,
                    color = WillowColors.Ink,
                    modifier = Modifier.padding(top = 10.dp)
                )
                Text(
                    text = DateMath.formatFull(start),
                    style = MaterialTheme.typography.bodyMedium,
                    color = WillowColors.Plum,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
                PickerCalendar(
                    month = YearMonth.parse(monthText),
                    onMonthChange = { monthText = it.toString() },
                    selected = start,
                    onSelect = { start = it }
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.beyond_pill_size),
                        style = MaterialTheme.typography.titleSmall,
                        color = WillowColors.Ink,
                        modifier = Modifier.weight(1f)
                    )
                    Stepper(
                        value = size.toString(),
                        onDecrease = { size = (size - 1).coerceAtLeast(PillPack.MIN_SIZE) },
                        onIncrease = { size = (size + 1).coerceAtMost(PillPack.MAX_SIZE) },
                        canDecrease = size > PillPack.MIN_SIZE,
                        canIncrease = size < PillPack.MAX_SIZE,
                        decreaseDescription = stringResource(R.string.beyond_pill_size) + " −",
                        increaseDescription = stringResource(R.string.beyond_pill_size) + " +"
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            viewModel.setPillPack(start, size)
                            editing = false
                        },
                        shape = CircleShape,
                        modifier = Modifier.heightIn(min = 48.dp).testTag("beyond_pill_save")
                    ) { Text(stringResource(R.string.beyond_pill_save)) }
                    TextButton(
                        onClick = { editing = false },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text(stringResource(R.string.action_cancel)) }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            start = activePack.startDate
                            size = activePack.packSize
                            monthText = YearMonth.from(activePack.startDate).toString()
                            editing = true
                        },
                        shape = CircleShape,
                        modifier = Modifier.heightIn(min = 48.dp).testTag("beyond_pill_edit")
                    ) { Text(stringResource(R.string.beyond_pill_start)) }
                    TextButton(
                        onClick = { viewModel.removePillPack() },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("beyond_pill_remove")
                    ) { Text(stringResource(R.string.beyond_pill_remove), color = MaterialTheme.colorScheme.error) }
                }
            }
        }
    }
}

/** Small card on Today with one-tap Taken / Skipped. Hidden until the user sets up a pack. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TodayPillCard(
    state: WillowUiState,
    viewModel: MainViewModel,
    onOpenBeyond: () -> Unit
) {
    val today = state.prediction?.today ?: LocalDate.now()
    val pack = state.pillPack
    if (pack != null) {
        val summary = remember(pack, state.pillMarks, today) { PillAdherence.summarize(pack, state.pillMarks, today) }
        WillowCard {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    SectionLabel(text = stringResource(R.string.beyond_pill_label), color = WillowColors.Plum)
                    Text(
                        text = stringResource(R.string.beyond_pill_day, summary.dayInPack, summary.packIndex + 1),
                        style = MaterialTheme.typography.titleMedium,
                        color = WillowColors.Ink,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    Text(
                        text = when (summary.todayMark) {
                            PillMark.TAKEN -> stringResource(R.string.beyond_pill_today_taken)
                            PillMark.SKIPPED -> stringResource(R.string.beyond_pill_today_skipped)
                            null -> stringResource(R.string.beyond_pill_today_none)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = WillowColors.Muted
                    )
                }
                TextButton(onClick = onOpenBeyond, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.beyond_pill_open))
                }
            }
            FlowRow(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { viewModel.markPill(today, PillMark.TAKEN) },
                    shape = CircleShape,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("today_pill_took")
                ) { Text(stringResource(R.string.beyond_pill_taken_button)) }
                OutlinedButton(
                    onClick = { viewModel.markPill(today, PillMark.SKIPPED) },
                    shape = CircleShape,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("today_pill_skipped")
                ) { Text(stringResource(R.string.beyond_pill_skipped_button)) }
            }
            Text(
                text = if (summary.hasData) {
                    stringResource(R.string.beyond_pill_summary, summary.taken, summary.skipped, summary.unmarked) + " · " +
                        (if (summary.streak == 1) stringResource(R.string.beyond_pill_streak_one)
                        else stringResource(R.string.beyond_pill_streak, summary.streak))
                } else {
                    stringResource(R.string.beyond_pill_no_data)
                },
                style = MaterialTheme.typography.bodySmall,
                color = WillowColors.Muted,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    } else {
        WillowCard {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    SectionLabel(text = stringResource(R.string.beyond_pill_label), color = WillowColors.Plum)
                    Text(
                        text = stringResource(R.string.beyond_pill_setup_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = WillowColors.Ink,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                TextButton(onClick = onOpenBeyond, modifier = Modifier.heightIn(min = 48.dp).testTag("today_pill_setup")) {
                    Text(stringResource(R.string.beyond_pill_open))
                }
            }
        }
    }
}

// ====================================================================== Contraception renewals

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ContraceptionCard(state: WillowUiState, viewModel: MainViewModel) {
    val today = state.prediction?.today ?: LocalDate.now()
    var showAdd by remember { mutableStateOf(false) }
    WillowCard {
        SectionLabel(text = stringResource(R.string.beyond_contra_label), color = WillowColors.Plum)
        Text(
            text = stringResource(R.string.beyond_contra_title),
            style = MaterialTheme.typography.titleMedium,
            color = WillowColors.Ink,
            modifier = Modifier.padding(top = 8.dp).semantics { heading() }
        )
        Text(
            text = stringResource(R.string.beyond_contra_explainer),
            style = MaterialTheme.typography.bodySmall,
            color = WillowColors.Muted,
            modifier = Modifier.padding(top = 2.dp)
        )
        if (state.contraception.isEmpty()) {
            Text(
                text = stringResource(R.string.beyond_contra_empty),
                style = MaterialTheme.typography.bodySmall,
                color = WillowColors.Muted,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
        state.contraception.forEach { method ->
            val days = method.daysUntilDue(today)
            val dueLine = when {
                days < 0 -> stringResource(R.string.beyond_contra_overdue, (-days).toInt())
                days == 0L -> stringResource(R.string.beyond_contra_due_today)
                days <= ContraceptionMethod.DUE_SOON_DAYS -> stringResource(R.string.beyond_contra_due_soon, days.toInt())
                else -> stringResource(R.string.beyond_contra_ok, days.toInt())
            }
            Column(modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) {
                Text(
                    text = stringResource(
                        R.string.beyond_contra_line,
                        method.kind.label,
                        DateMath.formatShortWithYear(method.inUseSince),
                        DateMath.formatShortWithYear(method.renewalDue)
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = WillowColors.Ink
                )
                Text(
                    text = dueLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (days <= ContraceptionMethod.DUE_SOON_DAYS) WillowColors.RoseText else WillowColors.Muted
                )
                TextButton(
                    onClick = { viewModel.removeContraception(method) },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("beyond_contra_remove_${method.id}")
                ) { Text(stringResource(R.string.beyond_contra_remove), color = MaterialTheme.colorScheme.error) }
            }
        }
        OutlinedButton(
            onClick = { showAdd = true },
            shape = CircleShape,
            modifier = Modifier.padding(top = 8.dp).heightIn(min = 48.dp).testTag("beyond_contra_add")
        ) { Text(stringResource(R.string.beyond_contra_add)) }
    }
    if (showAdd) {
        ContraceptionDialog(
            today = today,
            onDismiss = { showAdd = false },
            onSave = { kind, since, due ->
                viewModel.addContraception(kind, since, due)
                showAdd = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ContraceptionDialog(
    today: LocalDate,
    onDismiss: () -> Unit,
    onSave: (com.mangotini.willow.domain.ContraceptionKind, LocalDate, LocalDate) -> Unit
) {
    var kind by remember { mutableStateOf(com.mangotini.willow.domain.ContraceptionKind.IUD) }
    var since by remember { mutableStateOf(today) }
    var due by remember { mutableStateOf(today) }
    var sinceMonth by remember { mutableStateOf(YearMonth.from(today).toString()) }
    var dueMonth by remember { mutableStateOf(YearMonth.from(today).toString()) }
    val valid = !due.isBefore(since)
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = MaterialTheme.shapes.extraLarge, color = Color.White, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(20.dp)) {
                Text(
                    text = stringResource(R.string.beyond_contra_add),
                    style = MaterialTheme.typography.titleLarge,
                    color = WillowColors.Ink
                )
                Text(
                    text = stringResource(R.string.beyond_contra_kind),
                    style = MaterialTheme.typography.titleSmall,
                    color = WillowColors.Ink,
                    modifier = Modifier.padding(top = 8.dp)
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    com.mangotini.willow.domain.ContraceptionKind.entries.forEach { option ->
                        ChoiceChip(
                            label = option.label,
                            selected = kind == option,
                            onClick = { kind = option }
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.beyond_contra_since),
                    style = MaterialTheme.typography.titleSmall,
                    color = WillowColors.Ink,
                    modifier = Modifier.padding(top = 10.dp)
                )
                Text(
                    text = DateMath.formatFull(since),
                    style = MaterialTheme.typography.bodyMedium,
                    color = WillowColors.Plum
                )
                PickerCalendar(
                    month = YearMonth.parse(sinceMonth),
                    onMonthChange = { sinceMonth = it.toString() },
                    selected = since,
                    maxDate = today,
                    onSelect = { picked ->
                        since = picked
                        if (due.isBefore(picked)) due = picked
                    }
                )
                Text(
                    text = stringResource(R.string.beyond_contra_due),
                    style = MaterialTheme.typography.titleSmall,
                    color = WillowColors.Ink,
                    modifier = Modifier.padding(top = 10.dp)
                )
                Text(
                    text = DateMath.formatFull(due),
                    style = MaterialTheme.typography.bodyMedium,
                    color = WillowColors.Plum
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ChoiceChip(
                        label = stringResource(R.string.beyond_contra_quick6),
                        selected = false,
                        onClick = {
                            due = since.plusMonths(6)
                            dueMonth = YearMonth.from(due).toString()
                        }
                    )
                    ChoiceChip(
                        label = stringResource(R.string.beyond_contra_quick12),
                        selected = false,
                        onClick = {
                            due = since.plusMonths(12)
                            dueMonth = YearMonth.from(due).toString()
                        }
                    )
                }
                PickerCalendar(
                    month = YearMonth.parse(dueMonth),
                    onMonthChange = { dueMonth = it.toString() },
                    selected = due,
                    onSelect = { picked -> due = if (picked.isBefore(since)) since else picked }
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onSave(kind, since, due) },
                        enabled = valid,
                        shape = CircleShape,
                        modifier = Modifier.testTag("beyond_contra_save")
                    ) { Text(stringResource(R.string.beyond_contra_save)) }
                }
            }
        }
    }
}

// ====================================================================== Hygiene reminders

@Composable
private fun HygieneCard(state: WillowUiState, viewModel: MainViewModel) {
    val context = LocalContext.current
    val nowMillis = remember(state.hygiene) { System.currentTimeMillis() }
    WillowCard {
        SectionLabel(text = stringResource(R.string.beyond_hygiene_label), color = WillowColors.Plum)
        Text(
            text = stringResource(R.string.beyond_hygiene_title),
            style = MaterialTheme.typography.titleMedium,
            color = WillowColors.Ink,
            modifier = Modifier.padding(top = 8.dp).semantics { heading() }
        )
        Text(
            text = stringResource(R.string.beyond_hygiene_explainer),
            style = MaterialTheme.typography.bodySmall,
            color = WillowColors.Muted,
            modifier = Modifier.padding(top = 2.dp)
        )
        HygieneProduct.entries.forEach { product ->
            val reminder = state.hygiene.firstOrNull { it.product == product }
                ?: HygieneReminder(product)
            HygieneRow(
                reminder = reminder,
                nowMillis = nowMillis,
                onToggle = { enabled -> viewModel.setHygieneEnabled(product, enabled) },
                onLess = { viewModel.setHygieneInterval(product, reminder.intervalHours - 1) },
                onMore = { viewModel.setHygieneInterval(product, reminder.intervalHours + 1) },
                onChanged = { viewModel.markHygieneChanged(product) },
                onOpenSource = {
                    runCatching {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse(HygienePlan.TAMPON_SOURCE_URL)).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                        )
                    }
                }
            )
        }
    }
}

@Composable
private fun HygieneRow(
    reminder: HygieneReminder,
    nowMillis: Long,
    onToggle: (Boolean) -> Unit,
    onLess: () -> Unit,
    onMore: () -> Unit,
    onChanged: () -> Unit,
    onOpenSource: () -> Unit
) {
    val product = reminder.product
    Column(modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = product.label,
                style = MaterialTheme.typography.titleSmall,
                color = WillowColors.Ink,
                modifier = Modifier.weight(1f)
            )
            WillowSwitch(
                checked = reminder.enabled,
                onCheckedChange = onToggle,
                modifier = Modifier.testTag("beyond_hygiene_${product.name}_switch")
            )
        }
        if (reminder.enabled) {
            val due = HygienePlan.nextDueMillis(reminder, nowMillis)
            val dueText = when {
                due == null -> stringResource(R.string.beyond_hygiene_off)
                due <= nowMillis -> stringResource(R.string.beyond_hygiene_due_now)
                else -> stringResource(R.string.beyond_hygiene_next, formatReminderTime(due))
            }
            Text(
                text = dueText,
                style = MaterialTheme.typography.bodySmall,
                color = WillowColors.Muted,
                modifier = Modifier.testTag("beyond_hygiene_${product.name}_next")
            )
            reminder.lastChangedMillis?.let { last ->
                Text(
                    text = stringResource(R.string.beyond_hygiene_last, formatReminderTime(last)),
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.beyond_hygiene_interval, reminder.intervalHours),
                    style = MaterialTheme.typography.bodyMedium,
                    color = WillowColors.Ink,
                    modifier = Modifier.weight(1f)
                )
                Stepper(
                    value = reminder.intervalHours.toString(),
                    onDecrease = onLess,
                    onIncrease = onMore,
                    canDecrease = reminder.intervalHours > HygieneReminder.MIN_HOURS,
                    canIncrease = reminder.intervalHours < HygieneReminder.MAX_HOURS,
                    decreaseDescription = stringResource(R.string.beyond_hygiene_less),
                    increaseDescription = stringResource(R.string.beyond_hygiene_more)
                )
            }
            OutlinedButton(
                onClick = onChanged,
                shape = CircleShape,
                modifier = Modifier.padding(top = 6.dp).heightIn(min = 48.dp)
                    .testTag("beyond_hygiene_${product.name}_changed")
            ) { Text(stringResource(R.string.beyond_hygiene_change)) }
        }
        if (product.needsTamponSafety()) {
            Text(
                text = stringResource(R.string.beyond_hygiene_tampon_safety),
                style = MaterialTheme.typography.bodySmall,
                color = WillowColors.Ink,
                modifier = Modifier.padding(top = 8.dp).testTag("beyond_hygiene_tampon_safety")
            )
            TextButton(
                onClick = onOpenSource,
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text(stringResource(R.string.beyond_hygiene_tampon_link), color = WillowColors.Plum) }
        }
        SettingDivider()
    }
}

