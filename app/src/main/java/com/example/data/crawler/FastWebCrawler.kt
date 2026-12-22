package com.example.data.crawler

import com.example.data.local.CrawledPageEntity
import com.example.data.local.SearchDao
import com.example.data.model.CrawlConfig
import com.example.data.model.CrawlLogEntry
import com.example.data.model.CrawlState
import com.example.data.model.CrawlStatus
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.ConnectionPool
import okhttp3.Dispatcher
import okhttp3.OkHttpClient
import okhttp3.Request

data class CrawlTask(val url: String, val depth: Int)

/**
 * High-speed concurrent BFS web crawler backed by OkHttp connection pooling and Room persistence.
 */
class FastWebCrawler(
  private val searchDao: SearchDao,
  val httpClient: OkHttpClient = createDefaultClient(),
) {

  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private val robotsChecker = RobotsTxtChecker(httpClient)
  private var crawlJob: Job? = null
  private var tickerJob: Job? = null
  private var pauseGate: CompletableDeferred<Unit>? = null

  private val _state = MutableStateFlow(CrawlState())
  val state: StateFlow<CrawlState> = _state.asStateFlow()

  private val logIdSeq = AtomicLong(1L)

  fun startCrawl(config: CrawlConfig) {
    stopCrawl()
    val seed = HtmlParser.normalizeSeedUrl(config.seedUrl)
    if (seed.isBlank()) {
      _state.update {
        it.copy(status = CrawlStatus.ERROR, statusMessage = "Enter a valid website URL to crawl.")
      }
      return
    }

    val seedDomain = HtmlParser.extractDomain(seed)
    val visited = ConcurrentHashMap.newKeySet<String>()
    val queue = ConcurrentLinkedQueue<CrawlTask>()
    val activeWorkers = ConcurrentHashMap.newKeySet<String>()

    visited.add(seed)
    queue.add(CrawlTask(seed, depth = 0))

    val crawledCount = AtomicInteger(0)
    val indexedCount = AtomicInteger(0)
    val failedCount = AtomicInteger(0)
    val totalLatencyMs = AtomicLong(0L)
    val activeFetchCount = AtomicInteger(0)
    val startMs = System.currentTimeMillis()
    pauseGate = null

    _state.value =
      CrawlState(
        status = CrawlStatus.RUNNING,
        targetPages = config.maxPages,
        queueSize = 1,
        lastSeedUrl = seed,
        statusMessage = "Crawling from $seedDomain...",
      )

    tickerJob =
      scope.launch {
        while (isActive) {
          delay(250)
          val elapsed = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
          val crawled = crawledCount.get()
          val avgLat = if (crawled > 0) totalLatencyMs.get() / crawled else 0L
          val rate = crawled * 1000.0 / elapsed
          _state.update {
            it.copy(
              pagesCrawled = crawled,
              pagesIndexed = indexedCount.get(),
              pagesFailed = failedCount.get(),
              queueSize = queue.size,
              avgLatencyMs = avgLat,
              pagesPerSec = rate,
              elapsedMs = elapsed,
              activeUrls = activeWorkers.toList().take(config.concurrency),
            )
          }
        }
      }

    crawlJob =
      scope.launch {
        try {
          val workerCount = config.concurrency.coerceIn(1, 8)
          val workers =
            (0 until workerCount).map {
              async {
                while (isActive && crawledCount.get() < config.maxPages) {
                  // Respect pause state
                  pauseGate?.await()

                  val task = queue.poll()
                  if (task == null) {
                    if (activeFetchCount.get() == 0) break
                    delay(80)
                    continue
                  }

                  val claim = crawledCount.incrementAndGet()
                  if (claim > config.maxPages) {
                    crawledCount.decrementAndGet()
                    break
                  }

                  activeFetchCount.incrementAndGet()
                  activeWorkers.add(task.url)

                  try {
                    if (config.respectRobotsTxt && !robotsChecker.isAllowed(task.url)) {
                      failedCount.incrementAndGet()
                      appendLog(
                        CrawlLogEntry(
                          id = logIdSeq.getAndIncrement(),
                          url = task.url,
                          domain = HtmlParser.extractDomain(task.url),
                          title = "Blocked by robots.txt",
                          statusCode = 403,
                          fetchTimeMs = 0,
                          contentBytes = 0,
                          linksFound = 0,
                          depth = task.depth,
                          error = "robots.txt disallow",
                        )
                      )
                      continue
                    }

                    val outcome = fetchAndIndex(task.url, task.depth)
                    totalLatencyMs.addAndGet(outcome.log.fetchTimeMs)
                    if (outcome.page != null) {
                      indexedCount.incrementAndGet()
                      if (task.depth < config.maxDepth && visited.size < config.maxPages * 4) {
                        for (link in outcome.outlinks) {
                          val linkDomain = HtmlParser.extractDomain(link)
                          if (config.sameDomainOnly && linkDomain != seedDomain) continue
                          if (visited.add(link)) {
                            queue.add(CrawlTask(link, task.depth + 1))
                          }
                        }
                      }
                    } else {
                      failedCount.incrementAndGet()
                    }
                    appendLog(outcome.log)
                  } finally {
                    activeWorkers.remove(task.url)
                    activeFetchCount.decrementAndGet()
                  }
                }
              }
            }
          workers.awaitAll()
          tickerJob?.cancel()
          val elapsed = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
          val crawled = crawledCount.get()
          val indexed = indexedCount.get()
          _state.update {
            it.copy(
              status = CrawlStatus.COMPLETED,
              pagesCrawled = crawled,
              pagesIndexed = indexed,
              pagesFailed = failedCount.get(),
              queueSize = queue.size,
              avgLatencyMs = if (crawled > 0) totalLatencyMs.get() / crawled else 0L,
              pagesPerSec = crawled * 1000.0 / elapsed,
              elapsedMs = elapsed,
              activeUrls = emptyList(),
              statusMessage = "Indexed $indexed pages in ${String.format("%.1f", elapsed / 1000.0)}s",
            )
          }
        } catch (_: kotlinx.coroutines.CancellationException) {
          tickerJob?.cancel()
          _state.update {
            it.copy(
              status = CrawlStatus.STOPPED,
              activeUrls = emptyList(),
              statusMessage = "Crawl stopped (${indexedCount.get()} indexed)",
            )
          }
        } catch (e: Exception) {
          tickerJob?.cancel()
          _state.update {
            it.copy(
              status = CrawlStatus.ERROR,
              activeUrls = emptyList(),
              statusMessage = "Crawler error: ${e.message ?: "unknown"}",
            )
          }
        }
      }
  }

  fun pauseCrawl() {
    if (_state.value.status == CrawlStatus.RUNNING) {
      pauseGate = CompletableDeferred()
      _state.update { it.copy(status = CrawlStatus.PAUSED, statusMessage = "Crawl paused") }
    }
  }

  fun resumeCrawl() {
    if (_state.value.status == CrawlStatus.PAUSED) {
      pauseGate?.complete(Unit)
      pauseGate = null
      _state.update { it.copy(status = CrawlStatus.RUNNING, statusMessage = "Resumed crawling...") }
    }
  }

  fun stopCrawl() {
    pauseGate?.complete(Unit)
    pauseGate = null
    crawlJob?.cancel()
    tickerJob?.cancel()
    crawlJob = null
    tickerJob = null
    if (_state.value.status == CrawlStatus.RUNNING || _state.value.status == CrawlStatus.PAUSED) {
      _state.update {
        it.copy(status = CrawlStatus.STOPPED, activeUrls = emptyList(), statusMessage = "Crawl stopped")
      }
    }
  }

  suspend fun crawlSinglePage(rawUrl: String): CrawledPageEntity? {
    val url = HtmlParser.normalizeSeedUrl(rawUrl)
    if (url.isBlank()) return null
    val outcome = fetchAndIndex(url, depth = 0)
    appendLog(outcome.log)
    return outcome.page
  }

  private data class FetchOutcome(
    val page: CrawledPageEntity?,
    val outlinks: List<String>,
    val log: CrawlLogEntry,
  )

  private suspend fun fetchAndIndex(url: String, depth: Int): FetchOutcome {
    val domain = HtmlParser.extractDomain(url)
    val startNs = System.nanoTime()
    return try {
      val request =
        Request.Builder()
          .url(url)
          .header("User-Agent", USER_AGENT)
          .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
          .header("Accept-Language", "en-US,en;q=0.9")
          .build()

      httpClient.newCall(request).execute().use { response ->
        val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
        val statusCode = response.code
        val contentType = response.header("Content-Type").orEmpty()

        if (!response.isSuccessful) {
          return FetchOutcome(
            page = null,
            outlinks = emptyList(),
            log =
              CrawlLogEntry(
                id = logIdSeq.getAndIncrement(),
                url = url,
                domain = domain,
                title = response.message.ifBlank { "HTTP $statusCode" },
                statusCode = statusCode,
                fetchTimeMs = elapsedMs,
                contentBytes = 0,
                linksFound = 0,
                depth = depth,
                error = "HTTP $statusCode",
              ),
          )
        }

        if (contentType.isNotBlank() && !contentType.contains("html", ignoreCase = true) && !contentType.contains("text", ignoreCase = true)) {
          return FetchOutcome(
            page = null,
            outlinks = emptyList(),
            log =
              CrawlLogEntry(
                id = logIdSeq.getAndIncrement(),
                url = url,
                domain = domain,
                title = "Skipped non-HTML ($contentType)",
                statusCode = statusCode,
                fetchTimeMs = elapsedMs,
                contentBytes = 0,
                linksFound = 0,
                depth = depth,
                error = "Non-HTML content",
              ),
          )
        }

        val finalUrl = response.request.url.toString()
        val rawBody = response.body?.string().orEmpty()
        val bytesCount = rawBody.toByteArray(Charsets.UTF_8).size
        val parsed = HtmlParser.parse(finalUrl, rawBody)

        val entity =
          CrawledPageEntity(
            url = finalUrl,
            domain = HtmlParser.extractDomain(finalUrl),
            title = parsed.title,
            snippet = parsed.description,
            bodyText = parsed.bodyText,
            canonicalUrl = parsed.canonicalUrl,
            faviconUrl = parsed.faviconUrl,
            imageUrl = parsed.ogImageUrl,
            statusCode = statusCode,
            contentType = contentType.substringBefore(';').ifBlank { "text/html" },
            contentBytes = bytesCount,
            fetchTimeMs = elapsedMs,
            wordCount = parsed.wordCount,
            outlinkCount = parsed.outlinks.size,
            depth = depth,
            crawledAt = System.currentTimeMillis(),
          )
        searchDao.upsertPage(entity)

        FetchOutcome(
          page = entity,
          outlinks = parsed.outlinks,
          log =
            CrawlLogEntry(
              id = logIdSeq.getAndIncrement(),
              url = finalUrl,
              domain = entity.domain,
              title = parsed.title,
              statusCode = statusCode,
              fetchTimeMs = elapsedMs,
              contentBytes = bytesCount,
              linksFound = parsed.outlinks.size,
              depth = depth,
            ),
        )
      }
    } catch (e: Exception) {
      val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
      FetchOutcome(
        page = null,
        outlinks = emptyList(),
        log =
          CrawlLogEntry(
            id = logIdSeq.getAndIncrement(),
            url = url,
            domain = domain,
            title = e.javaClass.simpleName,
            statusCode = 0,
            fetchTimeMs = elapsedMs,
            contentBytes = 0,
            linksFound = 0,
            depth = depth,
            error = e.message?.take(80) ?: "Connection failed",
          ),
      )
    }
  }

  private fun appendLog(entry: CrawlLogEntry) {
    _state.update { current ->
      val updated = listOf(entry) + current.logs.take(119)
      current.copy(logs = updated)
    }
  }

  companion object {
    const val USER_AGENT = "ZentroBot/1.0 (+https://zentro.mail/bot; Android)"

    fun createDefaultClient(): OkHttpClient {
      val dispatcher =
        Dispatcher().apply {
          maxRequests = 16
          maxRequestsPerHost = 6
        }
      return OkHttpClient.Builder()
        .dispatcher(dispatcher)
        .connectionPool(ConnectionPool(8, 2, TimeUnit.MINUTES))
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .retryOnConnectionFailure(true)
        .build()
    }
  }
}
