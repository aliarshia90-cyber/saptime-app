package com.example.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.designsystem.CardArrangementStyle
import com.example.core.designsystem.LocalSabttimeTheme
import com.example.core.designsystem.SabttimeThemeSpec
import com.example.core.edition.AppEdition
import com.example.core.preferences.DashboardCardId
import com.example.ui.SabttimeUiState
import com.example.ui.components.SabttimeThemedBackdrop
import com.example.ui.components.SabttimeThemedCard
import com.example.ui.navigation.SabttimeDestination

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
  uiState: SabttimeUiState,
  onToggleMusicMute: () -> Unit,
  onSaveDashboardLayout: (List<DashboardCardId>, Set<DashboardCardId>) -> Unit,
  onOpenSettings: () -> Unit,
  onOpenProUpgrade: () -> Unit,
  onOpenDestination: (SabttimeDestination) -> Unit,
  modifier: Modifier = Modifier,
  homeViewModel: HomeViewModel = viewModel(),
) {
  val theme = LocalSabttimeTheme.current
  val data by homeViewModel.dashboardData.collectAsStateWithLifecycle()

  var expandedCards by remember { mutableStateOf<Set<DashboardCardId>>(emptySet()) }
  var showCustomizer by remember { mutableStateOf(false) }

  val visibleCards =
    remember(uiState.dashboardOrder, uiState.hiddenDashboardCards) {
      uiState.dashboardOrder.filter { it !in uiState.hiddenDashboardCards }
    }

  val toggleExpand: (DashboardCardId) -> Unit = { cardId ->
    expandedCards = if (cardId in expandedCards) expandedCards - cardId else expandedCards + cardId
  }

  if (showCustomizer) {
    ModalBottomSheet(onDismissRequest = { showCustomizer = false }) {
      DashboardCustomizerSheet(
        order = uiState.dashboardOrder,
        hidden = uiState.hiddenDashboardCards,
        onSave = { newOrder, newHidden ->
          onSaveDashboardLayout(newOrder, newHidden)
          showCustomizer = false
        },
        onDismiss = { showCustomizer = false },
      )
    }
  }

  SabttimeThemedBackdrop(theme = theme, modifier = modifier) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
      LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 760.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        val showMyketBanner = uiState.edition == AppEdition.MYKET_STORE

        // Header + Toolbar + PRO Upgrade Card (Myket only) arranged distinctly by active Theme!
        when (theme.cardArrangement) {
          CardArrangementStyle.FLOATING_LAYERED -> {
            item {
              Box(modifier = Modifier.fillMaxWidth()) {
                JalaliHeroBannerCard(
                  uiState = uiState,
                  theme = theme,
                  modifier = Modifier.padding(bottom = 26.dp),
                )
                Box(
                  modifier =
                    Modifier.align(Alignment.BottomCenter)
                      .padding(horizontal = 12.dp)
                      .offset(y = 8.dp)
                ) {
                  DashboardToolbarCard(
                    theme = theme,
                    isMusicMuted = uiState.isMusicMuted,
                    onToggleMusicMute = onToggleMusicMute,
                    onCustomize = { showCustomizer = true },
                    onOpenThemes = onOpenSettings,
                  )
                }
              }
            }
            if (showMyketBanner) {
              item {
                DashboardProPurchaseBanner(
                  uiState = uiState,
                  theme = theme,
                  onOpenProUpgrade = onOpenProUpgrade,
                )
              }
            }
          }

          CardArrangementStyle.SPLIT_BANNER_GRID -> {
            item {
              if (showMyketBanner) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Box(modifier = Modifier.weight(1.1f)) {
                    JalaliHeroBannerCard(uiState = uiState, theme = theme)
                  }
                  Box(modifier = Modifier.weight(0.9f)) {
                    DashboardProPurchaseBanner(
                      uiState = uiState,
                      theme = theme,
                      onOpenProUpgrade = onOpenProUpgrade,
                    )
                  }
                }
              } else {
                JalaliHeroBannerCard(uiState = uiState, theme = theme)
              }
            }
            item {
              DashboardToolbarCard(
                theme = theme,
                isMusicMuted = uiState.isMusicMuted,
                onToggleMusicMute = onToggleMusicMute,
                onCustomize = { showCustomizer = true },
                onOpenThemes = onOpenSettings,
              )
            }
          }

          CardArrangementStyle.HORIZONTAL_RIBBON -> {
            if (showMyketBanner) {
              item {
                DashboardProPurchaseBanner(
                  uiState = uiState,
                  theme = theme,
                  onOpenProUpgrade = onOpenProUpgrade,
                )
              }
            }
            item { JalaliHeroBannerCard(uiState = uiState, theme = theme) }
            item {
              DashboardToolbarCard(
                theme = theme,
                isMusicMuted = uiState.isMusicMuted,
                onToggleMusicMute = onToggleMusicMute,
                onCustomize = { showCustomizer = true },
                onOpenThemes = onOpenSettings,
              )
            }
          }

          else -> {
            item { JalaliHeroBannerCard(uiState = uiState, theme = theme) }
            if (showMyketBanner) {
              item {
                DashboardProPurchaseBanner(
                  uiState = uiState,
                  theme = theme,
                  onOpenProUpgrade = onOpenProUpgrade,
                )
              }
            }
            item {
              DashboardToolbarCard(
                theme = theme,
                isMusicMuted = uiState.isMusicMuted,
                onToggleMusicMute = onToggleMusicMute,
                onCustomize = { showCustomizer = true },
                onOpenThemes = onOpenSettings,
              )
            }
          }
        }

        // Collapsible customizable cards arranged per Theme's CardArrangementStyle
        when (theme.cardArrangement) {
          CardArrangementStyle.BENTO_ASYMMETRIC -> {
            val chunks = visibleCards.chunked(2)
            items(chunks.size) { rowIdx ->
              val pair = chunks[rowIdx]
              val anyExpanded = pair.any { it in expandedCards }
              if (anyExpanded) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                  pair.forEach { cardId ->
                    CollapsibleDashboardCard(
                      cardId = cardId,
                      data = data,
                      theme = theme,
                      isExpanded = cardId in expandedCards,
                      onToggleExpand = { toggleExpand(cardId) },
                      onQuickAttendance = homeViewModel::performQuickAttendance,
                      onQuickPrayerToggle = homeViewModel::updateQuickPrayerToggle,
                      onNavigate = onOpenDestination,
                    )
                  }
                }
              } else {
                val firstW = if (rowIdx % 2 == 0) 1.25f else 0.95f
                val secondW = if (rowIdx % 2 == 0) 0.95f else 1.25f
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Box(modifier = Modifier.weight(firstW)) {
                    CollapsibleDashboardCard(
                      cardId = pair[0],
                      data = data,
                      theme = theme,
                      isExpanded = false,
                      onToggleExpand = { toggleExpand(pair[0]) },
                      onQuickAttendance = homeViewModel::performQuickAttendance,
                      onQuickPrayerToggle = homeViewModel::updateQuickPrayerToggle,
                      onNavigate = onOpenDestination,
                    )
                  }
                  if (pair.size > 1) {
                    Box(modifier = Modifier.weight(secondW)) {
                      CollapsibleDashboardCard(
                        cardId = pair[1],
                        data = data,
                        theme = theme,
                        isExpanded = false,
                        onToggleExpand = { toggleExpand(pair[1]) },
                        onQuickAttendance = homeViewModel::performQuickAttendance,
                        onQuickPrayerToggle = homeViewModel::updateQuickPrayerToggle,
                        onNavigate = onOpenDestination,
                      )
                    }
                  }
                }
              }
            }
          }

          CardArrangementStyle.HORIZONTAL_RIBBON -> {
            items(visibleCards.size, key = { visibleCards[it].id }) { idx ->
              val cardId = visibleCards[idx]
              val startPad = if (idx % 2 == 1) 16.dp else 0.dp
              val endPad = if (idx % 2 == 0) 12.dp else 0.dp
              Box(modifier = Modifier.fillMaxWidth().padding(start = startPad, end = endPad)) {
                CollapsibleDashboardCard(
                  cardId = cardId,
                  data = data,
                  theme = theme,
                  isExpanded = cardId in expandedCards,
                  onToggleExpand = { toggleExpand(cardId) },
                  onQuickAttendance = homeViewModel::performQuickAttendance,
                  onQuickPrayerToggle = homeViewModel::updateQuickPrayerToggle,
                  onNavigate = onOpenDestination,
                )
              }
            }
          }

          CardArrangementStyle.SPLIT_BANNER_GRID,
          CardArrangementStyle.CARDS_WITH_HEADER_STRIP -> {
            val chunks = visibleCards.chunked(2)
            items(chunks.size) { idx ->
              val pair = chunks[idx]
              if (pair.any { it in expandedCards }) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                  pair.forEach { cardId ->
                    CollapsibleDashboardCard(
                      cardId = cardId,
                      data = data,
                      theme = theme,
                      isExpanded = cardId in expandedCards,
                      onToggleExpand = { toggleExpand(cardId) },
                      onQuickAttendance = homeViewModel::performQuickAttendance,
                      onQuickPrayerToggle = homeViewModel::updateQuickPrayerToggle,
                      onNavigate = onOpenDestination,
                    )
                  }
                }
              } else {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  pair.forEach { cardId ->
                    Box(modifier = Modifier.weight(1f)) {
                      CollapsibleDashboardCard(
                        cardId = cardId,
                        data = data,
                        theme = theme,
                        isExpanded = false,
                        onToggleExpand = { toggleExpand(cardId) },
                        onQuickAttendance = homeViewModel::performQuickAttendance,
                        onQuickPrayerToggle = homeViewModel::updateQuickPrayerToggle,
                        onNavigate = onOpenDestination,
                      )
                    }
                  }
                }
              }
            }
          }

          else -> {
            items(visibleCards.size, key = { visibleCards[it].id }) { idx ->
              val cardId = visibleCards[idx]
              CollapsibleDashboardCard(
                cardId = cardId,
                data = data,
                theme = theme,
                isExpanded = cardId in expandedCards,
                onToggleExpand = { toggleExpand(cardId) },
                onQuickAttendance = homeViewModel::performQuickAttendance,
                onQuickPrayerToggle = homeViewModel::updateQuickPrayerToggle,
                onNavigate = onOpenDestination,
              )
            }
          }
        }

        if (visibleCards.isEmpty()) {
          item {
            SabttimeThemedCard(theme = theme, headerBandTitle = "داشبورد خالی") {
              Text(
                text = "همه کارت‌های داشبورد مخفی شده‌اند. از دکمه «چیدمان» کارت‌ها را فعال کنید.",
                style = MaterialTheme.typography.bodyMedium,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun JalaliHeroBannerCard(
  uiState: SabttimeUiState,
  theme: SabttimeThemeSpec,
  modifier: Modifier = Modifier,
) {
  val shape = RoundedCornerShape(theme.cornerRadiusDp.dp)
  Box(
    modifier =
      modifier
        .fillMaxWidth()
        .clip(shape)
        .background(Brush.linearGradient(colors = listOf(theme.gradientStart, theme.gradientEnd)))
        .padding(18.dp)
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Surface(
          shape = com.example.ui.components.resolveThemeIconShape(theme.iconStyle),
          color = Color.White.copy(alpha = 0.2f),
          modifier = Modifier.size(30.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Rounded.CalendarToday,
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(16.dp),
            )
          }
        }
        Text(
          text = "تقویم شمسی • ${theme.cardArrangement.titleFa}",
          style = MaterialTheme.typography.labelLarge,
          color = Color.White.copy(alpha = 0.9f),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Text(
        text = uiState.todayJalali.formattedLong,
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Bold,
        color = Color.White,
      )

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(color = Color.White.copy(alpha = 0.18f), shape = RoundedCornerShape(50)) {
          Text(
            text = uiState.todayJalali.formattedNumeric,
            style = MaterialTheme.typography.labelMedium,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
        Surface(color = Color.White.copy(alpha = 0.18f), shape = RoundedCornerShape(50)) {
          Text(
            text = "فصل ${uiState.todayJalali.seasonName}",
            style = MaterialTheme.typography.labelMedium,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun DashboardToolbarCard(
  theme: SabttimeThemeSpec,
  isMusicMuted: Boolean,
  onToggleMusicMute: () -> Unit,
  onCustomize: () -> Unit,
  onOpenThemes: () -> Unit,
) {
  SabttimeThemedCard(theme = theme) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      OutlinedButton(
        onClick = onCustomize,
        modifier = Modifier.weight(1f).height(48.dp).testTag("home_customize_button"),
      ) {
        Icon(Icons.Rounded.DashboardCustomize, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text("چیدمان", maxLines = 1)
      }
      OutlinedButton(
        onClick = onOpenThemes,
        modifier = Modifier.weight(1f).height(48.dp).testTag("home_themes_button"),
      ) {
        Icon(Icons.Rounded.Palette, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text("تم و صدا", maxLines = 1)
      }
      OutlinedButton(
        onClick = onToggleMusicMute,
        modifier = Modifier.height(48.dp).testTag("home_music_quick_toggle"),
      ) {
        Icon(
          imageVector =
            if (isMusicMuted) Icons.AutoMirrored.Rounded.VolumeOff
            else Icons.AutoMirrored.Rounded.VolumeUp,
          contentDescription = if (isMusicMuted) "پخش موزیک" else "قطع موزیک",
          modifier = Modifier.size(18.dp),
        )
      }
    }
  }
}
