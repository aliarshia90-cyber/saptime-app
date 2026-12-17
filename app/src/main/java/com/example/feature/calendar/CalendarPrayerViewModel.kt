package com.example.feature.calendar

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.alarm.AlarmAudioPreviewPlayer
import com.example.core.alarm.SabttimeAlarmScheduler
import com.example.core.calendar.CalendarOccasion
import com.example.core.calendar.IranHolidays
import com.example.core.calendar.JalaliCalendar
import com.example.core.calendar.JalaliDate
import com.example.core.edition.EditionConfig
import com.example.core.prayer.PrayerTimes
import com.example.core.prayer.PrayerTimesCalculator
import com.example.data.local.SabttimeDatabase
import com.example.data.local.entity.AttendanceRecordEntity
import com.example.data.local.entity.CalendarEventEntity
import com.example.data.local.entity.LeaveRecordEntity
import com.example.data.local.entity.PrayerSettingsEntity
import com.example.data.repository.SabttimeOfflineRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class CalendarSubTab(val titleFa: String) {
  CALENDAR("تقویم ماهانه"),
  PRAYER_ALARMS("اوقات شرعی و آلارم"),
}

data class CalendarDayCell(
  val jalaliDate: JalaliDate,
  val gregorianDay: Int,
  val gregorianMonth: Int,
  val isToday: Boolean,
  val isHoliday: Boolean,
  val hasAttendance: Boolean,
  val hasLeave: Boolean,
  val hasEvents: Boolean,
)

data class CalendarUiState(
  val selectedTab: CalendarSubTab = CalendarSubTab.CALENDAR,
  val displayYear: Int = JalaliCalendar.today().year,
  val displayMonth: Int = JalaliCalendar.today().month,
  val selectedDate: JalaliDate = JalaliCalendar.today(),
  val gregorianHeaderRange: String = "",
  val leadingEmptySlots: Int = 0,
  val dayCells: List<CalendarDayCell> = emptyList(),
  val selectedOccasions: List<CalendarOccasion> = emptyList(),
  val selectedAttendance: AttendanceRecordEntity? = null,
  val selectedLeaves: List<LeaveRecordEntity> = emptyList(),
  val selectedEvents: List<CalendarEventEntity> = emptyList(),
  val prayerSettings: PrayerSettingsEntity = PrayerSettingsEntity(),
  val selectedPrayerTimes: PrayerTimes =
    PrayerTimesCalculator.calculate(JalaliCalendar.today(), PrayerSettingsEntity()),
)

@OptIn(ExperimentalCoroutinesApi::class)
class CalendarPrayerViewModel(application: Application) : AndroidViewModel(application) {
  private val appContext = application.applicationContext
  private val repository = SabttimeOfflineRepository(SabttimeDatabase.getInstance(application))

  private val today = JalaliCalendar.today()
  private val selectedTabFlow = MutableStateFlow(CalendarSubTab.CALENDAR)
  private val displayYearMonthFlow = MutableStateFlow(today.year to today.month)
  private val selectedDateFlow = MutableStateFlow(today)

  init {
    viewModelScope.launch { repository.ensureInitialDefaults() }
  }

  val uiState: StateFlow<CalendarUiState> =
    displayYearMonthFlow
      .flatMapLatest { (year, month) ->
        combine(
          selectedTabFlow,
          selectedDateFlow,
          repository.observeMonthAttendance(year, month),
          repository.observeMonthLeaves(year, month),
          repository.observeMonthEvents(year, month),
          repository.prayerSettings,
        ) { args ->
          val tab = args[0] as CalendarSubTab
          val selDate = args[1] as JalaliDate
          @Suppress("UNCHECKED_CAST")
          val attendance = args[2] as List<AttendanceRecordEntity>
          @Suppress("UNCHECKED_CAST")
          val leaves = args[3] as List<LeaveRecordEntity>
          @Suppress("UNCHECKED_CAST")
          val events = args[4] as List<CalendarEventEntity>
          val prayerSettings = (args[5] as PrayerSettingsEntity?) ?: PrayerSettingsEntity()

          val attendanceMap = attendance.associateBy { it.dateKey }
          val leavesByDate = leaves.groupBy { it.dateKey }
          val eventsByDate = events.groupBy { it.dateKey }

          val daysCount = JalaliCalendar.monthLength(year, month)
          val firstDay = JalaliCalendar.fromJalali(year, month, 1)
          val leadingEmpty = JalaliCalendar.dayOfWeekColumnIndex(firstDay.calendarDayOfWeek)
          val nowTodayKey = JalaliCalendar.today().dateKey

          val firstGreg = JalaliCalendar.jalaliToGregorian(year, month, 1)
          val lastGreg = JalaliCalendar.jalaliToGregorian(year, month, daysCount)
          val gregRange =
            if (firstGreg.second == lastGreg.second) {
              "${JalaliCalendar.gregorianMonthNameFa(firstGreg.second)} ${firstGreg.first}"
            } else {
              "${JalaliCalendar.gregorianMonthNameFa(firstGreg.second)} – ${JalaliCalendar.gregorianMonthNameFa(lastGreg.second)} ${lastGreg.first}"
            }

          val cells =
            (1..daysCount).map { d ->
              val jDate = JalaliCalendar.fromJalali(year, month, d)
              val (_, gm, gd) = JalaliCalendar.jalaliToGregorian(year, month, d)
              CalendarDayCell(
                jalaliDate = jDate,
                gregorianDay = gd,
                gregorianMonth = gm,
                isToday = jDate.dateKey == nowTodayKey,
                isHoliday = IranHolidays.isHoliday(jDate),
                hasAttendance = attendanceMap.containsKey(jDate.dateKey),
                hasLeave = leavesByDate.containsKey(jDate.dateKey),
                hasEvents = eventsByDate.containsKey(jDate.dateKey),
              )
            }

          val selectedDateKey = selDate.dateKey
          val prayerTimes = PrayerTimesCalculator.calculate(selDate, prayerSettings)

          CalendarUiState(
            selectedTab = tab,
            displayYear = year,
            displayMonth = month,
            selectedDate = selDate,
            gregorianHeaderRange = gregRange,
            leadingEmptySlots = leadingEmpty,
            dayCells = cells,
            selectedOccasions = IranHolidays.getOccasions(selDate),
            selectedAttendance = attendanceMap[selectedDateKey],
            selectedLeaves = leavesByDate[selectedDateKey].orEmpty(),
            selectedEvents = eventsByDate[selectedDateKey].orEmpty(),
            prayerSettings = prayerSettings,
            selectedPrayerTimes = prayerTimes,
          )
        }
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = CalendarUiState(),
      )

  fun selectTab(tab: CalendarSubTab) {
    selectedTabFlow.value = tab
  }

  fun shiftMonth(delta: Int) {
    val (y, m) = displayYearMonthFlow.value
    val next = if (delta < 0) JalaliCalendar.prevMonth(y, m) else JalaliCalendar.nextMonth(y, m)
    displayYearMonthFlow.value = next
    selectedDateFlow.value = JalaliCalendar.fromJalali(next.first, next.second, 1)
  }

  fun jumpToToday() {
    val t = JalaliCalendar.today()
    displayYearMonthFlow.value = t.year to t.month
    selectedDateFlow.value = t
  }

  fun selectDate(date: JalaliDate) {
    selectedDateFlow.value = date
  }

  fun addCalendarEvent(title: String, note: String, timeMinute: Int?, hasReminder: Boolean) {
    if (title.isBlank()) return
    val d = uiState.value.selectedDate
    viewModelScope.launch {
      repository.addCalendarEvent(
        CalendarEventEntity(
          dateKey = d.dateKey,
          jalaliYear = d.year,
          jalaliMonth = d.month,
          jalaliDay = d.day,
          title = title.trim(),
          note = note.trim(),
          timeMinute = timeMinute,
          hasReminder = hasReminder,
        )
      )
    }
  }

  fun deleteCalendarEvent(id: Long) {
    viewModelScope.launch { repository.deleteCalendarEvent(id) }
  }

  fun updatePrayerSettings(transform: (PrayerSettingsEntity) -> PrayerSettingsEntity) {
    val updated = transform(uiState.value.prayerSettings)
    viewModelScope.launch {
      repository.savePrayerSettings(updated)
      SabttimeAlarmScheduler.syncAllAlarms(appContext, updated)
    }
  }

  fun setCustomAzanAudio(uri: Uri) {
    if (!EditionConfig.isProUnlocked) return
    runCatching {
      appContext.contentResolver.takePersistableUriPermission(
        uri,
        Intent.FLAG_GRANT_READ_URI_PERMISSION,
      )
    }
    val displayName = resolveFileName(uri) ?: "اذان‌گوی انتخابی دستگاه"
    updatePrayerSettings {
      it.copy(customAzanUri = uri.toString(), customAzanName = displayName)
    }
  }

  fun clearCustomAzanAudio() {
    updatePrayerSettings { it.copy(customAzanUri = "", customAzanName = "") }
  }

  fun setCustomWakeupAudio(uri: Uri) {
    if (!EditionConfig.isProUnlocked) return
    runCatching {
      appContext.contentResolver.takePersistableUriPermission(
        uri,
        Intent.FLAG_GRANT_READ_URI_PERMISSION,
      )
    }
    val displayName = resolveFileName(uri) ?: "آهنگ انتخابی دستگاه"
    updatePrayerSettings {
      it.copy(customWakeupAudioUri = uri.toString(), customWakeupAudioName = displayName)
    }
  }

  fun clearCustomWakeupAudio() {
    updatePrayerSettings { it.copy(customWakeupAudioUri = "", customWakeupAudioName = "") }
  }

  val previewStatus: StateFlow<com.example.core.alarm.AlarmPreviewStatus> =
    AlarmAudioPreviewPlayer.previewStatus

  fun previewTone(toneId: String, customUri: String = "") {
    AlarmAudioPreviewPlayer.playOneShot(appContext, toneId, customUri)
  }

  fun stopTonePreview() {
    AlarmAudioPreviewPlayer.stop()
  }

  private fun resolveFileName(uri: Uri): String? {
    return runCatching {
        appContext.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
          val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
          if (idx >= 0 && cursor.moveToFirst()) cursor.getString(idx) else null
        }
      }
      .getOrNull()
  }
}
