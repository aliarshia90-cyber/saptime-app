package com.example.core.backup

import com.example.data.local.SabttimeDatabase
import com.example.data.local.entity.AuditLogEntity
import com.example.data.local.entity.CompanyEntity
import com.example.data.local.entity.LaborLawRuleEntity
import com.example.data.local.entity.NewsArticleEntity
import com.example.data.local.entity.NewsSourceEntity
import com.example.data.local.entity.PayrollPeriodEntity
import com.example.data.local.entity.PayrollSnapshotEntity
import com.example.data.local.entity.UserProfileEntity
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject

object EnterpriseBackupCodec {
  val tableKeys =
    listOf(
      "companies",
      "userProfiles",
      "payrollPeriods",
      "payrollSnapshots",
      "laborLawRules",
      "auditLogs",
      "newsSources",
      "newsArticles",
    )

  suspend fun appendEnterpriseTables(db: SabttimeDatabase, root: JSONObject) {
    val companies = db.companyDao().observeAll().first()
    val profiles = db.userProfileDao().observeAll().first()
    val periods = db.payrollEnterpriseDao().observeAllPeriods().first()
    val snapshots = db.payrollEnterpriseDao().observeAllSnapshots().first()
    val rules = db.payrollEnterpriseDao().observeAllRules().first()
    val logs = db.auditLogDao().observeAll().first()
    val sources = db.newsDao().observeSources().first()
    val articles = db.newsDao().observeBookmarked().first()

    root.put(
      "companies",
      JSONArray().apply {
        companies.forEach { c ->
          put(
            JSONObject().apply {
              put("id", c.id)
              put("name", c.name)
              put("economicCode", c.economicCode)
              put("address", c.address)
              put("phone", c.phone)
              put("defaultCutoffDay", c.defaultCutoffDay)
              put("defaultStandardHours", c.defaultStandardHours)
              put("isActive", c.isActive)
              put("createdAt", c.createdAt)
              put("updatedAt", c.updatedAt)
            }
          )
        }
      },
    )

    root.put(
      "userProfiles",
      JSONArray().apply {
        profiles.forEach { p ->
          put(
            JSONObject().apply {
              put("id", p.id)
              put("displayName", p.displayName)
              put("role", p.role)
              put("companyId", p.companyId ?: JSONObject.NULL)
              put("linkedMemberId", p.linkedMemberId ?: JSONObject.NULL)
              put("isActive", p.isActive)
              put("createdAt", p.createdAt)
            }
          )
        }
      },
    )

    root.put(
      "payrollPeriods",
      JSONArray().apply {
        periods.forEach { p ->
          put(
            JSONObject().apply {
              put("id", p.id)
              put("companyId", p.companyId ?: JSONObject.NULL)
              put("title", p.title)
              put("periodType", p.periodType)
              put("jalaliYear", p.jalaliYear)
              put("jalaliMonth", p.jalaliMonth)
              put("startDateKey", p.startDateKey)
              put("endDateKey", p.endDateKey)
              put("startDayOfMonth", p.startDayOfMonth)
              put("endDayOfMonth", p.endDayOfMonth)
              put("cutoffDay", p.cutoffDay)
              put("standardMonthlyHours", p.standardMonthlyHours)
              put("workingDaysCount", p.workingDaysCount)
              put("includeFridaysAsHolidayWork", p.includeFridaysAsHolidayWork)
              put("adjustEsfandLeapYear", p.adjustEsfandLeapYear)
              put("status", p.status)
              put("finalizedAt", p.finalizedAt ?: JSONObject.NULL)
              put("finalizedByRole", p.finalizedByRole)
              put("notes", p.notes)
              put("createdAt", p.createdAt)
            }
          )
        }
      },
    )

    root.put(
      "payrollSnapshots",
      JSONArray().apply {
        snapshots.forEach { s ->
          put(
            JSONObject().apply {
              put("id", s.id)
              put("periodId", s.periodId ?: JSONObject.NULL)
              put("companyId", s.companyId ?: JSONObject.NULL)
              put("companyName", s.companyName)
              put("employeeId", s.employeeId ?: JSONObject.NULL)
              put("employeeName", s.employeeName)
              put("monthKey", s.monthKey)
              put("periodTitle", s.periodTitle)
              put("baseSalaryRial", s.baseSalaryRial)
              put("regularHours", s.regularHours)
              put("overtimeHours", s.overtimeHours)
              put("holidayWorkHours", s.holidayWorkHours)
              put("missionDays", s.missionDays)
              put("grossPayRial", s.grossPayRial)
              put("totalDeductionsRial", s.totalDeductionsRial)
              put("netPayRial", s.netPayRial)
              put("breakdownJson", s.breakdownJson)
              put("finalizedByRole", s.finalizedByRole)
              put("finalizedAt", s.finalizedAt)
            }
          )
        }
      },
    )

    root.put(
      "laborLawRules",
      JSONArray().apply {
        rules.forEach { r ->
          put(
            JSONObject().apply {
              put("id", r.id)
              put("ruleKey", r.ruleKey)
              put("titleFa", r.titleFa)
              put("valueStr", r.valueStr)
              put("unitFa", r.unitFa)
              put("sourceTitle", r.sourceTitle)
              put("sourceUrl", r.sourceUrl)
              put("effectiveDateJalali", r.effectiveDateJalali)
              put("isActive", r.isActive)
              put("needsLegalReview", r.needsLegalReview)
              put("notes", r.notes)
              put("updatedAt", r.updatedAt)
            }
          )
        }
      },
    )

    root.put(
      "auditLogs",
      JSONArray().apply {
        logs.forEach { l ->
          put(
            JSONObject().apply {
              put("id", l.id)
              put("action", l.action)
              put("actorRole", l.actorRole)
              put("targetType", l.targetType)
              put("targetId", l.targetId)
              put("summary", l.summary)
              put("createdAt", l.createdAt)
            }
          )
        }
      },
    )

    root.put(
      "newsSources",
      JSONArray().apply {
        sources.forEach { s ->
          put(
            JSONObject().apply {
              put("id", s.id)
              put("title", s.title)
              put("feedUrl", s.feedUrl)
              put("categoryId", s.categoryId)
              put("isEnabled", s.isEnabled)
              put("isUserAdded", s.isUserAdded)
              put("lastFetchedAt", s.lastFetchedAt)
              put("lastStatusMessage", s.lastStatusMessage)
            }
          )
        }
      },
    )

    root.put(
      "newsArticles",
      JSONArray().apply {
        articles.forEach { a ->
          put(
            JSONObject().apply {
              put("id", a.id)
              put("dedupKey", a.dedupKey)
              put("sourceId", a.sourceId)
              put("sourceTitle", a.sourceTitle)
              put("title", a.title)
              put("summary", a.summary)
              put("contentText", a.contentText)
              put("linkUrl", a.linkUrl)
              put("imageUrl", a.imageUrl)
              put("categoryId", a.categoryId)
              put("publishedAt", a.publishedAt)
              put("fetchedAt", a.fetchedAt)
              put("isBookmarked", a.isBookmarked)
              put("isRead", a.isRead)
            }
          )
        }
      },
    )
  }

  suspend fun restoreEnterpriseTables(
    db: SabttimeDatabase,
    root: JSONObject,
    clearExisting: Boolean,
  ): Int {
    if (clearExisting) {
      db.companyDao().clearAll()
      db.userProfileDao().clearAll()
      db.payrollEnterpriseDao().clearPeriods()
      db.payrollEnterpriseDao().clearSnapshots()
      db.payrollEnterpriseDao().clearRules()
      db.auditLogDao().clearAll()
      db.newsDao().clearSources()
      db.newsDao().clearAllArticles()
    }
    var restored = 0

    root.optJSONArray("companies")?.let { arr ->
      for (i in 0 until arr.length()) {
        val o = arr.getJSONObject(i)
        db.companyDao()
          .upsert(
            CompanyEntity(
              id = o.optLong("id"),
              name = o.getString("name"),
              economicCode = o.optString("economicCode", ""),
              address = o.optString("address", ""),
              phone = o.optString("phone", ""),
              defaultCutoffDay = o.optInt("defaultCutoffDay", 31),
              defaultStandardHours = o.optString("defaultStandardHours", "220"),
              isActive = o.optBoolean("isActive", true),
              createdAt = o.optLong("createdAt", System.currentTimeMillis()),
              updatedAt = o.optLong("updatedAt", System.currentTimeMillis()),
            )
          )
        restored++
      }
    }

    root.optJSONArray("userProfiles")?.let { arr ->
      for (i in 0 until arr.length()) {
        val o = arr.getJSONObject(i)
        db.userProfileDao()
          .upsert(
            UserProfileEntity(
              id = o.optLong("id"),
              displayName = o.getString("displayName"),
              role = o.optString("role", "EMPLOYEE"),
              companyId = if (o.isNull("companyId")) null else o.optLong("companyId"),
              linkedMemberId = if (o.isNull("linkedMemberId")) null else o.optLong("linkedMemberId"),
              isActive = o.optBoolean("isActive", false),
              createdAt = o.optLong("createdAt", System.currentTimeMillis()),
            )
          )
        restored++
      }
    }

    root.optJSONArray("payrollPeriods")?.let { arr ->
      for (i in 0 until arr.length()) {
        val o = arr.getJSONObject(i)
        db.payrollEnterpriseDao()
          .upsertPeriod(
            PayrollPeriodEntity(
              id = o.optLong("id"),
              companyId = if (o.isNull("companyId")) null else o.optLong("companyId"),
              title = o.getString("title"),
              periodType = o.optString("periodType", "MONTHLY"),
              jalaliYear = o.getInt("jalaliYear"),
              jalaliMonth = o.getInt("jalaliMonth"),
              startDateKey = o.getString("startDateKey"),
              endDateKey = o.getString("endDateKey"),
              startDayOfMonth = o.optInt("startDayOfMonth", 1),
              endDayOfMonth = o.optInt("endDayOfMonth", 30),
              cutoffDay = o.optInt("cutoffDay", 30),
              standardMonthlyHours = o.optString("standardMonthlyHours", "220"),
              workingDaysCount = o.optInt("workingDaysCount", 26),
              includeFridaysAsHolidayWork = o.optBoolean("includeFridaysAsHolidayWork", true),
              adjustEsfandLeapYear = o.optBoolean("adjustEsfandLeapYear", true),
              status = o.optString("status", "OPEN"),
              finalizedAt = if (o.isNull("finalizedAt")) null else o.optLong("finalizedAt"),
              finalizedByRole = o.optString("finalizedByRole", ""),
              notes = o.optString("notes", ""),
              createdAt = o.optLong("createdAt", System.currentTimeMillis()),
            )
          )
        restored++
      }
    }

    root.optJSONArray("payrollSnapshots")?.let { arr ->
      for (i in 0 until arr.length()) {
        val o = arr.getJSONObject(i)
        runCatching {
          db.payrollEnterpriseDao()
            .insertSnapshotImmutable(
              PayrollSnapshotEntity(
                id = if (clearExisting) o.optLong("id") else 0L,
                periodId = if (o.isNull("periodId")) null else o.optLong("periodId"),
                companyId = if (o.isNull("companyId")) null else o.optLong("companyId"),
                companyName = o.optString("companyName", ""),
                employeeId = if (o.isNull("employeeId")) null else o.optLong("employeeId"),
                employeeName = o.optString("employeeName", ""),
                monthKey = o.getString("monthKey"),
                periodTitle = o.optString("periodTitle", ""),
                baseSalaryRial = o.optString("baseSalaryRial", "0"),
                regularHours = o.optString("regularHours", "0"),
                overtimeHours = o.optString("overtimeHours", "0"),
                holidayWorkHours = o.optString("holidayWorkHours", "0"),
                missionDays = o.optInt("missionDays", 0),
                grossPayRial = o.optString("grossPayRial", "0"),
                totalDeductionsRial = o.optString("totalDeductionsRial", "0"),
                netPayRial = o.optString("netPayRial", "0"),
                breakdownJson = o.optString("breakdownJson", "{}"),
                finalizedByRole = o.optString("finalizedByRole", ""),
                finalizedAt = o.optLong("finalizedAt", System.currentTimeMillis()),
              )
            )
          restored++
        }
      }
    }

    root.optJSONArray("laborLawRules")?.let { arr ->
      for (i in 0 until arr.length()) {
        val o = arr.getJSONObject(i)
        db.payrollEnterpriseDao()
          .upsertRule(
            LaborLawRuleEntity(
              id = o.optLong("id"),
              ruleKey = o.getString("ruleKey"),
              titleFa = o.getString("titleFa"),
              valueStr = o.optString("valueStr", ""),
              unitFa = o.optString("unitFa", ""),
              sourceTitle = o.optString("sourceTitle", ""),
              sourceUrl = o.optString("sourceUrl", ""),
              effectiveDateJalali = o.optString("effectiveDateJalali", ""),
              isActive = o.optBoolean("isActive", false),
              needsLegalReview = o.optBoolean("needsLegalReview", true),
              notes = o.optString("notes", ""),
              updatedAt = o.optLong("updatedAt", System.currentTimeMillis()),
            )
          )
        restored++
      }
    }

    root.optJSONArray("auditLogs")?.let { arr ->
      for (i in 0 until arr.length()) {
        val o = arr.getJSONObject(i)
        db.auditLogDao()
          .insert(
            AuditLogEntity(
              id = o.optLong("id"),
              action = o.getString("action"),
              actorRole = o.optString("actorRole", ""),
              targetType = o.optString("targetType", ""),
              targetId = o.optString("targetId", ""),
              summary = o.optString("summary", ""),
              createdAt = o.optLong("createdAt", System.currentTimeMillis()),
            )
          )
        restored++
      }
    }

    root.optJSONArray("newsSources")?.let { arr ->
      for (i in 0 until arr.length()) {
        val o = arr.getJSONObject(i)
        db.newsDao()
          .upsertSource(
            NewsSourceEntity(
              id = o.optLong("id"),
              title = o.getString("title"),
              feedUrl = o.getString("feedUrl"),
              categoryId = o.optString("categoryId", "labor_law"),
              isEnabled = o.optBoolean("isEnabled", true),
              isUserAdded = o.optBoolean("isUserAdded", true),
              lastFetchedAt = o.optLong("lastFetchedAt", 0L),
              lastStatusMessage = o.optString("lastStatusMessage", ""),
            )
          )
        restored++
      }
    }

    root.optJSONArray("newsArticles")?.let { arr ->
      for (i in 0 until arr.length()) {
        val o = arr.getJSONObject(i)
        val inserted =
          db.newsDao()
            .insertArticleIgnore(
              NewsArticleEntity(
                id = if (clearExisting) o.optLong("id") else 0L,
                dedupKey = o.getString("dedupKey"),
                sourceId = o.optLong("sourceId", 0L),
                sourceTitle = o.optString("sourceTitle", ""),
                title = o.getString("title"),
                summary = o.optString("summary", ""),
                contentText = o.optString("contentText", ""),
                linkUrl = o.optString("linkUrl", ""),
                imageUrl = o.optString("imageUrl", ""),
                categoryId = o.optString("categoryId", "labor_law"),
                publishedAt = o.optLong("publishedAt", 0L),
                fetchedAt = o.optLong("fetchedAt", System.currentTimeMillis()),
                isBookmarked = o.optBoolean("isBookmarked", false),
                isRead = o.optBoolean("isRead", false),
              )
            )
        if (inserted != -1L) restored++
      }
    }

    return restored
  }
}
