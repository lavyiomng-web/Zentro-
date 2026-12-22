package com.example.data.play

import com.example.data.crawler.FastWebCrawler
import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

data class ZentroPlayApp(
  val packageName: String,
  val name: String,
  val summary: String,
  val iconUrl: String,
  val detailUrl: String,
  val category: String,
)

/**
 * Live Android app catalog client powered by the open public F-Droid repository search API.
 * Launches genuine Google Play Store intents (market://details?id=...) when users tap Open in Play.
 */
class ZentroPlayClient(private val client: OkHttpClient = FastWebCrawler.createDefaultClient()) {

  suspend fun searchApps(rawQuery: String): List<ZentroPlayApp> =
    withContext(Dispatchers.IO) {
      val query = rawQuery.trim().ifBlank { "browser" }
      val encoded = URLEncoder.encode(query, "UTF-8")
      val url = "https://search.f-droid.org/api/search_apps?q=$encoded"
      try {
        val req =
          Request.Builder()
            .url(url)
            .header("User-Agent", FastWebCrawler.USER_AGENT)
            .build()
        client.newCall(req).execute().use { resp ->
          if (!resp.isSuccessful) return@withContext emptyList()
          val root = JSONObject(resp.body?.string().orEmpty())
          val apps = root.optJSONArray("apps") ?: return@withContext emptyList()
          buildList {
            for (i in 0 until apps.length().coerceAtMost(30)) {
              val obj = apps.optJSONObject(i) ?: continue
              val name = obj.optString("name").trim()
              val summary = obj.optString("summary").trim()
              val icon = obj.optString("icon").trim()
              val appUrl = obj.optString("url").trim()
              val pkg = appUrl.substringAfterLast('/').ifBlank {
                name.lowercase().replace(Regex("[^a-z0-9]"), "")
              }
              if (name.isBlank() || appUrl.isBlank()) continue
              add(
                ZentroPlayApp(
                  packageName = pkg,
                  name = name,
                  summary = summary.ifBlank { "Android application" },
                  iconUrl = icon,
                  detailUrl = appUrl,
                  category = inferCategory(name, summary),
                )
              )
            }
          }
        }
      } catch (_: Exception) {
        emptyList()
      }
    }

  private fun inferCategory(name: String, summary: String): String {
    val text = "$name $summary".lowercase()
    return when {
      text.contains("browser") || text.contains("web") || text.contains("search") -> "Internet"
      text.contains("mail") || text.contains("chat") || text.contains("messag") -> "Communication"
      text.contains("note") || text.contains("pdf") || text.contains("office") || text.contains("calendar") -> "Productivity"
      text.contains("music") || text.contains("video") || text.contains("player") || text.contains("camera") -> "Media"
      text.contains("game") || text.contains("puzzle") || text.contains("chess") -> "Games"
      else -> "Tools"
    }
  }

  companion object {
    val FEATURED_CATEGORIES =
      listOf(
        "Productivity" to "notes calendar",
        "Browsers" to "browser",
        "Messaging" to "chat email",
        "Media" to "video music player",
        "Tools" to "calculator scanner",
        "Games" to "puzzle chess",
      )
  }
}
