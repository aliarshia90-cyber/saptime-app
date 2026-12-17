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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

private val Context.sabttimeDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "sabttime_preferences")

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

data class UserPreferences(
  val isMusicMuted: Boolean = false,
  val selectedMusicTrackId: String = "music_morning",
  val customMusicUri: String = "",
  val customMusicName: String = "",
  val clickSoundEnabled: Boolean = false,
  val customClickUri: String = "",
  val customClickName: String = "",
  val selectedThemeId: String = "emerald_morning",
  val selectedFontId: String = "vazirmatn",
  val dashboardOrder: List<DashboardCardId> = DashboardCardId.defaultOrder,
  val hiddenDashboardCards: Set<DashboardCardId> = emptySet(),
  val patternLockHash: String = "",
  val isMyketProVerified: Boolean = false,
) {
  val isPatternLockEnabled: Boolean
    get() = patternLockHash.isNotBlank()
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
    val SELECTED_FONT_ID = stringPreferencesKey("selected_font_id")
    val DASHBOARD_ORDER = stringPreferencesKey("dashboard_card_order_v2")
    val HIDDEN_DASHBOARD_CARDS = stringPreferencesKey("hidden_dashboard_cards_v2")
    val PATTERN_LOCK_HASH = stringPreferencesKey("pattern_lock_hash")
    val MYKET_PRO_VERIFIED = booleanPreferencesKey("myket_pro_verified")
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
          selectedFontId = prefs[Keys.SELECTED_FONT_ID] ?: "vazirmatn",
          dashboardOrder = DashboardCardId.parseOrder(prefs[Keys.DASHBOARD_ORDER]),
          hiddenDashboardCards = hiddenSet,
          patternLockHash = prefs[Keys.PATTERN_LOCK_HASH] ?: "",
          isMyketProVerified = prefs[Keys.MYKET_PRO_VERIFIED] ?: false,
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
      context.sabttimeDataStore.edit { prefs -> prefs[Keys.SELECTED_THEME_ID] = themeId }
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
      val hash = if (nodes.isEmpty()) "" else sha256(nodes.joinToString("-"))
      context.sabttimeDataStore.edit { prefs -> prefs[Keys.PATTERN_LOCK_HASH] = hash }
    }
  }

  suspend fun setMyketProVerified(verified: Boolean) {
    withContext(Dispatchers.IO) {
      context.sabttimeDataStore.edit { prefs -> prefs[Keys.MYKET_PRO_VERIFIED] = verified }
    }
  }

  companion object {
    fun sha256(input: String): String {
      val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
      return bytes.joinToString("") { "%02x".format(it) }
    }

    fun verifyPattern(nodes: List<Int>, storedHash: String): Boolean {
      if (storedHash.isBlank() || nodes.size < 4) return false
      return sha256(nodes.joinToString("-")) == storedHash
    }
  }
}
