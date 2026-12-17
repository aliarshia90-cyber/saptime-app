package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.local.entity.AttendanceRecordEntity
import com.example.data.local.entity.CalendarEventEntity
import com.example.data.local.entity.CustomSalaryItemEntity
import com.example.data.local.entity.LeaveRecordEntity
import com.example.data.local.entity.MonthlySalaryConfigEntity
import com.example.data.local.entity.PrayerSettingsEntity
import com.example.data.local.entity.WorkShiftEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkShiftDao {
  @Query("SELECT * FROM work_shifts ORDER BY isDefault DESC, id ASC")
  fun observeAllShifts(): Flow<List<WorkShiftEntity>>

  @Query("SELECT COUNT(*) FROM work_shifts")
  suspend fun countShifts(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertShift(shift: WorkShiftEntity): Long

  @Query("UPDATE work_shifts SET isDefault = CASE WHEN id = :shiftId THEN 1 ELSE 0 END")
  suspend fun setDefaultShift(shiftId: Long)

  @Query("DELETE FROM work_shifts WHERE id = :shiftId")
  suspend fun deleteShift(shiftId: Long)

  @Query("DELETE FROM work_shifts")
  suspend fun clearAll()
}

@Dao
interface AttendanceDao {
  @Query("SELECT * FROM attendance_records ORDER BY dateKey DESC")
  fun observeAllRecords(): Flow<List<AttendanceRecordEntity>>

  @Query("SELECT * FROM attendance_records WHERE jalaliYear = :year AND jalaliMonth = :month ORDER BY jalaliDay DESC")
  fun observeMonthRecords(year: Int, month: Int): Flow<List<AttendanceRecordEntity>>

  @Query("SELECT * FROM attendance_records WHERE dateKey = :dateKey LIMIT 1")
  suspend fun getByDateKey(dateKey: String): AttendanceRecordEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertRecord(record: AttendanceRecordEntity)

  @Query("DELETE FROM attendance_records WHERE dateKey = :dateKey")
  suspend fun deleteByDateKey(dateKey: String)

  @Query("DELETE FROM attendance_records")
  suspend fun clearAll()
}

@Dao
interface LeaveDao {
  @Query("SELECT * FROM leave_records ORDER BY dateKey DESC, id DESC")
  fun observeAllLeaves(): Flow<List<LeaveRecordEntity>>

  @Query("SELECT * FROM leave_records WHERE jalaliYear = :year AND jalaliMonth = :month ORDER BY jalaliDay DESC, id DESC")
  fun observeMonthLeaves(year: Int, month: Int): Flow<List<LeaveRecordEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertLeave(leave: LeaveRecordEntity): Long

  @Query("DELETE FROM leave_records WHERE id = :leaveId")
  suspend fun deleteLeave(leaveId: Long)

  @Query("DELETE FROM leave_records")
  suspend fun clearAll()
}

@Dao
interface SalaryDao {
  @Query("SELECT * FROM monthly_salary_configs WHERE monthKey = :monthKey LIMIT 1")
  fun observeMonthConfig(monthKey: String): Flow<MonthlySalaryConfigEntity?>

  @Query("SELECT * FROM monthly_salary_configs ORDER BY monthKey DESC")
  fun observeAllMonthConfigs(): Flow<List<MonthlySalaryConfigEntity>>

  @Query("SELECT * FROM monthly_salary_configs WHERE monthKey = :monthKey LIMIT 1")
  suspend fun getMonthConfig(monthKey: String): MonthlySalaryConfigEntity?

  @Query("SELECT * FROM monthly_salary_configs ORDER BY monthKey DESC LIMIT 1")
  suspend fun getLatestMonthConfig(): MonthlySalaryConfigEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertMonthConfig(config: MonthlySalaryConfigEntity)

  @Query("SELECT * FROM custom_salary_items WHERE monthKey = :monthKey ORDER BY isBenefit DESC, id ASC")
  fun observeCustomItems(monthKey: String): Flow<List<CustomSalaryItemEntity>>

  @Query("SELECT * FROM custom_salary_items ORDER BY monthKey DESC, id ASC")
  fun observeAllCustomItems(): Flow<List<CustomSalaryItemEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertCustomItem(item: CustomSalaryItemEntity): Long

  @Query("DELETE FROM custom_salary_items WHERE id = :itemId")
  suspend fun deleteCustomItem(itemId: Long)

  @Query("DELETE FROM monthly_salary_configs")
  suspend fun clearConfigs()

  @Query("DELETE FROM custom_salary_items")
  suspend fun clearCustomItems()
}

@Dao
interface CalendarEventDao {
  @Query("SELECT * FROM calendar_events WHERE jalaliYear = :year AND jalaliMonth = :month ORDER BY jalaliDay ASC, id ASC")
  fun observeMonthEvents(year: Int, month: Int): Flow<List<CalendarEventEntity>>

  @Query("SELECT * FROM calendar_events ORDER BY dateKey DESC, id DESC")
  fun observeAllEvents(): Flow<List<CalendarEventEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertEvent(event: CalendarEventEntity): Long

  @Query("DELETE FROM calendar_events WHERE id = :eventId")
  suspend fun deleteEvent(eventId: Long)

  @Query("DELETE FROM calendar_events")
  suspend fun clearAll()
}

@Dao
interface PrayerSettingsDao {
  @Query("SELECT * FROM prayer_settings WHERE id = 1 LIMIT 1")
  fun observeSettings(): Flow<PrayerSettingsEntity?>

  @Query("SELECT * FROM prayer_settings WHERE id = 1 LIMIT 1")
  suspend fun getSettings(): PrayerSettingsEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertSettings(settings: PrayerSettingsEntity)

  @Query("DELETE FROM prayer_settings")
  suspend fun clearAll()
}

@Dao
interface SupervisorDao {
  @Query("SELECT * FROM team_members ORDER BY id ASC")
  fun observeAllMembers(): Flow<List<com.example.data.local.entity.TeamMemberEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertMember(member: com.example.data.local.entity.TeamMemberEntity): Long

  @Query("DELETE FROM team_members WHERE id = :memberId")
  suspend fun deleteMember(memberId: Long)

  @Query("DELETE FROM team_members")
  suspend fun clearMembers()

  @Query("SELECT * FROM member_attendance_records ORDER BY dateKey DESC, id DESC")
  fun observeAllMemberRecords(): Flow<List<com.example.data.local.entity.MemberAttendanceEntity>>

  @Query("SELECT * FROM member_attendance_records WHERE memberId = :memberId AND dateKey = :dateKey LIMIT 1")
  suspend fun getMemberRecordForDate(
    memberId: Long,
    dateKey: String,
  ): com.example.data.local.entity.MemberAttendanceEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertMemberRecord(record: com.example.data.local.entity.MemberAttendanceEntity): Long

  @Query("DELETE FROM member_attendance_records WHERE id = :recordId")
  suspend fun deleteMemberRecord(recordId: Long)

  @Query("DELETE FROM member_attendance_records WHERE memberId = :memberId")
  suspend fun deleteRecordsForMember(memberId: Long)

  @Query("DELETE FROM member_attendance_records")
  suspend fun clearMemberRecords()

  @Query("SELECT * FROM member_special_dates ORDER BY dateKey DESC, id DESC")
  fun observeAllSpecialDates(): Flow<List<com.example.data.local.entity.MemberSpecialDateEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertSpecialDate(item: com.example.data.local.entity.MemberSpecialDateEntity): Long

  @Query("DELETE FROM member_special_dates WHERE id = :itemId")
  suspend fun deleteSpecialDate(itemId: Long)

  @Query("DELETE FROM member_special_dates WHERE memberId = :memberId")
  suspend fun deleteSpecialDatesForMember(memberId: Long)

  @Query("DELETE FROM member_special_dates")
  suspend fun clearSpecialDates()
}

