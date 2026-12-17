package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.core.designsystem.LocalSabttimeTheme
import com.example.core.designsystem.SabttimeFontSpec
import com.example.core.designsystem.SabttimeFonts
import com.example.core.designsystem.SabttimeThemeSpec
import com.example.core.designsystem.SabttimeThemes

@Composable
fun SabttimeTheme(
  themeSpec: SabttimeThemeSpec = SabttimeThemes.all.first(),
  fontSpec: SabttimeFontSpec = SabttimeFonts.all.first(),
  content: @Composable () -> Unit,
) {
  val typography =
    remember(fontSpec.id) { SabttimeFonts.createTypography(fontSpec.fontFamily) }
  val shapes =
    remember(themeSpec.cornerRadiusDp) {
      val base = themeSpec.cornerRadiusDp
      Shapes(
        small = RoundedCornerShape((base * 0.55f).dp),
        medium = RoundedCornerShape(base.dp),
        large = RoundedCornerShape((base * 1.25f).dp),
      )
    }

  CompositionLocalProvider(
    LocalLayoutDirection provides LayoutDirection.Rtl,
    LocalSabttimeTheme provides themeSpec,
  ) {
    MaterialTheme(
      colorScheme = themeSpec.colorScheme,
      typography = typography,
      shapes = shapes,
      content = content,
    )
  }
}
