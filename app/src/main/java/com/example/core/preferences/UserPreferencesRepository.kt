package com.example.core.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import java.security.MessageDigest
import java.security.SecureRandom
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

private val Context.sabttimeDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "sabttime_preferences${com.example.core.edition.EditionConfig.storageSuffix}")

enum class DashboardCardId(val id: String, val titleFa: String) {
  QUICK_WORKLOG("quick_worklog", "ثبت ساعت کاری"),
  QUICK_CALENDAR("quick_calendar", "تقویم"),
  QUICK_PRAYER("quick_prayer", "اوقات شرعی"),
  DAILY_REPORT("daily_report", "گزارش روزانه"),
  TODAY_WORKED_INCOME("today_worked_income", "درآمد و کارکرد امروز"),
  MONTHLY_SALARY_SUMMARY("monthly_salary_summary", "حقوق و وضعیت مالی ماه"),
  ATTENDANCE_AND_LEAVES("attendance_and_leaves", "حضور و غیاب و مرخصی‌ها");

  companion object {
    val defaultOrder: List<DashboardCardId> = entries.toList()

    fun parseOrder(raw: String?): List<DashboardCardId> {
      if (raw.isNullOrBlank()) return defaultOrder
      val parsed =
        raw.split(",").mapNotNull { token -> entries.firstOrNull { it.id == token } }
      val missing = entries.filter { it !in parsed }
      return parsed + missing
    }
  }
}

enum class SupervisorCardLayout(val id: String, val titleFa: String) {
  DETAILED("DETAILED", "کارت‌های کامل با جزئیات"),
  COMPACT_GRID("COMPACT_GRID", "نمای فشرده دوتایی"),
  TABLE_STRIP("TABLE_STRIP", "ردیف جدولی منظم");

  companion object {
    fun fromId(raw: String?): SupervisorCardLayout =
      entries.firstOrNull { it.id == raw } ?: DETAILED
  }
}

enum class SupervisorChartLayout(val id: String, val titleFa: String) {
  COMBINED_3D("COMBINED_3D", "ترکیبی سه‌بعدی کامل"),
  BAR_RANKING("BAR_RANKING", "میله‌ای رتبه‌بندی اعضا"),
  COMPARISON_SPLIT("COMPARISON_SPLIT", "مقایسه امتیاز و کارکرد");

  companion object {
    fun fromId(raw: String?): SupervisorChartLayout =
      entries.firstOrNull { it.id == raw } ?: COMBINED_3D
  }
}

data class UserPreferences(
  val isMusicMuted: Boolean = false,
  val selectedMusicTrackId: String = "music_morning",
  val customMusicUri: String = "",
  val customMusicName: String = "",
  val clickSoundEnabled: Boolean = false,
  val customClickUri: String = "",
  val customClickName: String = "",
  val selectedThemeId: String = "emerald_morning",
  val nightModeOverride: String = "auto",
  val selectedFontId: String = "vazirmatn",
  val dashboardOrder: List<DashboardCardId> = DashboardCardId.defaultOrder,
  val hiddenDashboardCards: Set<DashboardCardId> = emptySet(),
  val patternLockHash: String = "",
  val myketPurchaseDataJson: String = "",
  val myketPurchaseSignature: String = "",
  val myketOrderId: String = "",
  // Supervisor preferences
  val supervisorName: String = "",
  val supervisorPasswordHash: String = "",
  val supervisorCardLayout: SupervisorCardLayout = SupervisorCardLayout.DETAILED,
  val supervisorChartLayout: SupervisorChartLayout = SupervisorChartLayout.COMBINED_3D,
  val supervisorChartsEnabled: Boolean = true,
  val supervisorReportsEnabled: Boolean = true,
  // Security & news preferences
  val biometricLockEnabled: Boolean = false,
  val activeRoleName: String = "ADMIN",
  val newsAutoRefreshEnabled: Boolean = false,
  val newsRefreshIntervalMinutes: Int = 180,
  val currencyUnit: String = "RIAL",
  val remoteNewsConfigUrl: String = "",
) {
  val isPatternLockEnabled: Boolean
    get() = patternLockHash.isNotBlank()

  val isSupervisorPasswordEnabled: Boolean
    get() = supervisorPasswordHash.isNotBlank()
}

class UserPreferencesRepository(private val context: Context) {
  private object Keys {
    val MUSIC_MUTED = booleanPreferencesKey("is_music_muted")
    val MUSIC_TRACK_ID = stringPreferencesKey("music_track_id")
    val CUSTOM_MUSIC_URI = stringPreferencesKey("custom_music_uri")
    val CUSTOM_MUSIC_NAME = stringPreferencesKey("custom_music_name")
    val CLICK_SOUND_ENABLED = booleanPreferencesKey("click_sound_enabled")
    val CUSTOM_CLICK_URI = stringPreferencesKey("custom_click_uri")
    val CUSTOM_CLICK_NAME = stringPreferencesKey("custom_click_name")
    val SELECTED_THEME_ID = stringPreferencesKey("selected_theme_id")
    val NIGHT_MODE_OVERRIDE = stringPreferencesKey("night_mode_override")
    val SELECTED_FONT_ID = stringPreferencesKey("selected_font_id")
    val DASHBOARD_ORDER = stringPreferencesKey("dashboard_card_order_v2")
    val HIDDEN_DASHBOARD_CARDS = stringPreferencesKey("hidden_dashboard_cards_v2")
    val PATTERN_LOCK_HASH = stringPreferencesKey("pattern_lock_hash")
    val MYKET_PURCHASE_DATA = stringPreferencesKey("myket_purchase_data_json")
    val MYKET_PURCHASE_SIGNATURE = stringPreferencesKey("myket_purchase_signature")
    val MYKET_ORDER_ID = stringPreferencesKey("myket_order_id")
    val SUPERVISOR_NAME = stringPreferencesKey("supervisor_name")
    val SUPERVISOR_PASSWORD_HASH = stringPreferencesKey("supervisor_password_hash")
    val SUPERVISOR_CARD_LAYOUT = stringPreferencesKey("supervisor_card_layout")
    val SUPERVISOR_CHART_LAYOUT = stringPreferencesKey("supervisor_chart_layout")
    val SUPERVISOR_CHARTS_ENABLED = booleanPreferencesKey("supervisor_charts_enabled")
    val SUPERVISOR_REPORTS_ENABLED = booleanPreferencesKey("supervisor_reports_enabled")
    val BIOMETRIC_LOCK_ENABLED = booleanPreferencesKey("biometric_lock_enabled")
    val ACTIVE_ROLE_NAME = stringPreferencesKey("active_role_name")
    val NEWS_AUTO_REFRESH_ENABLED = booleanPreferencesKey("news_auto_refresh_enabled")
    val NEWS_REFRESH_INTERVAL_MIN = androidx.datastore.preferences.core.intPreferencesKey("news_refresh_interval_min")
    val CURRENCY_UNIT = stringPreferencesKey("currency_unit")
    val REMOTE_NEWS_CONFIG_URL = stringPreferencesKey("remote_news_config_url")
  }

  val userPreferencesFlow: Flow<UserPreferences> =
    context.sabttimeDataStore.data
      .catch { exception ->
        if (exception is IOException) emit(emptyPreferences()) else throw exception
      }
      .map { prefs ->
        val hiddenRaw = prefs[Keys.HIDDEN_DASHBOARD_CARDS].orEmpty()
        val hiddenSet =
          hiddenRaw
            .split(",")
            .mapNotNull { id -> DashboardCardId.entries.firstOrNull { it.id == id } }
            .toSet()

        UserPreferences(
          isMusicMuted = prefs[Keys.MUSIC_MUTED] ?: false,
          selectedMusicTrackId = prefs[Keys.MUSIC_TRACK_ID] ?: "music_morning",
          customMusicUri = prefs[Keys.CUSTOM_MUSIC_URI] ?: "",
          customMusicName = prefs[Keys.CUSTOM_MUSIC_NAME] ?: "",
          clickSoundEnabled = prefs[Keys.CLICK_SOUND_ENABLED] ?: false,
          customClickUri = prefs[Keys.CUSTOM_CLICK_URI] ?: "",
          customClickName = prefs[Keys.CUSTOM_CLICK_NAME] ?: "",
          selectedThemeId = prefs[Keys.SELECTED_THEME_ID] ?: "emerald_morning",
          nightModeOverride = prefs[Keys.NIGHT_MODE_OVERRIDE] ?: "auto",
          selectedFontId = prefs[Keys.SELECTED_FONT_ID] ?: "vazirmatn",
          dashboardOrder = DashboardCardId.parseOrder(prefs[Keys.DASHBOARD_ORDER]),
          hiddenDashboardCards = hiddenSet,
          patternLockHash = prefs[Keys.PATTERN_LOCK_HASH] ?: "",
          myketPurchaseDataJson = prefs[Keys.MYKET_PURCHASE_DATA] ?: "",
          myketPurchaseSignature = prefs[Keys.MYKET_PURCHASE_SIGNATURE] ?: "",
          myketOrderId = prefs[Keys.MYKET_ORDER_ID] ?: "",
          supervisorName = prefs[Keys.SUPERVISOR_NAME] ?: "",
          supervisorPasswordHash = prefs[Keys.SUPERVISOR_PASSWORD_HASH] ?: "",
          supervisorCardLayout = SupervisorCardLayout.fromId(prefs[Keys.SUPERVISOR_CARD_LAYOUT]),
          supervisorChartLayout = SupervisorChartLayout.fromId(prefs[Keys.SUPERVISOR_CHART_LAYOUT]),
          supervisorChartsEnabled = prefs[Keys.SUPERVISOR_CHARTS_ENABLED] ?: true,
          supervisorReportsEnabled = prefs[Keys.SUPERVISOR_REPORTS_ENABLED] ?: true,
          biometricLockEnabled = prefs[Keys.BIOMETRIC_LOCK_ENABLED] ?: false,
          activeRoleName = prefs[Keys.ACTIVE_ROLE_NAME] ?: "ADMIN",
          newsAutoRefreshEnabled = prefs[Keys.NEWS_AUTO_REFRESH_ENABLED] ?: false,
          newsRefreshIntervalMinutes = prefs[Keys.NEWS_REFRESH_INTERVAL_MIN] ?: 180,
          currencyUnit = prefs[Keys.CURRENCY_UNIT] ?: "RIAL",
          remoteNewsConfigUrl = prefs[Keys.REMOTE_NEWS_CONFIG_URL] ?: "",
        )
      }
      .flowOn(Dispatchers.IO)

  suspend fun setMusicMuted(muted: Boolean) {
    withContext(Dispatchers.IO) {
      context.sabttimeDataStore.edit { prefs -> prefs[Keys.MUSIC_MUTED] = muted }
    }
  }

  suspend fun setSelectedMusicTrack(trackId: String) {
    withContext(Dispatchers.IO) {
      context.sabttimeDataStore.edit { prefs ->
        prefs[Keys.MUSIC_TRACK_ID] = trackId
        prefs[Keys.CUSTOM_MUSIC_URI] = ""
        prefs[Keys.CUSTOM_MUSIC_NAME] = ""
      }
    }
  }

  suspend fun setCustomMusicAudio(uri: String, displayName: String) {
    withContext(Dispatchers.IO) {
      context.sabttimeDataStore.edit { prefs ->
        prefs[Keys.CUSTOM_MUSIC_URI] = uri
        prefs[Keys.CUSTOM_MUSIC_NAME] = displayName
      }
    }
  }

  suspend fun setClickSoundEnabled(enabled: Boolean) {
    withContext(Dispatchers.IO) {
      context.sabttimeDataStore.edit { prefs -> prefs[Keys.CLICK_SOUND_ENABLED] = enabled }
    }
  }

  suspend fun setCustomClickAudio(uri: String, displayName: String) {
    withContext(Dispatchers.IO) {
      context.sabttimeDataStore.edit { prefs ->
        prefs[Keys.CUSTOM_CLICK_URI] = uri
        prefs[Keys.CUSTOM_CLICK_NAME] = displayName
        if (uri.isNotBlank()) {
          prefs[Keys.CLICK_SOUND_ENABLED] = true
        }
      }
    }
  }

  suspend fun setSelectedThemeId(themeId: String) {
    withContext(Dispatchers.IO) {
      context.sabttimeDataStore.edit { prefs ->
        prefs[Keys.SELECTED_THEME_ID] = themeId
        prefs[Keys.NIGHT_MODE_OVERRIDE] = "auto"
      }
    }
  }

  suspend fun setSelectedThemeAndFont(themeId: String, fontId: String) {
    withContext(Dispatchers.IO) {
      context.sabttimeDataStore.edit { prefs ->
        prefs[Keys.SELECTED_THEME_ID] = themeId
        prefs[Keys.SELECTED_FONT_ID] = fontId
        prefs[Keys.NIGHT_MODE_OVERRIDE] = "auto"
      }
    }
  }

  suspend fun setNightModeOverride(modeKey: String) {
    withContext(Dispatchers.IO) {
      context.sabttimeDataStore.edit { prefs -> prefs[Keys.NIGHT_MODE_OVERRIDE] = modeKey }
    }
  }

  suspend fun setSelectedFontId(fontId: String) {
    withContext(Dispatchers.IO) {
      context.sabttimeDataStore.edit { prefs -> prefs[Keys.SELECTED_FONT_ID] = fontId }
    }
  }

  suspend fun setDashboardLayout(
    order: List<DashboardCardId>,
    hidden: Set<DashboardCardId>,
  ) {
    withContext(Dispatchers.IO) {
      context.sabttimeDataStore.edit { prefs ->
        prefs[Keys.DASHBOARD_ORDER] = order.joinToString(",") { it.id }
        prefs[Keys.HIDDEN_DASHBOARD_CARDS] = hidden.joinToString(",") { it.id }
      }
    }
  }

  suspend fun setPatternLockNodes(nodes: List<Int>) {
    withContext(Dispatchers.IO) {
      val hash = if (nodes.isEmpty()) "" else saltedSha256(nodes.joinToString("-"))
      context.sabttimeDataStore.edit { prefs -> prefs[Keys.PATTERN_LOCK_HASH] = hash }
    }
  }

  suspend fun setMyketVerifiedReceipt(
    purchaseDataJson: String,
    signatureBase64: String,
    orderId: String,
  ) {
    withContext(Dispatchers.IO) {
      context.sabttimeDataStore.edit { prefs ->
        prefs[Keys.MYKET_PURCHASE_DATA] = purchaseDataJson
        prefs[Keys.MYKET_PURCHASE_SIGNATURE] = signatureBase64
        prefs[Keys.MYKET_ORDER_ID] = orderId
      }
    }
  }

  suspend fun clearMyketVerifiedReceipt() {
    withContext(Dispatchers.IO) {
      context.sabttimeDataStore.edit { prefs ->
        prefs.remove(Keys.MYKET_PURCHASE_DATA)
        prefs.remove(Keys.MYKET_PURCHASE_SIGNATURE)
        prefs.remove(Keys.MYKET_ORDER_ID)
      }
    }
  }

  suspend fun setSupervisorName(name: String) {
    withContext(Dispatchers.IO) {
      context.sabttimeDataStore.edit { prefs -> prefs[Keys.SUPERVISOR_NAME] = name.trim() }
    }
  }

  suspend fun setSupervisorPassword(password: String) {
    withContext(Dispatchers.IO) {
      val hash = if (password.isBlank()) "" else saltedSha256("sup:$password")
      context.sabttimeDataStore.edit { prefs -> prefs[Keys.SUPERVISOR_PASSWORD_HASH] = hash }
    }
  }

  suspend fun setSupervisorCardLayout(layout: SupervisorCardLayout) {
    withContext(Dispatchers.IO) {
      context.sabttimeDataStore.edit { prefs -> prefs[Keys.SUPERVISOR_CARD_LAYOUT] = layout.id }
    }
  }

  suspend fun setSupervisorChartLayout(layout: SupervisorChartLayout) {
    withContext(Dispatchers.IO) {
      context.sabttimeDataStore.edit { prefs -> prefs[Keys.SUPERVISOR_CHART_LAYOUT] = layout.id }
    }
  }

  suspend fun setSupervisorChartsEnabled(enabled: Boolean) {
    withContext(Dispatchers.IO) {
      context.sabttimeDataStore.edit { prefs -> prefs[Keys.SUPERVISOR_CHARTS_ENABLED] = enabled }
    }
  }

  suspend fun setSupervisorReportsEnabled(enabled: Boolean) {
    withContext(Dispatchers.IO) {
      context.sabttimeDataStore.edit { prefs -> prefs[Keys.SUPERVISOR_REPORTS_ENABLED] = enabled }
    }
  }

  suspend fun setBiometricLockEnabled(enabled: Boolean) {
    withContext(Dispatchers.IO) {
      context.sabttimeDataStore.edit { prefs -> prefs[Keys.BIOMETRIC_LOCK_ENABLED] = enabled }
    }
  }

  suspend fun setActiveRoleName(roleName: String) {
    withContext(Dispatchers.IO) {
      context.sabttimeDataStore.edit { prefs -> prefs[Keys.ACTIVE_ROLE_NAME] = roleName }
    }
  }

  suspend fun setNewsAutoRefresh(enabled: Boolean, intervalMinutes: Int) {
    withContext(Dispatchers.IO) {
      context.sabttimeDataStore.edit { prefs ->
        prefs[Keys.NEWS_AUTO_REFRESH_ENABLED] = enabled
        prefs[Keys.NEWS_REFRESH_INTERVAL_MIN] = intervalMinutes.coerceIn(30, 1440)
      }
    }
  }

  suspend fun setCurrencyUnit(unitId: String) {
    withContext(Dispatchers.IO) {
      val safe = if (unitId.equals("TOMAN", ignoreCase = true)) "TOMAN" else "RIAL"
      context.sabttimeDataStore.edit { prefs -> prefs[Keys.CURRENCY_UNIT] = safe }
    }
  }

  suspend fun setRemoteNewsConfigUrl(url: String) {
    withContext(Dispatchers.IO) {
      context.sabttimeDataStore.edit { prefs -> prefs[Keys.REMOTE_NEWS_CONFIG_URL] = url.trim() }
    }
  }

  companion object {
    private const val SALTED_PREFIX = "v2:"

    fun sha256(input: String): String {
      val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
      return bytes.joinToString("") { "%02x".format(it) }
    }

    fun saltedSha256(input: String): String {
      val saltBytes = ByteArray(16)
      SecureRandom().nextBytes(saltBytes)
      val saltHex = saltBytes.joinToString("") { "%02x".format(it) }
      val digest = sha256("$saltHex:$input")
      return "$SALTED_PREFIX$saltHex:$digest"
    }

    private fun verifySecret(rawInput: String, storedHash: String): Boolean {
      if (storedHash.startsWith(SALTED_PREFIX)) {
        val parts = storedHash.removePrefix(SALTED_PREFIX).split(":")
        if (parts.size != 2) return false
        val salt = parts[0]
        val expectedHex = parts[1]
        return constantTimeEquals(sha256("$salt:$rawInput"), expectedHex)
      }
      // Backward compatibility for legacy unsalted SHA-256 hashes
      return constantTimeEquals(sha256(rawInput), storedHash)
    }

    private fun constantTimeEquals(a: String, b: String): Boolean =
      MessageDigest.isEqual(a.toByteArray(Charsets.UTF_8), b.toByteArray(Charsets.UTF_8))

    fun verifyPattern(nodes: List<Int>, storedHash: String): Boolean {
      if (storedHash.isBlank() || nodes.size < 4) return false
      return verifySecret(nodes.joinToString("-"), storedHash)
    }

    fun verifySupervisorPassword(password: String, storedHash: String): Boolean {
      if (storedHash.isBlank()) return true
      if (password.isBlank()) return false
      return verifySecret("sup:$password", storedHash)
    }
  }
}
