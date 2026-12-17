package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.audio.AmbientMusicController
import com.example.core.billing.MyketBillingManager
import com.example.core.billing.MyketPurchaseResult
import com.example.core.calendar.JalaliCalendar
import com.example.core.calendar.JalaliDate
import com.example.core.designsystem.SabttimeFontSpec
import com.example.core.designsystem.SabttimeFonts
import com.example.core.designsystem.SabttimeThemeSpec
import com.example.core.designsystem.SabttimeThemes
import com.example.core.edition.AppEdition
import com.example.core.edition.EditionConfig
import com.example.core.edition.MyketBillingConfig
import com.example.core.preferences.DashboardCardId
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
  val isMyketProVerified: Boolean = false,
  val myketBillingConfig: MyketBillingConfig = EditionConfig.myketBillingConfig,
  val dashboardOrder: List<DashboardCardId> = DashboardCardId.defaultOrder,
  val hiddenDashboardCards: Set<DashboardCardId> = emptySet(),
  val patternLockHash: String = "",
  val isPatternUnlocked: Boolean = false,
  val lockedProPrompt: LockedProPrompt? = null,
) {
  val isPatternLockEnabled: Boolean
    get() = patternLockHash.isNotBlank()
}

class SabttimeViewModel(application: Application) : AndroidViewModel(application) {
  private val prefsRepository = UserPreferencesRepository(application)
  val musicController = AmbientMusicController(application.applicationContext)

  private val _uiState = MutableStateFlow(SabttimeUiState())
  val uiState: StateFlow<SabttimeUiState> = _uiState.asStateFlow()

  private var didSyncInitialAudio = false
  private var didAttemptInitialMyketSync = false

  init {
    viewModelScope.launch {
      prefsRepository.userPreferencesFlow.collect { prefs ->
        EditionConfig.runtimeMyketUnlocked = prefs.isMyketProVerified
        val effectivePro = EditionConfig.isOwnerUnlocked || prefs.isMyketProVerified

        val resolvedTheme = SabttimeThemes.findById(prefs.selectedThemeId)
        val resolvedFont = SabttimeFonts.findById(prefs.selectedFontId)

        val safeTheme =
          if (resolvedTheme.isPro && !effectivePro) {
            SabttimeThemes.all.first { !it.isPro }
          } else {
            resolvedTheme
          }
        val safeFont =
          if (resolvedFont.isPro && !effectivePro) {
            SabttimeFonts.all.first { !it.isPro }
          } else {
            resolvedFont
          }

        if (!didSyncInitialAudio) {
          didSyncInitialAudio = true
          musicController.initializeAndSync(prefs.isMusicMuted)
        }

        if (
          !didAttemptInitialMyketSync &&
            !effectivePro &&
            EditionConfig.myketBillingConfig.isReadyForStorePurchase
        ) {
          didAttemptInitialMyketSync = true
          launch {
            if (
              MyketBillingManager.isMyketInstalled(application) &&
                MyketBillingManager.isInternetConnected(application)
            ) {
              val res = MyketBillingManager.restorePurchases(application)
              if (res is MyketPurchaseResult.Verified) {
                EditionConfig.runtimeMyketUnlocked = true
                prefsRepository.setMyketProVerified(true)
              }
            }
          }
        }

        _uiState.update { state ->
          state.copy(
            isLoaded = true,
            activeTheme = safeTheme,
            activeFont = safeFont,
            isMusicMuted = prefs.isMusicMuted,
            todayJalali = JalaliCalendar.today(),
            isProUnlocked = effectivePro,
            isMyketProVerified = prefs.isMyketProVerified,
            dashboardOrder = prefs.dashboardOrder,
            hiddenDashboardCards = prefs.hiddenDashboardCards,
            patternLockHash = prefs.patternLockHash,
            isPatternUnlocked = if (prefs.patternLockHash.isBlank()) true else state.isPatternUnlocked,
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
    if (theme.isPro && !_uiState.value.isProUnlocked) {
      _uiState.update {
        it.copy(lockedProPrompt = LockedProPrompt(itemTitle = theme.nameFa, itemCategory = "تم حرفه‌ای"))
      }
      return
    }
    _uiState.update { it.copy(activeTheme = theme) }
    viewModelScope.launch { prefsRepository.setSelectedThemeId(theme.id) }
  }

  fun selectFont(font: SabttimeFontSpec) {
    if (font.isPro && !_uiState.value.isProUnlocked) {
      _uiState.update {
        it.copy(lockedProPrompt = LockedProPrompt(itemTitle = font.nameFa, itemCategory = "فونت حرفه‌ای"))
      }
      return
    }
    _uiState.update { it.copy(activeFont = font) }
    viewModelScope.launch { prefsRepository.setSelectedFontId(font.id) }
  }

  fun saveDashboardLayout(
    order: List<DashboardCardId>,
    hidden: Set<DashboardCardId>,
  ) {
    _uiState.update { it.copy(dashboardOrder = order, hiddenDashboardCards = hidden) }
    viewModelScope.launch { prefsRepository.setDashboardLayout(order, hidden) }
  }

  fun setPatternLockNodes(nodes: List<Int>) {
    _uiState.update { it.copy(isPatternUnlocked = true) }
    viewModelScope.launch { prefsRepository.setPatternLockNodes(nodes) }
  }

  fun clearPatternLock() {
    _uiState.update { it.copy(isPatternUnlocked = true) }
    viewModelScope.launch { prefsRepository.setPatternLockNodes(emptyList()) }
  }

  fun markPatternUnlocked() {
    _uiState.update { it.copy(isPatternUnlocked = true) }
  }

  fun onMyketPurchaseVerified() {
    EditionConfig.runtimeMyketUnlocked = true
    _uiState.update { it.copy(isProUnlocked = true, isMyketProVerified = true) }
    viewModelScope.launch { prefsRepository.setMyketProVerified(true) }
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
