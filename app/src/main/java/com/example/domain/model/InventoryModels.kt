package com.example.domain.model

enum class ItemStatus {
  ACTIVE,
  INACTIVE,
  OBSOLETE,
}

data class OracleItem(
  val itemNumber: String,
  val description: String,
  val organizationCode: String,
  val uom: String,
  val status: ItemStatus,
  val lotControlled: Boolean,
  val lastConfirmedAtMillis: Long,
) {
  val isHistoricalOrObsolete: Boolean
    get() = status == ItemStatus.OBSOLETE

  val canCreateMovement: Boolean
    get() = status == ItemStatus.ACTIVE
}

data class OnHandBalance(
  val id: String,
  val itemNumber: String,
  val organizationCode: String,
  val subinventory: String,
  val locator: String,
  val lotNumber: String?,
  val expiryDate: String?,
  val oracleConfirmedQty: Int,
  val uom: String,
  val lastSyncedAtMillis: Long,
)

enum class TransactionType(val label: String) {
  STOCK_IN("Stock IN"),
  STOCK_OUT("Stock OUT"),
}

enum class SyncStatus(val displayName: String, val description: String) {
  LOCAL_PENDING("LOCAL_PENDING", "Saved locally on device; not yet queued for integration."),
  QUEUED("QUEUED", "Waiting in local queue; held while Phase 1 read-only lock is active."),
  SUBMITTED("SUBMITTED", "Sent to integration backend; awaiting Oracle confirmation."),
  PROCESSING("PROCESSING", "Oracle Fusion SCM is currently processing the staged transaction."),
  SYNCED("SYNCED", "Oracle confirmation received and transaction reference verified."),
  RETRYING("RETRYING", "Temporary upstream or throttling error; safe retry scheduled."),
  FAILED("FAILED", "Rejected by Oracle or validation rule; requires correction."),
  MANUAL_REVIEW("MANUAL_REVIEW", "Flagged for authorized store supervisor or Oracle IT review."),
}

data class LocalTransaction(
  val id: Long = 0,
  val idempotencyKey: String,
  val itemNumber: String,
  val itemDescription: String,
  val organizationCode: String,
  val subinventory: String,
  val locator: String,
  val lotNumber: String?,
  val type: TransactionType,
  val quantity: Int,
  val uom: String,
  val reasonNote: String,
  val syncStatus: SyncStatus,
  val oracleTransactionRef: String?,
  val statusDetail: String,
  val createdAtMillis: Long,
  val updatedAtMillis: Long,
  val isHistoricalPreserved: Boolean = false,
)

enum class AuditActionType(val label: String) {
  ORACLE_SEARCH("Oracle Item Lookup"),
  ORACLE_ON_HAND_CHECK("Oracle On-Hand Lookup"),
  DRAFT_CREATED("Local Draft Created"),
  STATUS_CHANGED("Sync Status Updated"),
  KILL_SWITCH_TOGGLED("Kill Switch Toggled"),
  OFFLINE_TOGGLED("Offline Mode Toggled"),
  HEALTH_CHECK("Adapter Health Check"),
  ORACLE_BLOCKED("Sync Blocked by Guard"),
}

data class AuditEvent(
  val id: Long = 0,
  val timestampMillis: Long,
  val actionType: AuditActionType,
  val actorLabel: String,
  val itemNumber: String?,
  val organizationCode: String?,
  val idempotencyKey: String?,
  val summary: String,
  val apiVersionPinned: String,
)

data class QuantitySummary(
  val oracleConfirmedQty: Int,
  val localPendingInQty: Int,
  val localPendingOutQty: Int,
  val uom: String,
) {
  val localPendingNetDelta: Int
    get() = localPendingInQty - localPendingOutQty

  val derivedAvailableQty: Int
    get() = oracleConfirmedQty + localPendingNetDelta
}

sealed class OracleResult<out T> {
  data class Success<T>(val data: T, val apiVersion: String, val servedFromMock: Boolean = true) :
    OracleResult<T>()

  data class Empty(val message: String, val apiVersion: String) : OracleResult<Nothing>()

  data class BlockedByKillSwitch(val message: String, val apiVersion: String) :
    OracleResult<Nothing>()

  data class Offline(val message: String, val apiVersion: String) : OracleResult<Nothing>()

  data class Error(val userMessage: String, val errorCode: String, val apiVersion: String) :
    OracleResult<Nothing>()
}
