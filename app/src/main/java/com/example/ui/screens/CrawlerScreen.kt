package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.R
import com.example.data.local.CrawledPageEntity
import com.example.data.model.CrawlConfig
import com.example.data.model.CrawlLogEntry
import com.example.data.model.CrawlState
import com.example.data.model.CrawlStatus
import com.example.ui.components.FaviconBadge
import com.example.ui.components.StatusPillBadge
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandGreen
import com.example.ui.theme.SeeklyThemeExtras

private val PRESET_SEEDS =
  listOf(
    "Wikipedia" to "https://en.wikipedia.org/wiki/Search_engine",
    "Hacker News" to "https://news.ycombinator.com/",
    "Android Dev" to "https://developer.android.com/compose",
    "MDN Web" to "https://developer.mozilla.org/en-US/docs/Web",
    "Kotlin Docs" to "https://kotlinlang.org/docs/home.html",
  )

@Composable
fun CrawlerScreen(
  config: CrawlConfig,
  crawlState: CrawlState,
  crawledPages: List<CrawledPageEntity>,
  indexedCount: Int,
  onConfigChange: (CrawlConfig) -> Unit,
  onStart: () -> Unit,
  onPause: () -> Unit,
  onResume: () -> Unit,
  onStop: () -> Unit,
  onClearIndex: () -> Unit,
  onDeletePage: (String) -> Unit,
  onOpenUrl: (String, String) -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)
  val extended = SeeklyThemeExtras.colors
  var activePane by remember { mutableIntStateOf(0) } // 0 = Live Log, 1 = Indexed Pages
  var indexFilter by remember { mutableStateOf("") }
  var showClearConfirm by remember { mutableStateOf(false) }

  val isRunning = crawlState.status == CrawlStatus.RUNNING
  val isPaused = crawlState.status == CrawlStatus.PAUSED
  val isActive = isRunning || isPaused

  val filteredPages =
    remember(crawledPages, indexFilter) {
      if (indexFilter.isBlank()) crawledPages
      else {
        val q = indexFilter.trim().lowercase()
        crawledPages.filter {
          it.title.lowercase().contains(q) ||
            it.domain.lowercase().contains(q) ||
            it.url.lowercase().contains(q)
        }
      }
    }

  Column(
    modifier =
      modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .statusBarsPadding()
        .navigationBarsPadding(),
  ) {
    // ---- Top App Bar ----
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      IconButton(onClick = onBack, modifier = Modifier.testTag("crawler_back_button")) {
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
          contentDescription = stringResource(R.string.cd_back),
        )
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = stringResource(R.string.crawler_title),
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = crawlState.statusMessage ?: "$indexedCount pages stored in Room index",
          style = MaterialTheme.typography.bodySmall,
          color = if (isRunning) extended.greenStatus else extended.mutedText,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      if (indexedCount > 0) {
        IconButton(
          onClick = { showClearConfirm = true },
          modifier = Modifier.testTag("crawler_clear_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.DeleteSweep,
            contentDescription = stringResource(R.string.crawler_clear),
            tint = extended.mutedText,
          )
        }
      }
    }

    HorizontalDivider(color = extended.outlineSubtle)

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      // ---- Live Telemetry Cards ----
      item {
        Column(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            MetricTile(
              label = "Indexed",
              value = indexedCount.toString(),
              accent = extended.greenStatus,
              bg = extended.greenBg,
              modifier = Modifier.weight(1f),
            )
            MetricTile(
              label = "Speed",
              value = "${String.format("%.1f", crawlState.pagesPerSec)} p/s",
              accent = MaterialTheme.colorScheme.primary,
              bg = extended.blueBg,
              modifier = Modifier.weight(1f),
            )
            MetricTile(
              label = "Avg Latency",
              value = "${crawlState.avgLatencyMs}ms",
              accent = MaterialTheme.colorScheme.onSurface,
              bg = MaterialTheme.colorScheme.surfaceVariant,
              modifier = Modifier.weight(1f),
            )
            MetricTile(
              label = "Queue",
              value = crawlState.queueSize.toString(),
              accent = extended.amberStatus,
              bg = extended.amberBg,
              modifier = Modifier.weight(1f),
            )
          }

          AnimatedVisibility(visible = isActive || crawlState.pagesCrawled > 0) {
            Column(modifier = Modifier.padding(top = 12.dp)) {
              val progress =
                if (crawlState.targetPages > 0) {
                  (crawlState.pagesCrawled.toFloat() / crawlState.targetPages.toFloat()).coerceIn(0f, 1f)
                } else 0f
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text =
                    "${crawlState.pagesCrawled} / ${crawlState.targetPages} fetched · ${crawlState.pagesFailed} failed",
                  style = MaterialTheme.typography.labelSmall,
                  color = extended.mutedText,
                )
                Text(
                  text = "${(progress * 100).toInt()}%",
                  style = MaterialTheme.typography.labelSmall,
                  color = if (isRunning) extended.greenStatus else MaterialTheme.colorScheme.primary,
                )
              }
              Spacer(Modifier.height(6.dp))
              LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                color = if (isRunning) BrandGreen else BrandBlue,
                trackColor = extended.outlineSubtle,
              )
              if (crawlState.activeUrls.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Text(
                  text = "Fetching: ${crawlState.activeUrls.first()}",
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

      // ---- Seed URL & Crawl Controls Card ----
      item {
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = MaterialTheme.colorScheme.surfaceVariant,
          border = BorderStroke(1.dp, extended.outlineSubtle),
          modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            OutlinedTextField(
              value = config.seedUrl,
              onValueChange = { onConfigChange(config.copy(seedUrl = it)) },
              label = { Text("Seed URL") },
              placeholder = { Text(stringResource(R.string.crawler_seed_hint)) },
              leadingIcon = { Icon(Icons.Rounded.Language, contentDescription = null) },
              singleLine = true,
              enabled = !isActive,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.fillMaxWidth().testTag("crawler_seed_input"),
            )

            Spacer(Modifier.height(10.dp))

            // Quick preset seed chips
            Row(
              modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              PRESET_SEEDS.forEach { (label, url) ->
                val selected = config.seedUrl.trim().equals(url, ignoreCase = true)
                Surface(
                  onClick = { if (!isActive) onConfigChange(config.copy(seedUrl = url)) },
                  shape = RoundedCornerShape(18.dp),
                  color = if (selected) extended.blueBg else MaterialTheme.colorScheme.surface,
                  border =
                    BorderStroke(
                      1.dp,
                      if (selected) MaterialTheme.colorScheme.primary else extended.outlineSubtle,
                    ),
                ) {
                  Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color =
                      if (selected) MaterialTheme.colorScheme.primary
                      else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                  )
                }
              }
            }

            Spacer(Modifier.height(14.dp))

            // Sliders
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text("Max pages", style = MaterialTheme.typography.labelLarge)
              Text(
                "${config.maxPages}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
              )
            }
            Slider(
              value = config.maxPages.toFloat(),
              onValueChange = { onConfigChange(config.copy(maxPages = it.toInt())) },
              valueRange = 5f..80f,
              enabled = !isActive,
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text("Depth", style = MaterialTheme.typography.labelMedium)
                  Text(
                    "${config.maxDepth}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                  )
                }
                Slider(
                  value = config.maxDepth.toFloat(),
                  onValueChange = { onConfigChange(config.copy(maxDepth = it.toInt())) },
                  valueRange = 0f..3f,
                  steps = 2,
                  enabled = !isActive,
                )
              }
              Column(modifier = Modifier.weight(1f)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text("Workers", style = MaterialTheme.typography.labelMedium)
                  Text(
                    "${config.concurrency}x",
                    style = MaterialTheme.typography.labelSmall,
                    color = extended.greenStatus,
                  )
                }
                Slider(
                  value = config.concurrency.toFloat(),
                  onValueChange = { onConfigChange(config.copy(concurrency = it.toInt())) },
                  valueRange = 1f..8f,
                  steps = 6,
                  enabled = !isActive,
                )
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text("Same domain only", style = MaterialTheme.typography.bodyMedium)
              Switch(
                checked = config.sameDomainOnly,
                onCheckedChange = { onConfigChange(config.copy(sameDomainOnly = it)) },
                enabled = !isActive,
              )
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text("Respect robots.txt", style = MaterialTheme.typography.bodyMedium)
              Switch(
                checked = config.respectRobotsTxt,
                onCheckedChange = { onConfigChange(config.copy(respectRobotsTxt = it)) },
                enabled = !isActive,
              )
            }

            Spacer(Modifier.height(12.dp))

            // Primary Action Buttons
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              if (!isActive) {
                Button(
                  onClick = onStart,
                  modifier = Modifier.weight(1f).height(48.dp).testTag("crawler_start_button"),
                  colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                ) {
                  Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(8.dp))
                  Text(stringResource(R.string.crawler_start))
                }
              } else {
                FilledTonalButton(
                  onClick = if (isPaused) onResume else onPause,
                  modifier = Modifier.weight(1f).height(48.dp).testTag("crawler_pause_resume_button"),
                ) {
                  Icon(
                    imageVector = if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(Modifier.width(6.dp))
                  Text(
                    if (isPaused) stringResource(R.string.crawler_resume)
                    else stringResource(R.string.crawler_pause),
                  )
                }
                OutlinedButton(
                  onClick = onStop,
                  modifier = Modifier.weight(1f).height(48.dp).testTag("crawler_stop_button"),
                  border = BorderStroke(1.dp, extended.redStatus),
                  colors = ButtonDefaults.outlinedButtonColors(contentColor = extended.redStatus),
                ) {
                  Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(6.dp))
                  Text(stringResource(R.string.crawler_stop))
                }
              }
            }
          }
        }
      }

      // ---- Pane Toggle: Live Log / Indexed Pages ----
      item {
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .widthIn(max = 680.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(MaterialTheme.colorScheme.surfaceVariant)
              .padding(4.dp),
        ) {
          PaneTabButton(
            label = "Live Log (${crawlState.logs.size})",
            icon = Icons.Rounded.Terminal,
            selected = activePane == 0,
            onClick = { activePane = 0 },
            modifier = Modifier.weight(1f),
          )
          PaneTabButton(
            label = "Indexed ($indexedCount)",
            icon = Icons.Rounded.Storage,
            selected = activePane == 1,
            onClick = { activePane = 1 },
            modifier = Modifier.weight(1f),
          )
        }
      }

      if (activePane == 0) {
        if (crawlState.logs.isEmpty()) {
          item {
            Text(
              text = "Tap Start Crawl above to watch live HTTP fetches and link discovery.",
              style = MaterialTheme.typography.bodyMedium,
              color = extended.mutedText,
              modifier = Modifier.padding(vertical = 24.dp, horizontal = 16.dp),
            )
          }
        } else {
          items(crawlState.logs, key = { it.id }) { log ->
            CrawlLogRow(
              log = log,
              onClick = { if (log.error == null) onOpenUrl(log.url, log.title) },
              modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
            )
          }
        }
      } else {
        item {
          OutlinedTextField(
            value = indexFilter,
            onValueChange = { indexFilter = it },
            placeholder = { Text("Filter indexed pages…") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
          )
        }
        if (filteredPages.isEmpty()) {
          item {
            Text(
              text = "No indexed pages match yet.",
              style = MaterialTheme.typography.bodyMedium,
              color = extended.mutedText,
              modifier = Modifier.padding(vertical = 24.dp),
            )
          }
        } else {
          items(filteredPages, key = { it.url }) { page ->
            Surface(
              onClick = { onOpenUrl(page.url, page.title) },
              shape = RoundedCornerShape(14.dp),
              color = MaterialTheme.colorScheme.surface,
              border = BorderStroke(1.dp, extended.outlineSubtle),
              modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
            ) {
              Row(
                modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                FaviconBadge(faviconUrl = page.faviconUrl, domain = page.domain)
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = page.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = extended.linkTitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = "${page.domain} · ${page.fetchTimeMs}ms · ${page.wordCount}w · ${page.outlinkCount} links",
                    style = MaterialTheme.typography.labelSmall,
                    color = extended.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                IconButton(onClick = { onDeletePage(page.url) }) {
                  Icon(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = stringResource(R.string.cd_remove),
                    tint = extended.mutedText,
                    modifier = Modifier.size(18.dp),
                  )
                }
              }
            }
          }
        }
      }
    }
  }

  if (showClearConfirm) {
    AlertDialog(
      onDismissRequest = { showClearConfirm = false },
      title = { Text("Clear local index?") },
      text = { Text("This deletes all $indexedCount crawled pages stored on your device.") },
      confirmButton = {
        TextButton(
          onClick = {
            showClearConfirm = false
            onClearIndex()
          },
        ) {
          Text("Clear", color = extended.redStatus)
        }
      },
      dismissButton = {
        TextButton(onClick = { showClearConfirm = false }) {
          Text("Cancel")
        }
      },
    )
  }
}

@Composable
private fun MetricTile(
  label: String,
  value: String,
  accent: Color,
  bg: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(14.dp),
    color = bg,
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text = value,
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        color = accent,
        maxLines = 1,
      )
      Spacer(Modifier.height(2.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
      )
    }
  }
}

@Composable
private fun PaneTabButton(
  label: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = onClick,
    modifier = modifier,
    shape = RoundedCornerShape(10.dp),
    color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
    shadowElevation = if (selected) 1.dp else 0.dp,
  ) {
    Row(
      modifier = Modifier.padding(vertical = 10.dp),
      horizontalArrangement = Arrangement.Center,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint =
          if (selected) MaterialTheme.colorScheme.primary
          else SeeklyThemeExtras.colors.mutedText,
        modifier = Modifier.size(16.dp),
      )
      Spacer(Modifier.width(6.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        color =
          if (selected) MaterialTheme.colorScheme.onSurface
          else SeeklyThemeExtras.colors.mutedText,
        maxLines = 1,
      )
    }
  }
}

@Composable
private fun CrawlLogRow(
  log: CrawlLogEntry,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val extended = SeeklyThemeExtras.colors
  val isOk = log.statusCode in 200..299 && log.error == null
  val badgeColor = if (isOk) extended.greenBg else extended.redBg
  val badgeTextColor = if (isOk) extended.greenStatus else extended.redStatus

  Surface(
    modifier = modifier.clickable(enabled = isOk, onClick = onClick),
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, extended.outlineSubtle),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      StatusPillBadge(
        text = if (log.statusCode > 0) "${log.statusCode}" else "ERR",
        containerColor = badgeColor,
        contentColor = badgeTextColor,
      )
      Spacer(Modifier.width(10.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = log.title.ifBlank { log.domain },
          style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text =
            if (isOk) {
              "${log.domain} · ${log.fetchTimeMs}ms · +${log.linksFound} links · d${log.depth}"
            } else {
              "${log.domain} · ${log.error ?: "failed"}"
            },
          style = MaterialTheme.typography.labelSmall,
          color = extended.mutedText,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Box(
        modifier =
          Modifier.size(8.dp)
            .clip(CircleShape)
            .background(badgeTextColor.copy(alpha = 0.7f)),
      )
    }
  }
}
