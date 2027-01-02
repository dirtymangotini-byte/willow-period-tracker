package com.mangotini.willow.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tests for Learn full-text search, highlight spans and bookmarks. */
class LearnSearchTest {

    private fun article(id: String, title: String, body: String, summary: String = "") = HealthArticle(
        id = id,
        title = title,
        summary = summary,
        paragraphs = listOf(body),
        sources = emptyList()
    )

    private val articles = listOf(
        article("a", "Irregular periods", "Periods can be irregular in perimenopause. A period can vary.", "Cycle changes"),
        article("b", "Pill and contraception", "The pill is a common method. Take it every day.", "How methods work"),
        article("c", "Bleeding between periods", "Spotting between periods can have many causes.")
    )

    @Test
    fun search_finds_articles_in_title_summary_and_body() {
        val hits = LearnSearch.search(articles, "periods")
        assertEquals(2, hits.size)
        assertTrue(hits.any { it.article.id == "a" })
        assertTrue(hits.any { it.article.id == "c" })
    }

    @Test
    fun search_requires_every_term() {
        val hits = LearnSearch.search(articles, "pill method")
        assertTrue(hits.any { it.article.id == "b" })
        val none = LearnSearch.search(articles, "pill perimenopause")
        assertTrue(none.isEmpty())
    }

    @Test
    fun matched_counts_are_accurate() {
        val hit = LearnSearch.search(articles, "period").first { it.article.id == "a" }
        // Title has 1 "period" (in periods), summary 0, body has 1 "Periods" + 1 "period".
        assertEquals(3, hit.count)
        assertEquals(1, hit.titleMatches)
        assertEquals(2, hit.bodyMatches)
    }

    @Test
    fun highlight_returns_merged_non_overlapping_spans() {
        val text = "Periods and period pain"
        val spans = LearnSearch.highlight(text, "period")
        assertEquals(2, spans.size)
        assertEquals("Period", text.substring(spans[0].start, spans[0].end))
        assertEquals("period", text.substring(spans[1].start, spans[1].end))
        val overlapping = LearnSearch.highlight("aaaa", "aa")
        assertEquals(1, overlapping.size)
        assertEquals(0, overlapping[0].start)
        assertEquals(4, overlapping[0].end)
        assertTrue(LearnSearch.highlight("No match here", "zzz").isEmpty())
    }

    @Test
    fun empty_query_returns_no_results() {
        assertTrue(LearnSearch.search(articles, "   ").isEmpty())
        assertTrue(LearnSearch.highlight("Text", "").isEmpty())
    }

    @Test
    fun search_works_with_non_latin_text_and_diacritics() {
        val localized = listOf(
            article("ja", "生理不順", "生理の周期は変わることがあります。"),
            article("ar", "الدورة الشهرية", "يمكن أن تتغير الدورة الشهرية."),
            article("de", "Regelschmerzen", "Regelschmerzen sind häufig.")
        )
        assertEquals("ja", LearnSearch.search(localized, "生理").single().article.id)
        assertEquals("ar", LearnSearch.search(localized, "الدورة").single().article.id)
        assertEquals("de", LearnSearch.search(localized, "Regelschmerzen").single().article.id)
        assertEquals(2, LearnSearch.highlight("生理の周期 生理", "生理").size)
    }

    @Test
    fun bookmarks_save_list_and_remove() {
        val available = articles.map { it.id }.toSet()
        var saved = emptyList<String>()
        saved = LearnBookmarks.toggle(saved, "a", available)
        saved = LearnBookmarks.toggle(saved, "c", available)
        assertEquals(listOf("a", "c"), saved)
        assertEquals(listOf("a", "c"), LearnBookmarks.savedArticles(articles, saved).map { it.id })
        saved = LearnBookmarks.toggle(saved, "a", available)
        assertEquals(listOf("c"), saved)
        assertEquals(listOf("c"), LearnBookmarks.savedArticles(articles, saved).map { it.id })
    }

    @Test
    fun bookmark_ids_round_trip_and_unknown_ids_are_dropped() {
        val available = articles.map { it.id }.toSet()
        val encoded = LearnBookmarks.encode(listOf("b", "a"))
        assertEquals(listOf("b", "a"), LearnBookmarks.decode(encoded, available))
        assertEquals(listOf("a"), LearnBookmarks.normalize(listOf("x", "a", "a"), available))
        assertEquals(emptyList<String>(), LearnBookmarks.decode(null, available))
        assertFalse(LearnBookmarks.toggle(listOf("a"), "missing", available).contains("missing"))
    }
}
