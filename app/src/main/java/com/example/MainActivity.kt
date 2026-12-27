package com.example

import android.os.Bundle
import androidx.fragment.app.FragmentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExitToApp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.feature.calendar.CalendarScreen
import com.example.feature.home.HomeScreen
import com.example.feature.intro.IntroScreen
import com.example.feature.news.NewsScreen
import com.example.feature.pro.ProUpgradeScreen
import com.example.feature.reports.ReportsScreen
import com.example.feature.salary.SalaryScreen
import com.example.feature.settings.SettingsScreen
import com.example.feature.supervisor.SupervisorScreen
import com.example.feature.worklog.WorklogScreen
import com.example.ui.LockedProPrompt
import com.example.ui.SabttimeUiState
import com.example.ui.SabttimeViewModel
import com.example.ui.components.PatternLockGateScreen
import com.example.ui.components.SabttimeBottomBar
import com.example.ui.components.SabttimeNavigationRail
import com.example.ui.components.SabttimeTopBar
import com.example.ui.navigation.SabttimeDestination
import com.example.ui.theme.SabttimeTheme
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {
  private val viewModel: SabttimeViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      val uiState by viewModel.uiState.collectAsStateWithLifecycle()

      SabttimeTheme(
        themeSpec = uiState.activeTheme,
        fontSpec = uiState.activeFont,
        nightModeOverride = uiState.nightModeOverride,
      ) {
        val gateKey =
          when {
            uiState.showIntro -> "intro"
            uiState.isPatternLockEnabled && !uiState.isPatternUnlocked -> "pattern_lock"
            else -> "main"
          }

        AnimatedContent(
          targetState = gateKey,
          transitionSpec = { fadeIn(tween(420)) togetherWith fadeOut(tween(380)) },
          label = "root_gate",
        ) { stage ->
          when (stage) {
            "intro" -> {
              IntroScreen(
                todayJalali = uiState.todayJalali,
                edition = uiState.edition,
                onEnterApp = viewModel::dismissIntro,
              )
            }
            "pattern_lock" -> {
              PatternLockGateScreen(
                storedHash = uiState.patternLockHash,
                biometricEnabled = uiState.biometricLockEnabled,
                onUnlocked = viewModel::markPatternUnlocked,
              )
            }
            else -> {
              SabttimeMainScaffold(
                uiState = uiState,
                viewModel = viewModel,
                onExitApp = { finish() },
              )
            }
          }
        }
      }
    }
  }

  override fun onStart() {
    super.onStart()
    viewModel.musicController.onAppForeground()
  }

  override fun onStop() {
    super.onStop()
    viewModel.musicController.onAppBackground()
  }
}

@Composable
private fun SabttimeMainScaffold(
  uiState: SabttimeUiState,
  viewModel: SabttimeViewModel,
  onExitApp: () -> Unit,
) {
  val navController = rememberNavController()
  val navBackStackEntry by navController.currentBackStackEntryAsState()
  val currentDestination =
    SabttimeDestination.fromRoute(navBackStackEntry?.destination?.route)

  val snackbarHostState = remember { SnackbarHostState() }
  val coroutineScope = rememberCoroutineScope()

  val isMyketEdition = uiState.edition == com.example.core.edition.AppEdition.MYKET_STORE
  var showProUpgrade by remember { mutableStateOf(false) }
  var showExitConfirmDialog by remember { mutableStateOf(false) }

  val openProUpgradeIfMyket: () -> Unit = {
    if (isMyketEdition) showProUpgrade = true
  }

  val navigateTo: (SabttimeDestination) -> Unit = { dest ->
    viewModel.triggerClickFeedback()
    showProUpgrade = false
    navController.navigate(dest.route) {
      popUpTo(navController.graph.findStartDestination().id) { saveState = true }
      launchSingleTop = true
      restoreState = true
    }
  }

  BackHandler(enabled = isMyketEdition && showProUpgrade) {
    showProUpgrade = false
  }

  BackHandler(enabled = !showProUpgrade && currentDestination == SabttimeDestination.HOME) {
    showExitConfirmDialog = true
  }

  if (showExitConfirmDialog) {
    AlertDialog(
      onDismissRequest = { showExitConfirmDialog = false },
      shape = RoundedCornerShape(22.dp),
      icon = {
        Icon(
          imageVector = Icons.Rounded.ExitToApp,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
        )
      },
      title = {
        Text(
          text = "خروج از ثبتایم",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
      },
      text = {
        Text(
          text = "آیا می‌خواهید از برنامه ثبتایم خارج شوید؟ تمام اطلاعات شما به‌صورت آفلاین ذخیره شده است.",
          style = MaterialTheme.typography.bodyMedium,
        )
      },
      confirmButton = {
        Button(
          onClick = {
            showExitConfirmDialog = false
            onExitApp()
          },
          modifier = Modifier.testTag("exit_confirm_button"),
        ) {
          Text("بله، خروج")
        }
      },
      dismissButton = {
        TextButton(
          onClick = { showExitConfirmDialog = false },
          modifier = Modifier.testTag("exit_cancel_button"),
        ) {
          Text("ماندن در برنامه")
        }
      },
    )
  }

  if (isMyketEdition) {
    uiState.lockedProPrompt?.let { prompt ->
      LockedProInfoDialog(
        prompt = prompt,
        uiState = uiState,
        onOpenUpgrade = {
          viewModel.dismissLockedProPrompt()
          openProUpgradeIfMyket()
        },
        onDismiss = viewModel::dismissLockedProPrompt,
      )
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useNavigationRail = maxWidth >= 600.dp

    Scaffold(
      modifier = Modifier.fillMaxSize(),
      contentWindowInsets = WindowInsets(0, 0, 0, 0),
      snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
      topBar = {
        SabttimeTopBar(
          currentDestination = currentDestination,
          edition = uiState.edition,
          isProUnlocked = uiState.isProUnlocked,
          isMusicMuted = uiState.isMusicMuted,
          onToggleMusicMute = viewModel::toggleMusicMute,
          isNightMode = uiState.isNightMode,
          onToggleDayNight = viewModel::toggleDayNight,
          onRequestExit = { showExitConfirmDialog = true },
        )
      },
      bottomBar = {
        if (!useNavigationRail) {
          SabttimeBottomBar(
            currentDestination = currentDestination,
            isProUnlocked = uiState.isProUnlocked,
            onNavigate = navigateTo,
          )
        }
      },
    ) { innerPadding ->
      Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        if (useNavigationRail) {
          SabttimeNavigationRail(
            currentDestination = currentDestination,
            onNavigate = navigateTo,
            modifier = Modifier.fillMaxHeight(),
          )
        }

        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
          if (isMyketEdition && showProUpgrade) {
            ProUpgradeScreen(
              uiState = uiState,
              onMyketPurchaseVerified = { verified -> viewModel.onMyketPurchaseVerified(verified) },
              onShowMessage = { msg ->
                coroutineScope.launch { snackbarHostState.showSnackbar(msg) }
              },
              onBack = { showProUpgrade = false },
            )
          } else {
            NavHost(
              navController = navController,
              startDestination = SabttimeDestination.HOME.route,
              modifier = Modifier.fillMaxSize(),
            ) {
              composable(SabttimeDestination.HOME.route) {
                HomeScreen(
                  uiState = uiState,
                  onToggleMusicMute = viewModel::toggleMusicMute,
                  onSaveDashboardLayout = viewModel::saveDashboardLayout,
                  onOpenSettings = { navigateTo(SabttimeDestination.SETTINGS) },
                  onOpenProUpgrade = openProUpgradeIfMyket,
                  onOpenDestination = navigateTo,
                )
              }
              composable(SabttimeDestination.WORKLOG.route) {
                WorklogScreen()
              }
              composable(SabttimeDestination.SALARY.route) {
                SalaryScreen(
                  isProUnlocked = uiState.isProUnlocked,
                  onLockedProFeature = { title, category ->
                    viewModel.showLockedProPrompt(title, category)
                  },
                  onShowMessage = { msg ->
                    coroutineScope.launch { snackbarHostState.showSnackbar(msg) }
                  },
                )
              }
              composable(SabttimeDestination.CALENDAR.route) {
                CalendarScreen(
                  isProUnlocked = uiState.isProUnlocked,
                  onLockedProFeature = { title, category ->
                    viewModel.showLockedProPrompt(title, category)
                  },
                )
              }
              composable(SabttimeDestination.REPORTS.route) {
                ReportsScreen(
                  isProUnlocked = uiState.isProUnlocked,
                  onNavigate = navigateTo,
                  onOpenProUpgrade = openProUpgradeIfMyket,
                  onLockedProFeature = { title, category ->
                    viewModel.showLockedProPrompt(title, category)
                  },
                  onShowMessage = { msg ->
                    coroutineScope.launch { snackbarHostState.showSnackbar(msg) }
                  },
                )
              }
              composable(SabttimeDestination.SUPERVISOR.route) {
                SupervisorScreen(
                  uiState = uiState,
                  onSaveSupervisorName = viewModel::setSupervisorName,
                  onOpenProUpgrade = openProUpgradeIfMyket,
                  onShowMessage = { msg ->
                    coroutineScope.launch { snackbarHostState.showSnackbar(msg) }
                  },
                )
              }
              composable(SabttimeDestination.NEWS.route) {
                NewsScreen(
                  autoRefreshEnabled = uiState.newsAutoRefreshEnabled,
                  refreshIntervalMinutes = uiState.newsRefreshIntervalMinutes,
                  onSaveAutoRefresh = viewModel::setNewsAutoRefresh,
                  onShowMessage = { msg ->
                    coroutineScope.launch { snackbarHostState.showSnackbar(msg) }
                  },
                )
              }
              composable(SabttimeDestination.SETTINGS.route) {
                SettingsScreen(
                  uiState = uiState,
                  onToggleMusicMute = viewModel::toggleMusicMute,
                  onSelectMusicTrack = viewModel::selectMusicTrack,
                  onPickCustomMusic = viewModel::setCustomMusicAudio,
                  onClearCustomMusic = viewModel::clearCustomMusicAudio,
                  onToggleClickSound = viewModel::toggleClickSound,
                  onPickCustomClick = viewModel::setCustomClickAudio,
                  onClearCustomClick = viewModel::clearCustomClickAudio,
                  onTestClickSound = { viewModel.triggerClickFeedback(forcePlay = true) },
                  onSelectTheme = viewModel::selectTheme,
                  onSelectFont = viewModel::selectFont,
                  onSavePatternNodes = viewModel::setPatternLockNodes,
                  onClearPatternLock = viewModel::clearPatternLock,
                  onToggleBiometric = viewModel::setBiometricLockEnabled,
                  onSelectRole = viewModel::setActiveRole,
                  onSelectCurrencyUnit = viewModel::setCurrencyUnit,
                  onSetSupervisorPassword = viewModel::setSupervisorPassword,
                  onClearSupervisorPassword = viewModel::clearSupervisorPassword,
                  onSelectSupervisorCardLayout = viewModel::setSupervisorCardLayout,
                  onSelectSupervisorChartLayout = viewModel::setSupervisorChartLayout,
                  onToggleSupervisorChartsEnabled = viewModel::setSupervisorChartsEnabled,
                  onToggleSupervisorReportsEnabled = viewModel::setSupervisorReportsEnabled,
                  onOpenProUpgrade = openProUpgradeIfMyket,
                  onLockedProFeature = { title, category ->
                    viewModel.showLockedProPrompt(title, category)
                  },
                  onShowMessage = { msg ->
                    coroutineScope.launch { snackbarHostState.showSnackbar(msg) }
                  },
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun LockedProInfoDialog(
  prompt: LockedProPrompt,
  uiState: SabttimeUiState,
  onOpenUpgrade: () -> Unit,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    shape = RoundedCornerShape(22.dp),
    icon = {
      Icon(
        imageVector = Icons.Rounded.Lock,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.secondary,
      )
    },
    title = {
      Text(
        text = "گزینه نسخه حرفه‌ای (PRO)",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
      )
    },
    text = {
      val extra =
        if (uiState.myketBillingConfig.isPublicKeySet) {
          "برای باز کردن دائمی تمام امکانات، می‌توانید از درگاه رسمی مایکت اقدام به خرید کنید."
        } else {
          "درگاه مایکت آماده است، اما کلید عمومی RSA و شناسه محصول (${uiState.myketBillingConfig.proSku}) پس از ثبت در پنل مایکت تکمیل می‌شود."
        }
      Text(
        text = "«${prompt.itemTitle}» جزو ${prompt.itemCategory}های ثبتایم است.\n\n$extra",
        style = MaterialTheme.typography.bodyMedium,
      )
    },
    confirmButton = {
      Button(
        onClick = onOpenUpgrade,
        modifier = Modifier.testTag("locked_pro_dialog_upgrade"),
      ) {
        Text("صفحه ارتقا در مایکت")
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        modifier = Modifier.testTag("locked_pro_dialog_ok"),
      ) {
        Text("متوجه شدم")
      }
    },
  )
}
