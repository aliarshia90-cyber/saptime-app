package com.example.feature.worklog

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Schedule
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
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.attendance.AttendanceCalculator
import com.example.core.calendar.JalaliCalendar
import com.example.core.calendar.PersianDigits
import com.example.core.designsystem.LocalSabttimeTheme
import com.example.data.local.entity.AttendanceStatus
import com.example.data.local.entity.LeaveType
import com.example.data.local.entity.WorkShiftEntity

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun WorklogScreen(
  modifier: Modifier = Modifier,
  viewModel: WorklogViewModel = viewModel(),
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val theme = LocalSabttimeTheme.current

  var activeTimePickerField by remember { mutableStateOf<AttendanceTimeField?>(null) }
  var editingShift by remember { mutableStateOf<WorkShiftEntity?>(null) }
  var showAddShiftDialog by remember { mutableStateOf(false) }
  var showAddLeaveDialog by remember { mutableStateOf(false) }

  activeTimePickerField?.let { field ->
    val currentVal =
      when (field) {
        AttendanceTimeField.CHECK_IN -> uiState.selectedRecord?.checkInMinute
        AttendanceTimeField.BREAK_START -> uiState.selectedRecord?.breakStartMinute
        AttendanceTimeField.BREAK_END -> uiState.selectedRecord?.breakEndMinute
        AttendanceTimeField.CHECK_OUT -> uiState.selectedRecord?.checkOutMinute
      } ?: (8 * 60)

    TimeInputDialog(
      title = field.titleFa,
      initialMinuteOfDay = currentVal,
      onConfirm = { newMin ->
        viewModel.updateTimeField(field, newMin, isManual = true)
        activeTimePickerField = null
      },
      onClear = {
        viewModel.updateTimeField(field, null, isManual = true)
        activeTimePickerField = null
      },
      onDismiss = { activeTimePickerField = null },
    )
  }

  if (showAddShiftDialog || editingShift != null) {
    ShiftEditorDialog(
      initial = editingShift,
      onSave = { id, name, start, end, brk, grace, overnight ->
        viewModel.saveShift(id, name, start, end, brk, grace, overnight)
        showAddShiftDialog = false
        editingShift = null
      },
      onDismiss = {
        showAddShiftDialog = false
        editingShift = null
      },
    )
  }

  if (showAddLeaveDialog) {
    AddLeaveDialog(
      selectedDateFormatted = uiState.selectedDate.formattedLong,
      onSave = { type, hours, days, startMin, endMin, reason ->
        viewModel.addLeave(
          date = uiState.selectedDate,
          type = type,
          hoursCount = hours,
          daysCount = days,
          startMinute = startMin,
          endMinute = endMin,
          reason = reason,
        )
        showAddLeaveDialog = false
      },
      onDismiss = { showAddLeaveDialog = false },
    )
  }

  Column(
    modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    PrimaryScrollableTabRow(
      selectedTabIndex = WorklogTab.entries.indexOf(uiState.selectedTab),
      containerColor = MaterialTheme.colorScheme.surface,
      edgePadding = 12.dp,
    ) {
      WorklogTab.entries.forEach { tab ->
        Tab(
          selected = uiState.selectedTab == tab,
          onClick = { viewModel.selectTab(tab) },
          modifier = Modifier.testTag("worklog_tab_${tab.name}"),
          text = { Text(text = tab.titleFa, maxLines = 1) },
        )
      }
    }

    Box(
      modifier = Modifier.fillMaxSize(),
      contentAlignment = Alignment.TopCenter,
    ) {
      LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 720.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        // Date Navigation Header across tabs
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
              IconButton(
                onClick = { viewModel.shiftSelectedDate(-1) },
                modifier = Modifier.testTag("worklog_prev_day"),
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                  contentDescription = "روز قبل",
                )
              }

              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                  text = uiState.selectedDate.formattedLong,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = uiState.selectedDate.formattedNumeric,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.primary,
                )
              }

              Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                  onClick = { viewModel.jumpToToday() },
                  modifier = Modifier.testTag("worklog_today_btn"),
                ) {
                  Icon(imageVector = Icons.Rounded.Today, contentDescription = "امروز")
                }
                IconButton(
                  onClick = { viewModel.shiftSelectedDate(1) },
                  modifier = Modifier.testTag("worklog_next_day"),
                ) {
                  Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = "روز بعد",
                  )
                }
              }
            }
          }
        }

        when (uiState.selectedTab) {
          WorklogTab.ATTENDANCE -> {
            item {
              AttendanceEditorCard(
                uiState = uiState,
                cornerRadiusDp = theme.cornerRadiusDp,
                onStampNow = { viewModel.stampCurrentTime(it) },
                onPickTime = { activeTimePickerField = it },
                onSaveMeta = { shiftId, status, note ->
                  viewModel.updateAttendanceMeta(shiftId, status, note)
                },
                onDeleteRecord = { viewModel.deleteAttendanceRecord(uiState.selectedDate.dateKey) },
              )
            }
            item {
              DailyMetricsSummaryCard(
                uiState = uiState,
                cornerRadiusDp = theme.cornerRadiusDp,
              )
            }
          }

          WorklogTab.HISTORY -> {
            item {
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                ReportPeriodFilter.entries.forEach { filter ->
                  FilterChip(
                    selected = uiState.periodFilter == filter,
                    onClick = { viewModel.selectPeriodFilter(filter) },
                    label = { Text("گزارش ${filter.titleFa}") },
                  )
                }
              }
            }
            item {
              PeriodSummaryCard(
                title = "خلاصه کارکرد ${uiState.periodFilter.titleFa}",
                summary = uiState.periodSummary,
                cornerRadiusDp = theme.cornerRadiusDp,
              )
            }
            if (uiState.filteredRecords.isEmpty()) {
              item {
                EmptyDataCard(
                  message = "هنوز رکورد کارکردی برای این بازه ثبت نشده است.",
                  cornerRadiusDp = theme.cornerRadiusDp,
                )
              }
            } else {
              items(uiState.filteredRecords, key = { it.dateKey }) { record ->
                val shift = uiState.shifts.firstOrNull { it.id == record.shiftId }
                val metrics = AttendanceCalculator.calculateDailyMetrics(record, shift)
                val status =
                  runCatching { AttendanceStatus.valueOf(record.status) }
                    .getOrDefault(AttendanceStatus.PRESENT)
                val parsedDate = JalaliCalendar.parseDateKey(record.dateKey)
                val jDate =
                  parsedDate?.let { JalaliCalendar.fromJalali(it.first, it.second, it.third) }

                Card(
                  onClick = { viewModel.selectDateKey(record.dateKey) },
                  shape = RoundedCornerShape(theme.cornerRadiusDp.dp),
                  border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                  colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                  Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Text(
                        text = jDate?.formattedLong ?: record.dateKey,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                      )
                      Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(50),
                      ) {
                        Text(
                          text =
                            status.titleFa + if (record.isManualOverride) " • دستی" else "",
                          style = MaterialTheme.typography.labelSmall,
                          modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                      }
                    }
                    Text(
                      text =
                        "ورود: ${record.checkInMinute?.let { PersianDigits.formatTimeOfDay(it) } ?: "—"} | " +
                          "خروج: ${record.checkOutMinute?.let { PersianDigits.formatTimeOfDay(it) } ?: "—"} | " +
                          "کارکرد خالص: ${PersianDigits.formatMinutesAsHoursMinutes(metrics.netWorkedMinutes)}",
                      style = MaterialTheme.typography.bodySmall,
                    )
                    Text(
                      text =
                        "تأخیر: ${PersianDigits.formatInt(metrics.lateMinutes)} د | " +
                          "تعجیل: ${PersianDigits.formatInt(metrics.earlyDepartureMinutes)} د | " +
                          "اضافه‌کاری: ${PersianDigits.formatMinutesAsHoursMinutes(metrics.overtimeMinutes)}",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (record.note.isNotBlank()) {
                      Text(
                        text = "توضیح: ${record.note}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                      )
                    }
                  }
                }
              }
            }
          }

          WorklogTab.SHIFTS -> {
            item {
              Button(
                onClick = { showAddShiftDialog = true },
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("add_shift_btn"),
                shape = RoundedCornerShape((theme.cornerRadiusDp * 0.7f).dp),
              ) {
                Icon(imageVector = Icons.Rounded.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("تعریف شیفت کاری جدید")
              }
            }
            items(uiState.shifts, key = { it.id }) { shift ->
              Card(
                shape = RoundedCornerShape(theme.cornerRadiusDp.dp),
                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              ) {
                Column(
                  modifier = Modifier.fillMaxWidth().padding(14.dp),
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text(
                      text = shift.name,
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.Bold,
                    )
                    if (shift.isDefault) {
                      Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(50),
                      ) {
                        Text(
                          text = "پیش‌فرض",
                          style = MaterialTheme.typography.labelSmall,
                          modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                      }
                    }
                  }
                  Text(
                    text =
                      "شروع: ${PersianDigits.formatTimeOfDay(shift.startMinuteOfDay)} • " +
                        "پایان: ${PersianDigits.formatTimeOfDay(shift.endMinuteOfDay)} • " +
                        "استراحت مجاز: ${PersianDigits.formatInt(shift.breakAllowedMinutes)} دقیقه • " +
                        "تلورانس تأخیر: ${PersianDigits.formatInt(shift.graceLateMinutes)} دقیقه",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    if (!shift.isDefault) {
                      OutlinedButton(
                        onClick = { viewModel.setDefaultShift(shift.id) },
                        modifier = Modifier.height(48.dp),
                      ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("انتخاب پیش‌فرض")
                      }
                    }
                    OutlinedButton(
                      onClick = { editingShift = shift },
                      modifier = Modifier.height(48.dp),
                    ) {
                      Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(modifier = Modifier.width(6.dp))
                      Text("ویرایش")
                    }
                    if (uiState.shifts.size > 1) {
                      IconButton(onClick = { viewModel.deleteShift(shift.id) }) {
                        Icon(
                          imageVector = Icons.Rounded.Delete,
                          contentDescription = "حذف شیفت",
                          tint = MaterialTheme.colorScheme.error,
                        )
                      }
                    }
                  }
                }
              }
            }
          }

          WorklogTab.LEAVES -> {
            item {
              Button(
                onClick = { showAddLeaveDialog = true },
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("add_leave_btn"),
                shape = RoundedCornerShape((theme.cornerRadiusDp * 0.7f).dp),
              ) {
                Icon(imageVector = Icons.Rounded.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("ثبت مرخصی برای ${uiState.selectedDate.formattedNumeric}")
              }
            }
            item {
              val ls = uiState.allTimeLeaveSummary
              Card(
                shape = RoundedCornerShape(theme.cornerRadiusDp.dp),
                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              ) {
                Column(
                  modifier = Modifier.fillMaxWidth().padding(14.dp),
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Text(
                    text = "مجموع سوابق مرخصی",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text =
                      "استحقاقی روزانه: ${PersianDigits.convert(String.format("%.1f", ls.dailyEntitledDays))} روز • " +
                        "مرخصی ساعتی: ${PersianDigits.convert(String.format("%.1f", ls.hourlyLeaveHours))} ساعت",
                    style = MaterialTheme.typography.bodySmall,
                  )
                  Text(
                    text =
                      "استعلاجی: ${PersianDigits.convert(String.format("%.1f", ls.sickLeaveDays))} روز • " +
                        "بدون حقوق: ${PersianDigits.convert(String.format("%.1f", ls.unpaidLeaveDays))} روز • " +
                        "مجموع معادل روز: ${PersianDigits.convert(String.format("%.2f", ls.leaveDaysCount))}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
            if (uiState.allLeaves.isEmpty()) {
              item {
                EmptyDataCard(
                  message = "هیچ مرخصی‌ای ثبت نشده است.",
                  cornerRadiusDp = theme.cornerRadiusDp,
                )
              }
            } else {
              items(uiState.allLeaves, key = { it.id }) { leave ->
                val type =
                  runCatching { LeaveType.valueOf(leave.leaveType) }
                    .getOrDefault(LeaveType.DAILY_ENTITLED)
                Card(
                  shape = RoundedCornerShape(theme.cornerRadiusDp.dp),
                  border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                  colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                      Text(
                        text = "${type.titleFa} — ${PersianDigits.convert(leave.dateKey)}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                      )
                      Text(
                        text =
                          if (type.isHourly) {
                            "${PersianDigits.convert(leave.hoursCount.toString())} ساعت" +
                              if (leave.startMinute != null && leave.endMinute != null) {
                                " (${PersianDigits.formatTimeOfDay(leave.startMinute)} تا ${PersianDigits.formatTimeOfDay(leave.endMinute)})"
                              } else ""
                          } else {
                            "${PersianDigits.convert(leave.daysCount.toString())} روز"
                          },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                      )
                      if (leave.reason.isNotBlank()) {
                        Text(
                          text = "توضیح: ${leave.reason}",
                          style = MaterialTheme.typography.labelSmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                      }
                    }
                    IconButton(onClick = { viewModel.deleteLeave(leave.id) }) {
                      Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = "حذف مرخصی",
                        tint = MaterialTheme.colorScheme.error,
                      )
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
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AttendanceEditorCard(
  uiState: WorklogUiState,
  cornerRadiusDp: Int,
  onStampNow: (AttendanceTimeField) -> Unit,
  onPickTime: (AttendanceTimeField) -> Unit,
  onSaveMeta: (Long, AttendanceStatus, String) -> Unit,
  onDeleteRecord: () -> Unit,
) {
  val record = uiState.selectedRecord
  val defaultShiftId = uiState.shifts.firstOrNull { it.isDefault }?.id ?: 1L
  var selectedShiftId by remember(record?.dateKey, record?.shiftId, defaultShiftId) {
    mutableStateOf(record?.shiftId ?: defaultShiftId)
  }
  var selectedStatus by remember(record?.dateKey, record?.status) {
    mutableStateOf(
      record?.status?.let { runCatching { AttendanceStatus.valueOf(it) }.getOrNull() }
        ?: AttendanceStatus.PRESENT
    )
  }
  var noteText by remember(record?.dateKey, record?.note) {
    mutableStateOf(record?.note ?: "")
  }

  LaunchedEffect(record?.shiftId, record?.status, record?.note) {
    if (record != null) {
      selectedShiftId = record.shiftId
      selectedStatus =
        runCatching { AttendanceStatus.valueOf(record.status) }
          .getOrDefault(AttendanceStatus.PRESENT)
      noteText = record.note
    }
  }

  Card(
    shape = RoundedCornerShape(cornerRadiusDp.dp),
    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = "ثبت تردد و استراحت",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
      )

      // Shift chips
      if (uiState.shifts.isNotEmpty()) {
        Text(text = "شیفت کاری:", style = MaterialTheme.typography.labelLarge)
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          uiState.shifts.forEach { shift ->
            FilterChip(
              selected = selectedShiftId == shift.id,
              onClick = {
                selectedShiftId = shift.id
                onSaveMeta(shift.id, selectedStatus, noteText)
              },
              label = { Text(shift.name) },
            )
          }
        }
      }

      // Status chips
      Text(text = "وضعیت روز:", style = MaterialTheme.typography.labelLarge)
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        AttendanceStatus.entries.forEach { status ->
          FilterChip(
            selected = selectedStatus == status,
            onClick = {
              selectedStatus = status
              onSaveMeta(selectedShiftId, status, noteText)
            },
            label = { Text(status.titleFa) },
          )
        }
      }

      // 4 Time stamps: Check-in, Break Start, Break End, Check-out
      val fields =
        listOf(
          AttendanceTimeField.CHECK_IN to record?.checkInMinute,
          AttendanceTimeField.BREAK_START to record?.breakStartMinute,
          AttendanceTimeField.BREAK_END to record?.breakEndMinute,
          AttendanceTimeField.CHECK_OUT to record?.checkOutMinute,
        )

      fields.forEach { (field, minuteVal) ->
        Surface(
          shape = RoundedCornerShape((cornerRadiusDp * 0.6f).dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column {
              Text(
                text = field.titleFa,
                style = MaterialTheme.typography.labelLarge,
              )
              Text(
                text =
                  minuteVal?.let { PersianDigits.formatTimeOfDay(it) } ?: "ثبت‌نشده",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
              )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              OutlinedButton(
                onClick = { onPickTime(field) },
                modifier = Modifier.height(48.dp).testTag("pick_${field.name}"),
              ) {
                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("دستی")
              }
              Button(
                onClick = { onStampNow(field) },
                modifier = Modifier.height(48.dp).testTag("now_${field.name}"),
              ) {
                Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("اکنون")
              }
            }
          }
        }
      }

      OutlinedTextField(
        value = noteText,
        onValueChange = { noteText = it },
        label = { Text("توضیحات روزانه") },
        modifier = Modifier.fillMaxWidth(),
        maxLines = 3,
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Button(
          onClick = { onSaveMeta(selectedShiftId, selectedStatus, noteText) },
          modifier = Modifier.weight(1f).height(48.dp).testTag("save_attendance_meta"),
        ) {
          Text("ذخیره اصلاحات")
        }
        if (record != null) {
          OutlinedButton(
            onClick = onDeleteRecord,
            modifier = Modifier.height(48.dp).testTag("delete_attendance_record"),
          ) {
            Text("پاک کردن روز")
          }
        }
      }
    }
  }
}

@Composable
private fun DailyMetricsSummaryCard(uiState: WorklogUiState, cornerRadiusDp: Int) {
  val m = uiState.selectedDayMetrics
  Card(
    shape = RoundedCornerShape(cornerRadiusDp.dp),
    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Text(
        text = "محاسبه دقیق روز انتخاب‌شده",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
      )
      if (m == null) {
        Text(
          text = "برای این تاریخ هنوز ورود یا وضعیت ثبت نشده است.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      } else {
        MetricLine("کارکرد خالص", "${PersianDigits.formatMinutesAsHoursMinutes(m.netWorkedMinutes)} ساعت")
        MetricLine("مدت استراحت", "${PersianDigits.formatInt(m.breakMinutes)} دقیقه")
        MetricLine("تأخیر در ورود", "${PersianDigits.formatInt(m.lateMinutes)} دقیقه")
        MetricLine("تعجیل در خروج", "${PersianDigits.formatInt(m.earlyDepartureMinutes)} دقیقه")
        MetricLine("اضافه‌کاری محاسبه‌شده", "${PersianDigits.formatMinutesAsHoursMinutes(m.overtimeMinutes)} ساعت")
      }
    }
  }
}

@Composable
private fun PeriodSummaryCard(
  title: String,
  summary: com.example.core.attendance.PeriodAttendanceSummary,
  cornerRadiusDp: Int,
) {
  Card(
    shape = RoundedCornerShape(cornerRadiusDp.dp),
    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Text(text = title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
      MetricLine("مجموع کارکرد", "${PersianDigits.formatMinutesAsHoursMinutes(summary.totalWorkedMinutes)} ساعت")
      MetricLine("ساعات عادی", "${PersianDigits.formatMinutesAsHoursMinutes(summary.totalRegularMinutes)} ساعت")
      MetricLine("مجموع اضافه‌کاری", "${PersianDigits.formatMinutesAsHoursMinutes(summary.totalOvertimeMinutes)} ساعت")
      MetricLine("مجموع تأخیر", "${PersianDigits.formatInt(summary.totalLateMinutes)} دقیقه")
      MetricLine("مجموع تعجیل", "${PersianDigits.formatInt(summary.totalEarlyMinutes)} دقیقه")
      MetricLine(
        "روزها",
        "حضور: ${PersianDigits.formatInt(summary.presentDays)} | غیبت: ${PersianDigits.formatInt(summary.absentDays)} | تعطیل: ${PersianDigits.formatInt(summary.holidayDays)}",
      )
      MetricLine(
        "مرخصی دوره",
        "${PersianDigits.convert(String.format("%.2f", summary.leaveDaysCount))} روز",
      )
    }
  }
}

@Composable
private fun MetricLine(label: String, value: String) {
  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
    Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text(value, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
  }
}

@Composable
private fun EmptyDataCard(message: String, cornerRadiusDp: Int) {
  Card(
    shape = RoundedCornerShape(cornerRadiusDp.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
  ) {
    Box(modifier = Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
      Text(message, style = MaterialTheme.typography.bodyMedium)
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeInputDialog(
  title: String,
  initialMinuteOfDay: Int,
  onConfirm: (Int) -> Unit,
  onClear: () -> Unit,
  onDismiss: () -> Unit,
) {
  val state =
    rememberTimePickerState(
      initialHour = (initialMinuteOfDay / 60).coerceIn(0, 23),
      initialMinute = (initialMinuteOfDay % 60).coerceIn(0, 59),
      is24Hour = true,
    )

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(title, fontWeight = FontWeight.Bold) },
    text = { TimePicker(state = state) },
    confirmButton = {
      Button(onClick = { onConfirm(state.hour * 60 + state.minute) }) { Text("ثبت ساعت") }
    },
    dismissButton = {
      Row {
        TextButton(onClick = onClear) { Text("حذف ساعت") }
        TextButton(onClick = onDismiss) { Text("انصراف") }
      }
    },
  )
}

@Composable
private fun ShiftEditorDialog(
  initial: WorkShiftEntity?,
  onSave: (Long, String, Int, Int, Int, Int, Boolean) -> Unit,
  onDismiss: () -> Unit,
) {
  var name by remember { mutableStateOf(initial?.name ?: "") }
  var startHour by remember { mutableStateOf(((initial?.startMinuteOfDay ?: 480) / 60).toString()) }
  var startMin by remember { mutableStateOf(((initial?.startMinuteOfDay ?: 480) % 60).toString()) }
  var endHour by remember { mutableStateOf(((initial?.endMinuteOfDay ?: 980) / 60).toString()) }
  var endMin by remember { mutableStateOf(((initial?.endMinuteOfDay ?: 980) % 60).toString()) }
  var breakAllowed by remember { mutableStateOf((initial?.breakAllowedMinutes ?: 30).toString()) }
  var graceLate by remember { mutableStateOf((initial?.graceLateMinutes ?: 10).toString()) }
  var overnight by remember { mutableStateOf(initial?.isOvernight ?: false) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (initial == null) "تعریف شیفت جدید" else "ویرایش شیفت") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("نام شیفت") })
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = startHour,
            onValueChange = { startHour = it.filter(Char::isDigit).take(2) },
            label = { Text("ساعت شروع") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f),
          )
          OutlinedTextField(
            value = startMin,
            onValueChange = { startMin = it.filter(Char::isDigit).take(2) },
            label = { Text("دقیقه") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f),
          )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = endHour,
            onValueChange = { endHour = it.filter(Char::isDigit).take(2) },
            label = { Text("ساعت پایان") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f),
          )
          OutlinedTextField(
            value = endMin,
            onValueChange = { endMin = it.filter(Char::isDigit).take(2) },
            label = { Text("دقیقه") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f),
          )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = breakAllowed,
            onValueChange = { breakAllowed = it.filter(Char::isDigit) },
            label = { Text("استراحت (د)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f),
          )
          OutlinedTextField(
            value = graceLate,
            onValueChange = { graceLate = it.filter(Char::isDigit) },
            label = { Text("تلورانس تأخیر (د)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f),
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text("شیفت شبانه (عبور از نیمه‌شب)")
          Switch(checked = overnight, onCheckedChange = { overnight = it })
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val sh = (startHour.toIntOrNull() ?: 8).coerceIn(0, 23)
          val sm = (startMin.toIntOrNull() ?: 0).coerceIn(0, 59)
          val eh = (endHour.toIntOrNull() ?: 16).coerceIn(0, 23)
          val em = (endMin.toIntOrNull() ?: 20).coerceIn(0, 59)
          onSave(
            initial?.id ?: 0L,
            name,
            sh * 60 + sm,
            eh * 60 + em,
            breakAllowed.toIntOrNull() ?: 30,
            graceLate.toIntOrNull() ?: 10,
            overnight,
          )
        }
      ) {
        Text("ذخیره")
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } },
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddLeaveDialog(
  selectedDateFormatted: String,
  onSave: (LeaveType, Double, Double, Int?, Int?, String) -> Unit,
  onDismiss: () -> Unit,
) {
  var selectedType by remember { mutableStateOf(LeaveType.DAILY_ENTITLED) }
  var amountText by remember { mutableStateOf("1") }
  var startHour by remember { mutableIntStateOf(10) }
  var endHour by remember { mutableIntStateOf(12) }
  var reason by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("ثبت مرخصی ($selectedDateFormatted)") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          LeaveType.entries.forEach { t ->
            FilterChip(
              selected = selectedType == t,
              onClick = {
                selectedType = t
                amountText = if (t.isHourly) "2" else "1"
              },
              label = { Text(t.titleFa) },
            )
          }
        }

        if (selectedType.isHourly) {
          OutlinedTextField(
            value = amountText,
            onValueChange = { amountText = it },
            label = { Text("مدت مرخصی (ساعت)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          )
        } else {
          OutlinedTextField(
            value = amountText,
            onValueChange = { amountText = it },
            label = { Text("تعداد روز") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          )
        }

        OutlinedTextField(
          value = reason,
          onValueChange = { reason = it },
          label = { Text("توضیحات / علت") },
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val v = amountText.toDoubleOrNull()?.coerceAtLeast(0.5) ?: 1.0
          val hours = if (selectedType.isHourly) v else v * 8.0
          val days = if (selectedType.isHourly) v / 8.0 else v
          onSave(
            selectedType,
            hours,
            days,
            if (selectedType.isHourly) startHour * 60 else null,
            if (selectedType.isHourly) endHour * 60 else null,
            reason,
          )
        }
      ) {
        Text("ثبت مرخصی")
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } },
  )
}
