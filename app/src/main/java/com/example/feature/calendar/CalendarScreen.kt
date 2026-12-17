package com.example.feature.calendar

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.alarm.AlarmTones
import com.example.core.calendar.JalaliCalendar
import com.example.core.calendar.PersianDigits
import com.example.core.designsystem.LocalSabttimeTheme
import com.example.core.edition.EditionConfig
import com.example.core.prayer.IranCities
import com.example.data.local.entity.AttendanceStatus
import com.example.data.local.entity.LeaveType
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CalendarScreen(
  isProUnlocked: Boolean,
  onLockedProFeature: (title: String, category: String) -> Unit,
  modifier: Modifier = Modifier,
  viewModel: CalendarPrayerViewModel = viewModel(),
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val previewStatus by viewModel.previewStatus.collectAsStateWithLifecycle()
  val theme = LocalSabttimeTheme.current
  val context = LocalContext.current

  var showAddEventDialog by remember { mutableStateOf(false) }
  var showCityPickerDialog by remember { mutableStateOf(false) }
  var showWakeupTimePicker by remember { mutableStateOf(false) }

  val notificationPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { _ -> }

  val azanAudioLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      uri?.let { viewModel.setCustomAzanAudio(it) }
    }

  val audioDocumentLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      uri?.let { viewModel.setCustomWakeupAudio(it) }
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

  if (showAddEventDialog) {
    AddEventDialog(
      dateLabel = uiState.selectedDate.formattedLong,
      onAdd = { title, note ->
        viewModel.addCalendarEvent(title, note, null, false)
        showAddEventDialog = false
      },
      onDismiss = { showAddEventDialog = false },
    )
  }

  if (showCityPickerDialog) {
    CityPickerDialog(
      selectedCityId = uiState.prayerSettings.cityId,
      onSelect = { cityId ->
        viewModel.updatePrayerSettings { it.copy(cityId = cityId) }
        showCityPickerDialog = false
      },
      onDismiss = { showCityPickerDialog = false },
    )
  }

  if (showWakeupTimePicker) {
    val state =
      rememberTimePickerState(
        initialHour = uiState.prayerSettings.wakeupHour,
        initialMinute = uiState.prayerSettings.wakeupMinute,
        is24Hour = true,
      )
    AlertDialog(
      onDismissRequest = { showWakeupTimePicker = false },
      title = { Text("تنظیم ساعت آلارم بیدارباش") },
      text = { TimePicker(state = state) },
      confirmButton = {
        Button(
          onClick = {
            viewModel.updatePrayerSettings {
              it.copy(wakeupHour = state.hour, wakeupMinute = state.minute)
            }
            showWakeupTimePicker = false
          }
        ) {
          Text("ثبت")
        }
      },
      dismissButton = { TextButton(onClick = { showWakeupTimePicker = false }) { Text("انصراف") } },
    )
  }

  Column(
    modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    PrimaryTabRow(
      selectedTabIndex = CalendarSubTab.entries.indexOf(uiState.selectedTab),
      containerColor = MaterialTheme.colorScheme.surface,
    ) {
      CalendarSubTab.entries.forEach { tab ->
        Tab(
          selected = uiState.selectedTab == tab,
          onClick = { viewModel.selectTab(tab) },
          modifier = Modifier.testTag("calendar_tab_${tab.name}"),
          text = { Text(tab.titleFa, maxLines = 1) },
        )
      }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
      LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 720.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        when (uiState.selectedTab) {
          CalendarSubTab.CALENDAR -> {
            // Month Header
            item {
              Card(
                shape = RoundedCornerShape(theme.cornerRadiusDp.dp),
                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  IconButton(onClick = { viewModel.shiftMonth(-1) }) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "ماه قبل")
                  }
                  Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                      text =
                        "${JalaliCalendar.monthName(uiState.displayMonth)} ${PersianDigits.formatInt(uiState.displayYear)}",
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = FontWeight.Bold,
                    )
                    Text(
                      text = uiState.gregorianHeaderRange,
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.primary,
                    )
                  }
                  Row {
                    IconButton(onClick = { viewModel.jumpToToday() }) {
                      Icon(Icons.Rounded.Today, contentDescription = "امروز")
                    }
                    IconButton(onClick = { viewModel.shiftMonth(1) }) {
                      Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "ماه بعد")
                    }
                  }
                }
              }
            }

            // 7-Column Jalali + Gregorian Grid
            item {
              Card(
                shape = RoundedCornerShape(theme.cornerRadiusDp.dp),
                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              ) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                  val headers = listOf("ش", "ی", "د", "س", "چ", "پ", "ج")
                  Row(modifier = Modifier.fillMaxWidth()) {
                    headers.forEachIndexed { idx, h ->
                      Text(
                        text = h,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color =
                          if (idx == 6) MaterialTheme.colorScheme.error
                          else MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                  }
                  Spacer(modifier = Modifier.height(8.dp))

                  val totalCells = uiState.leadingEmptySlots + uiState.dayCells.size
                  val rowsCount = (totalCells + 6) / 7
                  for (r in 0 until rowsCount) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                      for (c in 0 until 7) {
                        val slot = r * 7 + c
                        val cellIndex = slot - uiState.leadingEmptySlots
                        if (cellIndex < 0 || cellIndex >= uiState.dayCells.size) {
                          Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                        } else {
                          val cell = uiState.dayCells[cellIndex]
                          val isSelected = cell.jalaliDate.dateKey == uiState.selectedDate.dateKey
                          DayCellBox(
                            cell = cell,
                            isSelected = isSelected,
                            onClick = { viewModel.selectDate(cell.jalaliDate) },
                            modifier = Modifier.weight(1f),
                          )
                        }
                      }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                  }

                  Spacer(modifier = Modifier.height(8.dp))
                  FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    LegendDot("تعطیل", MaterialTheme.colorScheme.error)
                    LegendDot("کارکرد", MaterialTheme.colorScheme.primary)
                    LegendDot("مرخصی", MaterialTheme.colorScheme.tertiary)
                    LegendDot("رویداد", MaterialTheme.colorScheme.secondary)
                  }
                }
              }
            }

            // Selected Day Details Card
            item {
              val (gy, gm, gd) =
                JalaliCalendar.jalaliToGregorian(
                  uiState.selectedDate.year,
                  uiState.selectedDate.month,
                  uiState.selectedDate.day,
                )
              Card(
                shape = RoundedCornerShape(theme.cornerRadiusDp.dp),
                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              ) {
                Column(
                  modifier = Modifier.fillMaxWidth().padding(16.dp),
                  verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Column {
                      Text(
                        text = uiState.selectedDate.formattedLong,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                      )
                      Text(
                        text =
                          "میلادی: ${PersianDigits.formatInt(gd)} ${JalaliCalendar.gregorianMonthNameFa(gm)} ${PersianDigits.formatInt(gy)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                    Button(
                      onClick = { showAddEventDialog = true },
                      modifier = Modifier.height(48.dp).testTag("calendar_add_event"),
                    ) {
                      Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(modifier = Modifier.width(4.dp))
                      Text("یادآور")
                    }
                  }

                  // Occasions & Holidays
                  if (uiState.selectedOccasions.isNotEmpty()) {
                    uiState.selectedOccasions.forEach { occ ->
                      Surface(
                        color =
                          if (occ.isOfficialHoliday) MaterialTheme.colorScheme.errorContainer
                          else MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                      ) {
                        Text(
                          text =
                            "${occ.title} (${occ.sourceLabel})" +
                              if (occ.isOfficialHoliday) " • تعطیل رسمی" else "",
                          style = MaterialTheme.typography.bodySmall,
                          color =
                            if (occ.isOfficialHoliday) MaterialTheme.colorScheme.onErrorContainer
                            else MaterialTheme.colorScheme.onSecondaryContainer,
                          modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                      }
                    }
                  }

                  // Day Status from Attendance & Leave
                  val att = uiState.selectedAttendance
                  val statusText =
                    att?.status?.let {
                      runCatching { AttendanceStatus.valueOf(it).titleFa }.getOrNull()
                    } ?: "تردد ثبت‌نشده"
                  Text(
                    text = "وضعیت کارکرد: $statusText",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                  )

                  uiState.selectedLeaves.forEach { lv ->
                    val lt = runCatching { LeaveType.valueOf(lv.leaveType).titleFa }.getOrDefault("مرخصی")
                    Text(
                      text = "مرخصی ثبت‌شده: $lt" + if (lv.reason.isNotBlank()) " (${lv.reason})" else "",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.tertiary,
                    )
                  }

                  if (uiState.selectedEvents.isNotEmpty()) {
                    Text("رویدادها و یادآورهای شخصی:", style = MaterialTheme.typography.labelLarge)
                    uiState.selectedEvents.forEach { ev ->
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                      ) {
                        Column(modifier = Modifier.weight(1f)) {
                          Text(ev.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                          if (ev.note.isNotBlank()) {
                            Text(ev.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                          }
                        }
                        IconButton(onClick = { viewModel.deleteCalendarEvent(ev.id) }) {
                          Icon(Icons.Rounded.Delete, contentDescription = "حذف رویداد", tint = MaterialTheme.colorScheme.error)
                        }
                      }
                    }
                  }
                }
              }
            }
          }

          CalendarSubTab.PRAYER_ALARMS -> {
            val ps = uiState.prayerSettings
            val pt = uiState.selectedPrayerTimes

            // City & Calculated Times
            item {
              Card(
                shape = RoundedCornerShape(theme.cornerRadiusDp.dp),
                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              ) {
                Column(
                  modifier = Modifier.fillMaxWidth().padding(16.dp),
                  verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Column {
                      Text("اوقات شرعی به افق ${pt.cityNameFa}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                      Text(uiState.selectedDate.formattedLong, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    OutlinedButton(
                      onClick = { showCityPickerDialog = true },
                      modifier = Modifier.height(48.dp).testTag("pick_city_btn"),
                    ) {
                      Icon(Icons.Rounded.LocationCity, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(modifier = Modifier.width(6.dp))
                      Text("تغییر شهر")
                    }
                  }

                  PrayerTimeRow("اذان صبح", pt.formatTime(pt.fajrMinutes))
                  PrayerTimeRow("طلوع آفتاب", pt.formatTime(pt.sunriseMinutes))
                  PrayerTimeRow("اذان ظهر", pt.formatTime(pt.dhuhrMinutes))
                  PrayerTimeRow("اذان مغرب", pt.formatTime(pt.maghribMinutes))
                  PrayerTimeRow("عشا", pt.formatTime(pt.ishaMinutes))
                  PrayerTimeRow("نیمه‌شب شرعی", pt.formatTime(pt.midnightMinutes))
                }
              }
            }

            // Manual Offsets
            item {
              Card(
                shape = RoundedCornerShape(theme.cornerRadiusDp.dp),
                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              ) {
                Column(
                  modifier = Modifier.fillMaxWidth().padding(16.dp),
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Text("تنظیم دستی اوقات (دقیقه)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                  OffsetSliderRow("اختلاف اذان صبح", ps.fajrOffsetMin) { v ->
                    viewModel.updatePrayerSettings { it.copy(fajrOffsetMin = v) }
                  }
                  OffsetSliderRow("اختلاف طلوع", ps.sunriseOffsetMin) { v ->
                    viewModel.updatePrayerSettings { it.copy(sunriseOffsetMin = v) }
                  }
                  OffsetSliderRow("اختلاف اذان ظهر", ps.dhuhrOffsetMin) { v ->
                    viewModel.updatePrayerSettings { it.copy(dhuhrOffsetMin = v) }
                  }
                  OffsetSliderRow("اختلاف اذان مغرب", ps.maghribOffsetMin) { v ->
                    viewModel.updatePrayerSettings { it.copy(maghribOffsetMin = v) }
                  }
                }
              }
            }

            // Azan Notification & Sound Settings
            item {
              Card(
                shape = RoundedCornerShape(theme.cornerRadiusDp.dp),
                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              ) {
                Column(
                  modifier = Modifier.fillMaxWidth().padding(16.dp),
                  verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("اعلان و اذان‌گو", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                  }

                  SwitchRow("اعلان و اذان صبح", ps.notifyFajr) { checked ->
                    ensureNotificationPermission {
                      viewModel.updatePrayerSettings { it.copy(notifyFajr = checked) }
                    }
                  }
                  SwitchRow("اعلان و اذان ظهر", ps.notifyDhuhr) { checked ->
                    ensureNotificationPermission {
                      viewModel.updatePrayerSettings { it.copy(notifyDhuhr = checked) }
                    }
                  }
                  SwitchRow("اعلان و اذان مغرب", ps.notifyMaghrib) { checked ->
                    ensureNotificationPermission {
                      viewModel.updatePrayerSettings { it.copy(notifyMaghrib = checked) }
                    }
                  }

                  Text("انتخاب نوای اذان (رایگان):", style = MaterialTheme.typography.labelLarge)
                  FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    AlarmTones.builtIn.forEach { tone ->
                      FilterChip(
                        selected = ps.customAzanUri.isBlank() && ps.azanSoundId == tone.id,
                        onClick = {
                          viewModel.updatePrayerSettings {
                            it.copy(azanSoundId = tone.id, customAzanUri = "", customAzanName = "")
                          }
                        },
                        label = { Text(tone.titleFa) },
                      )
                    }
                  }

                  Button(
                    onClick = {
                      if (!isProUnlocked) {
                        onLockedProFeature("انتخاب صدای اذان‌گو از حافظه دستگاه", "قابلیت PRO اوقات شرعی")
                      } else {
                        azanAudioLauncher.launch(arrayOf("audio/*"))
                      }
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pick_custom_azan_audio"),
                  ) {
                    Icon(
                      imageVector = if (isProUnlocked) Icons.Rounded.AudioFile else Icons.Rounded.Lock,
                      contentDescription = null,
                      modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("انتخاب صدای اذان‌گو از حافظه (PRO)")
                  }

                  if (ps.customAzanUri.isNotBlank()) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Text(
                        text = "اذان‌گوی انتخابی: ${ps.customAzanName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                      )
                      TextButton(onClick = { viewModel.clearCustomAzanAudio() }) { Text("حذف") }
                    }
                  }

                  Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                      onClick = { viewModel.previewTone(ps.azanSoundId, ps.customAzanUri) },
                      modifier = Modifier.height(48.dp),
                    ) {
                      Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(modifier = Modifier.width(4.dp))
                      Text("پخش آزمایشی")
                    }
                    OutlinedButton(
                      onClick = { viewModel.stopTonePreview() },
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

            // Wake-up Alarm Card (Free built-in tones + PRO device audio picker)
            item {
              Card(
                shape = RoundedCornerShape(theme.cornerRadiusDp.dp),
                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              ) {
                Column(
                  modifier = Modifier.fillMaxWidth().padding(16.dp),
                  verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Alarm, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Text("آلارم بیدارباش", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                  }

                  SwitchRow(
                    "فعال‌سازی آلارم روزانه (${PersianDigits.formatTimeOfDay(ps.wakeupHour * 60 + ps.wakeupMinute)})",
                    ps.wakeupEnabled,
                  ) { checked ->
                    ensureNotificationPermission {
                      viewModel.updatePrayerSettings { it.copy(wakeupEnabled = checked) }
                    }
                  }

                  OutlinedButton(
                    onClick = { showWakeupTimePicker = true },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                  ) {
                    Text("تغییر ساعت بیدارباش (${PersianDigits.formatTimeOfDay(ps.wakeupHour * 60 + ps.wakeupMinute)})")
                  }

                  Text("صداهای داخلی (رایگان):", style = MaterialTheme.typography.labelLarge)
                  FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    AlarmTones.builtIn.forEach { tone ->
                      FilterChip(
                        selected = ps.customWakeupAudioUri.isBlank() && ps.wakeupToneId == tone.id,
                        onClick = {
                          viewModel.updatePrayerSettings {
                            it.copy(wakeupToneId = tone.id, customWakeupAudioUri = "", customWakeupAudioName = "")
                          }
                        },
                        label = { Text(tone.titleFa) },
                      )
                    }
                  }

                  // Custom Audio from Device Storage (PRO)
                  Button(
                    onClick = {
                      if (!isProUnlocked) {
                        onLockedProFeature("انتخاب آهنگ بیدارباش از حافظه دستگاه", "قابلیت PRO اوقات شرعی")
                      } else {
                        audioDocumentLauncher.launch(arrayOf("audio/*"))
                      }
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pick_custom_wakeup_audio"),
                  ) {
                    Icon(
                      imageVector = if (isProUnlocked) Icons.Rounded.AudioFile else Icons.Rounded.Lock,
                      contentDescription = null,
                      modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("انتخاب آهنگ از حافظه دستگاه (PRO)")
                  }

                  if (ps.customWakeupAudioUri.isNotBlank()) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Text(
                        text = "آهنگ انتخابی: ${ps.customWakeupAudioName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                      )
                      TextButton(onClick = { viewModel.clearCustomWakeupAudio() }) { Text("حذف") }
                    }
                  }

                  OutlinedButton(
                    onClick = { viewModel.previewTone(ps.wakeupToneId, ps.customWakeupAudioUri) },
                    modifier = Modifier.height(48.dp),
                  ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("آزمایش صدای بیدارباش")
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun DayCellBox(
  cell: CalendarDayCell,
  isSelected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val bg =
    when {
      isSelected -> MaterialTheme.colorScheme.primaryContainer
      cell.isToday -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
      else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
    }
  val border =
    if (isSelected) BorderStroke(1.6.dp, MaterialTheme.colorScheme.primary)
    else BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))

  Box(
    modifier =
      modifier
        .aspectRatio(0.92f)
        .clip(RoundedCornerShape(10.dp))
        .background(bg)
        .border(border, RoundedCornerShape(10.dp))
        .clickable(onClick = onClick)
        .padding(4.dp),
  ) {
    Text(
      text = PersianDigits.formatInt(cell.gregorianDay),
      style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.align(Alignment.TopStart),
    )

    Text(
      text = PersianDigits.formatInt(cell.jalaliDate.day),
      style = MaterialTheme.typography.labelLarge,
      fontWeight = if (cell.isToday || isSelected) FontWeight.Bold else FontWeight.Medium,
      color =
        if (cell.isHoliday) MaterialTheme.colorScheme.error
        else MaterialTheme.colorScheme.onSurface,
      modifier = Modifier.align(Alignment.Center),
    )

    Row(
      modifier = Modifier.align(Alignment.BottomCenter),
      horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      if (cell.hasAttendance) SmallDot(MaterialTheme.colorScheme.primary)
      if (cell.hasLeave) SmallDot(MaterialTheme.colorScheme.tertiary)
      if (cell.hasEvents) SmallDot(MaterialTheme.colorScheme.secondary)
    }
  }
}

@Composable
private fun SmallDot(color: Color) {
  Box(modifier = Modifier.size(5.dp).clip(CircleShape).background(color))
}

@Composable
private fun LegendDot(label: String, color: Color) {
  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
    Text(label, style = MaterialTheme.typography.labelSmall)
  }
}

@Composable
private fun PrayerTimeRow(label: String, timeText: String) {
  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
    Text(label, style = MaterialTheme.typography.bodyMedium)
    Text(timeText, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
  }
}

@Composable
private fun OffsetSliderRow(label: String, value: Int, onChange: (Int) -> Unit) {
  Column {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
      Text(label, style = MaterialTheme.typography.bodySmall)
      Text("${PersianDigits.formatInt(value)} دقیقه", style = MaterialTheme.typography.labelMedium)
    }
    Slider(
      value = value.toFloat(),
      onValueChange = { onChange(it.roundToInt()) },
      valueRange = -30f..30f,
    )
  }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
    Switch(checked = checked, onCheckedChange = onCheckedChange)
  }
}

@Composable
private fun AddEventDialog(
  dateLabel: String,
  onAdd: (String, String) -> Unit,
  onDismiss: () -> Unit,
) {
  var title by remember { mutableStateOf("") }
  var note by remember { mutableStateOf("") }
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("رویداد جدید ($dateLabel)") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان رویداد / یادآور") })
        OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("توضیحات") })
      }
    },
    confirmButton = { Button(onClick = { onAdd(title, note) }) { Text("ثبت") } },
    dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } },
  )
}

@Composable
private fun CityPickerDialog(
  selectedCityId: String,
  onSelect: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  var query by remember { mutableStateOf("") }
  val filtered = remember(query) { IranCities.all.filter { it.nameFa.contains(query.trim()) } }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("انتخاب شهر") },
    text = {
      Column(modifier = Modifier.height(340.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
          value = query,
          onValueChange = { query = it },
          label = { Text("جستجوی شهر...") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          items(filtered, key = { it.id }) { city ->
            Surface(
              onClick = { onSelect(city.id) },
              color =
                if (city.id == selectedCityId) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = city.nameFa,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                style = MaterialTheme.typography.bodyMedium,
              )
            }
          }
        }
      }
    },
    confirmButton = { TextButton(onClick = onDismiss) { Text("بستن") } },
  )
}
