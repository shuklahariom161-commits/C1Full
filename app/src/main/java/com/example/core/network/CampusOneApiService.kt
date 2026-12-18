package com.example.core.network

import com.squareup.moshi.JsonClass
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

@JsonClass(generateAdapter = true)
data class InitiateAuthRequestDto(
  val email: String,
  val requestedRole: String?,
)

@JsonClass(generateAdapter = true)
data class InitiateAuthResponseDto(
  val challengeName: String,
  val session: String,
  val isReturningUser: Boolean,
  val allowedRoles: List<String>,
)

@JsonClass(generateAdapter = true)
data class VerifyEmailRequestDto(
  val email: String,
  val otpCode: String,
  val session: String,
)

@JsonClass(generateAdapter = true)
data class AuthSessionResponseDto(
  val userId: String,
  val accessToken: String,
  val refreshToken: String,
  val role: String,
  val requiresOnboarding: Boolean,
  val expiresAtEpochMs: Long,
)

@JsonClass(generateAdapter = true)
data class CompleteOnboardingRequestDto(
  val fullName: String,
  val requestedRole: String,
  val department: String,
  val academicLabel: String,
  val institutionalId: String,
  val bio: String,
  val semester: String = "",
  val batch: String = "",
  val designation: String = "",
  val officeHours: String = "",
  val graduationYear: String = "",
  val currentCompanyRole: String = "",
  val isOpenToMentorship: Boolean = true,
)

@JsonClass(generateAdapter = true)
data class UserProfileDto(
  val id: String,
  val email: String,
  val fullName: String,
  val role: String,
  val department: String,
  val academicLabel: String,
  val institutionalId: String,
  val bio: String,
  val isVerified: Boolean,
  val isOnline: Boolean,
  val semester: String = "",
  val batch: String = "",
  val designation: String = "",
  val officeHours: String = "",
  val graduationYear: String = "",
  val currentCompanyRole: String = "",
  val isOpenToMentorship: Boolean = true,
)

@JsonClass(generateAdapter = true)
data class ChatThreadDto(
  val id: String,
  val participantId: String,
  val participantName: String,
  val participantRole: String,
  val participantDepartment: String,
  val lastMessage: String,
  val timestampLabel: String,
  val unreadCount: Int,
  val isPinned: Boolean,
  val isArchived: Boolean,
  val isOnline: Boolean,
)

@JsonClass(generateAdapter = true)
data class ChatMessageDto(
  val id: String,
  val chatId: String,
  val senderId: String,
  val senderName: String,
  val body: String,
  val timestampLabel: String,
  val isFromMe: Boolean,
  val status: String,
  val attachmentLabel: String? = null,
  val attachmentType: String? = null,
  val voiceDurationSec: Int? = null,
)

@JsonClass(generateAdapter = true)
data class SendMessageRequestDto(
  val body: String,
  val s3AttachmentKey: String? = null,
  val attachmentLabel: String? = null,
  val attachmentType: String? = null,
  val voiceDurationSec: Int? = null,
)

@JsonClass(generateAdapter = true)
data class PresignedUploadRequestDto(
  val fileName: String,
  val contentType: String,
  val scope: String,
  val bucket: String = "",
)

@JsonClass(generateAdapter = true)
data class PresignedUploadResponseDto(
  val uploadUrl: String,
  val objectKey: String,
  val expiresInSeconds: Int,
)

@JsonClass(generateAdapter = true)
data class CampusUpdateDto(
  val id: String,
  val title: String,
  val body: String,
  val authorName: String,
  val authorRole: String,
  val departmentOrScope: String,
  val category: String,
  val timestampLabel: String,
  val isOfficial: Boolean,
  val attachmentTitle: String?,
  val ackCount: Int,
)

@JsonClass(generateAdapter = true)
data class CommunityGroupDto(
  val id: String,
  val name: String,
  val description: String,
  val categoryTag: String,
  val visibility: String,
  val memberCount: Int,
  val isJoined: Boolean,
  val isPendingRequest: Boolean,
  val canManage: Boolean,
  val unreadPosts: Int,
  val leadName: String,
)

@JsonClass(generateAdapter = true)
data class CampusNotificationDto(
  val id: String,
  val title: String,
  val message: String,
  val category: String,
  val priority: String,
  val timestampLabel: String,
  val isUnread: Boolean,
  val actionCommunityId: String?,
)

@JsonClass(generateAdapter = true)
data class AdminBroadcastRequestDto(
  val title: String,
  val body: String,
  val category: String,
  val priority: String,
)

interface CampusOneApiService {
  @POST("v1/auth/initiate")
  suspend fun initiateCollegeAuth(@Body request: InitiateAuthRequestDto): InitiateAuthResponseDto

  @POST("v1/auth/verify-email")
  suspend fun verifyCollegeEmail(@Body request: VerifyEmailRequestDto): AuthSessionResponseDto

  @POST("v1/auth/onboarding")
  suspend fun completeOnboarding(@Body request: CompleteOnboardingRequestDto): UserProfileDto

  @GET("v1/users/me")
  suspend fun getCurrentUser(): UserProfileDto

  @PUT("v1/users/me")
  suspend fun updateCurrentUser(@Body profile: UserProfileDto): UserProfileDto

  @GET("v1/chats")
  suspend fun getChats(@Query("filter") filter: String): List<ChatThreadDto>

  @GET("v1/chats/{chatId}/messages")
  suspend fun getChatMessages(@Path("chatId") chatId: String): List<ChatMessageDto>

  @POST("v1/chats/{chatId}/messages")
  suspend fun sendMessage(
    @Path("chatId") chatId: String,
    @Body request: SendMessageRequestDto,
  ): ChatMessageDto

  @POST("v1/media/presign-upload")
  suspend fun requestS3UploadUrl(@Body request: PresignedUploadRequestDto): PresignedUploadResponseDto

  @GET("v1/updates")
  suspend fun getUpdates(@Query("category") category: String): List<CampusUpdateDto>

  @GET("v1/communities")
  suspend fun getCommunities(): List<CommunityGroupDto>

  @POST("v1/communities/{communityId}/join")
  suspend fun joinCommunity(@Path("communityId") communityId: String): CommunityGroupDto

  @GET("v1/notifications")
  suspend fun getNotifications(): List<CampusNotificationDto>

  @POST("v1/notifications/read-all")
  suspend fun markAllNotificationsRead()

  @POST("v1/admin/announcements")
  suspend fun publishAdminBroadcast(@Body request: AdminBroadcastRequestDto): CampusUpdateDto
}
