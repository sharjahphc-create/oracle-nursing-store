package com.example.data.oracle

import com.example.config.OracleConfig
import com.example.config.OracleHealthStatus
import com.example.config.OracleSyncControls
import com.example.domain.model.ItemStatus
import com.example.domain.model.OnHandBalance
import com.example.domain.model.OracleItem
import com.example.domain.model.OracleResult

/**
 * Phase 1 read-only mock implementation of OracleService.
 * Contains zero credentials, tokens, or outbound network calls.
 * Independently testable via injected controlsProvider and clock.
 */
class MockOracleService(
  private val controlsProvider: () -> OracleSyncControls,
  private val nowMillis: () -> Long = { System.currentTimeMillis() },
) : OracleService {

  private val baseTimestamp = 1765742400000L // Dec 14, 2026 reference

  private val mockItems: List<OracleItem> = listOf(
    OracleItem(
      itemNumber = "SSU30001",
      description = "Syringe 1ml (TB) with 0.01 Graduations, Needle G25-G27 x 5/8\" disp.st.",
      organizationCode = "CSGC",
      uom = "EA",
      status = ItemStatus.ACTIVE,
      lotControlled = true,
      lastConfirmedAtMillis = baseTimestamp,
    ),
    OracleItem(
      itemNumber = "NSG40210",
      description = "Sterile Gauze Swab 10x10cm 8-ply (Pack of 5)",
      organizationCode = "CSGC",
      uom = "PK",
      status = ItemStatus.ACTIVE,
      lotControlled = true,
      lastConfirmedAtMillis = baseTimestamp,
    ),
    OracleItem(
      itemNumber = "GLV70500",
      description = "Nitrile Examination Gloves Medium Powder-Free (Box/100)",
      organizationCode = "CSGC",
      uom = "BX",
      status = ItemStatus.ACTIVE,
      lotControlled = true,
      lastConfirmedAtMillis = baseTimestamp,
    ),
    OracleItem(
      itemNumber = "CAT14002",
      description = "Foley Catheter 2-Way Silicone 14Fr 10ml Balloon",
      organizationCode = "OTST",
      uom = "EA",
      status = ItemStatus.ACTIVE,
      lotControlled = true,
      lastConfirmedAtMillis = baseTimestamp,
    ),
    OracleItem(
      itemNumber = "IVC20450",
      description = "IV Cannula 20G Pink Safety Winged w/ Injection Port",
      organizationCode = "CSGC",
      uom = "EA",
      status = ItemStatus.INACTIVE,
      lotControlled = false,
      lastConfirmedAtMillis = baseTimestamp - 86_400_000L * 14,
    ),
    OracleItem(
      itemNumber = "SAB001100",
      description = "Alcohol Prep Pad 70% Isopropyl (Legacy Discontinued Code)",
      organizationCode = "CSGC",
      uom = "BX",
      status = ItemStatus.OBSOLETE,
      lotControlled = false,
      lastConfirmedAtMillis = baseTimestamp - 86_400_000L * 180,
    ),
    OracleItem(
      itemNumber = "SDRD0103",
      description = "Surgical Dressing Roll 10cm x 10m (Legacy Requisition Code)",
      organizationCode = "CSGC",
      uom = "RL",
      status = ItemStatus.OBSOLETE,
      lotControlled = false,
      lastConfirmedAtMillis = baseTimestamp - 86_400_000L * 120,
    ),
  )

  private val mockBalances: List<OnHandBalance> = listOf(
    OnHandBalance(
      id = "OH-SSU30001-1",
      itemNumber = "SSU30001",
      organizationCode = "CSGC",
      subinventory = "WARD-MAIN",
      locator = "A-01-02",
      lotNumber = "SYR-2604A",
      expiryDate = "2028-04-30",
      oracleConfirmedQty = 240,
      uom = "EA",
      lastSyncedAtMillis = baseTimestamp,
    ),
    OnHandBalance(
      id = "OH-SSU30001-2",
      itemNumber = "SSU30001",
      organizationCode = "CSGC",
      subinventory = "ER-STORE",
      locator = "B-03-01",
      lotNumber = "SYR-2608B",
      expiryDate = "2028-08-31",
      oracleConfirmedQty = 60,
      uom = "EA",
      lastSyncedAtMillis = baseTimestamp,
    ),
    OnHandBalance(
      id = "OH-GLV70500-1",
      itemNumber = "GLV70500",
      organizationCode = "CSGC",
      subinventory = "WARD-MAIN",
      locator = "C-02-04",
      lotNumber = "GLV-2611M",
      expiryDate = "2029-11-30",
      oracleConfirmedQty = 45,
      uom = "BX",
      lastSyncedAtMillis = baseTimestamp,
    ),
    OnHandBalance(
      id = "OH-CAT14002-1",
      itemNumber = "CAT14002",
      organizationCode = "OTST",
      subinventory = "OT-STERILE",
      locator = "S-04-01",
      lotNumber = "CAT-2702X",
      expiryDate = "2028-02-28",
      oracleConfirmedQty = 18,
      uom = "EA",
      lastSyncedAtMillis = baseTimestamp,
    ),
  )

  override suspend fun searchItems(
    itemNumberQuery: String,
    organizationCode: String,
    includeHistorical: Boolean,
  ): OracleResult<List<OracleItem>> {
    val controls = controlsProvider()
    guardRequest(controls)?.let { return it }

    val cleanQuery = itemNumberQuery.trim()
    val cleanOrg = organizationCode.trim()

    // Simulate documented validation error EGP-2776154 without mislabeling as auth failure
    if (cleanQuery.contains(";") || cleanQuery.contains("=")) {
      return OracleResult.Error(
        userMessage =
          "Oracle item query validation error (EGP-2776154): enter a plain item number without filter syntax. This is a query validation issue, not an authentication failure.",
        errorCode = "EGP-2776154",
        apiVersion = controls.pinnedApiVersion,
      )
    }

    val matches = mockItems.filter { item ->
      val matchesCode =
        cleanQuery.isEmpty() ||
          item.itemNumber.contains(cleanQuery, ignoreCase = true) ||
          item.description.contains(cleanQuery, ignoreCase = true)
      val matchesOrg =
        cleanOrg.isEmpty() ||
          cleanOrg.equals("ALL", ignoreCase = true) ||
          item.organizationCode.equals(cleanOrg, ignoreCase = true)
      val matchesHistorical = includeHistorical || !item.isHistoricalOrObsolete
      matchesCode && matchesOrg && matchesHistorical
    }

    return if (matches.isEmpty()) {
      OracleResult.Empty(
        message =
          "No items returned for query \"${cleanQuery.ifEmpty { "*" }}\" in organization \"${cleanOrg.ifEmpty { "ALL" }}\". Empty results do not indicate an authentication or permission failure.",
        apiVersion = controls.pinnedApiVersion,
      )
    } else {
      OracleResult.Success(
        data = matches,
        apiVersion = controls.pinnedApiVersion,
        servedFromMock = true,
      )
    }
  }

  override suspend fun getOnHandBalances(
    itemNumber: String,
    organizationCode: String,
  ): OracleResult<List<OnHandBalance>> {
    val controls = controlsProvider()
    guardRequest(controls)?.let { return it }

    val cleanItem = itemNumber.trim()
    val cleanOrg = organizationCode.trim()

    val itemExists = mockItems.any {
      it.itemNumber.equals(cleanItem, ignoreCase = true) &&
        (cleanOrg.isEmpty() || it.organizationCode.equals(cleanOrg, ignoreCase = true))
    }

    if (!itemExists) {
      return OracleResult.Empty(
        message =
          "No item master or on-hand record found for $cleanItem in $cleanOrg. Verify the item number and organization.",
        apiVersion = controls.pinnedApiVersion,
      )
    }

    val balances = mockBalances.filter {
      it.itemNumber.equals(cleanItem, ignoreCase = true) &&
        (cleanOrg.isEmpty() || it.organizationCode.equals(cleanOrg, ignoreCase = true))
    }

    return if (balances.isEmpty()) {
      OracleResult.Empty(
        message =
          "Item $cleanItem exists in the Oracle item master, but currently has no on-hand quantity record in organization $cleanOrg.",
        apiVersion = controls.pinnedApiVersion,
      )
    } else {
      OracleResult.Success(
        data = balances,
        apiVersion = controls.pinnedApiVersion,
        servedFromMock = true,
      )
    }
  }

  override suspend fun getItemByNumber(
    itemNumber: String,
    organizationCode: String,
  ): OracleResult<OracleItem> {
    val controls = controlsProvider()
    guardRequest(controls)?.let { return it }

    val match = mockItems.firstOrNull {
      it.itemNumber.equals(itemNumber.trim(), ignoreCase = true) &&
        (organizationCode.isBlank() ||
          it.organizationCode.equals(organizationCode.trim(), ignoreCase = true))
    }

    return if (match == null) {
      OracleResult.Empty(
        message = "Item $itemNumber was not returned for organization $organizationCode.",
        apiVersion = controls.pinnedApiVersion,
      )
    } else {
      OracleResult.Success(
        data = match,
        apiVersion = controls.pinnedApiVersion,
        servedFromMock = true,
      )
    }
  }

  override suspend fun checkHealth(): OracleResult<OracleHealthStatus> {
    val controls = controlsProvider()
    guardRequest(controls)?.let { return it }

    return OracleResult.Success(
      data = OracleHealthStatus(
        healthy = true,
        apiVersion = controls.pinnedApiVersion,
        mode = controls.integrationMode,
        readOnlyVerified = true,
        message =
          "MockOracleService ready. Pinned to REST v${OracleConfig.PINNED_API_VERSION}; write operations remain locked for Phase 1.",
        checkedAtMillis = nowMillis(),
      ),
      apiVersion = controls.pinnedApiVersion,
      servedFromMock = true,
    )
  }

  private fun guardRequest(controls: OracleSyncControls): OracleResult<Nothing>? {
    if (controls.killSwitchEnabled) {
      return OracleResult.BlockedByKillSwitch(
        message =
          "Oracle sync is disabled by the global kill switch. Turn off the kill switch in Settings to resume read-only lookups.",
        apiVersion = controls.pinnedApiVersion,
      )
    }
    if (controls.simulateOffline) {
      return OracleResult.Offline(
        message =
          "Device is in offline mode. Displaying cached data where available; local drafts and audit logs continue working offline.",
        apiVersion = controls.pinnedApiVersion,
      )
    }
    return null
  }
}
