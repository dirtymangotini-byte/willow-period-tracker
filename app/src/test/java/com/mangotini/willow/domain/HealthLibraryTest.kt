package com.mangotini.willow.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tests for the bundled offline health library. */
class HealthLibraryTest {

    @Test
    fun library_hasAllRequestedTopics() {
        val ids = HealthLibrary.articles.map { it.id }.toSet()
        val expected = setOf(
            "cycle", "normal-range", "symptoms", "pms-pmdd", "contraception", "fertility",
            "see-gp", "pcos-endometriosis-fibroids", "perimenopause", "iron-tiredness",
            "what-your-data-can-tell-you"
        )
        assertEquals(expected, ids)
        assertEquals(11, HealthLibrary.articles.size)
    }

    @Test
    fun everyArticle_isReadableAndCited() {
        for (article in HealthLibrary.articles) {
            assertTrue("Title missing in ${article.id}", article.title.length > 5)
            assertTrue("Summary too short in ${article.id}", article.summary.length > 20)
            assertTrue("No paragraphs in ${article.id}", article.paragraphs.size >= 3)
            assertTrue("Short paragraph in ${article.id}", article.paragraphs.all { it.length > 40 })
            assertTrue("No sources in ${article.id}", article.sources.isNotEmpty())
            for (source in article.sources) {
                assertTrue("Bad URL in ${article.id}: ${source.url}", source.url.startsWith("https://"))
                assertTrue("Source title missing in ${article.id}", source.title.isNotBlank())
            }
        }
    }

    @Test
    fun sources_coverNhsWhoAcogAndNice() {
        val urls = HealthLibrary.articles.flatMap { it.sources }.map { it.url }
        assertTrue(urls.any { "nhs.uk" in it })
        assertTrue(urls.any { "who.int" in it })
        assertTrue(urls.any { "acog.org" in it })
        assertTrue(urls.any { "nice.org.uk" in it })
    }

    @Test
    fun disclaimer_saysItIsGeneralInformation() {
        assertTrue(HealthLibrary.DISCLAIMER.contains("general information, not medical advice"))
    }

    @Test
    fun medicalArticles_sayGeneralInformationNotMedicalAdvice() {
        val medicalIds = listOf(
            "see-gp", "pcos-endometriosis-fibroids", "perimenopause", "iron-tiredness",
            "what-your-data-can-tell-you"
        )
        for (id in medicalIds) {
            val article = HealthLibrary.articleById(id)
            assertNotNull(article)
            val text = article!!.paragraphs.joinToString(" ")
            assertTrue("Expected disclaimer in $id", text.contains("not medical advice", ignoreCase = true))
        }
    }

    @Test
    fun contraceptionAndFertility_sayTheAppIsNotContraception() {
        val contraception = HealthLibrary.articleById("contraception")!!.paragraphs.joinToString(" ")
        assertTrue(contraception.contains("not contraception"))
        val fertility = HealthLibrary.articleById("fertility")!!.paragraphs.joinToString(" ")
        assertTrue(fertility.contains("estimates, not facts"))
        assertTrue(fertility.contains("never as contraception"))
        assertFalse(fertility.contains("guaranteed"))
    }

    @Test
    fun figuresUsed_areOnlyTheSourcedOnes() {
        // Spot-check the figures that are quoted from guidance, so a wrong number fails a test.
        val normal = HealthLibrary.articleById("normal-range")!!.paragraphs.joinToString(" ")
        assertTrue(normal.contains("21"))
        assertTrue(normal.contains("35"))
        assertTrue(normal.contains("2 and 7 days"))
        val pms = HealthLibrary.articleById("pms-pmdd")!!.paragraphs.joinToString(" ")
        assertTrue(pms.contains("PMDD"))
        val menopause = HealthLibrary.articleById("perimenopause")!!.paragraphs.joinToString(" ")
        assertTrue(menopause.contains("12 months"))
        assertTrue(menopause.contains("45 and 55"))
    }

    @Test
    fun articleById_returnsNullForUnknownId() {
        assertNotNull(HealthLibrary.articleById("cycle"))
        assertEquals(null, HealthLibrary.articleById("does-not-exist"))
    }
}
