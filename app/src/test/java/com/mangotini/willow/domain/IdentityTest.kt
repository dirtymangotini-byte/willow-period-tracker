package com.mangotini.willow.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tests for pronouns, "who is tracking" wording and the hide-gendered-words option. */
class IdentityTest {

    @Test
    fun pronouns_roundTripAndFallBackToNeutral() {
        for (p in Pronouns.entries) {
            assertEquals(p, Pronouns.fromName(p.name))
            assertTrue(p.label.isNotBlank())
            assertTrue(p.sample.isNotBlank())
        }
        assertEquals(Pronouns.NEUTRAL, Pronouns.fromName(null))
        assertEquals(Pronouns.NEUTRAL, Pronouns.fromName("NOT_A_PRONOUN"))
    }

    @Test
    fun rewrite_theyThemChangesWholeWordsOnly() {
        assertEquals(
            "They logged their period. The other day was theirs.",
            Identity.rewrite("She logged her period. The other day was hers.", Pronouns.THEY_THEM)
        )
        assertEquals(
            "He checked himself.",
            Identity.rewrite("She checked herself.", Pronouns.HE_HIM)
        )
        // "her" after a verb is an object: "saw her" becomes "saw them".
        assertEquals("I saw them yesterday.", Identity.rewrite("I saw her yesterday.", Pronouns.THEY_THEM))
    }

    @Test
    fun rewrite_keepsCapitalLetters() {
        assertEquals("They logged it.", Identity.rewrite("She logged it.", Pronouns.THEY_THEM))
        assertEquals("Then they left.", Identity.rewrite("Then she left.", Pronouns.THEY_THEM))
    }

    @Test
    fun neutral_styleLeavesPlainYouTextAlone() {
        assertEquals("You logged your period today.", Identity.rewrite("You logged your period today.", Pronouns.NEUTRAL))
        assertEquals("A woman's cycle.", Identity.rewrite("A woman's cycle.", Pronouns.NEUTRAL, hideGendered = false))
    }

    @Test
    fun hideGenderedWords_usesPersonAndPeople() {
        assertEquals(
            "A person's cycle and people's health.",
            Identity.rewrite("A woman's cycle and women's health.", Pronouns.NEUTRAL, hideGendered = true)
        )
        assertEquals(
            "Every person can track their cycle.",
            Identity.rewrite("Every female can track her cycle.", Pronouns.THEY_THEM, hideGendered = true)
        )
    }

    @Test
    fun containsGenderedWord_spotsOnlyWholeWords() {
        assertTrue(Identity.containsGenderedWord("A woman's cycle"))
        assertTrue(Identity.containsGenderedWord("she logged it"))
        assertFalse(Identity.containsGenderedWord("the other day"))
        assertFalse(Identity.containsGenderedWord("herbal tea"))
        assertFalse(Identity.containsGenderedWord("You logged your cycle"))
    }

    @Test
    fun trackingFor_hasAllFourOptionsAndSoberNotes() {
        assertEquals(4, TrackingFor.entries.size)
        for (t in TrackingFor.entries) {
            assertEquals(t, TrackingFor.fromName(t.name))
            assertTrue(t.label.isNotBlank())
            assertTrue(t.description.isNotBlank())
        }
        assertEquals("", TrackingFor.MYSELF.todayNote)
        assertTrue(TrackingFor.PARTNER.todayNote.contains("someone else"))
        assertTrue(TrackingFor.AFTER_HORMONES.todayNote.contains("Hormones"))
        assertTrue(TrackingFor.AFTER_SURGERY_OR_MENOPAUSE.todayNote.isNotBlank())
        assertEquals(TrackingFor.MYSELF, TrackingFor.fromName("UNKNOWN"))
    }
}
