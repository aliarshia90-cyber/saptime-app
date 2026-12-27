package com.example.core.news

import android.util.Xml
import java.io.InputStream
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserException

object RssAtomParser {
  private const val MAX_HTML_INPUT_LENGTH = 20_000

  private val datePatterns =
    listOf(
      "EEE, dd MMM yyyy HH:mm:ss Z",
      "EEE, dd MMM yyyy HH:mm:ss zzz",
      "dd MMM yyyy HH:mm:ss Z",
      "yyyy-MM-dd'T'HH:mm:ss'Z'",
      "yyyy-MM-dd'T'HH:mm:ssXXX",
      "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
      "yyyy-MM-dd'T'HH:mm:ss",
      "yyyy-MM-dd HH:mm:ss",
    )

  fun parse(inputStream: InputStream): List<ParsedFeedArticle> {
    val parser =
      Xml.newPullParser()
        ?: throw IllegalStateException("موتور پردازش XML در دسترس نیست.")
    parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, true)
    runCatching {
      parser.setFeature("http://xml.org/sax/features/external-general-entities", false)
      parser.setFeature("http://xml.org/sax/features/external-parameter-entities", false)
    }

    return try {
      parser.setInput(inputStream, null)
      parseInternal(parser)
    } catch (e: XmlPullParserException) {
      throw IllegalArgumentException("ساختار فید RSS/Atom معتبر نیست.", e)
    }
  }

  private fun parseInternal(parser: XmlPullParser): List<ParsedFeedArticle> {
    val items = mutableListOf<ParsedFeedArticle>()
    var inItem = false
    var isAtomEntry = false

    var title = ""
    var summary = ""
    var content = ""
    var link = ""
    var guid = ""
    var imageUrl = ""
    var pubDateRaw = ""

    var eventType = parser.eventType
    while (eventType != XmlPullParser.END_DOCUMENT) {
      when (eventType) {
        XmlPullParser.START_TAG -> {
          val localName = parser.name?.lowercase(Locale.US).orEmpty()
          val prefix = parser.prefix?.lowercase(Locale.US).orEmpty()
          when {
            localName == "item" || localName == "entry" -> {
              inItem = true
              isAtomEntry = localName == "entry"
              title = ""
              summary = ""
              content = ""
              link = ""
              guid = ""
              imageUrl = ""
              pubDateRaw = ""
            }
            inItem && localName == "title" -> title = readText(parser)
            inItem && (localName == "description" || localName == "summary") -> {
              val raw = readText(parser)
              if (summary.isBlank()) summary = raw
              if (imageUrl.isBlank()) imageUrl = extractFirstImgSrc(raw)
            }
            inItem && (localName == "encoded" || localName == "content") -> {
              val raw = readText(parser)
              if (content.isBlank()) content = raw
              if (imageUrl.isBlank()) imageUrl = extractFirstImgSrc(raw)
            }
            inItem && localName == "link" -> {
              val href = parser.getAttributeValue(null, "href").orEmpty()
              val rel = parser.getAttributeValue(null, "rel").orEmpty()
              val type = parser.getAttributeValue(null, "type").orEmpty()
              if (href.isNotBlank()) {
                if (type.startsWith("image/") && imageUrl.isBlank()) {
                  imageUrl = href
                } else if (link.isBlank() || rel == "alternate") {
                  link = href
                }
              } else {
                val txt = readText(parser)
                if (txt.isNotBlank() && link.isBlank()) link = txt
              }
            }
            inItem && (localName == "guid" || localName == "id") -> guid = readText(parser)
            inItem && (localName == "pubdate" || localName == "published" || localName == "updated" || localName == "date") -> {
              val raw = readText(parser)
              if (pubDateRaw.isBlank()) pubDateRaw = raw
            }
            inItem && localName == "enclosure" -> {
              val url = parser.getAttributeValue(null, "url").orEmpty()
              val type = parser.getAttributeValue(null, "type").orEmpty()
              if (url.isNotBlank() && (type.startsWith("image/") || isImageUrl(url)) && imageUrl.isBlank()) {
                imageUrl = url
              }
            }
            inItem && prefix == "media" && (localName == "content" || localName == "thumbnail") -> {
              val url = parser.getAttributeValue(null, "url").orEmpty()
              if (url.isNotBlank() && imageUrl.isBlank()) {
                imageUrl = url
              }
            }
          }
        }
        XmlPullParser.END_TAG -> {
          val localName = parser.name?.lowercase(Locale.US).orEmpty()
          if (inItem && ((isAtomEntry && localName == "entry") || (!isAtomEntry && localName == "item"))) {
            val cleanTitle = stripHtml(title).trim()
            val cleanLink = sanitizeSafeWebUrl(link.trim())
            if (cleanTitle.isNotBlank()) {
              val cleanSummary = stripHtml(summary).trim()
              val cleanContent = stripHtml(content.ifBlank { summary }).trim()
              val safeImage = sanitizeSafeWebUrl(imageUrl.trim())
              val keySource = guid.ifBlank { cleanLink.ifBlank { cleanTitle } }
              items.add(
                ParsedFeedArticle(
                  dedupKey = sha256(keySource),
                  title = cleanTitle,
                  summary = cleanSummary.ifBlank { cleanContent.take(220) },
                  contentText = cleanContent.ifBlank { cleanSummary },
                  linkUrl = cleanLink,
                  imageUrl = safeImage,
                  publishedAtMillis = parseDateMillis(pubDateRaw),
                )
              )
            }
            inItem = false
          }
        }
      }
      if (parser.eventType == XmlPullParser.END_DOCUMENT) break
      eventType = parser.next()
    }
    return items
  }

  private fun readText(parser: XmlPullParser): String {
    val sb = StringBuilder()
    var depth = 1
    while (depth > 0) {
      if (parser.eventType == XmlPullParser.END_DOCUMENT) break
      when (parser.next()) {
        XmlPullParser.TEXT -> sb.append(parser.text.orEmpty())
        XmlPullParser.START_TAG -> depth++
        XmlPullParser.END_TAG -> depth--
        XmlPullParser.END_DOCUMENT -> break
      }
    }
    return sb.toString()
  }

  fun sanitizeSafeWebUrl(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.isBlank()) return ""
    val lower = trimmed.lowercase(Locale.US)
    return if (lower.startsWith("https://") || lower.startsWith("http://")) trimmed else ""
  }

  private fun isImageUrl(url: String): Boolean {
    val lower = url.lowercase(Locale.US).substringBefore('?')
    return lower.endsWith(".jpg") || lower.endsWith(".jpeg") ||
      lower.endsWith(".png") || lower.endsWith(".webp") || lower.endsWith(".gif")
  }

  private fun extractFirstImgSrc(html: String): String {
    if (html.isBlank()) return ""
    val bounded = if (html.length > MAX_HTML_INPUT_LENGTH) html.take(MAX_HTML_INPUT_LENGTH) else html
    val match = Regex("""<img[^>]+src=["']([^"']+)["']""", RegexOption.IGNORE_CASE).find(bounded)
    return match?.groupValues?.getOrNull(1).orEmpty()
  }

  fun stripHtml(input: String): String {
    if (input.isBlank()) return ""
    val bounded = if (input.length > MAX_HTML_INPUT_LENGTH) input.take(MAX_HTML_INPUT_LENGTH) else input
    return bounded
      .replace(Regex("<script[^>]*>[\\s\\S]*?</script>", RegexOption.IGNORE_CASE), " ")
      .replace(Regex("<style[^>]*>[\\s\\S]*?</style>", RegexOption.IGNORE_CASE), " ")
      .replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
      .replace(Regex("</p>", RegexOption.IGNORE_CASE), "\n")
      .replace(Regex("<[^>]+>"), " ")
      .replace("&nbsp;", " ")
      .replace("&amp;", "&")
      .replace("&lt;", "<")
      .replace("&gt;", ">")
      .replace("&quot;", "\"")
      .replace("&#39;", "'")
      .replace(Regex("[ \\t]+"), " ")
      .replace(Regex("\\n{3,}"), "\n\n")
      .trim()
  }

  private fun parseDateMillis(raw: String): Long {
    val trimmed = raw.trim()
    if (trimmed.isBlank()) return System.currentTimeMillis()
    for (pattern in datePatterns) {
      val parsed =
        runCatching {
          SimpleDateFormat(pattern, Locale.US).apply {
            isLenient = true
            timeZone = TimeZone.getTimeZone("UTC")
          }.parse(trimmed)?.time
        }.getOrNull()
      if (parsed != null && parsed > 0L) return parsed
    }
    return System.currentTimeMillis()
  }

  private fun sha256(text: String): String {
    val bytes = MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8))
    return bytes.joinToString("") { "%02x".format(it) }
  }
}
