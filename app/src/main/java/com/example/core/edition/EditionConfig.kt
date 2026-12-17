package com.example.core.edition

import com.example.BuildConfig

enum class AppEdition(
  val id: String,
  val persianTitle: String,
  val badgeLabel: String,
  val description: String,
) {
  OWNER_UNLOCKED(
    id = "ownerUnlocked",
    persianTitle = "نسخه شخصی سازنده (PRO باز)",
    badgeLabel = "سازنده",
    description = "تمام قابلیت‌های حرفه‌ای (۶ تم، ۶ فونت، نمودارهای سه‌بعدی، تحلیل‌ها و پشتیبان‌گیری) باز هستند.",
  ),
  MYKET_STORE(
    id = "myketStore",
    persianTitle = "نسخه انتشار در مایکت",
    badgeLabel = "مایکت",
    description =
      "نسخه رسمی مایکت؛ قابلیت‌های حرفه‌ای پس از خرید درون‌برنامه‌ای تاییدشده مایکت باز می‌شوند.",
  );

  companion object {
    fun fromId(raw: String): AppEdition =
      entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: MYKET_STORE
  }
}

data class MyketBillingConfig(
  val publicKey: String,
  val proSku: String,
  val isPublicKeySet: Boolean,
  val isSkuSet: Boolean,
  val isIabSdkIntegrated: Boolean,
) {
  val isReadyForStorePurchase: Boolean
    get() = isPublicKeySet && isSkuSet && isIabSdkIntegrated
}

object EditionConfig {
  const val CREATOR_NAME: String = "جابروجدانی"
  const val CREATOR_EMAIL: String = "jabervojdany@gmail.com"
  const val CREATOR_HANDLE: String = "@jaber.vojdanie"

  val currentEdition: AppEdition = AppEdition.fromId(BuildConfig.SABTTIME_EDITION)

  val isOwnerUnlocked: Boolean =
    BuildConfig.IS_OWNER_UNLOCKED || currentEdition == AppEdition.OWNER_UNLOCKED

  /**
   * Updated ONLY from persisted verified Myket IAB signature records or live checkout/restore verification.
   */
  @Volatile var runtimeMyketUnlocked: Boolean = false

  val isProUnlocked: Boolean
    get() = isOwnerUnlocked || runtimeMyketUnlocked

  val versionName: String = BuildConfig.VERSION_NAME
  val versionCode: Int = BuildConfig.VERSION_CODE

  val myketBillingConfig: MyketBillingConfig =
    MyketBillingConfig(
      publicKey = BuildConfig.MYKET_PUBLIC_KEY,
      proSku = BuildConfig.MYKET_PRO_SKU,
      isPublicKeySet = BuildConfig.MYKET_PUBLIC_KEY.isNotBlank(),
      isSkuSet = BuildConfig.MYKET_PRO_SKU.isNotBlank(),
      isIabSdkIntegrated = true,
    )
}
