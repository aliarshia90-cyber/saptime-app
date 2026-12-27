package com.example.core.news

import com.example.data.local.entity.NewsArticleEntity
import com.example.data.local.entity.NewsSourceEntity
import com.example.data.repository.SabttimeOfflineRepository
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.InetAddress
import java.net.SocketTimeoutException
import java.net.URI
import java.net.UnknownHostException
import java.net.UnknownServiceException
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLException
import kotlinx.coroutines.CancellationException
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
  private const val MAX_FEED_BYTES = 4 * 1024 * 1024 // 4 MB safety cap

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
      addresses.isNotEmpty() &&
        addresses.none {
          it.isAnyLocalAddress || it.isLoopbackAddress || it.isLinkLocalAddress || it.isSiteLocalAddress
        }
    }.getOrDefault(false)

  private fun readBytesCapped(input: InputStream, maxBytes: Int): ByteArray {
    val out = ByteArrayOutputStream()
    val buf = ByteArray(8192)
    var total = 0
    while (true) {
      val read = input.read(buf)
      if (read <= 0) break
      total += read
      if (total > maxBytes) {
        throw IllegalStateException("حجم فید بیش از حد مجاز است.")
      }
      out.write(buf, 0, read)
    }
    return out.toByteArray()
  }

  private fun friendlyErrorMessage(err: Throwable): String =
    when (err) {
      is UnknownHostException -> "اتصال اینترنت برقرار نیست یا نشانی سرور یافت نشد."
      is SocketTimeoutException -> "زمان اتصال به سرور به پایان رسید؛ دوباره تلاش کنید."
      is SSLException -> "خطا در برقراری اتصال امن (SSL) با سرور."
      is UnknownServiceException -> "اتصال ناامن HTTP توسط اندروید مجاز نیست؛ از نشانی https استفاده کنید."
      else -> err.message?.takeIf { it.isNotBlank() } ?: "خطای نامشخص در دریافت اخبار."
    }

  private suspend fun safeUpdateSourceStatus(
    repo: SabttimeOfflineRepository,
    id: Long,
    ts: Long,
    status: String,
  ) {
    runCatching { repo.updateNewsSourceStatus(id, ts, status) }
  }

  suspend fun refreshSource(
    repo: SabttimeOfflineRepository,
    source: NewsSourceEntity,
  ): Result<Int> =
    withContext(Dispatchers.IO) {
      val validatedUrl = validatePublicFeedUrl(source.feedUrl).getOrElse {
        val msg = friendlyErrorMessage(it)
        safeUpdateSourceStatus(repo, source.id, System.currentTimeMillis(), msg)
        return@withContext Result.failure(IllegalArgumentException(msg))
      }
      val host = runCatching { URI(validatedUrl).host.orEmpty() }.getOrDefault("")
      if (host.isBlank() || !isResolvedHostSafe(host)) {
        val msg = "عدم دسترسی به میزبان؛ اتصال اینترنت یا نشانی فید را بررسی کنید."
        safeUpdateSourceStatus(repo, source.id, System.currentTimeMillis(), msg)
        return@withContext Result.failure(IllegalArgumentException(msg))
      }

      try {
        val req =
          Request.Builder()
            .url(validatedUrl)
            .header("User-Agent", "SabtTimeNewsReader/1.1")
            .build()
        client.newCall(req).execute().use { resp ->
          if (!resp.isSuccessful) {
            throw IllegalStateException("خطای سرور (${resp.code})")
          }
          val body = resp.body ?: throw IllegalStateException("پاسخ فید خالی است.")
          val rawBytes = body.byteStream().use { readBytesCapped(it, MAX_FEED_BYTES) }
          if (rawBytes.isEmpty()) {
            throw IllegalStateException("پاسخ فید خالی است.")
          }
          val parsed = ByteArrayInputStream(rawBytes).use { RssAtomParser.parse(it) }
          if (parsed.isEmpty()) {
            val msg = "خبری در این فید یافت نشد."
            safeUpdateSourceStatus(repo, source.id, System.currentTimeMillis(), msg)
            return@withContext Result.success(0)
          }
          var added = 0
          for (item in parsed) {
            if (item.title.isBlank()) continue
            val safeImage =
              if (item.imageUrl.isNotBlank() && validatePublicFeedUrl(item.imageUrl).isSuccess) {
                item.imageUrl
              } else {
                ""
              }
            val inserted =
              runCatching {
                repo.insertNewsArticleIgnore(
                  NewsArticleEntity(
                    dedupKey = item.dedupKey,
                    sourceId = source.id,
                    sourceTitle = source.title.ifBlank { "منبع خبری" },
                    title = item.title,
                    summary = item.summary,
                    contentText = item.contentText,
                    linkUrl = item.linkUrl,
                    imageUrl = safeImage,
                    categoryId =
                      NewsAutoCategorizer.classify(
                        title = item.title,
                        summary = item.summary,
                        fallbackCategoryId = source.categoryId.ifBlank { NewsCategory.GENERAL.id },
                      ),
                    publishedAt = item.publishedAtMillis,
                  )
                )
              }.getOrDefault(-1L)
            if (inserted != -1L) added++
          }
          safeUpdateSourceStatus(
            repo,
            source.id,
            System.currentTimeMillis(),
            "موفق • ${parsed.size} خبر بررسی شد ($added جدید)",
          )
          Result.success(added)
        }
      } catch (ce: CancellationException) {
        throw ce
      } catch (err: Throwable) {
        val msg = friendlyErrorMessage(err)
        safeUpdateSourceStatus(repo, source.id, System.currentTimeMillis(), msg)
        Result.failure(IllegalStateException(msg, err))
      }
    }

  suspend fun refreshAllEnabled(repo: SabttimeOfflineRepository): FeedRefreshSummary =
    withContext(Dispatchers.IO) {
      val sources =
        try {
          repo.getEnabledNewsSources()
        } catch (ce: CancellationException) {
          throw ce
        } catch (err: Throwable) {
          return@withContext FeedRefreshSummary(
            sourcesAttempted = 0,
            sourcesSucceeded = 0,
            newArticlesAdded = 0,
            errors = listOf(friendlyErrorMessage(err)),
          )
        }
      var succeeded = 0
      var added = 0
      val errors = mutableListOf<String>()
      for (src in sources) {
        val res = refreshSource(repo, src)
        res.onSuccess {
          succeeded++
          added += it
        }.onFailure {
          errors.add("${src.title}: ${friendlyErrorMessage(it)}")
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
