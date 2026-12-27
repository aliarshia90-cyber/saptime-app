package com.example.feature.settings

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.example.core.designsystem.SabttimeFontSpec
import com.example.core.designsystem.SabttimeFonts
import com.example.core.designsystem.SabttimeThemeSpec
import com.example.core.designsystem.SabttimeThemes
import com.example.core.designsystem.ThemeFamily
import com.example.core.edition.AppEdition
import com.example.core.edition.EditionConfig
import com.example.ui.SabttimeUiState
import com.example.ui.components.SabttimeThemedCard

@Composable
fun SettingsSubPageHeader(
  title: String,
  subtitle: String,
  theme: SabttimeThemeSpec,
  onBack: () -> Unit,
) {
  SabttimeThemedCard(theme = theme) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      IconButton(
        onClick = onBack,
        modifier = Modifier.testTag("settings_subpage_back"),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
          contentDescription = "بازگشت به فهرست تنظیمات",
          tint = MaterialTheme.colorScheme.primary,
        )
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(text = title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
fun SettingsThemesSubPage(
  uiState: SabttimeUiState,
  activeTheme: SabttimeThemeSpec,
  onSelectTheme: (SabttimeThemeSpec) -> Unit,
) {
  var selectedFamily by remember { mutableStateOf<ThemeFamily?>(null) }
  val activeFamily = selectedFamily
  val filtered =
    if (activeFamily == null) SabttimeThemes.all
    else SabttimeThemes.byFamily(activeFamily)
  val freeThemes = filtered.filter { !it.isPro }
  val proThemes = filtered.filter { it.isPro }

  SabttimeThemedCard(theme = activeTheme, headerBandTitle = "تم‌های کلاسیک، مینیمال و شیشه‌ای") {
    Text(
      text = "تم‌ها در سه خانواده Classic (کلاسیک)، Minimal (مینیمال) و Glass (شیشه‌ای) دسته‌بندی شده‌اند. با انتخاب هر تم، چیدمان کارت‌ها، آیکون‌ها و فونت متناسب به‌طور واقعی تغییر می‌کنند.",
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      androidx.compose.material3.FilterChip(
        selected = selectedFamily == null,
        onClick = { selectedFamily = null },
        label = { Text("همه (${PersianDigits.formatInt(SabttimeThemes.all.size)})") },
        modifier = Modifier.testTag("theme_filter_all"),
      )
      com.example.core.designsystem.ThemeFamily.entries.forEach { family ->
        androidx.compose.material3.FilterChip(
          selected = selectedFamily == family,
          onClick = { selectedFamily = family },
          label = { Text(family.titleFa) },
          modifier = Modifier.testTag("theme_filter_${family.name.lowercase()}"),
        )
      }
    }
    selectedFamily?.let { fam ->
      Text(
        text = fam.subtitleFa,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
      )
    }

    if (freeThemes.isNotEmpty()) {
      GroupLabel("تم‌های رایگان (${PersianDigits.formatInt(freeThemes.size)})")
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        freeThemes.forEach { spec ->
          ThemeOptionRow(
            themeSpec = spec,
            isSelected = uiState.activeTheme.id == spec.id,
            isLocked = false,
            onClick = { onSelectTheme(spec) },
          )
        }
      }
    }

    if (proThemes.isNotEmpty()) {
      Spacer(modifier = Modifier.height(6.dp))
      GroupLabel(
        "تم‌های حرفه‌ای / PRO (${PersianDigits.formatInt(proThemes.size)})" +
          if (uiState.isProUnlocked) " • باز" else " • قفل مایکت",
      )
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        proThemes.forEach { spec ->
          ThemeOptionRow(
            themeSpec = spec,
            isSelected = uiState.activeTheme.id == spec.id,
            isLocked = !uiState.isProUnlocked,
            onClick = { onSelectTheme(spec) },
          )
        }
      }
    }
  }
}

@Composable
fun SettingsFontsSubPage(
  uiState: SabttimeUiState,
  activeTheme: SabttimeThemeSpec,
  onSelectFont: (SabttimeFontSpec) -> Unit,
) {
  val freeFonts = SabttimeFonts.all.filter { !it.isPro }
  val proFonts = SabttimeFonts.all.filter { it.isPro }

  SabttimeThemedCard(theme = activeTheme, headerBandTitle = "فونت‌های فارسی (${PersianDigits.formatInt(3)} رایگان + ${PersianDigits.formatInt(5)} پولی)") {
    Text(
      text = "۳ فونت رایگان کاملاً متمایز (وزیر، لاله‌زار نمایشی و مرکزی کلاسیک) و ۵ فونت حرفه‌ای در این بخش و هم‌چنین همراه با هر تم قابل انتخاب هستند.",
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    GroupLabel("فونت‌های رایگان (${PersianDigits.formatInt(freeFonts.size)})")
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      freeFonts.forEach { spec ->
        FontOptionRow(
          fontSpec = spec,
          isSelected = uiState.activeFont.id == spec.id,
          isLocked = false,
          cornerRadiusDp = activeTheme.cornerRadiusDp,
          onClick = { onSelectFont(spec) },
        )
      }
    }

    Spacer(modifier = Modifier.height(6.dp))
    GroupLabel(
      "فونت‌های حرفه‌ای / PRO (${PersianDigits.formatInt(proFonts.size)})" +
        if (uiState.isProUnlocked) " • باز" else " • قفل مایکت",
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      proFonts.forEach { spec ->
        FontOptionRow(
          fontSpec = spec,
          isSelected = uiState.activeFont.id == spec.id,
          isLocked = !uiState.isProUnlocked,
          cornerRadiusDp = activeTheme.cornerRadiusDp,
          onClick = { onSelectFont(spec) },
        )
      }
    }
  }
}

@Composable
fun SettingsContactAndEditionSubPage(
  uiState: SabttimeUiState,
  activeTheme: SabttimeThemeSpec,
  onOpenProUpgrade: () -> Unit,
  onShowMessage: (String) -> Unit,
) {
  val context = LocalContext.current
  @Suppress("DEPRECATION")
  val clipboardManager = LocalClipboardManager.current

  Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
    SabttimeThemedCard(theme = activeTheme, headerBandTitle = "ارتباط با ما") {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Rounded.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text("اطلاعات سازنده و پشتیبانی", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
      }
      InfoKeyValueRow(label = "طراح و سازنده", value = EditionConfig.CREATOR_NAME)
      HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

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
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(Icons.Rounded.Email, contentDescription = "ایمیل", tint = MaterialTheme.colorScheme.primary)
            Column {
              Text("ایمیل پشتیبانی", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
              Text(EditionConfig.CREATOR_EMAIL, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            }
          }
          Icon(Icons.Rounded.ContentCopy, contentDescription = "ارسال یا کپی ایمیل", modifier = Modifier.size(18.dp))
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
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(Icons.Rounded.AlternateEmail, contentDescription = "اینستاگرام و شناسه", tint = MaterialTheme.colorScheme.primary)
            Column {
              Text("اینستاگرام و شناسه ارتباطی", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
              Text(EditionConfig.CREATOR_HANDLE, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            }
          }
          Icon(Icons.Rounded.ContentCopy, contentDescription = "کپی شناسه", modifier = Modifier.size(18.dp))
        }
      }
    }

    if (uiState.edition == AppEdition.OWNER_UNLOCKED) {
      SabttimeThemedCard(theme = activeTheme, headerBandTitle = "وضعیت نسخه شخصی مالک") {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Icon(Icons.Rounded.Verified, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
          Text("نسخه شخصی مالک", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        InfoKeyValueRow(label = "نام برنامه", value = EditionConfig.appDisplayName)
        InfoKeyValueRow(label = "نوع نسخه", value = "نسخه شخصی مالک")
        InfoKeyValueRow(label = "وضعیت قابلیت‌ها", value = "تمام امکانات حرفه‌ای و سرپرستی فعال هستند")
        InfoKeyValueRow(label = "وابستگی پرداخت", value = "کاملاً مستقل و بدون درگاه پرداخت")
      }
    } else {
      SabttimeThemedCard(theme = activeTheme, headerBandTitle = "وضعیت نسخه و درگاه مایکت") {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Icon(Icons.Rounded.Storefront, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
          Text("پیکربندی بیلد و پنل مایکت", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        val myket = uiState.myketBillingConfig
        InfoKeyValueRow(label = "نوع نسخه", value = uiState.edition.persianTitle)
        InfoKeyValueRow(
          label = "وضعیت قابلیت‌های PRO",
          value =
            if (uiState.isProUnlocked) "باز (پرداخت مایکت تاییدشده)"
            else "قفل (نسخه مایکت)",
        )
        if (uiState.isMyketProVerified && uiState.myketOrderId.isNotBlank()) {
          InfoKeyValueRow(label = "کد سفارش مایکت", value = uiState.myketOrderId)
        }
        InfoKeyValueRow(
          label = "کلید عمومی مایکت",
          value = if (myket.isPublicKeySet) "تنظیم‌شده" else "در انتظار ثبت در پنل مایکت",
        )
        InfoKeyValueRow(label = "شناسه محصول (SKU)", value = myket.proSku)
        Spacer(modifier = Modifier.height(4.dp))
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
        val iconShape = com.example.ui.components.resolveThemeIconShape(themeSpec.iconStyle)
        Box(
          modifier =
            Modifier.size(42.dp)
              .clip(iconShape)
              .background(Brush.linearGradient(listOf(themeSpec.gradientStart, themeSpec.gradientEnd)))
              .border(1.2.dp, themeSpec.colorScheme.primary, iconShape),
          contentAlignment = Alignment.BottomEnd,
        ) {
          Box(
            modifier = Modifier.padding(4.dp).size(12.dp).clip(iconShape).background(themeSpec.colorScheme.primary)
          )
        }
        val pairedFontName = SabttimeFonts.findById(themeSpec.pairedFontId).nameFa
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(themeSpec.nameFa, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            TierBadge(isPro = themeSpec.isPro)
          }
          Text(
            text = "${themeSpec.cardArrangement.titleFa} • ${themeSpec.iconStyle.titleFa}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
          )
          Text(
            text = "فونت همراه: $pairedFontName",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.tertiary,
          )
          Text(themeSpec.descriptionFa, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
      }
      Spacer(modifier = Modifier.width(8.dp))
      when {
        isLocked -> Icon(Icons.Rounded.Lock, contentDescription = "قفل نسخه PRO", tint = MaterialTheme.colorScheme.secondary)
        isSelected -> Icon(Icons.Rounded.CheckCircle, contentDescription = "تم فعال", tint = MaterialTheme.colorScheme.primary)
        themeSpec.isPro -> Icon(Icons.Rounded.Verified, contentDescription = "PRO باز", tint = MaterialTheme.colorScheme.tertiary)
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
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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
        Text(fontSpec.subtitleFa, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
      Spacer(modifier = Modifier.width(8.dp))
      when {
        isLocked -> Icon(Icons.Rounded.Lock, contentDescription = "قفل نسخه PRO", tint = MaterialTheme.colorScheme.secondary)
        isSelected -> Icon(Icons.Rounded.CheckCircle, contentDescription = "فونت فعال", tint = MaterialTheme.colorScheme.primary)
        fontSpec.isPro -> Icon(Icons.Rounded.Verified, contentDescription = "PRO باز", tint = MaterialTheme.colorScheme.tertiary)
      }
    }
  }
}

@Composable
private fun TierBadge(isPro: Boolean) {
  Surface(
    color = if (isPro) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.primaryContainer,
    shape = RoundedCornerShape(50),
  ) {
    Text(
      text = if (isPro) "PRO" else "رایگان",
      style = MaterialTheme.typography.labelSmall,
      color = if (isPro) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onPrimaryContainer,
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
    Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Spacer(modifier = Modifier.width(8.dp))
    Text(value, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
  }
}
