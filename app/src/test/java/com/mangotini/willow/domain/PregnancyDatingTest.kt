package com.mangotini.willow.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class PregnancyDatingTest {

    private val input = LocalDate.of(2026, 1, 1)

    @Test
    fun clinicianEddIsBorrowedAndExact() {
        val dated = PregnancyDatingCalc.date(DatingMethod.CLINICIAN_EDD, input)!!
        assertEquals(input, dated.dueDate)
        assertEquals(DatingAuthority.CLINICIAN, dated.authority)
        assertTrue(dated.borrowed)
        assertFalse(dated.provisional)
        assertFalse(dated.borrowed && dated.provisional)
    }

    @Test
    fun lmpAdds280DaysAndIsProvisional() {
        val dated = PregnancyDatingCalc.date(DatingMethod.LMP, input)!!
        assertEquals(LocalDate.of(2026, 10, 8), dated.dueDate)
        assertEquals(input.plusDays(280), dated.dueDate)
        assertEquals(DatingAuthority.USER, dated.authority)
        assertTrue(dated.provisional)
        assertFalse(dated.borrowed)
    }

    @Test
    fun conceptionAdds266DaysAndIsProvisional() {
        val dated = PregnancyDatingCalc.date(DatingMethod.CONCEPTION, input)!!
        assertEquals(LocalDate.of(2026, 9, 24), dated.dueDate)
        assertEquals(input.plusDays(266), dated.dueDate)
        assertTrue(dated.provisional)
        assertEquals(DatingAuthority.USER, dated.authority)
    }

    @Test
    fun ivfDay3Adds263DaysAndIsProvisional() {
        val dated = PregnancyDatingCalc.date(DatingMethod.IVF_DAY3, input)!!
        assertEquals(LocalDate.of(2026, 9, 21), dated.dueDate)
        assertEquals(input.plusDays(263), dated.dueDate)
        assertTrue(dated.provisional)
        assertEquals(DatingAuthority.ART, dated.authority)
    }

    @Test
    fun ivfDay5Adds261DaysAndIsProvisional() {
        val dated = PregnancyDatingCalc.date(DatingMethod.IVF_DAY5, input)!!
        assertEquals(LocalDate.of(2026, 9, 19), dated.dueDate)
        assertEquals(input.plusDays(261), dated.dueDate)
        assertTrue(dated.provisional)
        assertEquals(DatingAuthority.ART, dated.authority)
    }

    @Test
    fun leapYearDatesAreCalculatedExactly() {
        val leapInput = LocalDate.of(2024, 2, 29)
        assertEquals(leapInput.plusDays(280), PregnancyDatingCalc.date(DatingMethod.LMP, leapInput)!!.dueDate)
        assertEquals(leapInput.plusDays(261), PregnancyDatingCalc.date(DatingMethod.IVF_DAY5, leapInput)!!.dueDate)
    }

    @Test
    fun everyMethodHasLabelRuleAuthorityAndStatus() {
        for (method in DatingMethod.entries) {
            assertTrue(method.label.isNotBlank())
            assertTrue(method.rule.isNotBlank())
            assertTrue(method.authority.label.isNotBlank())
            val dated = PregnancyDatingCalc.date(method, input)!!
            assertTrue(dated.statusLabel.isNotBlank())
            assertEquals(method.isProvisional, dated.provisional)
            assertEquals(method.isBorrowed, dated.borrowed)
            assertTrue(dated.provisional != dated.borrowed)
        }
        assertEquals(DatingMethod.LMP, DatingMethod.fromName("LMP"))
        assertEquals(DatingMethod.LMP, DatingMethod.fromName("nonsense"))
    }

    @Test
    fun implausibleDatesReturnNull() {
        assertNull(PregnancyDatingCalc.date(DatingMethod.LMP, LocalDate.of(1990, 1, 1)))
        assertNull(PregnancyDatingCalc.date(DatingMethod.LMP, LocalDate.of(2100, 12, 31)))
        assertNotNull(PregnancyDatingCalc.date(DatingMethod.CLINICIAN_EDD, LocalDate.of(2026, 12, 31)))
    }

    @Test
    fun daysToGoCountsBothDirections() {
        val due = LocalDate.of(2026, 6, 30)
        assertEquals(0L, PregnancyDatingCalc.daysToGo(due, due))
        assertEquals(10L, PregnancyDatingCalc.daysToGo(due, due.minusDays(10)))
        assertEquals(-3L, PregnancyDatingCalc.daysToGo(due, due.plusDays(3)))
    }

    @Test
    fun weekGuideHasFortyDistinctNonBlankOriginalLines() {
        val all = PregnancyWeeks.all
        assertEquals(40, all.size)
        assertEquals((1..40).toList(), all.map { it.first })
        assertTrue(all.all { it.second.isNotBlank() })
        val lines = all.map { it.second }
        assertEquals(40, lines.toSet().size)
        assertTrue(lines.none { it.contains("Week ") && it.matches(Regex(".*%\\d.*")) })
        assertEquals(lines.first(), PregnancyWeeks.lineFor(1))
        assertEquals(lines.last(), PregnancyWeeks.lineFor(40))
        assertEquals(lines.last(), PregnancyWeeks.lineFor(45))
        assertEquals(lines.first(), PregnancyWeeks.lineFor(0))
    }

    @Test
    fun weekGuideLinesExistInAllTwelveLanguages() {
        val res = java.io.File("src/main/res")
        val locales = listOf("es", "fr", "de", "pt-rBR", "hi", "ar", "in", "zh-rCN", "ja", "ru", "tr", "it")
        for (locale in locales) {
            val file = java.io.File(res, "values-$locale/strings.xml")
            assertTrue("missing $file", file.exists())
            val text = file.readText()
            for (week in 1..40) {
                val match = Regex("name=\"preg_wk_$week\"[^>]*>([^<]+)<").find(text)
                assertNotNull("locale $locale missing week $week", match)
                val line = match!!.groupValues[1].trim()
                assertTrue("locale $locale week $week blank", line.isNotEmpty())
                assertFalse("locale $locale week $week is still English", line.startsWith("Week $week is "))
            }
        }
    }
}
