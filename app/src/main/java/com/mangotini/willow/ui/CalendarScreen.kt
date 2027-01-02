package com.mangotini.willow.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.mangotini.willow.R
import com.mangotini.willow.domain.CalendarDayMarks
import com.mangotini.willow.domain.CalendarMonthMarks
import com.mangotini.willow.domain.CyclePrediction
import com.mangotini.willow.domain.CyclePredictor
import com.mangotini.willow.domain.DateMath
import com.mangotini.willow.domain.DayLog
import com.mangotini.willow.domain.DayStatus
import com.mangotini.willow.domain.FlowLevel
import com.mangotini.willow.domain.ForecastWording
import com.mangotini.willow.domain.LogOptions
import com.mangotini.willow.domain.PregnantRange
import com.mangotini.willow.ui.components.ChoiceChip
import com.mangotini.willow.ui.components.SectionLabel
import com.mangotini.willow.ui.components.WillowCard
import com.mangotini.willow.ui.theme.WillowColors
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

/** The calendar scrolls without a practical limit: from January 1900 to December 2200. */
private val FIRST_MONTH: YearMonth = YearMonth.of(1900, 1)
private val LAST_MONTH: YearMonth = YearMonth.of(2200, 12)
private val FIRST_YEAR = 1900
private val LAST_YEAR = 2200
private val MONTH_COUNT = ChronoUnit.MONTHS.between(FIRST_MONTH, LAST_MONTH).toInt() + 1
private val YEAR_COUNT = LAST_YEAR - FIRST_YEAR + 1

private enum class CalendarView { MONTH, YEAR }

private fun monthIndexOf(month: YearMonth): Int =
    ChronoUnit.MONTHS.between(FIRST_MONTH, month).toInt().coerceIn(0, MONTH_COUNT - 1)

/**
 * Index of a month's sticky header in the month list. Each month has one header and one grid item,
 * and nothing else sits between months, so the whole calendar scrolls as one continuous flow.
 */
private fun headerIndexFor(month: YearMonth): Int = monthIndexOf(month) * 2

/** The month whose header or grid is nearest the top of the month list. */
private fun visibleMonthOf(state: LazyListState): YearMonth {
    val monthIndex = state.firstVisibleItemIndex / 2
    return FIRST_MONTH.plusMonths(monthIndex.coerceIn(0, MONTH_COUNT - 1).toLong())
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun CalendarScreen(
    logs: Map<LocalDate, DayLog>,
    prediction: CyclePrediction,
    onOpenLog: (LocalDate) -> Unit,
    showFertility: Boolean = true,
    pregnantRanges: List<PregnantRange> = emptyList(),
    onSavePregnantRange: (PregnantRange?, LocalDate, LocalDate?) -> Unit = { _, _, _ -> },
    onRemovePregnantRange: (PregnantRange) -> Unit = {},
    testPlanDate: LocalDate? = null
) {
    val today = prediction.today
    val currentMonth = remember(today) { YearMonth.from(today) }
    val currentYear = currentMonth.year
    var viewText by rememberSaveable { mutableStateOf(CalendarView.MONTH.name) }
    val view = remember(viewText) { CalendarView.valueOf(viewText) }
    var showLegend by rememberSaveable { mutableStateOf(true) }
    var showComingUp by rememberSaveable { mutableStateOf(false) }
    var showPregnantDialog by rememberSaveable { mutableStateOf(false) }
    var editingStartDay by rememberSaveable { mutableStateOf(today.toEpochDay()) }
    var editingRangeKey by rememberSaveable { mutableStateOf<String?>(null) }
    val editingRange = editingRangeKey?.let { key -> pregnantRanges.firstOrNull { it.key == key } }

    // Opening the calendar lands on the current month.
    val monthListState = rememberLazyListState(
        initialFirstVisibleItemIndex = headerIndexFor(currentMonth)
    )
    val yearListState = rememberLazyListState(
        initialFirstVisibleItemIndex = ((currentYear - FIRST_YEAR).coerceIn(0, YEAR_COUNT - 1)) * 2
    )

    // Scroll requests are held until the matching list is on screen, so switching from the year
    // view (or restoring state) always lands on the requested month or year.
    var scrollTarget by remember { mutableStateOf<YearMonth?>(null) }
    var scrollTick by remember { mutableIntStateOf(0) }
    var yearTarget by remember { mutableStateOf<Int?>(null) }
    var yearTick by remember { mutableIntStateOf(0) }

    fun openMonth(month: YearMonth) {
        viewText = CalendarView.MONTH.name
        scrollTarget = month
        scrollTick++
    }

    LaunchedEffect(scrollTick, viewText) {
        if (viewText == CalendarView.MONTH.name) {
            scrollTarget?.let { target ->
                monthListState.scrollToItem(headerIndexFor(target))
                scrollTarget = null
            }
        }
    }
    LaunchedEffect(yearTick, viewText) {
        if (viewText == CalendarView.YEAR.name) {
            yearTarget?.let { year ->
                val index = (year - FIRST_YEAR).coerceIn(0, YEAR_COUNT - 1)
                yearListState.scrollToItem(index * 2)
                yearTarget = null
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(WillowColors.Cream)) {
            // Fixed top area: title, Today, the Month/Year switch, Mark pregnant dates, legend.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(top = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.calendar_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = WillowColors.Ink,
                            modifier = Modifier.semantics { heading() }
                        )
                        Text(
                            text = stringResource(R.string.calendar_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = WillowColors.Muted
                        )
                    }
                    TextButton(
                        onClick = { openMonth(currentMonth) },
                        modifier = Modifier.height(48.dp).testTag("calendar_today_button")
                    ) {
                        Text(stringResource(R.string.action_today), color = WillowColors.Plum)
                    }
                    IconButton(
                        onClick = { showComingUp = true },
                        modifier = Modifier.size(48.dp).testTag("calendar_coming_up_button")
                    ) {
                        Icon(
                            Icons.Rounded.CalendarMonth,
                            contentDescription = stringResource(R.string.calendar_coming_up),
                            tint = WillowColors.Plum
                        )
                    }
                }
                FlowRow(
                    modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ChoiceChip(
                        label = stringResource(R.string.calendar_view_month),
                        selected = view == CalendarView.MONTH,
                        onClick = { viewText = CalendarView.MONTH.name },
                        modifier = Modifier.testTag("calendar_view_month")
                    )
                    ChoiceChip(
                        label = stringResource(R.string.calendar_view_year),
                        selected = view == CalendarView.YEAR,
                        onClick = {
                            val visible = visibleMonthOf(monthListState)
                            viewText = CalendarView.YEAR.name
                            yearTarget = visible.year
                            yearTick++
                        },
                        modifier = Modifier.testTag("calendar_view_year")
                    )
                    OutlinedButton(
                        onClick = {
                            editingStartDay = today.toEpochDay()
                            editingRangeKey = null
                            showPregnantDialog = true
                        },
                        shape = CircleShape,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(stringResource(R.string.pregnant_button), color = WillowColors.Pregnancy)
                    }
                    TextButton(
                        onClick = { showLegend = !showLegend },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("calendar_legend_toggle")
                    ) {
                        Text(
                            text = stringResource(
                                if (showLegend) R.string.calendar_legend_hide else R.string.calendar_legend_show
                            ),
                            color = WillowColors.Plum
                        )
                    }
                }
                if (showLegend) {
                    CalendarLegend(
                        modifier = Modifier.padding(top = 6.dp, bottom = 4.dp),
                        showFertility = showFertility
                    )
                }
            }

            if (view == CalendarView.MONTH) {
                LazyColumn(
                    state = monthListState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .testTag("calendar_list"),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp)
                ) {
                    for (index in 0 until MONTH_COUNT) {
                        val month = FIRST_MONTH.plusMonths(index.toLong())
                        stickyHeader(key = "month-header-$month") {
                            MonthStickyHeader(month = month, isCurrent = month == currentMonth)
                        }
                        item(key = "month-grid-$month") {
                            MonthGridCard(
                                month = month,
                                logs = logs,
                                prediction = prediction,
                                today = today,
                                showFertility = showFertility,
                                onOpenLog = onOpenLog,
                                testPlanDate = testPlanDate
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    state = yearListState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .testTag("calendar_year_list"),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp)
                ) {
                    for (index in 0 until YEAR_COUNT) {
                        val year = FIRST_YEAR + index
                        stickyHeader(key = "year-header-$year") {
                            YearStickyHeader(year = year)
                        }
                        item(key = "year-months-$year") {
                            YearMonthsCard(
                                year = year,
                                currentMonth = currentMonth,
                                logs = logs,
                                prediction = prediction,
                                showFertility = showFertility,
                                onOpenMonth = ::openMonth
                            )
                        }
                    }
                }
            }

        // Primary action pinned at the bottom of the scroll view, below the list so it never
        // covers a day or month row that can be tapped.
        Button(
            onClick = { onOpenLog(today) },
            shape = CircleShape,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 10.dp)
                .heightIn(min = 52.dp)
                .testTag("calendar_edit_period_dates")
        ) {
            Text(stringResource(R.string.calendar_edit_period_dates))
        }
    }

    if (showComingUp) {
        Dialog(onDismissRequest = { showComingUp = false }) {
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = Color.White,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (pregnantRanges.isNotEmpty()) {
                        PregnantRangesCard(
                            ranges = pregnantRanges,
                            onEdit = { range ->
                                editingStartDay = range.start.toEpochDay()
                                editingRangeKey = range.key
                                showComingUp = false
                                showPregnantDialog = true
                            },
                            onRemove = { range -> onRemovePregnantRange(range) }
                        )
                    }
                    MonthNoteCard(
                        month = currentMonth,
                        logs = logs,
                        prediction = prediction,
                        showFertility = showFertility
                    )
                    ComingUpCard(prediction, showFertility = showFertility)
                    TextButton(
                        onClick = { showComingUp = false },
                        modifier = Modifier.align(Alignment.End).testTag("calendar_coming_up_close")
                    ) {
                        Text(stringResource(R.string.action_close))
                    }
                }
            }
        }
    }

    if (showPregnantDialog) {
        PregnantRangeDialog(
            initialStart = LocalDate.ofEpochDay(editingStartDay),
            initialEnd = editingRange?.end,
            existing = editingRange,
            onDismiss = { showPregnantDialog = false },
            onSave = { original, start, end ->
                onSavePregnantRange(original, start, end)
                showPregnantDialog = false
            },
            onRemove = { range ->
                onRemovePregnantRange(range)
                showPregnantDialog = false
            }
        )
    }
}

/** Stable key for a pregnant range, used to find it again while editing. */
private val PregnantRange.key: String get() = "$start|$end"

@Composable
private fun MonthStickyHeader(month: YearMonth, isCurrent: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(WillowColors.Cream)
            .padding(top = 10.dp, bottom = 6.dp)
            .testTag("calendar_month_header_$month"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = DateMath.formatMonthYear(month),
            style = MaterialTheme.typography.titleLarge,
            color = WillowColors.Ink,
            modifier = Modifier.weight(1f).semantics { heading() }
        )
        if (isCurrent) {
            SectionLabel(
                text = stringResource(R.string.calendar_this_month),
                color = WillowColors.Plum
            )
        }
    }
}

@Composable
private fun MonthGridCard(
    month: YearMonth,
    logs: Map<LocalDate, DayLog>,
    prediction: CyclePrediction,
    today: LocalDate,
    showFertility: Boolean,
    onOpenLog: (LocalDate) -> Unit,
    testPlanDate: LocalDate? = null
) {
    WillowCard(
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
            DateMath.weekdayInitials.forEach { label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = WillowColors.Muted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        val cells = DateMath.monthGrid(month)
        cells.chunked(7).forEach { week ->
            Row(modifier = Modifier.fillMaxWidth()) {
                week.forEach { date ->
                    if (date == null) {
                        Box(modifier = Modifier.weight(1f).aspectRatio(1f))
                    } else {
                        val log = logs[date]
                        val rawStatus = CyclePredictor.statusFor(prediction, date)
                        val status = if (showFertility) rawStatus else rawStatus.copy(
                            isFertile = false,
                            isFertileRange = false,
                            isPredictedOvulation = false
                        )
                        val marks = CalendarMonthMarks.forDay(date, log, status)
                        DayCell(
                            date = date,
                            today = today,
                            log = log,
                            marks = marks,
                            status = status,
                            onClick = { onOpenLog(date) },
                            modifier = Modifier.weight(1f),
                            isTestDay = testPlanDate == date
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun YearStickyHeader(year: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(WillowColors.Cream)
            .padding(top = 10.dp, bottom = 6.dp)
            .testTag("calendar_year_header_$year"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = year.toString(),
            style = MaterialTheme.typography.titleLarge,
            color = WillowColors.Ink,
            modifier = Modifier.weight(1f).semantics { heading() }
        )
    }
}

@Composable
private fun YearMonthsCard(
    year: Int,
    currentMonth: YearMonth,
    logs: Map<LocalDate, DayLog>,
    prediction: CyclePrediction,
    showFertility: Boolean,
    onOpenMonth: (YearMonth) -> Unit
) {
    WillowCard(contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)) {
        for (monthNumber in 1..12) {
            val month = YearMonth.of(year, monthNumber)
            val recorded = remember(month, logs) {
                DateMath.monthGrid(month).filterNotNull().count { logs[it]?.isPeriodDay == true }
            }
            val estimatedPeriod = remember(month, logs, prediction) {
                DateMath.monthGrid(month).filterNotNull().count { date ->
                    logs[date]?.isPeriodDay != true && CyclePredictor.statusFor(prediction, date).isPredictedPeriod
                }
            }
            val fertile = remember(month, prediction, showFertility) {
                if (!showFertility) 0 else DateMath.monthGrid(month).filterNotNull().count { date ->
                    CyclePredictor.statusFor(prediction, date).isFertile
                }
            }
            val isCurrent = month == currentMonth
            val summary = if (recorded + estimatedPeriod + fertile > 0) {
                stringResource(R.string.calendar_year_summary, recorded, estimatedPeriod, fertile)
            } else {
                stringResource(R.string.calendar_year_no_marks)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clip(MaterialTheme.shapes.small)
                    .clickable { onOpenMonth(month) }
                    .testTag("calendar_year_month_$month")
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = DateMath.formatMonthYear(month),
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isCurrent) WillowColors.Plum else WillowColors.Ink
                    )
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = WillowColors.Muted
                    )
                }
                Icon(
                    Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = WillowColors.Muted
                )
            }
        }
    }
}

@Composable
private fun DayCell(
    date: LocalDate,
    today: LocalDate,
    log: DayLog?,
    marks: CalendarDayMarks,
    status: DayStatus,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isTestDay: Boolean = false
) {
    val loggedPeriod = marks.loggedPeriod
    val spotting = marks.spotting
    val isToday = date == today
    val pregnant = status.isPregnant
    val flowLabel = when (marks.flow) {
        FlowLevel.SPOTTING -> stringResource(R.string.model_flow_spotting)
        FlowLevel.LIGHT -> stringResource(R.string.model_flow_light)
        FlowLevel.MEDIUM -> stringResource(R.string.model_flow_medium)
        FlowLevel.HEAVY -> stringResource(R.string.model_flow_heavy)
        null -> null
    }
    val symptoms = log?.symptoms.orEmpty().joinToString(", ") { LogOptions.symptomLabel(it) }
    val moods = log?.moods.orEmpty().joinToString(", ") { LogOptions.moodLabel(it) }
    // Logged history for this date: period day with its flow level, spotting, symptoms and moods.
    val loggedText = buildString {
        when {
            spotting -> append(stringResource(R.string.model_flow_spotting))
            loggedPeriod && flowLabel != null -> {
                append(stringResource(R.string.calendar_day_status_period))
                append(", ")
                append(stringResource(R.string.today_flow_chip, flowLabel))
            }
            loggedPeriod -> append(stringResource(R.string.calendar_day_status_period))
            marks.hasOtherLog -> append(stringResource(R.string.calendar_day_status_logged))
        }
        if (symptoms.isNotEmpty()) {
            if (isNotEmpty()) append(", ")
            append(stringResource(R.string.log_symptoms) + ": " + symptoms)
        }
        if (moods.isNotEmpty()) {
            if (isNotEmpty()) append(", ")
            append(stringResource(R.string.log_mood) + ": " + moods)
        }
        if (log?.hasAnything == true) {
            if (isNotEmpty()) append(", ")
            append(
                stringResource(
                    if (log.completeCheckIn) R.string.calendar_checkin_complete else R.string.calendar_checkin_partial
                )
            )
        }
    }
    // Every cell says where its state came from: logged days are Recorded, predicted days
    // (period, fertile window, ovulation) are Estimated.
    val recordedLabel = stringResource(R.string.calendar_cell_recorded)
    val estimatedLabel = stringResource(R.string.calendar_cell_estimated)
    val statusText = when {
        pregnant -> stringResource(R.string.calendar_day_status_pregnant)
        loggedText.isNotEmpty() -> recordedLabel + ": " + loggedText
        status.isPredictedPeriod -> estimatedLabel + ": " + stringResource(R.string.calendar_day_status_predicted)
        status.isFertile -> estimatedLabel + ": " + stringResource(R.string.calendar_day_status_fertile)
        status.isPredictedOvulation -> estimatedLabel + ": " + stringResource(R.string.calendar_day_status_ovulation)
        isToday -> stringResource(R.string.calendar_day_status_today)
        else -> ""
    }
    val testDayLabel = stringResource(R.string.calendar_test_day)
    val describedStatus = if (isTestDay) {
        if (statusText.isBlank()) testDayLabel else "$statusText, $testDayLabel"
    } else {
        statusText
    }
    val dayDescription = if (describedStatus.isBlank()) {
        DateMath.formatLong(date)
    } else {
        stringResource(R.string.calendar_day_description, DateMath.formatLong(date), describedStatus)
    }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .padding(3.dp)
            .clip(CircleShape)
            .testTag(if (isToday) "calendar_today" else "calendar_day_${date.toEpochDay()}")
            .semantics { contentDescription = dayDescription }
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = (size.minDimension / 2) - 2.dp.toPx()
            val center = Offset(size.width / 2, size.height / 2)

            when {
                pregnant -> drawCircle(WillowColors.PregnancySoft, radius = radius, center = center)
                loggedPeriod -> drawCircle(periodFill(marks.flow), radius = radius, center = center)
                status.isPredictedPeriod -> drawCircle(WillowColors.RoseSoft, radius = radius, center = center)
                status.isPeriodRange -> drawCircle(WillowColors.RoseSoft.copy(alpha = 0.45f), radius = radius, center = center)
                status.isFertile -> drawCircle(WillowColors.SageSoft, radius = radius, center = center)
                status.isFertileRange -> drawCircle(Color(0xFFE6F6F1), radius = radius, center = center)
                isToday -> drawCircle(WillowColors.PlumSoft, radius = radius, center = center)
            }

            if (pregnant) {
                drawCircle(
                    color = WillowColors.Pregnancy,
                    radius = radius,
                    center = center,
                    style = Stroke(width = 2.dp.toPx())
                )
            }

            // Today marker: a clear plum ring on today's day when nothing else fills the cell.
            if (isToday && !pregnant && !loggedPeriod && !status.isPredictedPeriod && !status.isFertile) {
                drawCircle(
                    color = WillowColors.Plum,
                    radius = radius,
                    center = center,
                    style = Stroke(width = 1.6.dp.toPx())
                )
            }

            if (spotting && !loggedPeriod && !pregnant) {
                drawCircle(
                    color = WillowColors.Rose,
                    radius = radius,
                    center = center,
                    style = Stroke(
                        width = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 4.dp.toPx()))
                    )
                )
            }

            // Predicted period days are always marked as estimated: a dotted rose outline.
            if (status.isPredictedPeriod && !loggedPeriod) {
                drawCircle(
                    color = WillowColors.Rose,
                    radius = radius,
                    center = center,
                    style = Stroke(
                        width = 1.6.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()), 0f)
                    )
                )
            }

            if (status.isPredictedOvulation && !loggedPeriod) {
                drawCircle(
                    color = WillowColors.Sage,
                    radius = radius,
                    center = center,
                    style = Stroke(width = 2.dp.toPx())
                )
            }

            // Check-in marker: a filled plum dot for a complete day, a hollow plum ring for a
            // partial day, in the top-left corner of the day circle.
            if (log?.hasAnything == true) {
                val checkCenter = Offset(center.x - radius * 0.65f, center.y - radius * 0.65f)
                if (log.completeCheckIn) {
                    drawCircle(color = WillowColors.Plum, radius = 3.dp.toPx(), center = checkCenter)
                } else {
                    drawCircle(
                        color = WillowColors.Plum,
                        radius = 2.4.dp.toPx(),
                        center = checkCenter,
                        style = Stroke(width = 1.4.dp.toPx())
                    )
                }
            }

            // TTC test-plan marker: a small plum dot in the top-right corner of the day circle.
            if (isTestDay) {
                drawCircle(
                    color = WillowColors.Plum,
                    radius = 3.dp.toPx(),
                    center = Offset(
                        center.x + radius * 0.65f,
                        center.y - radius * 0.65f
                    )
                )
            }
        }
        Text(
            text = date.dayOfMonth.toString(),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (isToday || loggedPeriod) FontWeight.Bold else FontWeight.Normal,
            color = when {
                pregnant -> WillowColors.Pregnancy
                loggedPeriod -> if (marks.flow == FlowLevel.LIGHT) WillowColors.Ink else Color.White
                status.isPredictedPeriod -> WillowColors.Rose
                isToday -> WillowColors.Plum
                else -> WillowColors.Ink
            }
        )
        // Small dots for logged symptoms, moods and other details. They show on every month
        // and also on period days, so old history keeps the same marks as the latest month.
        val dots = buildList {
            if (marks.hasSymptoms) add(WillowColors.Amber)
            if (marks.hasMoods) add(WillowColors.Sage)
            if (marks.hasOtherLog) add(WillowColors.Plum)
        }
        if (dots.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 3.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                dots.forEach { dotColor ->
                    Box(
                        modifier = Modifier
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                }
            }
        }
    }
}

private val LightPeriodFill = Color(0xFFF6B8C8)
private val HeavyPeriodFill = Color(0xFFA83258)

private fun periodFill(flow: FlowLevel?): Color = when (flow) {
    FlowLevel.LIGHT -> LightPeriodFill
    FlowLevel.HEAVY -> HeavyPeriodFill
    else -> WillowColors.Rose
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CalendarLegend(modifier: Modifier = Modifier, showFertility: Boolean = true) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Recorded days are solid; estimated days are dashed, in the same palette.
        LegendSwatch(fill = WillowColors.Rose, ring = WillowColors.Rose, dashed = false, label = stringResource(R.string.calendar_legend_recorded))
        LegendSwatch(fill = WillowColors.RoseSoft, ring = WillowColors.Rose, dashed = true, label = stringResource(R.string.calendar_legend_estimated))
        LegendSwatch(fill = WillowColors.Rose, ring = WillowColors.Rose, dashed = false, label = stringResource(R.string.legend_period))
        LegendSwatch(
            fill = LightPeriodFill,
            ring = LightPeriodFill,
            dashed = false,
            label = stringResource(R.string.today_flow_chip, stringResource(R.string.model_flow_light))
        )
        LegendSwatch(
            fill = HeavyPeriodFill,
            ring = HeavyPeriodFill,
            dashed = false,
            label = stringResource(R.string.today_flow_chip, stringResource(R.string.model_flow_heavy))
        )
        LegendSwatch(fill = WillowColors.RoseSoft, ring = WillowColors.Rose, dashed = true, label = stringResource(R.string.legend_predicted))
        if (showFertility) {
            LegendSwatch(fill = WillowColors.SageSoft, ring = WillowColors.SageSoft, dashed = false, label = stringResource(R.string.legend_fertile))
        }
        LegendSwatch(fill = WillowColors.RoseSoft.copy(alpha = 0.45f), ring = WillowColors.RoseSoft, dashed = false, label = stringResource(R.string.legend_range))
        if (showFertility) {
            LegendSwatch(fill = Color.White, ring = WillowColors.Sage, dashed = false, label = stringResource(R.string.legend_ovulation))
        }
        LegendSwatch(fill = WillowColors.PlumSoft, ring = WillowColors.PlumSoft, dashed = false, label = stringResource(R.string.action_today))
        LegendSwatch(fill = WillowColors.PregnancySoft, ring = WillowColors.Pregnancy, dashed = false, label = stringResource(R.string.legend_pregnant))
        LegendSwatch(fill = WillowColors.Amber, ring = WillowColors.Amber, dashed = false, label = stringResource(R.string.log_symptoms))
        LegendSwatch(fill = WillowColors.Sage, ring = WillowColors.Sage, dashed = false, label = stringResource(R.string.log_mood))
    }
}

@Composable
private fun LegendSwatch(fill: Color, ring: Color, dashed: Boolean, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Canvas(modifier = Modifier.size(14.dp)) {
            val radius = size.minDimension / 2 - 1.dp.toPx()
            val center = Offset(size.width / 2, size.height / 2)
            drawCircle(color = fill, radius = radius, center = center)
            drawCircle(
                color = ring,
                radius = radius,
                center = center,
                style = Stroke(
                    width = 1.5.dp.toPx(),
                    pathEffect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 2.dp.toPx()), 0f) else null
                )
            )
        }
        Spacer(modifier = Modifier.width(5.dp))
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = WillowColors.Muted)
    }
}

@Composable
private fun MonthNoteCard(month: YearMonth, logs: Map<LocalDate, DayLog>, prediction: CyclePrediction, showFertility: Boolean = true) {
    // Small summary of how many days in the visible month are predicted period or fertile days.
    // Days already logged as period days are not counted as predicted.
    val statuses = remember(month, prediction) {
        DateMath.monthGrid(month).filterNotNull().map { it to CyclePredictor.statusFor(prediction, it) }
    }
    val periodDays = statuses.count { (date, status) -> status.isPredictedPeriod && logs[date]?.isPeriodDay != true }
    val fertileDays = if (showFertility) statuses.count { it.second.isFertile } else 0

    WillowCard(containerColor = WillowColors.PlumSoft, contentPadding = PaddingValues(16.dp)) {
        SectionLabel(
            text = stringResource(R.string.calendar_this_month),
            color = WillowColors.Plum,
            modifier = Modifier.semantics { heading() }
        )
        Text(
            text = if (!prediction.forecastable) {
                // Honest forecast: no predicted dates for this month. Say why and what will help.
                listOfNotNull(
                    stringResource(R.string.forecast_refused_title),
                    ForecastWording.refusalReason(prediction),
                    ForecastWording.refusalHelp(prediction)
                ).joinToString("\n\n")
            } else if (periodDays > 0 || fertileDays > 0) {
                stringResource(R.string.calendar_month_summary, periodDays, fertileDays, DateMath.formatMonthYear(month))
            } else {
                stringResource(R.string.calendar_month_empty, DateMath.formatMonthYear(month))
            },
            style = MaterialTheme.typography.bodyMedium,
            color = WillowColors.PlumDark,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

@Composable
private fun ComingUpCard(prediction: CyclePrediction, showFertility: Boolean = true) {
    WillowCard {
        SectionLabel(
            text = stringResource(R.string.calendar_coming_up),
            modifier = Modifier.semantics { heading() }
        )
        if (!prediction.forecastable) {
            // Honest forecast: no invented dates. A plain sentence and what will help instead.
            Text(
                text = stringResource(R.string.forecast_refused_title),
                style = MaterialTheme.typography.titleMedium,
                color = WillowColors.Ink,
                modifier = Modifier.padding(top = 2.dp)
            )
            Text(
                text = ForecastWording.refusalReason(prediction).orEmpty(),
                style = MaterialTheme.typography.bodyMedium,
                color = WillowColors.Ink,
                modifier = Modifier.padding(top = 6.dp)
            )
            ForecastWording.refusalHelp(prediction)?.let { help ->
                Text(
                    text = help,
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
            return@WillowCard
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.calendar_next_periods),
                style = MaterialTheme.typography.titleMedium,
                color = WillowColors.Ink,
                modifier = Modifier.weight(1f)
            )
            SectionLabel(
                text = stringResource(R.string.label_estimated),
                color = WillowColors.AmberText
            )
        }
        val cycleLength = prediction.effectiveCycleLength.toLong()
        val periodLength = prediction.effectivePeriodLength.toLong()
        val luteal = ChronoUnit.DAYS.between(prediction.ovulation, prediction.nextPeriodStart)
        val start = prediction.cycleStart
        var shown = 0
        for (k in 1..6) {
            if (shown >= 3) break
            val cycleStart = start.plusDays(cycleLength * k)
            val cycleEnd = cycleStart.plusDays(periodLength - 1)
            val rangeStart = start.plusDays(prediction.cycleLengthEarliest.toLong() * k)
            val rangeEnd = start.plusDays(prediction.cycleLengthLatest.toLong() * k).plusDays(periodLength - 1)
            val ovulation = cycleStart.plusDays(cycleLength - luteal)
            // Never offer a predicted period or fertile window inside pregnant dates.
            val overlapsPregnancy = prediction.pregnantRanges.any { range ->
                !cycleEnd.isBefore(range.start) && (range.end == null || !cycleStart.isAfter(range.end)) ||
                    !rangeEnd.isBefore(range.start) && (range.end == null || !rangeStart.isAfter(range.end)) ||
                    !ovulation.isBefore(range.start) && (range.end == null || !ovulation.isAfter(range.end))
            }
            if (overlapsPregnancy) continue
            shown++
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.size(10.dp).clip(CircleShape).background(WillowColors.Rose)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    // Range first, then the single most likely span, labelled Estimated.
                    Text(
                        text = DateMath.formatRange(rangeStart, rangeEnd),
                        style = MaterialTheme.typography.titleSmall,
                        color = WillowColors.Ink
                    )
                    Text(
                        text = stringResource(
                            R.string.today_most_likely_date,
                            DateMath.formatRange(cycleStart, cycleEnd)
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = WillowColors.Muted
                    )
                    if (showFertility) {
                        Text(
                            text = stringResource(
                                R.string.calendar_estimate_fertility,
                                DateMath.formatRange(rangeStart, rangeEnd),
                                DateMath.formatShort(ovulation)
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = WillowColors.Muted
                        )
                    }
                }
            }
        }
    }
}
