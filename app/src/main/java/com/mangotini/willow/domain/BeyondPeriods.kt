package com.mangotini.willow.domain

import com.mangotini.willow.R
import com.mangotini.willow.text.AppStrings
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

/** Status of one pill for one day. */
enum class PillMark { TAKEN, SKIPPED }

/** The user's pill pack: start date and number of pills in one pack. */
data class PillPack(
    val startDate: LocalDate,
    val packSize: Int = 28
) {
    init {
        require(packSize in MIN_SIZE..MAX_SIZE) { "packSize must be in $MIN_SIZE..$MAX_SIZE" }
    }

    /** 0-based index of the pack that contains [date]. Negative before the start date. */
    fun packIndex(date: LocalDate): Int {
        val days = ChronoUnit.DAYS.between(startDate, date)
        if (days < 0) return -1
        return (days / packSize).toInt()
    }

    /** 1-based day number inside its pack for [date], or 0 before the start date. */
    fun dayInPack(date: LocalDate): Int {
        val days = ChronoUnit.DAYS.between(startDate, date)
        if (days < 0) return 0
        return ((days % packSize) + 1).toInt()
    }

    fun packStart(packIndex: Int): LocalDate = startDate.plusDays((packIndex.toLong() * packSize))

    companion object {
        const val MIN_SIZE = 1
        const val MAX_SIZE = 120
    }
}

/** Honest summary of one pack up to [today]. No marks means no data, not 100%. */
data class PillSummary(
    val packIndex: Int,
    val dayInPack: Int,
    val taken: Int,
    val skipped: Int,
    val unmarked: Int,
    val streak: Int,
    val todayMark: PillMark?,
    val hasData: Boolean
)

object PillAdherence {

    /**
     * Counts the marks in the pack that contains [today], up to and including today. Days after
     * today are not counted and never count as missed. The streak is the number of taken days
     * in a row ending today (or yesterday when today is not marked yet).
     */
    fun summarize(pack: PillPack, marks: Map<LocalDate, PillMark>, today: LocalDate): PillSummary {
        if (today.isBefore(pack.startDate)) {
            return PillSummary(0, 0, 0, 0, 0, 0, null, false)
        }
        val packIndex = pack.packIndex(today)
        val packStart = pack.packStart(packIndex)
        val dayInPack = pack.dayInPack(today)
        var taken = 0
        var skipped = 0
        var unmarked = 0
        for (i in 0 until dayInPack) {
            val date = packStart.plusDays(i.toLong())
            when (marks[date]) {
                PillMark.TAKEN -> taken++
                PillMark.SKIPPED -> skipped++
                null -> unmarked++
            }
        }
        // Streak: walk back from today (or yesterday when today is unmarked).
        var cursor = if (marks[today] == PillMark.TAKEN) today else today.minusDays(1)
        var streak = 0
        while (!cursor.isBefore(packStart) && marks[cursor] == PillMark.TAKEN) {
            streak++
            cursor = cursor.minusDays(1)
        }
        return PillSummary(
            packIndex = packIndex,
            dayInPack = dayInPack,
            taken = taken,
            skipped = skipped,
            unmarked = unmarked,
            streak = streak,
            todayMark = marks[today],
            hasData = taken > 0 || skipped > 0
        )
    }
}

/** Contraception and long-acting methods that have a renewal or replacement date. */
enum class ContraceptionKind(private val labelRes: Int) {
    IMPLANT(R.string.kind_implant),
    IUD(R.string.kind_iud),
    INJECTION(R.string.kind_injection),
    PATCH(R.string.kind_patch),
    RING(R.string.kind_ring);

    val label: String get() = AppStrings.get(labelRes)

    companion object {
        fun fromName(name: String?): ContraceptionKind? = entries.firstOrNull { it.name == name }
    }
}

/** One method the user uses, with dates they entered. Willow never guesses a lifetime. */
data class ContraceptionMethod(
    val id: Long,
    val kind: ContraceptionKind,
    val inUseSince: LocalDate,
    val renewalDue: LocalDate
) {
    val isValid: Boolean get() = !renewalDue.isBefore(inUseSince)

    /** Days until renewal. Negative means overdue. */
    fun daysUntilDue(today: LocalDate): Long = ChronoUnit.DAYS.between(today, renewalDue)

    fun isDueSoon(today: LocalDate): Boolean = daysUntilDue(today) <= DUE_SOON_DAYS

    companion object {
        /** Remind when the renewal date is this many days away or closer. */
        const val DUE_SOON_DAYS = 7L
    }
}

/** Hygiene products with a user-set change interval. */
enum class HygieneProduct(private val labelRes: Int) {
    CUP(R.string.product_cup),
    PAD(R.string.product_pad),
    TAMPON(R.string.product_tampon),
    DISC(R.string.product_disc);

    val label: String get() = AppStrings.get(labelRes)

    companion object {
        fun fromName(name: String?): HygieneProduct? = entries.firstOrNull { it.name == name }
    }
}

/** A hygiene reminder. [lastChangedMillis] is when the user last marked a change. */
data class HygieneReminder(
    val product: HygieneProduct,
    val enabled: Boolean = false,
    val intervalHours: Int = DEFAULT_HOURS,
    val lastChangedMillis: Long? = null
) {
    companion object {
        const val MIN_HOURS = 1
        const val MAX_HOURS = 72
        const val DEFAULT_HOURS = 8

        fun defaults(): List<HygieneReminder> = HygieneProduct.entries.map { HygieneReminder(it) }
    }
}

object HygienePlan {

    const val TAMPON_SOURCE_URL = "https://www.nhs.uk/conditions/toxic-shock-syndrome/"

    fun intervalMillis(hours: Int): Long = hours.coerceIn(HygieneReminder.MIN_HOURS, HygieneReminder.MAX_HOURS) * 3_600_000L

    /** Time of the next reminder, or null when the reminder is off. */
    fun nextDueMillis(reminder: HygieneReminder, nowMillis: Long): Long? {
        if (!reminder.enabled) return null
        val last = reminder.lastChangedMillis ?: return nowMillis
        return last + intervalMillis(reminder.intervalHours)
    }

    /** Next alarm time after a reminder fires: change time plus interval, or one interval from now. */
    fun nextAfterFire(reminder: HygieneReminder, nowMillis: Long): Long {
        val last = reminder.lastChangedMillis ?: nowMillis
        val due = last + intervalMillis(reminder.intervalHours)
        return if (due > nowMillis) due else nowMillis + intervalMillis(reminder.intervalHours)
    }
}

/** True when the tampon safety line must be shown. */
fun HygieneProduct.needsTamponSafety(): Boolean = this == HygieneProduct.TAMPON

/** Formats a millisecond timestamp as a short local date and time for reminder text. */
fun formatReminderTime(millis: Long): String {
    val dateTime = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDateTime()
    val locale = DateMath.activeLocale(Locale.getDefault())
    return dateTime.format(DateTimeFormatter.ofPattern("EEE d MMM, HH:mm", locale))
}
