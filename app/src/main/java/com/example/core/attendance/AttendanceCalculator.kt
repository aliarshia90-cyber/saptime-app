package com.example.core.attendance

import com.example.core.calendar.JalaliCalendar
import com.example.core.calendar.JalaliDate
import com.example.data.local.entity.AttendanceRecordEntity
import com.example.data.local.entity.AttendanceStatus
import com.example.data.local.entity.LeaveRecordEntity
import com.example.data.local.entity.LeaveType
import com.example.data.local.entity.WorkShiftEntity
import java.util.Calendar
import kotlin.math.max

data class DailyAttendanceMetrics(
  val record: AttendanceRecordEntity,
  val shift: WorkShiftEntity?,
  val scheduledMinutes: Int,
  val breakMinutes: Int,
  val netWorkedMinutes: Int,
  val regularMinutes: Int,
  val overtimeMinutes: Int,
  val lateMinutes: Int,
  val earlyDepartureMinutes: Int,
  val holidayMinutes: Int = 0,
)

data class PeriodAttendanceSummary(
  val totalWorkedMinutes: Int,
  val totalRegularMinutes: Int,
  val totalOvertimeMinutes: Int,
  val totalLateMinutes: Int,
  val totalEarlyMinutes: Int,
  val totalBreakMinutes: Int,
  val presentDays: Int,
  val absentDays: Int,
  val holidayDays: Int,
  val leaveDaysCount: Double,
  val dailyEntitledDays: Double,
  val hourlyLeaveHours: Double,
  val sickLeaveDays: Double,
  val unpaidLeaveDays: Double,
  val totalHolidayMinutes: Int = 0,
  val missionDays: Int = 0,
)

object AttendanceCalculator {
  fun calculateDailyMetrics(
    record: AttendanceRecordEntity,
    shift: WorkShiftEntity?,
  ): DailyAttendanceMetrics {
    val shiftStart = shift?.startMinuteOfDay ?: (8 * 60)
    val shiftEnd = shift?.endMinuteOfDay ?: (16 * 60 + 20)
    val isOvernight = shift?.isOvernight ?: (shiftEnd < shiftStart)
    val rawShiftSpan =
      if (isOvernight && shiftEnd <= shiftStart) (1440 - shiftStart + shiftEnd)
      else max(0, shiftEnd - shiftStart)
    val allowedBreak = shift?.breakAllowedMinutes ?: 30
    val graceLate = shift?.graceLateMinutes ?: 0
    val scheduledMinutes = max(0, rawShiftSpan - allowedBreak)

    val status =
      runCatching { AttendanceStatus.valueOf(record.status) }.getOrDefault(AttendanceStatus.PRESENT)

    val breakMinutes =
      if (record.breakStartMinute != null && record.breakEndMinute != null) {
        val diff =
          if (record.breakEndMinute >= record.breakStartMinute) {
            record.breakEndMinute - record.breakStartMinute
          } else {
            1440 - record.breakStartMinute + record.breakEndMinute
          }
        max(0, diff)
      } else {
        0
      }

    if (record.checkInMinute == null || record.checkOutMinute == null) {
      return DailyAttendanceMetrics(
        record = record,
        shift = shift,
        scheduledMinutes = scheduledMinutes,
        breakMinutes = breakMinutes,
        netWorkedMinutes = 0,
        regularMinutes = 0,
        overtimeMinutes = 0,
        lateMinutes = 0,
        earlyDepartureMinutes = 0,
      )
    }

    val rawSpan =
      if (record.checkOutMinute >= record.checkInMinute) {
        record.checkOutMinute - record.checkInMinute
      } else if (isOvernight) {
        1440 - record.checkInMinute + record.checkOutMinute
      } else {
        0
      }

    val netWorked = max(0, rawSpan - breakMinutes)

    if (status == AttendanceStatus.MISSION) {
      val missionWorked = if (netWorked > 0) netWorked else scheduledMinutes
      val missionRegular = minOf(missionWorked, scheduledMinutes)
      val missionOvertime = max(0, missionWorked - scheduledMinutes)
      return DailyAttendanceMetrics(
        record = record,
        shift = shift,
        scheduledMinutes = scheduledMinutes,
        breakMinutes = breakMinutes,
        netWorkedMinutes = missionWorked,
        regularMinutes = missionRegular,
        overtimeMinutes = missionOvertime,
        lateMinutes = 0,
        earlyDepartureMinutes = 0,
        holidayMinutes = 0,
      )
    }

    if (status == AttendanceStatus.HOLIDAY) {
      return DailyAttendanceMetrics(
        record = record,
        shift = shift,
        scheduledMinutes = 0,
        breakMinutes = breakMinutes,
        netWorkedMinutes = netWorked,
        regularMinutes = 0,
        overtimeMinutes = 0,
        lateMinutes = 0,
        earlyDepartureMinutes = 0,
        holidayMinutes = netWorked,
      )
    }

    val late =
      if (status == AttendanceStatus.PRESENT) {
        max(0, record.checkInMinute - (shiftStart + graceLate))
      } else {
        0
      }

    val effectiveShiftEnd = if (isOvernight && shiftEnd <= shiftStart) shiftEnd + 1440 else shiftEnd
    val effectiveCheckOut =
      if (isOvernight && record.checkOutMinute < record.checkInMinute) record.checkOutMinute + 1440
      else record.checkOutMinute

    val early =
      if (status == AttendanceStatus.PRESENT) {
        max(0, effectiveShiftEnd - effectiveCheckOut)
      } else {
        0
      }

    val regular = minOf(netWorked, scheduledMinutes)
    val overtime = max(0, netWorked - scheduledMinutes)

    return DailyAttendanceMetrics(
      record = record,
      shift = shift,
      scheduledMinutes = scheduledMinutes,
      breakMinutes = breakMinutes,
      netWorkedMinutes = netWorked,
      regularMinutes = regular,
      overtimeMinutes = overtime,
      lateMinutes = late,
      earlyDepartureMinutes = early,
    )
  }

  fun summarize(
    records: List<AttendanceRecordEntity>,
    leaves: List<LeaveRecordEntity>,
    shiftsById: Map<Long, WorkShiftEntity>,
  ): PeriodAttendanceSummary {
    var worked = 0
    var regular = 0
    var overtime = 0
    var holidayWork = 0
    var late = 0
    var early = 0
    var breaks = 0
    var presentDays = 0
    var absentDays = 0
    var holidayDays = 0
    var missionDays = 0

    for (record in records) {
      val metrics = calculateDailyMetrics(record, shiftsById[record.shiftId])
      worked += metrics.netWorkedMinutes
      regular += metrics.regularMinutes
      overtime += metrics.overtimeMinutes
      holidayWork += metrics.holidayMinutes
      late += metrics.lateMinutes
      early += metrics.earlyDepartureMinutes
      breaks += metrics.breakMinutes

      when (
        runCatching { AttendanceStatus.valueOf(record.status) }
          .getOrDefault(AttendanceStatus.PRESENT)
      ) {
        AttendanceStatus.PRESENT -> if (metrics.netWorkedMinutes > 0 || record.checkInMinute != null) presentDays++
        AttendanceStatus.ABSENT -> absentDays++
        AttendanceStatus.HOLIDAY -> holidayDays++
        AttendanceStatus.MISSION -> missionDays++
        AttendanceStatus.LEAVE -> Unit
      }
    }

    var dailyEntitled = 0.0
    var hourlyHours = 0.0
    var sickDays = 0.0
    var unpaidDays = 0.0

    for (leave in leaves) {
      when (runCatching { LeaveType.valueOf(leave.leaveType) }.getOrNull()) {
        LeaveType.DAILY_ENTITLED -> dailyEntitled += leave.daysCount
        LeaveType.HOURLY_ENTITLED -> hourlyHours += leave.hoursCount
        LeaveType.SICK -> sickDays += leave.daysCount
        LeaveType.UNPAID -> unpaidDays += leave.daysCount
        null -> Unit
      }
    }

    val totalLeaveDays = dailyEntitled + sickDays + unpaidDays + (hourlyHours / 8.0)

    return PeriodAttendanceSummary(
      totalWorkedMinutes = worked,
      totalRegularMinutes = regular,
      totalOvertimeMinutes = overtime,
      totalHolidayMinutes = holidayWork,
      totalLateMinutes = late,
      totalEarlyMinutes = early,
      totalBreakMinutes = breaks,
      presentDays = presentDays,
      absentDays = absentDays,
      holidayDays = holidayDays,
      missionDays = missionDays,
      leaveDaysCount = totalLeaveDays,
      dailyEntitledDays = dailyEntitled,
      hourlyLeaveHours = hourlyHours,
      sickLeaveDays = sickDays,
      unpaidLeaveDays = unpaidDays,
    )
  }

  /**
   * Returns the 7 Jalali dateKeys (Saturday through Friday) containing [anchor].
   */
  fun persianWeekDateKeys(anchor: JalaliDate): Set<String> {
    val (gy, gm, gd) = JalaliCalendar.jalaliToGregorian(anchor.year, anchor.month, anchor.day)
    val cal =
      Calendar.getInstance().apply {
        set(Calendar.YEAR, gy)
        set(Calendar.MONTH, gm - 1)
        set(Calendar.DAY_OF_MONTH, gd)
      }
    val offsetFromSaturday = JalaliCalendar.dayOfWeekColumnIndex(cal.get(Calendar.DAY_OF_WEEK))
    cal.add(Calendar.DAY_OF_MONTH, -offsetFromSaturday)
    val keys = LinkedHashSet<String>(7)
    repeat(7) {
      val d = JalaliCalendar.today(cal)
      keys.add(d.dateKey)
      cal.add(Calendar.DAY_OF_MONTH, 1)
    }
    return keys
  }
}
