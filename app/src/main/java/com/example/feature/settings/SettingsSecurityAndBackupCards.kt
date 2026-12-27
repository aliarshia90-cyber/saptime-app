package com.example.feature.settings

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Pattern
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.StarRate
import androidx.compose.material3.Switch
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.backup.BackupManager
import com.example.core.backup.BackupPreview
import com.example.core.backup.BackupSnapshotMeta
import com.example.core.security.BiometricHelper
import com.example.core.billing.MyketBillingManager
import com.example.core.calendar.PersianDigits
import com.example.core.designsystem.SabttimeThemeSpec
import com.example.ui.SabttimeUiState
import com.example.ui.components.PatternLockGrid
import com.example.ui.components.SabttimeThemedCard
import kotlinx.coroutines.launch

@Composable
fun SecurityPatternLockCard(
  uiState: SabttimeUiState,
  theme: SabttimeThemeSpec,
  onSavePatternNodes: (List<Int>) -> Unit,
  onClearPatternLock: () -> Unit,
  onToggleBiometric: (Boolean) -> Unit = {},
  onShowMessage: (String) -> Unit,
) {
  val context = LocalContext.current
  val biometricAvailable = remember(context) { BiometricHelper.isAvailable(context) }
  val biometricStatus = remember(context) { BiometricHelper.statusMessageFa(context) }
  var showPatternSetupDialog by remember { mutableStateOf(false) }

  if (showPatternSetupDialog) {
    PatternSetupDialog(
      onConfirmPattern = { nodes ->
        onSavePatternNodes(nodes)
        showPatternSetupDialog = false
        onShowMessage("قفل الگویی ثبتایم فعال شد")
      },
      onDismiss = { showPatternSetupDialog = false },
    )
  }

  SabttimeThemedCard(theme = theme, headerBandTitle = "امنیت و حریم خصوصی (رایگان)") {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      Icon(
        imageVector = if (uiState.isPatternLockEnabled) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
      )
      Column(modifier = Modifier.weight(1f)) {
        Text("قفل الگویی پایه (رایگان)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(
          text =
            if (uiState.patternLockHash.isNotBlank()) "قفل الگو فعال است و هنگام ورود درخواست می‌شود."
            else "برای محافظت از داده‌های حضور و حقوق یک الگوی ۴ تا ۹ نقطه‌ای تنظیم کنید.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      Button(
        onClick = { showPatternSetupDialog = true },
        modifier = Modifier.weight(1f).height(48.dp).testTag("settings_set_pattern_button"),
      ) {
        Icon(Icons.Rounded.Pattern, contentDescription = null)
        Spacer(modifier = Modifier.padding(horizontal = 4.dp))
        Text(if (uiState.patternLockHash.isNotBlank()) "تغییر الگو" else "تنظیم قفل الگو")
      }
      if (uiState.patternLockHash.isNotBlank()) {
        OutlinedButton(
          onClick = {
            onClearPatternLock()
            onShowMessage("قفل الگویی غیرفعال شد")
          },
          modifier = Modifier.height(48.dp).testTag("settings_clear_pattern_button"),
        ) {
          Text("حذف قفل")
        }
      }
    }

    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.Fingerprint,
        contentDescription = "ورود بیومتریک",
        tint = MaterialTheme.colorScheme.primary,
      )
      Column(modifier = Modifier.weight(1f)) {
        Text(
          "ورود با اثر انگشت / چهره (بیومتریک)",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = biometricStatus,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Switch(
        checked = uiState.biometricLockEnabled,
        onCheckedChange = { enabled ->
          if (enabled && !biometricAvailable) {
            onShowMessage(biometricStatus)
          } else {
            onToggleBiometric(enabled)
            onShowMessage(if (enabled) "ورود بیومتریک فعال شد" else "ورود بیومتریک غیرفعال شد")
          }
        },
        modifier = Modifier.testTag("settings_biometric_switch"),
      )
    }
  }
}

@Composable
private fun PatternSetupDialog(
  onConfirmPattern: (List<Int>) -> Unit,
  onDismiss: () -> Unit,
) {
  var firstNodes by remember { mutableStateOf<List<Int>?>(null) }
  var promptText by remember { mutableStateOf("الگوی جدید را رسم کنید (حداقل ۴ نقطه)") }
  var isError by remember { mutableStateOf(false) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("تنظیم قفل الگویی", fontWeight = FontWeight.Bold) },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = promptText,
          style = MaterialTheme.typography.bodySmall,
          color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        PatternLockGrid(
          isError = isError,
          onPatternCompleted = { nodes ->
            if (nodes.size < 4) {
              isError = true
              promptText = "الگو باید حداقل ${PersianDigits.formatInt(4)} نقطه داشته باشد"
              return@PatternLockGrid
            }
            val first = firstNodes
            if (first == null) {
              firstNodes = nodes
              isError = false
              promptText = "برای تایید، همان الگو را دوباره رسم کنید"
            } else if (first == nodes) {
              isError = false
              onConfirmPattern(nodes)
            } else {
              firstNodes = null
              isError = true
              promptText = "الگوها یکسان نبودند؛ لطفاً از ابتدا رسم کنید"
            }
          },
        )
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) { Text("انصراف") }
    },
  )
}

@Composable
fun MultiVersionBackupCard(
  uiState: SabttimeUiState,
  theme: SabttimeThemeSpec,
  onOpenProUpgrade: () -> Unit,
  onShowMessage: (String) -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  var snapshots by remember { mutableStateOf<List<BackupSnapshotMeta>>(emptyList()) }
  var pendingRestoreSnapshot by remember { mutableStateOf<BackupSnapshotMeta?>(null) }
  var pendingSnapshotPreview by remember { mutableStateOf<BackupPreview?>(null) }
  var pendingRestoreUri by remember { mutableStateOf<Uri?>(null) }
  var pendingUriPreview by remember { mutableStateOf<BackupPreview?>(null) }

  fun reloadSnapshots() {
    scope.launch { snapshots = BackupManager.listSnapshots(context) }
  }

  LaunchedEffect(uiState.isProUnlocked) {
    if (uiState.isProUnlocked) reloadSnapshots()
  }

  val openJsonLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) {
        scope.launch {
          val preview = BackupManager.previewUri(context, uri)
          if (!preview.isValid) {
            onShowMessage(preview.errorMessage)
          } else {
            pendingRestoreUri = uri
            pendingUriPreview = preview
          }
        }
      }
    }

  if (pendingRestoreSnapshot != null && pendingSnapshotPreview != null) {
    val snap = pendingRestoreSnapshot!!
    val preview = pendingSnapshotPreview!!
    AlertDialog(
      onDismissRequest = {
        pendingRestoreSnapshot = null
        pendingSnapshotPreview = null
      },
      title = { Text("پیش‌نمایش و تأیید بازیابی", fontWeight = FontWeight.Bold) },
      text = {
        Text(
          "نسخه: ${snap.jalaliLabel}\n" +
            "ساختار فایل: نسخه ${PersianDigits.formatInt(preview.schemaVersion)} | مجموع رکوردها: ${PersianDigits.formatInt(preview.totalRecords)}\n" +
            "• تردد: ${PersianDigits.formatInt(preview.attendanceCount)} | تنظیمات حقوق: ${PersianDigits.formatInt(preview.salaryConfigsCount)}\n" +
            "• اعضای تیم: ${PersianDigits.formatInt(preview.teamMembersCount)} | رکوردهای سازمانی: ${PersianDigits.formatInt(preview.enterpriseRecordsCount)}\n\n" +
            "در حالت «جایگزینی»، یک نسخه ایمنی خودکار پیش از بازیابی ساخته می‌شود.",
        )
      },
      confirmButton = {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          OutlinedButton(
            onClick = {
              pendingRestoreSnapshot = null
              pendingSnapshotPreview = null
              scope.launch {
                runCatching { BackupManager.restoreFromSnapshot(context, snap.fileName, mergeOnly = true) }
                  .onSuccess { summary ->
                    reloadSnapshots()
                    onShowMessage("${PersianDigits.formatInt(summary.totalRecordsRestored)} رکورد با موفقیت ادغام شد")
                  }
                  .onFailure { err -> onShowMessage(err.message ?: "خطا در ادغام") }
              }
            }
          ) {
            Text("ادغام امن")
          }
          Button(
            onClick = {
              pendingRestoreSnapshot = null
              pendingSnapshotPreview = null
              scope.launch {
                runCatching { BackupManager.restoreFromSnapshot(context, snap.fileName, mergeOnly = false) }
                  .onSuccess { summary ->
                    reloadSnapshots()
                    onShowMessage("${PersianDigits.formatInt(summary.totalRecordsRestored)} رکورد بازیابی شد (بکاپ ایمنی ذخیره شد)")
                  }
                  .onFailure { err -> onShowMessage(err.message ?: "خطا در بازیابی") }
              }
            }
          ) {
            Text("جایگزینی")
          }
        }
      },
      dismissButton = {
        TextButton(
          onClick = {
            pendingRestoreSnapshot = null
            pendingSnapshotPreview = null
          }
        ) { Text("انصراف") }
      },
    )
  }

  if (pendingRestoreUri != null && pendingUriPreview != null) {
    val uri = pendingRestoreUri!!
    val preview = pendingUriPreview!!
    AlertDialog(
      onDismissRequest = {
        pendingRestoreUri = null
        pendingUriPreview = null
      },
      title = { Text("پیش‌نمایش فایل پشتیبان", fontWeight = FontWeight.Bold) },
      text = {
        Text(
          "فایل انتخاب‌شده معتبر است (ساختار نسخه ${PersianDigits.formatInt(preview.schemaVersion)}).\n" +
            "مجموع رکوردها: ${PersianDigits.formatInt(preview.totalRecords)} | تردد: ${PersianDigits.formatInt(preview.attendanceCount)} | حقوق: ${PersianDigits.formatInt(preview.salaryConfigsCount)} | تیم: ${PersianDigits.formatInt(preview.teamMembersCount)}\n\n" +
            "می‌خواهید ادغام امن انجام شود یا جایگزینی کامل (همراه با بکاپ ایمنی خودکار)؟",
        )
      },
      confirmButton = {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          OutlinedButton(
            onClick = {
              pendingRestoreUri = null
              pendingUriPreview = null
              scope.launch {
                runCatching { BackupManager.restoreFromUri(context, uri, mergeOnly = true) }
                  .onSuccess { summary ->
                    reloadSnapshots()
                    onShowMessage("${PersianDigits.formatInt(summary.totalRecordsRestored)} رکورد ادغام شد")
                  }
                  .onFailure { err -> onShowMessage(err.message ?: "خطا در ادغام فایل") }
              }
            }
          ) {
            Text("ادغام امن")
          }
          Button(
            onClick = {
              pendingRestoreUri = null
              pendingUriPreview = null
              scope.launch {
                runCatching { BackupManager.restoreFromUri(context, uri, mergeOnly = false) }
                  .onSuccess { summary ->
                    reloadSnapshots()
                    onShowMessage("${PersianDigits.formatInt(summary.totalRecordsRestored)} رکورد بازیابی شد (بکاپ ایمنی ذخیره شد)")
                  }
                  .onFailure { err -> onShowMessage(err.message ?: "خطا در بازیابی فایل") }
              }
            }
          ) {
            Text("جایگزینی")
          }
        }
      },
      dismissButton = {
        TextButton(
          onClick = {
            pendingRestoreUri = null
            pendingUriPreview = null
          }
        ) { Text("انصراف") }
      },
    )
  }

  SabttimeThemedCard(theme = theme, headerBandTitle = "پشتیبان‌گیری چندنسخه‌ای (PRO)") {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      Icon(Icons.Rounded.Backup, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "پشتیبان‌گیری و بازیابی منظم (چندنسخه‌ای)",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = "ذخیره نسخه پشتیبان کامل از تردد، مرخصی، حقوق، رویدادها و تنظیمات",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    if (!uiState.isProUnlocked) {
      OutlinedButton(
        onClick = onOpenProUpgrade,
        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_backup_pro_unlock"),
      ) {
        Icon(Icons.Rounded.Lock, contentDescription = null)
        Spacer(modifier = Modifier.padding(horizontal = 4.dp))
        Text("پشتیبان‌گیری چندنسخه‌ای (نیازمند نسخه PRO)")
      }
      return@SabttimeThemedCard
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      Button(
        onClick = {
          scope.launch {
            runCatching { BackupManager.createSnapshot(context) }
              .onSuccess { meta ->
                reloadSnapshots()
                onShowMessage("نسخه پشتیبان جدید (${PersianDigits.formatInt(meta.totalRecords)} رکورد) ایجاد شد")
              }
              .onFailure { onShowMessage("خطا در ایجاد نسخه پشتیبان") }
          }
        },
        modifier = Modifier.weight(1f).height(48.dp).testTag("settings_create_backup_button"),
      ) {
        Icon(Icons.Rounded.Backup, contentDescription = null)
        Spacer(modifier = Modifier.padding(horizontal = 4.dp))
        Text("ایجاد پشتیبان جدید")
      }
      OutlinedButton(
        onClick = { openJsonLauncher.launch(arrayOf("application/json", "*/*")) },
        modifier = Modifier.weight(1f).height(48.dp).testTag("settings_import_backup_button"),
      ) {
        Icon(Icons.Rounded.FolderOpen, contentDescription = null)
        Spacer(modifier = Modifier.padding(horizontal = 4.dp))
        Text("بازیابی از فایل")
      }
    }

    if (snapshots.isEmpty()) {
      Text(
        text = "هنوز نسخه پشتیبانی ذخیره نشده است.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    } else {
      HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
      Text(
        text = "نسخه‌های ذخیره شده (${PersianDigits.formatInt(snapshots.size)} نسخه):",
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
      )
      snapshots.take(6).forEach { snap ->
        Surface(
          shape = RoundedCornerShape((theme.cornerRadiusDp * 0.6f).dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
          border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(snap.jalaliLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
              Text(
                text = "${PersianDigits.formatInt(snap.totalRecords)} رکورد • ${PersianDigits.formatInt((snap.sizeBytes / 1024).toInt().coerceAtLeast(1))} کیلوبایت",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            IconButton(
              onClick = {
                scope.launch {
                  val preview = BackupManager.previewSnapshot(context, snap.fileName)
                  if (!preview.isValid) {
                    onShowMessage(preview.errorMessage)
                  } else {
                    pendingRestoreSnapshot = snap
                    pendingSnapshotPreview = preview
                  }
                }
              }
            ) {
              Icon(Icons.Rounded.Restore, contentDescription = "پیش‌نمایش و بازیابی این نسخه", tint = MaterialTheme.colorScheme.primary)
            }
            IconButton(
              onClick = {
                scope.launch {
                  runCatching { BackupManager.exportSnapshotToDownloads(context, snap.fileName) }
                    .onSuccess { path -> onShowMessage("ذخیره شد در: $path") }
                    .onFailure { onShowMessage("خطا در ذخیره نسخه در دانلودها") }
                }
              }
            ) {
              Icon(Icons.Rounded.Download, contentDescription = "خروجی در دانلودها", tint = MaterialTheme.colorScheme.secondary)
            }
            IconButton(
              onClick = {
                scope.launch {
                  BackupManager.deleteSnapshot(context, snap.fileName)
                  reloadSnapshots()
                }
              }
            ) {
              Icon(Icons.Rounded.Delete, contentDescription = "حذف نسخه", tint = MaterialTheme.colorScheme.error)
            }
          }
        }
      }
    }
  }
}

@Composable
fun MyketRatingCard(
  theme: SabttimeThemeSpec,
  onShowMessage: (String) -> Unit,
) {
  val context = LocalContext.current
  SabttimeThemedCard(theme = theme, headerBandTitle = "حمایت و امتیازدهی") {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      Icon(Icons.Rounded.StarRate, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
      Column(modifier = Modifier.weight(1f)) {
        Text("امتیازدهی به ثبتایم در مایکت", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(
          text = "با ثبت نظر و ۵ ستاره در مایکت از توسعه ابزارهای دقیق و بدون تبلیغات حمایت کنید.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
    OutlinedButton(
      onClick = {
        if (!MyketBillingManager.isMyketInstalled(context)) {
          onShowMessage("فروشگاه مایکت روی دستگاه نصب نیست.")
          return@OutlinedButton
        }
        val pkg = context.packageName
        val commentIntent =
          Intent(Intent.ACTION_VIEW, Uri.parse("myket://comment?id=$pkg")).apply {
            setPackage("ir.mservices.market")
          }
        val launched =
          runCatching { context.startActivity(commentIntent) }.isSuccess ||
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
      modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_rate_myket_button"),
    ) {
      Icon(Icons.Rounded.StarRate, contentDescription = null)
      Spacer(modifier = Modifier.padding(horizontal = 4.dp))
      Text("ثبت امتیاز در مایکت")
    }
  }
}
