package com.example.core.calendar

import java.util.Calendar

object PersianDigits {
  private val persianChars = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')

  fun convert(input: String): String {
    val sb = StringBuilder(input.length)
    for (ch in input) {
      if (ch in '0'..'9') {
        sb.append(persianChars[ch - '0'])
      } else {
        sb.append(ch)
      }
    }
    return sb.toString()
  }

  fun formatInt(value: Int): String = convert(value.toString())

  fun formatTwoDigits(value: Int): String = convert(value.toString().padStart(2, '0'))
}

data class JalaliDate(
  val year: Int,
  val month: Int,
  val day: Int,
  val calendarDayOfWeek: Int,
) {
  val monthName: String
    get() =
      when (month) {
        1 -> "فروردین"
        2 -> "اردیبهشت"
        3 -> "خرداد"
        4 -> "تیر"
        5 -> "مرداد"
        6 -> "شهریور"
        7 -> "مهر"
        8 -> "آبان"
        9 -> "آذر"
        10 -> "دی"
        11 -> "بهمن"
        12 -> "اسفند"
        else -> ""
      }

  val weekDayName: String
    get() =
      when (calendarDayOfWeek) {
        Calendar.SATURDAY -> "شنبه"
        Calendar.SUNDAY -> "یکشنبه"
        Calendar.MONDAY -> "دوشنبه"
        Calendar.TUESDAY -> "سه‌شنبه"
        Calendar.WEDNESDAY -> "چهارشنبه"
        Calendar.THURSDAY -> "پنج‌شنبه"
        Calendar.FRIDAY -> "جمعه"
        else -> ""
      }

  val seasonName: String
    get() =
      when (month) {
        in 1..3 -> "بهار"
        in 4..6 -> "تابستان"
        in 7..9 -> "پاییز"
        else -> "زمستان"
      }

  val formattedNumeric: String
    get() =
      "${PersianDigits.formatInt(year)}/${PersianDigits.formatTwoDigits(month)}/${PersianDigits.formatTwoDigits(day)}"

  val formattedLong: String
    get() = "$weekDayName ${PersianDigits.formatInt(day)} $monthName ${PersianDigits.formatInt(year)}"
}

object JalaliCalendar {
  fun today(calendar: Calendar = Calendar.getInstance()): JalaliDate {
    val gy = calendar.get(Calendar.YEAR)
    val gm = calendar.get(Calendar.MONTH) + 1
    val gd = calendar.get(Calendar.DAY_OF_MONTH)
    val dow = calendar.get(Calendar.DAY_OF_WEEK)
    val (jy, jm, jd) = gregorianToJalali(gy, gm, gd)
    return JalaliDate(year = jy, month = jm, day = jd, calendarDayOfWeek = dow)
  }

  fun gregorianToJalali(gy: Int, gm: Int, gd: Int): Triple<Int, Int, Int> {
    val gdm = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)
    val gy2 = if (gm > 2) gy + 1 else gy
    var days =
      355666 +
        (365 * gy) +
        ((gy2 + 3) / 4) -
        ((gy2 + 99) / 100) +
        ((gy2 + 399) / 400) +
        gd +
        gdm[gm - 1]
    var jy = -1595 + (33 * (days / 12053))
    days %= 12053
    jy += 4 * (days / 1461)
    days %= 1461
    if (days > 365) {
      jy += (days - 1) / 365
      days = (days - 1) % 365
    }
    val jm: Int
    val jd: Int
    if (days < 186) {
      jm = 1 + (days / 31)
      jd = 1 + (days % 31)
    } else {
      jm = 7 + ((days - 186) / 30)
      jd = 1 + ((days - 186) % 30)
    }
    return Triple(jy, jm, jd)
  }
}
