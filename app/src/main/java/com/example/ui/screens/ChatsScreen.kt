package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextOverflow
import android.net.Uri
import androidx.compose.ui.unit.dp
import com.example.core.model.AttachmentType
import com.example.core.model.CallMode
import com.example.core.model.ChatFilter
import com.example.core.model.ChatThread
import com.example.core.model.UserRole
import com.example.ui.components.CampusAvatar
import com.example.ui.components.EmptySectionCard
import com.example.ui.components.PreviewModeBanner
import com.example.ui.components.RoleBadge
import com.example.ui.components.SearchHeaderField
import com.example.ui.components.SectionLoadingSkeleton
import com.example.ui.state.CampusOneUiState
import com.example.ui.theme.CampusTeal600

@Composable
fun ChatsScreen(
  state: CampusOneUiState,
  onSearchChange: (String) -> Unit,
  onFilterSelect: (ChatFilter) -> Unit,
  onOpenChat: (String) -> Unit,
  onCloseChat: () -> Unit,
  onTogglePin: (String) -> Unit,
  onToggleArchive: (String) -> Unit,
  onSendMessage: (String, String, String?, AttachmentType?, Int?, Uri?) -> Unit,
  onStartCall: (ChatThread, CallMode) -> Unit,
  onStartNewChat: (String, UserRole, String) -> Unit,
  onOpenAdminPreview: () -> Unit,
  onRefresh: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var showNewChatDialog by remember { mutableStateOf(false) }

  BoxWithConstraints(modifier = modifier.fillMaxSize()) {
    val isSplitPane = maxWidth >= 720.dp
    val selectedThread = state.chats.find { it.id == state.selectedChatId }

    if (isSplitPane) {
      Row(modifier = Modifier.fillMaxSize()) {
        ChatsListPane(
          state = state,
          onSearchChange = onSearchChange,
          onFilterSelect = onFilterSelect,
          onOpenChat = onOpenChat,
          onTogglePin = onTogglePin,
          onToggleArchive = onToggleArchive,
          onNewChatClick = { showNewChatDialog = true },
          onOpenAdminPreview = onOpenAdminPreview,
          onRefresh = onRefresh,
          modifier = Modifier
            .weight(0.42f)
            .fillMaxHeight(),
        )
        HorizontalDivider(
          modifier = Modifier
            .width(1.dp)
            .fillMaxHeight(),
          color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
        )
        Box(
          modifier = Modifier
            .weight(0.58f)
            .fillMaxHeight(),
        ) {
          if (selectedThread != null) {
            ChatDetailScreen(
              thread = selectedThread,
              messages = state.chatMessages[selectedThread.id].orEmpty(),
              themeMode = state.themeMode,
              showBackButton = false,
              onBack = onCloseChat,
              onToggleArchive = { onToggleArchive(selectedThread.id) },
              onStartCall = { mode -> onStartCall(selectedThread, mode) },
              onSendMessage = { text, attachmentLabel, attachmentType, voiceSec, uri ->
                onSendMessage(selectedThread.id, text, attachmentLabel, attachmentType, voiceSec, uri)
              },
            )
          } else {
            Box(
              modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
              contentAlignment = Alignment.Center,
            ) {
              EmptySectionCard(
                icon = Icons.Rounded.ChatBubbleOutline,
                title = "Select a MITS Conversation",
                subtitle = "Choose a student, faculty, or alumni thread on the left to start messaging.",
              )
            }
          }
        }
      }
    } else {
      if (selectedThread != null) {
        BackHandler { onCloseChat() }
        ChatDetailScreen(
          thread = selectedThread,
          messages = state.chatMessages[selectedThread.id].orEmpty(),
          themeMode = state.themeMode,
          showBackButton = true,
          onBack = onCloseChat,
          onToggleArchive = { onToggleArchive(selectedThread.id) },
          onStartCall = { mode -> onStartCall(selectedThread, mode) },
          onSendMessage = { text, attachmentLabel, attachmentType, voiceSec, uri ->
            onSendMessage(selectedThread.id, text, attachmentLabel, attachmentType, voiceSec, uri)
          },
        )
      } else {
        ChatsListPane(
          state = state,
          onSearchChange = onSearchChange,
          onFilterSelect = onFilterSelect,
          onOpenChat = onOpenChat,
          onTogglePin = onTogglePin,
          onToggleArchive = onToggleArchive,
          onNewChatClick = { showNewChatDialog = true },
          onOpenAdminPreview = onOpenAdminPreview,
          onRefresh = onRefresh,
          modifier = Modifier.fillMaxSize(),
        )
      }
    }
  }

  if (showNewChatDialog) {
    NewConnectionChatDialog(
      onDismiss = { showNewChatDialog = false },
      onSelectConnection = { name, role, dept ->
        showNewChatDialog = false
        onStartNewChat(name, role, dept)
      },
    )
  }
}

@Composable
private fun ChatsListPane(
  state: CampusOneUiState,
  onSearchChange: (String) -> Unit,
  onFilterSelect: (ChatFilter) -> Unit,
  onOpenChat: (String) -> Unit,
  onTogglePin: (String) -> Unit,
  onToggleArchive: (String) -> Unit,
  onNewChatClick: () -> Unit,
  onOpenAdminPreview: () -> Unit,
  onRefresh: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val filteredChats = remember(state.chats, state.chatSearchQuery, state.chatFilter) {
    val q = state.chatSearchQuery.trim().lowercase()
    state.chats
      .filter { chat ->
        when (state.chatFilter) {
          ChatFilter.ALL -> !chat.isArchived
          ChatFilter.UNREAD -> !chat.isArchived && chat.unreadCount > 0
          ChatFilter.ARCHIVED -> chat.isArchived
        }
      }
      .filter { chat ->
        q.isEmpty() ||
          chat.participantName.lowercase().contains(q) ||
          chat.participantDepartment.lowercase().contains(q) ||
          chat.lastMessage.lowercase().contains(q)
      }
      .sortedByDescending { it.isPinned }
  }

  Box(modifier = modifier) {
    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column {
            Text(
              text = "Chats",
              style = MaterialTheme.typography.headlineMedium,
            )
            Text(
              text = "MITS Gwalior Direct Messaging",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
              color = MaterialTheme.colorScheme.secondaryContainer,
              shape = RoundedCornerShape(10.dp),
            ) {
              Text(
                text = "${state.chats.count { !it.isArchived }} Active",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
              )
            }
            IconButton(
              onClick = onRefresh,
              modifier = Modifier.testTag("refresh_chats_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = "Sync chats",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }

      if (state.session?.isPreviewMode == true) {
        item {
          PreviewModeBanner(onOpenAdminPreview = onOpenAdminPreview)
        }
      }

      item {
        SearchHeaderField(
          query = state.chatSearchQuery,
          onQueryChange = onSearchChange,
          placeholder = "Search connections, faculty, or branch...",
          testTag = "chats_search_input",
        )
      }

      item {
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          ChatFilter.entries.forEach { filter ->
            val count = when (filter) {
              ChatFilter.ALL -> state.chats.count { !it.isArchived }
              ChatFilter.UNREAD -> state.chats.count { !it.isArchived && it.unreadCount > 0 }
              ChatFilter.ARCHIVED -> state.chats.count { it.isArchived }
            }
            FilterChip(
              selected = state.chatFilter == filter,
              onClick = { onFilterSelect(filter) },
              label = { Text("${filter.label} ($count)") },
              modifier = Modifier.testTag("chat_filter_${filter.name.lowercase()}"),
            )
          }
        }
      }

      if (state.isChatsLoading) {
        item {
          SectionLoadingSkeleton(itemCount = 4)
        }
      } else if (filteredChats.isEmpty()) {
        item {
          EmptySectionCard(
            icon = if (state.chatFilter == ChatFilter.ARCHIVED) {
              Icons.Rounded.Archive
            } else {
              Icons.Rounded.ChatBubbleOutline
            },
            title = when (state.chatFilter) {
              ChatFilter.ARCHIVED -> "No Archived Chats"
              ChatFilter.UNREAD -> "You're All Caught Up"
              ChatFilter.ALL -> "No Matching Connections"
            },
            subtitle = "Start a new conversation with verified MITS students, faculty, or alumni using the compose button.",
            actionLabel = if (state.chatSearchQuery.isNotBlank() || state.chatFilter != ChatFilter.ALL) {
              "Show All Chats"
            } else {
              null
            },
            onAction = {
              onSearchChange("")
              onFilterSelect(ChatFilter.ALL)
            },
          )
        }
      } else {
        items(filteredChats, key = { it.id }) { thread ->
          ChatThreadRow(
            thread = thread,
            isSelected = thread.id == state.selectedChatId,
            onClick = { onOpenChat(thread.id) },
            onTogglePin = { onTogglePin(thread.id) },
            onToggleArchive = { onToggleArchive(thread.id) },
          )
        }
      }
    }

    FloatingActionButton(
      onClick = onNewChatClick,
      containerColor = MaterialTheme.colorScheme.primary,
      contentColor = MaterialTheme.colorScheme.onPrimary,
      modifier = Modifier
        .align(Alignment.BottomEnd)
        .padding(16.dp)
        .testTag("new_chat_fab"),
    ) {
      Icon(imageVector = Icons.Rounded.AddComment, contentDescription = "New conversation")
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChatThreadRow(
  thread: ChatThread,
  isSelected: Boolean,
  onClick: () -> Unit,
  onTogglePin: () -> Unit,
  onToggleArchive: () -> Unit,
) {
  var menuExpanded by remember { mutableStateOf(false) }

  Surface(
    color = if (isSelected) {
      MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
    } else {
      MaterialTheme.colorScheme.surface
    },
    shape = RoundedCornerShape(18.dp),
    tonalElevation = if (thread.unreadCount > 0) 2.dp else 0.dp,
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(18.dp))
      .combinedClickable(
        onClick = onClick,
        onLongClick = { menuExpanded = true },
      )
      .testTag("chat_row_${thread.id}"),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      val initials = thread.participantName
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercaseChar().toString() }

      CampusAvatar(
        initials = initials,
        role = thread.participantRole,
        size = 50.dp,
        isOnline = thread.isOnline,
        isVerified = thread.participantRole == UserRole.FACULTY || thread.participantRole == UserRole.ADMIN,
      )

      Spacer(modifier = Modifier.width(12.dp))

      Column(modifier = Modifier.weight(1f)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f),
          ) {
            Text(
              text = thread.participantName,
              style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = if (thread.unreadCount > 0) FontWeight.Bold else FontWeight.SemiBold,
              ),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f, fill = false),
            )
            Spacer(modifier = Modifier.width(6.dp))
            RoleBadge(role = thread.participantRole)
          }
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = thread.timestampLabel,
            style = MaterialTheme.typography.labelSmall,
            color = if (thread.unreadCount > 0) {
              CampusTeal600
            } else {
              MaterialTheme.colorScheme.onSurfaceVariant
            },
          )
        }

        Spacer(modifier = Modifier.height(3.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f),
          ) {
            if (thread.isPinned) {
              Icon(
                imageVector = Icons.Rounded.PushPin,
                contentDescription = "Pinned",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                  .size(14.dp)
                  .padding(end = 2.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
            }
            Text(
              text = thread.lastMessage,
              style = MaterialTheme.typography.bodyMedium,
              color = if (thread.unreadCount > 0) {
                MaterialTheme.colorScheme.onSurface
              } else {
                MaterialTheme.colorScheme.onSurfaceVariant
              },
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }

          Row(verticalAlignment = Alignment.CenterVertically) {
            if (thread.unreadCount > 0) {
              Spacer(modifier = Modifier.width(8.dp))
              Box(
                modifier = Modifier
                  .clip(CircleShape)
                  .background(CampusTeal600)
                  .padding(horizontal = 7.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = thread.unreadCount.toString(),
                  style = MaterialTheme.typography.labelSmall,
                  color = Color.White,
                )
              }
            }
            Box {
              IconButton(
                onClick = { menuExpanded = true },
                modifier = Modifier.size(34.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.MoreVert,
                  contentDescription = "Chat options",
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(18.dp),
                )
              }
              DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
              ) {
                DropdownMenuItem(
                  text = { Text(if (thread.isPinned) "Unpin chat" else "Pin chat") },
                  leadingIcon = { Icon(Icons.Rounded.PushPin, contentDescription = null) },
                  onClick = {
                    menuExpanded = false
                    onTogglePin()
                  },
                )
                DropdownMenuItem(
                  text = { Text(if (thread.isArchived) "Unarchive chat" else "Archive chat") },
                  leadingIcon = {
                    Icon(
                      if (thread.isArchived) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                      contentDescription = null,
                    )
                  },
                  onClick = {
                    menuExpanded = false
                    onToggleArchive()
                  },
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun NewConnectionChatDialog(
  onDismiss: () -> Unit,
  onSelectConnection: (String, UserRole, String) -> Unit,
) {
  val directorySuggestions = listOf(
    Triple("Prof. S. Kulshrestha", UserRole.FACULTY, "Electronics & Robotics Lab"),
    Triple("Meera Saxena", UserRole.STUDENT, "IT • Sem 6"),
    Triple("Vikramaditya Joshi", UserRole.ALUMNI, "CSE Class of 2019 • SRE"),
  )

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Start MITS Conversation") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "Verified campus directory connections:",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        directorySuggestions.forEach { (name, role, dept) ->
          Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(14.dp))
              .clickable { onSelectConnection(name, role, dept) },
          ) {
            Row(
              modifier = Modifier.padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(text = name, style = MaterialTheme.typography.titleSmall)
                Text(
                  text = dept,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              RoleBadge(role = role)
            }
          }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) { Text("Close") }
    },
  )
}
