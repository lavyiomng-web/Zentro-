package com.example.data.search

import com.example.data.crawler.HtmlParser
import com.example.data.local.CrawledPageEntity
import com.example.data.model.ResultSource
import com.example.data.model.SearchResult
import kotlin.math.ln

/**
 * BM25-inspired local inverted ranking engine across crawled Room pages.
 */
object LocalIndexRanker {

  private val STOP_WORDS =
    setOf(
      "the",
      "is",
      "at",
      "which",
      "on",
      "a",
      "an",
      "and",
      "or",
      "of",
      "to",
      "in",
      "for",
      "with",
      "by",
      "from",
      "as",
      "are",
      "be",
    )

  fun tokenize(query: String): List<String> {
    val raw =
      query
        .lowercase()
        .split(Regex("[^a-z0-9]+"))
        .filter { it.length >= 2 }
    val filtered = raw.filterNot { it in STOP_WORDS }
    return (filtered.ifEmpty { raw }).distinct()
  }

  fun rankPages(query: String, pages: List<CrawledPageEntity>): List<SearchResult> {
    if (query.isBlank() || pages.isEmpty()) return emptyList()
    val terms = tokenize(query)
    if (terms.isEmpty()) return emptyList()
    val queryLower = query.trim().lowercase()

    val totalDocs = pages.size.toDouble()
    val docFreq = mutableMapOf<String, Int>()
    for (term in terms) {
      docFreq[term] =
        pages.count { p ->
          p.title.contains(term, ignoreCase = true) ||
            p.snippet.contains(term, ignoreCase = true) ||
            p.bodyText.contains(term, ignoreCase = true) ||
            p.domain.contains(term, ignoreCase = true)
        }
    }

    val results = ArrayList<SearchResult>(pages.size)
    for (page in pages) {
      val titleLower = page.title.lowercase()
      val snippetLower = page.snippet.lowercase()
      val bodyLower = page.bodyText.lowercase()
      val domainLower = page.domain.lowercase()
      val urlLower = page.url.lowercase()

      var score = 0.0
      var matchedTerms = 0

      // Exact phrase bonus
      if (queryLower.length >= 3) {
        if (titleLower.contains(queryLower)) score += 18.0
        if (snippetLower.contains(queryLower)) score += 8.0
        if (bodyLower.contains(queryLower)) score += 4.5
      }

      for (term in terms) {
        val df = (docFreq[term] ?: 0).toDouble()
        val idf = ln(1.0 + (totalDocs - df + 0.5) / (df + 0.5))

        val titleHits = countOccurrences(titleLower, term)
        val domainHits = countOccurrences(domainLower, term) + countOccurrences(urlLower, term)
        val snippetHits = countOccurrences(snippetLower, term)
        val bodyHits = countOccurrences(bodyLower, term)

        val weightedTf = titleHits * 6.0 + domainHits * 3.0 + snippetHits * 2.5 + bodyHits * 1.0
        if (weightedTf > 0.0) {
          matchedTerms++
          val normTf = (weightedTf * 2.2) / (weightedTf + 1.2)
          score += idf * normTf
        }
      }

      if (matchedTerms == 0 || score <= 0.0) continue

      // Bonus when all query terms appear
      val coverage = matchedTerms.toDouble() / terms.size.toDouble()
      score *= (0.65 + 0.75 * coverage)

      val snippet = buildDynamicSnippet(page, terms, queryLower)
      val domain = page.domain.ifBlank { HtmlParser.extractDomain(page.url) }

      results.add(
        SearchResult(
          url = page.url,
          displayUrl = HtmlParser.formatBreadcrumb(page.url),
          domain = domain,
          siteName = HtmlParser.formatSiteName(domain),
          title = page.title.ifBlank { domain },
          snippet = snippet,
          faviconUrl = page.faviconUrl.ifBlank { HtmlParser.defaultFaviconUrl(page.url) },
          thumbnailUrl = page.imageUrl.ifBlank { null },
          source = ResultSource.LOCAL_INDEX,
          score = score,
          latencyMs = page.fetchTimeMs,
          wordCount = page.wordCount,
          timestampMs = page.crawledAt,
        )
      )
    }

    return results.sortedByDescending { it.score }
  }

  private fun countOccurrences(haystack: String, needle: String): Int {
    if (needle.isEmpty() || haystack.isEmpty()) return 0
    var count = 0
    var index = 0
    while (count < 12) {
      val found = haystack.indexOf(needle, index)
      if (found < 0) break
      count++
      index = found + needle.length
    }
    return count
  }

  private fun buildDynamicSnippet(
    page: CrawledPageEntity,
    terms: List<String>,
    queryLower: String,
  ): String {
    val snippetLower = page.snippet.lowercase()
    if (page.snippet.length >= 60 && terms.any { snippetLower.contains(it) }) {
      return page.snippet
    }
    val body = page.bodyText
    val bodyLower = body.lowercase()
    val matchPos =
      bodyLower.indexOf(queryLower).takeIf { it >= 0 }
        ?: terms.mapNotNull { t -> bodyLower.indexOf(t).takeIf { it >= 0 } }.minOrNull()
    if (matchPos != null && body.length > 40) {
      val start = (matchPos - 65).coerceAtLeast(0)
      val end = (start + 220).coerceAtMost(body.length)
      val prefix = if (start > 0) "…" else ""
      val suffix = if (end < body.length) "…" else ""
      return "$prefix${body.substring(start, end).trim()}$suffix"
    }
    return page.snippet.ifBlank { body.take(200) }
  }
}
