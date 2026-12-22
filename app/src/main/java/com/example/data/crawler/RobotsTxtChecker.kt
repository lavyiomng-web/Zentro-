package com.example.data.crawler

import java.net.URI
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

/**
 * Lightweight, cached robots.txt checker respecting Disallow rules for * and SeeklyBot.
 */
class RobotsTxtChecker(private val client: OkHttpClient) {

  private val cache = ConcurrentHashMap<String, List<String>>()

  suspend fun isAllowed(url: String): Boolean =
    withContext(Dispatchers.IO) {
      try {
        val uri = URI(url)
        val host = uri.host?.lowercase() ?: return@withContext false
        val path = uri.rawPath?.ifEmpty { "/" } ?: "/"
        val rules = cache.getOrPut(host) { fetchRules(host) }
        rules.none { rule -> rule.isNotEmpty() && path.startsWith(rule) }
      } catch (_: Exception) {
        true
      }
    }

  private fun fetchRules(host: String): List<String> {
    val robotsUrl = "https://$host/robots.txt"
    return try {
      val request =
        Request.Builder()
          .url(robotsUrl)
          .header("User-Agent", FastWebCrawler.USER_AGENT)
          .build()
      client.newCall(request).execute().use { response ->
        if (!response.isSuccessful) return emptyList()
        val body = response.body?.string()?.take(32_000) ?: return emptyList()
        parseDisallowRules(body)
      }
    } catch (_: Exception) {
      emptyList()
    }
  }

  private fun parseDisallowRules(content: String): List<String> {
    val disallowed = mutableListOf<String>()
    var applies = false
    for (rawLine in content.lineSequence()) {
      val line = rawLine.substringBefore('#').trim()
      if (line.isEmpty()) continue
      val lower = line.lowercase()
      when {
        lower.startsWith("user-agent:") -> {
          val agent = line.substringAfter(':').trim().lowercase()
          applies = agent == "*" || agent.contains("seekly")
        }
        applies && lower.startsWith("disallow:") -> {
          val path = line.substringAfter(':').trim()
          if (path.isNotEmpty() && path != "/$") {
            disallowed.add(path)
          }
        }
        applies && lower.startsWith("allow:") -> {
          // Keep simple and safe: don't over-block explicit allows
        }
      }
    }
    return disallowed
  }

  fun clearCache() = cache.clear()
}
