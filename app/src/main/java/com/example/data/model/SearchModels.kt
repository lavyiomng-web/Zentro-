package com.example.data.model

enum class SearchTab(val label: String) {
  ALL("All"),
  IMAGES("Images"),
  NEWS("News"),
  INDEX("Index"),
}

enum class ResultSource(val badge: String) {
  LOCAL_INDEX("Indexed"),
  WEB_LIVE("Web"),
  WIKIPEDIA("Wikipedia"),
  HACKER_NEWS("HN"),
  DUCKDUCKGO("DuckDuckGo"),
}

data class SearchResult(
  val url: String,
  val displayUrl: String,
  val domain: String,
  val siteName: String,
  val title: String,
  val snippet: String,
  val faviconUrl: String? = null,
  val thumbnailUrl: String? = null,
  val source: ResultSource = ResultSource.WEB_LIVE,
  val score: Double = 0.0,
  val latencyMs: Long? = null,
  val wordCount: Int? = null,
  val timestampMs: Long? = null,
)

data class ImageResult(
  val id: String,
  val title: String,
  val imageUrl: String,
  val thumbnailUrl: String,
  val sourceUrl: String,
  val domain: String,
  val width: Int = 0,
  val height: Int = 0,
)

data class NewsResult(
  val title: String,
  val url: String,
  val sourceName: String,
  val snippet: String,
  val publishedTime: String,
  val publishedTimestampMs: Long = 0L,
  val thumbnailUrl: String? = null,
)

data class InstantAnswer(
  val kind: InstantAnswerKind,
  val title: String,
  val subtitle: String = "",
  val body: String,
  val sourceUrl: String? = null,
  val sourceLabel: String = "",
  val imageUrl: String? = null,
  val expression: String? = null,
)

enum class InstantAnswerKind {
  CALCULATOR,
  UNIT_CONVERTER,
  KNOWLEDGE_CARD,
  DEFINITION,
}

data class SearchSuggestion(
  val text: String,
  val isHistory: Boolean = false,
  val isLocalPage: Boolean = false,
  val subtitle: String? = null,
)

data class CrawlConfig(
  val seedUrl: String = "https://en.wikipedia.org/wiki/Search_engine",
  val maxPages: Int = 25,
  val maxDepth: Int = 2,
  val concurrency: Int = 4,
  val sameDomainOnly: Boolean = false,
  val respectRobotsTxt: Boolean = true,
)

data class CrawlLogEntry(
  val id: Long,
  val url: String,
  val domain: String,
  val title: String,
  val statusCode: Int,
  val fetchTimeMs: Long,
  val contentBytes: Int,
  val linksFound: Int,
  val depth: Int,
  val error: String? = null,
  val timestampMs: Long = System.currentTimeMillis(),
)

enum class CrawlStatus {
  IDLE,
  RUNNING,
  PAUSED,
  COMPLETED,
  STOPPED,
  ERROR,
}

data class CrawlState(
  val status: CrawlStatus = CrawlStatus.IDLE,
  val pagesCrawled: Int = 0,
  val pagesIndexed: Int = 0,
  val pagesFailed: Int = 0,
  val targetPages: Int = 25,
  val queueSize: Int = 0,
  val avgLatencyMs: Long = 0,
  val pagesPerSec: Double = 0.0,
  val elapsedMs: Long = 0,
  val activeUrls: List<String> = emptyList(),
  val logs: List<CrawlLogEntry> = emptyList(),
  val statusMessage: String? = null,
  val lastSeedUrl: String = "https://en.wikipedia.org/wiki/Search_engine",
)

enum class MailFolder(val label: String) {
  INBOX("Inbox"),
  STARRED("Starred"),
  SENT("Sent"),
  DRAFTS("Drafts"),
  TRASH("Trash"),
}

sealed interface AppScreen {
  data object Home : AppScreen
  data class Results(val query: String, val tab: SearchTab = SearchTab.ALL) : AppScreen
  data object Crawler : AppScreen
  data class WebViewer(val url: String, val title: String = "") : AppScreen
  data object History : AppScreen
  data object Mail : AppScreen
  data object Drive : AppScreen
  data object Docs : AppScreen
  data object Sheets : AppScreen
  data object Calendar : AppScreen
  data object Keep : AppScreen
  data object Play : AppScreen
}
