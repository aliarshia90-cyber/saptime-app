package com.example.feature.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.attendance.AttendanceCalculator
import com.example.core.attendance.DailyAttendanceMetrics
import com.example.core.attendance.PeriodAttendanceSummary
import com.example.core.calendar.JalaliCalendar
import com.example.core.calendar.JalaliDate
import com.example.core.payroll.PayrollBreakdown
import com.example.core.payroll.PayrollCalculator
import com.example.data.local.SabttimeDatabase
import com.example.data.local.entity.AttendanceRecordEntity
import com.example.data.local.entity.AttendanceStatus
import com.example.data.local.entity.CustomSalaryItemEntity
import com.example.data.local.entity.LeaveRecordEntity
import com.example.data.local.entity.MonthlySalaryConfigEntity
import com.example.data.local.entity.WorkShiftEntity
import com.example.data.repository.SabttimeOfflineRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeDashboardData(
  val today: JalaliDate = JalaliCalendar.today(),
  val todayRecord: AttendanceRecordEntity? = null,
  val todayMetrics: DailyAttendanceMetrics? = null,
  val todayStatus: AttendanceStatus? = null,
  val monthSummary: PeriodAttendanceSummary =
    PeriodAttendanceSummary(0, 0, 0, 0, 0, 0, 0, 0, 0, 0.0, 0.0, 0.0, 0.0, 0.0),
  val payroll: PayrollBreakdown? = null,
  val workingDaysConfigured: Int = 26,
  val monthLeaves: List<LeaveRecordEntity> = emptyList(),
)

class HomeViewModel(application: Application) : AndroidViewModel(application) {
  private val repository = SabttimeOfflineRepository(SabttimeDatabase.getInstance(application))
  private val today = JalaliCalendar.today()

  init {
    viewModelScope.launch {
      repository.ensureInitialDefaults()
      repository.getOrCreateSalaryConfig(today.monthKey, today.year, today.month)
    }
  }

  val dashboardData: StateFlow<HomeDashboardData> =
    combine(
        repository.observeMonthAttendance(today.year, today.month),
        repository.observeMonthLeaves(today.year, today.month),
        repository.allShifts,
        repository.observeSalaryConfig(today.monthKey),
        repository.observeCustomSalaryItems(today.monthKey),
      ) { records: List<AttendanceRecordEntity>,
          leaves: List<LeaveRecordEntity>,
          shifts: List<WorkShiftEntity>,
          configOpt: MonthlySalaryConfigEntity?,
          customItems: List<CustomSalaryItemEntity> ->
        val shiftsById = shifts.associateBy { it.id }
        val defaultShift = shifts.firstOrNull { it.isDefault } ?: shifts.firstOrNull()
        val todayRec = records.firstOrNull { it.dateKey == today.dateKey }
        val todayMetrics =
          todayRec?.let {
            AttendanceCalculator.calculateDailyMetrics(it, shiftsById[it.shiftId] ?: defaultShift)
          }
        val todayStatus =
          todayRec?.status?.let { runCatching { AttendanceStatus.valueOf(it) }.getOrNull() }

        val config =
          configOpt
            ?: MonthlySalaryConfigEntity(
              monthKey = today.monthKey,
              jalaliYear = today.year,
              jalaliMonth = today.month,
            )
        val weekKeys = AttendanceCalculator.persianWeekDateKeys(today)
        val summary = AttendanceCalculator.summarize(records, leaves, shiftsById)
        val payroll =
          PayrollCalculator.calculate(
            config = config,
            customItems = customItems,
            monthAttendance = records,
            shiftsById = shiftsById,
            todayDateKey = today.dateKey,
            weekDateKeys = weekKeys,
          )

        HomeDashboardData(
          today = today,
          todayRecord = todayRec,
          todayMetrics = todayMetrics,
          todayStatus = todayStatus,
          monthSummary = summary,
          payroll = payroll,
          workingDaysConfigured = config.workingDaysInMonth,
          monthLeaves = leaves,
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HomeDashboardData(),
      )
}
