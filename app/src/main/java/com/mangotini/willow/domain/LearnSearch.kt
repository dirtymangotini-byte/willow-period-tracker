package com.mangotini.willow.domain

/** One search hit in an article, with the number of matches. */
data class ArticleMatch(
    val article: HealthArticle,
    val count: Int,
    val titleMatches: Int,
    val bodyMatches: Int
)

/** A span of matching text in one string, for highlighting. */
data class MatchSpan(val start: Int, val end: Int)

/**
 * Full-text search over the bundled health articles. It runs on the localized article text,
 * so it works in every language Willow supports. Matching is case-insensitive and every
 * word in the query must appear at least once.
 */
object LearnSearch {

    fun queryTerms(query: String): List<String> =
        query.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }.distinct()

    fun matchCount(text: String, terms: List<String>): Int {
        if (terms.isEmpty()) return 0
        val lower = text.lowercase()
        return terms.sumOf { term -> occurrences(lower, term) }
    }

    private fun occurrences(lower: String, term: String): Int {
        var count = 0
        var from = 0
        while (true) {
            val at = lower.indexOf(term, from)
            if (at < 0) break
            count++
            from = at + term.length.coerceAtLeast(1)
        }
        return count
    }

    fun highlight(text: String, query: String): List<MatchSpan> {
        val terms = queryTerms(query)
        if (terms.isEmpty() || text.isEmpty()) return emptyList()
        val lower = text.lowercase()
        val spans = mutableListOf<MatchSpan>()
        for (term in terms) {
            var from = 0
            while (true) {
                val at = lower.indexOf(term, from)
                if (at < 0) break
                spans += MatchSpan(at, at + term.length)
                from = at + term.length.coerceAtLeast(1)
            }
        }
        // Merge overlapping spans so highlighting never draws twice over one letter.
        val sorted = spans.sortedWith(compareBy<MatchSpan> { it.start }.thenBy { it.end })
        val merged = mutableListOf<MatchSpan>()
        for (span in sorted) {
            val last = merged.lastOrNull()
            if (last != null && span.start <= last.end) {
                merged[merged.lastIndex] = MatchSpan(last.start, maxOf(last.end, span.end))
            } else {
                merged += span
            }
        }
        return merged
    }

    fun search(articles: List<HealthArticle>, query: String): List<ArticleMatch> {
        val terms = queryTerms(query)
        if (terms.isEmpty()) return emptyList()
        return articles.mapNotNull { article ->
            val titleText = article.title
            val summaryText = article.summary
            val bodyText = article.paragraphs.joinToString("\n")
            val haystack = (titleText + "\n" + summaryText + "\n" + bodyText).lowercase()
            // Every term must appear in the article.
            if (!terms.all { haystack.contains(it) }) return@mapNotNull null
            val titleCount = matchCount(titleText, terms)
            val summaryCount = matchCount(summaryText, terms)
            val bodyCount = matchCount(bodyText, terms)
            ArticleMatch(
                article = article,
                count = titleCount + summaryCount + bodyCount,
                titleMatches = titleCount,
                bodyMatches = summaryCount + bodyCount
            )
        }.sortedWith(compareByDescending<ArticleMatch> { it.count }.thenBy { it.article.title })
    }
}

/**
 * Rules for the saved-article list. IDs are kept only when the article exists, in the order
 * they were saved, and removing one leaves the others alone.
 */
object LearnBookmarks {

    fun normalize(ids: Collection<String>, availableIds: Set<String>): List<String> =
        ids.filter { it in availableIds }.distinct()

    fun toggle(ids: List<String>, id: String, availableIds: Set<String>): List<String> {
        if (id !in availableIds) return normalize(ids, availableIds)
        return if (id in ids) ids.filter { it != id } else (ids + id).distinct()
    }

    fun savedArticles(articles: List<HealthArticle>, ids: List<String>): List<HealthArticle> =
        ids.mapNotNull { id -> articles.firstOrNull { it.id == id } }

    fun encode(ids: List<String>): String = ids.joinToString(",")

    fun decode(text: String?, availableIds: Set<String>): List<String> =
        if (text.isNullOrBlank()) emptyList()
        else normalize(text.split(",").map { it.trim() }.filter { it.isNotEmpty() }, availableIds)
}
