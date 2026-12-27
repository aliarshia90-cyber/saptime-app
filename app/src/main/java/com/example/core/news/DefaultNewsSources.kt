package com.example.core.news

import com.example.data.local.entity.NewsSourceEntity
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject

/**
 * Verified real public RSS/Atom sources pre-configured so the user never has to enter URLs.
 * Categories are refined automatically per article via [NewsAutoCategorizer].
 */
object DefaultNewsSources {
  val builtInSources: List<NewsSourceEntity> =
    listOf(
      NewsSourceEntity(
        title = "ایلنا (خبرگزاری کار ایران)",
        feedUrl = "https://www.ilna.ir/feeds/",
        categoryId = NewsCategory.HOT_WORKERS.id,
        isEnabled = true,
        isUserAdded = false,
      ),
      NewsSourceEntity(
        title = "ایسنا - اقتصاد و دستمزد",
        feedUrl = "https://www.isna.ir/rss/tp/34",
        categoryId = NewsCategory.ECONOMY.id,
        isEnabled = true,
        isUserAdded = false,
      ),
      NewsSourceEntity(
        title = "ایسنا - اخبار عمومی",
        feedUrl = "https://www.isna.ir/rss",
        categoryId = NewsCategory.GENERAL.id,
        isEnabled = true,
        isUserAdded = false,
      ),
      NewsSourceEntity(
        title = "مهر - اخبار عمومی و کار",
        feedUrl = "https://www.mehrnews.com/rss",
        categoryId = NewsCategory.GENERAL.id,
        isEnabled = true,
        isUserAdded = false,
      ),
      NewsSourceEntity(
        title = "ایرنا - اخبار روز",
        feedUrl = "https://www.irna.ir/rss",
        categoryId = NewsCategory.GENERAL.id,
        isEnabled = true,
        isUserAdded = false,
      ),
      NewsSourceEntity(
        title = "تسنیم - اخبار بین‌الملل (EN)",
        feedUrl = "https://www.tasnimnews.ir/en/rss/feed/0/0/8/1/TopStories",
        categoryId = NewsCategory.GENERAL.id,
        isEnabled = false,
        isUserAdded = false,
      ),
      NewsSourceEntity(
        title = "ILOSTAT (آمار کار بین‌المللی)",
        feedUrl = "https://ilostat.ilo.org/feed/",
        categoryId = NewsCategory.WAGES.id,
        isEnabled = false,
        isUserAdded = false,
      ),
    )

  private val client: OkHttpClient by lazy {
    OkHttpClient.Builder()
      .connectTimeout(10, TimeUnit.SECONDS)
      .readTimeout(12, TimeUnit.SECONDS)
      .followRedirects(true)
      .build()
  }

  /**
   * Parses an optional remote JSON feed manifest so sources can be updated remotely
   * without releasing a new APK. Supports either `[...]` or `{"sources":[...]}`.
   */
  fun parseRemoteFeedConfigJson(rawJson: String): Result<List<NewsSourceEntity>> =
    runCatching {
      val trimmed = rawJson.trim()
      val arr =
        if (trimmed.startsWith("[")) JSONArray(trimmed)
        else JSONObject(trimmed).getJSONArray("sources")
      val out = mutableListOf<NewsSourceEntity>()
      for (i in 0 until arr.length()) {
        val o = arr.getJSONObject(i)
        val title = o.optString("title", "").trim()
        val url = o.optString("feedUrl", o.optString("url", "")).trim()
        if (title.isBlank() || NewsRepository.validatePublicFeedUrl(url).isFailure) continue
        val catId = NewsCategory.fromId(o.optString("categoryId", NewsCategory.GENERAL.id)).id
        out.add(
          NewsSourceEntity(
            title = title,
            feedUrl = url,
            categoryId = catId,
            isEnabled = o.optBoolean("isEnabled", true),
            isUserAdded = false,
          )
        )
      }
      out
    }

  suspend fun fetchRemoteSources(configUrl: String): Result<List<NewsSourceEntity>> =
    withContext(Dispatchers.IO) {
      val safeUrl = NewsRepository.validatePublicFeedUrl(configUrl).getOrElse {
        return@withContext Result.failure(it)
      }
      runCatching {
        val req =
          Request.Builder()
            .url(safeUrl)
            .header("User-Agent", "SabtTimeNewsReader/1.1")
            .build()
        client.newCall(req).execute().use { resp ->
          if (!resp.isSuccessful) {
            throw IllegalStateException("خطای سرور (${resp.code})")
          }
          val body = resp.body ?: throw IllegalStateException("پاسخ تنظیمات خالی است.")
          val out = ByteArrayOutputStream()
          val buf = ByteArray(4096)
          var total = 0
          body.byteStream().use { input ->
            while (true) {
              val read = input.read(buf)
              if (read <= 0) break
              total += read
              if (total > 512 * 1024) throw IllegalStateException("حجم فایل تنظیمات بیش از حد مجاز است.")
              out.write(buf, 0, read)
            }
          }
          parseRemoteFeedConfigJson(out.toString(Charsets.UTF_8.name())).getOrThrow()
        }
      }
    }
}

object NewsAutoCategorizer {
  private val wageKeywords =
    listOf("دستمزد", "حقوق", "فیش حقوقی", "حداقل حقوق", "بن کارگری", "حق مسکن", "عیدی", "پاداش", "سنوات", "مزایا", "wage", "salary", "payroll")
  private val laborLawKeywords =
    listOf("قانون کار", "قرارداد کار", "اخراج", "اضافه‌کاری", "اضافه کاری", "تعطیل کاری", "مرخصی", "ساعت کاری", "شورای عالی کار", "اداره کار", "دیوان عدالت", "بخشنامه", "labor law")
  private val insuranceKeywords =
    listOf("تأمین اجتماعی", "تامین اجتماعی", "بیمه", "بازنشست", "مستمری", "درمان", "حق بیمه", "صندوق بازنشستگی", "بیمه بیکاری", "pension", "insurance")
  private val workerHotKeywords =
    listOf("کارگر", "کارگران", "کارگری", "تجمع", "اعتصاب", "تشکل", "کارخانه", "معیشت کارگر", "سبد معیشت", "worker", "labour", "labor")
  private val economyKeywords =
    listOf("اقتصاد", "تورم", "دلار", "سکه", "طلا", "ارز", "بورس", "مالیات", "یارانه", "بودجه", "کالا", "بانک مرکزی", "inflation", "economy", "tax")

  fun classify(title: String, summary: String, fallbackCategoryId: String): String {
    val haystack = "$title $summary".lowercase()
    return when {
      insuranceKeywords.any { haystack.contains(it) } -> NewsCategory.INSURANCE.id
      laborLawKeywords.any { haystack.contains(it) } -> NewsCategory.LABOR_LAW.id
      wageKeywords.any { haystack.contains(it) } -> NewsCategory.WAGES.id
      workerHotKeywords.any { haystack.contains(it) } -> NewsCategory.HOT_WORKERS.id
      economyKeywords.any { haystack.contains(it) } -> NewsCategory.ECONOMY.id
      else -> {
        val fb = NewsCategory.fromId(fallbackCategoryId)
        if (fb == NewsCategory.ALL) NewsCategory.GENERAL.id else fb.id
      }
    }
  }
}
