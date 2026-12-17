package com.example.feature.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Construction
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.calendar.PersianDigits
import com.example.core.designsystem.CardArrangementStyle
import com.example.core.designsystem.LocalSabttimeTheme
import com.example.core.designsystem.SabttimeThemeSpec
import com.example.ui.SabttimeUiState
import com.example.ui.navigation.SabttimeDestination

@Composable
fun HomeScreen(
  uiState: SabttimeUiState,
  onToggleMusicMute: () -> Unit,
  onOpenSettings: () -> Unit,
  onOpenDestination: (SabttimeDestination) -> Unit,
  modifier: Modifier = Modifier,
) {
  val theme = LocalSabttimeTheme.current

  Box(
    modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 720.dp),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Dynamic arrangement driven directly by active theme's CardArrangementStyle
      when (theme.cardArrangement) {
        CardArrangementStyle.BENTO_ASYMMETRIC -> {
          item { JalaliHeroBannerCard(uiState = uiState, theme = theme) }
          item {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Box(modifier = Modifier.weight(1.35f)) {
                ThemeAndFontOverviewCard(uiState = uiState, theme = theme, onOpenSettings = onOpenSettings)
              }
              Box(modifier = Modifier.weight(1f)) {
                MusicQuickCard(uiState = uiState, theme = theme, onToggleMusicMute = onToggleMusicMute)
              }
            }
          }
          item { EditionStatusCard(uiState = uiState, theme = theme, onOpenSettings = onOpenSettings) }
          item { ModuleRoadmapCard(theme = theme, onOpenDestination = onOpenDestination) }
        }

        CardArrangementStyle.SPLIT_BANNER_GRID -> {
          item {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Box(modifier = Modifier.weight(1f)) { JalaliHeroBannerCard(uiState = uiState, theme = theme) }
              Box(modifier = Modifier.weight(1f)) {
                MusicQuickCard(uiState = uiState, theme = theme, onToggleMusicMute = onToggleMusicMute)
              }
            }
          }
          item {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Box(modifier = Modifier.weight(1f)) {
                EditionStatusCard(uiState = uiState, theme = theme, onOpenSettings = onOpenSettings)
              }
              Box(modifier = Modifier.weight(1f)) {
                ThemeAndFontOverviewCard(uiState = uiState, theme = theme, onOpenSettings = onOpenSettings)
              }
            }
          }
          item { ModuleRoadmapCard(theme = theme, onOpenDestination = onOpenDestination) }
        }

        CardArrangementStyle.HORIZONTAL_RIBBON -> {
          item { MusicQuickCard(uiState = uiState, theme = theme, onToggleMusicMute = onToggleMusicMute) }
          item { JalaliHeroBannerCard(uiState = uiState, theme = theme) }
          item { ThemeAndFontOverviewCard(uiState = uiState, theme = theme, onOpenSettings = onOpenSettings) }
          item { EditionStatusCard(uiState = uiState, theme = theme, onOpenSettings = onOpenSettings) }
          item { ModuleRoadmapCard(theme = theme, onOpenDestination = onOpenDestination) }
        }

        CardArrangementStyle.COMPACT_DENSE_CARDS,
        CardArrangementStyle.MINIMAL_OUTLINED,
        CardArrangementStyle.BRUTALIST_GEOMETRIC -> {
          item { JalaliHeroBannerCard(uiState = uiState, theme = theme) }
          item { EditionStatusCard(uiState = uiState, theme = theme, onOpenSettings = onOpenSettings) }
          item { ThemeAndFontOverviewCard(uiState = uiState, theme = theme, onOpenSettings = onOpenSettings) }
          item { MusicQuickCard(uiState = uiState, theme = theme, onToggleMusicMute = onToggleMusicMute) }
          item { ModuleRoadmapCard(theme = theme, onOpenDestination = onOpenDestination) }
        }

        CardArrangementStyle.EDITORIAL_STACKED,
        CardArrangementStyle.FLOATING_LAYERED,
        CardArrangementStyle.CARDS_WITH_HEADER_STRIP -> {
          item { JalaliHeroBannerCard(uiState = uiState, theme = theme) }
          item {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Box(modifier = Modifier.weight(1f)) {
                MusicQuickCard(uiState = uiState, theme = theme, onToggleMusicMute = onToggleMusicMute)
              }
              Box(modifier = Modifier.weight(1f)) {
                EditionStatusCard(uiState = uiState, theme = theme, onOpenSettings = onOpenSettings)
              }
            }
          }
          item { ThemeAndFontOverviewCard(uiState = uiState, theme = theme, onOpenSettings = onOpenSettings) }
          item { ModuleRoadmapCard(theme = theme, onOpenDestination = onOpenDestination) }
        }
      }
    }
  }
}

@Composable
private fun AdaptiveThemeCard(
  theme: SabttimeThemeSpec,
  headerStripTitle: String? = null,
  modifier: Modifier = Modifier,
  content: @Composable ColumnScope.() -> Unit,
) {
  val shape = RoundedCornerShape(theme.cornerRadiusDp.dp)
  val border =
    when (theme.cardArrangement) {
      CardArrangementStyle.MINIMAL_OUTLINED,
      CardArrangementStyle.BRUTALIST_GEOMETRIC ->
        BorderStroke(theme.borderWidthDp.dp, MaterialTheme.colorScheme.outline)
      else -> BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
    }

  Card(
    modifier = modifier.fillMaxWidth(),
    shape = shape,
    border = border,
    elevation = CardDefaults.cardElevation(defaultElevation = theme.cardElevationDp.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      if (
        headerStripTitle != null &&
          theme.cardArrangement == CardArrangementStyle.CARDS_WITH_HEADER_STRIP
      ) {
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .background(MaterialTheme.colorScheme.primaryContainer)
              .padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
          Text(
            text = headerStripTitle,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
          )
        }
      }

      Row(modifier = Modifier.fillMaxWidth()) {
        if (theme.cardArrangement == CardArrangementStyle.COMPACT_DENSE_CARDS) {
          Box(
            modifier =
              Modifier.width(6.dp)
                .height(110.dp)
                .background(MaterialTheme.colorScheme.primary)
          )
        }
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
          content = content,
        )
      }
    }
  }
}

@Composable
private fun JalaliHeroBannerCard(
  uiState: SabttimeUiState,
  theme: SabttimeThemeSpec,
) {
  val shape = RoundedCornerShape(theme.cornerRadiusDp.dp)
  Box(
    modifier =
      Modifier.fillMaxWidth()
        .clip(shape)
        .background(
          Brush.linearGradient(colors = listOf(theme.gradientStart, theme.gradientEnd))
        )
        .padding(18.dp)
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.CalendarToday,
          contentDescription = null,
          tint = Color.White,
          modifier = Modifier.size(18.dp),
        )
        Text(
          text = "تقویم شمسی امروز",
          style = MaterialTheme.typography.labelLarge,
          color = Color.White.copy(alpha = 0.88f),
        )
      }

      Text(
        text = uiState.todayJalali.formattedLong,
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Bold,
        color = Color.White,
      )

      Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          color = Color.White.copy(alpha = 0.16f),
          shape = RoundedCornerShape(50),
        ) {
          Text(
            text = uiState.todayJalali.formattedNumeric,
            style = MaterialTheme.typography.labelMedium,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
        Surface(
          color = Color.White.copy(alpha = 0.16f),
          shape = RoundedCornerShape(50),
        ) {
          Text(
            text = "فصل ${uiState.todayJalali.seasonName}",
            style = MaterialTheme.typography.labelMedium,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun MusicQuickCard(
  uiState: SabttimeUiState,
  theme: SabttimeThemeSpec,
  onToggleMusicMute: () -> Unit,
) {
  AdaptiveThemeCard(theme = theme, headerStripTitle = "کنترل صوتی پس‌زمینه") {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector =
          if (uiState.isMusicMuted) Icons.AutoMirrored.Rounded.VolumeOff
          else Icons.AutoMirrored.Rounded.VolumeUp,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
      )
      Text(
        text = "آهنگ پس‌زمینه",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
      )
    }

    Text(
      text =
        if (uiState.isMusicMuted) "وضعیت: بی‌صدا (ذخیره‌شده)"
        else "وضعیت: در حال پخش لایت",
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    OutlinedButton(
      onClick = onToggleMusicMute,
      modifier = Modifier.fillMaxWidth().height(48.dp).testTag("home_music_toggle"),
      shape = RoundedCornerShape((theme.cornerRadiusDp * 0.65f).dp),
    ) {
      Text(
        text = if (uiState.isMusicMuted) "وصل صدا" else "قطع صدا",
        style = MaterialTheme.typography.labelLarge,
      )
    }
  }
}

@Composable
private fun EditionStatusCard(
  uiState: SabttimeUiState,
  theme: SabttimeThemeSpec,
  onOpenSettings: () -> Unit,
) {
  AdaptiveThemeCard(theme = theme, headerStripTitle = "وضعیت نسخه و مجوز PRO") {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector = if (uiState.isProUnlocked) Icons.Rounded.CheckCircle else Icons.Rounded.Lock,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.secondary,
      )
      Text(
        text = uiState.edition.persianTitle,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
      )
    }

    Text(
      text =
        if (uiState.isProUnlocked) {
          "تمامی ۶ تم و ۶ فونت حرفه‌ای در این نسخه باز هستند."
        } else {
          "قفل PRO فعال است؛ جایگاه کلید عمومی و SKU مایکت در تنظیمات قابل بررسی است."
        },
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    OutlinedButton(
      onClick = onOpenSettings,
      modifier = Modifier.fillMaxWidth().height(48.dp).testTag("home_edition_settings_btn"),
      shape = RoundedCornerShape((theme.cornerRadiusDp * 0.65f).dp),
    ) {
      Text(
        text = "جزئیات نسخه",
        style = MaterialTheme.typography.labelLarge,
      )
    }
  }
}

@Composable
private fun ThemeAndFontOverviewCard(
  uiState: SabttimeUiState,
  theme: SabttimeThemeSpec,
  onOpenSettings: () -> Unit,
) {
  AdaptiveThemeCard(theme = theme, headerStripTitle = "شخصی‌سازی ظاهر") {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.Palette,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
      )
      Text(
        text = "تم و فونت فعال",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
      )
    }

    Text(
      text = "تم فعلی: ${theme.nameFa} • چیدمان: ${theme.cardArrangement.titleFa}",
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurface,
    )
    Text(
      text = "فونت فعلی: ${uiState.activeFont.nameFa}",
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    Button(
      onClick = onOpenSettings,
      modifier = Modifier.fillMaxWidth().height(48.dp).testTag("home_open_theme_studio"),
      shape = RoundedCornerShape((theme.cornerRadiusDp * 0.65f).dp),
    ) {
      Icon(imageVector = Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text = "مدیریت ${PersianDigits.formatInt(9)} تم و ${PersianDigits.formatInt(9)} فونت",
        style = MaterialTheme.typography.labelLarge,
      )
    }
  }
}

@Composable
private fun ModuleRoadmapCard(
  theme: SabttimeThemeSpec,
  onOpenDestination: (SabttimeDestination) -> Unit,
) {
  val pendingModules =
    listOf(
      SabttimeDestination.WORKLOG to "ثبت ورود، خروج و اضافه‌کاری — تکمیل‌نشده",
      SabttimeDestination.SALARY to "محاسبه حقوق و کسورات — تکمیل‌نشده",
      SabttimeDestination.CALENDAR to "تقویم کامل ماهانه و رویدادها — تکمیل‌نشده",
      SabttimeDestination.REPORTS to "گزارش‌گیری و خروجی ماهانه — تکمیل‌نشده",
    )

  AdaptiveThemeCard(theme = theme, headerStripTitle = "وضعیت سایر ماژول‌ها") {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.Construction,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.secondary,
      )
      Text(
        text = "ماژول‌های در انتظار تکمیل",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
      )
    }

    Text(
      text = "مطابق برنامه، این بخش‌ها با جایگاه مشخص علامت‌گذاری شده‌اند و داده ساختگی ندارند:",
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      pendingModules.forEach { (destination, statusText) ->
        Surface(
          onClick = { onOpenDestination(destination) },
          shape = RoundedCornerShape((theme.cornerRadiusDp * 0.6f).dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
          modifier = Modifier.fillMaxWidth().testTag("home_module_${destination.route}"),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = destination.selectedIcon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
              )
              Column {
                Text(
                  text = destination.labelFa,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.SemiBold,
                )
                Text(
                  text = statusText,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            Surface(
              color = MaterialTheme.colorScheme.secondaryContainer,
              shape = RoundedCornerShape(50),
            ) {
              Text(
                text = "ناقص",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
              )
            }
          }
        }
      }
    }
  }
}
