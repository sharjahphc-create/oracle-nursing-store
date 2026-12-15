package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.config.OracleConfig
import com.example.config.OracleHealthStatus
import com.example.config.OracleSyncControls
import com.example.data.local.NursingStoreDatabase
import com.example.data.oracle.MockOracleService
import com.example.data.repository.InventoryRepository
import com.example.domain.model.AuditEvent
import com.example.domain.model.LocalTransaction
import com.example.domain.model.OnHandBalance
import com.example.domain.model.OracleItem
import com.example.domain.model.OracleResult
import com.example.domain.model.QuantitySummary
import com.example.domain.model.SyncStatus
import com.example.domain.model.TransactionType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ItemSearchUiState(
  val itemNumberQuery: String = "SSU30001",
  val organizationCode: String = OracleConfig.DEFAULT_ORGANIZATION_CODE,
  val includeHistorical: Boolean = true,
  val isLoading: Boolean = false,
  val result: OracleResult<List<OracleItem>>? = null,
)

data class OnHandUiState(
  val selectedItemNumber: String = "SSU30001",
  val selectedOrganizationCode: String = OracleConfig.DEFAULT_ORGANIZATION_CODE,
  val isLoading: Boolean = false,
  val itemResult: OracleResult<OracleItem>? = null,
  val balancesResult: OracleResult<List<OnHandBalance>>? = null,
  val cachedItem: OracleItem? = null,
  val cachedBalances: List<OnHandBalance>? = null,
  val isShowingCachedOffline: Boolean = false,
)

data class DraftFormUiState(
  val itemNumber: String = "SSU30001",
  val organizationCode: String = OracleConfig.DEFAULT_ORGANIZATION_CODE,
  val itemDescription: String =
    "Syringe 1ml (TB) with 0.01 Graduations, Needle G25-G27 x 5/8\" disp.st.",
  val subinventory: String = "WARD-MAIN",
  val locator: String = "A-01-02",
  val lotNumber: String = "SYR-2604A",
  val type: TransactionType = TransactionType.STOCK_OUT,
  val quantityInput: String = "5",
  val uom: String = "EA",
  val reasonNote: String = "",
  val idempotencyKey: String = "",
  val validationError: String? = null,
  val savedConfirmation: String? = null,
  val matchedItemStatus: OracleItem? = null,
)

class NursingStoreViewModel(application: Application) : AndroidViewModel(application) {

  private val repository: InventoryRepository

  val controls: StateFlow<OracleSyncControls>
  val transactions: StateFlow<List<LocalTransaction>>
  val auditEvents: StateFlow<List<AuditEvent>>

  private val _searchState = MutableStateFlow(ItemSearchUiState())
  val searchState: StateFlow<ItemSearchUiState> = _searchState.asStateFlow()

  private val _onHandState = MutableStateFlow(OnHandUiState())
  val onHandState: StateFlow<OnHandUiState> = _onHandState.asStateFlow()

  private val _draftFormState = MutableStateFlow(DraftFormUiState())
  val draftFormState: StateFlow<DraftFormUiState> = _draftFormState.asStateFlow()

  private val _syncFilter = MutableStateFlow<SyncStatus?>(null)
  val syncFilter: StateFlow<SyncStatus?> = _syncFilter.asStateFlow()

  private val _healthCheckResult = MutableStateFlow<OracleResult<OracleHealthStatus>?>(null)
  val healthCheckResult: StateFlow<OracleResult<OracleHealthStatus>?> =
    _healthCheckResult.asStateFlow()

  val onHandSummary: StateFlow<QuantitySummary>
  val draftItemSummary: StateFlow<QuantitySummary>

  init {
    val db = NursingStoreDatabase.getInstance(application)
    val prefs = InventoryRepository.createPreferences(application)
    lateinit var repoRef: InventoryRepository
    val mockOracle = MockOracleService(controlsProvider = { repoRef.controls.value })
    repoRef = InventoryRepository(dao = db.nursingStoreDao(), oracleService = mockOracle, prefs = prefs)
    repository = repoRef

    controls = repository.controls
    transactions =
      repository.allTransactions.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
      )
    auditEvents =
      repository.allAuditEvents.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
      )

    onHandSummary =
      combine(_onHandState, transactions) { state, txList ->
        val itemNo = state.selectedItemNumber.trim().uppercase()
        val org = state.selectedOrganizationCode.trim().uppercase()
        val activeBalances =
          (state.balancesResult as? OracleResult.Success)?.data ?: state.cachedBalances.orEmpty()
        val oracleConfirmed = activeBalances.sumOf { it.oracleConfirmedQty }
        val uom =
          (state.itemResult as? OracleResult.Success)?.data?.uom
            ?: state.cachedItem?.uom
            ?: activeBalances.firstOrNull()?.uom
            ?: "EA"
        val matching = txList.filter {
          it.itemNumber.equals(itemNo, ignoreCase = true) &&
            it.organizationCode.equals(org, ignoreCase = true) &&
            it.syncStatus != SyncStatus.SYNCED &&
            it.syncStatus != SyncStatus.FAILED
        }
        QuantitySummary(
          oracleConfirmedQty = oracleConfirmed,
          localPendingInQty =
            matching.filter { it.type == TransactionType.STOCK_IN }.sumOf { it.quantity },
          localPendingOutQty =
            matching.filter { it.type == TransactionType.STOCK_OUT }.sumOf { it.quantity },
          uom = uom,
        )
      }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = QuantitySummary(0, 0, 0, "EA"),
      )

    draftItemSummary =
      combine(_draftFormState, transactions) { form, txList ->
        val itemNo = form.itemNumber.trim().uppercase()
        val org = form.organizationCode.trim().uppercase()
        val cachedBal = repository.getCachedOnHand(itemNo, org).orEmpty()
        val oracleQty = cachedBal.sumOf { it.oracleConfirmedQty }
        val matching = txList.filter {
          it.itemNumber.equals(itemNo, ignoreCase = true) &&
            it.organizationCode.equals(org, ignoreCase = true) &&
            it.syncStatus != SyncStatus.SYNCED &&
            it.syncStatus != SyncStatus.FAILED
        }
        QuantitySummary(
          oracleConfirmedQty = oracleQty,
          localPendingInQty =
            matching.filter { it.type == TransactionType.STOCK_IN }.sumOf { it.quantity },
          localPendingOutQty =
            matching.filter { it.type == TransactionType.STOCK_OUT }.sumOf { it.quantity },
          uom = form.uom.ifBlank { "EA" },
        )
      }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = QuantitySummary(0, 0, 0, "EA"),
      )

    _draftFormState.update {
      it.copy(idempotencyKey = repository.generateIdempotencyKey(it.organizationCode))
    }

    viewModelScope.launch {
      repository.ensureSeeded()
      performSearch()
      loadOnHand("SSU30001", "CSGC")
    }
  }

  fun updateSearchQuery(query: String) {
    _searchState.update { it.copy(itemNumberQuery = query) }
  }

  fun updateSearchOrganization(org: String) {
    _searchState.update { it.copy(organizationCode = org) }
    performSearch()
  }

  fun toggleIncludeHistorical(include: Boolean) {
    _searchState.update { it.copy(includeHistorical = include) }
    performSearch()
  }

  fun applyQuickSearch(itemNumber: String, org: String) {
    _searchState.update {
      it.copy(itemNumberQuery = itemNumber, organizationCode = org, includeHistorical = true)
    }
    performSearch()
  }

  fun performSearch() {
    val current = _searchState.value
    viewModelScope.launch {
      _searchState.update { it.copy(isLoading = true) }
      val result =
        repository.searchItems(
          itemNumberQuery = current.itemNumberQuery,
          organizationCode = current.organizationCode,
          includeHistorical = current.includeHistorical,
        )
      _searchState.update { it.copy(isLoading = false, result = result) }
    }
  }

  fun loadOnHand(itemNumber: String, organizationCode: String) {
    val cleanItem = itemNumber.trim().uppercase()
    val cleanOrg = organizationCode.trim().uppercase()
    viewModelScope.launch {
      _onHandState.update {
        it.copy(
          selectedItemNumber = cleanItem,
          selectedOrganizationCode = cleanOrg,
          isLoading = true,
        )
      }
      val (itemRes, balancesRes) = repository.fetchItemAndOnHand(cleanItem, cleanOrg)
      val cachedItem = repository.getCachedItem(cleanItem, cleanOrg)
      val cachedBalances = repository.getCachedOnHand(cleanItem, cleanOrg)
      val usingCached =
        (balancesRes is OracleResult.Offline || balancesRes is OracleResult.BlockedByKillSwitch) &&
          cachedBalances != null

      _onHandState.update {
        it.copy(
          isLoading = false,
          itemResult = itemRes,
          balancesResult = balancesRes,
          cachedItem = cachedItem,
          cachedBalances = cachedBalances,
          isShowingCachedOffline = usingCached,
        )
      }
    }
  }

  fun prepareDraftForItem(
    item: OracleItem,
    subinventory: String? = null,
    locator: String? = null,
    lotNumber: String? = null,
  ) {
    val firstCached = repository.getCachedOnHand(item.itemNumber, item.organizationCode)?.firstOrNull()
    _draftFormState.update {
      it.copy(
        itemNumber = item.itemNumber,
        organizationCode = item.organizationCode,
        itemDescription = item.description,
        subinventory = subinventory ?: firstCached?.subinventory ?: "WARD-MAIN",
        locator = locator ?: firstCached?.locator ?: "A-01-01",
        lotNumber = lotNumber ?: firstCached?.lotNumber.orEmpty(),
        uom = item.uom,
        idempotencyKey = repository.generateIdempotencyKey(item.organizationCode),
        validationError = null,
        savedConfirmation = null,
        matchedItemStatus = item,
      )
    }
  }

  fun updateDraftField(
    itemNumber: String? = null,
    organizationCode: String? = null,
    subinventory: String? = null,
    locator: String? = null,
    lotNumber: String? = null,
    type: TransactionType? = null,
    quantityInput: String? = null,
    reasonNote: String? = null,
  ) {
    _draftFormState.update { current ->
      val nextOrg = organizationCode ?: current.organizationCode
      val nextItem = itemNumber ?: current.itemNumber
      val cachedItem = repository.getCachedItem(nextItem, nextOrg)
      current.copy(
        itemNumber = nextItem,
        organizationCode = nextOrg,
        itemDescription = cachedItem?.description ?: current.itemDescription,
        uom = cachedItem?.uom ?: current.uom,
        subinventory = subinventory ?: current.subinventory,
        locator = locator ?: current.locator,
        lotNumber = lotNumber ?: current.lotNumber,
        type = type ?: current.type,
        quantityInput = quantityInput ?: current.quantityInput,
        reasonNote = reasonNote ?: current.reasonNote,
        validationError = null,
        savedConfirmation = null,
        matchedItemStatus = cachedItem,
      )
    }
  }

  fun regenerateIdempotencyKey() {
    _draftFormState.update {
      it.copy(
        idempotencyKey = repository.generateIdempotencyKey(it.organizationCode),
        savedConfirmation = null,
      )
    }
  }

  fun saveLocalDraft() {
    val form = _draftFormState.value
    val cleanItem = form.itemNumber.trim().uppercase()
    if (cleanItem.isEmpty()) {
      _draftFormState.update {
        it.copy(validationError = "Enter or select a valid Oracle item number.")
      }
      return
    }
    val cachedItem = form.matchedItemStatus ?: repository.getCachedItem(cleanItem, form.organizationCode)
    if (cachedItem != null && !cachedItem.canCreateMovement) {
      _draftFormState.update {
        it.copy(
          validationError =
            "Item $cleanItem is ${cachedItem.status.name}. Historical and inactive items cannot be used for new stock movements."
        )
      }
      return
    }
    val qty = form.quantityInput.trim().toIntOrNull()
    if (qty == null || qty <= 0) {
      _draftFormState.update {
        it.copy(validationError = "Enter a whole number quantity greater than zero.")
      }
      return
    }

    viewModelScope.launch {
      val saved =
        repository.createLocalDraft(
          itemNumber = cleanItem,
          itemDescription = form.itemDescription.ifBlank { "Hospital store supply ($cleanItem)" },
          organizationCode = form.organizationCode.ifBlank { OracleConfig.DEFAULT_ORGANIZATION_CODE },
          subinventory = form.subinventory,
          locator = form.locator,
          lotNumber = form.lotNumber,
          type = form.type,
          quantity = qty,
          uom = form.uom,
          reasonNote = form.reasonNote,
          idempotencyKey = form.idempotencyKey,
        )
      _draftFormState.update {
        it.copy(
          quantityInput = "",
          reasonNote = "",
          idempotencyKey = repository.generateIdempotencyKey(it.organizationCode),
          validationError = null,
          savedConfirmation = saved.idempotencyKey,
        )
      }
    }
  }

  fun setSyncFilter(status: SyncStatus?) {
    _syncFilter.value = status
  }

  fun queueTransaction(tx: LocalTransaction) {
    viewModelScope.launch { repository.queueLocalDraft(tx) }
  }

  fun flagManualReview(tx: LocalTransaction) {
    viewModelScope.launch { repository.flagForManualReview(tx) }
  }

  fun toggleKillSwitch(enabled: Boolean) {
    viewModelScope.launch { repository.setKillSwitch(enabled) }
  }

  fun toggleOfflineMode(offline: Boolean) {
    viewModelScope.launch { repository.setOfflineMode(offline) }
  }

  fun runAdapterHealthCheck() {
    viewModelScope.launch {
      val res = repository.runHealthCheck()
      _healthCheckResult.value = res
    }
  }
}
