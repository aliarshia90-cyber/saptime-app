package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class UserRole(val titleFa: String, val descriptionFa: String) {
  ADMIN(
    titleFa = "مدیر کل",
    descriptionFa = "مدیریت شرکت‌ها، دوره‌های حقوقی، قوانین، اعضا، اسنپ‌شات نهایی و گزارش‌های کلان",
  ),
  SUPERVISOR(
    titleFa = "سرپرست",
    descriptionFa = "مدیریت حضور و غیاب، مرخصی، مأموریت و گزارش‌های تیم زیرمجموعه",
  ),
  EMPLOYEE(
    titleFa = "کارمند",
    descriptionFa = "مشاهده و ثبت تردد شخصی، مرخصی، مأموریت، تقویم و فیش حقوقی",
  );

  companion object {
    fun fromName(raw: String?): UserRole = entries.firstOrNull { it.name == raw } ?: EMPLOYEE
  }
}

enum class PayrollPeriodType(val titleFa: String) {
  MONTHLY("ماهانه استاندارد"),
  CUSTOM("سفارشی (دوره متغیر)"),
}

enum class PayrollPeriodStatus(val titleFa: String) {
  OPEN("باز / قابل ویرایش"),
  FINALIZED("نهایی‌شده / قفل‌شده"),
}

@Entity(tableName = "companies")
data class CompanyEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val name: String,
  val economicCode: String = "",
  val address: String = "",
  val phone: String = "",
  val defaultCutoffDay: Int = 31,
  val defaultStandardHours: String = "220",
  val isActive: Boolean = true,
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "user_profiles")
data class UserProfileEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val displayName: String,
  val role: String = UserRole.EMPLOYEE.name,
  val companyId: Long? = null,
  val linkedMemberId: Long? = null,
  val isActive: Boolean = false,
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "payroll_periods",
  indices = [Index(value = ["jalaliYear", "jalaliMonth", "companyId"])],
)
data class PayrollPeriodEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val companyId: Long? = null,
  val title: String,
  val periodType: String = PayrollPeriodType.MONTHLY.name,
  val jalaliYear: Int,
  val jalaliMonth: Int,
  val startDateKey: String,
  val endDateKey: String,
  // 6 configurable parameters for CUSTOM payroll periods
  val startDayOfMonth: Int = 1,
  val endDayOfMonth: Int = 30,
  val cutoffDay: Int = 30,
  val standardMonthlyHours: String = "220",
  val workingDaysCount: Int = 26,
  val includeFridaysAsHolidayWork: Boolean = true,
  val adjustEsfandLeapYear: Boolean = true,
  val status: String = PayrollPeriodStatus.OPEN.name,
  val finalizedAt: Long? = null,
  val finalizedByRole: String = "",
  val notes: String = "",
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "payroll_snapshots",
  indices = [Index(value = ["monthKey", "employeeId"])],
)
data class PayrollSnapshotEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val periodId: Long? = null,
  val companyId: Long? = null,
  val companyName: String = "",
  val employeeId: Long? = null,
  val employeeName: String = "",
  val monthKey: String,
  val periodTitle: String,
  val baseSalaryRial: String,
  val regularHours: String,
  val overtimeHours: String,
  val holidayWorkHours: String,
  val missionDays: Int = 0,
  val grossPayRial: String,
  val totalDeductionsRial: String,
  val netPayRial: String,
  val breakdownJson: String,
  val finalizedByRole: String = "",
  val finalizedAt: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "labor_law_rules",
  indices = [Index(value = ["ruleKey"], unique = true)],
)
data class LaborLawRuleEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val ruleKey: String,
  val titleFa: String,
  val valueStr: String = "",
  val unitFa: String = "",
  val sourceTitle: String = "",
  val sourceUrl: String = "",
  val effectiveDateJalali: String = "",
  val isActive: Boolean = false,
  val needsLegalReview: Boolean = true,
  val notes: String = "",
  val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "audit_logs")
data class AuditLogEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val action: String,
  val actorRole: String,
  val targetType: String,
  val targetId: String = "",
  val summary: String,
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "news_sources",
  indices = [Index(value = ["feedUrl"], unique = true)],
)
data class NewsSourceEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val title: String,
  val feedUrl: String,
  val categoryId: String = "labor_law",
  val isEnabled: Boolean = true,
  val isUserAdded: Boolean = true,
  val lastFetchedAt: Long = 0L,
  val lastStatusMessage: String = "",
)

@Entity(
  tableName = "news_articles",
  indices = [Index(value = ["dedupKey"], unique = true), Index(value = ["publishedAt"])],
)
data class NewsArticleEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val dedupKey: String,
  val sourceId: Long,
  val sourceTitle: String,
  val title: String,
  val summary: String,
  val contentText: String,
  val linkUrl: String,
  val imageUrl: String = "",
  val categoryId: String = "labor_law",
  val publishedAt: Long = 0L,
  val fetchedAt: Long = System.currentTimeMillis(),
  val isBookmarked: Boolean = false,
  val isRead: Boolean = false,
)
