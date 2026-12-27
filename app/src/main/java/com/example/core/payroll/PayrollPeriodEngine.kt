package com.example.core.payroll

import com.example.core.calendar.JalaliCalendar
import com.example.core.calendar.PersianDigits
import com.example.data.local.entity.PayrollPeriodEntity
import com.example.data.local.entity.PayrollPeriodStatus
import com.example.data.local.entity.PayrollPeriodType
import com.example.data.local.entity.PayrollSnapshotEntity
import org.json.JSONObject

data class PeriodValidationResult(
  val isValid: Boolean,
  val errors: List<String> = emptyList(),
  val warnings: List<String> = emptyList(),
)

object PayrollPeriodEngine {
  fun buildMonthlyPeriod(
    year: Int,
    month: Int,
    companyId: Long? = null,
    standardMonthlyHours: String = "220",
    workingDaysCount: Int = 26,
  ): PayrollPeriodEntity {
    val len = JalaliCalendar.monthLength(year, month)
    val startKey = "%04d-%02d-01".format(year, month)
    val endKey = "%04d-%02d-%02d".format(year, month, len)
    val monthName = JalaliCalendar.monthName(month)
    return PayrollPeriodEntity(
      companyId = companyId,
      title = "$monthName ${PersianDigits.formatInt(year)}",
      periodType = PayrollPeriodType.MONTHLY.name,
      jalaliYear = year,
      jalaliMonth = month,
      startDateKey = startKey,
      endDateKey = endKey,
      startDayOfMonth = 1,
      endDayOfMonth = len,
      cutoffDay = len,
      standardMonthlyHours = standardMonthlyHours,
      workingDaysCount = workingDaysCount,
      includeFridaysAsHolidayWork = true,
      adjustEsfandLeapYear = true,
      status = PayrollPeriodStatus.OPEN.name,
    )
  }

  /**
   * Builds a CUSTOM payroll period using 6 configurable parameters:
   * 1) startDayOfMonth, 2) endDayOfMonth, 3) cutoffDay,
   * 4) standardMonthlyHours, 5) workingDaysCount, 6) includeFridaysAsHolidayWork.
   */
  fun buildCustomPeriod(
    year: Int,
    month: Int,
    title: String,
    startDayOfMonth: Int,
    endDayOfMonth: Int,
    cutoffDay: Int,
    standardMonthlyHours: String,
    workingDaysCount: Int,
    includeFridaysAsHolidayWork: Boolean,
    companyId: Long? = null,
    adjustEsfandLeapYear: Boolean = true,
  ): PayrollPeriodEntity {
    val monthLen = JalaliCalendar.monthLength(year, month)
    val safeStart = startDayOfMonth.coerceIn(1, monthLen)
    val safeEnd =
      if (month == 12 && adjustEsfandLeapYear && endDayOfMonth >= 29) monthLen
      else endDayOfMonth.coerceIn(1, monthLen)

    val startDateKey =
      if (safeStart <= safeEnd) {
        "%04d-%02d-%02d".format(year, month, safeStart)
      } else {
        val prevYear = if (month == 1) year - 1 else year
        val prevMonth = if (month == 1) 12 else month - 1
        val prevLen = JalaliCalendar.monthLength(prevYear, prevMonth)
        "%04d-%02d-%02d".format(prevYear, prevMonth, safeStart.coerceAtMost(prevLen))
      }
    val endDateKey = "%04d-%02d-%02d".format(year, month, safeEnd)
    return PayrollPeriodEntity(
      companyId = companyId,
      title = title.ifBlank { "دوره سفارشی ${JalaliCalendar.monthName(month)} ${PersianDigits.formatInt(year)}" },
      periodType = PayrollPeriodType.CUSTOM.name,
      jalaliYear = year,
      jalaliMonth = month,
      startDateKey = startDateKey,
      endDateKey = endDateKey,
      startDayOfMonth = safeStart,
      endDayOfMonth = safeEnd,
      cutoffDay = cutoffDay.coerceIn(1, monthLen),
      standardMonthlyHours = standardMonthlyHours.ifBlank { "220" },
      workingDaysCount = workingDaysCount.coerceIn(1, 31),
      includeFridaysAsHolidayWork = includeFridaysAsHolidayWork,
      adjustEsfandLeapYear = adjustEsfandLeapYear,
      status = PayrollPeriodStatus.OPEN.name,
    )
  }

  fun validatePeriod(
    candidate: PayrollPeriodEntity,
    existingPeriods: List<PayrollPeriodEntity>,
  ): PeriodValidationResult {
    val errors = mutableListOf<String>()
    val warnings = mutableListOf<String>()

    if (candidate.startDateKey > candidate.endDateKey) {
      errors.add("تاریخ شروع دوره نمی‌تواند بعد از تاریخ پایان آن باشد.")
    }
    val stdHours = PayrollCalculator.parseDecimal(candidate.standardMonthlyHours)
    if (stdHours <= java.math.BigDecimal.ZERO) {
      errors.add("ساعت موظف ماهانه باید بزرگ‌تر از صفر باشد.")
    }
    if (candidate.workingDaysCount !in 1..31) {
      errors.add("تعداد روزهای کاری باید بین ۱ تا ۳۱ روز باشد.")
    }

    val sameCompanyOthers =
      existingPeriods.filter {
        it !== candidate &&
          (candidate.id == 0L || it.id != candidate.id) &&
          it.companyId == candidate.companyId
      }

    for (other in sameCompanyOthers) {
      val overlaps =
        candidate.startDateKey <= other.endDateKey && candidate.endDateKey >= other.startDateKey
      if (overlaps) {
        errors.add("این دوره با دوره «${other.title}» (${other.startDateKey} تا ${other.endDateKey}) هم‌پوشانی دارد.")
      }
    }

    // Check continuity and leap-year note for Esfand
    if (candidate.jalaliMonth == 12) {
      val isLeap = JalaliCalendar.isLeapYear(candidate.jalaliYear)
      val esfandLen = JalaliCalendar.monthLength(candidate.jalaliYear, 12)
      warnings.add(
        if (isLeap) "سال ${PersianDigits.formatInt(candidate.jalaliYear)} کبیسه است (اسفند ${PersianDigits.formatInt(esfandLen)} روزه)."
        else "سال ${PersianDigits.formatInt(candidate.jalaliYear)} عادی است (اسفند ${PersianDigits.formatInt(esfandLen)} روزه)."
      )
    }

    // Check 12-month coverage warning for the year
    val yearMonths =
      (sameCompanyOthers + candidate)
        .filter { it.jalaliYear == candidate.jalaliYear }
        .map { it.jalaliMonth }
        .toSet()
    if (yearMonths.size < 12) {
      warnings.add(
        "برای سال ${PersianDigits.formatInt(candidate.jalaliYear)} تاکنون ${PersianDigits.formatInt(yearMonths.size)} از ۱۲ دوره ثبت شده است."
      )
    }

    return PeriodValidationResult(
      isValid = errors.isEmpty(),
      errors = errors,
      warnings = warnings,
    )
  }

  fun buildSnapshot(
    monthKey: String,
    periodTitle: String,
    breakdown: PayrollBreakdown,
    companyId: Long? = null,
    companyName: String = "",
    periodId: Long? = null,
    employeeId: Long? = null,
    employeeName: String = "",
    finalizedByRole: String = "ADMIN",
  ): PayrollSnapshotEntity {
    val json =
      JSONObject().apply {
        put("monthKey", monthKey)
        put("periodTitle", periodTitle)
        put("companyName", companyName)
        put("employeeName", employeeName)
        put("baseSalary", breakdown.baseSalary.toPlainString())
        put("standardMonthlyHours", breakdown.standardMonthlyHours.toPlainString())
        put("normalHourlyRate", breakdown.normalHourlyRate.toPlainString())
        put("overtimeMultiplier", breakdown.overtimeMultiplier.toPlainString())
        put("holidayMultiplier", breakdown.holidayMultiplier.toPlainString())
        put("totalRegularHours", breakdown.totalRegularHours.toPlainString())
        put("totalOvertimeHours", breakdown.totalOvertimeHours.toPlainString())
        put("totalHolidayHours", breakdown.totalHolidayHours.toPlainString())
        put("effectiveOvertimePay", breakdown.effectiveOvertimePay.toPlainString())
        put("holidayWorkPay", breakdown.holidayWorkPay.toPlainString())
        put("housingAllowance", breakdown.housingAllowance.toPlainString())
        put("foodAllowance", breakdown.foodAllowance.toPlainString())
        put("childAllowance", breakdown.childAllowance.toPlainString())
        put("maritalAllowance", breakdown.maritalAllowance.toPlainString())
        put("missionDays", breakdown.missionDays)
        put("missionAllowance", breakdown.missionAllowance.toPlainString())
        put("bonus", breakdown.bonus.toPlainString())
        put("eidBonus", breakdown.eidBonus.toPlainString())
        put("severancePay", breakdown.severancePay.toPlainString())
        put("grossPay", breakdown.grossPay.toPlainString())
        put("totalDeductions", breakdown.totalDeductions.toPlainString())
        put("netPay", breakdown.netPay.toPlainString())
      }
    return PayrollSnapshotEntity(
      periodId = periodId,
      companyId = companyId,
      companyName = companyName,
      employeeId = employeeId,
      employeeName = employeeName,
      monthKey = monthKey,
      periodTitle = periodTitle,
      baseSalaryRial = breakdown.baseSalary.toPlainString(),
      regularHours = breakdown.totalRegularHours.toPlainString(),
      overtimeHours = breakdown.totalOvertimeHours.toPlainString(),
      holidayWorkHours = breakdown.totalHolidayHours.toPlainString(),
      missionDays = breakdown.missionDays,
      grossPayRial = breakdown.grossPay.toPlainString(),
      totalDeductionsRial = breakdown.totalDeductions.toPlainString(),
      netPayRial = breakdown.netPay.toPlainString(),
      breakdownJson = json.toString(),
      finalizedByRole = finalizedByRole,
    )
  }
}
