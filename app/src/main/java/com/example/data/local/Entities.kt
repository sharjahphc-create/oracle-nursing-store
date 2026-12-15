package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.domain.model.AuditActionType
import com.example.domain.model.AuditEvent
import com.example.domain.model.LocalTransaction
import com.example.domain.model.SyncStatus
import com.example.domain.model.TransactionType

@Entity(
  tableName = "local_transactions",
  indices = [Index(value = ["idempotencyKey"], unique = true)],
)
data class LocalTransactionEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val idempotencyKey: String,
  val itemNumber: String,
  val itemDescription: String,
  val organizationCode: String,
  val subinventory: String,
  val locator: String,
  val lotNumber: String?,
  val type: String,
  val quantity: Int,
  val uom: String,
  val reasonNote: String,
  val syncStatus: String,
  val oracleTransactionRef: String?,
  val statusDetail: String,
  val createdAtMillis: Long,
  val updatedAtMillis: Long,
  val isHistoricalPreserved: Boolean,
) {
  fun toDomain(): LocalTransaction = LocalTransaction(
    id = id,
    idempotencyKey = idempotencyKey,
    itemNumber = itemNumber,
    itemDescription = itemDescription,
    organizationCode = organizationCode,
    subinventory = subinventory,
    locator = locator,
    lotNumber = lotNumber,
    type = TransactionType.valueOf(type),
    quantity = quantity,
    uom = uom,
    reasonNote = reasonNote,
    syncStatus = SyncStatus.valueOf(syncStatus),
    oracleTransactionRef = oracleTransactionRef,
    statusDetail = statusDetail,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis,
    isHistoricalPreserved = isHistoricalPreserved,
  )

  companion object {
    fun fromDomain(tx: LocalTransaction): LocalTransactionEntity = LocalTransactionEntity(
      id = tx.id,
      idempotencyKey = tx.idempotencyKey,
      itemNumber = tx.itemNumber,
      itemDescription = tx.itemDescription,
      organizationCode = tx.organizationCode,
      subinventory = tx.subinventory,
      locator = tx.locator,
      lotNumber = tx.lotNumber,
      type = tx.type.name,
      quantity = tx.quantity,
      uom = tx.uom,
      reasonNote = tx.reasonNote,
      syncStatus = tx.syncStatus.name,
      oracleTransactionRef = tx.oracleTransactionRef,
      statusDetail = tx.statusDetail,
      createdAtMillis = tx.createdAtMillis,
      updatedAtMillis = tx.updatedAtMillis,
      isHistoricalPreserved = tx.isHistoricalPreserved,
    )
  }
}

@Entity(tableName = "audit_events")
data class AuditEventEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val timestampMillis: Long,
  val actionType: String,
  val actorLabel: String,
  val itemNumber: String?,
  val organizationCode: String?,
  val idempotencyKey: String?,
  val summary: String,
  val apiVersionPinned: String,
) {
  fun toDomain(): AuditEvent = AuditEvent(
    id = id,
    timestampMillis = timestampMillis,
    actionType = AuditActionType.valueOf(actionType),
    actorLabel = actorLabel,
    itemNumber = itemNumber,
    organizationCode = organizationCode,
    idempotencyKey = idempotencyKey,
    summary = summary,
    apiVersionPinned = apiVersionPinned,
  )

  companion object {
    fun fromDomain(event: AuditEvent): AuditEventEntity = AuditEventEntity(
      id = event.id,
      timestampMillis = event.timestampMillis,
      actionType = event.actionType.name,
      actorLabel = event.actorLabel,
      itemNumber = event.itemNumber,
      organizationCode = event.organizationCode,
      idempotencyKey = event.idempotencyKey,
      summary = event.summary,
      apiVersionPinned = event.apiVersionPinned,
    )
  }
}
