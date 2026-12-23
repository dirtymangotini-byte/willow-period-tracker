package com.mangotini.willow.domain

import com.mangotini.willow.text.AppLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Checks the translation resources without Android: every locale folder has the same keys as
 * English, no translation is empty, placeholders match, and every plural has the forms that
 * the language needs.
 */
class LocalizationResourceTest {

    /** Locale folder code to the plural quantity forms Android expects for that language. */
    private val locales: Map<String, Set<String>> = linkedMapOf(
        "es" to setOf("one", "many", "other"),
        "fr" to setOf("one", "many", "other"),
        "de" to setOf("one", "other"),
        "pt-rBR" to setOf("one", "many", "other"),
        "hi" to setOf("one", "other"),
        "ar" to setOf("zero", "one", "two", "few", "many", "other"),
        "in" to setOf("other"),
        "zh-rCN" to setOf("other"),
        "ja" to setOf("other"),
        "ru" to setOf("one", "few", "many", "other"),
        "tr" to setOf("one", "other"),
        "it" to setOf("one", "many", "other")
    )

    private val allQuantities = setOf("zero", "one", "two", "few", "many", "other")

    private data class Strings(
        val values: Map<String, String>,
        val plurals: Map<String, Map<String, String>>
    )

    private fun resDir(): File {
        val candidates = listOf(File("src/main/res"), File("app/src/main/res"))
        return candidates.first { File(it, "values/strings.xml").exists() }
    }

    private fun load(folder: String): Strings {
        val dir = File(resDir(), folder)
        assertTrue("Missing resource folder $folder", dir.isDirectory)
        val values = LinkedHashMap<String, String>()
        val plurals = LinkedHashMap<String, LinkedHashMap<String, String>>()
        val builder = DocumentBuilderFactory.newInstance().newDocumentBuilder()
        val files = dir.listFiles { file -> file.isFile && file.name.endsWith(".xml") }?.sortedBy { it.name }.orEmpty()
        assertTrue("No XML files in $folder", files.isNotEmpty())
        for (file in files) {
            val doc = builder.parse(file)
            val rootChildren = doc.documentElement.childNodes
            for (i in 0 until rootChildren.length) {
                val node = rootChildren.item(i) as? Element ?: continue
                when (node.tagName) {
                    "string" -> {
                        val name = node.getAttribute("name")
                        assertFalse("String $name appears twice in $folder", values.containsKey(name))
                        values[name] = node.textContent.trim()
                    }
                    "plurals" -> {
                        val name = node.getAttribute("name")
                        assertFalse("Plural $name appears twice in $folder", plurals.containsKey(name))
                        val forms = LinkedHashMap<String, String>()
                        val items = node.getElementsByTagName("item")
                        for (j in 0 until items.length) {
                            val item = items.item(j) as Element
                            forms[item.getAttribute("quantity")] = item.textContent.trim()
                        }
                        plurals[name] = forms
                    }
                }
            }
        }
        return Strings(values, plurals)
    }

    private fun placeholders(text: String): Set<String> =
        Regex("%(\\d+)\\$[sd]").findAll(text).map { it.value }.toSet()

    private fun hasBarePlaceholder(text: String): Boolean = Regex("%[sd]").containsMatchIn(text)

    private fun hasStrayPercent(text: String): Boolean = Regex("%(?!\\d+\\$[sd]|%)").containsMatchIn(text)

    @Test
    fun englishIsTheUsableSourceWithPlurals() {
        val english = load("values")
        assertTrue("Expected a large English string set", english.values.size > 1000)
        assertTrue("Expected English plurals", english.plurals.size >= 40)
        for ((name, value) in english.values) {
            assertTrue("String $name is empty", value.isNotBlank())
        }
    }

    @Test
    fun everyLocaleFolderHasTheSameStringKeysAsEnglish() {
        val english = load("values").values.keys
        for (locale in locales.keys) {
            val translated = load("values-$locale").values.keys
            assertEquals("Missing English keys in $locale", emptySet<String>(), english - translated)
            assertEquals("Extra keys in $locale", emptySet<String>(), translated - english)
        }
    }

    @Test
    fun noTranslationIsEmpty() {
        for (locale in locales.keys) {
            val strings = load("values-$locale")
            for ((name, value) in strings.values) {
                assertTrue("Empty string $name in $locale", value.isNotBlank())
            }
            for ((name, forms) in strings.plurals) {
                assertTrue("Plural $name has no forms in $locale", forms.isNotEmpty())
                for ((quantity, text) in forms) {
                    assertTrue("Empty plural $name ($quantity) in $locale", text.isNotBlank())
                }
            }
        }
    }

    @Test
    fun everyLocaleFolderHasTheSamePluralsWithTheRightForms() {
        val english = load("values").plurals.keys
        for ((locale, required) in locales) {
            val plurals = load("values-$locale").plurals
            assertEquals("Missing plural keys in $locale", emptySet<String>(), english - plurals.keys)
            assertEquals("Extra plural keys in $locale", emptySet<String>(), plurals.keys - english)
            for ((name, forms) in plurals) {
                for (quantity in forms.keys) {
                    assertTrue("Unknown plural quantity $quantity in $locale/$name", quantity in allQuantities)
                }
                val missing = required - forms.keys
                assertEquals("Plural $name in $locale needs forms $required", emptySet<String>(), missing)
            }
        }
    }

    @Test
    fun placeholdersMatchEnglishInEveryLanguage() {
        val english = load("values")
        for ((locale, _) in locales) {
            val translated = load("values-$locale")
            for ((name, englishText) in english.values) {
                val text = translated.values.getValue(name)
                assertEquals("Placeholders differ in $locale/$name", placeholders(englishText), placeholders(text))
                assertFalse("Bare placeholder in $locale/$name: $text", hasBarePlaceholder(text))
                assertFalse("Stray percent sign in $locale/$name: $text", hasStrayPercent(text))
            }
            for ((name, englishForms) in english.plurals) {
                val englishPlaceholders = englishForms.values.flatMap { placeholders(it) }.toSet()
                val forms = translated.plurals.getValue(name)
                val translatedPlaceholders = forms.values.flatMap { placeholders(it) }.toSet()
                assertEquals("Plural placeholders differ in $locale/$name", englishPlaceholders, translatedPlaceholders)
                for ((quantity, text) in forms) {
                    assertFalse("Bare placeholder in $locale/$name ($quantity): $text", hasBarePlaceholder(text))
                    assertFalse("Stray percent sign in $locale/$name ($quantity): $text", hasStrayPercent(text))
                }
            }
        }
    }

    @Test
    fun noLongEnglishSentenceIsLeftUntranslated() {
        val english = load("values").values
        val exempt = Regex("^(app_name|set_language_name_.*)$")
        for (locale in locales.keys) {
            val translated = load("values-$locale").values
            for ((name, englishText) in english) {
                if (exempt.matches(name)) continue
                if (englishText.length > 25) {
                    assertNotEquals("$locale/$name is still English: $englishText", englishText, translated[name])
                }
            }
        }
    }

    @Test
    fun medicalDisclaimerAndGuideNoteAreTranslated() {
        val english = load("values").values
        for (locale in locales.keys) {
            val translated = load("values-$locale").values
            assertNotEquals("health_disclaimer is still English in $locale", english.getValue("health_disclaimer"), translated.getValue("health_disclaimer"))
            assertNotEquals("health_note_not_medical is still English in $locale", english.getValue("health_note_not_medical"), translated.getValue("health_note_not_medical"))
            assertNotEquals("guide_late_note is still English in $locale", english.getValue("guide_late_note"), translated.getValue("guide_late_note"))
        }
    }

    @Test
    fun languagePickerOffersEveryTranslatedLanguage() {
        // Resource folders use the legacy codes pt-rBR and zh-rCN; the picker uses BCP 47 tags.
        val folders = AppLanguage.tags.drop(1).map { tag ->
            when (tag) {
                "pt-BR" -> "pt-rBR"
                "zh-CN" -> "zh-rCN"
                else -> tag
            }
        }
        assertEquals(locales.keys.toList(), folders)
        assertEquals("", AppLanguage.tags.first())
        val english = load("values").values
        for (locale in locales.keys) {
            val translated = load("values-$locale").values
            for (key in listOf("set_language_label", "set_language_title", "set_language_explainer", "set_language_system")) {
                assertTrue("Missing $key in $locale", translated[key].orEmpty().isNotBlank())
            }
            assertEquals("Language names stay in their own language", english.getValue("set_language_name_es"), translated.getValue("set_language_name_es"))
            assertEquals(english.getValue("set_language_name_ja"), translated.getValue("set_language_name_ja"))
        }
    }

    @Test
    fun rtlLayoutIsEnabledInTheManifest() {
        val manifest = listOf(File("src/main/AndroidManifest.xml"), File("app/src/main/AndroidManifest.xml")).first { it.exists() }
        assertTrue("Arabic needs RTL layout mirroring", manifest.readText().contains("android:supportsRtl=\"true\""))
    }
}
