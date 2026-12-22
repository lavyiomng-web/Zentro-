package com.example

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.auth.authStateFlow
import com.example.data.auth.performGoogleSignOut
import com.example.data.model.AppScreen
import com.example.data.model.CrawlStatus
import com.example.data.workspace.ZentroWorkspaceRepository
import com.example.ui.SearchViewModel
import com.example.ui.WorkspaceViewModel
import com.example.ui.screens.CrawlerScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MailScreen
import com.example.ui.screens.ResultsScreen
import com.example.ui.screens.WebViewerScreen
import com.example.ui.screens.ZentroAuthScreen
import com.example.ui.screens.ZentroCalendarScreen
import com.example.ui.screens.ZentroDocsScreen
import com.example.ui.screens.ZentroDriveScreen
import com.example.ui.screens.ZentroKeepScreen
import com.example.ui.screens.ZentroPlayScreen
import com.example.ui.screens.ZentroSheetsScreen
import com.example.ui.theme.SeeklyTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      ZentroRoot()
    }
  }
}

@Composable
fun ZentroRoot() {
  val authState = remember { Firebase.auth.authStateFlow() }
  val currentUser by authState.collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

  val user = currentUser
  if (user == null) {
    // Simple pure white modern theme on sign-in screen
    SeeklyTheme(darkTheme = false) {
      ZentroAuthScreen()
    }
  } else {
    key(user.uid) {
      ZentroAuthenticatedApp(user = user)
    }
  }
}

@Composable
fun ZentroAuthenticatedApp(
  user: FirebaseUser,
  vm: SearchViewModel = viewModel(),
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }

  val workspaceVm: WorkspaceViewModel =
    viewModel(
      key = user.uid,
      factory =
        viewModelFactory {
          initializer {
            WorkspaceViewModel(
              currentUserId = user.uid,
              workspaceRepo = ZentroWorkspaceRepository(context.applicationContext),
            )
          }
        },
    )

  val uiState by vm.uiState.collectAsStateWithLifecycle()
  val crawlState by vm.crawlState.collectAsStateWithLifecycle()
  val crawledPages by vm.crawledPages.collectAsStateWithLifecycle()
  val indexedCount by vm.indexedCount.collectAsStateWithLifecycle()
  val avgFetchTimeMs by vm.avgFetchTimeMs.collectAsStateWithLifecycle()
  val searchHistory by vm.searchHistory.collectAsStateWithLifecycle()
  val bookmarks by vm.bookmarks.collectAsStateWithLifecycle()
  val emailAccounts by vm.emailAccounts.collectAsStateWithLifecycle()
  val activeEmailAccount by vm.activeEmailAccount.collectAsStateWithLifecycle()
  val activeEmails by vm.activeEmails.collectAsStateWithLifecycle()
  val unreadMailCount by vm.unreadMailCount.collectAsStateWithLifecycle()
  val mailError by vm.mailError.collectAsStateWithLifecycle()

  val docs by workspaceVm.docs.collectAsStateWithLifecycle()
  val notes by workspaceVm.notes.collectAsStateWithLifecycle()
  val events by workspaceVm.events.collectAsStateWithLifecycle()
  val workspaceMessage by workspaceVm.workspaceMessage.collectAsStateWithLifecycle()
  val playQuery by workspaceVm.playQuery.collectAsStateWithLifecycle()
  val playApps by workspaceVm.playApps.collectAsStateWithLifecycle()
  val isLoadingPlay by workspaceVm.isLoadingPlay.collectAsStateWithLifecycle()

  val bookmarkedUrls = remember(bookmarks) { bookmarks.map { it.url }.toSet() }
  // Default to simple pure white light mode unless user toggles dark theme
  val isDark = uiState.darkModeOverride ?: false
  val snackbarHostState = remember { SnackbarHostState() }
  val noVoiceMsg = stringResource(R.string.no_voice_available)

  LaunchedEffect(activeEmailAccount?.email) {
    activeEmailAccount?.email?.let { workspaceVm.syncZentroEmail(it) }
  }

  val voiceLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
      if (result.resultCode == Activity.RESULT_OK) {
        val spoken =
          result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (!spoken.isNullOrBlank()) {
          vm.submitSearch(spoken)
        }
      }
    }

  val launchVoiceSearch: () -> Unit = {
    val intent =
      Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to search Zentro")
      }
    runCatching { voiceLauncher.launch(intent) }.onFailure { vm.showToast(noVoiceMsg) }
  }

  LaunchedEffect(uiState.toastMessage) {
    uiState.toastMessage?.let { msg ->
      snackbarHostState.showSnackbar(msg)
      vm.clearToast()
    }
  }

  LaunchedEffect(workspaceMessage) {
    workspaceMessage?.let { msg ->
      snackbarHostState.showSnackbar(msg)
      workspaceVm.clearMessage()
    }
  }

  SeeklyTheme(darkTheme = isDark) {
    Scaffold(
      snackbarHost = {
        SnackbarHost(
          hostState = snackbarHostState,
          modifier = Modifier.navigationBarsPadding(),
        )
      },
      modifier = Modifier.fillMaxSize(),
    ) { _ ->
      Box(modifier = Modifier.fillMaxSize()) {
        AnimatedContent(
          targetState = uiState.currentScreen,
          transitionSpec = { fadeIn() togetherWith fadeOut() },
          label = "zentro_screen_transition",
        ) { screen ->
          when (screen) {
            is AppScreen.Home -> {
              HomeScreen(
                query = uiState.queryInput,
                suggestions = uiState.suggestions,
                showSuggestions = uiState.showSuggestions,
                indexedCount = indexedCount,
                avgFetchTimeMs = avgFetchTimeMs,
                crawlState = crawlState,
                recentHistory = searchHistory,
                recentPages = crawledPages,
                activeAccount = activeEmailAccount,
                unreadMailCount = unreadMailCount,
                googleDisplayName = user.displayName,
                googleEmail = user.email,
                googlePhotoUrl = user.photoUrl?.toString(),
                isDark = isDark,
                onQueryChange = { vm.onQueryInputChange(it, showDropdown = true) },
                onSubmitSearch = { q, tab, lucky -> vm.submitSearch(q, tab, lucky) },
                onVoiceClick = launchVoiceSearch,
                onFocusChange = { focused ->
                  if (focused) vm.focusSuggestions() else vm.dismissSuggestions()
                },
                onDismissSuggestions = vm::dismissSuggestions,
                onOpenCrawler = { vm.openCrawler() },
                onQuickIndex = vm::quickIndexStarterSites,
                onOpenHistory = vm::openHistory,
                onOpenMail = vm::openMail,
                onOpenDrive = vm::openDrive,
                onOpenDocs = vm::openDocs,
                onOpenSheets = vm::openSheets,
                onOpenCalendar = vm::openCalendar,
                onOpenKeep = vm::openKeep,
                onOpenPlay = vm::openPlay,
                onOpenUrl = vm::openUrl,
                onToggleTheme = { vm.toggleTheme(isDark) },
                onGoogleSignOut = {
                  performGoogleSignOut(
                    credentialManager = credentialManager,
                    scope = scope,
                  )
                },
              )
            }

            is AppScreen.Results -> {
              ResultsScreen(
                uiState = uiState,
                bookmarkedUrls = bookmarkedUrls,
                isCrawling = crawlState.status == CrawlStatus.RUNNING,
                indexedCount = indexedCount,
                activeAccount = activeEmailAccount,
                unreadMailCount = unreadMailCount,
                googleDisplayName = user.displayName,
                googlePhotoUrl = user.photoUrl?.toString(),
                onQueryChange = { vm.onQueryInputChange(it, showDropdown = true) },
                onSubmitSearch = { q -> vm.submitSearch(q, uiState.activeTab) },
                onSelectTab = vm::selectTab,
                onVoiceClick = launchVoiceSearch,
                onFocusChange = { focused ->
                  if (focused) vm.focusSuggestions() else vm.dismissSuggestions()
                },
                onReturnHome = vm::navigateHome,
                onBack = { vm.navigateBack() },
                onOpenUrl = vm::openUrl,
                onOpenCrawler = { prefill -> vm.openCrawler(prefill) },
                onOpenMail = vm::openMail,
                onOpenDrive = vm::openDrive,
                onOpenDocs = vm::openDocs,
                onOpenSheets = vm::openSheets,
                onOpenCalendar = vm::openCalendar,
                onOpenKeep = vm::openKeep,
                onOpenPlay = vm::openPlay,
                onOpenHistory = vm::openHistory,
                onToggleBookmark = vm::toggleBookmark,
                onSelectImage = vm::selectImageForPreview,
              )
            }

            is AppScreen.Crawler -> {
              CrawlerScreen(
                config = uiState.crawlConfig,
                crawlState = crawlState,
                crawledPages = crawledPages,
                indexedCount = indexedCount,
                onConfigChange = vm::updateCrawlConfig,
                onStart = { vm.startCrawl() },
                onPause = vm::pauseCrawl,
                onResume = vm::resumeCrawl,
                onStop = vm::stopCrawl,
                onClearIndex = vm::clearIndex,
                onDeletePage = vm::deleteCrawledPage,
                onOpenUrl = vm::openUrl,
                onBack = { vm.navigateBack() },
              )
            }

            is AppScreen.WebViewer -> {
              WebViewerScreen(
                initialUrl = screen.url,
                initialTitle = screen.title,
                isSinglePageCrawling = uiState.isSinglePageCrawling,
                onCrawlCurrentPage = vm::crawlSinglePage,
                onClose = { vm.navigateBack() },
              )
            }

            is AppScreen.History -> {
              HistoryScreen(
                history = searchHistory,
                bookmarks = bookmarks,
                onRunSearch = { q -> vm.submitSearch(q) },
                onDeleteHistoryItem = vm::deleteHistoryItem,
                onClearHistory = vm::clearHistory,
                onOpenBookmark = vm::openUrl,
                onRemoveBookmark = vm::removeBookmark,
                onBack = { vm.navigateBack() },
              )
            }

            is AppScreen.Mail -> {
              MailScreen(
                accounts = emailAccounts,
                activeAccount = activeEmailAccount,
                emails = activeEmails,
                mailError = mailError,
                onClearError = vm::clearMailError,
                onCreateAccount = vm::createMailAccount,
                onSignIn = vm::signInMailAccount,
                onSwitchAccount = vm::switchMailAccount,
                onSignOut = vm::signOutMailAccount,
                onSendEmail = vm::sendEmail,
                onSaveDraft = vm::saveDraft,
                onSetRead = vm::setEmailRead,
                onToggleStar = vm::toggleEmailStar,
                onMoveToTrash = vm::moveEmailToTrash,
                onRestoreToInbox = vm::restoreEmailToInbox,
                onDeletePermanently = vm::deleteEmailPermanently,
                onBack = { vm.navigateBack() },
              )
            }

            is AppScreen.Drive -> {
              ZentroDriveScreen(
                docs = docs,
                notes = notes,
                events = events,
                bookmarks = bookmarks,
                crawledPages = crawledPages,
                onOpenDocs = vm::openDocs,
                onOpenKeep = vm::openKeep,
                onOpenCalendar = vm::openCalendar,
                onOpenSheets = vm::openSheets,
                onOpenUrl = vm::openUrl,
                onBack = { vm.navigateBack() },
              )
            }

            is AppScreen.Docs -> {
              ZentroDocsScreen(
                docs = docs,
                onSaveDoc = workspaceVm::saveDoc,
                onDeleteDoc = workspaceVm::deleteDoc,
                onBack = { vm.navigateBack() },
              )
            }

            is AppScreen.Sheets -> {
              ZentroSheetsScreen(
                onBack = { vm.navigateBack() },
              )
            }

            is AppScreen.Calendar -> {
              ZentroCalendarScreen(
                events = events,
                onAddEvent = workspaceVm::addEvent,
                onDeleteEvent = workspaceVm::deleteEvent,
                onBack = { vm.navigateBack() },
              )
            }

            is AppScreen.Keep -> {
              ZentroKeepScreen(
                notes = notes,
                onSaveNote = workspaceVm::saveNote,
                onTogglePin = workspaceVm::toggleNotePin,
                onDeleteNote = workspaceVm::deleteNote,
                onBack = { vm.navigateBack() },
              )
            }

            is AppScreen.Play -> {
              ZentroPlayScreen(
                query = playQuery,
                apps = playApps,
                isLoading = isLoadingPlay,
                onQueryChange = workspaceVm::updatePlayQuery,
                onSearch = workspaceVm::searchPlayApps,
                onOpenInWebViewer = vm::openUrl,
                onBack = { vm.navigateBack() },
              )
            }
          }
        }
      }
    }
  }
}
