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
import com.example.core.preferences.SupervisorCardLayout
import com.example.core.preferences.SupervisorChartLayout
import com.example.core.preferences.UserPreferencesRepository
import com.example.ui.theme.NightModeOverride
import com.example.ui.theme.resolveEffectiveTheme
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
  val nightModeOverride: NightModeOverride = NightModeOverride.AUTO,
  val activeFont: SabttimeFontSpec = SabttimeFonts.all.first(),
  val isMusicMuted: Boolean = false,
  val isMusicPlaying: Boolean = false,
  val musicStatusTextFa: String = "آماده پخش",
  val isSilentEmulatorAudio: Boolean = false,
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
  val myketOrderId: String = "",
  val myketBillingConfig: MyketBillingConfig = EditionConfig.myketBillingConfig,
  val dashboardOrder: List<DashboardCardId> = DashboardCardId.defaultOrder,
  val hiddenDashboardCards: Set<DashboardCardId> = emptySet(),
  val patternLockHash: String = "",
  val isPatternUnlocked: Boolean = false,
  val supervisorName: String = "",
  val supervisorPasswordHash: String = "",
  val supervisorCardLayout: SupervisorCardLayout = SupervisorCardLayout.DETAILED,
  val supervisorChartLayout: SupervisorChartLayout = SupervisorChartLayout.COMBINED_3D,
  val supervisorChartsEnabled: Boolean = true,
  val supervisorReportsEnabled: Boolean = true,
  val biometricLockEnabled: Boolean = false,
  val activeRole: com.example.data.local.entity.UserRole = com.example.data.local.entity.UserRole.ADMIN,
  val newsAutoRefreshEnabled: Boolean = false,
  val newsRefreshIntervalMinutes: Int = 180,
  val currencyUnit: com.example.core.currency.CurrencyUnit = com.example.core.currency.CurrencyUnit.RIAL,
  val lockedProPrompt: LockedProPrompt? = null,
) {
  val isPatternLockEnabled: Boolean
    get() = patternLockHash.isNotBlank() || biometricLockEnabled

  val isSupervisorPasswordEnabled: Boolean
    get() = supervisorPasswordHash.isNotBlank()

  val isNightMode: Boolean
    get() = resolveEffectiveTheme(activeTheme, nightModeOverride).isDark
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
        val hasValidMyketReceipt =
          if (!EditionConfig.isOwnerUnlocked &&
            prefs.myketPurchaseDataJson.isNotBlank() &&
            prefs.myketPurchaseSignature.isNotBlank()
          ) {
            val cfg = EditionConfig.myketBillingConfig
            MyketBillingManager.verifyPurchasePayload(
              purchaseDataJson = prefs.myketPurchaseDataJson,
              signatureBase64 = prefs.myketPurchaseSignature,
              publicKeyBase64 = cfg.publicKey,
              expectedSku = cfg.proSku,
              expectedPackageName = appContext.packageName,
            ) is MyketPurchaseResult.Verified
          } else {
            false
          }

        EditionConfig.runtimeMyketUnlocked = hasValidMyketReceipt
        val effectivePro = EditionConfig.isOwnerUnlocked || hasValidMyketReceipt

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

        val effectiveTrackId = if (effectivePro) prefs.selectedMusicTrackId else "music_morning"
        val activeCustomMusic = if (effectivePro) prefs.customMusicUri else ""
        val activeCustomClick = if (effectivePro) prefs.customClickUri else ""
        val effectiveClickEnabled = if (effectivePro) prefs.clickSoundEnabled else false

        if (!didSyncInitialAudio) {
          didSyncInitialAudio = true
          musicController.initializeAndSync(
            muted = prefs.isMusicMuted,
            trackId = effectiveTrackId,
            customUri = activeCustomMusic,
          )
        } else {
          musicController.updateSource(effectiveTrackId, activeCustomMusic)
        }

        if (
          !EditionConfig.isOwnerUnlocked &&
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
                prefsRepository.setMyketVerifiedReceipt(
                  purchaseDataJson = res.purchaseDataJson,
                  signatureBase64 = res.signatureBase64,
                  orderId = res.orderId,
                )
              }
            }
          }
        }

        _uiState.update { state ->
          state.copy(
            isLoaded = true,
            activeTheme = safeTheme,
            nightModeOverride = NightModeOverride.fromKey(prefs.nightModeOverride),
            activeFont = safeFont,
            isMusicMuted = prefs.isMusicMuted,
            selectedMusicTrackId = effectiveTrackId,
            customMusicUri = activeCustomMusic,
            customMusicName = if (effectivePro) prefs.customMusicName else "",
            clickSoundEnabled = effectiveClickEnabled,
            customClickUri = activeCustomClick,
            customClickName = if (effectivePro) prefs.customClickName else "",
            todayJalali = JalaliCalendar.today(),
            isProUnlocked = effectivePro,
            isMyketProVerified = hasValidMyketReceipt,
            myketOrderId = if (hasValidMyketReceipt) prefs.myketOrderId else "",
            dashboardOrder = prefs.dashboardOrder,
            hiddenDashboardCards = prefs.hiddenDashboardCards,
            patternLockHash = prefs.patternLockHash,
            isPatternUnlocked =
              if (prefs.patternLockHash.isBlank() && !prefs.biometricLockEnabled) true
              else state.isPatternUnlocked,
            supervisorName = prefs.supervisorName,
            supervisorPasswordHash = prefs.supervisorPasswordHash,
            supervisorCardLayout = prefs.supervisorCardLayout,
            supervisorChartLayout = prefs.supervisorChartLayout,
            supervisorChartsEnabled = prefs.supervisorChartsEnabled,
            supervisorReportsEnabled = prefs.supervisorReportsEnabled,
            biometricLockEnabled = prefs.biometricLockEnabled,
            activeRole = com.example.data.local.entity.UserRole.fromName(prefs.activeRoleName),
            newsAutoRefreshEnabled = prefs.newsAutoRefreshEnabled,
            newsRefreshIntervalMinutes = prefs.newsRefreshIntervalMinutes,
            currencyUnit = com.example.core.currency.CurrencyUnit.fromId(prefs.currencyUnit),
          )
        }
        com.example.core.currency.CurrencyManager.setUnitById(prefs.currencyUnit)
        com.example.core.news.NewsWorkScheduler.syncSchedule(
          appContext,
          prefs.newsAutoRefreshEnabled,
          prefs.newsRefreshIntervalMinutes,
        )
      }
    }

    viewModelScope.launch {
      musicController.playbackStatus.collect { status ->
        _uiState.update {
          it.copy(
            isMusicPlaying = status.isPlaying,
            musicStatusTextFa = status.statusTextFa,
            isSilentEmulatorAudio = status.isSilentEmulator,
          )
        }
      }
    }
  }

  fun dismissIntro() {
    _uiState.update { it.copy(showIntro = false) }
  }

  fun toggleDayNight() {
    val currentlyNight = _uiState.value.isNightMode
    val nextOverride = if (currentlyNight) NightModeOverride.LIGHT else NightModeOverride.DARK
    _uiState.update { it.copy(nightModeOverride = nextOverride) }
    viewModelScope.launch { prefsRepository.setNightModeOverride(nextOverride.key) }
  }

  fun toggleMusicMute() {
    val nextMuted = !_uiState.value.isMusicMuted
    musicController.setMuted(nextMuted)
    _uiState.update { it.copy(isMusicMuted = nextMuted) }
    viewModelScope.launch { prefsRepository.setMusicMuted(nextMuted) }
  }

  fun selectMusicTrack(trackId: String) {
    if (!_uiState.value.isProUnlocked) {
      showLockedProPrompt("تغییر آهنگ پس‌زمینه", "تنظیمات صوتی حرفه‌ای")
      return
    }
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
    if (!_uiState.value.isProUnlocked) {
      showLockedProPrompt("صدای کلیک و لمس دکمه‌ها", "تنظیمات صوتی حرفه‌ای")
      return
    }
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
    if (st.isProUnlocked && (forcePlay || st.clickSoundEnabled)) {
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
    val rawPairedFont = SabttimeFonts.findById(theme.pairedFontId)
    val pairedFont =
      if (rawPairedFont.isPro && !_uiState.value.isProUnlocked) {
        SabttimeFonts.all.first { !it.isPro }
      } else {
        rawPairedFont
      }
    _uiState.update {
      it.copy(
        activeTheme = theme,
        activeFont = pairedFont,
        nightModeOverride = NightModeOverride.AUTO,
      )
    }
    viewModelScope.launch {
      prefsRepository.setSelectedThemeAndFont(theme.id, pairedFont.id)
    }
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

  fun setSupervisorName(name: String) {
    _uiState.update { it.copy(supervisorName = name.trim()) }
    viewModelScope.launch { prefsRepository.setSupervisorName(name) }
  }

  fun setSupervisorPassword(password: String) {
    viewModelScope.launch { prefsRepository.setSupervisorPassword(password) }
  }

  fun clearSupervisorPassword() {
    viewModelScope.launch { prefsRepository.setSupervisorPassword("") }
  }

  fun setSupervisorCardLayout(layout: SupervisorCardLayout) {
    _uiState.update { it.copy(supervisorCardLayout = layout) }
    viewModelScope.launch { prefsRepository.setSupervisorCardLayout(layout) }
  }

  fun setSupervisorChartLayout(layout: SupervisorChartLayout) {
    _uiState.update { it.copy(supervisorChartLayout = layout) }
    viewModelScope.launch { prefsRepository.setSupervisorChartLayout(layout) }
  }

  fun setSupervisorChartsEnabled(enabled: Boolean) {
    _uiState.update { it.copy(supervisorChartsEnabled = enabled) }
    viewModelScope.launch { prefsRepository.setSupervisorChartsEnabled(enabled) }
  }

  fun setSupervisorReportsEnabled(enabled: Boolean) {
    _uiState.update { it.copy(supervisorReportsEnabled = enabled) }
    viewModelScope.launch { prefsRepository.setSupervisorReportsEnabled(enabled) }
  }

  fun setBiometricLockEnabled(enabled: Boolean) {
    _uiState.update { it.copy(biometricLockEnabled = enabled, isPatternUnlocked = true) }
    viewModelScope.launch {
      prefsRepository.setBiometricLockEnabled(enabled)
      com.example.data.local.SabttimeDatabase.getInstance(appContext).auditLogDao().insert(
        com.example.data.local.entity.AuditLogEntity(
          action = if (enabled) "BIOMETRIC_ENABLED" else "BIOMETRIC_DISABLED",
          actorRole = _uiState.value.activeRole.name,
          targetType = "SECURITY",
          summary = if (enabled) "ورود بیومتریک فعال شد" else "ورود بیومتریک غیرفعال شد",
        )
      )
    }
  }

  fun setActiveRole(role: com.example.data.local.entity.UserRole) {
    _uiState.update { it.copy(activeRole = role) }
    viewModelScope.launch {
      prefsRepository.setActiveRoleName(role.name)
      com.example.data.local.SabttimeDatabase.getInstance(appContext).auditLogDao().insert(
        com.example.data.local.entity.AuditLogEntity(
          action = "ROLE_SWITCHED",
          actorRole = role.name,
          targetType = "USER_ROLE",
          summary = "تغییر نقش فعال به «${role.titleFa}»",
        )
      )
    }
  }

  fun setNewsAutoRefresh(enabled: Boolean, intervalMinutes: Int) {
    _uiState.update {
      it.copy(newsAutoRefreshEnabled = enabled, newsRefreshIntervalMinutes = intervalMinutes)
    }
    com.example.core.news.NewsWorkScheduler.syncSchedule(appContext, enabled, intervalMinutes)
    viewModelScope.launch { prefsRepository.setNewsAutoRefresh(enabled, intervalMinutes) }
  }

  fun setCurrencyUnit(unit: com.example.core.currency.CurrencyUnit) {
    com.example.core.currency.CurrencyManager.setUnit(unit)
    _uiState.update { it.copy(currencyUnit = unit) }
    viewModelScope.launch {
      prefsRepository.setCurrencyUnit(unit.id)
      com.example.data.local.SabttimeDatabase.getInstance(appContext).auditLogDao().insert(
        com.example.data.local.entity.AuditLogEntity(
          action = "CURRENCY_CHANGED",
          actorRole = _uiState.value.activeRole.name,
          targetType = "SETTINGS",
          summary = "تغییر واحد پول نمایشی به «${unit.labelFa}»",
        )
      )
    }
  }

  fun onMyketPurchaseVerified(verified: MyketPurchaseResult.Verified) {
    if (EditionConfig.isOwnerUnlocked) return
    val cfg = EditionConfig.myketBillingConfig
    val rechecked =
      MyketBillingManager.verifyPurchasePayload(
        purchaseDataJson = verified.purchaseDataJson,
        signatureBase64 = verified.signatureBase64,
        publicKeyBase64 = cfg.publicKey,
        expectedSku = cfg.proSku,
        expectedPackageName = appContext.packageName,
      )
    if (rechecked !is MyketPurchaseResult.Verified) return
    EditionConfig.runtimeMyketUnlocked = true
    _uiState.update {
      it.copy(
        isProUnlocked = true,
        isMyketProVerified = true,
        myketOrderId = rechecked.orderId,
      )
    }
    viewModelScope.launch {
      prefsRepository.setMyketVerifiedReceipt(
        purchaseDataJson = rechecked.purchaseDataJson,
        signatureBase64 = rechecked.signatureBase64,
        orderId = rechecked.orderId,
      )
    }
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
