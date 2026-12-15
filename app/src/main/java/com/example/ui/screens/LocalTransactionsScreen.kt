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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.LocalTransaction
import com.example.domain.model.QuantitySummary
import com.example.domain.model.SyncStatus
import com.example.domain.model.TransactionType
import com.example.ui.DraftFormUiState
import com.example.ui.components.NoticeCard
import com.example.ui.components.ReconciliationBreakdownCard
import com.example.ui.components.SectionDividerLabel
import com.example.ui.components.SyncStatusBadge
import com.example.ui.components.TransactionTypeBadge
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.NursingStoreTheme

@Composable
fun LocalTransactionsScreen(
  formState: DraftFormUiState,
  summary: QuantitySummary,
  recentDrafts: List<LocalTransaction>,
  onFieldChange: (
    itemNumber: String?,
    org: String?,
    subinventory: String?,
    locator: String?,
    lot: String?,
    type: TransactionType?,
    qty: String?,
    note: String?,
  ) -> Unit,
  onRegenerateKey: () -> Unit,
  onSaveDraft: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val localOnlyDrafts = recentDrafts.filter {
    it.syncStatus == SyncStatus.LOCAL_PENDING || it.syncStatus == SyncStatus.QUEUED
  }

  LazyColumn(
    modifier = modifier.fillMaxSize().widthIn(max = 680.dp),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = stringResource(R.string.drafts_title),
          style = MaterialTheme.typography.headlineSmall,
        )
        Text(
          text = stringResource(R.string.drafts_subtitle),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    item {
      ReconciliationBreakdownCard(summary = summary)
    }

    if (formState.savedConfirmation != null) {
      item {
        NoticeCard(
          title = "Draft Saved Locally",
          body = stringResource(R.string.drafts_saved_banner, formState.savedConfirmation),
          icon = Icons.Outlined.CheckCircleOutline,
          isError = false,
          modifier = Modifier.testTag("draft_saved_notice"),
        )
      }
    }

    if (formState.validationError != null) {
      item {
        NoticeCard(
          title = "Cannot Save Draft",
          body = formState.validationError,
          isError = true,
          modifier = Modifier.testTag("draft_validation_error"),
        )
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
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            TransactionType.entries.forEach { txType ->
              FilterChip(
                selected = formState.type == txType,
                onClick = { onFieldChange(null, null, null, null, null, txType, null, null) },
                label = { Text(txType.label) },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("draft_type_${txType.name}"),
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedTextField(
              value = formState.itemNumber,
              onValueChange = { onFieldChange(it, null, null, null, null, null, null, null) },
              label = { Text(stringResource(R.string.drafts_item_label)) },
              singleLine = true,
              keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
              modifier = Modifier.weight(1.4f).testTag("draft_item_input"),
            )
            OutlinedTextField(
              value = formState.organizationCode,
              onValueChange = { onFieldChange(null, it, null, null, null, null, null, null) },
              label = { Text(stringResource(R.string.drafts_org_label)) },
              singleLine = true,
              keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
              modifier = Modifier.weight(1f).testTag("draft_org_input"),
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedTextField(
              value = formState.subinventory,
              onValueChange = { onFieldChange(null, null, it, null, null, null, null, null) },
              label = { Text(stringResource(R.string.drafts_subinventory_label)) },
              singleLine = true,
              keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
              modifier = Modifier.weight(1f).testTag("draft_subinventory_input"),
            )
            OutlinedTextField(
              value = formState.locator,
              onValueChange = { onFieldChange(null, null, null, it, null, null, null, null) },
              label = { Text(stringResource(R.string.drafts_locator_label)) },
              singleLine = true,
              keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
              modifier = Modifier.weight(1f).testTag("draft_locator_input"),
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedTextField(
              value = formState.quantityInput,
              onValueChange = { onFieldChange(null, null, null, null, null, null, it, null) },
              label = { Text("${stringResource(R.string.drafts_qty_label)} (${formState.uom})") },
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              modifier = Modifier.weight(1f).testTag("draft_qty_input"),
            )
            OutlinedTextField(
              value = formState.lotNumber,
              onValueChange = { onFieldChange(null, null, null, null, it, null, null, null) },
              label = { Text(stringResource(R.string.drafts_lot_label)) },
              singleLine = true,
              modifier = Modifier.weight(1.2f).testTag("draft_lot_input"),
            )
          }

          OutlinedTextField(
            value = formState.reasonNote,
            onValueChange = { onFieldChange(null, null, null, null, null, null, null, it) },
            label = { Text(stringResource(R.string.drafts_note_label)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("draft_reason_input"),
          )

          Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = stringResource(R.string.drafts_idempotency_label),
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                  text = formState.idempotencyKey,
                  style = MonoCodeStyle,
                  modifier = Modifier.testTag("draft_idempotency_key"),
                )
              }
              IconButton(
                onClick = onRegenerateKey,
                modifier = Modifier.testTag("regenerate_key_button"),
              ) {
                Icon(Icons.Outlined.Autorenew, contentDescription = "Generate new idempotency key")
              }
            }
          }

          Button(
            onClick = onSaveDraft,
            modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("save_draft_button"),
          ) {
            Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.size(8.dp))
            Text(stringResource(R.string.drafts_save_button))
          }
        }
      }
    }

    item {
      SectionDividerLabel(text = "${stringResource(R.string.drafts_recent_title)} (${localOnlyDrafts.size})")
    }

    if (localOnlyDrafts.isEmpty()) {
      item {
        Text(
          text = stringResource(R.string.drafts_empty),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    } else {
      items(localOnlyDrafts, key = { it.idempotencyKey }) { draft ->
        LocalDraftSummaryCard(draft = draft)
      }
    }
  }
}

@Composable
private fun LocalDraftSummaryCard(draft: LocalTransaction) {
  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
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
          TransactionTypeBadge(type = draft.type)
          Text(text = "${draft.quantity} ${draft.uom}", style = MonoCodeStyle)
        }
        SyncStatusBadge(status = draft.syncStatus)
      }
      Text(
        text = "${draft.itemNumber} · ${draft.organizationCode} (${draft.subinventory}/${draft.locator})",
        style = MonoCodeStyle,
        color = MaterialTheme.colorScheme.primary,
      )
      Text(text = draft.reasonNote, style = MaterialTheme.typography.bodyMedium)
      Text(
        text = "Key: ${draft.idempotencyKey} · ${formatTimestamp(draft.createdAtMillis)}",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Preview(showBackground = true)
@Composable
private fun LocalTransactionsPreview() {
  NursingStoreTheme {
    LocalTransactionsScreen(
      formState = DraftFormUiState(idempotencyKey = "NS-CSGC-A1B2C3D4"),
      summary = QuantitySummary(300, 0, 10, "EA"),
      recentDrafts = emptyList(),
      onFieldChange = { _, _, _, _, _, _, _, _ -> },
      onRegenerateKey = {},
      onSaveDraft = {},
    )
  }
}
