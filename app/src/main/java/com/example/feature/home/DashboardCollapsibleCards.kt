package com.example.feature.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Summarize
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.calendar.JalaliCalendar
import com.example.core.calendar.PersianDigits
import com.example.core.designsystem.SabttimeThemeSpec
import com.example.core.designsystem.ThemeIconStyle
import com.example.core.payroll.PayrollCalculator
import com.example.core.preferences.DashboardCardId
import com.example.data.local.entity.PrayerSettingsEntity
import com.example.ui.SabttimeUiState
import com.example.ui.components.SabttimeThemedCard
import com.example.ui.components.SabttimeThemedIconBadge
import com.example.ui.components.resolveThemeIconShape
import com.example.ui.navigation.SabttimeDestination
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Mosque
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Summarize
import androidx.compose.material.icons.sharp.AccountBalanceWallet
import androidx.compose.material.icons.sharp.Badge
import androidx.compose.material.icons.sharp.CalendarMonth
import androidx.compose.material.icons.sharp.Mosque
import androidx.compose.material.icons.sharp.Payments
import androidx.compose.material.icons.sharp.Schedule
import androidx.compose.material.icons.sharp.Summarize

@Composable
fun DashboardProPurchaseBanner(
  uiState: SabttimeUiState,
  theme: SabttimeThemeSpec,
  onOpenProUpgrade: () -> Unit,
) {
  val shape = RoundedCornerShape(theme.cornerRadiusDp.dp)
  val border =
    if (uiState.isProUnlocked) BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
    else BorderStroke(1.2.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.75f))

  Surface(
    onClick = onOpenProUpgrade,
    shape = shape,
    border = border,
    color = Color.Transparent,
    modifier = Modifier.fillMaxWidth().testTag("dashboard_pro_upgrade_card"),
  ) {
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .background(
            Brush.linearGradient(
              colors =
                if (uiState.isProUnlocked) {
                  listOf(
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f),
                    MaterialTheme.colorScheme.surface,
                  )
                } else {
                  listOf(
                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.92f),
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                  )
                }
            )
          )
          .padding(14.dp)
    ) {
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
          Surface(
            shape = resolveThemeIconShape(theme.iconStyle),
            color =
              if (uiState.isProUnlocked) MaterialTheme.colorScheme.primary
              else MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(40.dp),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = if (uiState.isProUnlocked) Icons.Rounded.CheckCircle else Icons.Rounded.WorkspacePremium,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(22.dp),
              )
            }
          }
          Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text =
                if (uiState.isProUnlocked) "نسخه حرفه‌ای (PRO) فعال است"
                else "ارتقا به نسخه حرفه‌ای ثبتایم (مایکت)",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text =
                if (uiState.isProUnlocked)
                  "دسترسی کامل به ۶ تم پولی، ۵ فونت ویژه، خروجی PDF/Excel، صدای دلخواه و ابزار تحلیلی"
                else
                  "باز کردن ۶ تم تغییر چیدمان، ۵ فونت فارسی، نمودارهای ۳بعدی، خروجی PDF/اکسل و انتخاب صدای دلخواه",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Surface(
          shape = RoundedCornerShape(50),
          color =
            if (uiState.isProUnlocked) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.secondary,
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            if (!uiState.isProUnlocked) {
              Icon(Icons.Rounded.Lock, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
            }
            Text(
              text = if (uiState.isProUnlocked) "امکانات PRO" else "خرید PRO",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = Color.White,
            )
          }
        }
      }
    }
  }
}

@Composable
fun CollapsibleDashboardCard(
  cardId: DashboardCardId,
  data: HomeDashboardData,
  theme: SabttimeThemeSpec,
  isExpanded: Boolean,
  onToggleExpand: () -> Unit,
  onQuickAttendance: (QuickAttendanceAction) -> Unit,
  onQuickPrayerToggle: ((PrayerSettingsEntity) -> PrayerSettingsEntity) -> Unit,
  onNavigate: (SabttimeDestination) -> Unit,
  modifier: Modifier = Modifier,
) {
  val meta = resolveCardSummaryMeta(cardId, data)
  val arrowRotation by animateFloatAsState(targetValue = if (isExpanded) 180f else 0f, label = "arrow")

  SabttimeThemedCard(
    theme = theme,
    headerBandTitle = cardId.titleFa,
    modifier = modifier.testTag("dashboard_card_${cardId.id}"),
  ) {
    // Collapsed clean header row with small arrow
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .clip(RoundedCornerShape(10.dp))
          .clickable(onClick = onToggleExpand),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        modifier = Modifier.weight(1f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        SabttimeThemedIconBadge(
          icon = meta.icon,
          contentDescription = cardId.titleFa,
          theme = theme,
          tint = meta.tint,
          badgeSize = 38.dp,
          iconSize = 20.dp,
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = cardId.titleFa,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = meta.compactValue,
            style = MaterialTheme.typography.labelLarge,
            color = meta.tint,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      IconButton(
        onClick = onToggleExpand,
        modifier = Modifier.testTag("dashboard_expand_${cardId.id}"),
      ) {
        Icon(
          imageVector = Icons.Rounded.KeyboardArrowDown,
          contentDescription = if (isExpanded) "بستن جزئیات ${cardId.titleFa}" else "باز کردن جزئیات ${cardId.titleFa}",
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(22.dp).rotate(arrowRotation),
        )
      }
    }

    // Expanded details & quick settings for this exact section
    AnimatedVisibility(
      visible = isExpanded,
      enter = expandVertically() + fadeIn(),
      exit = shrinkVertically() + fadeOut(),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

        when (cardId) {
          DashboardCardId.QUICK_WORKLOG -> {
            val rec = data.todayRecord
            val metrics = data.todayMetrics
            DetailLine(
              "ورود / خروج امروز",
              "${rec?.checkInMinute?.let(PersianDigits::formatTimeOfDay) ?: "—"} تا ${rec?.checkOutMinute?.let(PersianDigits::formatTimeOfDay) ?: "—"}",
            )
            DetailLine(
              "کارکرد خالص امروز",
              "${PersianDigits.formatMinutesAsHoursMinutes(metrics?.netWorkedMinutes ?: 0)} ساعت (استراحت ${PersianDigits.formatInt(metrics?.breakMinutes ?: 0)} د)",
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Button(
                onClick = { onQuickAttendance(QuickAttendanceAction.CHECK_IN_NOW) },
                modifier = Modifier.weight(1f).height(48.dp).testTag("dash_quick_checkin"),
              ) {
                Icon(Icons.Rounded.Login, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("ورود الان")
              }
              Button(
                onClick = { onQuickAttendance(QuickAttendanceAction.CHECK_OUT_NOW) },
                modifier = Modifier.weight(1f).height(48.dp).testTag("dash_quick_checkout"),
              ) {
                Icon(Icons.Rounded.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("خروج الان")
              }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              val onBreak = rec?.breakStartMinute != null && rec.breakEndMinute == null
              OutlinedButton(
                onClick = { onQuickAttendance(QuickAttendanceAction.TOGGLE_BREAK_NOW) },
                modifier = Modifier.weight(1f).height(48.dp).testTag("dash_quick_break"),
              ) {
                Text(if (onBreak) "پایان استراحت" else "شروع استراحت")
              }
              OutlinedButton(
                onClick = { onNavigate(SabttimeDestination.WORKLOG) },
                modifier = Modifier.weight(1f).height(48.dp),
              ) {
                Text("صفحه کارکرد")
              }
            }
          }

          DashboardCardId.QUICK_CALENDAR -> {
            val (gy, gm, gd) =
              JalaliCalendar.jalaliToGregorian(data.today.year, data.today.month, data.today.day)
            DetailLine("تاریخ شمسی کامل", data.today.formattedLong)
            DetailLine(
              "تاریخ میلادی",
              PersianDigits.convert(String.format("%04d/%02d/%02d", gy, gm, gd)),
            )
            if (data.todayHolidays.isNotEmpty()) {
              DetailLine("مناسبت روز", data.todayHolidays.joinToString(" • ") { it.title })
            }
            DetailLine("رویدادهای شخصی امروز", "${PersianDigits.formatInt(data.todayEvents.size)} مورد")
            OutlinedButton(
              onClick = { onNavigate(SabttimeDestination.CALENDAR) },
              modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
              Text("باز کردن تقویم و ثبت رویداد")
            }
          }

          DashboardCardId.QUICK_PRAYER -> {
            val pt = data.todayPrayerTimes
            val ps = data.prayerSettings
            DetailLine("افق شهر فعال", pt.cityNameFa)
            DetailLine("اذان صبح", PersianDigits.formatTimeOfDay(pt.fajrMinutes))
            DetailLine("طلوع آفتاب", PersianDigits.formatTimeOfDay(pt.sunriseMinutes))
            DetailLine("اذان ظهر", PersianDigits.formatTimeOfDay(pt.dhuhrMinutes))
            DetailLine("اذان مغرب", PersianDigits.formatTimeOfDay(pt.maghribMinutes))

            QuickPrayerSwitchRow("اعلان اذان صبح", ps.notifyFajr) { checked ->
              onQuickPrayerToggle { it.copy(notifyFajr = checked) }
            }
            QuickPrayerSwitchRow("اعلان اذان ظهر", ps.notifyDhuhr) { checked ->
              onQuickPrayerToggle { it.copy(notifyDhuhr = checked) }
            }
            QuickPrayerSwitchRow("اعلان اذان مغرب", ps.notifyMaghrib) { checked ->
              onQuickPrayerToggle { it.copy(notifyMaghrib = checked) }
            }
            QuickPrayerSwitchRow(
              "بیدارباش (${PersianDigits.formatTimeOfDay(ps.wakeupHour * 60 + ps.wakeupMinute)})",
              ps.wakeupEnabled,
            ) { checked ->
              onQuickPrayerToggle { it.copy(wakeupEnabled = checked) }
            }
            OutlinedButton(
              onClick = { onNavigate(SabttimeDestination.CALENDAR) },
              modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
              Text("تنظیم شهر و اوقات شرعی")
            }
          }

          DashboardCardId.DAILY_REPORT -> {
            val m = data.todayMetrics
            DetailLine("کارکرد خالص امروز", "${PersianDigits.formatMinutesAsHoursMinutes(m?.netWorkedMinutes ?: 0)} ساعت")
            DetailLine("ساعات عادی / اضافه‌کاری", "${PersianDigits.formatMinutesAsHoursMinutes(m?.regularMinutes ?: 0)} / ${PersianDigits.formatMinutesAsHoursMinutes(m?.overtimeMinutes ?: 0)}")
            DetailLine("تأخیر ورود / تعجیل خروج", "${PersianDigits.formatInt(m?.lateMinutes ?: 0)} د / ${PersianDigits.formatInt(m?.earlyDepartureMinutes ?: 0)} د")
            DetailLine("درآمد محاسبه‌شده امروز", PayrollCalculator.formatRial(data.payroll?.todayDailyIncome ?: java.math.BigDecimal.ZERO))
            OutlinedButton(
              onClick = { onNavigate(SabttimeDestination.REPORTS) },
              modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
              Text("گزارش کامل و نمودارها")
            }
          }

          DashboardCardId.TODAY_WORKED_INCOME -> {
            val p = data.payroll
            DetailLine("درآمد امروز", PayrollCalculator.formatRial(p?.todayDailyIncome ?: java.math.BigDecimal.ZERO))
            DetailLine("درآمد هفته جاری", PayrollCalculator.formatRial(p?.weeklyIncome ?: java.math.BigDecimal.ZERO))
            DetailLine("نرخ عادی ساعتی", PayrollCalculator.formatRial(p?.normalHourlyRate ?: java.math.BigDecimal.ZERO))
            DetailLine("نرخ اضافه‌کاری ساعتی", PayrollCalculator.formatRial(p?.overtimeHourlyRate ?: java.math.BigDecimal.ZERO))
            OutlinedButton(
              onClick = { onNavigate(SabttimeDestination.SALARY) },
              modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
              Text("ویرایش نرخ و حقوق")
            }
          }

          DashboardCardId.MONTHLY_SALARY_SUMMARY -> {
            val p = data.payroll
            DetailLine("حقوق پایه", PayrollCalculator.formatRial(p?.baseSalary ?: java.math.BigDecimal.ZERO))
            DetailLine("حقوق ناخالص + مزایا", PayrollCalculator.formatRial(p?.grossPay ?: java.math.BigDecimal.ZERO))
            DetailLine("مجموع کسورات", PayrollCalculator.formatRial(p?.totalDeductions ?: java.math.BigDecimal.ZERO))
            DetailLine("خالص دریافتی تخمینی", PayrollCalculator.formatRial(p?.netPay ?: java.math.BigDecimal.ZERO))
            OutlinedButton(
              onClick = { onNavigate(SabttimeDestination.SALARY) },
              modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
              Text("مشاهده و خروجی فیش حقوقی")
            }
          }

          DashboardCardId.ATTENDANCE_AND_LEAVES -> {
            val s = data.monthSummary
            DetailLine("روزهای حضور / غیبت / تعطیل", "${PersianDigits.formatInt(s.presentDays)} / ${PersianDigits.formatInt(s.absentDays)} / ${PersianDigits.formatInt(s.holidayDays)}")
            DetailLine("مجموع اضافه‌کاری ماه", "${PersianDigits.formatMinutesAsHoursMinutes(s.totalOvertimeMinutes)} ساعت")
            DetailLine("کل مرخصی‌های ثبت‌شده", "${PersianDigits.convert(String.format("%.2f", s.leaveDaysCount))} روز")
            DetailLine("مرخصی ساعتی / استعلاجی", "${PersianDigits.convert(String.format("%.1f", s.hourlyLeaveHours))} س / ${PersianDigits.convert(String.format("%.1f", s.sickLeaveDays))} ر")
            OutlinedButton(
              onClick = { onNavigate(SabttimeDestination.WORKLOG) },
              modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
              Text("مدیریت مرخصی و حضور و غیاب")
            }
          }
        }
      }
    }
  }
}

private data class CardSummaryMeta(
  val compactValue: String,
  val icon: ImageVector,
  val tint: Color,
)

@Composable
private fun resolveCardSummaryMeta(cardId: DashboardCardId, data: HomeDashboardData): CardSummaryMeta {
  val cs = MaterialTheme.colorScheme
  val iconStyle = com.example.core.designsystem.LocalSabttimeTheme.current.iconStyle
  fun pickIcon(
    rounded: ImageVector,
    outlined: ImageVector,
    sharp: ImageVector,
  ): ImageVector =
    when (iconStyle) {
      ThemeIconStyle.LEDGER_OUTLINED_SQUARE,
      ThemeIconStyle.HEADER_TAG_SHARP -> outlined
      ThemeIconStyle.SIDE_BAR_PILL,
      ThemeIconStyle.INDUSTRIAL_SHARP_GRID -> sharp
      else -> rounded
    }

  return when (cardId) {
    DashboardCardId.QUICK_WORKLOG -> {
      val rec = data.todayRecord
      val label =
        when {
          rec?.checkInMinute != null && rec.checkOutMinute != null ->
            "${PersianDigits.formatMinutesAsHoursMinutes(data.todayMetrics?.netWorkedMinutes ?: 0)} ساعت کار"
          rec?.checkInMinute != null ->
            "ورود ${PersianDigits.formatTimeOfDay(rec.checkInMinute)} (در حال کار)"
          else -> data.todayStatus?.titleFa ?: "آماده ثبت ورود"
        }
      CardSummaryMeta(label, pickIcon(Icons.Rounded.Schedule, Icons.Outlined.Schedule, Icons.Sharp.Schedule), cs.primary)
    }
    DashboardCardId.QUICK_CALENDAR ->
      CardSummaryMeta(
        "${PersianDigits.formatInt(data.today.day)} ${data.today.monthName} ${PersianDigits.formatInt(data.today.year)}",
        pickIcon(Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth, Icons.Sharp.CalendarMonth),
        cs.secondary,
      )
    DashboardCardId.QUICK_PRAYER -> {
      val pt = data.todayPrayerTimes
      CardSummaryMeta(
        "${pt.cityNameFa} • مغرب ${PersianDigits.formatTimeOfDay(pt.maghribMinutes)}",
        pickIcon(Icons.Rounded.Mosque, Icons.Outlined.Mosque, Icons.Sharp.Mosque),
        cs.tertiary,
      )
    }
    DashboardCardId.DAILY_REPORT ->
      CardSummaryMeta(
        "${PersianDigits.formatMinutesAsHoursMinutes(data.todayMetrics?.netWorkedMinutes ?: 0)} س • ${PayrollCalculator.formatRial(data.payroll?.todayDailyIncome ?: java.math.BigDecimal.ZERO)}",
        pickIcon(Icons.Rounded.Summarize, Icons.Outlined.Summarize, Icons.Sharp.Summarize),
        cs.primary,
      )
    DashboardCardId.TODAY_WORKED_INCOME ->
      CardSummaryMeta(
        PayrollCalculator.formatRial(data.payroll?.todayDailyIncome ?: java.math.BigDecimal.ZERO),
        pickIcon(Icons.Rounded.Payments, Icons.Outlined.Payments, Icons.Sharp.Payments),
        cs.secondary,
      )
    DashboardCardId.MONTHLY_SALARY_SUMMARY ->
      CardSummaryMeta(
        "خالص: ${PayrollCalculator.formatRial(data.payroll?.netPay ?: java.math.BigDecimal.ZERO)}",
        pickIcon(Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, Icons.Sharp.AccountBalanceWallet),
        cs.primary,
      )
    DashboardCardId.ATTENDANCE_AND_LEAVES ->
      CardSummaryMeta(
        "${PersianDigits.formatInt(data.monthSummary.presentDays)} روز کار • ${PersianDigits.convert(String.format("%.1f", data.monthSummary.leaveDaysCount))} مرخصی",
        pickIcon(Icons.Rounded.Badge, Icons.Outlined.Badge, Icons.Sharp.Badge),
        cs.tertiary,
      )
  }
}

@Composable
private fun QuickPrayerSwitchRow(
  label: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(label, style = MaterialTheme.typography.bodySmall)
    Switch(checked = checked, onCheckedChange = onCheckedChange)
  }
}

@Composable
private fun DetailLine(label: String, value: String) {
  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
    Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Spacer(modifier = Modifier.width(8.dp))
    Text(value, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
  }
}

@Composable
fun DashboardCustomizerSheet(
  order: List<DashboardCardId>,
  hidden: Set<DashboardCardId>,
  onSave: (List<DashboardCardId>, Set<DashboardCardId>) -> Unit,
  onDismiss: () -> Unit,
) {
  var localOrder by remember(order) { mutableStateOf(order) }
  var localHidden by remember(hidden) { mutableStateOf(hidden) }

  Column(
    modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Rounded.DashboardCustomize, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text("شخصی‌سازی کارت‌های داشبورد", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
      }
      TextButton(
        onClick = {
          localOrder = DashboardCardId.defaultOrder
          localHidden = emptySet()
        }
      ) {
        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text("پیش‌فرض")
      }
    }

    localOrder.forEachIndexed { idx, cardId ->
      val isVisible = cardId !in localHidden
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Switch(
              checked = isVisible,
              onCheckedChange = { checked ->
                localHidden = if (checked) localHidden - cardId else localHidden + cardId
              },
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "${PersianDigits.formatInt(idx + 1)}. ${cardId.titleFa}",
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = FontWeight.SemiBold,
            )
          }
          Row {
            IconButton(
              enabled = idx > 0,
              onClick = {
                if (idx > 0) {
                  val mutable = localOrder.toMutableList()
                  val item = mutable.removeAt(idx)
                  mutable.add(idx - 1, item)
                  localOrder = mutable
                }
              },
            ) {
              Icon(Icons.Rounded.ArrowUpward, contentDescription = "بالا")
            }
            IconButton(
              enabled = idx < localOrder.lastIndex,
              onClick = {
                if (idx < localOrder.lastIndex) {
                  val mutable = localOrder.toMutableList()
                  val item = mutable.removeAt(idx)
                  mutable.add(idx + 1, item)
                  localOrder = mutable
                }
              },
            ) {
              Icon(Icons.Rounded.ArrowDownward, contentDescription = "پایین")
            }
          }
        }
      }
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).height(48.dp)) {
        Text("انصراف")
      }
      Button(
        onClick = { onSave(localOrder, localHidden) },
        modifier = Modifier.weight(1f).height(48.dp).testTag("save_dashboard_customizer"),
      ) {
        Text("ذخیره چیدمان")
      }
    }
    Spacer(modifier = Modifier.height(12.dp))
  }
}
