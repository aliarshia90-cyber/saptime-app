package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.example.feature.home.HomeScreen
import com.example.feature.intro.IntroScreen
import com.example.feature.placeholder.IncompleteModuleScreen
import com.example.feature.settings.SettingsScreen
import com.example.ui.LockedProPrompt
import com.example.ui.SabttimeUiState
import com.example.ui.SabttimeViewModel
import com.example.ui.components.SabttimeBottomBar
import com.example.ui.components.SabttimeNavigationRail
import com.example.ui.components.SabttimeTopBar
import com.example.ui.navigation.SabttimeDestination
import com.example.ui.theme.SabttimeTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
  private val viewModel: SabttimeViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      val uiState by viewModel.uiState.collectAsStateWithLifecycle()

      SabttimeTheme(themeSpec = uiState.activeTheme, fontSpec = uiState.activeFont) {
        AnimatedContent(
          targetState = uiState.showIntro,
          transitionSpec = { fadeIn(tween(420)) togetherWith fadeOut(tween(380)) },
          label = "intro_to_main",
        ) { showIntro ->
          if (showIntro) {
            IntroScreen(
              todayJalali = uiState.todayJalali,
              edition = uiState.edition,
              onEnterApp = viewModel::dismissIntro,
            )
          } else {
            SabttimeMainScaffold(uiState = uiState, viewModel = viewModel)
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
) {
  val navController = rememberNavController()
  val navBackStackEntry by navController.currentBackStackEntryAsState()
  val currentDestination =
    SabttimeDestination.fromRoute(navBackStackEntry?.destination?.route)

  val snackbarHostState = remember { SnackbarHostState() }
  val coroutineScope = rememberCoroutineScope()

  val navigateTo: (SabttimeDestination) -> Unit = { dest ->
    navController.navigate(dest.route) {
      popUpTo(navController.graph.findStartDestination().id) { saveState = true }
      launchSingleTop = true
      restoreState = true
    }
  }

  uiState.lockedProPrompt?.let { prompt ->
    LockedProInfoDialog(
      prompt = prompt,
      uiState = uiState,
      onDismiss = viewModel::dismissLockedProPrompt,
    )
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
          isMusicMuted = uiState.isMusicMuted,
          onToggleMusicMute = viewModel::toggleMusicMute,
        )
      },
      bottomBar = {
        if (!useNavigationRail) {
          SabttimeBottomBar(
            currentDestination = currentDestination,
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

        NavHost(
          navController = navController,
          startDestination = SabttimeDestination.HOME.route,
          modifier = Modifier.weight(1f).fillMaxHeight(),
        ) {
          composable(SabttimeDestination.HOME.route) {
            HomeScreen(
              uiState = uiState,
              onToggleMusicMute = viewModel::toggleMusicMute,
              onOpenSettings = { navigateTo(SabttimeDestination.SETTINGS) },
              onOpenDestination = navigateTo,
            )
          }
          composable(SabttimeDestination.WORKLOG.route) {
            IncompleteModuleScreen(
              destination = SabttimeDestination.WORKLOG,
              todayJalali = uiState.todayJalali,
              onBackToHome = { navigateTo(SabttimeDestination.HOME) },
            )
          }
          composable(SabttimeDestination.SALARY.route) {
            IncompleteModuleScreen(
              destination = SabttimeDestination.SALARY,
              todayJalali = uiState.todayJalali,
              onBackToHome = { navigateTo(SabttimeDestination.HOME) },
            )
          }
          composable(SabttimeDestination.CALENDAR.route) {
            IncompleteModuleScreen(
              destination = SabttimeDestination.CALENDAR,
              todayJalali = uiState.todayJalali,
              onBackToHome = { navigateTo(SabttimeDestination.HOME) },
            )
          }
          composable(SabttimeDestination.REPORTS.route) {
            IncompleteModuleScreen(
              destination = SabttimeDestination.REPORTS,
              todayJalali = uiState.todayJalali,
              onBackToHome = { navigateTo(SabttimeDestination.HOME) },
            )
          }
          composable(SabttimeDestination.SETTINGS.route) {
            SettingsScreen(
              uiState = uiState,
              onToggleMusicMute = viewModel::toggleMusicMute,
              onSelectTheme = viewModel::selectTheme,
              onSelectFont = viewModel::selectFont,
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

@Composable
private fun LockedProInfoDialog(
  prompt: LockedProPrompt,
  uiState: SabttimeUiState,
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
        text = "گزینه قفل نسخه حرفه‌ای (PRO)",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
      )
    },
    text = {
      Text(
        text =
          "«${prompt.itemTitle}» جزو ${prompt.itemCategory}های ثبتایم است.\n\n" +
            "در نسخه فعلی (${uiState.edition.id}) قفل PRO فعال است و درگاه پرداخت مایکت " +
            "به دلیل عدم ثبت کلید عمومی و شناسه محصول (${uiState.myketBillingConfig.proSku}) در پنل مایکت هنوز تکمیل نشده است.\n\n" +
            "در نسخه شخصی سازنده (ownerUnlocked) تمام این موارد به‌صورت خودکار باز هستند.",
        style = MaterialTheme.typography.bodyMedium,
      )
    },
    confirmButton = {
      Button(
        onClick = onDismiss,
        modifier = Modifier.testTag("locked_pro_dialog_ok"),
      ) {
        Text("متوجه شدم")
      }
    },
  )
}
