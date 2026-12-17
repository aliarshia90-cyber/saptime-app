package com.example.feature.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.alarm.SabttimeAlarmScheduler
import com.example.core.attendance.AttendanceCalculator
import com.example.core.attendance.DailyAttendanceMetrics
import com.example.core.attendance.PeriodAttendanceSummary
import com.example.core.calendar.CalendarOccasion
import com.example.core.calendar.IranHolidays
import com.example.core.calendar.JalaliCalendar
import com.example.core.calendar.JalaliDate
import com.example.core.payroll.PayrollBreakdown
import com.example.core.payroll.PayrollCalculator
import com.example.core.prayer.PrayerTimes
import com.example.core.prayer.PrayerTimesCalculator
import com.example.data.local.SabttimeDatabase
import com.example.data.local.entity.AttendanceRecordEntity
import com.example.data.local.entity.AttendanceStatus
import com.example.data.local.entity.CalendarEventEntity
import com.example.data.local.entity.CustomSalaryItemEntity
import com.example.data.local.entity.LeaveRecordEntity
import com.example.data.local.entity.MonthlySalaryConfigEntity
import com.example.data.local.entity.PrayerSettingsEntity
import com.example.data.local.entity.WorkShiftEntity
import com.example.data.repository.SabttimeOfflineRepository
import java.util.Calendar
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
  val defaultShift: WorkShiftEntity? = null,
  val monthSummary: PeriodAttendanceSummary =
    PeriodAttendanceSummary(0, 0, 0, 0, 0, 0, 0, 0, 0, 0.0, 0.0, 0.0, 0.0, 0.0),
  val payroll: PayrollBreakdown? = null,
  val workingDaysConfigured: Int = 26,
  val monthLeaves: List<LeaveRecordEntity> = emptyList(),
  val todayHolidays: List<CalendarOccasion> = emptyList(),
  val todayEvents: List<CalendarEventEntity> = emptyList(),
  val prayerSettings: PrayerSettingsEntity = PrayerSettingsEntity(),
  val todayPrayerTimes: PrayerTimes =
    PrayerTimesCalculator.calculate(JalaliCalendar.today(), PrayerSettingsEntity()),
)

enum class QuickAttendanceAction {
  CHECK_IN_NOW,
  CHECK_OUT_NOW,
  TOGGLE_BREAK_NOW,
}

class HomeViewModel(application: Application) : AndroidViewModel(application) {
  private val appContext = application.applicationContext
  private val repository = SabttimeOfflineRepository(SabttimeDatabase.getInstance(application))
  private val today = JalaliCalendar.today()

  init {
    viewModelScope.launch {
      repository.ensureInitialDefaults()
      repository.getOrCreateSalaryConfig(today.monthKey, today.year, today.month)
    }
  }

  private val attendanceAndCalendarFlow =
    combine(
      repository.observeMonthAttendance(today.year, today.month),
      repository.observeMonthLeaves(today.year, today.month),
      repository.allShifts,
      repository.observeMonthEvents(today.year, today.month),
    ) { records, leaves, shifts, events ->
      Quad(records, leaves, shifts, events)
    }

  private val financeAndPrayerFlow =
    combine(
      repository.observeSalaryConfig(today.monthKey),
      repository.observeCustomSalaryItems(today.monthKey),
      repository.prayerSettings,
    ) { cfg, items, prayer ->
      Triple(cfg, items, prayer)
    }

  val dashboardData: StateFlow<HomeDashboardData> =
    combine(attendanceAndCalendarFlow, financeAndPrayerFlow) { (records, leaves, shifts, events), (configOpt, customItems, prayerOpt) ->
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

        val prayerSettings = prayerOpt ?: PrayerSettingsEntity()
        val prayerTimes = PrayerTimesCalculator.calculate(today, prayerSettings)
        val holidays = IranHolidays.getOccasions(today)
        val todayEvents = events.filter { it.jalaliDay == today.day }

        HomeDashboardData(
          today = today,
          todayRecord = todayRec,
          todayMetrics = todayMetrics,
          todayStatus = todayStatus,
          defaultShift = defaultShift,
          monthSummary = summary,
          payroll = payroll,
          workingDaysConfigured = config.workingDaysInMonth,
          monthLeaves = leaves,
          todayHolidays = holidays,
          todayEvents = todayEvents,
          prayerSettings = prayerSettings,
          todayPrayerTimes = prayerTimes,
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HomeDashboardData(),
      )

  fun performQuickAttendance(action: QuickAttendanceAction) {
    viewModelScope.launch {
      repository.ensureInitialDefaults()
      val state = dashboardData.value
      val nowCal = Calendar.getInstance()
      val nowMin = nowCal.get(Calendar.HOUR_OF_DAY) * 60 + nowCal.get(Calendar.MINUTE)
      val shiftId = state.todayRecord?.shiftId ?: state.defaultShift?.id ?: 1L
      val base =
        state.todayRecord
          ?: AttendanceRecordEntity(
            dateKey = today.dateKey,
            jalaliYear = today.year,
            jalaliMonth = today.month,
            jalaliDay = today.day,
            shiftId = shiftId,
            status = AttendanceStatus.PRESENT.name,
          )
      val updated =
        when (action) {
          QuickAttendanceAction.CHECK_IN_NOW ->
            base.copy(checkInMinute = nowMin, status = AttendanceStatus.PRESENT.name, updatedAt = System.currentTimeMillis())
          QuickAttendanceAction.CHECK_OUT_NOW ->
            base.copy(checkOutMinute = nowMin, status = AttendanceStatus.PRESENT.name, updatedAt = System.currentTimeMillis())
          QuickAttendanceAction.TOGGLE_BREAK_NOW ->
            if (base.breakStartMinute == null || base.breakEndMinute != null) {
              base.copy(breakStartMinute = nowMin, breakEndMinute = null, updatedAt = System.currentTimeMillis())
            } else {
              base.copy(breakEndMinute = nowMin, updatedAt = System.currentTimeMillis())
            }
        }
      repository.saveAttendance(updated)
    }
  }

  fun updateQuickPrayerToggle(transform: (PrayerSettingsEntity) -> PrayerSettingsEntity) {
    viewModelScope.launch {
      val updated = transform(dashboardData.value.prayerSettings)
      repository.savePrayerSettings(updated)
      SabttimeAlarmScheduler.syncAllAlarms(appContext, updated)
    }
  }

  private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)
}
