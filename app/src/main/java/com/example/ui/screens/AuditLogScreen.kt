package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import com.example.domain.model.AuditActionType
import com.example.domain.model.AuditEvent
import com.example.ui.components.StatusPill
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.NursingStoreTheme
import com.example.ui.theme.NursingTheme

@Composable
fun AuditLogScreen(
  events: List<AuditEvent>,
  modifier: Modifier = Modifier,
) {
  LazyColumn(
    modifier = modifier.fillMaxSize().widthIn(max = 680.dp),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    item {
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = stringResource(R.string.audit_title),
          style = MaterialTheme.typography.headlineSmall,
        )
        Text(
          text = stringResource(R.string.audit_subtitle),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = Icons.Outlined.VerifiedUser,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = MaterialTheme.colorScheme.primary,
          )
          StatusPill(
            label = stringResource(R.string.audit_immutable_badge),
            colors = NursingTheme.extendedColors.submittedOrProcessing,
          )
        }
      }
    }

    if (events.isEmpty()) {
      item {
        Text(
          text = stringResource(R.string.audit_empty),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    } else {
      items(events, key = { it.id }) { event ->
        AuditEventCard(event = event)
      }
    }
  }
}

@Composable
private fun AuditEventCard(event: AuditEvent) {
  val colors =
    when (event.actionType) {
      AuditActionType.ORACLE_BLOCKED,
      AuditActionType.KILL_SWITCH_TOGGLED -> NursingTheme.extendedColors.failedOrOut
      AuditActionType.DRAFT_CREATED,
      AuditActionType.STATUS_CHANGED -> NursingTheme.extendedColors.localPendingOrQueued
      AuditActionType.OFFLINE_TOGGLED -> NursingTheme.extendedColors.retryingOrOffline
      AuditActionType.ORACLE_SEARCH,
      AuditActionType.ORACLE_ON_HAND_CHECK,
      AuditActionType.HEALTH_CHECK -> NursingTheme.extendedColors.submittedOrProcessing
    }

  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth().testTag("audit_event_${event.id}"),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        StatusPill(label = event.actionType.label.uppercase(), colors = colors)
        Text(
          text = "#${event.id} · v${event.apiVersionPinned}",
          style = MonoCodeStyle.copy(fontSize = MaterialTheme.typography.labelSmall.fontSize),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Text(text = event.summary, style = MaterialTheme.typography.bodyMedium)

      val scopeParts = buildList {
        if (!event.itemNumber.isNullOrBlank()) add("Item: ${event.itemNumber}")
        if (!event.organizationCode.isNullOrBlank()) add("Org: ${event.organizationCode}")
        if (!event.idempotencyKey.isNullOrBlank()) add("Key: ${event.idempotencyKey}")
      }
      if (scopeParts.isNotEmpty()) {
        Text(
          text = scopeParts.joinToString(" · "),
          style = MonoCodeStyle.copy(fontSize = MaterialTheme.typography.bodySmall.fontSize),
          color = MaterialTheme.colorScheme.primary,
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = event.actorLabel,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = formatTimestamp(event.timestampMillis),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Preview(showBackground = true)
@Composable
private fun AuditLogPreview() {
  NursingStoreTheme {
    AuditLogScreen(
      events = listOf(
        AuditEvent(
          id = 4,
          timestampMillis = 0L,
          actionType = AuditActionType.DRAFT_CREATED,
          actorLabel = "Charge Nurse",
          itemNumber = "SSU30001",
          organizationCode = "CSGC",
          idempotencyKey = "NS-CSGC-001",
          summary = "Created local Stock OUT draft (-10 EA).",
          apiVersionPinned = OracleConfig.PINNED_API_VERSION,
        )
      )
    )
  }
}
