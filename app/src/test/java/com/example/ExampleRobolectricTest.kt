package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.config.OracleConfig
import com.example.config.OracleSyncControls
import com.example.data.local.NursingStoreDatabase
import com.example.data.oracle.MockOracleService
import com.example.data.repository.InventoryRepository
import com.example.domain.model.ItemStatus
import com.example.domain.model.OracleResult
import com.example.domain.model.SyncStatus
import com.example.domain.model.TransactionType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  private lateinit var db: NursingStoreDatabase

  @Before
  fun setUp() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    db =
      Room.inMemoryDatabaseBuilder(context, NursingStoreDatabase::class.java)
        .allowMainThreadQueries()
        .build()
  }

  @After
  fun tearDown() {
    db.close()
  }

  @Test
  fun `app name matches Nursing Store`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Nursing Store", appName)
  }

  @Test
  fun `mock oracle returns SSU30001 with pinned API version and blocks when kill switch enabled`() =
    runTest {
      var controls = OracleSyncControls(killSwitchEnabled = false)
      val service = MockOracleService(controlsProvider = { controls })

      val activeRes = service.searchItems("SSU30001", "CSGC", includeHistorical = true)
      assertTrue(activeRes is OracleResult.Success)
      val success = activeRes as OracleResult.Success
      assertEquals(OracleConfig.PINNED_API_VERSION, success.apiVersion)
      assertEquals("SSU30001", success.data.first().itemNumber)
      assertEquals(ItemStatus.ACTIVE, success.data.first().status)

      // Zero on-hand item still exists in item master
      val noOnHandItem = service.getItemByNumber("NSG40210", "CSGC")
      val noOnHandBalance = service.getOnHandBalances("NSG40210", "CSGC")
      assertTrue(noOnHandItem is OracleResult.Success)
      assertTrue(noOnHandBalance is OracleResult.Empty)

      // Global kill switch stops calls immediately
      controls = controls.copy(killSwitchEnabled = true)
      val blocked = service.searchItems("SSU30001", "CSGC", includeHistorical = true)
      assertTrue(blocked is OracleResult.BlockedByKillSwitch)
    }

  @Test
  fun `repository preserves historical items, appends audit log, and computes available quantity`() =
    runTest {
      lateinit var repo: InventoryRepository
      val service = MockOracleService(controlsProvider = { repo.controls.value })
      repo = InventoryRepository(dao = db.nursingStoreDao(), oracleService = service)

      repo.ensureSeeded()
      val initialTxs = repo.allTransactions.first()
      assertTrue(initialTxs.any { it.itemNumber == "SAB001100" && it.isHistoricalPreserved })
      assertTrue(initialTxs.any { it.itemNumber == "SDRD0103" && it.isHistoricalPreserved })

      // Create local Stock IN draft; must remain LOCAL_PENDING (never auto-SYNCED)
      val draft =
        repo.createLocalDraft(
          itemNumber = "SSU30001",
          itemDescription = "Syringe 1ml (TB)",
          organizationCode = "CSGC",
          subinventory = "WARD-MAIN",
          locator = "A-01-02",
          lotNumber = "SYR-2604A",
          type = TransactionType.STOCK_IN,
          quantity = 25,
          uom = "EA",
          reasonNote = "Restock test",
        )
      assertEquals(SyncStatus.LOCAL_PENDING, draft.syncStatus)

      val summary = repo.observeQuantitySummary("SSU30001", "CSGC", 300, "EA").first()
      // Seed has -10 OUT and +20 IN (RETRYING) + new +25 IN (LOCAL_PENDING) => 300 + 45 - 10 = 335
      assertEquals(300, summary.oracleConfirmedQty)
      assertEquals(335, summary.derivedAvailableQty)

      val audit = repo.allAuditEvents.first()
      assertTrue(audit.any { it.idempotencyKey == draft.idempotencyKey })
    }
}
