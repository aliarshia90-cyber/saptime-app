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
import com.example.data.local.dao.WorkShiftDao
import com.example.data.local.entity.AttendanceRecordEntity
import com.example.data.local.entity.CalendarEventEntity
import com.example.data.local.entity.CustomSalaryItemEntity
import com.example.data.local.entity.LeaveRecordEntity
import com.example.data.local.entity.MonthlySalaryConfigEntity
import com.example.data.local.entity.PrayerSettingsEntity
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
    ],
  version = 2,
  exportSchema = false,
)
abstract class SabttimeDatabase : RoomDatabase() {
  abstract fun workShiftDao(): WorkShiftDao
  abstract fun attendanceDao(): AttendanceDao
  abstract fun leaveDao(): LeaveDao
  abstract fun salaryDao(): SalaryDao
  abstract fun calendarEventDao(): CalendarEventDao
  abstract fun prayerSettingsDao(): PrayerSettingsDao

  companion object {
    @Volatile private var INSTANCE: SabttimeDatabase? = null

    val MIGRATION_1_2: Migration =
      object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            "ALTER TABLE monthly_salary_configs ADD COLUMN maritalAllowance TEXT NOT NULL DEFAULT '5000000'"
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

    fun getInstance(context: Context): SabttimeDatabase {
      return INSTANCE
        ?: synchronized(this) {
          INSTANCE
            ?: Room.databaseBuilder(
                context.applicationContext,
                SabttimeDatabase::class.java,
                "sabttime_offline.db",
              )
              .addMigrations(MIGRATION_1_2)
              .build()
              .also { INSTANCE = it }
        }
    }
  }
}
