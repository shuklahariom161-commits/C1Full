package com.example.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.model.AttachmentType
import com.example.core.model.CallMode
import com.example.core.model.ChatMessage
import com.example.core.model.ChatThread
import com.example.core.model.MessageStatus
import com.example.core.model.ThemeMode
import com.example.ui.components.CampusAvatar
import com.example.ui.components.RoleBadge
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.CampusTeal500
import com.example.ui.theme.CampusTeal600
import com.example.ui.theme.ChatBubbleIncomingDark
import com.example.ui.theme.ChatBubbleIncomingLight
import com.example.ui.theme.ChatBubbleOutgoingDark
import com.example.ui.theme.ChatBubbleOutgoingLight
import com.example.ui.theme.MitsIndigo600
import com.example.ui.theme.MitsNavy800
import kotlinx.coroutines.delay

private val ReadBlueTickColor = Color(0xFF38BDF8)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatDetailScreen(
  thread: ChatThread,
  messages: List<ChatMessage>,
  themeMode: ThemeMode,
  showBackButton: Boolean,
  onBack: () -> Unit,
  onToggleArchive: () -> Unit,
  onStartCall: (CallMode) -> Unit,
  onSendMessage: (String, String?, AttachmentType?, Int?, Uri?) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  var draftText by remember(thread.id) { mutableStateOf("") }
  var pendingAttachment by remember(thread.id) { mutableStateOf<Pair<String, AttachmentType>?>(null) }
  var pendingAttachmentUri by remember(thread.id) { mutableStateOf<Uri?>(null) }
  var showAttachmentSheet by remember { mutableStateOf(false) }
  var isRecordingVoiceNote by remember(thread.id) { mutableStateOf(false) }
  var recordingSeconds by remember(thread.id) { mutableIntStateOf(0) }
  val listState = rememberLazyListState()

  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    if (uri != null) {
      val name = resolveDisplayName(context, uri, fallback = "Campus_Photo.jpg")
      pendingAttachment = name to AttachmentType.IMAGE
      pendingAttachmentUri = uri
      showAttachmentSheet = false
    }
  }

  val documentPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument(),
  ) { uri ->
    if (uri != null) {
      val name = resolveDisplayName(context, uri, fallback = "MITS_Document.pdf")
      pendingAttachment = name to AttachmentType.PDF
      pendingAttachmentUri = uri
      showAttachmentSheet = false
    }
  }

  val isDark = when (themeMode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
  }

  LaunchedEffect(isRecordingVoiceNote) {
    if (isRecordingVoiceNote) {
      recordingSeconds = 1
      while (true) {
        delay(1000)
        recordingSeconds += 1
      }
    } else {
      recordingSeconds = 0
    }
  }

  LaunchedEffect(messages.size, thread.isTyping) {
    val targetIndex = (messages.size + if (thread.isTyping) 1 else 0) - 1
    if (targetIndex >= 0) {
      listState.animateScrollToItem(targetIndex)
    }
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .imePadding(),
  ) {
    // Conversation Header
    Surface(
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 2.dp,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (showBackButton) {
          IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("chat_detail_back"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
              contentDescription = "Back to chats",
            )
          }
        } else {
          Spacer(modifier = Modifier.width(8.dp))
        }

        val initials = thread.participantName
          .split(" ")
          .filter { it.isNotBlank() }
          .take(2)
          .joinToString("") { it.first().uppercaseChar().toString() }

        CampusAvatar(
          initials = initials,
          role = thread.participantRole,
          size = 42.dp,
          isOnline = thread.isOnline,
        )

        Spacer(modifier = Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
              text = thread.participantName,
              style = MaterialTheme.typography.titleMedium,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f, fill = false),
            )
            Spacer(modifier = Modifier.width(6.dp))
            RoleBadge(role = thread.participantRole)
          }
          Text(
            text = when {
              thread.isTyping -> "typing..."
              thread.isOnline -> "Online • ${thread.participantDepartment}"
              else -> thread.participantDepartment
            },
            style = MaterialTheme.typography.bodySmall,
            fontWeight = if (thread.isTyping) FontWeight.SemiBold else FontWeight.Normal,
            color = when {
              thread.isTyping || thread.isOnline -> CampusTeal600
              else -> MaterialTheme.colorScheme.onSurfaceVariant
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        IconButton(
          onClick = { onStartCall(CallMode.AUDIO) },
          modifier = Modifier.testTag("chat_audio_call_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Call,
            contentDescription = "Start voice call",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        IconButton(
          onClick = { onStartCall(CallMode.VIDEO) },
          modifier = Modifier.testTag("chat_video_call_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Videocam,
            contentDescription = "Start video call",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        IconButton(
          onClick = onToggleArchive,
          modifier = Modifier.testTag("chat_archive_button"),
        ) {
          Icon(
            imageVector = if (thread.isArchived) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
            contentDescription = if (thread.isArchived) "Unarchive" else "Archive",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }

    // Message Thread
    LazyColumn(
      state = listState,
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth(),
      contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      items(messages, key = { it.id }) { msg ->
        ChatBubbleItem(
          message = msg,
          isDark = isDark,
        )
      }

      if (thread.isTyping) {
        item(key = "typing_indicator") {
          TypingIndicatorBubble(
            participantFirstName = thread.participantName.substringBefore(" "),
            isDark = isDark,
          )
        }
      }
    }

    // Attachment preview chip if selected
    pendingAttachment?.let { (fileName, type) ->
      Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 14.dp, vertical = 4.dp),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = when (type) {
              AttachmentType.IMAGE -> Icons.Rounded.Image
              AttachmentType.PDF -> Icons.Rounded.PictureAsPdf
              AttachmentType.VOICE_NOTE -> Icons.Rounded.GraphicEq
            },
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = fileName,
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = if (type == AttachmentType.IMAGE) "Image ready to upload via AWS S3" else "Document ready to upload via AWS S3",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.78f),
            )
          }
          IconButton(
            onClick = {
              pendingAttachment = null
              pendingAttachmentUri = null
            },
            modifier = Modifier.size(48.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Close,
              contentDescription = "Remove attachment",
              tint = MaterialTheme.colorScheme.onSecondaryContainer,
            )
          }
        }
      }
    }

    // Composer Bar (Voice Note Recording vs Text + Attachment)
    Surface(
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 3.dp,
      modifier = Modifier.fillMaxWidth(),
    ) {
      AnimatedContent(
        targetState = isRecordingVoiceNote,
        label = "composer_mode_transition",
      ) { recording ->
        if (recording) {
          VoiceRecordingBar(
            elapsedSec = recordingSeconds,
            onCancel = { isRecordingVoiceNote = false },
            onSend = {
              val duration = recordingSeconds.coerceAtLeast(1)
              isRecordingVoiceNote = false
              onSendMessage("", "Voice note", AttachmentType.VOICE_NOTE, duration, null)
            },
          )
        } else {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            IconButton(
              onClick = { showAttachmentSheet = true },
              modifier = Modifier.testTag("chat_attach_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.AttachFile,
                contentDescription = "Attach PDF, document, or image",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }

            OutlinedTextField(
              value = draftText,
              onValueChange = { draftText = it },
              placeholder = { Text("Message ${thread.participantName.substringBefore(" ")}...") },
              maxLines = 4,
              shape = RoundedCornerShape(24.dp),
              modifier = Modifier
                .weight(1f)
                .testTag("chat_message_input"),
            )

            Spacer(modifier = Modifier.width(8.dp))

            val hasContentToSend = draftText.isNotBlank() || pendingAttachment != null
            Surface(
              color = MaterialTheme.colorScheme.primary,
              shape = CircleShape,
              modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .clickable {
                  if (hasContentToSend) {
                    onSendMessage(
                      draftText,
                      pendingAttachment?.first,
                      pendingAttachment?.second,
                      null,
                      pendingAttachmentUri,
                    )
                    draftText = ""
                    pendingAttachment = null
                    pendingAttachmentUri = null
                  } else {
                    isRecordingVoiceNote = true
                  }
                }
                .testTag(if (hasContentToSend) "chat_send_button" else "chat_voice_record_button"),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = if (hasContentToSend) {
                    Icons.AutoMirrored.Rounded.Send
                  } else {
                    Icons.Rounded.Mic
                  },
                  contentDescription = if (hasContentToSend) "Send message" else "Record voice note",
                  tint = MaterialTheme.colorScheme.onPrimary,
                  modifier = Modifier.size(20.dp),
                )
              }
            }
          }
        }
      }
    }
  }

  if (showAttachmentSheet) {
    ModalBottomSheet(
      onDismissRequest = { showAttachmentSheet = false },
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text(
          text = "Share Campus Media & Files",
          style = MaterialTheme.typography.titleMedium,
        )
        Text(
          text = "Files are encrypted and staged for AWS S3 pre-signed upload.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          AttachmentPickerOptionCard(
            icon = Icons.Rounded.Image,
            title = "Photo / Image",
            subtitle = "Zero-permission Photo Picker",
            accentColor = CampusTeal600,
            testTag = "attach_pick_image",
            onClick = {
              photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
              )
            },
            modifier = Modifier.weight(1f),
          )
          AttachmentPickerOptionCard(
            icon = Icons.Rounded.PictureAsPdf,
            title = "PDF / Document",
            subtitle = "Notes, syllabus & reports",
            accentColor = MitsIndigo600,
            testTag = "attach_pick_pdf",
            onClick = {
              documentPickerLauncher.launch(
                arrayOf(
                  "application/pdf",
                  "application/msword",
                  "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                  "*/*",
                )
              )
            },
            modifier = Modifier.weight(1f),
          )
        }

        Text(
          text = "Quick Sample Attachments",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          TextButton(
            onClick = {
              pendingAttachment = "MITS_Synopsis_Draft.pdf" to AttachmentType.PDF
              pendingAttachmentUri = null
              showAttachmentSheet = false
            },
            modifier = Modifier.testTag("attach_sample_pdf"),
          ) {
            Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Sample PDF")
          }
          TextButton(
            onClick = {
              pendingAttachment = "Campus_Whiteboard_Snap.jpg" to AttachmentType.IMAGE
              pendingAttachmentUri = null
              showAttachmentSheet = false
            },
            modifier = Modifier.testTag("attach_sample_image"),
          ) {
            Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Sample Image")
          }
        }
        Spacer(modifier = Modifier.height(18.dp))
      }
    }
  }
}

@Composable
private fun AttachmentPickerOptionCard(
  icon: ImageVector,
  title: String,
  subtitle: String,
  accentColor: Color,
  testTag: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
    shape = RoundedCornerShape(18.dp),
    modifier = modifier
      .clip(RoundedCornerShape(18.dp))
      .clickable(onClick = onClick)
      .testTag(testTag),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Box(
        modifier = Modifier
          .size(44.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(accentColor.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = title,
          tint = accentColor,
        )
      }
      Text(text = title, style = MaterialTheme.typography.titleSmall)
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun VoiceRecordingBar(
  elapsedSec: Int,
  onCancel: () -> Unit,
  onSend: () -> Unit,
) {
  val transition = rememberInfiniteTransition(label = "voice_rec_pulse")
  val pulseAlpha by transition.animateFloat(
    initialValue = 0.35f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(550),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "voice_rec_dot",
  )

  val mins = elapsedSec / 60
  val secs = elapsedSec % 60
  val formattedTime = "$mins:${secs.toString().padStart(2, '0')}"

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 10.dp, vertical = 8.dp)
      .testTag("voice_recording_bar"),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    IconButton(
      onClick = onCancel,
      modifier = Modifier.testTag("voice_cancel_button"),
    ) {
      Icon(
        imageVector = Icons.Rounded.Delete,
        contentDescription = "Cancel voice note",
        tint = AlertCrimson,
      )
    }

    Surface(
      color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
      shape = RoundedCornerShape(24.dp),
      modifier = Modifier.weight(1f),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier = Modifier
            .size(10.dp)
            .clip(CircleShape)
            .background(AlertCrimson.copy(alpha = pulseAlpha)),
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
          text = "Recording voice note",
          style = MaterialTheme.typography.bodyMedium,
          modifier = Modifier.weight(1f),
        )
        Text(
          text = formattedTime,
          style = MaterialTheme.typography.labelLarge,
          color = AlertCrimson,
        )
      }
    }

    Spacer(modifier = Modifier.width(8.dp))

    Surface(
      color = CampusTeal600,
      shape = CircleShape,
      modifier = Modifier
        .size(48.dp)
        .clip(CircleShape)
        .clickable(onClick = onSend)
        .testTag("voice_send_button"),
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.Send,
          contentDescription = "Send voice note",
          tint = Color.White,
          modifier = Modifier.size(20.dp),
        )
      }
    }
  }
}

@Composable
private fun TypingIndicatorBubble(
  participantFirstName: String,
  isDark: Boolean,
) {
  val transition = rememberInfiniteTransition(label = "typing_dots")
  val dotOffsets = listOf(0, 150, 300).map { delayMs ->
    transition.animateFloat(
      initialValue = 0f,
      targetValue = -5f,
      animationSpec = infiniteRepeatable(
        animation = tween(durationMillis = 420, delayMillis = delayMs),
        repeatMode = RepeatMode.Reverse,
      ),
      label = "typing_dot_$delayMs",
    )
  }

  val bubbleBg = if (isDark) ChatBubbleIncomingDark else ChatBubbleIncomingLight
  Surface(
    color = bubbleBg,
    shape = RoundedCornerShape(18.dp, 18.dp, 18.dp, 4.dp),
    tonalElevation = 1.dp,
    modifier = Modifier.testTag("chat_typing_indicator"),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      dotOffsets.forEach { offsetState ->
        Box(
          modifier = Modifier
            .offset(y = offsetState.value.dp)
            .size(7.dp)
            .clip(CircleShape)
            .background(CampusTeal500),
        )
      }
      Spacer(modifier = Modifier.width(4.dp))
      Text(
        text = "$participantFirstName typing",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun ChatBubbleItem(
  message: ChatMessage,
  isDark: Boolean,
) {
  val bubbleBg = when {
    message.isFromMe && isDark -> ChatBubbleOutgoingDark
    message.isFromMe -> ChatBubbleOutgoingLight
    isDark -> ChatBubbleIncomingDark
    else -> ChatBubbleIncomingLight
  }
  val textColor = if (message.isFromMe) {
    Color.White
  } else {
    MaterialTheme.colorScheme.onSurface
  }
  val secondaryTextColor = if (message.isFromMe) {
    Color.White.copy(alpha = 0.78f)
  } else {
    MaterialTheme.colorScheme.onSurfaceVariant
  }
  val cardOverlayColor = if (message.isFromMe) {
    Color.White.copy(alpha = 0.14f)
  } else {
    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
  }
  val bubbleShape = if (message.isFromMe) {
    RoundedCornerShape(18.dp, 18.dp, 4.dp, 18.dp)
  } else {
    RoundedCornerShape(18.dp, 18.dp, 18.dp, 4.dp)
  }

  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = if (message.isFromMe) Arrangement.End else Arrangement.Start,
  ) {
    Surface(
      color = bubbleBg,
      shape = bubbleShape,
      tonalElevation = if (message.isFromMe) 0.dp else 1.dp,
      modifier = Modifier.widthIn(max = 315.dp),
    ) {
      Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
        when (message.attachmentType) {
          AttachmentType.IMAGE -> {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = cardOverlayColor,
              modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 6.dp),
            ) {
              Column {
                Box(
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(126.dp)
                    .background(
                      Brush.linearGradient(
                        listOf(MitsNavy800, MitsIndigo600, CampusTeal600),
                      )
                    ),
                  contentAlignment = Alignment.Center,
                ) {
                  Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                      imageVector = Icons.Rounded.Image,
                      contentDescription = "Shared photo",
                      tint = Color.White,
                      modifier = Modifier.size(34.dp),
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                      text = message.attachmentLabel ?: "Campus_Photo.jpg",
                      style = MaterialTheme.typography.labelMedium,
                      color = Color.White.copy(alpha = 0.92f),
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                      modifier = Modifier.padding(horizontal = 12.dp),
                    )
                  }
                }
              }
            }
          }
          AttachmentType.PDF -> {
            DocumentAttachmentCard(
              label = message.attachmentLabel ?: "Document.pdf",
              bgColor = cardOverlayColor,
              textColor = textColor,
              secondaryColor = secondaryTextColor,
            )
          }
          AttachmentType.VOICE_NOTE -> {
            VoiceNotePlayerRow(
              durationSec = message.voiceDurationSec ?: 12,
              isFromMe = message.isFromMe,
              textColor = textColor,
              secondaryColor = secondaryTextColor,
            )
          }
          null -> {
            message.attachmentLabel?.let { attachment ->
              DocumentAttachmentCard(
                label = attachment,
                bgColor = cardOverlayColor,
                textColor = textColor,
                secondaryColor = secondaryTextColor,
              )
            }
          }
        }

        if (message.attachmentType != AttachmentType.VOICE_NOTE || !message.body.startsWith("Voice note")) {
          Text(
            text = message.body,
            style = MaterialTheme.typography.bodyMedium,
            color = textColor,
          )
        }

        Spacer(modifier = Modifier.height(4.dp))
        Row(
          modifier = Modifier.align(Alignment.End),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = message.timestampLabel,
            style = MaterialTheme.typography.labelSmall,
            color = secondaryTextColor,
          )
          if (message.isFromMe) {
            Spacer(modifier = Modifier.width(4.dp))
            val (icon, tint) = when (message.status) {
              MessageStatus.SENDING -> Icons.Rounded.Schedule to textColor.copy(alpha = 0.72f)
              MessageStatus.SENT -> Icons.Rounded.Done to textColor.copy(alpha = 0.85f)
              MessageStatus.DELIVERED -> Icons.Rounded.DoneAll to textColor.copy(alpha = 0.85f)
              MessageStatus.READ -> Icons.Rounded.DoneAll to ReadBlueTickColor
            }
            Icon(
              imageVector = icon,
              contentDescription = message.status.name,
              tint = tint,
              modifier = Modifier.size(15.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun DocumentAttachmentCard(
  label: String,
  bgColor: Color,
  textColor: Color,
  secondaryColor: Color,
) {
  Surface(
    color = bgColor,
    shape = RoundedCornerShape(10.dp),
    modifier = Modifier
      .fillMaxWidth()
      .padding(bottom = 6.dp),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = Icons.Rounded.PictureAsPdf,
        contentDescription = null,
        tint = textColor,
        modifier = Modifier.size(20.dp),
      )
      Spacer(modifier = Modifier.width(8.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = label,
          style = MaterialTheme.typography.labelLarge,
          color = textColor,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = "PDF • Encrypted S3 Attachment",
          style = MaterialTheme.typography.labelSmall,
          color = secondaryColor,
        )
      }
    }
  }
}

@Composable
private fun VoiceNotePlayerRow(
  durationSec: Int,
  isFromMe: Boolean,
  textColor: Color,
  secondaryColor: Color,
) {
  var isPlaying by remember { mutableStateOf(false) }
  var playedSec by remember { mutableIntStateOf(0) }

  LaunchedEffect(isPlaying) {
    if (isPlaying) {
      while (playedSec < durationSec) {
        delay(1000)
        playedSec += 1
      }
      isPlaying = false
      playedSec = 0
    }
  }

  val displaySec = if (isPlaying) playedSec else durationSec
  val formatted = "0:${displaySec.toString().padStart(2, '0')}"
  val waveHeights = listOf(10, 18, 12, 22, 16, 24, 14, 20, 11, 17, 13, 19, 10, 15)

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(bottom = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Surface(
      color = if (isFromMe) Color.White.copy(alpha = 0.2f) else CampusTeal600.copy(alpha = 0.16f),
      shape = CircleShape,
      modifier = Modifier
        .size(40.dp)
        .clip(CircleShape)
        .clickable { isPlaying = !isPlaying },
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(
          imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
          contentDescription = if (isPlaying) "Pause voice note" else "Play voice note",
          tint = if (isFromMe) Color.White else CampusTeal600,
        )
      }
    }

    Spacer(modifier = Modifier.width(10.dp))

    Row(
      modifier = Modifier.weight(1f),
      horizontalArrangement = Arrangement.spacedBy(3.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      val progressRatio = if (durationSec > 0) playedSec.toFloat() / durationSec else 0f
      waveHeights.forEachIndexed { index, heightDp ->
        val activeBar = isPlaying && (index.toFloat() / waveHeights.size) <= progressRatio
        Box(
          modifier = Modifier
            .width(3.dp)
            .height(heightDp.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(
              when {
                activeBar -> if (isFromMe) ReadBlueTickColor else CampusTeal600
                else -> textColor.copy(alpha = 0.48f)
              }
            ),
        )
      }
    }

    Spacer(modifier = Modifier.width(8.dp))

    Text(
      text = formatted,
      style = MaterialTheme.typography.labelMedium,
      color = secondaryColor,
    )
  }
}

private fun resolveDisplayName(
  context: android.content.Context,
  uri: Uri,
  fallback: String,
): String {
  return runCatching {
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
      if (cursor.moveToFirst()) {
        val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        if (index >= 0) {
          cursor.getString(index)?.takeIf { it.isNotBlank() }
        } else {
          null
        }
      } else {
        null
      }
    }
  }.getOrNull() ?: uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() } ?: fallback
}
