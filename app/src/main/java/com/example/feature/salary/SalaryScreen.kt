package com.example.feature.salary

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.calendar.JalaliCalendar
import com.example.core.calendar.PersianDigits
import com.example.core.designsystem.LocalSabttimeTheme
import com.example.core.edition.EditionConfig
import com.example.core.export.PayslipExportFormat
import com.example.core.payroll.PayrollCalculator
import com.example.data.local.entity.MonthlySalaryConfigEntity

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SalaryScreen(
  isProUnlocked: Boolean,
  onLockedProFeature: (title: String, category: String) -> Unit,
  modifier: Modifier = Modifier,
  viewModel: SalaryViewModel = viewModel(),
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val theme = LocalSabttimeTheme.current
  val context = LocalContext.current

  var showAddCustomDialog by remember { mutableStateOf<Boolean?>(null) } // true=benefit, false=deduction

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

  Column(
    modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    PrimaryScrollableTabRow(
      selectedTabIndex = SalarySubTab.entries.indexOf(uiState.selectedTab),
      containerColor = MaterialTheme.colorScheme.surface,
      edgePadding = 12.dp,
    ) {
      SalarySubTab.entries.forEach { tab ->
        Tab(
          selected = uiState.selectedTab == tab,
          onClick = { viewModel.selectTab(tab) },
          modifier = Modifier.testTag("salary_tab_${tab.name}"),
          text = { Text(tab.titleFa, maxLines = 1) },
        )
      }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
      LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 720.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        // Month Selector (supports editing past months!)
        item {
          Card(
            shape = RoundedCornerShape(theme.cornerRadiusDp.dp),
            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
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
                    "فیش حقوقی ${JalaliCalendar.monthName(uiState.selectedMonth)} ${PersianDigits.formatInt(uiState.selectedYear)}",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = "امکان ویرایش و اصلاح ماه‌های گذشته فعال است",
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
          }
        }

        when (uiState.selectedTab) {
          SalarySubTab.SUMMARY -> {
            val b = uiState.breakdown
            if (b != null) {
              item {
                Card(
                  shape = RoundedCornerShape(theme.cornerRadiusDp.dp),
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                  colors =
                    CardDefaults.cardColors(
                      containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.38f)
                    ),
                ) {
                  Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    Text(
                      text = "گزارش نهایی حقوق و دستمزد (دقت BigDecimal)",
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = FontWeight.Bold,
                    )
                    SalaryRow("ناخالص حقوق و مزایا", PayrollCalculator.formatRial(b.grossPay))
                    SalaryRow("مجموع مزایا (با پایه)", PayrollCalculator.formatRial(b.totalBenefits))
                    SalaryRow("مجموع اضافه‌کاری", PayrollCalculator.formatRial(b.effectiveOvertimePay))
                    SalaryRow("مجموع کسورات", PayrollCalculator.formatRial(b.totalDeductions))
                    HorizontalDivider()
                    SalaryRow(
                      "خالص دریافتی ماهانه",
                      PayrollCalculator.formatRial(b.netPay),
                      highlight = true,
                    )
                    HorizontalDivider()
                    SalaryRow("درآمد امروز (بر اساس فرمول)", PayrollCalculator.formatRial(b.todayDailyIncome))
                    SalaryRow("درآمد هفتگی", PayrollCalculator.formatRial(b.weeklyIncome))
                    SalaryRow("میانگین درآمد روزانه", PayrollCalculator.formatRial(b.averageDailyIncome))
                  }
                }
              }

              item {
                Card(
                  shape = RoundedCornerShape(theme.cornerRadiusDp.dp),
                  border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                  colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                  Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Text(
                      text = "نرخ‌های دقیق محاسبه‌شده",
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.Bold,
                    )
                    SalaryRow("نرخ عادی ساعتی", PayrollCalculator.formatRial(b.normalHourlyRate))
                    SalaryRow("نرخ اضافه‌کاری ساعتی", PayrollCalculator.formatRial(b.overtimeHourlyRate))
                    SalaryRow(
                      "مجموع کارکرد ماه",
                      "${PersianDigits.formatMinutesAsHoursMinutes(uiState.attendanceSummary.totalWorkedMinutes)} ساعت",
                    )
                    SalaryRow(
                      "ساعات اضافه‌کاری ثبت‌شده",
                      "${PayrollCalculator.formatDecimalFa(b.totalOvertimeHours)} ساعت",
                    )
                  }
                }
              }

              // Export Section (TXT Free + Image/PDF/Excel PRO)
              item {
                Card(
                  shape = RoundedCornerShape(theme.cornerRadiusDp.dp),
                  border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                  colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                  Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                  ) {
                    Text(
                      text = "خروجی فیش حقوقی ماهانه در حافظه گوشی",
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

          SalarySubTab.BASE -> {
            item {
              BaseFormulaCard(
                config = uiState.config,
                cornerRadiusDp = theme.cornerRadiusDp,
                onSave = { updated -> viewModel.updateConfig { updated } },
              )
            }
          }

          SalarySubTab.BENEFITS -> {
            item {
              BenefitsEditorCard(
                config = uiState.config,
                cornerRadiusDp = theme.cornerRadiusDp,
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
                  cornerRadiusDp = theme.cornerRadiusDp,
                  onDelete = viewModel::deleteCustomItem,
                )
              }
            }
          }

          SalarySubTab.DEDUCTIONS -> {
            item {
              DeductionsEditorCard(
                config = uiState.config,
                cornerRadiusDp = theme.cornerRadiusDp,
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
                  cornerRadiusDp = theme.cornerRadiusDp,
                  onDelete = viewModel::deleteCustomItem,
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
private fun SalaryRow(label: String, value: String, highlight: Boolean = false) {
  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
    Text(
      text = label,
      style = if (highlight) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodySmall,
      fontWeight = if (highlight) FontWeight.Bold else FontWeight.Normal,
    )
    Text(
      text = value,
      style = if (highlight) MaterialTheme.typography.titleSmall else MaterialTheme.typography.labelLarge,
      fontWeight = FontWeight.Bold,
      color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
    )
  }
}

@Composable
private fun BaseFormulaCard(
  config: MonthlySalaryConfigEntity,
  cornerRadiusDp: Int,
  onSave: (MonthlySalaryConfigEntity) -> Unit,
) {
  var baseSalary by remember(config.monthKey, config.baseSalaryRial) { mutableStateOf(config.baseSalaryRial) }
  var stdHours by remember(config.monthKey, config.standardMonthlyHours) { mutableStateOf(config.standardMonthlyHours) }
  var otMult by remember(config.monthKey, config.overtimeMultiplier) { mutableStateOf(config.overtimeMultiplier) }
  var holidayMult by remember(config.monthKey, config.holidayMultiplier) { mutableStateOf(config.holidayMultiplier) }
  var shiftMult by remember(config.monthKey, config.shiftMultiplier) { mutableStateOf(config.shiftMultiplier) }
  var useCustomRate by remember(config.monthKey, config.useCustomHourlyRate) { mutableStateOf(config.useCustomHourlyRate) }
  var customRate by remember(config.monthKey, config.customHourlyRateRial) { mutableStateOf(config.customHourlyRateRial) }
  var workingDays by remember(config.monthKey, config.workingDaysInMonth) { mutableStateOf(config.workingDaysInMonth.toString()) }

  Card(
    shape = RoundedCornerShape(cornerRadiusDp.dp),
    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Text("اطلاعات پایه و فرمول قابل تنظیم", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
      Text(
        text = "فرمول پیش‌فرض: نرخ عادی = حقوق پایه ÷ ۲۲۰ | اضافه‌کاری = نرخ عادی × ۱٫۴ | درآمد روزانه = (ساعات عادی × نرخ عادی) + (اضافه‌کاری × نرخ اضافه‌کاری)",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      DecimalField("حقوق پایه ماهانه (ریال)", baseSalary) { baseSalary = it }
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        DecimalField("ساعات استاندارد ماه", stdHours, Modifier.weight(1f)) { stdHours = it }
        DecimalField("روزهای کاری ماه", workingDays, Modifier.weight(1f)) { workingDays = it.filter(Char::isDigit) }
      }
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        DecimalField("ضریب اضافه‌کاری", otMult, Modifier.weight(1f)) { otMult = it }
        DecimalField("ضریب تعطیل‌کاری", holidayMult, Modifier.weight(1f)) { holidayMult = it }
      }
      DecimalField("ضریب حق شیفت", shiftMult) { shiftMult = it }
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text("وارد کردن دستی نرخ ساعتی عادی")
        Switch(checked = useCustomRate, onCheckedChange = { useCustomRate = it })
      }
      if (useCustomRate) {
        DecimalField("نرخ ساعتی دستی (ریال)", customRate) { customRate = it }
      }
      Button(
        onClick = {
          onSave(
            config.copy(
              baseSalaryRial = baseSalary.ifBlank { "0" },
              standardMonthlyHours = stdHours.ifBlank { "220" },
              overtimeMultiplier = otMult.ifBlank { "1.4" },
              holidayMultiplier = holidayMult.ifBlank { "1.4" },
              shiftMultiplier = shiftMult.ifBlank { "1.1" },
              useCustomHourlyRate = useCustomRate,
              customHourlyRateRial = customRate.ifBlank { "0" },
              workingDaysInMonth = (workingDays.toIntOrNull() ?: 26).coerceIn(1, 31),
            )
          )
        },
        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_salary_base"),
      ) {
        Text("ذخیره اطلاعات پایه")
      }
    }
  }
}

@Composable
private fun BenefitsEditorCard(
  config: MonthlySalaryConfigEntity,
  cornerRadiusDp: Int,
  onSave: (MonthlySalaryConfigEntity) -> Unit,
) {
  var overtimeOverride by remember(config.monthKey, config.manualOvertimeOverrideRial) { mutableStateOf(config.manualOvertimeOverrideRial) }
  var housing by remember(config.monthKey, config.housingAllowance) { mutableStateOf(config.housingAllowance) }
  var food by remember(config.monthKey, config.foodAllowance) { mutableStateOf(config.foodAllowance) }
  var child by remember(config.monthKey, config.childAllowance) { mutableStateOf(config.childAllowance) }
  var subsidies by remember(config.monthKey, config.subsidies) { mutableStateOf(config.subsidies) }
  var shiftAllow by remember(config.monthKey, config.shiftAllowance) { mutableStateOf(config.shiftAllowance) }
  var bonus by remember(config.monthKey, config.bonus) { mutableStateOf(config.bonus) }
  var eid by remember(config.monthKey, config.eidBonus) { mutableStateOf(config.eidBonus) }
  var severance by remember(config.monthKey, config.severancePay) { mutableStateOf(config.severancePay) }
  var mission by remember(config.monthKey, config.missionAllowance) { mutableStateOf(config.missionAllowance) }
  var other by remember(config.monthKey, config.otherBenefits) { mutableStateOf(config.otherBenefits) }

  Card(
    shape = RoundedCornerShape(cornerRadiusDp.dp),
    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Text("مزایا (ریال)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
      DecimalField("اضافه‌کاری دستی (خالی = محاسبه خودکار از کارکرد)", overtimeOverride) { overtimeOverride = it }
      DecimalField("حق مسکن", housing) { housing = it }
      DecimalField("بن خواربار", food) { food = it }
      DecimalField("حق اولاد", child) { child = it }
      DecimalField("کمک‌هزینه‌ها", subsidies) { subsidies = it }
      DecimalField("حق شیفت", shiftAllow) { shiftAllow = it }
      DecimalField("پاداش", bonus) { bonus = it }
      DecimalField("عیدی", eid) { eid = it }
      DecimalField("سنوات", severance) { severance = it }
      DecimalField("مأموریت", mission) { mission = it }
      DecimalField("سایر مزایا", other) { other = it }

      Button(
        onClick = {
          onSave(
            config.copy(
              manualOvertimeOverrideRial = overtimeOverride.trim(),
              housingAllowance = housing.ifBlank { "0" },
              foodAllowance = food.ifBlank { "0" },
              childAllowance = child.ifBlank { "0" },
              subsidies = subsidies.ifBlank { "0" },
              shiftAllowance = shiftAllow.ifBlank { "0" },
              bonus = bonus.ifBlank { "0" },
              eidBonus = eid.ifBlank { "0" },
              severancePay = severance.ifBlank { "0" },
              missionAllowance = mission.ifBlank { "0" },
              otherBenefits = other.ifBlank { "0" },
            )
          )
        },
        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_salary_benefits"),
      ) {
        Text("ذخیره مزایا")
      }
    }
  }
}

@Composable
private fun DeductionsEditorCard(
  config: MonthlySalaryConfigEntity,
  cornerRadiusDp: Int,
  onSave: (MonthlySalaryConfigEntity) -> Unit,
) {
  var ssVal by remember(config.monthKey, config.socialSecurityValue) { mutableStateOf(config.socialSecurityValue) }
  var ssPct by remember(config.monthKey, config.socialSecurityIsPercent) { mutableStateOf(config.socialSecurityIsPercent) }
  var supVal by remember(config.monthKey, config.supplementaryInsuranceValue) { mutableStateOf(config.supplementaryInsuranceValue) }
  var supPct by remember(config.monthKey, config.supplementaryInsuranceIsPercent) { mutableStateOf(config.supplementaryInsuranceIsPercent) }
  var fundVal by remember(config.monthKey, config.companyFundValue) { mutableStateOf(config.companyFundValue) }
  var fundPct by remember(config.monthKey, config.companyFundIsPercent) { mutableStateOf(config.companyFundIsPercent) }
  var absVal by remember(config.monthKey, config.absenceDeductionValue) { mutableStateOf(config.absenceDeductionValue) }
  var absPct by remember(config.monthKey, config.absenceDeductionIsPercent) { mutableStateOf(config.absenceDeductionIsPercent) }
  var lateVal by remember(config.monthKey, config.latenessDeductionValue) { mutableStateOf(config.latenessDeductionValue) }
  var latePct by remember(config.monthKey, config.latenessDeductionIsPercent) { mutableStateOf(config.latenessDeductionIsPercent) }
  var advVal by remember(config.monthKey, config.advanceSalaryValue) { mutableStateOf(config.advanceSalaryValue) }
  var advPct by remember(config.monthKey, config.advanceSalaryIsPercent) { mutableStateOf(config.advanceSalaryIsPercent) }
  var loanVal by remember(config.monthKey, config.loanInstallmentValue) { mutableStateOf(config.loanInstallmentValue) }
  var loanPct by remember(config.monthKey, config.loanInstallmentIsPercent) { mutableStateOf(config.loanInstallmentIsPercent) }
  var othVal by remember(config.monthKey, config.otherDeductionsValue) { mutableStateOf(config.otherDeductionsValue) }
  var othPct by remember(config.monthKey, config.otherDeductionsIsPercent) { mutableStateOf(config.otherDeductionsIsPercent) }

  Card(
    shape = RoundedCornerShape(cornerRadiusDp.dp),
    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Text("کسورات (تعیین دستی مبلغ یا درصد از پایه)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
      DeductionInputRow("بیمه تأمین اجتماعی", ssVal, ssPct, { ssVal = it }, { ssPct = it })
      DeductionInputRow("بیمه تکمیلی", supVal, supPct, { supVal = it }, { supPct = it })
      DeductionInputRow("صندوق شرکت", fundVal, fundPct, { fundVal = it }, { fundPct = it })
      DeductionInputRow("کسر غیبت", absVal, absPct, { absVal = it }, { absPct = it })
      DeductionInputRow("کسر تأخیر", lateVal, latePct, { lateVal = it }, { latePct = it })
      DeductionInputRow("مساعده", advVal, advPct, { advVal = it }, { advPct = it })
      DeductionInputRow("وام و اقساط", loanVal, loanPct, { loanVal = it }, { loanPct = it })
      DeductionInputRow("سایر کسورات", othVal, othPct, { othVal = it }, { othPct = it })

      Button(
        onClick = {
          onSave(
            config.copy(
              socialSecurityValue = ssVal.ifBlank { "0" },
              socialSecurityIsPercent = ssPct,
              supplementaryInsuranceValue = supVal.ifBlank { "0" },
              supplementaryInsuranceIsPercent = supPct,
              companyFundValue = fundVal.ifBlank { "0" },
              companyFundIsPercent = fundPct,
              absenceDeductionValue = absVal.ifBlank { "0" },
              absenceDeductionIsPercent = absPct,
              latenessDeductionValue = lateVal.ifBlank { "0" },
              latenessDeductionIsPercent = latePct,
              advanceSalaryValue = advVal.ifBlank { "0" },
              advanceSalaryIsPercent = advPct,
              loanInstallmentValue = loanVal.ifBlank { "0" },
              loanInstallmentIsPercent = loanPct,
              otherDeductionsValue = othVal.ifBlank { "0" },
              otherDeductionsIsPercent = othPct,
            )
          )
        },
        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_salary_deductions"),
      ) {
        Text("ذخیره کسورات")
      }
    }
  }
}

@Composable
private fun DeductionInputRow(
  label: String,
  value: String,
  isPercent: Boolean,
  onValueChange: (String) -> Unit,
  onTogglePercent: (Boolean) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    DecimalField(label, value, Modifier.weight(1f), onValueChange)
    FilterChip(
      selected = isPercent,
      onClick = { onTogglePercent(!isPercent) },
      modifier = Modifier.height(48.dp),
      label = { Text(if (isPercent) "درصد ٪" else "ریال") },
    )
  }
}

@Composable
private fun CustomItemsListCard(
  title: String,
  items: List<com.example.data.local.entity.CustomSalaryItemEntity>,
  cornerRadiusDp: Int,
  onDelete: (Long) -> Unit,
) {
  Card(
    shape = RoundedCornerShape(cornerRadiusDp.dp),
    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
      items.forEach { item ->
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column {
            Text(item.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text(
              text =
                if (item.isPercentage) "${PersianDigits.convert(item.valueStr)}٪ از حقوق پایه"
                else "${PersianDigits.convert(item.valueStr)} ریال",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
            )
          }
          IconButton(onClick = { onDelete(item.id) }) {
            Icon(Icons.Rounded.Delete, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error)
          }
        }
      }
    }
  }
}

@Composable
private fun DecimalField(
  label: String,
  value: String,
  modifier: Modifier = Modifier.fillMaxWidth(),
  onValueChange: (String) -> Unit,
) {
  OutlinedTextField(
    value = value,
    onValueChange = { raw ->
      onValueChange(raw.filter { it.isDigit() || it == '.' })
    },
    label = { Text(label) },
    singleLine = true,
    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
    modifier = modifier,
  )
}

@Composable
private fun AddCustomSalaryItemDialog(
  isBenefit: Boolean,
  onAdd: (String, String, Boolean) -> Unit,
  onDismiss: () -> Unit,
) {
  var title by remember { mutableStateOf("") }
  var value by remember { mutableStateOf("") }
  var isPercent by remember { mutableStateOf(false) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (isBenefit) "افزودن مزیت جدید" else "افزودن کسر جدید") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان") })
        DecimalField(if (isPercent) "درصد از حقوق پایه" else "مبلغ (ریال)", value) { value = it }
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text("محاسبه درصدی از حقوق پایه")
          Switch(checked = isPercent, onCheckedChange = { isPercent = it })
        }
      }
    },
    confirmButton = {
      Button(onClick = { onAdd(title, value, isPercent) }) { Text("افزودن") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } },
  )
}
