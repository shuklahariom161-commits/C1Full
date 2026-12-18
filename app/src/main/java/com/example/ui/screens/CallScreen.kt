package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.model.ActiveCallSession
import com.example.core.model.CallMode
import com.example.ui.components.CampusAvatar
import com.example.ui.components.RoleBadge
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.CampusTeal500
import com.example.ui.theme.CampusTeal600
import com.example.ui.theme.MitsIndigo600
import com.example.ui.theme.MitsNavy700
import com.example.ui.theme.MitsNavy800
import com.example.ui.theme.MitsNavy900
import kotlinx.coroutines.delay

@Composable
fun CallScreen(
  session: ActiveCallSession,
  onEndCall: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onEndCall)

  var isMuted by remember { mutableStateOf(false) }
  var isSpeakerOn by remember { mutableStateOf(session.mode == CallMode.VIDEO) }
  var isVideoEnabled by remember(session.mode) { mutableStateOf(session.mode == CallMode.VIDEO) }
  var isFrontCamera by remember { mutableStateOf(true) }
  var callSeconds by remember(session.participantId, session.mode) { mutableIntStateOf(0) }

  LaunchedEffect(session.participantId, session.mode) {
    while (true) {
      delay(1000)
      callSeconds += 1
    }
  }

  val statusLabel = when {
    callSeconds < 2 -> "Connecting WebRTC P2P..."
    else -> {
      val mins = callSeconds / 60
      val secs = callSeconds % 60
      "${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')} • Connected"
    }
  }

  val initials = session.participantName
    .split(" ")
    .filter { it.isNotBlank() }
    .take(2)
    .joinToString("") { it.first().uppercaseChar().toString() }

  val pulseTransition = rememberInfiniteTransition(label = "call_pulse")
  val ringScale by pulseTransition.animateFloat(
    initialValue = 1.0f,
    targetValue = 1.18f,
    animationSpec = infiniteRepeatable(
      animation = tween(1200),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "call_ring_scale",
  )

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(
          colors = listOf(MitsNavy900, MitsNavy800, MitsNavy700),
        )
      )
      .windowInsetsPadding(WindowInsets.statusBars)
      .windowInsetsPadding(WindowInsets.navigationBars)
      .padding(horizontal = 20.dp, vertical = 16.dp)
      .testTag("call_screen_root"),
  ) {
    // Top Encrypted Signaling Header
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .align(Alignment.TopCenter),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Surface(
        color = Color.White.copy(alpha = 0.12f),
        shape = RoundedCornerShape(20.dp),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Rounded.Lock,
            contentDescription = null,
            tint = CampusTeal500,
            modifier = Modifier.size(14.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "WebRTC Encrypted • Socket.IO Signaling",
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.9f),
          )
        }
      }

      if (isVideoEnabled) {
        IconButton(
          onClick = { isFrontCamera = !isFrontCamera },
          modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.14f))
            .testTag("call_switch_camera_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Cameraswitch,
            contentDescription = "Switch camera",
            tint = Color.White,
          )
        }
      }
    }

    // Floating Self-View PiP when Video is active
    if (isVideoEnabled) {
      Surface(
        color = MitsIndigo600.copy(alpha = 0.45f),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
          .align(Alignment.TopEnd)
          .padding(top = 60.dp)
          .width(104.dp)
          .height(142.dp)
          .border(1.5.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
          .testTag("call_local_pip"),
      ) {
        Box(
          modifier = Modifier.fillMaxSize(),
          contentAlignment = Alignment.Center,
        ) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Box(
              modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.18f)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.Person,
                contentDescription = "Your local video preview",
                tint = Color.White,
              )
            }
            Text(
              text = if (isFrontCamera) "You • Front" else "You • Rear",
              style = MaterialTheme.typography.labelSmall,
              color = Color.White,
            )
          }
        }
      }
    }

    // Center Participant Stage
    Column(
      modifier = Modifier
        .align(Alignment.Center)
        .fillMaxWidth()
        .padding(bottom = 48.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Box(contentAlignment = Alignment.Center) {
        Box(
          modifier = Modifier
            .size(134.dp)
            .scale(ringScale)
            .clip(CircleShape)
            .background(CampusTeal500.copy(alpha = 0.14f)),
        )
        CampusAvatar(
          initials = initials,
          role = session.participantRole,
          size = 104.dp,
          isOnline = true,
          isVerified = true,
        )
      }

      Spacer(modifier = Modifier.height(20.dp))

      Text(
        text = session.participantName,
        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
        color = Color.White,
        textAlign = TextAlign.Center,
      )

      Spacer(modifier = Modifier.height(8.dp))

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        RoleBadge(role = session.participantRole)
        Text(
          text = session.participantDepartment,
          style = MaterialTheme.typography.bodyMedium,
          color = Color.White.copy(alpha = 0.8f),
        )
      }

      Spacer(modifier = Modifier.height(14.dp))

      Surface(
        color = if (callSeconds < 2) Color.White.copy(alpha = 0.12f) else CampusTeal600.copy(alpha = 0.25f),
        shape = RoundedCornerShape(16.dp),
      ) {
        Text(
          text = statusLabel,
          style = MaterialTheme.typography.labelLarge,
          color = if (callSeconds < 2) Color.White else Color(0xFF5EEAD4),
          modifier = Modifier
            .padding(horizontal = 14.dp, vertical = 7.dp)
            .testTag("call_status_label"),
        )
      }

      if (isVideoEnabled) {
        Spacer(modifier = Modifier.height(10.dp))
        Text(
          text = "Video stream ready for WebRTC peer track",
          style = MaterialTheme.typography.bodySmall,
          color = Color.White.copy(alpha = 0.68f),
        )
      }
    }

    // Bottom Call Action Bar
    Surface(
      color = Color.White.copy(alpha = 0.12f),
      shape = RoundedCornerShape(28.dp),
      modifier = Modifier
        .fillMaxWidth()
        .align(Alignment.BottomCenter),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 14.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        CallControlButton(
          icon = if (isMuted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
          label = if (isMuted) "Unmute" else "Mute",
          isActive = isMuted,
          testTag = "call_mute_button",
          onClick = { isMuted = !isMuted },
        )
        CallControlButton(
          icon = if (isVideoEnabled) Icons.Rounded.Videocam else Icons.Rounded.VideocamOff,
          label = if (isVideoEnabled) "Video On" else "Video Off",
          isActive = isVideoEnabled,
          testTag = "call_video_toggle_button",
          onClick = { isVideoEnabled = !isVideoEnabled },
        )
        CallControlButton(
          icon = Icons.AutoMirrored.Rounded.VolumeUp,
          label = "Speaker",
          isActive = isSpeakerOn,
          testTag = "call_speaker_button",
          onClick = { isSpeakerOn = !isSpeakerOn },
        )

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Surface(
            color = AlertCrimson,
            shape = CircleShape,
            modifier = Modifier
              .size(56.dp)
              .clip(CircleShape)
              .clickable(onClick = onEndCall)
              .testTag("call_end_button"),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Rounded.CallEnd,
                contentDescription = "End call",
                tint = Color.White,
                modifier = Modifier.size(26.dp),
              )
            }
          }
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = "End",
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.9f),
          )
        }
      }
    }
  }
}

@Composable
private fun CallControlButton(
  icon: ImageVector,
  label: String,
  isActive: Boolean,
  testTag: String,
  onClick: () -> Unit,
) {
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Surface(
      color = if (isActive) Color.White else Color.White.copy(alpha = 0.16f),
      shape = CircleShape,
      modifier = Modifier
        .size(52.dp)
        .clip(CircleShape)
        .clickable(onClick = onClick)
        .testTag(testTag),
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(
          imageVector = icon,
          contentDescription = label,
          tint = if (isActive) MitsNavy900 else Color.White,
          modifier = Modifier.size(24.dp),
        )
      }
    }
    Spacer(modifier = Modifier.height(6.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = Color.White.copy(alpha = 0.88f),
    )
  }
}
