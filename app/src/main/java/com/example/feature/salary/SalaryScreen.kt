package com.example.feature.salary

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.calendar.JalaliCalendar
import com.example.core.calendar.PersianDigits
import com.example.core.designsystem.LocalSabttimeTheme
import com.example.core.export.PayslipExportFormat
import com.example.core.payroll.PayrollCalculator
import com.example.ui.components.SabttimeThemedBackdrop
import com.example.ui.components.SabttimeThemedCard

private enum class SalaryFormFilter(val titleFa: String) {
  ALL("فرم کامل (زیر هم)"),
  SUMMARY("گزارش و فیش"),
  BASE("اطلاعات پایه"),
  BENEFITS("مزایا"),
  DEDUCTIONS("کسورات"),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SalaryScreen(
  isProUnlocked: Boolean,
  onLockedProFeature: (title: String, category: String) -> Unit,
  modifier: Modifier = Modifier,
  onShowMessage: (String) -> Unit = {},
  viewModel: SalaryViewModel = viewModel(),
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val theme = LocalSabttimeTheme.current
  val context = LocalContext.current

  var formFilter by remember { mutableStateOf(SalaryFormFilter.ALL) }
  var showAddCustomDialog by remember { mutableStateOf<Boolean?>(null) }

  showAddCustomDialog?.let { isBenefit ->
    AddCustomSalaryItemDialog(
      isBenefit = isBenefit,
      onAdd = { title, value, isPct ->
        viewModel.addCustomItem(title, isBenefit, value, isPct)
        showAddCustomDialog = null
      },
      onDismiss = { showAddCustomDialog = null },
    )
  }

  SabttimeThemedBackdrop(theme = theme, modifier = modifier.fillMaxSize()) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
      LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 740.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        // 1. Month Selector + Auto-Carry-Forward Note
        item {
          SabttimeThemedCard(theme = theme) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              IconButton(
                onClick = { viewModel.shiftMonth(-1) },
                modifier = Modifier.testTag("salary_prev_month"),
              ) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "ماه قبل")
              }
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                  text =
                    "حقوق و فیش ${JalaliCalendar.monthName(uiState.selectedMonth)} ${PersianDigits.formatInt(uiState.selectedYear)}",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = "با یک‌بار ثبت، برای ماه‌های بعد به‌طور خودکار اعمال می‌شود",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
              Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { viewModel.jumpToCurrentMonth() }) {
                  Icon(Icons.Rounded.Today, contentDescription = "ماه جاری")
                }
                IconButton(
                  onClick = { viewModel.shiftMonth(1) },
                  modifier = Modifier.testTag("salary_next_month"),
                ) {
                  Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "ماه بعد")
                }
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              SalaryFormFilter.entries.forEach { f ->
                FilterChip(
                  selected = formFilter == f,
                  onClick = { formFilter = f },
                  label = { Text(f.titleFa) },
                  modifier = Modifier.testTag("salary_filter_${f.name}"),
                )
              }
            }
          }
        }

        // 2. Live Summary Hero Banner (visible in ALL & SUMMARY)
        val b = uiState.breakdown
        if (b != null && (formFilter == SalaryFormFilter.ALL || formFilter == SalaryFormFilter.SUMMARY)) {
          item {
            SabttimeThemedCard(
              theme = theme,
              headerBandTitle = "خلاصه فیش حقوقی ماه (دقت BigDecimal)",
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                  text = "محاسبه خودکار همگام با کارکرد و گزارش‌ها",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )
              }
              SalaryRow("ناخالص حقوق و مزایا", PayrollCalculator.formatRial(b.grossPay))
              SalaryRow("مجموع مزایا (با پایه)", PayrollCalculator.formatRial(b.totalBenefits))
              SalaryRow("مجموع اضافه‌کاری", PayrollCalculator.formatRial(b.effectiveOvertimePay))
              if (b.holidayWorkPay > java.math.BigDecimal.ZERO) {
                SalaryRow(
                  "مبلغ تعطیل‌کاری (${PayrollCalculator.formatDecimalFa(b.totalHolidayHours)} س)",
                  PayrollCalculator.formatRial(b.holidayWorkPay),
                )
              }
              SalaryRow("مجموع کسورات", PayrollCalculator.formatRial(b.totalDeductions))
              HorizontalDivider()
              SalaryRow("خالص دریافتی ماهانه", PayrollCalculator.formatRial(b.netPay), highlight = true)
              HorizontalDivider()
              SalaryRow("نرخ عادی ساعتی", PayrollCalculator.formatRial(b.normalHourlyRate))
              SalaryRow("نرخ اضافه‌کاری ساعتی", PayrollCalculator.formatRial(b.overtimeHourlyRate))
              if (b.holidayWorkPay > java.math.BigDecimal.ZERO || uiState.attendanceSummary.totalHolidayMinutes > 0) {
                SalaryRow("نرخ تعطیل‌کاری ساعتی", PayrollCalculator.formatRial(b.holidayHourlyRate))
              }
              SalaryRow("درآمد امروز", PayrollCalculator.formatRial(b.todayDailyIncome))
              SalaryRow("درآمد هفتگی", PayrollCalculator.formatRial(b.weeklyIncome))
              SalaryRow("میانگین درآمد روزانه", PayrollCalculator.formatRial(b.averageDailyIncome))
              SalaryRow(
                "کارکرد ثبت‌شده ماه",
                "${PersianDigits.formatMinutesAsHoursMinutes(uiState.attendanceSummary.totalWorkedMinutes)} ساعت (اضافه‌کاری: ${PayrollCalculator.formatDecimalFa(b.totalOvertimeHours)} س)",
              )
              if (uiState.attendanceSummary.missionDays > 0) {
                SalaryRow(
                  "روزهای مأموریت",
                  "${PersianDigits.formatInt(uiState.attendanceSummary.missionDays)} روز",
                )
              }
            }
          }
          item {
            EnterprisePayrollCard(
              year = uiState.selectedYear,
              month = uiState.selectedMonth,
              monthKey = uiState.config.monthKey,
              monthTitle = "${JalaliCalendar.monthName(uiState.selectedMonth)} ${PersianDigits.formatInt(uiState.selectedYear)}",
              breakdown = b,
              onShowMessage = onShowMessage,
            )
          }
          item {
            PayrollItemsEditorCard(
              monthKey = uiState.config.monthKey,
              baseSalaryRial = b.baseSalary,
              onShowMessage = onShowMessage,
            )
          }
          item {
            SeniorityAndLoansCard(
              monthKey = uiState.config.monthKey,
              baseSalaryRial = b.baseSalary,
              onShowMessage = onShowMessage,
            )
          }
        }

        // 3. Ordered Vertical Form: Section 1 — Base & Overtime Rate
        if (formFilter == SalaryFormFilter.ALL || formFilter == SalaryFormFilter.BASE) {
          item {
            BaseFormulaCard(
              config = uiState.config,
              theme = theme,
              onSave = { updated -> viewModel.updateConfig { updated } },
            )
          }
        }

        // 4. Ordered Vertical Form: Section 2 — Benefits, Marital, Child, Housing, Food
        if (formFilter == SalaryFormFilter.ALL || formFilter == SalaryFormFilter.BENEFITS) {
          item {
            BenefitsEditorCard(
              config = uiState.config,
              theme = theme,
              onSave = { updated -> viewModel.updateConfig { updated } },
            )
          }
          item {
            Button(
              onClick = { showAddCustomDialog = true },
              modifier = Modifier.fillMaxWidth().height(48.dp).testTag("add_custom_benefit"),
            ) {
              Icon(Icons.Rounded.Add, contentDescription = null)
              Spacer(modifier = Modifier.width(8.dp))
              Text("تعریف مزیت جدید")
            }
          }
          val customBenefits = uiState.customItems.filter { it.isBenefit }
          if (customBenefits.isNotEmpty()) {
            item {
              CustomItemsListCard(
                title = "مزایای تعریف‌شده توسط کاربر",
                items = customBenefits,
                theme = theme,
                onDelete = viewModel::deleteCustomItem,
              )
            }
          }
        }

        // 5. Ordered Vertical Form: Section 3 — Insurance & Deductions
        if (formFilter == SalaryFormFilter.ALL || formFilter == SalaryFormFilter.DEDUCTIONS) {
          item {
            DeductionsEditorCard(
              config = uiState.config,
              theme = theme,
              onSave = { updated -> viewModel.updateConfig { updated } },
            )
          }
          item {
            Button(
              onClick = { showAddCustomDialog = false },
              modifier = Modifier.fillMaxWidth().height(48.dp).testTag("add_custom_deduction"),
            ) {
              Icon(Icons.Rounded.Add, contentDescription = null)
              Spacer(modifier = Modifier.width(8.dp))
              Text("تعریف کسر جدید")
            }
          }
          val customDeductions = uiState.customItems.filter { !it.isBenefit }
          if (customDeductions.isNotEmpty()) {
            item {
              CustomItemsListCard(
                title = "کسورات تعریف‌شده توسط کاربر",
                items = customDeductions,
                theme = theme,
                onDelete = viewModel::deleteCustomItem,
              )
            }
          }
        }

        // 6. Export Payslip Section (Simple TXT Free + PDF/Excel/PNG PRO)
        if (b != null && (formFilter == SalaryFormFilter.ALL || formFilter == SalaryFormFilter.SUMMARY)) {
          item {
            SabttimeThemedCard(theme = theme, headerBandTitle = "خروجی و اشتراک‌گذاری فیش حقوقی") {
              Text(
                text = "خروجی فیش در حافظه دستگاه",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
              )
              if (uiState.isExporting) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  CircularProgressIndicator(modifier = Modifier.size(20.dp))
                  Text("در حال تولید و ذخیره فایل...")
                }
              }

              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                PayslipExportFormat.entries.forEach { format ->
                  val isLocked = format.isPro && !isProUnlocked
                  Button(
                    onClick = {
                      viewModel.exportPayslip(format) { title ->
                        onLockedProFeature(title, "خروجی فیش حقوقی")
                      }
                    },
                    modifier = Modifier.height(48.dp).testTag("export_${format.name}"),
                  ) {
                    Icon(
                      imageVector = if (isLocked) Icons.Rounded.Lock else Icons.Rounded.FileDownload,
                      contentDescription = null,
                      modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(format.titleFa + if (format.isPro) " (PRO)" else " (رایگان)")
                  }
                }
              }

              uiState.lastExportResult?.let { result ->
                Surface(
                  color =
                    if (result.success) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.errorContainer,
                  shape = RoundedCornerShape(12.dp),
                  border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Text(
                      text =
                        if (result.success) {
                          "فایل ${result.format.titleFa} با موفقیت ذخیره شد:\n${result.displayLocation}"
                        } else {
                          "خطا در خروجی: ${result.errorMessage}"
                        },
                      style = MaterialTheme.typography.bodySmall,
                    )
                    if (result.success && result.uri != null) {
                      OutlinedButton(
                        onClick = {
                          val shareIntent =
                            Intent(Intent.ACTION_SEND).apply {
                              type = "*/*"
                              putExtra(Intent.EXTRA_STREAM, result.uri)
                              addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                          runCatching {
                            context.startActivity(
                              Intent.createChooser(shareIntent, "اشتراک‌گذاری فیش حقوقی")
                            )
                          }
                        },
                        modifier = Modifier.height(48.dp),
                      ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("اشتراک‌گذاری فایل")
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}
