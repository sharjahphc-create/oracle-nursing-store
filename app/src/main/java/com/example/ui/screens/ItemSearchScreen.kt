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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.config.OracleConfig
import com.example.domain.model.ItemStatus
import com.example.domain.model.OracleItem
import com.example.domain.model.OracleResult
import com.example.ui.ItemSearchUiState
import com.example.ui.components.ItemStatusBadge
import com.example.ui.components.NoticeCard
import com.example.ui.components.SectionDividerLabel
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.NursingStoreTheme

@Composable
fun ItemSearchScreen(
  state: ItemSearchUiState,
  onQueryChange: (String) -> Unit,
  onOrganizationChange: (String) -> Unit,
  onToggleHistorical: (Boolean) -> Unit,
  onQuickPick: (String, String) -> Unit,
  onSearch: () -> Unit,
  onViewOnHand: (OracleItem) -> Unit,
  onCreateDraft: (OracleItem) -> Unit,
  modifier: Modifier = Modifier,
) {
  val orgOptions = listOf("CSGC", "OTST", "ALL")
  val quickItems = listOf(
    "SSU30001" to "CSGC",
    "NSG40210" to "CSGC",
    "SAB001100" to "CSGC",
    "SDRD0103" to "CSGC",
    "IVC20450" to "CSGC",
    "ALL" to "ALL",
  )

  LazyColumn(
    modifier = modifier.fillMaxSize().widthIn(max = 680.dp),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = stringResource(R.string.search_title),
          style = MaterialTheme.typography.headlineSmall,
        )
        Text(
          text = stringResource(R.string.search_subtitle),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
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
          OutlinedTextField(
            value = state.itemNumberQuery,
            onValueChange = onQueryChange,
            label = { Text(stringResource(R.string.search_item_number_label)) },
            placeholder = { Text(stringResource(R.string.search_item_number_hint)) },
            singleLine = true,
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            trailingIcon = {
              if (state.itemNumberQuery.isNotEmpty()) {
                IconButton(
                  onClick = { onQueryChange("") },
                  modifier = Modifier.testTag("clear_search_button"),
                ) {
                  Icon(Icons.Outlined.Clear, contentDescription = "Clear item number")
                }
              }
            },
            keyboardOptions = KeyboardOptions(
              capitalization = KeyboardCapitalization.Characters,
              imeAction = ImeAction.Search,
            ),
            keyboardActions = KeyboardActions(onSearch = { onSearch() }),
            modifier = Modifier.fillMaxWidth().testTag("search_item_input"),
          )

          Text(
            text = stringResource(R.string.search_org_label),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            orgOptions.forEach { org ->
              FilterChip(
                selected = state.organizationCode.equals(org, ignoreCase = true),
                onClick = { onOrganizationChange(org) },
                label = { Text(org, style = MonoCodeStyle) },
                modifier = Modifier.heightIn(min = 48.dp).testTag("org_chip_$org"),
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = stringResource(R.string.search_include_historical),
              style = MaterialTheme.typography.bodyMedium,
              modifier = Modifier.weight(1f),
            )
            Switch(
              checked = state.includeHistorical,
              onCheckedChange = onToggleHistorical,
              modifier = Modifier.testTag("include_historical_switch"),
            )
          }

          Button(
            onClick = onSearch,
            modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("search_oracle_button"),
          ) {
            Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.size(8.dp))
            Text(stringResource(R.string.search_button))
          }
        }
      }
    }

    item {
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = stringResource(R.string.search_quick_picks),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          quickItems.forEach { (code, org) ->
            val queryVal = if (code == "ALL") "" else code
            val labelVal = if (code == "ALL") "Show All Catalog" else code
            FilterChip(
              selected =
                state.itemNumberQuery.equals(queryVal, ignoreCase = true) &&
                  state.organizationCode.equals(org, ignoreCase = true),
              onClick = { onQuickPick(queryVal, org) },
              label = { Text(labelVal, style = MonoCodeStyle) },
              modifier = Modifier.heightIn(min = 48.dp).testTag("quick_pick_$code"),
            )
          }
        }
      }
    }

    if (state.isLoading) {
      item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }
    }

    when (val res = state.result) {
      is OracleResult.Success -> {
        item {
          SectionDividerLabel(text = "Results (${res.data.size})")
        }
        items(res.data, key = { "${it.itemNumber}_${it.organizationCode}" }) { item ->
          ItemMasterCard(
            item = item,
            onViewOnHand = { onViewOnHand(item) },
            onCreateDraft = { onCreateDraft(item) },
          )
        }
      }

      is OracleResult.Empty -> {
        item {
          NoticeCard(
            title = stringResource(R.string.search_empty_title),
            body = res.message,
            isError = false,
            modifier = Modifier.testTag("search_empty_notice"),
          )
        }
      }

      is OracleResult.BlockedByKillSwitch -> {
        item {
          NoticeCard(
            title = stringResource(R.string.banner_kill_switch_title),
            body = res.message,
            isError = true,
          )
        }
      }

      is OracleResult.Offline -> {
        item {
          NoticeCard(
            title = stringResource(R.string.banner_offline_title),
            body = res.message,
            isError = false,
          )
        }
      }

      is OracleResult.Error -> {
        item {
          NoticeCard(
            title = "Validation Notice (${res.errorCode})",
            body = res.userMessage,
            isError = true,
          )
        }
      }

      null -> Unit
    }
  }
}

@Composable
private fun ItemMasterCard(
  item: OracleItem,
  onViewOnHand: () -> Unit,
  onCreateDraft: () -> Unit,
) {
  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth().testTag("item_card_${item.itemNumber}"),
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
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = item.itemNumber,
            style = MonoCodeStyle,
            color = MaterialTheme.colorScheme.primary,
          )
          Text(
            text = "· ${item.organizationCode}",
            style = MonoCodeStyle,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        ItemStatusBadge(status = item.status)
      }

      Text(
        text = item.description,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurface,
      )

      Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
          text = "UOM: ${item.uom}",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text =
            if (item.lotControlled) stringResource(R.string.label_lot_controlled)
            else stringResource(R.string.label_non_lot),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      if (item.isHistoricalOrObsolete) {
        Text(
          text = stringResource(R.string.search_historical_note),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedButton(
          onClick = onViewOnHand,
          modifier =
            Modifier.weight(1f).heightIn(min = 48.dp).testTag("view_on_hand_${item.itemNumber}"),
        ) {
          Icon(Icons.Outlined.Inventory2, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.size(6.dp))
          Text(stringResource(R.string.search_view_on_hand))
        }
        Button(
          onClick = onCreateDraft,
          enabled = item.canCreateMovement,
          modifier =
            Modifier.weight(1f).heightIn(min = 48.dp).testTag("new_draft_${item.itemNumber}"),
        ) {
          Icon(
            Icons.Outlined.AddCircleOutline,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.size(6.dp))
          Text(stringResource(R.string.search_create_draft))
        }
      }
    }
  }
}

@Preview(showBackground = true)
@Composable
private fun ItemSearchPreview() {
  NursingStoreTheme {
    ItemSearchScreen(
      state = ItemSearchUiState(
        result = OracleResult.Success(
          data = listOf(
            OracleItem(
              itemNumber = "SSU30001",
              description = "Syringe 1ml (TB) with 0.01 Graduations, Needle G25-G27 x 5/8\" disp.st.",
              organizationCode = "CSGC",
              uom = "EA",
              status = ItemStatus.ACTIVE,
              lotControlled = true,
              lastConfirmedAtMillis = 0L,
            )
          ),
          apiVersion = OracleConfig.PINNED_API_VERSION,
        )
      ),
      onQueryChange = {},
      onOrganizationChange = {},
      onToggleHistorical = {},
      onQuickPick = { _, _ -> },
      onSearch = {},
      onViewOnHand = {},
      onCreateDraft = {},
    )
  }
}
