package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.NorthWest
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shop
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.EmailAccountEntity
import com.example.data.model.SearchSuggestion
import com.example.data.search.LocalIndexRanker
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandGreen
import com.example.ui.theme.BrandRed
import com.example.ui.theme.BrandYellow
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.SeeklyThemeExtras

/**
 * Minimal modern geometric wordmark ("Zentro") with crisp cobalt accent dot.
 */
@Composable
fun ZentroWordmark(
  modifier: Modifier = Modifier,
  fontSize: TextUnit = 48.sp,
  compact: Boolean = false,
  onClick: (() -> Unit)? = null,
) {
  val ink = MaterialTheme.colorScheme.onBackground
  val accent = MaterialTheme.colorScheme.primary

  val wordmark =
    remember(ink, accent, compact) {
      buildAnnotatedString {
        withStyle(SpanStyle(color = ink, fontWeight = FontWeight.ExtraBold)) {
          append(if (compact) "Z" else "Zentro")
        }
        if (compact) {
          withStyle(SpanStyle(color = ink, fontWeight = FontWeight.SemiBold)) {
            append("entro")
          }
        }
        withStyle(SpanStyle(color = accent, fontWeight = FontWeight.ExtraBold)) {
          append(".")
        }
      }
    }

  val clickModifier =
    if (onClick != null) modifier.clickable(onClick = onClick) else modifier

  Text(
    text = wordmark,
    modifier = clickModifier,
    maxLines = 1,
    style =
      TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = fontSize,
        letterSpacing = if (compact) (-0.8).sp else (-1.8).sp,
      ),
  )
}

/**
 * Iconic elevated pill Search Bar with live autocomplete dropdown.
 */
@Composable
fun SeeklySearchBar(
  query: String,
  onQueryChange: (String) -> Unit,
  onSubmit: (String) -> Unit,
  onVoiceClick: () -> Unit,
  suggestions: List<SearchSuggestion>,
  showSuggestions: Boolean,
  onFocusChange: (Boolean) -> Unit,
  onSuggestionFill: (String) -> Unit,
  modifier: Modifier = Modifier,
  compact: Boolean = false,
  placeholder: String = stringResource(R.string.search_hint),
) {
  val keyboardController = LocalSoftwareKeyboardController.current
  val extended = SeeklyThemeExtras.colors
  val elevation = if (extended.isDark) 0.dp else if (showSuggestions) 6.dp else 2.dp
  val shape =
    if (showSuggestions && suggestions.isNotEmpty()) {
      RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp, bottomStart = 22.dp, bottomEnd = 22.dp)
    } else {
      RoundedCornerShape(28.dp)
    }

  Surface(
    modifier =
      modifier
        .fillMaxWidth()
        .shadow(
          elevation = elevation,
          shape = shape,
          ambientColor = Color.Black.copy(alpha = 0.08f),
          spotColor = Color.Black.copy(alpha = 0.12f),
        ),
    shape = shape,
    color = if (extended.isDark) MaterialTheme.colorScheme.surfaceContainer else Color.White,
    border =
      BorderStroke(
        width = 1.dp,
        color = if (showSuggestions) MaterialTheme.colorScheme.outline else extended.outlineSubtle,
      ),
  ) {
    Column {
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .height(if (compact) 48.dp else 54.dp)
            .padding(start = 16.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = Icons.Rounded.Search,
          contentDescription = stringResource(R.string.cd_search),
          tint = extended.mutedText,
          modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(12.dp))
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
          if (query.isEmpty()) {
            Text(
              text = placeholder,
              style = MaterialTheme.typography.bodyLarge.copy(color = extended.mutedText),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            singleLine = true,
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            textStyle =
              MaterialTheme.typography.bodyLarge.copy(
                color = MaterialTheme.colorScheme.onSurface,
              ),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions =
              KeyboardActions(
                onSearch = {
                  keyboardController?.hide()
                  onSubmit(query)
                }
              ),
            modifier =
              Modifier.fillMaxWidth()
                .testTag("search_input")
                .onFocusChanged { focusState -> onFocusChange(focusState.isFocused) },
          )
        }
        if (query.isNotEmpty()) {
          IconButton(
            onClick = { onQueryChange("") },
            modifier = Modifier.testTag("clear_query_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Close,
              contentDescription = stringResource(R.string.cd_clear),
              tint = extended.mutedText,
              modifier = Modifier.size(19.dp),
            )
          }
        }
        IconButton(
          onClick = onVoiceClick,
          modifier = Modifier.testTag("voice_search_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Mic,
            contentDescription = stringResource(R.string.cd_voice_search),
            tint = BrandBlue,
            modifier = Modifier.size(21.dp),
          )
        }
      }

      AnimatedVisibility(
        visible = showSuggestions && suggestions.isNotEmpty(),
        enter = fadeIn(),
        exit = fadeOut(),
      ) {
        Column {
          HorizontalDivider(color = extended.outlineSubtle, thickness = 1.dp)
          suggestions.take(6).forEach { suggestion ->
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .clickable {
                    keyboardController?.hide()
                    onSubmit(suggestion.text)
                  }
                  .padding(start = 16.dp, end = 6.dp, top = 4.dp, bottom = 4.dp)
                  .height(44.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector =
                  when {
                    suggestion.isHistory -> Icons.Rounded.History
                    suggestion.isLocalPage -> Icons.Rounded.Storage
                    else -> Icons.Rounded.Search
                  },
                contentDescription = null,
                tint =
                  if (suggestion.isLocalPage) extended.greenStatus else extended.mutedText,
                modifier = Modifier.size(18.dp),
              )
              Spacer(Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = suggestion.text,
                  style = MaterialTheme.typography.bodyLarge,
                  color = MaterialTheme.colorScheme.onSurface,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                if (!suggestion.subtitle.isNullOrBlank()) {
                  Text(
                    text = suggestion.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = extended.greenStatus,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
              IconButton(
                onClick = { onSuggestionFill(suggestion.text) },
              ) {
                Icon(
                  imageVector = Icons.Rounded.NorthWest,
                  contentDescription = "Fill query",
                  tint = extended.mutedText,
                  modifier = Modifier.size(16.dp),
                )
              }
            }
          }
          Spacer(Modifier.height(6.dp))
        }
      }
    }
  }
}

/**
 * Circular Account Avatar showing Google profile photo (or initial fallback) and unread mail badge.
 */
@Composable
fun AccountAvatarButton(
  account: EmailAccountEntity?,
  unreadCount: Int,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  googlePhotoUrl: String? = null,
  googleDisplayName: String? = null,
) {
  val labelInitial =
    googleDisplayName?.firstOrNull()?.uppercaseChar()?.toString()
      ?: account?.displayName?.firstOrNull()?.uppercaseChar()?.toString()
      ?: "Z"
  val hasIdentity = !googleDisplayName.isNullOrBlank() || account != null

  Box(
    modifier =
      modifier
        .minimumInteractiveComponentSize()
        .clickable(onClick = onClick)
        .padding(4.dp)
        .testTag("account_avatar_button"),
    contentAlignment = Alignment.Center,
  ) {
    Box(
      modifier =
        Modifier.size(34.dp)
          .clip(CircleShape)
          .background(if (hasIdentity) BrandBlue else MaterialTheme.colorScheme.surfaceContainer),
      contentAlignment = Alignment.Center,
    ) {
      if (!googlePhotoUrl.isNullOrBlank()) {
        AsyncImage(
          model = googlePhotoUrl,
          contentDescription = stringResource(R.string.cd_account),
          contentScale = ContentScale.Crop,
          modifier = Modifier.size(34.dp).clip(CircleShape),
        )
      } else if (hasIdentity) {
        Text(
          text = labelInitial,
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
          color = Color.White,
        )
      } else {
        Icon(
          imageVector = Icons.Rounded.Person,
          contentDescription = stringResource(R.string.cd_account),
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(18.dp),
        )
      }
    }
    if (unreadCount > 0) {
      Box(
        modifier =
          Modifier.align(Alignment.TopEnd)
            .size(16.dp)
            .clip(CircleShape)
            .background(BrandRed),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = if (unreadCount > 9) "9+" else unreadCount.toString(),
          style = TextStyle(fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.White),
        )
      }
    }
  }
}

/**
 * Modern minimal 9-dot Zentro Workspace Apps Launcher grid dialog.
 * Every tool is prefixed with "Zentro".
 */
@Composable
fun AppsLauncherDialog(
  unreadMailCount: Int,
  indexedCount: Int,
  onDismiss: () -> Unit,
  onOpenSearch: () -> Unit,
  onOpenImages: () -> Unit,
  onOpenNews: () -> Unit,
  onOpenMail: () -> Unit,
  onOpenDrive: () -> Unit,
  onOpenDocs: () -> Unit,
  onOpenSheets: () -> Unit,
  onOpenCalendar: () -> Unit,
  onOpenKeep: () -> Unit,
  onOpenPlay: () -> Unit,
  onOpenCrawler: () -> Unit,
  onOpenHistory: () -> Unit,
) {
  val extended = SeeklyThemeExtras.colors
  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(24.dp),
      color = if (extended.isDark) MaterialTheme.colorScheme.surfaceContainer else Color.White,
      border = BorderStroke(1.dp, extended.outlineSubtle),
      shadowElevation = 8.dp,
    ) {
      Column(
        modifier = Modifier.padding(18.dp).verticalScroll(rememberScrollState()),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = "Zentro Workspace",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
          )
          IconButton(onClick = onDismiss) {
            Icon(
              imageVector = Icons.Rounded.Close,
              contentDescription = stringResource(R.string.cd_close),
              tint = extended.mutedText,
            )
          }
        }
        Spacer(Modifier.height(8.dp))

        // Row 1: Search, Mail, Play
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          AppTile("Zentro Search", Icons.Rounded.Search, BrandBlue, extended.blueBg, { onDismiss(); onOpenSearch() }, Modifier.weight(1f))
          AppTile(
            "Zentro Mail",
            Icons.Rounded.Mail,
            BrandRed,
            extended.redBg,
            { onDismiss(); onOpenMail() },
            Modifier.weight(1f),
            badge = if (unreadMailCount > 0) "$unreadMailCount" else null,
          )
          AppTile("Zentro Play", Icons.Rounded.Shop, BrandGreen, extended.greenBg, { onDismiss(); onOpenPlay() }, Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))

        // Row 2: Drive, Docs, Sheets
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          AppTile("Zentro Drive", Icons.Rounded.FolderOpen, BrandBlue, extended.blueBg, { onDismiss(); onOpenDrive() }, Modifier.weight(1f))
          AppTile("Zentro Docs", Icons.Rounded.Description, BrandBlue, extended.blueBg, { onDismiss(); onOpenDocs() }, Modifier.weight(1f))
          AppTile("Zentro Sheets", Icons.Rounded.TableChart, BrandGreen, extended.greenBg, { onDismiss(); onOpenSheets() }, Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))

        // Row 3: Calendar, Keep, Crawler
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          AppTile("Zentro Calendar", Icons.Rounded.CalendarMonth, BrandRed, extended.redBg, { onDismiss(); onOpenCalendar() }, Modifier.weight(1f))
          AppTile("Zentro Keep", Icons.Rounded.Lightbulb, BrandYellow, extended.amberBg, { onDismiss(); onOpenKeep() }, Modifier.weight(1f))
          AppTile(
            "Zentro Crawler",
            Icons.Rounded.Hub,
            BrandBlue,
            extended.blueBg,
            { onDismiss(); onOpenCrawler() },
            Modifier.weight(1f),
            badge = if (indexedCount > 0) "$indexedCount" else null,
          )
        }
        Spacer(Modifier.height(8.dp))

        // Row 4: Images, News, History
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          AppTile("Zentro Images", Icons.Rounded.Image, BrandGreen, extended.greenBg, { onDismiss(); onOpenImages() }, Modifier.weight(1f))
          AppTile("Zentro News", Icons.Rounded.Newspaper, BrandYellow, extended.amberBg, { onDismiss(); onOpenNews() }, Modifier.weight(1f))
          AppTile("Zentro History", Icons.Rounded.Bookmark, BrandBlue, extended.blueBg, { onDismiss(); onOpenHistory() }, Modifier.weight(1f))
        }
      }
    }
  }
}

@Composable
private fun AppTile(
  label: String,
  icon: ImageVector,
  tint: Color,
  bg: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  badge: String? = null,
) {
  Column(
    modifier =
      modifier
        .clip(RoundedCornerShape(16.dp))
        .clickable(onClick = onClick)
        .padding(vertical = 12.dp, horizontal = 4.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Box(contentAlignment = Alignment.TopEnd) {
      Box(
        modifier = Modifier.size(48.dp).clip(CircleShape).background(bg),
        contentAlignment = Alignment.Center,
      ) {
        Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(24.dp))
      }
      if (!badge.isNullOrBlank()) {
        Box(
          modifier =
            Modifier.clip(RoundedCornerShape(8.dp))
              .background(BrandRed)
              .padding(horizontal = 5.dp, vertical = 1.dp),
        ) {
          Text(
            text = badge,
            style = TextStyle(fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.White),
          )
        }
      }
    }
    Spacer(Modifier.height(6.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium,
      color = MaterialTheme.colorScheme.onSurface,
      textAlign = TextAlign.Center,
      maxLines = 1,
    )
  }
}

/**
 * Circular favicon thumbnail with automatic fallback monogram badge.
 */
@Composable
fun FaviconBadge(
  faviconUrl: String?,
  domain: String,
  modifier: Modifier = Modifier,
) {
  val extended = SeeklyThemeExtras.colors
  val letter = remember(domain) { domain.removePrefix("www.").firstOrNull()?.uppercaseChar()?.toString() ?: "W" }

  Box(
    modifier =
      modifier
        .size(28.dp)
        .clip(CircleShape)
        .background(if (extended.isDark) MaterialTheme.colorScheme.surfaceContainer else Color(0xFFF1F3F4)),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = letter,
      style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
      color = MaterialTheme.colorScheme.primary,
    )
    if (!faviconUrl.isNullOrBlank()) {
      AsyncImage(
        model = faviconUrl,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier.size(18.dp).clip(CircleShape),
      )
    } else {
      Icon(
        imageVector = Icons.Rounded.Public,
        contentDescription = null,
        tint = extended.mutedText,
        modifier = Modifier.size(16.dp),
      )
    }
  }
}

/**
 * Highlights query terms inside SERP snippets using bold weight.
 */
@Composable
fun buildHighlightedSnippet(snippet: String, query: String): AnnotatedString {
  val terms = remember(query) { LocalIndexRanker.tokenize(query).filter { it.length >= 2 } }
  val onSurface = MaterialTheme.colorScheme.onSurface
  return remember(snippet, terms, onSurface) {
    if (terms.isEmpty() || snippet.isEmpty()) {
      AnnotatedString(snippet)
    } else {
      buildAnnotatedString {
        append(snippet)
        val lower = snippet.lowercase()
        for (term in terms) {
          var start = 0
          while (start < lower.length) {
            val idx = lower.indexOf(term, start)
            if (idx < 0) break
            addStyle(
              style = SpanStyle(fontWeight = FontWeight.SemiBold, color = onSurface),
              start = idx,
              end = idx + term.length,
            )
            start = idx + term.length
          }
        }
      }
    }
  }
}

@Composable
fun StatusPillBadge(
  text: String,
  containerColor: Color,
  contentColor: Color,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier =
      modifier
        .clip(RoundedCornerShape(6.dp))
        .background(containerColor)
        .padding(horizontal = 7.dp, vertical = 2.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.Center,
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelSmall,
      color = contentColor,
      maxLines = 1,
    )
  }
}
