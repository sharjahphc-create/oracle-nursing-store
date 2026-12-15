package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.ScheduleSend
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.LocalTransaction
import com.example.domain.model.SyncStatus
import com.example.domain.model.TransactionType
import com.example.ui.components.NoticeCard
import com.example.ui.components.StatusPill
import com.example.ui.components.SyncStatusBadge
import com.example.ui.components.TransactionTypeBadge
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.NursingStoreTheme
import com.example.ui.theme.NursingTheme

@Composable
fun SyncStatusScreen(
  transactions: List<LocalTransaction>,
  selectedFilter: SyncStatus?,
  killSwitchEnabled: Boolean,
  onFilterSelect: (SyncStatus?) -> Unit,
  onQueueDraft: (LocalTransaction) -> Unit,
  onFlagManualReview: (LocalTransaction) -> Unit,
  modifier: Modifier = Modifier,
) {
  val filtered =
    if (selectedFilter == null) transactions
    else transactions.filter { it.syncStatus == selectedFilter }

  LazyColumn(
    modifier = modifier.fillMaxSize().widthIn(max = 680.dp),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = stringResource(R.string.sync_title),
          style = MaterialTheme.typography.headlineSmall,
        )
        Text(
          text = stringResource(R.string.sync_subtitle),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    item {
      NoticeCard(
        title = "Read-Only Verification Policy",
        body = stringResource(R.string.sync_phase1_guard_note),
        icon = Icons.Outlined.Lock,
        isError = false,
      )
    }

    item {
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        FilterChip(
          selected = selectedFilter == null,
          onClick = { onFilterSelect(null) },
          label = { Text("${stringResource(R.string.sync_filter_all)} (${transactions.size})") },
          modifier = Modifier.heightIn(min = 48.dp).testTag("sync_filter_ALL"),
        )
        SyncStatus.entries.forEach { status ->
          val count = transactions.count { it.syncStatus == status }
          FilterChip(
            selected = selectedFilter == status,
            onClick = { onFilterSelect(status) },
            label = { Text("${status.displayName} ($count)") },
            modifier = Modifier.heightIn(min = 48.dp).testTag("sync_filter_${status.name}"),
          )
        }
      }
    }

    if (filtered.isEmpty()) {
      item {
        Surface(
          color = MaterialTheme.colorScheme.surfaceVariant,
          shape = MaterialTheme.shapes.medium,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = stringResource(R.string.sync_empty),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(16.dp),
          )
        }
      }
    } else {
      items(filtered, key = { it.idempotencyKey }) { tx ->
        SyncTransactionCard(
          tx = tx,
          killSwitchEnabled = killSwitchEnabled,
          onQueueDraft = { onQueueDraft(tx) },
          onFlagManualReview = { onFlagManualReview(tx) },
        )
      }
    }
  }
}

@Composable
private fun SyncTransactionCard(
  tx: LocalTransaction,
  killSwitchEnabled: Boolean,
  onQueueDraft: () -> Unit,
  onFlagManualReview: () -> Unit,
) {
  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth().testTag("sync_card_${tx.idempotencyKey}"),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          TransactionTypeBadge(type = tx.type)
          Text(
            text = "${tx.quantity} ${tx.uom}",
            style = MonoCodeStyle,
          )
        }
        SyncStatusBadge(status = tx.syncStatus)
      }

      Text(
        text = "${tx.itemNumber} · ${tx.organizationCode} (${tx.subinventory}/${tx.locator})",
        style = MonoCodeStyle,
        color = MaterialTheme.colorScheme.primary,
      )

      Text(
        text = tx.itemDescription,
        style = MaterialTheme.typography.bodyMedium,
      )

      Text(
        text = tx.statusDetail,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      Text(
        text = stringResource(R.string.sync_idempotency_prefix, tx.idempotencyKey),
        style = MonoCodeStyle.copy(fontSize = MaterialTheme.typography.bodySmall.fontSize),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      if (tx.oracleTransactionRef != null) {
        Text(
          text = "${stringResource(R.string.sync_oracle_ref_label)}: ${tx.oracleTransactionRef}",
          style = MonoCodeStyle.copy(fontSize = MaterialTheme.typography.bodySmall.fontSize),
          color = NursingTheme.extendedColors.syncedOrActive.content,
        )
      }

      if (tx.isHistoricalPreserved) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = Icons.Outlined.History,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          StatusPill(
            label = "HISTORICAL ITEM PRESERVED (IMMUTABLE)",
            colors = NursingTheme.extendedColors.obsoleteOrNeutral,
          )
        }
      } else {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          if (tx.syncStatus == SyncStatus.LOCAL_PENDING) {
            OutlinedButton(
              onClick = onQueueDraft,
              enabled = !killSwitchEnabled,
              modifier =
                Modifier.weight(1f).heightIn(min = 48.dp).testTag("queue_btn_${tx.idempotencyKey}"),
            ) {
              Icon(
                Icons.Outlined.ScheduleSend,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.size(6.dp))
              Text(stringResource(R.string.sync_queue_action))
            }
          }
          if (
            tx.syncStatus != SyncStatus.SYNCED &&
              tx.syncStatus != SyncStatus.MANUAL_REVIEW
          ) {
            OutlinedButton(
              onClick = onFlagManualReview,
              modifier =
                Modifier.weight(1f).heightIn(min = 48.dp).testTag("review_btn_${tx.idempotencyKey}"),
            ) {
              Icon(Icons.Outlined.Flag, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.size(6.dp))
              Text(stringResource(R.string.sync_retry_action))
            }
          }
        }
      }

      Text(
        text = "Updated ${formatTimestamp(tx.updatedAtMillis)}",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Preview(showBackground = true)
@Composable
private fun SyncStatusPreview() {
  NursingStoreTheme {
    SyncStatusScreen(
      transactions = listOf(
        LocalTransaction(
          id = 1,
          idempotencyKey = "NS-CSGC-001",
          itemNumber = "SSU30001",
          itemDescription = "Syringe 1ml (TB)",
          organizationCode = "CSGC",
          subinventory = "WARD-MAIN",
          locator = "A-01-02",
          lotNumber = "SYR-2604A",
          type = TransactionType.STOCK_OUT,
          quantity = 10,
          uom = "EA",
          reasonNote = "Ward round",
          syncStatus = SyncStatus.LOCAL_PENDING,
          oracleTransactionRef = null,
          statusDetail = "Saved locally on device.",
          createdAtMillis = 0L,
          updatedAtMillis = 0L,
        )
      ),
      selectedFilter = null,
      killSwitchEnabled = false,
      onFilterSelect = {},
      onQueueDraft = {},
      onFlagManualReview = {},
    )
  }
}
