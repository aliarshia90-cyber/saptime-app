package com.example.feature.reports

import android.app.Application
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.attendance.AttendanceCalculator
import com.example.core.attendance.PeriodAttendanceSummary
import com.example.core.calendar.JalaliCalendar
import com.example.core.calendar.PersianDigits
import com.example.core.designsystem.LocalSabttimeTheme
import com.example.core.payroll.PayrollBreakdown
import com.example.core.payroll.PayrollCalculator
import com.example.data.local.SabttimeDatabase
import com.example.data.local.entity.AttendanceRecordEntity
import com.example.data.local.entity.LeaveRecordEntity
import com.example.data.local.entity.MonthlySalaryConfigEntity
import com.example.data.local.entity.WorkShiftEntity
import com.example.data.repository.SabttimeOfflineRepository
import com.example.ui.navigation.SabttimeDestination
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class ReportsUiState(
  val currentMonthLabel: String = "",
  val monthSummary: PeriodAttendanceSummary =
    PeriodAttendanceSummary(0, 0, 0, 0, 0, 0, 0, 0, 0, 0.0, 0.0, 0.0, 0.0, 0.0),
  val weekSummary: PeriodAttendanceSummary =
    PeriodAttendanceSummary(0, 0, 0, 0, 0, 0, 0, 0, 0, 0.0, 0.0, 0.0, 0.0, 0.0),
  val currentMonthPayroll: PayrollBreakdown? = null,
  val savedMonthConfigs: List<MonthlySalaryConfigEntity> = emptyList(),
)

class ReportsViewModel(application: Application) : AndroidViewModel(application) {
  private val repository = SabttimeOfflineRepository(SabttimeDatabase.getInstance(application))

  val uiState: StateFlow<ReportsUiState> =
    combine(
        repository.allAttendance,
        repository.allLeaves,
        repository.allShifts,
        repository.allSalaryConfigs,
      ) { records: List<AttendanceRecordEntity>,
          leaves: List<LeaveRecordEntity>,
          shifts: List<WorkShiftEntity>,
          configs: List<MonthlySalaryConfigEntity> ->
        val today = JalaliCalendar.today()
        val shiftsById = shifts.associateBy { it.id }
        val weekKeys = AttendanceCalculator.persianWeekDateKeys(today)

        val monthRecords =
          records.filter { it.jalaliYear == today.year && it.jalaliMonth == today.month }
        val monthLeaves =
          leaves.filter { it.jalaliYear == today.year && it.jalaliMonth == today.month }

        val weekRecords = records.filter { it.dateKey in weekKeys }
        val weekLeaves = leaves.filter { it.dateKey in weekKeys }

        val monthSummary = AttendanceCalculator.summarize(monthRecords, monthLeaves, shiftsById)
        val weekSummary = AttendanceCalculator.summarize(weekRecords, weekLeaves, shiftsById)

        val curConfig =
          configs.firstOrNull { it.monthKey == today.monthKey }
            ?: MonthlySalaryConfigEntity(
              monthKey = today.monthKey,
              jalaliYear = today.year,
              jalaliMonth = today.month,
            )
        val payroll =
          PayrollCalculator.calculate(
            config = curConfig,
            customItems = emptyList(),
            monthAttendance = monthRecords,
            shiftsById = shiftsById,
            todayDateKey = today.dateKey,
            weekDateKeys = weekKeys,
          )

        ReportsUiState(
          currentMonthLabel = "${today.monthName} ${PersianDigits.formatInt(today.year)}",
          monthSummary = monthSummary,
          weekSummary = weekSummary,
          currentMonthPayroll = payroll,
          savedMonthConfigs = configs,
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ReportsUiState(),
      )
}

@Composable
fun ReportsScreen(
  onNavigate: (SabttimeDestination) -> Unit,
  modifier: Modifier = Modifier,
  viewModel: ReportsViewModel = viewModel(),
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val theme = LocalSabttimeTheme.current

  Box(
    modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 720.dp),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        ReportCard(title = "گزارش تجمیعی ${uiState.currentMonthLabel}", cornerRadiusDp = theme.cornerRadiusDp) {
          ReportLine("مجموع کارکرد ماه", "${PersianDigits.formatMinutesAsHoursMinutes(uiState.monthSummary.totalWorkedMinutes)} ساعت")
          ReportLine("اضافه‌کاری ماه", "${PersianDigits.formatMinutesAsHoursMinutes(uiState.monthSummary.totalOvertimeMinutes)} ساعت")
          ReportLine("تأخیر ماه", "${PersianDigits.formatInt(uiState.monthSummary.totalLateMinutes)} دقیقه")
          ReportLine("تعجیل در خروج ماه", "${PersianDigits.formatInt(uiState.monthSummary.totalEarlyMinutes)} دقیقه")
          ReportLine("مجموع مرخصی ماه", "${PersianDigits.convert(String.format("%.2f", uiState.monthSummary.leaveDaysCount))} روز")
          HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
          ReportLine("کارکرد هفته جاری", "${PersianDigits.formatMinutesAsHoursMinutes(uiState.weekSummary.totalWorkedMinutes)} ساعت")
          uiState.currentMonthPayroll?.let { p ->
            ReportLine("درآمد هفتگی", PayrollCalculator.formatRial(p.weeklyIncome))
            ReportLine("خالص حقوق برآوردی ماه", PayrollCalculator.formatRial(p.netPay))
            ReportLine("میانگین درآمد روزانه", PayrollCalculator.formatRial(p.averageDailyIncome))
          }
        }
      }

      item {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Button(
            onClick = { onNavigate(SabttimeDestination.WORKLOG) },
            modifier = Modifier.weight(1f).height(48.dp),
          ) {
            Text("جزئیات کارکرد")
          }
          OutlinedButton(
            onClick = { onNavigate(SabttimeDestination.SALARY) },
            modifier = Modifier.weight(1f).height(48.dp),
          ) {
            Text("فیش و خروجی حقوق")
          }
        }
      }

      if (uiState.savedMonthConfigs.isNotEmpty()) {
        item {
          Text(
            text = "آرشیو ماه‌های ثبت‌شده در حقوق (${PersianDigits.formatInt(uiState.savedMonthConfigs.size)} ماه)",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
          )
        }
        items(uiState.savedMonthConfigs, key = { it.monthKey }) { cfg ->
          Card(
            onClick = { onNavigate(SabttimeDestination.SALARY) },
            shape = RoundedCornerShape(theme.cornerRadiusDp.dp),
            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(14.dp),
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
private fun ReportCard(title: String, cornerRadiusDp: Int, content: @Composable () -> Unit) {
  Card(
    shape = RoundedCornerShape(cornerRadiusDp.dp),
    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
      content()
    }
  }
}

@Composable
private fun ReportLine(label: String, value: String) {
  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
    Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text(value, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
  }
}
