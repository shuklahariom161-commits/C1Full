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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.model.CampusStatusStory
import com.example.core.model.CampusUpdate
import com.example.core.model.UpdateCategory
import com.example.ui.components.EmptySectionCard
import com.example.ui.components.RoleBadge
import com.example.ui.components.SectionLoadingSkeleton
import com.example.ui.state.CampusOneUiState
import com.example.ui.theme.CampusTeal600

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UpdatesScreen(
  state: CampusOneUiState,
  onSelectCategory: (UpdateCategory) -> Unit,
  onPostMyStatus: (String) -> Unit,
  onViewStory: (String) -> Unit,
  onToggleAcknowledge: (String) -> Unit,
  onRefresh: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var showPostStatusDialog by remember { mutableStateOf(false) }
  var activeStoryDialog by remember { mutableStateOf<CampusStatusStory?>(null) }

  val filteredUpdates = remember(state.updates, state.updateCategory) {
    if (state.updateCategory == UpdateCategory.ALL) {
      state.updates
    } else {
      state.updates.filter { it.category == state.updateCategory }
    }
  }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text = "Updates",
            style = MaterialTheme.typography.headlineMedium,
          )
          Text(
            text = "My Status, Branch, Faculty & Central Circulars",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(
            onClick = onRefresh,
            modifier = Modifier.testTag("refresh_updates_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Refresh,
              contentDescription = "Refresh campus updates",
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          OutlinedButton(
            onClick = { showPostStatusDialog = true },
            modifier = Modifier.testTag("post_status_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Add,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text("My Status")
          }
        }
      }
    }

    // Status Stories Strip
    item {
      Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(vertical = 14.dp)) {
          Text(
            text = "Campus Status",
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.padding(horizontal = 16.dp),
          )
          Spacer(modifier = Modifier.height(10.dp))
          LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            items(state.stories, key = { it.id }) { story ->
              StatusStoryPill(
                story = story,
                onClick = {
                  if (story.isOwnStatus) {
                    showPostStatusDialog = true
                  } else {
                    onViewStory(story.id)
                    activeStoryDialog = story
                  }
                },
              )
            }
          }
        }
      }
    }

    // Category Filter Chips: All, Branch, Faculty, Central
    item {
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        UpdateCategory.entries.forEach { category ->
          FilterChip(
            selected = state.updateCategory == category,
            onClick = { onSelectCategory(category) },
            label = {
              Text(
                when (category) {
                  UpdateCategory.ALL -> "All Updates"
                  UpdateCategory.BRANCH -> "Branch Updates"
                  UpdateCategory.FACULTY -> "Faculty Updates"
                  UpdateCategory.CENTRAL -> "Central Updates"
                }
              )
            },
            modifier = Modifier.testTag("update_filter_${category.name.lowercase()}"),
          )
        }
      }
    }

    if (state.isUpdatesLoading) {
      item {
        SectionLoadingSkeleton(itemCount = 3)
      }
    } else if (filteredUpdates.isEmpty()) {
      item {
        EmptySectionCard(
          icon = Icons.Rounded.Campaign,
          title = "No Updates in ${state.updateCategory.label}",
          subtitle = "Official circulars and department announcements will appear here as soon as they are published.",
          actionLabel = if (state.updateCategory != UpdateCategory.ALL) "Show All Updates" else null,
          onAction = { onSelectCategory(UpdateCategory.ALL) },
        )
      }
    } else {
      items(filteredUpdates, key = { it.id }) { update ->
        CampusUpdateCard(
          update = update,
          onToggleAck = { onToggleAcknowledge(update.id) },
        )
      }
    }
  }

  if (showPostStatusDialog) {
    var statusDraft by remember { mutableStateOf("") }
    AlertDialog(
      onDismissRequest = { showPostStatusDialog = false },
      title = { Text("Update My Status") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "Share a 24-hour campus note with your verified MITS connections.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          OutlinedTextField(
            value = statusDraft,
            onValueChange = { statusDraft = it },
            label = { Text("What's happening on campus?") },
            maxLines = 3,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("my_status_input"),
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            onPostMyStatus(statusDraft)
            showPostStatusDialog = false
          },
          modifier = Modifier.testTag("publish_status_button"),
        ) {
          Text("Share")
        }
      },
      dismissButton = {
        TextButton(onClick = { showPostStatusDialog = false }) { Text("Cancel") }
      },
    )
  }

  activeStoryDialog?.let { story ->
    AlertDialog(
      onDismissRequest = { activeStoryDialog = null },
      title = {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(story.authorName, modifier = Modifier.weight(1f))
          RoleBadge(role = story.authorRole)
        }
      },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "${story.department} • ${story.timeAgo}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Surface(
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = story.caption,
              style = MaterialTheme.typography.bodyLarge,
              modifier = Modifier.padding(16.dp),
            )
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { activeStoryDialog = null }) { Text("Close") }
      },
    )
  }
}

@Composable
private fun StatusStoryPill(
  story: CampusStatusStory,
  onClick: () -> Unit,
) {
  val ringColor = when {
    story.isOwnStatus -> MaterialTheme.colorScheme.primary
    story.isViewed -> MaterialTheme.colorScheme.outline
    else -> CampusTeal600
  }

  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier = Modifier
      .width(74.dp)
      .clip(RoundedCornerShape(12.dp))
      .clickable(onClick = onClick)
      .padding(vertical = 4.dp)
      .testTag("story_item_${story.id}"),
  ) {
    Box(
      modifier = Modifier
        .size(60.dp)
        .clip(CircleShape)
        .border(2.5.dp, ringColor, CircleShape)
        .padding(4.dp)
        .clip(CircleShape)
        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
      contentAlignment = Alignment.Center,
    ) {
      if (story.isOwnStatus) {
        Icon(
          imageVector = Icons.Rounded.Add,
          contentDescription = "Add status",
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(26.dp),
        )
      } else {
        Text(
          text = story.authorName.take(2).uppercase(),
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
          color = MaterialTheme.colorScheme.primary,
        )
      }
    }
    Spacer(modifier = Modifier.height(6.dp))
    Text(
      text = story.authorName,
      style = MaterialTheme.typography.labelMedium,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      textAlign = TextAlign.Center,
    )
    Text(
      text = story.timeAgo,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      maxLines = 1,
    )
  }
}

@Composable
private fun CampusUpdateCard(
  update: CampusUpdate,
  onToggleAck: () -> Unit,
) {
  Surface(
    color = MaterialTheme.colorScheme.surface,
    shape = RoundedCornerShape(20.dp),
    tonalElevation = 1.dp,
    modifier = Modifier
      .fillMaxWidth()
      .testTag("update_card_${update.id}"),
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
        Row(verticalAlignment = Alignment.CenterVertically) {
          Surface(
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
            shape = RoundedCornerShape(8.dp),
          ) {
            Text(
              text = update.departmentOrScope,
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }
          if (update.isOfficial) {
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
              imageVector = Icons.Rounded.Verified,
              contentDescription = "Official MITS circular",
              tint = CampusTeal600,
              modifier = Modifier.size(18.dp),
            )
          }
        }
        Text(
          text = update.timestampLabel,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Text(
        text = update.title,
        style = MaterialTheme.typography.titleMedium,
      )

      Text(
        text = update.body,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      update.attachmentTitle?.let { docTitle ->
        Surface(
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Rounded.Description,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = docTitle,
              style = MaterialTheme.typography.labelLarge,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
            )
            Text(
              text = "S3 PDF",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = update.authorName,
            style = MaterialTheme.typography.labelLarge,
          )
          Spacer(modifier = Modifier.width(6.dp))
          RoleBadge(role = update.authorRole)
        }

        Surface(
          color = if (update.isAcknowledged) {
            CampusTeal600.copy(alpha = 0.14f)
          } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
          },
          shape = RoundedCornerShape(20.dp),
          modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onToggleAck)
            .testTag("ack_update_${update.id}"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = if (update.isAcknowledged) Icons.Rounded.CheckCircle else Icons.Rounded.ThumbUp,
              contentDescription = "Acknowledge update",
              tint = if (update.isAcknowledged) CampusTeal600 else MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "${update.ackCount}",
              style = MaterialTheme.typography.labelMedium,
              color = if (update.isAcknowledged) CampusTeal600 else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
  }
}
