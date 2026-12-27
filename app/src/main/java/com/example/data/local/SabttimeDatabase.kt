package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.local.dao.AttendanceDao
import com.example.data.local.dao.AuditLogDao
import com.example.data.local.dao.CalendarEventDao
import com.example.data.local.dao.CompanyDao
import com.example.data.local.dao.CompanyWorkPolicyDao
import com.example.data.local.dao.LeaveDao
import com.example.data.local.dao.LoanDao
import com.example.data.local.dao.NewsDao
import com.example.data.local.dao.PayrollEnterpriseDao
import com.example.data.local.dao.PayrollItemDao
import com.example.data.local.dao.PrayerSettingsDao
import com.example.data.local.dao.SalaryDao
import com.example.data.local.dao.SeniorityDao
import com.example.data.local.dao.SupervisorDao
import com.example.data.local.dao.UserProfileDao
import com.example.data.local.dao.WorkShiftDao
import com.example.data.local.entity.AttendanceRecordEntity
import com.example.data.local.entity.AuditLogEntity
import com.example.data.local.entity.CalendarEventEntity
import com.example.data.local.entity.CompanyEntity
import com.example.data.local.entity.CompanyWorkPolicyEntity
import com.example.data.local.entity.CustomSalaryItemEntity
import com.example.data.local.entity.LaborLawRuleEntity
import com.example.data.local.entity.LeaveRecordEntity
import com.example.data.local.entity.LoanEntity
import com.example.data.local.entity.LoanInstallmentEntity
import com.example.data.local.entity.MemberAttendanceEntity
import com.example.data.local.entity.MemberSpecialDateEntity
import com.example.data.local.entity.MonthlySalaryConfigEntity
import com.example.data.local.entity.NewsArticleEntity
import com.example.data.local.entity.NewsSourceEntity
import com.example.data.local.entity.PayrollItemEntity
import com.example.data.local.entity.PayrollPeriodEntity
import com.example.data.local.entity.PayrollSnapshotEntity
import com.example.data.local.entity.PrayerSettingsEntity
import com.example.data.local.entity.SeniorityRecordEntity
import com.example.data.local.entity.TeamMemberEntity
import com.example.data.local.entity.UserProfileEntity
import com.example.data.local.entity.WorkShiftEntity

@Database(
  entities =
    [
      WorkShiftEntity::class,
      AttendanceRecordEntity::class,
      LeaveRecordEntity::class,
      MonthlySalaryConfigEntity::class,
      CustomSalaryItemEntity::class,
      CalendarEventEntity::class,
      PrayerSettingsEntity::class,
      TeamMemberEntity::class,
      MemberAttendanceEntity::class,
      MemberSpecialDateEntity::class,
      CompanyEntity::class,
      UserProfileEntity::class,
      PayrollPeriodEntity::class,
      PayrollSnapshotEntity::class,
      LaborLawRuleEntity::class,
      AuditLogEntity::class,
      NewsSourceEntity::class,
      NewsArticleEntity::class,
      PayrollItemEntity::class,
      SeniorityRecordEntity::class,
      LoanEntity::class,
      LoanInstallmentEntity::class,
      CompanyWorkPolicyEntity::class,
    ],
  version = 5,
  exportSchema = true,
)
abstract class SabttimeDatabase : RoomDatabase() {
  abstract fun workShiftDao(): WorkShiftDao
  abstract fun attendanceDao(): AttendanceDao
  abstract fun leaveDao(): LeaveDao
  abstract fun salaryDao(): SalaryDao
  abstract fun calendarEventDao(): CalendarEventDao
  abstract fun prayerSettingsDao(): PrayerSettingsDao
  abstract fun supervisorDao(): SupervisorDao
  abstract fun companyDao(): CompanyDao
  abstract fun userProfileDao(): UserProfileDao
  abstract fun payrollEnterpriseDao(): PayrollEnterpriseDao
  abstract fun auditLogDao(): AuditLogDao
  abstract fun newsDao(): NewsDao
  abstract fun payrollItemDao(): PayrollItemDao
  abstract fun seniorityDao(): SeniorityDao
  abstract fun loanDao(): LoanDao
  abstract fun companyWorkPolicyDao(): CompanyWorkPolicyDao

  companion object {
    @Volatile private var INSTANCE: SabttimeDatabase? = null

    val MIGRATION_1_2: Migration =
      object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            "ALTER TABLE monthly_salary_configs ADD COLUMN maritalAllowance TEXT NOT NULL DEFAULT '0'"
          )
          db.execSQL(
            "ALTER TABLE monthly_salary_configs ADD COLUMN useCustomOvertimeRate INTEGER NOT NULL DEFAULT 0"
          )
          db.execSQL(
            "ALTER TABLE monthly_salary_configs ADD COLUMN customOvertimeRateRial TEXT NOT NULL DEFAULT '0'"
          )
          db.execSQL(
            "ALTER TABLE prayer_settings ADD COLUMN customAzanUri TEXT NOT NULL DEFAULT ''"
          )
          db.execSQL(
            "ALTER TABLE prayer_settings ADD COLUMN customAzanName TEXT NOT NULL DEFAULT ''"
          )
        }
      }

    val MIGRATION_2_3: Migration =
      object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `team_members` (
              `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
              `fullName` TEXT NOT NULL,
              `degree` TEXT NOT NULL DEFAULT '',
              `roleTitle` TEXT NOT NULL DEFAULT '',
              `age` INTEGER NOT NULL DEFAULT 28,
              `baseSalaryRial` TEXT NOT NULL DEFAULT '120000000',
              `housingAllowanceRial` TEXT NOT NULL DEFAULT '9000000',
              `foodAllowanceRial` TEXT NOT NULL DEFAULT '14000000',
              `childAllowanceRial` TEXT NOT NULL DEFAULT '0',
              `maritalAllowanceRial` TEXT NOT NULL DEFAULT '0',
              `overtimeHourlyRateRial` TEXT NOT NULL DEFAULT '700000',
              `bonusRial` TEXT NOT NULL DEFAULT '0',
              `otherBenefitsRial` TEXT NOT NULL DEFAULT '0',
              `defaultCheckInMinute` INTEGER NOT NULL DEFAULT 480,
              `defaultCheckOutMinute` INTEGER NOT NULL DEFAULT 960,
              `ratingPoints` INTEGER NOT NULL DEFAULT 80,
              `ratingNote` TEXT NOT NULL DEFAULT '',
              `createdAt` INTEGER NOT NULL DEFAULT 0,
              `updatedAt` INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
          )
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `member_attendance_records` (
              `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
              `memberId` INTEGER NOT NULL,
              `dateKey` TEXT NOT NULL,
              `jalaliYear` INTEGER NOT NULL,
              `jalaliMonth` INTEGER NOT NULL,
              `jalaliDay` INTEGER NOT NULL,
              `checkInMinute` INTEGER,
              `checkOutMinute` INTEGER,
              `status` TEXT NOT NULL DEFAULT 'PRESENT',
              `leaveHours` REAL NOT NULL DEFAULT 0.0,
              `leaveDays` REAL NOT NULL DEFAULT 0.0,
              `bonusRial` TEXT NOT NULL DEFAULT '0',
              `note` TEXT NOT NULL DEFAULT '',
              `updatedAt` INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
          )
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `member_special_dates` (
              `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
              `memberId` INTEGER NOT NULL,
              `dateKey` TEXT NOT NULL,
              `jalaliYear` INTEGER NOT NULL,
              `jalaliMonth` INTEGER NOT NULL,
              `jalaliDay` INTEGER NOT NULL,
              `title` TEXT NOT NULL,
              `note` TEXT NOT NULL DEFAULT '',
              `createdAt` INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
          )
        }
      }

    val MIGRATION_3_4: Migration =
      object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL("ALTER TABLE attendance_records ADD COLUMN companyId INTEGER")
          db.execSQL("ALTER TABLE attendance_records ADD COLUMN employeeId INTEGER")
          db.execSQL("ALTER TABLE monthly_salary_configs ADD COLUMN companyId INTEGER")
          db.execSQL("ALTER TABLE monthly_salary_configs ADD COLUMN periodId INTEGER")
          db.execSQL("ALTER TABLE team_members ADD COLUMN companyId INTEGER")
          db.execSQL("ALTER TABLE team_members ADD COLUMN supervisorId INTEGER")
          db.execSQL("ALTER TABLE team_members ADD COLUMN role TEXT NOT NULL DEFAULT 'EMPLOYEE'")

          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `companies` (
              `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
              `name` TEXT NOT NULL,
              `economicCode` TEXT NOT NULL,
              `address` TEXT NOT NULL,
              `phone` TEXT NOT NULL,
              `defaultCutoffDay` INTEGER NOT NULL,
              `defaultStandardHours` TEXT NOT NULL,
              `isActive` INTEGER NOT NULL,
              `createdAt` INTEGER NOT NULL,
              `updatedAt` INTEGER NOT NULL
            )
            """.trimIndent()
          )
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `user_profiles` (
              `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
              `displayName` TEXT NOT NULL,
              `role` TEXT NOT NULL,
              `companyId` INTEGER,
              `linkedMemberId` INTEGER,
              `isActive` INTEGER NOT NULL,
              `createdAt` INTEGER NOT NULL
            )
            """.trimIndent()
          )
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `payroll_periods` (
              `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
              `companyId` INTEGER,
              `title` TEXT NOT NULL,
              `periodType` TEXT NOT NULL,
              `jalaliYear` INTEGER NOT NULL,
              `jalaliMonth` INTEGER NOT NULL,
              `startDateKey` TEXT NOT NULL,
              `endDateKey` TEXT NOT NULL,
              `startDayOfMonth` INTEGER NOT NULL,
              `endDayOfMonth` INTEGER NOT NULL,
              `cutoffDay` INTEGER NOT NULL,
              `standardMonthlyHours` TEXT NOT NULL,
              `workingDaysCount` INTEGER NOT NULL,
              `includeFridaysAsHolidayWork` INTEGER NOT NULL,
              `adjustEsfandLeapYear` INTEGER NOT NULL,
              `status` TEXT NOT NULL,
              `finalizedAt` INTEGER,
              `finalizedByRole` TEXT NOT NULL,
              `notes` TEXT NOT NULL,
              `createdAt` INTEGER NOT NULL
            )
            """.trimIndent()
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_payroll_periods_jalaliYear_jalaliMonth_companyId` ON `payroll_periods` (`jalaliYear`, `jalaliMonth`, `companyId`)"
          )
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `payroll_snapshots` (
              `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
              `periodId` INTEGER,
              `companyId` INTEGER,
              `companyName` TEXT NOT NULL,
              `employeeId` INTEGER,
              `employeeName` TEXT NOT NULL,
              `monthKey` TEXT NOT NULL,
              `periodTitle` TEXT NOT NULL,
              `baseSalaryRial` TEXT NOT NULL,
              `regularHours` TEXT NOT NULL,
              `overtimeHours` TEXT NOT NULL,
              `holidayWorkHours` TEXT NOT NULL,
              `missionDays` INTEGER NOT NULL,
              `grossPayRial` TEXT NOT NULL,
              `totalDeductionsRial` TEXT NOT NULL,
              `netPayRial` TEXT NOT NULL,
              `breakdownJson` TEXT NOT NULL,
              `finalizedByRole` TEXT NOT NULL,
              `finalizedAt` INTEGER NOT NULL
            )
            """.trimIndent()
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_payroll_snapshots_monthKey_employeeId` ON `payroll_snapshots` (`monthKey`, `employeeId`)"
          )
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `labor_law_rules` (
              `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
              `ruleKey` TEXT NOT NULL,
              `titleFa` TEXT NOT NULL,
              `valueStr` TEXT NOT NULL,
              `unitFa` TEXT NOT NULL,
              `sourceTitle` TEXT NOT NULL,
              `sourceUrl` TEXT NOT NULL,
              `effectiveDateJalali` TEXT NOT NULL,
              `isActive` INTEGER NOT NULL,
              `needsLegalReview` INTEGER NOT NULL,
              `notes` TEXT NOT NULL,
              `updatedAt` INTEGER NOT NULL
            )
            """.trimIndent()
          )
          db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_labor_law_rules_ruleKey` ON `labor_law_rules` (`ruleKey`)"
          )
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `audit_logs` (
              `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
              `action` TEXT NOT NULL,
              `actorRole` TEXT NOT NULL,
              `targetType` TEXT NOT NULL,
              `targetId` TEXT NOT NULL,
              `summary` TEXT NOT NULL,
              `createdAt` INTEGER NOT NULL
            )
            """.trimIndent()
          )
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `news_sources` (
              `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
              `title` TEXT NOT NULL,
              `feedUrl` TEXT NOT NULL,
              `categoryId` TEXT NOT NULL,
              `isEnabled` INTEGER NOT NULL,
              `isUserAdded` INTEGER NOT NULL,
              `lastFetchedAt` INTEGER NOT NULL,
              `lastStatusMessage` TEXT NOT NULL
            )
            """.trimIndent()
          )
          db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_news_sources_feedUrl` ON `news_sources` (`feedUrl`)"
          )
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `news_articles` (
              `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
              `dedupKey` TEXT NOT NULL,
              `sourceId` INTEGER NOT NULL,
              `sourceTitle` TEXT NOT NULL,
              `title` TEXT NOT NULL,
              `summary` TEXT NOT NULL,
              `contentText` TEXT NOT NULL,
              `linkUrl` TEXT NOT NULL,
              `imageUrl` TEXT NOT NULL,
              `categoryId` TEXT NOT NULL,
              `publishedAt` INTEGER NOT NULL,
              `fetchedAt` INTEGER NOT NULL,
              `isBookmarked` INTEGER NOT NULL,
              `isRead` INTEGER NOT NULL
            )
            """.trimIndent()
          )
          db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_news_articles_dedupKey` ON `news_articles` (`dedupKey`)"
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_news_articles_publishedAt` ON `news_articles` (`publishedAt`)"
          )
        }
      }

    val MIGRATION_4_5: Migration =
      object : Migration(4, 5) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `payroll_items` (
              `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
              `monthKey` TEXT NOT NULL,
              `companyId` INTEGER,
              `employeeId` INTEGER,
              `isEarning` INTEGER NOT NULL,
              `itemKey` TEXT NOT NULL,
              `titleFa` TEXT NOT NULL,
              `isEnabled` INTEGER NOT NULL,
              `amountRial` TEXT NOT NULL,
              `formulaExpr` TEXT NOT NULL,
              `periodLabel` TEXT NOT NULL,
              `isInsurable` INTEGER NOT NULL,
              `isTaxable` INTEGER NOT NULL,
              `isAutoCalculated` INTEGER NOT NULL,
              `note` TEXT NOT NULL,
              `calcDetail` TEXT NOT NULL,
              `revisionHistoryJson` TEXT NOT NULL,
              `createdAt` INTEGER NOT NULL,
              `updatedAt` INTEGER NOT NULL
            )
            """.trimIndent()
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_payroll_items_monthKey_companyId_employeeId_isEarning` ON `payroll_items` (`monthKey`, `companyId`, `employeeId`, `isEarning`)"
          )
          db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_payroll_items_monthKey_companyId_employeeId_itemKey` ON `payroll_items` (`monthKey`, `companyId`, `employeeId`, `itemKey`)"
          )
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `seniority_records` (
              `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
              `dedupKey` TEXT NOT NULL,
              `companyId` INTEGER,
              `employeeId` INTEGER,
              `employeeName` TEXT NOT NULL,
              `startDateJalali` TEXT NOT NULL,
              `asOfDateJalali` TEXT NOT NULL,
              `baseDailyRateRial` TEXT NOT NULL,
              `yearsCount` INTEGER NOT NULL,
              `monthsCount` INTEGER NOT NULL,
              `daysCount` INTEGER NOT NULL,
              `calculatedAmountRial` TEXT NOT NULL,
              `paidAmountRial` TEXT NOT NULL,
              `isPaid` INTEGER NOT NULL,
              `paidDateJalali` TEXT NOT NULL,
              `manualOverrideReason` TEXT NOT NULL,
              `calcDetail` TEXT NOT NULL,
              `createdAt` INTEGER NOT NULL,
              `updatedAt` INTEGER NOT NULL
            )
            """.trimIndent()
          )
          db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_seniority_records_dedupKey` ON `seniority_records` (`dedupKey`)"
          )
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `company_loans` (
              `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
              `companyId` INTEGER,
              `employeeId` INTEGER,
              `employeeName` TEXT NOT NULL,
              `title` TEXT NOT NULL,
              `principalRial` TEXT NOT NULL,
              `disbursementDateJalali` TEXT NOT NULL,
              `totalInstallments` INTEGER NOT NULL,
              `installmentAmountRial` TEXT NOT NULL,
              `startDateJalali` TEXT NOT NULL,
              `remainingBalanceRial` TEXT NOT NULL,
              `autoDeductInPayroll` INTEGER NOT NULL,
              `status` TEXT NOT NULL,
              `notes` TEXT NOT NULL,
              `scheduleHistoryJson` TEXT NOT NULL,
              `createdAt` INTEGER NOT NULL,
              `updatedAt` INTEGER NOT NULL
            )
            """.trimIndent()
          )
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `loan_installments` (
              `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
              `loanId` INTEGER NOT NULL,
              `monthKey` TEXT NOT NULL,
              `installmentNumber` INTEGER NOT NULL,
              `amountRial` TEXT NOT NULL,
              `paidDateJalali` TEXT NOT NULL,
              `paymentType` TEXT NOT NULL,
              `dedupKey` TEXT NOT NULL,
              `note` TEXT NOT NULL,
              `createdAt` INTEGER NOT NULL
            )
            """.trimIndent()
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_loan_installments_loanId` ON `loan_installments` (`loanId`)"
          )
          db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_loan_installments_dedupKey` ON `loan_installments` (`dedupKey`)"
          )
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `company_work_policies` (
              `companyId` INTEGER NOT NULL,
              `companyName` TEXT NOT NULL,
              `dailyRequiredMinutes` INTEGER NOT NULL,
              `weeklyRequiredMinutes` INTEGER NOT NULL,
              `dayStatusesJson` TEXT NOT NULL,
              `thursdayMode` TEXT NOT NULL,
              `thursdayStartMin` INTEGER NOT NULL,
              `thursdayEndMin` INTEGER NOT NULL,
              `thursdayRequiredMinutes` INTEGER NOT NULL,
              `thursdayOvertimeEnabled` INTEGER NOT NULL,
              `thursdayAsHolidayWork` INTEGER NOT NULL,
              `thursdayMultiplier` TEXT NOT NULL,
              `weekdayOvertimeMultiplier` TEXT NOT NULL,
              `holidayMultiplier` TEXT NOT NULL,
              `latePenaltyEnabled` INTEGER NOT NULL,
              `underworkPenaltyEnabled` INTEGER NOT NULL,
              `graceLateMinutes` INTEGER NOT NULL,
              `customHolidaysJson` TEXT NOT NULL,
              `updatedAt` INTEGER NOT NULL,
              PRIMARY KEY(`companyId`)
            )
            """.trimIndent()
          )
        }
      }

    fun getInstance(context: Context): SabttimeDatabase {
      return INSTANCE
        ?: synchronized(this) {
          INSTANCE
            ?: Room.databaseBuilder(
                context.applicationContext,
                SabttimeDatabase::class.java,
                "sabttime_offline${com.example.core.edition.EditionConfig.storageSuffix}.db",
              )
              .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
              .build()
              .also { INSTANCE = it }
        }
    }
  }
}
