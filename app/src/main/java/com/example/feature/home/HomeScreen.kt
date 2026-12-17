package com.example.feature.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreTime
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.calendar.PersianDigits
import com.example.core.designsystem.CardArrangementStyle
import com.example.core.designsystem.LocalSabttimeTheme
import com.example.core.designsystem.SabttimeThemeSpec
import com.example.core.payroll.PayrollCalculator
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

  var inspectedCard by remember { mutableStateOf<DashboardCardId?>(null) }
  var showCustomizer by remember { mutableStateOf(false) }

  val visibleCards =
    remember(uiState.dashboardOrder, uiState.hiddenDashboardCards) {
      uiState.dashboardOrder.filter { it !in uiState.hiddenDashboardCards }
    }

  inspectedCard?.let { cardId ->
    ModalBottomSheet(onDismissRequest = { inspectedCard = null }) {
      DashboardCardDetailSheet(
        cardId = cardId,
        data = data,
        onNavigate = { dest ->
          inspectedCard = null
          onOpenDestination(dest)
        },
        onClose = { inspectedCard = null },
      )
    }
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
        // Header section arranged differently per theme!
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
                    onCustomize = { showCustomizer = true },
                    onOpenThemes = onOpenSettings,
                    onOpenPro = onOpenProUpgrade,
                  )
                }
              }
            }
          }

          CardArrangementStyle.SPLIT_BANNER_GRID -> {
            item {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Box(modifier = Modifier.weight(1.15f)) {
                  JalaliHeroBannerCard(uiState = uiState, theme = theme)
                }
                Box(modifier = Modifier.weight(0.85f)) {
                  MusicAndEditionCompactCard(
                    uiState = uiState,
                    theme = theme,
                    onToggleMusicMute = onToggleMusicMute,
                    onOpenPro = onOpenProUpgrade,
                  )
                }
              }
            }
            item {
              DashboardToolbarCard(
                theme = theme,
                onCustomize = { showCustomizer = true },
                onOpenThemes = onOpenSettings,
                onOpenPro = onOpenProUpgrade,
              )
            }
          }

          CardArrangementStyle.COMPACT_DENSE_CARDS -> {
            item {
              QuickKpiRibbon(
                visibleCards = visibleCards,
                data = data,
                theme = theme,
                onTapCard = { inspectedCard = it },
              )
            }
            item { JalaliHeroBannerCard(uiState = uiState, theme = theme) }
            item {
              DashboardToolbarCard(
                theme = theme,
                onCustomize = { showCustomizer = true },
                onOpenThemes = onOpenSettings,
                onOpenPro = onOpenProUpgrade,
              )
            }
          }

          CardArrangementStyle.HORIZONTAL_RIBBON -> {
            item {
              DashboardToolbarCard(
                theme = theme,
                onCustomize = { showCustomizer = true },
                onOpenThemes = onOpenSettings,
                onOpenPro = onOpenProUpgrade,
              )
            }
            item { JalaliHeroBannerCard(uiState = uiState, theme = theme) }
            item {
              MusicAndEditionCompactCard(
                uiState = uiState,
                theme = theme,
                onToggleMusicMute = onToggleMusicMute,
                onOpenPro = onOpenProUpgrade,
              )
            }
          }

          else -> {
            item { JalaliHeroBannerCard(uiState = uiState, theme = theme) }
            item {
              DashboardToolbarCard(
                theme = theme,
                onCustomize = { showCustomizer = true },
                onOpenThemes = onOpenSettings,
                onOpenPro = onOpenProUpgrade,
              )
            }
          }
        }

        // Render customizable dashboard cards according to theme's CardArrangementStyle
        when (theme.cardArrangement) {
          CardArrangementStyle.MINIMAL_OUTLINED,
          CardArrangementStyle.BRUTALIST_GEOMETRIC,
          CardArrangementStyle.COMPACT_DENSE_CARDS -> {
            items(visibleCards.size, key = { visibleCards[it].id }) { idx ->
              val cardId = visibleCards[idx]
              DashboardMetricCard(
                cardId = cardId,
                data = data,
                theme = theme,
                compactHorizontal = true,
                onClick = { inspectedCard = cardId },
              )
            }
          }

          CardArrangementStyle.BENTO_ASYMMETRIC -> {
            val chunks = visibleCards.chunked(2)
            items(chunks.size) { rowIdx ->
              val pair = chunks[rowIdx]
              val firstWeight = if (rowIdx % 2 == 0) 1.35f else 0.95f
              val secondWeight = if (rowIdx % 2 == 0) 0.95f else 1.35f
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Box(modifier = Modifier.weight(firstWeight)) {
                  DashboardMetricCard(
                    cardId = pair[0],
                    data = data,
                    theme = theme,
                    compactHorizontal = false,
                    onClick = { inspectedCard = pair[0] },
                  )
                }
                if (pair.size > 1) {
                  Box(modifier = Modifier.weight(secondWeight)) {
                    DashboardMetricCard(
                      cardId = pair[1],
                      data = data,
                      theme = theme,
                      compactHorizontal = false,
                      onClick = { inspectedCard = pair[1] },
                    )
                  }
                }
              }
            }
          }

          CardArrangementStyle.HORIZONTAL_RIBBON -> {
            items(visibleCards.size, key = { visibleCards[it].id }) { idx ->
              val cardId = visibleCards[idx]
              val startPad = if (idx % 2 == 1) 18.dp else 0.dp
              val endPad = if (idx % 2 == 0) 12.dp else 0.dp
              Box(modifier = Modifier.fillMaxWidth().padding(start = startPad, end = endPad)) {
                DashboardMetricCard(
                  cardId = cardId,
                  data = data,
                  theme = theme,
                  compactHorizontal = true,
                  onClick = { inspectedCard = cardId },
                )
              }
            }
          }

          CardArrangementStyle.EDITORIAL_STACKED,
          CardArrangementStyle.SPLIT_BANNER_GRID,
          CardArrangementStyle.FLOATING_LAYERED,
          CardArrangementStyle.CARDS_WITH_HEADER_STRIP -> {
            val chunks = visibleCards.chunked(2)
            items(chunks.size) { idx ->
              val pair = chunks[idx]
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Box(modifier = Modifier.weight(1f)) {
                  DashboardMetricCard(
                    cardId = pair[0],
                    data = data,
                    theme = theme,
                    compactHorizontal = false,
                    onClick = { inspectedCard = pair[0] },
                  )
                }
                if (pair.size > 1) {
                  Box(modifier = Modifier.weight(1f)) {
                    DashboardMetricCard(
                      cardId = pair[1],
                      data = data,
                      theme = theme,
                      compactHorizontal = false,
                      onClick = { inspectedCard = pair[1] },
                    )
                  }
                }
              }
            }
          }
        }

        if (visibleCards.isEmpty()) {
          item {
            SabttimeThemedCard(theme = theme, headerBandTitle = "داشبورد خالی") {
              Text(
                text = "همه کارت‌های داشبورد مخفی شده‌اند. از دکمه «چیدمان داشبورد» کارت‌ها را فعال کنید.",
                style = MaterialTheme.typography.bodyMedium,
              )
            }
          }
        }

        // Bottom quick navigation + Pro/Edition summary
        item {
          if (theme.cardArrangement != CardArrangementStyle.SPLIT_BANNER_GRID &&
            theme.cardArrangement != CardArrangementStyle.HORIZONTAL_RIBBON
          ) {
            MusicAndEditionCompactCard(
              uiState = uiState,
              theme = theme,
              onToggleMusicMute = onToggleMusicMute,
              onOpenPro = onOpenProUpgrade,
            )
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
        Icon(
          imageVector = Icons.Rounded.CalendarToday,
          contentDescription = null,
          tint = Color.White,
          modifier = Modifier.size(18.dp),
        )
        Text(
          text = "تقویم شمسی • ${theme.cardArrangement.titleFa}",
          style = MaterialTheme.typography.labelLarge,
          color = Color.White.copy(alpha = 0.9f),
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
  onCustomize: () -> Unit,
  onOpenThemes: () -> Unit,
  onOpenPro: () -> Unit,
) {
  SabttimeThemedCard(theme = theme, headerBandTitle = "ابزارهای شخصی‌سازی") {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      OutlinedButton(
        onClick = onCustomize,
        modifier = Modifier.weight(1f).height(48.dp).testTag("home_customize_dashboard"),
        shape = RoundedCornerShape((theme.cornerRadiusDp * 0.65f).dp),
      ) {
        Icon(Icons.Rounded.DashboardCustomize, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("چیدمان داشبورد", maxLines = 1, overflow = TextOverflow.Ellipsis)
      }

      OutlinedButton(
        onClick = onOpenThemes,
        modifier = Modifier.weight(1f).height(48.dp).testTag("home_open_themes"),
        shape = RoundedCornerShape((theme.cornerRadiusDp * 0.65f).dp),
      ) {
        Icon(Icons.Rounded.Palette, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("تم و فونت", maxLines = 1, overflow = TextOverflow.Ellipsis)
      }

      Button(
        onClick = onOpenPro,
        modifier = Modifier.height(48.dp).testTag("home_open_pro"),
        shape = RoundedCornerShape((theme.cornerRadiusDp * 0.65f).dp),
      ) {
        Icon(Icons.Rounded.WorkspacePremium, contentDescription = "PRO", modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text("PRO")
      }
    }
  }
}

@Composable
private fun QuickKpiRibbon(
  visibleCards: List<DashboardCardId>,
  data: HomeDashboardData,
  theme: SabttimeThemeSpec,
  onTapCard: (DashboardCardId) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    visibleCards.forEach { cardId ->
      val (_, value, _) = resolveCardDisplay(cardId, data)
      Surface(
        onClick = { onTapCard(cardId) },
        shape = RoundedCornerShape(theme.cornerRadiusDp.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
      ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
          Text(
            text = cardId.titleFa,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
          )
          Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
          )
        }
      }
    }
  }
}

@Composable
private fun DashboardMetricCard(
  cardId: DashboardCardId,
  data: HomeDashboardData,
  theme: SabttimeThemeSpec,
  compactHorizontal: Boolean,
  onClick: () -> Unit,
) {
  val (icon, value, subtitle) = resolveCardDisplay(cardId, data)
  SabttimeThemedCard(
    theme = theme,
    headerBandTitle = cardId.titleFa,
    onClick = onClick,
    modifier = Modifier.testTag("dashboard_card_${cardId.id}"),
  ) {
    if (compactHorizontal) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          modifier = Modifier.weight(1f),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp),
          )
          Column {
            Text(
              text = cardId.titleFa,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = subtitle,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        Text(
          text = value,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.ExtraBold,
          color = MaterialTheme.colorScheme.primary,
        )
      }
    } else {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(18.dp),
        )
        Text(
          text = cardId.titleFa,
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Text(
        text = value,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.ExtraBold,
        color = MaterialTheme.colorScheme.primary,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

private fun resolveCardDisplay(
  cardId: DashboardCardId,
  data: HomeDashboardData,
): Triple<ImageVector, String, String> {
  val payroll = data.payroll
  return when (cardId) {
    DashboardCardId.TODAY_INCOME ->
      Triple(
        Icons.Rounded.Payments,
        payroll?.let { PayrollCalculator.formatRial(it.todayDailyIncome) } ?: "۰ ریال",
        "بر اساس کارکرد امروز و فرمول حقوق",
      )
    DashboardCardId.TODAY_WORKED ->
      Triple(
        Icons.Rounded.Schedule,
        "${PersianDigits.formatMinutesAsHoursMinutes(data.todayMetrics?.netWorkedMinutes ?: 0)} ساعت",
        "استراحت کسر شده: ${PersianDigits.formatInt(data.todayMetrics?.breakMinutes ?: 0)} د",
      )
    DashboardCardId.OVERTIME_HOURS ->
      Triple(
        Icons.Rounded.MoreTime,
        "${PersianDigits.formatMinutesAsHoursMinutes(data.monthSummary.totalOvertimeMinutes)} ساعت",
        "امروز: ${PersianDigits.formatMinutesAsHoursMinutes(data.todayMetrics?.overtimeMinutes ?: 0)} ساعت",
      )
    DashboardCardId.ESTIMATED_MONTHLY_INCOME ->
      Triple(
        Icons.Rounded.TrendingUp,
        payroll?.let { PayrollCalculator.formatRial(it.netPay) } ?: "۰ ریال",
        "ناخالص: ${payroll?.let { PayrollCalculator.formatRial(it.grossPay) } ?: "۰ ریال"}",
      )
    DashboardCardId.WORKING_DAYS ->
      Triple(
        Icons.Rounded.CalendarMonth,
        "${PersianDigits.formatInt(data.monthSummary.presentDays)} از ${PersianDigits.formatInt(data.workingDaysConfigured)} روز",
        "غیبت: ${PersianDigits.formatInt(data.monthSummary.absentDays)} | تعطیل: ${PersianDigits.formatInt(data.monthSummary.holidayDays)}",
      )
    DashboardCardId.ATTENDANCE_STATUS ->
      Triple(
        Icons.Rounded.Badge,
        data.todayStatus?.titleFa ?: "ثبت‌نشده",
        "تأخیر ماه: ${PersianDigits.formatInt(data.monthSummary.totalLateMinutes)} د | تعجیل: ${PersianDigits.formatInt(data.monthSummary.totalEarlyMinutes)} د",
      )
    DashboardCardId.REGISTERED_LEAVES ->
      Triple(
        Icons.Rounded.EventBusy,
        "${PersianDigits.convert(String.format("%.1f", data.monthSummary.leaveDaysCount))} روز",
        "مرخصی ساعتی ماه: ${PersianDigits.convert(String.format("%.1f", data.monthSummary.hourlyLeaveHours))} ساعت",
      )
    DashboardCardId.MONTHLY_FINANCIAL_SUMMARY ->
      Triple(
        Icons.Rounded.AccountBalanceWallet,
        payroll?.let { PayrollCalculator.formatRial(it.averageDailyIncome) } ?: "۰ ریال",
        "میانگین روزانه | کسورات: ${payroll?.let { PayrollCalculator.formatRial(it.totalDeductions) } ?: "۰ ریال"}",
      )
  }
}

@Composable
private fun MusicAndEditionCompactCard(
  uiState: SabttimeUiState,
  theme: SabttimeThemeSpec,
  onToggleMusicMute: () -> Unit,
  onOpenPro: () -> Unit,
) {
  SabttimeThemedCard(theme = theme, headerBandTitle = "وضعیت صدا و مجوز PRO") {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        modifier = Modifier.weight(1f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector =
            if (uiState.isProUnlocked) Icons.Rounded.CheckCircle else Icons.Rounded.Lock,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.secondary,
        )
        Column {
          Text(
            text =
              if (uiState.isProUnlocked) "PRO فعال (${uiState.edition.badgeLabel})"
              else "نسخه رایگان (${uiState.edition.badgeLabel})",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text =
              if (uiState.isMusicMuted) "آهنگ پس‌زمینه: بی‌صدا"
              else "آهنگ پس‌زمینه: در حال پخش لایت",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        IconButton(onClick = onToggleMusicMute) {
          Icon(
            imageVector =
              if (uiState.isMusicMuted) Icons.AutoMirrored.Rounded.VolumeOff
              else Icons.AutoMirrored.Rounded.VolumeUp,
            contentDescription = "تغییر وضعیت صدا",
          )
        }
        OutlinedButton(onClick = onOpenPro, modifier = Modifier.height(48.dp)) {
          Text(if (uiState.isProUnlocked) "ابزار PRO" else "ارتقا PRO")
        }
      }
    }
  }
}

@Composable
private fun DashboardCardDetailSheet(
  cardId: DashboardCardId,
  data: HomeDashboardData,
  onNavigate: (SabttimeDestination) -> Unit,
  onClose: () -> Unit,
) {
  val payroll = data.payroll
  val (icon, mainValue, _) = resolveCardDisplay(cardId, data)
  val targetDest =
    when (cardId) {
      DashboardCardId.TODAY_WORKED,
      DashboardCardId.OVERTIME_HOURS,
      DashboardCardId.WORKING_DAYS,
      DashboardCardId.ATTENDANCE_STATUS,
      DashboardCardId.REGISTERED_LEAVES -> SabttimeDestination.WORKLOG
      DashboardCardId.TODAY_INCOME,
      DashboardCardId.ESTIMATED_MONTHLY_INCOME,
      DashboardCardId.MONTHLY_FINANCIAL_SUMMARY -> SabttimeDestination.SALARY
    }

  Column(
    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      Icon(imageVector = icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
      Text(cardId.titleFa, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
    }

    Text(
      text = mainValue,
      style = MaterialTheme.typography.headlineSmall,
      fontWeight = FontWeight.ExtraBold,
      color = MaterialTheme.colorScheme.primary,
    )

    HorizontalDivider()

    when (cardId) {
      DashboardCardId.TODAY_INCOME -> {
        DetailLine("درآمد امروز", payroll?.let { PayrollCalculator.formatRial(it.todayDailyIncome) } ?: "۰ ریال")
        DetailLine("نرخ عادی ساعتی", payroll?.let { PayrollCalculator.formatRial(it.normalHourlyRate) } ?: "۰ ریال")
        DetailLine("نرخ اضافه‌کاری ساعتی", payroll?.let { PayrollCalculator.formatRial(it.overtimeHourlyRate) } ?: "۰ ریال")
      }
      DashboardCardId.TODAY_WORKED -> {
        val m = data.todayMetrics
        DetailLine("ورود", data.todayRecord?.checkInMinute?.let { PersianDigits.formatTimeOfDay(it) } ?: "ثبت‌نشده")
        DetailLine("خروج", data.todayRecord?.checkOutMinute?.let { PersianDigits.formatTimeOfDay(it) } ?: "ثبت‌نشده")
        DetailLine("کارکرد خالص", "${PersianDigits.formatMinutesAsHoursMinutes(m?.netWorkedMinutes ?: 0)} ساعت")
        DetailLine("تأخیر", "${PersianDigits.formatInt(m?.lateMinutes ?: 0)} دقیقه")
      }
      DashboardCardId.OVERTIME_HOURS -> {
        DetailLine("اضافه‌کاری امروز", "${PersianDigits.formatMinutesAsHoursMinutes(data.todayMetrics?.overtimeMinutes ?: 0)} ساعت")
        DetailLine("مجموع اضافه‌کاری ماه", "${PersianDigits.formatMinutesAsHoursMinutes(data.monthSummary.totalOvertimeMinutes)} ساعت")
        DetailLine("مبلغ اضافه‌کاری ماه", payroll?.let { PayrollCalculator.formatRial(it.effectiveOvertimePay) } ?: "۰ ریال")
      }
      DashboardCardId.ESTIMATED_MONTHLY_INCOME,
      DashboardCardId.MONTHLY_FINANCIAL_SUMMARY -> {
        DetailLine("حقوق پایه", payroll?.let { PayrollCalculator.formatRial(it.baseSalary) } ?: "۰ ریال")
        DetailLine("مجموع مزایا و اضافه‌کاری", payroll?.let { PayrollCalculator.formatRial(it.grossPay) } ?: "۰ ریال")
        DetailLine("مجموع کسورات", payroll?.let { PayrollCalculator.formatRial(it.totalDeductions) } ?: "۰ ریال")
        DetailLine("خالص دریافتی", payroll?.let { PayrollCalculator.formatRial(it.netPay) } ?: "۰ ریال")
        DetailLine("میانگین روزانه", payroll?.let { PayrollCalculator.formatRial(it.averageDailyIncome) } ?: "۰ ریال")
      }
      DashboardCardId.WORKING_DAYS,
      DashboardCardId.ATTENDANCE_STATUS -> {
        DetailLine("روزهای حضور ثبت‌شده", "${PersianDigits.formatInt(data.monthSummary.presentDays)} روز")
        DetailLine("روزهای غیبت", "${PersianDigits.formatInt(data.monthSummary.absentDays)} روز")
        DetailLine("روزهای تعطیل", "${PersianDigits.formatInt(data.monthSummary.holidayDays)} روز")
        DetailLine("مجموع تأخیر ماه", "${PersianDigits.formatInt(data.monthSummary.totalLateMinutes)} دقیقه")
      }
      DashboardCardId.REGISTERED_LEAVES -> {
        DetailLine("مرخصی استحقاقی روزانه", "${PersianDigits.convert(String.format("%.1f", data.monthSummary.dailyEntitledDays))} روز")
        DetailLine("مرخصی ساعتی", "${PersianDigits.convert(String.format("%.1f", data.monthSummary.hourlyLeaveHours))} ساعت")
        DetailLine("مرخصی استعلاجی", "${PersianDigits.convert(String.format("%.1f", data.monthSummary.sickLeaveDays))} روز")
        DetailLine("مرخصی بدون حقوق", "${PersianDigits.convert(String.format("%.1f", data.monthSummary.unpaidLeaveDays))} روز")
      }
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      Button(
        onClick = { onNavigate(targetDest) },
        modifier = Modifier.weight(1f).height(48.dp),
      ) {
        Text("باز کردن ${targetDest.labelFa}")
      }
      OutlinedButton(onClick = onClose, modifier = Modifier.height(48.dp)) { Text("بستن") }
    }
    Spacer(modifier = Modifier.height(12.dp))
  }
}

@Composable
private fun DetailLine(label: String, value: String) {
  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
    Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text(value, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
  }
}

@Composable
private fun DashboardCustomizerSheet(
  order: List<DashboardCardId>,
  hidden: Set<DashboardCardId>,
  onSave: (List<DashboardCardId>, Set<DashboardCardId>) -> Unit,
  onDismiss: () -> Unit,
) {
  var workingOrder by remember { mutableStateOf(order) }
  var workingHidden by remember { mutableStateOf(hidden) }

  Column(
    modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text("شخصی‌سازی کارت‌های داشبورد", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
      TextButton(
        onClick = {
          workingOrder = DashboardCardId.defaultOrder
          workingHidden = emptySet()
        }
      ) {
        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text("پیش‌فرض")
      }
    }

    workingOrder.forEachIndexed { idx, cardId ->
      val visible = cardId !in workingHidden
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Switch(
              checked = visible,
              onCheckedChange = { checked ->
                workingHidden = if (checked) workingHidden - cardId else workingHidden + cardId
              },
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(cardId.titleFa, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
          }

          Row {
            IconButton(
              enabled = idx > 0,
              onClick = {
                if (idx > 0) {
                  val mutable = workingOrder.toMutableList()
                  val item = mutable.removeAt(idx)
                  mutable.add(idx - 1, item)
                  workingOrder = mutable
                }
              },
            ) {
              Icon(Icons.Rounded.ArrowUpward, contentDescription = "بالا")
            }
            IconButton(
              enabled = idx < workingOrder.lastIndex,
              onClick = {
                if (idx < workingOrder.lastIndex) {
                  val mutable = workingOrder.toMutableList()
                  val item = mutable.removeAt(idx)
                  mutable.add(idx + 1, item)
                  workingOrder = mutable
                }
              },
            ) {
              Icon(Icons.Rounded.ArrowDownward, contentDescription = "پایین")
            }
          }
        }
      }
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      Button(
        onClick = { onSave(workingOrder, workingHidden) },
        modifier = Modifier.weight(1f).height(48.dp).testTag("save_dashboard_customizer"),
      ) {
        Text("ذخیره چیدمان")
      }
      OutlinedButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) { Text("انصراف") }
    }
    Spacer(modifier = Modifier.height(14.dp))
  }
}
