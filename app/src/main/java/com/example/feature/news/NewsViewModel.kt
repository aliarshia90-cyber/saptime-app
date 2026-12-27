package com.example.feature.news

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.news.NewsCategory
import com.example.core.news.NewsRepository
import com.example.core.news.NewsSortOrder
import com.example.data.local.SabttimeDatabase
import com.example.data.local.entity.NewsArticleEntity
import com.example.data.local.entity.NewsSourceEntity
import com.example.data.repository.SabttimeOfflineRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class NewsUiState(
  val articles: List<NewsArticleEntity> = emptyList(),
  val sources: List<NewsSourceEntity> = emptyList(),
  val selectedCategory: NewsCategory = NewsCategory.ALL,
  val sortOrder: NewsSortOrder = NewsSortOrder.LATEST,
  val searchQuery: String = "",
  val bookmarkedOnly: Boolean = false,
  val isRefreshing: Boolean = false,
  val statusMessage: String? = null,
  val lastErrorMessage: String? = null,
  val lastUpdatedMillis: Long = 0L,
)

class NewsViewModel(application: Application) : AndroidViewModel(application) {
  private val repo = SabttimeOfflineRepository(SabttimeDatabase.getInstance(application))

  private val selectedCategory = MutableStateFlow(NewsCategory.ALL)
  private val sortOrder = MutableStateFlow(NewsSortOrder.LATEST)
  private val searchQuery = MutableStateFlow("")
  private val bookmarkedOnly = MutableStateFlow(false)
  private val isRefreshing = MutableStateFlow(false)
  private val statusMessage = MutableStateFlow<String?>(null)
  private val lastErrorMessage = MutableStateFlow<String?>(null)

  private val filterState =
    combine(selectedCategory, sortOrder, searchQuery, bookmarkedOnly) { cat, sort, q, bm ->
      Triple(Pair(cat, sort), q, bm)
    }

  private val metaState =
    combine(isRefreshing, statusMessage, lastErrorMessage) { refreshing, msg, err ->
      Triple(refreshing, msg, err)
    }

  private val safeArticlesFlow =
    repo.allNewsArticles.catch { err ->
      lastErrorMessage.value = "خطا در خواندن کش اخبار: ${err.message ?: "خطای پایگاه داده"}"
      emit(emptyList())
    }

  private val safeSourcesFlow =
    repo.allNewsSources.catch { err ->
      lastErrorMessage.value = "خطا در خواندن منابع خبری: ${err.message ?: "خطای پایگاه داده"}"
      emit(emptyList())
    }

  val uiState: StateFlow<NewsUiState> =
    combine(
      safeArticlesFlow,
      safeSourcesFlow,
      filterState,
      metaState,
    ) { articles, sources, filter, meta ->
      val (catSort, q, bm) = filter
      val (cat, sort) = catSort
      val (refreshing, msg, err) = meta
      val normalizedQ = q.trim().lowercase()

      var list =
        articles.filter { article ->
          val matchCat = cat == NewsCategory.ALL || article.categoryId == cat.id
          val matchBm = !bm || article.isBookmarked
          val matchQ =
            normalizedQ.isEmpty() ||
              article.title.lowercase().contains(normalizedQ) ||
              article.summary.lowercase().contains(normalizedQ) ||
              article.sourceTitle.lowercase().contains(normalizedQ)
          matchCat && matchBm && matchQ
        }

      list =
        when (sort) {
          NewsSortOrder.LATEST -> list.sortedByDescending { it.publishedAt }
          NewsSortOrder.HOT -> {
            val threeDaysAgo = System.currentTimeMillis() - (3L * 24 * 60 * 60 * 1000)
            list.sortedWith(
              compareByDescending<NewsArticleEntity> { it.publishedAt >= threeDaysAgo }
                .thenByDescending { it.publishedAt }
            )
          }
          NewsSortOrder.OLDEST -> list.sortedBy { it.publishedAt }
        }

      NewsUiState(
        articles = list,
        sources = sources,
        selectedCategory = cat,
        sortOrder = sort,
        searchQuery = q,
        bookmarkedOnly = bm,
        isRefreshing = refreshing,
        statusMessage = msg,
        lastErrorMessage = err,
        lastUpdatedMillis = sources.maxOfOrNull { it.lastFetchedAt } ?: 0L,
      )
    }.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = NewsUiState(),
    )

  private var autoBootstrapAttempted = false

  fun bootstrapIfNeeded() {
    if (autoBootstrapAttempted) return
    autoBootstrapAttempted = true
    viewModelScope.launch {
      try {
        repo.ensureInitialDefaults()
        val enabled = repo.getEnabledNewsSources()
        if (enabled.isNotEmpty() && uiState.value.articles.isEmpty()) {
          refreshAll()
        }
      } catch (ce: CancellationException) {
        throw ce
      } catch (_: Throwable) {
        // Non-fatal offline boot
      }
    }
  }

  fun restoreBuiltInSources() {
    viewModelScope.launch {
      try {
        repo.seedBuiltInNewsSources()
        statusMessage.value = "منابع پیش‌فرض معتبر دوباره اضافه شدند."
      } catch (ce: CancellationException) {
        throw ce
      } catch (_: Throwable) {
        statusMessage.value = "خطا در افزودن منابع پیش‌فرض."
      }
    }
  }

  fun importRemoteFeedManifest(configUrl: String) {
    viewModelScope.launch {
      isRefreshing.value = true
      lastErrorMessage.value = null
      try {
        val res = com.example.core.news.DefaultNewsSources.fetchRemoteSources(configUrl)
        res.onSuccess { list ->
          var added = 0
          list.forEach { src ->
            if (repo.insertNewsSourceIgnore(src) != -1L) added++
          }
          statusMessage.value =
            if (list.isEmpty()) "هیچ منبع معتبری در فایل تنظیمات یافت نشد."
            else "فهرست از راه دور بررسی شد؛ $added منبع جدید افزوده شد."
        }.onFailure { err ->
          val msg = "دریافت فهرست منابع ناموفق بود: ${err.message ?: "خطای شبکه"}"
          lastErrorMessage.value = msg
          statusMessage.value = msg
        }
      } catch (ce: CancellationException) {
        throw ce
      } finally {
        isRefreshing.value = false
      }
    }
  }

  fun setCategory(category: NewsCategory) {
    selectedCategory.value = category
  }

  fun setSortOrder(order: NewsSortOrder) {
    sortOrder.value = order
  }

  fun setSearchQuery(query: String) {
    searchQuery.value = query
  }

  fun toggleBookmarkedOnly() {
    bookmarkedOnly.value = !bookmarkedOnly.value
  }

  fun clearStatus() {
    statusMessage.value = null
  }

  fun clearError() {
    lastErrorMessage.value = null
  }

  fun toggleBookmark(article: NewsArticleEntity) {
    viewModelScope.launch {
      try {
        repo.setNewsBookmarked(article.id, !article.isBookmarked)
      } catch (ce: CancellationException) {
        throw ce
      } catch (_: Throwable) {
        statusMessage.value = "ذخیره نشانه‌گذاری ناموفق بود."
      }
    }
  }

  fun markRead(article: NewsArticleEntity) {
    if (!article.isRead) {
      viewModelScope.launch {
        try {
          repo.markNewsRead(article.id)
        } catch (ce: CancellationException) {
          throw ce
        } catch (_: Throwable) {
          // Non-fatal
        }
      }
    }
  }

  fun refreshAll() {
    if (isRefreshing.value) return
    viewModelScope.launch {
      isRefreshing.value = true
      lastErrorMessage.value = null
      try {
        val summary = NewsRepository.refreshAllEnabled(repo)
        when {
          summary.sourcesAttempted == 0 && summary.errors.isEmpty() -> {
            statusMessage.value =
              "هنوز منبع خبری فعالی ثبت نشده است. از دکمه تنظیمات منابع یک فید RSS/Atom اضافه کنید."
          }
          summary.errors.isEmpty() -> {
            lastErrorMessage.value = null
            statusMessage.value =
              "${summary.sourcesSucceeded} منبع بررسی شد؛ ${summary.newArticlesAdded} خبر جدید ذخیره شد."
          }
          else -> {
            val detail = summary.errors.first()
            lastErrorMessage.value =
              if (summary.sourcesSucceeded == 0) "دریافت اخبار ناموفق بود: $detail"
              else "${summary.sourcesSucceeded} از ${summary.sourcesAttempted} منبع موفق بود. خطا: $detail"
            statusMessage.value = lastErrorMessage.value
          }
        }
      } catch (ce: CancellationException) {
        throw ce
      } catch (err: Throwable) {
        val msg = "خطا در دریافت اخبار: ${err.message ?: "اتصال اینترنت را بررسی کنید."}"
        lastErrorMessage.value = msg
        statusMessage.value = msg
      } finally {
        isRefreshing.value = false
      }
    }
  }

  fun addSource(title: String, url: String, category: NewsCategory) {
    val cleanTitle = title.trim()
    if (cleanTitle.isBlank()) {
      statusMessage.value = "عنوان منبع خبری نمی‌تواند خالی باشد."
      return
    }
    val validated = NewsRepository.validatePublicFeedUrl(url)
    validated.onFailure {
      statusMessage.value = it.message ?: "نشانی فید نامعتبر است."
      return
    }
    viewModelScope.launch {
      val cleanUrl = validated.getOrThrow()
      isRefreshing.value = true
      lastErrorMessage.value = null
      try {
        val id =
          repo.saveNewsSource(
            NewsSourceEntity(
              title = cleanTitle,
              feedUrl = cleanUrl,
              categoryId = category.id,
              isEnabled = true,
              isUserAdded = true,
            )
          )
        val fetchRes =
          NewsRepository.refreshSource(
            repo,
            NewsSourceEntity(
              id = id,
              title = cleanTitle,
              feedUrl = cleanUrl,
              categoryId = category.id,
              isEnabled = true,
            ),
          )
        fetchRes.onSuccess { added ->
          lastErrorMessage.value = null
          statusMessage.value = "منبع «$cleanTitle» اضافه شد ($added خبر جدید دریافت شد)."
        }.onFailure { err ->
          val msg = "منبع ذخیره شد، اما دریافت فید ناموفق بود: ${err.message ?: "خطای شبکه"}"
          lastErrorMessage.value = msg
          statusMessage.value = msg
        }
      } catch (ce: CancellationException) {
        throw ce
      } catch (_: Throwable) {
        statusMessage.value = "این نشانی قبلاً ثبت شده یا خطا رخ داده است."
      } finally {
        isRefreshing.value = false
      }
    }
  }

  fun toggleSourceEnabled(source: NewsSourceEntity) {
    viewModelScope.launch {
      try {
        repo.saveNewsSource(source.copy(isEnabled = !source.isEnabled))
      } catch (ce: CancellationException) {
        throw ce
      } catch (_: Throwable) {
        statusMessage.value = "تغییر وضعیت منبع ناموفق بود."
      }
    }
  }

  fun deleteSource(source: NewsSourceEntity) {
    viewModelScope.launch {
      try {
        repo.deleteNewsSource(source.id)
        statusMessage.value = "منبع «${source.title}» حذف شد."
      } catch (ce: CancellationException) {
        throw ce
      } catch (_: Throwable) {
        statusMessage.value = "حذف منبع ناموفق بود."
      }
    }
  }

  fun clearCache() {
    viewModelScope.launch {
      try {
        repo.clearNewsCache()
        lastErrorMessage.value = null
        statusMessage.value = "کش اخبار غیرنشانه‌گذاری‌شده پاک شد."
      } catch (ce: CancellationException) {
        throw ce
      } catch (_: Throwable) {
        statusMessage.value = "پاک‌سازی کش ناموفق بود."
      }
    }
  }
}
