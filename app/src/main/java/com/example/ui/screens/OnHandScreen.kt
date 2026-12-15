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
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.example.domain.model.ItemStatus
import com.example.domain.model.OnHandBalance
import com.example.domain.model.OracleItem
import com.example.domain.model.OracleResult
import com.example.domain.model.QuantitySummary
import com.example.ui.OnHandUiState
import com.example.ui.components.ItemStatusBadge
import com.example.ui.components.NoticeCard
import com.example.ui.components.ReconciliationBreakdownCard
import com.example.ui.components.SectionDividerLabel
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.MonoNumericLarge
import com.example.ui.theme.NursingStoreTheme

@Composable
fun OnHandScreen(
  state: OnHandUiState,
  summary: QuantitySummary,
  onSelectItem: (String, String) -> Unit,
  onRefresh: () -> Unit,
  onCreateDraft: (OracleItem) -> Unit,
  modifier: Modifier = Modifier,
) {
  val quickTargets = listOf(
    "SSU30001" to "CSGC",
    "NSG40210" to "CSGC",
    "GLV70500" to "CSGC",
    "CAT14002" to "OTST",
    "SAB001100" to "CSGC",
  )

  val activeItem: OracleItem? =
    (state.itemResult as? OracleResult.Success)?.data ?: state.cachedItem

  val balancesToShow: List<OnHandBalance> =
    (state.balancesResult as? OracleResult.Success)?.data
      ?: if (state.isShowingCachedOffline) state.cachedBalances.orEmpty() else emptyList()

  LazyColumn(
    modifier = modifier.fillMaxSize().widthIn(max = 680.dp),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = stringResource(R.string.on_hand_title),
            style = MaterialTheme.typography.headlineSmall,
          )
          Text(
            text = stringResource(R.string.on_hand_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        OutlinedButton(
          onClick = onRefresh,
          modifier = Modifier.heightIn(min = 48.dp).testTag("refresh_on_hand_button"),
        ) {
          Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.size(6.dp))
          Text(stringResource(R.string.on_hand_refresh))
        }
      }
    }

    item {
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        quickTargets.forEach { (code, org) ->
          FilterChip(
            selected =
              state.selectedItemNumber.equals(code, ignoreCase = true) &&
                state.selectedOrganizationCode.equals(org, ignoreCase = true),
            onClick = { onSelectItem(code, org) },
            label = { Text("$code · $org", style = MonoCodeStyle) },
            modifier = Modifier.heightIn(min = 48.dp).testTag("on_hand_chip_$code"),
          )
        }
      }
    }

    if (state.isLoading) {
      item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }
    }

    if (state.isShowingCachedOffline) {
      item {
        NoticeCard(
          title = "Showing Last Verified Cache",
          body = "Oracle is currently unreachable or disabled. Confirmed quantities reflect the last cached sync.",
          isError = false,
        )
      }
    }

    if (activeItem != null) {
      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth().testTag("on_hand_item_header"),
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
              Text(
                text = "${activeItem.itemNumber} · ${activeItem.organizationCode}",
                style = MonoCodeStyle,
                color = MaterialTheme.colorScheme.primary,
              )
              ItemStatusBadge(status = activeItem.status)
            }
            Text(
              text = activeItem.description,
              style = MaterialTheme.typography.titleMedium,
            )
            if (activeItem.canCreateMovement) {
              Button(
                onClick = { onCreateDraft(activeItem) },
                modifier =
                  Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("on_hand_draft_button"),
              ) {
                Icon(
                  Icons.Outlined.AddCircleOutline,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text(stringResource(R.string.on_hand_draft_action))
              }
            }
          }
        }
      }
    }

    item {
      ReconciliationBreakdownCard(summary = summary)
    }

    when (val balRes = state.balancesResult) {
      is OracleResult.BlockedByKillSwitch -> {
        item {
          NoticeCard(
            title = stringResource(R.string.banner_kill_switch_title),
            body = balRes.message,
            isError = true,
          )
        }
      }
      is OracleResult.Offline -> {
        if (!state.isShowingCachedOffline) {
          item {
            NoticeCard(
              title = stringResource(R.string.banner_offline_title),
              body = balRes.message,
              isError = false,
            )
          }
        }
      }
      is OracleResult.Empty -> {
        if (activeItem != null) {
          item {
            NoticeCard(
              title = stringResource(R.string.on_hand_no_record_title),
              body = stringResource(R.string.on_hand_no_record_body, state.selectedOrganizationCode),
              icon = Icons.Outlined.Inventory2,
              isError = false,
              modifier = Modifier.testTag("no_on_hand_notice"),
            )
          }
        } else {
          item {
            NoticeCard(
              title = stringResource(R.string.search_empty_title),
              body = balRes.message,
              isError = false,
            )
          }
        }
      }
      is OracleResult.Error -> {
        item {
          NoticeCard(
            title = "Lookup Notice (${balRes.errorCode})",
            body = balRes.userMessage,
            isError = true,
          )
        }
      }
      else -> Unit
    }

    if (balancesToShow.isNotEmpty()) {
      item {
        SectionDividerLabel(text = "Oracle-confirmed Locations (${balancesToShow.size})")
      }
      items(balancesToShow, key = { it.id }) { balance ->
        OnHandBalanceCard(balance = balance)
      }
    }
  }
}

@Composable
private fun OnHandBalanceCard(balance: OnHandBalance) {
  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth().testTag("balance_card_${balance.id}"),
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
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = stringResource(R.string.on_hand_subinventory),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(text = balance.subinventory, style = MaterialTheme.typography.titleMedium)
        }
        Column(horizontalAlignment = Alignment.End) {
          Text(
            text = stringResource(R.string.on_hand_oracle_confirmed_label),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
          )
          Text(
            text = "${balance.oracleConfirmedQty} ${balance.uom}",
            style = MonoNumericLarge,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        DetailField(
          label = stringResource(R.string.on_hand_locator),
          value = balance.locator,
          modifier = Modifier.weight(1f),
        )
        DetailField(
          label = stringResource(R.string.on_hand_lot),
          value = balance.lotNumber ?: "Not lot-tracked",
          modifier = Modifier.weight(1f),
        )
        DetailField(
          label = stringResource(R.string.on_hand_expiry),
          value = balance.expiryDate ?: "N/A",
          modifier = Modifier.weight(1f),
        )
      }

      Text(
        text = "Confirmed snapshot: ${formatTimestamp(balance.lastSyncedAtMillis)}",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun DetailField(label: String, value: String, modifier: Modifier = Modifier) {
  Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(text = value, style = MonoCodeStyle, color = MaterialTheme.colorScheme.onSurface)
  }
}

@Preview(showBackground = true)
@Composable
private fun OnHandScreenPreview() {
  NursingStoreTheme {
    OnHandScreen(
      state = OnHandUiState(
        itemResult = OracleResult.Success(
          data = OracleItem(
            itemNumber = "SSU30001",
            description = "Syringe 1ml (TB) with 0.01 Graduations, Needle G25-G27 x 5/8\" disp.st.",
            organizationCode = "CSGC",
            uom = "EA",
            status = ItemStatus.ACTIVE,
            lotControlled = true,
            lastConfirmedAtMillis = 0L,
          ),
          apiVersion = OracleConfig.PINNED_API_VERSION,
        ),
        balancesResult = OracleResult.Success(
          data = listOf(
            OnHandBalance(
              id = "1",
              itemNumber = "SSU30001",
              organizationCode = "CSGC",
              subinventory = "WARD-MAIN",
              locator = "A-01-02",
              lotNumber = "SYR-2604A",
              expiryDate = "2028-04-30",
              oracleConfirmedQty = 240,
              uom = "EA",
              lastSyncedAtMillis = 0L,
            )
          ),
          apiVersion = OracleConfig.PINNED_API_VERSION,
        ),
      ),
      summary = QuantitySummary(240, 0, 10, "EA"),
      onSelectItem = { _, _ -> },
      onRefresh = {},
      onCreateDraft = {},
    )
  }
}
