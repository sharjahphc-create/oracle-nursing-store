package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.GppBad
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.config.OracleSyncControls
import com.example.domain.model.ItemStatus
import com.example.domain.model.QuantitySummary
import com.example.domain.model.SyncStatus
import com.example.domain.model.TransactionType
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.MonoNumericLarge
import com.example.ui.theme.NursingTheme
import com.example.ui.theme.StatusBadgeColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun GlobalStatusBanners(controls: OracleSyncControls, modifier: Modifier = Modifier) {
  Column(modifier = modifier.fillMaxWidth()) {
    Surface(
      color = MaterialTheme.colorScheme.secondaryContainer,
      contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          Icon(
            imageVector = Icons.Outlined.Lock,
            contentDescription = null,
            modifier = Modifier.size(14.dp),
          )
          Text(
            text = stringResource(R.string.badge_phase_1_mock),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
          )
        }
        Text(
          text = "API v${controls.pinnedApiVersion}",
          style = MonoCodeStyle.copy(fontSize = MaterialTheme.typography.labelSmall.fontSize),
        )
      }
    }

    AnimatedVisibility(visible = controls.killSwitchEnabled) {
      val colors = NursingTheme.extendedColors.failedOrOut
      BannerStrip(
        icon = Icons.Outlined.GppBad,
        title = stringResource(R.string.banner_kill_switch_title),
        body = stringResource(R.string.banner_kill_switch_body),
        colors = colors,
        tag = "kill_switch_banner",
      )
    }

    AnimatedVisibility(visible = controls.simulateOffline) {
      val colors = NursingTheme.extendedColors.retryingOrOffline
      BannerStrip(
        icon = Icons.Outlined.CloudOff,
        title = stringResource(R.string.banner_offline_title),
        body = stringResource(R.string.banner_offline_body),
        colors = colors,
        tag = "offline_banner",
      )
    }
  }
}

@Composable
private fun BannerStrip(
  icon: ImageVector,
  title: String,
  body: String,
  colors: StatusBadgeColors,
  tag: String,
) {
  Surface(
    color = colors.container,
    contentColor = colors.content,
    modifier = Modifier.fillMaxWidth().testTag(tag),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
      verticalAlignment = Alignment.Top,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = title,
        modifier = Modifier.size(20.dp).padding(top = 2.dp),
      )
      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(text = title, style = MaterialTheme.typography.labelLarge)
        Text(text = body, style = MaterialTheme.typography.bodySmall)
      }
    }
  }
}

@Composable
fun StatusPill(
  label: String,
  colors: StatusBadgeColors,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = colors.container,
    contentColor = colors.content,
    shape = MaterialTheme.shapes.small,
    modifier = modifier,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      fontWeight = FontWeight.SemiBold,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
    )
  }
}

@Composable
fun SyncStatusBadge(status: SyncStatus, modifier: Modifier = Modifier) {
  val extended = NursingTheme.extendedColors
  val colors =
    when (status) {
      SyncStatus.LOCAL_PENDING,
      SyncStatus.QUEUED -> extended.localPendingOrQueued
      SyncStatus.SUBMITTED,
      SyncStatus.PROCESSING -> extended.submittedOrProcessing
      SyncStatus.SYNCED -> extended.syncedOrActive
      SyncStatus.RETRYING -> extended.retryingOrOffline
      SyncStatus.FAILED -> extended.failedOrOut
      SyncStatus.MANUAL_REVIEW -> extended.manualReview
    }
  StatusPill(
    label = status.displayName,
    colors = colors,
    modifier = modifier.testTag("sync_badge_${status.name}"),
  )
}

@Composable
fun ItemStatusBadge(status: ItemStatus, modifier: Modifier = Modifier) {
  val extended = NursingTheme.extendedColors
  val (label, colors) =
    when (status) {
      ItemStatus.ACTIVE -> stringResource(R.string.status_active) to extended.syncedOrActive
      ItemStatus.INACTIVE -> stringResource(R.string.status_inactive) to extended.failedOrOut
      ItemStatus.OBSOLETE -> stringResource(R.string.status_obsolete) to extended.obsoleteOrNeutral
    }
  StatusPill(label = label, colors = colors, modifier = modifier)
}

@Composable
fun TransactionTypeBadge(type: TransactionType, modifier: Modifier = Modifier) {
  val extended = NursingTheme.extendedColors
  val colors =
    when (type) {
      TransactionType.STOCK_IN -> extended.syncedOrActive
      TransactionType.STOCK_OUT -> extended.failedOrOut
    }
  StatusPill(label = type.label.uppercase(), colors = colors, modifier = modifier)
}

@Composable
fun ReconciliationBreakdownCard(
  summary: QuantitySummary,
  modifier: Modifier = Modifier,
) {
  val extended = NursingTheme.extendedColors
  val deltaText =
    when {
      summary.localPendingNetDelta > 0 -> "+${summary.localPendingNetDelta}"
      summary.localPendingNetDelta < 0 -> "${summary.localPendingNetDelta}"
      else -> "0"
    }

  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Text(
        text = stringResource(R.string.on_hand_breakdown_title),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        MetricCell(
          label = stringResource(R.string.on_hand_oracle_confirmed_label),
          value = "${summary.oracleConfirmedQty}",
          unit = summary.uom,
          subtext = "Source of truth",
          colors = extended.submittedOrProcessing,
          modifier = Modifier.weight(1f).testTag("metric_oracle_confirmed"),
        )
        MetricCell(
          label = stringResource(R.string.on_hand_local_pending_label),
          value = deltaText,
          unit = summary.uom,
          subtext = "+${summary.localPendingInQty} / -${summary.localPendingOutQty}",
          colors = extended.localPendingOrQueued,
          modifier = Modifier.weight(1f).testTag("metric_local_pending"),
        )
        MetricCell(
          label = stringResource(R.string.on_hand_available_label),
          value = "${summary.derivedAvailableQty}",
          unit = summary.uom,
          subtext = "Derived estimate",
          colors = extended.syncedOrActive,
          modifier = Modifier.weight(1f).testTag("metric_available"),
        )
      }
    }
  }
}

@Composable
private fun MetricCell(
  label: String,
  value: String,
  unit: String,
  subtext: String,
  colors: StatusBadgeColors,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = colors.container.copy(alpha = 0.45f),
    shape = MaterialTheme.shapes.medium,
    modifier = modifier,
  ) {
    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = colors.content,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
      Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
          text = value,
          style = MonoNumericLarge,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = unit,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(bottom = 3.dp),
        )
      }
      Text(
        text = subtext,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun NoticeCard(
  title: String,
  body: String,
  isError: Boolean = false,
  icon: ImageVector = if (isError) Icons.Outlined.ErrorOutline else Icons.Outlined.Info,
  modifier: Modifier = Modifier,
) {
  val extended = NursingTheme.extendedColors
  val colors = if (isError) extended.failedOrOut else extended.submittedOrProcessing
  Card(
    colors = CardDefaults.cardColors(containerColor = colors.container),
    modifier = modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.padding(14.dp),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      verticalAlignment = Alignment.Top,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = title,
        tint = colors.content,
        modifier = Modifier.size(20.dp),
      )
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall,
          color = colors.content,
        )
        Text(
          text = body,
          style = MaterialTheme.typography.bodySmall,
          color = colors.content,
        )
      }
    }
  }
}

@Composable
fun SectionDividerLabel(text: String, modifier: Modifier = Modifier) {
  Column(modifier = modifier.fillMaxWidth()) {
    Spacer(modifier = Modifier.height(4.dp))
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
      Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Spacer(modifier = Modifier.width(12.dp))
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.weight(1f))
    }
  }
}

fun formatTimestamp(millis: Long): String {
  val formatter = SimpleDateFormat("dd MMM yyyy · HH:mm", Locale.getDefault())
  return formatter.format(Date(millis))
}
