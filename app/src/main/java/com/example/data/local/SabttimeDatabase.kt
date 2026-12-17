package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.local.dao.AttendanceDao
import com.example.data.local.dao.CalendarEventDao
import com.example.data.local.dao.LeaveDao
import com.example.data.local.dao.PrayerSettingsDao
import com.example.data.local.dao.SalaryDao
import com.example.data.local.dao.SupervisorDao
import com.example.data.local.dao.WorkShiftDao
import com.example.data.local.entity.AttendanceRecordEntity
import com.example.data.local.entity.CalendarEventEntity
import com.example.data.local.entity.CustomSalaryItemEntity
import com.example.data.local.entity.LeaveRecordEntity
import com.example.data.local.entity.MemberAttendanceEntity
import com.example.data.local.entity.MemberSpecialDateEntity
import com.example.data.local.entity.MonthlySalaryConfigEntity
import com.example.data.local.entity.PrayerSettingsEntity
import com.example.data.local.entity.TeamMemberEntity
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
    ],
  version = 3,
  exportSchema = false,
)
abstract class SabttimeDatabase : RoomDatabase() {
  abstract fun workShiftDao(): WorkShiftDao
  abstract fun attendanceDao(): AttendanceDao
  abstract fun leaveDao(): LeaveDao
  abstract fun salaryDao(): SalaryDao
  abstract fun calendarEventDao(): CalendarEventDao
  abstract fun prayerSettingsDao(): PrayerSettingsDao
  abstract fun supervisorDao(): SupervisorDao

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

    fun getInstance(context: Context): SabttimeDatabase {
      return INSTANCE
        ?: synchronized(this) {
          INSTANCE
            ?: Room.databaseBuilder(
                context.applicationContext,
                SabttimeDatabase::class.java,
                "sabttime_offline${com.example.core.edition.EditionConfig.storageSuffix}.db",
              )
              .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
              .build()
              .also { INSTANCE = it }
        }
    }
  }
}
