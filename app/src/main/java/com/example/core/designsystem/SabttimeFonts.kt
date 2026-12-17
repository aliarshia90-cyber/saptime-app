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
  val scaleFactor: Float = 1.0f,
)

private fun bundledFamily(resId: Int): FontFamily =
  FontFamily(
    Font(resId, FontWeight.Normal),
    Font(resId, FontWeight.Medium),
    Font(resId, FontWeight.SemiBold),
    Font(resId, FontWeight.Bold),
  )

object SabttimeFonts {
  val all: List<SabttimeFontSpec> =
    listOf(
      // --- 3 FREE FONTS (Default: Vazir, plus unmistakably distinct Display & Classic Serif) ---
      SabttimeFontSpec(
        id = "vazirmatn",
        nameFa = "وزیر (پیش‌فرض)",
        subtitleFa = "استاندارد مدرن، متعادل و خوانا برای اعداد و متون فارسی",
        isPro = false,
        fontFamily = bundledFamily(R.font.vazirmatn),
        scaleFactor = 1.0f,
      ),
      SabttimeFontSpec(
        id = "lalezar",
        nameFa = "لاله‌زار نمایشی",
        subtitleFa = "فونت ضخیم و گرافیکی با تغییر بسیار محسوس در تیترها و اعداد",
        isPro = false,
        fontFamily = bundledFamily(R.font.lalezar),
        scaleFactor = 1.06f,
      ),
      SabttimeFontSpec(
        id = "markazi_text",
        nameFa = "مرکزی کلاسیک",
        subtitleFa = "قلم تحریری اصیل با کنتراست بالا و اعداد سنتی متمایز",
        isPro = false,
        fontFamily = bundledFamily(R.font.markazi_text),
        scaleFactor = 1.08f,
      ),

      // --- 5 PRO FONTS (Iranian UI/Editorial equivalents) ---
      SabttimeFontSpec(
        id = "ibm_plex_sans_arabic",
        nameFa = "پلکس مدرن (هم‌سبک فدرا)",
        subtitleFa = "مهندسی، دقیق و بسیار تمیز در داشبوردهای مالی",
        isPro = true,
        fontFamily = bundledFamily(R.font.ibm_plex_sans_arabic),
        scaleFactor = 1.0f,
      ),
      SabttimeFontSpec(
        id = "readex_pro",
        nameFa = "ریدکس پرو (هم‌سبک یکان مدرن)",
        subtitleFa = "هندسی، روان و چشم‌نواز در صفحات موبایل",
        isPro = true,
        fontFamily = bundledFamily(R.font.readex_pro),
        scaleFactor = 1.0f,
      ),
      SabttimeFontSpec(
        id = "cairo",
        nameFa = "قاهره (هم‌سبک ایران‌سنس)",
        subtitleFa = "مدرن، خوانا و پرانرژی برای کارت‌ها و نمودارها",
        isPro = true,
        fontFamily = bundledFamily(R.font.cairo),
        scaleFactor = 1.0f,
      ),
      SabttimeFontSpec(
        id = "noto_sans_arabic",
        nameFa = "نوتو مدرن اداری",
        subtitleFa = "ساختار رسمی، مرتب و شفاف برای فیش و گزارش",
        isPro = true,
        fontFamily = bundledFamily(R.font.noto_sans_arabic),
        scaleFactor = 1.0f,
      ),
      SabttimeFontSpec(
        id = "amiri",
        nameFa = "امیری خوشنویسی",
        subtitleFa = "الهام‌گرفته از خوشنویسی اصیل نسخ ایرانی",
        isPro = true,
        fontFamily = bundledFamily(R.font.amiri),
        scaleFactor = 1.05f,
      ),
    )

  fun findById(id: String): SabttimeFontSpec =
    all.firstOrNull { it.id == id } ?: all.first()

  fun createTypography(fontFamily: FontFamily, scaleFactor: Float = 1.0f): Typography =
    Typography(
      displayLarge =
        TextStyle(
          fontFamily = fontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = (34f * scaleFactor).sp,
          lineHeight = (44f * scaleFactor).sp,
        ),
      headlineMedium =
        TextStyle(
          fontFamily = fontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = (24f * scaleFactor).sp,
          lineHeight = (34f * scaleFactor).sp,
        ),
      headlineSmall =
        TextStyle(
          fontFamily = fontFamily,
          fontWeight = FontWeight.SemiBold,
          fontSize = (20f * scaleFactor).sp,
          lineHeight = (28f * scaleFactor).sp,
        ),
      titleLarge =
        TextStyle(
          fontFamily = fontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = (19f * scaleFactor).sp,
          lineHeight = (26f * scaleFactor).sp,
        ),
      titleMedium =
        TextStyle(
          fontFamily = fontFamily,
          fontWeight = FontWeight.SemiBold,
          fontSize = (16f * scaleFactor).sp,
          lineHeight = (24f * scaleFactor).sp,
        ),
      titleSmall =
        TextStyle(
          fontFamily = fontFamily,
          fontWeight = FontWeight.Medium,
          fontSize = (14f * scaleFactor).sp,
          lineHeight = (20f * scaleFactor).sp,
        ),
      bodyLarge =
        TextStyle(
          fontFamily = fontFamily,
          fontWeight = FontWeight.Normal,
          fontSize = (15f * scaleFactor).sp,
          lineHeight = (24f * scaleFactor).sp,
        ),
      bodyMedium =
        TextStyle(
          fontFamily = fontFamily,
          fontWeight = FontWeight.Normal,
          fontSize = (14f * scaleFactor).sp,
          lineHeight = (21f * scaleFactor).sp,
        ),
      bodySmall =
        TextStyle(
          fontFamily = fontFamily,
          fontWeight = FontWeight.Normal,
          fontSize = (12f * scaleFactor).sp,
          lineHeight = (18f * scaleFactor).sp,
        ),
      labelLarge =
        TextStyle(
          fontFamily = fontFamily,
          fontWeight = FontWeight.SemiBold,
          fontSize = (13f * scaleFactor).sp,
          lineHeight = (18f * scaleFactor).sp,
        ),
      labelMedium =
        TextStyle(
          fontFamily = fontFamily,
          fontWeight = FontWeight.Medium,
          fontSize = (11f * scaleFactor).sp,
          lineHeight = (16f * scaleFactor).sp,
        ),
      labelSmall =
        TextStyle(
          fontFamily = fontFamily,
          fontWeight = FontWeight.Medium,
          fontSize = (10f * scaleFactor).sp,
          lineHeight = (14f * scaleFactor).sp,
        ),
    )
}
