package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.NursingStoreViewModel
import com.example.ui.components.GlobalStatusBanners
import com.example.ui.components.StatusPill
import com.example.ui.screens.AuditLogScreen
import com.example.ui.screens.ItemSearchScreen
import com.example.ui.screens.LocalTransactionsScreen
import com.example.ui.screens.OnHandScreen
import com.example.ui.screens.SettingsDiagnosticsScreen
import com.example.ui.screens.SyncStatusScreen
import com.example.ui.theme.NursingStoreTheme
import com.example.ui.theme.NursingTheme

private enum class StoreDestination(
  val route: String,
  val labelRes: Int,
  val icon: ImageVector,
) {
  SEARCH("item_search", R.string.nav_search, Icons.Outlined.Search),
  ON_HAND("on_hand", R.string.nav_on_hand, Icons.Outlined.Inventory2),
  DRAFTS("local_drafts", R.string.nav_drafts, Icons.Outlined.EditNote),
  SYNC("sync_status", R.string.nav_sync, Icons.Outlined.Sync),
  AUDIT("audit_log", R.string.nav_audit, Icons.Outlined.FactCheck),
}

private const val ROUTE_SETTINGS = "settings_diagnostics"

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      NursingStoreTheme {
        NursingStoreApp()
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NursingStoreApp(viewModel: NursingStoreViewModel = viewModel()) {
  val navController = rememberNavController()
  val backStackEntry by navController.currentBackStackEntryAsState()
  val currentDestination = backStackEntry?.destination
  val isOnSettings = currentDestination?.route == ROUTE_SETTINGS

  val controls by viewModel.controls.collectAsStateWithLifecycle()
  val searchState by viewModel.searchState.collectAsStateWithLifecycle()
  val onHandState by viewModel.onHandState.collectAsStateWithLifecycle()
  val onHandSummary by viewModel.onHandSummary.collectAsStateWithLifecycle()
  val draftFormState by viewModel.draftFormState.collectAsStateWithLifecycle()
  val draftItemSummary by viewModel.draftItemSummary.collectAsStateWithLifecycle()
  val transactions by viewModel.transactions.collectAsStateWithLifecycle()
  val syncFilter by viewModel.syncFilter.collectAsStateWithLifecycle()
  val auditEvents by viewModel.auditEvents.collectAsStateWithLifecycle()
  val healthCheckResult by viewModel.healthCheckResult.collectAsStateWithLifecycle()

  fun navigateToTab(route: String) {
    navController.navigate(route) {
      popUpTo(navController.graph.findStartDestination().id) { saveState = true }
      launchSingleTop = true
      restoreState = true
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useNavigationRail = maxWidth >= 600.dp

    Scaffold(
      contentWindowInsets = WindowInsets(0, 0, 0, 0),
      topBar = {
        Column {
          TopAppBar(
            title = {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
              ) {
                Text(text = stringResource(R.string.app_name))
                if (controls.killSwitchEnabled) {
                  StatusPill(
                    label = stringResource(R.string.badge_kill_switch_on),
                    colors = NursingTheme.extendedColors.failedOrOut,
                  )
                }
              }
            },
            navigationIcon = {
              if (isOnSettings) {
                IconButton(
                  onClick = { navController.popBackStack() },
                  modifier = Modifier.testTag("settings_back_button"),
                ) {
                  Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = stringResource(R.string.action_navigate_back),
                  )
                }
              }
            },
            actions = {
              if (!isOnSettings) {
                IconButton(
                  onClick = { navController.navigate(ROUTE_SETTINGS) },
                  modifier = Modifier.testTag("settings_action_button"),
                ) {
                  Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = stringResource(R.string.action_settings_diagnostics),
                  )
                }
              }
            },
            colors = TopAppBarDefaults.topAppBarColors(
              containerColor = MaterialTheme.colorScheme.surface,
              titleContentColor = MaterialTheme.colorScheme.onSurface,
            ),
          )
          GlobalStatusBanners(controls = controls)
        }
      },
      bottomBar = {
        if (!useNavigationRail && !isOnSettings) {
          NavigationBar {
            StoreDestination.entries.forEach { dest ->
              val selected =
                currentDestination?.hierarchy?.any { it.route == dest.route } == true
              NavigationBarItem(
                selected = selected,
                onClick = { navigateToTab(dest.route) },
                icon = {
                  Icon(imageVector = dest.icon, contentDescription = stringResource(dest.labelRes))
                },
                label = { Text(stringResource(dest.labelRes)) },
                modifier = Modifier.testTag("nav_${dest.route}"),
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Row(
        modifier = Modifier.fillMaxSize().padding(innerPadding),
      ) {
        if (useNavigationRail && !isOnSettings) {
          NavigationRail(modifier = Modifier.fillMaxHeight()) {
            StoreDestination.entries.forEach { dest ->
              val selected =
                currentDestination?.hierarchy?.any { it.route == dest.route } == true
              NavigationRailItem(
                selected = selected,
                onClick = { navigateToTab(dest.route) },
                icon = {
                  Icon(imageVector = dest.icon, contentDescription = stringResource(dest.labelRes))
                },
                label = { Text(stringResource(dest.labelRes)) },
                modifier = Modifier.testTag("rail_${dest.route}"),
              )
            }
          }
        }

        Box(
          modifier = Modifier.weight(1f).fillMaxHeight(),
          contentAlignment = Alignment.TopCenter,
        ) {
          NavHost(
            navController = navController,
            startDestination = StoreDestination.SEARCH.route,
          ) {
            composable(StoreDestination.SEARCH.route) {
              ItemSearchScreen(
                state = searchState,
                onQueryChange = viewModel::updateSearchQuery,
                onOrganizationChange = viewModel::updateSearchOrganization,
                onToggleHistorical = viewModel::toggleIncludeHistorical,
                onQuickPick = viewModel::applyQuickSearch,
                onSearch = viewModel::performSearch,
                onViewOnHand = { item ->
                  viewModel.loadOnHand(item.itemNumber, item.organizationCode)
                  navigateToTab(StoreDestination.ON_HAND.route)
                },
                onCreateDraft = { item ->
                  viewModel.prepareDraftForItem(item)
                  navigateToTab(StoreDestination.DRAFTS.route)
                },
              )
            }

            composable(StoreDestination.ON_HAND.route) {
              OnHandScreen(
                state = onHandState,
                summary = onHandSummary,
                onSelectItem = viewModel::loadOnHand,
                onRefresh = {
                  viewModel.loadOnHand(
                    onHandState.selectedItemNumber,
                    onHandState.selectedOrganizationCode,
                  )
                },
                onCreateDraft = { item ->
                  viewModel.prepareDraftForItem(item)
                  navigateToTab(StoreDestination.DRAFTS.route)
                },
              )
            }

            composable(StoreDestination.DRAFTS.route) {
              LocalTransactionsScreen(
                formState = draftFormState,
                summary = draftItemSummary,
                recentDrafts = transactions,
                onFieldChange = viewModel::updateDraftField,
                onRegenerateKey = viewModel::regenerateIdempotencyKey,
                onSaveDraft = viewModel::saveLocalDraft,
              )
            }

            composable(StoreDestination.SYNC.route) {
              SyncStatusScreen(
                transactions = transactions,
                selectedFilter = syncFilter,
                killSwitchEnabled = controls.killSwitchEnabled,
                onFilterSelect = viewModel::setSyncFilter,
                onQueueDraft = viewModel::queueTransaction,
                onFlagManualReview = viewModel::flagManualReview,
              )
            }

            composable(StoreDestination.AUDIT.route) {
              AuditLogScreen(events = auditEvents)
            }

            composable(ROUTE_SETTINGS) {
              SettingsDiagnosticsScreen(
                controls = controls,
                healthCheckResult = healthCheckResult,
                onToggleKillSwitch = viewModel::toggleKillSwitch,
                onToggleOffline = viewModel::toggleOfflineMode,
                onRunHealthCheck = viewModel::runAdapterHealthCheck,
              )
            }
          }
        }
      }
    }
  }
}
