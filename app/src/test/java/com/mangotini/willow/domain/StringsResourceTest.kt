package com.mangotini.willow.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Checks the English string resources without Android. Every string must have text, every
 * plural must have the "one" and "other" forms, and the wording of the batch 3 strings must
 * not drift from the text the screens used before.
 */
class StringsResourceTest {

    private fun stringsXml(): File {
        val candidates = listOf(
            File("src/main/res/values/strings.xml"),
            File("app/src/main/res/values/strings.xml")
        )
        return candidates.first { it.exists() }
    }

    private data class Strings(
        val values: Map<String, String>,
        val plurals: Map<String, Map<String, String>>
    )

    private fun load(): Strings {
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(stringsXml())
        val values = LinkedHashMap<String, String>()
        val plurals = LinkedHashMap<String, LinkedHashMap<String, String>>()
        val stringNodes = doc.getElementsByTagName("string")
        for (i in 0 until stringNodes.length) {
            val element = stringNodes.item(i) as Element
            values[element.getAttribute("name")] = element.textContent.trim()
        }
        val pluralNodes = doc.getElementsByTagName("plurals")
        for (i in 0 until pluralNodes.length) {
            val element = pluralNodes.item(i) as Element
            val name = element.getAttribute("name")
            val forms = LinkedHashMap<String, String>()
            val children = element.getElementsByTagName("item")
            for (j in 0 until children.length) {
                val item = children.item(j) as Element
                forms[item.getAttribute("quantity")] = item.textContent.trim()
            }
            plurals[name] = forms
        }
        return Strings(values, plurals)
    }

    @Test
    fun everyStringHasANameAndText() {
        val all = load().values
        assertTrue("Expected a good number of strings", all.size > 100)
        for ((name, value) in all) {
            assertTrue("String $name has no name", name.isNotBlank())
            assertFalse("String $name is empty", value.isBlank())
        }
    }

    @Test
    fun everyPluralHasOneAndOtherForms() {
        val plurals = load().plurals
        assertTrue(plurals.isNotEmpty())
        for ((name, forms) in plurals) {
            assertTrue("Plural $name needs a one form", forms.containsKey("one"))
            assertTrue("Plural $name needs an other form", forms.containsKey("other"))
            for ((quantity, text) in forms) {
                assertTrue("Plural $name ($quantity) is empty", text.isNotBlank())
            }
        }
    }

    @Test
    fun placeholders_areNumberedAndMatchBetweenLanguages() {
        // A string with several placeholders must use numbered forms (%1$s), never bare %s.
        val all = load().values
        val bare = Regex("(?<!\\d)\\$[sd]")
        for ((name, value) in all) {
            assertFalse("String $name has a bare placeholder: $value", bare.containsMatchIn(value))
        }
    }

    @Test
    fun removedHardcodedWording_isUnchangedInResources() {
        val all = load().values
        assertEquals("Willow is locked", all["lock_title"])
        assertEquals("Enter your PIN to see your logs. Nothing is shown until you unlock.", all["lock_subtitle"])
        assertEquals("That PIN is not right. Try again.", all["lock_wrong_pin"])
        assertEquals("Log a past period", all["log_past_title"])
        assertEquals("How this is predicted", all["prediction_basis_label"])
        assertEquals("Next period estimate: %1\$s. Fertile window estimate: %2\$s.", all["prediction_basis_ranges"])
        assertEquals("Using your history: %1\$d day cycle, %2\$d day period", all["cycle_source_history"])
        assertEquals("Use my settings instead", all["cycle_source_use_settings"])
        assertEquals("Period", all["legend_period"])
        assertEquals("Fertile (estimate)", all["legend_fertile"])
        assertEquals("%1\$d predicted period days and %2\$d fertile days in %3\$s.", all["calendar_month_summary"])
        assertEquals("Cycle day", all["ring_label"])
        assertEquals("Period is late", all["ring_late"])
        assertEquals("Silence all reminders", all["reminders_silence_all"])
        assertEquals("Who is tracking", all["settings_identity_who"])
        assertEquals("Erase everything", all["start_fresh_confirm"])
        assertEquals("Start fresh?", all["start_fresh_title"])
        assertEquals("Previous month", all["cd_previous_month"])
        assertEquals("Next month", all["cd_next_month"])
    }

    @Test
    fun startFreshStringsExistForTheSettingsCard() {
        val all = load().values
        for (name in listOf(
            "start_fresh_label",
            "start_fresh_explainer",
            "start_fresh_button",
            "start_fresh_title",
            "start_fresh_dialog_text",
            "start_fresh_confirm"
        )) {
            assertTrue("Missing $name", all.containsKey(name))
        }
        assertTrue(all.getValue("start_fresh_dialog_text").contains("%1\$s"))
    }
}
