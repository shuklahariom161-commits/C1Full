package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.model.CampusNotification
import com.example.core.model.NotificationCategory
import com.example.core.model.NotificationPriority
import com.example.ui.components.EmptySectionCard
import com.example.ui.components.SectionLoadingSkeleton
import com.example.ui.state.CampusOneUiState
import com.example.ui.theme.CampusTeal600

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NotificationsScreen(
  state: CampusOneUiState,
  onSelectFilter: (NotificationCategory) -> Unit,
  onMarkRead: (String) -> Unit,
  onMarkAllRead: () -> Unit,
  onHandleInvite: (String, Boolean) -> Unit,
  onRefresh: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val filtered = remember(state.notifications, state.notificationFilter) {
    when (state.notificationFilter) {
      NotificationCategory.ALL -> state.notifications
      NotificationCategory.UNREAD -> state.notifications.filter { it.isUnread }
      else -> state.notifications.filter { it.category == state.notificationFilter }
    }
  }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text = "Notifications",
            style = MaterialTheme.typography.headlineMedium,
          )
          Text(
            text = "${state.totalUnreadNotifications} Unread Alerts & Invites",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(
            onClick = onRefresh,
            modifier = Modifier.testTag("refresh_notifications_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Refresh,
              contentDescription = "Refresh notifications",
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          if (state.totalUnreadNotifications > 0) {
            TextButton(
              onClick = onMarkAllRead,
              modifier = Modifier.testTag("mark_all_read_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.DoneAll,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text("Mark all read")
            }
          }
        }
      }
    }

    item {
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        NotificationCategory.entries.forEach { category ->
          FilterChip(
            selected = state.notificationFilter == category,
            onClick = { onSelectFilter(category) },
            label = { Text(category.label) },
            modifier = Modifier.testTag("notif_filter_${category.name.lowercase()}"),
          )
        }
      }
    }

    if (state.isNotificationsLoading) {
      item {
        SectionLoadingSkeleton(itemCount = 3)
      }
    } else if (filtered.isEmpty()) {
      item {
        EmptySectionCard(
          icon = Icons.Rounded.NotificationsNone,
          title = "No Notifications Here",
          subtitle = "College alerts, system announcements, and community invitations will appear here.",
          actionLabel = if (state.notificationFilter != NotificationCategory.ALL) "Show All Notifications" else null,
          onAction = { onSelectFilter(NotificationCategory.ALL) },
        )
      }
    } else {
      items(filtered, key = { it.id }) { item ->
        NotificationItemCard(
          notification = item,
          onClick = { onMarkRead(item.id) },
          onHandleInvite = { accept -> onHandleInvite(item.id, accept) },
        )
      }
    }
  }
}

@Composable
private fun NotificationItemCard(
  notification: CampusNotification,
  onClick: () -> Unit,
  onHandleInvite: (Boolean) -> Unit,
) {
  val icon = when (notification.category) {
    NotificationCategory.ALERTS -> if (notification.priority == NotificationPriority.CRITICAL) {
      Icons.Rounded.WarningAmber
    } else {
      Icons.Rounded.Campaign
    }
    NotificationCategory.INVITES -> Icons.Rounded.GroupAdd
    NotificationCategory.SYSTEM -> Icons.Rounded.Security
    else -> Icons.Rounded.NotificationsNone
  }

  val accentColor = when (notification.priority) {
    NotificationPriority.CRITICAL -> MaterialTheme.colorScheme.error
    NotificationPriority.HIGH -> MaterialTheme.colorScheme.tertiary
    NotificationPriority.NORMAL -> CampusTeal600
  }

  Surface(
    color = if (notification.isUnread) {
      MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.22f)
    } else {
      MaterialTheme.colorScheme.surface
    },
    shape = RoundedCornerShape(20.dp),
    tonalElevation = if (notification.isUnread) 2.dp else 0.dp,
    modifier = Modifier
      .fillMaxWidth()
      .then(
        if (notification.priority == NotificationPriority.CRITICAL) {
          Modifier.border(
            1.dp,
            MaterialTheme.colorScheme.error.copy(alpha = 0.45f),
            RoundedCornerShape(20.dp),
          )
        } else {
          Modifier
        }
      )
      .clip(RoundedCornerShape(20.dp))
      .clickable(onClick = onClick)
      .testTag("notification_card_${notification.id}"),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalAlignment = Alignment.Top,
    ) {
      Box(
        modifier = Modifier
          .size(44.dp)
          .clip(CircleShape)
          .background(accentColor.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = accentColor,
          modifier = Modifier.size(22.dp),
        )
      }

      Spacer(modifier = Modifier.width(12.dp))

      Column(modifier = Modifier.weight(1f)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = notification.category.label,
            style = MaterialTheme.typography.labelMedium,
            color = accentColor,
          )
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
              text = notification.timestampLabel,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (notification.isUnread) {
              Spacer(modifier = Modifier.width(6.dp))
              Box(
                modifier = Modifier
                  .size(8.dp)
                  .clip(CircleShape)
                  .background(CampusTeal600),
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = notification.title,
          style = MaterialTheme.typography.titleSmall,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = notification.message,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (notification.actionCommunityId != null && !notification.inviteHandled) {
          Spacer(modifier = Modifier.height(10.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
              onClick = { onHandleInvite(true) },
              modifier = Modifier.testTag("accept_invite_${notification.id}"),
            ) {
              Text("Accept")
            }
            OutlinedButton(
              onClick = { onHandleInvite(false) },
              modifier = Modifier.testTag("decline_invite_${notification.id}"),
            ) {
              Text("Decline")
            }
          }
        }
      }
    }
  }
}
