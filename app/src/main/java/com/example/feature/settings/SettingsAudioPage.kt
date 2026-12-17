package com.example.feature.settings

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.alarm.AlarmTones
import com.example.core.audio.MusicTracks
import com.example.core.calendar.PersianDigits
import com.example.core.designsystem.SabttimeThemeSpec
import com.example.feature.calendar.CalendarPrayerViewModel
import com.example.ui.SabttimeUiState
import com.example.ui.components.SabttimeThemedCard

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsAudioSubPageContent(
  uiState: SabttimeUiState,
  theme: SabttimeThemeSpec,
  onToggleMusicMute: () -> Unit,
  onSelectMusicTrack: (String) -> Unit,
  onPickCustomMusic: (Uri) -> Unit,
  onClearCustomMusic: () -> Unit,
  onToggleClickSound: (Boolean) -> Unit,
  onPickCustomClick: (Uri) -> Unit,
  onClearCustomClick: () -> Unit,
  onTestClickSound: () -> Unit,
  onLockedProFeature: (String, String) -> Unit,
  prayerViewModel: CalendarPrayerViewModel = viewModel(),
) {
  val prayerState by prayerViewModel.uiState.collectAsStateWithLifecycle()
  val previewStatus by prayerViewModel.previewStatus.collectAsStateWithLifecycle()
  val ps = prayerState.prayerSettings
  val context = LocalContext.current
  var showWakeupTimePicker by remember { mutableStateOf(false) }

  val notificationPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { _ -> }

  val musicPicker =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      uri?.let(onPickCustomMusic)
    }
  val clickPicker =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      uri?.let(onPickCustomClick)
    }
  val azanPicker =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      uri?.let { prayerViewModel.setCustomAzanAudio(it) }
    }
  val wakeupPicker =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      uri?.let { prayerViewModel.setCustomWakeupAudio(it) }
    }

  val ensureNotificationPermission: (() -> Unit) -> Unit = { action ->
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      val granted =
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
          PackageManager.PERMISSION_GRANTED
      if (!granted) {
        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
      }
    }
    action()
  }

  if (showWakeupTimePicker) {
    val pickerState =
      rememberTimePickerState(
        initialHour = ps.wakeupHour,
        initialMinute = ps.wakeupMinute,
        is24Hour = true,
      )
    AlertDialog(
      onDismissRequest = { showWakeupTimePicker = false },
      title = { Text("ساعت آلارم بیدارباش") },
      text = { TimePicker(state = pickerState) },
      confirmButton = {
        Button(
          onClick = {
            prayerViewModel.updatePrayerSettings {
              it.copy(wakeupHour = pickerState.hour, wakeupMinute = pickerState.minute)
            }
            showWakeupTimePicker = false
          }
        ) {
          Text("ثبت")
        }
      },
      dismissButton = {
        TextButton(onClick = { showWakeupTimePicker = false }) { Text("انصراف") }
      },
    )
  }

  Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
    // 1. Background Music
    SabttimeThemedCard(theme = theme, headerBandTitle = "۱. موسیقی پس‌زمینه") {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          modifier = Modifier.weight(1f),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(
            imageVector =
              if (uiState.isMusicMuted) Icons.AutoMirrored.Rounded.VolumeOff
              else Icons.AutoMirrored.Rounded.VolumeUp,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
          )
          Column {
            Text("پخش موسیقی لایت پس‌زمینه", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(
              text = uiState.musicStatusTextFa,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        Switch(
          checked = !uiState.isMusicMuted,
          onCheckedChange = { onToggleMusicMute() },
          modifier = Modifier.testTag("settings_music_switch"),
        )
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        if (!uiState.isProUnlocked) {
          Icon(
            imageVector = Icons.Rounded.Lock,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(16.dp),
          )
        }
        Text(
          text =
            if (uiState.isProUnlocked) "انتخاب آهنگ داخلی (PRO):"
            else "تغییر آهنگ پس‌زمینه (مخصوص نسخه PRO — در نسخه رایگان فقط آهنگ پیش‌فرض فعال است):",
          style = MaterialTheme.typography.labelLarge,
          color =
            if (uiState.isProUnlocked) MaterialTheme.colorScheme.onSurface
            else MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        MusicTracks.builtIn.forEach { track ->
          FilterChip(
            selected = uiState.customMusicUri.isBlank() && uiState.selectedMusicTrackId == track.id,
            onClick = {
              if (uiState.isProUnlocked) {
                onSelectMusicTrack(track.id)
              } else {
                onLockedProFeature("تغییر آهنگ پس‌زمینه (${track.titleFa})", "تنظیمات صوتی حرفه‌ای")
              }
            },
            leadingIcon = {
              Icon(
                imageVector = if (uiState.isProUnlocked) Icons.Rounded.MusicNote else Icons.Rounded.Lock,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
            },
            label = { Text(track.titleFa) },
            modifier = Modifier.testTag("music_track_${track.id}"),
          )
        }
      }

      ProAudioPickerRow(
        buttonLabel = "انتخاب موزیک دلخواه از حافظه گوشی (PRO)",
        selectedFileName = uiState.customMusicName,
        isProUnlocked = uiState.isProUnlocked,
        testTag = "pick_custom_music_audio",
        onPick = {
          if (uiState.isProUnlocked) musicPicker.launch(arrayOf("audio/*"))
          else onLockedProFeature("انتخاب موزیک پس‌زمینه از حافظه دستگاه", "تنظیمات صوتی حرفه‌ای")
        },
        onClear = onClearCustomMusic,
      )
    }

    // 2. UI Click Sound (PRO Only)
    SabttimeThemedCard(theme = theme, headerBandTitle = "۲. صدای کلیک و لمس دکمه‌ها (PRO)") {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          modifier = Modifier.weight(1f),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(
            imageVector = if (uiState.isProUnlocked) Icons.Rounded.TouchApp else Icons.Rounded.Lock,
            contentDescription = null,
            tint =
              if (uiState.isProUnlocked) MaterialTheme.colorScheme.primary
              else MaterialTheme.colorScheme.secondary,
          )
          Column {
            Text("افکت صوتی لمس و کلیک (PRO)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(
              text =
                if (uiState.isProUnlocked) "پخش صدای نرم هنگام جابه‌جایی در منوها و دکمه‌های اصلی"
                else "فعال‌سازی و انتخاب صدای کلیک اختصاصی از امکانات نسخه حرفه‌ای است",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        Switch(
          checked = uiState.isProUnlocked && uiState.clickSoundEnabled,
          onCheckedChange = { checked ->
            if (uiState.isProUnlocked) {
              onToggleClickSound(checked)
            } else {
              onLockedProFeature("صدای کلیک و لمس دکمه‌ها", "تنظیمات صوتی حرفه‌ای")
            }
          },
          modifier = Modifier.testTag("settings_click_sound_switch"),
        )
      }

      if (uiState.isProUnlocked) {
        OutlinedButton(
          onClick = onTestClickSound,
          modifier = Modifier.height(48.dp).testTag("test_click_sound_btn"),
        ) {
          Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("تست صدای کلیک")
        }
      }

      ProAudioPickerRow(
        buttonLabel = "انتخاب صدای کلیک از حافظه گوشی (PRO)",
        selectedFileName = uiState.customClickName,
        isProUnlocked = uiState.isProUnlocked,
        testTag = "pick_custom_click_audio",
        onPick = {
          if (uiState.isProUnlocked) clickPicker.launch(arrayOf("audio/*"))
          else onLockedProFeature("انتخاب صدای کلیک از حافظه دستگاه", "تنظیمات صوتی حرفه‌ای")
        },
        onClear = onClearCustomClick,
      )
    }

    // 3. Azan & Azan Voice
    SabttimeThemedCard(theme = theme, headerBandTitle = "۳. اعلان اذان و صدای اذان‌گو") {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text("اعلان اوقات شرعی و نوای اذان‌گو", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
      }
      AudioSwitchLine("اعلان و اذان صبح", ps.notifyFajr) { checked ->
        ensureNotificationPermission { prayerViewModel.updatePrayerSettings { it.copy(notifyFajr = checked) } }
      }
      AudioSwitchLine("اعلان و اذان ظهر", ps.notifyDhuhr) { checked ->
        ensureNotificationPermission { prayerViewModel.updatePrayerSettings { it.copy(notifyDhuhr = checked) } }
      }
      AudioSwitchLine("اعلان و اذان مغرب", ps.notifyMaghrib) { checked ->
        ensureNotificationPermission { prayerViewModel.updatePrayerSettings { it.copy(notifyMaghrib = checked) } }
      }

      Text("نوای داخلی اذان (رایگان):", style = MaterialTheme.typography.labelLarge)
      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        AlarmTones.builtIn.forEach { tone ->
          FilterChip(
            selected = ps.customAzanUri.isBlank() && ps.azanSoundId == tone.id,
            onClick = {
              prayerViewModel.updatePrayerSettings {
                it.copy(azanSoundId = tone.id, customAzanUri = "", customAzanName = "")
              }
            },
            label = { Text(tone.titleFa) },
          )
        }
      }

      ProAudioPickerRow(
        buttonLabel = "انتخاب صدای اذان‌گو از حافظه گوشی (PRO)",
        selectedFileName = ps.customAzanName,
        isProUnlocked = uiState.isProUnlocked,
        testTag = "settings_pick_custom_azan_audio",
        onPick = {
          if (uiState.isProUnlocked) azanPicker.launch(arrayOf("audio/*"))
          else onLockedProFeature("انتخاب صدای اذان‌گو از حافظه دستگاه", "تنظیمات صوتی حرفه‌ای")
        },
        onClear = { prayerViewModel.clearCustomAzanAudio() },
      )

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
          onClick = { prayerViewModel.previewTone(ps.azanSoundId, ps.customAzanUri) },
          modifier = Modifier.height(48.dp),
        ) {
          Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("پخش آزمایشی")
        }
        OutlinedButton(
          onClick = { prayerViewModel.stopTonePreview() },
          modifier = Modifier.height(48.dp),
        ) {
          Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("توقف")
        }
      }
      if (previewStatus.statusMessageFa.isNotBlank()) {
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = previewStatus.statusMessageFa,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
          )
        }
      }
    }

    // 4. Wake-up Alarm
    SabttimeThemedCard(theme = theme, headerBandTitle = "۴. آلارم بیدارباش") {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Rounded.Alarm, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
        Text("زنگ هشدار و بیدارباش روزانه", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
      }
      AudioSwitchLine(
        "فعال‌سازی آلارم روزانه (${PersianDigits.formatTimeOfDay(ps.wakeupHour * 60 + ps.wakeupMinute)})",
        ps.wakeupEnabled,
      ) { checked ->
        ensureNotificationPermission { prayerViewModel.updatePrayerSettings { it.copy(wakeupEnabled = checked) } }
      }
      OutlinedButton(
        onClick = { showWakeupTimePicker = true },
        modifier = Modifier.fillMaxWidth().height(48.dp),
      ) {
        Text("تغییر ساعت بیدارباش (${PersianDigits.formatTimeOfDay(ps.wakeupHour * 60 + ps.wakeupMinute)})")
      }

      Text("زنگ‌های داخلی (رایگان):", style = MaterialTheme.typography.labelLarge)
      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        AlarmTones.builtIn.forEach { tone ->
          FilterChip(
            selected = ps.customWakeupAudioUri.isBlank() && ps.wakeupToneId == tone.id,
            onClick = {
              prayerViewModel.updatePrayerSettings {
                it.copy(wakeupToneId = tone.id, customWakeupAudioUri = "", customWakeupAudioName = "")
              }
            },
            label = { Text(tone.titleFa) },
          )
        }
      }

      ProAudioPickerRow(
        buttonLabel = "انتخاب آلارم بیدارباش از حافظه گوشی (PRO)",
        selectedFileName = ps.customWakeupAudioName,
        isProUnlocked = uiState.isProUnlocked,
        testTag = "settings_pick_custom_wakeup_audio",
        onPick = {
          if (uiState.isProUnlocked) wakeupPicker.launch(arrayOf("audio/*"))
          else onLockedProFeature("انتخاب آلارم بیدارباش از حافظه دستگاه", "تنظیمات صوتی حرفه‌ای")
        },
        onClear = { prayerViewModel.clearCustomWakeupAudio() },
      )

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
          onClick = { prayerViewModel.previewTone(ps.wakeupToneId, ps.customWakeupAudioUri) },
          modifier = Modifier.height(48.dp),
        ) {
          Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("پخش آزمایشی آلارم")
        }
        OutlinedButton(
          onClick = { prayerViewModel.stopTonePreview() },
          modifier = Modifier.height(48.dp),
        ) {
          Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("توقف")
        }
      }
      if (previewStatus.statusMessageFa.isNotBlank()) {
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = previewStatus.statusMessageFa,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun ProAudioPickerRow(
  buttonLabel: String,
  selectedFileName: String,
  isProUnlocked: Boolean,
  testTag: String,
  onPick: () -> Unit,
  onClear: () -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Button(
      onClick = onPick,
      modifier = Modifier.fillMaxWidth().height(48.dp).testTag(testTag),
    ) {
      Icon(
        imageVector = if (isProUnlocked) Icons.Rounded.AudioFile else Icons.Rounded.Lock,
        contentDescription = null,
        modifier = Modifier.size(16.dp),
      )
      Spacer(modifier = Modifier.width(6.dp))
      Text(buttonLabel)
    }
    if (selectedFileName.isNotBlank()) {
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "فایل انتخابی: $selectedFileName",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f),
          )
          TextButton(onClick = onClear) { Text("حذف") }
        }
      }
    }
  }
}

@Composable
private fun AudioSwitchLine(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
    Switch(checked = checked, onCheckedChange = onCheckedChange)
  }
}
