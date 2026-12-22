package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Shop
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.CrawledPageEntity
import com.example.data.local.EmailAccountEntity
import com.example.data.local.SearchHistoryEntity
import com.example.data.model.CrawlState
import com.example.data.model.CrawlStatus
import com.example.data.model.SearchSuggestion
import com.example.data.model.SearchTab
import com.example.ui.SearchViewModel
import com.example.ui.components.AccountAvatarButton
import com.example.ui.components.AppsLauncherDialog
import com.example.ui.components.FaviconBadge
import com.example.ui.components.SeeklySearchBar
import com.example.ui.components.ZentroWordmark
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandGreen
import com.example.ui.theme.BrandRed
import com.example.ui.theme.BrandYellow
import com.example.ui.theme.SeeklyThemeExtras

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
  query: String,
  suggestions: List<SearchSuggestion>,
  showSuggestions: Boolean,
  indexedCount: Int,
  avgFetchTimeMs: Double?,
  crawlState: CrawlState,
  recentHistory: List<SearchHistoryEntity>,
  recentPages: List<CrawledPageEntity>,
  activeAccount: EmailAccountEntity?,
  unreadMailCount: Int,
  googleDisplayName: String?,
  googleEmail: String?,
  googlePhotoUrl: String?,
  isDark: Boolean,
  onQueryChange: (String) -> Unit,
  onSubmitSearch: (String, SearchTab, Boolean) -> Unit,
  onVoiceClick: () -> Unit,
  onFocusChange: (Boolean) -> Unit,
  onDismissSuggestions: () -> Unit,
  onOpenCrawler: () -> Unit,
  onQuickIndex: () -> Unit,
  onOpenHistory: () -> Unit,
  onOpenMail: () -> Unit,
  onOpenDrive: () -> Unit,
  onOpenDocs: () -> Unit,
  onOpenSheets: () -> Unit,
  onOpenCalendar: () -> Unit,
  onOpenKeep: () -> Unit,
  onOpenPlay: () -> Unit,
  onOpenUrl: (String, String) -> Unit,
  onToggleTheme: () -> Unit,
  onGoogleSignOut: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val extended = SeeklyThemeExtras.colors
  val isCrawling = crawlState.status == CrawlStatus.RUNNING
  var showAppsDialog by remember { mutableStateOf(false) }
  var showAccountMenu by remember { mutableStateOf(false) }

  BoxWithConstraints(
    modifier =
      modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .clickable(
          indication = null,
          interactionSource = remember { MutableInteractionSource() },
        ) {
          onDismissSuggestions()
        },
  ) {
    val isWide = maxWidth >= 700.dp
    val contentMaxWidth = if (isWide) 680.dp else 600.dp

    Column(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
      // ---- Google-style Responsive Web Header ----
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = if (isWide) 24.dp else 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        // Left links (Desktop shows quick nav links; Mobile stays clean)
        Row(verticalAlignment = Alignment.CenterVertically) {
          if (isWide) {
            TextButton(onClick = onOpenCrawler) {
              Text(
                text = "Crawler",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            TextButton(onClick = onOpenHistory) {
              Text(
                text = "History",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          } else {
            TextButton(
              onClick = { onSubmitSearch(query.ifBlank { "latest technology" }, SearchTab.IMAGES, false) },
              modifier = Modifier.testTag("home_images_link"),
            ) {
              Text(
                text = stringResource(R.string.tab_images),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            TextButton(
              onClick = { onSubmitSearch(query.ifBlank { "technology news" }, SearchTab.NEWS, false) },
              modifier = Modifier.testTag("home_news_link"),
            ) {
              Text(
                text = stringResource(R.string.tab_news),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }

        // Right Google-style controls: Mr Mail, Images (wide), Theme, Apps Grid, Account Avatar
        Row(verticalAlignment = Alignment.CenterVertically) {
          TextButton(
            onClick = onOpenMail,
            modifier = Modifier.testTag("home_mail_link"),
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Text(
                text = stringResource(R.string.tab_mail),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              if (unreadMailCount > 0) {
                Spacer(Modifier.width(4.dp))
                Box(
                  modifier = Modifier.size(7.dp).clip(CircleShape).background(Color(0xFFEA4335)),
                )
              }
            }
          }

          if (isWide) {
            TextButton(
              onClick = { onSubmitSearch(query.ifBlank { "latest technology" }, SearchTab.IMAGES, false) },
              modifier = Modifier.testTag("home_images_link"),
            ) {
              Text(
                text = stringResource(R.string.tab_images),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            TextButton(
              onClick = { onSubmitSearch(query.ifBlank { "technology news" }, SearchTab.NEWS, false) },
              modifier = Modifier.testTag("home_news_link"),
            ) {
              Text(
                text = stringResource(R.string.tab_news),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          IconButton(
            onClick = onToggleTheme,
            modifier = Modifier.testTag("home_theme_button"),
          ) {
            Icon(
              imageVector = if (isDark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
              contentDescription = stringResource(R.string.cd_toggle_theme),
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          IconButton(
            onClick = { showAppsDialog = true },
            modifier = Modifier.testTag("home_apps_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Apps,
              contentDescription = stringResource(R.string.cd_apps),
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          Box {
            AccountAvatarButton(
              account = activeAccount,
              unreadCount = unreadMailCount,
              googlePhotoUrl = googlePhotoUrl,
              googleDisplayName = googleDisplayName,
              onClick = { showAccountMenu = true },
            )
            DropdownMenu(expanded = showAccountMenu, onDismissRequest = { showAccountMenu = false }) {
              Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                Text(
                  text = googleDisplayName?.ifBlank { "Zentro User" } ?: "Zentro User",
                  style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                )
                if (!googleEmail.isNullOrBlank()) {
                  Text(
                    text = googleEmail,
                    style = MaterialTheme.typography.bodySmall,
                    color = extended.mutedText,
                  )
                }
                if (activeAccount != null) {
                  Text(
                    text = activeAccount.email,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                  )
                }
              }
              HorizontalDivider()
              DropdownMenuItem(
                text = { Text("Zentro Mail") },
                leadingIcon = { Icon(Icons.Rounded.Mail, contentDescription = null) },
                onClick = {
                  showAccountMenu = false
                  onOpenMail()
                },
              )
              DropdownMenuItem(
                text = { Text("Zentro Drive") },
                leadingIcon = { Icon(Icons.Rounded.FolderOpen, contentDescription = null) },
                onClick = {
                  showAccountMenu = false
                  onOpenDrive()
                },
              )
              DropdownMenuItem(
                text = { Text("Sign out of Google") },
                leadingIcon = { Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null) },
                onClick = {
                  showAccountMenu = false
                  onGoogleSignOut()
                },
              )
            }
          }
        }
      }

      // ---- Main Scrollable Canvas ----
      LazyColumn(
        modifier = Modifier.weight(1f).fillMaxWidth(),
        contentPadding = PaddingValues(bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        item {
          Column(
            modifier =
              Modifier.fillMaxWidth()
                .widthIn(max = contentMaxWidth)
                .padding(horizontal = if (isWide) 28.dp else 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Spacer(Modifier.height(if (isWide) 76.dp else 44.dp))

            ZentroWordmark(
              fontSize = if (isWide) 60.sp else 46.sp,
            )

            Spacer(Modifier.height(if (isWide) 30.dp else 24.dp))

            SeeklySearchBar(
              query = query,
              onQueryChange = onQueryChange,
              onSubmit = { q -> onSubmitSearch(q, SearchTab.ALL, false) },
              onVoiceClick = onVoiceClick,
              suggestions = suggestions,
              showSuggestions = showSuggestions,
              onFocusChange = onFocusChange,
              onSuggestionFill = { text -> onQueryChange(text) },
            )

            Spacer(Modifier.height(22.dp))

            Row(
              horizontalArrangement = Arrangement.spacedBy(12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Surface(
                onClick = {
                  if (query.isNotBlank()) onSubmitSearch(query, SearchTab.ALL, false)
                },
                shape = RoundedCornerShape(6.dp),
                color =
                  if (extended.isDark) MaterialTheme.colorScheme.surfaceContainer
                  else Color(0xFFF8F9FA),
                border = BorderStroke(1.dp, extended.outlineSubtle),
                modifier = Modifier.minimumInteractiveComponentSize().testTag("mrsearcher_search_button"),
              ) {
                Text(
                  text = stringResource(R.string.btn_seekly_search),
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.onSurface,
                  modifier = Modifier.padding(horizontal = 20.dp, vertical = 11.dp),
                )
              }

              Surface(
                onClick = {
                  val target = query.ifBlank { SearchViewModel.TRENDING_TOPICS.first() }
                  onSubmitSearch(target, SearchTab.ALL, true)
                },
                shape = RoundedCornerShape(6.dp),
                color =
                  if (extended.isDark) MaterialTheme.colorScheme.surfaceContainer
                  else Color(0xFFF8F9FA),
                border = BorderStroke(1.dp, extended.outlineSubtle),
                modifier = Modifier.minimumInteractiveComponentSize().testTag("feeling_lucky_button"),
              ) {
                Text(
                  text = stringResource(R.string.btn_feeling_lucky),
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.onSurface,
                  modifier = Modifier.padding(horizontal = 20.dp, vertical = 11.dp),
                )
              }
            }

            Spacer(Modifier.height(22.dp))

            // Quick status pills row (Crawler + Mr Mail)
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Surface(
                onClick = { if (indexedCount == 0 && !isCrawling) onQuickIndex() else onOpenCrawler() },
                shape = RoundedCornerShape(50),
                color =
                  if (isCrawling) extended.greenBg
                  else extended.blueBg.copy(alpha = if (extended.isDark) 0.7f else 0.65f),
                modifier = Modifier.testTag("crawler_status_pill"),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                  Icon(
                    imageVector = if (isCrawling) Icons.Rounded.Bolt else Icons.Rounded.RocketLaunch,
                    contentDescription = null,
                    tint = if (isCrawling) extended.greenStatus else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                  )
                  val statusLabel =
                    when {
                      isCrawling ->
                        "Crawling… ${crawlState.pagesIndexed}/${crawlState.targetPages} (${String.format("%.1f", crawlState.pagesPerSec)} p/s)"
                      indexedCount > 0 -> {
                        val avg = avgFetchTimeMs?.toInt()
                        if (avg != null) "$indexedCount indexed · ${avg}ms"
                        else "$indexedCount indexed"
                      }
                      else -> "Fast Web Crawler"
                    }
                  Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isCrawling) extended.greenStatus else MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }

              Surface(
                onClick = onOpenMail,
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, extended.outlineSubtle),
                modifier = Modifier.testTag("mail_status_pill"),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Mail,
                    contentDescription = null,
                    tint = if (activeAccount != null) BrandGreen else BrandBlue,
                    modifier = Modifier.size(16.dp),
                  )
                  Text(
                    text = activeAccount?.email ?: "Create @zentro.mail",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }

            Spacer(Modifier.height(22.dp))

            // ---- Zentro Workspace Quick Launcher Row ----
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
              verticalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              listOf(
                Triple("Zentro Drive", Icons.Rounded.FolderOpen to BrandBlue, onOpenDrive),
                Triple("Zentro Docs", Icons.Rounded.Description to BrandBlue, onOpenDocs),
                Triple("Zentro Sheets", Icons.Rounded.TableChart to BrandGreen, onOpenSheets),
                Triple("Zentro Calendar", Icons.Rounded.CalendarMonth to BrandRed, onOpenCalendar),
                Triple("Zentro Keep", Icons.Rounded.Lightbulb to BrandYellow, onOpenKeep),
                Triple("Zentro Play", Icons.Rounded.Shop to BrandGreen, onOpenPlay),
              ).forEach { (label, iconPair, action) ->
                Surface(
                  onClick = action,
                  shape = RoundedCornerShape(14.dp),
                  color = MaterialTheme.colorScheme.surface,
                  border = BorderStroke(1.dp, extended.outlineSubtle),
                  modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Icon(
                      imageVector = iconPair.first,
                      contentDescription = label,
                      tint = iconPair.second,
                      modifier = Modifier.size(16.dp),
                    )
                    Text(
                      text = label.removePrefix("Zentro "),
                      style = MaterialTheme.typography.labelMedium,
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                  }
                }
              }
            }

            Spacer(Modifier.height(28.dp))
          }
        }

        // ---- Trending Searches ----
        item {
          Column(
            modifier =
              Modifier.fillMaxWidth()
                .widthIn(max = contentMaxWidth)
                .padding(horizontal = if (isWide) 28.dp else 20.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.TrendingUp,
                contentDescription = null,
                tint = extended.mutedText,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = stringResource(R.string.trending_topics),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Spacer(Modifier.height(10.dp))
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              SearchViewModel.TRENDING_TOPICS.forEach { topic ->
                Surface(
                  onClick = { onSubmitSearch(topic, SearchTab.ALL, false) },
                  shape = RoundedCornerShape(20.dp),
                  color =
                    if (extended.isDark) MaterialTheme.colorScheme.surfaceContainer
                    else MaterialTheme.colorScheme.surfaceVariant,
                  border = BorderStroke(1.dp, extended.outlineSubtle),
                  modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                  Text(
                    text = topic,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                  )
                }
              }
            }
          }
        }

        // ---- Recent Searches ----
        if (recentHistory.isNotEmpty()) {
          item {
            Column(
              modifier =
                Modifier.fillMaxWidth()
                  .widthIn(max = contentMaxWidth)
                  .padding(horizontal = if (isWide) 28.dp else 20.dp)
                  .padding(top = 26.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = stringResource(R.string.recent_searches),
                  style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton(
                  onClick = onOpenHistory,
                  colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.primary),
                ) {
                  Text("See all", style = MaterialTheme.typography.labelMedium)
                }
              }
              Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, extended.outlineSubtle),
              ) {
                Column {
                  recentHistory.take(4).forEachIndexed { idx, entry ->
                    Row(
                      modifier =
                        Modifier.fillMaxWidth()
                          .clickable { onSubmitSearch(entry.query, SearchTab.ALL, false) }
                          .padding(horizontal = 16.dp, vertical = 13.dp),
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = null,
                        tint = extended.mutedText,
                        modifier = Modifier.size(18.dp),
                      )
                      Spacer(Modifier.width(12.dp))
                      Text(
                        text = entry.query,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                      )
                      Icon(
                        imageVector = Icons.Rounded.NorthEast,
                        contentDescription = null,
                        tint = extended.mutedText,
                        modifier = Modifier.size(16.dp),
                      )
                    }
                    if (idx < recentHistory.take(4).lastIndex) {
                      HorizontalDivider(
                        color = extended.outlineSubtle,
                        modifier = Modifier.padding(start = 46.dp),
                      )
                    }
                  }
                }
              }
            }
          }
        }

        // ---- Recently Indexed Pages ----
        if (recentPages.isNotEmpty()) {
          item {
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .widthIn(max = contentMaxWidth)
                  .padding(horizontal = if (isWide) 28.dp else 20.dp)
                  .padding(top = 26.dp, bottom = 10.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = stringResource(R.string.top_indexed),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              TextButton(onClick = onOpenCrawler) {
                Text("Manage index", style = MaterialTheme.typography.labelMedium)
              }
            }
          }

          items(recentPages.take(5), key = { it.url }) { page ->
            Surface(
              onClick = { onOpenUrl(page.url, page.title) },
              shape = RoundedCornerShape(14.dp),
              color = MaterialTheme.colorScheme.surface,
              border = BorderStroke(1.dp, extended.outlineSubtle),
              modifier =
                Modifier.fillMaxWidth()
                  .widthIn(max = contentMaxWidth)
                  .padding(horizontal = if (isWide) 28.dp else 20.dp, vertical = 4.dp),
            ) {
              Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                FaviconBadge(faviconUrl = page.faviconUrl, domain = page.domain)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = page.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                    color = extended.linkTitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Spacer(Modifier.height(2.dp))
                  Text(
                    text = "${page.domain} · ${page.fetchTimeMs}ms · ${page.wordCount} words",
                    style = MaterialTheme.typography.labelSmall,
                    color = extended.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }
          }
        }
      }

      // ---- Classic Google-style Web Footer Bar ----
      Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column {
          HorizontalDivider(color = extended.outlineSubtle)
          if (isWide) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 28.dp, vertical = 12.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "Zentro · Search · Mail · Workspace · Play",
                style = MaterialTheme.typography.bodySmall,
                color = extended.mutedText,
              )
              Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                Text(
                  text = "Zentro Mail",
                  style = MaterialTheme.typography.bodySmall,
                  color = extended.mutedText,
                  modifier = Modifier.clickable(onClick = onOpenMail),
                )
                Text(
                  text = "Zentro Play",
                  style = MaterialTheme.typography.bodySmall,
                  color = extended.mutedText,
                  modifier = Modifier.clickable(onClick = onOpenPlay),
                )
                Text(
                  text = "Zentro Crawler",
                  style = MaterialTheme.typography.bodySmall,
                  color = extended.mutedText,
                  modifier = Modifier.clickable(onClick = onOpenCrawler),
                )
                Text(
                  text = "History",
                  style = MaterialTheme.typography.bodySmall,
                  color = extended.mutedText,
                  modifier = Modifier.clickable(onClick = onOpenHistory),
                )
              }
            }
          } else {
            Text(
              text = "Zentro · Search, Mail, Workspace & Play",
              style = MaterialTheme.typography.bodySmall,
              color = extended.mutedText,
              modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
            )
          }
        }
      }
    }
  }

  if (showAppsDialog) {
    AppsLauncherDialog(
      unreadMailCount = unreadMailCount,
      indexedCount = indexedCount,
      onDismiss = { showAppsDialog = false },
      onOpenSearch = { /* already home */ },
      onOpenImages = { onSubmitSearch(query.ifBlank { "latest technology" }, SearchTab.IMAGES, false) },
      onOpenNews = { onSubmitSearch(query.ifBlank { "technology news" }, SearchTab.NEWS, false) },
      onOpenMail = onOpenMail,
      onOpenDrive = onOpenDrive,
      onOpenDocs = onOpenDocs,
      onOpenSheets = onOpenSheets,
      onOpenCalendar = onOpenCalendar,
      onOpenKeep = onOpenKeep,
      onOpenPlay = onOpenPlay,
      onOpenCrawler = onOpenCrawler,
      onOpenHistory = onOpenHistory,
    )
  }
}
