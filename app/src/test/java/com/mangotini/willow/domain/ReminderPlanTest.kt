package com.mangotini.willow.domain

import com.mangotini.willow.data.ReminderSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDateTime

/** Tests for quiet hours, days of the week, next trigger time and the reminder list. */
class ReminderPlanTest {

    private val quietStart = 22 * 60
    private val quietEnd = 7 * 60

    @Test
    fun isQuiet_handlesWindowsThatCrossMidnight() {
        assertTrue(ReminderPlan.isQuiet(23 * 60, quietStart, quietEnd))
        assertTrue(ReminderPlan.isQuiet(2 * 60, quietStart, quietEnd))
        assertTrue(ReminderPlan.isQuiet(6 * 60 + 59, quietStart, quietEnd))
        assertFalse(ReminderPlan.isQuiet(7 * 60, quietStart, quietEnd))
        assertFalse(ReminderPlan.isQuiet(21 * 60 + 59, quietStart, quietEnd))
        assertFalse(ReminderPlan.isQuiet(12 * 60, 9 * 60, 9 * 60))
        assertTrue(ReminderPlan.isQuiet(10 * 60, 9 * 60, 12 * 60))
    }

    @Test
    fun nextTrigger_laterToday_whenTimeIsStillAhead() {
        val after = LocalDateTime.of(2026, 12, 23, 19, 0)
        val next = ReminderPlan.nextTrigger(after, 20 * 60, ReminderPlan.ALL_DAYS, quietStart, quietEnd, quietEnabled = true)
        assertEquals(LocalDateTime.of(2026, 12, 23, 20, 0), next)
    }

    @Test
    fun nextTrigger_rollsToTomorrow_whenTimeHasPassedOrIsEqual() {
        val next = ReminderPlan.nextTrigger(
            LocalDateTime.of(2026, 12, 23, 20, 0), 20 * 60, ReminderPlan.ALL_DAYS, quietStart, quietEnd, quietEnabled = true
        )
        assertEquals(LocalDateTime.of(2026, 12, 24, 20, 0), next)
    }

    @Test
    fun nextTrigger_movesOutOfQuietHours_toTheMorning() {
        // 23:00 sits inside 22:00-07:00, so it moves to 07:00 the next morning.
        val next = ReminderPlan.nextTrigger(
            LocalDateTime.of(2026, 12, 23, 19, 0), 23 * 60, ReminderPlan.ALL_DAYS, quietStart, quietEnd, quietEnabled = true
        )
        assertEquals(LocalDateTime.of(2026, 12, 24, 7, 0), next)
    }

    @Test
    fun nextTrigger_quietHoursOff_keepsTheLateTime() {
        val next = ReminderPlan.nextTrigger(
            LocalDateTime.of(2026, 12, 23, 19, 0), 23 * 60, ReminderPlan.ALL_DAYS, quietStart, quietEnd, quietEnabled = false
        )
        assertEquals(LocalDateTime.of(2026, 12, 23, 23, 0), next)
    }

    @Test
    fun nextTrigger_respectsChosenDaysOfWeek() {
        // 23 Dec 2026 is a Wednesday. Only Mondays are allowed, so the next one is 28 Dec.
        val after = LocalDateTime.of(2026, 12, 23, 19, 0)
        val next = ReminderPlan.nextTrigger(after, 20 * 60, setOf(DayOfWeek.MONDAY), quietStart, quietEnd, quietEnabled = true)
        assertEquals(LocalDateTime.of(2026, 12, 28, 20, 0), next)
        assertEquals(DayOfWeek.MONDAY, next!!.dayOfWeek)
    }

    @Test
    fun nextTrigger_noDaysChosen_givesNull() {
        val after = LocalDateTime.of(2026, 12, 23, 19, 0)
        assertNull(ReminderPlan.nextTrigger(after, 20 * 60, emptySet(), quietStart, quietEnd, quietEnabled = true))
    }

    @Test
    fun effectiveMinutes_showsTheQuietShift() {
        assertEquals(7 * 60, ReminderPlan.effectiveMinutes(23 * 60, quietStart, quietEnd, quietEnabled = true))
        assertEquals(23 * 60, ReminderPlan.effectiveMinutes(23 * 60, quietStart, quietEnd, quietEnabled = false))
        assertEquals(20 * 60, ReminderPlan.effectiveMinutes(20 * 60, quietStart, quietEnd, quietEnabled = true))
    }

    @Test
    fun describe_listsEveryReminderThatIsOn() {
        assertEquals(listOf("No reminders are on."), ReminderPlan.describe(ReminderSettings()))

        val settings = ReminderSettings(
            periodEnabled = true,
            periodDaysBefore = 2,
            dailyLogEnabled = true,
            dailyLogMinutes = 20 * 60,
            pillEnabled = true,
            pillMinutes = 21 * 60,
            pillDays = ReminderPlan.WEEKDAYS,
            appointmentEnabled = true,
            appointmentMinutes = 9 * 60,
            appointmentDays = ReminderPlan.WEEKEND,
            backupEnabled = true,
            backupMinutes = 10 * 60,
            backupDays = ReminderPlan.WEEKEND
        )
        val lines = ReminderPlan.describe(settings, LocalDateTime.of(2026, 12, 23, 19, 0))
        assertTrue(lines.any { it.startsWith("Period expected: 2 days before") })
        assertTrue(lines.any { it.startsWith("Daily log nudge: 20:00, every day") && it.contains("skipped when you already logged") })
        assertTrue(lines.any { it.startsWith("Pill or contraception:") && it.contains("weekdays") })
        assertTrue(lines.any { it.startsWith("Appointment:") && it.contains("weekends") && it.contains("next Sat 26 Dec") })
        assertTrue(lines.any { it.startsWith("Backup reminder:") })
        assertTrue(lines.any { it.startsWith("Quiet hours: 22:00 to 07:00") })
    }

    @Test
    fun describe_silencedAllSaysNothingWillRing() {
        val lines = ReminderPlan.describe(ReminderSettings(pillEnabled = true, silencedAll = true))
        assertEquals(1, lines.size)
        assertTrue(lines[0].contains("silenced"))
    }

    @Test
    fun describe_quietShiftIsReflectedInTheListedTime() {
        val lines = ReminderPlan.describe(ReminderSettings(pillEnabled = true, pillMinutes = 23 * 60))
        assertTrue(lines.any { it.startsWith("Pill or contraception: 07:00, every day") })
    }

    @Test
    fun shouldShowDaily_canSkipWhenAlreadyLogged() {
        assertFalse(ReminderPlan.shouldShowDaily(ReminderSettings(), loggedToday = false))
        val on = ReminderSettings(dailyLogEnabled = true)
        assertTrue(ReminderPlan.shouldShowDaily(on, loggedToday = false))
        assertFalse(ReminderPlan.shouldShowDaily(on, loggedToday = true))
        assertTrue(ReminderPlan.shouldShowDaily(on.copy(skipDailyWhenLogged = false), loggedToday = true))
        assertFalse(ReminderPlan.shouldShowDaily(on.copy(silencedAll = true), loggedToday = false))
    }

    @Test
    fun shouldShowPillAppointmentBackup_followTheSwitchAndSilence() {
        assertFalse(ReminderPlan.shouldShowPill(ReminderSettings()))
        assertTrue(ReminderPlan.shouldShowPill(ReminderSettings(pillEnabled = true)))
        assertFalse(ReminderPlan.shouldShowPill(ReminderSettings(pillEnabled = true, silencedAll = true)))

        assertFalse(ReminderPlan.shouldShowAppointment(ReminderSettings(appointmentEnabled = true), appointmentWithinDays = false))
        assertTrue(ReminderPlan.shouldShowAppointment(ReminderSettings(appointmentEnabled = true), appointmentWithinDays = true))

        assertFalse(ReminderPlan.shouldShowBackup(ReminderSettings(backupEnabled = true), autoBackupEnabled = false, dueForBackup = true))
        assertFalse(ReminderPlan.shouldShowBackup(ReminderSettings(backupEnabled = true), autoBackupEnabled = true, dueForBackup = false))
        assertTrue(ReminderPlan.shouldShowBackup(ReminderSettings(backupEnabled = true), autoBackupEnabled = true, dueForBackup = true))
    }
}
