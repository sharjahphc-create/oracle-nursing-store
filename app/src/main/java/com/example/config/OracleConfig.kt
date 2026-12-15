package com.example.config

/**
 * Pinned Oracle Fusion Cloud SCM configuration for Phase 1.
 * Clients never call Oracle directly; all traffic routes through OracleService
 * (MockOracleService in Phase 1, backend proxy in Phase 2+).
 */
object OracleConfig {
  const val PINNED_API_VERSION = "11.13.18.05"
  const val TENANT_REFERENCE_HOST = "Backend Proxy Managed (Not Stored on Client)"
  const val REST_BASE_PATH = "/fscmRestApi/resources/$PINNED_API_VERSION/"
  const val DEFAULT_ORGANIZATION_CODE = "CSGC"
  const val PHASE_NAME = "Phase 1: Read-Only Discovery"
  const val WRITE_OPERATIONS_LOCKED = true
}

enum class IntegrationMode(val displayLabel: String) {
  MOCK_PHASE_1("MOCK (Phase 1 Read-Only)"),
  LIVE_PROXY("LIVE (Backend Proxy)"),
}

data class OracleSyncControls(
  val killSwitchEnabled: Boolean = false,
  val simulateOffline: Boolean = false,
  val integrationMode: IntegrationMode = IntegrationMode.MOCK_PHASE_1,
  val pinnedApiVersion: String = OracleConfig.PINNED_API_VERSION,
  val writeGateLocked: Boolean = OracleConfig.WRITE_OPERATIONS_LOCKED,
)

data class OracleHealthStatus(
  val healthy: Boolean,
  val apiVersion: String,
  val mode: IntegrationMode,
  val readOnlyVerified: Boolean,
  val message: String,
  val checkedAtMillis: Long,
)
