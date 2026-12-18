# Campus One – MITS Gwalior: Android API Compatibility Guide

This document defines the exact REST, S3, and Socket.IO / Engine.IO v4 contracts implemented in `campus-one-backend` to match the native Android client (`CampusOneApiService.kt`, `S3MediaUploadService.kt`, `NetworkModule.kt`, `AwsBackendConfig.kt`, `CognitoAuthService.kt`).

---

## 1. Base URL, Headers & Error Format

- **Local Android Emulator**: `http://10.0.2.2:5000/`
- **Production**: `https://<api-domain>/`
- **Authentication Header**: `Authorization: Bearer <Cognito-JWT>`
- **Android Interceptor Headers Allowed by CORS**:
  - `X-Cognito-Region`
  - `X-Cognito-Pool-Id`
  - `X-Cognito-Client-Id`
  - `X-S3-Media-Bucket`
  - `X-Idempotency-Key`
- **DTO Style**: All `/v1/...` endpoints return unwrapped **camelCase** JSON objects or arrays matching Moshi adapters in `CampusOneApiService.kt`.
- **Error Envelope**:
  ```json
  {
    "success": false,
    "message": "Human-readable error description",
    "error_code": "MACHINE_READABLE_CODE"
  }
  ```

---

## 2. Authentication & User Profile Endpoints

### `POST /v1/auth/initiate`
- **Auth**: Public (rate-limited)
- **Notes**: `requestedRole` is accepted structurally and **ignored**; the backend resolves eligibility strictly from `@mitsgwl.ac.in` (`STUDENT`), `@mitsgwalior.in` (`FACULTY`/`ALUMNI` verified via `trusted_role_records` or allowlist), and `admin_allowlist`. Unauthorized domains or unmapped `@mitsgwalior.in` accounts return **HTTP 403**.
- **Request**:
  ```json
  {
    "email": "aarav.cs23@mitsgwl.ac.in",
    "requestedRole": null
  }
  ```
- **Response (`200 OK`)**:
  ```json
  {
    "challengeName": "EMAIL_OTP",
    "session": "AYABe...",
    "isReturningUser": false,
    "allowedRoles": ["STUDENT"]
  }
  ```

### `POST /v1/auth/verify-email`
- **Auth**: Public (rate-limited)
- **Request**:
  ```json
  {
    "email": "aarav.cs23@mitsgwl.ac.in",
    "otpCode": "123456",
    "session": "AYABe..."
  }
  ```
- **Response (`200 OK`)**:
  ```json
  {
    "userId": "a1b2c3d4-...",
    "accessToken": "eyJraWQiOi...",
    "refreshToken": "eyJjdHkiOi...",
    "role": "STUDENT",
    "requiresOnboarding": true,
    "expiresAtEpochMs": 1797000000000
  }
  ```

### `POST /v1/auth/onboarding`
- **Auth**: Required (`Authorization: Bearer <Cognito-JWT>`)
- **Notes**: `requestedRole` is ignored; server retains authoritative PostgreSQL role.
- **Request**:
  ```json
  {
    "fullName": "Aarav Sharma",
    "requestedRole": "STUDENT",
    "department": "Computer Science & Engineering",
    "academicLabel": "B.Tech • 6th Semester",
    "institutionalId": "0901CS231042",
    "bio": "Android & Cloud enthusiast",
    "semester": "6th Semester",
    "batch": "2023-2027",
    "designation": "",
    "officeHours": "",
    "graduationYear": "",
    "currentCompanyRole": "",
    "isOpenToMentorship": false
  }
  ```
- **Response (`200 OK`)**: `UserProfileDto`

### `GET /v1/users/me`
- **Auth**: Required (`Authorization: Bearer <Cognito-JWT>`)
- **Response (`200 OK`)**:
  ```json
  {
    "id": "a1b2c3d4-...",
    "email": "aarav.cs23@mitsgwl.ac.in",
    "fullName": "Aarav Sharma",
    "role": "STUDENT",
    "department": "Computer Science & Engineering",
    "academicLabel": "B.Tech • 6th Semester",
    "institutionalId": "0901CS231042",
    "bio": "Android & Cloud enthusiast",
    "isVerified": true,
    "isOnline": true,
    "semester": "6th Semester",
    "batch": "2023-2027",
    "designation": "",
    "officeHours": "",
    "graduationYear": "",
    "currentCompanyRole": "",
    "isOpenToMentorship": false
  }
  ```

### `PUT /v1/users/me`
- **Auth**: Required (`Authorization: Bearer <Cognito-JWT>`)
- **Request**: `UserProfileDto`
- **Security**: Rejects any attempt to change `role` with **HTTP 403 (`ROLE_MODIFICATION_FORBIDDEN`)** and ignores `id`, `email`, and `isVerified`.
- **Response (`200 OK`)**: Updated `UserProfileDto`

---

## 3. Chats & Messaging Endpoints

### `GET /v1/chats?filter=ALL|UNREAD|ARCHIVED`
- **Auth**: Required (`Authorization: Bearer <Cognito-JWT>`)
- **Response (`200 OK`)**:
  ```json
  [
    {
      "id": "c7e2f4a1-...",
      "participantId": "u2d9a8b0-...",
      "participantName": "Dr. Anurag Verma",
      "participantRole": "FACULTY",
      "participantDepartment": "Computer Science & Engineering",
      "lastMessage": "Lab viva starts at 2 PM.",
      "timestampLabel": "2:15 PM",
      "unreadCount": 1,
      "isPinned": true,
      "isArchived": false,
      "isOnline": true
    }
  ]
  ```

### `GET /v1/chats/{chatId}/messages`
- **Auth**: Required (`Authorization: Bearer <Cognito-JWT>`) + verified chat membership (**403** if not a member)
- **Optional Pagination Query**: `?cursor=<messageId>&limit=50` (returns `X-Next-Cursor` response header when older messages exist)
- **Response (`200 OK`)**:
  ```json
  [
    {
      "id": "m1...",
      "chatId": "c7e2f4a1-...",
      "senderId": "u2d9a8b0-...",
      "senderName": "Dr. Anurag Verma",
      "body": "Please upload the project synopsis PDF.",
      "timestampLabel": "2:14 PM",
      "isFromMe": false,
      "status": "READ",
      "attachmentLabel": "Synopsis_Template.pdf",
      "attachmentType": "PDF",
      "voiceDurationSec": null
    }
  ]
  ```

### `POST /v1/chats/{chatId}/messages`
- **Auth**: Required (`Authorization: Bearer <Cognito-JWT>`) + verified chat membership
- **Request**:
  ```json
  {
    "body": "Uploaded our team synopsis!",
    "s3AttachmentKey": "chat-media/<userId>/<uuid>-synopsis.pdf",
    "attachmentLabel": "Team12_Synopsis.pdf",
    "attachmentType": "PDF",
    "voiceDurationSec": null
  }
  ```
- **Response (`201 Created`)**: `ChatMessageDto` (also emits Socket.IO `message:new` to chat members).

---

## 4. AWS S3 Pre-Signed Upload Endpoint

### `POST /v1/media/presign-upload`
- **Auth**: Required (`Authorization: Bearer <Cognito-JWT>`)
- **Security**: Client-supplied `bucket` is ignored; server signs strictly against `AWS_S3_MEDIA_BUCKET` (`campus-one-mits-media-dev` in `ap-southeast-2`), validates MIME type + file extension, and strips path traversal.
- **Request**:
  ```json
  {
    "fileName": "campus_note.pdf",
    "contentType": "application/pdf",
    "scope": "chat-media",
    "bucket": "ignored-client-value"
  }
  ```
- **Response (`200 OK`)**:
  ```json
  {
    "uploadUrl": "https://campus-one-mits-media-dev.s3.ap-southeast-2.amazonaws.com/...",
    "objectKey": "chat-media/<userId>/<uuid>-campus_note.pdf",
    "expiresInSeconds": 300
  }
  ```

---

## 5. Campus Updates, Communities & Notifications

### `GET /v1/updates?category=ALL|BRANCH|FACULTY|CENTRAL`
- **Auth**: Required (`Authorization: Bearer <Cognito-JWT>`)
- **Response (`200 OK`)**:
  ```json
  [
    {
      "id": "upd-...",
      "title": "End-Semester Practical Schedule",
      "body": "All CSE 6th semester lab exams begin Monday.",
      "authorName": "MITS Central Administration",
      "authorRole": "ADMIN",
      "departmentOrScope": "Central Broadcast • Official",
      "category": "CENTRAL",
      "timestampLabel": "Just now",
      "isOfficial": true,
      "attachmentTitle": null,
      "ackCount": 42
    }
  ]
  ```

### `GET /v1/communities`
- **Auth**: Required (`Authorization: Bearer <Cognito-JWT>`)
- **Response (`200 OK`)**:
  ```json
  [
    {
      "id": "comm-...",
      "name": "MITS CSE 2023-27 Batch",
      "description": "Official CSE batch collaboration group.",
      "categoryTag": "Batch",
      "visibility": "PUBLIC",
      "memberCount": 148,
      "isJoined": true,
      "isPendingRequest": false,
      "canManage": false,
      "unreadPosts": 3,
      "leadName": "Dr. Anurag Verma"
    }
  ]
  ```

### `POST /v1/communities/{communityId}/join`
- **Auth**: Required (`Authorization: Bearer <Cognito-JWT>`)
- **Behavior**: Enforces eligibility checks and prevents duplicate membership (**HTTP 409** if already joined or pending). `PUBLIC` joins immediately (`isJoined: true`); `PRIVATE` creates a pending request (`isPendingRequest: true`).
- **Response (`200 OK`)**: Updated `CommunityGroupDto`

### `GET /v1/notifications`
- **Auth**: Required (`Authorization: Bearer <Cognito-JWT>`) — strictly scoped to authenticated user
- **Response (`200 OK`)**:
  ```json
  [
    {
      "id": "notif-...",
      "title": "End-Semester Practical Schedule",
      "message": "All CSE 6th semester lab exams begin Monday.",
      "category": "ALERTS",
      "priority": "HIGH",
      "timestampLabel": "Just now",
      "isUnread": true,
      "actionCommunityId": null
    }
  ]
  ```

### `POST /v1/notifications/read-all`
- **Auth**: Required (`Authorization: Bearer <Cognito-JWT>`)
- **Response (`204 No Content`)**: Marks all unread notifications belonging to the authenticated user as read.

---

## 6. Admin Controls (`/v1/admin/*`)

All `/v1/admin/*` routes enforce `authenticate` + `authorizeRoles('ADMIN')` (PostgreSQL-backed RBAC) and write entries to `admin_audit_logs`.

- `POST /v1/admin/announcements`:
  - **Request**: `{ "title": "...", "body": "...", "category": "CENTRAL", "priority": "HIGH" }`
  - **Response (`201 Created`)**: `CampusUpdateDto` (also fans out `COLLEGE_ALERT` notifications and emits Socket.IO `alert:official`).
- `GET /v1/admin/users`: List users with role/status filtering.
- `PATCH /v1/admin/users/{userId}/verification`: Verify, suspend, or assign Faculty/Alumni eligibility (self-modification blocked with **403**).
- `GET /v1/admin/allowlist`, `POST /v1/admin/allowlist`, `DELETE /v1/admin/allowlist/{entryId}`: Manage `admin_allowlist` and `trusted_role_records` (self-removal blocked with **403**).
- `GET /v1/admin/audit-logs`: Retrieve sensitive administrative action audit trail.

---

## 7. Socket.IO / Engine.IO v4 Real-Time Protocol

- **Endpoint**: `/socket.io/?EIO=4&transport=websocket`
- **Handshake Authentication**: `Authorization: Bearer <Cognito-Access-or-ID-JWT>`
- **Engine.IO v4 Framing** (matching `NetworkModule.kt`):
  - Server sends `"0{...}"` on WebSocket open; client sends `"40"`; server responds `"40{...}"`.
  - Server sends `"2"` heartbeat ping; client responds `"3"`.
  - Events use `"42[\"<eventName>\", <jsonPayload>]"` frames.
- **Supported Events**:
  - `message:new` (Server → Client): `{ "chatId", "senderName", "body", "id", "senderId", "timestampLabel", "status", "attachmentLabel", "attachmentType", "voiceDurationSec" }`
  - `typing:status` (Bidirectional): Client emits `{ "chatId", "isTyping" }`; Server verifies chat membership and broadcasts `{ "chatId", "isTyping", "userId" }`
  - `message:read` (Bidirectional): Client emits `{ "chatId", "messageId" }`; Server updates `message_reads` & `messages.status = READ` and broadcasts `{ "chatId", "messageId", "readByUserId" }`
  - `presence:update` (Server → Client): `{ "userId", "isOnline" }`
  - `alert:official` (Server → Client): `{ "title", "message", "category", "priority" }`
  - `webrtc:signal` (Bidirectional): Client emits `{ "targetUserId", "signalType": "offer"|"answer"|"ice-candidate"|"call-end", "payload" }`; Server validates authorization & payload size (`<= 64 KB`), sets `fromUserId` strictly from authenticated socket user, and relays `{ "fromUserId", "signalType", "payload" }` exclusively to `user:<targetUserId>`.

---

## 8. Stage 1 Backward Compatibility (`/api/*`)

All Stage 1 routes remain active and untouched:
- `GET /api/health`
- `POST /api/auth/verify-user`
- `POST /api/users/setup-profile`
- `GET /api/users/me`
