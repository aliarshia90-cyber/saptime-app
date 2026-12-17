package com.example

import com.example.core.attendance.AttendanceCalculator
import com.example.core.billing.MyketBillingError
import com.example.core.billing.MyketBillingManager
import com.example.core.billing.MyketPurchaseResult
import com.example.core.calendar.JalaliCalendar
import com.example.core.calendar.PersianDigits
import com.example.core.designsystem.SabttimeFonts
import com.example.core.designsystem.SabttimeThemes
import com.example.core.payroll.PayrollCalculator
import com.example.core.prayer.PrayerTimesCalculator
import com.example.core.preferences.DashboardCardId
import com.example.core.preferences.UserPreferencesRepository
import com.example.data.local.entity.AttendanceRecordEntity
import com.example.data.local.entity.CustomSalaryItemEntity
import com.example.data.local.entity.MonthlySalaryConfigEntity
import com.example.data.local.entity.PrayerSettingsEntity
import com.example.data.local.entity.WorkShiftEntity
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SabttimeUnitTest {
  @Test
  fun jalaliConversion_roundTripMatchesKnownDates() {
    assertEquals(Triple(1405, 1, 1), JalaliCalendar.gregorianToJalali(2026, 3, 21))
    assertEquals(Triple(1405, 9, 25), JalaliCalendar.gregorianToJalali(2026, 12, 16))
    assertEquals(Triple(2026, 12, 16), JalaliCalendar.jalaliToGregorian(1405, 9, 25))
    assertEquals(Triple(2026, 3, 21), JalaliCalendar.jalaliToGregorian(1405, 1, 1))
  }

  @Test
  fun persianDigits_convertsAsciiDigits() {
    assertEquals("۱۴۰۵/۰۹/۲۵", PersianDigits.convert("1405/09/25"))
  }

  @Test
  fun themesAndFonts_matchFreeAndProQuotas() {
    assertEquals(3, SabttimeThemes.all.count { !it.isPro })
    assertEquals(6, SabttimeThemes.all.count { it.isPro })
    assertEquals(9, SabttimeThemes.all.map { it.cardArrangement }.toSet().size)
    assertEquals(3, SabttimeFonts.all.count { !it.isPro })
    assertEquals(5, SabttimeFonts.all.count { it.isPro })
  }

  @Test
  fun attendanceCalculator_computesNetBreakLateEarlyOvertime() {
    val shift =
      WorkShiftEntity(
        id = 1L,
        name = "استاندارد",
        startMinuteOfDay = 8 * 60, // 08:00
        endMinuteOfDay = 16 * 60 + 20, // 16:20 (span 500m - 30m break = 470m scheduled)
        breakAllowedMinutes = 30,
        graceLateMinutes = 10,
      )
    val record =
      AttendanceRecordEntity(
        dateKey = "1405-09-25",
        jalaliYear = 1405,
        jalaliMonth = 9,
        jalaliDay = 25,
        shiftId = 1L,
        checkInMinute = 8 * 60 + 25, // 08:25 -> 15m late after 10m grace
        breakStartMinute = 12 * 60,
        breakEndMinute = 12 * 60 + 30, // 30m break
        checkOutMinute = 18 * 60 + 25, // 18:25 -> 10h span - 30m break = 570m worked
      )
    val metrics = AttendanceCalculator.calculateDailyMetrics(record, shift)
    assertEquals(30, metrics.breakMinutes)
    assertEquals(570, metrics.netWorkedMinutes)
    assertEquals(15, metrics.lateMinutes)
    assertEquals(0, metrics.earlyDepartureMinutes)
    assertEquals(470, metrics.regularMinutes)
    assertEquals(100, metrics.overtimeMinutes)
  }

  @Test
  fun payrollCalculator_usesExactBigDecimalWithoutRoundingDrift() {
    val shift =
      WorkShiftEntity(
        id = 1L,
        name = "۸ ساعته",
        startMinuteOfDay = 8 * 60,
        endMinuteOfDay = 16 * 60,
        breakAllowedMinutes = 0,
        graceLateMinutes = 0,
      )
    // 10 hours worked: 8h regular + 2h overtime
    val rec =
      AttendanceRecordEntity(
        dateKey = "1405-09-25",
        jalaliYear = 1405,
        jalaliMonth = 9,
        jalaliDay = 25,
        shiftId = 1L,
        checkInMinute = 8 * 60,
        checkOutMinute = 18 * 60,
      )
    val config =
      MonthlySalaryConfigEntity(
        monthKey = "1405-09",
        jalaliYear = 1405,
        jalaliMonth = 9,
        baseSalaryRial = "110000000", // 110,000,000 / 220 = exactly 500,000 per hour
        standardMonthlyHours = "220",
        overtimeMultiplier = "1.4", // 700,000 per overtime hour
        housingAllowance = "9000000",
        foodAllowance = "14000000",
        socialSecurityValue = "7", // 7% of 110,000,000 = 7,700,000
        socialSecurityIsPercent = true,
      )
    val customBenefit =
      CustomSalaryItemEntity(
        monthKey = "1405-09",
        title = "بهره‌وری",
        isBenefit = true,
        valueStr = "1000000",
        isPercentage = false,
      )
    val breakdown =
      PayrollCalculator.calculate(
        config = config,
        customItems = listOf(customBenefit),
        monthAttendance = listOf(rec),
        shiftsById = mapOf(1L to shift),
        todayDateKey = "1405-09-25",
        weekDateKeys = setOf("1405-09-25"),
      )

    assertEquals(0, breakdown.normalHourlyRate.compareTo(BigDecimal("500000")))
    assertEquals(0, breakdown.overtimeHourlyRate.compareTo(BigDecimal("700000")))
    // Daily income = 8 * 500,000 + 2 * 700,000 = 5,400,000
    assertEquals(0, breakdown.todayDailyIncome.compareTo(BigDecimal("5400000")))
    // Gross = 110,000,000 + 1,400,000 + 9,000,000 + 14,000,000 + 1,000,000 = 135,400,000
    assertEquals(0, breakdown.grossPay.compareTo(BigDecimal("135400000")))
    // Deductions = 7,700,000 -> Net = 127,700,000
    assertEquals(0, breakdown.netPay.compareTo(BigDecimal("127700000")))

    // Also verify non-terminating division preserves DECIMAL128 precision without early integer truncation
    val nonExactConfig = config.copy(baseSalaryRial = "100000000") // 100M / 220 = 454545.454545...
    val nonExact =
      PayrollCalculator.calculate(
        config = nonExactConfig,
        customItems = emptyList(),
        monthAttendance = listOf(rec),
        shiftsById = mapOf(1L to shift),
        todayDateKey = "1405-09-25",
        weekDateKeys = setOf("1405-09-25"),
      )
    val expectedRate = BigDecimal("100000000").divide(BigDecimal("220"), MathContext.DECIMAL128)
    assertEquals(
      expectedRate.setScale(8, RoundingMode.HALF_UP),
      nonExact.normalHourlyRate.setScale(8, RoundingMode.HALF_UP),
    )
  }

  @Test
  fun prayerTimesCalculator_ordersSunTimesChronologicallyAndAppliesOffset() {
    val date = JalaliCalendar.fromJalali(1405, 9, 25)
    val baseSettings = PrayerSettingsEntity(cityId = "tehran")
    val baseTimes = PrayerTimesCalculator.calculate(date, baseSettings)

    assertTrue(baseTimes.fajrMinutes < baseTimes.sunriseMinutes)
    assertTrue(baseTimes.sunriseMinutes < baseTimes.dhuhrMinutes)
    assertTrue(baseTimes.dhuhrMinutes < baseTimes.maghribMinutes)
    assertTrue(baseTimes.maghribMinutes < baseTimes.ishaMinutes)

    val offsetSettings = baseSettings.copy(fajrOffsetMin = 5, dhuhrOffsetMin = -3)
    val offsetTimes = PrayerTimesCalculator.calculate(date, offsetSettings)
    assertEquals(baseTimes.fajrMinutes + 5, offsetTimes.fajrMinutes)
    assertEquals(baseTimes.dhuhrMinutes - 3, offsetTimes.dhuhrMinutes)
  }

  @Test
  fun payrollCalculator_supportsMaritalAllowanceAndCustomOvertimeRate() {
    val shift =
      WorkShiftEntity(
        id = 1L,
        name = "۸ ساعته",
        startMinuteOfDay = 8 * 60,
        endMinuteOfDay = 16 * 60,
        breakAllowedMinutes = 0,
        graceLateMinutes = 0,
      )
    val rec =
      AttendanceRecordEntity(
        dateKey = "1405-09-25",
        jalaliYear = 1405,
        jalaliMonth = 9,
        jalaliDay = 25,
        shiftId = 1L,
        checkInMinute = 8 * 60,
        checkOutMinute = 18 * 60, // 8h regular + 2h overtime
      )
    val config =
      MonthlySalaryConfigEntity(
        monthKey = "1405-09",
        jalaliYear = 1405,
        jalaliMonth = 9,
        baseSalaryRial = "110000000",
        standardMonthlyHours = "220",
        useCustomOvertimeRate = true,
        customOvertimeRateRial = "1000000", // 1,000,000 per OT hour
        maritalAllowance = "5000000",
        housingAllowance = "9000000",
        foodAllowance = "14000000",
        socialSecurityValue = "0",
        socialSecurityIsPercent = false,
      )
    val breakdown =
      PayrollCalculator.calculate(
        config = config,
        customItems = emptyList(),
        monthAttendance = listOf(rec),
        shiftsById = mapOf(1L to shift),
        todayDateKey = "1405-09-25",
        weekDateKeys = setOf("1405-09-25"),
      )

    assertEquals(0, breakdown.overtimeHourlyRate.compareTo(BigDecimal("1000000")))
    // 2h * 1,000,000 = 2,000,000
    assertEquals(0, breakdown.effectiveOvertimePay.compareTo(BigDecimal("2000000")))
    // Gross = 110M + 2M + 5M (marital) + 9M + 14M = 140,000,000
    assertEquals(0, breakdown.grossPay.compareTo(BigDecimal("140000000")))
  }

  @Test
  fun dashboardCardOrder_preservesCustomOrderAndAppendsMissing() {
    val parsed = DashboardCardId.parseOrder("attendance_and_leaves,today_worked_income,invalid_id")
    assertEquals(DashboardCardId.ATTENDANCE_AND_LEAVES, parsed[0])
    assertEquals(DashboardCardId.TODAY_WORKED_INCOME, parsed[1])
    assertEquals(DashboardCardId.entries.size, parsed.size)
  }

  @Test
  fun patternLockVerification_enforcesMinLengthAndHashMatch() {
    val nodes = listOf(0, 1, 4, 7, 8)
    val hash = UserPreferencesRepository.sha256(nodes.joinToString("-"))
    assertTrue(UserPreferencesRepository.verifyPattern(nodes, hash))
    assertFalse(UserPreferencesRepository.verifyPattern(listOf(0, 1, 4), hash))
    assertFalse(UserPreferencesRepository.verifyPattern(listOf(0, 1, 4, 7, 6), hash))
    assertFalse(UserPreferencesRepository.verifyPattern(nodes, ""))
  }

  @Test
  fun allNineThemes_haveDistinctLayoutsChromeBackgroundsIconsAndFonts() {
    assertEquals(9, SabttimeThemes.all.map { it.cardArrangement }.toSet().size)
    assertEquals(9, SabttimeThemes.all.map { it.chromeStyle }.toSet().size)
    assertEquals(9, SabttimeThemes.all.map { it.backgroundStyle }.toSet().size)
    assertEquals(9, SabttimeThemes.all.map { it.cardVisualStyle }.toSet().size)
    assertEquals(9, SabttimeThemes.all.map { it.iconStyle }.toSet().size)

    val freeThemes = SabttimeThemes.all.filter { !it.isPro }
    assertEquals(3, freeThemes.map { it.pairedFontId }.toSet().size)
    freeThemes.forEach { theme ->
      val font = SabttimeFonts.findById(theme.pairedFontId)
      assertFalse(font.isPro)
    }

    val proThemes = SabttimeThemes.all.filter { it.isPro }
    assertEquals(6, proThemes.size)
    assertTrue(proThemes.map { it.pairedFontId }.toSet().size >= 5)
    proThemes.forEach { theme ->
      assertEquals(theme.pairedFontId, SabttimeFonts.findById(theme.pairedFontId).id)
    }
  }

  @Test
  fun myketVerifyPurchasePayload_rejectsMissingPublicKeyOrSignature() {
    val res = MyketBillingManager.verifyPurchasePayload("{}", "", "", "sabttime_pro_lifetime")
    assertTrue(res is MyketPurchaseResult.Error)
    assertEquals(MyketBillingError.SIGNATURE_INVALID, (res as MyketPurchaseResult.Error).code)
  }

  @Test
  fun dayNightOverride_flipsThemeLightDarkWhileKeepingLayout() {
    val lightDefault = SabttimeThemes.findById("emerald_morning")
    val forcedDark = com.example.ui.theme.resolveEffectiveTheme(
      lightDefault,
      com.example.ui.theme.NightModeOverride.DARK,
    )
    assertTrue(forcedDark.isDark)
    assertEquals(lightDefault.cardArrangement, forcedDark.cardArrangement)

    val telegramDark = SabttimeThemes.findById("midnight_turquoise")
    val forcedLight = com.example.ui.theme.resolveEffectiveTheme(
      telegramDark,
      com.example.ui.theme.NightModeOverride.LIGHT,
    )
    assertFalse(forcedLight.isDark)
    assertEquals(telegramDark.cardArrangement, forcedLight.cardArrangement)
  }

  @Test
  fun supervisorCalculatorAndPasswordVerification_workAccurately() {
    val member =
      com.example.data.local.entity.TeamMemberEntity(
        id = 10L,
        fullName = "علی رضایی",
        roleTitle = "برنامه‌نویس",
        baseSalaryRial = "100000000",
        housingAllowanceRial = "9000000",
        foodAllowanceRial = "14000000",
        bonusRial = "5000000",
        ratingPoints = 90,
      )
    val records =
      listOf(
        com.example.data.local.entity.MemberAttendanceEntity(
          id = 1L,
          memberId = 10L,
          dateKey = "1405-09-25",
          jalaliYear = 1405,
          jalaliMonth = 9,
          jalaliDay = 25,
          checkInMinute = 8 * 60,
          checkOutMinute = 17 * 60,
          status = com.example.data.local.entity.MemberRecordStatus.PRESENT.name,
          bonusRial = "2000000",
        ),
        com.example.data.local.entity.MemberAttendanceEntity(
          id = 2L,
          memberId = 10L,
          dateKey = "1405-09-26",
          jalaliYear = 1405,
          jalaliMonth = 9,
          jalaliDay = 26,
          status = com.example.data.local.entity.MemberRecordStatus.LEAVE_HOURLY.name,
          leaveHours = 2.5,
        ),
      )
    val stats =
      com.example.feature.supervisor.SupervisorCalculator.computeStats(
        member = member,
        records = records,
        specialDates = emptyList(),
        year = 1405,
        month = 9,
        todayDateKey = "1405-09-25",
      )
    assertEquals(540, stats.workedMinutesMonth)
    assertEquals(2.5, stats.leaveHoursTotal, 0.01)
    assertEquals(0, stats.totalBenefitsRial.compareTo(BigDecimal("30000000")))
    assertEquals(0, stats.estimatedCompensationRial.compareTo(BigDecimal("130000000")))

    val hash = UserPreferencesRepository.sha256("sup:1234")
    assertTrue(UserPreferencesRepository.verifySupervisorPassword("1234", hash))
    assertFalse(UserPreferencesRepository.verifySupervisorPassword("9999", hash))
  }
}
