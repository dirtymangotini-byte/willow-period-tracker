package com.mangotini.willow.domain

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.util.Locale

/** Tests that date, time and number text follows the phone's locale. */
class DateMathLocaleTest {

    private lateinit var saved: Locale

    @Before
    fun saveLocale() {
        saved = Locale.getDefault()
    }

    @After
    fun restoreLocale() {
        Locale.setDefault(saved)
    }

    private val boxingDay = LocalDate.of(2026, 12, 26)

    @Test
    fun ukEnglish_keepsTheExistingWording() {
        assertEquals("Sat 26 Dec", DateMath.formatShort(boxingDay, Locale.UK))
        assertEquals("26 Dec", DateMath.formatDayMonth(boxingDay, Locale.UK))
        assertEquals("26 December 2026", DateMath.formatFull(boxingDay, Locale.UK))
        assertEquals("20:00", DateMath.formatTime(20 * 60, Locale.UK))
        assertEquals("7.5", DateMath.formatOneDecimal(7.5, Locale.UK))
    }

    @Test
    fun frenchLocale_usesFrenchMonthNames() {
        val short = DateMath.formatShort(boxingDay, Locale.FRANCE)
        assertTrue(short, short.contains("déc"))
        assertFalse(short, short.contains("Dec"))
        assertTrue(DateMath.formatDayMonth(boxingDay, Locale.FRANCE).contains("déc"))
    }

    @Test
    fun frenchLocale_usesACommaForDecimals() {
        assertEquals("7,5", DateMath.formatOneDecimal(7.5, Locale.FRANCE))
        assertEquals("20:05", DateMath.formatTime(20 * 60 + 5, Locale.FRANCE))
    }

    @Test
    fun defaultLocale_isUsedWhenNoLocaleIsPassed() {
        Locale.setDefault(Locale.FRANCE)
        assertTrue("Default locale should drive dates", DateMath.formatDayMonth(boxingDay).contains("déc"))
        assertEquals("7,5", DateMath.formatOneDecimal(7.5))
    }

    @Test
    fun rootLocale_fallsBackToUkEnglish() {
        assertEquals(Locale.UK, DateMath.activeLocale(Locale.ROOT))
        assertEquals("26 Dec", DateMath.formatDayMonth(boxingDay, Locale.ROOT))
        assertEquals("7.5", DateMath.formatOneDecimal(7.5, Locale.ROOT))
    }

    @Test
    fun weekdayInitials_followTheLocale() {
        Locale.setDefault(Locale.FRANCE)
        // French narrow weekday names start with L (lundi) for Monday.
        assertEquals("L", DateMath.weekdayInitials.first())
        Locale.setDefault(Locale.UK)
        assertEquals("M", DateMath.weekdayInitials.first())
        assertEquals("Sunday", DateMath.formatWeekdayFull(java.time.DayOfWeek.SUNDAY, Locale.UK))
    }
}
