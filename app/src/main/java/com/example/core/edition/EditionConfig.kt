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
    persianTitle = "نسخه شخصی مالک",
    badgeLabel = "نسخه شخصی",
    description =
      "نسخه شخصی مالک — تمام قابلیت‌های حرفه‌ای، سرپرستی، گزارش‌ها، نمودارها و پشتیبان‌گیری بدون محدودیت فعال هستند.",
  ),
  MYKET_STORE(
    id = "myketStore",
    persianTitle = "نسخه عمومی مایکت",
    badgeLabel = "مایکت",
    description =
      "نسخه رسمی مایکت؛ قابلیت‌های حرفه‌ای پس از خرید درون‌برنامه‌ای و تأیید امضای دیجیتال رسید مایکت باز می‌شوند.",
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
    BuildConfig.IS_OWNER_UNLOCKED && currentEdition == AppEdition.OWNER_UNLOCKED

  val appDisplayName: String = if (isOwnerUnlocked) "ثبتایم شخصی" else "ثبتایم"

  /**
   * Keeps Myket storage names unchanged ("sabttime_offline.db", "sabttime_preferences")
   * for seamless updates while isolating Owner edition storage ("_owner").
   */
  val storageSuffix: String = if (isOwnerUnlocked) "_owner" else ""

  /**
   * Updated ONLY from RSA-SHA1 verified Myket IAB purchase payloads (persisted receipt or live checkout/restore).
   */
  @Volatile var runtimeMyketUnlocked: Boolean = false

  val isProUnlocked: Boolean
    get() = isOwnerUnlocked || runtimeMyketUnlocked

  val versionName: String = BuildConfig.VERSION_NAME
  val versionCode: Int = BuildConfig.VERSION_CODE

  val myketBillingConfig: MyketBillingConfig =
    if (isOwnerUnlocked) {
      MyketBillingConfig(
        publicKey = "",
        proSku = "",
        isPublicKeySet = false,
        isSkuSet = false,
        isIabSdkIntegrated = false,
      )
    } else {
      MyketBillingConfig(
        publicKey = BuildConfig.MYKET_PUBLIC_KEY,
        proSku = BuildConfig.MYKET_PRO_SKU,
        isPublicKeySet = BuildConfig.MYKET_PUBLIC_KEY.isNotBlank(),
        isSkuSet = BuildConfig.MYKET_PRO_SKU.isNotBlank(),
        isIabSdkIntegrated = true,
      )
    }
}
