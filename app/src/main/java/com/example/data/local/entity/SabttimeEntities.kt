package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "work_shifts")
data class WorkShiftEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val name: String,
  val startMinuteOfDay: Int,
  val endMinuteOfDay: Int,
  val breakAllowedMinutes: Int = 30,
  val graceLateMinutes: Int = 10,
  val isOvernight: Boolean = false,
  val isDefault: Boolean = false,
  val createdAt: Long = System.currentTimeMillis(),
)

enum class AttendanceStatus(val titleFa: String) {
  PRESENT("حاضر"),
  ABSENT("غیبت"),
  HOLIDAY("تعطیل"),
  LEAVE("مرخصی"),
  MISSION("مأموریت"),
}

@Entity(tableName = "attendance_records")
data class AttendanceRecordEntity(
  @PrimaryKey val dateKey: String,
  val jalaliYear: Int,
  val jalaliMonth: Int,
  val jalaliDay: Int,
  val shiftId: Long,
  val checkInMinute: Int? = null,
  val checkOutMinute: Int? = null,
  val breakStartMinute: Int? = null,
  val breakEndMinute: Int? = null,
  val status: String = AttendanceStatus.PRESENT.name,
  val note: String = "",
  val isManualOverride: Boolean = false,
  val companyId: Long? = null,
  val employeeId: Long? = null,
  val updatedAt: Long = System.currentTimeMillis(),
)

enum class LeaveType(val titleFa: String, val isHourly: Boolean) {
  DAILY_ENTITLED("مرخصی روزانه (استحقاقی)", false),
  HOURLY_ENTITLED("مرخصی ساعتی", true),
  SICK("مرخصی استعلاجی", false),
  UNPAID("مرخصی بدون حقوق", false),
}

@Entity(tableName = "leave_records")
data class LeaveRecordEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val dateKey: String,
  val jalaliYear: Int,
  val jalaliMonth: Int,
  val jalaliDay: Int,
  val leaveType: String,
  val hoursCount: Double = 8.0,
  val daysCount: Double = 1.0,
  val startMinute: Int? = null,
  val endMinute: Int? = null,
  val reason: String = "",
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "monthly_salary_configs")
data class MonthlySalaryConfigEntity(
  @PrimaryKey val monthKey: String,
  val jalaliYear: Int,
  val jalaliMonth: Int,
  // Base editable parameters (stored as exact decimal strings)
  val baseSalaryRial: String = "120000000",
  val standardMonthlyHours: String = "220",
  val overtimeMultiplier: String = "1.4",
  val holidayMultiplier: String = "1.4",
  val shiftMultiplier: String = "1.1",
  val useCustomHourlyRate: Boolean = false,
  val customHourlyRateRial: String = "0",
  val useCustomOvertimeRate: Boolean = false,
  val customOvertimeRateRial: String = "0",
  val workingDaysInMonth: Int = 26,
  // Benefits
  val manualOvertimeOverrideRial: String = "",
  val housingAllowance: String = "9000000",
  val foodAllowance: String = "14000000",
  val childAllowance: String = "0",
  val maritalAllowance: String = "0",
  val subsidies: String = "0",
  val shiftAllowance: String = "0",
  val bonus: String = "0",
  val eidBonus: String = "0",
  val severancePay: String = "0",
  val missionAllowance: String = "0",
  val otherBenefits: String = "0",
  // Deductions (value + isPercentage)
  val socialSecurityValue: String = "7",
  val socialSecurityIsPercent: Boolean = true,
  val supplementaryInsuranceValue: String = "0",
  val supplementaryInsuranceIsPercent: Boolean = false,
  val companyFundValue: String = "0",
  val companyFundIsPercent: Boolean = false,
  val absenceDeductionValue: String = "0",
  val absenceDeductionIsPercent: Boolean = false,
  val latenessDeductionValue: String = "0",
  val latenessDeductionIsPercent: Boolean = false,
  val advanceSalaryValue: String = "0",
  val advanceSalaryIsPercent: Boolean = false,
  val loanInstallmentValue: String = "0",
  val loanInstallmentIsPercent: Boolean = false,
  val otherDeductionsValue: String = "0",
  val otherDeductionsIsPercent: Boolean = false,
  val companyId: Long? = null,
  val periodId: Long? = null,
  val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "custom_salary_items")
data class CustomSalaryItemEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val monthKey: String,
  val title: String,
  val isBenefit: Boolean,
  val valueStr: String,
  val isPercentage: Boolean = false,
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "calendar_events")
data class CalendarEventEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val dateKey: String,
  val jalaliYear: Int,
  val jalaliMonth: Int,
  val jalaliDay: Int,
  val title: String,
  val note: String = "",
  val timeMinute: Int? = null,
  val hasReminder: Boolean = false,
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "prayer_settings")
data class PrayerSettingsEntity(
  @PrimaryKey val id: Int = 1,
  val cityId: String = "tehran",
  val fajrOffsetMin: Int = 0,
  val sunriseOffsetMin: Int = 0,
  val dhuhrOffsetMin: Int = 0,
  val maghribOffsetMin: Int = 0,
  val notifyFajr: Boolean = false,
  val notifyDhuhr: Boolean = false,
  val notifyMaghrib: Boolean = false,
  val azanSoundId: String = "tone_azan_soft",
  val customAzanUri: String = "",
  val customAzanName: String = "",
  val wakeupEnabled: Boolean = false,
  val wakeupHour: Int = 6,
  val wakeupMinute: Int = 0,
  val wakeupToneId: String = "tone_wakeup_gentle",
  val customWakeupAudioUri: String = "",
  val customWakeupAudioName: String = "",
)

enum class MemberRecordStatus(val titleFa: String) {
  PRESENT("حاضر"),
  ABSENT("غیبت"),
  LEAVE_DAILY("مرخصی روزانه"),
  LEAVE_HOURLY("مرخصی ساعتی"),
  MISSION("مأموریت"),
  HOLIDAY("تعطیل‌کاری"),
}

@Entity(tableName = "team_members")
data class TeamMemberEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val fullName: String,
  val degree: String = "",
  val roleTitle: String = "",
  val age: Int = 28,
  val baseSalaryRial: String = "120000000",
  val housingAllowanceRial: String = "9000000",
  val foodAllowanceRial: String = "14000000",
  val childAllowanceRial: String = "0",
  val maritalAllowanceRial: String = "0",
  val overtimeHourlyRateRial: String = "700000",
  val bonusRial: String = "0",
  val otherBenefitsRial: String = "0",
  val defaultCheckInMinute: Int = 8 * 60,
  val defaultCheckOutMinute: Int = 16 * 60,
  val ratingPoints: Int = 80,
  val ratingNote: String = "",
  val companyId: Long? = null,
  val supervisorId: Long? = null,
  val role: String = "EMPLOYEE",
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "member_attendance_records")
data class MemberAttendanceEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val memberId: Long,
  val dateKey: String,
  val jalaliYear: Int,
  val jalaliMonth: Int,
  val jalaliDay: Int,
  val checkInMinute: Int? = null,
  val checkOutMinute: Int? = null,
  val status: String = MemberRecordStatus.PRESENT.name,
  val leaveHours: Double = 0.0,
  val leaveDays: Double = 0.0,
  val bonusRial: String = "0",
  val note: String = "",
  val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "member_special_dates")
data class MemberSpecialDateEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val memberId: Long,
  val dateKey: String,
  val jalaliYear: Int,
  val jalaliMonth: Int,
  val jalaliDay: Int,
  val title: String,
  val note: String = "",
  val createdAt: Long = System.currentTimeMillis(),
)

