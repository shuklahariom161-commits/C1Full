package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.ManageAccounts
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.model.PrivacySettings
import com.example.core.model.ThemeMode
import com.example.core.model.UserProfile
import com.example.core.model.UserRole
import com.example.ui.components.CampusAvatar
import com.example.ui.components.RoleBadge
import com.example.ui.state.CampusOneUiState
import com.example.ui.theme.CampusTeal600
import com.example.ui.theme.MitsIndigo600
import com.example.ui.theme.MitsNavy800
import com.example.ui.theme.SandstoneAmber600

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun YouScreen(
  state: CampusOneUiState,
  onThemeModeChange: (ThemeMode) -> Unit,
  onUpdateProfile: (String, String, String, String) -> Unit,
  onUpdatePrivacy: (PrivacySettings) -> Unit,
  onToggleMentorship: (Boolean) -> Unit,
  onSwitchPreviewRole: (UserRole) -> Unit,
  onOpenPreviewOnboarding: () -> Unit,
  onOpenAdminDashboard: () -> Unit,
  onSignOut: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val profile = state.currentUser ?: return
  var showEditDialog by remember { mutableStateOf(false) }
  var showAccountDialog by remember { mutableStateOf(false) }
  var showPrivacyDialog by remember { mutableStateOf(false) }
  var showHelpDialog by remember { mutableStateOf(false) }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Text(
        text = "You",
        style = MaterialTheme.typography.headlineMedium,
      )
    }

    // Role-Aware Profile Card
    item {
      RoleAwareProfileCard(
        profile = profile,
        onEditProfile = { showEditDialog = true },
        onToggleMentorship = onToggleMentorship,
      )
    }

    // Preview-only Role Layout Switcher (never active in production Cognito sessions)
    if (state.session?.isPreviewMode == true) {
      item {
        Surface(
          color = MaterialTheme.colorScheme.surface,
          shape = RoundedCornerShape(20.dp),
          tonalElevation = 1.dp,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = "Preview Role-Aware Layouts",
              style = MaterialTheme.typography.titleSmall,
            )
            Text(
              text = "Inspect how Campus One adapts credentials and profile metadata per institutional role.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              listOf(UserRole.STUDENT, UserRole.FACULTY, UserRole.ALUMNI).forEach { role ->
                FilterChip(
                  selected = profile.role == role,
                  onClick = { onSwitchPreviewRole(role) },
                  label = { Text(role.displayName) },
                  modifier = Modifier.testTag("switch_preview_role_${role.name.lowercase()}"),
                )
              }
            }
            TextButton(
              onClick = onOpenPreviewOnboarding,
              modifier = Modifier.testTag("preview_first_time_setup_button"),
            ) {
              Text("Preview First-Time Profile Setup Screen")
            }
          }
        }
      }
    }

    // Subtle Admin Controls Entry (allowlist-verified on backend in production; previewable in Preview Mode)
    if (state.canAccessAdminDashboard) {
      item {
        Surface(
          color = MaterialTheme.colorScheme.surface,
          shape = RoundedCornerShape(18.dp),
          tonalElevation = 1.dp,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onOpenAdminDashboard)
            .testTag("open_admin_dashboard_card"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(
              modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.secondaryContainer),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.AdminPanelSettings,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(20.dp),
              )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Admin Controls",
                style = MaterialTheme.typography.titleSmall,
              )
              Text(
                text = "Manage campus announcements and user verification",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
              contentDescription = "Open Admin Controls",
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }

    // Theme Mode Selector
    item {
      Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Rounded.DarkMode,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "Appearance",
              style = MaterialTheme.typography.titleSmall,
            )
          }
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            ThemeMode.entries.forEach { mode ->
              FilterChip(
                selected = state.themeMode == mode,
                onClick = { onThemeModeChange(mode) },
                label = { Text(mode.label) },
                modifier = Modifier.testTag("theme_mode_${mode.name.lowercase()}"),
              )
            }
          }
        }
      }
    }

    // Settings List
    item {
      Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column {
          SettingsRowItem(
            icon = Icons.Rounded.Edit,
            title = "Edit Profile",
            subtitle = "Update bio, department & academic details",
            testTag = "you_edit_profile_row",
            onClick = { showEditDialog = true },
          )
          HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
          SettingsRowItem(
            icon = Icons.Rounded.ManageAccounts,
            title = "Account Settings",
            subtitle = "AWS Cognito session, email domain & Socket.IO status",
            testTag = "you_account_settings_row",
            onClick = { showAccountDialog = true },
          )
          HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
          SettingsRowItem(
            icon = Icons.Rounded.Lock,
            title = "Privacy Settings",
            subtitle = "Last seen, profile photo, alumni DMs & read receipts",
            testTag = "you_privacy_settings_row",
            onClick = { showPrivacyDialog = true },
          )
          HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
          SettingsRowItem(
            icon = Icons.AutoMirrored.Rounded.HelpOutline,
            title = "Help & Support",
            subtitle = "MITS Gwalior IT Cell, verification & policies",
            testTag = "you_help_support_row",
            onClick = { showHelpDialog = true },
          )
        }
      }
    }

    item {
      OutlinedButton(
        onClick = onSignOut,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .fillMaxWidth()
          .height(50.dp)
          .testTag("you_sign_out_button"),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.Logout,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.error,
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = "Sign Out",
          color = MaterialTheme.colorScheme.error,
        )
      }
    }
  }

  if (showEditDialog) {
    EditProfileDialog(
      profile = profile,
      onDismiss = { showEditDialog = false },
      onSave = { name, dept, academic, bio ->
        showEditDialog = false
        onUpdateProfile(name, dept, academic, bio)
      },
    )
  }

  if (showAccountDialog) {
    AccountSettingsDialog(
      state = state,
      profile = profile,
      onDismiss = { showAccountDialog = false },
    )
  }

  if (showPrivacyDialog) {
    PrivacySettingsDialog(
      initial = profile.privacySettings,
      onDismiss = { showPrivacyDialog = false },
      onSave = { updated ->
        showPrivacyDialog = false
        onUpdatePrivacy(updated)
      },
    )
  }

  if (showHelpDialog) {
    AlertDialog(
      onDismissRequest = { showHelpDialog = false },
      title = { Text("Help & Support — MITS Gwalior") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "Domain Rules:\n• Students: @mitsgwl.ac.in\n• Faculty: @mitsgwalior.in\n• Alumni: @mitsgwl.in\n• Admins: Server-verified RBAC allowlist only",
            style = MaterialTheme.typography.bodyMedium,
          )
          Text(
            text = "For institutional email recovery or account verification issues, contact the MITS Central Computing & IT Cell.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      },
      confirmButton = {
        TextButton(onClick = { showHelpDialog = false }) { Text("Close") }
      },
    )
  }
}

@Composable
private fun RoleAwareProfileCard(
  profile: UserProfile,
  onEditProfile: () -> Unit,
  onToggleMentorship: (Boolean) -> Unit,
) {
  val gradientColors = when (profile.role) {
    UserRole.STUDENT -> listOf(MitsNavy800, MitsIndigo600)
    UserRole.FACULTY -> listOf(MitsNavy800, CampusTeal600)
    UserRole.ALUMNI -> listOf(MitsNavy800, SandstoneAmber600)
    UserRole.ADMIN -> listOf(Color(0xFF1F1638), MitsNavy800)
  }

  val verificationBadgeLabel = when (profile.role) {
    UserRole.STUDENT -> "ID Verified"
    UserRole.FACULTY -> "Verified Faculty"
    UserRole.ALUMNI -> "Verified Alumni"
    UserRole.ADMIN -> "RBAC Allowlist"
  }

  Surface(
    shape = RoundedCornerShape(24.dp),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("role_aware_profile_card"),
  ) {
    Column(
      modifier = Modifier
        .background(Brush.linearGradient(gradientColors))
        .padding(20.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        CampusAvatar(
          initials = profile.initials,
          role = profile.role,
          size = 62.dp,
          isOnline = profile.isOnline,
          isVerified = profile.isVerified,
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = profile.fullName,
            style = MaterialTheme.typography.titleLarge,
            color = Color.White,
          )
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = profile.email,
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.85f),
          )
          Spacer(modifier = Modifier.height(8.dp))
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            RoleBadge(role = profile.role)
            if (profile.isVerified) {
              Surface(
                color = Color(0xFF5EEAD4).copy(alpha = 0.2f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.testTag("profile_verification_badge"),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Verified,
                    contentDescription = verificationBadgeLabel,
                    tint = Color(0xFF5EEAD4),
                    modifier = Modifier.size(13.dp),
                  )
                  Spacer(modifier = Modifier.width(4.dp))
                  Text(
                    text = verificationBadgeLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = Color(0xFFCCFBF1),
                  )
                }
              }
            }
          }
        }
      }

      // Role-specific credential layout
      Surface(
        color = Color.White.copy(alpha = 0.14f),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          when (profile.role) {
            UserRole.STUDENT -> {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                ProfileMetaTile(
                  icon = Icons.Rounded.Badge,
                  label = "Enrollment No.",
                  value = profile.institutionalId,
                  modifier = Modifier.weight(1f),
                )
                ProfileMetaTile(
                  icon = Icons.Rounded.School,
                  label = "Batch",
                  value = profile.batch.ifBlank { "2023–2027" },
                  modifier = Modifier.weight(1f),
                )
              }
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                ProfileMetaTile(
                  icon = Icons.Rounded.School,
                  label = "Branch",
                  value = profile.department,
                  modifier = Modifier.weight(1f),
                )
                ProfileMetaTile(
                  icon = Icons.Rounded.Schedule,
                  label = "Semester",
                  value = profile.semester.ifBlank { "6th Semester" },
                  modifier = Modifier.weight(1f),
                )
              }
            }
            UserRole.FACULTY -> {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                ProfileMetaTile(
                  icon = Icons.Rounded.School,
                  label = "Department",
                  value = profile.department,
                  modifier = Modifier.weight(1f),
                )
                ProfileMetaTile(
                  icon = Icons.Rounded.Badge,
                  label = "Designation",
                  value = profile.designation.ifBlank { profile.academicLabel },
                  modifier = Modifier.weight(1f),
                )
              }
              ProfileMetaTile(
                icon = Icons.Rounded.Schedule,
                label = "Office Hours",
                value = profile.officeHours.ifBlank { "Mon–Fri • 2:30 PM – 4:30 PM" },
                modifier = Modifier.fillMaxWidth(),
              )
            }
            UserRole.ALUMNI -> {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                ProfileMetaTile(
                  icon = Icons.Rounded.School,
                  label = "Graduation Year",
                  value = profile.graduationYear.ifBlank { "Class of 2021" },
                  modifier = Modifier.weight(1f),
                )
                ProfileMetaTile(
                  icon = Icons.Rounded.Badge,
                  label = "Branch",
                  value = profile.department,
                  modifier = Modifier.weight(1f),
                )
              }
              ProfileMetaTile(
                icon = Icons.Rounded.WorkOutline,
                label = "Current Company & Role",
                value = profile.currentCompanyRole.ifBlank { profile.academicLabel },
                modifier = Modifier.fillMaxWidth(),
              )
              Surface(
                color = Color.White.copy(alpha = 0.12f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(
                    imageVector = Icons.Rounded.VolunteerActivism,
                    contentDescription = null,
                    tint = Color(0xFF5EEAD4),
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = "Alumni Mentorship",
                      style = MaterialTheme.typography.labelLarge,
                      color = Color.White,
                    )
                    Text(
                      text = if (profile.isOpenToMentorship) {
                        "Open to MITS student referrals & guidance"
                      } else {
                        "Mentorship requests paused"
                      },
                      style = MaterialTheme.typography.bodySmall,
                      color = Color.White.copy(alpha = 0.78f),
                    )
                  }
                  Switch(
                    checked = profile.isOpenToMentorship,
                    onCheckedChange = onToggleMentorship,
                    colors = SwitchDefaults.colors(
                      checkedThumbColor = MitsNavy800,
                      checkedTrackColor = Color(0xFF5EEAD4),
                    ),
                    modifier = Modifier.testTag("alumni_mentorship_toggle"),
                  )
                }
              }
            }
            UserRole.ADMIN -> {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                ProfileMetaTile(
                  icon = Icons.Rounded.AdminPanelSettings,
                  label = "RBAC Scope",
                  value = profile.institutionalId,
                  modifier = Modifier.weight(1f),
                )
                ProfileMetaTile(
                  icon = Icons.Rounded.Badge,
                  label = "Designation",
                  value = profile.designation.ifBlank { profile.academicLabel },
                  modifier = Modifier.weight(1f),
                )
              }
            }
          }

          if (profile.bio.isNotBlank()) {
            Text(
              text = profile.bio,
              style = MaterialTheme.typography.bodySmall,
              color = Color.White.copy(alpha = 0.85f),
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
      ) {
        TextButton(onClick = onEditProfile) {
          Icon(
            imageVector = Icons.Rounded.Edit,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text("Edit Profile", color = Color.White)
        }
      }
    }
  }
}

@Composable
private fun ProfileMetaTile(
  icon: ImageVector,
  label: String,
  value: String,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier,
    verticalArrangement = Arrangement.spacedBy(2.dp),
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = Color.White.copy(alpha = 0.76f),
        modifier = Modifier.size(13.dp),
      )
      Spacer(modifier = Modifier.width(4.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = Color.White.copy(alpha = 0.76f),
      )
    }
    Text(
      text = value,
      style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
      color = Color.White,
    )
  }
}

@Composable
private fun SettingsRowItem(
  icon: ImageVector,
  title: String,
  subtitle: String,
  testTag: String,
  onClick: () -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onClick)
      .padding(horizontal = 16.dp, vertical = 14.dp)
      .testTag(testTag),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Box(
      modifier = Modifier
        .size(40.dp)
        .clip(RoundedCornerShape(12.dp))
        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(20.dp),
      )
    }
    Spacer(modifier = Modifier.width(14.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(text = title, style = MaterialTheme.typography.titleSmall)
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Icon(
      imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
      contentDescription = null,
      tint = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@Composable
private fun EditProfileDialog(
  profile: UserProfile,
  onDismiss: () -> Unit,
  onSave: (String, String, String, String) -> Unit,
) {
  var name by remember { mutableStateOf(profile.fullName) }
  var dept by remember { mutableStateOf(profile.department) }
  var academic by remember { mutableStateOf(profile.academicLabel) }
  var bio by remember { mutableStateOf(profile.bio) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Edit ${profile.role.displayName} Profile") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text("Full Name") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("edit_profile_name"),
        )
        OutlinedTextField(
          value = dept,
          onValueChange = { dept = it },
          label = { Text("Department") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = academic,
          onValueChange = { academic = it },
          label = { Text("Semester / Designation / Batch") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = bio,
          onValueChange = { bio = it },
          label = { Text("Bio") },
          maxLines = 3,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onSave(name, dept, academic, bio) },
        modifier = Modifier.testTag("save_profile_button"),
      ) {
        Text("Save")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}

@Composable
private fun AccountSettingsDialog(
  state: CampusOneUiState,
  profile: UserProfile,
  onDismiss: () -> Unit,
) {
  val env = state.backendEnvironment
  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.CloudQueue, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.width(8.dp))
        Text("Account & AWS Service Layer")
      }
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "Signed-in Identity: ${profile.email}",
          style = MaterialTheme.typography.titleSmall,
        )
        Text(
          text = "Session Mode: ${if (state.session?.isPreviewMode == true) "UI Preview Mode" else "AWS Cognito Session"}",
          style = MaterialTheme.typography.bodySmall,
        )
        HorizontalDivider()
        Text(
          text = "• API Gateway: ${if (env.isApiConfigured) "Configured" else "Unbound (.env)"}\n" +
            "• AWS Cognito Region: ${env.cognitoRegion}\n" +
            "• Cognito Pool: ${if (env.isCognitoConfigured) "Configured" else "Pending .env setup"}\n" +
            "• Socket.IO Realtime: ${state.socketState.name}\n" +
            "• S3 Bucket: ${env.configuredS3Bucket.ifEmpty { "Pending .env setup" }}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) { Text("Close") }
    },
  )
}

@Composable
private fun PrivacySettingsDialog(
  initial: PrivacySettings,
  onDismiss: () -> Unit,
  onSave: (PrivacySettings) -> Unit,
) {
  var showLastSeen by remember { mutableStateOf(initial.showLastSeen) }
  var showPhoto by remember { mutableStateOf(initial.showProfilePhoto) }
  var allowAlumniDm by remember { mutableStateOf(initial.allowDirectMessagesFromAlumni) }
  var readReceipts by remember { mutableStateOf(initial.readReceiptsEnabled) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Privacy Settings") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        PrivacySwitchRow("Show Last Seen & Online", showLastSeen) { showLastSeen = it }
        PrivacySwitchRow("Show Profile Avatar", showPhoto) { showPhoto = it }
        PrivacySwitchRow("Allow Alumni Mentorship DMs", allowAlumniDm) { allowAlumniDm = it }
        PrivacySwitchRow("Send Read Receipts", readReceipts) { readReceipts = it }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onSave(
            PrivacySettings(
              showLastSeen = showLastSeen,
              showProfilePhoto = showPhoto,
              allowDirectMessagesFromAlumni = allowAlumniDm,
              readReceiptsEnabled = readReceipts,
            )
          )
        },
        modifier = Modifier.testTag("save_privacy_button"),
      ) {
        Text("Save")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}

@Composable
private fun PrivacySwitchRow(
  label: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      modifier = Modifier.weight(1f),
    )
    Switch(checked = checked, onCheckedChange = onCheckedChange)
  }
}
