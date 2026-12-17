package com.example.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.core.calendar.PersianDigits
import com.example.core.designsystem.SabttimeThemeSpec
import com.example.core.edition.EditionConfig
import com.example.core.preferences.SupervisorCardLayout
import com.example.core.preferences.SupervisorChartLayout
import com.example.core.preferences.UserPreferencesRepository
import com.example.ui.SabttimeUiState
import com.example.ui.components.SabttimeThemedCard

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsSupervisorSubPage(
  uiState: SabttimeUiState,
  theme: SabttimeThemeSpec,
  onSetSupervisorPassword: (String) -> Unit,
  onClearSupervisorPassword: () -> Unit,
  onSelectCardLayout: (SupervisorCardLayout) -> Unit,
  onSelectChartLayout: (SupervisorChartLayout) -> Unit,
  onToggleChartsEnabled: (Boolean) -> Unit,
  onToggleReportsEnabled: (Boolean) -> Unit,
  onOpenProUpgrade: () -> Unit,
  onShowMessage: (String) -> Unit,
) {
  if (!uiState.isProUnlocked) {
    SabttimeThemedCard(theme = theme, headerBandTitle = "تنظیمات سرپرست (نسخه PRO)") {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
        Text("مدیریت تیم و تنظیمات سرپرست", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
      }
      Text(
        text = "تب سرپرست و تمام تنظیمات چیدمان کارت‌ها، نمودارها، گزارش‌گیری تیمی و رمز ورود سرپرست جزو امکانات نسخه حرفه‌ای (PRO) ثبتایم است.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Button(
        onClick = onOpenProUpgrade,
        modifier = Modifier.fillMaxWidth().height(48.dp),
      ) {
        Icon(Icons.Rounded.WorkspacePremium, contentDescription = null)
        Spacer(modifier = Modifier.width(6.dp))
        Text("مشاهده و ارتقا به نسخه PRO")
      }
    }
    return
  }

  var currentPwdInput by remember { mutableStateOf("") }
  var newPwdInput by remember { mutableStateOf("") }
  var confirmPwdInput by remember { mutableStateOf("") }

  Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
    // 1. Supervisor Tab Password
    SabttimeThemedCard(theme = theme, headerBandTitle = "رمز عبور ورود به تب سرپرست") {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(
          imageVector = if (uiState.isSupervisorPasswordEnabled) Icons.Rounded.Security else Icons.Rounded.LockOpen,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
        )
        Column {
          Text(
            text = if (uiState.isSupervisorPasswordEnabled) "رمز سرپرست فعال است" else "بدون رمز عبور",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "با تنظیم رمز، برای ورود به تب سرپرست ابتدا رمز عبور پرسیده می‌شود.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      if (uiState.isSupervisorPasswordEnabled) {
        OutlinedTextField(
          value = currentPwdInput,
          onValueChange = { currentPwdInput = it },
          label = { Text("رمز فعلی سرپرست") },
          visualTransformation = PasswordVisualTransformation(),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
      }

      OutlinedTextField(
        value = newPwdInput,
        onValueChange = { newPwdInput = it },
        label = { Text(if (uiState.isSupervisorPasswordEnabled) "رمز عبور جدید (حداقل ۴ کاراکتر)" else "تنظیم رمز عبور سرپرست (حداقل ۴ کاراکتر)") },
        visualTransformation = PasswordVisualTransformation(),
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("supervisor_pwd_input"),
      )

      OutlinedTextField(
        value = confirmPwdInput,
        onValueChange = { confirmPwdInput = it },
        label = { Text("تکرار رمز عبور جدید") },
        visualTransformation = PasswordVisualTransformation(),
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
          onClick = {
            if (uiState.isSupervisorPasswordEnabled &&
              !UserPreferencesRepository.verifySupervisorPassword(currentPwdInput, uiState.supervisorPasswordHash)
            ) {
              onShowMessage("رمز فعلی سرپرست اشتباه است.")
              return@Button
            }
            if (newPwdInput.trim().length < 4) {
              onShowMessage("رمز سرپرست باید حداقل ۴ کاراکتر باشد.")
              return@Button
            }
            if (newPwdInput != confirmPwdInput) {
              onShowMessage("رمز جدید و تکرار آن یکسان نیستند.")
              return@Button
            }
            onSetSupervisorPassword(newPwdInput.trim())
            currentPwdInput = ""
            newPwdInput = ""
            confirmPwdInput = ""
            onShowMessage("رمز عبور ورود به تب سرپرست ذخیره شد.")
          },
          modifier = Modifier.weight(1f).height(48.dp).testTag("supervisor_pwd_save_btn"),
        ) {
          Text("ذخیره رمز سرپرست")
        }

        if (uiState.isSupervisorPasswordEnabled) {
          OutlinedButton(
            onClick = {
              if (!UserPreferencesRepository.verifySupervisorPassword(currentPwdInput, uiState.supervisorPasswordHash)) {
                onShowMessage("برای حذف رمز، ابتدا رمز فعلی را وارد کنید.")
                return@OutlinedButton
              }
              onClearSupervisorPassword()
              currentPwdInput = ""
              newPwdInput = ""
              confirmPwdInput = ""
              onShowMessage("رمز ورود تب سرپرست غیرفعال شد.")
            },
            modifier = Modifier.height(48.dp),
          ) {
            Text("حذف رمز")
          }
        }
      }
    }

    // 2. Layouts & Feature Switches
    SabttimeThemedCard(theme = theme, headerBandTitle = "چیدمان و نمایش گزارش‌های سرپرست") {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text("نحوه نمایش کارت‌ها و نمودارها در تب سرپرست", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
      }

      Text("۱. چیدمان کارت اعضای تیم:", style = MaterialTheme.typography.labelLarge)
      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        SupervisorCardLayout.entries.forEach { layout ->
          FilterChip(
            selected = uiState.supervisorCardLayout == layout,
            onClick = { onSelectCardLayout(layout) },
            label = { Text(layout.titleFa) },
          )
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))

      Text("۲. چیدمان نمودارهای تحلیلی سرپرست:", style = MaterialTheme.typography.labelLarge)
      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        SupervisorChartLayout.entries.forEach { chartLayout ->
          FilterChip(
            selected = uiState.supervisorChartLayout == chartLayout,
            onClick = { onSelectChartLayout(chartLayout) },
            label = { Text(chartLayout.titleFa) },
          )
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text("نمایش نمودارهای تحلیلی در تب سرپرست", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
          Text(
            text = "با غیرفعال کردن، نمودارهای فردی و تیمی در تب سرپرست مخفی می‌شوند.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Switch(
          checked = uiState.supervisorChartsEnabled,
          onCheckedChange = onToggleChartsEnabled,
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text("فعال‌سازی بخش گزارش‌گیری سرپرست", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
          Text(
            text = "دسترسی به تب گزارش‌های تیمی، امتیازدهی و خروجی‌های PDF/Excel/تصویر.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Switch(
          checked = uiState.supervisorReportsEnabled,
          onCheckedChange = onToggleReportsEnabled,
        )
      }
    }
  }
}

@Composable
fun SettingsAboutAppSubPage(
  uiState: SabttimeUiState,
  theme: SabttimeThemeSpec,
) {
  Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
    SabttimeThemedCard(theme = theme, headerBandTitle = "درباره اپلیکیشن ثبتایم (SABTTIME)") {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Rounded.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text("ثبتایم — دستیار هوشمند حضور، حقوق و تیم", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
      }
      Text(
        text = "ثبتایم یک اپلیکیشن بومی، کاملاً آفلاین و راست‌چین فارسی برای ثبت دقیق ورود و خروج، محاسبه بدون خطای حقوق و مزایا، تقویم شمسی با اوقات شرعی و مدیریت تیم سرپرستی است.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
      AboutRow("نام برنامه", "${EditionConfig.appDisplayName} (SABTTIME)")
      AboutRow("نوع نسخه", uiState.edition.persianTitle)
      AboutRow("شماره نسخه", PersianDigits.convert(EditionConfig.versionName))
      AboutRow("ساختار داده", "۱۰۰٪ آفلاین روی پایگاه‌داده محلی دستگاه (Room)")
      AboutRow("طراح و توسعه‌دهنده", EditionConfig.CREATOR_NAME)
      AboutRow("ایمیل پشتیبانی", EditionConfig.CREATOR_EMAIL)
      AboutRow("اینستاگرام", EditionConfig.CREATOR_HANDLE)
    }

    SabttimeThemedCard(theme = theme, headerBandTitle = "حریم خصوصی و امنیت") {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
        Text("عدم ارسال داده به سرور", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
      }
      Text(
        text = "تمامی اطلاعات کارکرد، فیش‌های حقوقی، اطلاعات اعضا و رویدادهای تقویم شما منحصراً در حافظه امن دستگاه نگهداری می‌شوند و هیچ دسترسی غیرضروری به حافظه یا اطلاعات شخصی درخواست نمی‌گردد. وضعیت فعلی: ${uiState.edition.persianTitle}.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun AboutRow(label: String, value: String) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Spacer(modifier = Modifier.width(8.dp))
    Text(value, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
  }
}
