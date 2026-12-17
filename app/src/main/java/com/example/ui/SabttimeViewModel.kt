package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.audio.AmbientMusicController
import com.example.core.calendar.JalaliCalendar
import com.example.core.calendar.JalaliDate
import com.example.core.designsystem.SabttimeFontSpec
import com.example.core.designsystem.SabttimeFonts
import com.example.core.designsystem.SabttimeThemeSpec
import com.example.core.designsystem.SabttimeThemes
import com.example.core.edition.AppEdition
import com.example.core.edition.EditionConfig
import com.example.core.edition.MyketBillingConfig
import com.example.core.preferences.UserPreferencesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LockedProPrompt(
  val itemTitle: String,
  val itemCategory: String,
)

data class SabttimeUiState(
  val isLoaded: Boolean = false,
  val showIntro: Boolean = true,
  val activeTheme: SabttimeThemeSpec = SabttimeThemes.all.first(),
  val activeFont: SabttimeFontSpec = SabttimeFonts.all.first(),
  val isMusicMuted: Boolean = false,
  val isMusicPlaying: Boolean = false,
  val todayJalali: JalaliDate = JalaliCalendar.today(),
  val edition: AppEdition = EditionConfig.currentEdition,
  val isProUnlocked: Boolean = EditionConfig.isProUnlocked,
  val myketBillingConfig: MyketBillingConfig = EditionConfig.myketBillingConfig,
  val lockedProPrompt: LockedProPrompt? = null,
)

class SabttimeViewModel(application: Application) : AndroidViewModel(application) {
  private val prefsRepository = UserPreferencesRepository(application)
  val musicController = AmbientMusicController(application.applicationContext)

  private val _uiState = MutableStateFlow(SabttimeUiState())
  val uiState: StateFlow<SabttimeUiState> = _uiState.asStateFlow()

  private var didSyncInitialAudio = false

  init {
    viewModelScope.launch {
      prefsRepository.userPreferencesFlow.collect { prefs ->
        val resolvedTheme = SabttimeThemes.findById(prefs.selectedThemeId)
        val resolvedFont = SabttimeFonts.findById(prefs.selectedFontId)

        // Guard against persisted PRO theme/font if running locked myketStore build
        val safeTheme =
          if (resolvedTheme.isPro && !EditionConfig.isProUnlocked) {
            SabttimeThemes.all.first { !it.isPro }
          } else {
            resolvedTheme
          }
        val safeFont =
          if (resolvedFont.isPro && !EditionConfig.isProUnlocked) {
            SabttimeFonts.all.first { !it.isPro }
          } else {
            resolvedFont
          }

        if (!didSyncInitialAudio) {
          didSyncInitialAudio = true
          musicController.initializeAndSync(prefs.isMusicMuted)
        }

        _uiState.update {
          it.copy(
            isLoaded = true,
            activeTheme = safeTheme,
            activeFont = safeFont,
            isMusicMuted = prefs.isMusicMuted,
            todayJalali = JalaliCalendar.today(),
          )
        }
      }
    }

    viewModelScope.launch {
      musicController.isPlaying.collect { playing ->
        _uiState.update { it.copy(isMusicPlaying = playing) }
      }
    }
  }

  fun dismissIntro() {
    _uiState.update { it.copy(showIntro = false) }
  }

  fun toggleMusicMute() {
    val nextMuted = !_uiState.value.isMusicMuted
    musicController.setMuted(nextMuted)
    _uiState.update { it.copy(isMusicMuted = nextMuted) }
    viewModelScope.launch { prefsRepository.setMusicMuted(nextMuted) }
  }

  fun selectTheme(theme: SabttimeThemeSpec) {
    if (theme.isPro && !EditionConfig.isProUnlocked) {
      _uiState.update {
        it.copy(lockedProPrompt = LockedProPrompt(itemTitle = theme.nameFa, itemCategory = "تم حرفه‌ای"))
      }
      return
    }
    _uiState.update { it.copy(activeTheme = theme) }
    viewModelScope.launch { prefsRepository.setSelectedThemeId(theme.id) }
  }

  fun selectFont(font: SabttimeFontSpec) {
    if (font.isPro && !EditionConfig.isProUnlocked) {
      _uiState.update {
        it.copy(lockedProPrompt = LockedProPrompt(itemTitle = font.nameFa, itemCategory = "فونت حرفه‌ای"))
      }
      return
    }
    _uiState.update { it.copy(activeFont = font) }
    viewModelScope.launch { prefsRepository.setSelectedFontId(font.id) }
  }

  fun showLockedProPrompt(title: String, category: String) {
    _uiState.update { it.copy(lockedProPrompt = LockedProPrompt(itemTitle = title, itemCategory = category)) }
  }

  fun dismissLockedProPrompt() {
    _uiState.update { it.copy(lockedProPrompt = null) }
  }

  override fun onCleared() {
    super.onCleared()
    musicController.release()
  }
}
