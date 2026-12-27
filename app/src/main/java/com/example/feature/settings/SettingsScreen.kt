package com.example.feature.settings

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.StarRate
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.SabttimeDatabase
import com.example.data.local.entity.UserRole
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.billing.MyketBillingManager
import com.example.core.calendar.PersianDigits
import com.example.core.designsystem.LocalSabttimeTheme
import com.example.core.designsystem.SabttimeFontSpec
import com.example.core.designsystem.SabttimeThemeSpec
import com.example.core.edition.AppEdition
import com.example.core.edition.EditionConfig
import com.example.core.preferences.SupervisorCardLayout
import com.example.core.preferences.SupervisorChartLayout
import com.example.ui.SabttimeUiState
import com.example.ui.components.SabttimeThemedBackdrop
import com.example.ui.components.SabttimeThemedCard

private enum class SettingsSubPage(
  val titleFa: String,
  val subtitleFa: String,
) {
  THEME("تم و تغییر چیدمان", "۳ تم رایگان و ۶ تم پولی با تغییر ساختار صفحه خانه"),
  FONT("فونت و تایپوگرافی فارسی", "پیش‌فرض وزیر • ۳ فونت رایگان متمایز و ۵ فونت پولی"),
  AUDIO("صدا، موزیک، کلیک، اذان و آلارم", "پخش/قطع موزیک، افکت کلیک و انتخاب از حافظه (PRO)، اذان و بیدارباش"),
  SUPERVISOR("تنظیمات سرپرست (PRO)", "رمز ورود تب سرپرست، چیدمان کارت/نمودار و کنترل گزارش‌ها"),
  SECURITY("امنیت، قفل، نقش و گزارش رویداد", "قفل الگویی، بیومتریک، تغییر نقش فعال و تاریخچه تغییرات"),
  BACKUP("پشتیبان‌گیری چندنسخه‌ای", "ذخیره و بازیابی منظم اطلاعات ثبتایم و سرپرست (PRO)"),
  ABOUT("درباره برنامه ثبتایم", "معرفی امکانات، حریم خصوصی آفلاین و اطلاعات نسخه"),
  CONTACT("ارتباط با ما و وضعیت نسخه", "${EditionConfig.CREATOR_NAME} • ایمیل و شناسه ارتباطی"),
}

@Composable
fun SettingsScreen(
  uiState: SabttimeUiState,
  onToggleMusicMute: () -> Unit,
  onSelectMusicTrack: (String) -> Unit,
  onPickCustomMusic: (Uri) -> Unit,
  onClearCustomMusic: () -> Unit,
  onToggleClickSound: (Boolean) -> Unit,
  onPickCustomClick: (Uri) -> Unit,
  onClearCustomClick: () -> Unit,
  onTestClickSound: () -> Unit,
  onSelectTheme: (SabttimeThemeSpec) -> Unit,
  onSelectFont: (SabttimeFontSpec) -> Unit,
  onSavePatternNodes: (List<Int>) -> Unit,
  onClearPatternLock: () -> Unit,
  onToggleBiometric: (Boolean) -> Unit = {},
  onSelectRole: (UserRole) -> Unit = {},
  onSelectCurrencyUnit: (com.example.core.currency.CurrencyUnit) -> Unit = {},
  onSetSupervisorPassword: (String) -> Unit,
  onClearSupervisorPassword: () -> Unit,
  onSelectSupervisorCardLayout: (SupervisorCardLayout) -> Unit,
  onSelectSupervisorChartLayout: (SupervisorChartLayout) -> Unit,
  onToggleSupervisorChartsEnabled: (Boolean) -> Unit,
  onToggleSupervisorReportsEnabled: (Boolean) -> Unit,
  onOpenProUpgrade: () -> Unit,
  onLockedProFeature: (String, String) -> Unit,
  onShowMessage: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val activeTheme = LocalSabttimeTheme.current
  val context = LocalContext.current
  var activeSubPage by rememberSaveable { mutableStateOf<SettingsSubPage?>(null) }

  BackHandler(enabled = activeSubPage != null) {
    activeSubPage = null
  }

  SabttimeThemedBackdrop(theme = activeTheme, modifier = modifier.fillMaxSize()) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 720.dp).align(Alignment.TopCenter),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      val subPage = activeSubPage
      if (subPage == null) {
        val isMyketEdition = uiState.edition == AppEdition.MYKET_STORE
        item {
          SabttimeThemedCard(
            theme = activeTheme,
            headerBandTitle =
              if (isMyketEdition) "تنظیمات و شخصی‌سازی ثبتایم"
              else "تنظیمات ${EditionConfig.appDisplayName} • ${uiState.edition.persianTitle}",
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text("موسیقی پس‌زمینه سریع", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                  text = if (uiState.isMusicMuted) "پخش پس‌زمینه قطع است" else "در حال پخش ملایم",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Switch(
                checked = !uiState.isMusicMuted,
                onCheckedChange = { onToggleMusicMute() },
                modifier = Modifier.testTag("settings_quick_music_switch"),
              )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.28f))
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text("واحد پول نمایشی", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                  text = "مقادیر دقیق در پایگاه‌داده ریال می‌مانند و نمایش بدون خطای تبدیل تغییر می‌کند",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                com.example.core.currency.CurrencyUnit.entries.forEach { unit ->
                  FilterChip(
                    selected = uiState.currencyUnit == unit,
                    onClick = {
                      onSelectCurrencyUnit(unit)
                      onShowMessage("واحد پول به «${unit.labelFa}» تغییر کرد.")
                    },
                    label = { Text(unit.labelFa) },
                    modifier = Modifier.testTag("currency_chip_${unit.id.lowercase()}"),
                  )
                }
              }
            }
          }
        }

        item {
          SettingsMenuTile(
            title = "تم و تغییر چیدمان",
            subtitle = "فعال: ${uiState.activeTheme.nameFa} • ${PersianDigits.formatInt(3)} رایگان + ${PersianDigits.formatInt(6)} پولی",
            icon = Icons.Rounded.Palette,
            theme = activeTheme,
            testTag = "settings_menu_theme",
            onClick = { activeSubPage = SettingsSubPage.THEME },
          )
        }

        item {
          SettingsMenuTile(
            title = "فونت فارسی برنامه",
            subtitle = "فعال: ${uiState.activeFont.nameFa} • ${PersianDigits.formatInt(3)} رایگان + ${PersianDigits.formatInt(5)} پولی",
            icon = Icons.Rounded.FontDownload,
            theme = activeTheme,
            testTag = "settings_menu_font",
            onClick = { activeSubPage = SettingsSubPage.FONT },
          )
        }

        item {
          SettingsMenuTile(
            title = "تنظیمات صوتی، اذان و آلارم",
            subtitle = if (uiState.isProUnlocked) "آهنگ پس‌زمینه، کلیک، اذان‌گو، بیدارباش و انتخاب از حافظه" else "پخش/قطع موزیک + نوای داخلی اذان و بیدارباش",
            icon = Icons.Rounded.MusicNote,
            theme = activeTheme,
            testTag = "settings_menu_audio",
            onClick = { activeSubPage = SettingsSubPage.AUDIO },
          )
        }

        item {
          SettingsMenuTile(
            title = "تنظیمات سرپرست",
            subtitle =
              if (uiState.isProUnlocked) {
                val pwdLabel = if (uiState.isSupervisorPasswordEnabled) "رمز فعال" else "بدون رمز"
                "$pwdLabel • ${uiState.supervisorCardLayout.titleFa}"
              } else {
                "رمز ورود تب سرپرست، چیدمان کارت/نمودار و کنترل گزارش (PRO)"
              },
            icon = Icons.Rounded.AdminPanelSettings,
            theme = activeTheme,
            testTag = "settings_menu_supervisor",
            onClick = { activeSubPage = SettingsSubPage.SUPERVISOR },
          )
        }

        item {
          SettingsMenuTile(
            title = "امنیت و قفل الگویی",
            subtitle = if (uiState.isPatternLockEnabled) "قفل الگویی فعال است" else "تنظیم الگوی امنیتی (رایگان)",
            icon = Icons.Rounded.Lock,
            theme = activeTheme,
            testTag = "settings_menu_security",
            onClick = { activeSubPage = SettingsSubPage.SECURITY },
          )
        }

        item {
          SettingsMenuTile(
            title = "پشتیبان‌گیری و بازیابی چندنسخه‌ای",
            subtitle = if (uiState.isProUnlocked) "ایجاد، نگهداری و بازیابی فایل پشتیبان (PRO باز)" else "نسخه حرفه‌ای (PRO)",
            icon = Icons.Rounded.Backup,
            theme = activeTheme,
            testTag = "settings_menu_backup",
            onClick = { activeSubPage = SettingsSubPage.BACKUP },
          )
        }

        if (isMyketEdition) {
          item {
            SettingsMenuTile(
              title = if (uiState.isProUnlocked) "امکانات نسخه حرفه‌ای (PRO باز)" else "خرید نسخه حرفه‌ای (PRO) از مایکت",
              subtitle =
                if (uiState.isProUnlocked) "تمام قابلیت‌های حرفه‌ای و تب سرپرست فعال است"
                else "باز کردن تب سرپرست، تم‌ها، فونت‌ها، تنظیمات صوتی پیشرفته و خروجی‌های PDF/Excel",
              icon = Icons.Rounded.WorkspacePremium,
              theme = activeTheme,
              testTag = "settings_open_pro_upgrade",
              onClick = onOpenProUpgrade,
            )
          }

          item {
            SettingsMenuTile(
              title = "امتیازدهی به ثبتایم در مایکت",
              subtitle = "ثبت نظر و ۵ ستاره برای حمایت از توسعه برنامه",
              icon = Icons.Rounded.StarRate,
              theme = activeTheme,
              testTag = "settings_rate_myket_button",
              onClick = {
                if (!MyketBillingManager.isMyketInstalled(context)) {
                  onShowMessage("فروشگاه مایکت روی دستگاه نصب نیست.")
                  return@SettingsMenuTile
                }
                val pkg = context.packageName
                val launched =
                  runCatching {
                    context.startActivity(
                      Intent(Intent.ACTION_VIEW, Uri.parse("myket://comment?id=$pkg")).apply {
                        setPackage("ir.mservices.market")
                      }
                    )
                  }.isSuccess ||
                    runCatching {
                      context.startActivity(
                        Intent(Intent.ACTION_VIEW, Uri.parse("myket://details?id=$pkg")).apply {
                          setPackage("ir.mservices.market")
                        }
                      )
                    }.isSuccess
                if (!launched) {
                  onShowMessage("باز کردن صفحه ثبتایم در مایکت ناموفق بود.")
                }
              },
            )
          }
        }

        item {
          SettingsMenuTile(
            title = "درباره برنامه",
            subtitle = "${EditionConfig.appDisplayName} نسخه ${PersianDigits.convert(EditionConfig.versionName)} • ${uiState.edition.persianTitle}",
            icon = Icons.Rounded.Info,
            theme = activeTheme,
            testTag = "settings_menu_about",
            onClick = { activeSubPage = SettingsSubPage.ABOUT },
          )
        }

        item {
          SettingsMenuTile(
            title = "ارتباط با ما و اطلاعات سازنده",
            subtitle = "${EditionConfig.CREATOR_NAME} • ${EditionConfig.CREATOR_EMAIL} • ${EditionConfig.CREATOR_HANDLE}",
            icon = Icons.Rounded.Person,
            theme = activeTheme,
            testTag = "settings_menu_contact",
            onClick = { activeSubPage = SettingsSubPage.CONTACT },
          )
        }
      } else {
        item {
          SettingsSubPageHeader(
            title = subPage.titleFa,
            subtitle = subPage.subtitleFa,
            theme = activeTheme,
            onBack = { activeSubPage = null },
          )
        }

        when (subPage) {
          SettingsSubPage.THEME -> {
            item {
              SettingsThemesSubPage(
                uiState = uiState,
                activeTheme = activeTheme,
                onSelectTheme = onSelectTheme,
              )
            }
          }

          SettingsSubPage.FONT -> {
            item {
              SettingsFontsSubPage(
                uiState = uiState,
                activeTheme = activeTheme,
                onSelectFont = onSelectFont,
              )
            }
          }

          SettingsSubPage.AUDIO -> {
            item {
              SettingsAudioSubPageContent(
                uiState = uiState,
                theme = activeTheme,
                onToggleMusicMute = onToggleMusicMute,
                onSelectMusicTrack = onSelectMusicTrack,
                onPickCustomMusic = onPickCustomMusic,
                onClearCustomMusic = onClearCustomMusic,
                onToggleClickSound = onToggleClickSound,
                onPickCustomClick = onPickCustomClick,
                onClearCustomClick = onClearCustomClick,
                onTestClickSound = onTestClickSound,
                onLockedProFeature = onLockedProFeature,
              )
            }
          }

          SettingsSubPage.SUPERVISOR -> {
            item {
              SettingsSupervisorSubPage(
                uiState = uiState,
                theme = activeTheme,
                onSetSupervisorPassword = onSetSupervisorPassword,
                onClearSupervisorPassword = onClearSupervisorPassword,
                onSelectCardLayout = onSelectSupervisorCardLayout,
                onSelectChartLayout = onSelectSupervisorChartLayout,
                onToggleChartsEnabled = onToggleSupervisorChartsEnabled,
                onToggleReportsEnabled = onToggleSupervisorReportsEnabled,
                onOpenProUpgrade = onOpenProUpgrade,
                onShowMessage = onShowMessage,
              )
            }
          }

          SettingsSubPage.SECURITY -> {
            item {
              SecurityPatternLockCard(
                uiState = uiState,
                theme = activeTheme,
                onSavePatternNodes = onSavePatternNodes,
                onClearPatternLock = onClearPatternLock,
                onToggleBiometric = onToggleBiometric,
                onShowMessage = onShowMessage,
              )
            }
            item {
              RoleAndAuditCard(
                activeRole = uiState.activeRole,
                theme = activeTheme,
                onSelectRole = { role ->
                  onSelectRole(role)
                  onShowMessage("نقش فعال به «${role.titleFa}» تغییر کرد")
                },
              )
            }
          }

          SettingsSubPage.BACKUP -> {
            item {
              MultiVersionBackupCard(
                uiState = uiState,
                theme = activeTheme,
                onOpenProUpgrade = onOpenProUpgrade,
                onShowMessage = onShowMessage,
              )
            }
          }

          SettingsSubPage.ABOUT -> {
            item {
              SettingsAboutAppSubPage(
                uiState = uiState,
                theme = activeTheme,
              )
            }
          }

          SettingsSubPage.CONTACT -> {
            item {
              SettingsContactAndEditionSubPage(
                uiState = uiState,
                activeTheme = activeTheme,
                onOpenProUpgrade = onOpenProUpgrade,
                onShowMessage = onShowMessage,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun SettingsMenuTile(
  title: String,
  subtitle: String,
  icon: ImageVector,
  theme: SabttimeThemeSpec,
  testTag: String,
  onClick: () -> Unit,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(theme.cornerRadiusDp.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.42f)),
    tonalElevation = 1.dp,
    modifier = Modifier.fillMaxWidth().testTag(testTag),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        modifier = Modifier.weight(1f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        com.example.ui.components.SabttimeThemedIconBadge(
          icon = icon,
          contentDescription = null,
          theme = theme,
          tint = MaterialTheme.colorScheme.primary,
          badgeSize = 42.dp,
          iconSize = 22.dp,
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      Spacer(modifier = Modifier.width(8.dp))
      Icon(
        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun RoleAndAuditCard(
  activeRole: UserRole,
  theme: SabttimeThemeSpec,
  onSelectRole: (UserRole) -> Unit,
) {
  val context = LocalContext.current
  val auditDao = remember(context) { SabttimeDatabase.getInstance(context).auditLogDao() }
  val logs by auditDao.observeRecent().collectAsStateWithLifecycle(initialValue = emptyList())

  SabttimeThemedCard(theme = theme, headerBandTitle = "نقش فعال کاربر و تاریخچه رویدادها") {
    Text(
      text = "انتخاب نقش فعال در محیط کاری آفلاین",
      style = MaterialTheme.typography.titleSmall,
      fontWeight = FontWeight.Bold,
    )
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      UserRole.entries.forEach { role ->
        FilterChip(
          selected = activeRole == role,
          onClick = { onSelectRole(role) },
          label = { Text(role.titleFa) },
          modifier = Modifier.testTag("settings_role_${role.name}"),
        )
      }
    }

    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
    val shownLogs = logs.take(8)
    Text(
      text = "آخرین رویدادهای ثبت‌شده (${PersianDigits.formatInt(shownLogs.size)})",
      style = MaterialTheme.typography.titleSmall,
      fontWeight = FontWeight.Bold,
    )
    if (shownLogs.isEmpty()) {
      Text(
        text = "هنوز رویداد امنیتی یا مدیریتی ثبت نشده است.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    } else {
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        shownLogs.forEach { entry ->
          Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
              Text(
                text = entry.summary.ifBlank { entry.action },
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
              )
              Text(
                text = "نقش: ${UserRole.fromName(entry.actorRole).titleFa} • ${entry.targetType}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    }
  }
}

