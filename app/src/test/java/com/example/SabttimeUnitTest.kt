package com.example

import com.example.core.calendar.JalaliCalendar
import com.example.core.calendar.PersianDigits
import com.example.core.designsystem.SabttimeFonts
import com.example.core.designsystem.SabttimeThemes
import org.junit.Assert.assertEquals
import org.junit.Test

class SabttimeUnitTest {
  @Test
  fun jalaliConversion_matchesKnownDates() {
    assertEquals(Triple(1405, 1, 1), JalaliCalendar.gregorianToJalali(2026, 3, 21))
    assertEquals(Triple(1405, 9, 25), JalaliCalendar.gregorianToJalali(2026, 12, 16))
  }

  @Test
  fun persianDigits_convertsAsciiDigits() {
    assertEquals("۱۴۰۵/۰۹/۲۵", PersianDigits.convert("1405/09/25"))
  }

  @Test
  fun themesAndFonts_matchFreeAndProQuotas() {
    val freeThemes = SabttimeThemes.all.count { !it.isPro }
    val proThemes = SabttimeThemes.all.count { it.isPro }
    val distinctArrangements = SabttimeThemes.all.map { it.cardArrangement }.toSet().size
    assertEquals(3, freeThemes)
    assertEquals(6, proThemes)
    assertEquals(9, distinctArrangements)

    val freeFonts = SabttimeFonts.all.count { !it.isPro }
    val proFonts = SabttimeFonts.all.count { it.isPro }
    assertEquals(3, freeFonts)
    assertEquals(6, proFonts)
  }
}
