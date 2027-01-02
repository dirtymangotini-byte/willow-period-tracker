package com.mangotini.willow.domain

import com.mangotini.willow.data.ReminderSettings
import com.mangotini.willow.notifications.NotificationText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

/** Tests for reminder presets, snooze range, done/missed history and lock-screen wording. */
class ReminderExtrasTest {

    @Test
    fun quick_presets_switch_on_their_reminder() {
        val base = ReminderSettings()
        val pill = ReminderPresets.apply(base, ReminderPreset.PILL_TAKEN)
        assertTrue(pill.pillTakenEnabled)
        assertEquals(base.pillMinutes + 30, pill.pillTakenMinutes)
        val pack = ReminderPresets.apply(base, ReminderPreset.PACK_CHANGE)
        assertTrue(pack.packChangeEnabled)
        assertTrue(pack.packChangeDays.isNotEmpty())
        val weekly = ReminderPresets.apply(base, ReminderPreset.WEEKLY_CHECK_IN)
        assertTrue(weekly.weeklyCheckInEnabled)
        assertEquals(setOf(java.time.DayOfWeek.SUNDAY), weekly.weeklyCheckInDays)
        // Applying one preset leaves the other new reminders off.
        assertFalse(pill.packChangeEnabled)
        assertFalse(pill.weeklyCheckInEnabled)
    }

    @Test
    fun snooze_offers_five_minutes_to_twenty_four_hours() {
        assertEquals(5, SnoozeDuration.entries.first().minutes)
        assertEquals(1440, SnoozeDuration.entries.last().minutes)
        assertTrue(SnoozeDuration.entries.any { it.minutes == 60 })
        assertTrue(SnoozeDuration.entries.any { it.minutes == 240 })
        SnoozeDuration.entries.forEach { assertTrue(SnoozeRules.valid(it.minutes)) }
        assertFalse(SnoozeRules.valid(4))
        assertFalse(SnoozeRules.valid(1441))
        assertEquals(5, SnoozeDuration.fromMinutes(5)!!.minutes)
        val now = LocalDateTime.of(2026, 12, 20, 10, 0)
        assertEquals(now.plusMinutes(5), SnoozeRules.snoozeUntil(now, SnoozeDuration.MIN_5))
        assertEquals(now.plusHours(24), SnoozeRules.snoozeUntil(now, SnoozeDuration.HOUR_24))
        assertEquals(10_000L + 5 * 60_000L, SnoozeRules.snoozeMillis(10_000L, 5))
        // Out-of-range values are clamped to the allowed range.
        assertEquals(10_000L + 1440 * 60_000L, SnoozeRules.snoozeMillis(10_000L, 99999))
    }

    @Test
    fun done_and_missed_records_are_kept_per_reminder() {
        var records = emptyList<ReminderRecord>()
        records = ReminderHistory.markDone(records, ReminderKind.PILL, 1_000L)
        records = ReminderHistory.markMissed(records, ReminderKind.PILL, 2_000L)
        records = ReminderHistory.markMissed(records, ReminderKind.PILL, 3_000L)
        records = ReminderHistory.markDone(records, ReminderKind.WEEKLY_CHECK_IN, 4_000L)
        assertEquals(1 to 2, ReminderHistory.counts(records, ReminderKind.PILL))
        assertEquals(1 to 0, ReminderHistory.counts(records, ReminderKind.WEEKLY_CHECK_IN))
        assertEquals(0 to 0, ReminderHistory.counts(records, ReminderKind.PERIOD))
    }

    @Test
    fun reminder_history_round_trips_through_text() {
        val records = listOf(
            ReminderRecord(ReminderKind.PILL_TAKEN, 100L, true),
            ReminderRecord(ReminderKind.PACK_CHANGE, 200L, false)
        )
        val decoded = ReminderHistory.decode(ReminderHistory.encode(records))
        assertEquals(records, decoded)
        assertTrue(ReminderHistory.decode(null).isEmpty())
        assertTrue(ReminderHistory.decode("bad:data:x").isEmpty())
    }

    @Test
    fun each_reminder_kind_has_a_label_and_maps_to_a_lock_screen_neutral_template() {
        ReminderKind.entries.forEach { kind ->
            assertTrue(kind.label.isNotBlank())
        }
        val healthTerms = listOf("period", "pill", "pregnan", "fertile", "ovulat", "bleed", "sex", "mood")
        fun assertNeutral(text: String) {
            val lower = text.lowercase()
            healthTerms.forEach { term -> assertFalse("Lock screen text must not name '$term': $text", lower.contains(term)) }
        }
        val full = NotificationStyle.FULL
        listOf(
            NotificationText.pillTaken(full),
            NotificationText.packChange(full),
            NotificationText.weeklyCheckIn(full)
        ).forEach { content ->
            assertFalse(content.showOnLockScreen)
            assertNeutral(content.lockTitle)
            assertNeutral(content.lockText)
        }
        // Even the full-detail reminders publish only generic text on the lock screen.
        listOf(
            NotificationText.pill(full),
            NotificationText.daily(full, logged = false)!!,
            NotificationText.appointment(full, "Today")
        ).forEach { content ->
            assertNeutral(content.lockTitle)
            assertNeutral(content.lockText)
        }
    }
}
