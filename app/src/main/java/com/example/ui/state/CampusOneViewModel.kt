package com.example.ui.state

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.data.AuthInitiationResult
import com.example.core.data.CampusRepository
import com.example.core.data.PreviewCampusCatalog
import com.example.core.data.SessionPreferencesRepository
import com.example.core.data.VerifyEmailResult
import com.example.core.model.ActiveCallSession
import com.example.core.model.AdminAccountStatus
import com.example.core.model.AdminMetrics
import com.example.core.model.AdminReportItem
import com.example.core.model.AdminUserRecord
import com.example.core.model.AttachmentType
import com.example.core.model.AuthSession
import com.example.core.model.AuthStep
import com.example.core.model.CallMode
import com.example.core.model.CampusNotification
import com.example.core.model.CampusStatusStory
import com.example.core.model.CampusUpdate
import com.example.core.model.ChatFilter
import com.example.core.model.ChatMessage
import com.example.core.model.ChatThread
import com.example.core.model.CommunityGroup
import com.example.core.model.CommunityVisibility
import com.example.core.model.MessageStatus
import com.example.core.model.NotificationCategory
import com.example.core.model.NotificationPriority
import com.example.core.model.PrivacySettings
import com.example.core.model.ThemeMode
import com.example.core.model.UpdateCategory
import com.example.core.model.UserProfile
import com.example.core.model.UserRole
import com.example.core.network.AwsBackendEnvironment
import com.example.core.network.SocketConnectionState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class MainTab {
  CHATS,
  UPDATES,
  COMMUNITIES,
  NOTIFICATIONS,
  YOU,
}

data class ProfileOnboardingData(
  val fullName: String,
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

data class CampusOneUiState(
  val themeMode: ThemeMode = ThemeMode.SYSTEM,
  val backendEnvironment: AwsBackendEnvironment,
  val socketState: SocketConnectionState = SocketConnectionState.PREVIEW_OFFLINE,
  val session: AuthSession? = null,
  val authStep: AuthStep = AuthStep.EmailEntry,
  val authEmailInput: String = "",
  val authChallengeSession: String = "",
  val authOtpInput: String = "",
  val authError: String? = null,
  val authNotice: String? = null,
  val isAuthLoading: Boolean = false,
  val currentUser: UserProfile? = null,
  val activeTab: MainTab = MainTab.CHATS,
  val selectedChatId: String? = null,
  val chatSearchQuery: String = "",
  val chatFilter: ChatFilter = ChatFilter.ALL,
  val isChatsLoading: Boolean = false,
  val isUpdatesLoading: Boolean = false,
  val isCommunitiesLoading: Boolean = false,
  val isNotificationsLoading: Boolean = false,
  val chats: List<ChatThread> = PreviewCampusCatalog.initialChats(),
  val chatMessages: Map<String, List<ChatMessage>> = PreviewCampusCatalog.initialMessages(),
  val stories: List<CampusStatusStory> = PreviewCampusCatalog.initialStories(),
  val updates: List<CampusUpdate> = PreviewCampusCatalog.initialUpdates(),
  val updateCategory: UpdateCategory = UpdateCategory.ALL,
  val communities: List<CommunityGroup> = PreviewCampusCatalog.initialCommunities(),
  val communitySearchQuery: String = "",
  val showDiscoverCommunities: Boolean = false,
  val notifications: List<CampusNotification> = PreviewCampusCatalog.initialNotifications(),
  val notificationFilter: NotificationCategory = NotificationCategory.ALL,
  val isAdminDashboardOpen: Boolean = false,
  val activeCall: ActiveCallSession? = null,
  val adminMetrics: AdminMetrics = PreviewCampusCatalog.initialAdminMetrics(),
  val adminUsers: List<AdminUserRecord> = PreviewCampusCatalog.initialAdminUsers(),
  val adminReports: List<AdminReportItem> = PreviewCampusCatalog.initialAdminReports(),
  val snackbarMessage: String? = null,
) {
  val totalUnreadChats: Int
    get() = chats.filter { !it.isArchived }.sumOf { it.unreadCount }

  val totalUnreadNotifications: Int
    get() = notifications.count { it.isUnread }

  val canAccessAdminDashboard: Boolean
    get() = session?.role == UserRole.ADMIN || session?.isPreviewMode == true
}

class CampusOneViewModel(application: Application) : AndroidViewModel(application) {
  private val repository = CampusRepository()
  private val prefs = SessionPreferencesRepository(application.applicationContext)

  private val _uiState = MutableStateFlow(
    CampusOneUiState(backendEnvironment = repository.backendEnvironment)
  )
  val uiState: StateFlow<CampusOneUiState> = _uiState.asStateFlow()

  init {
    viewModelScope.launch {
      prefs.themeModeFlow.collect { mode ->
        _uiState.update { it.copy(themeMode = mode) }
      }
    }
    viewModelScope.launch {
      prefs.lastEmailFlow.collect { savedEmail ->
        if (savedEmail.isNotBlank() && _uiState.value.authEmailInput.isBlank()) {
          _uiState.update { it.copy(authEmailInput = savedEmail) }
        }
      }
    }
    viewModelScope.launch {
      repository.realtimeClient.connectionState.collect { socketState ->
        _uiState.update { it.copy(socketState = socketState) }
      }
    }
  }

  fun setThemeMode(mode: ThemeMode) {
    _uiState.update { it.copy(themeMode = mode) }
    viewModelScope.launch {
      prefs.setThemeMode(mode)
    }
  }

  fun updateAuthEmail(email: String) {
    _uiState.update { state ->
      state.copy(
        authEmailInput = email,
        authError = null,
        authNotice = null,
      )
    }
  }

  fun updateOtpInput(code: String) {
    _uiState.update { it.copy(authOtpInput = code.take(8), authError = null) }
  }

  fun submitCollegeEmail() {
    val email = _uiState.value.authEmailInput.trim().lowercase()
    if (email.isEmpty()) {
      _uiState.update {
        it.copy(authError = "Please enter your official MITS college email address.")
      }
      return
    }
    if (!UserRole.isValidEmailFormat(email)) {
      _uiState.update {
        it.copy(authError = "Please enter a valid email address (e.g., yourname@mitsgwl.ac.in).")
      }
      return
    }
    if (!UserRole.isValidCollegeDomain(email)) {
      _uiState.update {
        it.copy(
          authError = "Unauthorized email domain. Use @mitsgwl.ac.in (Student), @mitsgwalior.in (Faculty), or @mitsgwl.in (Alumni)."
        )
      }
      return
    }

    val inferredRole = UserRole.inferRoleForEmail(email) ?: UserRole.STUDENT
    _uiState.update { it.copy(isAuthLoading = true, authError = null, authNotice = null) }
    viewModelScope.launch {
      when (val result = repository.initiateCollegeAuth(email)) {
        is AuthInitiationResult.ChallengeStarted -> {
          prefs.saveLastVerifiedEmail(email)
          val trustedHintRole = result.allowedRoles.firstOrNull() ?: inferredRole
          _uiState.update {
            it.copy(
              isAuthLoading = false,
              authChallengeSession = result.challengeSession,
              authStep = AuthStep.EmailVerification(
                email = email,
                selectedRole = trustedHintRole,
                isReturningUser = result.isReturningUser,
              ),
            )
          }
        }
        is AuthInitiationResult.LocalOfflineFallback -> {
          prefs.saveLastVerifiedEmail(email)
          _uiState.update { it.copy(isAuthLoading = false) }
          enterUiPreviewMode(
            initialRole = result.inferredRole,
            customMessage = result.reason,
          )
        }
        is AuthInitiationResult.BackendNotConfigured -> {
          _uiState.update {
            it.copy(
              isAuthLoading = false,
              authNotice = result.reason,
            )
          }
        }
        is AuthInitiationResult.Error -> {
          _uiState.update {
            it.copy(
              isAuthLoading = false,
              authError = result.message,
            )
          }
        }
      }
    }
  }

  fun submitEmailVerificationCode() {
    val step = _uiState.value.authStep as? AuthStep.EmailVerification ?: return
    val otp = _uiState.value.authOtpInput.trim()
    if (otp.length < 8) {
      _uiState.update { it.copy(authError = "Enter the 6-digit verification code sent to ${step.email}.") }
      return
    }
    _uiState.update { it.copy(isAuthLoading = true, authError = null) }
    viewModelScope.launch {
      when (val result = repository.verifyCollegeEmail(step.email, otp, _uiState.value.authChallengeSession)) {
        is VerifyEmailResult.Authenticated -> {
          if (result.requiresOnboarding || result.profile == null) {
            _uiState.update {
              it.copy(
                isAuthLoading = false,
                session = result.session,
                authStep = AuthStep.ProfileOnboarding(
                  email = step.email,
                  selectedRole = result.session.role,
                ),
              )
            }
          } else {
            _uiState.update {
              it.copy(
                isAuthLoading = false,
                session = result.session,
                currentUser = result.profile,
                activeTab = MainTab.CHATS,
              )
            }
            refreshLiveDataFromAws()
          }
        }
        is VerifyEmailResult.Error -> {
          _uiState.update { it.copy(isAuthLoading = false, authError = result.message) }
        }
      }
    }
  }

  fun completeFirstTimeOnboarding(form: ProfileOnboardingData) {
    val step = _uiState.value.authStep as? AuthStep.ProfileOnboarding ?: return
    if (form.fullName.isBlank() || form.department.isBlank() || form.institutionalId.isBlank()) {
      _uiState.update { it.copy(authError = "Please complete your full name, department, and institutional ID.") }
      return
    }
    val currentSession = _uiState.value.session
    if (currentSession?.isPreviewMode == true) {
      val previewUser = UserProfile(
        id = currentSession.userId,
        email = step.email,
        fullName = form.fullName.trim(),
        role = step.selectedRole,
        department = form.department.trim(),
        academicLabel = form.academicLabel.trim().ifEmpty { step.selectedRole.displayName },
        institutionalId = form.institutionalId.trim().uppercase(),
        bio = form.bio.trim(),
        isVerified = true,
        isOnline = true,
        semester = form.semester.trim(),
        batch = form.batch.trim(),
        designation = form.designation.trim(),
        officeHours = form.officeHours.trim(),
        graduationYear = form.graduationYear.trim(),
        currentCompanyRole = form.currentCompanyRole.trim(),
        isOpenToMentorship = form.isOpenToMentorship,
      )
      _uiState.update {
        it.copy(
          isAuthLoading = false,
          currentUser = previewUser,
          authStep = AuthStep.EmailEntry,
          activeTab = MainTab.CHATS,
          snackbarMessage = "First-time profile setup complete",
        )
      }
      return
    }

    _uiState.update { it.copy(isAuthLoading = true, authError = null) }
    viewModelScope.launch {
      val result = repository.completeOnboarding(
        fullName = form.fullName.trim(),
        role = step.selectedRole,
        department = form.department.trim(),
        academicLabel = form.academicLabel.trim(),
        institutionalId = form.institutionalId.trim().uppercase(),
        bio = form.bio.trim(),
        semester = form.semester.trim(),
        batch = form.batch.trim(),
        designation = form.designation.trim(),
        officeHours = form.officeHours.trim(),
        graduationYear = form.graduationYear.trim(),
        currentCompanyRole = form.currentCompanyRole.trim(),
        isOpenToMentorship = form.isOpenToMentorship,
      )
      result.fold(
        onSuccess = { profile ->
          _uiState.update {
            it.copy(
              isAuthLoading = false,
              currentUser = profile,
              authStep = AuthStep.EmailEntry,
              activeTab = MainTab.CHATS,
            )
          }
          refreshLiveDataFromAws()
        },
        onFailure = { error ->
          _uiState.update {
            it.copy(
              isAuthLoading = false,
              authError = error.localizedMessage ?: "Failed to save onboarding profile.",
            )
          }
        },
      )
    }
  }

  fun openPreviewOnboarding() {
    val user = _uiState.value.currentUser ?: return
    if (_uiState.value.session?.isPreviewMode != true) return
    _uiState.update {
      it.copy(
        currentUser = null,
        authStep = AuthStep.ProfileOnboarding(
          email = user.email,
          selectedRole = user.role,
        ),
        authError = null,
      )
    }
  }

  fun backToEmailEntry() {
    _uiState.update {
      it.copy(
        session = if (it.session?.isPreviewMode == true) null else it.session,
        authStep = AuthStep.EmailEntry,
        authOtpInput = "",
        authError = null,
        authNotice = null,
      )
    }
  }

  /**
   * Explicit UI Preview Mode for evaluating all 5 navigation sections and role layouts
   * when AWS Cognito / API Gateway endpoints are not configured or localhost is offline.
   * Never grants production auth tokens or server-side admin privileges.
   */
  fun enterUiPreviewMode(
    initialRole: UserRole? = null,
    customMessage: String? = null,
  ) {
    val enteredEmail = _uiState.value.authEmailInput.trim().lowercase()
    val inferred = initialRole ?: UserRole.inferRoleForEmail(enteredEmail) ?: UserRole.STUDENT
    val safeRole = if (inferred == UserRole.ADMIN) UserRole.STUDENT else inferred
    val baseProfile = PreviewCampusCatalog.profileForRole(safeRole)
    val previewProfile = if (UserRole.isValidCollegeDomain(enteredEmail)) {
      baseProfile.copy(email = enteredEmail)
    } else {
      baseProfile
    }
    viewModelScope.launch { prefs.setPreviewModeActive(true) }
    _uiState.update {
      it.copy(
        session = AuthSession(
          userId = previewProfile.id,
          accessToken = "",
          role = safeRole,
          isPreviewMode = true,
          expiresAtEpochMs = Long.MAX_VALUE,
        ),
        currentUser = previewProfile,
        authError = null,
        authNotice = null,
        activeTab = MainTab.CHATS,
        isAdminDashboardOpen = false,
        snackbarMessage = customMessage ?: "UI Preview Mode active (${safeRole.displayName} layout)",
      )
    }
  }

  fun refreshSection(tab: MainTab) {
    viewModelScope.launch {
      when (tab) {
        MainTab.CHATS -> {
          _uiState.update { it.copy(isChatsLoading = true) }
          val live = repository.fetchChats("ALL")
          if (live == null) delay(450)
          _uiState.update { state ->
            state.copy(
              isChatsLoading = false,
              chats = live ?: state.chats,
            )
          }
        }
        MainTab.UPDATES -> {
          _uiState.update { it.copy(isUpdatesLoading = true) }
          val live = repository.fetchUpdates(_uiState.value.updateCategory)
          if (live == null) delay(450)
          _uiState.update { state ->
            state.copy(
              isUpdatesLoading = false,
              updates = live ?: state.updates,
            )
          }
        }
        MainTab.COMMUNITIES -> {
          _uiState.update { it.copy(isCommunitiesLoading = true) }
          val live = repository.fetchCommunities()
          if (live == null) delay(450)
          _uiState.update { state ->
            state.copy(
              isCommunitiesLoading = false,
              communities = live ?: state.communities,
            )
          }
        }
        MainTab.NOTIFICATIONS -> {
          _uiState.update { it.copy(isNotificationsLoading = true) }
          val live = repository.fetchNotifications()
          if (live == null) delay(450)
          _uiState.update { state ->
            state.copy(
              isNotificationsLoading = false,
              notifications = live ?: state.notifications,
            )
          }
        }
        MainTab.YOU -> Unit
      }
    }
  }

  fun switchPreviewRoleLayout(role: UserRole) {
    val currentSession = _uiState.value.session ?: return
    if (!currentSession.isPreviewMode) return // Production roles are strictly backend-assigned
    val previewProfile = PreviewCampusCatalog.profileForRole(role)
    _uiState.update {
      it.copy(
        currentUser = previewProfile,
        snackbarMessage = "Previewing ${role.displayName} profile layout",
      )
    }
  }

  fun signOut() {
    repository.signOut()
    viewModelScope.launch { prefs.setPreviewModeActive(false) }
    _uiState.update {
      it.copy(
        session = null,
        currentUser = null,
        authStep = AuthStep.EmailEntry,
        authOtpInput = "",
        authError = null,
        authNotice = null,
        selectedChatId = null,
        isAdminDashboardOpen = false,
      )
    }
  }

  fun selectTab(tab: MainTab) {
    _uiState.update { it.copy(activeTab = tab, isAdminDashboardOpen = false) }
  }

  // --- Chats Actions ---
  fun updateChatSearch(query: String) {
    _uiState.update { it.copy(chatSearchQuery = query) }
  }

  fun selectChatFilter(filter: ChatFilter) {
    _uiState.update { it.copy(chatFilter = filter) }
  }

  fun openChat(chatId: String) {
    _uiState.update { state ->
      val updatedChats = state.chats.map { chat ->
        if (chat.id == chatId) chat.copy(unreadCount = 0) else chat
      }
      state.copy(selectedChatId = chatId, chats = updatedChats)
    }
  }

  fun closeChatDetail() {
    _uiState.update { it.copy(selectedChatId = null) }
  }

  fun togglePinChat(chatId: String) {
    _uiState.update { state ->
      state.copy(
        chats = state.chats.map {
          if (it.id == chatId) it.copy(isPinned = !it.isPinned) else it
        }
      )
    }
  }

  fun toggleArchiveChat(chatId: String) {
    _uiState.update { state ->
      val target = state.chats.find { it.id == chatId }
      val nextArchived = !(target?.isArchived ?: false)
      state.copy(
        chats = state.chats.map {
          if (it.id == chatId) it.copy(isArchived = nextArchived) else it
        },
        snackbarMessage = if (nextArchived) "Conversation archived" else "Moved back to Chats",
      )
    }
  }

  fun startNewConnectionChat(name: String, role: UserRole, department: String) {
    val newId = "chat_${System.currentTimeMillis()}"
    val newThread = ChatThread(
      id = newId,
      participantId = "usr_${System.currentTimeMillis()}",
      participantName = name,
      participantRole = role,
      participantDepartment = department,
      lastMessage = "Connected on Campus One • Say hello!",
      timestampLabel = "Just now",
      unreadCount = 0,
      isOnline = true,
    )
    _uiState.update { state ->
      state.copy(
        chats = listOf(newThread) + state.chats,
        selectedChatId = newId,
      )
    }
  }

  fun sendChatMessage(
    chatId: String,
    text: String,
    attachmentLabel: String? = null,
    attachmentType: AttachmentType? = null,
    voiceDurationSec: Int? = null,
    attachmentUri: Uri? = null,
  ) {
    val trimmed = text.trim()
    if (trimmed.isEmpty() && attachmentLabel == null && attachmentType == null) return
    val messageId = "msg_${System.currentTimeMillis()}"
    val resolvedBody = when {
      trimmed.isNotEmpty() -> trimmed
      attachmentType == AttachmentType.VOICE_NOTE -> "Voice note (${voiceDurationSec ?: 5}s)"
      attachmentType == AttachmentType.IMAGE -> "Photo shared"
      else -> "Shared attachment"
    }
    val outgoing = ChatMessage(
      id = messageId,
      chatId = chatId,
      senderId = _uiState.value.currentUser?.id ?: "me",
      senderName = _uiState.value.currentUser?.fullName ?: "You",
      body = resolvedBody,
      timestampLabel = "Just now",
      isFromMe = true,
      status = MessageStatus.SENDING,
      attachmentLabel = attachmentLabel,
      attachmentType = attachmentType,
      voiceDurationSec = voiceDurationSec,
    )

    _uiState.update { state ->
      val existing = state.chatMessages[chatId].orEmpty()
      val updatedMessages = state.chatMessages + (chatId to (existing + outgoing))
      val updatedChats = state.chats.map { chat ->
        if (chat.id == chatId) {
          chat.copy(
            lastMessage = outgoing.body,
            timestampLabel = "Just now",
            lastMessageStatus = MessageStatus.SENDING,
          )
        } else {
          chat
        }
      }
      state.copy(chatMessages = updatedMessages, chats = updatedChats)
    }

    viewModelScope.launch {
      val remoteResult = repository.sendMessage(
        chatId = chatId,
        body = outgoing.body,
        attachmentLabel = attachmentLabel,
        attachmentType = attachmentType,
        voiceDurationSec = voiceDurationSec,
        attachmentUri = attachmentUri,
        context = getApplication(),
      )
      if (remoteResult == null) {
        delay(220)
        // Show Sent -> Delivered -> Read (blue ticks) + brief participant typing indicator in UI Preview
        updateMessageStatus(chatId, messageId, MessageStatus.DELIVERED)
        delay(450)
        updateMessageStatus(chatId, messageId, MessageStatus.READ)
        if (_uiState.value.session?.isPreviewMode == true) {
          setChatTyping(chatId, true)
          delay(1400)
          setChatTyping(chatId, false)
        }
      } else {
        updateMessageStatus(chatId, messageId, remoteResult.status)
      }
    }
  }

  private fun updateMessageStatus(chatId: String, messageId: String, status: MessageStatus) {
    _uiState.update { state ->
      val updatedMessages = state.chatMessages.mapValues { (id, list) ->
        if (id != chatId) list else list.map { msg ->
          if (msg.id == messageId) msg.copy(status = status) else msg
        }
      }
      val updatedChats = state.chats.map { chat ->
        if (chat.id == chatId) chat.copy(lastMessageStatus = status) else chat
      }
      state.copy(chatMessages = updatedMessages, chats = updatedChats)
    }
  }

  private fun setChatTyping(chatId: String, isTyping: Boolean) {
    _uiState.update { state ->
      state.copy(
        chats = state.chats.map { chat ->
          if (chat.id == chatId) chat.copy(isTyping = isTyping) else chat
        }
      )
    }
  }

  fun startCall(thread: ChatThread, mode: CallMode) {
    _uiState.update {
      it.copy(
        activeCall = ActiveCallSession(
          participantId = thread.participantId,
          participantName = thread.participantName,
          participantRole = thread.participantRole,
          participantDepartment = thread.participantDepartment,
          mode = mode,
        )
      )
    }
  }

  fun endCall() {
    _uiState.update {
      it.copy(
        activeCall = null,
        snackbarMessage = "Call ended",
      )
    }
  }

  // --- Updates Actions ---
  fun selectUpdateCategory(category: UpdateCategory) {
    _uiState.update { it.copy(updateCategory = category) }
  }

  fun postMyStatus(caption: String) {
    val clean = caption.trim()
    if (clean.isEmpty()) return
    _uiState.update { state ->
      val updatedStories = state.stories.map { story ->
        if (story.isOwnStatus) {
          story.copy(caption = clean, timeAgo = "Just now", isViewed = true)
        } else {
          story
        }
      }
      state.copy(
        stories = updatedStories,
        snackbarMessage = "Status updated for MITS connections",
      )
    }
  }

  fun markStoryViewed(storyId: String) {
    _uiState.update { state ->
      state.copy(
        stories = state.stories.map {
          if (it.id == storyId) it.copy(isViewed = true) else it
        }
      )
    }
  }

  fun toggleAcknowledgeUpdate(updateId: String) {
    _uiState.update { state ->
      state.copy(
        updates = state.updates.map { upd ->
          if (upd.id == updateId) {
            val nextAck = !upd.isAcknowledged
            upd.copy(
              isAcknowledged = nextAck,
              ackCount = if (nextAck) upd.ackCount + 1 else (upd.ackCount - 1).coerceAtLeast(0),
            )
          } else {
            upd
          }
        }
      )
    }
  }

  // --- Communities Actions ---
  fun updateCommunitySearch(query: String) {
    _uiState.update { it.copy(communitySearchQuery = query) }
  }

  fun setCommunityDiscoverTab(showDiscover: Boolean) {
    _uiState.update { it.copy(showDiscoverCommunities = showDiscover) }
  }

  fun toggleJoinCommunity(communityId: String) {
    _uiState.update { state ->
      var feedback = ""
      val updated = state.communities.map { group ->
        if (group.id != communityId) {
          group
        } else if (group.isJoined) {
          feedback = "Left ${group.name}"
          group.copy(isJoined = false, memberCount = (group.memberCount - 1).coerceAtLeast(0))
        } else if (group.visibility == CommunityVisibility.PRIVATE && !group.isPendingRequest) {
          feedback = "Join request sent to ${group.leadName}"
          group.copy(isPendingRequest = true)
        } else if (group.isPendingRequest) {
          feedback = "Join request cancelled"
          group.copy(isPendingRequest = false)
        } else {
          feedback = "Joined ${group.name}"
          group.copy(isJoined = true, memberCount = group.memberCount + 1)
        }
      }
      state.copy(communities = updated, snackbarMessage = feedback.ifBlank { null })
    }
  }

  fun createCommunity(name: String, description: String, categoryTag: String, visibility: CommunityVisibility) {
    val cleanName = name.trim()
    if (cleanName.isEmpty()) return
    val newGroup = CommunityGroup(
      id = "grp_${System.currentTimeMillis()}",
      name = cleanName,
      description = description.trim().ifEmpty { "MITS Gwalior collaborative campus community." },
      categoryTag = categoryTag.ifEmpty { "Campus" },
      visibility = visibility,
      memberCount = 1,
      isJoined = true,
      canManage = true,
      leadName = _uiState.value.currentUser?.fullName ?: "Campus Member",
    )
    _uiState.update { state ->
      state.copy(
        communities = listOf(newGroup) + state.communities,
        showDiscoverCommunities = false,
        snackbarMessage = "Created community '$cleanName'",
      )
    }
  }

  // --- Notifications Actions ---
  fun selectNotificationFilter(category: NotificationCategory) {
    _uiState.update { it.copy(notificationFilter = category) }
  }

  fun markNotificationRead(notificationId: String) {
    _uiState.update { state ->
      state.copy(
        notifications = state.notifications.map {
          if (it.id == notificationId) it.copy(isUnread = false) else it
        }
      )
    }
  }

  fun markAllNotificationsRead() {
    _uiState.update { state ->
      state.copy(
        notifications = state.notifications.map { it.copy(isUnread = false) },
        snackbarMessage = "All notifications marked as read",
      )
    }
  }

  fun handleGroupInvite(notificationId: String, accept: Boolean) {
    _uiState.update { state ->
      val notif = state.notifications.find { it.id == notificationId }
      val targetGroupId = notif?.actionCommunityId
      val updatedCommunities = if (accept && targetGroupId != null) {
        state.communities.map { group ->
          if (group.id == targetGroupId && !group.isJoined) {
            group.copy(isJoined = true, isPendingRequest = false, memberCount = group.memberCount + 1)
          } else {
            group
          }
        }
      } else {
        state.communities
      }
      val updatedNotifs = state.notifications.map {
        if (it.id == notificationId) it.copy(isUnread = false, inviteHandled = true) else it
      }
      state.copy(
        communities = updatedCommunities,
        notifications = updatedNotifs,
        snackbarMessage = if (accept) "Invitation accepted" else "Invitation declined",
      )
    }
  }

  // --- Profile & Settings Actions ---
  fun updateUserProfile(fullName: String, department: String, academicLabel: String, bio: String) {
    _uiState.update { state ->
      val current = state.currentUser ?: return@update state
      state.copy(
        currentUser = current.copy(
          fullName = fullName.trim().ifEmpty { current.fullName },
          department = department.trim().ifEmpty { current.department },
          academicLabel = academicLabel.trim().ifEmpty { current.academicLabel },
          bio = bio.trim(),
        ),
        snackbarMessage = "Profile updated",
      )
    }
  }

  fun updatePrivacySettings(updatedPrivacy: PrivacySettings) {
    _uiState.update { state ->
      val current = state.currentUser ?: return@update state
      state.copy(
        currentUser = current.copy(privacySettings = updatedPrivacy),
        snackbarMessage = "Privacy preferences saved",
      )
    }
  }

  fun toggleAlumniMentorship(enabled: Boolean) {
    _uiState.update { state ->
      val current = state.currentUser ?: return@update state
      state.copy(
        currentUser = current.copy(isOpenToMentorship = enabled),
        snackbarMessage = if (enabled) {
          "Alumni mentorship availability enabled"
        } else {
          "Alumni mentorship availability paused"
        },
      )
    }
  }

  // --- Admin Console Actions ---
  fun openAdminDashboard() {
    if (!_uiState.value.canAccessAdminDashboard) {
      _uiState.update {
        it.copy(snackbarMessage = "Admin access requires server-verified RBAC authorization.")
      }
      return
    }
    _uiState.update { it.copy(isAdminDashboardOpen = true) }
  }

  fun closeAdminDashboard() {
    _uiState.update { it.copy(isAdminDashboardOpen = false) }
  }

  fun adminToggleUserStatus(userId: String) {
    _uiState.update { state ->
      var pendingDelta = 0
      val updatedUsers = state.adminUsers.map { record ->
        if (record.id != userId) {
          record
        } else {
          val nextStatus = when (record.status) {
            AdminAccountStatus.PENDING -> {
              pendingDelta = -1
              AdminAccountStatus.ACTIVE
            }
            AdminAccountStatus.ACTIVE -> AdminAccountStatus.SUSPENDED
            AdminAccountStatus.SUSPENDED -> AdminAccountStatus.ACTIVE
          }
          record.copy(status = nextStatus)
        }
      }
      state.copy(
        adminUsers = updatedUsers,
        adminMetrics = state.adminMetrics.copy(
          pendingVerifications = (state.adminMetrics.pendingVerifications + pendingDelta).coerceAtLeast(0)
        ),
        snackbarMessage = "Account status updated",
      )
    }
  }

  fun adminPublishBroadcast(title: String, body: String, category: UpdateCategory, priority: NotificationPriority) {
    val cleanTitle = title.trim()
    val cleanBody = body.trim()
    if (cleanTitle.isEmpty() || cleanBody.isEmpty()) return

    val newUpdate = CampusUpdate(
      id = "upd_adm_${System.currentTimeMillis()}",
      title = cleanTitle,
      body = cleanBody,
      authorName = "MITS Central Administration",
      authorRole = UserRole.ADMIN,
      departmentOrScope = "Central Broadcast • Official",
      category = category,
      timestampLabel = "Just now",
      isOfficial = true,
      ackCount = 1,
    )
    val newNotification = CampusNotification(
      id = "notif_adm_${System.currentTimeMillis()}",
      title = cleanTitle,
      message = cleanBody,
      category = NotificationCategory.ALERTS,
      priority = priority,
      timestampLabel = "Just now",
      isUnread = true,
    )

    viewModelScope.launch {
      repository.publishAdminBroadcast(cleanTitle, cleanBody, category, priority)
    }

    _uiState.update { state ->
      state.copy(
        updates = listOf(newUpdate) + state.updates,
        notifications = listOf(newNotification) + state.notifications,
        snackbarMessage = "Official broadcast published to Updates & Notifications",
      )
    }
  }

  fun adminResolveReport(reportId: String) {
    _uiState.update { state ->
      state.copy(
        adminReports = state.adminReports.map {
          if (it.id == reportId) it.copy(isResolved = true) else it
        },
        adminMetrics = state.adminMetrics.copy(
          openModerationReports = (state.adminMetrics.openModerationReports - 1).coerceAtLeast(0)
        ),
        snackbarMessage = "Moderation report resolved",
      )
    }
  }

  fun consumeSnackbar() {
    _uiState.update { it.copy(snackbarMessage = null) }
  }

  private fun refreshLiveDataFromAws() {
    viewModelScope.launch {
      repository.fetchChats("ALL")?.let { liveChats ->
        _uiState.update { it.copy(chats = liveChats) }
      }
      repository.fetchUpdates(UpdateCategory.ALL)?.let { liveUpdates ->
        _uiState.update { it.copy(updates = liveUpdates) }
      }
      repository.fetchCommunities()?.let { liveGroups ->
        _uiState.update { it.copy(communities = liveGroups) }
      }
      repository.fetchNotifications()?.let { liveNotifications ->
        _uiState.update { it.copy(notifications = liveNotifications) }
      }
    }
  }
}
