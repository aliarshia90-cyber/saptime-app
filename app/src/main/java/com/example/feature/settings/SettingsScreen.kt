package com.example.feature.settings

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.calendar.PersianDigits
import com.example.core.designsystem.LocalSabttimeTheme
import com.example.core.designsystem.SabttimeFontSpec
import com.example.core.designsystem.SabttimeFonts
import com.example.core.designsystem.SabttimeThemeSpec
import com.example.core.designsystem.SabttimeThemes
import com.example.core.edition.EditionConfig
import com.example.ui.SabttimeUiState
import com.example.ui.components.SabttimeThemedBackdrop
import com.example.ui.components.SabttimeThemedCard

@Composable
fun SettingsScreen(
  uiState: SabttimeUiState,
  onToggleMusicMute: () -> Unit,
  onSelectTheme: (SabttimeThemeSpec) -> Unit,
  onSelectFont: (SabttimeFontSpec) -> Unit,
  onSavePatternNodes: (List<Int>) -> Unit,
  onClearPatternLock: () -> Unit,
  onOpenProUpgrade: () -> Unit,
  onShowMessage: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val activeTheme = LocalSabttimeTheme.current
  val context = LocalContext.current
  @Suppress("DEPRECATION")
  val clipboardManager = LocalClipboardManager.current

  val freeThemes = SabttimeThemes.all.filter { !it.isPro }
  val proThemes = SabttimeThemes.all.filter { it.isPro }
  val freeFonts = SabttimeFonts.all.filter { !it.isPro }
  val proFonts = SabttimeFonts.all.filter { it.isPro }

  SabttimeThemedBackdrop(theme = activeTheme, modifier = modifier.fillMaxSize()) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 720.dp).align(Alignment.TopCenter),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
      // 1. Background Light Music Section
      item {
        SettingsSectionCard(
          title = "کنترلر آهنگ پس‌زمینه",
          icon =
            if (uiState.isMusicMuted) Icons.AutoMirrored.Rounded.VolumeOff
            else Icons.AutoMirrored.Rounded.VolumeUp,
          theme = activeTheme,
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "موسیقی لایت پس‌زمینه",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
              )
              Text(
                text =
                  if (uiState.isMusicMuted) "صدا قطع است و وضعیت در حافظه ذخیره شده"
                  else "پخش لایت بدون بار روی ترد اصلی (Main Thread)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Switch(
              checked = !uiState.isMusicMuted,
              onCheckedChange = { onToggleMusicMute() },
              modifier = Modifier.testTag("settings_music_switch"),
            )
          }
        }
      }

      // 2. Theme & Layout System (3 Free + 6 Pro)
      item {
        SettingsSectionCard(
          title =
            "سیستم تغییر تم و چیدمان (${PersianDigits.formatInt(3)} رایگان + ${PersianDigits.formatInt(6)} پولی)",
          icon = Icons.Rounded.Palette,
          theme = activeTheme,
        ) {
          Text(
            text = "با تغییر هر تم، علاوه بر پالت رنگ، چینش کارت‌ها و ساختار صفحه خانه نیز تغییر می‌کند.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          Spacer(modifier = Modifier.height(6.dp))
          GroupLabel(text = "تم‌های رایگان (${PersianDigits.formatInt(freeThemes.size)})")
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            freeThemes.forEach { themeSpec ->
              ThemeOptionRow(
                themeSpec = themeSpec,
                isSelected = uiState.activeTheme.id == themeSpec.id,
                isLocked = false,
                onClick = { onSelectTheme(themeSpec) },
              )
            }
          }

          Spacer(modifier = Modifier.height(8.dp))
          GroupLabel(
            text =
              "تم‌های حرفه‌ای / PRO (${PersianDigits.formatInt(proThemes.size)})" +
                if (uiState.isProUnlocked) " • باز" else " • قفل مایکت",
          )
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            proThemes.forEach { themeSpec ->
              ThemeOptionRow(
                themeSpec = themeSpec,
                isSelected = uiState.activeTheme.id == themeSpec.id,
                isLocked = !uiState.isProUnlocked,
                onClick = { onSelectTheme(themeSpec) },
              )
            }
          }
        }
      }

      // 3. Font System (3 Free + 6 Pro)
      item {
        SettingsSectionCard(
          title =
            "سیستم تغییر فونت (${PersianDigits.formatInt(3)} رایگان + ${PersianDigits.formatInt(6)} پولی)",
          icon = Icons.Rounded.FontDownload,
          theme = activeTheme,
        ) {
          Text(
            text = "فونت‌های فارسی به‌صورت آفلاین داخل برنامه قرار دارند و با یک لمس اعمال می‌شوند.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          Spacer(modifier = Modifier.height(6.dp))
          GroupLabel(text = "فونت‌های رایگان (${PersianDigits.formatInt(freeFonts.size)})")
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            freeFonts.forEach { fontSpec ->
              FontOptionRow(
                fontSpec = fontSpec,
                isSelected = uiState.activeFont.id == fontSpec.id,
                isLocked = false,
                cornerRadiusDp = activeTheme.cornerRadiusDp,
                onClick = { onSelectFont(fontSpec) },
              )
            }
          }

          Spacer(modifier = Modifier.height(8.dp))
          GroupLabel(
            text =
              "فونت‌های حرفه‌ای / PRO (${PersianDigits.formatInt(proFonts.size)})" +
                if (uiState.isProUnlocked) " • باز" else " • قفل مایکت",
          )
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            proFonts.forEach { fontSpec ->
              FontOptionRow(
                fontSpec = fontSpec,
                isSelected = uiState.activeFont.id == fontSpec.id,
                isLocked = !uiState.isProUnlocked,
                cornerRadiusDp = activeTheme.cornerRadiusDp,
                onClick = { onSelectFont(fontSpec) },
              )
            }
          }
        }
      }

      // 4. Edition & Myket Configuration Status
      item {
        SettingsSectionCard(
          title = "پیکربندی نسخه و پنل مایکت",
          icon = Icons.Rounded.Storefront,
          theme = activeTheme,
        ) {
          val myket = uiState.myketBillingConfig
          InfoKeyValueRow(label = "نسخه فعال بیلد", value = uiState.edition.id)
          InfoKeyValueRow(label = "عنوان نسخه", value = uiState.edition.persianTitle)
          InfoKeyValueRow(
            label = "وضعیت قابلیت‌های PRO",
            value =
              when {
                uiState.isProUnlocked && uiState.edition.id == "ownerUnlocked" -> "باز (نسخه سازنده)"
                uiState.isProUnlocked -> "باز (پرداخت مایکت تاییدشده)"
                else -> "قفل (نسخه مایکت)"
              },
          )
          InfoKeyValueRow(
            label = "کلید عمومی مایکت",
            value =
              if (myket.isPublicKeySet) "تنظیم‌شده"
              else "تنظیم‌نشده (در انتظار ثبت در پنل مایکت)",
          )
          InfoKeyValueRow(label = "شناسه محصول (SKU)", value = myket.proSku)
          InfoKeyValueRow(
            label = "درگاه پرداخت مایکت",
            value =
              if (myket.isReadyForStorePurchase) "متصل و آماده تایید"
              else "نیازمند وارد کردن کلید عمومی در gradle.properties",
          )
          Spacer(modifier = Modifier.height(6.dp))
          Button(
            onClick = onOpenProUpgrade,
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_open_pro_upgrade"),
          ) {
            Icon(Icons.Rounded.WorkspacePremium, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text(if (uiState.isProUnlocked) "مشاهده امکانات نسخه PRO" else "صفحه ارتقا و پرداخت مایکت")
          }
        }
      }

      // 4B. Pattern Lock (Free)
      item {
        SecurityPatternLockCard(
          uiState = uiState,
          theme = activeTheme,
          onSavePatternNodes = onSavePatternNodes,
          onClearPatternLock = onClearPatternLock,
          onShowMessage = onShowMessage,
        )
      }

      // 4C. Multi-version Backups (PRO)
      item {
        MultiVersionBackupCard(
          uiState = uiState,
          theme = activeTheme,
          onOpenProUpgrade = onOpenProUpgrade,
          onShowMessage = onShowMessage,
        )
      }

      // 4D. Myket Rating
      item {
        MyketRatingCard(
          theme = activeTheme,
          onShowMessage = onShowMessage,
        )
      }

      // 5. Contact Us (ارتباط با ما)
      item {
        SettingsSectionCard(
          title = "ارتباط با ما",
          icon = Icons.Rounded.Person,
          theme = activeTheme,
        ) {
          InfoKeyValueRow(label = "طراح و سازنده", value = EditionConfig.CREATOR_NAME)

          HorizontalDivider(
            modifier = Modifier.padding(vertical = 4.dp),
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
          )

          Surface(
            onClick = {
              val intent =
                Intent(Intent.ACTION_SENDTO).apply {
                  data = Uri.parse("mailto:${EditionConfig.CREATOR_EMAIL}")
                  putExtra(Intent.EXTRA_SUBJECT, "پشتیبانی ثبتایم (SABTTIME)")
                }
              val launched = runCatching { context.startActivity(intent) }.isSuccess
              if (!launched) {
                clipboardManager.setText(AnnotatedString(EditionConfig.CREATOR_EMAIL))
                onShowMessage("ایمیل ${EditionConfig.CREATOR_EMAIL} در حافظه کپی شد")
              }
            },
            shape = RoundedCornerShape((activeTheme.cornerRadiusDp * 0.6f).dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            modifier = Modifier.fillMaxWidth().testTag("contact_email_button"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Email,
                  contentDescription = "ایمیل",
                  tint = MaterialTheme.colorScheme.primary,
                )
                Column {
                  Text(
                    text = "ایمیل پشتیبانی",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Text(
                    text = EditionConfig.CREATOR_EMAIL,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                  )
                }
              }
              Icon(
                imageVector = Icons.Rounded.ContentCopy,
                contentDescription = "ارسال یا کپی ایمیل",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
              )
            }
          }

          Surface(
            onClick = {
              clipboardManager.setText(AnnotatedString(EditionConfig.CREATOR_HANDLE))
              onShowMessage("شناسه ${EditionConfig.CREATOR_HANDLE} کپی شد")
            },
            shape = RoundedCornerShape((activeTheme.cornerRadiusDp * 0.6f).dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            modifier = Modifier.fillMaxWidth().testTag("contact_handle_button"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.AlternateEmail,
                  contentDescription = "شناسه ارتباطی",
                  tint = MaterialTheme.colorScheme.primary,
                )
                Column {
                  Text(
                    text = "شناسه ارتباطی",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Text(
                    text = EditionConfig.CREATOR_HANDLE,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                  )
                }
              }
              Icon(
                imageVector = Icons.Rounded.ContentCopy,
                contentDescription = "کپی شناسه",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun SettingsSectionCard(
  title: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  theme: SabttimeThemeSpec,
  content: @Composable () -> Unit,
) {
  SabttimeThemedCard(theme = theme, headerBandTitle = title) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(20.dp),
      )
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
      )
    }
    content()
  }
}

@Composable
private fun GroupLabel(text: String) {
  Text(
    text = text,
    style = MaterialTheme.typography.labelLarge,
    color = MaterialTheme.colorScheme.primary,
    fontWeight = FontWeight.Bold,
  )
}

@Composable
private fun ThemeOptionRow(
  themeSpec: SabttimeThemeSpec,
  isSelected: Boolean,
  isLocked: Boolean,
  onClick: () -> Unit,
) {
  val borderColor =
    if (isSelected) MaterialTheme.colorScheme.primary
    else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)

  Surface(
    onClick = onClick,
    shape = RoundedCornerShape((themeSpec.cornerRadiusDp * 0.7f).dp),
    color =
      if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
      else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
    border = BorderStroke(if (isSelected) 1.6.dp else 0.8.dp, borderColor),
    modifier = Modifier.fillMaxWidth().testTag("theme_option_${themeSpec.id}"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        modifier = Modifier.weight(1f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        // Color swatch preview
        Box(
          modifier =
            Modifier.size(40.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(
                Brush.linearGradient(
                  colors = listOf(themeSpec.gradientStart, themeSpec.gradientEnd)
                )
              )
              .border(1.dp, themeSpec.colorScheme.primary, RoundedCornerShape(10.dp)),
          contentAlignment = Alignment.BottomEnd,
        ) {
          Box(
            modifier =
              Modifier.padding(4.dp)
                .size(12.dp)
                .clip(CircleShape)
                .background(themeSpec.colorScheme.primary)
          )
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = themeSpec.nameFa,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
            )
            TierBadge(isPro = themeSpec.isPro)
          }
          Text(
            text = themeSpec.cardArrangement.titleFa,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
          )
          Text(
            text = themeSpec.descriptionFa,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Spacer(modifier = Modifier.width(8.dp))
      when {
        isLocked ->
          Icon(
            imageVector = Icons.Rounded.Lock,
            contentDescription = "قفل نسخه PRO",
            tint = MaterialTheme.colorScheme.secondary,
          )
        isSelected ->
          Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = "تم فعال",
            tint = MaterialTheme.colorScheme.primary,
          )
        themeSpec.isPro ->
          Icon(
            imageVector = Icons.Rounded.Verified,
            contentDescription = "PRO باز",
            tint = MaterialTheme.colorScheme.tertiary,
          )
      }
    }
  }
}

@Composable
private fun FontOptionRow(
  fontSpec: SabttimeFontSpec,
  isSelected: Boolean,
  isLocked: Boolean,
  cornerRadiusDp: Int,
  onClick: () -> Unit,
) {
  val borderColor =
    if (isSelected) MaterialTheme.colorScheme.primary
    else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)

  Surface(
    onClick = onClick,
    shape = RoundedCornerShape((cornerRadiusDp * 0.65f).dp),
    color =
      if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
      else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
    border = BorderStroke(if (isSelected) 1.6.dp else 0.8.dp, borderColor),
    modifier = Modifier.fillMaxWidth().testTag("font_option_${fontSpec.id}"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(3.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = fontSpec.nameFa,
            style = MaterialTheme.typography.titleSmall.copy(fontFamily = fontSpec.fontFamily),
            fontWeight = FontWeight.Bold,
          )
          TierBadge(isPro = fontSpec.isPro)
        }
        Text(
          text = "نمونه: ثبتایم ۱۴۰۵ • مدیریت زمان و تقویم شمسی",
          style = MaterialTheme.typography.bodyMedium.copy(fontFamily = fontSpec.fontFamily),
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = fontSpec.subtitleFa,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Spacer(modifier = Modifier.width(8.dp))
      when {
        isLocked ->
          Icon(
            imageVector = Icons.Rounded.Lock,
            contentDescription = "قفل نسخه PRO",
            tint = MaterialTheme.colorScheme.secondary,
          )
        isSelected ->
          Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = "فونت فعال",
            tint = MaterialTheme.colorScheme.primary,
          )
        fontSpec.isPro ->
          Icon(
            imageVector = Icons.Rounded.Verified,
            contentDescription = "PRO باز",
            tint = MaterialTheme.colorScheme.tertiary,
          )
      }
    }
  }
}

@Composable
private fun TierBadge(isPro: Boolean) {
  Surface(
    color =
      if (isPro) MaterialTheme.colorScheme.secondaryContainer
      else MaterialTheme.colorScheme.primaryContainer,
    shape = RoundedCornerShape(50),
  ) {
    Text(
      text = if (isPro) "PRO" else "رایگان",
      style = MaterialTheme.typography.labelSmall,
      color =
        if (isPro) MaterialTheme.colorScheme.onSecondaryContainer
        else MaterialTheme.colorScheme.onPrimaryContainer,
      modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
    )
  }
}

@Composable
private fun InfoKeyValueRow(label: String, value: String) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(modifier = Modifier.width(8.dp))
    Text(
      text = value,
      style = MaterialTheme.typography.labelLarge,
      color = MaterialTheme.colorScheme.onSurface,
    )
  }
}
