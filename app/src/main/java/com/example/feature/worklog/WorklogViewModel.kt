package com.example.feature.worklog

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.attendance.AttendanceCalculator
import com.example.core.attendance.DailyAttendanceMetrics
import com.example.core.attendance.PeriodAttendanceSummary
import com.example.core.calendar.JalaliCalendar
import com.example.core.calendar.JalaliDate
import com.example.data.local.SabttimeDatabase
import com.example.data.local.entity.AttendanceRecordEntity
import com.example.data.local.entity.AttendanceStatus
import com.example.data.local.entity.LeaveRecordEntity
import com.example.data.local.entity.LeaveType
import com.example.data.local.entity.WorkShiftEntity
import com.example.data.repository.SabttimeOfflineRepository
import java.util.Calendar
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class WorklogTab(val titleFa: String) {
  ATTENDANCE("ثبت کارکرد"),
  HISTORY("گزارش و تاریخچه"),
  SHIFTS("شیفت‌ها"),
  LEAVES("مرخصی‌ها"),
}

enum class ReportPeriodFilter(val titleFa: String) {
  DAILY("روزانه"),
  WEEKLY("هفتگی"),
  MONTHLY("ماهانه"),
}

data class WorklogUiState(
  val selectedDate: JalaliDate = JalaliCalendar.today(),
  val selectedTab: WorklogTab = WorklogTab.ATTENDANCE,
  val periodFilter: ReportPeriodFilter = ReportPeriodFilter.MONTHLY,
  val shifts: List<WorkShiftEntity> = emptyList(),
  val allRecords: List<AttendanceRecordEntity> = emptyList(),
  val allLeaves: List<LeaveRecordEntity> = emptyList(),
  val selectedRecord: AttendanceRecordEntity? = null,
  val selectedDayMetrics: DailyAttendanceMetrics? = null,
  val filteredRecords: List<AttendanceRecordEntity> = emptyList(),
  val periodSummary: PeriodAttendanceSummary =
    PeriodAttendanceSummary(0, 0, 0, 0, 0, 0, 0, 0, 0, 0.0, 0.0, 0.0, 0.0, 0.0),
  val allTimeLeaveSummary: PeriodAttendanceSummary =
    PeriodAttendanceSummary(0, 0, 0, 0, 0, 0, 0, 0, 0, 0.0, 0.0, 0.0, 0.0, 0.0),
)

class WorklogViewModel(application: Application) : AndroidViewModel(application) {
  private val repository = SabttimeOfflineRepository(SabttimeDatabase.getInstance(application))

  private val selectedDateFlow = MutableStateFlow(JalaliCalendar.today())
  private val selectedTabFlow = MutableStateFlow(WorklogTab.ATTENDANCE)
  private val periodFilterFlow = MutableStateFlow(ReportPeriodFilter.MONTHLY)

  init {
    viewModelScope.launch { repository.ensureInitialDefaults() }
  }

  val uiState: StateFlow<WorklogUiState> =
    combine(
        selectedDateFlow,
        selectedTabFlow,
        periodFilterFlow,
        repository.allShifts,
        repository.allAttendance,
        repository.allLeaves,
      ) { args ->
        val date = args[0] as JalaliDate
        val tab = args[1] as WorklogTab
        val filter = args[2] as ReportPeriodFilter
        @Suppress("UNCHECKED_CAST")
        val shifts = args[3] as List<WorkShiftEntity>
        @Suppress("UNCHECKED_CAST")
        val records = args[4] as List<AttendanceRecordEntity>
        @Suppress("UNCHECKED_CAST")
        val leaves = args[5] as List<LeaveRecordEntity>

        val shiftsById = shifts.associateBy { it.id }
        val defaultShift = shifts.firstOrNull { it.isDefault } ?: shifts.firstOrNull()
        val selectedRecord = records.firstOrNull { it.dateKey == date.dateKey }
        val selectedMetrics =
          selectedRecord?.let {
            AttendanceCalculator.calculateDailyMetrics(it, shiftsById[it.shiftId] ?: defaultShift)
          }

        val weekKeys = AttendanceCalculator.persianWeekDateKeys(date)
        val filteredRecords =
          when (filter) {
            ReportPeriodFilter.DAILY -> records.filter { it.dateKey == date.dateKey }
            ReportPeriodFilter.WEEKLY -> records.filter { it.dateKey in weekKeys }
            ReportPeriodFilter.MONTHLY ->
              records.filter { it.jalaliYear == date.year && it.jalaliMonth == date.month }
          }
        val filteredLeaves =
          when (filter) {
            ReportPeriodFilter.DAILY -> leaves.filter { it.dateKey == date.dateKey }
            ReportPeriodFilter.WEEKLY -> leaves.filter { it.dateKey in weekKeys }
            ReportPeriodFilter.MONTHLY ->
              leaves.filter { it.jalaliYear == date.year && it.jalaliMonth == date.month }
          }

        val periodSummary = AttendanceCalculator.summarize(filteredRecords, filteredLeaves, shiftsById)
        val allLeaveSummary = AttendanceCalculator.summarize(emptyList(), leaves, shiftsById)

        WorklogUiState(
          selectedDate = date,
          selectedTab = tab,
          periodFilter = filter,
          shifts = shifts,
          allRecords = records,
          allLeaves = leaves,
          selectedRecord = selectedRecord,
          selectedDayMetrics = selectedMetrics,
          filteredRecords = filteredRecords,
          periodSummary = periodSummary,
          allTimeLeaveSummary = allLeaveSummary,
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = WorklogUiState(),
      )

  fun selectTab(tab: WorklogTab) {
    selectedTabFlow.value = tab
  }

  fun selectPeriodFilter(filter: ReportPeriodFilter) {
    periodFilterFlow.value = filter
  }

  fun shiftSelectedDate(deltaDays: Int) {
    val cur = selectedDateFlow.value
    val (gy, gm, gd) = JalaliCalendar.jalaliToGregorian(cur.year, cur.month, cur.day)
    val cal =
      Calendar.getInstance().apply {
        set(Calendar.YEAR, gy)
        set(Calendar.MONTH, gm - 1)
        set(Calendar.DAY_OF_MONTH, gd)
        add(Calendar.DAY_OF_MONTH, deltaDays)
      }
    selectedDateFlow.value = JalaliCalendar.today(cal)
  }

  fun jumpToToday() {
    selectedDateFlow.value = JalaliCalendar.today()
  }

  fun selectDateKey(dateKey: String) {
    val parsed = JalaliCalendar.parseDateKey(dateKey) ?: return
    selectedDateFlow.value = JalaliCalendar.fromJalali(parsed.first, parsed.second, parsed.third)
    selectedTabFlow.value = WorklogTab.ATTENDANCE
  }

  fun stampCurrentTime(field: AttendanceTimeField) {
    val cal = Calendar.getInstance()
    val minuteOfDay = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    updateTimeField(field, minuteOfDay, isManual = false)
  }

  fun updateTimeField(field: AttendanceTimeField, minuteOfDay: Int?, isManual: Boolean = true) {
    viewModelScope.launch {
      val state = uiState.value
      val date = state.selectedDate
      val defaultShiftId =
        state.shifts.firstOrNull { it.isDefault }?.id ?: state.shifts.firstOrNull()?.id ?: 1L
      val existing =
        repository.getAttendance(date.dateKey)
          ?: AttendanceRecordEntity(
            dateKey = date.dateKey,
            jalaliYear = date.year,
            jalaliMonth = date.month,
            jalaliDay = date.day,
            shiftId = defaultShiftId,
          )
      val updated =
        when (field) {
          AttendanceTimeField.CHECK_IN -> existing.copy(checkInMinute = minuteOfDay)
          AttendanceTimeField.BREAK_START -> existing.copy(breakStartMinute = minuteOfDay)
          AttendanceTimeField.BREAK_END -> existing.copy(breakEndMinute = minuteOfDay)
          AttendanceTimeField.CHECK_OUT -> existing.copy(checkOutMinute = minuteOfDay)
        }.copy(
          status = AttendanceStatus.PRESENT.name,
          isManualOverride = existing.isManualOverride || isManual,
          updatedAt = System.currentTimeMillis(),
        )
      repository.saveAttendance(updated)
    }
  }

  fun updateAttendanceMeta(shiftId: Long, status: AttendanceStatus, note: String) {
    viewModelScope.launch {
      val date = uiState.value.selectedDate
      val existing =
        repository.getAttendance(date.dateKey)
          ?: AttendanceRecordEntity(
            dateKey = date.dateKey,
            jalaliYear = date.year,
            jalaliMonth = date.month,
            jalaliDay = date.day,
            shiftId = shiftId,
          )
      repository.saveAttendance(
        existing.copy(
          shiftId = shiftId,
          status = status.name,
          note = note.trim(),
          isManualOverride = true,
          updatedAt = System.currentTimeMillis(),
        )
      )
    }
  }

  fun deleteAttendanceRecord(dateKey: String) {
    viewModelScope.launch { repository.deleteAttendance(dateKey) }
  }

  fun saveShift(
    id: Long,
    name: String,
    startMinute: Int,
    endMinute: Int,
    breakAllowed: Int,
    graceLate: Int,
    isOvernight: Boolean,
  ) {
    if (name.isBlank()) return
    viewModelScope.launch {
      val existingDefault = uiState.value.shifts.none { it.isDefault }
      repository.saveShift(
        WorkShiftEntity(
          id = id,
          name = name.trim(),
          startMinuteOfDay = startMinute,
          endMinuteOfDay = endMinute,
          breakAllowedMinutes = breakAllowed.coerceAtLeast(0),
          graceLateMinutes = graceLate.coerceAtLeast(0),
          isOvernight = isOvernight,
          isDefault = existingDefault || (id != 0L && uiState.value.shifts.firstOrNull { it.id == id }?.isDefault == true),
        )
      )
    }
  }

  fun setDefaultShift(shiftId: Long) {
    viewModelScope.launch { repository.setDefaultShift(shiftId) }
  }

  fun deleteShift(shiftId: Long) {
    viewModelScope.launch { repository.deleteShift(shiftId) }
  }

  fun addLeave(
    date: JalaliDate,
    type: LeaveType,
    hoursCount: Double,
    daysCount: Double,
    startMinute: Int?,
    endMinute: Int?,
    reason: String,
  ) {
    viewModelScope.launch {
      repository.addLeave(
        LeaveRecordEntity(
          dateKey = date.dateKey,
          jalaliYear = date.year,
          jalaliMonth = date.month,
          jalaliDay = date.day,
          leaveType = type.name,
          hoursCount = if (type.isHourly) hoursCount else daysCount * 8.0,
          daysCount = if (type.isHourly) hoursCount / 8.0 else daysCount,
          startMinute = startMinute,
          endMinute = endMinute,
          reason = reason.trim(),
        )
      )
      // For full-day leaves, also mark the attendance status if no attendance record exists yet
      if (!type.isHourly && repository.getAttendance(date.dateKey) == null) {
        val defaultShiftId =
          uiState.value.shifts.firstOrNull { it.isDefault }?.id ?: 1L
        repository.saveAttendance(
          AttendanceRecordEntity(
            dateKey = date.dateKey,
            jalaliYear = date.year,
            jalaliMonth = date.month,
            jalaliDay = date.day,
            shiftId = defaultShiftId,
            status = AttendanceStatus.LEAVE.name,
            note = type.titleFa + if (reason.isNotBlank()) " — ${reason.trim()}" else "",
          )
        )
      }
    }
  }

  fun deleteLeave(leaveId: Long) {
    viewModelScope.launch { repository.deleteLeave(leaveId) }
  }
}

enum class AttendanceTimeField(val titleFa: String) {
  CHECK_IN("ساعت ورود"),
  BREAK_START("شروع استراحت"),
  BREAK_END("پایان استراحت"),
  CHECK_OUT("ساعت خروج"),
}
