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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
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
)

class NewsViewModel(application: Application) : AndroidViewModel(application) {
  private val repo = SabttimeOfflineRepository(SabttimeDatabase.getInstance(application))

  private val selectedCategory = MutableStateFlow(NewsCategory.ALL)
  private val sortOrder = MutableStateFlow(NewsSortOrder.LATEST)
  private val searchQuery = MutableStateFlow("")
  private val bookmarkedOnly = MutableStateFlow(false)
  private val isRefreshing = MutableStateFlow(false)
  private val statusMessage = MutableStateFlow<String?>(null)

  private val filterState =
    combine(selectedCategory, sortOrder, searchQuery, bookmarkedOnly) { cat, sort, q, bm ->
      Triple(Pair(cat, sort), q, bm)
    }

  val uiState: StateFlow<NewsUiState> =
    combine(
      repo.allNewsArticles,
      repo.allNewsSources,
      filterState,
      isRefreshing,
      statusMessage,
    ) { articles, sources, filter, refreshing, msg ->
      val (catSort, q, bm) = filter
      val (cat, sort) = catSort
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
      )
    }.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = NewsUiState(),
    )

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

  fun toggleBookmark(article: NewsArticleEntity) {
    viewModelScope.launch {
      repo.setNewsBookmarked(article.id, !article.isBookmarked)
    }
  }

  fun markRead(article: NewsArticleEntity) {
    if (!article.isRead) {
      viewModelScope.launch { repo.markNewsRead(article.id) }
    }
  }

  fun refreshAll() {
    if (isRefreshing.value) return
    viewModelScope.launch {
      isRefreshing.value = true
      val summary = NewsRepository.refreshAllEnabled(repo)
      isRefreshing.value = false
      statusMessage.value =
        when {
          summary.sourcesAttempted == 0 -> "هنوز منبع خبری فعالی ثبت نشده است. از دکمه تنظیمات منابع یک فید RSS/Atom اضافه کنید."
          summary.errors.isEmpty() -> "${summary.sourcesSucceeded} منبع بررسی شد؛ ${summary.newArticlesAdded} خبر جدید ذخیره شد."
          else -> "${summary.sourcesSucceeded} از ${summary.sourcesAttempted} منبع موفق بود (${summary.newArticlesAdded} جدید). خطا: ${summary.errors.first()}"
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
      runCatching {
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
        isRefreshing.value = true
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
        isRefreshing.value = false
        fetchRes.onSuccess { added ->
          statusMessage.value = "منبع «$cleanTitle» اضافه شد ($added خبر جدید دریافت شد)."
        }.onFailure { err ->
          statusMessage.value = "منبع ذخیره شد، اما دریافت فید ناموفق بود: ${err.message}"
        }
      }.onFailure {
        statusMessage.value = "این نشانی قبلاً ثبت شده یا خطا رخ داده است."
      }
    }
  }

  fun toggleSourceEnabled(source: NewsSourceEntity) {
    viewModelScope.launch {
      repo.saveNewsSource(source.copy(isEnabled = !source.isEnabled))
    }
  }

  fun deleteSource(source: NewsSourceEntity) {
    viewModelScope.launch {
      repo.deleteNewsSource(source.id)
      statusMessage.value = "منبع «${source.title}» حذف شد."
    }
  }

  fun clearCache() {
    viewModelScope.launch {
      repo.clearNewsCache()
      statusMessage.value = "کش اخبار غیرنشانه‌گذاری‌شده پاک شد."
    }
  }
}
