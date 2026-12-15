package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.GppBad
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.config.OracleConfig
import com.example.config.OracleHealthStatus
import com.example.config.OracleSyncControls
import com.example.domain.model.OracleResult
import com.example.ui.components.NoticeCard
import com.example.ui.components.SectionDividerLabel
import com.example.ui.components.StatusPill
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.NursingStoreTheme
import com.example.ui.theme.NursingTheme

private data class OracleItPrerequisite(
  val title: String,
  val detail: String,
  val statusLabel: String,
)

@Composable
fun SettingsDiagnosticsScreen(
  controls: OracleSyncControls,
  healthCheckResult: OracleResult<OracleHealthStatus>?,
  onToggleKillSwitch: (Boolean) -> Unit,
  onToggleOffline: (Boolean) -> Unit,
  onRunHealthCheck: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val prerequisites = listOf(
    OracleItPrerequisite(
      title = "OAuth 2.0 Method & Scopes",
      detail = "Confirm supported Fusion REST OAuth flow (Client Credentials is not assumed) and deliver config via Secret Manager.",
      statusLabel = "OPEN · ORACLE IT",
    ),
    OracleItPrerequisite(
      title = "Dedicated Integration Identity",
      detail = "Provision non-personal service identity and verify SSU30001 lookup parity with browser-session result.",
      statusLabel = "OPEN · ORACLE IT",
    ),
    OracleItPrerequisite(
      title = "Least-Privilege Read & Write Roles",
      detail = "Grant read access for itemsV2, onhandQuantityDetails, POs; separate approval gate required before Phase 3 writes.",
      statusLabel = "OPEN · ORACLE IT",
    ),
    OracleItPrerequisite(
      title = "Non-Production Test Tenant",
      detail = "Confirm whether a POD/non-prod environment exists before running any automated or write testing.",
      statusLabel = "OPEN · ORACLE IT",
    ),
    OracleItPrerequisite(
      title = "Rate Limits, Token TTL & Bulk API",
      detail = "Confirm throttling limits, 429/5xx backoff expectations, and BI Publisher/OTBI options for full on-hand pulls.",
      statusLabel = "OPEN · ORACLE IT",
    ),
  )

  LazyColumn(
    modifier = modifier.fillMaxSize().widthIn(max = 680.dp),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = stringResource(R.string.settings_title),
          style = MaterialTheme.typography.headlineSmall,
        )
        Text(
          text = stringResource(R.string.settings_subtitle),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    item {
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
          width = if (controls.killSwitchEnabled) 2.dp else 1.dp,
          color =
            if (controls.killSwitchEnabled) NursingTheme.extendedColors.failedOrOut.content
            else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Outlined.GppBad,
            contentDescription = null,
            tint = NursingTheme.extendedColors.failedOrOut.content,
          )
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
              text = stringResource(R.string.settings_kill_switch_title),
              style = MaterialTheme.typography.titleMedium,
            )
            Text(
              text = stringResource(R.string.settings_kill_switch_desc),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Switch(
            checked = controls.killSwitchEnabled,
            onCheckedChange = onToggleKillSwitch,
            modifier = Modifier.testTag("kill_switch_toggle"),
          )
        }
      }
    }

    item {
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Outlined.CloudOff,
            contentDescription = null,
            tint = NursingTheme.extendedColors.retryingOrOffline.content,
          )
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
              text = stringResource(R.string.settings_offline_title),
              style = MaterialTheme.typography.titleMedium,
            )
            Text(
              text = stringResource(R.string.settings_offline_desc),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Switch(
            checked = controls.simulateOffline,
            onCheckedChange = onToggleOffline,
            modifier = Modifier.testTag("offline_mode_toggle"),
          )
        }
      }
    }

    item {
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = stringResource(R.string.settings_diagnostics_card),
              style = MaterialTheme.typography.titleMedium,
            )
            StatusPill(
              label = "MOCK",
              colors = NursingTheme.extendedColors.localPendingOrQueued,
            )
          }

          DiagnosticRow(
            label = stringResource(R.string.settings_mode_label),
            value = stringResource(R.string.settings_mode_value),
          )
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
          DiagnosticRow(
            label = stringResource(R.string.settings_api_version_label),
            value = controls.pinnedApiVersion,
            isMonospace = true,
          )
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
          DiagnosticRow(
            label = stringResource(R.string.settings_base_url_label),
            value = OracleConfig.TENANT_REFERENCE_HOST,
            isMonospace = true,
          )
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
          DiagnosticRow(
            label = stringResource(R.string.settings_write_gate_label),
            value = stringResource(R.string.settings_write_gate_value),
          )

          Button(
            onClick = onRunHealthCheck,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("health_check_button"),
          ) {
            Icon(
              Icons.Outlined.HealthAndSafety,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.size(8.dp))
            Text(stringResource(R.string.settings_health_check_button))
          }
        }
      }
    }

    if (healthCheckResult != null) {
      item {
        when (healthCheckResult) {
          is OracleResult.Success ->
            NoticeCard(
              title = "Adapter Health: OK (${healthCheckResult.data.mode.displayLabel})",
              body = healthCheckResult.data.message,
              isError = false,
              modifier = Modifier.testTag("health_check_result"),
            )
          is OracleResult.BlockedByKillSwitch ->
            NoticeCard(
              title = "Adapter Health: Blocked by Kill Switch",
              body = healthCheckResult.message,
              isError = true,
              modifier = Modifier.testTag("health_check_result"),
            )
          is OracleResult.Offline ->
            NoticeCard(
              title = "Adapter Health: Offline",
              body = healthCheckResult.message,
              isError = false,
              modifier = Modifier.testTag("health_check_result"),
            )
          is OracleResult.Empty ->
            NoticeCard(title = "Adapter Health", body = healthCheckResult.message)
          is OracleResult.Error ->
            NoticeCard(
              title = "Adapter Health (${healthCheckResult.errorCode})",
              body = healthCheckResult.userMessage,
              isError = true,
            )
        }
      }
    }

    item {
      SectionDividerLabel(text = stringResource(R.string.settings_checklist_title))
    }

    items(prerequisites) { item ->
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.padding(14.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.Top,
        ) {
          Icon(
            imageVector = Icons.Outlined.RadioButtonUnchecked,
            contentDescription = null,
            modifier = Modifier.size(18.dp).padding(top = 2.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(text = item.title, style = MaterialTheme.typography.titleSmall)
              StatusPill(
                label = item.statusLabel,
                colors = NursingTheme.extendedColors.manualReview,
              )
            }
            Text(
              text = item.detail,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun DiagnosticRow(
  label: String,
  value: String,
  isMonospace: Boolean = false,
) {
  Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
      text = value,
      style = if (isMonospace) MonoCodeStyle else MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurface,
    )
  }
}

@Preview(showBackground = true)
@Composable
private fun SettingsDiagnosticsPreview() {
  NursingStoreTheme {
    SettingsDiagnosticsScreen(
      controls = OracleSyncControls(),
      healthCheckResult = null,
      onToggleKillSwitch = {},
      onToggleOffline = {},
      onRunHealthCheck = {},
    )
  }
}
