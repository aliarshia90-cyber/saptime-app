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

  fun formatLong(value: Long): String = convert(value.toString())

  fun formatTwoDigits(value: Int): String = convert(value.toString().padStart(2, '0'))

  fun formatMinutesAsHoursMinutes(totalMinutes: Int): String {
    val safe = totalMinutes.coerceAtLeast(0)
    val h = safe / 60
    val m = safe % 60
    return "${formatInt(h)}:${formatTwoDigits(m)}"
  }

  fun formatTimeOfDay(minuteOfDay: Int): String {
    val safe = ((minuteOfDay % 1440) + 1440) % 1440
    val h = safe / 60
    val m = safe % 60
    return "${formatTwoDigits(h)}:${formatTwoDigits(m)}"
  }
}

data class JalaliDate(
  val year: Int,
  val month: Int,
  val day: Int,
  val calendarDayOfWeek: Int,
) {
  val dateKey: String
    get() = "${year}-${month.toString().padStart(2, '0')}-${day.toString().padStart(2, '0')}"

  val monthKey: String
    get() = "${year}-${month.toString().padStart(2, '0')}"

  val monthName: String
    get() = JalaliCalendar.monthName(month)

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
  private val monthNames =
    listOf(
      "فروردین",
      "اردیبهشت",
      "خرداد",
      "تیر",
      "مرداد",
      "شهریور",
      "مهر",
      "آبان",
      "آذر",
      "دی",
      "بهمن",
      "اسفند",
    )

  private val gregorianMonthNamesFa =
    listOf(
      "ژانویه",
      "فوریه",
      "مارس",
      "آوریل",
      "مه",
      "ژوئن",
      "ژوئیه",
      "اوت",
      "سپتامبر",
      "اکتبر",
      "نوامبر",
      "دسامبر",
    )

  fun monthName(month: Int): String = monthNames.getOrElse(month - 1) { "" }

  fun gregorianMonthNameFa(month: Int): String = gregorianMonthNamesFa.getOrElse(month - 1) { "" }

  fun today(calendar: Calendar = Calendar.getInstance()): JalaliDate {
    val gy = calendar.get(Calendar.YEAR)
    val gm = calendar.get(Calendar.MONTH) + 1
    val gd = calendar.get(Calendar.DAY_OF_MONTH)
    val dow = calendar.get(Calendar.DAY_OF_WEEK)
    val (jy, jm, jd) = gregorianToJalali(gy, gm, gd)
    return JalaliDate(year = jy, month = jm, day = jd, calendarDayOfWeek = dow)
  }

  fun fromJalali(jy: Int, jm: Int, jd: Int): JalaliDate {
    val (gy, gm, gd) = jalaliToGregorian(jy, jm, jd)
    val cal =
      Calendar.getInstance().apply {
        set(Calendar.YEAR, gy)
        set(Calendar.MONTH, gm - 1)
        set(Calendar.DAY_OF_MONTH, gd)
      }
    return JalaliDate(jy, jm, jd, cal.get(Calendar.DAY_OF_WEEK))
  }

  fun toDateKey(jy: Int, jm: Int, jd: Int): String =
    "${jy}-${jm.toString().padStart(2, '0')}-${jd.toString().padStart(2, '0')}"

  fun toMonthKey(jy: Int, jm: Int): String =
    "${jy}-${jm.toString().padStart(2, '0')}"

  fun parseDateKey(dateKey: String): Triple<Int, Int, Int>? {
    val parts = dateKey.split("-")
    if (parts.size != 3) return null
    val y = parts[0].toIntOrNull() ?: return null
    val m = parts[1].toIntOrNull() ?: return null
    val d = parts[2].toIntOrNull() ?: return null
    return Triple(y, m, d)
  }

  fun isLeapYear(jy: Int): Boolean {
    val breaks =
      intArrayOf(
        -61, 9, 38, 199, 426, 686, 756, 818, 1111, 1181,
        1210, 1635, 2060, 2097, 2192, 2262, 2324, 2394, 2456, 3178,
      )
    var jp = breaks[0]
    var jump = 0
    var leapJ = -14
    for (i in 1 until breaks.size) {
      val jm = breaks[i]
      jump = jm - jp
      if (jy < jm) break
      leapJ += (jump / 33) * 8 + ((jump % 33) / 4)
      jp = jm
    }
    var n = jy - jp
    if (jump - n < 6) n = n - jump + ((jump + 4) / 33) * 33
    var leap = (((n + 1) % 33) - 1) % 4
    if (leap == -1) leap = 4
    return leap == 0
  }

  fun monthLength(jy: Int, jm: Int): Int =
    when {
      jm in 1..6 -> 31
      jm in 7..11 -> 30
      jm == 12 -> if (isLeapYear(jy)) 30 else 29
      else -> 30
    }

  fun prevMonth(jy: Int, jm: Int): Pair<Int, Int> = if (jm == 1) (jy - 1) to 12 else jy to (jm - 1)

  fun nextMonth(jy: Int, jm: Int): Pair<Int, Int> = if (jm == 12) (jy + 1) to 1 else jy to (jm + 1)

  fun dayOfWeekColumnIndex(calendarDayOfWeek: Int): Int =
    when (calendarDayOfWeek) {
      Calendar.SATURDAY -> 0
      Calendar.SUNDAY -> 1
      Calendar.MONDAY -> 2
      Calendar.TUESDAY -> 3
      Calendar.WEDNESDAY -> 4
      Calendar.THURSDAY -> 5
      Calendar.FRIDAY -> 6
      else -> 0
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

  fun jalaliToGregorian(jy: Int, jm: Int, jd: Int): Triple<Int, Int, Int> {
    val jy1 = jy + 1595
    var days =
      -355668 +
        (365 * jy1) +
        ((jy1 / 33) * 8) +
        (((jy1 % 33) + 3) / 4) +
        jd +
        (if (jm < 7) (jm - 1) * 31 else ((jm - 7) * 30) + 186)
    var gy = 400 * (days / 146097)
    days %= 146097
    if (days > 36524) {
      gy += 100 * (--days / 36524)
      days %= 36524
      if (days >= 365) days++
    }
    gy += 4 * (days / 1461)
    days %= 1461
    if (days > 365) {
      gy += (days - 1) / 365
      days = (days - 1) % 365
    }
    var gd = days + 1
    val salA =
      intArrayOf(
        0,
        31,
        if ((gy % 4 == 0 && gy % 100 != 0) || (gy % 400 == 0)) 29 else 28,
        31,
        30,
        31,
        30,
        31,
        31,
        30,
        31,
        30,
        31,
      )
    var gm = 0
    while (gm < 13 && gd > salA[gm]) {
      gd -= salA[gm]
      gm++
    }
    return Triple(gy, gm, gd)
  }
}
