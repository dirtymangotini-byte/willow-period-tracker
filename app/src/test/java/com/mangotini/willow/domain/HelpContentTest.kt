package com.mangotini.willow.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tests for the offline Help content and search. */
class HelpContentTest {

    @Test
    fun entries_areCompleteAndUnique() {
        assertTrue(HelpContent.entries.size >= 10)
        assertEquals(HelpContent.entries.size, HelpContent.entries.map { it.id }.toSet().size)
        for (entry in HelpContent.entries) {
            assertTrue(entry.question.endsWith("?"))
            assertTrue("Short answer: ${entry.id}", entry.answer.length > 60)
            assertTrue(entry.keywords.isNotBlank())
        }
    }

    @Test
    fun entries_coverTheRequestedQuestions() {
        val ids = HelpContent.entries.map { it.id }.toSet()
        for (id in listOf("predictions", "import", "backup", "health-connect", "modes", "stored", "diagnostics", "start-fresh")) {
            assertTrue("Missing help entry $id", id in ids)
        }
    }

    @Test
    fun search_blankReturnsEveryEntry() {
        assertEquals(HelpContent.entries, HelpContent.search(""))
        assertEquals(HelpContent.entries, HelpContent.search("   "))
    }

    @Test
    fun search_isCaseInsensitiveAndMatchesKeywords() {
        val backup = HelpContent.search("BACKUP").map { it.id }
        assertTrue("backup" in backup)
        val hc = HelpContent.search("health connect").map { it.id }
        assertTrue("health-connect" in hc)
        val importIds = HelpContent.search("import").map { it.id }
        assertTrue("import" in importIds)
    }

    @Test
    fun search_needsEveryWord_andReturnsEmptyForNonsense() {
        assertTrue(HelpContent.search("pill reminder").any { it.id == "reminders" })
        assertTrue(HelpContent.search("zzzzqqq").isEmpty())
        assertTrue(HelpContent.search("backup zzzzqqq").isEmpty())
    }

    @Test
    fun storageStatement_saysNothingLeavesThePhone() {
        val text = HelpContent.STORAGE_STATEMENT
        assertTrue(text.contains("Nothing is uploaded, sold or shared"))
        assertTrue(text.contains("no Willow server"))
        assertTrue(text.contains("Health Connect"))
    }

    @Test
    fun startFreshWord_isUpperCaseErase() {
        assertEquals("ERASE", HelpContent.START_FRESH_WORD)
        assertFalse(HelpContent.START_FRESH_WORD.isBlank())
    }
}
