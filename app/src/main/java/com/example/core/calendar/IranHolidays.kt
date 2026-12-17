package com.example.core.calendar

import java.util.Calendar
import kotlin.math.floor

data class CalendarOccasion(
  val title: String,
  val isOfficialHoliday: Boolean,
  val sourceLabel: String,
)

data class HijriDate(val year: Int, val month: Int, val day: Int)

object IranHolidays {
  private val solarOccasions: Map<Pair<Int, Int>, List<CalendarOccasion>> =
    mapOf(
      (1 to 1) to listOf(CalendarOccasion("جشن نوروز", true, "شمسی")),
      (1 to 2) to listOf(CalendarOccasion("عید نوروز", true, "شمسی")),
      (1 to 3) to listOf(CalendarOccasion("عید نوروز", true, "شمسی")),
      (1 to 4) to listOf(CalendarOccasion("عید نوروز", true, "شمسی")),
      (1 to 12) to listOf(CalendarOccasion("روز جمهوری اسلامی", true, "شمسی")),
      (1 to 13) to listOf(CalendarOccasion("روز طبیعت (سیزده‌بدر)", true, "شمسی")),
      (2 to 12) to listOf(CalendarOccasion("روز معلم", false, "شمسی")),
      (3 to 14) to listOf(CalendarOccasion("رحلت امام خمینی (ره)", true, "شمسی")),
      (3 to 15) to listOf(CalendarOccasion("قیام ۱۵ خرداد", true, "شمسی")),
      (5 to 17) to listOf(CalendarOccasion("روز خبرنگار", false, "شمسی")),
      (6 to 1) to listOf(CalendarOccasion("روز پزشک", false, "شمسی")),
      (9 to 16) to listOf(CalendarOccasion("روز دانشجو", false, "شمسی")),
      (9 to 30) to listOf(CalendarOccasion("شب یلدا", false, "شمسی")),
      (11 to 22) to listOf(CalendarOccasion("پیروزی انقلاب اسلامی", true, "شمسی")),
      (12 to 5) to listOf(CalendarOccasion("روز مهندس", false, "شمسی")),
      (12 to 29) to listOf(CalendarOccasion("روز ملی شدن صنعت نفت", true, "شمسی")),
    )

  private val lunarOccasions: Map<Pair<Int, Int>, List<CalendarOccasion>> =
    mapOf(
      (1 to 9) to listOf(CalendarOccasion("تاسوعای حسینی", true, "قمری")),
      (1 to 10) to listOf(CalendarOccasion("عاشورای حسینی", true, "قمری")),
      (2 to 20) to listOf(CalendarOccasion("اربعین حسینی", true, "قمری")),
      (2 to 28) to listOf(CalendarOccasion("رحلت پیامبر اکرم (ص) و شهادت امام حسن (ع)", true, "قمری")),
      (2 to 30) to listOf(CalendarOccasion("شهادت امام رضا (ع)", true, "قمری")),
      (3 to 8) to listOf(CalendarOccasion("شهادت امام حسن عسکری (ع)", true, "قمری")),
      (3 to 17) to listOf(CalendarOccasion("میلاد پیامبر اکرم (ص) و امام صادق (ع)", true, "قمری")),
      (6 to 3) to listOf(CalendarOccasion("شهادت حضرت فاطمه زهرا (س)", true, "قمری")),
      (7 to 13) to listOf(CalendarOccasion("ولادت امام علی (ع) و روز پدر", true, "قمری")),
      (7 to 27) to listOf(CalendarOccasion("مبعث پیامبر اکرم (ص)", true, "قمری")),
      (8 to 15) to listOf(CalendarOccasion("ولادت امام زمان (عج)", true, "قمری")),
      (9 to 21) to listOf(CalendarOccasion("شهادت امام علی (ع)", true, "قمری")),
      (10 to 1) to listOf(CalendarOccasion("عید سعید فطر", true, "قمری")),
      (10 to 2) to listOf(CalendarOccasion("تعطیل عید فطر", true, "قمری")),
      (10 to 25) to listOf(CalendarOccasion("شهادت امام جعفر صادق (ع)", true, "قمری")),
      (12 to 10) to listOf(CalendarOccasion("عید سعید قربان", true, "قمری")),
      (12 to 18) to listOf(CalendarOccasion("عید سعید غدیر خم", true, "قمری")),
    )

  fun gregorianToHijri(gy: Int, gm: Int, gd: Int): HijriDate {
    val mPart = floor((gm - 14) / 12.0).toInt()
    val jd =
      ((1461 * (gy + 4800 + mPart)) / 4) +
        ((367 * (gm - 2 - 12 * mPart)) / 12) -
        ((3 * ((gy + 4900 + mPart) / 100)) / 4) +
        gd -
        32075
    var l = jd - 1948440 + 10632
    val n = (l - 1) / 10631
    l = l - 10631 * n + 354
    val j =
      ((10985 - l) / 5316) * ((50 * l) / 17719) + (l / 5670) * ((43 * l) / 15238)
    l =
      l - ((30 - j) / 15) * ((17719 * j) / 50) - (j / 16) * ((15238 * j) / 43) + 29
    val hm = (24 * l) / 709
    val hd = l - (709 * hm) / 24
    val hy = 30 * n + j - 30
    return HijriDate(hy, hm, hd)
  }

  fun getOccasions(jalaliDate: JalaliDate): List<CalendarOccasion> {
    val result = mutableListOf<CalendarOccasion>()
    if (jalaliDate.calendarDayOfWeek == Calendar.FRIDAY) {
      result += CalendarOccasion("تعطیل پایان هفته (جمعه)", true, "تقویم")
    }
    solarOccasions[jalaliDate.month to jalaliDate.day]?.let { result.addAll(it) }
    val (gy, gm, gd) =
      JalaliCalendar.jalaliToGregorian(jalaliDate.year, jalaliDate.month, jalaliDate.day)
    val hijri = gregorianToHijri(gy, gm, gd)
    lunarOccasions[hijri.month to hijri.day]?.let { result.addAll(it) }
    return result
  }

  fun isHoliday(jalaliDate: JalaliDate): Boolean =
    getOccasions(jalaliDate).any { it.isOfficialHoliday }
}
