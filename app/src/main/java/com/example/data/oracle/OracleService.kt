package com.example.data.oracle

import com.example.config.OracleHealthStatus
import com.example.domain.model.OnHandBalance
import com.example.domain.model.OracleItem
import com.example.domain.model.OracleResult

/**
 * Single modular boundary between Nursing Store and Oracle Fusion Cloud SCM.
 * Phase 1 exposes read-only discovery operations only; no stock-changing write methods exist.
 */
interface OracleService {
  suspend fun searchItems(
    itemNumberQuery: String,
    organizationCode: String,
    includeHistorical: Boolean = true,
  ): OracleResult<List<OracleItem>>

  suspend fun getOnHandBalances(
    itemNumber: String,
    organizationCode: String,
  ): OracleResult<List<OnHandBalance>>

  suspend fun getItemByNumber(
    itemNumber: String,
    organizationCode: String,
  ): OracleResult<OracleItem>

  suspend fun checkHealth(): OracleResult<OracleHealthStatus>
}
