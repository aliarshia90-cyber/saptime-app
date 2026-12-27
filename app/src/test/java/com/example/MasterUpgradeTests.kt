package com.example

import com.example.core.attendance.AttendanceCalculator
import com.example.core.backup.BackupManager
import com.example.core.designsystem.SabttimeThemes
import com.example.core.designsystem.ThemeFamily
import com.example.core.news.NewsRepository
import com.example.core.news.RssAtomParser
import com.example.core.payroll.PayrollCalculator
import com.example.core.payroll.PayrollPeriodEngine
import com.example.core.preferences.UserPreferencesRepository
import com.example.data.local.entity.AttendanceRecordEntity
import com.example.data.local.entity.AttendanceStatus
import com.example.data.local.entity.MonthlySalaryConfigEntity
import com.example.data.local.entity.WorkShiftEntity
import java.io.ByteArrayInputStream
import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MasterUpgradeTests {

  @Test
  fun themes_groupedAcrossClassicMinimalAndGlass() {
    assertEquals(3, SabttimeThemes.byFamily(ThemeFamily.CLASSIC).size)
    assertEquals(3, SabttimeThemes.byFamily(ThemeFamily.MINIMAL).size)
    assertEquals(3, SabttimeThemes.byFamily(ThemeFamily.GLASS).size)
  }

  @Test
  fun attendance_missionHasNoLateOrEarlyPenaltyAndHolidayWorkIsSeparated() {
    val shift =
      WorkShiftEntity(
        id = 1L,
        name = "روزکار",
        startMinuteOfDay = 8 * 60,
        endMinuteOfDay = 16 * 60 + 30,
        breakAllowedMinutes = 30,
        graceLateMinutes = 0,
      )
    val mission =
      AttendanceRecordEntity(
        dateKey = "1405-01-10",
        jalaliYear = 1405,
        jalaliMonth = 1,
        jalaliDay = 10,
        shiftId = 1L,
        checkInMinute = 9 * 60 + 15,
        checkOutMinute = 15 * 60,
        status = AttendanceStatus.MISSION.name,
      )
    val holiday =
      AttendanceRecordEntity(
        dateKey = "1405-01-11",
        jalaliYear = 1405,
        jalaliMonth = 1,
        jalaliDay = 11,
        shiftId = 1L,
        checkInMinute = 9 * 60,
        checkOutMinute = 13 * 60,
        status = AttendanceStatus.HOLIDAY.name,
      )

    val missionMetrics = AttendanceCalculator.calculateDailyMetrics(mission, shift)
    assertEquals(0, missionMetrics.lateMinutes)
    assertEquals(0, missionMetrics.earlyDepartureMinutes)
    assertEquals(0, missionMetrics.holidayMinutes)

    val holidayMetrics = AttendanceCalculator.calculateDailyMetrics(holiday, shift)
    assertEquals(240, holidayMetrics.holidayMinutes)
    assertEquals(0, holidayMetrics.overtimeMinutes)

    val summary =
      AttendanceCalculator.summarize(
        records = listOf(mission, holiday),
        leaves = emptyList(),
        shiftsById = mapOf(1L to shift),
      )
    assertEquals(1, summary.missionDays)
    assertEquals(240, summary.totalHolidayMinutes)
    assertEquals(0, summary.totalOvertimeMinutes)
  }

  @Test
  fun payroll_pricesHolidayWorkSeparatelyFromOvertime() {
    val shift =
      WorkShiftEntity(
        id = 1L,
        name = "عادی",
        startMinuteOfDay = 8 * 60,
        endMinuteOfDay = 16 * 60,
        breakAllowedMinutes = 0,
      )
    val config =
      MonthlySalaryConfigEntity(
        monthKey = "1405-01",
        jalaliYear = 1405,
        jalaliMonth = 1,
        baseSalaryRial = "220000000",
        standardMonthlyHours = "220",
        overtimeMultiplier = "1.4",
        holidayMultiplier = "1.4",
      )
    val holidayWork =
      AttendanceRecordEntity(
        dateKey = "1405-01-12",
        jalaliYear = 1405,
        jalaliMonth = 1,
        jalaliDay = 12,
        shiftId = 1L,
        checkInMinute = 8 * 60,
        checkOutMinute = 12 * 60,
        status = AttendanceStatus.HOLIDAY.name,
      )

    val breakdown =
      PayrollCalculator.calculate(
        config = config,
        customItems = emptyList(),
        monthAttendance = listOf(holidayWork),
        shiftsById = mapOf(1L to shift),
        todayDateKey = "1405-01-12",
        weekDateKeys = setOf("1405-01-12"),
      )

    assertEquals(0, breakdown.effectiveOvertimePay.compareTo(BigDecimal.ZERO))
    // 4 hours * (1,000,000 * 1.4) = 5,600,000 Rial
    assertEquals(0, breakdown.holidayWorkPay.compareTo(BigDecimal("5600000")))
    assertTrue(breakdown.grossPay > BigDecimal("220000000"))
  }

  @Test
  fun payrollPeriodEngine_handlesLeapYearAndRejectsOverlaps() {
    // 1403 is Jalali leap year (Esfand = 30 days), 1404 is non-leap (Esfand = 29 days)
    val esfand1403 =
      PayrollPeriodEngine.buildCustomPeriod(
        year = 1403,
        month = 12,
        title = "اسفند ۱۴۰۳",
        startDayOfMonth = 1,
        endDayOfMonth = 29,
        cutoffDay = 30,
        standardMonthlyHours = "220",
        workingDaysCount = 25,
        includeFridaysAsHolidayWork = true,
      )
    assertEquals("1403-12-30", esfand1403.endDateKey)

    val esfand1404 =
      PayrollPeriodEngine.buildCustomPeriod(
        year = 1404,
        month = 12,
        title = "اسفند ۱۴۰۴",
        startDayOfMonth = 1,
        endDayOfMonth = 30,
        cutoffDay = 29,
        standardMonthlyHours = "220",
        workingDaysCount = 25,
        includeFridaysAsHolidayWork = true,
      )
    assertEquals("1404-12-29", esfand1404.endDateKey)

    val overlapping =
      PayrollPeriodEngine.buildMonthlyPeriod(year = 1404, month = 12)
    val validation = PayrollPeriodEngine.validatePeriod(overlapping, listOf(esfand1404))
    assertFalse(validation.isValid)
    assertTrue(validation.errors.isNotEmpty())
  }

  @Test
  fun saltedHashes_roundTripAndRemainBackwardCompatibleWithLegacySha256() {
    val pattern = listOf(0, 1, 2, 5, 8)
    val salted = UserPreferencesRepository.saltedSha256(pattern.joinToString("-"))
    assertTrue(salted.startsWith("v2:"))
    assertTrue(UserPreferencesRepository.verifyPattern(pattern, salted))
    assertFalse(UserPreferencesRepository.verifyPattern(listOf(0, 1, 2, 4, 8), salted))

    val legacy = UserPreferencesRepository.sha256(pattern.joinToString("-"))
    assertTrue(UserPreferencesRepository.verifyPattern(pattern, legacy))

    val supSalted = UserPreferencesRepository.saltedSha256("sup:MyPass123")
    assertTrue(UserPreferencesRepository.verifySupervisorPassword("MyPass123", supSalted))
    assertFalse(UserPreferencesRepository.verifySupervisorPassword("Wrong", supSalted))
  }

  @Test
  fun backupPreview_validatesV1AndV2AndRejectsMalformedJson() {
    val v2 =
      """{"schemaVersion":2,"attendanceRecords":[],"monthlySalaryConfigs":[{}],"teamMembers":[],"companies":[{},{}]}"""
    val p2 = BackupManager.previewJson(v2)
    assertTrue(p2.isValid)
    assertEquals(2, p2.schemaVersion)
    assertEquals(1, p2.salaryConfigsCount)
    assertEquals(2, p2.enterpriseRecordsCount)

    val v1 = """{"schemaVersion":1,"attendanceRecords":[{}],"monthlySalaryConfigs":[]}"""
    val p1 = BackupManager.previewJson(v1)
    assertTrue(p1.isValid)
    assertEquals(1, p1.schemaVersion)
    assertEquals(1, p1.attendanceCount)

    val bad = BackupManager.previewJson("{not json")
    assertFalse(bad.isValid)
  }

  @Test
  fun newsUrlValidator_blocksLocalPrivateAndUnsafeSchemes() {
    assertTrue(NewsRepository.validatePublicFeedUrl("https://example.org/rss.xml").isSuccess)
    assertTrue(NewsRepository.validatePublicFeedUrl("http://news.example.com/feed").isSuccess)
    assertTrue(NewsRepository.validatePublicFeedUrl("http://localhost/feed").isFailure)
    assertTrue(NewsRepository.validatePublicFeedUrl("http://127.0.0.1/feed").isFailure)
    assertTrue(NewsRepository.validatePublicFeedUrl("http://192.168.1.5/feed").isFailure)
    assertTrue(NewsRepository.validatePublicFeedUrl("http://10.0.0.1/feed").isFailure)
    assertTrue(NewsRepository.validatePublicFeedUrl("file:///etc/passwd").isFailure)
    assertTrue(NewsRepository.validatePublicFeedUrl("javascript:alert(1)").isFailure)
  }

  @Test
  fun rssAtomParser_parsesRssAndAtomAndStripsHtml() {
    val rssXml =
      """
      <rss version="2.0" xmlns:media="http://search.yahoo.com/mrss/">
        <channel>
          <title>Labor Feed</title>
          <item>
            <title>خبر &lt;b&gt;بیمه&lt;/b&gt; کارگری</title>
            <link>https://example.org/article-1</link>
            <description><![CDATA[<p>جزئیات مصوبه جدید</p>]]></description>
            <media:thumbnail url="https://example.org/img1.jpg" />
            <pubDate>Mon, 15 Dec 2025 10:00:00 +0330</pubDate>
          </item>
        </channel>
      </rss>
      """.trimIndent()

    val rssItems = RssAtomParser.parse(ByteArrayInputStream(rssXml.toByteArray(Charsets.UTF_8)))
    assertEquals(1, rssItems.size)
    assertEquals("خبر بیمه کارگری", rssItems[0].title)
    assertEquals("https://example.org/img1.jpg", rssItems[0].imageUrl)
    assertTrue(rssItems[0].summary.contains("جزئیات مصوبه جدید"))
    assertFalse(rssItems[0].summary.contains("<p>"))

    val atomXml =
      """
      <feed xmlns="http://www.w3.org/2005/Atom">
        <title>Labor Atom</title>
        <entry>
          <id>tag:example.org,2025:2</id>
          <title>بخشنامه دستمزد</title>
          <link rel="alternate" href="https://example.org/article-2" />
          <summary>خلاصه بخشنامه</summary>
          <updated>2025-12-16T08:00:00Z</updated>
        </entry>
      </feed>
      """.trimIndent()

    val atomItems = RssAtomParser.parse(ByteArrayInputStream(atomXml.toByteArray(Charsets.UTF_8)))
    assertEquals(1, atomItems.size)
    assertEquals("بخشنامه دستمزد", atomItems[0].title)
    assertEquals("https://example.org/article-2", atomItems[0].linkUrl)
  }
}
