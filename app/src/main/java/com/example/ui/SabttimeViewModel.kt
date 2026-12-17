package com.example.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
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
  val selectedMusicTrackId: String = "music_morning",
  val customMusicUri: String = "",
  val customMusicName: String = "",
  val clickSoundEnabled: Boolean = false,
  val customClickUri: String = "",
  val customClickName: String = "",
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
  private val appContext = application.applicationContext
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

        val activeCustomMusic = if (effectivePro) prefs.customMusicUri else ""
        val activeCustomClick = if (effectivePro) prefs.customClickUri else ""

        if (!didSyncInitialAudio) {
          didSyncInitialAudio = true
          musicController.initializeAndSync(
            muted = prefs.isMusicMuted,
            trackId = prefs.selectedMusicTrackId,
            customUri = activeCustomMusic,
          )
        } else {
          musicController.updateSource(prefs.selectedMusicTrackId, activeCustomMusic)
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
            selectedMusicTrackId = prefs.selectedMusicTrackId,
            customMusicUri = activeCustomMusic,
            customMusicName = if (effectivePro) prefs.customMusicName else "",
            clickSoundEnabled = prefs.clickSoundEnabled,
            customClickUri = activeCustomClick,
            customClickName = if (effectivePro) prefs.customClickName else "",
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

  fun selectMusicTrack(trackId: String) {
    musicController.updateSource(trackId, "")
    _uiState.update {
      it.copy(selectedMusicTrackId = trackId, customMusicUri = "", customMusicName = "")
    }
    viewModelScope.launch { prefsRepository.setSelectedMusicTrack(trackId) }
  }

  fun setCustomMusicAudio(uri: Uri) {
    if (!_uiState.value.isProUnlocked) {
      showLockedProPrompt("انتخاب موزیک پس‌زمینه از حافظه دستگاه", "تنظیمات صوتی حرفه‌ای")
      return
    }
    takePersistableReadPermission(uri)
    val name = resolveFileName(uri) ?: "آهنگ انتخابی دستگاه"
    musicController.updateSource(_uiState.value.selectedMusicTrackId, uri.toString())
    _uiState.update { it.copy(customMusicUri = uri.toString(), customMusicName = name) }
    viewModelScope.launch { prefsRepository.setCustomMusicAudio(uri.toString(), name) }
  }

  fun clearCustomMusicAudio() {
    musicController.updateSource(_uiState.value.selectedMusicTrackId, "")
    _uiState.update { it.copy(customMusicUri = "", customMusicName = "") }
    viewModelScope.launch { prefsRepository.setCustomMusicAudio("", "") }
  }

  fun toggleClickSound(enabled: Boolean) {
    _uiState.update { it.copy(clickSoundEnabled = enabled) }
    viewModelScope.launch { prefsRepository.setClickSoundEnabled(enabled) }
    if (enabled) {
      musicController.playClickFeedback(true, _uiState.value.customClickUri)
    }
  }

  fun setCustomClickAudio(uri: Uri) {
    if (!_uiState.value.isProUnlocked) {
      showLockedProPrompt("انتخاب صدای کلیک از حافظه دستگاه", "تنظیمات صوتی حرفه‌ای")
      return
    }
    takePersistableReadPermission(uri)
    val name = resolveFileName(uri) ?: "افکت کلیک انتخابی"
    _uiState.update {
      it.copy(customClickUri = uri.toString(), customClickName = name, clickSoundEnabled = true)
    }
    viewModelScope.launch { prefsRepository.setCustomClickAudio(uri.toString(), name) }
    musicController.playClickFeedback(true, uri.toString())
  }

  fun clearCustomClickAudio() {
    _uiState.update { it.copy(customClickUri = "", customClickName = "") }
    viewModelScope.launch { prefsRepository.setCustomClickAudio("", "") }
  }

  fun triggerClickFeedback(forcePlay: Boolean = false) {
    val st = _uiState.value
    if (forcePlay || st.clickSoundEnabled) {
      musicController.playClickFeedback(true, st.customClickUri)
    }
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

  private fun takePersistableReadPermission(uri: Uri) {
    runCatching {
      appContext.contentResolver.takePersistableUriPermission(
        uri,
        Intent.FLAG_GRANT_READ_URI_PERMISSION,
      )
    }
  }

  private fun resolveFileName(uri: Uri): String? {
    return runCatching {
        appContext.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
          val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
          if (idx >= 0 && cursor.moveToFirst()) cursor.getString(idx) else null
        }
      }
      .getOrNull()
  }

  override fun onCleared() {
    super.onCleared()
    musicController.release()
  }
}
