package com.example.data.search

import com.example.data.crawler.FastWebCrawler
import com.example.data.crawler.HtmlParser
import com.example.data.model.ImageResult
import com.example.data.model.InstantAnswer
import com.example.data.model.InstantAnswerKind
import com.example.data.model.NewsResult
import com.example.data.model.ResultSource
import com.example.data.model.SearchResult
import java.io.StringReader
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory

/**
 * Real-time web search client aggregating public keyless search APIs and live RSS/HTML parsing.
 */
class LiveWebSearchClient(private val client: OkHttpClient) {

  private fun encode(q: String): String = URLEncoder.encode(q, "UTF-8")

  suspend fun fetchAutocomplete(query: String): List<String> =
    withContext(Dispatchers.IO) {
      if (query.trim().length < 2) return@withContext emptyList()
      try {
        val url =
          "https://en.wikipedia.org/w/api.php?action=opensearch&search=${encode(query)}&limit=6&namespace=0&format=json"
        val req =
          Request.Builder().url(url).header("User-Agent", FastWebCrawler.USER_AGENT).build()
        client.newCall(req).execute().use { resp ->
          if (!resp.isSuccessful) return@withContext emptyList()
          val json = JSONArray(resp.body?.string().orEmpty())
          val arr = json.optJSONArray(1) ?: return@withContext emptyList()
          buildList {
            for (i in 0 until arr.length()) {
              arr.optString(i)?.takeIf { it.isNotBlank() }?.let(::add)
            }
          }
        }
      } catch (_: Exception) {
        emptyList()
      }
    }

  suspend fun searchDuckDuckGoHtml(query: String): List<SearchResult> =
    withContext(Dispatchers.IO) {
      try {
        val url = "https://html.duckduckgo.com/html/?q=${encode(query)}"
        val req =
          Request.Builder()
            .url(url)
            .header(
              "User-Agent",
              "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0 Mobile Safari/537.36",
            )
            .header("Accept", "text/html")
            .build()
        client.newCall(req).execute().use { resp ->
          if (!resp.isSuccessful) return@withContext emptyList()
          val html = resp.body?.string().orEmpty()
          parseDuckDuckGoResults(html)
        }
      } catch (_: Exception) {
        emptyList()
      }
    }

  private fun parseDuckDuckGoResults(html: String): List<SearchResult> {
    val results = mutableListOf<SearchResult>()
    val resultBlocks = html.split("class=\"result results_links")
    val linkRegex =
      Regex("class=\"result__a\"[^>]*href=\"([^\"]+)\"[^>]*>(.*?)</a>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    val snippetRegex =
      Regex("class=\"result__snippet\"[^>]*>(.*?)</a>|class=\"result__snippet\"[^>]*>(.*?)</div>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))

    for (block in resultBlocks.drop(1).take(12)) {
      val linkMatch = linkRegex.find(block) ?: continue
      val rawHref = HtmlParser.decodeEntities(linkMatch.groupValues[1])
      val realUrl = unwrapDuckDuckGoUrl(rawHref) ?: continue
      if (!realUrl.startsWith("https://") && !realUrl.startsWith("http://")) continue
      val normalizedUrl =
        if (realUrl.startsWith("http://")) "https://" + realUrl.removePrefix("http://") else realUrl
      val title = HtmlParser.stripTagsClean(linkMatch.groupValues[2])
      if (title.isBlank()) continue
      val snippetMatch = snippetRegex.find(block)
      val rawSnippet =
        snippetMatch?.groupValues?.getOrNull(1)?.ifBlank { snippetMatch.groupValues.getOrNull(2).orEmpty() }.orEmpty()
      val snippet = HtmlParser.stripTagsClean(rawSnippet)
      val domain = HtmlParser.extractDomain(normalizedUrl)
      results.add(
        SearchResult(
          url = normalizedUrl,
          displayUrl = HtmlParser.formatBreadcrumb(normalizedUrl),
          domain = domain,
          siteName = HtmlParser.formatSiteName(domain),
          title = title,
          snippet = snippet.ifBlank { "Web result from $domain" },
          faviconUrl = HtmlParser.defaultFaviconUrl(normalizedUrl),
          source = ResultSource.WEB_LIVE,
          score = 12.0,
        )
      )
    }
    return results
  }

  private fun unwrapDuckDuckGoUrl(raw: String): String? {
    if (raw.contains("uddg=")) {
      val encoded = raw.substringAfter("uddg=").substringBefore('&')
      return try {
        java.net.URLDecoder.decode(encoded, "UTF-8")
      } catch (_: Exception) {
        null
      }
    }
    return if (raw.startsWith("//")) "https:$raw" else raw
  }

  suspend fun searchWikipedia(query: String): Pair<List<SearchResult>, InstantAnswer?> =
    withContext(Dispatchers.IO) {
      try {
        val searchUrl =
          "https://en.wikipedia.org/w/api.php?action=query&list=search&srsearch=${encode(query)}&srlimit=6&format=json"
        val req =
          Request.Builder().url(searchUrl).header("User-Agent", FastWebCrawler.USER_AGENT).build()
        val list = mutableListOf<SearchResult>()
        var topTitle: String? = null
        client.newCall(req).execute().use { resp ->
          if (!resp.isSuccessful) return@withContext emptyList<SearchResult>() to null
          val root = JSONObject(resp.body?.string().orEmpty())
          val arr = root.optJSONObject("query")?.optJSONArray("search") ?: JSONArray()
          for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val title = obj.optString("title")
            if (title.isBlank()) continue
            if (i == 0) topTitle = title
            val slug = title.replace(" ", "_")
            val pageUrl = "https://en.wikipedia.org/wiki/${encode(slug).replace("%2F", "/")}"
            val snippet = HtmlParser.stripTagsClean(obj.optString("snippet"))
            list.add(
              SearchResult(
                url = pageUrl,
                displayUrl = "en.wikipedia.org › wiki › $title",
                domain = "en.wikipedia.org",
                siteName = "Wikipedia",
                title = "$title - Wikipedia",
                snippet = snippet,
                faviconUrl = HtmlParser.defaultFaviconUrl("https://en.wikipedia.org"),
                source = ResultSource.WIKIPEDIA,
                score = 10.5 - i * 0.4,
              )
            )
          }
        }

        val card = topTitle?.let { fetchWikipediaSummary(it) }
        list to card
      } catch (_: Exception) {
        emptyList<SearchResult>() to null
      }
    }

  private fun fetchWikipediaSummary(title: String): InstantAnswer? {
    return try {
      val slug = encode(title.replace(" ", "_"))
      val url = "https://en.wikipedia.org/api/rest_v1/page/summary/$slug"
      val req =
        Request.Builder().url(url).header("User-Agent", FastWebCrawler.USER_AGENT).build()
      client.newCall(req).execute().use { resp ->
        if (!resp.isSuccessful) return null
        val obj = JSONObject(resp.body?.string().orEmpty())
        val type = obj.optString("type")
        if (type == "disambiguation") return null
        val extract = obj.optString("extract").trim()
        if (extract.length < 40) return null
        val desc = obj.optString("description").trim()
        val thumb = obj.optJSONObject("thumbnail")?.optString("source")?.takeIf { it.isNotBlank() }
        val pageUrl =
          obj.optJSONObject("content_urls")?.optJSONObject("desktop")?.optString("page")
        InstantAnswer(
          kind = InstantAnswerKind.KNOWLEDGE_CARD,
          title = obj.optString("title", title),
          subtitle = desc.replaceFirstChar { it.titlecase() },
          body = extract.take(360),
          sourceUrl = pageUrl,
          sourceLabel = "Wikipedia",
          imageUrl = thumb,
        )
      }
    } catch (_: Exception) {
      null
    }
  }

  suspend fun searchDuckDuckGoInstant(query: String): Pair<List<SearchResult>, InstantAnswer?> =
    withContext(Dispatchers.IO) {
      try {
        val url =
          "https://api.duckduckgo.com/?q=${encode(query)}&format=json&no_html=1&skip_disambig=1"
        val req =
          Request.Builder().url(url).header("User-Agent", FastWebCrawler.USER_AGENT).build()
        client.newCall(req).execute().use { resp ->
          if (!resp.isSuccessful) return@withContext emptyList<SearchResult>() to null
          val obj = JSONObject(resp.body?.string().orEmpty())
          val results = mutableListOf<SearchResult>()
          var card: InstantAnswer? = null

          val abstract = obj.optString("AbstractText").trim()
          val abstractUrl = obj.optString("AbstractURL").trim()
          val heading = obj.optString("Heading").trim()
          if (abstract.length > 35 && heading.isNotBlank()) {
            card =
              InstantAnswer(
                kind = InstantAnswerKind.DEFINITION,
                title = heading,
                subtitle = obj.optString("AbstractSource", "Instant Answer"),
                body = abstract.take(340),
                sourceUrl = abstractUrl.takeIf { it.isNotBlank() },
                sourceLabel = obj.optString("AbstractSource", "DuckDuckGo"),
              )
          }

          val related = obj.optJSONArray("RelatedTopics") ?: JSONArray()
          for (i in 0 until related.length().coerceAtMost(6)) {
            val item = related.optJSONObject(i) ?: continue
            val text = item.optString("Text").trim()
            val firstUrl = item.optString("FirstURL").trim()
            if (text.isBlank() || firstUrl.isBlank()) continue
            val title = text.substringBefore(" - ").take(90)
            val domain = HtmlParser.extractDomain(firstUrl)
            results.add(
              SearchResult(
                url = firstUrl,
                displayUrl = HtmlParser.formatBreadcrumb(firstUrl),
                domain = domain,
                siteName = HtmlParser.formatSiteName(domain),
                title = title,
                snippet = text,
                faviconUrl = HtmlParser.defaultFaviconUrl(firstUrl),
                source = ResultSource.DUCKDUCKGO,
                score = 8.0 - i * 0.3,
              )
            )
          }
          results to card
        }
      } catch (_: Exception) {
        emptyList<SearchResult>() to null
      }
    }

  suspend fun searchHackerNews(query: String): List<SearchResult> =
    withContext(Dispatchers.IO) {
      try {
        val url =
          "https://hn.algolia.com/api/v1/search?query=${encode(query)}&tags=story&hitsPerPage=5"
        val req =
          Request.Builder().url(url).header("User-Agent", FastWebCrawler.USER_AGENT).build()
        client.newCall(req).execute().use { resp ->
          if (!resp.isSuccessful) return@withContext emptyList()
          val root = JSONObject(resp.body?.string().orEmpty())
          val hits = root.optJSONArray("hits") ?: return@withContext emptyList()
          buildList {
            for (i in 0 until hits.length()) {
              val h = hits.optJSONObject(i) ?: continue
              val title = h.optString("title").trim()
              val link =
                h.optString("url").takeIf { it.isNotBlank() && it.startsWith("http") }
                  ?: "https://news.ycombinator.com/item?id=${h.optString("objectID")}"
              if (title.isBlank()) continue
              val safeUrl =
                if (link.startsWith("http://")) "https://" + link.removePrefix("http://") else link
              val points = h.optInt("points", 0)
              val comments = h.optInt("num_comments", 0)
              val author = h.optString("author")
              val domain = HtmlParser.extractDomain(safeUrl)
              add(
                SearchResult(
                  url = safeUrl,
                  displayUrl = HtmlParser.formatBreadcrumb(safeUrl),
                  domain = domain,
                  siteName = HtmlParser.formatSiteName(domain),
                  title = title,
                  snippet =
                    "Discussion on Hacker News · $points points · $comments comments · by $author",
                  faviconUrl = HtmlParser.defaultFaviconUrl(safeUrl),
                  source = ResultSource.HACKER_NEWS,
                  score = 7.2 - i * 0.25,
                )
              )
            }
          }
        }
      } catch (_: Exception) {
        emptyList()
      }
    }

  suspend fun searchImages(query: String): List<ImageResult> =
    withContext(Dispatchers.IO) {
      try {
        val url =
          "https://commons.wikimedia.org/w/api.php?action=query&generator=search" +
            "&gsrnamespace=6&gsrsearch=${encode(query)}&gsrlimit=24" +
            "&prop=imageinfo&iiprop=url|size|mime&iiurlwidth=640&format=json"
        val req =
          Request.Builder().url(url).header("User-Agent", FastWebCrawler.USER_AGENT).build()
        client.newCall(req).execute().use { resp ->
          if (!resp.isSuccessful) return@withContext emptyList()
          val root = JSONObject(resp.body?.string().orEmpty())
          val pages = root.optJSONObject("query")?.optJSONObject("pages") ?: return@withContext emptyList()
          val results = mutableListOf<ImageResult>()
          val keys = pages.keys()
          while (keys.hasNext()) {
            val page = pages.optJSONObject(keys.next()) ?: continue
            val info = page.optJSONArray("imageinfo")?.optJSONObject(0) ?: continue
            val mime = info.optString("mime")
            if (!mime.startsWith("image/") || mime.contains("svg") || mime.contains("tiff")) {
              continue
            }
            val thumb = info.optString("thumburl").ifBlank { info.optString("url") }
            val full = info.optString("url").ifBlank { thumb }
            val sourcePage = info.optString("descriptionurl").ifBlank { full }
            if (thumb.isBlank()) continue
            val cleanTitle =
              page
                .optString("title")
                .removePrefix("File:")
                .substringBeforeLast('.')
                .replace('_', ' ')
            results.add(
              ImageResult(
                id = page.optString("pageid", thumb),
                title = cleanTitle,
                imageUrl = full,
                thumbnailUrl = thumb,
                sourceUrl = sourcePage,
                domain = "commons.wikimedia.org",
                width = info.optInt("width", 0),
                height = info.optInt("height", 0),
              )
            )
          }
          results
        }
      } catch (_: Exception) {
        emptyList()
      }
    }

  suspend fun searchNews(query: String): List<NewsResult> =
    withContext(Dispatchers.IO) {
      val rssNews = fetchGoogleNewsRss(query)
      if (rssNews.isNotEmpty()) return@withContext rssNews
      // Fallback to Hacker News stories if RSS blocked
      searchHackerNews(query).map {
        NewsResult(
          title = it.title,
          url = it.url,
          sourceName = it.siteName,
          snippet = it.snippet,
          publishedTime = "Live",
        )
      }
    }

  private fun fetchGoogleNewsRss(query: String): List<NewsResult> {
    return try {
      val url =
        "https://news.google.com/rss/search?q=${encode(query)}&hl=en-US&gl=US&ceid=US:en"
      val req =
        Request.Builder().url(url).header("User-Agent", FastWebCrawler.USER_AGENT).build()
      client.newCall(req).execute().use { resp ->
        if (!resp.isSuccessful) return emptyList()
        val xml = resp.body?.string().orEmpty()
        parseRssNews(xml)
      }
    } catch (_: Exception) {
      emptyList()
    }
  }

  private fun parseRssNews(xml: String): List<NewsResult> {
    val list = mutableListOf<NewsResult>()
    try {
      val factory = XmlPullParserFactory.newInstance()
      val parser = factory.newPullParser()
      parser.setInput(StringReader(xml))
      var eventType = parser.eventType
      var inItem = false
      var currentTag = ""
      var title = ""
      var link = ""
      var source = ""
      var pubDate = ""
      var desc = ""
      val rfcFmt = SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss zzz", Locale.ENGLISH)

      while (eventType != XmlPullParser.END_DOCUMENT && list.size < 18) {
        when (eventType) {
          XmlPullParser.START_TAG -> {
            currentTag = parser.name
            if (currentTag == "item") {
              inItem = true
              title = ""
              link = ""
              source = ""
              pubDate = ""
              desc = ""
            }
          }
          XmlPullParser.TEXT -> {
            if (inItem) {
              val txt = parser.text.orEmpty()
              when (currentTag) {
                "title" -> title += txt
                "link" -> link += txt
                "source" -> source += txt
                "pubDate" -> pubDate += txt
                "description" -> desc += txt
              }
            }
          }
          XmlPullParser.END_TAG -> {
            if (parser.name == "item" && inItem) {
              inItem = false
              val cleanTitle = HtmlParser.decodeEntities(title).trim()
              val cleanLink = link.trim()
              if (cleanTitle.isNotBlank() && cleanLink.startsWith("http")) {
                val safeLink =
                  if (cleanLink.startsWith("http://")) "https://" + cleanLink.removePrefix("http://")
                  else cleanLink
                val ts =
                  try {
                    rfcFmt.parse(pubDate.trim())?.time ?: 0L
                  } catch (_: Exception) {
                    0L
                  }
                val cleanSource =
                  source.trim().ifBlank { cleanTitle.substringAfterLast(" - ", "News") }
                val headline =
                  if (cleanTitle.contains(" - $cleanSource")) {
                    cleanTitle.substringBeforeLast(" - $cleanSource").trim()
                  } else {
                    cleanTitle
                  }
                list.add(
                  NewsResult(
                    title = headline,
                    url = safeLink,
                    sourceName = cleanSource,
                    snippet = HtmlParser.stripTagsClean(desc).take(180),
                    publishedTime = formatRelativeTime(ts),
                    publishedTimestampMs = ts,
                  )
                )
              }
            }
            currentTag = ""
          }
        }
        eventType = parser.next()
      }
    } catch (_: Exception) {
      // Return whatever parsed cleanly
    }
    return list
  }

  private fun formatRelativeTime(timestampMs: Long): String {
    if (timestampMs <= 0L) return "Recent"
    val diffMin = ((System.currentTimeMillis() - timestampMs) / 60_000L).coerceAtLeast(1L)
    return when {
      diffMin < 60 -> "${diffMin}m ago"
      diffMin < 1440 -> "${diffMin / 60}h ago"
      else -> "${diffMin / 1440}d ago"
    }
  }
}
