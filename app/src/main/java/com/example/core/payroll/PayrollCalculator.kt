package com.example.core.payroll

import com.example.core.attendance.AttendanceCalculator
import com.example.core.attendance.DailyAttendanceMetrics
import com.example.core.calendar.PersianDigits
import com.example.data.local.entity.AttendanceRecordEntity
import com.example.data.local.entity.CustomSalaryItemEntity
import com.example.data.local.entity.MonthlySalaryConfigEntity
import com.example.data.local.entity.WorkShiftEntity
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

data class DailyEarningsItem(
  val dateKey: String,
  val jalaliDay: Int,
  val regularHours: BigDecimal,
  val overtimeHours: BigDecimal,
  val earningsRial: BigDecimal,
)

data class PayrollBreakdown(
  val baseSalary: BigDecimal,
  val standardMonthlyHours: BigDecimal,
  val normalHourlyRate: BigDecimal,
  val overtimeMultiplier: BigDecimal,
  val overtimeHourlyRate: BigDecimal,
  val totalRegularHours: BigDecimal,
  val totalOvertimeHours: BigDecimal,
  val totalHolidayHours: BigDecimal = BigDecimal.ZERO,
  val holidayMultiplier: BigDecimal = BigDecimal("1.4"),
  val holidayHourlyRate: BigDecimal = BigDecimal.ZERO,
  val holidayWorkPay: BigDecimal = BigDecimal.ZERO,
  val missionDays: Int = 0,
  val autoOvertimePay: BigDecimal,
  val effectiveOvertimePay: BigDecimal,
  val housingAllowance: BigDecimal,
  val foodAllowance: BigDecimal,
  val childAllowance: BigDecimal,
  val maritalAllowance: BigDecimal,
  val subsidies: BigDecimal,
  val shiftAllowance: BigDecimal,
  val bonus: BigDecimal,
  val eidBonus: BigDecimal,
  val severancePay: BigDecimal,
  val missionAllowance: BigDecimal,
  val otherBenefits: BigDecimal,
  val customBenefitsTotal: BigDecimal,
  val totalBenefits: BigDecimal,
  val grossPay: BigDecimal,
  val socialSecurityDeduction: BigDecimal,
  val supplementaryInsuranceDeduction: BigDecimal,
  val companyFundDeduction: BigDecimal,
  val absenceDeduction: BigDecimal,
  val latenessDeduction: BigDecimal,
  val advanceSalaryDeduction: BigDecimal,
  val loanInstallmentDeduction: BigDecimal,
  val otherDeductions: BigDecimal,
  val customDeductionsTotal: BigDecimal,
  val totalDeductions: BigDecimal,
  val netPay: BigDecimal,
  val todayDailyIncome: BigDecimal,
  val weeklyIncome: BigDecimal,
  val averageDailyIncome: BigDecimal,
  val dailyBreakdown: List<DailyEarningsItem>,
)

object PayrollCalculator {
  private val MC: MathContext = MathContext.DECIMAL128
  private val SIXTY = BigDecimal("60")
  private val HUNDRED = BigDecimal("100")

  fun parseDecimal(raw: String, fallback: BigDecimal = BigDecimal.ZERO): BigDecimal {
    val cleaned = raw.trim().replace(",", "").replace("٬", "")
    if (cleaned.isEmpty()) return fallback
    return runCatching { BigDecimal(cleaned) }.getOrDefault(fallback)
  }

  fun calculate(
    config: MonthlySalaryConfigEntity,
    customItems: List<CustomSalaryItemEntity>,
    monthAttendance: List<AttendanceRecordEntity>,
    shiftsById: Map<Long, WorkShiftEntity>,
    todayDateKey: String,
    weekDateKeys: Set<String>,
  ): PayrollBreakdown {
    val baseSalary = parseDecimal(config.baseSalaryRial)
    val standardHours =
      parseDecimal(config.standardMonthlyHours, BigDecimal("220")).let {
        if (it <= BigDecimal.ZERO) BigDecimal("220") else it
      }
    val overtimeMultiplier = parseDecimal(config.overtimeMultiplier, BigDecimal("1.4"))
    val holidayMultiplier = parseDecimal(config.holidayMultiplier, BigDecimal("1.4"))

    val normalHourlyRate =
      if (config.useCustomHourlyRate) {
        parseDecimal(config.customHourlyRateRial)
      } else {
        baseSalary.divide(standardHours, MC)
      }

    val overtimeHourlyRate =
      if (config.useCustomOvertimeRate) {
        parseDecimal(config.customOvertimeRateRial)
      } else {
        normalHourlyRate.multiply(overtimeMultiplier, MC)
      }

    val holidayHourlyRate = normalHourlyRate.multiply(holidayMultiplier, MC)

    val metricsList: List<DailyAttendanceMetrics> =
      monthAttendance.map { rec ->
        AttendanceCalculator.calculateDailyMetrics(rec, shiftsById[rec.shiftId])
      }

    var totalRegularMin = 0
    var totalOvertimeMin = 0
    var totalHolidayMin = 0
    var missionDaysCount = 0
    var todayEarnings = BigDecimal.ZERO
    var weekEarnings = BigDecimal.ZERO

    val dailyBreakdown =
      metricsList
        .sortedBy { it.record.jalaliDay }
        .map { m ->
          totalRegularMin += m.regularMinutes
          totalOvertimeMin += m.overtimeMinutes
          totalHolidayMin += m.holidayMinutes
          if (m.record.status == com.example.data.local.entity.AttendanceStatus.MISSION.name) {
            missionDaysCount++
          }

          val regHours = BigDecimal(m.regularMinutes).divide(SIXTY, MC)
          val otHours = BigDecimal(m.overtimeMinutes).divide(SIXTY, MC)
          val holHours = BigDecimal(m.holidayMinutes).divide(SIXTY, MC)
          val dayEarn =
            regHours
              .multiply(normalHourlyRate, MC)
              .add(otHours.multiply(overtimeHourlyRate, MC), MC)
              .add(holHours.multiply(holidayHourlyRate, MC), MC)

          if (m.record.dateKey == todayDateKey) {
            todayEarnings = dayEarn
          }
          if (m.record.dateKey in weekDateKeys) {
            weekEarnings = weekEarnings.add(dayEarn, MC)
          }

          DailyEarningsItem(
            dateKey = m.record.dateKey,
            jalaliDay = m.record.jalaliDay,
            regularHours = regHours,
            overtimeHours = otHours,
            earningsRial = dayEarn,
          )
        }

    val totalRegularHours = BigDecimal(totalRegularMin).divide(SIXTY, MC)
    val totalOvertimeHours = BigDecimal(totalOvertimeMin).divide(SIXTY, MC)
    val totalHolidayHours = BigDecimal(totalHolidayMin).divide(SIXTY, MC)
    val autoOvertimePay = totalOvertimeHours.multiply(overtimeHourlyRate, MC)
    val holidayWorkPay = totalHolidayHours.multiply(holidayHourlyRate, MC)

    val effectiveOvertimePay =
      if (config.manualOvertimeOverrideRial.isNotBlank()) {
        parseDecimal(config.manualOvertimeOverrideRial)
      } else {
        autoOvertimePay
      }

    val housing = parseDecimal(config.housingAllowance)
    val food = parseDecimal(config.foodAllowance)
    val child = parseDecimal(config.childAllowance)
    val marital = parseDecimal(config.maritalAllowance)
    val subsidies = parseDecimal(config.subsidies)
    val shiftAllowance = parseDecimal(config.shiftAllowance)
    val bonus = parseDecimal(config.bonus)
    val eidBonus = parseDecimal(config.eidBonus)
    val severance = parseDecimal(config.severancePay)
    val mission = parseDecimal(config.missionAllowance)
    val otherBenefits = parseDecimal(config.otherBenefits)

    val customBenefitsTotal =
      customItems
        .filter { it.isBenefit }
        .fold(BigDecimal.ZERO) { acc, item ->
          acc.add(resolveItemAmount(baseSalary, item.valueStr, item.isPercentage), MC)
        }

    val nonBaseBenefits =
      effectiveOvertimePay
        .add(holidayWorkPay, MC)
        .add(housing, MC)
        .add(food, MC)
        .add(child, MC)
        .add(marital, MC)
        .add(subsidies, MC)
        .add(shiftAllowance, MC)
        .add(bonus, MC)
        .add(eidBonus, MC)
        .add(severance, MC)
        .add(mission, MC)
        .add(otherBenefits, MC)
        .add(customBenefitsTotal, MC)

    val totalBenefits = baseSalary.add(nonBaseBenefits, MC)
    val grossPay = totalBenefits

    val socialSecurity =
      resolveItemAmount(baseSalary, config.socialSecurityValue, config.socialSecurityIsPercent)
    val suppInsurance =
      resolveItemAmount(
        baseSalary,
        config.supplementaryInsuranceValue,
        config.supplementaryInsuranceIsPercent,
      )
    val companyFund =
      resolveItemAmount(baseSalary, config.companyFundValue, config.companyFundIsPercent)
    val absenceDed =
      resolveItemAmount(baseSalary, config.absenceDeductionValue, config.absenceDeductionIsPercent)
    val latenessDed =
      resolveItemAmount(
        baseSalary,
        config.latenessDeductionValue,
        config.latenessDeductionIsPercent,
      )
    val advanceDed =
      resolveItemAmount(baseSalary, config.advanceSalaryValue, config.advanceSalaryIsPercent)
    val loanDed =
      resolveItemAmount(baseSalary, config.loanInstallmentValue, config.loanInstallmentIsPercent)
    val otherDed =
      resolveItemAmount(baseSalary, config.otherDeductionsValue, config.otherDeductionsIsPercent)

    val customDeductionsTotal =
      customItems
        .filter { !it.isBenefit }
        .fold(BigDecimal.ZERO) { acc, item ->
          acc.add(resolveItemAmount(baseSalary, item.valueStr, item.isPercentage), MC)
        }

    val totalDeductions =
      socialSecurity
        .add(suppInsurance, MC)
        .add(companyFund, MC)
        .add(absenceDed, MC)
        .add(latenessDed, MC)
        .add(advanceDed, MC)
        .add(loanDed, MC)
        .add(otherDed, MC)
        .add(customDeductionsTotal, MC)

    val netPay = grossPay.subtract(totalDeductions, MC)

    val divisorDays =
      BigDecimal(
        config.workingDaysInMonth.coerceAtLeast(1)
      )
    val avgDaily = netPay.divide(divisorDays, MC)

    return PayrollBreakdown(
      baseSalary = baseSalary,
      standardMonthlyHours = standardHours,
      normalHourlyRate = normalHourlyRate,
      overtimeMultiplier = overtimeMultiplier,
      overtimeHourlyRate = overtimeHourlyRate,
      totalRegularHours = totalRegularHours,
      totalOvertimeHours = totalOvertimeHours,
      totalHolidayHours = totalHolidayHours,
      holidayMultiplier = holidayMultiplier,
      holidayHourlyRate = holidayHourlyRate,
      holidayWorkPay = holidayWorkPay,
      missionDays = missionDaysCount,
      autoOvertimePay = autoOvertimePay,
      effectiveOvertimePay = effectiveOvertimePay,
      housingAllowance = housing,
      foodAllowance = food,
      childAllowance = child,
      maritalAllowance = marital,
      subsidies = subsidies,
      shiftAllowance = shiftAllowance,
      bonus = bonus,
      eidBonus = eidBonus,
      severancePay = severance,
      missionAllowance = mission,
      otherBenefits = otherBenefits,
      customBenefitsTotal = customBenefitsTotal,
      totalBenefits = totalBenefits,
      grossPay = grossPay,
      socialSecurityDeduction = socialSecurity,
      supplementaryInsuranceDeduction = suppInsurance,
      companyFundDeduction = companyFund,
      absenceDeduction = absenceDed,
      latenessDeduction = latenessDed,
      advanceSalaryDeduction = advanceDed,
      loanInstallmentDeduction = loanDed,
      otherDeductions = otherDed,
      customDeductionsTotal = customDeductionsTotal,
      totalDeductions = totalDeductions,
      netPay = netPay,
      todayDailyIncome = todayEarnings,
      weeklyIncome = weekEarnings,
      averageDailyIncome = avgDaily,
      dailyBreakdown = dailyBreakdown,
    )
  }

  private fun resolveItemAmount(
    baseSalary: BigDecimal,
    valueStr: String,
    isPercent: Boolean,
  ): BigDecimal {
    val v = parseDecimal(valueStr)
    return if (isPercent) {
      baseSalary.multiply(v, MC).divide(HUNDRED, MC)
    } else {
      v
    }
  }

  fun formatRial(amount: BigDecimal): String {
    val rounded = amount.setScale(0, RoundingMode.HALF_UP)
    val symbols = DecimalFormatSymbols(Locale.US).apply { groupingSeparator = '٬' }
    val formatter = DecimalFormat("#,##0", symbols)
    return "${PersianDigits.convert(formatter.format(rounded))} ریال"
  }

  fun formatDecimalFa(amount: BigDecimal, maxDecimals: Int = 2): String {
    val scaled = amount.setScale(maxDecimals, RoundingMode.HALF_UP).stripTrailingZeros()
    return PersianDigits.convert(scaled.toPlainString())
  }
}
