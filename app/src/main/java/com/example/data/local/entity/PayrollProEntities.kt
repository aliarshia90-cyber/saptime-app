package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class ThursdayMode(val id: String, val titleFa: String) {
  NORMAL("NORMAL", "روز کاری عادی"),
  HALF_DAY("HALF_DAY", "نیمه‌وقت"),
  HOLIDAY("HOLIDAY", "تعطیل"),
  CUSTOM("CUSTOM", "ساعت دلخواه");

  companion object {
    fun fromId(raw: String?): ThursdayMode =
      entries.firstOrNull { it.id == raw } ?: HALF_DAY
  }
}

enum class WeekdayPolicyStatus(val id: String, val titleFa: String) {
  WORKING("WORKING", "کاری"),
  HALF_DAY("HALF_DAY", "نیمه‌وقت"),
  HOLIDAY("HOLIDAY", "تعطیل");

  companion object {
    fun fromId(raw: String?): WeekdayPolicyStatus =
      entries.firstOrNull { it.id == raw } ?: WORKING
  }
}

enum class LoanStatus(val id: String, val titleFa: String) {
  ACTIVE("ACTIVE", "در حال بازپرداخت"),
  PAUSED("PAUSED", "متوقف موقت"),
  SETTLED("SETTLED", "تسویه شده");

  companion object {
    fun fromId(raw: String?): LoanStatus =
      entries.firstOrNull { it.id == raw } ?: ACTIVE
  }
}

/**
 * Flexible earnings & deductions master/per-period item.
 * All amounts are stored in **Rial** as exact decimal strings.
 */
@Entity(
  tableName = "payroll_items",
  indices = [
    Index(value = ["monthKey", "companyId", "employeeId", "isEarning"]),
    Index(value = ["monthKey", "companyId", "employeeId", "itemKey"], unique = true),
  ],
)
data class PayrollItemEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val monthKey: String,
  val companyId: Long? = null,
  val employeeId: Long? = null,
  val isEarning: Boolean,
  val itemKey: String,
  val titleFa: String,
  val isEnabled: Boolean = true,
  val amountRial: String = "0",
  val formulaExpr: String = "",
  val periodLabel: String = "ماهانه",
  val isInsurable: Boolean = false,
  val isTaxable: Boolean = false,
  val isAutoCalculated: Boolean = false,
  val note: String = "",
  val calcDetail: String = "",
  val revisionHistoryJson: String = "[]",
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
)

/**
 * Independent seniority (سنوات) calculation & payout history record.
 * [dedupKey] prevents duplicate payouts for the same employee + settlement period.
 */
@Entity(
  tableName = "seniority_records",
  indices = [Index(value = ["dedupKey"], unique = true)],
)
data class SeniorityRecordEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val dedupKey: String,
  val companyId: Long? = null,
  val employeeId: Long? = null,
  val employeeName: String,
  val startDateJalali: String,
  val asOfDateJalali: String,
  val baseDailyRateRial: String = "0",
  val yearsCount: Int = 0,
  val monthsCount: Int = 0,
  val daysCount: Int = 0,
  val calculatedAmountRial: String = "0",
  val paidAmountRial: String = "0",
  val isPaid: Boolean = false,
  val paidDateJalali: String = "",
  val manualOverrideReason: String = "",
  val calcDetail: String = "",
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
)

/**
 * Independent company loan entity. Amounts stored in **Rial**.
 */
@Entity(tableName = "company_loans")
data class LoanEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val companyId: Long? = null,
  val employeeId: Long? = null,
  val employeeName: String,
  val title: String = "وام شرکت",
  val principalRial: String = "0",
  val disbursementDateJalali: String = "",
  val totalInstallments: Int = 12,
  val installmentAmountRial: String = "0",
  val startDateJalali: String = "",
  val remainingBalanceRial: String = "0",
  val autoDeductInPayroll: Boolean = true,
  val status: String = LoanStatus.ACTIVE.name,
  val notes: String = "",
  val scheduleHistoryJson: String = "[]",
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
)

/**
 * Tracks every paid loan installment. [dedupKey] prevents duplicate auto/manual deduction
 * for the same loan + monthKey + installmentNumber.
 */
@Entity(
  tableName = "loan_installments",
  indices = [
    Index(value = ["loanId"]),
    Index(value = ["dedupKey"], unique = true),
  ],
)
data class LoanInstallmentEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val loanId: Long,
  val monthKey: String,
  val installmentNumber: Int,
  val amountRial: String,
  val paidDateJalali: String,
  val paymentType: String = "MANUAL", // AUTO_PAYROLL, MANUAL, EARLY_SETTLEMENT
  val dedupKey: String,
  val note: String = "",
  val createdAt: Long = System.currentTimeMillis(),
)

/**
 * Per-company work schedule, Thursday policy, overtime multipliers & company holidays.
 * Isolated per [companyId].
 */
@Entity(tableName = "company_work_policies")
data class CompanyWorkPolicyEntity(
  @PrimaryKey val companyId: Long,
  val companyName: String = "",
  val dailyRequiredMinutes: Int = 480,
  val weeklyRequiredMinutes: Int = 2640, // 44h
  val dayStatusesJson: String =
    """{"SAT":"WORKING","SUN":"WORKING","MON":"WORKING","TUE":"WORKING","WED":"WORKING","THU":"HALF_DAY","FRI":"HOLIDAY"}""",
  val thursdayMode: String = ThursdayMode.HALF_DAY.name,
  val thursdayStartMin: Int = 480, // 08:00
  val thursdayEndMin: Int = 720, // 12:00
  val thursdayRequiredMinutes: Int = 240, // 4h
  val thursdayOvertimeEnabled: Boolean = true,
  val thursdayAsHolidayWork: Boolean = false,
  val thursdayMultiplier: String = "1.4",
  val weekdayOvertimeMultiplier: String = "1.4",
  val holidayMultiplier: String = "1.4",
  val latePenaltyEnabled: Boolean = true,
  val underworkPenaltyEnabled: Boolean = true,
  val graceLateMinutes: Int = 10,
  val customHolidaysJson: String = "[]",
  val updatedAt: Long = System.currentTimeMillis(),
)
