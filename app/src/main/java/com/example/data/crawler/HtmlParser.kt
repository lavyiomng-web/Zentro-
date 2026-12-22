package com.example.data.crawler

import java.net.URI

data class ParsedHtml(
  val title: String,
  val description: String,
  val bodyText: String,
  val canonicalUrl: String,
  val faviconUrl: String,
  val ogImageUrl: String,
  val outlinks: List<String>,
  val wordCount: Int,
)

/**
 * Fast, zero-dependency HTML parser tuned for high-throughput web crawling.
 */
object HtmlParser {

  private val COMMENT_REGEX = Regex("<!--.*?-->", setOf(RegexOption.DOT_MATCHES_ALL))
  private val SCRIPT_STYLE_REGEX =
    Regex(
      "<(script|style|noscript|svg|template|iframe)\\b[^>]*>.*?</\\1>",
      setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
    )
  private val TITLE_REGEX =
    Regex("<title[^>]*>(.*?)</title>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
  private val H1_REGEX =
    Regex("<h1[^>]*>(.*?)</h1>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
  private val META_TAG_REGEX = Regex("<meta\\b[^>]*>", RegexOption.IGNORE_CASE)
  private val LINK_TAG_REGEX = Regex("<link\\b[^>]*>", RegexOption.IGNORE_CASE)
  private val ANCHOR_REGEX =
    Regex("<a\\b[^>]*href\\s*=\\s*[\"']([^\"'#]+)[\"']", RegexOption.IGNORE_CASE)
  private val ATTR_CONTENT_REGEX =
    Regex("content\\s*=\\s*[\"']([^\"']*)[\"']", RegexOption.IGNORE_CASE)
  private val ATTR_NAME_REGEX =
    Regex("(?:name|property)\\s*=\\s*[\"']([^\"']*)[\"']", RegexOption.IGNORE_CASE)
  private val ATTR_REL_REGEX = Regex("rel\\s*=\\s*[\"']([^\"']*)[\"']", RegexOption.IGNORE_CASE)
  private val ATTR_HREF_REGEX = Regex("href\\s*=\\s*[\"']([^\"']*)[\"']", RegexOption.IGNORE_CASE)
  private val TAG_REGEX = Regex("<[^>]+>")
  private val WHITESPACE_REGEX = Regex("\\s+")
  private val NUMERIC_ENTITY_REGEX = Regex("&#(\\d+);")
  private val HEX_ENTITY_REGEX = Regex("&#x([0-9a-fA-F]+);", RegexOption.IGNORE_CASE)

  private val SKIPPED_EXTENSIONS =
    setOf(
      ".jpg",
      ".jpeg",
      ".png",
      ".gif",
      ".webp",
      ".svg",
      ".ico",
      ".pdf",
      ".zip",
      ".tar",
      ".gz",
      ".rar",
      ".7z",
      ".mp3",
      ".mp4",
      ".avi",
      ".mov",
      ".mkv",
      ".wav",
      ".woff",
      ".woff2",
      ".ttf",
      ".css",
      ".js",
      ".json",
      ".xml",
      ".rss",
      ".apk",
      ".exe",
      ".dmg",
    )

  fun parse(baseUrl: String, rawHtml: String, maxBodyChars: Int = 8000): ParsedHtml {
    val limitedHtml = if (rawHtml.length > 260_000) rawHtml.substring(0, 260_000) else rawHtml

    // Extract metadata before stripping tags
    val rawTitle =
      TITLE_REGEX.find(limitedHtml)?.groupValues?.getOrNull(1)?.let(::stripTagsClean).orEmpty()
    val rawH1 =
      H1_REGEX.find(limitedHtml)?.groupValues?.getOrNull(1)?.let(::stripTagsClean).orEmpty()

    var metaDescription = ""
    var ogTitle = ""
    var ogImage = ""
    for (match in META_TAG_REGEX.findAll(limitedHtml)) {
      val tag = match.value
      val name = ATTR_NAME_REGEX.find(tag)?.groupValues?.getOrNull(1)?.lowercase().orEmpty()
      val content = ATTR_CONTENT_REGEX.find(tag)?.groupValues?.getOrNull(1).orEmpty()
      if (content.isBlank()) continue
      when (name) {
        "description", "og:description", "twitter:description" -> {
          if (metaDescription.isBlank() || name == "description") {
            metaDescription = decodeEntities(content).trim()
          }
        }
        "og:title" -> if (ogTitle.isBlank()) ogTitle = decodeEntities(content).trim()
        "og:image", "twitter:image" -> {
          if (ogImage.isBlank()) ogImage = resolveUrl(baseUrl, content).orEmpty()
        }
      }
    }

    var canonicalUrl = ""
    var faviconUrl = ""
    for (match in LINK_TAG_REGEX.findAll(limitedHtml)) {
      val tag = match.value
      val rel = ATTR_REL_REGEX.find(tag)?.groupValues?.getOrNull(1)?.lowercase().orEmpty()
      val href = ATTR_HREF_REGEX.find(tag)?.groupValues?.getOrNull(1).orEmpty()
      if (href.isBlank()) continue
      if (canonicalUrl.isBlank() && rel == "canonical") {
        canonicalUrl = resolveUrl(baseUrl, href).orEmpty()
      } else if (faviconUrl.isBlank() && rel.contains("icon")) {
        faviconUrl = resolveUrl(baseUrl, href).orEmpty()
      }
    }

    if (faviconUrl.isBlank()) {
      faviconUrl = defaultFaviconUrl(baseUrl)
    }

    // Extract outlinks
    val links = LinkedHashSet<String>(64)
    for (match in ANCHOR_REGEX.findAll(limitedHtml)) {
      val rawHref = match.groupValues.getOrNull(1)?.trim().orEmpty()
      if (
        rawHref.isEmpty() ||
          rawHref.startsWith("javascript:", ignoreCase = true) ||
          rawHref.startsWith("mailto:", ignoreCase = true) ||
          rawHref.startsWith("tel:", ignoreCase = true) ||
          rawHref.startsWith("data:", ignoreCase = true)
      ) {
        continue
      }
      val resolved = resolveUrl(baseUrl, rawHref) ?: continue
      if (isCrawlableUrl(resolved)) {
        links.add(resolved)
        if (links.size >= 80) break
      }
    }

    // Strip scripts/styles/comments and extract body text
    val withoutNoise =
      limitedHtml.replace(COMMENT_REGEX, " ").replace(SCRIPT_STYLE_REGEX, " ")
    val bodySlice =
      Regex("<body\\b[^>]*>(.*)", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
        .find(withoutNoise)
        ?.groupValues
        ?.getOrNull(1) ?: withoutNoise
    val plainText = stripTagsClean(bodySlice)
    val wordCount =
      if (plainText.isBlank()) 0 else plainText.split(' ').count { it.length > 1 }
    val bodyText =
      if (plainText.length > maxBodyChars) plainText.substring(0, maxBodyChars) else plainText

    val title =
      when {
        rawTitle.isNotBlank() -> rawTitle.take(160)
        ogTitle.isNotBlank() -> ogTitle.take(160)
        rawH1.isNotBlank() -> rawH1.take(160)
        else -> extractDomain(baseUrl)
      }

    val description =
      when {
        metaDescription.isNotBlank() -> metaDescription.take(320)
        bodyText.isNotBlank() -> bodyText.take(260).trimEnd()
        else -> "Indexed page from ${extractDomain(baseUrl)}"
      }

    return ParsedHtml(
      title = title,
      description = description,
      bodyText = bodyText,
      canonicalUrl = canonicalUrl.ifBlank { baseUrl },
      faviconUrl = faviconUrl,
      ogImageUrl = ogImage,
      outlinks = links.toList(),
      wordCount = wordCount,
    )
  }

  fun stripTagsClean(html: String): String {
    val noTags = html.replace(TAG_REGEX, " ")
    val decoded = decodeEntities(noTags)
    return decoded.replace(WHITESPACE_REGEX, " ").trim()
  }

  fun decodeEntities(input: String): String {
    var result =
      input
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&apos;", "'")
        .replace("&#39;", "'")
        .replace("&nbsp;", " ")
        .replace("&ndash;", "-")
        .replace("&mdash;", "—")
        .replace("&hellip;", "...")
        .replace("&copy;", "©")
        .replace("&middot;", "·")
        .replace("&rsquo;", "'")
        .replace("&lsquo;", "'")
        .replace("&rdquo;", "\"")
        .replace("&ldquo;", "\"")
    result =
      NUMERIC_ENTITY_REGEX.replace(result) { m ->
        m.groupValues[1].toIntOrNull()?.toChar()?.toString() ?: m.value
      }
    result =
      HEX_ENTITY_REGEX.replace(result) { m ->
        m.groupValues[1].toIntOrNull(16)?.toChar()?.toString() ?: m.value
      }
    return result
  }

  fun resolveUrl(baseUrl: String, href: String): String? {
    return try {
      val base = URI(baseUrl)
      val resolved = base.resolve(href.trim())
      val scheme = resolved.scheme?.lowercase() ?: return null
      if (scheme != "https" && scheme != "http") return null
      // Upgrade http to https since Android enforces HTTPS-only by default
      val upgradedScheme = "https"
      val cleanUri =
        URI(
          upgradedScheme,
          resolved.userInfo,
          resolved.host?.lowercase(),
          if (resolved.port == 80 || resolved.port == 443) -1 else resolved.port,
          resolved.path?.ifEmpty { "/" } ?: "/",
          resolved.query,
          null,
        )
      cleanUri.toString().takeIf { it.length <= 512 && cleanUri.host != null }
    } catch (_: Exception) {
      null
    }
  }

  fun normalizeSeedUrl(input: String): String {
    val trimmed = input.trim()
    if (trimmed.isEmpty()) return ""
    val withScheme =
      when {
        trimmed.startsWith("https://", ignoreCase = true) -> trimmed
        trimmed.startsWith("http://", ignoreCase = true) ->
          "https://" + trimmed.removePrefix("http://").removePrefix("HTTP://")
        else -> "https://$trimmed"
      }
    return resolveUrl(withScheme, withScheme) ?: withScheme
  }

  fun isCrawlableUrl(url: String): Boolean {
    return try {
      val uri = URI(url)
      val host = uri.host?.lowercase() ?: return false
      if (host.contains("localhost") || host == "127.0.0.1") return false
      val path = uri.path?.lowercase().orEmpty()
      if (SKIPPED_EXTENSIONS.any { path.endsWith(it) }) return false
      // Skip common noisy Wikipedia edit/special namespaces for higher quality index
      if (
        host.contains("wikipedia.org") &&
          (path.contains("/wiki/special:") ||
            path.contains("/wiki/talk:") ||
            path.contains("/wiki/user:") ||
            path.contains("/wiki/file:") ||
            path.contains("/wiki/template:") ||
            path.contains("/wiki/category:") ||
            path.contains("/wiki/help:") ||
            path.contains("/w/index.php"))
      ) {
        return false
      }
      true
    } catch (_: Exception) {
      false
    }
  }

  fun extractDomain(url: String): String {
    return try {
      URI(url).host?.lowercase()?.removePrefix("www.") ?: url
    } catch (_: Exception) {
      url
    }
  }

  fun formatSiteName(domain: String): String {
    val base = domain.removePrefix("en.").substringBefore('.')
    return base.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
  }

  fun formatBreadcrumb(url: String): String {
    return try {
      val uri = URI(url)
      val host = uri.host?.removePrefix("www.").orEmpty()
      val segments =
        uri.path
          ?.split('/')
          ?.filter { it.isNotBlank() }
          ?.take(3)
          ?.map { it.replace('_', ' ').replace('-', ' ').take(28) }
          .orEmpty()
      if (segments.isEmpty()) host else "$host › ${segments.joinToString(" › ")}"
    } catch (_: Exception) {
      url.take(60)
    }
  }

  fun defaultFaviconUrl(url: String): String {
    val host = extractDomain(url)
    return "https://www.google.com/s2/favicons?sz=64&domain=$host"
  }
}
