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
    if (userProfileDao.count() == 0) {
      userProfileDao.upsert(
        com.example.data.local.entity.UserProfileEntity(
          displayName = "کاربر اصلی",
          role = com.example.data.local.entity.UserRole.ADMIN.name,
          isActive = true,
        )
      )
    }
    if (newsDao.countSources() == 0) {
      seedBuiltInNewsSources()
    }
  }

  suspend fun seedBuiltInNewsSources() {
    com.example.core.news.DefaultNewsSources.builtInSources.forEach { src ->
      newsDao.insertSourceIgnore(src)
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

  // --- Enterprise HR, Payroll Periods, Snapshots, Rules, Audit & News ---
  private val companyDao = db.companyDao()
  private val userProfileDao = db.userProfileDao()
  private val payrollEnterpriseDao = db.payrollEnterpriseDao()
  private val auditLogDao = db.auditLogDao()
  private val newsDao = db.newsDao()

  val allCompanies = companyDao.observeAll()
  val allUserProfiles = userProfileDao.observeAll()
  val activeUserProfile = userProfileDao.observeActive()
  val allPayrollPeriods = payrollEnterpriseDao.observeAllPeriods()
  val allPayrollSnapshots = payrollEnterpriseDao.observeAllSnapshots()
  val allLaborLawRules = payrollEnterpriseDao.observeAllRules()
  val recentAuditLogs = auditLogDao.observeRecent()
  val allNewsSources = newsDao.observeSources()
  val allNewsArticles = newsDao.observeAllArticles()
  val bookmarkedNewsArticles = newsDao.observeBookmarked()

  suspend fun saveCompany(company: com.example.data.local.entity.CompanyEntity): Long =
    companyDao.upsert(company)

  suspend fun deleteCompany(id: Long) = companyDao.delete(id)

  suspend fun getCompanyById(id: Long) = companyDao.getById(id)

  suspend fun saveUserProfile(profile: com.example.data.local.entity.UserProfileEntity): Long =
    userProfileDao.upsert(profile)

  suspend fun setActiveUserProfile(id: Long) = userProfileDao.setActive(id)

  suspend fun deleteUserProfile(id: Long) = userProfileDao.delete(id)

  suspend fun getAllPayrollPeriodsList() = payrollEnterpriseDao.getAllPeriodsList()

  suspend fun getPayrollPeriodForMonth(year: Int, month: Int) =
    payrollEnterpriseDao.getPeriodForMonth(year, month)

  suspend fun savePayrollPeriod(period: com.example.data.local.entity.PayrollPeriodEntity): Long =
    payrollEnterpriseDao.upsertPeriod(period)

  suspend fun deleteOpenPayrollPeriod(id: Long): Int =
    payrollEnterpriseDao.deleteOpenPeriod(id)

  suspend fun getPersonalSnapshotForMonth(monthKey: String) =
    payrollEnterpriseDao.getPersonalSnapshotForMonth(monthKey)

  suspend fun insertPayrollSnapshot(snapshot: com.example.data.local.entity.PayrollSnapshotEntity): Long =
    payrollEnterpriseDao.insertSnapshotImmutable(snapshot)

  suspend fun saveLaborLawRule(rule: com.example.data.local.entity.LaborLawRuleEntity): Long =
    payrollEnterpriseDao.upsertRule(rule)

  suspend fun deleteLaborLawRule(id: Long) = payrollEnterpriseDao.deleteRule(id)

  suspend fun logAudit(
    action: String,
    actorRole: String,
    targetType: String,
    targetId: String = "",
    summary: String,
  ) {
    auditLogDao.insert(
      com.example.data.local.entity.AuditLogEntity(
        action = action,
        actorRole = actorRole,
        targetType = targetType,
        targetId = targetId,
        summary = summary,
      )
    )
  }

  suspend fun saveNewsSource(source: com.example.data.local.entity.NewsSourceEntity): Long =
    newsDao.upsertSource(source)

  suspend fun getEnabledNewsSources() = newsDao.getEnabledSources()

  suspend fun updateNewsSourceStatus(id: Long, ts: Long, status: String) =
    newsDao.updateSourceStatus(id, ts, status)

  suspend fun deleteNewsSource(id: Long) = newsDao.deleteSource(id)

  suspend fun insertNewsArticleIgnore(article: com.example.data.local.entity.NewsArticleEntity): Long =
    newsDao.insertArticleIgnore(article)

  suspend fun setNewsBookmarked(id: Long, bookmarked: Boolean) =
    newsDao.setBookmarked(id, bookmarked)

  suspend fun markNewsRead(id: Long) = newsDao.markRead(id)

  suspend fun insertNewsSourceIgnore(source: com.example.data.local.entity.NewsSourceEntity): Long =
    newsDao.insertSourceIgnore(source)

  suspend fun clearNewsCache() = newsDao.clearUnbookmarkedCache()

  // --- Payroll Pro v5: Flexible Items, Seniority, Loans & Company Policies ---
  private val payrollItemDao = db.payrollItemDao()
  private val seniorityDao = db.seniorityDao()
  private val loanDao = db.loanDao()
  private val companyWorkPolicyDao = db.companyWorkPolicyDao()

  val allPayrollItems = payrollItemDao.observeAll()
  val allSeniorityRecords = seniorityDao.observeAll()
  val allCompanyLoans = loanDao.observeAllLoans()
  val allLoanInstallments = loanDao.observeAllInstallments()
  val allCompanyWorkPolicies = companyWorkPolicyDao.observeAll()

  fun observePayrollItemsForMonth(monthKey: String) = payrollItemDao.observeForMonth(monthKey)

  suspend fun getPayrollItemsForMonth(monthKey: String) = payrollItemDao.getForMonth(monthKey)

  suspend fun countPayrollItemsForMonth(monthKey: String) = payrollItemDao.countForMonth(monthKey)

  suspend fun savePayrollItem(item: com.example.data.local.entity.PayrollItemEntity): Long =
    payrollItemDao.upsert(item)

  suspend fun insertPayrollItemsIgnore(items: List<com.example.data.local.entity.PayrollItemEntity>) =
    payrollItemDao.insertAllIgnore(items)

  suspend fun deletePayrollItem(id: Long) = payrollItemDao.delete(id)

  suspend fun getSeniorityByDedupKey(dedupKey: String) = seniorityDao.getByDedupKey(dedupKey)

  suspend fun saveSeniorityRecord(record: com.example.data.local.entity.SeniorityRecordEntity): Long =
    seniorityDao.upsert(record)

  suspend fun deleteSeniorityRecord(id: Long) = seniorityDao.delete(id)

  suspend fun getActiveAutoDeductLoans() = loanDao.getActiveAutoDeductLoans()

  suspend fun getLoanById(id: Long) = loanDao.getLoanById(id)

  suspend fun saveLoan(loan: com.example.data.local.entity.LoanEntity): Long =
    loanDao.upsertLoan(loan)

  suspend fun deleteLoanWithInstallments(loanId: Long) {
    loanDao.deleteInstallmentsForLoan(loanId)
    loanDao.deleteLoan(loanId)
  }

  suspend fun getInstallmentsForLoan(loanId: Long) = loanDao.getInstallmentsForLoan(loanId)

  suspend fun getInstallmentByDedupKey(dedupKey: String) = loanDao.getInstallmentByDedupKey(dedupKey)

  suspend fun insertLoanInstallmentIgnore(item: com.example.data.local.entity.LoanInstallmentEntity): Long =
    loanDao.insertInstallmentIgnore(item)

  fun observeCompanyWorkPolicy(companyId: Long) = companyWorkPolicyDao.observeForCompany(companyId)

  suspend fun getCompanyWorkPolicy(companyId: Long) = companyWorkPolicyDao.getForCompany(companyId)

  suspend fun saveCompanyWorkPolicy(policy: com.example.data.local.entity.CompanyWorkPolicyEntity) =
    companyWorkPolicyDao.upsert(policy)

  suspend fun deleteCompanyWorkPolicy(companyId: Long) =
    companyWorkPolicyDao.deleteForCompany(companyId)
}


