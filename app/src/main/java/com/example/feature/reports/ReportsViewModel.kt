package com.example.feature.reports

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.attendance.AttendanceCalculator
import com.example.core.attendance.PeriodAttendanceSummary
import com.example.core.calendar.JalaliCalendar
import com.example.core.calendar.JalaliDate
import com.example.core.calendar.PersianDigits
import com.example.core.charts.Chart3DEntry
import com.example.core.charts.Chart3DStyle
import com.example.core.payroll.PayrollBreakdown
import com.example.core.payroll.PayrollCalculator
import com.example.data.local.SabttimeDatabase
import com.example.data.local.entity.AttendanceRecordEntity
import com.example.data.local.entity.CustomSalaryItemEntity
import com.example.data.local.entity.LeaveRecordEntity
import com.example.data.local.entity.MonthlySalaryConfigEntity
import com.example.data.local.entity.WorkShiftEntity
import com.example.data.repository.SabttimeOfflineRepository
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

enum class ReportDateFilter(val titleFa: String, val maxDaysSpan: Int?, val monthsBack: Int) {
  YESTERDAY("دیروز", 1, 1),
  LAST_LOGGED_DAY("آخرین روز ثبت‌شده", null, 12),
  LAST_3_DAYS("۳ روز اخیر", 3, 1),
  LAST_7_DAYS("۷ روز اخیر", 7, 1),
  LAST_14_DAYS("۲ هفته اخیر", 14, 1),
  CURRENT_MONTH("ماه جاری", null, 1),
  LAST_3_MONTHS("۳ ماه اخیر", null, 3),
  LAST_6_MONTHS("۶ ماه اخیر", null, 6),
  FULL_YEAR("کل سال", null, 12),
}

data class MonthReportSnapshot(
  val monthKey: String,
  val year: Int,
  val month: Int,
  val titleFa: String,
  val summary: PeriodAttendanceSummary,
  val payroll: PayrollBreakdown,
)

data class ProAnalyticsMetrics(
  val punctualityPercent: Double,
  val avgCheckInText: String,
  val avgCheckOutText: String,
  val overtimeRatioPercent: Double,
  val effectiveHourlyNetPay: BigDecimal,
)

data class SalarySimulatorInput(
  val baseSalaryRaisePercent: Int = 0,
  val extraOvertimeHours: Int = 12,
  val overtimeMultiplierTenths: Int = 14,
  val standardMonthlyHours: Int = 220,
  val extraBonusMillionRial: Int = 0,
)

data class ReportsUiState(
  val currentMonthLabel: String = "",
  val selectedFilter: ReportDateFilter = ReportDateFilter.CURRENT_MONTH,
  val selectedChartStyle: Chart3DStyle = Chart3DStyle.FREE_LINE_CHART,
  val todaySummary: PeriodAttendanceSummary =
    PeriodAttendanceSummary(0, 0, 0, 0, 0, 0, 0, 0, 0, 0.0, 0.0, 0.0, 0.0, 0.0),
  val filteredSummary: PeriodAttendanceSummary =
    PeriodAttendanceSummary(0, 0, 0, 0, 0, 0, 0, 0, 0, 0.0, 0.0, 0.0, 0.0, 0.0),
  val weekSummary: PeriodAttendanceSummary =
    PeriodAttendanceSummary(0, 0, 0, 0, 0, 0, 0, 0, 0, 0.0, 0.0, 0.0, 0.0, 0.0),
  val monthSummary: PeriodAttendanceSummary =
    PeriodAttendanceSummary(0, 0, 0, 0, 0, 0, 0, 0, 0, 0.0, 0.0, 0.0, 0.0, 0.0),
  val currentMonthPayroll: PayrollBreakdown? = null,
  val activeMonthConfig: MonthlySalaryConfigEntity = MonthlySalaryConfigEntity("1405-01", 1405, 1),
  val savedMonthConfigs: List<MonthlySalaryConfigEntity> = emptyList(),
  val monthSnapshots: List<MonthReportSnapshot> = emptyList(),
  val compareMonthAKey: String = "",
  val compareMonthBKey: String = "",
  val chartEntries: List<Chart3DEntry> = emptyList(),
  val proMetrics: ProAnalyticsMetrics = ProAnalyticsMetrics(0.0, "—", "—", 0.0, BigDecimal.ZERO),
  val simulatorInput: SalarySimulatorInput = SalarySimulatorInput(),
)

private data class ReportRawBundle(
  val records: List<AttendanceRecordEntity>,
  val leaves: List<LeaveRecordEntity>,
  val shifts: List<WorkShiftEntity>,
  val configs: List<MonthlySalaryConfigEntity>,
  val customItems: List<CustomSalaryItemEntity>,
)

private data class ReportControlsState(
  val filter: ReportDateFilter = ReportDateFilter.CURRENT_MONTH,
  val chartStyle: Chart3DStyle = Chart3DStyle.FREE_LINE_CHART,
  val compareMonthAKey: String = "",
  val compareMonthBKey: String = "",
  val simulatorInput: SalarySimulatorInput = SalarySimulatorInput(),
)

class ReportsViewModel(application: Application) : AndroidViewModel(application) {
  private val repository = SabttimeOfflineRepository(SabttimeDatabase.getInstance(application))
  private val controls = MutableStateFlow(ReportControlsState())

  private val rawBundleFlow =
    combine(
      repository.allAttendance,
      repository.allLeaves,
      repository.allShifts,
      repository.allSalaryConfigs,
      repository.allCustomSalaryItems,
    ) { records, leaves, shifts, configs, customItems ->
      ReportRawBundle(records, leaves, shifts, configs, customItems)
    }

  val uiState: StateFlow<ReportsUiState> =
    combine(rawBundleFlow, controls) { raw, ctrl ->
        buildReportsUiState(raw, ctrl)
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ReportsUiState(),
      )

  fun selectDateFilter(filter: ReportDateFilter) {
    controls.update { it.copy(filter = filter) }
  }

  fun selectChartStyle(style: Chart3DStyle) {
    controls.update { it.copy(chartStyle = style) }
  }

  fun selectCompareMonths(monthAKey: String, monthBKey: String) {
    controls.update { it.copy(compareMonthAKey = monthAKey, compareMonthBKey = monthBKey) }
  }

  fun updateSimulator(transform: (SalarySimulatorInput) -> SalarySimulatorInput) {
    controls.update { it.copy(simulatorInput = transform(it.simulatorInput)) }
  }

  private fun buildReportsUiState(raw: ReportRawBundle, ctrl: ReportControlsState): ReportsUiState {
    val today = JalaliCalendar.today()
    val shiftsById = raw.shifts.associateBy { it.id }
    val weekKeys = AttendanceCalculator.persianWeekDateKeys(today)
    val configsByKey = raw.configs.associateBy { it.monthKey }
    val customByMonth = raw.customItems.groupBy { it.monthKey }

    val allowedMonthKeys = recentMonthKeys(today, ctrl.filter.monthsBack)
    val minOrdinal =
      ctrl.filter.maxDaysSpan?.let { span -> jalaliOrdinal(today) - (span - 1) }

    val todayOrd = jalaliOrdinal(today)
    val lastLoggedDateKey = raw.records.maxByOrNull { it.dateKey }?.dateKey

    val filteredRecords =
      raw.records.filter { rec ->
        val recOrd = jalaliOrdinal(JalaliDate(rec.jalaliYear, rec.jalaliMonth, rec.jalaliDay, 0))
        when (ctrl.filter) {
          ReportDateFilter.YESTERDAY -> recOrd == todayOrd - 1
          ReportDateFilter.LAST_LOGGED_DAY -> lastLoggedDateKey != null && rec.dateKey == lastLoggedDateKey
          ReportDateFilter.LAST_3_DAYS,
          ReportDateFilter.LAST_7_DAYS,
          ReportDateFilter.LAST_14_DAYS -> recOrd >= (minOrdinal ?: 0)
          ReportDateFilter.CURRENT_MONTH ->
            rec.jalaliYear == today.year && rec.jalaliMonth == today.month
          ReportDateFilter.FULL_YEAR -> rec.jalaliYear == today.year
          else -> "${rec.jalaliYear}-${rec.jalaliMonth.toString().padStart(2, '0')}" in allowedMonthKeys
        }
      }

    val filteredLeaves =
      raw.leaves.filter { leave ->
        val leaveOrd = jalaliOrdinal(JalaliDate(leave.jalaliYear, leave.jalaliMonth, leave.jalaliDay, 0))
        when (ctrl.filter) {
          ReportDateFilter.YESTERDAY -> leaveOrd == todayOrd - 1
          ReportDateFilter.LAST_LOGGED_DAY -> lastLoggedDateKey != null && leave.dateKey == lastLoggedDateKey
          ReportDateFilter.LAST_3_DAYS,
          ReportDateFilter.LAST_7_DAYS,
          ReportDateFilter.LAST_14_DAYS -> leaveOrd >= (minOrdinal ?: 0)
          ReportDateFilter.CURRENT_MONTH ->
            leave.jalaliYear == today.year && leave.jalaliMonth == today.month
          ReportDateFilter.FULL_YEAR -> leave.jalaliYear == today.year
          else ->
            "${leave.jalaliYear}-${leave.jalaliMonth.toString().padStart(2, '0')}" in allowedMonthKeys
        }
      }

    val todaySummary =
      AttendanceCalculator.summarize(
        raw.records.filter { it.dateKey == today.dateKey },
        raw.leaves.filter { it.dateKey == today.dateKey },
        shiftsById,
      )
    val filteredSummary = AttendanceCalculator.summarize(filteredRecords, filteredLeaves, shiftsById)
    val weekSummary =
      AttendanceCalculator.summarize(
        raw.records.filter { it.dateKey in weekKeys },
        raw.leaves.filter { it.dateKey in weekKeys },
        shiftsById,
      )
    val monthSummary =
      AttendanceCalculator.summarize(
        raw.records.filter { it.jalaliYear == today.year && it.jalaliMonth == today.month },
        raw.leaves.filter { it.jalaliYear == today.year && it.jalaliMonth == today.month },
        shiftsById,
      )

    val monthKeysInDb =
      (raw.records.map { monthKeyOf(it.jalaliYear, it.jalaliMonth) } +
          raw.configs.map { it.monthKey } +
          listOf(today.monthKey))
        .distinct()
        .sorted()

    val snapshots =
      monthKeysInDb.map { mKey ->
        val parts = mKey.split("-")
        val y = parts.getOrNull(0)?.toIntOrNull() ?: today.year
        val m = parts.getOrNull(1)?.toIntOrNull() ?: today.month
        val mRecords = raw.records.filter { it.jalaliYear == y && it.jalaliMonth == m }
        val mLeaves = raw.leaves.filter { it.jalaliYear == y && it.jalaliMonth == m }
        val cfg =
          configsByKey[mKey]
            ?: MonthlySalaryConfigEntity(monthKey = mKey, jalaliYear = y, jalaliMonth = m)
        val items = customByMonth[mKey].orEmpty()
        val sum = AttendanceCalculator.summarize(mRecords, mLeaves, shiftsById)
        val payroll =
          PayrollCalculator.calculate(
            config = cfg,
            customItems = items,
            monthAttendance = mRecords,
            shiftsById = shiftsById,
            todayDateKey = today.dateKey,
            weekDateKeys = weekKeys,
          )
        MonthReportSnapshot(
          monthKey = mKey,
          year = y,
          month = m,
          titleFa = "${JalaliCalendar.monthName(m)} ${PersianDigits.formatInt(y)}",
          summary = sum,
          payroll = payroll,
        )
      }

    val curSnapshot = snapshots.firstOrNull { it.monthKey == today.monthKey }
    val curConfig =
      configsByKey[today.monthKey]
        ?: MonthlySalaryConfigEntity(
          monthKey = today.monthKey,
          jalaliYear = today.year,
          jalaliMonth = today.month,
        )

    val resolvedA =
      ctrl.compareMonthAKey.takeIf { key -> snapshots.any { it.monthKey == key } }
        ?: snapshots.getOrNull((snapshots.size - 2).coerceAtLeast(0))?.monthKey.orEmpty()
    val resolvedB =
      ctrl.compareMonthBKey.takeIf { key -> snapshots.any { it.monthKey == key } }
        ?: snapshots.lastOrNull()?.monthKey.orEmpty()

    val chartEntries =
      buildChartEntries(
        style = ctrl.chartStyle,
        filteredRecords = filteredRecords,
        shiftsById = shiftsById,
        configsByKey = configsByKey,
        snapshots = snapshots,
        curSnapshot = curSnapshot,
        todayKey = today.dateKey,
        weekKeys = weekKeys,
      )

    val proMetrics = computeProMetrics(filteredRecords, shiftsById, curSnapshot?.payroll)

    return ReportsUiState(
      currentMonthLabel = "${today.monthName} ${PersianDigits.formatInt(today.year)}",
      selectedFilter = ctrl.filter,
      selectedChartStyle = ctrl.chartStyle,
      todaySummary = todaySummary,
      filteredSummary = filteredSummary,
      weekSummary = weekSummary,
      monthSummary = monthSummary,
      currentMonthPayroll = curSnapshot?.payroll,
      activeMonthConfig = curConfig,
      savedMonthConfigs = raw.configs,
      monthSnapshots = snapshots,
      compareMonthAKey = resolvedA,
      compareMonthBKey = resolvedB,
      chartEntries = chartEntries,
      proMetrics = proMetrics,
      simulatorInput = ctrl.simulatorInput,
    )
  }

  private fun buildChartEntries(
    style: Chart3DStyle,
    filteredRecords: List<AttendanceRecordEntity>,
    shiftsById: Map<Long, WorkShiftEntity>,
    configsByKey: Map<String, MonthlySalaryConfigEntity>,
    snapshots: List<MonthReportSnapshot>,
    curSnapshot: MonthReportSnapshot?,
    todayKey: String,
    weekKeys: Set<String>,
  ): List<Chart3DEntry> {
    val chronologicalRecords = filteredRecords.sortedBy { it.dateKey }
    return when (style) {
      Chart3DStyle.FREE_LINE_CHART,
      Chart3DStyle.ISOMETRIC_BARS,
      Chart3DStyle.PRISM_TREND_RIBBON,
      Chart3DStyle.STACKED_OVERTIME -> {
        chronologicalRecords.takeLast(14).map { rec ->
          val m = AttendanceCalculator.calculateDailyMetrics(rec, shiftsById[rec.shiftId])
          val mKey = monthKeyOf(rec.jalaliYear, rec.jalaliMonth)
          val cfg =
            configsByKey[mKey]
              ?: MonthlySalaryConfigEntity(
                monthKey = mKey,
                jalaliYear = rec.jalaliYear,
                jalaliMonth = rec.jalaliMonth,
              )
          val dayPayroll =
            PayrollCalculator.calculate(
              config = cfg,
              customItems = emptyList(),
              monthAttendance = listOf(rec),
              shiftsById = shiftsById,
              todayDateKey = todayKey,
              weekDateKeys = weekKeys,
            )
          val regHours = m.regularMinutes / 60f
          val otHours = m.overtimeMinutes / 60f
          val totalHours = m.netWorkedMinutes / 60f
          val dayIncome = dayPayroll.averageDailyIncome.toFloat()

          Chart3DEntry(
            label = "${rec.jalaliMonth}/${rec.jalaliDay}",
            primaryValue =
              when (style) {
                Chart3DStyle.PRISM_TREND_RIBBON -> dayIncome
                Chart3DStyle.STACKED_OVERTIME -> regHours
                else -> totalHours
              },
            secondaryValue = if (style == Chart3DStyle.STACKED_OVERTIME) otHours else 0f,
            detailTitle =
              "${PersianDigits.formatInt(rec.jalaliDay)} ${JalaliCalendar.monthName(rec.jalaliMonth)} ${PersianDigits.formatInt(rec.jalaliYear)}",
            detailLines =
              listOf(
                "کارکرد خالص: ${PersianDigits.formatMinutesAsHoursMinutes(m.netWorkedMinutes)} ساعت",
                "اضافه‌کاری: ${PersianDigits.formatMinutesAsHoursMinutes(m.overtimeMinutes)} ساعت • تأخیر: ${PersianDigits.formatInt(m.lateMinutes)} دقیقه",
                "درآمد روز: ${PayrollCalculator.formatRial(dayPayroll.averageDailyIncome)}",
              ),
          )
        }
      }

      Chart3DStyle.MULTI_MONTH_PILLARS -> {
        val meaningful =
          snapshots.filter { it.summary.totalWorkedMinutes > 0 || configsByKey.containsKey(it.monthKey) }
        meaningful.takeLast(6).map { snap ->
          Chart3DEntry(
            label = JalaliCalendar.monthName(snap.month),
            primaryValue = snap.payroll.grossPay.toFloat(),
            secondaryValue = snap.payroll.totalDeductions.toFloat(),
            tertiaryValue = snap.payroll.netPay.toFloat(),
            detailTitle = snap.titleFa,
            detailLines =
              listOf(
                "ناخالص: ${PayrollCalculator.formatRial(snap.payroll.grossPay)}",
                "خالص دریافتی: ${PayrollCalculator.formatRial(snap.payroll.netPay)}",
                "مجموع کسورات: ${PayrollCalculator.formatRial(snap.payroll.totalDeductions)}",
                "کارکرد: ${PersianDigits.formatMinutesAsHoursMinutes(snap.summary.totalWorkedMinutes)} ساعت",
              ),
          )
        }
      }

      Chart3DStyle.TILTED_PIE_BREAKDOWN -> {
        val p = curSnapshot?.payroll ?: return emptyList()
        val nonOvertimeBenefits = (p.totalBenefits - p.effectiveOvertimePay).max(BigDecimal.ZERO)
        val rawSlices =
          listOf(
            Triple("حقوق پایه", p.baseSalary, "سهم حقوق پایه مصوب"),
            Triple("اضافه‌کاری", p.effectiveOvertimePay, "مجموع درآمد اضافه‌کاری"),
            Triple("مزایا", nonOvertimeBenefits, "مسکن، بن، حق اولاد و مزایای ثبت‌شده"),
            Triple("کسورات", p.totalDeductions, "بیمه، کسورات تأخیر و اقساط"),
          ).filter { it.second > BigDecimal.ZERO }

        val sumAll = rawSlices.fold(BigDecimal.ZERO) { acc, item -> acc + item.second }
        if (sumAll <= BigDecimal.ZERO) return emptyList()

        rawSlices.map { (title, amount, desc) ->
          val pct =
            amount
              .multiply(BigDecimal("100"))
              .divide(sumAll, 1, RoundingMode.HALF_UP)
              .toPlainString()
          Chart3DEntry(
            label = title,
            primaryValue = amount.toFloat(),
            detailTitle = title,
            detailLines =
              listOf(
                desc,
                "مبلغ: ${PayrollCalculator.formatRial(amount)} ($pct٪)",
              ),
          )
        }
      }
    }
  }

  private fun computeProMetrics(
    records: List<AttendanceRecordEntity>,
    shiftsById: Map<Long, WorkShiftEntity>,
    payroll: PayrollBreakdown?,
  ): ProAnalyticsMetrics {
    val withTimes = records.filter { it.checkInMinute != null && it.checkOutMinute != null }
    if (withTimes.isEmpty()) {
      return ProAnalyticsMetrics(0.0, "—", "—", 0.0, BigDecimal.ZERO)
    }
    var onTimeCount = 0
    var sumCheckIn = 0
    var sumCheckOut = 0
    var totalWorked = 0
    var totalOvertime = 0

    withTimes.forEach { rec ->
      val m = AttendanceCalculator.calculateDailyMetrics(rec, shiftsById[rec.shiftId])
      if (m.lateMinutes == 0) onTimeCount++
      sumCheckIn += rec.checkInMinute ?: 0
      sumCheckOut += rec.checkOutMinute ?: 0
      totalWorked += m.netWorkedMinutes
      totalOvertime += m.overtimeMinutes
    }

    val punctuality = (onTimeCount.toDouble() / withTimes.size) * 100.0
    val avgIn = sumCheckIn / withTimes.size
    val avgOut = sumCheckOut / withTimes.size
    val overtimeRatio = if (totalWorked > 0) (totalOvertime.toDouble() / totalWorked) * 100.0 else 0.0

    val hourlyNet =
      if (payroll != null && totalWorked > 0) {
        val hours = BigDecimal(totalWorked).divide(BigDecimal("60"), MathContext.DECIMAL128)
        if (hours > BigDecimal.ZERO) payroll.netPay.divide(hours, 0, RoundingMode.HALF_UP)
        else BigDecimal.ZERO
      } else {
        BigDecimal.ZERO
      }

    return ProAnalyticsMetrics(
      punctualityPercent = punctuality,
      avgCheckInText = formatMinute(avgIn),
      avgCheckOutText = formatMinute(avgOut),
      overtimeRatioPercent = overtimeRatio,
      effectiveHourlyNetPay = hourlyNet,
    )
  }

  private fun formatMinute(min: Int): String =
    PersianDigits.convert(String.format("%02d:%02d", min / 60, min % 60))

  private fun monthKeyOf(y: Int, m: Int): String = "$y-${m.toString().padStart(2, '0')}"

  private fun recentMonthKeys(anchor: JalaliDate, count: Int): Set<String> {
    val keys = LinkedHashSet<String>(count)
    var y = anchor.year
    var m = anchor.month
    repeat(count) {
      keys.add(monthKeyOf(y, m))
      m--
      if (m < 1) {
        m = 12
        y--
      }
    }
    return keys
  }

  private fun jalaliOrdinal(d: JalaliDate): Int = d.year * 372 + d.month * 31 + d.day
}
