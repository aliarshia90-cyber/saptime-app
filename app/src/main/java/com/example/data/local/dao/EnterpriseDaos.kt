package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.local.entity.AuditLogEntity
import com.example.data.local.entity.CompanyEntity
import com.example.data.local.entity.LaborLawRuleEntity
import com.example.data.local.entity.NewsArticleEntity
import com.example.data.local.entity.NewsSourceEntity
import com.example.data.local.entity.PayrollPeriodEntity
import com.example.data.local.entity.PayrollSnapshotEntity
import com.example.data.local.entity.UserProfileEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CompanyDao {
  @Query("SELECT * FROM companies ORDER BY isActive DESC, id ASC")
  fun observeAll(): Flow<List<CompanyEntity>>

  @Query("SELECT * FROM companies WHERE id = :id LIMIT 1")
  suspend fun getById(id: Long): CompanyEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(company: CompanyEntity): Long

  @Query("DELETE FROM companies WHERE id = :id")
  suspend fun delete(id: Long)

  @Query("DELETE FROM companies")
  suspend fun clearAll()
}

@Dao
interface UserProfileDao {
  @Query("SELECT * FROM user_profiles ORDER BY isActive DESC, id ASC")
  fun observeAll(): Flow<List<UserProfileEntity>>

  @Query("SELECT * FROM user_profiles WHERE isActive = 1 LIMIT 1")
  fun observeActive(): Flow<UserProfileEntity?>

  @Query("SELECT COUNT(*) FROM user_profiles")
  suspend fun count(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(profile: UserProfileEntity): Long

  @Query("UPDATE user_profiles SET isActive = CASE WHEN id = :profileId THEN 1 ELSE 0 END")
  suspend fun setActive(profileId: Long)

  @Query("DELETE FROM user_profiles WHERE id = :id")
  suspend fun delete(id: Long)

  @Query("DELETE FROM user_profiles")
  suspend fun clearAll()
}

@Dao
interface PayrollEnterpriseDao {
  @Query("SELECT * FROM payroll_periods ORDER BY jalaliYear DESC, jalaliMonth DESC, id DESC")
  fun observeAllPeriods(): Flow<List<PayrollPeriodEntity>>

  @Query("SELECT * FROM payroll_periods ORDER BY startDateKey ASC")
  suspend fun getAllPeriodsList(): List<PayrollPeriodEntity>

  @Query("SELECT * FROM payroll_periods WHERE id = :id LIMIT 1")
  suspend fun getPeriodById(id: Long): PayrollPeriodEntity?

  @Query("SELECT * FROM payroll_periods WHERE jalaliYear = :year AND jalaliMonth = :month LIMIT 1")
  suspend fun getPeriodForMonth(year: Int, month: Int): PayrollPeriodEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertPeriod(period: PayrollPeriodEntity): Long

  @Query("DELETE FROM payroll_periods WHERE id = :id AND status != 'FINALIZED'")
  suspend fun deleteOpenPeriod(id: Long): Int

  @Query("DELETE FROM payroll_periods")
  suspend fun clearPeriods()

  @Query("SELECT * FROM payroll_snapshots ORDER BY finalizedAt DESC, id DESC")
  fun observeAllSnapshots(): Flow<List<PayrollSnapshotEntity>>

  @Query("SELECT * FROM payroll_snapshots WHERE monthKey = :monthKey ORDER BY finalizedAt DESC")
  fun observeSnapshotsForMonth(monthKey: String): Flow<List<PayrollSnapshotEntity>>

  @Query("SELECT * FROM payroll_snapshots WHERE monthKey = :monthKey AND employeeId IS NULL LIMIT 1")
  suspend fun getPersonalSnapshotForMonth(monthKey: String): PayrollSnapshotEntity?

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insertSnapshotImmutable(snapshot: PayrollSnapshotEntity): Long

  @Query("DELETE FROM payroll_snapshots")
  suspend fun clearSnapshots()

  @Query("SELECT * FROM labor_law_rules ORDER BY id ASC")
  fun observeAllRules(): Flow<List<LaborLawRuleEntity>>

  @Query("SELECT * FROM labor_law_rules WHERE ruleKey = :key LIMIT 1")
  suspend fun getRuleByKey(key: String): LaborLawRuleEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertRule(rule: LaborLawRuleEntity): Long

  @Query("DELETE FROM labor_law_rules WHERE id = :id")
  suspend fun deleteRule(id: Long)

  @Query("DELETE FROM labor_law_rules")
  suspend fun clearRules()
}

@Dao
interface AuditLogDao {
  @Query("SELECT * FROM audit_logs ORDER BY createdAt DESC, id DESC LIMIT 200")
  fun observeRecent(): Flow<List<AuditLogEntity>>

  @Query("SELECT * FROM audit_logs ORDER BY createdAt DESC, id DESC")
  fun observeAll(): Flow<List<AuditLogEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(log: AuditLogEntity): Long

  @Query("DELETE FROM audit_logs")
  suspend fun clearAll()
}

@Dao
interface NewsDao {
  @Query("SELECT * FROM news_sources ORDER BY isEnabled DESC, id ASC")
  fun observeSources(): Flow<List<NewsSourceEntity>>

  @Query("SELECT * FROM news_sources WHERE isEnabled = 1 ORDER BY id ASC")
  suspend fun getEnabledSources(): List<NewsSourceEntity>

  @Query("SELECT COUNT(*) FROM news_sources")
  suspend fun countSources(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertSource(source: NewsSourceEntity): Long

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertSourceIgnore(source: NewsSourceEntity): Long

  @Query("UPDATE news_sources SET lastFetchedAt = :ts, lastStatusMessage = :status WHERE id = :id")
  suspend fun updateSourceStatus(id: Long, ts: Long, status: String)

  @Query("DELETE FROM news_sources WHERE id = :id")
  suspend fun deleteSource(id: Long)

  @Query("DELETE FROM news_sources")
  suspend fun clearSources()

  @Query("SELECT * FROM news_articles ORDER BY publishedAt DESC, fetchedAt DESC")
  fun observeAllArticles(): Flow<List<NewsArticleEntity>>

  @Query("SELECT * FROM news_articles WHERE isBookmarked = 1 ORDER BY publishedAt DESC")
  fun observeBookmarked(): Flow<List<NewsArticleEntity>>

  @Query("SELECT * FROM news_articles WHERE dedupKey = :dedupKey LIMIT 1")
  suspend fun getByDedupKey(dedupKey: String): NewsArticleEntity?

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertArticleIgnore(article: NewsArticleEntity): Long

  @Query("UPDATE news_articles SET isBookmarked = :bookmarked WHERE id = :id")
  suspend fun setBookmarked(id: Long, bookmarked: Boolean)

  @Query("UPDATE news_articles SET isRead = 1 WHERE id = :id")
  suspend fun markRead(id: Long)

  @Query("DELETE FROM news_articles WHERE isBookmarked = 0")
  suspend fun clearUnbookmarkedCache()

  @Query("DELETE FROM news_articles")
  suspend fun clearAllArticles()
}
