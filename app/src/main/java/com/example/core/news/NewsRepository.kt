package com.example.core.news

import com.example.data.local.entity.NewsArticleEntity
import com.example.data.local.entity.NewsSourceEntity
import com.example.data.repository.SabttimeOfflineRepository
import java.net.InetAddress
import java.net.URI
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

data class FeedRefreshSummary(
  val sourcesAttempted: Int,
  val sourcesSucceeded: Int,
  val newArticlesAdded: Int,
  val errors: List<String>,
)

object NewsRepository {
  private val client: OkHttpClient by lazy {
    OkHttpClient.Builder()
      .connectTimeout(12, TimeUnit.SECONDS)
      .readTimeout(15, TimeUnit.SECONDS)
      .followRedirects(true)
      .build()
  }

  fun validatePublicFeedUrl(rawUrl: String): Result<String> {
    val trimmed = rawUrl.trim()
    val uri = runCatching { URI(trimmed) }.getOrNull()
      ?: return Result.failure(IllegalArgumentException("نشانی فید معتبر نیست."))
    val scheme = uri.scheme?.lowercase().orEmpty()
    if (scheme != "https" && scheme != "http") {
      return Result.failure(IllegalArgumentException("فقط نشانی‌های http و https مجاز هستند."))
    }
    val host = uri.host?.lowercase().orEmpty()
    if (host.isBlank() || host == "localhost" || host.endsWith(".local")) {
      return Result.failure(IllegalArgumentException("نشانی میزبان مجاز نیست."))
    }
    val numericOrPrivate =
      host == "127.0.0.1" ||
        host == "::1" ||
        host.startsWith("10.") ||
        host.startsWith("192.168.") ||
        host.startsWith("169.254.") ||
        host.startsWith("172.16.") ||
        host.startsWith("172.17.") ||
        host.startsWith("172.18.") ||
        host.startsWith("172.19.") ||
        host.startsWith("172.2") ||
        host.startsWith("172.30.") ||
        host.startsWith("172.31.")
    if (numericOrPrivate) {
      return Result.failure(IllegalArgumentException("نشانی‌های داخلی یا محلی پشتیبانی نمی‌شوند."))
    }
    return Result.success(trimmed)
  }

  private fun isResolvedHostSafe(host: String): Boolean =
    runCatching {
      val addresses = InetAddress.getAllByName(host)
      addresses.none {
        it.isAnyLocalAddress || it.isLoopbackAddress || it.isLinkLocalAddress || it.isSiteLocalAddress
      }
    }.getOrDefault(false)

  suspend fun refreshSource(
    repo: SabttimeOfflineRepository,
    source: NewsSourceEntity,
  ): Result<Int> =
    withContext(Dispatchers.IO) {
      val validatedUrl = validatePublicFeedUrl(source.feedUrl).getOrElse {
        repo.updateNewsSourceStatus(source.id, System.currentTimeMillis(), it.message ?: "نشانی نامعتبر")
        return@withContext Result.failure(it)
      }
      val host = URI(validatedUrl).host.orEmpty()
      if (!isResolvedHostSafe(host)) {
        val msg = "دسترسی به این نشانی مسدود یا نامعتبر است."
        repo.updateNewsSourceStatus(source.id, System.currentTimeMillis(), msg)
        return@withContext Result.failure(IllegalArgumentException(msg))
      }

      runCatching {
        val req =
          Request.Builder()
            .url(validatedUrl)
            .header("User-Agent", "SabtTimeNewsReader/1.0")
            .build()
        client.newCall(req).execute().use { resp ->
          if (!resp.isSuccessful) {
            throw IllegalStateException("خطای سرور (${resp.code})")
          }
          val body = resp.body ?: throw IllegalStateException("پاسخ فید خالی است.")
          val parsed = body.byteStream().use { RssAtomParser.parse(it) }
          var added = 0
          for (item in parsed) {
            val inserted =
              repo.insertNewsArticleIgnore(
                NewsArticleEntity(
                  dedupKey = item.dedupKey,
                  sourceId = source.id,
                  sourceTitle = source.title,
                  title = item.title,
                  summary = item.summary,
                  contentText = item.contentText,
                  linkUrl = item.linkUrl,
                  imageUrl = item.imageUrl,
                  categoryId = source.categoryId,
                  publishedAt = item.publishedAtMillis,
                )
              )
            if (inserted != -1L) added++
          }
          repo.updateNewsSourceStatus(
            source.id,
            System.currentTimeMillis(),
            "موفق • ${parsed.size} خبر بررسی شد (${added} جدید)",
          )
          added
        }
      }.onFailure { err ->
        repo.updateNewsSourceStatus(
          source.id,
          System.currentTimeMillis(),
          err.message ?: "خطا در دریافت فید",
        )
      }
    }

  suspend fun refreshAllEnabled(repo: SabttimeOfflineRepository): FeedRefreshSummary =
    withContext(Dispatchers.IO) {
      val sources = repo.getEnabledNewsSources()
      var succeeded = 0
      var added = 0
      val errors = mutableListOf<String>()
      for (src in sources) {
        val res = refreshSource(repo, src)
        res.onSuccess {
          succeeded++
          added += it
        }.onFailure {
          errors.add("${src.title}: ${it.message ?: "خطا"}")
        }
      }
      FeedRefreshSummary(
        sourcesAttempted = sources.size,
        sourcesSucceeded = succeeded,
        newArticlesAdded = added,
        errors = errors,
      )
    }
}
