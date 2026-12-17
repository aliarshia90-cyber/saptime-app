package com.example.core.prayer

import com.example.core.calendar.JalaliCalendar
import com.example.core.calendar.JalaliDate
import com.example.core.calendar.PersianDigits
import com.example.data.local.entity.PrayerSettingsEntity
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin

data class PrayerTimes(
  val cityNameFa: String,
  val fajrMinutes: Int,
  val sunriseMinutes: Int,
  val dhuhrMinutes: Int,
  val maghribMinutes: Int,
  val ishaMinutes: Int,
  val midnightMinutes: Int,
) {
  fun formatTime(minutesOfDay: Int): String = PersianDigits.formatTimeOfDay(minutesOfDay)
}

/**
 * Astronomical offline prayer time calculator using the Tehran Institute of Geophysics method
 * (Fajr angle 17.7 deg, Maghrib angle 4.5 deg, Isha angle 14.0 deg, Iran Standard Time UTC+3:30).
 */
object PrayerTimesCalculator {
  private const val TIMEZONE_IRAN = 3.5
  private const val FAJR_ANGLE = 17.7
  private const val SUNRISE_ANGLE = 0.833
  private const val MAGHRIB_ANGLE = 4.5
  private const val ISHA_ANGLE = 14.0

  fun calculate(date: JalaliDate, settings: PrayerSettingsEntity): PrayerTimes {
    val city = IranCities.findById(settings.cityId)
    val (gy, gm, gd) = JalaliCalendar.jalaliToGregorian(date.year, date.month, date.day)
    val jd = julianDate(gy, gm, gd) - city.longitude / (15.0 * 24.0)

    val decl = sunDeclination(jd + 0.5)
    val eqt = equationOfTime(jd + 0.5)
    val transit = 12.0 + TIMEZONE_IRAN - (city.longitude / 15.0) - eqt

    val fajrHour = transit - hourAngle(city.latitude, decl, FAJR_ANGLE)
    val sunriseHour = transit - hourAngle(city.latitude, decl, SUNRISE_ANGLE)
    val dhuhrHour = transit
    val maghribHour = transit + hourAngle(city.latitude, decl, MAGHRIB_ANGLE)
    val ishaHour = transit + hourAngle(city.latitude, decl, ISHA_ANGLE)

    val fajrMin = toMinutes(fajrHour) + settings.fajrOffsetMin
    val sunriseMin = toMinutes(sunriseHour) + settings.sunriseOffsetMin
    val dhuhrMin = toMinutes(dhuhrHour) + settings.dhuhrOffsetMin
    val maghribMin = toMinutes(maghribHour) + settings.maghribOffsetMin
    val ishaMin = toMinutes(ishaHour)

    val nightDuration = ((fajrMin + 1440) - maghribMin) % 1440
    val midnightMin = (maghribMin + nightDuration / 2) % 1440

    return PrayerTimes(
      cityNameFa = city.nameFa,
      fajrMinutes = normalizeMinute(fajrMin),
      sunriseMinutes = normalizeMinute(sunriseMin),
      dhuhrMinutes = normalizeMinute(dhuhrMin),
      maghribMinutes = normalizeMinute(maghribMin),
      ishaMinutes = normalizeMinute(ishaMin),
      midnightMinutes = normalizeMinute(midnightMin),
    )
  }

  private fun normalizeMinute(m: Int): Int = ((m % 1440) + 1440) % 1440

  private fun toMinutes(hours: Double): Int = (hours * 60.0).roundToInt()

  private fun julianDate(year: Int, month: Int, day: Int): Double {
    var y = year
    var m = month
    if (m <= 2) {
      y -= 1
      m += 12
    }
    val a = floor(y / 100.0)
    val b = 2.0 - a + floor(a / 4.0)
    return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
  }

  private fun sunDeclination(jd: Double): Double {
    val d = jd - 2451545.0
    val g = degToRad(fixAngle(357.529 + 0.98560028 * d))
    val q = fixAngle(280.459 + 0.98564736 * d)
    val l = degToRad(fixAngle(q + 1.915 * sin(g) + 0.020 * sin(2 * g)))
    val e = degToRad(23.439 - 0.00000036 * d)
    return radToDeg(asin(sin(e) * sin(l)))
  }

  private fun equationOfTime(jd: Double): Double {
    val d = jd - 2451545.0
    val g = degToRad(fixAngle(357.529 + 0.98560028 * d))
    val q = fixAngle(280.459 + 0.98564736 * d)
    val l = degToRad(fixAngle(q + 1.915 * sin(g) + 0.020 * sin(2 * g)))
    val e = degToRad(23.439 - 0.00000036 * d)
    val ra = radToDeg(atan2(cos(e) * sin(l), cos(l))) / 15.0
    val raFixed = fixHour(ra)
    return (q / 15.0) - raFixed
  }

  private fun hourAngle(latDeg: Double, declDeg: Double, angleDeg: Double): Double {
    val lat = degToRad(latDeg)
    val decl = degToRad(declDeg)
    val num = -sin(degToRad(angleDeg)) - sin(lat) * sin(decl)
    val den = cos(lat) * cos(decl)
    val ratio = (num / den).coerceIn(-0.9999, 0.9999)
    return radToDeg(acos(ratio)) / 15.0
  }

  private fun fixAngle(a: Double): Double = a - 360.0 * floor(a / 360.0)

  private fun fixHour(h: Double): Double = h - 24.0 * floor(h / 24.0)

  private fun degToRad(d: Double): Double = d * Math.PI / 180.0

  private fun radToDeg(r: Double): Double = r * 180.0 / Math.PI
}
