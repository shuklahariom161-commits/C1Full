package com.example.ui.components

import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.core.model.UserRole
import com.example.ui.theme.CampusTeal600
import com.example.ui.theme.MitsIndigo600
import com.example.ui.theme.MitsNavy800
import com.example.ui.theme.SandstoneAmber600
import com.example.ui.theme.StatusOnlineGreen

@Composable
fun CampusAvatar(
  initials: String,
  role: UserRole,
  modifier: Modifier = Modifier,
  size: Dp = 48.dp,
  isOnline: Boolean = false,
  isVerified: Boolean = false,
) {
  val bgColor = when (role) {
    UserRole.STUDENT -> MitsIndigo600
    UserRole.FACULTY -> CampusTeal600
    UserRole.ALUMNI -> SandstoneAmber600
    UserRole.ADMIN -> MitsNavy800
  }

  Box(modifier = modifier.size(size)) {
    Box(
      modifier = Modifier
        .size(size)
        .clip(CircleShape)
        .background(bgColor.copy(alpha = 0.14f))
        .border(1.5.dp, bgColor.copy(alpha = 0.45f), CircleShape),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = initials,
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
        color = bgColor,
      )
    }
    if (isOnline) {
      Box(
        modifier = Modifier
          .size((size * 0.28f).coerceAtLeast(11.dp))
          .align(Alignment.BottomEnd)
          .clip(CircleShape)
          .background(MaterialTheme.colorScheme.surface)
          .padding(2.dp)
          .clip(CircleShape)
          .background(StatusOnlineGreen),
      )
    } else if (isVerified) {
      Icon(
        imageVector = Icons.Rounded.Verified,
        contentDescription = "Verified member",
        tint = CampusTeal600,
        modifier = Modifier
          .size(16.dp)
          .align(Alignment.BottomEnd)
          .clip(CircleShape)
          .background(MaterialTheme.colorScheme.surface),
      )
    }
  }
}

@Composable
fun RoleBadge(
  role: UserRole,
  modifier: Modifier = Modifier,
) {
  val (container, content) = when (role) {
    UserRole.STUDENT -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
    UserRole.FACULTY -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
    UserRole.ALUMNI -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
    UserRole.ADMIN -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
  }

  Surface(
    modifier = modifier,
    color = container,
    shape = RoundedCornerShape(6.dp),
  ) {
    Text(
      text = role.badgeLabel,
      style = MaterialTheme.typography.labelSmall,
      color = content,
      modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
    )
  }
}

@Composable
fun SearchHeaderField(
  query: String,
  onQueryChange: (String) -> Unit,
  placeholder: String,
  testTag: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier
      .fillMaxWidth()
      .height(48.dp),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
    shape = RoundedCornerShape(24.dp),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = Icons.Rounded.Search,
        contentDescription = "Search",
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(20.dp),
      )
      Spacer(modifier = Modifier.width(10.dp))
      Box(modifier = Modifier.weight(1f)) {
        if (query.isEmpty()) {
          Text(
            text = placeholder,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        BasicTextField(
          value = query,
          onValueChange = onQueryChange,
          singleLine = true,
          textStyle = MaterialTheme.typography.bodyMedium.copy(
            color = MaterialTheme.colorScheme.onSurface,
          ),
          cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
          modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
        )
      }
      if (query.isNotEmpty()) {
        IconButton(
          onClick = { onQueryChange("") },
          modifier = Modifier.size(32.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = "Clear search",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
          )
        }
      }
    }
  }
}

@Composable
fun PreviewModeBanner(
  onOpenAdminPreview: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.fillMaxWidth(),
    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
    shape = RoundedCornerShape(14.dp),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "UI Preview Mode • AWS Backend Unbound",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onTertiaryContainer,
        )
        Text(
          text = "Production auth & admin RBAC enforce server Cognito tokens.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f),
        )
      }
      if (onOpenAdminPreview != null) {
        TextButton(
          onClick = onOpenAdminPreview,
          modifier = Modifier.testTag("banner_admin_preview_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.AdminPanelSettings,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text("Admin UI")
        }
      }
    }
  }
}

@Composable
fun EmptySectionCard(
  icon: ImageVector,
  title: String,
  subtitle: String,
  modifier: Modifier = Modifier,
  actionLabel: String? = null,
  onAction: (() -> Unit)? = null,
) {
  Surface(
    modifier = modifier
      .fillMaxWidth()
      .padding(vertical = 12.dp),
    color = MaterialTheme.colorScheme.surface,
    shape = RoundedCornerShape(20.dp),
    tonalElevation = 1.dp,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(28.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Box(
        modifier = Modifier
          .size(56.dp)
          .clip(CircleShape)
          .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(28.dp),
        )
      }
      Spacer(modifier = Modifier.height(14.dp))
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        textAlign = TextAlign.Center,
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
      if (!actionLabel.isNullOrBlank() && onAction != null) {
        Spacer(modifier = Modifier.height(14.dp))
        TextButton(onClick = onAction) {
          Text(actionLabel)
        }
      }
    }
  }
}

@Composable
fun SectionLoadingSkeleton(
  itemCount: Int = 4,
  modifier: Modifier = Modifier,
) {
  val transition = androidx.compose.animation.core.rememberInfiniteTransition(label = "skeleton_pulse")
  val pulseAlpha = transition.animateFloat(
    initialValue = 0.35f,
    targetValue = 0.78f,
    animationSpec = androidx.compose.animation.core.infiniteRepeatable(
      animation = androidx.compose.animation.core.tween(durationMillis = 850),
      repeatMode = androidx.compose.animation.core.RepeatMode.Reverse,
    ),
    label = "skeleton_alpha",
  )

  val blockColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = pulseAlpha.value)

  Column(
    modifier = modifier
      .fillMaxWidth()
      .testTag("section_loading_skeleton"),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    repeat(itemCount) {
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
          Box(
            modifier = Modifier
              .size(48.dp)
              .clip(CircleShape)
              .background(blockColor),
          )
          Spacer(modifier = Modifier.width(12.dp))
          Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Box(
              modifier = Modifier
                .fillMaxWidth(0.55f)
                .height(14.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(blockColor),
            )
            Box(
              modifier = Modifier
                .fillMaxWidth(0.88f)
                .height(11.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(blockColor),
            )
          }
        }
      }
    }
  }
}

