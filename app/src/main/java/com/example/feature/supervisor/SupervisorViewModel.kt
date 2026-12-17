package com.example.feature.supervisor

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.calendar.JalaliCalendar
import com.example.core.calendar.JalaliDate
import com.example.core.export.TeamReportExportFormat
import com.example.core.export.TeamReportExporter
import com.example.core.payroll.PayrollCalculator
import com.example.data.local.SabttimeDatabase
import com.example.data.local.entity.MemberAttendanceEntity
import com.example.data.local.entity.MemberRecordStatus
import com.example.data.local.entity.MemberSpecialDateEntity
import com.example.data.local.entity.TeamMemberEntity
import com.example.data.repository.SabttimeOfflineRepository
import java.math.BigDecimal
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class SupervisorSubTab(val titleFa: String) {
  MEMBERS("اعضای تیم"),
  REPORTS("گزارش سرپرست"),
}

data class MemberComputedStats(
  val member: TeamMemberEntity,
  val allRecords: List<MemberAttendanceEntity>,
  val monthRecords: List<MemberAttendanceEntity>,
  val specialDates: List<MemberSpecialDateEntity>,
  val todayRecord: MemberAttendanceEntity?,
  val workedMinutesMonth: Int,
  val absentDaysMonth: Int,
  val leaveDaysTotal: Double,
  val leaveHoursTotal: Double,
  val totalBenefitsRial: BigDecimal,
  val estimatedCompensationRial: BigDecimal,
  val efficiencyPercent: Int,
)

object SupervisorCalculator {
  fun computeStats(
    member: TeamMemberEntity,
    records: List<MemberAttendanceEntity>,
    specialDates: List<MemberSpecialDateEntity>,
    year: Int,
    month: Int,
    todayDateKey: String,
  ): MemberComputedStats {
    val monthRecords = records.filter { it.jalaliYear == year && it.jalaliMonth == month }
    val todayRecord = records.firstOrNull { it.dateKey == todayDateKey }

    var workedMinutes = 0
    var absentDays = 0
    var leaveDays = 0.0
    var leaveHours = 0.0
    var extraBonuses = BigDecimal.ZERO

    monthRecords.forEach { rec ->
      val inMin = rec.checkInMinute
      val outMin = rec.checkOutMinute
      if (inMin != null && outMin != null && outMin > inMin) {
        workedMinutes += (outMin - inMin)
      }
      when (rec.status) {
        MemberRecordStatus.ABSENT.name -> absentDays++
        MemberRecordStatus.LEAVE_DAILY.name -> leaveDays += rec.leaveDays.coerceAtLeast(1.0)
        MemberRecordStatus.LEAVE_HOURLY.name -> leaveHours += rec.leaveHours
      }
      extraBonuses = extraBonuses.add(PayrollCalculator.parseDecimal(rec.bonusRial))
    }

    val base = PayrollCalculator.parseDecimal(member.baseSalaryRial)
    val benefits =
      PayrollCalculator.parseDecimal(member.housingAllowanceRial)
        .add(PayrollCalculator.parseDecimal(member.foodAllowanceRial))
        .add(PayrollCalculator.parseDecimal(member.childAllowanceRial))
        .add(PayrollCalculator.parseDecimal(member.maritalAllowanceRial))
        .add(PayrollCalculator.parseDecimal(member.bonusRial))
        .add(PayrollCalculator.parseDecimal(member.otherBenefitsRial))
        .add(extraBonuses)

    val estimated = base.add(benefits)

    // Real calculated efficiency score (combination of attendance regularity + member rating)
    val presentDays = monthRecords.count { it.status == MemberRecordStatus.PRESENT.name }
    val attendanceHealth =
      if (presentDays + absentDays == 0) member.ratingPoints
      else ((presentDays.toFloat() / (presentDays + absentDays).toFloat()) * 100f).toInt()
    val efficiency = ((member.ratingPoints * 0.65f) + (attendanceHealth * 0.35f)).toInt().coerceIn(0, 100)

    return MemberComputedStats(
      member = member,
      allRecords = records,
      monthRecords = monthRecords,
      specialDates = specialDates,
      todayRecord = todayRecord,
      workedMinutesMonth = workedMinutes,
      absentDaysMonth = absentDays,
      leaveDaysTotal = leaveDays,
      leaveHoursTotal = leaveHours,
      totalBenefitsRial = benefits,
      estimatedCompensationRial = estimated,
      efficiencyPercent = efficiency,
    )
  }
}

data class SupervisorUiState(
  val selectedSubTab: SupervisorSubTab = SupervisorSubTab.MEMBERS,
  val todayJalali: JalaliDate = JalaliCalendar.today(),
  val selectedDate: JalaliDate = JalaliCalendar.today(),
  val displayYear: Int = JalaliCalendar.today().year,
  val displayMonth: Int = JalaliCalendar.today().month,
  val members: List<MemberComputedStats> = emptyList(),
  val expandedMemberId: Long? = null,
  val selectedSpecialMemberId: Long? = null,
  val totalTeamPayrollRial: BigDecimal = BigDecimal.ZERO,
  val totalTeamWorkedMinutes: Int = 0,
  val averageRatingPoints: Int = 0,
  val lastExportShareUri: Uri? = null,
  val lastExportFormat: TeamReportExportFormat? = null,
  val statusMessage: String? = null,
)

class SupervisorViewModel(application: Application) : AndroidViewModel(application) {
  private val repo = SabttimeOfflineRepository(SabttimeDatabase.getInstance(application))
  private val _uiState = MutableStateFlow(SupervisorUiState())
  val uiState: StateFlow<SupervisorUiState> = _uiState.asStateFlow()

  private val today = JalaliCalendar.today()

  init {
    viewModelScope.launch {
      combine(
        repo.allTeamMembers,
        repo.allMemberAttendance,
        repo.allMemberSpecialDates,
      ) { members, attendance, specialDates ->
        Triple(members, attendance, specialDates)
      }.collect { (members, attendance, specialDates) ->
        _uiState.update { state ->
          val attByMember = attendance.groupBy { it.memberId }
          val specByMember = specialDates.groupBy { it.memberId }
          val computed =
            members.map { member ->
              SupervisorCalculator.computeStats(
                member = member,
                records = attByMember[member.id].orEmpty(),
                specialDates = specByMember[member.id].orEmpty(),
                year = state.displayYear,
                month = state.displayMonth,
                todayDateKey = state.todayJalali.dateKey,
              )
            }
          val totalPayroll =
            computed.fold(BigDecimal.ZERO) { acc, item -> acc.add(item.estimatedCompensationRial) }
          val totalMinutes = computed.sumOf { it.workedMinutesMonth }
          val avgRating =
            if (computed.isEmpty()) 0 else (computed.sumOf { it.member.ratingPoints } / computed.size)
          val safeSelectedSpecial =
            state.selectedSpecialMemberId?.takeIf { id -> members.any { it.id == id } }
              ?: members.firstOrNull()?.id

          state.copy(
            members = computed,
            selectedSpecialMemberId = safeSelectedSpecial,
            totalTeamPayrollRial = totalPayroll,
            totalTeamWorkedMinutes = totalMinutes,
            averageRatingPoints = avgRating,
          )
        }
      }
    }
  }

  fun selectSubTab(tab: SupervisorSubTab) {
    _uiState.update { it.copy(selectedSubTab = tab) }
  }

  fun toggleExpandedMember(memberId: Long) {
    _uiState.update {
      it.copy(expandedMemberId = if (it.expandedMemberId == memberId) null else memberId)
    }
  }

  fun selectCalendarDate(date: JalaliDate) {
    _uiState.update {
      it.copy(selectedDate = date, displayYear = date.year, displayMonth = date.month)
    }
  }

  fun shiftCalendarMonth(delta: Int) {
    val st = _uiState.value
    var m = st.displayMonth + delta
    var y = st.displayYear
    if (m < 1) {
      m = 12
      y--
    } else if (m > 12) {
      m = 1
      y++
    }
    _uiState.update { it.copy(displayYear = y, displayMonth = m) }
  }

  fun selectSpecialMember(memberId: Long) {
    _uiState.update { it.copy(selectedSpecialMemberId = memberId) }
  }

  fun saveMember(member: TeamMemberEntity) {
    viewModelScope.launch {
      val id = repo.saveTeamMember(member.copy(updatedAt = System.currentTimeMillis()))
      _uiState.update {
        it.copy(
          expandedMemberId = id,
          statusMessage = "مشخصات ${member.fullName} با موفقیت ذخیره شد.",
        )
      }
    }
  }

  fun deleteMember(memberId: Long) {
    viewModelScope.launch {
      repo.deleteTeamMember(memberId)
      _uiState.update {
        it.copy(
          expandedMemberId = if (it.expandedMemberId == memberId) null else it.expandedMemberId,
          statusMessage = "عضو از لیست تیم حذف شد.",
        )
      }
    }
  }

  fun saveMemberDailyRecord(
    member: TeamMemberEntity,
    date: JalaliDate = today,
    checkInMinute: Int?,
    checkOutMinute: Int?,
    status: MemberRecordStatus,
    leaveHours: Double = 0.0,
    leaveDays: Double = 0.0,
    bonusRial: String = "0",
    note: String = "",
  ) {
    viewModelScope.launch {
      val existing = repo.getMemberRecordForDate(member.id, date.dateKey)
      val entity =
        MemberAttendanceEntity(
          id = existing?.id ?: 0L,
          memberId = member.id,
          dateKey = date.dateKey,
          jalaliYear = date.year,
          jalaliMonth = date.month,
          jalaliDay = date.day,
          checkInMinute = checkInMinute,
          checkOutMinute = checkOutMinute,
          status = status.name,
          leaveHours = leaveHours,
          leaveDays = leaveDays,
          bonusRial = bonusRial.ifBlank { "0" },
          note = note,
          updatedAt = System.currentTimeMillis(),
        )
      repo.saveMemberAttendance(entity)
      _uiState.update {
        it.copy(statusMessage = "${status.titleFa} برای ${member.fullName} در ${date.formattedNumeric} ثبت شد.")
      }
    }
  }

  fun deleteMemberRecord(recordId: Long) {
    viewModelScope.launch {
      repo.deleteMemberAttendance(recordId)
      _uiState.update { it.copy(statusMessage = "سابقه انتخابی حذف شد.") }
    }
  }

  fun updateMemberRating(member: TeamMemberEntity, points: Int, note: String) {
    viewModelScope.launch {
      repo.saveTeamMember(
        member.copy(
          ratingPoints = points.coerceIn(0, 100),
          ratingNote = note.trim(),
          updatedAt = System.currentTimeMillis(),
        )
      )
      _uiState.update { it.copy(statusMessage = "امتیاز ${member.fullName} ثبت شد.") }
    }
  }

  fun addSpecialDate(memberId: Long, date: JalaliDate, title: String, note: String) {
    if (title.isBlank()) {
      _uiState.update { it.copy(statusMessage = "عنوان مناسبت یا روز خاص را وارد کنید.") }
      return
    }
    viewModelScope.launch {
      repo.addMemberSpecialDate(
        MemberSpecialDateEntity(
          memberId = memberId,
          dateKey = date.dateKey,
          jalaliYear = date.year,
          jalaliMonth = date.month,
          jalaliDay = date.day,
          title = title.trim(),
          note = note.trim(),
        )
      )
      _uiState.update { it.copy(statusMessage = "روز خاص در تاریخ ${date.formattedNumeric} ثبت شد.") }
    }
  }

  fun deleteSpecialDate(itemId: Long) {
    viewModelScope.launch {
      repo.deleteMemberSpecialDate(itemId)
      _uiState.update { it.copy(statusMessage = "روز خاص حذف شد.") }
    }
  }

  fun exportTeamReport(format: TeamReportExportFormat, supervisorName: String) {
    val st = _uiState.value
    viewModelScope.launch {
      val result =
        TeamReportExporter.export(
          context = getApplication(),
          format = format,
          supervisorName = supervisorName,
          jalaliYear = st.displayYear,
          jalaliMonth = st.displayMonth,
          members = st.members,
          totalPayrollRial = st.totalTeamPayrollRial,
        )
      _uiState.update {
        if (result.success) {
          it.copy(
            lastExportShareUri = result.uri,
            lastExportFormat = result.format,
            statusMessage = "گزارش ${format.titleFa} ذخیره شد: ${result.displayLocation}",
          )
        } else {
          it.copy(statusMessage = result.errorMessage ?: "خطا در ذخیره گزارش")
        }
      }
    }
  }

  fun clearMessage() {
    _uiState.update { it.copy(statusMessage = null) }
  }
}
