package com.mangotini.willow.notifications

import com.mangotini.willow.domain.NotificationStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tests for discreet notification text. */
class NotificationTextTest {

    @Test
    fun hiddenStyle_showsNoCycleDetailsAndStaysOffTheLockScreen() {
        val period = NotificationText.period(NotificationStyle.HIDDEN, "tomorrow", "Thu 24 Dec 2026")
        assertEquals("Willow", period.title)
        assertEquals("You have a reminder in Willow.", period.text)
        assertFalse(period.showOnLockScreen)
        assertFalse(period.text.contains("period", ignoreCase = true))
        assertFalse(period.text.contains("24 Dec"))

        val daily = NotificationText.daily(NotificationStyle.HIDDEN, logged = false)!!
        assertEquals("Willow", daily.title)
        assertFalse(daily.showOnLockScreen)
        assertFalse(daily.text.contains("flow", ignoreCase = true))
    }

    @Test
    fun genericStyle_saysWillowReminderWithNoCycleDetails() {
        val period = NotificationText.period(NotificationStyle.GENERIC, "in 2 days", "Sat 26 Dec 2026")
        assertEquals("Willow reminder", period.title)
        assertFalse(period.showOnLockScreen)
        assertFalse(period.text.contains("period", ignoreCase = true))
        assertFalse(period.text.contains("26 Dec"))
    }

    @Test
    fun fullStyle_showsTheDetailsAndSaysItIsAnEstimate() {
        val period = NotificationText.period(NotificationStyle.FULL, "tomorrow", "Thu 24 Dec 2026")
        assertTrue(period.title.contains("period is expected tomorrow"))
        assertTrue(period.text.contains("Thu 24 Dec 2026"))
        assertTrue(period.text.contains("estimate"))
        assertTrue(period.text.contains("not contraception"))
        assertTrue(period.showOnLockScreen)

        val daily = NotificationText.daily(NotificationStyle.FULL, logged = false)!!
        assertTrue(daily.title.contains("How are you today"))
    }

    @Test
    fun dailyReminder_isSkippedWhenTodayIsAlreadyLogged() {
        for (style in NotificationStyle.entries) {
            assertNull(NotificationText.daily(style, logged = true))
        }
    }

    @Test
    fun styleNames_roundTripAndUnknownFallsBackToHidden() {
        for (style in NotificationStyle.entries) {
            assertEquals(style, NotificationStyle.fromName(style.name))
        }
        assertEquals(NotificationStyle.HIDDEN, NotificationStyle.fromName(null))
        assertEquals(NotificationStyle.HIDDEN, NotificationStyle.fromName("SOMETHING_ELSE"))
    }
}
