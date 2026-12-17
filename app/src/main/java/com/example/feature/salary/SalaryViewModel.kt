package com.example.feature.salary

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.attendance.AttendanceCalculator
import com.example.core.attendance.PeriodAttendanceSummary
import com.example.core.calendar.JalaliCalendar
import com.example.core.edition.EditionConfig
import com.example.core.export.ExportResult
import com.example.core.export.PayslipExportFormat
import com.example.core.export.PayslipExporter
import com.example.core.payroll.PayrollBreakdown
import com.example.core.payroll.PayrollCalculator
import com.example.data.local.SabttimeDatabase
import com.example.data.local.entity.CustomSalaryItemEntity
import com.example.data.local.entity.MonthlySalaryConfigEntity
import com.example.data.repository.SabttimeOfflineRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class SalarySubTab(val titleFa: String) {
  SUMMARY("گزارش و فیش"),
  BASE("اطلاعات پایه"),
  BENEFITS("مزایا"),
  DEDUCTIONS("کسورات"),
}

data class SalaryUiState(
  val selectedYear: Int = JalaliCalendar.today().year,
  val selectedMonth: Int = JalaliCalendar.today().month,
  val selectedTab: SalarySubTab = SalarySubTab.SUMMARY,
  val config: MonthlySalaryConfigEntity =
    MonthlySalaryConfigEntity(
      monthKey = JalaliCalendar.today().monthKey,
      jalaliYear = JalaliCalendar.today().year,
      jalaliMonth = JalaliCalendar.today().month,
    ),
  val customItems: List<CustomSalaryItemEntity> = emptyList(),
  val attendanceSummary: PeriodAttendanceSummary =
    PeriodAttendanceSummary(0, 0, 0, 0, 0, 0, 0, 0, 0, 0.0, 0.0, 0.0, 0.0, 0.0),
  val breakdown: PayrollBreakdown? = null,
  val isExporting: Boolean = false,
  val lastExportResult: ExportResult? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
class SalaryViewModel(application: Application) : AndroidViewModel(application) {
  private val appContext = application.applicationContext
  private val repository = SabttimeOfflineRepository(SabttimeDatabase.getInstance(application))

  private val today = JalaliCalendar.today()
  private val selectedYearMonthFlow = MutableStateFlow(today.year to today.month)
  private val selectedTabFlow = MutableStateFlow(SalarySubTab.SUMMARY)
  private val exportStateFlow = MutableStateFlow<Pair<Boolean, ExportResult?>>(false to null)

  init {
    viewModelScope.launch {
      repository.ensureInitialDefaults()
      repository.getOrCreateSalaryConfig(today.monthKey, today.year, today.month)
    }
  }

  val uiState: StateFlow<SalaryUiState> =
    selectedYearMonthFlow
      .flatMapLatest { (year, month) ->
        val monthKey = JalaliCalendar.toMonthKey(year, month)
        combine(
          selectedTabFlow,
          repository.observeSalaryConfig(monthKey),
          repository.observeCustomSalaryItems(monthKey),
          repository.observeMonthAttendance(year, month),
          repository.observeMonthLeaves(year, month),
          repository.allShifts,
          exportStateFlow,
        ) { args ->
          val tab = args[0] as SalarySubTab
          val config =
            (args[1] as MonthlySalaryConfigEntity?)
              ?: MonthlySalaryConfigEntity(
                monthKey = monthKey,
                jalaliYear = year,
                jalaliMonth = month,
              )
          @Suppress("UNCHECKED_CAST")
          val customItems = args[2] as List<CustomSalaryItemEntity>
          @Suppress("UNCHECKED_CAST")
          val attendance = args[3] as List<com.example.data.local.entity.AttendanceRecordEntity>
          @Suppress("UNCHECKED_CAST")
          val leaves = args[4] as List<com.example.data.local.entity.LeaveRecordEntity>
          @Suppress("UNCHECKED_CAST")
          val shifts = args[5] as List<com.example.data.local.entity.WorkShiftEntity>
          @Suppress("UNCHECKED_CAST")
          val exportState = args[6] as Pair<Boolean, ExportResult?>

          val shiftsById = shifts.associateBy { it.id }
          val currentToday = JalaliCalendar.today()
          val weekKeys = AttendanceCalculator.persianWeekDateKeys(currentToday)
          val attendanceSummary = AttendanceCalculator.summarize(attendance, leaves, shiftsById)
          val breakdown =
            PayrollCalculator.calculate(
              config = config,
              customItems = customItems,
              monthAttendance = attendance,
              shiftsById = shiftsById,
              todayDateKey = currentToday.dateKey,
              weekDateKeys = weekKeys,
            )

          SalaryUiState(
            selectedYear = year,
            selectedMonth = month,
            selectedTab = tab,
            config = config,
            customItems = customItems,
            attendanceSummary = attendanceSummary,
            breakdown = breakdown,
            isExporting = exportState.first,
            lastExportResult = exportState.second,
          )
        }
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SalaryUiState(),
      )

  fun selectTab(tab: SalarySubTab) {
    selectedTabFlow.value = tab
  }

  fun shiftMonth(delta: Int) {
    val (y, m) = selectedYearMonthFlow.value
    val next = if (delta < 0) JalaliCalendar.prevMonth(y, m) else JalaliCalendar.nextMonth(y, m)
    selectedYearMonthFlow.value = next
    viewModelScope.launch {
      repository.getOrCreateSalaryConfig(
        JalaliCalendar.toMonthKey(next.first, next.second),
        next.first,
        next.second,
      )
    }
  }

  fun jumpToCurrentMonth() {
    val t = JalaliCalendar.today()
    selectedYearMonthFlow.value = t.year to t.month
    viewModelScope.launch {
      repository.getOrCreateSalaryConfig(t.monthKey, t.year, t.month)
    }
  }

  fun updateConfig(transform: (MonthlySalaryConfigEntity) -> MonthlySalaryConfigEntity) {
    val current = uiState.value.config
    val updated = transform(current).copy(updatedAt = System.currentTimeMillis())
    viewModelScope.launch { repository.saveSalaryConfig(updated) }
  }

  fun addCustomItem(title: String, isBenefit: Boolean, valueStr: String, isPercentage: Boolean) {
    if (title.isBlank()) return
    val state = uiState.value
    viewModelScope.launch {
      repository.addCustomSalaryItem(
        CustomSalaryItemEntity(
          monthKey = state.config.monthKey,
          title = title.trim(),
          isBenefit = isBenefit,
          valueStr = valueStr.ifBlank { "0" },
          isPercentage = isPercentage,
        )
      )
    }
  }

  fun deleteCustomItem(id: Long) {
    viewModelScope.launch { repository.deleteCustomSalaryItem(id) }
  }

  fun exportPayslip(
    format: PayslipExportFormat,
    onProLocked: (String) -> Unit,
  ) {
    if (format.isPro && !EditionConfig.isProUnlocked) {
      onProLocked("خروجی ${format.titleFa}")
      return
    }
    val state = uiState.value
    val breakdown = state.breakdown ?: return
    viewModelScope.launch {
      exportStateFlow.value = true to null
      val res =
        PayslipExporter.export(
          context = appContext,
          format = format,
          config = state.config,
          customItems = state.customItems,
          breakdown = breakdown,
          attendanceSummary = state.attendanceSummary,
        )
      exportStateFlow.update { false to res }
    }
  }

  fun clearExportBanner() {
    exportStateFlow.value = false to null
  }
}
