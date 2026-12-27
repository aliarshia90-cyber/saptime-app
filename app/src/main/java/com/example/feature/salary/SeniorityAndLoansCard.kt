package com.example.feature.salary

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.calendar.JalaliCalendar
import com.example.core.calendar.PersianDigits
import com.example.core.currency.CurrencyManager
import com.example.core.designsystem.LocalSabttimeTheme
import com.example.core.payroll.PayrollProEngine
import com.example.data.local.SabttimeDatabase
import com.example.data.local.entity.CompanyWorkPolicyEntity
import com.example.data.local.entity.LoanEntity
import com.example.data.local.entity.LoanStatus
import com.example.data.local.entity.SeniorityRecordEntity
import com.example.data.local.entity.ThursdayMode
import com.example.data.repository.SabttimeOfflineRepository
import com.example.ui.components.SabttimeThemedCard
import java.math.BigDecimal
import java.math.RoundingMode
import kotlinx.coroutines.launch

/**
 * Independent Seniority (سنوات), Company Loans (وام شرکت), and Per-Company Work Policy / Thursday Rules UI.
 */
@Composable
fun SeniorityAndLoansCard(
  monthKey: String,
  baseSalaryRial: BigDecimal,
  actorRoleName: String = "ADMIN",
  onShowMessage: (String) -> Unit,
) {
  val context = LocalContext.current
  val theme = LocalSabttimeTheme.current
  val scope = rememberCoroutineScope()
  val repo = remember(context) { SabttimeOfflineRepository(SabttimeDatabase.getInstance(context)) }
  val unit by CurrencyManager.activeUnitFlow.collectAsStateWithLifecycle()

  val seniorityRecords by repo.allSeniorityRecords.collectAsStateWithLifecycle(initialValue = emptyList())
  val loans by repo.allCompanyLoans.collectAsStateWithLifecycle(initialValue = emptyList())
  val companies by repo.allCompanies.collectAsStateWithLifecycle(initialValue = emptyList())
  val policies by repo.allCompanyWorkPolicies.collectAsStateWithLifecycle(initialValue = emptyList())

  var expandedSeniority by remember { mutableStateOf(false) }
  var expandedLoans by remember { mutableStateOf(false) }
  var expandedPolicy by remember { mutableStateOf(false) }

  var showSeniorityDialog by remember { mutableStateOf(false) }
  var showNewLoanDialog by remember { mutableStateOf(false) }
  var showPolicyDialog by remember { mutableStateOf(false) }
  var payLoanTarget by remember { mutableStateOf<LoanEntity?>(null) }

  val todayJalali = remember { JalaliCalendar.today() }

  if (showSeniorityDialog) {
    SeniorityCalcDialog(
      defaultDailyRateRial = baseSalaryRial.divide(BigDecimal("30"), 0, RoundingMode.HALF_UP),
      todayDateKey = todayJalali.dateKey,
      unitLabel = unit.labelFa,
      onSave = { rec ->
        scope.launch {
          val existing = repo.getSeniorityByDedupKey(rec.dedupKey)
          if (existing != null && existing.isPaid && rec.isPaid) {
            onShowMessage("هشدار: سنوات این شخص برای همین دوره قبلاً پرداخت شده است.")
            return@launch
          }
          repo.saveSeniorityRecord(rec)
          repo.logAudit(
            action = if (rec.isPaid) "SENIORITY_PAID" else "SENIORITY_CALCULATED",
            actorRole = actorRoleName,
            targetType = "SENIORITY",
            targetId = rec.dedupKey,
            summary = "سنوات «${rec.employeeName}»: ${CurrencyManager.formatRialString(rec.calculatedAmountRial)}",
          )
          onShowMessage("رکورد سنوات «${rec.employeeName}» ثبت شد.")
        }
        showSeniorityDialog = false
      },
      onDismiss = { showSeniorityDialog = false },
    )
  }

  if (showNewLoanDialog) {
    NewLoanDialog(
      todayDateKey = todayJalali.dateKey,
      unitLabel = unit.labelFa,
      onCreate = { loan ->
        scope.launch {
          repo.saveLoan(loan)
          repo.logAudit(
            action = "LOAN_CREATED",
            actorRole = actorRoleName,
            targetType = "LOAN",
            summary = "ثبت وام «${loan.title}» برای ${loan.employeeName}: ${CurrencyManager.formatRialString(loan.principalRial)}",
          )
          onShowMessage("وام «${loan.title}» با موفقیت ثبت شد.")
        }
        showNewLoanDialog = false
      },
      onDismiss = { showNewLoanDialog = false },
    )
  }

  payLoanTarget?.let { loan ->
    PayLoanDialog(
      loan = loan,
      monthKey = monthKey,
      todayDateKey = todayJalali.dateKey,
      unitLabel = unit.labelFa,
      onPay = { amountRial, paymentType, note ->
        scope.launch {
          val existingInstallments = repo.getInstallmentsForLoan(loan.id)
          val nextNum = (existingInstallments.maxOfOrNull { it.installmentNumber } ?: 0) + 1
          val (updatedLoan, inst) =
            PayrollProEngine.applyLoanPayment(
              loan = loan,
              paymentRial = amountRial,
              monthKey = monthKey,
              installmentNumber = nextNum,
              paidDateJalali = todayJalali.dateKey,
              paymentType = paymentType,
              note = note,
            )
          val inserted = repo.insertLoanInstallmentIgnore(inst)
          if (inserted == -1L) {
            onShowMessage("این قسط قبلاً برای همین دوره ثبت شده است.")
            return@launch
          }
          repo.saveLoan(updatedLoan)
          repo.logAudit(
            action = if (paymentType == "EARLY_SETTLEMENT") "LOAN_SETTLED" else "LOAN_INSTALLMENT_PAID",
            actorRole = actorRoleName,
            targetType = "LOAN",
            targetId = loan.id.toString(),
            summary = "پرداخت قسط «${loan.title}»: ${CurrencyManager.formatRialString(inst.amountRial)}",
          )
          onShowMessage("پرداخت ثبت شد • مانده: ${CurrencyManager.formatRialString(updatedLoan.remainingBalanceRial)}")
        }
        payLoanTarget = null
      },
      onDismiss = { payLoanTarget = null },
    )
  }

  if (showPolicyDialog) {
    CompanyPolicyDialog(
      companyId = companies.firstOrNull()?.id ?: 0L,
      companyName = companies.firstOrNull()?.name ?: "شرکت پیش‌فرض",
      existing = policies.firstOrNull { it.companyId == (companies.firstOrNull()?.id ?: 0L) },
      onSave = { policy ->
        scope.launch {
          repo.saveCompanyWorkPolicy(policy)
          repo.logAudit(
            action = "COMPANY_POLICY_UPDATED",
            actorRole = actorRoleName,
            targetType = "POLICY",
            targetId = policy.companyId.toString(),
            summary = "تنظیم سیاست کاری و پنجشنبه «${policy.companyName}» (${ThursdayMode.fromId(policy.thursdayMode).titleFa})",
          )
          onShowMessage("تنظیمات کاری و پنجشنبه شرکت ذخیره شد.")
        }
        showPolicyDialog = false
      },
      onDismiss = { showPolicyDialog = false },
    )
  }

  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    // 1. Seniority (سنوات)
    SabttimeThemedCard(theme = theme, headerBandTitle = "مدیریت مستقل سنوات و پایان کار") {
      Row(
        modifier = Modifier.fillMaxWidth().clickable { expandedSeniority = !expandedSeniority },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text("محاسبه و سابقه پرداخت سنوات", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
          Text(
            "${PersianDigits.formatInt(seniorityRecords.size)} رکورد ثبت‌شده • جلوگیری خودکار از پرداخت تکراری",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Icon(if (expandedSeniority) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, contentDescription = null)
      }
      if (expandedSeniority) {
        seniorityRecords.forEach { rec ->
          Surface(
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(0.7.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(
                "${rec.employeeName} • ${if (rec.isPaid) "پرداخت‌شده" else "محاسبه‌شده"}",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
              )
              Text(
                "سابقه: ${PersianDigits.formatInt(rec.yearsCount)} سال، ${PersianDigits.formatInt(rec.monthsCount)} ماه، ${PersianDigits.formatInt(rec.daysCount)} روز",
                style = MaterialTheme.typography.bodySmall,
              )
              Text(
                "مبلغ: ${CurrencyManager.formatRialString(rec.calculatedAmountRial, unit)}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
              )
              if (rec.calcDetail.isNotBlank()) {
                Text(rec.calcDetail, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
            }
          }
        }
        Button(
          onClick = { showSeniorityDialog = true },
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("seniority_add_button"),
        ) {
          Icon(Icons.Rounded.Add, contentDescription = null)
          Spacer(modifier = Modifier.width(6.dp))
          Text("محاسبه / ثبت سنوات جدید")
        }
      }
    }

    // 2. Company Loans (وام شرکت)
    SabttimeThemedCard(theme = theme, headerBandTitle = "مدیریت مستقل وام و اقساط شرکت") {
      Row(
        modifier = Modifier.fillMaxWidth().clickable { expandedLoans = !expandedLoans },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        val activeLoans = loans.filter { LoanStatus.fromId(it.status) == LoanStatus.ACTIVE }
        val totalRemaining =
          activeLoans.fold(BigDecimal.ZERO) { acc, l ->
            acc.add(CurrencyManager.parseRial(l.remainingBalanceRial))
          }
        Column(modifier = Modifier.weight(1f)) {
          Text("وام‌های شرکت و کسر خودکار قسط", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
          Text(
            "${PersianDigits.formatInt(activeLoans.size)} وام فعال • مانده کل: ${CurrencyManager.format(totalRemaining, unit)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Icon(if (expandedLoans) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, contentDescription = null)
      }
      if (expandedLoans) {
        loans.forEach { loan ->
          Surface(
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(0.7.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(
                "${loan.title} (${loan.employeeName}) • ${LoanStatus.fromId(loan.status).titleFa}",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
              )
              Text(
                "اصل: ${CurrencyManager.formatRialString(loan.principalRial, unit)} • قسط: ${CurrencyManager.formatRialString(loan.installmentAmountRial, unit)}",
                style = MaterialTheme.typography.bodySmall,
              )
              Text(
                "مانده بدهی: ${CurrencyManager.formatRialString(loan.remainingBalanceRial, unit)}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
              )
              if (LoanStatus.fromId(loan.status) == LoanStatus.ACTIVE) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  OutlinedButton(
                    onClick = { payLoanTarget = loan },
                    modifier = Modifier.weight(1f).height(48.dp),
                  ) { Text("پرداخت / تسویه") }
                  OutlinedButton(
                    onClick = {
                      scope.launch {
                        repo.saveLoan(loan.copy(autoDeductInPayroll = !loan.autoDeductInPayroll))
                      }
                    },
                    modifier = Modifier.weight(1f).height(48.dp),
                  ) { Text(if (loan.autoDeductInPayroll) "کسر خودکار: روشن" else "کسر خودکار: خاموش") }
                }
              }
            }
          }
        }
        Button(
          onClick = { showNewLoanDialog = true },
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("loan_add_button"),
        ) {
          Icon(Icons.Rounded.Add, contentDescription = null)
          Spacer(modifier = Modifier.width(6.dp))
          Text("ثبت وام شرکت جدید")
        }
      }
    }

    // 3. Per-Company Work Policy & Thursday Rules
    SabttimeThemedCard(theme = theme, headerBandTitle = "تنظیمات اختصاصی شرکت و پنجشنبه‌ها") {
      Row(
        modifier = Modifier.fillMaxWidth().clickable { expandedPolicy = !expandedPolicy },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        val activePolicy = policies.firstOrNull()
        Column(modifier = Modifier.weight(1f)) {
          Text("قوانین ساعت کاری، پنجشنبه و اضافه‌کاری شرکت", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
          Text(
            if (activePolicy != null) {
              "پنجشنبه: ${ThursdayMode.fromId(activePolicy.thursdayMode).titleFa} • موظفی: ${PersianDigits.formatInt(activePolicy.thursdayRequiredMinutes / 60)} س • ضریب: ${activePolicy.thursdayMultiplier}"
            } else {
              "تنظیم نشده (بر مبنای شیفت پیش‌فرض)"
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Icon(if (expandedPolicy) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, contentDescription = null)
      }
      if (expandedPolicy) {
        Button(
          onClick = { showPolicyDialog = true },
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("company_policy_edit_button"),
        ) {
          Text("ویرایش تنظیمات کاری و پنجشنبه شرکت")
        }
      }
    }
  }
}

@Composable
private fun SeniorityCalcDialog(
  defaultDailyRateRial: BigDecimal,
  todayDateKey: String,
  unitLabel: String,
  onSave: (SeniorityRecordEntity) -> Unit,
  onDismiss: () -> Unit,
) {
  var name by remember { mutableStateOf("کارمند اصلی") }
  var startDate by remember { mutableStateOf("1403-01-01") }
  var dailyRateInput by remember {
    mutableStateOf(CurrencyManager.toInputStringFromRialString(defaultDailyRateRial.toPlainString()))
  }
  var overrideReason by remember { mutableStateOf("") }
  var markPaid by remember { mutableStateOf(false) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("محاسبه و ثبت سنوات", fontWeight = FontWeight.Bold) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("نام کارمند") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = startDate, onValueChange = { startDate = it }, label = { Text("تاریخ شروع به کار (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(
          value = dailyRateInput,
          onValueChange = { dailyRateInput = it },
          label = { Text("مزد پایه روزانه ($unitLabel)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(value = overrideReason, onValueChange = { overrideReason = it }, label = { Text("توضیح / دلیل اصلاح دستی (اختیاری)") }, modifier = Modifier.fillMaxWidth())
        Row(verticalAlignment = Alignment.CenterVertically) {
          Switch(checked = markPaid, onCheckedChange = { markPaid = it })
          Spacer(modifier = Modifier.width(8.dp))
          Text("ثبت به‌عنوان پرداخت‌شده")
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val s = PayrollProEngine.parseJalaliDateKey(startDate) ?: return@Button
          val asOf = PayrollProEngine.parseJalaliDateKey(todayDateKey) ?: return@Button
          val tenure = PayrollProEngine.calculateServiceTenure(s, asOf)
          val dailyRial = CurrencyManager.parseRial(CurrencyManager.fromInputStringToRialString(dailyRateInput))
          val (amt, detail) = PayrollProEngine.calculateSeniorityAmountRial(tenure, dailyRial)
          val periodKey = todayDateKey.take(7)
          onSave(
            SeniorityRecordEntity(
              dedupKey = PayrollProEngine.seniorityDedupKey(null, null, name, periodKey),
              employeeName = name.trim().ifBlank { "کارمند" },
              startDateJalali = startDate.trim(),
              asOfDateJalali = todayDateKey,
              baseDailyRateRial = dailyRial.toPlainString(),
              yearsCount = tenure.years,
              monthsCount = tenure.months,
              daysCount = tenure.days,
              calculatedAmountRial = amt.toPlainString(),
              paidAmountRial = if (markPaid) amt.toPlainString() else "0",
              isPaid = markPaid,
              paidDateJalali = if (markPaid) todayDateKey else "",
              manualOverrideReason = overrideReason.trim(),
              calcDetail = detail,
            )
          )
        }
      ) { Text("محاسبه و ثبت") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } },
  )
}

@Composable
private fun NewLoanDialog(
  todayDateKey: String,
  unitLabel: String,
  onCreate: (LoanEntity) -> Unit,
  onDismiss: () -> Unit,
) {
  var employeeName by remember { mutableStateOf("کارمند اصلی") }
  var title by remember { mutableStateOf("وام شرکت") }
  var principalInput by remember { mutableStateOf("") }
  var installmentsInput by remember { mutableStateOf("12") }
  var autoDeduct by remember { mutableStateOf(true) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("ثبت وام شرکت جدید", fontWeight = FontWeight.Bold) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(value = employeeName, onValueChange = { employeeName = it }, label = { Text("نام کارمند") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان وام") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(
          value = principalInput,
          onValueChange = { principalInput = it },
          label = { Text("اصل مبلغ وام ($unitLabel)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = installmentsInput,
          onValueChange = { installmentsInput = it },
          label = { Text("تعداد اقساط") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
          Switch(checked = autoDeduct, onCheckedChange = { autoDeduct = it })
          Spacer(modifier = Modifier.width(8.dp))
          Text("کسر خودکار قسط از حقوق")
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val principalRial = CurrencyManager.parseRial(CurrencyManager.fromInputStringToRialString(principalInput))
          if (principalRial <= BigDecimal.ZERO) return@Button
          val count = installmentsInput.trim().toIntOrNull()?.coerceAtLeast(1) ?: 12
          val instAmt = PayrollProEngine.computeInstallmentAmountRial(principalRial, count)
          onCreate(
            LoanEntity(
              employeeName = employeeName.trim().ifBlank { "کارمند" },
              title = title.trim().ifBlank { "وام شرکت" },
              principalRial = principalRial.toPlainString(),
              disbursementDateJalali = todayDateKey,
              totalInstallments = count,
              installmentAmountRial = instAmt.toPlainString(),
              startDateJalali = todayDateKey,
              remainingBalanceRial = principalRial.toPlainString(),
              autoDeductInPayroll = autoDeduct,
              status = LoanStatus.ACTIVE.name,
            )
          )
        }
      ) { Text("ثبت وام") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } },
  )
}

@Composable
private fun PayLoanDialog(
  loan: LoanEntity,
  monthKey: String,
  todayDateKey: String,
  unitLabel: String,
  onPay: (BigDecimal, String, String) -> Unit,
  onDismiss: () -> Unit,
) {
  val safeInst = remember(loan) { PayrollProEngine.safeLoanDeductionRial(loan) }
  var amountInput by remember { mutableStateOf(CurrencyManager.toInputStringFromRialString(safeInst.toPlainString())) }
  var note by remember { mutableStateOf("") }
  val remaining = CurrencyManager.parseRial(loan.remainingBalanceRial)

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("پرداخت / تسویه: ${loan.title}", fontWeight = FontWeight.Bold) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("مانده بدهی: ${CurrencyManager.format(remaining)}")
        OutlinedTextField(
          value = amountInput,
          onValueChange = { amountInput = it },
          label = { Text("مبلغ پرداختی ($unitLabel)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("توضیح") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedButton(
          onClick = { onPay(remaining, "EARLY_SETTLEMENT", "تسویه زودهنگام کامل") },
          modifier = Modifier.fillMaxWidth().height(48.dp),
        ) {
          Text("تسویه کامل بدهی (${CurrencyManager.format(remaining)})")
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val payRial = CurrencyManager.parseRial(CurrencyManager.fromInputStringToRialString(amountInput))
          if (payRial > BigDecimal.ZERO) onPay(payRial, "MANUAL", note.trim())
        }
      ) { Text("ثبت پرداخت") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } },
  )
}

@Composable
private fun CompanyPolicyDialog(
  companyId: Long,
  companyName: String,
  existing: CompanyWorkPolicyEntity?,
  onSave: (CompanyWorkPolicyEntity) -> Unit,
  onDismiss: () -> Unit,
) {
  var thuMode by remember { mutableStateOf(ThursdayMode.fromId(existing?.thursdayMode)) }
  var thuHours by remember { mutableStateOf(((existing?.thursdayRequiredMinutes ?: 240) / 60).toString()) }
  var thuMult by remember { mutableStateOf(existing?.thursdayMultiplier ?: "1.4") }
  var thuAsHoliday by remember { mutableStateOf(existing?.thursdayAsHolidayWork ?: false) }
  var weekdayMult by remember { mutableStateOf(existing?.weekdayOvertimeMultiplier ?: "1.4") }
  var holidayMult by remember { mutableStateOf(existing?.holidayMultiplier ?: "1.4") }
  var customHolidays by remember {
    mutableStateOf(
      existing?.let { PayrollProEngine.parseCustomHolidays(it.customHolidaysJson).joinToString(",") }.orEmpty()
    )
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("سیاست کاری و پنجشنبه: $companyName", fontWeight = FontWeight.Bold) },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text("وضعیت پنجشنبه:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          ThursdayMode.entries.forEach { m ->
            FilterChip(selected = thuMode == m, onClick = { thuMode = m }, label = { Text(m.titleFa) })
          }
        }
        OutlinedTextField(value = thuHours, onValueChange = { thuHours = it }, label = { Text("ساعت موظفی پنجشنبه") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = thuMult, onValueChange = { thuMult = it }, label = { Text("ضریب اضافه‌کاری پنجشنبه") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
        Row(verticalAlignment = Alignment.CenterVertically) {
          Switch(checked = thuAsHoliday, onCheckedChange = { thuAsHoliday = it })
          Spacer(modifier = Modifier.width(8.dp))
          Text("محاسبه پنجشنبه به‌عنوان تعطیل‌کاری")
        }
        HorizontalDivider()
        OutlinedTextField(value = weekdayMult, onValueChange = { weekdayMult = it }, label = { Text("ضریب اضافه‌کاری روز عادی") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = holidayMult, onValueChange = { holidayMult = it }, label = { Text("ضریب تعطیل‌کاری") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = customHolidays, onValueChange = { customHolidays = it }, label = { Text("تعطیلات اختصاصی شرکت (با کاما جدا کنید)") }, modifier = Modifier.fillMaxWidth())
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val reqMin = (thuHours.trim().toIntOrNull()?.coerceIn(0, 16) ?: 4) * 60
          onSave(
            CompanyWorkPolicyEntity(
              companyId = companyId,
              companyName = companyName,
              thursdayMode = thuMode.name,
              thursdayRequiredMinutes = reqMin,
              thursdayAsHolidayWork = thuAsHoliday,
              thursdayMultiplier = thuMult.trim().ifBlank { "1.4" },
              weekdayOvertimeMultiplier = weekdayMult.trim().ifBlank { "1.4" },
              holidayMultiplier = holidayMult.trim().ifBlank { "1.4" },
              customHolidaysJson = PayrollProEngine.encodeCustomHolidays(customHolidays.split(",")),
              updatedAt = System.currentTimeMillis(),
            )
          )
        }
      ) { Text("ذخیره تنظیمات") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } },
  )
}
