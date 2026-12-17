package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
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
  version = 1,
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

    fun getInstance(context: Context): SabttimeDatabase {
      return INSTANCE
        ?: synchronized(this) {
          INSTANCE
            ?: Room.databaseBuilder(
                context.applicationContext,
                SabttimeDatabase::class.java,
                "sabttime_offline.db",
              )
              .build()
              .also { INSTANCE = it }
        }
    }
  }
}
