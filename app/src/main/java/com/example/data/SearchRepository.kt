package com.example.data

import com.example.data.crawler.FastWebCrawler
import com.example.data.local.BookmarkEntity
import com.example.data.local.CrawledPageEntity
import com.example.data.local.EmailAccountEntity
import com.example.data.local.EmailMessageEntity
import com.example.data.local.SearchDao
import com.example.data.local.SearchHistoryEntity
import com.example.data.mail.MailAuthHelper
import com.example.data.model.CrawlConfig
import com.example.data.model.CrawlState
import com.example.data.model.ImageResult
import com.example.data.model.InstantAnswer
import com.example.data.model.NewsResult
import com.example.data.model.SearchResult
import com.example.data.model.SearchSuggestion
import com.example.data.search.InstantAnswerEngine
import com.example.data.search.LiveWebSearchClient
import com.example.data.search.LocalIndexRanker
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

data class HybridSearchResponse(
  val query: String,
  val results: List<SearchResult>,
  val localResults: List<SearchResult>,
  val instantAnswer: InstantAnswer?,
  val elapsedMs: Long,
  val relatedQueries: List<String>,
  val hasLiveResults: Boolean,
)

class SearchRepository(private val searchDao: SearchDao) {

  val crawler = FastWebCrawler(searchDao)
  private val liveClient = LiveWebSearchClient(crawler.httpClient)

  val crawledPages: Flow<List<CrawledPageEntity>> = searchDao.observeAllPages()
  val indexedPageCount: Flow<Int> = searchDao.observePageCount()
  val avgFetchTimeMs: Flow<Double?> = searchDao.observeAvgFetchTime()
  val searchHistory: Flow<List<SearchHistoryEntity>> = searchDao.observeSearchHistory(40)
  val bookmarks: Flow<List<BookmarkEntity>> = searchDao.observeBookmarks()
  val crawlState: StateFlow<CrawlState> = crawler.state

  suspend fun searchAll(rawQuery: String): HybridSearchResponse = coroutineScope {
    val query = rawQuery.trim()
    val startNs = System.nanoTime()

    val instantLocal = InstantAnswerEngine.evaluate(query)
    val localJob = async { searchLocalIndex(query) }
    val ddgHtmlJob = async { liveClient.searchDuckDuckGoHtml(query) }
    val wikiJob = async { liveClient.searchWikipedia(query) }
    val ddgApiJob = async { liveClient.searchDuckDuckGoInstant(query) }
    val hnJob = async { liveClient.searchHackerNews(query) }

    val localResults = localJob.await()
    val ddgHtml = ddgHtmlJob.await()
    val (wikiResults, wikiCard) = wikiJob.await()
    val (ddgResults, ddgCard) = ddgApiJob.await()
    val hnResults = hnJob.await()

    // Merge & deduplicate by normalized URL (preferring local indexed metadata if richer)
    val mergedMap = LinkedHashMap<String, SearchResult>()

    // 1. Prioritize high-scoring local crawled results first if strong match
    for (r in localResults.take(4)) {
      if (r.score >= 3.0) {
        mergedMap[normalizeKey(r.url)] = r
      }
    }
    // 2. Organic live web results
    for (r in ddgHtml) {
      mergedMap.putIfAbsent(normalizeKey(r.url), r)
    }
    // 3. Wikipedia authoritative articles
    for (r in wikiResults) {
      mergedMap.putIfAbsent(normalizeKey(r.url), r)
    }
    // 4. Remaining local index hits
    for (r in localResults) {
      mergedMap.putIfAbsent(normalizeKey(r.url), r)
    }
    // 5. DuckDuckGo related topics & HN discussions
    for (r in ddgResults) {
      mergedMap.putIfAbsent(normalizeKey(r.url), r)
    }
    for (r in hnResults) {
      mergedMap.putIfAbsent(normalizeKey(r.url), r)
    }

    val merged = mergedMap.values.toList()
    val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)

    // Save to history
    if (query.length >= 2) {
      searchDao.upsertHistory(
        SearchHistoryEntity(
          query = query,
          resultCount = merged.size,
          timestamp = System.currentTimeMillis(),
        )
      )
    }

    val related =
      buildRelatedQueries(query, wikiResults, ddgResults)

    HybridSearchResponse(
      query = query,
      results = merged,
      localResults = localResults,
      instantAnswer = instantLocal ?: wikiCard ?: ddgCard,
      elapsedMs = elapsedMs,
      relatedQueries = related,
      hasLiveResults = ddgHtml.isNotEmpty() || wikiResults.isNotEmpty() || ddgResults.isNotEmpty() || hnResults.isNotEmpty(),
    )
  }

  suspend fun searchLocalIndex(query: String): List<SearchResult> {
    val terms = LocalIndexRanker.tokenize(query)
    if (terms.isEmpty()) return emptyList()
    val candidateMap = LinkedHashMap<String, CrawledPageEntity>()
    for (term in terms.take(4)) {
      for (page in searchDao.searchPagesByTerm(term, limit = 80)) {
        candidateMap.putIfAbsent(page.url, page)
      }
    }
    if (candidateMap.isEmpty()) {
      return LocalIndexRanker.rankPages(query, searchDao.getRecentPages(limit = 100))
    }
    return LocalIndexRanker.rankPages(query, candidateMap.values.toList())
  }

  suspend fun searchImages(query: String): List<ImageResult> = coroutineScope {
    val remoteJob = async { liveClient.searchImages(query) }
    val localPagesJob = async { searchLocalIndex(query) }
    val remote = remoteJob.await()
    val localImages =
      localPagesJob
        .await()
        .filter { !it.thumbnailUrl.isNullOrBlank() && it.thumbnailUrl.startsWith("https://") }
        .map {
          ImageResult(
            id = "local_${it.url.hashCode()}",
            title = it.title,
            imageUrl = it.thumbnailUrl!!,
            thumbnailUrl = it.thumbnailUrl,
            sourceUrl = it.url,
            domain = it.domain,
          )
        }
    (localImages + remote).distinctBy { it.imageUrl }
  }

  suspend fun searchNews(query: String): List<NewsResult> = liveClient.searchNews(query)

  suspend fun getSuggestions(rawPrefix: String): List<SearchSuggestion> = coroutineScope {
    val prefix = rawPrefix.trim()
    if (prefix.isEmpty()) {
      return@coroutineScope searchDao.searchHistory("", limit = 6).map {
        SearchSuggestion(text = it.query, isHistory = true)
      }
    }
    val historyJob = async { searchDao.searchHistory(prefix, limit = 3) }
    val localJob = async { searchDao.searchPagesByTerm(prefix, limit = 3) }
    val remoteJob = async { liveClient.fetchAutocomplete(prefix) }

    val list = LinkedHashMap<String, SearchSuggestion>()
    for (h in historyJob.await()) {
      list[h.query.lowercase()] = SearchSuggestion(text = h.query, isHistory = true)
    }
    for (p in localJob.await()) {
      val clean = p.title.substringBefore(" - ").take(64)
      list.putIfAbsent(
        clean.lowercase(),
        SearchSuggestion(text = clean, isLocalPage = true, subtitle = p.domain),
      )
    }
    for (s in remoteJob.await()) {
      list.putIfAbsent(s.lowercase(), SearchSuggestion(text = s))
    }
    list.values.take(8).toList()
  }

  fun startCrawl(config: CrawlConfig) = crawler.startCrawl(config)

  fun pauseCrawl() = crawler.pauseCrawl()

  fun resumeCrawl() = crawler.resumeCrawl()

  fun stopCrawl() = crawler.stopCrawl()

  suspend fun crawlSinglePage(url: String): CrawledPageEntity? = crawler.crawlSinglePage(url)

  suspend fun deleteCrawledPage(url: String) = searchDao.deletePage(url)

  suspend fun clearIndex() = searchDao.clearAllPages()

  suspend fun deleteHistoryItem(query: String) = searchDao.deleteHistoryItem(query)

  suspend fun clearHistory() = searchDao.clearHistory()

  suspend fun toggleBookmark(result: SearchResult, isCurrentlyBookmarked: Boolean) {
    if (isCurrentlyBookmarked) {
      searchDao.deleteBookmark(result.url)
    } else {
      searchDao.upsertBookmark(
        BookmarkEntity(
          url = result.url,
          title = result.title,
          domain = result.domain,
          snippet = result.snippet,
        )
      )
    }
  }

  suspend fun removeBookmark(url: String) = searchDao.deleteBookmark(url)

  // ---- Zentro Mail (Local on-device @zentro.mail mailbox) ----
  val emailAccounts: Flow<List<EmailAccountEntity>> = searchDao.observeEmailAccounts()
  val activeEmailAccount: Flow<EmailAccountEntity?> = searchDao.observeActiveAccount()

  fun observeEmails(ownerEmail: String): Flow<List<EmailMessageEntity>> =
    searchDao.observeEmailsForOwner(ownerEmail)

  fun observeUnreadCount(ownerEmail: String): Flow<Int> =
    searchDao.observeUnreadCount(ownerEmail)

  suspend fun createMailAccount(
    rawUsername: String,
    displayName: String,
    password: String,
  ): Result<EmailAccountEntity> {
    val err = MailAuthHelper.validateUsername(rawUsername)
    if (err != null) return Result.failure(IllegalArgumentException(err))
    if (displayName.trim().length < 2) {
      return Result.failure(IllegalArgumentException("Enter your display name (at least 2 chars)."))
    }
    if (password.length < 4) {
      return Result.failure(IllegalArgumentException("Password must be at least 4 characters."))
    }
    val email = MailAuthHelper.normalizeEmail(rawUsername.substringBefore('@'))
    if (searchDao.getEmailAccount(email) != null) {
      return Result.failure(IllegalArgumentException("$email already exists on this device."))
    }
    val salt = MailAuthHelper.generateSalt()
    val hash = MailAuthHelper.hashPassword(password, salt)
    val account =
      EmailAccountEntity(
        email = email,
        displayName = displayName.trim(),
        passwordSalt = salt,
        passwordHash = hash,
        isActive = true,
      )
    searchDao.deactivateAllAccounts()
    searchDao.insertEmailAccount(account)

    // Deliver a genuine onboarding welcome note into the new local inbox
    searchDao.upsertEmail(
      EmailMessageEntity(
        ownerEmail = email,
        fromEmail = "welcome@zentro.mail",
        fromName = "Zentro Team",
        toEmail = email,
        subject = "Welcome to Zentro Mail, ${account.displayName}!",
        body =
          "Your personal Zentro Mail address ($email) is ready.\n\n" +
            "• This is a private, on-device mailbox stored locally inside Zentro.\n" +
            "• Send messages to yourself or any other @zentro.mail account created on this device.\n" +
            "• Compose, save drafts, star important threads, and search your mail seamlessly on laptop or mobile.",
        folder = "INBOX",
        isRead = false,
      )
    )
    return Result.success(account)
  }

  suspend fun signInMailAccount(
    rawEmail: String,
    password: String,
  ): Result<EmailAccountEntity> {
    val email = MailAuthHelper.normalizeEmail(rawEmail)
    val account =
      searchDao.getEmailAccount(email)
        ?: return Result.failure(IllegalArgumentException("No account found for $email."))
    if (!MailAuthHelper.verifyPassword(password, account.passwordSalt, account.passwordHash)) {
      return Result.failure(IllegalArgumentException("Incorrect password."))
    }
    searchDao.deactivateAllAccounts()
    searchDao.activateAccount(email)
    return Result.success(account.copy(isActive = true))
  }

  suspend fun switchMailAccount(email: String) {
    searchDao.deactivateAllAccounts()
    searchDao.activateAccount(email)
  }

  suspend fun signOutMailAccount() {
    searchDao.deactivateAllAccounts()
  }

  suspend fun sendEmail(
    sender: EmailAccountEntity,
    rawTo: String,
    subject: String,
    body: String,
    existingDraftId: Long? = null,
  ): Result<String> {
    val toEmail = MailAuthHelper.normalizeEmail(rawTo)
    if (rawTo.trim().isEmpty()) {
      return Result.failure(IllegalArgumentException("Enter a recipient address."))
    }
    val cleanSubject = subject.trim().ifBlank { "(No subject)" }
    val cleanBody = body.trim()
    val now = System.currentTimeMillis()

    if (existingDraftId != null && existingDraftId > 0L) {
      searchDao.deleteEmailPermanently(existingDraftId)
    }

    // Store in sender's Sent folder
    searchDao.upsertEmail(
      EmailMessageEntity(
        ownerEmail = sender.email,
        fromEmail = sender.email,
        fromName = sender.displayName,
        toEmail = toEmail,
        subject = cleanSubject,
        body = cleanBody,
        folder = "SENT",
        isRead = true,
        timestamp = now,
      )
    )

    // Deliver locally if recipient account exists on this device
    val recipient = searchDao.getEmailAccount(toEmail)
    val deliveredMsg =
      if (recipient != null) {
        searchDao.upsertEmail(
          EmailMessageEntity(
            ownerEmail = recipient.email,
            fromEmail = sender.email,
            fromName = sender.displayName,
            toEmail = recipient.email,
            subject = cleanSubject,
            body = cleanBody,
            folder = "INBOX",
            isRead = false,
            timestamp = now,
          )
        )
        "Delivered to $toEmail"
      } else {
        "Saved to Sent (local mailbox only — $toEmail not found on device)"
      }
    return Result.success(deliveredMsg)
  }

  suspend fun saveDraft(
    sender: EmailAccountEntity,
    rawTo: String,
    subject: String,
    body: String,
    existingDraftId: Long = 0L,
  ) {
    searchDao.upsertEmail(
      EmailMessageEntity(
        id = existingDraftId,
        ownerEmail = sender.email,
        fromEmail = sender.email,
        fromName = sender.displayName,
        toEmail = rawTo.trim(),
        subject = subject.trim().ifBlank { "(Draft)" },
        body = body,
        folder = "DRAFTS",
        isRead = true,
        timestamp = System.currentTimeMillis(),
      )
    )
  }

  suspend fun setEmailRead(id: Long, isRead: Boolean) = searchDao.setEmailRead(id, isRead)

  suspend fun setEmailStarred(id: Long, isStarred: Boolean) = searchDao.setEmailStarred(id, isStarred)

  suspend fun moveEmailToFolder(id: Long, folder: String) = searchDao.moveEmailToFolder(id, folder)

  suspend fun deleteEmailPermanently(id: Long) = searchDao.deleteEmailPermanently(id)

  private fun normalizeKey(url: String): String =
    url.lowercase().removePrefix("https://").removePrefix("http://").removePrefix("www.").trimEnd('/')

  private fun buildRelatedQueries(
    query: String,
    wiki: List<SearchResult>,
    ddg: List<SearchResult>,
  ): List<String> {
    val set = LinkedHashSet<String>()
    val qLower = query.lowercase()
    for (item in wiki.drop(1)) {
      val clean = item.title.substringBefore(" - Wikipedia").trim()
      if (clean.isNotBlank() && clean.lowercase() != qLower) set.add(clean)
      if (set.size >= 4) break
    }
    for (item in ddg) {
      val clean = item.title.trim()
      if (clean.length in 3..40 && clean.lowercase() != qLower) set.add(clean)
      if (set.size >= 6) break
    }
    if (set.size < 4) {
      listOf("$query tutorial", "$query news", "$query wikipedia", "how $query works").forEach {
        if (set.size < 6) set.add(it)
      }
    }
    return set.toList()
  }
}
