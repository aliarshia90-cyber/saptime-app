package com.example.feature.supervisor

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.calendar.JalaliCalendar
import com.example.core.calendar.JalaliDate
import com.example.core.calendar.PersianDigits
import com.example.core.designsystem.SabttimeThemeSpec
import com.example.core.export.TeamReportExportFormat
import com.example.core.payroll.PayrollCalculator
import com.example.core.preferences.SupervisorChartLayout
import com.example.data.local.entity.TeamMemberEntity
import com.example.ui.components.SabttimeThemedCard
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SupervisorReportsContent(
  supState: SupervisorUiState,
  supervisorName: String,
  theme: SabttimeThemeSpec,
  chartLayout: SupervisorChartLayout,
  chartsEnabled: Boolean,
  reportsEnabled: Boolean,
  onSaveRating: (TeamMemberEntity, Int, String) -> Unit,
  onExportReport: (TeamReportExportFormat) -> Unit,
  onShiftCalendarMonth: (Int) -> Unit,
  onSelectDate: (JalaliDate) -> Unit,
  onSelectSpecialMember: (Long) -> Unit,
  onAddSpecialDate: (Long, JalaliDate, String, String) -> Unit,
  onDeleteSpecialDate: (Long) -> Unit,
) {
  val context = LocalContext.current
  var showAddSpecialDialog by remember { mutableStateOf(false) }

  if (!reportsEnabled) {
    SabttimeThemedCard(theme = theme, headerBandTitle = "گزارش سرپرست") {
      Text(
        text = "بخش گزارش‌گیری سرپرست در «تنظیمات ← تنظیمات سرپرست» غیرفعال شده است. برای مشاهده نمودارها، امتیازدهی و خروجی‌ها می‌توانید آن را دوباره فعال کنید.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    return
  }

  val targetSpecialMember =
    supState.members.firstOrNull { it.member.id == supState.selectedSpecialMemberId }?.member
      ?: supState.members.firstOrNull()?.member

  if (showAddSpecialDialog && targetSpecialMember != null) {
    AddSpecialDateDialog(
      memberName = targetSpecialMember.fullName,
      dateLabel = supState.selectedDate.formattedLong,
      onConfirm = { title, note ->
        onAddSpecialDate(targetSpecialMember.id, supState.selectedDate, title, note)
        showAddSpecialDialog = false
      },
      onDismiss = { showAddSpecialDialog = false },
    )
  }

  Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
    // 1. KPI Overview Card
    SabttimeThemedCard(theme = theme, headerBandTitle = "خلاصه عملکرد و حقوق تیم") {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TeamKpiBox("تعداد اعضا", "${PersianDigits.formatInt(supState.members.size)} نفر", Modifier.weight(1f))
        TeamKpiBox("میانگین امتیاز", "${PersianDigits.formatInt(supState.averageRatingPoints)} از ۱۰۰", Modifier.weight(1f))
      }
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TeamKpiBox(
          "کل کارکرد ماه تیم",
          PersianDigits.formatMinutesAsHoursMinutes(supState.totalTeamWorkedMinutes),
          Modifier.weight(1f),
        )
        TeamKpiBox(
          "مجموع برآورد حقوق",
          PayrollCalculator.formatRial(supState.totalTeamPayrollRial),
          Modifier.weight(1f),
        )
      }
    }

    // 2. Team Comparison Charts (respects Settings toggle & layout)
    if (chartsEnabled) {
      SabttimeThemedCard(theme = theme, headerBandTitle = "نمودار مقایسه و راندمان تیم (${chartLayout.titleFa})") {
        if (supState.members.isEmpty()) {
          Text("ابتدا عضو جدیدی در تب «اعضای تیم» اضافه کنید تا نمودار مقایسه ترسیم شود.", style = MaterialTheme.typography.bodySmall)
        } else {
          TeamEfficiencyChartCard(members = supState.members, chartLayout = chartLayout)
        }
      }
    }

    // 3. Member Rating / Scoring Section
    SabttimeThemedCard(theme = theme, headerBandTitle = "امتیازدهی و ارزیابی اعضای تیم") {
      if (supState.members.isEmpty()) {
        Text("عضوی برای امتیازدهی وجود ندارد.", style = MaterialTheme.typography.bodySmall)
      } else {
        supState.members.forEach { item ->
          MemberRatingRow(
            member = item.member,
            efficiencyPercent = item.efficiencyPercent,
            onSave = { pts, note -> onSaveRating(item.member, pts, note) },
          )
          HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
        }
      }
    }

    // 4. Multi-Format Export Card
    SabttimeThemedCard(theme = theme, headerBandTitle = "خروجی چندگانه گزارش سرپرست") {
      Text(
        text = "دریافت گزارش کامل اعضا، ساعات کارکرد، مرخصی‌ها، امتیازات و حقوق برآوردی (سرپرست: ${supervisorName.ifBlank { "ثبت‌نشده" }})",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TeamReportExportFormat.entries.forEach { fmt ->
          Button(
            onClick = { onExportReport(fmt) },
            modifier = Modifier.height(48.dp).testTag("supervisor_export_${fmt.name}"),
          ) {
            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(fmt.titleFa)
          }
        }
      }
      val shareUri = supState.lastExportShareUri
      if (shareUri != null) {
        OutlinedButton(
          onClick = {
            val intent =
              Intent(Intent.ACTION_SEND).apply {
                type = if (supState.lastExportFormat == TeamReportExportFormat.IMAGE) "image/png" else "*/*"
                putExtra(Intent.EXTRA_STREAM, shareUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
              }
            context.startActivity(Intent.createChooser(intent, "اشتراک‌گذاری گزارش سرپرست"))
          },
          modifier = Modifier.fillMaxWidth().height(48.dp),
        ) {
          Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("اشتراک‌گذاری آخرین گزارش ذخیره‌شده")
        }
      }
    }

    // 5. Member Special Days Jalali Calendar
    SabttimeThemedCard(theme = theme, headerBandTitle = "تقویم ثبت روزهای خاص هر عضو") {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text("تولد، سالگرد، ارزیابی یا یادآور ویژه هر عضو", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
      }

      if (supState.members.isEmpty()) {
        Text("ابتدا عضو جدیدی به تیم اضافه کنید.", style = MaterialTheme.typography.bodySmall)
      } else {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          supState.members.forEach { item ->
            FilterChip(
              selected = item.member.id == targetSpecialMember?.id,
              onClick = { onSelectSpecialMember(item.member.id) },
              label = { Text(item.member.fullName) },
            )
          }
        }

        // Jalali Month Navigation
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          IconButton(onClick = { onShiftCalendarMonth(-1) }) {
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "ماه قبل")
          }
          Text(
            text = "${JalaliCalendar.monthName(supState.displayMonth)} ${PersianDigits.formatInt(supState.displayYear)}",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
          )
          IconButton(onClick = { onShiftCalendarMonth(1) }) {
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "ماه بعد")
          }
        }

        // Jalali Grid for Special Member
        val selectedMemberStats =
          supState.members.firstOrNull { it.member.id == targetSpecialMember?.id }
        val specialDateKeys =
          selectedMemberStats?.specialDates?.map { it.dateKey }?.toSet().orEmpty()
        val daysInMonth = JalaliCalendar.monthLength(supState.displayYear, supState.displayMonth)
        val firstDay = JalaliCalendar.fromJalali(supState.displayYear, supState.displayMonth, 1)
        val leadingSlots = JalaliCalendar.dayOfWeekColumnIndex(firstDay.calendarDayOfWeek)
        val totalSlots = leadingSlots + daysInMonth
        val rows = (totalSlots + 6) / 7

        val headers = listOf("ش", "ی", "د", "س", "چ", "پ", "ج")
        Row(modifier = Modifier.fillMaxWidth()) {
          headers.forEach { h ->
            Text(h, modifier = Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall)
          }
        }
        for (r in 0 until rows) {
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            for (c in 0 until 7) {
              val dayNum = (r * 7 + c) - leadingSlots + 1
              if (dayNum < 1 || dayNum > daysInMonth) {
                Spacer(modifier = Modifier.weight(1f).aspectRatio(1.1f))
              } else {
                val jDate = JalaliCalendar.fromJalali(supState.displayYear, supState.displayMonth, dayNum)
                val isSel = jDate.dateKey == supState.selectedDate.dateKey
                val hasSpecial = jDate.dateKey in specialDateKeys
                Box(
                  modifier =
                    Modifier.weight(1f)
                      .aspectRatio(1.1f)
                      .clip(RoundedCornerShape(8.dp))
                      .background(
                        when {
                          isSel -> MaterialTheme.colorScheme.primaryContainer
                          hasSpecial -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                          else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                        }
                      )
                      .border(
                        width = if (isSel) 1.5.dp else 0.5.dp,
                        color = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                        shape = RoundedCornerShape(8.dp),
                      )
                      .clickable { onSelectDate(jDate) },
                  contentAlignment = Alignment.Center,
                ) {
                  Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                      text = PersianDigits.formatInt(dayNum),
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = if (isSel || hasSpecial) FontWeight.Bold else FontWeight.Normal,
                    )
                    if (hasSpecial) {
                      Box(modifier = Modifier.size(5.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondary))
                    }
                  }
                }
              }
            }
          }
          Spacer(modifier = Modifier.height(4.dp))
        }

        Button(
          onClick = { showAddSpecialDialog = true },
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("add_special_date_btn"),
        ) {
          Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("ثبت روز خاص برای ${targetSpecialMember?.fullName.orEmpty()} (${supState.selectedDate.formattedNumeric})")
        }

        val memberSpecials = selectedMemberStats?.specialDates.orEmpty()
        memberSpecials.forEach { sp ->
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
                Text("${PersianDigits.convert(sp.dateKey)} • ${sp.title}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                if (sp.note.isNotBlank()) {
                  Text(sp.note, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
              }
              IconButton(onClick = { onDeleteSpecialDate(sp.id) }) {
                Icon(Icons.Rounded.Delete, contentDescription = "حذف روز خاص", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun TeamKpiBox(label: String, value: String, modifier: Modifier = Modifier) {
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f),
    border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
    modifier = modifier,
  ) {
    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
    }
  }
}

@Composable
private fun TeamEfficiencyChartCard(
  members: List<MemberComputedStats>,
  chartLayout: SupervisorChartLayout,
) {
  val primary = MaterialTheme.colorScheme.primary
  val secondary = MaterialTheme.colorScheme.secondary
  val tertiary = MaterialTheme.colorScheme.tertiary
  val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)

  when (chartLayout) {
    SupervisorChartLayout.BAR_RANKING -> {
      val sorted = members.sortedByDescending { it.efficiencyPercent }
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        sorted.forEachIndexed { idx, item ->
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              Text(
                text = "${PersianDigits.formatInt(idx + 1)}. ${item.member.fullName}",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = "راندمان ${PersianDigits.formatInt(item.efficiencyPercent)}٪ • کارکرد ${PersianDigits.formatMinutesAsHoursMinutes(item.workedMinutesMonth)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
              )
            }
            LinearProgressIndicator(
              progress = { item.efficiencyPercent / 100f },
              modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(6.dp)),
            )
          }
        }
      }
    }

    SupervisorChartLayout.COMPARISON_SPLIT -> {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        members.forEach { item ->
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(item.member.fullName, style = MaterialTheme.typography.labelLarge)
            Text(
              text = "امتیاز ${PersianDigits.formatInt(item.member.ratingPoints)} | راندمان ${PersianDigits.formatInt(item.efficiencyPercent)}٪",
              style = MaterialTheme.typography.labelSmall,
            )
          }
          LinearProgressIndicator(
            progress = { item.member.ratingPoints / 100f },
            color = primary,
            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
          )
          LinearProgressIndicator(
            progress = { item.efficiencyPercent / 100f },
            color = tertiary,
            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
          )
        }
      }
    }

    SupervisorChartLayout.COMBINED_3D -> {
      val shown = members.take(8)
      Canvas(modifier = Modifier.fillMaxWidth().height(170.dp)) {
        val w = size.width
        val h = size.height
        drawLine(gridColor, Offset(0f, h - 18f), Offset(w, h - 18f), strokeWidth = 2f)
        val count = shown.size.coerceAtLeast(1)
        val step = w / count
        val barW = (step * 0.44f).coerceAtMost(44.dp.toPx())
        val depth = 8.dp.toPx()

        val linePoints = mutableListOf<Offset>()
        shown.forEachIndexed { idx, item ->
          val effRatio = (item.efficiencyPercent / 100f).coerceIn(0.05f, 1f)
          val bh = (h - 36f) * effRatio
          val x = idx * step + (step - barW) / 2f
          val y = (h - 18f) - bh

          drawRect(color = primary, topLeft = Offset(x, y), size = Size(barW, bh))
          val side = Path().apply {
            moveTo(x + barW, y)
            lineTo(x + barW + depth, y - depth)
            lineTo(x + barW + depth, (h - 18f) - depth)
            lineTo(x + barW, h - 18f)
            close()
          }
          drawPath(side, color = secondary.copy(alpha = 0.72f))
          val top = Path().apply {
            moveTo(x, y)
            lineTo(x + depth, y - depth)
            lineTo(x + barW + depth, y - depth)
            lineTo(x + barW, y)
            close()
          }
          drawPath(top, color = tertiary.copy(alpha = 0.85f))

          val scoreY = (h - 18f) - ((h - 36f) * (item.member.ratingPoints / 100f))
          linePoints += Offset(x + barW / 2f, scoreY)
        }

        for (i in 0 until linePoints.lastIndex) {
          drawLine(color = secondary, start = linePoints[i], end = linePoints[i + 1], strokeWidth = 3f)
        }
        linePoints.forEach { pt -> drawCircle(color = secondary, radius = 5f, center = pt) }
      }
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        shown.forEach { item ->
          Text(
            text = item.member.fullName.split(" ").firstOrNull().orEmpty(),
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
          )
        }
      }
    }
  }
}

@Composable
private fun MemberRatingRow(
  member: TeamMemberEntity,
  efficiencyPercent: Int,
  onSave: (Int, String) -> Unit,
) {
  var points by remember(member.id, member.ratingPoints) { mutableIntStateOf(member.ratingPoints) }
  var note by remember(member.id, member.ratingNote) { mutableStateOf(member.ratingNote) }

  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
      Column {
        Text(member.fullName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Text("راندمان محاسبه‌شده: ${PersianDigits.formatInt(efficiencyPercent)}٪", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(Icons.Rounded.Star, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
        Text("${PersianDigits.formatInt(points)} / ۱۰۰", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
      }
    }
    Slider(
      value = points.toFloat(),
      onValueChange = { points = it.roundToInt() },
      valueRange = 0f..100f,
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
      OutlinedTextField(
        value = note,
        onValueChange = { note = it },
        label = { Text("یادداشت ارزیابی") },
        singleLine = true,
        modifier = Modifier.weight(1f),
      )
      Button(onClick = { onSave(points, note) }, modifier = Modifier.height(48.dp)) {
        Text("ثبت امتیاز")
      }
    }
  }
}

@Composable
private fun AddSpecialDateDialog(
  memberName: String,
  dateLabel: String,
  onConfirm: (String, String) -> Unit,
  onDismiss: () -> Unit,
) {
  var title by remember { mutableStateOf("") }
  var note by remember { mutableStateOf("") }
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("روز خاص برای $memberName") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("تاریخ انتخابی: $dateLabel", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("عنوان (مثلاً تولد، سالگرد همکاری، تشویقی)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = note,
          onValueChange = { note = it },
          label = { Text("توضیحات") },
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = { Button(onClick = { onConfirm(title, note) }) { Text("ثبت") } },
    dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } },
  )
}
