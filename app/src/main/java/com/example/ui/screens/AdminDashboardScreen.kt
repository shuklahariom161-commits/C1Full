package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.model.AdminAccountStatus
import com.example.core.model.NotificationPriority
import com.example.core.model.UpdateCategory
import com.example.ui.components.RoleBadge
import com.example.ui.state.CampusOneUiState
import com.example.ui.theme.CampusTeal600

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminDashboardScreen(
  state: CampusOneUiState,
  onBack: () -> Unit,
  onToggleUserStatus: (String) -> Unit,
  onPublishBroadcast: (String, String, UpdateCategory, NotificationPriority) -> Unit,
  onResolveReport: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler { onBack() }

  var selectedTab by remember { mutableIntStateOf(0) }
  val tabs = listOf("Overview", "Users & RBAC", "Moderation")

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .statusBarsPadding()
      .navigationBarsPadding(),
  ) {
    // Dedicated Admin Console Header
    Surface(
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 2.dp,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("admin_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
              contentDescription = "Exit Admin Dashboard",
            )
          }
          Icon(
            imageVector = Icons.Rounded.AdminPanelSettings,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
          )
          Spacer(modifier = Modifier.width(8.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "MITS Admin Dashboard",
              style = MaterialTheme.typography.titleLarge,
            )
            Text(
              text = if (state.session?.isPreviewMode == true) {
                "UI Layout Preview • Backend RBAC Enforced in Production"
              } else {
                "Authorized Administrator Session"
              },
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        TabRow(selectedTabIndex = selectedTab) {
          tabs.forEachIndexed { index, title ->
            Tab(
              selected = selectedTab == index,
              onClick = { selectedTab = index },
              text = { Text(title) },
              modifier = Modifier.testTag("admin_tab_$index"),
            )
          }
        }
      }
    }

    when (selectedTab) {
      0 -> AdminOverviewAndBroadcastTab(
        state = state,
        onPublishBroadcast = onPublishBroadcast,
      )
      1 -> AdminUsersRbacTab(
        state = state,
        onToggleUserStatus = onToggleUserStatus,
      )
      else -> AdminModerationTab(
        state = state,
        onResolveReport = onResolveReport,
      )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminOverviewAndBroadcastTab(
  state: CampusOneUiState,
  onPublishBroadcast: (String, String, UpdateCategory, NotificationPriority) -> Unit,
) {
  var title by remember { mutableStateOf("") }
  var body by remember { mutableStateOf("") }
  var category by remember { mutableStateOf(UpdateCategory.CENTRAL) }
  var priority by remember { mutableStateOf(NotificationPriority.HIGH) }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Surface(
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.padding(14.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Rounded.Security,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSecondaryContainer,
          )
          Spacer(modifier = Modifier.width(10.dp))
          Text(
            text = "Security Architecture: Admin permissions are validated server-side via AWS Cognito user groups and signed PostgreSQL RBAC policies—never hardcoded on the client.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
          )
        }
      }
    }

    item {
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        maxItemsInEachRow = 2,
        modifier = Modifier.fillMaxWidth(),
      ) {
        AdminKpiCard(
          icon = Icons.Rounded.People,
          label = "Verified Users",
          value = state.adminMetrics.totalVerifiedUsers.toString(),
          modifier = Modifier.weight(1f),
        )
        AdminKpiCard(
          icon = Icons.Rounded.VerifiedUser,
          label = "Verified Faculty",
          value = state.adminMetrics.verifiedFaculty.toString(),
          modifier = Modifier.weight(1f),
        )
        AdminKpiCard(
          icon = Icons.Rounded.Groups,
          label = "Active Communities",
          value = state.adminMetrics.activeCommunities.toString(),
          modifier = Modifier.weight(1f),
        )
        AdminKpiCard(
          icon = Icons.Rounded.Flag,
          label = "Pending Reviews",
          value = (state.adminMetrics.pendingVerifications + state.adminMetrics.openModerationReports).toString(),
          modifier = Modifier.weight(1f),
        )
      }
    }

    item {
      Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(18.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Rounded.Campaign,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "Publish Central Broadcast",
              style = MaterialTheme.typography.titleMedium,
            )
          }

          OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Announcement Title") },
            singleLine = true,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("admin_broadcast_title"),
          )
          OutlinedTextField(
            value = body,
            onValueChange = { body = it },
            label = { Text("Official Circular Message") },
            maxLines = 4,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("admin_broadcast_body"),
          )

          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(UpdateCategory.CENTRAL, UpdateCategory.FACULTY, UpdateCategory.BRANCH).forEach { cat ->
              FilterChip(
                selected = category == cat,
                onClick = { category = cat },
                label = { Text(cat.label) },
              )
            }
          }

          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NotificationPriority.entries.forEach { prio ->
              FilterChip(
                selected = priority == prio,
                onClick = { priority = prio },
                label = { Text("Priority: ${prio.name}") },
              )
            }
          }

          Button(
            onClick = {
              onPublishBroadcast(title, body, category, priority)
              title = ""
              body = ""
            },
            enabled = title.isNotBlank() && body.isNotBlank(),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("admin_publish_broadcast_button"),
          ) {
            Text("Broadcast to Campus")
          }
        }
      }
    }
  }
}

@Composable
private fun AdminUsersRbacTab(
  state: CampusOneUiState,
  onToggleUserStatus: (String) -> Unit,
) {
  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    item {
      Text(
        text = "Institutional Domain Directory (${state.adminUsers.size})",
        style = MaterialTheme.typography.titleMedium,
      )
    }
    items(state.adminUsers, key = { it.id }) { user ->
      Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Text(text = user.fullName, style = MaterialTheme.typography.titleSmall)
              Spacer(modifier = Modifier.width(6.dp))
              RoleBadge(role = user.role)
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = "${user.email} • ${user.department}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = "Status: ${user.status.label}",
              style = MaterialTheme.typography.labelMedium,
              color = when (user.status) {
                AdminAccountStatus.ACTIVE -> CampusTeal600
                AdminAccountStatus.PENDING -> MaterialTheme.colorScheme.tertiary
                AdminAccountStatus.SUSPENDED -> MaterialTheme.colorScheme.error
              },
            )
          }

          OutlinedButton(
            onClick = { onToggleUserStatus(user.id) },
            modifier = Modifier.testTag("admin_toggle_user_${user.id}"),
          ) {
            Text(
              when (user.status) {
                AdminAccountStatus.PENDING -> "Approve"
                AdminAccountStatus.ACTIVE -> "Suspend"
                AdminAccountStatus.SUSPENDED -> "Restore"
              }
            )
          }
        }
      }
    }
  }
}

@Composable
private fun AdminModerationTab(
  state: CampusOneUiState,
  onResolveReport: (String) -> Unit,
) {
  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    item {
      Text(
        text = "Community Moderation Queue",
        style = MaterialTheme.typography.titleMedium,
      )
    }
    items(state.adminReports, key = { it.id }) { report ->
      Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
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
              text = report.targetTitle,
              style = MaterialTheme.typography.titleSmall,
              modifier = Modifier.weight(1f),
            )
            Text(
              text = report.timestampLabel,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Text(
            text = report.reason,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Reported by ${report.reportedBy}",
              style = MaterialTheme.typography.labelMedium,
            )
            if (report.isResolved) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.Rounded.CheckCircle,
                  contentDescription = null,
                  tint = CampusTeal600,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                  text = "Resolved",
                  style = MaterialTheme.typography.labelLarge,
                  color = CampusTeal600,
                )
              }
            } else {
              Button(
                onClick = { onResolveReport(report.id) },
                modifier = Modifier.testTag("admin_resolve_report_${report.id}"),
              ) {
                Text("Mark Resolved")
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun AdminKpiCard(
  icon: ImageVector,
  label: String,
  value: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = MaterialTheme.colorScheme.surface,
    shape = RoundedCornerShape(18.dp),
    tonalElevation = 1.dp,
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Box(
        modifier = Modifier
          .size(36.dp)
          .clip(RoundedCornerShape(10.dp))
          .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(20.dp),
        )
      }
      Text(
        text = value,
        style = MaterialTheme.typography.headlineSmall,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
