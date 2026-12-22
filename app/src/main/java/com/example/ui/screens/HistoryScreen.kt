package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.data.local.BookmarkEntity
import com.example.data.local.SearchHistoryEntity
import com.example.ui.components.FaviconBadge
import com.example.ui.theme.SeeklyThemeExtras

@Composable
fun HistoryScreen(
  history: List<SearchHistoryEntity>,
  bookmarks: List<BookmarkEntity>,
  onRunSearch: (String) -> Unit,
  onDeleteHistoryItem: (String) -> Unit,
  onClearHistory: () -> Unit,
  onOpenBookmark: (String, String) -> Unit,
  onRemoveBookmark: (String) -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)
  val extended = SeeklyThemeExtras.colors
  var tabIndex by remember { mutableIntStateOf(0) }

  Column(
    modifier =
      modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .statusBarsPadding()
        .navigationBarsPadding(),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      IconButton(onClick = onBack, modifier = Modifier.testTag("history_back_button")) {
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
          contentDescription = stringResource(R.string.cd_back),
        )
      }
      Text(
        text = if (tabIndex == 0) "Search History" else "Bookmarks",
        style = MaterialTheme.typography.titleLarge,
        modifier = Modifier.weight(1f),
      )
      if (tabIndex == 0 && history.isNotEmpty()) {
        IconButton(onClick = onClearHistory, modifier = Modifier.testTag("clear_history_button")) {
          Icon(
            imageVector = Icons.Rounded.DeleteSweep,
            contentDescription = "Clear history",
            tint = extended.mutedText,
          )
        }
      }
    }

    HorizontalDivider(color = extended.outlineSubtle)

    Row(
      modifier =
        Modifier.fillMaxWidth()
          .widthIn(max = 640.dp)
          .align(Alignment.CenterHorizontally)
          .padding(horizontal = 16.dp, vertical = 12.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(MaterialTheme.colorScheme.surfaceVariant)
          .padding(4.dp),
    ) {
      listOf("History (${history.size})", "Bookmarks (${bookmarks.size})").forEachIndexed { i, label ->
        val selected = tabIndex == i
        Surface(
          onClick = { tabIndex = i },
          modifier = Modifier.weight(1f),
          shape = RoundedCornerShape(10.dp),
          color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
        ) {
          Text(
            text = label,
            style =
              MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
              ),
            color = if (selected) MaterialTheme.colorScheme.primary else extended.mutedText,
            modifier = Modifier.padding(vertical = 10.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
          )
        }
      }
    }

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      if (tabIndex == 0) {
        if (history.isEmpty()) {
          item {
            Column(
              modifier = Modifier.padding(vertical = 56.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Icon(
                imageVector = Icons.Rounded.History,
                contentDescription = null,
                tint = extended.mutedText,
                modifier = Modifier.size(36.dp),
              )
              Spacer(Modifier.height(10.dp))
              Text(
                text = "Your searches will appear here.",
                style = MaterialTheme.typography.bodyMedium,
                color = extended.mutedText,
              )
            }
          }
        } else {
          items(history, key = { it.id }) { item ->
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = MaterialTheme.colorScheme.surface,
              border = BorderStroke(1.dp, extended.outlineSubtle),
              modifier =
                Modifier.fillMaxWidth()
                  .widthIn(max = 640.dp)
                  .clickable { onRunSearch(item.query) },
            ) {
              Row(
                modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(
                  imageVector = Icons.Rounded.History,
                  contentDescription = null,
                  tint = extended.mutedText,
                  modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = item.query,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = "${item.resultCount} results",
                    style = MaterialTheme.typography.bodySmall,
                    color = extended.mutedText,
                  )
                }
                IconButton(onClick = { onDeleteHistoryItem(item.query) }) {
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
      } else {
        if (bookmarks.isEmpty()) {
          item {
            Column(
              modifier = Modifier.padding(vertical = 56.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Icon(
                imageVector = Icons.Outlined.BookmarkBorder,
                contentDescription = null,
                tint = extended.mutedText,
                modifier = Modifier.size(36.dp),
              )
              Spacer(Modifier.height(10.dp))
              Text(
                text = "Save useful pages from search results.",
                style = MaterialTheme.typography.bodyMedium,
                color = extended.mutedText,
              )
            }
          }
        } else {
          items(bookmarks, key = { it.url }) { bm ->
            Surface(
              onClick = { onOpenBookmark(bm.url, bm.title) },
              shape = RoundedCornerShape(14.dp),
              color = MaterialTheme.colorScheme.surface,
              border = BorderStroke(1.dp, extended.outlineSubtle),
              modifier = Modifier.fillMaxWidth().widthIn(max = 640.dp),
            ) {
              Row(
                modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                FaviconBadge(faviconUrl = null, domain = bm.domain)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = bm.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = extended.linkTitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = bm.domain,
                    style = MaterialTheme.typography.bodySmall,
                    color = extended.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                IconButton(onClick = { onRemoveBookmark(bm.url) }) {
                  Icon(
                    imageVector = Icons.Rounded.Bookmark,
                    contentDescription = stringResource(R.string.cd_remove),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}
