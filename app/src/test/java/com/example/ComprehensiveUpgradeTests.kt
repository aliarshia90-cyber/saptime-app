package com.example

import com.example.core.attendance.AttendanceCalculator
import com.example.core.backup.BackupManager
import com.example.core.calendar.JalaliDate
import com.example.core.currency.CurrencyManager
import com.example.core.currency.CurrencyUnit
import com.example.core.news.DefaultNewsSources
import com.example.core.news.NewsAutoCategorizer
import com.example.core.news.NewsCategory
import com.example.core.news.NewsRepository
import com.example.core.payroll.PayrollProEngine
import com.example.data.local.entity.AttendanceRecordEntity
import com.example.data.local.entity.CompanyWorkPolicyEntity
import com.example.data.local.entity.LoanEntity
import com.example.data.local.entity.LoanStatus
import com.example.data.local.entity.ThursdayMode
import com.example.data.local.entity.WorkShiftEntity
import java.math.BigDecimal
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ComprehensiveUpgradeTests {

  @After
  fun tearDown() {
    CurrencyManager.setUnit(CurrencyUnit.RIAL)
  }

  @Test
  fun versionIsBumpedTo1_1_0_Code2() {
    assertEquals(2, BuildConfig.VERSION_CODE)
    assertEquals("1.1.0", BuildConfig.VERSION_NAME)
  }

  @Test
  fun currencyManagerConvertsExactWithoutDoubleConversion() {
    val storedRial = BigDecimal("125000000")
    CurrencyManager.setUnit(CurrencyUnit.RIAL)
    val rialDisplay = CurrencyManager.format(storedRial)
    assertTrue(rialDisplay.contains("ریال"))

    CurrencyManager.setUnit(CurrencyUnit.TOMAN)
    val tomanDisplay = CurrencyManager.format(storedRial)
    assertTrue(tomanDisplay.contains("تومان"))
    assertEquals(BigDecimal("12500000"), CurrencyManager.toDisplayAmount(storedRial, CurrencyUnit.TOMAN))

    // Round-trip input -> Rial storage -> display
    val backToRial = CurrencyManager.fromInputStringToRialString("۱۲٬۵۰۰٬۰۰۰", CurrencyUnit.TOMAN)
    assertEquals("125000000", backToRial)
    assertEquals("12500000", CurrencyManager.toInputStringFromRialString(backToRial, CurrencyUnit.TOMAN))

    // Switching back to Rial leaves stored value completely untouched
    CurrencyManager.setUnit(CurrencyUnit.RIAL)
    assertEquals(storedRial, CurrencyManager.toDisplayAmount(storedRial, CurrencyUnit.RIAL))
  }

  @Test
  fun payrollProSeeds13EarningsAnd8Deductions() {
    val earnings = PayrollProEngine.defaultEarnings("1405-01")
    val deductions = PayrollProEngine.defaultDeductions("1405-01")
    assertEquals(13, earnings.size)
    assertEquals(8, deductions.size)
    assertEquals(13, earnings.map { it.itemKey }.distinct().size)
    assertEquals(8, deductions.map { it.itemKey }.distinct().size)
  }

  @Test
  fun safeFormulaEvaluatorWorksAndBlocksInvalidOrDivZero() {
    val base = BigDecimal("100000000")
    val sevenPct = PayrollProEngine.evaluateFormula("BASE * 0.07", base).getOrThrow()
    assertEquals(BigDecimal("7000000"), sevenPct)

    val complex = PayrollProEngine.evaluateFormula("(BASE + 2000000) / 2", base).getOrThrow()
    assertEquals(BigDecimal("51000000"), complex)

    assertTrue(PayrollProEngine.evaluateFormula("BASE / 0", base).isFailure)
    assertTrue(PayrollProEngine.evaluateFormula("BASE + foo()", base).isFailure)
  }

  @Test
  fun seniorityTenureAndCalculationAreAccurate() {
    val start = JalaliDate(1403, 1, 1, 0)
    val asOf = JalaliDate(1405, 1, 1, 0)
    val tenure = PayrollProEngine.calculateServiceTenure(start, asOf)
    assertEquals(2, tenure.years)
    assertEquals(0, tenure.months)
    assertEquals(0, tenure.days)

    val (amount, detail) =
      PayrollProEngine.calculateSeniorityAmountRial(tenure, BigDecimal("4000000"))
    // 2 years * 30 days * 4,000,000 = 240,000,000 Rial
    assertEquals(BigDecimal("240000000"), amount)
    assertTrue(detail.isNotBlank())

    val key1 = PayrollProEngine.seniorityDedupKey(1L, 10L, "علی رضایی", "1405-01")
    val key2 = PayrollProEngine.seniorityDedupKey(1L, 10L, "علی رضایی", "1405-01")
    assertEquals(key1, key2)
  }

  @Test
  fun loanDeductionIsCappedAndSettlementUpdatesStatus() {
    val loan =
      LoanEntity(
        id = 7L,
        employeeName = "سارا",
        title = "وام مسکن",
        principalRial = "100000000",
        totalInstallments = 10,
        installmentAmountRial = "10000000",
        remainingBalanceRial = "4000000", // smaller than scheduled installment!
        status = LoanStatus.ACTIVE.name,
      )
    val safeDed = PayrollProEngine.safeLoanDeductionRial(loan)
    assertEquals(BigDecimal("4000000"), safeDed)

    val (settledLoan, inst) =
      PayrollProEngine.applyLoanPayment(
        loan = loan,
        paymentRial = BigDecimal("10000000"), // attempted overpayment capped to 4,000,000
        monthKey = "1405-02",
        installmentNumber = 10,
        paidDateJalali = "1405-02-01",
        paymentType = "AUTO_PAYROLL",
        note = "آخرین قسط",
      )
    assertEquals("4000000", inst.amountRial)
    assertEquals("0", settledLoan.remainingBalanceRial)
    assertEquals(LoanStatus.SETTLED.name, settledLoan.status)

    val rescheduled = PayrollProEngine.rescheduleLoan(loan, 4, "تغییر دوره بازپرداخت")
    assertEquals("1000000", rescheduled.installmentAmountRial)
    assertTrue(rescheduled.scheduleHistoryJson.contains("تغییر دوره بازپرداخت"))
  }

  @Test
  fun companyPolicyHandlesThursday4hAndThursdayHolidayAndCustomHolidays() {
    // 1405-01-06 is Thursday (Farvardin 6, 1405 = Thursday 2026-03-26)
    val dayCode = PayrollProEngine.jalaliDateDayCode(1405, 1, 6)
    assertEquals("THU", dayCode)

    val shift = WorkShiftEntity(id = 1L, name = "عادی", startMinuteOfDay = 480, endMinuteOfDay = 990, breakAllowedMinutes = 30)
    val record =
      AttendanceRecordEntity(
        dateKey = "1405-01-06",
        jalaliYear = 1405,
        jalaliMonth = 1,
        jalaliDay = 6,
        shiftId = 1L,
        checkInMinute = 480, // 08:00
        checkOutMinute = 840, // 14:00 (6 hours worked)
      )

    // Policy A: Thursday 4h required -> 4h regular + 2h overtime
    val halfDayPolicy =
      CompanyWorkPolicyEntity(
        companyId = 1L,
        companyName = "شرکت الف",
        thursdayMode = ThursdayMode.HALF_DAY.name,
        thursdayRequiredMinutes = 240,
        thursdayOvertimeEnabled = true,
        thursdayAsHolidayWork = false,
      )
    val metricsA = AttendanceCalculator.calculateDailyMetrics(record, shift, halfDayPolicy)
    assertEquals(240, metricsA.regularMinutes)
    assertEquals(120, metricsA.overtimeMinutes)
    assertEquals(0, metricsA.holidayMinutes)
    assertTrue(metricsA.isThursdayPolicyApplied)

    // Policy B: Thursday holiday -> all 6h become holiday work
    val holidayPolicy =
      CompanyWorkPolicyEntity(
        companyId = 2L,
        companyName = "شرکت ب",
        thursdayMode = ThursdayMode.HOLIDAY.name,
      )
    val metricsB = AttendanceCalculator.calculateDailyMetrics(record, shift, holidayPolicy)
    assertEquals(0, metricsB.regularMinutes)
    assertEquals(0, metricsB.overtimeMinutes)
    assertEquals(360, metricsB.holidayMinutes)

    // Policy C: Custom company holiday on a normal Saturday
    val customHolidayPolicy =
      halfDayPolicy.copy(customHolidaysJson = PayrollProEngine.encodeCustomHolidays(listOf("1405-01-06")))
    val metricsC = AttendanceCalculator.calculateDailyMetrics(record, shift, customHolidayPolicy)
    assertEquals(360, metricsC.holidayMinutes)
  }

  @Test
  fun builtInNewsSourcesAreValidAndAutoCategorizerCoversAll6Buckets() {
    assertTrue(DefaultNewsSources.builtInSources.size >= 5)
    DefaultNewsSources.builtInSources.forEach { src ->
      assertTrue(
        "Invalid built-in URL: ${src.feedUrl}",
        NewsRepository.validatePublicFeedUrl(src.feedUrl).isSuccess,
      )
    }

    assertEquals(
      NewsCategory.INSURANCE.id,
      NewsAutoCategorizer.classify("افزایش مستمری بازنشستگان تأمین اجتماعی", "", NewsCategory.GENERAL.id),
    )
    assertEquals(
      NewsCategory.LABOR_LAW.id,
      NewsAutoCategorizer.classify("اصلاح ماده ۴۱ قانون کار", "", NewsCategory.GENERAL.id),
    )
    assertEquals(
      NewsCategory.WAGES.id,
      NewsAutoCategorizer.classify("تعیین حداقل دستمزد و بن کارگری", "", NewsCategory.GENERAL.id),
    )
    assertEquals(
      NewsCategory.HOT_WORKERS.id,
      NewsAutoCategorizer.classify("تجمع کارگران کارخانه در اعتراض به معوقات", "", NewsCategory.GENERAL.id),
    )
    assertEquals(
      NewsCategory.ECONOMY.id,
      NewsAutoCategorizer.classify("کاهش نرخ تورم و تغییرات بازار ارز", "", NewsCategory.GENERAL.id),
    )
    assertEquals(
      NewsCategory.GENERAL.id,
      NewsAutoCategorizer.classify("افتتاح نمایشگاه بین‌المللی کتاب", "", NewsCategory.GENERAL.id),
    )

    // Remote feed config parser rejects localhost/private IPs
    val parsed =
      DefaultNewsSources.parseRemoteFeedConfigJson(
        """{"sources":[{"title":"Valid","feedUrl":"https://www.ilna.ir/feeds/","categoryId":"wages"},{"title":"Local","feedUrl":"http://127.0.0.1/rss"}]}"""
      ).getOrThrow()
    assertEquals(1, parsed.size)
    assertEquals("Valid", parsed.first().title)
  }

  @Test
  fun backupPreviewSupportsV1V2AndV3() {
    val v1 = """{"schemaVersion":1,"attendanceRecords":[{}]}"""
    val v2 = """{"schemaVersion":2,"companies":[{}]}"""
    val v3 = """{"schemaVersion":3,"payrollItems":[{}],"companyLoans":[{}],"companyWorkPolicies":[{}]}"""
    val bad = """{"hello":"world"}"""

    assertTrue(BackupManager.previewJson(v1).isValid)
    assertEquals(1, BackupManager.previewJson(v1).attendanceCount)

    assertTrue(BackupManager.previewJson(v2).isValid)
    assertEquals(1, BackupManager.previewJson(v2).enterpriseRecordsCount)

    val p3 = BackupManager.previewJson(v3)
    assertTrue(p3.isValid)
    assertEquals(3, p3.enterpriseRecordsCount)

    assertFalse(BackupManager.previewJson(bad).isValid)
  }
}
