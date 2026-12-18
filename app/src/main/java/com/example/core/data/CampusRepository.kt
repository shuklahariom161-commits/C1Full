package com.example.core.data

import android.content.Context
import android.net.Uri
import com.example.core.model.AttachmentType
import com.example.core.model.AuthSession
import com.example.core.model.CampusNotification
import com.example.core.model.CampusUpdate
import com.example.core.model.ChatMessage
import com.example.core.model.ChatThread
import com.example.core.model.CommunityGroup
import com.example.core.model.CommunityVisibility
import com.example.core.model.MessageStatus
import com.example.core.model.NotificationCategory
import com.example.core.model.NotificationPriority
import com.example.core.model.UpdateCategory
import com.example.core.model.UserProfile
import com.example.core.model.UserRole
import com.example.core.network.AdminBroadcastRequestDto
import com.example.core.network.AwsBackendConfig
import com.example.core.network.AwsBackendEnvironment
import com.example.core.network.CampusOneApiService
import com.example.core.network.CognitoAuthService
import com.example.core.network.CompleteOnboardingRequestDto
import com.example.core.network.InitiateAuthRequestDto
import com.example.core.network.NetworkModule
import com.example.core.network.RealtimeSocketClient
import com.example.core.network.S3MediaUploadService
import com.example.core.network.SendMessageRequestDto
import com.example.core.network.UserProfileDto
import com.example.core.network.VerifyEmailRequestDto
import java.io.IOException

sealed interface AuthInitiationResult {
  data class ChallengeStarted(
    val challengeSession: String,
    val isReturningUser: Boolean,
    val allowedRoles: List<UserRole>,
  ) : AuthInitiationResult

  data class LocalOfflineFallback(
    val inferredRole: UserRole,
    val reason: String,
  ) : AuthInitiationResult

  data class BackendNotConfigured(val reason: String) : AuthInitiationResult
  data class Error(val message: String) : AuthInitiationResult
}

sealed interface VerifyEmailResult {
  data class Authenticated(
    val session: AuthSession,
    val requiresOnboarding: Boolean,
    val profile: UserProfile?,
  ) : VerifyEmailResult

  data class Error(val message: String) : VerifyEmailResult
}

class CampusRepository(
  private val environment: AwsBackendEnvironment = AwsBackendConfig.current(),
) {
  private var activeAccessToken: String? = null
  private val moshi = NetworkModule.provideMoshi()
  private val okHttpClient = NetworkModule.provideOkHttpClient(environment) { activeAccessToken }
  private val apiService: CampusOneApiService? =
    NetworkModule.provideApiService(environment, okHttpClient, moshi)
  val cognitoAuthService: CognitoAuthService = CognitoAuthService(environment, okHttpClient)
  val s3MediaUploadService: S3MediaUploadService =
    S3MediaUploadService(environment, okHttpClient, apiService)
  val realtimeClient: RealtimeSocketClient = RealtimeSocketClient(okHttpClient)

  val backendEnvironment: AwsBackendEnvironment
    get() = environment

  suspend fun initiateCollegeAuth(
    email: String,
  ): AuthInitiationResult {
    val normalizedEmail = email.trim().lowercase()
    val inferredRole = UserRole.inferRoleForEmail(normalizedEmail) ?: UserRole.STUDENT
    val service = apiService

    if (service == null) {
      if (cognitoAuthService.isConfigured) {
        val directResult = cognitoAuthService.initiateEmailOtpChallenge(normalizedEmail)
        directResult.onSuccess { challenge ->
          return AuthInitiationResult.ChallengeStarted(
            challengeSession = challenge.session,
            isReturningUser = false,
            allowedRoles = listOf(inferredRole),
          )
        }
      }
      return AuthInitiationResult.BackendNotConfigured(
        "AWS Cognito & API Gateway endpoints are not configured in .env yet. Open UI Preview to inspect all Campus One screens."
      )
    }

    return try {
      val response = service.initiateCollegeAuth(
        InitiateAuthRequestDto(
          email = normalizedEmail,
          requestedRole = null, // Backend strictly determines role from verified email/allowlist
        )
      )
      val roles = response.allowedRoles.mapNotNull { roleName ->
        runCatching { UserRole.valueOf(roleName) }.getOrNull()
      }
      AuthInitiationResult.ChallengeStarted(
        challengeSession = response.session,
        isReturningUser = response.isReturningUser,
        allowedRoles = roles,
      )
    } catch (e: IOException) {
      if (environment.isLocalDevApi) {
        AuthInitiationResult.LocalOfflineFallback(
          inferredRole = inferredRole,
          reason = "Local backend (${environment.apiBaseUrl}) is unreachable — opened offline UI Preview Mode.",
        )
      } else {
        AuthInitiationResult.Error(e.localizedMessage ?: "Unable to reach AWS authentication service.")
      }
    } catch (e: Exception) {
      AuthInitiationResult.Error(e.localizedMessage ?: "Unable to reach AWS authentication service.")
    }
  }

  suspend fun verifyCollegeEmail(
    email: String,
    otpCode: String,
    challengeSession: String,
  ): VerifyEmailResult {
    val normalizedEmail = email.trim().lowercase()
    val service = apiService
    if (service == null) {
      if (cognitoAuthService.isConfigured) {
        val cognitoRes = cognitoAuthService.verifyEmailOtpChallenge(
          email = normalizedEmail,
          otpCode = otpCode,
          session = challengeSession,
        )
        return cognitoRes.fold(
          onSuccess = { bundle ->
            activeAccessToken = bundle.accessToken
            val role = UserRole.inferRoleForEmail(normalizedEmail) ?: UserRole.STUDENT
            VerifyEmailResult.Authenticated(
              session = AuthSession(
                userId = "cognito_${normalizedEmail.substringBefore("@")}",
                accessToken = bundle.accessToken,
                role = role,
                isPreviewMode = false,
                expiresAtEpochMs = System.currentTimeMillis() + (bundle.expiresInSeconds * 1000L),
              ),
              requiresOnboarding = true,
              profile = null,
            )
          },
          onFailure = { err ->
            VerifyEmailResult.Error(err.localizedMessage ?: "Cognito OTP verification failed.")
          },
        )
      }
      return VerifyEmailResult.Error("AWS API service is not configured.")
    }

    return try {
      val dto = service.verifyCollegeEmail(
        VerifyEmailRequestDto(
          email = normalizedEmail,
          otpCode = otpCode.trim(),
          session = challengeSession,
        )
      )
      val serverAssignedRole = runCatching { UserRole.valueOf(dto.role) }
        .getOrDefault(UserRole.STUDENT)
      activeAccessToken = dto.accessToken
      val session = AuthSession(
        userId = dto.userId,
        accessToken = dto.accessToken,
        role = serverAssignedRole,
        isPreviewMode = false,
        expiresAtEpochMs = dto.expiresAtEpochMs,
      )
      val profile = if (!dto.requiresOnboarding) {
        runCatching { service.getCurrentUser().toDomain() }.getOrNull()
      } else {
        null
      }
      if (environment.isRealtimeConfigured) {
        realtimeClient.connectIfConfigured(environment.socketIoUrl, dto.accessToken)
      }
      VerifyEmailResult.Authenticated(
        session = session,
        requiresOnboarding = dto.requiresOnboarding,
        profile = profile,
      )
    } catch (e: Exception) {
      VerifyEmailResult.Error(e.localizedMessage ?: "Verification failed. Check your code.")
    }
  }

  suspend fun completeOnboarding(
    fullName: String,
    role: UserRole,
    department: String,
    academicLabel: String,
    institutionalId: String,
    bio: String,
    semester: String = "",
    batch: String = "",
    designation: String = "",
    officeHours: String = "",
    graduationYear: String = "",
    currentCompanyRole: String = "",
    isOpenToMentorship: Boolean = true,
  ): Result<UserProfile> {
    val service = apiService
      ?: return Result.failure(IllegalStateException("AWS API service is not configured."))
    return runCatching {
      service.completeOnboarding(
        CompleteOnboardingRequestDto(
          fullName = fullName,
          requestedRole = role.name,
          department = department,
          academicLabel = academicLabel,
          institutionalId = institutionalId,
          bio = bio,
          semester = semester,
          batch = batch,
          designation = designation,
          officeHours = officeHours,
          graduationYear = graduationYear,
          currentCompanyRole = currentCompanyRole,
          isOpenToMentorship = isOpenToMentorship,
        )
      ).toDomain()
    }
  }

  suspend fun fetchChats(filter: String): List<ChatThread>? {
    val service = apiService ?: return null
    return runCatching {
      service.getChats(filter).map { dto ->
        ChatThread(
          id = dto.id,
          participantId = dto.participantId,
          participantName = dto.participantName,
          participantRole = runCatching { UserRole.valueOf(dto.participantRole) }.getOrDefault(UserRole.STUDENT),
          participantDepartment = dto.participantDepartment,
          lastMessage = dto.lastMessage,
          timestampLabel = dto.timestampLabel,
          unreadCount = dto.unreadCount,
          isPinned = dto.isPinned,
          isArchived = dto.isArchived,
          isOnline = dto.isOnline,
        )
      }
    }.getOrNull()
  }

  suspend fun sendMessage(
    chatId: String,
    body: String,
    attachmentLabel: String? = null,
    attachmentType: AttachmentType? = null,
    voiceDurationSec: Int? = null,
    attachmentUri: Uri? = null,
    context: Context? = null,
  ): ChatMessage? {
    val service = apiService ?: return null
    return runCatching {
      val uploadedKey = if (attachmentUri != null && context != null && attachmentType != null && s3MediaUploadService.isConfigured) {
        s3MediaUploadService.uploadAttachment(
          context = context,
          uri = attachmentUri,
          fileName = attachmentLabel ?: "campus_attachment",
          attachmentType = attachmentType,
        ).getOrNull()?.objectKey
      } else {
        null
      }

      val dto = service.sendMessage(
        chatId = chatId,
        request = SendMessageRequestDto(
          body = body,
          s3AttachmentKey = uploadedKey,
          attachmentLabel = attachmentLabel,
          attachmentType = attachmentType?.name,
          voiceDurationSec = voiceDurationSec,
        ),
      )
      ChatMessage(
        id = dto.id,
        chatId = dto.chatId,
        senderId = dto.senderId,
        senderName = dto.senderName,
        body = dto.body,
        timestampLabel = dto.timestampLabel,
        isFromMe = dto.isFromMe,
        status = runCatching { MessageStatus.valueOf(dto.status) }.getOrDefault(MessageStatus.SENT),
        attachmentLabel = dto.attachmentLabel ?: attachmentLabel,
        attachmentType = dto.attachmentType?.let {
          runCatching { AttachmentType.valueOf(it) }.getOrNull()
        } ?: attachmentType,
        voiceDurationSec = dto.voiceDurationSec ?: voiceDurationSec,
      )
    }.getOrNull()
  }

  suspend fun fetchUpdates(category: UpdateCategory): List<CampusUpdate>? {
    val service = apiService ?: return null
    return runCatching {
      service.getUpdates(category.name).map { dto ->
        CampusUpdate(
          id = dto.id,
          title = dto.title,
          body = dto.body,
          authorName = dto.authorName,
          authorRole = runCatching { UserRole.valueOf(dto.authorRole) }.getOrDefault(UserRole.FACULTY),
          departmentOrScope = dto.departmentOrScope,
          category = runCatching { UpdateCategory.valueOf(dto.category) }.getOrDefault(UpdateCategory.CENTRAL),
          timestampLabel = dto.timestampLabel,
          isOfficial = dto.isOfficial,
          attachmentTitle = dto.attachmentTitle,
          ackCount = dto.ackCount,
        )
      }
    }.getOrNull()
  }

  suspend fun fetchCommunities(): List<CommunityGroup>? {
    val service = apiService ?: return null
    return runCatching {
      service.getCommunities().map { dto ->
        CommunityGroup(
          id = dto.id,
          name = dto.name,
          description = dto.description,
          categoryTag = dto.categoryTag,
          visibility = runCatching { CommunityVisibility.valueOf(dto.visibility) }
            .getOrDefault(CommunityVisibility.PUBLIC),
          memberCount = dto.memberCount,
          isJoined = dto.isJoined,
          isPendingRequest = dto.isPendingRequest,
          canManage = dto.canManage,
          unreadPosts = dto.unreadPosts,
          leadName = dto.leadName,
        )
      }
    }.getOrNull()
  }

  suspend fun fetchNotifications(): List<CampusNotification>? {
    val service = apiService ?: return null
    return runCatching {
      service.getNotifications().map { dto ->
        CampusNotification(
          id = dto.id,
          title = dto.title,
          message = dto.message,
          category = runCatching { NotificationCategory.valueOf(dto.category) }
            .getOrDefault(NotificationCategory.SYSTEM),
          priority = runCatching { NotificationPriority.valueOf(dto.priority) }
            .getOrDefault(NotificationPriority.NORMAL),
          timestampLabel = dto.timestampLabel,
          isUnread = dto.isUnread,
          actionCommunityId = dto.actionCommunityId,
        )
      }
    }.getOrNull()
  }

  suspend fun publishAdminBroadcast(
    title: String,
    body: String,
    category: UpdateCategory,
    priority: NotificationPriority,
  ): CampusUpdate? {
    val service = apiService ?: return null
    return runCatching {
      val dto = service.publishAdminBroadcast(
        AdminBroadcastRequestDto(
          title = title,
          body = body,
          category = category.name,
          priority = priority.name,
        )
      )
      CampusUpdate(
        id = dto.id,
        title = dto.title,
        body = dto.body,
        authorName = dto.authorName,
        authorRole = UserRole.ADMIN,
        departmentOrScope = dto.departmentOrScope,
        category = category,
        timestampLabel = dto.timestampLabel,
        isOfficial = true,
        attachmentTitle = dto.attachmentTitle,
        ackCount = dto.ackCount,
      )
    }.getOrNull()
  }

  fun signOut() {
    activeAccessToken = null
    realtimeClient.disconnect()
  }

  private fun UserProfileDto.toDomain(): UserProfile = UserProfile(
    id = id,
    email = email,
    fullName = fullName,
    role = runCatching { UserRole.valueOf(role) }.getOrDefault(UserRole.STUDENT),
    department = department,
    academicLabel = academicLabel,
    institutionalId = institutionalId,
    bio = bio,
    isVerified = isVerified,
    isOnline = isOnline,
    semester = semester,
    batch = batch,
    designation = designation,
    officeHours = officeHours,
    graduationYear = graduationYear,
    currentCompanyRole = currentCompanyRole,
    isOpenToMentorship = isOpenToMentorship,
  )
}
