package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.local.entity.CompanyWorkPolicyEntity
import com.example.data.local.entity.LoanEntity
import com.example.data.local.entity.LoanInstallmentEntity
import com.example.data.local.entity.PayrollItemEntity
import com.example.data.local.entity.SeniorityRecordEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PayrollItemDao {
  @Query("SELECT * FROM payroll_items ORDER BY monthKey DESC, isEarning DESC, id ASC")
  fun observeAll(): Flow<List<PayrollItemEntity>>

  @Query("SELECT * FROM payroll_items WHERE monthKey = :monthKey ORDER BY isEarning DESC, id ASC")
  fun observeForMonth(monthKey: String): Flow<List<PayrollItemEntity>>

  @Query("SELECT * FROM payroll_items WHERE monthKey = :monthKey ORDER BY isEarning DESC, id ASC")
  suspend fun getForMonth(monthKey: String): List<PayrollItemEntity>

  @Query("SELECT COUNT(*) FROM payroll_items WHERE monthKey = :monthKey")
  suspend fun countForMonth(monthKey: String): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(item: PayrollItemEntity): Long

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertIgnore(item: PayrollItemEntity): Long

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertAllIgnore(items: List<PayrollItemEntity>)

  @Query("DELETE FROM payroll_items WHERE id = :id")
  suspend fun delete(id: Long)

  @Query("DELETE FROM payroll_items")
  suspend fun clearAll()
}

@Dao
interface SeniorityDao {
  @Query("SELECT * FROM seniority_records ORDER BY updatedAt DESC, id DESC")
  fun observeAll(): Flow<List<SeniorityRecordEntity>>

  @Query("SELECT * FROM seniority_records WHERE dedupKey = :dedupKey LIMIT 1")
  suspend fun getByDedupKey(dedupKey: String): SeniorityRecordEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(record: SeniorityRecordEntity): Long

  @Query("DELETE FROM seniority_records WHERE id = :id")
  suspend fun delete(id: Long)

  @Query("DELETE FROM seniority_records")
  suspend fun clearAll()
}

@Dao
interface LoanDao {
  @Query("SELECT * FROM company_loans ORDER BY CASE WHEN status = 'ACTIVE' THEN 0 ELSE 1 END, updatedAt DESC")
  fun observeAllLoans(): Flow<List<LoanEntity>>

  @Query("SELECT * FROM company_loans WHERE status = 'ACTIVE' AND autoDeductInPayroll = 1")
  suspend fun getActiveAutoDeductLoans(): List<LoanEntity>

  @Query("SELECT * FROM company_loans WHERE id = :id LIMIT 1")
  suspend fun getLoanById(id: Long): LoanEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertLoan(loan: LoanEntity): Long

  @Query("DELETE FROM company_loans WHERE id = :id")
  suspend fun deleteLoan(id: Long)

  @Query("SELECT * FROM loan_installments ORDER BY paidDateJalali DESC, id DESC")
  fun observeAllInstallments(): Flow<List<LoanInstallmentEntity>>

  @Query("SELECT * FROM loan_installments WHERE loanId = :loanId ORDER BY installmentNumber DESC, id DESC")
  suspend fun getInstallmentsForLoan(loanId: Long): List<LoanInstallmentEntity>

  @Query("SELECT * FROM loan_installments WHERE dedupKey = :dedupKey LIMIT 1")
  suspend fun getInstallmentByDedupKey(dedupKey: String): LoanInstallmentEntity?

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertInstallmentIgnore(item: LoanInstallmentEntity): Long

  @Query("DELETE FROM loan_installments WHERE loanId = :loanId")
  suspend fun deleteInstallmentsForLoan(loanId: Long)

  @Query("DELETE FROM loan_installments")
  suspend fun clearInstallments()

  @Query("DELETE FROM company_loans")
  suspend fun clearLoans()
}

@Dao
interface CompanyWorkPolicyDao {
  @Query("SELECT * FROM company_work_policies ORDER BY companyId ASC")
  fun observeAll(): Flow<List<CompanyWorkPolicyEntity>>

  @Query("SELECT * FROM company_work_policies WHERE companyId = :companyId LIMIT 1")
  fun observeForCompany(companyId: Long): Flow<CompanyWorkPolicyEntity?>

  @Query("SELECT * FROM company_work_policies WHERE companyId = :companyId LIMIT 1")
  suspend fun getForCompany(companyId: Long): CompanyWorkPolicyEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(policy: CompanyWorkPolicyEntity)

  @Query("DELETE FROM company_work_policies WHERE companyId = :companyId")
  suspend fun deleteForCompany(companyId: Long)

  @Query("DELETE FROM company_work_policies")
  suspend fun clearAll()
}
