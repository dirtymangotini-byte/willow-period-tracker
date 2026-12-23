package com.mangotini.willow.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mangotini.willow.R
import com.mangotini.willow.domain.CyclePrediction
import com.mangotini.willow.domain.DateMath
import com.mangotini.willow.ui.theme.WillowColors
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import kotlin.math.cos
import kotlin.math.sin

/** White rounded card with a soft outline. The main building block of every screen. */
@Composable
fun WillowCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = containerColor,
        border = BorderStroke(1.dp, WillowColors.Line),
        content = {
            Column(modifier = Modifier.padding(contentPadding), content = content)
        }
    )
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier, color: Color = WillowColors.Muted) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = color,
        letterSpacing = 1.2.sp,
        modifier = modifier
    )
}

/**
 * Selectable chip. Selected: filled primary (plum) with white bold text and a check mark.
 * Not selected: white with a clear outline. The chip can wrap onto two lines so it stays
 * readable at 200% font scale and in every language.
 */
@Composable
fun ChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        selected = selected,
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        shape = CircleShape,
        color = if (selected) WillowColors.Plum else Color.White,
        contentColor = if (selected) Color.White else WillowColors.Ink,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.5.dp,
            color = if (selected) WillowColors.Plum else WillowColors.Muted
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (selected) {
                Icon(
                    Icons.Rounded.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
            )
        }
    }
}

/**
 * App switch. When on it uses the strong primary colour (plum) with a white thumb. When off
 * it has a visible outline so the state is never pale or unclear.
 */
@Composable
fun WillowSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        enabled = enabled,
        modifier = modifier,
        colors = SwitchDefaults.colors(
            checkedThumbColor = Color.White,
            checkedTrackColor = WillowColors.Plum,
            checkedBorderColor = WillowColors.Plum,
            checkedIconColor = Color.White,
            uncheckedThumbColor = WillowColors.Muted,
            uncheckedTrackColor = Color.White,
            uncheckedBorderColor = WillowColors.Muted,
            uncheckedIconColor = WillowColors.Muted,
            disabledCheckedThumbColor = Color.White,
            disabledCheckedTrackColor = WillowColors.Plum.copy(alpha = 0.45f),
            disabledUncheckedThumbColor = WillowColors.Muted.copy(alpha = 0.5f),
            disabledUncheckedTrackColor = Color.White,
            disabledUncheckedBorderColor = WillowColors.Muted.copy(alpha = 0.5f)
        )
    )
}

/** Small dot in the chosen colour, used by the calendar legend. */
@Composable
fun LegendDot(color: Color, filled: Boolean, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(14.dp)
            .clip(CircleShape)
            .background(if (filled) color else Color.Transparent)
            .border(1.5.dp, color, CircleShape)
    )
}

@Composable
fun LogoMark(modifier: Modifier = Modifier) {
    androidx.compose.foundation.Image(
        painter = painterResource(id = R.drawable.ic_willow_mark),
        contentDescription = stringResource(R.string.app_name),
        modifier = modifier
    )
}

/**
 * Full-width tappable list row with a title, optional subtitle and a trailing chevron. Minimum
 * height is 56dp so the whole row is an easy thumb target.
 */
@Composable
fun WillowRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    titleColor: Color = WillowColors.Ink,
    showChevron: Boolean = true,
    leading: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leading != null) {
            leading()
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = titleColor)
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
        if (showChevron) {
            Icon(
                Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = WillowColors.Muted
            )
        }
    }
}

/** Minus / value / plus control used for cycle lengths and reminder days. */
@Composable
fun Stepper(
    value: String,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    modifier: Modifier = Modifier,
    canDecrease: Boolean = true,
    canIncrease: Boolean = true,
    decreaseDescription: String = stringResource(R.string.cd_decrease),
    increaseDescription: String = stringResource(R.string.cd_increase)
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        IconButton(
            onClick = onDecrease,
            enabled = canDecrease,
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(WillowColors.Sand)
        ) {
            Icon(Icons.Rounded.Remove, contentDescription = decreaseDescription, tint = WillowColors.Plum)
        }
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = WillowColors.Ink,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 12.dp)
        )
        IconButton(
            onClick = onIncrease,
            enabled = canIncrease,
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(WillowColors.Sand)
        ) {
            Icon(Icons.Rounded.Add, contentDescription = increaseDescription, tint = WillowColors.Plum)
        }
    }
}

@Composable
fun MonthHeader(
    month: YearMonth,
    onMonthChange: (YearMonth) -> Unit,
    modifier: Modifier = Modifier,
    canGoNext: Boolean = true
) {
    // In right-to-left languages "previous" points right and "next" points left.
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = DateMath.formatMonthYear(month),
            style = MaterialTheme.typography.titleLarge,
            color = WillowColors.Ink,
            modifier = Modifier.weight(1f).semantics { heading() }
        )
        IconButton(
            onClick = { onMonthChange(month.minusMonths(1)) },
            modifier = Modifier.size(48.dp)
        ) {
            Icon(
                if (rtl) Icons.Rounded.ChevronRight else Icons.Rounded.ChevronLeft,
                contentDescription = stringResource(R.string.cd_previous_month),
                tint = WillowColors.Plum
            )
        }
        IconButton(
            onClick = { onMonthChange(month.plusMonths(1)) },
            enabled = canGoNext,
            modifier = Modifier.size(48.dp)
        ) {
            Icon(
                if (rtl) Icons.Rounded.ChevronLeft else Icons.Rounded.ChevronRight,
                contentDescription = stringResource(R.string.cd_next_month),
                tint = if (canGoNext) WillowColors.Plum else WillowColors.Line
            )
        }
    }
}

/** A simple month calendar where one day can be selected. Used for the last period start date. */
@Composable
fun PickerCalendar(
    month: YearMonth,
    onMonthChange: (YearMonth) -> Unit,
    selected: LocalDate?,
    onSelect: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    maxDate: LocalDate? = null
) {
    val today = LocalDate.now()
    val canGoNext = maxDate == null || month.isBefore(YearMonth.from(maxDate))
    Column(modifier = modifier.fillMaxWidth()) {
        MonthHeader(month = month, onMonthChange = onMonthChange, canGoNext = canGoNext)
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
        DateMath.monthGrid(month).chunked(7).forEach { week ->
            Row(modifier = Modifier.fillMaxWidth()) {
                week.forEach { date ->
                    Box(
                        modifier = Modifier.weight(1f).aspectRatio(1f).padding(3.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (date != null) {
                            val enabled = maxDate == null || !date.isAfter(maxDate)
                            val isSelected = date == selected
                            val isToday = date == today
                            val selectedText = stringResource(R.string.cd_date_selected)
                            val dateLabel = DateMath.formatLong(date)
                            val stateLabel = when {
                                isSelected -> dateLabel + ", " + selectedText
                                isToday -> dateLabel + ", " + stringResource(R.string.calendar_day_status_today)
                                else -> dateLabel
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                                    .background(if (isSelected) WillowColors.Plum else Color.Transparent)
                                    .then(if (isToday && !isSelected) Modifier.border(1.5.dp, WillowColors.Plum, CircleShape) else Modifier)
                                    .semantics {
                                        contentDescription = stateLabel
                                        this.selected = isSelected
                                        stateDescription = if (isSelected) selectedText else ""
                                    }
                                    .clickable(enabled = enabled) { onSelect(date) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = date.dayOfMonth.toString(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
                                    color = when {
                                        isSelected -> Color.White
                                        !enabled -> WillowColors.Muted.copy(alpha = 0.35f)
                                        isToday -> WillowColors.Plum
                                        else -> WillowColors.Ink
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * The hero cycle wheel. Shows the period arc (rose), the fertile window (sage), the ovulation
 * dot and a marker for the current cycle day.
 */
@Composable
fun CycleRing(prediction: CyclePrediction, modifier: Modifier = Modifier, showFertility: Boolean = true) {
    val cycleLength = prediction.effectiveCycleLength.toFloat()
    val periodLength = prediction.effectivePeriodLength.toFloat()
    val fertileStartOffset = ChronoUnit.DAYS.between(prediction.cycleStart, prediction.fertileStart).toFloat()
    val ovulationOffset = ChronoUnit.DAYS.between(prediction.cycleStart, prediction.ovulation).toFloat()

    Box(modifier = modifier.size(250.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 15.dp.toPx()
            val inset = stroke / 2 + 8.dp.toPx()
            val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
            val topLeft = Offset(inset, inset)
            val center = Offset(size.width / 2, size.height / 2)
            val radius = arcSize.width / 2
            fun sweep(days: Float): Float = 360f * days / cycleLength
            fun pointAt(days: Float): Offset {
                val angle = Math.toRadians((-90f + sweep(days)).toDouble())
                return Offset(center.x + radius * cos(angle).toFloat(), center.y + radius * sin(angle).toFloat())
            }

            drawArc(
                color = Color(0xFFF4E6DD),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            drawArc(
                color = WillowColors.Rose,
                startAngle = -90f,
                sweepAngle = sweep(periodLength),
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            if (showFertility) {
                drawArc(
                    color = WillowColors.SageSoft,
                    startAngle = -90f + sweep(fertileStartOffset),
                    sweepAngle = sweep((ovulationOffset - fertileStartOffset + 1f).coerceAtLeast(1f)),
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )

                val ovulationPoint = pointAt(ovulationOffset + 0.5f)
                drawCircle(color = Color.White, radius = stroke * 0.78f, center = ovulationPoint)
                drawCircle(color = WillowColors.Sage, radius = stroke * 0.5f, center = ovulationPoint)
            }

            val markerDay = ((prediction.cycleDay - 1).coerceIn(0, prediction.effectiveCycleLength - 1)) + 0.5f
            val markerPoint = pointAt(markerDay)
            drawCircle(color = Color.White, radius = stroke * 0.62f, center = markerPoint)
            drawCircle(color = WillowColors.Plum, radius = stroke * 0.42f, center = markerPoint)
            drawCircle(color = Color.White, radius = stroke * 0.14f, center = markerPoint)
        }

        val dayText = stringResource(R.string.ring_day, prediction.cycleDay)
        val headline: String
        val subline: String
        when {
            prediction.isLate -> {
                headline = stringResource(R.string.ring_late)
                subline = stringResource(R.string.ring_late_sub, DateMath.formatDays(prediction.lateDays))
            }
            showFertility && prediction.daysUntilOvulation > 1L -> {
                headline = stringResource(R.string.ring_ovulation_in, prediction.daysUntilOvulation.toInt())
                subline = DateMath.formatShort(prediction.ovulation)
            }
            showFertility && prediction.daysUntilOvulation == 1L -> {
                headline = stringResource(R.string.ring_ovulation_tomorrow)
                subline = DateMath.formatShort(prediction.ovulation)
            }
            showFertility && prediction.daysUntilOvulation == 0L -> {
                headline = stringResource(R.string.ring_ovulation_today)
                subline = stringResource(R.string.ring_ovulation_peak)
            }
            prediction.daysUntilNextPeriod == 0L -> {
                headline = stringResource(R.string.ring_period_today)
                subline = stringResource(R.string.ring_period_today_sub)
            }
            else -> {
                headline = stringResource(R.string.ring_period_in, prediction.daysUntilNextPeriod.toInt())
                subline = DateMath.formatShort(prediction.nextPeriodStart)
            }
        }
        val ringDescription = dayText + ", " + headline + ", " + subline
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.semantics { contentDescription = ringDescription }
        ) {
            SectionLabel(text = stringResource(R.string.ring_label), color = WillowColors.Muted)
            Text(
                text = dayText,
                style = MaterialTheme.typography.displayMedium,
                color = WillowColors.Ink
            )
            Text(
                text = headline,
                style = MaterialTheme.typography.titleSmall,
                color = WillowColors.Plum,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 6.dp)
            )
            Text(
                text = subline,
                style = MaterialTheme.typography.bodySmall,
                color = WillowColors.Muted,
                textAlign = TextAlign.Center
            )
        }
    }
}
