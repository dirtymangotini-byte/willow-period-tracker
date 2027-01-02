package com.mangotini.willow.domain

import com.mangotini.willow.R
import com.mangotini.willow.data.ReminderSettings
import com.mangotini.willow.text.AppStrings
import java.time.LocalDateTime

/** Reminder kinds that keep a done or missed record. */
enum class ReminderKind {
    DAILY_LOG, PERIOD, PILL, PILL_TAKEN, PACK_CHANGE, WEEKLY_CHECK_IN, APPOINTMENT, BACKUP;

    val label: String
        get() = AppStrings.get(
            when (this) {
                DAILY_LOG -> R.string.rem_kind_daily
                PERIOD -> R.string.rem_kind_period
                PILL -> R.string.rem_kind_pill
                PILL_TAKEN -> R.string.rem_kind_pill_taken
                PACK_CHANGE -> R.string.rem_kind_pack_change
                WEEKLY_CHECK_IN -> R.string.rem_kind_weekly
                APPOINTMENT -> R.string.rem_kind_appointment
                BACKUP -> R.string.rem_kind_backup
            }
        )

    companion object {
        fun fromName(name: String?): ReminderKind? = entries.firstOrNull { it.name == name }
    }
}

/** Snooze lengths offered on every reminder: 5 minutes up to 24 hours. */
enum class SnoozeDuration(val minutes: Int) {
    MIN_5(5), MIN_15(15), MIN_30(30), HOUR_1(60), HOUR_4(240), HOUR_24(1440);

    val label: String
        get() = AppStrings.get(
            when (this) {
                MIN_5 -> R.string.snooze_5m
                MIN_15 -> R.string.snooze_15m
                MIN_30 -> R.string.snooze_30m
                HOUR_1 -> R.string.snooze_1h
                HOUR_4 -> R.string.snooze_4h
                HOUR_24 -> R.string.snooze_24h
            }
        )

    companion object {
        fun fromMinutes(minutes: Int): SnoozeDuration? = entries.firstOrNull { it.minutes == minutes }
    }
}

/** True when the snooze length is inside the supported range of 5 minutes to 24 hours. */
object SnoozeRules {
    const val MIN_MINUTES = 5
    const val MAX_MINUTES = 24 * 60

    fun valid(minutes: Int): Boolean = minutes in MIN_MINUTES..MAX_MINUTES

    fun snoozeUntil(now: LocalDateTime, duration: SnoozeDuration): LocalDateTime =
        now.plusMinutes(duration.minutes.toLong())

    fun snoozeMillis(nowMillis: Long, minutes: Int): Long =
        nowMillis + minutes.coerceIn(MIN_MINUTES, MAX_MINUTES) * 60_000L
}

/** One done or missed record for a reminder. */
data class ReminderRecord(
    val kind: ReminderKind,
    val atMillis: Long,
    val done: Boolean
)

/** Stores done and missed records per reminder. The newest record is kept in memory/DataStore. */
object ReminderHistory {
    private const val SEP = "\u001F"
    private const val MAX_RECORDS = 200

    fun record(records: List<ReminderRecord>, kind: ReminderKind, atMillis: Long, done: Boolean): List<ReminderRecord> {
        val stamp = atMillis.coerceAtLeast(0L)
        val filtered = records.filterNot { it.kind == kind && it.atMillis == stamp }
        return (filtered + ReminderRecord(kind, stamp, done)).sortedBy { it.atMillis }.takeLast(MAX_RECORDS)
    }

    fun markDone(records: List<ReminderRecord>, kind: ReminderKind, atMillis: Long): List<ReminderRecord> {
        val stamp = atMillis.coerceAtLeast(0L)
        // An alert has one outcome: prefer to flip the most recent missed record for this
        // kind to done instead of adding a separate done record. Fall back to the exact
        // timestamp, then to a new done record when there is nothing to replace.
        val exactIndex = records.indexOfLast { it.kind == kind && it.atMillis == stamp }
        if (exactIndex >= 0) {
            val updated = records.toMutableList()
            updated[exactIndex] = updated[exactIndex].copy(done = true)
            return updated.sortedBy { it.atMillis }.takeLast(MAX_RECORDS)
        }
        val missedIndex = records.indexOfLast { it.kind == kind && !it.done }
        if (missedIndex >= 0) {
            val updated = records.toMutableList()
            updated[missedIndex] = updated[missedIndex].copy(done = true)
            return updated.sortedBy { it.atMillis }.takeLast(MAX_RECORDS)
        }
        val filtered = records.filterNot { it.kind == kind && it.atMillis == stamp }
        return (filtered + ReminderRecord(kind, stamp, true)).sortedBy { it.atMillis }.takeLast(MAX_RECORDS)
    }

    fun markMissed(records: List<ReminderRecord>, kind: ReminderKind, atMillis: Long): List<ReminderRecord> {
        val stamp = atMillis.coerceAtLeast(0L)
        // Never overwrite an already-recorded done outcome for the same alert.
        if (records.any { it.kind == kind && it.atMillis == stamp && it.done }) return records
        val filtered = records.filterNot { it.kind == kind && it.atMillis == stamp }
        return (filtered + ReminderRecord(kind, stamp, false)).sortedBy { it.atMillis }.takeLast(MAX_RECORDS)
    }

    fun counts(records: List<ReminderRecord>, kind: ReminderKind): Pair<Int, Int> {
        val forKind = records.filter { it.kind == kind }
        return forKind.count { it.done } to forKind.count { !it.done }
    }

    fun encode(records: List<ReminderRecord>): String =
        records.takeLast(MAX_RECORDS).joinToString(SEP) { "${it.kind.name}:${it.atMillis}:${if (it.done) "1" else "0"}" }

    fun decode(text: String?): List<ReminderRecord> {
        if (text.isNullOrEmpty()) return emptyList()
        return text.split(SEP).mapNotNull { part ->
            val pieces = part.split(":")
            if (pieces.size != 3) return@mapNotNull null
            val kind = ReminderKind.fromName(pieces[0]) ?: return@mapNotNull null
            val at = pieces[1].toLongOrNull() ?: return@mapNotNull null
            ReminderRecord(kind, at, pieces[2] == "1")
        }
    }
}

/** One-tap presets for the common reminder setups. */
enum class ReminderPreset {
    PILL_TAKEN, PACK_CHANGE, WEEKLY_CHECK_IN;

    val label: String
        get() = AppStrings.get(
            when (this) {
                PILL_TAKEN -> R.string.preset_pill_taken
                PACK_CHANGE -> R.string.preset_pack_change
                WEEKLY_CHECK_IN -> R.string.preset_weekly
            }
        )
}

object ReminderPresets {
    /** Returns settings with the chosen reminder switched on and a sensible schedule. */
    fun apply(settings: ReminderSettings, preset: ReminderPreset): ReminderSettings = when (preset) {
        ReminderPreset.PILL_TAKEN -> settings.copy(
            pillTakenEnabled = true,
            pillTakenMinutes = settings.pillMinutes + 30,
            pillTakenDays = settings.pillDays
        )
        ReminderPreset.PACK_CHANGE -> settings.copy(
            packChangeEnabled = true,
            packChangeMinutes = settings.pillMinutes,
            packChangeDays = setOf(java.time.DayOfWeek.SUNDAY)
        )
        ReminderPreset.WEEKLY_CHECK_IN -> settings.copy(
            weeklyCheckInEnabled = true,
            weeklyCheckInMinutes = 19 * 60,
            weeklyCheckInDays = setOf(java.time.DayOfWeek.SUNDAY)
        )
    }
}
