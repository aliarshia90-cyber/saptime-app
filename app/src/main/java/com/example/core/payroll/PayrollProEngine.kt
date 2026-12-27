package com.example.core.payroll

import com.example.core.calendar.JalaliCalendar
import com.example.core.calendar.JalaliDate
import com.example.core.currency.CurrencyManager
import com.example.data.local.entity.CompanyWorkPolicyEntity
import com.example.data.local.entity.LoanEntity
import com.example.data.local.entity.LoanInstallmentEntity
import com.example.data.local.entity.LoanStatus
import com.example.data.local.entity.PayrollItemEntity
import com.example.data.local.entity.SeniorityRecordEntity
import com.example.data.local.entity.ThursdayMode
import com.example.data.local.entity.WeekdayPolicyStatus
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import org.json.JSONArray
import org.json.JSONObject

data class ServiceTenure(
  val years: Int,
  val months: Int,
  val days: Int,
  val totalDaysApprox: Int,
) {
  fun toPersianLabel(): String =
    "${com.example.core.calendar.PersianDigits.formatInt(years)} سال و " +
      "${com.example.core.calendar.PersianDigits.formatInt(months)} ماه و " +
      "${com.example.core.calendar.PersianDigits.formatInt(days)} روز"
}

data class PayrollProTotals(
  val totalEarningsRial: BigDecimal,
  val totalDeductionsRial: BigDecimal,
  val netImpactRial: BigDecimal,
  val insurableBaseRial: BigDecimal,
  val taxableBaseRial: BigDecimal,
  val activeEarningsCount: Int,
  val activeDeductionsCount: Int,
)

/**
 * Pure, deterministic business engine for:
 * - 13 default earnings & 8 default deductions
 * - Safe arithmetic formula evaluator (zero reflection / eval)
 * - Seniority (سنوات) calculation & duplicate payout guard
 * - Company loan scheduling, capped installment deduction, early settlement, reschedule history
 * - Per-company weekday & Thursday policy resolution
 */
object PayrollProEngine {
  private val MC = MathContext.DECIMAL128
  private val HUNDRED = BigDecimal("100")

  // 13 Default Earnings
  fun defaultEarnings(monthKey: String, companyId: Long? = null, employeeId: Long? = null): List<PayrollItemEntity> =
    listOf(
      item(monthKey, companyId, employeeId, true, "base_salary", "حقوق پایه", isInsurable = true, isTaxable = true, isAuto = true, detail = "مبنای قرارداد و ساعت کارکرد استاندارد"),
      item(monthKey, companyId, employeeId, true, "housing", "حق مسکن", isInsurable = true, isTaxable = true),
      item(monthKey, companyId, employeeId, true, "food", "بن کارگری / خواربار", isInsurable = true, isTaxable = true),
      item(monthKey, companyId, employeeId, true, "marital", "حق تأهل", isInsurable = false, isTaxable = false),
      item(monthKey, companyId, employeeId, true, "child", "حق اولاد", isInsurable = false, isTaxable = false),
      item(monthKey, companyId, employeeId, true, "seniority_base", "پایه سنوات", isInsurable = true, isTaxable = true),
      item(monthKey, companyId, employeeId, true, "fixed_benefits", "مزایای ثابت"),
      item(monthKey, companyId, employeeId, true, "variable_benefits", "مزایای متغیر"),
      item(monthKey, companyId, employeeId, true, "overtime", "اضافه‌کاری", isInsurable = true, isTaxable = true, isAuto = true, detail = "ساعت اضافه‌کاری × نرخ ساعتی × ضریب اضافه‌کاری"),
      item(monthKey, companyId, employeeId, true, "holiday_work", "تعطیل‌کاری", isInsurable = true, isTaxable = true, isAuto = true, detail = "ساعت کار در روز تعطیل/جمعه × نرخ ساعتی × ضریب تعطیل‌کاری"),
      item(monthKey, companyId, employeeId, true, "mission", "مأموریت"),
      item(monthKey, companyId, employeeId, true, "bonus", "پاداش", isTaxable = true),
      item(monthKey, companyId, employeeId, true, "other_earning", "سایر دریافتی‌ها"),
    )

  // 8 Default Deductions
  fun defaultDeductions(monthKey: String, companyId: Long? = null, employeeId: Long? = null): List<PayrollItemEntity> =
    listOf(
      item(monthKey, companyId, employeeId, false, "employee_insurance", "بیمه سهم کارمند", formula = "BASE * 0.07", isAuto = true, detail = "۷٪ از مشمول بیمه (قابل تغییر در فرمول)"),
      item(monthKey, companyId, employeeId, false, "tax", "مالیات حقوق", isAuto = false, detail = "قابل ورود مبلغ یا فرمول دلخواه"),
      item(monthKey, companyId, employeeId, false, "loan_installment", "قسط وام شرکت", isAuto = true, detail = "کسر خودکار از وام‌های فعال (با سقف مانده بدهی)"),
      item(monthKey, companyId, employeeId, false, "advance", "مساعده"),
      item(monthKey, companyId, employeeId, false, "absence", "غیبت", isAuto = true),
      item(monthKey, companyId, employeeId, false, "lateness", "تأخیر", isAuto = true),
      item(monthKey, companyId, employeeId, false, "underwork", "کسر کار", isAuto = true),
      item(monthKey, companyId, employeeId, false, "other_deduction", "سایر کسورات"),
    )

  private fun item(
    monthKey: String,
    companyId: Long?,
    employeeId: Long?,
    isEarning: Boolean,
    key: String,
    titleFa: String,
    formula: String = "",
    isInsurable: Boolean = false,
    isTaxable: Boolean = false,
    isAuto: Boolean = false,
    detail: String = "",
  ) = PayrollItemEntity(
    monthKey = monthKey,
    companyId = companyId,
    employeeId = employeeId,
    isEarning = isEarning,
    itemKey = key,
    titleFa = titleFa,
    isEnabled = true,
    amountRial = "0",
    formulaExpr = formula,
    periodLabel = "ماهانه",
    isInsurable = isInsurable,
    isTaxable = isTaxable,
    isAutoCalculated = isAuto,
    calcDetail = detail,
  )

  fun defaultItemsForMonth(monthKey: String, companyId: Long? = null, employeeId: Long? = null): List<PayrollItemEntity> =
    defaultEarnings(monthKey, companyId, employeeId) + defaultDeductions(monthKey, companyId, employeeId)

  /**
   * Safe recursive-descent arithmetic evaluator supporting numbers, +, -, *, /, %, parentheses,
   * and variables: BASE, HOURS, DAYS. Never uses reflection or script engines.
   */
  fun evaluateFormula(
    expr: String,
    baseSalaryRial: BigDecimal,
    hours: BigDecimal = BigDecimal.ZERO,
    days: BigDecimal = BigDecimal.ZERO,
  ): Result<BigDecimal> {
    val clean =
      expr
        .trim()
        .uppercase()
        .replace("٬", "")
        .replace(",", "")
        .replace("×", "*")
        .replace("÷", "/")
        .replace("BASE", baseSalaryRial.toPlainString())
        .replace("HOURS", hours.toPlainString())
        .replace("DAYS", days.toPlainString())
        .replace(" ", "")
    if (clean.isEmpty()) return Result.success(BigDecimal.ZERO)
    return runCatching {
      val parser = SafeExprParser(clean)
      val value = parser.parseExpression()
      if (!parser.isAtEnd()) throw IllegalArgumentException("فرمول نامعتبر است.")
      value.setScale(0, RoundingMode.HALF_UP)
    }
  }

  private class SafeExprParser(private val s: String) {
    private var pos = 0

    fun isAtEnd(): Boolean = pos >= s.length

    fun parseExpression(): BigDecimal {
      var x = parseTerm()
      while (pos < s.length) {
        when (s[pos]) {
          '+' -> {
            pos++
            x = x.add(parseTerm(), MC)
          }
          '-' -> {
            pos++
            x = x.subtract(parseTerm(), MC)
          }
          else -> return x
        }
      }
      return x
    }

    private fun parseTerm(): BigDecimal {
      var x = parseFactor()
      while (pos < s.length) {
        when (s[pos]) {
          '*' -> {
            pos++
            x = x.multiply(parseFactor(), MC)
          }
          '/' -> {
            pos++
            val denom = parseFactor()
            if (denom.compareTo(BigDecimal.ZERO) == 0) {
              throw ArithmeticException("تقسیم بر صفر مجاز نیست.")
            }
            x = x.divide(denom, MC)
          }
          '%' -> {
            pos++
            x = x.divide(HUNDRED, MC)
          }
          else -> return x
        }
      }
      return x
    }

    private fun parseFactor(): BigDecimal {
      if (pos >= s.length) throw IllegalArgumentException("فرمول ناقص است.")
      val ch = s[pos]
      if (ch == '+') {
        pos++
        return parseFactor()
      }
      if (ch == '-') {
        pos++
        return parseFactor().negate()
      }
      if (ch == '(') {
        pos++
        val x = parseExpression()
        if (pos >= s.length || s[pos] != ')') {
          throw IllegalArgumentException("پرانتز بسته نشده است.")
        }
        pos++
        return x
      }
      val start = pos
      while (pos < s.length && (s[pos].isDigit() || s[pos] == '.')) pos++
      if (start == pos) throw IllegalArgumentException("کاراکتر نامعتبر در فرمول: $ch")
      return BigDecimal(s.substring(start, pos))
    }
  }

  fun resolveItemAmountRial(
    item: PayrollItemEntity,
    baseSalaryRial: BigDecimal,
    hours: BigDecimal = BigDecimal.ZERO,
    days: BigDecimal = BigDecimal.ZERO,
  ): BigDecimal {
    if (!item.isEnabled) return BigDecimal.ZERO
    if (item.formulaExpr.isNotBlank()) {
      val computed = evaluateFormula(item.formulaExpr, baseSalaryRial, hours, days)
      if (computed.isSuccess) return computed.getOrThrow().max(BigDecimal.ZERO)
    }
    return CurrencyManager.parseRial(item.amountRial).max(BigDecimal.ZERO)
  }

  fun appendRevisionHistory(
    existingJson: String,
    actorRole: String,
    note: String,
    newAmountRial: String,
  ): String {
    val arr = runCatching { JSONArray(existingJson) }.getOrElse { JSONArray() }
    arr.put(
      JSONObject().apply {
        put("ts", System.currentTimeMillis())
        put("role", actorRole)
        put("amountRial", newAmountRial)
        put("note", note.trim())
      }
    )
    return arr.toString()
  }

  fun summarizeItems(
    items: List<PayrollItemEntity>,
    baseSalaryRial: BigDecimal,
    hours: BigDecimal = BigDecimal.ZERO,
    days: BigDecimal = BigDecimal.ZERO,
  ): PayrollProTotals {
    var earnings = BigDecimal.ZERO
    var deductions = BigDecimal.ZERO
    var insurable = BigDecimal.ZERO
    var taxable = BigDecimal.ZERO
    var earnCount = 0
    var dedCount = 0
    val seenKeys = mutableSetOf<String>()

    for (item in items) {
      if (!item.isEnabled) continue
      // Prevent duplicate counting by itemKey within the same period list
      val guardKey = "${item.isEarning}:${item.itemKey}"
      if (!seenKeys.add(guardKey)) continue
      val amt = resolveItemAmountRial(item, baseSalaryRial, hours, days)
      if (item.isEarning) {
        earnings = earnings.add(amt, MC)
        if (item.isInsurable) insurable = insurable.add(amt, MC)
        if (item.isTaxable) taxable = taxable.add(amt, MC)
        if (amt > BigDecimal.ZERO) earnCount++
      } else {
        deductions = deductions.add(amt, MC)
        if (amt > BigDecimal.ZERO) dedCount++
      }
    }
    return PayrollProTotals(
      totalEarningsRial = earnings,
      totalDeductionsRial = deductions,
      netImpactRial = earnings.subtract(deductions, MC),
      insurableBaseRial = insurable,
      taxableBaseRial = taxable,
      activeEarningsCount = earnCount,
      activeDeductionsCount = dedCount,
    )
  }

  // --- Seniority (سنوات) ---
  fun parseJalaliDateKey(raw: String): JalaliDate? {
    val normalized =
      CurrencyManager.normalizeNumericInput(raw.replace("/", "-"))
    val parts = normalized.split("-").mapNotNull { it.toIntOrNull() }
    if (parts.size != 3) return null
    val (y, m, d) = parts
    if (y !in 1300..1500 || m !in 1..12 || d !in 1..31) return null
    val (gy, gm, gd) = JalaliCalendar.jalaliToGregorian(y, m, d)
    val cal =
      java.util.Calendar.getInstance().apply {
        set(java.util.Calendar.YEAR, gy)
        set(java.util.Calendar.MONTH, gm - 1)
        set(java.util.Calendar.DAY_OF_MONTH, gd)
      }
    return JalaliDate(y, m, d, cal.get(java.util.Calendar.DAY_OF_WEEK))
  }

  fun calculateServiceTenure(start: JalaliDate, asOf: JalaliDate): ServiceTenure {
    if (start.year > asOf.year ||
      (start.year == asOf.year && start.month > asOf.month) ||
      (start.year == asOf.year && start.month == asOf.month && start.day > asOf.day)
    ) {
      return ServiceTenure(0, 0, 0, 0)
    }
    var y = asOf.year - start.year
    var m = asOf.month - start.month
    var d = asOf.day - start.day
    if (d < 0) {
      m -= 1
      d += 30
    }
    if (m < 0) {
      y -= 1
      m += 12
    }
    val approxTotalDays = (y * 365) + (m * 30) + d
    return ServiceTenure(y.coerceAtLeast(0), m.coerceAtLeast(0), d.coerceAtLeast(0), approxTotalDays.coerceAtLeast(0))
  }

  /**
   * Standard Iranian labor law formula: (baseMonthlyRial / 30) * 30 * (tenureDays / 365)
   * Configurable via [baseDailyRateRial] and [annualDaysFactor] (default 30 days per year).
   */
  fun calculateSeniorityAmountRial(
    tenure: ServiceTenure,
    baseDailyRateRial: BigDecimal,
    annualDaysFactor: BigDecimal = BigDecimal("30"),
    yearDaysBase: BigDecimal = BigDecimal("365"),
  ): Pair<BigDecimal, String> {
    if (baseDailyRateRial <= BigDecimal.ZERO || tenure.totalDaysApprox <= 0) {
      return BigDecimal.ZERO to "سابقه یا مزد روزانه صفر است."
    }
    val exactYears = BigDecimal(tenure.totalDaysApprox).divide(yearDaysBase, MC)
    val amount =
      baseDailyRateRial
        .multiply(annualDaysFactor, MC)
        .multiply(exactYears, MC)
        .setScale(0, RoundingMode.HALF_UP)
    val detail =
      "مزد روزانه (${CurrencyManager.format(baseDailyRateRial)}) × " +
        "${PayrollCalculator.formatDecimalFa(annualDaysFactor, 1)} روز × " +
        "${PayrollCalculator.formatDecimalFa(BigDecimal(tenure.totalDaysApprox), 0)} / " +
        "${PayrollCalculator.formatDecimalFa(yearDaysBase, 0)} روز"
    return amount to detail
  }

  fun seniorityDedupKey(companyId: Long?, employeeId: Long?, employeeName: String, periodKey: String): String =
    "sen:${companyId ?: 0}:${employeeId ?: 0}:${employeeName.trim().lowercase()}:$periodKey"

  // --- Company Loans ---
  fun computeInstallmentAmountRial(principalRial: BigDecimal, totalInstallments: Int): BigDecimal {
    val count = totalInstallments.coerceAtLeast(1)
    if (principalRial <= BigDecimal.ZERO) return BigDecimal.ZERO
    return principalRial.divide(BigDecimal(count), 0, RoundingMode.CEILING)
  }

  /**
   * Computes capped deduction amount to guarantee zero over-deduction beyond remaining balance.
   */
  fun safeLoanDeductionRial(loan: LoanEntity): BigDecimal {
    if (LoanStatus.fromId(loan.status) != LoanStatus.ACTIVE) return BigDecimal.ZERO
    val remaining = CurrencyManager.parseRial(loan.remainingBalanceRial).max(BigDecimal.ZERO)
    val scheduled = CurrencyManager.parseRial(loan.installmentAmountRial).max(BigDecimal.ZERO)
    if (remaining <= BigDecimal.ZERO || scheduled <= BigDecimal.ZERO) return BigDecimal.ZERO
    return remaining.min(scheduled)
  }

  fun applyLoanPayment(
    loan: LoanEntity,
    paymentRial: BigDecimal,
    monthKey: String,
    installmentNumber: Int,
    paidDateJalali: String,
    paymentType: String,
    note: String,
  ): Pair<LoanEntity, LoanInstallmentEntity> {
    val remaining = CurrencyManager.parseRial(loan.remainingBalanceRial).max(BigDecimal.ZERO)
    val actualPay = paymentRial.max(BigDecimal.ZERO).min(remaining)
    val newRemaining = remaining.subtract(actualPay, MC).max(BigDecimal.ZERO)
    val newStatus = if (newRemaining.compareTo(BigDecimal.ZERO) == 0) LoanStatus.SETTLED.name else loan.status
    val updatedLoan =
      loan.copy(
        remainingBalanceRial = newRemaining.setScale(0, RoundingMode.HALF_UP).toPlainString(),
        status = newStatus,
        updatedAt = System.currentTimeMillis(),
      )
    val dedupKey = "loan:${loan.id}:$monthKey:$installmentNumber:$paymentType"
    val installment =
      LoanInstallmentEntity(
        loanId = loan.id,
        monthKey = monthKey,
        installmentNumber = installmentNumber,
        amountRial = actualPay.setScale(0, RoundingMode.HALF_UP).toPlainString(),
        paidDateJalali = paidDateJalali,
        paymentType = paymentType,
        dedupKey = dedupKey,
        note = note,
      )
    return updatedLoan to installment
  }

  fun rescheduleLoan(
    loan: LoanEntity,
    newRemainingInstallments: Int,
    reason: String,
  ): LoanEntity {
    val safeCount = newRemainingInstallments.coerceAtLeast(1)
    val remaining = CurrencyManager.parseRial(loan.remainingBalanceRial).max(BigDecimal.ZERO)
    val newInstallment = computeInstallmentAmountRial(remaining, safeCount)
    val hist = runCatching { JSONArray(loan.scheduleHistoryJson) }.getOrElse { JSONArray() }
    hist.put(
      JSONObject().apply {
        put("ts", System.currentTimeMillis())
        put("oldInstallmentRial", loan.installmentAmountRial)
        put("newInstallmentRial", newInstallment.toPlainString())
        put("remainingInstallments", safeCount)
        put("reason", reason.trim())
      }
    )
    return loan.copy(
      totalInstallments = safeCount,
      installmentAmountRial = newInstallment.toPlainString(),
      scheduleHistoryJson = hist.toString(),
      updatedAt = System.currentTimeMillis(),
    )
  }

  // --- Company Work Policy helpers ---
  fun parseDayStatuses(json: String): Map<String, WeekdayPolicyStatus> {
    val fallback =
      mapOf(
        "SAT" to WeekdayPolicyStatus.WORKING,
        "SUN" to WeekdayPolicyStatus.WORKING,
        "MON" to WeekdayPolicyStatus.WORKING,
        "TUE" to WeekdayPolicyStatus.WORKING,
        "WED" to WeekdayPolicyStatus.WORKING,
        "THU" to WeekdayPolicyStatus.HALF_DAY,
        "FRI" to WeekdayPolicyStatus.HOLIDAY,
      )
    return runCatching {
      val obj = JSONObject(json)
      fallback.mapValues { (k, def) ->
        if (obj.has(k)) WeekdayPolicyStatus.fromId(obj.optString(k, def.id)) else def
      }
    }.getOrDefault(fallback)
  }

  fun encodeDayStatuses(map: Map<String, WeekdayPolicyStatus>): String {
    val obj = JSONObject()
    map.forEach { (k, v) -> obj.put(k, v.id) }
    return obj.toString()
  }

  fun parseCustomHolidays(json: String): Set<String> =
    runCatching {
      val arr = JSONArray(json)
      buildSet {
        for (i in 0 until arr.length()) {
          val v = arr.optString(i, "").trim()
          if (v.isNotEmpty()) add(v)
        }
      }
    }.getOrDefault(emptySet())

  fun encodeCustomHolidays(holidays: Collection<String>): String =
    JSONArray().apply { holidays.map { it.trim() }.filter { it.isNotEmpty() }.distinct().forEach { put(it) } }.toString()

  fun jalaliDateDayCode(year: Int, month: Int, day: Int): String {
    val (gy, gm, gd) = JalaliCalendar.jalaliToGregorian(year, month, day)
    val cal =
      java.util.Calendar.getInstance().apply {
        set(java.util.Calendar.YEAR, gy)
        set(java.util.Calendar.MONTH, gm - 1)
        set(java.util.Calendar.DAY_OF_MONTH, gd)
      }
    return when (JalaliCalendar.dayOfWeekColumnIndex(cal.get(java.util.Calendar.DAY_OF_WEEK))) {
      0 -> "SAT"
      1 -> "SUN"
      2 -> "MON"
      3 -> "TUE"
      4 -> "WED"
      5 -> "THU"
      else -> "FRI"
    }
  }

  fun effectiveThursdayStatus(policy: CompanyWorkPolicyEntity): Pair<Int, Boolean> =
    when (ThursdayMode.fromId(policy.thursdayMode)) {
      ThursdayMode.NORMAL -> policy.dailyRequiredMinutes to false
      ThursdayMode.HALF_DAY -> policy.thursdayRequiredMinutes.coerceAtLeast(0) to false
      ThursdayMode.HOLIDAY -> 0 to true
      ThursdayMode.CUSTOM -> policy.thursdayRequiredMinutes.coerceAtLeast(0) to false
    }
}
