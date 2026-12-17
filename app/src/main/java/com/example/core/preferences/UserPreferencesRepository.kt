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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

private val Context.sabttimeDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "sabttime_preferences")

data class UserPreferences(
  val isMusicMuted: Boolean = false,
  val selectedThemeId: String = "emerald_morning",
  val selectedFontId: String = "vazirmatn",
)

class UserPreferencesRepository(private val context: Context) {
  private object Keys {
    val MUSIC_MUTED = booleanPreferencesKey("is_music_muted")
    val SELECTED_THEME_ID = stringPreferencesKey("selected_theme_id")
    val SELECTED_FONT_ID = stringPreferencesKey("selected_font_id")
  }

  val userPreferencesFlow: Flow<UserPreferences> =
    context.sabttimeDataStore.data
      .catch { exception ->
        if (exception is IOException) emit(emptyPreferences()) else throw exception
      }
      .map { prefs ->
        UserPreferences(
          isMusicMuted = prefs[Keys.MUSIC_MUTED] ?: false,
          selectedThemeId = prefs[Keys.SELECTED_THEME_ID] ?: "emerald_morning",
          selectedFontId = prefs[Keys.SELECTED_FONT_ID] ?: "vazirmatn",
        )
      }
      .flowOn(Dispatchers.IO)

  suspend fun setMusicMuted(muted: Boolean) {
    withContext(Dispatchers.IO) {
      context.sabttimeDataStore.edit { prefs -> prefs[Keys.MUSIC_MUTED] = muted }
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
}
