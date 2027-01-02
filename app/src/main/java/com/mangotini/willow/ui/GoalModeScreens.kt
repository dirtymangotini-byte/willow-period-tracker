package com.mangotini.willow.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mangotini.willow.data.UserProfile
import com.mangotini.willow.domain.DatedPlan
import com.mangotini.willow.domain.DatingMethod
import com.mangotini.willow.domain.DayLog
import com.mangotini.willow.domain.DoseOutcome
import com.mangotini.willow.domain.PlanKind
import com.mangotini.willow.domain.Plans
import com.mangotini.willow.domain.Pregnancy
import com.mangotini.willow.domain.PregnancyDatingCalc
import com.mangotini.willow.domain.PregnancyWeeks
import com.mangotini.willow.domain.Perimenopause
import com.mangotini.willow.domain.ReliefEntry
import com.mangotini.willow.domain.ReliefOutcome
import com.mangotini.willow.domain.CyclePrediction
import com.mangotini.willow.domain.DateMath
import com.mangotini.willow.ui.components.SectionLabel
import com.mangotini.willow.ui.components.WillowCard
import com.mangotini.willow.ui.theme.WillowColors
import java.time.LocalDate
import java.util.UUID

@Composable
private fun ScreenHeader(title: String, subtitle: String? = null, onBack: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(top = 10.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack, modifier = Modifier.width(48.dp).height(48.dp)) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = WillowColors.Ink)
        }
        Spacer(modifier = Modifier.width(4.dp))
        Column {
            Text(text = title, style = MaterialTheme.typography.headlineMedium, color = WillowColors.Ink)
            if (subtitle != null) {
                Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = WillowColors.Muted)
            }
        }
    }
}

// ---------------------------------------------------------------- Perimenopause

@Composable
fun PerimenopauseScreen(
    logs: List<DayLog>,
    prediction: CyclePrediction,
    profile: UserProfile,
    onAddRelief: (ReliefEntry) -> Unit,
    onRemoveRelief: (ReliefEntry) -> Unit,
    onBack: () -> Unit
) {
    val today = prediction.today
    val snapshot = remember(logs, today) { Perimenopause.snapshot(logs, today) }
    val trend = remember(logs, today) { Perimenopause.trend(logs, today) }
    val observations = remember(logs, today, prediction.cycleStart) {
        Perimenopause.observations(logs, today, prediction.cycleStart)
    }
    var tried by rememberSaveable { mutableStateOf("") }
    var outcomeName by rememberSaveable { mutableStateOf(ReliefOutcome.HELPED.name) }
    val outcome = ReliefOutcome.entries.firstOrNull { it.name == outcomeName } ?: ReliefOutcome.HELPED

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(WillowColors.Cream),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { ScreenHeader("Perimenopause", onBack = onBack) }
        item {
            Text(
                text = com.mangotini.willow.text.AppStrings.get(com.mangotini.willow.R.string.peri_disclaimer),
                style = MaterialTheme.typography.bodySmall,
                color = WillowColors.Muted
            )
        }
        item {
            WillowCard {
                SectionLabel(text = com.mangotini.willow.text.AppStrings.get(com.mangotini.willow.R.string.peri_snapshot_title), color = WillowColors.Plum)
                Text(
                    text = com.mangotini.willow.text.AppStrings.get(com.mangotini.willow.R.string.peri_snapshot_sub, snapshot.loggedDays, snapshot.totalEntries),
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted,
                    modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
                )
                snapshot.domains.forEach { domain ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(domain.domain.label, style = MaterialTheme.typography.bodyMedium, color = WillowColors.Ink, modifier = Modifier.weight(1f))
                        Text(
                            text = com.mangotini.willow.text.AppStrings.get(com.mangotini.willow.R.string.peri_domain_line, domain.loggedDays, domain.entries),
                            style = MaterialTheme.typography.bodySmall,
                            color = WillowColors.Muted
                        )
                    }
                }
            }
        }
        item {
            WillowCard {
                SectionLabel(text = com.mangotini.willow.text.AppStrings.get(com.mangotini.willow.R.string.peri_trend_title), color = WillowColors.Plum)
                Text(
                    text = com.mangotini.willow.text.AppStrings.get(com.mangotini.willow.R.string.peri_trend_sub),
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted,
                    modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
                )
                trend.forEach { window ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${DateMath.formatShort(window.start)} – ${DateMath.formatShort(window.end)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = WillowColors.Ink,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = com.mangotini.willow.text.AppStrings.get(com.mangotini.willow.R.string.peri_domain_line, window.loggedDays, window.entries),
                            style = MaterialTheme.typography.bodySmall,
                            color = WillowColors.Muted
                        )
                    }
                }
            }
        }
        item {
            WillowCard {
                SectionLabel(text = com.mangotini.willow.text.AppStrings.get(com.mangotini.willow.R.string.peri_observations_title), color = WillowColors.Plum)
                if (observations.isEmpty()) {
                    Text(
                        text = com.mangotini.willow.text.AppStrings.get(com.mangotini.willow.R.string.peri_observations_none),
                        style = MaterialTheme.typography.bodyMedium,
                        color = WillowColors.Muted,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                } else {
                    observations.forEach { observation ->
                        Text(
                            text = "• " + observation.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = WillowColors.Ink,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                }
            }
        }
        item {
            WillowCard {
                SectionLabel(text = com.mangotini.willow.text.AppStrings.get(com.mangotini.willow.R.string.peri_relief_title), color = WillowColors.Plum)
                Text(
                    text = com.mangotini.willow.text.AppStrings.get(com.mangotini.willow.R.string.peri_relief_sub),
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted,
                    modifier = Modifier.padding(top = 4.dp)
                )
                OutlinedTextField(
                    value = tried,
                    onValueChange = { tried = it.take(120) },
                    label = { Text(com.mangotini.willow.text.AppStrings.get(com.mangotini.willow.R.string.peri_relief_what)) },
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ReliefOutcome.entries.forEach { option ->
                        com.mangotini.willow.ui.components.ChoiceChip(
                            label = option.label,
                            selected = outcome == option,
                            onClick = { outcomeName = option.name }
                        )
                    }
                }
                Button(
                    onClick = {
                        if (tried.isNotBlank()) {
                            onAddRelief(ReliefEntry(today, tried.trim(), outcome))
                            tried = ""
                        }
                    },
                    enabled = tried.isNotBlank(),
                    modifier = Modifier.padding(top = 8.dp)
                ) { Text(com.mangotini.willow.text.AppStrings.get(com.mangotini.willow.R.string.peri_relief_add)) }
                profile.reliefEntries.forEach { entry ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(entry.tried, style = MaterialTheme.typography.bodyMedium, color = WillowColors.Ink)
                            Text(
                                "${DateMath.formatShort(entry.date)} · ${entry.outcome.label}",
                                style = MaterialTheme.typography.bodySmall,
                                color = WillowColors.Muted
                            )
                        }
                        TextButton(onClick = { onRemoveRelief(entry) }) {
                            Text(com.mangotini.willow.text.AppStrings.get(com.mangotini.willow.R.string.peri_relief_remove))
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Pregnancy

@Composable
fun PregnancyScreen(
    profile: UserProfile,
    today: LocalDate,
    onPickDating: (DatingMethod, LocalDate) -> Unit,
    onOpenWeekGuide: () -> Unit,
    onLeavePregnancy: () -> Unit,
    onBack: () -> Unit
) {
    val currentMethod = remember(profile.pregnancyDatingMethod) { DatingMethod.fromName(profile.pregnancyDatingMethod) }
    var methodName by rememberSaveable { mutableStateOf(currentMethod.name) }
    var dateText by rememberSaveable {
        mutableStateOf((profile.pregnancyDatingInput ?: profile.lastPeriodStart).toString())
    }
    val method = DatingMethod.fromName(methodName)
    val parsedDate = runCatching { LocalDate.parse(dateText.trim()) }.getOrNull()
    val dated = parsedDate?.let { PregnancyDatingCalc.date(method, it) }
    val dueDate = dated?.dueDate ?: profile.pregnancyDueDate
    val progress = Pregnancy.progress(dueDate, today)

    Column(
        modifier = Modifier.fillMaxSize().background(WillowColors.Cream).verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ScreenHeader("Pregnancy", onBack = onBack)
        if (progress != null) {
            WillowCard(containerColor = WillowColors.SageSoft) {
                Text(Pregnancy.weekLabel(progress), style = MaterialTheme.typography.headlineMedium, color = WillowColors.Ink)
                Text(
                    text = com.mangotini.willow.text.AppStrings.get(com.mangotini.willow.R.string.preg_due_short, DateMath.formatFull(progress.dueDate)),
                    style = MaterialTheme.typography.titleSmall,
                    color = WillowColors.Ink,
                    modifier = Modifier.padding(top = 2.dp)
                )
                Text(
                    text = PregnancyWeeks.lineFor(progress.week),
                    style = MaterialTheme.typography.bodyMedium,
                    color = WillowColors.Ink,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
        WillowCard {
            SectionLabel(text = com.mangotini.willow.text.AppStrings.get(com.mangotini.willow.R.string.preg_dating_title), color = WillowColors.Plum)
            DatingMethod.entries.forEach { option ->
                Column(
                    modifier = Modifier.fillMaxWidth().clickable { methodName = option.name }.padding(vertical = 6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        com.mangotini.willow.ui.components.ChoiceChip(
                            label = option.label,
                            selected = method == option,
                            onClick = { methodName = option.name }
                        )
                    }
                    Text(
                        text = "${option.authority.label} · ${option.rule}",
                        style = MaterialTheme.typography.bodySmall,
                        color = WillowColors.Muted,
                        modifier = Modifier.padding(top = 2.dp, start = 4.dp)
                    )
                }
            }
            OutlinedTextField(
                value = dateText,
                onValueChange = { dateText = it.take(10) },
                label = { Text(com.mangotini.willow.text.AppStrings.get(com.mangotini.willow.R.string.preg_date_input_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
            )
            Button(
                onClick = { if (parsedDate != null) onPickDating(method, parsedDate) },
                enabled = parsedDate != null,
                modifier = Modifier.padding(top = 8.dp)
            ) { Text(com.mangotini.willow.text.AppStrings.get(com.mangotini.willow.R.string.preg_save_dating)) }
            if (dated != null) {
                Text(
                    text = com.mangotini.willow.text.AppStrings.get(com.mangotini.willow.R.string.preg_due_short, DateMath.formatFull(dated.dueDate)),
                    style = MaterialTheme.typography.titleMedium,
                    color = WillowColors.Ink,
                    modifier = Modifier.padding(top = 10.dp)
                )
                Text(
                    text = dated.statusLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Plum,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
            if (progress != null) {
                Text(
                    text = com.mangotini.willow.text.AppStrings.get(com.mangotini.willow.R.string.preg_current_week_line, progress.week, PregnancyWeeks.lineFor(progress.week)),
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
        Button(onClick = onOpenWeekGuide, modifier = Modifier.fillMaxWidth()) {
            Text(com.mangotini.willow.text.AppStrings.get(com.mangotini.willow.R.string.preg_week_guide_open))
        }
        WillowCard {
            Button(onClick = onLeavePregnancy, modifier = Modifier.fillMaxWidth()) {
                Text(com.mangotini.willow.text.AppStrings.get(com.mangotini.willow.R.string.preg_leave_mode))
            }
            Text(
                text = com.mangotini.willow.text.AppStrings.get(com.mangotini.willow.R.string.preg_leave_safe_note),
                style = MaterialTheme.typography.bodySmall,
                color = WillowColors.Muted,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}

@Composable
fun PregnancyWeekGuideScreen(
    profile: UserProfile,
    today: LocalDate,
    onBack: () -> Unit
) {
    val dueDate = profile.pregnancyDueDate ?: Pregnancy.dueDateFor(profile.lastPeriodStart)
    val progress = Pregnancy.progress(dueDate, today)
    val currentWeek = progress?.week ?: -1
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(WillowColors.Cream),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item { ScreenHeader("Week guide", onBack = onBack) }
        item {
            Text(
                text = com.mangotini.willow.text.AppStrings.get(com.mangotini.willow.R.string.preg_week_guide_note),
                style = MaterialTheme.typography.bodySmall,
                color = WillowColors.Muted
            )
        }
        items(PregnancyWeeks.all) { (week, line) ->
            WillowCard(containerColor = if (week == currentWeek) WillowColors.SageSoft else MaterialTheme.colorScheme.surface) {
                Text(
                    text = com.mangotini.willow.text.AppStrings.get(com.mangotini.willow.R.string.preg_week_heading, week),
                    style = MaterialTheme.typography.titleMedium,
                    color = WillowColors.Ink
                )
                Text(line, style = MaterialTheme.typography.bodyMedium, color = WillowColors.Ink, modifier = Modifier.padding(top = 4.dp))
            }
        }
    }
}

// ---------------------------------------------------------------- Dated plans

@Composable
fun PlansScreen(
    profile: UserProfile,
    today: LocalDate,
    onSavePlan: (DatedPlan) -> Unit,
    onRemovePlan: (String) -> Unit,
    onMarkDose: (String, LocalDate, DoseOutcome?) -> Unit,
    onBack: () -> Unit
) {
    var name by rememberSaveable { mutableStateOf("") }
    var kindName by rememberSaveable { mutableStateOf(PlanKind.CONTRACEPTION.name) }
    var startText by rememberSaveable { mutableStateOf(today.toString()) }
    var stopText by rememberSaveable { mutableStateOf("") }
    var daysOnText by rememberSaveable { mutableStateOf("28") }
    var daysOffText by rememberSaveable { mutableStateOf("0") }
    var renewalText by rememberSaveable { mutableStateOf("") }
    var checkingDayText by rememberSaveable { mutableStateOf(today.toString()) }
    val kind = PlanKind.entries.firstOrNull { it.name == kindName } ?: PlanKind.CONTRACEPTION
    val start = runCatching { LocalDate.parse(startText.trim()) }.getOrNull()
    val stop = stopText.trim().takeIf { it.isNotEmpty() }?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
    val checkingDay = runCatching { LocalDate.parse(checkingDayText.trim()) }.getOrNull()

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(WillowColors.Cream),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { ScreenHeader("Plans", onBack = onBack) }
        item {
            WillowCard {
                SectionLabel(text = "New dated plan", color = WillowColors.Plum)
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(60) },
                    label = { Text("Plan name") },
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
                )
                Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PlanKind.entries.forEach { option ->
                        com.mangotini.willow.ui.components.ChoiceChip(
                            label = option.label,
                            selected = kind == option,
                            onClick = { kindName = option.name }
                        )
                    }
                }
                OutlinedTextField(
                    value = startText,
                    onValueChange = { startText = it.take(10) },
                    label = { Text("Start date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
                )
                OutlinedTextField(
                    value = stopText,
                    onValueChange = { stopText = it.take(10) },
                    label = { Text("Stop date (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
                )
                Row(modifier = Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = daysOnText,
                        onValueChange = { daysOnText = it.filter(Char::isDigit).take(3) },
                        label = { Text("Days on") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = daysOffText,
                        onValueChange = { daysOffText = it.filter(Char::isDigit).take(3) },
                        label = { Text("Days off") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = renewalText,
                    onValueChange = { renewalText = it.filter(Char::isDigit).take(4) },
                    label = { Text("Renewal interval in days (optional)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
                )
                Button(
                    onClick = {
                        if (start != null && kind != null) {
                            onSavePlan(
                                DatedPlan(
                                    id = UUID.randomUUID().toString(),
                                    kind = kind,
                                    name = name.trim(),
                                    start = start,
                                    stop = stop,
                                    daysOn = (daysOnText.toIntOrNull() ?: 28).coerceIn(1, 400),
                                    daysOff = (daysOffText.toIntOrNull() ?: 0).coerceIn(0, 400),
                                    renewalDays = renewalText.toIntOrNull()?.takeIf { it > 0 }
                                )
                            )
                            name = ""
                        }
                    },
                    enabled = start != null,
                    modifier = Modifier.padding(top = 8.dp)
                ) { Text("Save plan") }
            }
        }
        item {
            WillowCard {
                SectionLabel(text = "Plan in effect on a past day", color = WillowColors.Plum)
                OutlinedTextField(
                    value = checkingDayText,
                    onValueChange = { checkingDayText = it.take(10) },
                    label = { Text("Day (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
                )
                val inEffect = if (checkingDay != null) Plans.inEffectOn(profile.plans, checkingDay) else emptyList()
                if (checkingDay != null) {
                    if (inEffect.isEmpty()) {
                        Text("No plan was in effect on this day.", style = MaterialTheme.typography.bodyMedium, color = WillowColors.Muted, modifier = Modifier.padding(top = 6.dp))
                    } else {
                        inEffect.forEach { onDay ->
                            Text(
                                text = "${onDay.plan.name.ifBlank { onDay.plan.kind.label }} · " +
                                    com.mangotini.willow.text.AppStrings.get(
                                        if (onDay.dayOn) com.mangotini.willow.R.string.plan_day_on else com.mangotini.willow.R.string.plan_day_off
                                    ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = WillowColors.Ink,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }
                }
            }
        }
        items(profile.plans) { plan ->
            WillowCard {
                Text(
                    text = plan.name.ifBlank { plan.kind.label },
                    style = MaterialTheme.typography.titleMedium,
                    color = WillowColors.Ink
                )
                Text(
                    text = "${plan.kind.label} · ${plan.start} → ${plan.stop ?: com.mangotini.willow.text.AppStrings.get(com.mangotini.willow.R.string.plan_no_stop)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted,
                    modifier = Modifier.padding(top = 2.dp)
                )
                Text(
                    text = "Days on ${plan.daysOn} · Days off ${plan.daysOff}" +
                        (plan.renewalDays?.let { " · Renew every $it days" } ?: ""),
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted,
                    modifier = Modifier.padding(top = 2.dp)
                )
                if (Plans.isActiveOn(plan, today)) {
                    Text(
                        text = if (Plans.isOnDay(plan, today)) "Today: day on" else "Today: day off",
                        style = MaterialTheme.typography.bodyMedium,
                        color = WillowColors.Ink,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DoseOutcome.entries.forEach { outcome ->
                            com.mangotini.willow.ui.components.ChoiceChip(
                                label = outcome.label,
                                selected = plan.doses[today] == outcome,
                                onClick = {
                                    onMarkDose(plan.id, today, if (plan.doses[today] == outcome) null else outcome)
                                }
                            )
                        }
                    }
                }
                val summary = remember(plan, today) { Plans.summarize(plan, today) }
                Text(
                    text = "Taken ${summary.taken} · Late ${summary.late} · Missed ${summary.missed} · Next day ${summary.nextDay}",
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted,
                    modifier = Modifier.padding(top = 6.dp)
                )
                summary.nextRenewal?.let { next ->
                    Text(
                        text = "Next renewal: $next",
                        style = MaterialTheme.typography.bodySmall,
                        color = WillowColors.Muted,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
                TextButton(onClick = { onRemovePlan(plan.id) }) { Text("Remove plan") }
            }
        }
    }
}

// ---------------------------------------------------------------- People and transfer

@Composable
fun PeopleTransferScreen(
    profile: UserProfile,
    transferMessage: String?,
    makeCode: () -> String,
    onAddPerson: (String) -> Unit,
    onSwitchPerson: (String) -> Unit,
    onImportCode: (String) -> Unit,
    onClearMessage: () -> Unit,
    onBack: () -> Unit
) {
    var newName by rememberSaveable { mutableStateOf("") }
    var myCode by rememberSaveable { mutableStateOf("") }
    var codeInput by rememberSaveable { mutableStateOf("") }
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(WillowColors.Cream),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { ScreenHeader("People and transfer", onBack = onBack) }
        item {
            Text(
                text = "Two people can share this phone. Each person keeps their own logs. A transfer code moves logs to another phone by hand, with the original author kept on every entry.",
                style = MaterialTheme.typography.bodySmall,
                color = WillowColors.Muted
            )
        }
        item {
            WillowCard {
                SectionLabel(text = "People on this phone", color = WillowColors.Plum)
                if (profile.people.isEmpty()) {
                    Text(
                        text = "No extra person yet. Logs use the name Me until you add someone.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = WillowColors.Muted,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
                profile.people.forEach { person ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(person.name, style = MaterialTheme.typography.bodyMedium, color = WillowColors.Ink)
                            if (person.id == profile.activePersonId) {
                                Text("Active", style = MaterialTheme.typography.bodySmall, color = WillowColors.Plum)
                            }
                        }
                        if (person.id != profile.activePersonId) {
                            TextButton(onClick = { onSwitchPerson(person.id) }) { Text("Switch to ${person.name}") }
                        }
                    }
                }
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it.take(40) },
                    label = { Text("Add a person") },
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                )
                Button(
                    onClick = { if (newName.isNotBlank()) { onAddPerson(newName); newName = "" } },
                    enabled = newName.isNotBlank(),
                    modifier = Modifier.padding(top = 8.dp)
                ) { Text("Add person") }
            }
        }
        item {
            WillowCard {
                SectionLabel(text = "Send my logs: transfer code", color = WillowColors.Plum)
                Button(
                    onClick = { myCode = makeCode() },
                    modifier = Modifier.padding(top = 8.dp)
                ) { Text("Create transfer code") }
                if (myCode.isNotBlank()) {
                    Text(
                        text = myCode,
                        style = MaterialTheme.typography.bodySmall,
                        color = WillowColors.Ink,
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp).heightIn(max = 160.dp).verticalScroll(rememberScrollState())
                    )
                }
            }
        }
        item {
            WillowCard {
                SectionLabel(text = "Receive logs: enter a transfer code", color = WillowColors.Plum)
                OutlinedTextField(
                    value = codeInput,
                    onValueChange = { codeInput = it.trim() },
                    label = { Text("Transfer code") },
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                )
                Button(
                    onClick = { if (codeInput.isNotBlank()) { onImportCode(codeInput); codeInput = "" } },
                    enabled = codeInput.isNotBlank(),
                    modifier = Modifier.padding(top = 8.dp)
                ) { Text("Merge code into my logs") }
                if (transferMessage != null) {
                    Text(
                        text = transferMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = WillowColors.Ink,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                    TextButton(onClick = onClearMessage) { Text("OK") }
                }
            }
        }
    }
}
