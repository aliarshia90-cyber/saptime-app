package com.example.feature.reports

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.calendar.JalaliCalendar
import com.example.core.calendar.PersianDigits
import com.example.core.charts.Chart3DStyle
import com.example.core.charts.InteractiveChart3D
import com.example.core.designsystem.LocalSabttimeTheme
import com.example.core.payroll.PayrollCalculator
import com.example.ui.components.SabttimeThemedBackdrop
import com.example.ui.components.SabttimeThemedCard
import com.example.ui.navigation.SabttimeDestination

import android.content.Intent
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.example.core.export.ExportResult
import com.example.core.export.PayslipExportFormat
import com.example.core.export.PayslipExporter
import com.example.data.local.SabttimeDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@Composable
fun ReportsScreen(
  isProUnlocked: Boolean,
  onNavigate: (SabttimeDestination) -> Unit,
  onOpenProUpgrade: () -> Unit,
  onLockedProFeature: (String, String) -> Unit,
  modifier: Modifier = Modifier,
  onShowMessage: (String) -> Unit = {},
  viewModel: ReportsViewModel = viewModel(),
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val theme = LocalSabttimeTheme.current
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  var isExporting by remember { mutableStateOf(false) }
  var lastExportResult by remember { mutableStateOf<ExportResult?>(null) }

  SabttimeThemedBackdrop(theme = theme, modifier = modifier.fillMaxSize()) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 760.dp).align(Alignment.TopCenter),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // 0. Daily / Weekly / Monthly Overview Strip
      item {
        SabttimeThemedCard(
          theme = theme,
          headerBandTitle = "نمای سریع: روزانه • هفتگی • ماهانه",
        ) {
          Text(
            text = "خلاصه کارکرد و درآمد دوره‌ای",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            val zeroText = com.example.core.currency.CurrencyManager.format(java.math.BigDecimal.ZERO)
            PeriodMiniTile(
              title = "امروز (روزانه)",
              workedText = "${PersianDigits.formatMinutesAsHoursMinutes(uiState.todaySummary.totalWorkedMinutes)} س",
              subText =
                uiState.currentMonthPayroll?.let { PayrollCalculator.formatRial(it.todayDailyIncome) }
                  ?: zeroText,
              modifier = Modifier.weight(1f),
            )
            PeriodMiniTile(
              title = "هفته جاری",
              workedText = "${PersianDigits.formatMinutesAsHoursMinutes(uiState.weekSummary.totalWorkedMinutes)} س",
              subText =
                uiState.currentMonthPayroll?.let { PayrollCalculator.formatRial(it.weeklyIncome) }
                  ?: zeroText,
              modifier = Modifier.weight(1f),
            )
            PeriodMiniTile(
              title = "ماه جاری",
              workedText = "${PersianDigits.formatMinutesAsHoursMinutes(uiState.monthSummary.totalWorkedMinutes)} س",
              subText =
                uiState.currentMonthPayroll?.let { PayrollCalculator.formatRial(it.netPay) }
                  ?: zeroText,
              modifier = Modifier.weight(1f),
            )
          }
        }
      }

      // 1. Date Filter + Interactive 3D & Line Charts
      item {
        SabttimeThemedCard(
          theme = theme,
          headerBandTitle = "نمودارهای تعاملی و سه‌بعدی",
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(Icons.Rounded.FilterList, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text("فیلتر بازه زمانی گزارش و نمودار", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          }

          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            ReportDateFilter.entries.forEach { filter ->
              FilterChip(
                selected = uiState.selectedFilter == filter,
                onClick = { viewModel.selectDateFilter(filter) },
                label = { Text(filter.titleFa) },
                modifier = Modifier.testTag("report_filter_${filter.name}"),
              )
            }
          }

          HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(Icons.Rounded.BarChart, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column {
              Text(uiState.selectedChartStyle.titleFa, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
              Text(
                text = uiState.selectedChartStyle.subtitleFa + " • برای جزئیات روی نقاط/ستون‌ها لمس کنید",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Chart3DStyle.entries.forEach { style ->
              val locked = style.isPro && !isProUnlocked
              FilterChip(
                selected = uiState.selectedChartStyle == style,
                onClick = {
                  if (locked) {
                    onLockedProFeature(style.titleFa, "نمودار سه‌بعدی حرفه‌ای")
                  } else {
                    viewModel.selectChartStyle(style)
                  }
                },
                leadingIcon =
                  if (locked) {
                    {
                      Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = "قفل PRO",
                        modifier = Modifier.size(16.dp),
                      )
                    }
                  } else null,
                label = {
                  Text(if (style.isPro) "${style.titleFa} (PRO)" else "${style.titleFa} (رایگان)")
                },
                modifier = Modifier.testTag("chart_style_${style.id}"),
              )
            }
          }

          InteractiveChart3D(
            style = uiState.selectedChartStyle,
            entries = uiState.chartEntries,
            theme = theme,
            emptyMessage =
              "در بازه «${uiState.selectedFilter.titleFa}» هنوز کارکرد یا حقوقی ثبت نشده است. از بخش کارکرد یا حقوق داده ثبت کنید تا نمودار ترسیم شود.",
          )
        }
      }

      // 2. Aggregated Report Card for Active Filter
      item {
        SabttimeThemedCard(
          theme = theme,
          headerBandTitle = "خلاصه بازه: ${uiState.selectedFilter.titleFa}",
        ) {
          Text(
            text = "جزئیات آماری (${uiState.selectedFilter.titleFa})",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          ReportLine("مجموع کارکرد بازه", "${PersianDigits.formatMinutesAsHoursMinutes(uiState.filteredSummary.totalWorkedMinutes)} ساعت")
          ReportLine("اضافه‌کاری بازه", "${PersianDigits.formatMinutesAsHoursMinutes(uiState.filteredSummary.totalOvertimeMinutes)} ساعت")
          if (uiState.filteredSummary.totalHolidayMinutes > 0) {
            ReportLine("تعطیل‌کاری بازه", "${PersianDigits.formatMinutesAsHoursMinutes(uiState.filteredSummary.totalHolidayMinutes)} ساعت")
          }
          if (uiState.filteredSummary.missionDays > 0) {
            ReportLine("روزهای مأموریت", "${PersianDigits.formatInt(uiState.filteredSummary.missionDays)} روز")
          }
          ReportLine("تأخیر ورود", "${PersianDigits.formatInt(uiState.filteredSummary.totalLateMinutes)} دقیقه")
          ReportLine("تعجیل در خروج", "${PersianDigits.formatInt(uiState.filteredSummary.totalEarlyMinutes)} دقیقه")
          ReportLine("مجموع مرخصی بازه", "${PersianDigits.convert(String.format("%.2f", uiState.filteredSummary.leaveDaysCount))} روز")
          HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
          ReportLine("کارکرد هفته جاری", "${PersianDigits.formatMinutesAsHoursMinutes(uiState.weekSummary.totalWorkedMinutes)} ساعت")
          uiState.currentMonthPayroll?.let { p ->
            ReportLine("درآمد هفتگی", PayrollCalculator.formatRial(p.weeklyIncome))
            ReportLine("خالص حقوق ${uiState.currentMonthLabel}", PayrollCalculator.formatRial(p.netPay))
            ReportLine("میانگین درآمد روزانه", PayrollCalculator.formatRial(p.averageDailyIncome))
          }
        }
      }

      // 3. PRO Tools: Multi-month Smart Comparison, What-If Simulator, Extra Analytics
      item {
        ProMultiMonthComparisonCard(
          uiState = uiState,
          isProUnlocked = isProUnlocked,
          theme = theme,
          onSelectMonths = viewModel::selectCompareMonths,
          onOpenProUpgrade = onOpenProUpgrade,
        )
      }

      item {
        ProWhatIfSimulatorCard(
          uiState = uiState,
          isProUnlocked = isProUnlocked,
          theme = theme,
          onUpdateSimulator = viewModel::updateSimulator,
          onOpenProUpgrade = onOpenProUpgrade,
        )
      }

      item {
        ProExtraAnalyticsCard(
          metrics = uiState.proMetrics,
          isProUnlocked = isProUnlocked,
          theme = theme,
          onOpenProUpgrade = onOpenProUpgrade,
        )
      }

      // 4. Direct Export Actions (PDF / Excel / TXT)
      uiState.currentMonthPayroll?.let { payroll ->
        item {
          SabttimeThemedCard(theme = theme, headerBandTitle = "خروجی مستقیم گزارش ماهانه") {
            if (isExporting) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp))
                Text("در حال تولید فایل گزارش...", style = MaterialTheme.typography.bodySmall)
              }
            }
            Row(
              modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              listOf(
                PayslipExportFormat.TXT,
                PayslipExportFormat.EXCEL,
                PayslipExportFormat.PDF,
              ).forEach { format ->
                val locked = format.isPro && !isProUnlocked
                Button(
                  onClick = {
                    if (locked) {
                      onLockedProFeature("خروجی ${format.titleFa}", "گزارش و خروجی حرفه‌ای")
                    } else {
                      scope.launch {
                        isExporting = true
                        val db = SabttimeDatabase.getInstance(context)
                        val customItems = db.salaryDao().observeCustomItems(uiState.activeMonthConfig.monthKey).first()
                        val result = PayslipExporter.export(
                          context = context,
                          format = format,
                          config = uiState.activeMonthConfig,
                          customItems = customItems,
                          breakdown = payroll,
                          attendanceSummary = uiState.monthSummary,
                        )
                        lastExportResult = result
                        isExporting = false
                        onShowMessage(
                          if (result.success) "فایل ${format.titleFa} ذخیره شد"
                          else (result.errorMessage ?: "خطا در خروجی فایل")
                        )
                      }
                    }
                  },
                  modifier = Modifier.height(48.dp).testTag("reports_export_${format.name}"),
                ) {
                  Icon(
                    imageVector = if (locked) Icons.Rounded.Lock else Icons.Rounded.FileDownload,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(format.titleFa)
                }
              }
            }
            lastExportResult?.takeIf { it.success && it.uri != null }?.let { result ->
              OutlinedButton(
                onClick = {
                  val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "*/*"
                    putExtra(Intent.EXTRA_STREAM, result.uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                  }
                  runCatching {
                    context.startActivity(Intent.createChooser(shareIntent, "اشتراک‌گذاری گزارش ماهانه"))
                  }
                },
                modifier = Modifier.height(48.dp).testTag("reports_share_last_export"),
              ) {
                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("اشتراک‌گذاری آخرین خروجی (${result.format.titleFa})")
              }
            }
          }
        }
      }

      // 5. Quick Nav Actions
      item {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Button(
            onClick = { onNavigate(SabttimeDestination.WORKLOG) },
            modifier = Modifier.weight(1f).height(48.dp).testTag("reports_open_worklog"),
          ) {
            Text("جزئیات کارکرد")
          }
          OutlinedButton(
            onClick = { onNavigate(SabttimeDestination.SALARY) },
            modifier = Modifier.weight(1f).height(48.dp).testTag("reports_open_salary"),
          ) {
            Text("فیش و خروجی حقوق")
          }
        }
      }

      // 5. Saved Salary Months Archive
      if (uiState.savedMonthConfigs.isNotEmpty()) {
        item {
          Text(
            text = "آرشیو ماه‌های ثبت‌شده در حقوق (${PersianDigits.formatInt(uiState.savedMonthConfigs.size)} ماه)",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
          )
        }
        items(uiState.savedMonthConfigs, key = { it.monthKey }) { cfg ->
          SabttimeThemedCard(
            theme = theme,
            onClick = { onNavigate(SabttimeDestination.SALARY) },
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column {
                Text(
                  text = "${JalaliCalendar.monthName(cfg.jalaliMonth)} ${PersianDigits.formatInt(cfg.jalaliYear)}",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = "پایه: ${PayrollCalculator.formatRial(PayrollCalculator.parseDecimal(cfg.baseSalaryRial))}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Text(
                text = "مشاهده و اصلاح",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ReportLine(label: String, value: String) {
  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
    Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Spacer(modifier = Modifier.width(8.dp))
    Text(value, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
  }
}

@Composable
private fun PeriodMiniTile(
  title: String,
  workedText: String,
  subText: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
      )
      Text(
        text = workedText,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        maxLines = 1,
      )
      Text(
        text = subText,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
      )
    }
  }
}
