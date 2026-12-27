package com.example.core.backup

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.room.withTransaction
import com.example.core.calendar.JalaliCalendar
import com.example.core.calendar.PersianDigits
import com.example.data.local.SabttimeDatabase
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
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class BackupSnapshotMeta(
  val fileName: String,
  val createdAtMillis: Long,
  val jalaliLabel: String,
  val sizeBytes: Long,
  val totalRecords: Int,
)

data class BackupRestoreSummary(
  val totalRecordsRestored: Int,
  val sourceLabel: String,
  val safetySnapshotFileName: String? = null,
)

data class BackupPreview(
  val schemaVersion: Int,
  val totalRecords: Int,
  val attendanceCount: Int,
  val salaryConfigsCount: Int,
  val teamMembersCount: Int,
  val enterpriseRecordsCount: Int,
  val isValid: Boolean,
  val errorMessage: String = "",
)

/**
 * Multi-version offline JSON backup & restore engine (v1 & v2 compatible)
 * for all Sabttime Room tables with pre-restore validation & safety snapshot.
 */
object BackupManager {
  private const val SCHEMA_VERSION = 3
  private val BACKUP_DIR: String
    get() = "sabttime_backups${com.example.core.edition.EditionConfig.storageSuffix}"
  private val DOWNLOAD_SUBFOLDER: String
    get() = if (com.example.core.edition.EditionConfig.isOwnerUnlocked) "SabttimeOwner" else "Sabttime"

  suspend fun createSnapshot(context: Context): BackupSnapshotMeta =
    withContext(Dispatchers.IO) {
      val db = SabttimeDatabase.getInstance(context)
      val payload = serializeDatabaseToJson(db)
      val totalCount = countRecordsInJson(payload)
      val today = JalaliCalendar.today()
      val now = System.currentTimeMillis()
      val cal = java.util.Calendar.getInstance()
      val timeStamp =
        String.format(
          "%04d%02d%02d_%02d%02d%02d",
          today.year,
          today.month,
          today.day,
          cal.get(java.util.Calendar.HOUR_OF_DAY),
          cal.get(java.util.Calendar.MINUTE),
          cal.get(java.util.Calendar.SECOND),
        )
      val fileName = "sabttime_backup_$timeStamp.json"
      val dir = File(context.filesDir, BACKUP_DIR).apply { mkdirs() }
      val file = File(dir, fileName)
      val text = payload.toString(2)
      file.writeText(text, Charsets.UTF_8)

      BackupSnapshotMeta(
        fileName = fileName,
        createdAtMillis = now,
        jalaliLabel =
          "${PersianDigits.formatInt(today.day)} ${today.monthName} ${PersianDigits.formatInt(today.year)} • ${
            PersianDigits.convert(
              String.format(
                "%02d:%02d",
                cal.get(java.util.Calendar.HOUR_OF_DAY),
                cal.get(java.util.Calendar.MINUTE),
              )
            )
          }",
        sizeBytes = file.length(),
        totalRecords = totalCount,
      )
    }

  suspend fun listSnapshots(context: Context): List<BackupSnapshotMeta> =
    withContext(Dispatchers.IO) {
      val dir = File(context.filesDir, BACKUP_DIR)
      if (!dir.exists()) return@withContext emptyList()
      dir
        .listFiles { f -> f.isFile && f.name.endsWith(".json") }
        .orEmpty()
        .sortedByDescending { it.lastModified() }
        .map { file ->
          val totalRecords =
            runCatching { countRecordsInJson(JSONObject(file.readText(Charsets.UTF_8))) }
              .getOrDefault(0)
          val cal = java.util.Calendar.getInstance().apply { timeInMillis = file.lastModified() }
          val jd = JalaliCalendar.today(cal)
          val label =
            "${PersianDigits.formatInt(jd.day)} ${jd.monthName} ${PersianDigits.formatInt(jd.year)} • ${
              PersianDigits.convert(
                String.format(
                  "%02d:%02d",
                  cal.get(java.util.Calendar.HOUR_OF_DAY),
                  cal.get(java.util.Calendar.MINUTE),
                )
              )
            }"
          BackupSnapshotMeta(
            fileName = file.name,
            createdAtMillis = file.lastModified(),
            jalaliLabel = label,
            sizeBytes = file.length(),
            totalRecords = totalRecords,
          )
        }
    }

  suspend fun deleteSnapshot(context: Context, fileName: String) {
    withContext(Dispatchers.IO) {
      val file = File(File(context.filesDir, BACKUP_DIR), fileName)
      if (file.exists()) file.delete()
    }
  }

  suspend fun exportSnapshotToDownloads(context: Context, fileName: String): String =
    withContext(Dispatchers.IO) {
      val src = File(File(context.filesDir, BACKUP_DIR), fileName)
      val bytes =
        if (src.exists()) src.readBytes()
        else serializeDatabaseToJson(SabttimeDatabase.getInstance(context)).toString(2).toByteArray(Charsets.UTF_8)

      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val values =
          ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, fileName)
            put(MediaStore.Downloads.MIME_TYPE, "application/json")
            put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/$DOWNLOAD_SUBFOLDER")
            put(MediaStore.Downloads.IS_PENDING, 1)
          }
        val resolver = context.contentResolver
        val uri =
          resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            ?: throw IllegalStateException("خطا در ایجاد فایل پشتیبان در حافظه")
        resolver.openOutputStream(uri)?.use { it.write(bytes) }
        values.clear()
        values.put(MediaStore.Downloads.IS_PENDING, 0)
        resolver.update(uri, values, null, null)
        "Download/$DOWNLOAD_SUBFOLDER/$fileName"
      } else {
        val outDir = File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), DOWNLOAD_SUBFOLDER).apply { mkdirs() }
        val outFile = File(outDir, fileName)
        outFile.writeBytes(bytes)
        outFile.absolutePath
      }
    }

  suspend fun previewSnapshot(context: Context, fileName: String): BackupPreview =
    withContext(Dispatchers.IO) {
      val file = File(File(context.filesDir, BACKUP_DIR), fileName)
      runCatching { previewJson(file.readText(Charsets.UTF_8)) }
        .getOrElse {
          BackupPreview(0, 0, 0, 0, 0, 0, false, it.message ?: "خطا در خواندن فایل بکاپ")
        }
    }

  suspend fun previewUri(context: Context, uri: Uri): BackupPreview =
    withContext(Dispatchers.IO) {
      runCatching {
        val text =
          context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
            it.readText()
          } ?: throw IllegalArgumentException("امکان خواندن فایل انتخابی وجود ندارد.")
        previewJson(text)
      }.getOrElse {
        BackupPreview(0, 0, 0, 0, 0, 0, false, it.message ?: "فایل معتبر نیست.")
      }
    }

  fun previewJson(jsonText: String): BackupPreview {
    val root =
      runCatching { JSONObject(jsonText) }.getOrElse {
        return BackupPreview(0, 0, 0, 0, 0, 0, false, "فایل JSON معتبر نیست.")
      }
    val version = root.optInt("schemaVersion", -1)
    if (version < 1) {
      return BackupPreview(0, 0, 0, 0, 0, 0, false, "نسخه ساختار فایل پشتیبان نامعتبر است.")
    }
    val att = root.optJSONArray("attendanceRecords")?.length() ?: 0
    val cfg = root.optJSONArray("monthlySalaryConfigs")?.length() ?: 0
    val members = root.optJSONArray("teamMembers")?.length() ?: 0
    val ent =
      (EnterpriseBackupCodec.tableKeys + PayrollProBackupCodec.tableKeys)
        .sumOf { root.optJSONArray(it)?.length() ?: 0 }
    return BackupPreview(
      schemaVersion = version,
      totalRecords = countRecordsInJson(root),
      attendanceCount = att,
      salaryConfigsCount = cfg,
      teamMembersCount = members,
      enterpriseRecordsCount = ent,
      isValid = true,
    )
  }

  suspend fun restoreFromSnapshot(
    context: Context,
    fileName: String,
    mergeOnly: Boolean = false,
  ): BackupRestoreSummary =
    withContext(Dispatchers.IO) {
      val safety = if (!mergeOnly) createSnapshot(context).fileName else null
      val file = File(File(context.filesDir, BACKUP_DIR), fileName)
      val jsonText = file.readText(Charsets.UTF_8)
      val count =
        restoreJsonIntoDatabase(
          SabttimeDatabase.getInstance(context),
          jsonText,
          clearExisting = !mergeOnly,
        )
      BackupRestoreSummary(
        totalRecordsRestored = count,
        sourceLabel = fileName,
        safetySnapshotFileName = safety,
      )
    }

  suspend fun restoreFromUri(
    context: Context,
    uri: Uri,
    mergeOnly: Boolean = false,
  ): BackupRestoreSummary =
    withContext(Dispatchers.IO) {
      val jsonText =
        context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
          it.readText()
        } ?: throw IllegalArgumentException("امکان خواندن فایل انتخابی وجود ندارد.")
      val preview = previewJson(jsonText)
      if (!preview.isValid) throw IllegalArgumentException(preview.errorMessage)
      val safety = if (!mergeOnly) createSnapshot(context).fileName else null
      val count =
        restoreJsonIntoDatabase(
          SabttimeDatabase.getInstance(context),
          jsonText,
          clearExisting = !mergeOnly,
        )
      BackupRestoreSummary(
        totalRecordsRestored = count,
        sourceLabel = uri.lastPathSegment ?: "فایل انتخابی",
        safetySnapshotFileName = safety,
      )
    }

  fun serializeEntitiesToJsonString(
    shifts: List<WorkShiftEntity>,
    attendance: List<AttendanceRecordEntity>,
    leaves: List<LeaveRecordEntity>,
    salaryConfigs: List<MonthlySalaryConfigEntity>,
    customItems: List<CustomSalaryItemEntity>,
    events: List<CalendarEventEntity>,
    prayerSettings: PrayerSettingsEntity?,
    teamMembers: List<TeamMemberEntity> = emptyList(),
    memberAttendance: List<MemberAttendanceEntity> = emptyList(),
    memberSpecialDates: List<MemberSpecialDateEntity> = emptyList(),
  ): String {
    val root = JSONObject()
    root.put("schemaVersion", SCHEMA_VERSION)
    root.put("exportedAtMillis", System.currentTimeMillis())

    root.put(
      "workShifts",
      JSONArray().apply {
        shifts.forEach { s ->
          put(
            JSONObject().apply {
              put("id", s.id)
              put("name", s.name)
              put("startMinuteOfDay", s.startMinuteOfDay)
              put("endMinuteOfDay", s.endMinuteOfDay)
              put("breakAllowedMinutes", s.breakAllowedMinutes)
              put("graceLateMinutes", s.graceLateMinutes)
              put("isOvernight", s.isOvernight)
              put("isDefault", s.isDefault)
              put("createdAt", s.createdAt)
            }
          )
        }
      },
    )

    root.put(
      "attendanceRecords",
      JSONArray().apply {
        attendance.forEach { a ->
          put(
            JSONObject().apply {
              put("dateKey", a.dateKey)
              put("jalaliYear", a.jalaliYear)
              put("jalaliMonth", a.jalaliMonth)
              put("jalaliDay", a.jalaliDay)
              put("shiftId", a.shiftId)
              put("checkInMinute", a.checkInMinute ?: JSONObject.NULL)
              put("checkOutMinute", a.checkOutMinute ?: JSONObject.NULL)
              put("breakStartMinute", a.breakStartMinute ?: JSONObject.NULL)
              put("breakEndMinute", a.breakEndMinute ?: JSONObject.NULL)
              put("status", a.status)
              put("note", a.note)
              put("isManualOverride", a.isManualOverride)
              put("companyId", a.companyId ?: JSONObject.NULL)
              put("employeeId", a.employeeId ?: JSONObject.NULL)
              put("updatedAt", a.updatedAt)
            }
          )
        }
      },
    )

    root.put(
      "leaveRecords",
      JSONArray().apply {
        leaves.forEach { l ->
          put(
            JSONObject().apply {
              put("id", l.id)
              put("dateKey", l.dateKey)
              put("jalaliYear", l.jalaliYear)
              put("jalaliMonth", l.jalaliMonth)
              put("jalaliDay", l.jalaliDay)
              put("leaveType", l.leaveType)
              put("hoursCount", l.hoursCount)
              put("daysCount", l.daysCount)
              put("startMinute", l.startMinute ?: JSONObject.NULL)
              put("endMinute", l.endMinute ?: JSONObject.NULL)
              put("reason", l.reason)
              put("createdAt", l.createdAt)
            }
          )
        }
      },
    )

    root.put(
      "monthlySalaryConfigs",
      JSONArray().apply {
        salaryConfigs.forEach { c ->
          put(
            JSONObject().apply {
              put("monthKey", c.monthKey)
              put("jalaliYear", c.jalaliYear)
              put("jalaliMonth", c.jalaliMonth)
              put("baseSalaryRial", c.baseSalaryRial)
              put("standardMonthlyHours", c.standardMonthlyHours)
              put("overtimeMultiplier", c.overtimeMultiplier)
              put("holidayMultiplier", c.holidayMultiplier)
              put("shiftMultiplier", c.shiftMultiplier)
              put("useCustomHourlyRate", c.useCustomHourlyRate)
              put("customHourlyRateRial", c.customHourlyRateRial)
              put("useCustomOvertimeRate", c.useCustomOvertimeRate)
              put("customOvertimeRateRial", c.customOvertimeRateRial)
              put("workingDaysInMonth", c.workingDaysInMonth)
              put("manualOvertimeOverrideRial", c.manualOvertimeOverrideRial)
              put("housingAllowance", c.housingAllowance)
              put("foodAllowance", c.foodAllowance)
              put("childAllowance", c.childAllowance)
              put("maritalAllowance", c.maritalAllowance)
              put("subsidies", c.subsidies)
              put("shiftAllowance", c.shiftAllowance)
              put("bonus", c.bonus)
              put("eidBonus", c.eidBonus)
              put("severancePay", c.severancePay)
              put("missionAllowance", c.missionAllowance)
              put("otherBenefits", c.otherBenefits)
              put("socialSecurityValue", c.socialSecurityValue)
              put("socialSecurityIsPercent", c.socialSecurityIsPercent)
              put("supplementaryInsuranceValue", c.supplementaryInsuranceValue)
              put("supplementaryInsuranceIsPercent", c.supplementaryInsuranceIsPercent)
              put("companyFundValue", c.companyFundValue)
              put("companyFundIsPercent", c.companyFundIsPercent)
              put("absenceDeductionValue", c.absenceDeductionValue)
              put("absenceDeductionIsPercent", c.absenceDeductionIsPercent)
              put("latenessDeductionValue", c.latenessDeductionValue)
              put("latenessDeductionIsPercent", c.latenessDeductionIsPercent)
              put("advanceSalaryValue", c.advanceSalaryValue)
              put("advanceSalaryIsPercent", c.advanceSalaryIsPercent)
              put("loanInstallmentValue", c.loanInstallmentValue)
              put("loanInstallmentIsPercent", c.loanInstallmentIsPercent)
              put("otherDeductionsValue", c.otherDeductionsValue)
              put("otherDeductionsIsPercent", c.otherDeductionsIsPercent)
              put("companyId", c.companyId ?: JSONObject.NULL)
              put("periodId", c.periodId ?: JSONObject.NULL)
              put("updatedAt", c.updatedAt)
            }
          )
        }
      },
    )

    root.put(
      "customSalaryItems",
      JSONArray().apply {
        customItems.forEach { item ->
          put(
            JSONObject().apply {
              put("id", item.id)
              put("monthKey", item.monthKey)
              put("title", item.title)
              put("isBenefit", item.isBenefit)
              put("valueStr", item.valueStr)
              put("isPercentage", item.isPercentage)
              put("createdAt", item.createdAt)
            }
          )
        }
      },
    )

    root.put(
      "calendarEvents",
      JSONArray().apply {
        events.forEach { ev ->
          put(
            JSONObject().apply {
              put("id", ev.id)
              put("dateKey", ev.dateKey)
              put("jalaliYear", ev.jalaliYear)
              put("jalaliMonth", ev.jalaliMonth)
              put("jalaliDay", ev.jalaliDay)
              put("title", ev.title)
              put("note", ev.note)
              put("timeMinute", ev.timeMinute ?: JSONObject.NULL)
              put("hasReminder", ev.hasReminder)
              put("createdAt", ev.createdAt)
            }
          )
        }
      },
    )

    if (prayerSettings != null) {
      root.put(
        "prayerSettings",
        JSONObject().apply {
          put("id", prayerSettings.id)
          put("cityId", prayerSettings.cityId)
          put("fajrOffsetMin", prayerSettings.fajrOffsetMin)
          put("sunriseOffsetMin", prayerSettings.sunriseOffsetMin)
          put("dhuhrOffsetMin", prayerSettings.dhuhrOffsetMin)
          put("maghribOffsetMin", prayerSettings.maghribOffsetMin)
          put("notifyFajr", prayerSettings.notifyFajr)
          put("notifyDhuhr", prayerSettings.notifyDhuhr)
          put("notifyMaghrib", prayerSettings.notifyMaghrib)
          put("azanSoundId", prayerSettings.azanSoundId)
          put("customAzanUri", prayerSettings.customAzanUri)
          put("customAzanName", prayerSettings.customAzanName)
          put("wakeupEnabled", prayerSettings.wakeupEnabled)
          put("wakeupHour", prayerSettings.wakeupHour)
          put("wakeupMinute", prayerSettings.wakeupMinute)
          put("wakeupToneId", prayerSettings.wakeupToneId)
          put("customWakeupAudioUri", prayerSettings.customWakeupAudioUri)
          put("customWakeupAudioName", prayerSettings.customWakeupAudioName)
        },
      )
    }

    root.put(
      "teamMembers",
      JSONArray().apply {
        teamMembers.forEach { m ->
          put(
            JSONObject().apply {
              put("id", m.id)
              put("fullName", m.fullName)
              put("degree", m.degree)
              put("roleTitle", m.roleTitle)
              put("age", m.age)
              put("baseSalaryRial", m.baseSalaryRial)
              put("housingAllowanceRial", m.housingAllowanceRial)
              put("foodAllowanceRial", m.foodAllowanceRial)
              put("childAllowanceRial", m.childAllowanceRial)
              put("maritalAllowanceRial", m.maritalAllowanceRial)
              put("overtimeHourlyRateRial", m.overtimeHourlyRateRial)
              put("bonusRial", m.bonusRial)
              put("otherBenefitsRial", m.otherBenefitsRial)
              put("defaultCheckInMinute", m.defaultCheckInMinute)
              put("defaultCheckOutMinute", m.defaultCheckOutMinute)
              put("ratingPoints", m.ratingPoints)
              put("ratingNote", m.ratingNote)
              put("companyId", m.companyId ?: JSONObject.NULL)
              put("supervisorId", m.supervisorId ?: JSONObject.NULL)
              put("role", m.role)
              put("createdAt", m.createdAt)
              put("updatedAt", m.updatedAt)
            }
          )
        }
      },
    )

    root.put(
      "memberAttendanceRecords",
      JSONArray().apply {
        memberAttendance.forEach { a ->
          put(
            JSONObject().apply {
              put("id", a.id)
              put("memberId", a.memberId)
              put("dateKey", a.dateKey)
              put("jalaliYear", a.jalaliYear)
              put("jalaliMonth", a.jalaliMonth)
              put("jalaliDay", a.jalaliDay)
              put("checkInMinute", a.checkInMinute ?: JSONObject.NULL)
              put("checkOutMinute", a.checkOutMinute ?: JSONObject.NULL)
              put("status", a.status)
              put("leaveHours", a.leaveHours)
              put("leaveDays", a.leaveDays)
              put("bonusRial", a.bonusRial)
              put("note", a.note)
              put("updatedAt", a.updatedAt)
            }
          )
        }
      },
    )

    root.put(
      "memberSpecialDates",
      JSONArray().apply {
        memberSpecialDates.forEach { d ->
          put(
            JSONObject().apply {
              put("id", d.id)
              put("memberId", d.memberId)
              put("dateKey", d.dateKey)
              put("jalaliYear", d.jalaliYear)
              put("jalaliMonth", d.jalaliMonth)
              put("jalaliDay", d.jalaliDay)
              put("title", d.title)
              put("note", d.note)
              put("createdAt", d.createdAt)
            }
          )
        }
      },
    )

    return root.toString(2)
  }

  private suspend fun serializeDatabaseToJson(db: SabttimeDatabase): JSONObject {
    val shifts = db.workShiftDao().observeAllShifts().first()
    val attendance = db.attendanceDao().observeAllRecords().first()
    val leaves = db.leaveDao().observeAllLeaves().first()
    val configs = db.salaryDao().observeAllMonthConfigs().first()
    val customItems = db.salaryDao().observeAllCustomItems().first()
    val events = db.calendarEventDao().observeAllEvents().first()
    val prayer = db.prayerSettingsDao().getSettings()
    val teamMembers = db.supervisorDao().observeAllMembers().first()
    val memberAtt = db.supervisorDao().observeAllMemberRecords().first()
    val specialDates = db.supervisorDao().observeAllSpecialDates().first()
    val root = JSONObject(
      serializeEntitiesToJsonString(
        shifts = shifts,
        attendance = attendance,
        leaves = leaves,
        salaryConfigs = configs,
        customItems = customItems,
        events = events,
        prayerSettings = prayer,
        teamMembers = teamMembers,
        memberAttendance = memberAtt,
        memberSpecialDates = specialDates,
      )
    )
    EnterpriseBackupCodec.appendEnterpriseTables(db, root)
    PayrollProBackupCodec.appendTables(db, root)
    return root
  }

  private suspend fun restoreJsonIntoDatabase(
    db: SabttimeDatabase,
    jsonText: String,
    clearExisting: Boolean = true,
  ): Int {
    val root = JSONObject(jsonText)
    if (!root.has("schemaVersion")) {
      throw IllegalArgumentException("فایل پشتیبان معتبر نیست.")
    }

    val shiftsArr = root.optJSONArray("workShifts") ?: JSONArray()
    val attArr = root.optJSONArray("attendanceRecords") ?: JSONArray()
    val leaveArr = root.optJSONArray("leaveRecords") ?: JSONArray()
    val cfgArr = root.optJSONArray("monthlySalaryConfigs") ?: JSONArray()
    val customArr = root.optJSONArray("customSalaryItems") ?: JSONArray()
    val evArr = root.optJSONArray("calendarEvents") ?: JSONArray()
    val prayerObj = root.optJSONObject("prayerSettings")
    val membersArr = root.optJSONArray("teamMembers") ?: JSONArray()
    val memberAttArr = root.optJSONArray("memberAttendanceRecords") ?: JSONArray()
    val memberSpecialArr = root.optJSONArray("memberSpecialDates") ?: JSONArray()

    var total = 0
    db.withTransaction {
      if (clearExisting) {
        db.workShiftDao().clearAll()
        db.attendanceDao().clearAll()
        db.leaveDao().clearAll()
        db.salaryDao().clearConfigs()
        db.salaryDao().clearCustomItems()
        db.calendarEventDao().clearAll()
        db.prayerSettingsDao().clearAll()
        db.supervisorDao().clearMembers()
        db.supervisorDao().clearMemberRecords()
        db.supervisorDao().clearSpecialDates()
      }

      for (i in 0 until shiftsArr.length()) {
        val o = shiftsArr.getJSONObject(i)
        db.workShiftDao()
          .upsertShift(
            WorkShiftEntity(
              id = o.optLong("id"),
              name = o.getString("name"),
              startMinuteOfDay = o.getInt("startMinuteOfDay"),
              endMinuteOfDay = o.getInt("endMinuteOfDay"),
              breakAllowedMinutes = o.optInt("breakAllowedMinutes", 30),
              graceLateMinutes = o.optInt("graceLateMinutes", 10),
              isOvernight = o.optBoolean("isOvernight", false),
              isDefault = o.optBoolean("isDefault", false),
              createdAt = o.optLong("createdAt", System.currentTimeMillis()),
            )
          )
        total++
      }

      for (i in 0 until attArr.length()) {
        val o = attArr.getJSONObject(i)
        db.attendanceDao()
          .upsertRecord(
            AttendanceRecordEntity(
              dateKey = o.getString("dateKey"),
              jalaliYear = o.getInt("jalaliYear"),
              jalaliMonth = o.getInt("jalaliMonth"),
              jalaliDay = o.getInt("jalaliDay"),
              shiftId = o.getLong("shiftId"),
              checkInMinute = if (o.isNull("checkInMinute")) null else o.getInt("checkInMinute"),
              checkOutMinute = if (o.isNull("checkOutMinute")) null else o.getInt("checkOutMinute"),
              breakStartMinute = if (o.isNull("breakStartMinute")) null else o.getInt("breakStartMinute"),
              breakEndMinute = if (o.isNull("breakEndMinute")) null else o.getInt("breakEndMinute"),
              status = o.optString("status", "PRESENT"),
              note = o.optString("note", ""),
              isManualOverride = o.optBoolean("isManualOverride", false),
              companyId = if (o.isNull("companyId")) null else o.optLong("companyId"),
              employeeId = if (o.isNull("employeeId")) null else o.optLong("employeeId"),
              updatedAt = o.optLong("updatedAt", System.currentTimeMillis()),
            )
          )
        total++
      }

      for (i in 0 until leaveArr.length()) {
        val o = leaveArr.getJSONObject(i)
        db.leaveDao()
          .insertLeave(
            LeaveRecordEntity(
              id = o.optLong("id"),
              dateKey = o.getString("dateKey"),
              jalaliYear = o.getInt("jalaliYear"),
              jalaliMonth = o.getInt("jalaliMonth"),
              jalaliDay = o.getInt("jalaliDay"),
              leaveType = o.getString("leaveType"),
              hoursCount = o.optDouble("hoursCount", 8.0),
              daysCount = o.optDouble("daysCount", 1.0),
              startMinute = if (o.isNull("startMinute")) null else o.getInt("startMinute"),
              endMinute = if (o.isNull("endMinute")) null else o.getInt("endMinute"),
              reason = o.optString("reason", ""),
              createdAt = o.optLong("createdAt", System.currentTimeMillis()),
            )
          )
        total++
      }

      for (i in 0 until cfgArr.length()) {
        val o = cfgArr.getJSONObject(i)
        db.salaryDao()
          .upsertMonthConfig(
            MonthlySalaryConfigEntity(
              monthKey = o.getString("monthKey"),
              jalaliYear = o.getInt("jalaliYear"),
              jalaliMonth = o.getInt("jalaliMonth"),
              baseSalaryRial = o.optString("baseSalaryRial", "120000000"),
              standardMonthlyHours = o.optString("standardMonthlyHours", "220"),
              overtimeMultiplier = o.optString("overtimeMultiplier", "1.4"),
              holidayMultiplier = o.optString("holidayMultiplier", "1.4"),
              shiftMultiplier = o.optString("shiftMultiplier", "1.1"),
              useCustomHourlyRate = o.optBoolean("useCustomHourlyRate", false),
              customHourlyRateRial = o.optString("customHourlyRateRial", "0"),
              useCustomOvertimeRate = o.optBoolean("useCustomOvertimeRate", false),
              customOvertimeRateRial = o.optString("customOvertimeRateRial", "0"),
              workingDaysInMonth = o.optInt("workingDaysInMonth", 26),
              manualOvertimeOverrideRial = o.optString("manualOvertimeOverrideRial", ""),
              housingAllowance = o.optString("housingAllowance", "0"),
              foodAllowance = o.optString("foodAllowance", "0"),
              childAllowance = o.optString("childAllowance", "0"),
              maritalAllowance = o.optString("maritalAllowance", "0"),
              subsidies = o.optString("subsidies", "0"),
              shiftAllowance = o.optString("shiftAllowance", "0"),
              bonus = o.optString("bonus", "0"),
              eidBonus = o.optString("eidBonus", "0"),
              severancePay = o.optString("severancePay", "0"),
              missionAllowance = o.optString("missionAllowance", "0"),
              otherBenefits = o.optString("otherBenefits", "0"),
              socialSecurityValue = o.optString("socialSecurityValue", "7"),
              socialSecurityIsPercent = o.optBoolean("socialSecurityIsPercent", true),
              supplementaryInsuranceValue = o.optString("supplementaryInsuranceValue", "0"),
              supplementaryInsuranceIsPercent = o.optBoolean("supplementaryInsuranceIsPercent", false),
              companyFundValue = o.optString("companyFundValue", "0"),
              companyFundIsPercent = o.optBoolean("companyFundIsPercent", false),
              absenceDeductionValue = o.optString("absenceDeductionValue", "0"),
              absenceDeductionIsPercent = o.optBoolean("absenceDeductionIsPercent", false),
              latenessDeductionValue = o.optString("latenessDeductionValue", "0"),
              latenessDeductionIsPercent = o.optBoolean("latenessDeductionIsPercent", false),
              advanceSalaryValue = o.optString("advanceSalaryValue", "0"),
              advanceSalaryIsPercent = o.optBoolean("advanceSalaryIsPercent", false),
              loanInstallmentValue = o.optString("loanInstallmentValue", "0"),
              loanInstallmentIsPercent = o.optBoolean("loanInstallmentIsPercent", false),
              otherDeductionsValue = o.optString("otherDeductionsValue", "0"),
              otherDeductionsIsPercent = o.optBoolean("otherDeductionsIsPercent", false),
              companyId = if (o.isNull("companyId")) null else o.optLong("companyId"),
              periodId = if (o.isNull("periodId")) null else o.optLong("periodId"),
              updatedAt = o.optLong("updatedAt", System.currentTimeMillis()),
            )
          )
        total++
      }

      for (i in 0 until customArr.length()) {
        val o = customArr.getJSONObject(i)
        db.salaryDao()
          .insertCustomItem(
            CustomSalaryItemEntity(
              id = o.optLong("id"),
              monthKey = o.getString("monthKey"),
              title = o.getString("title"),
              isBenefit = o.optBoolean("isBenefit", true),
              valueStr = o.optString("valueStr", "0"),
              isPercentage = o.optBoolean("isPercentage", false),
              createdAt = o.optLong("createdAt", System.currentTimeMillis()),
            )
          )
        total++
      }

      for (i in 0 until evArr.length()) {
        val o = evArr.getJSONObject(i)
        db.calendarEventDao()
          .insertEvent(
            CalendarEventEntity(
              id = o.optLong("id"),
              dateKey = o.getString("dateKey"),
              jalaliYear = o.getInt("jalaliYear"),
              jalaliMonth = o.getInt("jalaliMonth"),
              jalaliDay = o.getInt("jalaliDay"),
              title = o.getString("title"),
              note = o.optString("note", ""),
              timeMinute = if (o.isNull("timeMinute")) null else o.getInt("timeMinute"),
              hasReminder = o.optBoolean("hasReminder", false),
              createdAt = o.optLong("createdAt", System.currentTimeMillis()),
            )
          )
        total++
      }

      if (prayerObj != null) {
        db.prayerSettingsDao()
          .upsertSettings(
            PrayerSettingsEntity(
              id = prayerObj.optInt("id", 1),
              cityId = prayerObj.optString("cityId", "tehran"),
              fajrOffsetMin = prayerObj.optInt("fajrOffsetMin", 0),
              sunriseOffsetMin = prayerObj.optInt("sunriseOffsetMin", 0),
              dhuhrOffsetMin = prayerObj.optInt("dhuhrOffsetMin", 0),
              maghribOffsetMin = prayerObj.optInt("maghribOffsetMin", 0),
              notifyFajr = prayerObj.optBoolean("notifyFajr", false),
              notifyDhuhr = prayerObj.optBoolean("notifyDhuhr", false),
              notifyMaghrib = prayerObj.optBoolean("notifyMaghrib", false),
              azanSoundId = prayerObj.optString("azanSoundId", "tone_azan_soft"),
              customAzanUri = prayerObj.optString("customAzanUri", ""),
              customAzanName = prayerObj.optString("customAzanName", ""),
              wakeupEnabled = prayerObj.optBoolean("wakeupEnabled", false),
              wakeupHour = prayerObj.optInt("wakeupHour", 6),
              wakeupMinute = prayerObj.optInt("wakeupMinute", 0),
              wakeupToneId = prayerObj.optString("wakeupToneId", "tone_wakeup_gentle"),
              customWakeupAudioUri = prayerObj.optString("customWakeupAudioUri", ""),
              customWakeupAudioName = prayerObj.optString("customWakeupAudioName", ""),
            )
          )
        total++
      }

      for (i in 0 until membersArr.length()) {
        val o = membersArr.getJSONObject(i)
        db.supervisorDao()
          .upsertMember(
            TeamMemberEntity(
              id = o.optLong("id"),
              fullName = o.getString("fullName"),
              degree = o.optString("degree", ""),
              roleTitle = o.optString("roleTitle", ""),
              age = o.optInt("age", 28),
              baseSalaryRial = o.optString("baseSalaryRial", "120000000"),
              housingAllowanceRial = o.optString("housingAllowanceRial", "9000000"),
              foodAllowanceRial = o.optString("foodAllowanceRial", "14000000"),
              childAllowanceRial = o.optString("childAllowanceRial", "0"),
              maritalAllowanceRial = o.optString("maritalAllowanceRial", "0"),
              overtimeHourlyRateRial = o.optString("overtimeHourlyRateRial", "700000"),
              bonusRial = o.optString("bonusRial", "0"),
              otherBenefitsRial = o.optString("otherBenefitsRial", "0"),
              defaultCheckInMinute = o.optInt("defaultCheckInMinute", 8 * 60),
              defaultCheckOutMinute = o.optInt("defaultCheckOutMinute", 16 * 60),
              ratingPoints = o.optInt("ratingPoints", 80),
              ratingNote = o.optString("ratingNote", ""),
              companyId = if (o.isNull("companyId")) null else o.optLong("companyId"),
              supervisorId = if (o.isNull("supervisorId")) null else o.optLong("supervisorId"),
              role = o.optString("role", "EMPLOYEE"),
              createdAt = o.optLong("createdAt", System.currentTimeMillis()),
              updatedAt = o.optLong("updatedAt", System.currentTimeMillis()),
            )
          )
        total++
      }

      for (i in 0 until memberAttArr.length()) {
        val o = memberAttArr.getJSONObject(i)
        db.supervisorDao()
          .upsertMemberRecord(
            MemberAttendanceEntity(
              id = o.optLong("id"),
              memberId = o.getLong("memberId"),
              dateKey = o.getString("dateKey"),
              jalaliYear = o.getInt("jalaliYear"),
              jalaliMonth = o.getInt("jalaliMonth"),
              jalaliDay = o.getInt("jalaliDay"),
              checkInMinute = if (o.isNull("checkInMinute")) null else o.getInt("checkInMinute"),
              checkOutMinute = if (o.isNull("checkOutMinute")) null else o.getInt("checkOutMinute"),
              status = o.optString("status", "PRESENT"),
              leaveHours = o.optDouble("leaveHours", 0.0),
              leaveDays = o.optDouble("leaveDays", 0.0),
              bonusRial = o.optString("bonusRial", "0"),
              note = o.optString("note", ""),
              updatedAt = o.optLong("updatedAt", System.currentTimeMillis()),
            )
          )
        total++
      }

      for (i in 0 until memberSpecialArr.length()) {
        val o = memberSpecialArr.getJSONObject(i)
        db.supervisorDao()
          .insertSpecialDate(
            MemberSpecialDateEntity(
              id = o.optLong("id"),
              memberId = o.getLong("memberId"),
              dateKey = o.getString("dateKey"),
              jalaliYear = o.getInt("jalaliYear"),
              jalaliMonth = o.getInt("jalaliMonth"),
              jalaliDay = o.getInt("jalaliDay"),
              title = o.getString("title"),
              note = o.optString("note", ""),
              createdAt = o.optLong("createdAt", System.currentTimeMillis()),
            )
          )
        total++
      }

      total += EnterpriseBackupCodec.restoreEnterpriseTables(db, root, clearExisting)
      total += PayrollProBackupCodec.restoreTables(db, root, clearExisting)
    }
    return total
  }

  private fun countRecordsInJson(root: JSONObject): Int {
    val arrKeys =
      listOf(
        "workShifts",
        "attendanceRecords",
        "leaveRecords",
        "monthlySalaryConfigs",
        "customSalaryItems",
        "calendarEvents",
        "teamMembers",
        "memberAttendanceRecords",
        "memberSpecialDates",
      ) + EnterpriseBackupCodec.tableKeys + PayrollProBackupCodec.tableKeys
    var count = arrKeys.sumOf { root.optJSONArray(it)?.length() ?: 0 }
    if (root.has("prayerSettings")) count++
    return count
  }
}
