package com.example.core.backup

import com.example.data.local.SabttimeDatabase
import com.example.data.local.entity.CompanyWorkPolicyEntity
import com.example.data.local.entity.LoanEntity
import com.example.data.local.entity.LoanInstallmentEntity
import com.example.data.local.entity.PayrollItemEntity
import com.example.data.local.entity.SeniorityRecordEntity
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject

object PayrollProBackupCodec {
  val tableKeys =
    listOf(
      "payrollItems",
      "seniorityRecords",
      "companyLoans",
      "loanInstallments",
      "companyWorkPolicies",
    )

  suspend fun appendTables(db: SabttimeDatabase, root: JSONObject) {
    val items = db.payrollItemDao().observeAll().first()
    val seniority = db.seniorityDao().observeAll().first()
    val loans = db.loanDao().observeAllLoans().first()
    val installments = db.loanDao().observeAllInstallments().first()
    val policies = db.companyWorkPolicyDao().observeAll().first()

    root.put(
      "payrollItems",
      JSONArray().apply {
        items.forEach { it ->
          put(
            JSONObject().apply {
              put("id", it.id)
              put("monthKey", it.monthKey)
              put("companyId", it.companyId ?: JSONObject.NULL)
              put("employeeId", it.employeeId ?: JSONObject.NULL)
              put("isEarning", it.isEarning)
              put("itemKey", it.itemKey)
              put("titleFa", it.titleFa)
              put("isEnabled", it.isEnabled)
              put("amountRial", it.amountRial)
              put("formulaExpr", it.formulaExpr)
              put("periodLabel", it.periodLabel)
              put("isInsurable", it.isInsurable)
              put("isTaxable", it.isTaxable)
              put("isAutoCalculated", it.isAutoCalculated)
              put("note", it.note)
              put("calcDetail", it.calcDetail)
              put("revisionHistoryJson", it.revisionHistoryJson)
              put("createdAt", it.createdAt)
              put("updatedAt", it.updatedAt)
            }
          )
        }
      },
    )

    root.put(
      "seniorityRecords",
      JSONArray().apply {
        seniority.forEach { s ->
          put(
            JSONObject().apply {
              put("id", s.id)
              put("dedupKey", s.dedupKey)
              put("companyId", s.companyId ?: JSONObject.NULL)
              put("employeeId", s.employeeId ?: JSONObject.NULL)
              put("employeeName", s.employeeName)
              put("startDateJalali", s.startDateJalali)
              put("asOfDateJalali", s.asOfDateJalali)
              put("baseDailyRateRial", s.baseDailyRateRial)
              put("yearsCount", s.yearsCount)
              put("monthsCount", s.monthsCount)
              put("daysCount", s.daysCount)
              put("calculatedAmountRial", s.calculatedAmountRial)
              put("paidAmountRial", s.paidAmountRial)
              put("isPaid", s.isPaid)
              put("paidDateJalali", s.paidDateJalali)
              put("manualOverrideReason", s.manualOverrideReason)
              put("calcDetail", s.calcDetail)
              put("createdAt", s.createdAt)
              put("updatedAt", s.updatedAt)
            }
          )
        }
      },
    )

    root.put(
      "companyLoans",
      JSONArray().apply {
        loans.forEach { l ->
          put(
            JSONObject().apply {
              put("id", l.id)
              put("companyId", l.companyId ?: JSONObject.NULL)
              put("employeeId", l.employeeId ?: JSONObject.NULL)
              put("employeeName", l.employeeName)
              put("title", l.title)
              put("principalRial", l.principalRial)
              put("disbursementDateJalali", l.disbursementDateJalali)
              put("totalInstallments", l.totalInstallments)
              put("installmentAmountRial", l.installmentAmountRial)
              put("startDateJalali", l.startDateJalali)
              put("remainingBalanceRial", l.remainingBalanceRial)
              put("autoDeductInPayroll", l.autoDeductInPayroll)
              put("status", l.status)
              put("notes", l.notes)
              put("scheduleHistoryJson", l.scheduleHistoryJson)
              put("createdAt", l.createdAt)
              put("updatedAt", l.updatedAt)
            }
          )
        }
      },
    )

    root.put(
      "loanInstallments",
      JSONArray().apply {
        installments.forEach { i ->
          put(
            JSONObject().apply {
              put("id", i.id)
              put("loanId", i.loanId)
              put("monthKey", i.monthKey)
              put("installmentNumber", i.installmentNumber)
              put("amountRial", i.amountRial)
              put("paidDateJalali", i.paidDateJalali)
              put("paymentType", i.paymentType)
              put("dedupKey", i.dedupKey)
              put("note", i.note)
              put("createdAt", i.createdAt)
            }
          )
        }
      },
    )

    root.put(
      "companyWorkPolicies",
      JSONArray().apply {
        policies.forEach { p ->
          put(
            JSONObject().apply {
              put("companyId", p.companyId)
              put("companyName", p.companyName)
              put("dailyRequiredMinutes", p.dailyRequiredMinutes)
              put("weeklyRequiredMinutes", p.weeklyRequiredMinutes)
              put("dayStatusesJson", p.dayStatusesJson)
              put("thursdayMode", p.thursdayMode)
              put("thursdayStartMin", p.thursdayStartMin)
              put("thursdayEndMin", p.thursdayEndMin)
              put("thursdayRequiredMinutes", p.thursdayRequiredMinutes)
              put("thursdayOvertimeEnabled", p.thursdayOvertimeEnabled)
              put("thursdayAsHolidayWork", p.thursdayAsHolidayWork)
              put("thursdayMultiplier", p.thursdayMultiplier)
              put("weekdayOvertimeMultiplier", p.weekdayOvertimeMultiplier)
              put("holidayMultiplier", p.holidayMultiplier)
              put("latePenaltyEnabled", p.latePenaltyEnabled)
              put("underworkPenaltyEnabled", p.underworkPenaltyEnabled)
              put("graceLateMinutes", p.graceLateMinutes)
              put("customHolidaysJson", p.customHolidaysJson)
              put("updatedAt", p.updatedAt)
            }
          )
        }
      },
    )
  }

  suspend fun restoreTables(
    db: SabttimeDatabase,
    root: JSONObject,
    clearExisting: Boolean,
  ): Int {
    if (clearExisting) {
      db.payrollItemDao().clearAll()
      db.seniorityDao().clearAll()
      db.loanDao().clearInstallments()
      db.loanDao().clearLoans()
      db.companyWorkPolicyDao().clearAll()
    }
    var restored = 0

    root.optJSONArray("payrollItems")?.let { arr ->
      for (i in 0 until arr.length()) {
        val o = arr.getJSONObject(i)
        db.payrollItemDao()
          .upsert(
            PayrollItemEntity(
              id = if (clearExisting) o.optLong("id") else 0L,
              monthKey = o.getString("monthKey"),
              companyId = if (o.isNull("companyId")) null else o.optLong("companyId"),
              employeeId = if (o.isNull("employeeId")) null else o.optLong("employeeId"),
              isEarning = o.optBoolean("isEarning", true),
              itemKey = o.getString("itemKey"),
              titleFa = o.getString("titleFa"),
              isEnabled = o.optBoolean("isEnabled", true),
              amountRial = o.optString("amountRial", "0"),
              formulaExpr = o.optString("formulaExpr", ""),
              periodLabel = o.optString("periodLabel", "ماهانه"),
              isInsurable = o.optBoolean("isInsurable", false),
              isTaxable = o.optBoolean("isTaxable", false),
              isAutoCalculated = o.optBoolean("isAutoCalculated", false),
              note = o.optString("note", ""),
              calcDetail = o.optString("calcDetail", ""),
              revisionHistoryJson = o.optString("revisionHistoryJson", "[]"),
              createdAt = o.optLong("createdAt", System.currentTimeMillis()),
              updatedAt = o.optLong("updatedAt", System.currentTimeMillis()),
            )
          )
        restored++
      }
    }

    root.optJSONArray("seniorityRecords")?.let { arr ->
      for (i in 0 until arr.length()) {
        val o = arr.getJSONObject(i)
        db.seniorityDao()
          .upsert(
            SeniorityRecordEntity(
              id = if (clearExisting) o.optLong("id") else 0L,
              dedupKey = o.getString("dedupKey"),
              companyId = if (o.isNull("companyId")) null else o.optLong("companyId"),
              employeeId = if (o.isNull("employeeId")) null else o.optLong("employeeId"),
              employeeName = o.optString("employeeName", ""),
              startDateJalali = o.optString("startDateJalali", ""),
              asOfDateJalali = o.optString("asOfDateJalali", ""),
              baseDailyRateRial = o.optString("baseDailyRateRial", "0"),
              yearsCount = o.optInt("yearsCount", 0),
              monthsCount = o.optInt("monthsCount", 0),
              daysCount = o.optInt("daysCount", 0),
              calculatedAmountRial = o.optString("calculatedAmountRial", "0"),
              paidAmountRial = o.optString("paidAmountRial", "0"),
              isPaid = o.optBoolean("isPaid", false),
              paidDateJalali = o.optString("paidDateJalali", ""),
              manualOverrideReason = o.optString("manualOverrideReason", ""),
              calcDetail = o.optString("calcDetail", ""),
              createdAt = o.optLong("createdAt", System.currentTimeMillis()),
              updatedAt = o.optLong("updatedAt", System.currentTimeMillis()),
            )
          )
        restored++
      }
    }

    root.optJSONArray("companyLoans")?.let { arr ->
      for (i in 0 until arr.length()) {
        val o = arr.getJSONObject(i)
        db.loanDao()
          .upsertLoan(
            LoanEntity(
              id = if (clearExisting) o.optLong("id") else 0L,
              companyId = if (o.isNull("companyId")) null else o.optLong("companyId"),
              employeeId = if (o.isNull("employeeId")) null else o.optLong("employeeId"),
              employeeName = o.optString("employeeName", ""),
              title = o.optString("title", "وام شرکت"),
              principalRial = o.optString("principalRial", "0"),
              disbursementDateJalali = o.optString("disbursementDateJalali", ""),
              totalInstallments = o.optInt("totalInstallments", 12),
              installmentAmountRial = o.optString("installmentAmountRial", "0"),
              startDateJalali = o.optString("startDateJalali", ""),
              remainingBalanceRial = o.optString("remainingBalanceRial", "0"),
              autoDeductInPayroll = o.optBoolean("autoDeductInPayroll", true),
              status = o.optString("status", "ACTIVE"),
              notes = o.optString("notes", ""),
              scheduleHistoryJson = o.optString("scheduleHistoryJson", "[]"),
              createdAt = o.optLong("createdAt", System.currentTimeMillis()),
              updatedAt = o.optLong("updatedAt", System.currentTimeMillis()),
            )
          )
        restored++
      }
    }

    root.optJSONArray("loanInstallments")?.let { arr ->
      for (i in 0 until arr.length()) {
        val o = arr.getJSONObject(i)
        val inserted =
          db.loanDao()
            .insertInstallmentIgnore(
              LoanInstallmentEntity(
                id = if (clearExisting) o.optLong("id") else 0L,
                loanId = o.getLong("loanId"),
                monthKey = o.getString("monthKey"),
                installmentNumber = o.optInt("installmentNumber", 1),
                amountRial = o.optString("amountRial", "0"),
                paidDateJalali = o.optString("paidDateJalali", ""),
                paymentType = o.optString("paymentType", "MANUAL"),
                dedupKey = o.getString("dedupKey"),
                note = o.optString("note", ""),
                createdAt = o.optLong("createdAt", System.currentTimeMillis()),
              )
            )
        if (inserted != -1L) restored++
      }
    }

    root.optJSONArray("companyWorkPolicies")?.let { arr ->
      for (i in 0 until arr.length()) {
        val o = arr.getJSONObject(i)
        db.companyWorkPolicyDao()
          .upsert(
            CompanyWorkPolicyEntity(
              companyId = o.getLong("companyId"),
              companyName = o.optString("companyName", ""),
              dailyRequiredMinutes = o.optInt("dailyRequiredMinutes", 480),
              weeklyRequiredMinutes = o.optInt("weeklyRequiredMinutes", 2640),
              dayStatusesJson = o.optString("dayStatusesJson", "{}"),
              thursdayMode = o.optString("thursdayMode", "HALF_DAY"),
              thursdayStartMin = o.optInt("thursdayStartMin", 480),
              thursdayEndMin = o.optInt("thursdayEndMin", 720),
              thursdayRequiredMinutes = o.optInt("thursdayRequiredMinutes", 240),
              thursdayOvertimeEnabled = o.optBoolean("thursdayOvertimeEnabled", true),
              thursdayAsHolidayWork = o.optBoolean("thursdayAsHolidayWork", false),
              thursdayMultiplier = o.optString("thursdayMultiplier", "1.4"),
              weekdayOvertimeMultiplier = o.optString("weekdayOvertimeMultiplier", "1.4"),
              holidayMultiplier = o.optString("holidayMultiplier", "1.4"),
              latePenaltyEnabled = o.optBoolean("latePenaltyEnabled", true),
              underworkPenaltyEnabled = o.optBoolean("underworkPenaltyEnabled", true),
              graceLateMinutes = o.optInt("graceLateMinutes", 10),
              customHolidaysJson = o.optString("customHolidaysJson", "[]"),
              updatedAt = o.optLong("updatedAt", System.currentTimeMillis()),
            )
          )
        restored++
      }
    }

    return restored
  }
}
