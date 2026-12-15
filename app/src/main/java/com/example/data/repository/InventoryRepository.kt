package com.example.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.example.config.IntegrationMode
import com.example.config.OracleConfig
import com.example.config.OracleHealthStatus
import com.example.config.OracleSyncControls
import com.example.data.local.AuditEventEntity
import com.example.data.local.LocalTransactionEntity
import com.example.data.local.NursingStoreDao
import com.example.data.local.Phase1SeedData
import com.example.data.oracle.OracleService
import com.example.domain.model.AuditActionType
import com.example.domain.model.AuditEvent
import com.example.domain.model.LocalTransaction
import com.example.domain.model.OnHandBalance
import com.example.domain.model.OracleItem
import com.example.domain.model.OracleResult
import com.example.domain.model.QuantitySummary
import com.example.domain.model.SyncStatus
import com.example.domain.model.TransactionType
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class InventoryRepository(
  private val dao: NursingStoreDao,
  private val oracleService: OracleService,
  private val prefs: SharedPreferences? = null,
  private val nowMillis: () -> Long = { System.currentTimeMillis() },
) {
  private val seedMutex = Mutex()

  private val _controls = MutableStateFlow(
    OracleSyncControls(
      killSwitchEnabled = prefs?.getBoolean(KEY_KILL_SWITCH, false) ?: false,
      simulateOffline = prefs?.getBoolean(KEY_OFFLINE_MODE, false) ?: false,
      integrationMode = IntegrationMode.MOCK_PHASE_1,
      pinnedApiVersion = OracleConfig.PINNED_API_VERSION,
      writeGateLocked = OracleConfig.WRITE_OPERATIONS_LOCKED,
    )
  )
  val controls: StateFlow<OracleSyncControls> = _controls.asStateFlow()

  // Last verified Oracle on-hand cache for offline tolerance
  private val cachedOnHandByKey = MutableStateFlow<Map<String, List<OnHandBalance>>>(emptyMap())
  private val cachedItemsByKey = MutableStateFlow<Map<String, OracleItem>>(emptyMap())

  val allTransactions: Flow<List<LocalTransaction>> =
    dao.observeAllTransactions().map { rows -> rows.map { it.toDomain() } }

  val allAuditEvents: Flow<List<AuditEvent>> =
    dao.observeAllAuditEvents().map { rows -> rows.map { it.toDomain() } }

  suspend fun ensureSeeded() {
    seedMutex.withLock {
      if (dao.countTransactions() == 0) {
        val now = nowMillis()
        dao.insertTransactions(Phase1SeedData.initialTransactions(now))
        if (dao.countAuditEvents() == 0) {
          dao.appendAuditEvents(Phase1SeedData.initialAuditEvents(now))
        }
      }
    }
  }

  fun observeQuantitySummary(
    itemNumber: String,
    organizationCode: String,
    oracleConfirmedQty: Int,
    uom: String,
  ): Flow<QuantitySummary> {
    return dao.observeTransactionsForItem(itemNumber, organizationCode).map { rows ->
      val pendingIn = rows
        .filter {
          it.type == TransactionType.STOCK_IN.name &&
            it.syncStatus != SyncStatus.SYNCED.name &&
            it.syncStatus != SyncStatus.FAILED.name
        }
        .sumOf { it.quantity }
      val pendingOut = rows
        .filter {
          it.type == TransactionType.STOCK_OUT.name &&
            it.syncStatus != SyncStatus.SYNCED.name &&
            it.syncStatus != SyncStatus.FAILED.name
        }
        .sumOf { it.quantity }
      QuantitySummary(
        oracleConfirmedQty = oracleConfirmedQty,
        localPendingInQty = pendingIn,
        localPendingOutQty = pendingOut,
        uom = uom,
      )
    }
  }

  fun observePendingDeltaForItem(itemNumber: String, organizationCode: String): Flow<Pair<Int, Int>> {
    return dao.observeTransactionsForItem(itemNumber, organizationCode).map { rows ->
      val pendingIn = rows
        .filter {
          it.type == TransactionType.STOCK_IN.name &&
            it.syncStatus != SyncStatus.SYNCED.name &&
            it.syncStatus != SyncStatus.FAILED.name
        }
        .sumOf { it.quantity }
      val pendingOut = rows
        .filter {
          it.type == TransactionType.STOCK_OUT.name &&
            it.syncStatus != SyncStatus.SYNCED.name &&
            it.syncStatus != SyncStatus.FAILED.name
        }
        .sumOf { it.quantity }
      pendingIn to pendingOut
    }
  }

  fun getCachedOnHand(itemNumber: String, organizationCode: String): List<OnHandBalance>? {
    return cachedOnHandByKey.value[cacheKey(itemNumber, organizationCode)]
  }

  fun getCachedItem(itemNumber: String, organizationCode: String): OracleItem? {
    return cachedItemsByKey.value[cacheKey(itemNumber, organizationCode)]
  }

  suspend fun searchItems(
    itemNumberQuery: String,
    organizationCode: String,
    includeHistorical: Boolean,
  ): OracleResult<List<OracleItem>> {
    val result = oracleService.searchItems(itemNumberQuery, organizationCode, includeHistorical)
    when (result) {
      is OracleResult.Success -> {
        cachedItemsByKey.update { current ->
          current + result.data.associateBy { cacheKey(it.itemNumber, it.organizationCode) }
        }
        recordAudit(
          actionType = AuditActionType.ORACLE_SEARCH,
          itemNumber = itemNumberQuery.ifBlank { null },
          organizationCode = organizationCode.ifBlank { null },
          idempotencyKey = null,
          summary =
            "Item search returned ${result.data.size} record(s) for query \"${itemNumberQuery.ifBlank { "*" }}\" in ${organizationCode.ifBlank { "ALL" }}.",
        )
      }
      is OracleResult.Empty -> {
        recordAudit(
          actionType = AuditActionType.ORACLE_SEARCH,
          itemNumber = itemNumberQuery.ifBlank { null },
          organizationCode = organizationCode.ifBlank { null },
          idempotencyKey = null,
          summary = "Item search returned 0 records (not an authentication error).",
        )
      }
      is OracleResult.BlockedByKillSwitch -> {
        recordAudit(
          actionType = AuditActionType.ORACLE_BLOCKED,
          itemNumber = itemNumberQuery.ifBlank { null },
          organizationCode = organizationCode.ifBlank { null },
          idempotencyKey = null,
          summary = "Item search blocked immediately by global kill switch.",
        )
      }
      is OracleResult.Offline -> {
        recordAudit(
          actionType = AuditActionType.ORACLE_SEARCH,
          itemNumber = itemNumberQuery.ifBlank { null },
          organizationCode = organizationCode.ifBlank { null },
          idempotencyKey = null,
          summary = "Item search skipped while offline mode is active.",
        )
      }
      is OracleResult.Error -> {
        recordAudit(
          actionType = AuditActionType.ORACLE_SEARCH,
          itemNumber = itemNumberQuery.ifBlank { null },
          organizationCode = organizationCode.ifBlank { null },
          idempotencyKey = null,
          summary = "Item search returned validation notice ${result.errorCode}.",
        )
      }
    }
    return result
  }

  suspend fun fetchItemAndOnHand(
    itemNumber: String,
    organizationCode: String,
  ): Pair<OracleResult<OracleItem>, OracleResult<List<OnHandBalance>>> {
    val itemResult = oracleService.getItemByNumber(itemNumber, organizationCode)
    val onHandResult = oracleService.getOnHandBalances(itemNumber, organizationCode)

    if (itemResult is OracleResult.Success) {
      cachedItemsByKey.update {
        it + (cacheKey(itemResult.data.itemNumber, itemResult.data.organizationCode) to itemResult.data)
      }
    }
    if (onHandResult is OracleResult.Success) {
      cachedOnHandByKey.update {
        it + (cacheKey(itemNumber, organizationCode) to onHandResult.data)
      }
    } else if (onHandResult is OracleResult.Empty && itemResult is OracleResult.Success) {
      cachedOnHandByKey.update {
        it + (cacheKey(itemNumber, organizationCode) to emptyList())
      }
    }

    val summaryText = when (onHandResult) {
      is OracleResult.Success ->
        "On-hand lookup confirmed ${onHandResult.data.sumOf { it.oracleConfirmedQty }} ${onHandResult.data.firstOrNull()?.uom ?: ""} across ${onHandResult.data.size} bin(s)."
      is OracleResult.Empty ->
        "On-hand lookup returned no quantity record; item master existence preserved."
      is OracleResult.BlockedByKillSwitch ->
        "On-hand lookup blocked by global kill switch."
      is OracleResult.Offline ->
        "On-hand lookup deferred (offline mode active)."
      is OracleResult.Error ->
        "On-hand lookup returned error ${onHandResult.errorCode}."
    }

    recordAudit(
      actionType =
        if (onHandResult is OracleResult.BlockedByKillSwitch) AuditActionType.ORACLE_BLOCKED
        else AuditActionType.ORACLE_ON_HAND_CHECK,
      itemNumber = itemNumber,
      organizationCode = organizationCode,
      idempotencyKey = null,
      summary = summaryText,
    )

    return itemResult to onHandResult
  }

  suspend fun createLocalDraft(
    itemNumber: String,
    itemDescription: String,
    organizationCode: String,
    subinventory: String,
    locator: String,
    lotNumber: String?,
    type: TransactionType,
    quantity: Int,
    uom: String,
    reasonNote: String,
    idempotencyKey: String = generateIdempotencyKey(organizationCode),
  ): LocalTransaction {
    val now = nowMillis()
    val entity = LocalTransactionEntity(
      idempotencyKey = idempotencyKey,
      itemNumber = itemNumber.trim().uppercase(),
      itemDescription = itemDescription.trim(),
      organizationCode = organizationCode.trim().uppercase(),
      subinventory = subinventory.trim().uppercase().ifEmpty { "WARD-MAIN" },
      locator = locator.trim().uppercase().ifEmpty { "UNASSIGNED" },
      lotNumber = lotNumber?.trim()?.takeIf { it.isNotEmpty() },
      type = type.name,
      quantity = quantity,
      uom = uom.trim().uppercase().ifEmpty { "EA" },
      reasonNote = reasonNote.trim().ifEmpty { "Store movement draft" },
      syncStatus = SyncStatus.LOCAL_PENDING.name,
      oracleTransactionRef = null,
      statusDetail =
        "Stored locally only (Phase 1 read-only). Not submitted to Oracle; idempotency key assigned.",
      createdAtMillis = now,
      updatedAtMillis = now,
      isHistoricalPreserved = false,
    )
    val rowId = dao.insertTransaction(entity)
    val saved = entity.copy(id = rowId).toDomain()

    recordAudit(
      actionType = AuditActionType.DRAFT_CREATED,
      itemNumber = saved.itemNumber,
      organizationCode = saved.organizationCode,
      idempotencyKey = saved.idempotencyKey,
      summary =
        "Saved local ${saved.type.label} draft (${saved.quantity} ${saved.uom}) at ${saved.subinventory}/${saved.locator}.",
    )
    return saved
  }

  suspend fun queueLocalDraft(transaction: LocalTransaction) {
    if (transaction.isHistoricalPreserved) return
    val controlsState = _controls.value
    if (controlsState.killSwitchEnabled) {
      recordAudit(
        actionType = AuditActionType.ORACLE_BLOCKED,
        itemNumber = transaction.itemNumber,
        organizationCode = transaction.organizationCode,
        idempotencyKey = transaction.idempotencyKey,
        summary = "Queue/sync action blocked because global kill switch is ON.",
      )
      return
    }
    val detail =
      "Queued locally for future Phase 3 backend submission. Phase 1 read-only lock prevents outbound Oracle writes."
    dao.updateNonHistoricalTransactionStatus(
      transactionId = transaction.id,
      newStatus = SyncStatus.QUEUED.name,
      detail = detail,
      updatedAtMillis = nowMillis(),
    )
    recordAudit(
      actionType = AuditActionType.STATUS_CHANGED,
      itemNumber = transaction.itemNumber,
      organizationCode = transaction.organizationCode,
      idempotencyKey = transaction.idempotencyKey,
      summary = "Moved draft from ${transaction.syncStatus.displayName} to QUEUED (held by Phase 1 read-only guard).",
    )
  }

  suspend fun flagForManualReview(transaction: LocalTransaction) {
    if (transaction.isHistoricalPreserved) return
    val detail = "Flagged for supervisor and Oracle IT verification before any Phase 3 submission."
    dao.updateNonHistoricalTransactionStatus(
      transactionId = transaction.id,
      newStatus = SyncStatus.MANUAL_REVIEW.name,
      detail = detail,
      updatedAtMillis = nowMillis(),
    )
    recordAudit(
      actionType = AuditActionType.STATUS_CHANGED,
      itemNumber = transaction.itemNumber,
      organizationCode = transaction.organizationCode,
      idempotencyKey = transaction.idempotencyKey,
      summary = "Flagged transaction as MANUAL_REVIEW.",
    )
  }

  suspend fun setKillSwitch(enabled: Boolean) {
    _controls.update { it.copy(killSwitchEnabled = enabled) }
    prefs?.edit()?.putBoolean(KEY_KILL_SWITCH, enabled)?.apply()
    recordAudit(
      actionType = AuditActionType.KILL_SWITCH_TOGGLED,
      itemNumber = null,
      organizationCode = null,
      idempotencyKey = null,
      summary =
        if (enabled) "Global Oracle sync kill switch ENABLED. All Oracle calls halted immediately."
        else "Global Oracle sync kill switch DISABLED. Read-only lookups resumed.",
    )
  }

  suspend fun setOfflineMode(offline: Boolean) {
    _controls.update { it.copy(simulateOffline = offline) }
    prefs?.edit()?.putBoolean(KEY_OFFLINE_MODE, offline)?.apply()
    recordAudit(
      actionType = AuditActionType.OFFLINE_TOGGLED,
      itemNumber = null,
      organizationCode = null,
      idempotencyKey = null,
      summary =
        if (offline) "Simulated offline mode ENABLED. Local drafts remain active."
        else "Simulated offline mode DISABLED. Mock read-only service reachable.",
    )
  }

  suspend fun runHealthCheck(): OracleResult<OracleHealthStatus> {
    val result = oracleService.checkHealth()
    val summary = when (result) {
      is OracleResult.Success ->
        "Health check passed: ${result.data.mode.displayLabel}, API v${result.data.apiVersion}."
      is OracleResult.BlockedByKillSwitch ->
        "Health check blocked by global kill switch."
      is OracleResult.Offline ->
        "Health check skipped: offline mode active."
      is OracleResult.Empty -> result.message
      is OracleResult.Error -> "Health check reported ${result.errorCode}."
    }
    recordAudit(
      actionType = AuditActionType.HEALTH_CHECK,
      itemNumber = null,
      organizationCode = null,
      idempotencyKey = null,
      summary = summary,
    )
    return result
  }

  private suspend fun recordAudit(
    actionType: AuditActionType,
    itemNumber: String?,
    organizationCode: String?,
    idempotencyKey: String?,
    summary: String,
  ) {
    dao.appendAuditEvent(
      AuditEventEntity(
        timestampMillis = nowMillis(),
        actionType = actionType.name,
        actorLabel = "Store User",
        itemNumber = itemNumber,
        organizationCode = organizationCode,
        idempotencyKey = idempotencyKey,
        summary = summary,
        apiVersionPinned = _controls.value.pinnedApiVersion,
      )
    )
  }

  fun generateIdempotencyKey(organizationCode: String): String {
    val cleanOrg = organizationCode.trim().uppercase().ifEmpty { "CSGC" }
    val token = UUID.randomUUID().toString().substring(0, 8).uppercase()
    return "NS-$cleanOrg-$token"
  }

  private fun cacheKey(itemNumber: String, orgCode: String): String =
    "${itemNumber.trim().uppercase()}::${orgCode.trim().uppercase()}"

  companion object {
    private const val PREFS_NAME = "nursing_store_controls"
    private const val KEY_KILL_SWITCH = "kill_switch_enabled"
    private const val KEY_OFFLINE_MODE = "simulate_offline"

    fun createPreferences(context: Context): SharedPreferences =
      context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
  }
}
