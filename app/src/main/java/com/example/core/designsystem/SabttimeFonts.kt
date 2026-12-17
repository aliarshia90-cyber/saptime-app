package com.example.core.designsystem

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

data class SabttimeFontSpec(
  val id: String,
  val nameFa: String,
  val subtitleFa: String,
  val isPro: Boolean,
  val fontFamily: FontFamily,
)

object SabttimeFonts {
  val all: List<SabttimeFontSpec> =
    listOf(
      // --- 3 FREE FONTS ---
      SabttimeFontSpec(
        id = "vazirmatn",
        nameFa = "وزیرمتن (پیش‌فرض)",
        subtitleFa = "استاندارد، خوانا و بهینه برای رابط فارسی",
        isPro = false,
        fontFamily = FontFamily(Font(R.font.vazirmatn, FontWeight.Normal)),
      ),
      SabttimeFontSpec(
        id = "noto_sans_arabic",
        nameFa = "نوتو سنس فارسی",
        subtitleFa = "ساده، رسمی و متوازن",
        isPro = false,
        fontFamily = FontFamily(Font(R.font.noto_sans_arabic, FontWeight.Normal)),
      ),
      SabttimeFontSpec(
        id = "noto_naskh_arabic",
        nameFa = "نوتو نسخ",
        subtitleFa = "تحریری آرام برای مطالعه تاریخ و گزارش",
        isPro = false,
        fontFamily = FontFamily(Font(R.font.noto_naskh_arabic, FontWeight.Normal)),
      ),

      // --- 6 PRO FONTS ---
      SabttimeFontSpec(
        id = "lalezar",
        nameFa = "لاله‌زار",
        subtitleFa = "نمایشی پرقدرت با حس گرافیکی ایرانی",
        isPro = true,
        fontFamily = FontFamily(Font(R.font.lalezar, FontWeight.Normal)),
      ),
      SabttimeFontSpec(
        id = "ibm_plex_sans_arabic",
        nameFa = "آی‌بی‌ام پلکس",
        subtitleFa = "دقیق و مهندسی برای آمار و اعداد",
        isPro = true,
        fontFamily = FontFamily(Font(R.font.ibm_plex_sans_arabic, FontWeight.Normal)),
      ),
      SabttimeFontSpec(
        id = "markazi_text",
        nameFa = "مرکزی",
        subtitleFa = "ظریف و مطبوعاتی با شخصیت متین",
        isPro = true,
        fontFamily = FontFamily(Font(R.font.markazi_text, FontWeight.Normal)),
      ),
      SabttimeFontSpec(
        id = "readex_pro",
        nameFa = "ریدکس پرو",
        subtitleFa = "هندسی، مدرن و چشم‌نواز",
        isPro = true,
        fontFamily = FontFamily(Font(R.font.readex_pro, FontWeight.Normal)),
      ),
      SabttimeFontSpec(
        id = "cairo",
        nameFa = "قاهره مدرن",
        subtitleFa = "پویا، شفاف و خوش‌فرم در موبایل",
        isPro = true,
        fontFamily = FontFamily(Font(R.font.cairo, FontWeight.Normal)),
      ),
      SabttimeFontSpec(
        id = "amiri",
        nameFa = "امیری کلاسیک",
        subtitleFa = "برگرفته از خوشنویسی اصیل نسخ",
        isPro = true,
        fontFamily = FontFamily(Font(R.font.amiri, FontWeight.Normal)),
      ),
    )

  fun findById(id: String): SabttimeFontSpec =
    all.firstOrNull { it.id == id } ?: all.first()

  fun createTypography(fontFamily: FontFamily): Typography =
    Typography(
      displayLarge =
        TextStyle(
          fontFamily = fontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 34.sp,
          lineHeight = 44.sp,
        ),
      headlineMedium =
        TextStyle(
          fontFamily = fontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 24.sp,
          lineHeight = 34.sp,
        ),
      headlineSmall =
        TextStyle(
          fontFamily = fontFamily,
          fontWeight = FontWeight.SemiBold,
          fontSize = 20.sp,
          lineHeight = 28.sp,
        ),
      titleLarge =
        TextStyle(
          fontFamily = fontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 19.sp,
          lineHeight = 26.sp,
        ),
      titleMedium =
        TextStyle(
          fontFamily = fontFamily,
          fontWeight = FontWeight.SemiBold,
          fontSize = 16.sp,
          lineHeight = 24.sp,
        ),
      titleSmall =
        TextStyle(
          fontFamily = fontFamily,
          fontWeight = FontWeight.Medium,
          fontSize = 14.sp,
          lineHeight = 20.sp,
        ),
      bodyLarge =
        TextStyle(
          fontFamily = fontFamily,
          fontWeight = FontWeight.Normal,
          fontSize = 15.sp,
          lineHeight = 24.sp,
        ),
      bodyMedium =
        TextStyle(
          fontFamily = fontFamily,
          fontWeight = FontWeight.Normal,
          fontSize = 14.sp,
          lineHeight = 21.sp,
        ),
      bodySmall =
        TextStyle(
          fontFamily = fontFamily,
          fontWeight = FontWeight.Normal,
          fontSize = 12.sp,
          lineHeight = 18.sp,
        ),
      labelLarge =
        TextStyle(
          fontFamily = fontFamily,
          fontWeight = FontWeight.SemiBold,
          fontSize = 13.sp,
          lineHeight = 18.sp,
        ),
      labelMedium =
        TextStyle(
          fontFamily = fontFamily,
          fontWeight = FontWeight.Medium,
          fontSize = 11.sp,
          lineHeight = 16.sp,
        ),
      labelSmall =
        TextStyle(
          fontFamily = fontFamily,
          fontWeight = FontWeight.Medium,
          fontSize = 10.sp,
          lineHeight = 14.sp,
        ),
    )
}
