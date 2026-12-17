package com.example.feature.supervisor

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BeachAccess
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.calendar.PersianDigits
import com.example.core.designsystem.SabttimeThemeSpec
import com.example.core.payroll.PayrollCalculator
import com.example.core.preferences.SupervisorCardLayout
import com.example.core.preferences.SupervisorChartLayout
import com.example.data.local.entity.MemberRecordStatus
import com.example.data.local.entity.TeamMemberEntity
import com.example.ui.components.SabttimeThemedCard

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MemberEditorDialog(
  initialMember: TeamMemberEntity?,
  onSave: (TeamMemberEntity) -> Unit,
  onDismiss: () -> Unit,
) {
  var fullName by remember(initialMember) { mutableStateOf(initialMember?.fullName ?: "") }
  var degree by remember(initialMember) { mutableStateOf(initialMember?.degree ?: "") }
  var roleTitle by remember(initialMember) { mutableStateOf(initialMember?.roleTitle ?: "") }
  var ageText by remember(initialMember) { mutableStateOf((initialMember?.age ?: 28).toString()) }
  var checkInMin by remember(initialMember) { mutableIntStateOf(initialMember?.defaultCheckInMinute ?: 8 * 60) }
  var checkOutMin by remember(initialMember) { mutableIntStateOf(initialMember?.defaultCheckOutMinute ?: 16 * 60) }

  var baseSalary by remember(initialMember) { mutableStateOf(initialMember?.baseSalaryRial ?: "120000000") }
  var housing by remember(initialMember) { mutableStateOf(initialMember?.housingAllowanceRial ?: "9000000") }
  var food by remember(initialMember) { mutableStateOf(initialMember?.foodAllowanceRial ?: "14000000") }
  var child by remember(initialMember) { mutableStateOf(initialMember?.childAllowanceRial ?: "0") }
  var marital by remember(initialMember) { mutableStateOf(initialMember?.maritalAllowanceRial ?: "0") }
  var overtimeRate by remember(initialMember) { mutableStateOf(initialMember?.overtimeHourlyRateRial ?: "700000") }
  var bonus by remember(initialMember) { mutableStateOf(initialMember?.bonusRial ?: "0") }
  var otherBenefits by remember(initialMember) { mutableStateOf(initialMember?.otherBenefitsRial ?: "0") }

  var pickStartTime by remember { mutableStateOf(false) }
  var pickEndTime by remember { mutableStateOf(false) }

  if (pickStartTime || pickEndTime) {
    val initialMin = if (pickStartTime) checkInMin else checkOutMin
    val state = rememberTimePickerState(initialHour = initialMin / 60, initialMinute = initialMin % 60, is24Hour = true)
    AlertDialog(
      onDismissRequest = {
        pickStartTime = false
        pickEndTime = false
      },
      title = { Text(if (pickStartTime) "ساعت ورود پیش‌فرض" else "ساعت خروج پیش‌فرض") },
      text = { TimePicker(state = state) },
      confirmButton = {
        Button(
          onClick = {
            val mins = state.hour * 60 + state.minute
            if (pickStartTime) checkInMin = mins else checkOutMin = mins
            pickStartTime = false
            pickEndTime = false
          }
        ) { Text("ثبت") }
      },
      dismissButton = {
        TextButton(onClick = { pickStartTime = false; pickEndTime = false }) { Text("انصراف") }
      },
    )
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(
        text = if (initialMember == null) "افزودن عضو جدید به تیم" else "ویرایش مشخصات عضو",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
      )
    },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedTextField(
          value = fullName,
          onValueChange = { fullName = it },
          label = { Text("نام و نام خانوادگی *") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("member_dialog_fullname"),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = roleTitle,
            onValueChange = { roleTitle = it },
            label = { Text("سمت") },
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
          OutlinedTextField(
            value = degree,
            onValueChange = { degree = it },
            label = { Text("مدرک تحصیلی") },
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
          OutlinedTextField(
            value = ageText,
            onValueChange = { v -> ageText = v.filter { it.isDigit() }.take(2) },
            label = { Text("سن") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(0.6f),
          )
          OutlinedButton(
            onClick = { pickStartTime = true },
            modifier = Modifier.weight(1f).height(48.dp),
          ) {
            Text("ورود: ${PersianDigits.formatTimeOfDay(checkInMin)}", maxLines = 1)
          }
          OutlinedButton(
            onClick = { pickEndTime = true },
            modifier = Modifier.weight(1f).height(48.dp),
          ) {
            Text("خروج: ${PersianDigits.formatTimeOfDay(checkOutMin)}", maxLines = 1)
          }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
        Text("حقوق پایه و مزایای ماهانه (ریال)", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)

        NumericField(baseSalary, { baseSalary = it }, "حقوق پایه ماهانه")
        NumericField(housing, { housing = it }, "حق مسکن")
        NumericField(food, { food = it }, "بن خواربار")
        NumericField(child, { child = it }, "حق اولاد")
        NumericField(marital, { marital = it }, "حق تأهل")
        NumericField(overtimeRate, { overtimeRate = it }, "نرخ اضافه‌کاری ساعتی")
        NumericField(bonus, { bonus = it }, "پاداش ثابت")
        NumericField(otherBenefits, { otherBenefits = it }, "سایر مزایا")
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (fullName.isBlank()) return@Button
          val entity =
            (initialMember ?: TeamMemberEntity(fullName = fullName.trim())).copy(
              fullName = fullName.trim(),
              degree = degree.trim(),
              roleTitle = roleTitle.trim(),
              age = ageText.toIntOrNull()?.coerceIn(15, 99) ?: 28,
              defaultCheckInMinute = checkInMin,
              defaultCheckOutMinute = checkOutMin,
              baseSalaryRial = baseSalary.ifBlank { "0" },
              housingAllowanceRial = housing.ifBlank { "0" },
              foodAllowanceRial = food.ifBlank { "0" },
              childAllowanceRial = child.ifBlank { "0" },
              maritalAllowanceRial = marital.ifBlank { "0" },
              overtimeHourlyRateRial = overtimeRate.ifBlank { "0" },
              bonusRial = bonus.ifBlank { "0" },
              otherBenefitsRial = otherBenefits.ifBlank { "0" },
            )
          onSave(entity)
        },
        modifier = Modifier.testTag("member_dialog_save"),
      ) {
        Text("ذخیره عضو")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("انصراف") }
    },
  )
}

@Composable
private fun NumericField(value: String, onValueChange: (String) -> Unit, label: String) {
  OutlinedTextField(
    value = value,
    onValueChange = { raw -> onValueChange(raw.filter { it.isDigit() }) },
    label = { Text(label) },
    supportingText = { Text(PayrollCalculator.formatRial(PayrollCalculator.parseDecimal(value))) },
    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
    singleLine = true,
    modifier = Modifier.fillMaxWidth(),
  )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MemberExpandableCard(
  stats: MemberComputedStats,
  theme: SabttimeThemeSpec,
  cardLayout: SupervisorCardLayout,
  chartLayout: SupervisorChartLayout,
  chartsEnabled: Boolean,
  isExpanded: Boolean,
  onToggleExpand: () -> Unit,
  onEditFullProfile: () -> Unit,
  onDeleteMember: () -> Unit,
  onQuickSaveInline: (TeamMemberEntity) -> Unit,
  onLogDailyAttendance: (
    checkInMinute: Int?,
    checkOutMinute: Int?,
    status: MemberRecordStatus,
    leaveHours: Double,
    leaveDays: Double,
    bonusRial: String,
    note: String,
  ) -> Unit,
  onDeleteRecord: (Long) -> Unit,
) {
  val m = stats.member
  var inlineRole by remember(m.id, m.roleTitle) { mutableStateOf(m.roleTitle) }
  var inlineSalary by remember(m.id, m.baseSalaryRial) { mutableStateOf(m.baseSalaryRial) }
  var inlineBonus by remember(m.id, m.bonusRial) { mutableStateOf(m.bonusRial) }
  var todayInMin by remember(m.id, stats.todayRecord) {
    mutableIntStateOf(stats.todayRecord?.checkInMinute ?: m.defaultCheckInMinute)
  }
  var todayOutMin by remember(m.id, stats.todayRecord) {
    mutableIntStateOf(stats.todayRecord?.checkOutMinute ?: m.defaultCheckOutMinute)
  }
  var leaveHoursInput by remember(m.id) { mutableStateOf("2") }
  var dailyNote by remember(m.id) { mutableStateOf("") }
  var showInTimePicker by remember { mutableStateOf(false) }
  var showOutTimePicker by remember { mutableStateOf(false) }

  if (showInTimePicker || showOutTimePicker) {
    val initMin = if (showInTimePicker) todayInMin else todayOutMin
    val pickerState = rememberTimePickerState(initMin / 60, initMin % 60, is24Hour = true)
    AlertDialog(
      onDismissRequest = { showInTimePicker = false; showOutTimePicker = false },
      title = { Text(if (showInTimePicker) "ساعت ورود عضو" else "ساعت خروج عضو") },
      text = { TimePicker(state = pickerState) },
      confirmButton = {
        Button(
          onClick = {
            val mins = pickerState.hour * 60 + pickerState.minute
            if (showInTimePicker) todayInMin = mins else todayOutMin = mins
            showInTimePicker = false
            showOutTimePicker = false
          }
        ) { Text("ثبت") }
      },
      dismissButton = {
        TextButton(onClick = { showInTimePicker = false; showOutTimePicker = false }) { Text("انصراف") }
      },
    )
  }

  SabttimeThemedCard(
    theme = theme,
    headerBandTitle = if (cardLayout == SupervisorCardLayout.DETAILED) m.roleTitle.ifBlank { "عضو تیم" } else null,
    modifier = Modifier.testTag("member_card_${m.id}"),
  ) {
    // Summary Header (Always clickable to expand inline editor & charts)
    Row(
      modifier = Modifier.fillMaxWidth().clickable { onToggleExpand() }.padding(vertical = 2.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        modifier = Modifier.weight(1f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Box(
          modifier =
            Modifier.size(if (cardLayout == SupervisorCardLayout.TABLE_STRIP) 36.dp else 44.dp)
              .clip(com.example.ui.components.resolveThemeIconShape(theme.iconStyle))
              .background(MaterialTheme.colorScheme.primaryContainer),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = m.fullName.take(2),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
          )
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = m.fullName,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          val subtitleText =
            when (cardLayout) {
              SupervisorCardLayout.TABLE_STRIP ->
                "${m.roleTitle.ifBlank { "عضو" }} • کارکرد: ${PersianDigits.formatMinutesAsHoursMinutes(stats.workedMinutesMonth)}"
              else ->
                "${m.roleTitle.ifBlank { "عضو تیم" }} • مدرک: ${m.degree.ifBlank { "—" }} • ${PersianDigits.formatInt(m.age)} ساله"
            }
          Text(
            text = subtitleText,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Surface(
          shape = RoundedCornerShape(50),
          color = MaterialTheme.colorScheme.secondaryContainer,
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
          ) {
            Icon(Icons.Rounded.Star, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.secondary)
            Text(
              text = PersianDigits.formatInt(m.ratingPoints),
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
            )
          }
        }
        IconButton(onClick = onToggleExpand) {
          Icon(
            imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
            contentDescription = if (isExpanded) "بستن جزئیات" else "باز کردن جزئیات عضو",
          )
        }
      }
    }

    if (cardLayout != SupervisorCardLayout.TABLE_STRIP) {
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        StatBadge("کارکرد ماه: ${PersianDigits.formatMinutesAsHoursMinutes(stats.workedMinutesMonth)}")
        StatBadge("غیبت: ${PersianDigits.formatInt(stats.absentDaysMonth)} روز")
        StatBadge("مرخصی: ${PersianDigits.convert(String.format("%.1f", stats.leaveDaysTotal))} روز / ${PersianDigits.convert(String.format("%.1f", stats.leaveHoursTotal))} س")
        StatBadge("دریافتی برآوردی: ${PayrollCalculator.formatRial(stats.estimatedCompensationRial)}")
      }
    }

    // Expanded Direct Edit & Analytics Section
    AnimatedVisibility(visible = isExpanded) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

        // Direct Inline Role, Salary & Bonus Editor
        Text("ویرایش مستقیم سمت، حقوق و پاداش", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        OutlinedTextField(
          value = inlineRole,
          onValueChange = { inlineRole = it },
          label = { Text("سمت") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = inlineSalary,
            onValueChange = { raw -> inlineSalary = raw.filter { it.isDigit() } },
            label = { Text("حقوق ماهانه (ریال)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
          OutlinedTextField(
            value = inlineBonus,
            onValueChange = { raw -> inlineBonus = raw.filter { it.isDigit() } },
            label = { Text("پاداش و مزایا (ریال)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Button(
            onClick = {
              onQuickSaveInline(
                m.copy(
                  roleTitle = inlineRole.trim(),
                  baseSalaryRial = inlineSalary.ifBlank { "0" },
                  bonusRial = inlineBonus.ifBlank { "0" },
                )
              )
            },
            modifier = Modifier.weight(1f).height(48.dp),
          ) {
            Text("ذخیره تغییرات عضو")
          }
          OutlinedButton(onClick = onEditFullProfile, modifier = Modifier.height(48.dp)) {
            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("کل مشخصات")
          }
          IconButton(onClick = onDeleteMember) {
            Icon(Icons.Rounded.Delete, contentDescription = "حذف عضو", tint = MaterialTheme.colorScheme.error)
          }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))

        // Daily Attendance / Leave / Absence Logger
        Text("ثبت تردد، مرخصی یا غیبت امروز", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedButton(
            onClick = { showInTimePicker = true },
            modifier = Modifier.weight(1f).height(48.dp),
          ) {
            Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("ورود: ${PersianDigits.formatTimeOfDay(todayInMin)}")
          }
          OutlinedButton(
            onClick = { showOutTimePicker = true },
            modifier = Modifier.weight(1f).height(48.dp),
          ) {
            Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("خروج: ${PersianDigits.formatTimeOfDay(todayOutMin)}")
          }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = leaveHoursInput,
            onValueChange = { raw -> leaveHoursInput = raw.filter { it.isDigit() || it == '.' } },
            label = { Text("ساعت مرخصی") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(0.75f),
          )
          OutlinedTextField(
            value = dailyNote,
            onValueChange = { dailyNote = it },
            label = { Text("توضیحات روز") },
            singleLine = true,
            modifier = Modifier.weight(1.25f),
          )
        }

        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Button(
            onClick = {
              onLogDailyAttendance(todayInMin, todayOutMin, MemberRecordStatus.PRESENT, 0.0, 0.0, "0", dailyNote)
            },
            modifier = Modifier.height(48.dp),
          ) {
            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("ثبت حضور")
          }
          OutlinedButton(
            onClick = {
              onLogDailyAttendance(null, null, MemberRecordStatus.LEAVE_DAILY, 8.0, 1.0, "0", dailyNote)
            },
            modifier = Modifier.height(48.dp),
          ) {
            Icon(Icons.Rounded.BeachAccess, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("مرخصی روزانه")
          }
          OutlinedButton(
            onClick = {
              val h = leaveHoursInput.toDoubleOrNull()?.coerceIn(0.5, 12.0) ?: 2.0
              onLogDailyAttendance(todayInMin, todayOutMin, MemberRecordStatus.LEAVE_HOURLY, h, 0.0, "0", dailyNote)
            },
            modifier = Modifier.height(48.dp),
          ) {
            Text("مرخصی ساعتی")
          }
          OutlinedButton(
            onClick = {
              onLogDailyAttendance(null, null, MemberRecordStatus.ABSENT, 0.0, 0.0, "0", dailyNote)
            },
            modifier = Modifier.height(48.dp),
          ) {
            Icon(Icons.Rounded.EventBusy, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("ثبت غیبت")
          }
        }

        // Personal Worklog Mini Chart (respects Settings toggle)
        if (chartsEnabled) {
          MemberPersonalWorklogChart(stats = stats, chartLayout = chartLayout)
        }

        // Leave, Absence & Attendance History List
        Text("سوابق مرخصی، غیبت و تردد (${PersianDigits.formatInt(stats.allRecords.size)} مورد)", style = MaterialTheme.typography.labelLarge)
        if (stats.allRecords.isEmpty()) {
          Text(
            text = "هنوز سابقه‌ای برای این عضو ثبت نشده است.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        } else {
          stats.allRecords.take(8).forEach { rec ->
            val stTitle = runCatching { MemberRecordStatus.valueOf(rec.status).titleFa }.getOrDefault(rec.status)
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "${PersianDigits.convert(rec.dateKey)} • $stTitle",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                  )
                  val detail = buildString {
                    if (rec.checkInMinute != null && rec.checkOutMinute != null) {
                      append("ورود ${PersianDigits.formatTimeOfDay(rec.checkInMinute)} تا خروج ${PersianDigits.formatTimeOfDay(rec.checkOutMinute)}")
                    }
                    if (rec.leaveHours > 0.0) append(" (${PersianDigits.convert(rec.leaveHours.toString())} ساعت)")
                    if (rec.note.isNotBlank()) append(" — ${rec.note}")
                  }
                  if (detail.isNotBlank()) {
                    Text(detail, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                  }
                }
                IconButton(onClick = { onDeleteRecord(rec.id) }) {
                  Icon(Icons.Rounded.Delete, contentDescription = "حذف سابقه", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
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
private fun StatBadge(label: String) {
  Surface(
    shape = RoundedCornerShape(8.dp),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurface,
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
    )
  }
}

@Composable
private fun MemberPersonalWorklogChart(
  stats: MemberComputedStats,
  chartLayout: SupervisorChartLayout,
) {
  val barColor = MaterialTheme.colorScheme.primary
  val barSide = MaterialTheme.colorScheme.secondary
  val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)

  val recent = stats.monthRecords.sortedBy { it.jalaliDay }.takeLast(7)
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Text(
        text = "نمودار کارکرد فردی (${chartLayout.titleFa})",
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
      )
      if (recent.isEmpty()) {
        Text("پس از ثبت تردد روزانه، نمودار کارکرد عضو ترسیم می‌شود.", style = MaterialTheme.typography.bodySmall)
      } else {
        Canvas(modifier = Modifier.fillMaxWidth().height(110.dp)) {
          val w = size.width
          val h = size.height
          drawLine(gridColor, Offset(0f, h - 12f), Offset(w, h - 12f), strokeWidth = 1.5f)
          val count = recent.size.coerceAtLeast(1)
          val stepW = w / count
          val barW = (stepW * 0.45f).coerceAtMost(36.dp.toPx())
          val maxMin = recent.maxOf {
            val i = it.checkInMinute ?: 0
            val o = it.checkOutMinute ?: 0
            (o - i).coerceAtLeast(0)
          }.coerceAtLeast(480)

          recent.forEachIndexed { idx, rec ->
            val worked = ((rec.checkOutMinute ?: 0) - (rec.checkInMinute ?: 0)).coerceAtLeast(0)
            val ratio = worked.toFloat() / maxMin.toFloat()
            val bh = (h - 24f) * ratio
            val x = idx * stepW + (stepW - barW) / 2f
            val y = (h - 12f) - bh

            drawRect(color = barColor, topLeft = Offset(x, y), size = Size(barW, bh))
            if (chartLayout == SupervisorChartLayout.COMBINED_3D) {
              val depth = 6.dp.toPx()
              val sidePath = Path().apply {
                moveTo(x + barW, y)
                lineTo(x + barW + depth, y - depth)
                lineTo(x + barW + depth, (h - 12f) - depth)
                lineTo(x + barW, h - 12f)
                close()
              }
              drawPath(sidePath, color = barSide.copy(alpha = 0.7f))
            }
          }
        }
      }
    }
  }
}
