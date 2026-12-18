package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.model.CommunityGroup
import com.example.core.model.CommunityVisibility
import com.example.ui.components.EmptySectionCard
import com.example.ui.components.SearchHeaderField
import com.example.ui.components.SectionLoadingSkeleton
import com.example.ui.state.CampusOneUiState
import com.example.ui.theme.CampusTeal600
import com.example.ui.theme.MitsNavy900

@Composable
fun CommunitiesScreen(
  state: CampusOneUiState,
  onSearchChange: (String) -> Unit,
  onSelectDiscoverTab: (Boolean) -> Unit,
  onToggleJoin: (String) -> Unit,
  onCreateCommunity: (String, String, String, CommunityVisibility) -> Unit,
  onRefresh: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var showCreateDialog by remember { mutableStateOf(false) }
  var managedGroup by remember { mutableStateOf<CommunityGroup?>(null) }

  val displayedGroups = remember(
    state.communities,
    state.communitySearchQuery,
    state.showDiscoverCommunities,
  ) {
    val q = state.communitySearchQuery.trim().lowercase()
    state.communities
      .filter { group ->
        if (state.showDiscoverCommunities) !group.isJoined else group.isJoined
      }
      .filter { group ->
        q.isEmpty() ||
          group.name.lowercase().contains(q) ||
          group.categoryTag.lowercase().contains(q) ||
          group.description.lowercase().contains(q)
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
            text = "Communities",
            style = MaterialTheme.typography.headlineMedium,
          )
          Text(
            text = "Public Clubs, Private Batches & Labs",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(
            onClick = onRefresh,
            modifier = Modifier.testTag("refresh_communities_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Refresh,
              contentDescription = "Refresh communities",
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Button(
            onClick = { showCreateDialog = true },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.testTag("create_community_button"),
          ) {
            Icon(imageVector = Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Create")
          }
        }
      }
    }

    // Visual Campus Hub Banner
    item {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(132.dp)
          .clip(RoundedCornerShape(22.dp)),
      ) {
        Image(
          painter = painterResource(id = R.drawable.img_campus_community_banner),
          contentDescription = stringResource(id = R.string.cd_community_banner),
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(
              Brush.horizontalGradient(
                colors = listOf(
                  MitsNavy900.copy(alpha = 0.88f),
                  MitsNavy900.copy(alpha = 0.45f),
                )
              )
            ),
        )
        Column(
          modifier = Modifier
            .fillMaxSize()
            .padding(18.dp),
          verticalArrangement = Arrangement.Center,
        ) {
          Text(
            text = "MITS Innovation & Clubs",
            style = MaterialTheme.typography.titleLarge,
            color = Color.White,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = "${state.communities.count { it.isJoined }} Joined • ${state.communities.count { !it.isJoined }} Open to Discover",
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.86f),
          )
        }
      }
    }

    item {
      SearchHeaderField(
        query = state.communitySearchQuery,
        onQueryChange = onSearchChange,
        placeholder = "Search clubs, branches, or alumni groups...",
        testTag = "communities_search_input",
      )
    }

    item {
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
          selected = !state.showDiscoverCommunities,
          onClick = { onSelectDiscoverTab(false) },
          label = { Text("My Groups (${state.communities.count { it.isJoined }})") },
          modifier = Modifier.testTag("communities_tab_mine"),
        )
        FilterChip(
          selected = state.showDiscoverCommunities,
          onClick = { onSelectDiscoverTab(true) },
          label = { Text("Discover (${state.communities.count { !it.isJoined }})") },
          modifier = Modifier.testTag("communities_tab_discover"),
        )
      }
    }

    if (state.isCommunitiesLoading) {
      item {
        SectionLoadingSkeleton(itemCount = 3)
      }
    } else if (displayedGroups.isEmpty()) {
      item {
        EmptySectionCard(
          icon = Icons.Rounded.Groups,
          title = if (state.showDiscoverCommunities) "No Groups to Discover" else "No Matching Communities",
          subtitle = "Explore Discover to join MITS CSE/IT batch hubs, clubs, and alumni networks.",
          actionLabel = if (state.communitySearchQuery.isNotBlank()) "Clear Search" else if (!state.showDiscoverCommunities) "Browse Discover" else null,
          onAction = {
            if (state.communitySearchQuery.isNotBlank()) {
              onSearchChange("")
            } else {
              onSelectDiscoverTab(true)
            }
          },
        )
      }
    } else {
      items(displayedGroups, key = { it.id }) { group ->
        CommunityGroupCard(
          group = group,
          onToggleJoin = { onToggleJoin(group.id) },
          onManage = { managedGroup = group },
        )
      }
    }
  }

  if (showCreateDialog) {
    CreateCommunityDialog(
      onDismiss = { showCreateDialog = false },
      onCreate = { name, desc, tag, vis ->
        showCreateDialog = false
        onCreateCommunity(name, desc, tag, vis)
      },
    )
  }

  managedGroup?.let { group ->
    AlertDialog(
      onDismissRequest = { managedGroup = null },
      title = {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Rounded.AdminPanelSettings,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text("Manage Group")
        }
      },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(text = group.name, style = MaterialTheme.typography.titleMedium)
          Text(
            text = "Visibility: ${group.visibility.label} • ${group.memberCount} members\nModerator Lead: ${group.leadName}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = "Group policy: Only verified @mitsgwl.ac.in & @mitsgwalior.in accounts can participate. Moderation logs sync to PostgreSQL.",
              style = MaterialTheme.typography.bodySmall,
              modifier = Modifier.padding(12.dp),
            )
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { managedGroup = null }) { Text("Done") }
      },
    )
  }
}

@Composable
private fun CommunityGroupCard(
  group: CommunityGroup,
  onToggleJoin: () -> Unit,
  onManage: () -> Unit,
) {
  Surface(
    color = MaterialTheme.colorScheme.surface,
    shape = RoundedCornerShape(20.dp),
    tonalElevation = 1.dp,
    modifier = Modifier
      .fillMaxWidth()
      .testTag("community_card_${group.id}"),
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
              text = group.categoryTag,
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }
          Spacer(modifier = Modifier.width(6.dp))
          Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(8.dp),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = if (group.visibility == CommunityVisibility.PUBLIC) {
                  Icons.Rounded.Public
                } else {
                  Icons.Rounded.Lock
                },
                contentDescription = null,
                modifier = Modifier.size(12.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = group.visibility.label,
                style = MaterialTheme.typography.labelSmall,
              )
            }
          }
        }

        if (group.isJoined && group.unreadPosts > 0) {
          Surface(
            color = CampusTeal600.copy(alpha = 0.14f),
            shape = RoundedCornerShape(8.dp),
          ) {
            Text(
              text = "${group.unreadPosts} new",
              style = MaterialTheme.typography.labelSmall,
              color = CampusTeal600,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }
        }
      }

      Text(
        text = group.name,
        style = MaterialTheme.typography.titleMedium,
      )
      Text(
        text = group.description,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text = "${group.memberCount} members",
            style = MaterialTheme.typography.labelLarge,
          )
          Text(
            text = "Lead: ${group.leadName}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          if (group.canManage) {
            OutlinedButton(
              onClick = onManage,
              modifier = Modifier.testTag("manage_community_${group.id}"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Settings,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text("Manage")
            }
          }
          if (group.isJoined) {
            OutlinedButton(
              onClick = onToggleJoin,
              modifier = Modifier.testTag("leave_community_${group.id}"),
            ) {
              Text("Joined")
            }
          } else {
            Button(
              onClick = onToggleJoin,
              modifier = Modifier.testTag("join_community_${group.id}"),
            ) {
              Text(
                when {
                  group.isPendingRequest -> "Requested"
                  group.visibility == CommunityVisibility.PRIVATE -> "Request"
                  else -> "Join"
                }
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun CreateCommunityDialog(
  onDismiss: () -> Unit,
  onCreate: (String, String, String, CommunityVisibility) -> Unit,
) {
  var name by remember { mutableStateOf("") }
  var description by remember { mutableStateOf("") }
  var categoryTag by remember { mutableStateOf("Tech Club") }
  var visibility by remember { mutableStateOf(CommunityVisibility.PUBLIC) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Create MITS Community") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text("Community Name") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("create_community_name"),
        )
        OutlinedTextField(
          value = description,
          onValueChange = { description = it },
          label = { Text("Purpose & Guidelines") },
          maxLines = 3,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = categoryTag,
          onValueChange = { categoryTag = it },
          label = { Text("Category (e.g. Tech Club, Department, Alumni)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          CommunityVisibility.entries.forEach { vis ->
            FilterChip(
              selected = visibility == vis,
              onClick = { visibility = vis },
              label = { Text(vis.label) },
            )
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onCreate(name, description, categoryTag, visibility) },
        enabled = name.isNotBlank(),
        modifier = Modifier.testTag("confirm_create_community"),
      ) {
        Text("Create Group")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}
