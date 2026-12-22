package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.SearchRepository
import com.example.data.crawler.HtmlParser
import com.example.data.local.BookmarkEntity
import com.example.data.local.CrawledPageEntity
import com.example.data.local.EmailAccountEntity
import com.example.data.local.EmailMessageEntity
import com.example.data.local.SearchDatabase
import com.example.data.local.SearchHistoryEntity
import com.example.data.model.AppScreen
import com.example.data.model.CrawlConfig
import com.example.data.model.CrawlState
import com.example.data.model.ImageResult
import com.example.data.model.InstantAnswer
import com.example.data.model.NewsResult
import com.example.data.model.SearchResult
import com.example.data.model.SearchSuggestion
import com.example.data.model.SearchTab
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SearchUiState(
  val backStack: List<AppScreen> = listOf(AppScreen.Home),
  val queryInput: String = "",
  val activeQuery: String = "",
  val activeTab: SearchTab = SearchTab.ALL,
  val isLoadingAll: Boolean = false,
  val isLoadingImages: Boolean = false,
  val isLoadingNews: Boolean = false,
  val isLoadingIndex: Boolean = false,
  val allResults: List<SearchResult> = emptyList(),
  val indexResults: List<SearchResult> = emptyList(),
  val imageResults: List<ImageResult> = emptyList(),
  val newsResults: List<NewsResult> = emptyList(),
  val instantAnswer: InstantAnswer? = null,
  val relatedQueries: List<String> = emptyList(),
  val suggestions: List<SearchSuggestion> = emptyList(),
  val showSuggestions: Boolean = false,
  val searchElapsedMs: Long = 0L,
  val hasLiveResults: Boolean = false,
  val darkModeOverride: Boolean? = null,
  val toastMessage: String? = null,
  val crawlConfig: CrawlConfig = CrawlConfig(),
  val isSinglePageCrawling: Boolean = false,
  val selectedImage: ImageResult? = null,
) {
  val currentScreen: AppScreen
    get() = backStack.lastOrNull() ?: AppScreen.Home
}

class SearchViewModel(application: Application) : AndroidViewModel(application) {

  private val dao = SearchDatabase.getInstance(application).searchDao()
  private val repository = SearchRepository(dao)

  private val _uiState = MutableStateFlow(SearchUiState())
  val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

  val crawlState: StateFlow<CrawlState> = repository.crawlState

  val crawledPages: StateFlow<List<CrawledPageEntity>> =
    repository.crawledPages.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val indexedCount: StateFlow<Int> =
    repository.indexedPageCount.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

  val avgFetchTimeMs: StateFlow<Double?> =
    repository.avgFetchTimeMs.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

  val searchHistory: StateFlow<List<SearchHistoryEntity>> =
    repository.searchHistory.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val bookmarks: StateFlow<List<BookmarkEntity>> =
    repository.bookmarks.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val emailAccounts: StateFlow<List<EmailAccountEntity>> =
    repository.emailAccounts.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val activeEmailAccount: StateFlow<EmailAccountEntity?> =
    repository.activeEmailAccount.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

  @OptIn(ExperimentalCoroutinesApi::class)
  val activeEmails: StateFlow<List<EmailMessageEntity>> =
    activeEmailAccount
      .flatMapLatest { acc -> if (acc != null) repository.observeEmails(acc.email) else flowOf(emptyList()) }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  @OptIn(ExperimentalCoroutinesApi::class)
  val unreadMailCount: StateFlow<Int> =
    activeEmailAccount
      .flatMapLatest { acc -> if (acc != null) repository.observeUnreadCount(acc.email) else flowOf(0) }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

  private val _mailError = MutableStateFlow<String?>(null)
  val mailError: StateFlow<String?> = _mailError.asStateFlow()

  private var suggestionJob: Job? = null
  private var searchJob: Job? = null
  private var imagesJob: Job? = null
  private var newsJob: Job? = null

  private var lastImagesQuery: String = ""
  private var lastNewsQuery: String = ""

  fun onQueryInputChange(newText: String, showDropdown: Boolean = true) {
    _uiState.update { it.copy(queryInput = newText, showSuggestions = showDropdown) }
    suggestionJob?.cancel()
    if (!showDropdown) return
    suggestionJob =
      viewModelScope.launch {
        delay(140)
        val items = repository.getSuggestions(newText)
        _uiState.update { it.copy(suggestions = items) }
      }
  }

  fun dismissSuggestions() {
    _uiState.update { it.copy(showSuggestions = false) }
  }

  fun focusSuggestions() {
    _uiState.update { it.copy(showSuggestions = true) }
    suggestionJob?.cancel()
    suggestionJob =
      viewModelScope.launch {
        val items = repository.getSuggestions(_uiState.value.queryInput)
        _uiState.update { it.copy(suggestions = items) }
      }
  }

  fun submitSearch(
    rawQuery: String = _uiState.value.queryInput,
    tab: SearchTab = SearchTab.ALL,
    feelingLucky: Boolean = false,
  ) {
    val trimmed = rawQuery.trim()
    if (trimmed.isEmpty()) return

    // Direct URL detection
    if (looksLikeUrl(trimmed) && !feelingLucky) {
      val target = HtmlParser.normalizeSeedUrl(trimmed)
      _uiState.update { it.copy(showSuggestions = false, queryInput = trimmed) }
      openUrl(target, HtmlParser.extractDomain(target))
      return
    }

    _uiState.update {
      val resultsScreen = AppScreen.Results(trimmed, tab)
      val newStack =
        if (it.currentScreen is AppScreen.Results) {
          it.backStack.dropLast(1) + resultsScreen
        } else {
          it.backStack + resultsScreen
        }
      it.copy(
        backStack = newStack,
        queryInput = trimmed,
        activeQuery = trimmed,
        activeTab = tab,
        showSuggestions = false,
        isLoadingAll = true,
        isLoadingIndex = true,
      )
    }

    lastImagesQuery = ""
    lastNewsQuery = ""

    searchJob?.cancel()
    searchJob =
      viewModelScope.launch {
        val response = repository.searchAll(trimmed)
        _uiState.update {
          it.copy(
            isLoadingAll = false,
            isLoadingIndex = false,
            allResults = response.results,
            indexResults = response.localResults,
            instantAnswer = response.instantAnswer,
            relatedQueries = response.relatedQueries,
            searchElapsedMs = response.elapsedMs,
            hasLiveResults = response.hasLiveResults,
          )
        }
        if (feelingLucky) {
          val first = response.results.firstOrNull()
          if (first != null) {
            openUrl(first.url, first.title)
          } else {
            showToast("No lucky match found yet — try crawling a site.")
          }
        }
      }

    if (tab == SearchTab.IMAGES) loadImagesFor(trimmed)
    if (tab == SearchTab.NEWS) loadNewsFor(trimmed)
  }

  fun selectTab(tab: SearchTab) {
    val query = _uiState.value.activeQuery
    _uiState.update { it.copy(activeTab = tab, showSuggestions = false) }
    if (query.isBlank()) return
    when (tab) {
      SearchTab.IMAGES -> if (lastImagesQuery != query) loadImagesFor(query)
      SearchTab.NEWS -> if (lastNewsQuery != query) loadNewsFor(query)
      SearchTab.INDEX -> {
        viewModelScope.launch {
          _uiState.update { it.copy(isLoadingIndex = true) }
          val local = repository.searchLocalIndex(query)
          _uiState.update { it.copy(isLoadingIndex = false, indexResults = local) }
        }
      }
      SearchTab.ALL -> Unit
    }
  }

  private fun loadImagesFor(query: String) {
    lastImagesQuery = query
    imagesJob?.cancel()
    _uiState.update { it.copy(isLoadingImages = true) }
    imagesJob =
      viewModelScope.launch {
        val images = repository.searchImages(query)
        _uiState.update { it.copy(isLoadingImages = false, imageResults = images) }
      }
  }

  private fun loadNewsFor(query: String) {
    lastNewsQuery = query
    newsJob?.cancel()
    _uiState.update { it.copy(isLoadingNews = true) }
    newsJob =
      viewModelScope.launch {
        val news = repository.searchNews(query)
        _uiState.update { it.copy(isLoadingNews = false, newsResults = news) }
      }
  }

  fun selectImageForPreview(image: ImageResult?) {
    _uiState.update { it.copy(selectedImage = image) }
  }

  // ---- Navigation ----
  fun navigateHome() {
    _uiState.update { it.copy(backStack = listOf(AppScreen.Home), showSuggestions = false) }
  }

  fun openCrawler(prefillUrl: String? = null) {
    _uiState.update {
      val updatedCfg =
        if (!prefillUrl.isNullOrBlank()) it.crawlConfig.copy(seedUrl = prefillUrl) else it.crawlConfig
      val stack =
        if (it.currentScreen == AppScreen.Crawler) it.backStack else it.backStack + AppScreen.Crawler
      it.copy(backStack = stack, crawlConfig = updatedCfg, showSuggestions = false)
    }
  }

  fun openHistory() {
    _uiState.update {
      val stack =
        if (it.currentScreen == AppScreen.History) it.backStack else it.backStack + AppScreen.History
      it.copy(backStack = stack, showSuggestions = false)
    }
  }

  fun openMail() {
    _mailError.value = null
    pushScreen(AppScreen.Mail)
  }

  fun openDrive() = pushScreen(AppScreen.Drive)

  fun openDocs() = pushScreen(AppScreen.Docs)

  fun openSheets() = pushScreen(AppScreen.Sheets)

  fun openCalendar() = pushScreen(AppScreen.Calendar)

  fun openKeep() = pushScreen(AppScreen.Keep)

  fun openPlay() = pushScreen(AppScreen.Play)

  private fun pushScreen(target: AppScreen) {
    _uiState.update {
      val stack =
        if (it.currentScreen == target) it.backStack else it.backStack + target
      it.copy(backStack = stack, showSuggestions = false)
    }
  }

  fun openUrl(url: String, title: String = "") {
    val safeUrl = HtmlParser.normalizeSeedUrl(url)
    _uiState.update {
      it.copy(
        backStack = it.backStack + AppScreen.WebViewer(safeUrl, title),
        showSuggestions = false,
      )
    }
  }

  fun navigateBack(): Boolean {
    val current = _uiState.value.backStack
    if (current.size <= 1) return false
    _uiState.update { it.copy(backStack = current.dropLast(1), showSuggestions = false) }
    return true
  }

  // ---- Crawler Controls ----
  fun updateCrawlConfig(config: CrawlConfig) {
    _uiState.update { it.copy(crawlConfig = config) }
  }

  fun startCrawl(overrideSeedUrl: String? = null) {
    val cfg =
      if (!overrideSeedUrl.isNullOrBlank()) {
        _uiState.value.crawlConfig.copy(seedUrl = overrideSeedUrl)
      } else {
        _uiState.value.crawlConfig
      }
    _uiState.update { it.copy(crawlConfig = cfg) }
    repository.startCrawl(cfg)
  }

  fun quickIndexStarterSites() {
    val starter =
      CrawlConfig(
        seedUrl = "https://en.wikipedia.org/wiki/Search_engine",
        maxPages = 20,
        maxDepth = 2,
        concurrency = 4,
        sameDomainOnly = true,
        respectRobotsTxt = true,
      )
    _uiState.update { it.copy(crawlConfig = starter) }
    repository.startCrawl(starter)
    openCrawler()
  }

  fun pauseCrawl() = repository.pauseCrawl()

  fun resumeCrawl() = repository.resumeCrawl()

  fun stopCrawl() = repository.stopCrawl()

  fun crawlSinglePage(url: String) {
    viewModelScope.launch {
      _uiState.update { it.copy(isSinglePageCrawling = true) }
      val page = repository.crawlSinglePage(url)
      _uiState.update { it.copy(isSinglePageCrawling = false) }
      if (page != null) {
        showToast("Indexed \"${page.title.take(36)}\" (${page.fetchTimeMs} ms)")
      } else {
        showToast("Could not index this page.")
      }
    }
  }

  fun deleteCrawledPage(url: String) {
    viewModelScope.launch {
      repository.deleteCrawledPage(url)
      showToast("Removed from index")
    }
  }

  fun clearIndex() {
    viewModelScope.launch {
      repository.stopCrawl()
      repository.clearIndex()
      showToast("Local search index cleared")
    }
  }

  // ---- History & Bookmarks ----
  fun deleteHistoryItem(query: String) {
    viewModelScope.launch { repository.deleteHistoryItem(query) }
  }

  fun clearHistory() {
    viewModelScope.launch {
      repository.clearHistory()
      showToast("Search history cleared")
    }
  }

  fun toggleBookmark(result: SearchResult) {
    val isSaved = bookmarks.value.any { it.url == result.url }
    viewModelScope.launch {
      repository.toggleBookmark(result, isSaved)
      showToast(if (isSaved) "Removed bookmark" else "Saved to bookmarks")
    }
  }

  fun removeBookmark(url: String) {
    viewModelScope.launch { repository.removeBookmark(url) }
  }

  // ---- Mr Mail Actions ----
  fun clearMailError() {
    _mailError.value = null
  }

  fun createMailAccount(username: String, displayName: String, password: String) {
    viewModelScope.launch {
      _mailError.value = null
      repository.createMailAccount(username, displayName, password)
        .onSuccess { acc -> showToast("Created ${acc.email}!") }
        .onFailure { err -> _mailError.value = err.message ?: "Could not create account." }
    }
  }

  fun signInMailAccount(email: String, password: String) {
    viewModelScope.launch {
      _mailError.value = null
      repository.signInMailAccount(email, password)
        .onSuccess { acc -> showToast("Signed in as ${acc.email}") }
        .onFailure { err -> _mailError.value = err.message ?: "Sign-in failed." }
    }
  }

  fun switchMailAccount(email: String) {
    viewModelScope.launch {
      repository.switchMailAccount(email)
      showToast("Switched to $email")
    }
  }

  fun signOutMailAccount() {
    viewModelScope.launch {
      repository.signOutMailAccount()
      showToast("Signed out of Zentro Mail")
    }
  }

  fun sendEmail(to: String, subject: String, body: String, draftId: Long? = null) {
    val sender = activeEmailAccount.value ?: return
    viewModelScope.launch {
      _mailError.value = null
      repository.sendEmail(sender, to, subject, body, draftId)
        .onSuccess { msg -> showToast(msg) }
        .onFailure { err -> _mailError.value = err.message ?: "Could not send message." }
    }
  }

  fun saveDraft(to: String, subject: String, body: String, draftId: Long = 0L) {
    val sender = activeEmailAccount.value ?: return
    viewModelScope.launch {
      repository.saveDraft(sender, to, subject, body, draftId)
      showToast("Draft saved")
    }
  }

  fun setEmailRead(id: Long, isRead: Boolean) {
    viewModelScope.launch { repository.setEmailRead(id, isRead) }
  }

  fun toggleEmailStar(id: Long, currentlyStarred: Boolean) {
    viewModelScope.launch { repository.setEmailStarred(id, !currentlyStarred) }
  }

  fun moveEmailToTrash(id: Long) {
    viewModelScope.launch {
      repository.moveEmailToFolder(id, "TRASH")
      showToast("Moved to Trash")
    }
  }

  fun restoreEmailToInbox(id: Long) {
    viewModelScope.launch {
      repository.moveEmailToFolder(id, "INBOX")
      showToast("Restored to Inbox")
    }
  }

  fun deleteEmailPermanently(id: Long) {
    viewModelScope.launch {
      repository.deleteEmailPermanently(id)
      showToast("Deleted permanently")
    }
  }

  // ---- Theme & Feedback ----
  fun toggleTheme(currentlyDark: Boolean) {
    _uiState.update { it.copy(darkModeOverride = !currentlyDark) }
  }

  fun showToast(message: String) {
    _uiState.update { it.copy(toastMessage = message) }
  }

  fun clearToast() {
    _uiState.update { it.copy(toastMessage = null) }
  }

  private fun looksLikeUrl(input: String): Boolean {
    if (input.contains(' ')) return false
    if (input.startsWith("https://", true) || input.startsWith("http://", true)) return true
    return Regex("^[a-zA-Z0-9-]+\\.(com|org|net|io|dev|edu|gov|co|ai)(/.*)?$").matches(input)
  }

  companion object {
    val TRENDING_TOPICS =
      listOf(
        "Web crawler architecture",
        "Android Jetpack Compose",
        "Space exploration news",
        "128 * 64 + sqrt(144)",
        "100 km to miles",
        "Quantum computing",
      )
  }
}
