package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.EmailAccountEntity
import com.example.data.model.ImageResult
import com.example.data.model.InstantAnswer
import com.example.data.model.InstantAnswerKind
import com.example.data.model.NewsResult
import com.example.data.model.ResultSource
import com.example.data.model.SearchResult
import com.example.data.model.SearchTab
import com.example.ui.SearchUiState
import com.example.ui.components.AccountAvatarButton
import com.example.ui.components.AppsLauncherDialog
import com.example.ui.components.FaviconBadge
import com.example.ui.components.SeeklySearchBar
import com.example.ui.components.StatusPillBadge
import com.example.ui.components.ZentroWordmark
import com.example.ui.components.buildHighlightedSnippet
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.SeeklyThemeExtras

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ResultsScreen(
  uiState: SearchUiState,
  bookmarkedUrls: Set<String>,
  isCrawling: Boolean,
  indexedCount: Int,
  activeAccount: EmailAccountEntity?,
  unreadMailCount: Int,
  googleDisplayName: String?,
  googlePhotoUrl: String?,
  onQueryChange: (String) -> Unit,
  onSubmitSearch: (String) -> Unit,
  onSelectTab: (SearchTab) -> Unit,
  onVoiceClick: () -> Unit,
  onFocusChange: (Boolean) -> Unit,
  onReturnHome: () -> Unit,
  onBack: () -> Unit,
  onOpenUrl: (String, String) -> Unit,
  onOpenCrawler: (String?) -> Unit,
  onOpenMail: () -> Unit,
  onOpenDrive: () -> Unit,
  onOpenDocs: () -> Unit,
  onOpenSheets: () -> Unit,
  onOpenCalendar: () -> Unit,
  onOpenKeep: () -> Unit,
  onOpenPlay: () -> Unit,
  onOpenHistory: () -> Unit,
  onToggleBookmark: (SearchResult) -> Unit,
  onSelectImage: (ImageResult?) -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler {
    if (uiState.selectedImage != null) {
      onSelectImage(null)
    } else {
      onBack()
    }
  }

  val extended = SeeklyThemeExtras.colors
  var showAppsDialog by remember { mutableStateOf(false) }

  BoxWithConstraints(
    modifier =
      modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .statusBarsPadding()
        .navigationBarsPadding(),
  ) {
    val isDesktop = maxWidth >= 820.dp

    Column(modifier = Modifier.fillMaxSize()) {
      // ---- Sticky Top Search Header (Laptop & Mobile Responsive) ----
      Column(
        modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background),
      ) {
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .padding(start = if (isDesktop) 24.dp else 12.dp, end = if (isDesktop) 20.dp else 4.dp, top = 10.dp, bottom = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          ZentroWordmark(
            fontSize = if (isDesktop) 24.sp else 19.sp,
            compact = true,
            onClick = onReturnHome,
            modifier = Modifier.padding(end = if (isDesktop) 20.dp else 10.dp).testTag("results_wordmark"),
          )
          Box(modifier = Modifier.weight(1f).widthIn(max = 640.dp)) {
            SeeklySearchBar(
              query = uiState.queryInput,
              onQueryChange = onQueryChange,
              onSubmit = onSubmitSearch,
              onVoiceClick = onVoiceClick,
              suggestions = uiState.suggestions,
              showSuggestions = uiState.showSuggestions,
              onFocusChange = onFocusChange,
              onSuggestionFill = onQueryChange,
              compact = true,
            )
          }
          if (isDesktop) {
            Spacer(Modifier.weight(0.25f))
            IconButton(onClick = { onOpenCrawler(null) }) {
              Icon(
                imageVector = Icons.Rounded.Hub,
                contentDescription = stringResource(R.string.cd_crawler),
                tint = if (isCrawling) extended.greenStatus else MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            IconButton(onClick = { showAppsDialog = true }) {
              Icon(
                imageVector = Icons.Rounded.Apps,
                contentDescription = stringResource(R.string.cd_apps),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            AccountAvatarButton(
              account = activeAccount,
              unreadCount = unreadMailCount,
              googlePhotoUrl = googlePhotoUrl,
              googleDisplayName = googleDisplayName,
              onClick = onOpenMail,
            )
          } else {
            IconButton(
              onClick = { showAppsDialog = true },
              modifier = Modifier.testTag("results_apps_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Apps,
                contentDescription = stringResource(R.string.cd_apps),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }

        // ---- Filter Tabs with Classic Blue Underline ----
        LazyRow(
          modifier =
            Modifier.fillMaxWidth()
              .padding(start = if (isDesktop) 142.dp else 12.dp, end = 12.dp),
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          items(SearchTab.entries) { tab ->
            val selected = uiState.activeTab == tab
            Column(
              modifier =
                Modifier.clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                  .clickable { onSelectTab(tab) }
                  .padding(horizontal = 14.dp, vertical = 9.dp)
                  .testTag("tab_${tab.name.lowercase()}"),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Text(
                text = tab.label,
                style =
                  MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                  ),
                color = if (selected) MaterialTheme.colorScheme.primary else extended.mutedText,
              )
              Spacer(Modifier.height(6.dp))
              Box(
                modifier =
                  Modifier.height(3.dp)
                    .width(if (selected) 34.dp else 0.dp)
                    .clip(RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp))
                    .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent),
              )
            }
          }
        }

        HorizontalDivider(color = extended.outlineSubtle, thickness = 1.dp)

        val loadingAny =
          when (uiState.activeTab) {
            SearchTab.ALL -> uiState.isLoadingAll
            SearchTab.IMAGES -> uiState.isLoadingImages
            SearchTab.NEWS -> uiState.isLoadingNews
            SearchTab.INDEX -> uiState.isLoadingIndex
          }
        AnimatedVisibility(visible = loadingAny) {
          LinearProgressIndicator(
            modifier = Modifier.fillMaxWidth().height(2.dp),
            color = BrandBlue,
            trackColor = extended.outlineSubtle,
          )
        }
      }

      // ---- Tab Content ----
      when (uiState.activeTab) {
        SearchTab.ALL -> {
          AllResultsContent(
            query = uiState.activeQuery,
            results = uiState.allResults,
            instantAnswer = uiState.instantAnswer,
            elapsedMs = uiState.searchElapsedMs,
            hasLiveResults = uiState.hasLiveResults,
            relatedQueries = uiState.relatedQueries,
            isLoading = uiState.isLoadingAll,
            bookmarkedUrls = bookmarkedUrls,
            isDesktop = isDesktop,
            onOpenUrl = onOpenUrl,
            onOpenCrawler = onOpenCrawler,
            onToggleBookmark = onToggleBookmark,
            onRelatedClick = onSubmitSearch,
          )
        }
        SearchTab.INDEX -> {
          LocalIndexResultsContent(
            query = uiState.activeQuery,
            results = uiState.indexResults,
            isLoading = uiState.isLoadingIndex,
            bookmarkedUrls = bookmarkedUrls,
            onOpenUrl = onOpenUrl,
            onOpenCrawler = { onOpenCrawler(null) },
            onToggleBookmark = onToggleBookmark,
          )
        }
        SearchTab.IMAGES -> {
          ImagesTabContent(
            images = uiState.imageResults,
            isLoading = uiState.isLoadingImages,
            onImageClick = { onSelectImage(it) },
          )
        }
        SearchTab.NEWS -> {
          NewsTabContent(
            news = uiState.newsResults,
            isLoading = uiState.isLoadingNews,
            onOpenUrl = onOpenUrl,
          )
        }
      }
    }
  }

  // ---- Google-style 9-dot Apps Launcher ----
  if (showAppsDialog) {
    AppsLauncherDialog(
      unreadMailCount = unreadMailCount,
      indexedCount = indexedCount,
      onDismiss = { showAppsDialog = false },
      onOpenSearch = onReturnHome,
      onOpenImages = { onSelectTab(SearchTab.IMAGES) },
      onOpenNews = { onSelectTab(SearchTab.NEWS) },
      onOpenMail = onOpenMail,
      onOpenDrive = onOpenDrive,
      onOpenDocs = onOpenDocs,
      onOpenSheets = onOpenSheets,
      onOpenCalendar = onOpenCalendar,
      onOpenKeep = onOpenKeep,
      onOpenPlay = onOpenPlay,
      onOpenCrawler = { onOpenCrawler(null) },
      onOpenHistory = onOpenHistory,
    )
  }

  // ---- Full-screen Image Lightbox Dialog ----
  uiState.selectedImage?.let { img ->
    Dialog(
      onDismissRequest = { onSelectImage(null) },
      properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
      Box(
        modifier =
          Modifier.fillMaxSize()
            .background(Color.Black.copy(alpha = 0.94f))
            .statusBarsPadding()
            .navigationBarsPadding(),
      ) {
        IconButton(
          onClick = { onSelectImage(null) },
          modifier = Modifier.align(Alignment.TopEnd).padding(12.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = stringResource(R.string.cd_close),
            tint = Color.White,
          )
        }

        AsyncImage(
          model = img.imageUrl,
          contentDescription = img.title,
          contentScale = ContentScale.Fit,
          modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 72.dp),
        )

        Surface(
          color = Color(0xFF202124),
          shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
          modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = img.title,
                style = MaterialTheme.typography.titleSmall,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
              Spacer(Modifier.height(4.dp))
              Text(
                text =
                  if (img.width > 0 && img.height > 0) "${img.domain} · ${img.width}×${img.height}"
                  else img.domain,
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF9AA0A6),
              )
            }
            Spacer(Modifier.width(12.dp))
            Button(
              onClick = {
                onSelectImage(null)
                onOpenUrl(img.sourceUrl, img.title)
              },
            ) {
              Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(6.dp))
              Text("Visit")
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AllResultsContent(
  query: String,
  results: List<SearchResult>,
  instantAnswer: InstantAnswer?,
  elapsedMs: Long,
  hasLiveResults: Boolean,
  relatedQueries: List<String>,
  isLoading: Boolean,
  bookmarkedUrls: Set<String>,
  isDesktop: Boolean,
  onOpenUrl: (String, String) -> Unit,
  onOpenCrawler: (String?) -> Unit,
  onToggleBookmark: (SearchResult) -> Unit,
  onRelatedClick: (String) -> Unit,
) {
  val extended = SeeklyThemeExtras.colors

  if (isDesktop) {
    // Classic 2-Column Laptop Google SERP (Organic results left, Knowledge Panel right)
    Row(
      modifier = Modifier.fillMaxSize().padding(start = 136.dp, end = 28.dp),
      horizontalArrangement = Arrangement.spacedBy(36.dp),
      verticalAlignment = Alignment.Top,
    ) {
      LazyColumn(
        modifier = Modifier.weight(1f).widthIn(max = 660.dp),
        contentPadding = PaddingValues(bottom = 40.dp),
      ) {
        item {
          Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            val secs = String.format("%.2f", elapsedMs / 1000.0)
            Text(
              text =
                if (isLoading) "Searching live web & local index…"
                else "About ${results.size} results ($secs seconds)",
              style = MaterialTheme.typography.bodySmall,
              color = extended.mutedText,
            )
            if (!isLoading && results.isNotEmpty()) {
              StatusPillBadge(
                text = if (hasLiveResults) "LIVE + INDEX" else "LOCAL INDEX",
                containerColor = if (hasLiveResults) extended.blueBg else extended.greenBg,
                contentColor = if (hasLiveResults) MaterialTheme.colorScheme.primary else extended.greenStatus,
              )
            }
          }
        }

        if (!isLoading && results.isEmpty() && instantAnswer == null) {
          item {
            EmptyStateBlock(
              title = stringResource(R.string.empty_results_title),
              subtitle = stringResource(R.string.empty_results_subtitle),
              actionLabel = "Launch Crawler",
              onAction = { onOpenCrawler(null) },
            )
          }
        } else {
          items(results, key = { it.url }) { result ->
            SearchResultItem(
              result = result,
              query = query,
              isBookmarked = result.url in bookmarkedUrls,
              onClick = { onOpenUrl(result.url, result.title) },
              onBookmark = { onToggleBookmark(result) },
              onCrawlSite = { onOpenCrawler(result.url) },
              modifier = Modifier.fillMaxWidth(),
            )
          }
        }

        if (relatedQueries.isNotEmpty() && !isLoading) {
          item {
            RelatedSearchesBlock(relatedQueries = relatedQueries, onRelatedClick = onRelatedClick)
          }
        }
      }

      if (instantAnswer != null) {
        Column(modifier = Modifier.width(340.dp).padding(top = 40.dp)) {
          InstantAnswerCard(
            answer = instantAnswer,
            onOpenUrl = onOpenUrl,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      }
    }
  } else {
    // Clean Mobile single-column SERP
    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(bottom = 32.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      item {
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .widthIn(max = 680.dp)
              .padding(horizontal = 16.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          val secs = String.format("%.2f", elapsedMs / 1000.0)
          Text(
            text =
              if (isLoading) "Searching live web & local index…"
              else "${results.size} results ($secs seconds)",
            style = MaterialTheme.typography.bodySmall,
            color = extended.mutedText,
          )
          if (!isLoading && results.isNotEmpty()) {
            StatusPillBadge(
              text = if (hasLiveResults) "LIVE + INDEX" else "LOCAL INDEX",
              containerColor = if (hasLiveResults) extended.blueBg else extended.greenBg,
              contentColor = if (hasLiveResults) MaterialTheme.colorScheme.primary else extended.greenStatus,
            )
          }
        }
      }

      if (instantAnswer != null) {
        item {
          InstantAnswerCard(
            answer = instantAnswer,
            onOpenUrl = onOpenUrl,
            modifier =
              Modifier.fillMaxWidth()
                .widthIn(max = 680.dp)
                .padding(horizontal = 16.dp)
                .padding(bottom = 12.dp),
          )
        }
      }

      if (!isLoading && results.isEmpty() && instantAnswer == null) {
        item {
          EmptyStateBlock(
            title = stringResource(R.string.empty_results_title),
            subtitle = stringResource(R.string.empty_results_subtitle),
            actionLabel = "Launch Crawler",
            onAction = { onOpenCrawler(null) },
          )
        }
      } else {
        items(results, key = { it.url }) { result ->
          SearchResultItem(
            result = result,
            query = query,
            isBookmarked = result.url in bookmarkedUrls,
            onClick = { onOpenUrl(result.url, result.title) },
            onBookmark = { onToggleBookmark(result) },
            onCrawlSite = { onOpenCrawler(result.url) },
            modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
          )
          HorizontalDivider(
            color = extended.outlineSubtle,
            thickness = 6.dp,
            modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
          )
        }
      }

      if (relatedQueries.isNotEmpty() && !isLoading) {
        item {
          RelatedSearchesBlock(
            relatedQueries = relatedQueries,
            onRelatedClick = onRelatedClick,
            modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RelatedSearchesBlock(
  relatedQueries: List<String>,
  onRelatedClick: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val extended = SeeklyThemeExtras.colors
  Column(modifier = modifier.padding(horizontal = 16.dp, vertical = 20.dp)) {
    Text(
      text = stringResource(R.string.related_searches),
      style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
      color = MaterialTheme.colorScheme.onSurface,
    )
    Spacer(Modifier.height(12.dp))
    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      relatedQueries.forEach { related ->
        Surface(
          onClick = { onRelatedClick(related) },
          shape = RoundedCornerShape(22.dp),
          color =
            if (extended.isDark) MaterialTheme.colorScheme.surfaceContainer
            else Color(0xFFF1F3F4),
          modifier = Modifier.minimumInteractiveComponentSize(),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Search,
              contentDescription = null,
              tint = extended.mutedText,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = related,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun LocalIndexResultsContent(
  query: String,
  results: List<SearchResult>,
  isLoading: Boolean,
  bookmarkedUrls: Set<String>,
  onOpenUrl: (String, String) -> Unit,
  onOpenCrawler: () -> Unit,
  onToggleBookmark: (SearchResult) -> Unit,
) {
  val extended = SeeklyThemeExtras.colors
  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(bottom = 32.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    item {
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .widthIn(max = 680.dp)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.Storage,
          contentDescription = null,
          tint = extended.greenStatus,
          modifier = Modifier.size(16.dp),
        )
        Text(
          text =
            if (isLoading) "Searching local Room index…"
            else "${results.size} matches in crawled local index",
          style = MaterialTheme.typography.bodySmall,
          color = extended.mutedText,
        )
      }
    }

    if (!isLoading && results.isEmpty()) {
      item {
        EmptyStateBlock(
          title = stringResource(R.string.empty_index_title),
          subtitle = stringResource(R.string.empty_index_subtitle),
          actionLabel = "Crawl Web Pages",
          onAction = onOpenCrawler,
        )
      }
    } else {
      items(results, key = { it.url }) { result ->
        SearchResultItem(
          result = result,
          query = query,
          isBookmarked = result.url in bookmarkedUrls,
          onClick = { onOpenUrl(result.url, result.title) },
          onBookmark = { onToggleBookmark(result) },
          onCrawlSite = onOpenCrawler,
          modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
        )
        HorizontalDivider(
          color = extended.outlineSubtle,
          thickness = 1.dp,
          modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp).padding(horizontal = 16.dp),
        )
      }
    }
  }
}

@Composable
private fun ImagesTabContent(
  images: List<ImageResult>,
  isLoading: Boolean,
  onImageClick: (ImageResult) -> Unit,
) {
  val extended = SeeklyThemeExtras.colors
  when {
    isLoading && images.isEmpty() -> {
      Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
      }
    }
    images.isEmpty() -> {
      Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(
          text = "No images found for this query.",
          style = MaterialTheme.typography.bodyLarge,
          color = extended.mutedText,
        )
      }
    }
    else -> {
      LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 170.dp),
        contentPadding = PaddingValues(14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize(),
      ) {
        items(images, key = { it.id }) { img ->
          Column(
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable { onImageClick(img) },
          ) {
            AsyncImage(
              model = img.thumbnailUrl,
              contentDescription = img.title,
              contentScale = ContentScale.Crop,
              modifier =
                Modifier.fillMaxWidth()
                  .aspectRatio(1.2f)
                  .clip(RoundedCornerShape(12.dp))
                  .background(MaterialTheme.colorScheme.surfaceVariant),
            )
            Spacer(Modifier.height(6.dp))
            Text(
              text = img.domain,
              style = MaterialTheme.typography.labelSmall,
              color = extended.mutedText,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.padding(horizontal = 2.dp),
            )
            Text(
              text = img.title,
              style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.padding(horizontal = 2.dp, vertical = 2.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun NewsTabContent(
  news: List<NewsResult>,
  isLoading: Boolean,
  onOpenUrl: (String, String) -> Unit,
) {
  val extended = SeeklyThemeExtras.colors
  when {
    isLoading && news.isEmpty() -> {
      Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
      }
    }
    news.isEmpty() -> {
      Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(
          text = "No news headlines found.",
          style = MaterialTheme.typography.bodyLarge,
          color = extended.mutedText,
        )
      }
    }
    else -> {
      LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxSize(),
      ) {
        items(news, key = { it.url }) { article ->
          Surface(
            onClick = { onOpenUrl(article.url, article.title) },
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, extended.outlineSubtle),
            modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
          ) {
            Column(modifier = Modifier.padding(16.dp)) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Newspaper,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(16.dp),
                )
                Text(
                  text = article.sourceName,
                  style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = "· ${article.publishedTime}",
                  style = MaterialTheme.typography.labelSmall,
                  color = extended.mutedText,
                )
              }
              Spacer(Modifier.height(8.dp))
              Text(
                text = article.title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = extended.linkTitle,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
              )
              if (article.snippet.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                  text = article.snippet,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun InstantAnswerCard(
  answer: InstantAnswer,
  onOpenUrl: (String, String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val extended = SeeklyThemeExtras.colors
  val isCalc =
    answer.kind == InstantAnswerKind.CALCULATOR || answer.kind == InstantAnswerKind.UNIT_CONVERTER

  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(16.dp),
    color =
      if (isCalc) extended.blueBg.copy(alpha = if (extended.isDark) 0.55f else 0.7f)
      else MaterialTheme.colorScheme.surfaceVariant,
    border = BorderStroke(1.dp, extended.outlineSubtle),
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .let {
            if (!answer.sourceUrl.isNullOrBlank()) {
              it.clickable { onOpenUrl(answer.sourceUrl, answer.title) }
            } else {
              it
            }
          }
          .padding(16.dp),
    ) {
      if (!answer.imageUrl.isNullOrBlank()) {
        AsyncImage(
          model = answer.imageUrl,
          contentDescription = answer.title,
          contentScale = ContentScale.Crop,
          modifier =
            Modifier.fillMaxWidth()
              .height(140.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(MaterialTheme.colorScheme.surface),
        )
        Spacer(Modifier.height(12.dp))
      }
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Icon(
          imageVector = if (isCalc) Icons.Rounded.Calculate else Icons.Rounded.Public,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(16.dp),
        )
        Text(
          text = answer.sourceLabel.ifBlank { "Instant Answer" },
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.primary,
        )
      }
      Spacer(Modifier.height(6.dp))
      if (answer.subtitle.isNotBlank()) {
        Text(
          text = answer.subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = extended.mutedText,
        )
      }
      Text(
        text = answer.title,
        style =
          if (isCalc) MaterialTheme.typography.headlineMedium.copy(fontSize = 28.sp)
          else MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onSurface,
      )
      if (answer.body.isNotBlank() && !isCalc) {
        Spacer(Modifier.height(6.dp))
        Text(
          text = answer.body,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 6,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
private fun SearchResultItem(
  result: SearchResult,
  query: String,
  isBookmarked: Boolean,
  onClick: () -> Unit,
  onBookmark: () -> Unit,
  onCrawlSite: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val extended = SeeklyThemeExtras.colors
  Column(
    modifier =
      modifier
        .clickable(onClick = onClick)
        .padding(start = 16.dp, end = 8.dp, top = 14.dp, bottom = 14.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      FaviconBadge(faviconUrl = result.faviconUrl, domain = result.domain)
      Spacer(Modifier.width(10.dp))
      Column(modifier = Modifier.weight(1f)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = result.siteName,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          when (result.source) {
            ResultSource.LOCAL_INDEX ->
              StatusPillBadge(
                text = "INDEXED",
                containerColor = extended.greenBg,
                contentColor = extended.greenStatus,
              )
            ResultSource.WIKIPEDIA ->
              StatusPillBadge(
                text = "WIKI",
                containerColor = extended.blueBg,
                contentColor = MaterialTheme.colorScheme.primary,
              )
            ResultSource.HACKER_NEWS ->
              StatusPillBadge(
                text = "HN",
                containerColor = extended.amberBg,
                contentColor = extended.amberStatus,
              )
            else -> Unit
          }
        }
        Text(
          text = result.displayUrl,
          style = MaterialTheme.typography.bodySmall,
          color = extended.mutedText,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      IconButton(onClick = onBookmark) {
        Icon(
          imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
          contentDescription = stringResource(R.string.cd_bookmark),
          tint = if (isBookmarked) MaterialTheme.colorScheme.primary else extended.mutedText,
          modifier = Modifier.size(20.dp),
        )
      }
      IconButton(onClick = onCrawlSite) {
        Icon(
          imageVector = Icons.Rounded.Hub,
          contentDescription = stringResource(R.string.cd_crawl_page),
          tint = extended.mutedText,
          modifier = Modifier.size(18.dp),
        )
      }
    }

    Spacer(Modifier.height(6.dp))

    Row(
      modifier = Modifier.fillMaxWidth().padding(end = 8.dp),
      verticalAlignment = Alignment.Top,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = result.title,
          style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Normal),
          color = extended.linkTitle,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(4.dp))
        Text(
          text = buildHighlightedSnippet(result.snippet, query),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 3,
          overflow = TextOverflow.Ellipsis,
        )
        if (result.latencyMs != null && result.wordCount != null) {
          Spacer(Modifier.height(6.dp))
          Text(
            text = "Crawled in ${result.latencyMs}ms · ${result.wordCount} words",
            style = MaterialTheme.typography.labelSmall,
            color = extended.greenStatus,
          )
        }
      }
      if (!result.thumbnailUrl.isNullOrBlank()) {
        Spacer(Modifier.width(12.dp))
        AsyncImage(
          model = result.thumbnailUrl,
          contentDescription = result.title,
          contentScale = ContentScale.Crop,
          modifier =
            Modifier.size(72.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(MaterialTheme.colorScheme.surfaceVariant),
        )
      }
    }
  }
}

@Composable
private fun EmptyStateBlock(
  title: String,
  subtitle: String,
  actionLabel: String,
  onAction: () -> Unit,
) {
  val extended = SeeklyThemeExtras.colors
  Column(
    modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 56.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Box(
      modifier =
        Modifier.size(64.dp)
          .clip(CircleShape)
          .background(MaterialTheme.colorScheme.surfaceVariant),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = Icons.Rounded.SearchOff,
        contentDescription = null,
        tint = extended.mutedText,
        modifier = Modifier.size(30.dp),
      )
    }
    Spacer(Modifier.height(16.dp))
    Text(
      text = title,
      style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
      color = MaterialTheme.colorScheme.onSurface,
    )
    Spacer(Modifier.height(6.dp))
    Text(
      text = subtitle,
      style = MaterialTheme.typography.bodyMedium,
      color = extended.mutedText,
    )
    Spacer(Modifier.height(18.dp))
    Button(onClick = onAction) {
      Icon(Icons.Rounded.Hub, contentDescription = null, modifier = Modifier.size(18.dp))
      Spacer(Modifier.width(8.dp))
      Text(actionLabel)
    }
  }
}
