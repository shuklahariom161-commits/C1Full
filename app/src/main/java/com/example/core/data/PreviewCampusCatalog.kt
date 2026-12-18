package com.example.core.data

import com.example.core.model.AttachmentType
import com.example.core.model.AdminAccountStatus
import com.example.core.model.AdminMetrics
import com.example.core.model.AdminReportItem
import com.example.core.model.AdminUserRecord
import com.example.core.model.CampusNotification
import com.example.core.model.CampusStatusStory
import com.example.core.model.CampusUpdate
import com.example.core.model.ChatMessage
import com.example.core.model.ChatThread
import com.example.core.model.CommunityGroup
import com.example.core.model.CommunityVisibility
import com.example.core.model.MessageStatus
import com.example.core.model.NotificationCategory
import com.example.core.model.NotificationPriority
import com.example.core.model.PrivacySettings
import com.example.core.model.UpdateCategory
import com.example.core.model.UserProfile
import com.example.core.model.UserRole

object PreviewCampusCatalog {

  fun profileForRole(role: UserRole): UserProfile = when (role) {
    UserRole.STUDENT -> UserProfile(
      id = "usr_stu_0901cs231045",
      email = "aarav.sharma@mitsgwl.ac.in",
      fullName = "Aarav Sharma",
      role = UserRole.STUDENT,
      department = "Computer Science & Engineering",
      academicLabel = "B.Tech • 6th Semester (2023–27)",
      institutionalId = "0901CS231045",
      bio = "Systems & Android Lead at MITS Gwalior • Competitive Programming & Distributed Backends.",
      isVerified = true,
      isOnline = true,
      semester = "6th Semester",
      batch = "2023–2027",
    )
    UserRole.FACULTY -> UserProfile(
      id = "usr_fac_dr_verma",
      email = "r.verma@mitsgwalior.in",
      fullName = "Dr. Rajeshwar Verma",
      role = UserRole.FACULTY,
      department = "Computer Science & Engineering",
      academicLabel = "Associate Professor • Academic Coordinator",
      institutionalId = "FAC-CSE-0142",
      bio = "Teaching Cloud Architecture, DBMS & Software Engineering at MITS Gwalior.",
      isVerified = true,
      isOnline = true,
      designation = "Associate Professor",
      officeHours = "Mon–Fri • 2:30 PM – 4:30 PM (Cabin C-204)",
    )
    UserRole.ALUMNI -> UserProfile(
      id = "usr_alu_ananya_2021",
      email = "ananya.tiwari@mitsgwl.in",
      fullName = "Ananya Tiwari",
      role = UserRole.ALUMNI,
      department = "Information Technology",
      academicLabel = "Class of 2021 • Senior SDE, Bengaluru",
      institutionalId = "0901IT171019",
      bio = "MITS Gwalior Alumna mentoring final-year students on system design & placements.",
      isVerified = true,
      isOnline = true,
      graduationYear = "Class of 2021",
      currentCompanyRole = "Senior SDE • Cloud Platforms, Bengaluru",
      isOpenToMentorship = true,
    )
    UserRole.ADMIN -> UserProfile(
      id = "usr_adm_rbac_preview",
      email = "campus.admin@mitsgwalior.in",
      fullName = "MITS Central Console (Preview)",
      role = UserRole.ADMIN,
      department = "Directorate & IT Cell",
      academicLabel = "Institute Governance • RBAC Preview",
      institutionalId = "ADM-MITS-001",
      bio = "UI layout preview of the server-gated Admin Console. Production access is enforced exclusively via AWS Cognito groups.",
      isVerified = true,
      isOnline = true,
      designation = "Authorized Institute Administrator",
    )
  }

  fun initialChats(): List<ChatThread> = listOf(
    ChatThread(
      id = "chat_1",
      participantId = "usr_fac_dr_verma",
      participantName = "Dr. Rajeshwar Verma",
      participantRole = UserRole.FACULTY,
      participantDepartment = "CSE Department",
      lastMessage = "Please upload the Minor Project synopsis PDF before 5:00 PM.",
      timestampLabel = "10:42 AM",
      unreadCount = 2,
      isPinned = true,
      isOnline = true,
      lastMessageStatus = MessageStatus.DELIVERED,
    ),
    ChatThread(
      id = "chat_2",
      participantId = "usr_stu_priya",
      participantName = "Priya Rathore",
      participantRole = UserRole.STUDENT,
      participantDepartment = "CSE • Sem 6",
      lastMessage = "Shared the DBMS normalization notes in the study channel!",
      timestampLabel = "09:18 AM",
      unreadCount = 1,
      isPinned = true,
      isOnline = true,
      lastMessageStatus = MessageStatus.READ,
    ),
    ChatThread(
      id = "chat_3",
      participantId = "usr_alu_ananya",
      participantName = "Ananya Tiwari (2021)",
      participantRole = UserRole.ALUMNI,
      participantDepartment = "IT Alumni Mentor",
      lastMessage = "Happy to review your resume this Saturday at 7 PM.",
      timestampLabel = "Yesterday",
      unreadCount = 0,
      isOnline = false,
      lastMessageStatus = MessageStatus.READ,
    ),
    ChatThread(
      id = "chat_4",
      participantId = "usr_stu_kabir",
      participantName = "Kabir Bhadoria",
      participantRole = UserRole.STUDENT,
      participantDepartment = "ECE • Sem 6",
      lastMessage = "Are we meeting at the Diamond Jubilee Hall for the hackathon?",
      timestampLabel = "Yesterday",
      unreadCount = 0,
      isOnline = true,
      lastMessageStatus = MessageStatus.READ,
    ),
    ChatThread(
      id = "chat_5",
      participantId = "usr_stu_rohan",
      participantName = "Rohan Tomar",
      participantRole = UserRole.STUDENT,
      participantDepartment = "Mechanical • Sem 4",
      lastMessage = "Archived workshop schedule from last semester.",
      timestampLabel = "Dec 04",
      unreadCount = 0,
      isArchived = true,
      isOnline = false,
      lastMessageStatus = MessageStatus.READ,
    ),
  )

  fun initialMessages(): Map<String, List<ChatMessage>> = mapOf(
    "chat_1" to listOf(
      ChatMessage(
        id = "m_101",
        chatId = "chat_1",
        senderId = "usr_fac_dr_verma",
        senderName = "Dr. Rajeshwar Verma",
        body = "Good morning Aarav. Did your team finalize the architecture diagram for Campus One?",
        timestampLabel = "10:35 AM",
        isFromMe = false,
      ),
      ChatMessage(
        id = "m_102",
        chatId = "chat_1",
        senderId = "me",
        senderName = "You",
        body = "Yes sir! We separated the AWS Cognito auth layer, PostgreSQL API gateway, and Socket.IO messaging.",
        timestampLabel = "10:39 AM",
        isFromMe = true,
        status = MessageStatus.READ,
      ),
      ChatMessage(
        id = "m_103",
        chatId = "chat_1",
        senderId = "usr_fac_dr_verma",
        senderName = "Dr. Rajeshwar Verma",
        body = "Please upload the Minor Project synopsis PDF before 5:00 PM.",
        timestampLabel = "10:42 AM",
        isFromMe = false,
        attachmentLabel = "Minor_Project_Template_2026.pdf",
        attachmentType = AttachmentType.PDF,
      ),
    ),
    "chat_2" to listOf(
      ChatMessage(
        id = "m_201",
        chatId = "chat_2",
        senderId = "me",
        senderName = "You",
        body = "Hey Priya, do you have yesterday's BCNF decomposition examples?",
        timestampLabel = "09:10 AM",
        isFromMe = true,
        status = MessageStatus.READ,
      ),
      ChatMessage(
        id = "m_202",
        chatId = "chat_2",
        senderId = "usr_stu_priya",
        senderName = "Priya Rathore",
        body = "Shared the DBMS normalization notes in the study channel!",
        timestampLabel = "09:18 AM",
        isFromMe = false,
      ),
      ChatMessage(
        id = "m_203",
        chatId = "chat_2",
        senderId = "usr_stu_priya",
        senderName = "Priya Rathore",
        body = "Quick voice summary of unit 3 diagrams",
        timestampLabel = "09:19 AM",
        isFromMe = false,
        attachmentLabel = "Voice note",
        attachmentType = AttachmentType.VOICE_NOTE,
        voiceDurationSec = 18,
      ),
    ),
    "chat_3" to listOf(
      ChatMessage(
        id = "m_301",
        chatId = "chat_3",
        senderId = "usr_alu_ananya",
        senderName = "Ananya Tiwari",
        body = "Happy to review your resume this Saturday at 7 PM.",
        timestampLabel = "Yesterday",
        isFromMe = false,
      ),
    ),
    "chat_4" to listOf(
      ChatMessage(
        id = "m_401",
        chatId = "chat_4",
        senderId = "usr_stu_kabir",
        senderName = "Kabir Bhadoria",
        body = "Are we meeting at the Diamond Jubilee Hall for the hackathon?",
        timestampLabel = "Yesterday",
        isFromMe = false,
      ),
    ),
  )

  fun initialStories(): List<CampusStatusStory> = listOf(
    CampusStatusStory(
      id = "st_me",
      authorName = "My Status",
      authorRole = UserRole.STUDENT,
      department = "Tap to post campus update",
      caption = "Preparing for MITS TechFest 2026!",
      timeAgo = "Just now",
      isOwnStatus = true,
      isViewed = true,
    ),
    CampusStatusStory(
      id = "st_1",
      authorName = "CSE Dept",
      authorRole = UserRole.FACULTY,
      department = "Computer Science",
      caption = "AI & Cloud Lab open till 7:30 PM today for project demos.",
      timeAgo = "25m ago",
    ),
    CampusStatusStory(
      id = "st_2",
      authorName = "T&P Cell",
      authorRole = UserRole.ADMIN,
      department = "Placements",
      caption = "Pre-placement talk tomorrow at 11:00 AM in Seminar Hall A.",
      timeAgo = "1h ago",
    ),
    CampusStatusStory(
      id = "st_3",
      authorName = "Ananya T.",
      authorRole = UserRole.ALUMNI,
      department = "Class of 2021",
      caption = "Mock interview slots open for 6th & 8th semester students.",
      timeAgo = "3h ago",
      isViewed = true,
    ),
  )

  fun initialUpdates(): List<CampusUpdate> = listOf(
    CampusUpdate(
      id = "upd_1",
      title = "End-Semester Practical & Viva Examination Schedule (Dec 2026)",
      body = "All B.Tech & M.Tech departments have published lab evaluation slots. Carry your verified MITS ID card and approved lab record.",
      authorName = "Office of Controller of Examinations",
      authorRole = UserRole.ADMIN,
      departmentOrScope = "Central Notice • All Branches",
      category = UpdateCategory.CENTRAL,
      timestampLabel = "45 mins ago",
      isOfficial = true,
      attachmentTitle = "MITS_Exam_Timetable_Dec2026.pdf",
      ackCount = 342,
    ),
    CampusUpdate(
      id = "upd_2",
      title = "CSE 6th Sem: Cloud & Distributed Systems Lab Submission",
      body = "Upload your containerization architecture report and AWS Cognito integration schema on the department portal by Friday.",
      authorName = "Dr. Rajeshwar Verma",
      authorRole = UserRole.FACULTY,
      departmentOrScope = "Faculty Update • CSE",
      category = UpdateCategory.FACULTY,
      timestampLabel = "2 hours ago",
      isOfficial = true,
      ackCount = 89,
    ),
    CampusUpdate(
      id = "upd_3",
      title = "Smart India Hackathon Internal Screening Round — MITS Gwalior",
      body = "CSE & IT teams shortlisted for round 2 will present prototypes in the Innovation & Incubation Center starting 2:00 PM.",
      authorName = "CSE Innovation Cell",
      authorRole = UserRole.STUDENT,
      departmentOrScope = "Branch Update • CSE / IT",
      category = UpdateCategory.BRANCH,
      timestampLabel = "Today, 08:30 AM",
      isOfficial = false,
      attachmentTitle = "Shortlisted_Teams_SIH26.pdf",
      ackCount = 156,
    ),
    CampusUpdate(
      id = "upd_4",
      title = "IT 6th Sem: Operating Systems & AWS Microservices Viva Slots",
      body = "Batch B1 & B2 viva schedule is posted. Bring your deployed API contract documentation and database ER schema.",
      authorName = "Prof. Neha Deshmukh",
      authorRole = UserRole.FACULTY,
      departmentOrScope = "Faculty Update • IT",
      category = UpdateCategory.FACULTY,
      timestampLabel = "5 hours ago",
      isOfficial = true,
      ackCount = 74,
    ),
    CampusUpdate(
      id = "upd_5",
      title = "Central Library Extended Hours During Assessment Week",
      body = "The Central Library & Digital Reading Room will remain open until 11:00 PM from Monday through Saturday.",
      authorName = "MITS Central Administration",
      authorRole = UserRole.ADMIN,
      departmentOrScope = "Central Update • Campus Wide",
      category = UpdateCategory.CENTRAL,
      timestampLabel = "Yesterday",
      isOfficial = true,
      ackCount = 418,
    ),
  )

  fun initialCommunities(): List<CommunityGroup> = listOf(
    CommunityGroup(
      id = "grp_1",
      name = "MITS CSE 2023–27 Official",
      description = "Official CSE batch channel for timetables, syllabus circulars, and peer Q&A.",
      categoryTag = "Department",
      visibility = CommunityVisibility.PRIVATE,
      memberCount = 248,
      isJoined = true,
      canManage = false,
      unreadPosts = 4,
      leadName = "Dr. Rajeshwar Verma",
    ),
    CommunityGroup(
      id = "grp_it_batch",
      name = "MITS IT 2023–27 Batch Hub",
      description = "Official Information Technology batch group for lab announcements, project reviews, and study resources.",
      categoryTag = "Department",
      visibility = CommunityVisibility.PRIVATE,
      memberCount = 196,
      isJoined = true,
      canManage = false,
      unreadPosts = 2,
      leadName = "Prof. Neha Deshmukh",
    ),
    CommunityGroup(
      id = "grp_2",
      name = "MITS Developer & Open Source Guild",
      description = "Android, Web, Cloud & Competitive Programming builders across all branches.",
      categoryTag = "Tech Club",
      visibility = CommunityVisibility.PUBLIC,
      memberCount = 612,
      isJoined = true,
      canManage = true,
      unreadPosts = 12,
      leadName = "Aarav Sharma",
    ),
    CommunityGroup(
      id = "grp_3",
      name = "MITS Alumni Mentorship Network",
      description = "Connect with MITS Gwalior graduates for referrals, mock interviews, and career guidance.",
      categoryTag = "Alumni",
      visibility = CommunityVisibility.PUBLIC,
      memberCount = 1140,
      isJoined = false,
      leadName = "Ananya Tiwari",
    ),
    CommunityGroup(
      id = "grp_4",
      name = "Training & Placement Cell — Batch 2027",
      description = "Verified campus drive alerts, aptitude prep sessions, and company JDs.",
      categoryTag = "Placements",
      visibility = CommunityVisibility.PRIVATE,
      memberCount = 530,
      isJoined = false,
      leadName = "T&P Office",
    ),
    CommunityGroup(
      id = "grp_5",
      name = "Robotics & Embedded Systems Lab",
      description = "ROS2, drone telemetry, and hardware prototyping discussions.",
      categoryTag = "Research",
      visibility = CommunityVisibility.PUBLIC,
      memberCount = 194,
      isJoined = false,
      leadName = "Prof. S. Kulshrestha",
    ),
  )

  fun initialNotifications(): List<CampusNotification> = listOf(
    CampusNotification(
      id = "notif_1",
      title = "Important College Alert: Exam Admit Cards Live",
      message = "Verify your enrolled subjects and lab batch details before 15 Dec.",
      category = NotificationCategory.ALERTS,
      priority = NotificationPriority.CRITICAL,
      timestampLabel = "18m ago",
      isUnread = true,
    ),
    CampusNotification(
      id = "notif_2",
      title = "Community Invitation: Training & Placement Cell",
      message = "T&P Coordinator invited you to join Batch 2027 Verified Placement Updates.",
      category = NotificationCategory.INVITES,
      priority = NotificationPriority.HIGH,
      timestampLabel = "1h ago",
      isUnread = true,
      actionCommunityId = "grp_4",
    ),
    CampusNotification(
      id = "notif_3",
      title = "System Announcement: AWS Cognito Security Ready",
      message = "College email domain enforcement (@mitsgwl.ac.in & @mitsgwalior.in) active.",
      category = NotificationCategory.SYSTEM,
      priority = NotificationPriority.NORMAL,
      timestampLabel = "Yesterday",
      isUnread = false,
    ),
    CampusNotification(
      id = "notif_4",
      title = "Faculty Update Posted in CSE 2023–27",
      message = "Dr. Rajeshwar Verma attached Minor Project Template 2026.",
      category = NotificationCategory.ALERTS,
      priority = NotificationPriority.NORMAL,
      timestampLabel = "2 days ago",
      isUnread = false,
    ),
  )

  fun initialAdminMetrics(): AdminMetrics = AdminMetrics(
    totalVerifiedUsers = 4820,
    activeStudents = 4150,
    verifiedFaculty = 264,
    registeredAlumni = 406,
    activeCommunities = 42,
    pendingVerifications = 19,
    openModerationReports = 3,
  )

  fun initialAdminUsers(): List<AdminUserRecord> = listOf(
    AdminUserRecord(
      id = "u_1",
      fullName = "Aarav Sharma",
      email = "aarav.sharma@mitsgwl.ac.in",
      role = UserRole.STUDENT,
      department = "CSE",
      status = AdminAccountStatus.ACTIVE,
    ),
    AdminUserRecord(
      id = "u_2",
      fullName = "Dr. Rajeshwar Verma",
      email = "r.verma@mitsgwalior.in",
      role = UserRole.FACULTY,
      department = "CSE",
      status = AdminAccountStatus.ACTIVE,
    ),
    AdminUserRecord(
      id = "u_3",
      fullName = "Ananya Tiwari",
      email = "ananya.tiwari@mitsgwl.ac.in",
      role = UserRole.ALUMNI,
      department = "IT",
      status = AdminAccountStatus.ACTIVE,
    ),
    AdminUserRecord(
      id = "u_4",
      fullName = "Neha Deshmukh",
      email = "neha.deshmukh@mitsgwalior.in",
      role = UserRole.FACULTY,
      department = "Architecture",
      status = AdminAccountStatus.PENDING,
    ),
    AdminUserRecord(
      id = "u_5",
      fullName = "Siddharth Jain",
      email = "siddharth.jain@mitsgwl.ac.in",
      role = UserRole.STUDENT,
      department = "Mechanical",
      status = AdminAccountStatus.PENDING,
    ),
  )

  fun initialAdminReports(): List<AdminReportItem> = listOf(
    AdminReportItem(
      id = "rep_1",
      targetTitle = "Unverified External Event Link in Public Group",
      reason = "External promotional link posted without Faculty Coordinator approval.",
      reportedBy = "Moderator • Tech Guild",
      timestampLabel = "35m ago",
    ),
    AdminReportItem(
      id = "rep_2",
      targetTitle = "Duplicate Batch Channel Request",
      reason = "Request to merge duplicate 'ECE 2024' community into official batch group.",
      reportedBy = "Prof. M. Sengupta",
      timestampLabel = "3h ago",
    ),
  )
}
