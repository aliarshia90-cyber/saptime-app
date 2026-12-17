package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.core.designsystem.LocalSabttimeTheme
import com.example.core.designsystem.SabttimeFontSpec
import com.example.core.designsystem.SabttimeFonts
import com.example.core.designsystem.SabttimeThemeSpec
import com.example.core.designsystem.SabttimeThemes

enum class NightModeOverride(val key: String) {
  AUTO("auto"),
  LIGHT("light"),
  DARK("dark");

  companion object {
    fun fromKey(raw: String?): NightModeOverride =
      entries.firstOrNull { it.key == raw } ?: AUTO
  }
}

fun resolveEffectiveTheme(
  baseTheme: SabttimeThemeSpec,
  nightModeOverride: NightModeOverride,
): SabttimeThemeSpec {
  val wantDark =
    when (nightModeOverride) {
      NightModeOverride.AUTO -> baseTheme.isDark
      NightModeOverride.LIGHT -> false
      NightModeOverride.DARK -> true
    }
  if (wantDark == baseTheme.isDark) return baseTheme

  val src = baseTheme.colorScheme
  val adaptedScheme =
    if (wantDark) {
      val lightPrimary = lerp(src.primary, Color.White, 0.36f)
      val lightSecondary = lerp(src.secondary, Color.White, 0.32f)
      darkColorScheme(
        primary = lightPrimary,
        onPrimary = Color(0xFF0A1622),
        primaryContainer = lerp(src.primary, Color(0xFF0E1621), 0.65f),
        onPrimaryContainer = Color(0xFFE3F2FD),
        secondary = lightSecondary,
        onSecondary = Color(0xFF0A1A14),
        secondaryContainer = lerp(src.secondary, Color(0xFF17212B), 0.65f),
        onSecondaryContainer = Color(0xFFDDF5EA),
        tertiary = lerp(src.tertiary, Color.White, 0.32f),
        background = Color(0xFF0E1621),
        onBackground = Color(0xFFECF2F8),
        surface = Color(0xFF17212B),
        onSurface = Color(0xFFECF2F8),
        surfaceVariant = Color(0xFF202B36),
        onSurfaceVariant = Color(0xFFA2B3C4),
        outline = Color(0xFF334457),
      )
    } else {
      val darkPrimary = lerp(src.primary, Color(0xFF0C2233), 0.42f)
      val darkSecondary = lerp(src.secondary, Color(0xFF142A24), 0.42f)
      lightColorScheme(
        primary = darkPrimary,
        onPrimary = Color.White,
        primaryContainer = lerp(darkPrimary, Color.White, 0.82f),
        onPrimaryContainer = Color(0xFF0E1D29),
        secondary = darkSecondary,
        onSecondary = Color.White,
        secondaryContainer = lerp(darkSecondary, Color.White, 0.82f),
        onSecondaryContainer = Color(0xFF112620),
        tertiary = lerp(src.tertiary, Color(0xFF18242E), 0.35f),
        background = Color(0xFFF3F6F9),
        onBackground = Color(0xFF141D24),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF141D24),
        surfaceVariant = Color(0xFFE4EBF0),
        onSurfaceVariant = Color(0xFF475763),
        outline = Color(0xFFC1CDD6),
      )
    }

  return baseTheme.copy(
    isDark = wantDark,
    colorScheme = adaptedScheme,
  )
}

@Composable
fun SabttimeTheme(
  themeSpec: SabttimeThemeSpec = SabttimeThemes.all.first(),
  fontSpec: SabttimeFontSpec = SabttimeFonts.all.first(),
  nightModeOverride: NightModeOverride = NightModeOverride.AUTO,
  content: @Composable () -> Unit,
) {
  val effectiveTheme =
    remember(themeSpec, nightModeOverride) {
      resolveEffectiveTheme(themeSpec, nightModeOverride)
    }

  val typography =
    remember(fontSpec.id, fontSpec.scaleFactor, effectiveTheme.headingScale) {
      val base = SabttimeFonts.createTypography(fontSpec.fontFamily, fontSpec.scaleFactor)
      val s = effectiveTheme.headingScale
      if (s == 1.0f) {
        base
      } else {
        base.copy(
          displayLarge = base.displayLarge.copy(fontSize = base.displayLarge.fontSize * s),
          headlineMedium = base.headlineMedium.copy(fontSize = base.headlineMedium.fontSize * s),
          titleLarge = base.titleLarge.copy(fontSize = base.titleLarge.fontSize * s),
          titleMedium = base.titleMedium.copy(fontSize = base.titleMedium.fontSize * s),
        )
      }
    }
  val shapes =
    remember(effectiveTheme.cornerRadiusDp) {
      val base = effectiveTheme.cornerRadiusDp
      Shapes(
        small = RoundedCornerShape((base * 0.55f).dp),
        medium = RoundedCornerShape(base.dp),
        large = RoundedCornerShape((base * 1.25f).dp),
      )
    }

  CompositionLocalProvider(
    LocalLayoutDirection provides LayoutDirection.Rtl,
    LocalSabttimeTheme provides effectiveTheme,
  ) {
    MaterialTheme(
      colorScheme = effectiveTheme.colorScheme,
      typography = typography,
      shapes = shapes,
      content = content,
    )
  }
}
