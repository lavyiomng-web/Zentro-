package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.play.ZentroPlayApp
import com.example.data.play.ZentroPlayClient
import com.example.ui.theme.BrandGreen
import com.example.ui.theme.SeeklyThemeExtras
import java.net.URLEncoder

@Composable
fun ZentroPlayScreen(
  query: String,
  apps: List<ZentroPlayApp>,
  isLoading: Boolean,
  onQueryChange: (String) -> Unit,
  onSearch: (String) -> Unit,
  onOpenInWebViewer: (String, String) -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler { onBack() }
  val context = LocalContext.current
  val keyboardController = LocalSoftwareKeyboardController.current
  val extended = SeeklyThemeExtras.colors

  fun launchGooglePlayApp(packageName: String) {
    val marketIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName"))
    val webIntent =
      Intent(
        Intent.ACTION_VIEW,
        Uri.parse("https://play.google.com/store/apps/details?id=$packageName"),
      )
    runCatching { context.startActivity(marketIntent) }
      .onFailure { runCatching { context.startActivity(webIntent) } }
  }

  fun launchGooglePlaySearch(rawQuery: String) {
    val encoded = URLEncoder.encode(rawQuery.trim().ifBlank { "apps" }, "UTF-8")
    val webIntent =
      Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/search?q=$encoded&c=apps"))
    runCatching { context.startActivity(webIntent) }
  }

  BoxWithConstraints(
    modifier =
      modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .statusBarsPadding()
        .navigationBarsPadding(),
  ) {
    val isWide = maxWidth >= 700.dp

    Column(modifier = Modifier.fillMaxSize()) {
      // Top Header
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("play_back_button")) {
          Icon(
            Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = stringResource(R.string.cd_back),
          )
        }
        Box(
          modifier =
            Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(extended.greenBg),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            Icons.Rounded.Shop,
            contentDescription = null,
            tint = BrandGreen,
            modifier = Modifier.size(20.dp),
          )
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = stringResource(R.string.play_title),
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = "Live F-Droid catalog + Google Play links",
            style = MaterialTheme.typography.labelSmall,
            color = extended.mutedText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        OutlinedButton(
          onClick = { launchGooglePlaySearch(query) },
          modifier = Modifier.padding(end = 6.dp).testTag("open_google_play_search_button"),
        ) {
          Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
          Spacer(Modifier.width(6.dp))
          Text(if (isWide) "Search Google Play" else "Play Store", maxLines = 1)
        }
      }

      // Search Input
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .widthIn(max = 760.dp)
            .align(Alignment.CenterHorizontally)
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedTextField(
          value = query,
          onValueChange = onQueryChange,
          placeholder = { Text("Search Android apps…") },
          leadingIcon = {
            Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(19.dp))
          },
          singleLine = true,
          shape = RoundedCornerShape(26.dp),
          keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
          keyboardActions =
            KeyboardActions(
              onSearch = {
                keyboardController?.hide()
                onSearch(query)
              }
            ),
          modifier = Modifier.weight(1f).testTag("play_search_input"),
        )
        Button(
          onClick = {
            keyboardController?.hide()
            onSearch(query)
          },
          shape = RoundedCornerShape(24.dp),
          modifier = Modifier.height(52.dp).testTag("play_search_button"),
        ) {
          Text("Search")
        }
      }

      // Category Chips
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        ZentroPlayClient.FEATURED_CATEGORIES.forEach { (label, catQuery) ->
          val active = query.equals(catQuery, ignoreCase = true)
          Surface(
            onClick = { onSearch(catQuery) },
            shape = RoundedCornerShape(20.dp),
            color = if (active) extended.greenBg else MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, if (active) BrandGreen else extended.outlineSubtle),
            modifier = Modifier.minimumInteractiveComponentSize(),
          ) {
            Text(
              text = label,
              style = MaterialTheme.typography.labelLarge,
              color = if (active) BrandGreen else MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            )
          }
        }
      }

      HorizontalDivider(color = extended.outlineSubtle)

      // Results Grid
      when {
        isLoading -> {
          Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = BrandGreen)
          }
        }
        apps.isEmpty() -> {
          Column(
            modifier = Modifier.fillMaxSize().padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
          ) {
            Icon(
              Icons.Rounded.Android,
              contentDescription = null,
              tint = extended.mutedText,
              modifier = Modifier.size(40.dp),
            )
            Spacer(Modifier.height(10.dp))
            Text(
              text = "No apps found for \"$query\"",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(6.dp))
            Text(
              text = "Try another keyword or search Google Play directly.",
              style = MaterialTheme.typography.bodySmall,
              color = extended.mutedText,
            )
            Spacer(Modifier.height(16.dp))
            Button(onClick = { launchGooglePlaySearch(query) }) {
              Text("Search on Google Play")
            }
          }
        }
        else -> {
          LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = if (isWide) 320.dp else 300.dp),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize(),
          ) {
            items(apps, key = { it.packageName + it.name }) { app ->
              Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, extended.outlineSubtle),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(modifier = Modifier.padding(14.dp)) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                      modifier =
                        Modifier.size(52.dp)
                          .clip(RoundedCornerShape(14.dp))
                          .background(MaterialTheme.colorScheme.surfaceVariant),
                      contentAlignment = Alignment.Center,
                    ) {
                      if (app.iconUrl.isNotBlank()) {
                        AsyncImage(
                          model = app.iconUrl,
                          contentDescription = app.name,
                          contentScale = ContentScale.Crop,
                          modifier = Modifier.size(52.dp).clip(RoundedCornerShape(14.dp)),
                        )
                      } else {
                        Icon(
                          Icons.Rounded.Android,
                          contentDescription = null,
                          tint = BrandGreen,
                          modifier = Modifier.size(28.dp),
                        )
                      }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = app.name,
                        style =
                          MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                      Text(
                        text = "${app.category} · ${app.packageName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = extended.mutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                  }
                  Spacer(Modifier.height(10.dp))
                  Text(
                    text = app.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Spacer(Modifier.height(12.dp))
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    Button(
                      onClick = { launchGooglePlayApp(app.packageName) },
                      colors =
                        ButtonDefaults.buttonColors(containerColor = BrandGreen),
                      shape = RoundedCornerShape(10.dp),
                      modifier = Modifier.weight(1f).height(42.dp).minimumInteractiveComponentSize(),
                    ) {
                      Text("Google Play", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    }
                    OutlinedButton(
                      onClick = { onOpenInWebViewer(app.detailUrl, app.name) },
                      shape = RoundedCornerShape(10.dp),
                      modifier = Modifier.weight(1f).height(42.dp).minimumInteractiveComponentSize(),
                    ) {
                      Text("Details", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}
