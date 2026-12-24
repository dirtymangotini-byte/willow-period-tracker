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
    fun neutralWording_removesPeriodFertileAndHealthWordsFromEveryNotification() {
        val all = listOf(
            NotificationText.period(NotificationStyle.FULL, "tomorrow", "Thu 24 Dec 2026", neutral = true),
            NotificationText.daily(NotificationStyle.FULL, logged = false, neutral = true)!!,
            NotificationText.pill(NotificationStyle.FULL, neutral = true),
            NotificationText.appointment(NotificationStyle.FULL, "today", neutral = true),
            NotificationText.backup(NotificationStyle.FULL, neutral = true),
            NotificationText.contraceptionRenewal(NotificationStyle.FULL, "IUD or coil", "in 6 days", "29 Dec 2026", neutral = true),
            NotificationText.hygiene(NotificationStyle.FULL, "Pad", tampon = false, neutral = true)
        )
        for (content in all) {
            assertEquals("Willow reminder", content.title)
            assertEquals("Open Willow to see your reminder.", content.text)
            assertFalse(content.showOnLockScreen)
            for (word in listOf("period", "fertile", "ovulation", "IUD", "Pad", "24 Dec")) {
                assertFalse("Neutral wording must not include '$word'", content.title.contains(word, ignoreCase = true))
                assertFalse("Neutral wording must not include '$word'", content.text.contains(word, ignoreCase = true))
            }
        }
        // Tampon reminders keep the safety line and source link, but no period or fertile words.
        val tampon = NotificationText.hygiene(NotificationStyle.FULL, "Tampon", tampon = true, neutral = true)
        assertEquals("Willow reminder", tampon.title)
        assertFalse(tampon.showOnLockScreen)
        assertTrue(tampon.text.contains("toxic shock syndrome", ignoreCase = true))
        assertFalse(tampon.text.contains("period", ignoreCase = true))
        assertFalse(tampon.text.contains("fertile", ignoreCase = true))
        assertEquals("https://www.nhs.uk/conditions/toxic-shock-syndrome/", tampon.linkUrl)
    }

    @Test
    fun hideOnLockScreen_keepsFullTextButKeepsItOffTheLockScreen() {
        val content = NotificationText.period(
            NotificationStyle.FULL, "tomorrow", "Thu 24 Dec 2026", hideOnLockScreen = true
        )
        assertFalse(content.showOnLockScreen)
        assertTrue(content.title.contains("period", ignoreCase = true))
        val pill = NotificationText.pill(NotificationStyle.FULL, hideOnLockScreen = true)
        assertFalse(pill.showOnLockScreen)
    }

    @Test
    fun hygieneReminder_tamponAlwaysCarriesSafetyLineAndSourceLink() {
        val safety = "toxic shock syndrome"
        val link = "https://www.nhs.uk/conditions/toxic-shock-syndrome/"
        for (style in NotificationStyle.entries) {
            val tampon = NotificationText.hygiene(style, "Tampon", tampon = true)
            assertTrue("Tampon safety line missing for $style", tampon.text.contains(safety, ignoreCase = true))
            assertTrue("Tampon safety line must say to follow the product instructions", tampon.text.contains("instructions", ignoreCase = true))
            assertEquals("Tampon source link missing for $style", link, tampon.linkUrl)
            assertTrue(tampon.linkLabel.orEmpty().isNotBlank())
        }
        // A non-tampon reminder has no toxic shock line and no link.
        val pad = NotificationText.hygiene(NotificationStyle.FULL, "Pad", tampon = false)
        assertFalse(pad.text.contains(safety, ignoreCase = true))
        assertNull(pad.linkUrl)
    }

    @Test
    fun renewalAndHygieneText_neverClaimEffectiveness() {
        val renewal = NotificationText.contraceptionRenewal(NotificationStyle.FULL, "Implant", "in 6 days", "29 Dec 2026")
        assertTrue(renewal.title.contains("Implant"))
        assertTrue(renewal.text.contains("29 Dec 2026"))
        assertFalse(renewal.text.contains("protect", ignoreCase = true))
        assertFalse(renewal.text.contains("effective", ignoreCase = true))
        val hygiene = NotificationText.hygiene(NotificationStyle.FULL, "Cup", tampon = false)
        assertTrue(hygiene.title.contains("Cup"))
        assertFalse(hygiene.text.contains("safe", ignoreCase = true))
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
