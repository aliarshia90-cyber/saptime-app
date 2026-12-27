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
  val underworkMinutes: Int = 0,
  val isThursdayPolicyApplied: Boolean = false,
  val appliedMultiplier: String = "1.4",
  val calcDetail: String = "",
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
  val totalUnderworkMinutes: Int = 0,
  val totalRequiredMinutes: Int = 0,
)

object AttendanceCalculator {
  fun calculateDailyMetrics(
    record: AttendanceRecordEntity,
    shift: WorkShiftEntity?,
  ): DailyAttendanceMetrics = calculateDailyMetrics(record, shift, null)

  fun calculateDailyMetrics(
    record: AttendanceRecordEntity,
    shift: WorkShiftEntity?,
    policy: com.example.data.local.entity.CompanyWorkPolicyEntity?,
  ): DailyAttendanceMetrics {
    val shiftStart = shift?.startMinuteOfDay ?: (8 * 60)
    val shiftEnd = shift?.endMinuteOfDay ?: (16 * 60 + 20)
    val isOvernight = shift?.isOvernight ?: (shiftEnd < shiftStart)
    val rawShiftSpan =
      if (isOvernight && shiftEnd <= shiftStart) (1440 - shiftStart + shiftEnd)
      else max(0, shiftEnd - shiftStart)
    val allowedBreak = shift?.breakAllowedMinutes ?: 30
    var graceLate = shift?.graceLateMinutes ?: 0
    var scheduledMinutes = max(0, rawShiftSpan - allowedBreak)
    var effectiveShiftStart = shiftStart
    var effectiveShiftEndBase = shiftEnd
    var isThursdayApplied = false
    var treatAsHolidayByPolicy = false
    var appliedMult = "1.4"
    val detailNotes = mutableListOf<String>()

    if (policy != null) {
      graceLate = policy.graceLateMinutes
      appliedMult = policy.weekdayOvertimeMultiplier
      val dayCode =
        com.example.core.payroll.PayrollProEngine.jalaliDateDayCode(
          record.jalaliYear,
          record.jalaliMonth,
          record.jalaliDay,
        )
      val customHolidays =
        com.example.core.payroll.PayrollProEngine.parseCustomHolidays(policy.customHolidaysJson)
      val dayStatuses =
        com.example.core.payroll.PayrollProEngine.parseDayStatuses(policy.dayStatusesJson)
      val dayStatus = dayStatuses[dayCode] ?: com.example.data.local.entity.WeekdayPolicyStatus.WORKING

      if (record.dateKey in customHolidays) {
        treatAsHolidayByPolicy = true
        scheduledMinutes = 0
        appliedMult = policy.holidayMultiplier
        detailNotes.add("تعطیل اختصاصی شرکت")
      } else if (dayCode == "THU") {
        isThursdayApplied = true
        val mode = com.example.data.local.entity.ThursdayMode.fromId(policy.thursdayMode)
        appliedMult = if (policy.thursdayAsHolidayWork) policy.holidayMultiplier else policy.thursdayMultiplier
        when (mode) {
          com.example.data.local.entity.ThursdayMode.HOLIDAY -> {
            treatAsHolidayByPolicy = true
            scheduledMinutes = 0
            detailNotes.add("پنجشنبه تعطیل (سیاست شرکت)")
          }
          com.example.data.local.entity.ThursdayMode.HALF_DAY,
          com.example.data.local.entity.ThursdayMode.CUSTOM -> {
            scheduledMinutes = policy.thursdayRequiredMinutes.coerceAtLeast(0)
            effectiveShiftStart = policy.thursdayStartMin
            effectiveShiftEndBase = policy.thursdayEndMin
            if (policy.thursdayAsHolidayWork) {
              treatAsHolidayByPolicy = true
              detailNotes.add("پنجشنبه تعطیل‌کاری (ضریب $appliedMult)")
            } else {
              detailNotes.add("پنجشنبه ${mode.titleFa} • موظفی ${scheduledMinutes / 60} ساعت")
            }
          }
          com.example.data.local.entity.ThursdayMode.NORMAL -> {
            scheduledMinutes = policy.dailyRequiredMinutes.coerceAtLeast(0)
            detailNotes.add("پنجشنبه عادی • موظفی ${scheduledMinutes / 60} ساعت")
          }
        }
      } else if (dayStatus == com.example.data.local.entity.WeekdayPolicyStatus.HOLIDAY) {
        treatAsHolidayByPolicy = true
        scheduledMinutes = 0
        appliedMult = policy.holidayMultiplier
        detailNotes.add("روز تعطیل هفتگی شرکت")
      } else if (dayStatus == com.example.data.local.entity.WeekdayPolicyStatus.HALF_DAY) {
        scheduledMinutes = (policy.dailyRequiredMinutes / 2).coerceAtLeast(0)
        detailNotes.add("نیمه‌وقت (سیاست شرکت)")
      } else {
        scheduledMinutes = policy.dailyRequiredMinutes.coerceAtLeast(0)
      }
    }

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
        isThursdayPolicyApplied = isThursdayApplied,
        appliedMultiplier = appliedMult,
        calcDetail = detailNotes.joinToString(" • "),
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
        isThursdayPolicyApplied = isThursdayApplied,
        appliedMultiplier = appliedMult,
        calcDetail = (detailNotes + "مأموریت").joinToString(" • "),
      )
    }

    if (status == AttendanceStatus.HOLIDAY || treatAsHolidayByPolicy) {
      val holMult = policy?.holidayMultiplier ?: appliedMult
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
        isThursdayPolicyApplied = isThursdayApplied,
        appliedMultiplier = holMult,
        calcDetail = (detailNotes + "تعطیل‌کاری ضریب $holMult").joinToString(" • "),
      )
    }

    val late =
      if (status == AttendanceStatus.PRESENT && (policy?.latePenaltyEnabled ?: true)) {
        max(0, record.checkInMinute - (effectiveShiftStart + graceLate))
      } else {
        0
      }

    val effectiveShiftEnd =
      if (isOvernight && effectiveShiftEndBase <= effectiveShiftStart) effectiveShiftEndBase + 1440
      else effectiveShiftEndBase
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
    val overtimeEnabled = if (isThursdayApplied && policy != null) policy.thursdayOvertimeEnabled else true
    val overtime = if (overtimeEnabled) max(0, netWorked - scheduledMinutes) else 0
    val underwork =
      if (status == AttendanceStatus.PRESENT && (policy?.underworkPenaltyEnabled ?: true)) {
        max(0, scheduledMinutes - netWorked)
      } else {
        0
      }
    if (overtime > 0) detailNotes.add("اضافه‌کاری ${overtime} دقیقه (ضریب $appliedMult)")
    if (underwork > 0) detailNotes.add("کسر کار ${underwork} دقیقه")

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
      underworkMinutes = underwork,
      isThursdayPolicyApplied = isThursdayApplied,
      appliedMultiplier = appliedMult,
      calcDetail = detailNotes.joinToString(" • "),
    )
  }

  fun summarize(
    records: List<AttendanceRecordEntity>,
    leaves: List<LeaveRecordEntity>,
    shiftsById: Map<Long, WorkShiftEntity>,
  ): PeriodAttendanceSummary = summarize(records, leaves, shiftsById, null)

  fun summarize(
    records: List<AttendanceRecordEntity>,
    leaves: List<LeaveRecordEntity>,
    shiftsById: Map<Long, WorkShiftEntity>,
    policy: com.example.data.local.entity.CompanyWorkPolicyEntity?,
  ): PeriodAttendanceSummary {
    var worked = 0
    var regular = 0
    var overtime = 0
    var holidayWork = 0
    var late = 0
    var early = 0
    var breaks = 0
    var underwork = 0
    var required = 0
    var presentDays = 0
    var absentDays = 0
    var holidayDays = 0
    var missionDays = 0

    for (record in records) {
      val metrics = calculateDailyMetrics(record, shiftsById[record.shiftId], policy)
      worked += metrics.netWorkedMinutes
      regular += metrics.regularMinutes
      overtime += metrics.overtimeMinutes
      holidayWork += metrics.holidayMinutes
      late += metrics.lateMinutes
      early += metrics.earlyDepartureMinutes
      breaks += metrics.breakMinutes
      underwork += metrics.underworkMinutes
      required += metrics.scheduledMinutes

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
      totalUnderworkMinutes = underwork,
      totalRequiredMinutes = required,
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
