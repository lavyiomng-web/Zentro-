package com.example.ui.screens

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.data.crawler.HtmlParser
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.SeeklyThemeExtras

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebViewerScreen(
  initialUrl: String,
  initialTitle: String,
  isSinglePageCrawling: Boolean,
  onCrawlCurrentPage: (String) -> Unit,
  onClose: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val extended = SeeklyThemeExtras.colors

  var currentUrl by remember(initialUrl) { mutableStateOf(initialUrl) }
  var currentTitle by remember(initialTitle) { mutableStateOf(initialTitle.ifBlank { HtmlParser.extractDomain(initialUrl) }) }
  var progress by remember { mutableIntStateOf(0) }
  var canGoBack by remember { mutableStateOf(false) }
  var canGoForward by remember { mutableStateOf(false) }
  var webViewRef by remember { mutableStateOf<WebView?>(null) }

  BackHandler {
    val wv = webViewRef
    if (wv != null && wv.canGoBack()) {
      wv.goBack()
    } else {
      onClose()
    }
  }

  DisposableEffect(Unit) {
    onDispose {
      webViewRef?.destroy()
      webViewRef = null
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
    // ---- Chrome-style Top Bar ----
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      IconButton(onClick = onClose, modifier = Modifier.testTag("viewer_close_button")) {
        Icon(
          imageVector = Icons.Rounded.Close,
          contentDescription = stringResource(R.string.cd_close),
        )
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = currentTitle,
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
          if (currentUrl.startsWith("https://", true)) {
            Icon(
              imageVector = Icons.Rounded.Lock,
              contentDescription = null,
              tint = extended.greenStatus,
              modifier = Modifier.size(12.dp),
            )
            Spacer(Modifier.width(4.dp))
          }
          Text(
            text = HtmlParser.extractDomain(currentUrl),
            style = MaterialTheme.typography.bodySmall,
            color = extended.mutedText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
      IconButton(
        onClick = { onCrawlCurrentPage(currentUrl) },
        enabled = !isSinglePageCrawling,
        modifier = Modifier.testTag("viewer_crawl_button"),
      ) {
        if (isSinglePageCrawling) {
          CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
        } else {
          Icon(
            imageVector = Icons.Rounded.Hub,
            contentDescription = stringResource(R.string.cd_crawl_page),
            tint = MaterialTheme.colorScheme.primary,
          )
        }
      }
      IconButton(
        onClick = {
          runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(currentUrl))
            context.startActivity(intent)
          }
        },
        modifier = Modifier.testTag("viewer_external_button"),
      ) {
        Icon(
          imageVector = Icons.Rounded.OpenInBrowser,
          contentDescription = stringResource(R.string.cd_open_browser),
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    AnimatedVisibility(visible = progress in 1..99) {
      LinearProgressIndicator(
        progress = { progress / 100f },
        modifier = Modifier.fillMaxWidth().height(2.5.dp),
        color = BrandBlue,
        trackColor = extended.outlineSubtle,
      )
    }

    HorizontalDivider(color = extended.outlineSubtle)

    // ---- WebView ----
    AndroidView(
      modifier = Modifier.weight(1f).fillMaxWidth(),
      factory = { ctx ->
        WebView(ctx).apply {
          settings.javaScriptEnabled = true
          settings.domStorageEnabled = true
          settings.loadsImagesAutomatically = true
          settings.useWideViewPort = true
          settings.loadWithOverviewMode = true
          settings.builtInZoomControls = true
          settings.displayZoomControls = false
          webChromeClient =
            object : WebChromeClient() {
              override fun onProgressChanged(view: WebView?, newProgress: Int) {
                progress = newProgress
              }

              override fun onReceivedTitle(view: WebView?, title: String?) {
                if (!title.isNullOrBlank()) currentTitle = title
              }
            }
          webViewClient =
            object : WebViewClient() {
              override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?,
              ): Boolean {
                val scheme = request?.url?.scheme?.lowercase()
                if (scheme == "http" || scheme == "https") return false
                return runCatching {
                  context.startActivity(Intent(Intent.ACTION_VIEW, request?.url))
                  true
                }.getOrDefault(true)
              }

              override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                if (!url.isNullOrBlank()) currentUrl = url
                canGoBack = view?.canGoBack() == true
                canGoForward = view?.canGoForward() == true
              }

              override fun onPageFinished(view: WebView?, url: String?) {
                if (!url.isNullOrBlank()) currentUrl = url
                canGoBack = view?.canGoBack() == true
                canGoForward = view?.canGoForward() == true
                progress = 100
              }
            }
          loadUrl(initialUrl)
          webViewRef = this
        }
      },
      update = { webView -> webViewRef = webView },
    )

    HorizontalDivider(color = extended.outlineSubtle)

    // ---- Compact Navigation Toolbar ----
    Row(
      modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant).padding(horizontal = 16.dp, vertical = 2.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      IconButton(
        onClick = { webViewRef?.goBack() },
        enabled = canGoBack,
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
          contentDescription = stringResource(R.string.cd_back),
        )
      }
      IconButton(
        onClick = { webViewRef?.goForward() },
        enabled = canGoForward,
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
          contentDescription = stringResource(R.string.cd_forward),
        )
      }
      Spacer(Modifier.weight(1f))
      IconButton(onClick = { webViewRef?.reload() }) {
        Icon(
          imageVector = Icons.Rounded.Refresh,
          contentDescription = stringResource(R.string.cd_refresh),
        )
      }
    }
  }
}
