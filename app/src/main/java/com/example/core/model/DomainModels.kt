package com.example.core.model

enum class UserRole(
  val displayName: String,
  val allowedDomainHint: String,
  val badgeLabel: String,
) {
  STUDENT(
    displayName = "Student",
    allowedDomainHint = "@mitsgwl.ac.in",
    badgeLabel = "STUDENT",
  ),
  FACULTY(
    displayName = "Faculty",
    allowedDomainHint = "@mitsgwalior.in",
    badgeLabel = "FACULTY",
  ),
  ALUMNI(
    displayName = "Alumni",
    allowedDomainHint = "@mitsgwl.in",
    badgeLabel = "ALUMNI",
  ),
  ADMIN(
    displayName = "Administrator",
    allowedDomainHint = "Backend RBAC Verified",
    badgeLabel = "ADMIN",
  );

  companion object {
    private val EMAIL_FORMAT_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    fun inferRoleForEmail(email: String): UserRole? {
      val normalized = email.trim().lowercase()
      return when {
        normalized.endsWith("@mitsgwl.ac.in") -> STUDENT
        normalized.endsWith("@mitsgwalior.in") -> FACULTY
        normalized.endsWith("@mitsgwl.in") -> ALUMNI
        else -> null
      }
    }

    fun isValidEmailFormat(email: String): Boolean {
      return EMAIL_FORMAT_REGEX.matches(email.trim())
    }

    fun isValidCollegeDomain(email: String): Boolean {
      val normalized = email.trim().lowercase()
      if (!isValidEmailFormat(normalized)) return false
      return normalized.endsWith("@mitsgwl.ac.in") ||
        normalized.endsWith("@mitsgwalior.in") ||
        normalized.endsWith("@mitsgwl.in")
    }
  }
}

enum class ThemeMode(val label: String) {
  SYSTEM("System"),
  LIGHT("Light"),
  DARK("Dark"),
}

data class PrivacySettings(
  val showLastSeen: Boolean = true,
  val showProfilePhoto: Boolean = true,
  val allowDirectMessagesFromAlumni: Boolean = true,
  val readReceiptsEnabled: Boolean = true,
)

data class UserProfile(
  val id: String,
  val email: String,
  val fullName: String,
  val role: UserRole,
  val department: String,
  val academicLabel: String,
  val institutionalId: String,
  val bio: String,
  val isVerified: Boolean,
  val isOnline: Boolean = true,
  val semester: String = "",
  val batch: String = "",
  val designation: String = "",
  val officeHours: String = "",
  val graduationYear: String = "",
  val currentCompanyRole: String = "",
  val isOpenToMentorship: Boolean = true,
  val privacySettings: PrivacySettings = PrivacySettings(),
) {
  val initials: String
    get() = fullName
      .split(" ")
      .filter { it.isNotBlank() }
      .take(2)
      .joinToString("") { it.first().uppercaseChar().toString() }
      .ifEmpty { "CO" }
}

data class AuthSession(
  val userId: String,
  val accessToken: String,
  val role: UserRole,
  val isPreviewMode: Boolean,
  val expiresAtEpochMs: Long,
)

sealed interface AuthStep {
  data object EmailEntry : AuthStep
  data class EmailVerification(
    val email: String,
    val selectedRole: UserRole,
    val isReturningUser: Boolean,
  ) : AuthStep
  data class ProfileOnboarding(
    val email: String,
    val selectedRole: UserRole,
  ) : AuthStep
}

enum class MessageStatus {
  SENDING,
  SENT,
  DELIVERED,
  READ,
}

enum class AttachmentType {
  IMAGE,
  PDF,
  VOICE_NOTE,
}

enum class CallMode {
  AUDIO,
  VIDEO,
}

data class ActiveCallSession(
  val participantId: String,
  val participantName: String,
  val participantRole: UserRole,
  val participantDepartment: String,
  val mode: CallMode,
)

data class ChatMessage(
  val id: String,
  val chatId: String,
  val senderId: String,
  val senderName: String,
  val body: String,
  val timestampLabel: String,
  val isFromMe: Boolean,
  val status: MessageStatus = MessageStatus.READ,
  val attachmentLabel: String? = null,
  val attachmentType: AttachmentType? = null,
  val voiceDurationSec: Int? = null,
)

data class ChatThread(
  val id: String,
  val participantId: String,
  val participantName: String,
  val participantRole: UserRole,
  val participantDepartment: String,
  val lastMessage: String,
  val timestampLabel: String,
  val unreadCount: Int,
  val isPinned: Boolean = false,
  val isArchived: Boolean = false,
  val isOnline: Boolean = false,
  val isTyping: Boolean = false,
  val isMuted: Boolean = false,
  val lastMessageStatus: MessageStatus = MessageStatus.READ,
)

enum class ChatFilter(val label: String) {
  ALL("All"),
  UNREAD("Unread"),
  ARCHIVED("Archived"),
}

enum class UpdateCategory(val label: String) {
  ALL("All"),
  BRANCH("Branch"),
  FACULTY("Faculty"),
  CENTRAL("Central"),
}

data class CampusStatusStory(
  val id: String,
  val authorName: String,
  val authorRole: UserRole,
  val department: String,
  val caption: String,
  val timeAgo: String,
  val isViewed: Boolean = false,
  val isOwnStatus: Boolean = false,
)

data class CampusUpdate(
  val id: String,
  val title: String,
  val body: String,
  val authorName: String,
  val authorRole: UserRole,
  val departmentOrScope: String,
  val category: UpdateCategory,
  val timestampLabel: String,
  val isOfficial: Boolean = true,
  val attachmentTitle: String? = null,
  val ackCount: Int = 0,
  val isAcknowledged: Boolean = false,
)

enum class CommunityVisibility(val label: String) {
  PUBLIC("Public"),
  PRIVATE("Private"),
}

data class CommunityGroup(
  val id: String,
  val name: String,
  val description: String,
  val categoryTag: String,
  val visibility: CommunityVisibility,
  val memberCount: Int,
  val isJoined: Boolean,
  val isPendingRequest: Boolean = false,
  val canManage: Boolean = false,
  val unreadPosts: Int = 0,
  val leadName: String,
)

enum class NotificationCategory(val label: String) {
  ALL("All"),
  UNREAD("Unread"),
  ALERTS("College Alerts"),
  INVITES("Invitations"),
  SYSTEM("System"),
}

enum class NotificationPriority {
  NORMAL,
  HIGH,
  CRITICAL,
}

data class CampusNotification(
  val id: String,
  val title: String,
  val message: String,
  val category: NotificationCategory,
  val priority: NotificationPriority,
  val timestampLabel: String,
  val isUnread: Boolean,
  val actionCommunityId: String? = null,
  val inviteHandled: Boolean = false,
)

enum class AdminAccountStatus(val label: String) {
  ACTIVE("Active"),
  PENDING("Pending"),
  SUSPENDED("Suspended"),
}

data class AdminMetrics(
  val totalVerifiedUsers: Int,
  val activeStudents: Int,
  val verifiedFaculty: Int,
  val registeredAlumni: Int,
  val activeCommunities: Int,
  val pendingVerifications: Int,
  val openModerationReports: Int,
)

data class AdminUserRecord(
  val id: String,
  val fullName: String,
  val email: String,
  val role: UserRole,
  val department: String,
  val status: AdminAccountStatus,
)

data class AdminReportItem(
  val id: String,
  val targetTitle: String,
  val reason: String,
  val reportedBy: String,
  val timestampLabel: String,
  val isResolved: Boolean = false,
)
