package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * Data access object for local drafts and immutable audit log.
 * Notice: AuditEventEntity supports append-only @Insert only (no update or delete).
 * LocalTransactionEntity never exposes delete methods so historical items are preserved.
 */
@Dao
interface NursingStoreDao {
  @Query("SELECT * FROM local_transactions ORDER BY createdAtMillis DESC")
  fun observeAllTransactions(): Flow<List<LocalTransactionEntity>>

  @Query(
    "SELECT * FROM local_transactions WHERE itemNumber = :itemNumber AND organizationCode = :organizationCode ORDER BY createdAtMillis DESC"
  )
  fun observeTransactionsForItem(
    itemNumber: String,
    organizationCode: String,
  ): Flow<List<LocalTransactionEntity>>

  @Query("SELECT COUNT(*) FROM local_transactions")
  suspend fun countTransactions(): Int

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insertTransaction(entity: LocalTransactionEntity): Long

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insertTransactions(entities: List<LocalTransactionEntity>)

  @Query(
    "UPDATE local_transactions SET syncStatus = :newStatus, statusDetail = :detail, updatedAtMillis = :updatedAtMillis WHERE id = :transactionId AND isHistoricalPreserved = 0"
  )
  suspend fun updateNonHistoricalTransactionStatus(
    transactionId: Long,
    newStatus: String,
    detail: String,
    updatedAtMillis: Long,
  )

  @Query("SELECT * FROM audit_events ORDER BY timestampMillis DESC, id DESC")
  fun observeAllAuditEvents(): Flow<List<AuditEventEntity>>

  @Query("SELECT COUNT(*) FROM audit_events")
  suspend fun countAuditEvents(): Int

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun appendAuditEvent(event: AuditEventEntity): Long

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun appendAuditEvents(events: List<AuditEventEntity>)
}
