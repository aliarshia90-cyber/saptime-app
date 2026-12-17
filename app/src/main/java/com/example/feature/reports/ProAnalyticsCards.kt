package com.example.feature.reports

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.calendar.PersianDigits
import com.example.core.designsystem.SabttimeThemeSpec
import com.example.core.payroll.PayrollCalculator
import com.example.ui.components.SabttimeThemedCard
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import kotlin.math.roundToInt

@Composable
fun ProMultiMonthComparisonCard(
  uiState: ReportsUiState,
  isProUnlocked: Boolean,
  theme: SabttimeThemeSpec,
  onSelectMonths: (String, String) -> Unit,
  onOpenProUpgrade: () -> Unit,
) {
  SabttimeThemedCard(
    theme = theme,
    headerBandTitle = "مقایسه هوشمند چندماهه (PRO)",
  ) {
    SectionHeader(
      title = "مقایسه هوشمند چندماهه",
      isProUnlocked = isProUnlocked,
      icon = Icons.Rounded.CompareArrows,
    )

    if (!isProUnlocked) {
      ProFeatureLockedNotice(
        description =
          "مقایسه عملکرد، اضافه‌کاری و رشد خالص دریافتی بین ماه‌های مختلف شمسی در نسخه PRO باز می‌شود.",
        onOpenProUpgrade = onOpenProUpgrade,
        testTag = "pro_unlock_compare_button",
      )
      return@SabttimeThemedCard
    }

    val months = uiState.monthSnapshots
    if (months.size < 2) {
      Text(
        text = "برای مقایسه هوشمند حداقل ۲ ماه شمسی با داده ثبت‌شده یا تنظیم حقوق نیاز است.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      return@SabttimeThemedCard
    }

    Text(
      text = "ماه مبنا (اول):",
      style = MaterialTheme.typography.labelMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      months.forEach { snap ->
        FilterChip(
          selected = snap.monthKey == uiState.compareMonthAKey,
          onClick = { onSelectMonths(snap.monthKey, uiState.compareMonthBKey) },
          label = { Text(snap.titleFa) },
        )
      }
    }

    Text(
      text = "ماه هدف (دوم):",
      style = MaterialTheme.typography.labelMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      months.forEach { snap ->
        FilterChip(
          selected = snap.monthKey == uiState.compareMonthBKey,
          onClick = { onSelectMonths(uiState.compareMonthAKey, snap.monthKey) },
          label = { Text(snap.titleFa) },
        )
      }
    }

    val a = months.firstOrNull { it.monthKey == uiState.compareMonthAKey }
    val b = months.firstOrNull { it.monthKey == uiState.compareMonthBKey }
    if (a != null && b != null) {
      val workDiffMin = b.summary.totalWorkedMinutes - a.summary.totalWorkedMinutes
      val otDiffMin = b.summary.totalOvertimeMinutes - a.summary.totalOvertimeMinutes
      val lateDiffMin = b.summary.totalLateMinutes - a.summary.totalLateMinutes
      val netDiff = b.payroll.netPay.subtract(a.payroll.netPay)

      HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
      ComparisonMetricRow(
        label = "کارکرد کل",
        valA = "${PersianDigits.formatMinutesAsHoursMinutes(a.summary.totalWorkedMinutes)} س",
        valB = "${PersianDigits.formatMinutesAsHoursMinutes(b.summary.totalWorkedMinutes)} س",
        deltaText = formatSignedMinutes(workDiffMin),
        isPositiveGood = workDiffMin >= 0,
      )
      ComparisonMetricRow(
        label = "اضافه‌کاری",
        valA = "${PersianDigits.formatMinutesAsHoursMinutes(a.summary.totalOvertimeMinutes)} س",
        valB = "${PersianDigits.formatMinutesAsHoursMinutes(b.summary.totalOvertimeMinutes)} س",
        deltaText = formatSignedMinutes(otDiffMin),
        isPositiveGood = otDiffMin >= 0,
      )
      ComparisonMetricRow(
        label = "تأخیر ورود",
        valA = "${PersianDigits.formatInt(a.summary.totalLateMinutes)} د",
        valB = "${PersianDigits.formatInt(b.summary.totalLateMinutes)} د",
        deltaText = formatSignedMinutes(lateDiffMin),
        isPositiveGood = lateDiffMin <= 0,
      )
      ComparisonMetricRow(
        label = "خالص دریافتی",
        valA = PayrollCalculator.formatRial(a.payroll.netPay),
        valB = PayrollCalculator.formatRial(b.payroll.netPay),
        deltaText =
          (if (netDiff >= BigDecimal.ZERO) "+" else "") + PayrollCalculator.formatRial(netDiff),
        isPositiveGood = netDiff >= BigDecimal.ZERO,
      )
    }
  }
}

@Composable
fun ProWhatIfSimulatorCard(
  uiState: ReportsUiState,
  isProUnlocked: Boolean,
  theme: SabttimeThemeSpec,
  onUpdateSimulator: ((SalarySimulatorInput) -> SalarySimulatorInput) -> Unit,
  onOpenProUpgrade: () -> Unit,
) {
  SabttimeThemedCard(
    theme = theme,
    headerBandTitle = "شبیه‌ساز سناریوی حقوق (PRO)",
  ) {
    SectionHeader(
      title = "شبیه‌ساز سناریوهای حقوق و اضافه‌کاری",
      isProUnlocked = isProUnlocked,
      icon = Icons.Rounded.Calculate,
    )

    if (!isProUnlocked) {
      ProFeatureLockedNotice(
        description =
          "محاسبه «اگر حقوق یا اضافه‌کاری تغییر کند، دریافتی خالص چقدر می‌شود؟» بدون دست‌زدن به داده‌های واقعی.",
        onOpenProUpgrade = onOpenProUpgrade,
        testTag = "pro_unlock_simulator_button",
      )
      return@SabttimeThemedCard
    }

    val sim = uiState.simulatorInput
    val mc = MathContext.DECIMAL128
    val curBase = PayrollCalculator.parseDecimal(uiState.activeMonthConfig.baseSalaryRial)
    val raiseFactor =
      BigDecimal.ONE.add(BigDecimal(sim.baseSalaryRaisePercent).divide(BigDecimal("100"), mc))
    val simulatedBase = curBase.multiply(raiseFactor, mc)
    val stdHours = BigDecimal(sim.standardMonthlyHours.coerceAtLeast(100))
    val multiplier = BigDecimal(sim.overtimeMultiplierTenths).divide(BigDecimal("10"), mc)
    val hourlyNormal = simulatedBase.divide(stdHours, mc)
    val hourlyOvertime = hourlyNormal.multiply(multiplier, mc)
    val simulatedOvertimePay = hourlyOvertime.multiply(BigDecimal(sim.extraOvertimeHours), mc)
    val simulatedBonus = BigDecimal(sim.extraBonusMillionRial).multiply(BigDecimal("1000000"), mc)

    val actualPayroll = uiState.currentMonthPayroll
    val existingOtherBenefits =
      actualPayroll?.let { it.totalBenefits.subtract(it.effectiveOvertimePay).max(BigDecimal.ZERO) }
        ?: BigDecimal.ZERO
    val simulatedGross =
      simulatedBase.add(simulatedOvertimePay).add(existingOtherBenefits).add(simulatedBonus)

    val simCfg =
      uiState.activeMonthConfig.copy(
        baseSalaryRial = simulatedBase.setScale(0, RoundingMode.HALF_UP).toPlainString(),
      )
    val ssPercent =
      if (simCfg.socialSecurityIsPercent) {
        PayrollCalculator.parseDecimal(simCfg.socialSecurityValue)
          .divide(BigDecimal("100"), mc)
          .let { simulatedBase.multiply(it, mc) }
      } else {
        PayrollCalculator.parseDecimal(simCfg.socialSecurityValue)
      }
    val simulatedNet =
      simulatedGross
        .subtract(ssPercent)
        .subtract(
          actualPayroll?.let { it.totalDeductions.subtract(it.socialSecurityDeduction).max(BigDecimal.ZERO) }
            ?: BigDecimal.ZERO
        )
        .max(BigDecimal.ZERO)
        .setScale(0, RoundingMode.HALF_UP)

    val actualNet = actualPayroll?.netPay ?: BigDecimal.ZERO
    val deltaNet = simulatedNet.subtract(actualNet)

    Text(
      text = "تغییر حقوق پایه: ${if (sim.baseSalaryRaisePercent >= 0) "+" else ""}${PersianDigits.formatInt(sim.baseSalaryRaisePercent)}٪",
      style = MaterialTheme.typography.labelLarge,
    )
    Slider(
      value = sim.baseSalaryRaisePercent.toFloat(),
      onValueChange = { v -> onUpdateSimulator { it.copy(baseSalaryRaisePercent = v.roundToInt()) } },
      valueRange = -20f..100f,
      modifier = Modifier.testTag("sim_raise_slider"),
    )

    Text(
      text = "ساعات اضافه‌کاری فرضی ماه: ${PersianDigits.formatInt(sim.extraOvertimeHours)} ساعت",
      style = MaterialTheme.typography.labelLarge,
    )
    Slider(
      value = sim.extraOvertimeHours.toFloat(),
      onValueChange = { v -> onUpdateSimulator { it.copy(extraOvertimeHours = v.roundToInt()) } },
      valueRange = 0f..120f,
      modifier = Modifier.testTag("sim_overtime_slider"),
    )

    Text(
      text = "ضریب اضافه‌کاری: ${PersianDigits.convert(String.format("%.1f", sim.overtimeMultiplierTenths / 10.0))} برابر • موظف: ${PersianDigits.formatInt(sim.standardMonthlyHours)} ساعت",
      style = MaterialTheme.typography.labelLarge,
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      FilterChip(
        selected = sim.overtimeMultiplierTenths == 14,
        onClick = { onUpdateSimulator { it.copy(overtimeMultiplierTenths = 14) } },
        label = { Text("ضریب ۱.۴") },
      )
      FilterChip(
        selected = sim.overtimeMultiplierTenths == 18,
        onClick = { onUpdateSimulator { it.copy(overtimeMultiplierTenths = 18) } },
        label = { Text("ضریب ۱.۸") },
      )
      FilterChip(
        selected = sim.standardMonthlyHours == 192,
        onClick = { onUpdateSimulator { it.copy(standardMonthlyHours = if (it.standardMonthlyHours == 192) 220 else 192) } },
        label = { Text("موظف ۱۹۲/۲۲۰") },
      )
    }

    Text(
      text = "پاداش/مأموریت فرضی: ${PersianDigits.formatInt(sim.extraBonusMillionRial)} میلیون ریال",
      style = MaterialTheme.typography.labelLarge,
    )
    Slider(
      value = sim.extraBonusMillionRial.toFloat(),
      onValueChange = { v -> onUpdateSimulator { it.copy(extraBonusMillionRial = v.roundToInt()) } },
      valueRange = 0f..100f,
    )

    Surface(
      shape = RoundedCornerShape((theme.cornerRadiusDp * 0.65f).dp),
      color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.52f),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        SimLine("نرخ ساعتی اضافه‌کاری در سناریو", PayrollCalculator.formatRial(hourlyOvertime))
        SimLine("درآمد اضافه‌کاری سناریو", PayrollCalculator.formatRial(simulatedOvertimePay))
        SimLine("خالص دریافتی تخمینی سناریو", PayrollCalculator.formatRial(simulatedNet), highlight = true)
        SimLine(
          "اختلاف با خالص فعلی ماه",
          (if (deltaNet >= BigDecimal.ZERO) "+" else "") + PayrollCalculator.formatRial(deltaNet),
        )
      }
    }
  }
}

@Composable
fun ProExtraAnalyticsCard(
  metrics: ProAnalyticsMetrics,
  isProUnlocked: Boolean,
  theme: SabttimeThemeSpec,
  onOpenProUpgrade: () -> Unit,
) {
  SabttimeThemedCard(
    theme = theme,
    headerBandTitle = "شاخص‌های پیشرفته انضباط و راندمان (PRO)",
  ) {
    SectionHeader(
      title = "ابزارهای تحلیلی بیشتر",
      isProUnlocked = isProUnlocked,
      icon = Icons.Rounded.AutoGraph,
    )
    if (!isProUnlocked) {
      ProFeatureLockedNotice(
        description =
          "تحلیل نرخ انضباط ورود، میانگین ساعت ورود و خروج، سهم اضافه‌کاری و ارزش واقعی هر ساعت کار در نسخه PRO.",
        onOpenProUpgrade = onOpenProUpgrade,
        testTag = "pro_unlock_analytics_button",
      )
      return@SabttimeThemedCard
    }

    SimLine("نرخ انضباط و حضور به‌موقع", "${PersianDigits.convert(String.format("%.1f", metrics.punctualityPercent))}٪")
    SimLine("میانگین ساعت ورود واقعی", metrics.avgCheckInText)
    SimLine("میانگین ساعت خروج واقعی", metrics.avgCheckOutText)
    SimLine("سهم اضافه‌کاری از کل کارکرد", "${PersianDigits.convert(String.format("%.1f", metrics.overtimeRatioPercent))}٪")
    SimLine("ارزش خالص هر ساعت کارکرد واقعی", PayrollCalculator.formatRial(metrics.effectiveHourlyNetPay), highlight = true)
  }
}

@Composable
private fun SectionHeader(
  title: String,
  isProUnlocked: Boolean,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
      Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    }
    Surface(
      shape = RoundedCornerShape(50),
      color =
        if (isProUnlocked) MaterialTheme.colorScheme.primaryContainer
        else MaterialTheme.colorScheme.secondaryContainer,
    ) {
      Text(
        text = if (isProUnlocked) "PRO باز" else "PRO",
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
      )
    }
  }
}

@Composable
private fun ProFeatureLockedNotice(
  description: String,
  onOpenProUpgrade: () -> Unit,
  testTag: String,
) {
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Text(
      text = description,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    OutlinedButton(
      onClick = onOpenProUpgrade,
      modifier = Modifier.fillMaxWidth().height(48.dp).testTag(testTag),
    ) {
      Icon(Icons.Rounded.Lock, contentDescription = null)
      Spacer(modifier = Modifier.padding(horizontal = 4.dp))
      Text("مشاهده و ارتقا به نسخه PRO")
    }
  }
}

@Composable
private fun ComparisonMetricRow(
  label: String,
  valA: String,
  valB: String,
  deltaText: String,
  isPositiveGood: Boolean,
) {
  Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
      Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
      Text(
        text = "تغییر: $deltaText",
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = if (isPositiveGood) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
      )
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
      Text("مبنا: $valA", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      Text("هدف: $valB", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
  }
}

@Composable
private fun SimLine(label: String, value: String, highlight: Boolean = false) {
  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
    Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text(
      text = value,
      style = MaterialTheme.typography.labelLarge,
      fontWeight = FontWeight.Bold,
      color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
    )
  }
}

private fun formatSignedMinutes(diffMin: Int): String {
  val sign = if (diffMin >= 0) "+" else "-"
  val abs = kotlin.math.abs(diffMin)
  return "$sign${PersianDigits.formatMinutesAsHoursMinutes(abs)}"
}
