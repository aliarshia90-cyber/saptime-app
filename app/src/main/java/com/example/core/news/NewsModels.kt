package com.example.core.news

enum class NewsCategory(val id: String, val titleFa: String) {
  ALL("all", "همه"),
  LABOR_LAW("labor_law", "قانون کار"),
  MINIMUM_WAGE("minimum_wage", "حداقل دستمزد"),
  INSURANCE("insurance", "بیمه تأمین اجتماعی"),
  TAX("tax", "مالیات حقوق"),
  HOLIDAYS("holidays", "تعطیلات و تقویم"),
  WORK_HOURS("work_hours", "ساعت کاری و اضافه‌کاری"),
  LEAVE("leave", "مرخصی و سنوات"),
  RETIREMENT("retirement", "بازنشستگی"),
  EMPLOYMENT("employment", "استخدام و اشتغال"),
  WORKPLACE_RIGHTS("workplace_rights", "حقوق کارکنان"),
  OFFICIAL_CIRCULAR("official_circular", "بخشنامه‌های رسمی"),
  GENERAL_ECONOMY("economy", "اقتصاد و معیشت");

  companion object {
    fun fromId(id: String?): NewsCategory =
      entries.firstOrNull { it.id == id } ?: LABOR_LAW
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
