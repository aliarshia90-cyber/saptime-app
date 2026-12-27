package com.example.core.news

/**
 * Primary 6 requested smart news categories + ALL filter.
 * [fromId] smoothly maps legacy category IDs from earlier versions to the 6 primary buckets.
 */
enum class NewsCategory(val id: String, val titleFa: String) {
  ALL("all", "همه"),
  HOT_WORKERS("hot_workers", "اخبار داغ کارگران"),
  WAGES("wages", "حقوق و دستمزد"),
  LABOR_LAW("labor_law", "قانون کار"),
  INSURANCE("insurance", "بیمه و تأمین اجتماعی"),
  ECONOMY("economy", "اخبار اقتصادی"),
  GENERAL("general", "اخبار عمومی");

  companion object {
    fun fromId(id: String?): NewsCategory =
      when (id?.trim()?.lowercase()) {
        "all" -> ALL
        "hot_workers", "workplace_rights", "employment" -> HOT_WORKERS
        "wages", "minimum_wage", "leave" -> WAGES
        "labor_law", "work_hours", "holidays", "official_circular" -> LABOR_LAW
        "insurance", "retirement" -> INSURANCE
        "economy", "tax" -> ECONOMY
        "general" -> GENERAL
        else -> GENERAL
      }
  }
}

enum class NewsSortOrder(val titleFa: String) {
  LATEST("جدیدترین"),
  HOT("داغ‌ترین (اخیر)"),
  OLDEST("قدیمی‌ترین"),
}

data class ParsedFeedArticle(
  val dedupKey: String,
  val title: String,
  val summary: String,
  val contentText: String,
  val linkUrl: String,
  val imageUrl: String,
  val publishedAtMillis: Long,
)
