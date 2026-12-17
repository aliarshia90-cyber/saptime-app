package com.example.data.repository

import com.example.data.local.SabttimeDatabase
import com.example.data.local.entity.AttendanceRecordEntity
import com.example.data.local.entity.CalendarEventEntity
import com.example.data.local.entity.CustomSalaryItemEntity
import com.example.data.local.entity.LeaveRecordEntity
import com.example.data.local.entity.MonthlySalaryConfigEntity
import com.example.data.local.entity.PrayerSettingsEntity
import com.example.data.local.entity.WorkShiftEntity
import kotlinx.coroutines.flow.Flow

class SabttimeOfflineRepository(private val db: SabttimeDatabase) {
  private val shiftDao = db.workShiftDao()
  private val attendanceDao = db.attendanceDao()
  private val leaveDao = db.leaveDao()
  private val salaryDao = db.salaryDao()
  private val calendarEventDao = db.calendarEventDao()
  private val prayerDao = db.prayerSettingsDao()

  val allShifts: Flow<List<WorkShiftEntity>> = shiftDao.observeAllShifts()
  val allAttendance: Flow<List<AttendanceRecordEntity>> = attendanceDao.observeAllRecords()
  val allLeaves: Flow<List<LeaveRecordEntity>> = leaveDao.observeAllLeaves()
  val allSalaryConfigs: Flow<List<MonthlySalaryConfigEntity>> = salaryDao.observeAllMonthConfigs()
  val allCustomSalaryItems: Flow<List<CustomSalaryItemEntity>> = salaryDao.observeAllCustomItems()
  val allCalendarEvents: Flow<List<CalendarEventEntity>> = calendarEventDao.observeAllEvents()
  val prayerSettings: Flow<PrayerSettingsEntity?> = prayerDao.observeSettings()

  fun observeMonthAttendance(year: Int, month: Int): Flow<List<AttendanceRecordEntity>> =
    attendanceDao.observeMonthRecords(year, month)

  fun observeMonthLeaves(year: Int, month: Int): Flow<List<LeaveRecordEntity>> =
    leaveDao.observeMonthLeaves(year, month)

  fun observeSalaryConfig(monthKey: String): Flow<MonthlySalaryConfigEntity?> =
    salaryDao.observeMonthConfig(monthKey)

  fun observeCustomSalaryItems(monthKey: String): Flow<List<CustomSalaryItemEntity>> =
    salaryDao.observeCustomItems(monthKey)

  fun observeMonthEvents(year: Int, month: Int): Flow<List<CalendarEventEntity>> =
    calendarEventDao.observeMonthEvents(year, month)

  suspend fun ensureInitialDefaults() {
    if (shiftDao.countShifts() == 0) {
      shiftDao.upsertShift(
        WorkShiftEntity(
          name = "شیفت اداری استاندارد",
          startMinuteOfDay = 8 * 60,
          endMinuteOfDay = 16 * 60 + 20,
          breakAllowedMinutes = 30,
          graceLateMinutes = 10,
          isOvernight = false,
          isDefault = true,
        )
      )
    }
    if (prayerDao.getSettings() == null) {
      prayerDao.upsertSettings(PrayerSettingsEntity())
    }
  }

  suspend fun saveShift(shift: WorkShiftEntity): Long = shiftDao.upsertShift(shift)

  suspend fun setDefaultShift(shiftId: Long) = shiftDao.setDefaultShift(shiftId)

  suspend fun deleteShift(shiftId: Long) = shiftDao.deleteShift(shiftId)

  suspend fun getAttendance(dateKey: String): AttendanceRecordEntity? =
    attendanceDao.getByDateKey(dateKey)

  suspend fun saveAttendance(record: AttendanceRecordEntity) = attendanceDao.upsertRecord(record)

  suspend fun deleteAttendance(dateKey: String) = attendanceDao.deleteByDateKey(dateKey)

  suspend fun addLeave(leave: LeaveRecordEntity): Long = leaveDao.insertLeave(leave)

  suspend fun deleteLeave(leaveId: Long) = leaveDao.deleteLeave(leaveId)

  suspend fun getOrCreateSalaryConfig(
    monthKey: String,
    year: Int,
    month: Int,
  ): MonthlySalaryConfigEntity {
    salaryDao.getMonthConfig(monthKey)?.let { return it }
    val template = salaryDao.getLatestMonthConfig()
    val created =
      if (template != null) {
        template.copy(
          monthKey = monthKey,
          jalaliYear = year,
          jalaliMonth = month,
          manualOvertimeOverrideRial = "",
          bonus = "0",
          eidBonus = "0",
          missionAllowance = "0",
          updatedAt = System.currentTimeMillis(),
        )
      } else {
        MonthlySalaryConfigEntity(monthKey = monthKey, jalaliYear = year, jalaliMonth = month)
      }
    salaryDao.upsertMonthConfig(created)
    return created
  }

  suspend fun saveSalaryConfig(config: MonthlySalaryConfigEntity) =
    salaryDao.upsertMonthConfig(config)

  suspend fun addCustomSalaryItem(item: CustomSalaryItemEntity): Long =
    salaryDao.insertCustomItem(item)

  suspend fun deleteCustomSalaryItem(itemId: Long) = salaryDao.deleteCustomItem(itemId)

  suspend fun addCalendarEvent(event: CalendarEventEntity): Long =
    calendarEventDao.insertEvent(event)

  suspend fun deleteCalendarEvent(eventId: Long) = calendarEventDao.deleteEvent(eventId)

  suspend fun savePrayerSettings(settings: PrayerSettingsEntity) =
    prayerDao.upsertSettings(settings)

  // --- Supervisor Module ---
  private val supervisorDao = db.supervisorDao()

  val allTeamMembers: Flow<List<com.example.data.local.entity.TeamMemberEntity>> =
    supervisorDao.observeAllMembers()
  val allMemberAttendance: Flow<List<com.example.data.local.entity.MemberAttendanceEntity>> =
    supervisorDao.observeAllMemberRecords()
  val allMemberSpecialDates: Flow<List<com.example.data.local.entity.MemberSpecialDateEntity>> =
    supervisorDao.observeAllSpecialDates()

  suspend fun saveTeamMember(member: com.example.data.local.entity.TeamMemberEntity): Long =
    supervisorDao.upsertMember(member)

  suspend fun deleteTeamMember(memberId: Long) {
    supervisorDao.deleteRecordsForMember(memberId)
    supervisorDao.deleteSpecialDatesForMember(memberId)
    supervisorDao.deleteMember(memberId)
  }

  suspend fun getMemberRecordForDate(
    memberId: Long,
    dateKey: String,
  ): com.example.data.local.entity.MemberAttendanceEntity? =
    supervisorDao.getMemberRecordForDate(memberId, dateKey)

  suspend fun saveMemberAttendance(record: com.example.data.local.entity.MemberAttendanceEntity): Long =
    supervisorDao.upsertMemberRecord(record)

  suspend fun deleteMemberAttendance(recordId: Long) =
    supervisorDao.deleteMemberRecord(recordId)

  suspend fun addMemberSpecialDate(item: com.example.data.local.entity.MemberSpecialDateEntity): Long =
    supervisorDao.insertSpecialDate(item)

  suspend fun deleteMemberSpecialDate(itemId: Long) =
    supervisorDao.deleteSpecialDate(itemId)
}

