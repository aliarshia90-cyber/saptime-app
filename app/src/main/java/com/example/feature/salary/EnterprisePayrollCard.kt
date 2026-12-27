package com.example.feature.salary

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.calendar.PersianDigits
import com.example.core.designsystem.LocalSabttimeTheme
import com.example.core.payroll.PayrollBreakdown
import com.example.core.payroll.PayrollCalculator
import com.example.core.payroll.PayrollPeriodEngine
import com.example.data.local.SabttimeDatabase
import com.example.data.local.entity.CompanyEntity
import com.example.data.local.entity.LaborLawRuleEntity
import com.example.data.local.entity.PayrollPeriodStatus
import com.example.data.local.entity.PayrollSnapshotEntity
import com.example.data.repository.SabttimeOfflineRepository
import com.example.ui.components.SabttimeThemedCard
import java.math.BigDecimal
import kotlinx.coroutines.launch

@Composable
fun EnterprisePayrollCard(
  year: Int,
  month: Int,
  monthKey: String,
  monthTitle: String,
  breakdown: PayrollBreakdown,
  onShowMessage: (String) -> Unit,
) {
  val context = LocalContext.current
  val theme = LocalSabttimeTheme.current
  val repo = remember(context) { SabttimeOfflineRepository(SabttimeDatabase.getInstance(context)) }
  val scope = rememberCoroutineScope()

  val companies by repo.allCompanies.collectAsStateWithLifecycle(initialValue = emptyList())
  val periods by repo.allPayrollPeriods.collectAsStateWithLifecycle(initialValue = emptyList())
  val snapshots by repo.allPayrollSnapshots.collectAsStateWithLifecycle(initialValue = emptyList())
  val rules by repo.allLaborLawRules.collectAsStateWithLifecycle(initialValue = emptyList())

  var showCompaniesDialog by remember { mutableStateOf(false) }
  var showPeriodDialog by remember { mutableStateOf(false) }
  var showRulesDialog by remember { mutableStateOf(false) }
  var showPayslipPreview by remember { mutableStateOf(false) }
  var selectedSnapshotPreview by remember { mutableStateOf<PayrollSnapshotEntity?>(null) }

  val isCurrentFinalized = snapshots.any { it.monthKey == monthKey && it.employeeId == null }

  if (showCompaniesDialog) {
    CompanyManagerDialog(
      companies = companies,
      onSave = { name, code, cutoff ->
        scope.launch {
          repo.saveCompany(CompanyEntity(name = name, economicCode = code, defaultCutoffDay = cutoff))
          repo.logAudit("COMPANY_SAVED", "ADMIN", "COMPANY", summary = "شرکت «$name» ذخیره شد")
          onShowMessage("شرکت «$name» ذخیره شد")
        }
      },
      onDelete = { id ->
        scope.launch { repo.deleteCompany(id) }
      },
      onDismiss = { showCompaniesDialog = false },
    )
  }

  if (showPeriodDialog) {
    CustomPeriodDialog(
      year = year,
      month = month,
      existingPeriods = periods,
      onSave = { period ->
        scope.launch {
          val check = PayrollPeriodEngine.validatePeriod(period, periods)
          if (!check.isValid) {
            onShowMessage(check.errors.first())
          } else {
            repo.savePayrollPeriod(period)
            repo.logAudit("PERIOD_SAVED", "ADMIN", "PAYROLL_PERIOD", summary = "دوره «${period.title}» ثبت شد")
            val warn = if (check.warnings.isNotEmpty()) " • ${check.warnings.first()}" else ""
            onShowMessage("دوره «${period.title}» ذخیره شد$warn")
            showPeriodDialog = false
          }
        }
      },
      onDismiss = { showPeriodDialog = false },
    )
  }

  if (showRulesDialog) {
    LaborLawRulesDialog(
      rules = rules,
      onSaveRule = { rule ->
        scope.launch {
          repo.saveLaborLawRule(rule)
          repo.logAudit("LAW_RULE_SAVED", "ADMIN", "LABOR_RULE", rule.ruleKey, "قاعده «${rule.titleFa}» به‌روزرسانی شد")
          onShowMessage("قاعده حقوقی ذخیره شد")
        }
      },
      onDeleteRule = { id -> scope.launch { repo.deleteLaborLawRule(id) } },
      onDismiss = { showRulesDialog = false },
    )
  }

  if (showPayslipPreview) {
    InAppPayslipPreviewDialog(
      title = "پیش‌نمایش فیش حقوقی — $monthTitle",
      companyName = companies.firstOrNull()?.name ?: "شرکت ثبت‌نشده",
      breakdown = breakdown,
      isFinalized = isCurrentFinalized,
      onDismiss = { showPayslipPreview = false },
    )
  }

  selectedSnapshotPreview?.let { snap ->
    AlertDialog(
      onDismissRequest = { selectedSnapshotPreview = null },
      title = { Text("اسنپ‌شات نهایی — ${snap.periodTitle}", fontWeight = FontWeight.Bold) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text("شرکت: ${snap.companyName.ifBlank { "ثبت‌نشده" }}")
          Text("پایه حقوق: ${PayrollCalculator.formatRial(PayrollCalculator.parseDecimal(snap.baseSalaryRial))}")
          Text("ساعات عادی: ${PersianDigits.convert(snap.regularHours)} | اضافه‌کاری: ${PersianDigits.convert(snap.overtimeHours)} | تعطیل‌کاری: ${PersianDigits.convert(snap.holidayWorkHours)}")
          Text("روز مأموریت: ${PersianDigits.formatInt(snap.missionDays)}")
          Text("ناخالص: ${PayrollCalculator.formatRial(PayrollCalculator.parseDecimal(snap.grossPayRial))}")
          Text("کسورات: ${PayrollCalculator.formatRial(PayrollCalculator.parseDecimal(snap.totalDeductionsRial))}")
          Text("خالص پرداختی: ${PayrollCalculator.formatRial(PayrollCalculator.parseDecimal(snap.netPayRial))}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        }
      },
      confirmButton = { TextButton(onClick = { selectedSnapshotPreview = null }) { Text("بستن") } },
    )
  }

  SabttimeThemedCard(theme = theme, headerBandTitle = "مدیریت سازمانی حقوق، دوره‌ها و اسنپ‌شات") {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "شرکت‌ها، دوره‌های سفارشی و قواعد قانونی",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = "شرکت: ${PersianDigits.formatInt(companies.size)} | دوره: ${PersianDigits.formatInt(periods.size)} | اسنپ‌شات نهایی: ${PersianDigits.formatInt(snapshots.size)}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      if (isCurrentFinalized) {
        Icon(Icons.Rounded.Lock, contentDescription = "دوره نهایی‌شده", tint = MaterialTheme.colorScheme.secondary)
      }
    }

    if (breakdown.totalHolidayHours > BigDecimal.ZERO || breakdown.missionDays > 0) {
      Text(
        text = "تعطیل‌کاری جداگانه: ${PayrollCalculator.formatDecimalFa(breakdown.totalHolidayHours)} ساعت (${PayrollCalculator.formatRial(breakdown.holidayWorkPay)}) • مأموریت: ${PersianDigits.formatInt(breakdown.missionDays)} روز",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
      )
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      OutlinedButton(
        onClick = { showCompaniesDialog = true },
        modifier = Modifier.weight(1f).height(48.dp).testTag("salary_companies_button"),
      ) {
        Icon(Icons.Rounded.Business, contentDescription = null)
        Spacer(modifier = Modifier.width(4.dp))
        Text("شرکت‌ها")
      }
      OutlinedButton(
        onClick = { showPeriodDialog = true },
        modifier = Modifier.weight(1f).height(48.dp).testTag("salary_custom_period_button"),
      ) {
        Icon(Icons.Rounded.DateRange, contentDescription = null)
        Spacer(modifier = Modifier.width(4.dp))
        Text("دوره حقوق")
      }
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      OutlinedButton(
        onClick = { showRulesDialog = true },
        modifier = Modifier.weight(1f).height(48.dp).testTag("salary_law_rules_button"),
      ) {
        Icon(Icons.Rounded.Gavel, contentDescription = null)
        Spacer(modifier = Modifier.width(4.dp))
        Text("قواعد قانونی")
      }
      OutlinedButton(
        onClick = { showPayslipPreview = true },
        modifier = Modifier.weight(1f).height(48.dp).testTag("salary_preview_payslip_button"),
      ) {
        Icon(Icons.Rounded.Visibility, contentDescription = null)
        Spacer(modifier = Modifier.width(4.dp))
        Text("پیش‌نمایش فیش")
      }
    }

    Button(
      onClick = {
        scope.launch {
          if (isCurrentFinalized) {
            onShowMessage("این دوره قبلاً نهایی و قفل شده است؛ اسنپ‌شات تغییرناپذیر است.")
            return@launch
          }
          val comp = companies.firstOrNull()
          val snap =
            PayrollPeriodEngine.buildSnapshot(
              monthKey = monthKey,
              periodTitle = monthTitle,
              breakdown = breakdown,
              companyId = comp?.id,
              companyName = comp?.name.orEmpty(),
            )
          repo.insertPayrollSnapshot(snap)
          repo.logAudit("PAYROLL_FINALIZED", "ADMIN", "PAYROLL_SNAPSHOT", monthKey, "دوره «$monthTitle» نهایی و قفل شد")
          onShowMessage("اسنپ‌شات تغییرناپذیر «$monthTitle» ثبت شد")
        }
      },
      enabled = !isCurrentFinalized,
      modifier = Modifier.fillMaxWidth().height(48.dp).testTag("salary_finalize_snapshot_button"),
    ) {
      Icon(Icons.Rounded.Lock, contentDescription = null)
      Spacer(modifier = Modifier.width(6.dp))
      Text(if (isCurrentFinalized) "این ماه نهایی و قفل شده است" else "نهایی‌سازی و قفل اسنپ‌شات ماه")
    }

    if (snapshots.isNotEmpty()) {
      HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(Icons.Rounded.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text("آرشیو فیش‌های نهایی‌شده:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
      }
      snapshots.take(5).forEach { snap ->
        OutlinedButton(
          onClick = { selectedSnapshotPreview = snap },
          modifier = Modifier.fillMaxWidth().height(48.dp),
        ) {
          Text("${snap.periodTitle} • ${PayrollCalculator.formatRial(PayrollCalculator.parseDecimal(snap.netPayRial))}")
        }
      }
    }
  }
}

@Composable
private fun CompanyManagerDialog(
  companies: List<CompanyEntity>,
  onSave: (String, String, Int) -> Unit,
  onDelete: (Long) -> Unit,
  onDismiss: () -> Unit,
) {
  var name by remember { mutableStateOf("") }
  var code by remember { mutableStateOf("") }
  var cutoff by remember { mutableStateOf("30") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("مدیریت شرکت‌ها", fontWeight = FontWeight.Bold) },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("نام شرکت") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("کد اقتصادی / شناسه (اختیاری)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = cutoff, onValueChange = { cutoff = it.filter(Char::isDigit) }, label = { Text("روز تسویه پیش‌فرض (cutoffDay)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Button(
          onClick = {
            if (name.isNotBlank()) {
              onSave(name.trim(), code.trim(), (cutoff.toIntOrNull() ?: 30).coerceIn(1, 31))
              name = ""
              code = ""
            }
          },
          modifier = Modifier.fillMaxWidth().height(48.dp),
        ) { Text("ثبت شرکت") }
        HorizontalDivider()
        companies.forEach { c ->
          Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
              Text(c.name, fontWeight = FontWeight.Bold)
              Text("cutoffDay: ${PersianDigits.formatInt(c.defaultCutoffDay)}", style = MaterialTheme.typography.labelSmall)
            }
            IconButton(onClick = { onDelete(c.id) }) {
              Icon(Icons.Rounded.Delete, contentDescription = "حذف شرکت", tint = MaterialTheme.colorScheme.error)
            }
          }
        }
      }
    },
    confirmButton = { TextButton(onClick = onDismiss) { Text("بستن") } },
  )
}

@Composable
private fun CustomPeriodDialog(
  year: Int,
  month: Int,
  existingPeriods: List<com.example.data.local.entity.PayrollPeriodEntity>,
  onSave: (com.example.data.local.entity.PayrollPeriodEntity) -> Unit,
  onDismiss: () -> Unit,
) {
  var isCustom by remember { mutableStateOf(true) }
  var title by remember { mutableStateOf("") }
  var startDay by remember { mutableStateOf("1") }
  var endDay by remember { mutableStateOf("30") }
  var cutoffDay by remember { mutableStateOf("30") }
  var stdHours by remember { mutableStateOf("220") }
  var workDays by remember { mutableStateOf("26") }
  var includeFridays by remember { mutableStateOf(true) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("ایجاد دوره حقوقی (ماهانه / سفارشی)", fontWeight = FontWeight.Bold) },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          FilterChip(selected = !isCustom, onClick = { isCustom = false }, label = { Text("ماهانه") })
          FilterChip(selected = isCustom, onClick = { isCustom = true }, label = { Text("سفارشی (۶ پارامتر)") })
        }
        if (isCustom) {
          OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان دوره") }, singleLine = true, modifier = Modifier.fillMaxWidth())
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedTextField(value = startDay, onValueChange = { startDay = it.filter(Char::isDigit) }, label = { Text("روز شروع") }, singleLine = true, modifier = Modifier.weight(1f))
            OutlinedTextField(value = endDay, onValueChange = { endDay = it.filter(Char::isDigit) }, label = { Text("روز پایان") }, singleLine = true, modifier = Modifier.weight(1f))
          }
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedTextField(value = cutoffDay, onValueChange = { cutoffDay = it.filter(Char::isDigit) }, label = { Text("cutoffDay") }, singleLine = true, modifier = Modifier.weight(1f))
            OutlinedTextField(value = workDays, onValueChange = { workDays = it.filter(Char::isDigit) }, label = { Text("روز کاری") }, singleLine = true, modifier = Modifier.weight(1f))
          }
          OutlinedTextField(value = stdHours, onValueChange = { stdHours = it }, label = { Text("ساعت موظف") }, singleLine = true, modifier = Modifier.fillMaxWidth())
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("جمعه‌ها به‌عنوان تعطیل‌کاری", style = MaterialTheme.typography.bodySmall)
            Switch(checked = includeFridays, onCheckedChange = { includeFridays = it })
          }
        }
        Button(
          onClick = {
            val candidate =
              if (isCustom) {
                PayrollPeriodEngine.buildCustomPeriod(
                  year = year,
                  month = month,
                  title = title,
                  startDayOfMonth = startDay.toIntOrNull() ?: 1,
                  endDayOfMonth = endDay.toIntOrNull() ?: 30,
                  cutoffDay = cutoffDay.toIntOrNull() ?: 30,
                  standardMonthlyHours = stdHours,
                  workingDaysCount = workDays.toIntOrNull() ?: 26,
                  includeFridaysAsHolidayWork = includeFridays,
                )
              } else {
                PayrollPeriodEngine.buildMonthlyPeriod(year, month)
              }
            onSave(candidate)
          },
          modifier = Modifier.fillMaxWidth().height(48.dp),
        ) { Text("اعتبارسنجی و ذخیره دوره") }
        if (existingPeriods.isNotEmpty()) {
          HorizontalDivider()
          Text("دوره‌های ثبت‌شده:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
          existingPeriods.take(4).forEach { p ->
            Text("• ${p.title} (${p.startDateKey} تا ${p.endDateKey}) — ${PayrollPeriodStatus.valueOf(p.status).titleFa}", style = MaterialTheme.typography.bodySmall)
          }
        }
      }
    },
    confirmButton = { TextButton(onClick = onDismiss) { Text("بستن") } },
  )
}

@Composable
private fun LaborLawRulesDialog(
  rules: List<LaborLawRuleEntity>,
  onSaveRule: (LaborLawRuleEntity) -> Unit,
  onDeleteRule: (Long) -> Unit,
  onDismiss: () -> Unit,
) {
  var key by remember { mutableStateOf("") }
  var title by remember { mutableStateOf("") }
  var valueStr by remember { mutableStateOf("") }
  var source by remember { mutableStateOf("") }
  var effDate by remember { mutableStateOf("") }
  var active by remember { mutableStateOf(false) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("موتور قواعد قانونی قابل‌تنظیم", fontWeight = FontWeight.Bold) },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          Icon(Icons.Rounded.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
          Text(
            "هیچ نرخ قانونی فرضی از پیش فعال نیست؛ فقط قواعد دارای منبع رسمی و تاریخ اجرا را فعال کنید.",
            style = MaterialTheme.typography.bodySmall,
          )
        }
        OutlinedTextField(value = key, onValueChange = { key = it }, label = { Text("شناسه قاعده (مثل overtime_mult)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان فارسی قاعده") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = valueStr, onValueChange = { valueStr = it }, label = { Text("مقدار / ضریب") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = source, onValueChange = { source = it }, label = { Text("منبع رسمی / بخشنامه") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = effDate, onValueChange = { effDate = it }, label = { Text("تاریخ اجرا (شمسی)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
          Text("فعال‌سازی قاعده (پس از بررسی منبع)", style = MaterialTheme.typography.bodySmall)
          Switch(checked = active, onCheckedChange = { active = it })
        }
        Button(
          onClick = {
            if (key.isNotBlank() && title.isNotBlank()) {
              val needsReview = source.isBlank() || effDate.isBlank()
              onSaveRule(
                LaborLawRuleEntity(
                  ruleKey = key.trim(),
                  titleFa = title.trim(),
                  valueStr = valueStr.trim(),
                  sourceTitle = source.trim(),
                  effectiveDateJalali = effDate.trim(),
                  isActive = active && !needsReview,
                  needsLegalReview = needsReview,
                )
              )
              key = ""; title = ""; valueStr = ""; source = ""; effDate = ""; active = false
            }
          },
          modifier = Modifier.fillMaxWidth().height(48.dp),
        ) { Text("ذخیره قاعده قانونی") }
        HorizontalDivider()
        rules.forEach { r ->
          Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
              Text("${r.titleFa}: ${r.valueStr}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
              Text(
                text =
                  if (r.needsLegalReview) "نیازمند بررسی حقوقی / غیرفعال"
                  else "${if (r.isActive) "فعال" else "غیرفعال"} • منبع: ${r.sourceTitle} • ${r.effectiveDateJalali}",
                style = MaterialTheme.typography.labelSmall,
                color = if (r.needsLegalReview) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            IconButton(onClick = { onDeleteRule(r.id) }) {
              Icon(Icons.Rounded.Delete, contentDescription = "حذف قاعده", tint = MaterialTheme.colorScheme.error)
            }
          }
        }
      }
    },
    confirmButton = { TextButton(onClick = onDismiss) { Text("بستن") } },
  )
}

@Composable
private fun InAppPayslipPreviewDialog(
  title: String,
  companyName: String,
  breakdown: PayrollBreakdown,
  isFinalized: Boolean,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(5.dp),
      ) {
        Text("شرکت: $companyName", fontWeight = FontWeight.Bold)
        Text("وضعیت دوره: ${if (isFinalized) "نهایی‌شده / قفل‌شده" else "پیش‌نویس / قابل ویرایش"}", color = MaterialTheme.colorScheme.primary)
        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
        PreviewLine("حقوق پایه", PayrollCalculator.formatRial(breakdown.baseSalary))
        PreviewLine("کارکرد عادی", "${PayrollCalculator.formatDecimalFa(breakdown.totalRegularHours)} ساعت")
        PreviewLine("اضافه‌کاری", "${PayrollCalculator.formatDecimalFa(breakdown.totalOvertimeHours)} ساعت • ${PayrollCalculator.formatRial(breakdown.effectiveOvertimePay)}")
        PreviewLine("تعطیل‌کاری (${PayrollCalculator.formatDecimalFa(breakdown.holidayMultiplier)}x)", "${PayrollCalculator.formatDecimalFa(breakdown.totalHolidayHours)} ساعت • ${PayrollCalculator.formatRial(breakdown.holidayWorkPay)}")
        PreviewLine("روز مأموریت", "${PersianDigits.formatInt(breakdown.missionDays)} روز • ${PayrollCalculator.formatRial(breakdown.missionAllowance)}")
        PreviewLine("مزایای مسکن و خواربار", PayrollCalculator.formatRial(breakdown.housingAllowance.add(breakdown.foodAllowance)))
        PreviewLine("جمع مزایا و ناخالص", PayrollCalculator.formatRial(breakdown.grossPay))
        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
        PreviewLine("بیمه تأمین اجتماعی", PayrollCalculator.formatRial(breakdown.socialSecurityDeduction))
        PreviewLine("کسورات تأخیر و غیبت", PayrollCalculator.formatRial(breakdown.latenessDeduction.add(breakdown.absenceDeduction)))
        PreviewLine("جمع کل کسورات", PayrollCalculator.formatRial(breakdown.totalDeductions))
        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
        Text(
          "خالص پرداختی: ${PayrollCalculator.formatRial(breakdown.netPay)}",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.primary,
        )
      }
    },
    confirmButton = { TextButton(onClick = onDismiss) { Text("بستن") } },
  )
}

@Composable
private fun PreviewLine(label: String, value: String) {
  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
    Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text(value, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
  }
}
