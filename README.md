# Campus One – MITS Gwalior

**Campus One – MITS Gwalior** is an exclusive institutional communication, messaging, and campus community platform built specifically for students, faculty, alumni, and administrators of **Madhav Institute of Technology & Science (MITS), Gwalior**.

The repository houses a complete **Native Android frontend** (Kotlin + Jetpack Compose + Material Design 3) and a **Node.js + TypeScript backend** backed by **PostgreSQL + Prisma**, **AWS Cognito**, **AWS S3**, and **Socket.IO**.

> **Documentation Scope & Integrity Note**
> Every architecture detail, dependency version, endpoint, schema table, and command in this README reflects the actual verified files in `/app` and `/campus-one-backend`. Unimplemented or UI-only layers (such as live WebRTC media PeerConnection transport and hardware voice recording) are explicitly marked **Partially Implemented** or **Planned**.

---

## Table of Contents

1. [Project Title and Introduction](#1-project-title-and-introduction)
2. [Project Vision & Institutional Scope](#2-project-vision--institutional-scope)
3. [Key Features Overview](#3-key-features-overview)
4. [Feature Status (Implemented / Partially Implemented / Planned)](#4-feature-status-implemented--partially-implemented--planned)
5. [High-Level System Architecture](#5-high-level-system-architecture)
6. [Technology Stack](#6-technology-stack)
7. [Android Frontend Documentation](#7-android-frontend-documentation)
8. [Backend Documentation](#8-backend-documentation)
9. [Project Folder Structure](#9-project-folder-structure)
10. [Database Schema & Prisma Documentation](#10-database-schema--prisma-documentation)
11. [Authentication & Authorization Rules](#11-authentication--authorization-rules)
12. [Environment Variables Reference](#12-environment-variables-reference)
13. [API Documentation (Stage 1 `/api` & Stage 2 `/v1`)](#13-api-documentation-stage-1-api--stage-2-v1)
14. [Real-Time Messaging & WebSocket / Socket.IO](#14-real-time-messaging--websocket--socketio)
15. [AWS Integration Guide (Cognito, S3, RDS & Deployment)](#15-aws-integration-guide-cognito-s3-rds--deployment)
16. [Prerequisites](#16-prerequisites)
17. [Backend Setup Guide](#17-backend-setup-guide)
18. [PostgreSQL & Prisma Setup Guide](#18-postgresql--prisma-setup-guide)
19. [Android Frontend Setup Guide](#19-android-frontend-setup-guide)
20. [Android Emulator Networking (`10.0.2.2` vs `localhost`)](#20-android-emulator-networking-10022-vs-localhost)
21. [Running Both Frontend and Backend Together](#21-running-both-frontend-and-backend-together)
22. [Testing & Verification Guide](#22-testing--verification-guide)
23. [Security Best Practices Implemented](#23-security-best-practices-implemented)
24. [CORS & Network Security Rules](#24-cors--network-security-rules)
25. [Production Deployment Guide (EC2 / RDS / Cognito / S3 / HTTPS)](#25-production-deployment-guide-ec2--rds--cognito--s3--https)
26. [Troubleshooting Guide](#26-troubleshooting-guide)
27. [Common Developer Mistakes to Avoid](#27-common-developer-mistakes-to-avoid)
28. [Important Note About Unused Firebase Dependencies](#28-important-note-about-unused-firebase-dependencies)
29. [Role Matrix (Student / Faculty / Alumni / Admin)](#29-role-matrix-student--faculty--alumni--admin)
30. [Data Validation & Input Sanitization](#30-data-validation--input-sanitization)
31. [Rate Limiting & Error Handling Standards](#31-rate-limiting--error-handling-standards)
32. [Scripts & Commands Reference](#32-scripts--commands-reference)
33. [Roadmap & Future Enhancements](#33-roadmap--future-enhancements)
34. [Contributing Guidelines](#34-contributing-guidelines)
35. [License & Ownership](#35-license--ownership)
36. [Acknowledgements](#36-acknowledgements)

---

## 1. Project Title and Introduction

**Campus One – MITS Gwalior** unifies campus messaging, official academic/administrative broadcasts, department and batch communities, institutional notifications, and role-aware identity profiles into a single verified ecosystem.

- **Android App Package ID:** `com.aistudio.campusone.mitsgw` (`namespace = "com.example"`)
- **Backend Service:** `campus-one-backend` (Express + TypeScript + Prisma + PostgreSQL + Socket.IO)
- **Identity Provider:** AWS Cognito (`USER_AUTH` / `EMAIL_OTP` + JWKS RS256 JWT verification)
- **Object Storage:** AWS S3 via server-generated pre-signed `PUT` URLs

---

## 2. Project Vision & Institutional Scope

Campus One combines the conversational speed of WhatsApp and the structured broadcast/community capabilities of Telegram while enforcing MITS Gwalior institutional boundaries:

- **Zero External Spam:** Only verified MITS domains (`@mitsgwl.ac.in`, `@mitsgwalior.in`, `@mitsgwl.in`) or allowlisted administrators can authenticate.
- **Zero-Trust Role Resolution:** Clients cannot self-assign or escalate roles (`STUDENT`, `FACULTY`, `ALUMNI`, `ADMIN`). Roles are resolved exclusively by the backend from verified Cognito claims and PostgreSQL/environment allowlists.
- **Role-Aware Campus Experience:** Students see enrollment/semester/batch attributes; Faculty see designation and office hours; Alumni see graduation year, company/role, and mentorship availability; Administrators receive protected moderation and official broadcast controls.

---

## 3. Key Features Overview

| Area | Capabilities in Repository |
| :--- | :--- |
| **Institutional Auth** | MITS domain validation, AWS Cognito `EMAIL_OTP` initiation & verification, Cognito JWT verification, first-time onboarding form, and role-aware profile setup. |
| **Chats (1-on-1 & Group)** | Searchable conversation list, All / Unread / Archived filters, pin/archive toggles, message bubbles (`SENDING`, `SENT`, `DELIVERED`, `READ` blue ticks), typing indicators, photo picker (`PickVisualMedia`), PDF/document picker (`OpenDocument`), and S3 attachment upload pipeline. |
| **Updates & Notices** | Campus status stories strip + categorized official and branch updates (`ALL`, `CENTRAL`, `FACULTY`, `BRANCH`) with acknowledgement counters. |
| **Communities** | Public & Private campus communities (e.g., CSE/IT batch groups, clubs), search, discover tab, join/pending request flow, and community creation. |
| **Notifications** | Categorized notifications (`ALL`, `UNREAD`, `ALERTS`, `INVITES`, `SYSTEM`) with priority badges (`NORMAL`, `HIGH`, `CRITICAL`), unread count tracking, read/read-all actions, and group invitation handling. |
| **You (Profile & Privacy)** | Role-aware profile fields, editable profile details, privacy toggles, alumni mentorship availability switch, Light/Dark/System theme persistence via DataStore, and Admin Console entry point. |
| **Admin Console** | RBAC-protected official broadcast publishing, user directory filtering, account verification/suspension controls, allowlist management, and immutable admin audit logs. |
| **Offline UI Preview Fallback** | Automatic offline preview fallback using `PreviewCampusCatalog` when local dev `apiBaseUrl` (`localhost`, `10.0.2.2`, `127.0.0.1`) is unreachable or when backend `.env` placeholders are unconfigured. |

---

## 4. Feature Status (Implemented / Partially Implemented / Planned)

| Feature | Android Frontend (`/app`) | Backend (`/campus-one-backend`) | Overall Status | Notes |
| :--- | :--- | :--- | :--- | :--- |
| **College Domain Validation (`@mitsgwl.ac.in`, `@mitsgwalior.in`, `@mitsgwl.in`)** | Implemented | Implemented | **Implemented** | Enforced both in Kotlin UI (`UserRole`) and backend `roleResolver.service.ts`. |
| **AWS Cognito `EMAIL_OTP` + JWT Verification** | Implemented | Implemented | **Implemented** | Backend supports both direct Cognito JWT verification (`/api/*`) and Cognito OTP proxy (`/v1/auth/*`). |
| **Stage 1 Baseline Endpoints (`/api/health`, `/api/auth/verify-user`, `/api/users/setup-profile`, `/api/users/me`)** | N/A (Backend spec) | Implemented | **Implemented** | Preserved with strict `snake_case` envelopes; verified by automated backend tests with mocked Prisma/Cognito. |
| **Role-Based Access Control (`STUDENT`, `FACULTY`, `ALUMNI`, `ADMIN`)** | Implemented (UI & Admin gating) | Implemented (DB + JWT middleware) | **Implemented** | Client `requestedRole` is ignored; backend assigns role exclusively. |
| **Stage 2 REST API (`/v1/*`) & Prisma PostgreSQL Schema** | Partially wired | Implemented | **Partially Implemented** | Backend implements full `/v1/*` routes & SQL migrations (`sql/001_*`, `sql/002_*`). Android calls auth, onboarding, `GET` feeds, `sendMessage`, and `publishAdminBroadcast`; local mutations like `togglePinChat`, `toggleArchiveChat`, `postMyStatus`, `toggleJoinCommunity`, `markNotificationRead`, `updateUserProfile`, and `adminToggleUserStatus` currently mutate ViewModel state locally. |
| **Real-Time Socket.IO / Engine.IO v4 Messaging & Presence** | Partially Implemented | Implemented | **Partially Implemented** | Backend (`src/socket/index.ts`) implements full Socket.IO v4 auth, rooms, presence, read receipts, typing, alerts, and WebRTC signaling. Android `RealtimeSocketClient` connects via OkHttp WebSocket and emits `RealtimeEvent`s, and `CampusOneViewModel` observes `connectionState`, while incoming `events` collection into live chat threads/typing state is not yet wired in `CampusOneViewModel`. |
| **S3 Pre-Signed Media Uploads (Images / PDFs)** | Implemented | Implemented | **Implemented** | Backend generates 300s pre-signed `PutObjectCommand` URLs (`POST /v1/media/presign-upload`); Android `S3MediaUploadService` performs direct `PUT` to S3 before `POST /v1/chats/:chatId/messages`. |
| **Voice Note Recording & Audio Playback** | Partially Implemented (UI only) | Implemented (metadata & `VOICE_NOTE` type) | **Partially Implemented** | `ChatDetailScreen` renders a recording bar timer and animated waveform playback UI; hardware `MediaRecorder` / audio file capture is not wired yet. |
| **1-on-1 Audio / Video Calling (WebRTC)** | Partially Implemented (UI + signaling helper) | Implemented (WebRTC signaling relay) | **Partially Implemented** | `CallScreen.kt` provides call UI, mute/video/speaker/camera-switch toggles, PiP preview, and timer; backend relays `webrtc:signal` between authorized users. No native WebRTC media SDK (`org.webrtc` `PeerConnection`) is bundled yet. |
| **Live PostgreSQL Migration & AWS Runtime Deployment** | Config-ready (`.env`) | SQL & Prisma ready | **Planned** | Local environment tested with mocked Prisma/AWS SDK calls (`28/28` tests passing); live RDS/Cognito/S3 deployment requires target AWS infrastructure and database provisioning. |

---

## 5. High-Level System Architecture

```mermaid
flowchart TB
    subgraph Android["Native Android Client (Kotlin + Jetpack Compose)"]
        UI["Compose Material 3 Screens<br/>Auth, Chats, Updates, Communities, Notifications, You, Call, Admin"]
        VM["CampusOneViewModel<br/>(StateFlow + DataStore Preferences)"]
        REPO["CampusRepository"]
        RETRO["Retrofit + Moshi + OkHttp<br/>(AuthBearerInterceptor)"]
        WS["RealtimeSocketClient<br/>(OkHttp WebSocket Engine.IO v4)"]
        S3UP["S3MediaUploadService<br/>(Direct Pre-signed PUT)"]
        COGCLIENT["CognitoAuthService<br/>(Direct Cognito HTTP API)"]
    end

    subgraph AWS["AWS Cloud Services"]
        COGNITO["AWS Cognito User Pool<br/>(ap-southeast-2_7P6En4J0x)"]
        S3["AWS S3 Bucket<br/>(campus-one-mits-media-dev)"]
        RDS["PostgreSQL / Amazon RDS"]
    end

    subgraph Backend["campus-one-backend (Node.js + TypeScript + Express)"]
        MW["Helmet + CORS + Rate Limiter<br/>+ Cognito JWT Middleware + RBAC"]
        API1["Stage 1 Routes (/api/*)<br/>/health, /auth/verify-user, /users/*"]
        API2["Stage 2 Routes (/v1/*)<br/>/auth, /users, /chats, /media, /updates, /communities, /notifications, /admin"]
        SIO["Socket.IO v4 Server<br/>(chat rooms, typing, read receipts, presence, alerts, webrtc:signal)"]
        PRISMA["Prisma ORM"]
    end

    UI --> VM --> REPO
    REPO --> RETRO
    REPO --> WS
    REPO --> S3UP
    REPO --> COGCLIENT

    COGCLIENT -->|HTTPS InitiateAuth / OTP| COGNITO
    RETRO -->|HTTPS / HTTP REST + Bearer JWT| MW
    WS -->|WSS / WS /socket.io/?EIO=4| SIO
    S3UP -->|HTTPS Direct PUT| S3

    MW --> API1
    MW --> API2
    API1 --> PRISMA
    API2 --> PRISMA
    SIO --> PRISMA
    API2 -->|Pre-sign PutObject| S3
    MW -->|JWKS Verify / GetUser / OTP| COGNITO
    SIO -->|Verify Cognito JWT| COGNITO
    PRISMA -->|TCP 5432| RDS
```

---

## 6. Technology Stack

### Android Frontend (`/app`)

| Layer | Technology / Library | Version (from `gradle/libs.versions.toml`) |
| :--- | :--- | :--- |
| **Language** | Kotlin (JVM target 11) | `2.4.21` |
| **UI Toolkit** | Jetpack Compose BOM + Material 3 + Material Icons Extended | `2024.09.00` |
| **Build Toolchain** | Android Gradle Plugin (`agp`) + KSP | AGP `9.1.1`, KSP `2.3.14` |
| **SDK Levels** | `compileSdk = 36` (minor 1), `targetSdk = 36`, `minSdk = 24` | Android 7.0 – 16 |
| **Architecture & State** | Single-Activity (`MainActivity`), MVVM (`AndroidViewModel` + `StateFlow`) | Lifecycle `2.8.7` |
| **Navigation** | Jetpack Navigation Compose (`NavHost` + adaptive `NavigationBar`/`NavigationRail`) | `2.8.9` |
| **Networking** | Retrofit + OkHttp + HTTP Logging Interceptor | Retrofit `2.12.0`, OkHttp `4.10.0` |
| **JSON Serialization** | Moshi Kotlin + KSP Codegen (`@JsonClass(generateAdapter = true)`) | `1.15.2` |
| **Image Loading** | Coil Compose | `2.7.0` |
| **Local Preferences** | Jetpack DataStore Preferences | `1.1.7` |
| **Secrets Injection** | Google Secrets Gradle Plugin (`.env` / `.env.example` → `BuildConfig`) | `2.0.1` |
| **Concurrency** | Kotlin Coroutines (`kotlinx-coroutines-android`, `core`) | `1.10.2` |
| **Testing** | JUnit 4, Robolectric, Coroutines Test, Compose UI Test JUnit4 | JUnit `4.13.2`, Robolectric `4.16.1` |
| **Typography** | Local bundled `.ttf` fonts (`inter.ttf`, `plus_jakarta_sans.ttf`, `jetbrains_mono.ttf`) | Bundled in `res/font/` |

### Backend (`/campus-one-backend`)

| Layer | Technology / Package | Version (from `package.json`) |
| :--- | :--- | :--- |
| **Runtime** | Node.js (ESM `"type": "module"`) + TypeScript | TypeScript `5.8.2` |
| **Web Framework** | Express.js | `4.21.2` |
| **Database & ORM** | PostgreSQL + Prisma (`@prisma/client`, `prisma`) | `6.5.0` |
| **AWS Cognito & JWT** | `aws-jwt-verify` + `@aws-sdk/client-cognito-identity-provider` | `4.0.1` / `3.782.0` |
| **AWS S3 Storage** | `@aws-sdk/client-s3` + `@aws-sdk/s3-request-presigner` | `3.782.0` |
| **Real-Time** | Socket.IO (Engine.IO v4) | `4.8.1` |
| **Validation** | Zod | `3.24.2` |
| **Security Middleware** | `helmet`, `cors`, `express-rate-limit` | `8.1.0`, `2.8.5`, `7.5.0` |
| **Dev & Test Runner** | `tsx` + Node native `node:test` runner | `4.19.3` |

---

## 7. Android Frontend Documentation

### Entry Point & Adaptive Navigation
- **`MainActivity.kt`:** Calls `enableEdgeToEdge()` and renders `CampusOneApp()`.
- **`CampusOneApp.kt`:** Switches top-level shell state via `Crossfade` across `auth`, `call`, `admin`, and `main`. Inside `MainNavigationShell`, `BoxWithConstraints` switches dynamically at `maxWidth >= 600.dp`:
  - **Compact (`< 600.dp`):** Bottom Material 3 `NavigationBar` (hidden inside `ChatDetailScreen` on phones).
  - **Medium / Expanded (`>= 600.dp`):** Side `NavigationRail` with MITS branding and unread badges.
- **Navigation Tabs (`CampusRoutes`):** `chats`, `updates`, `communities`, `notifications`, `you`.

### Screens & UI Features
- **`AuthScreen.kt`:** 3-step authentication flow (`EmailEntry`, `EmailVerification` 6-digit OTP, `ProfileOnboarding` role-specific setup) plus an explicit UI Preview Mode trigger when backend configuration is absent or local dev API is offline.
- **`ChatsScreen.kt` & `ChatDetailScreen.kt`:** Searchable conversation list with `ALL` / `UNREAD` / `ARCHIVED` chips, pin/archive actions, message status icons (`SENDING`, `SENT`, `DELIVERED`, `READ` sky-blue ticks), animated typing indicator bubble, zero-permission `PickVisualMedia` photo picker, `OpenDocument` PDF/document picker, sample attachment shortcuts, and voice-note recording/playback bar UI.
- **`UpdatesScreen.kt`:** Campus status stories strip with status posting dialog + filterable announcements (`ALL`, `CENTRAL`, `FACULTY`, `BRANCH`) and acknowledgement counters.
- **`CommunitiesScreen.kt`:** Joined vs. Discover tabs, search, visibility indicators (`PUBLIC` / `PRIVATE`), join/pending request toggles, and new community modal.
- **`NotificationsScreen.kt`:** Filterable alerts (`ALL`, `UNREAD`, `ALERTS`, `INVITES`, `SYSTEM`), priority indicators, mark-read/read-all actions, and community invite accept/decline buttons.
- **`YouScreen.kt`:** Role-aware profile cards:
  - **Student:** Enrollment number, Branch, Semester, Batch, Verified badge.
  - **Faculty:** Department, Designation, Office hours, Faculty badge.
  - **Alumni:** Graduation year, Current company/role, Mentorship availability toggle.
  - **Admin / Preview:** Entry card for `AdminDashboardScreen`.
- **`CallScreen.kt`:** 1-on-1 Audio/Video call interface with pulsing avatar ring, encrypted signaling badge, local camera PiP box, mute/video/speaker/camera-switch controls, call timer, and `BackHandler`.
- **`AdminDashboardScreen.kt`:** Campus moderation metrics, official broadcast publisher (connected to `POST /v1/admin/announcements`), user verification/suspension directory, and moderation report resolution UI.

### Network & Persistence Layers
- **`AwsBackendConfig.kt`:** Reads `BuildConfig` fields (`AWS_API_BASE_URL`, `AWS_COGNITO_REGION`, `AWS_COGNITO_USER_POOL_ID`, `AWS_COGNITO_CLIENT_ID`, `SOCKET_IO_URL`, `AWS_S3_MEDIA_BUCKET`) and detects placeholders (`YOUR_*`) or local dev hosts (`localhost`, `10.0.2.2`, `127.0.0.1`).
- **`NetworkModule.kt`:** Configures Moshi, OkHttp (4s connect timeout for local dev / 15s for remote, `AuthBearerInterceptor` injecting `Authorization: Bearer <token>`, `X-Cognito-Region`, `X-Cognito-Pool-Id`, `X-Cognito-Client-Id`, `X-S3-Media-Bucket`), Retrofit `CampusOneApiService`, and `RealtimeSocketClient`.
- **`SessionPreferencesRepository.kt`:** Persists `theme_mode`, `last_verified_email`, and `preview_mode_active` locally via Jetpack DataStore (`campus_one_preferences`).

---

## 8. Backend Documentation

The backend (`campus-one-backend`) is an Express + TypeScript HTTP and Socket.IO server exposing two co-existing API surfaces:

1. **Stage 1 Baseline API (`/api/*`):**
   - `GET /api/health` (verifies PostgreSQL connectivity via `SELECT 1`)
   - `POST /api/auth/verify-user` (verifies Cognito JWT, resolves trusted institutional role, upserts PostgreSQL user + presence)
   - `POST /api/users/setup-profile` (completes `snake_case` role-aware onboarding, enforces Student enrollment & semester rules, rejects protected keys)
   - `GET /api/users/me` (returns sanitized `snake_case` user profile)
2. **Stage 2 Android-Compatible API (`/v1/*`):**
   - Matches `CampusOneApiService.kt` DTOs (`camelCase`, unwrapped JSON objects/arrays matching Retrofit models) across `/v1/auth/*`, `/v1/users/*`, `/v1/chats/*`, `/v1/media/presign-upload`, `/v1/updates`, `/v1/communities/*`, `/v1/notifications/*`, and `/v1/admin/*`.

For full field-by-field Android DTO mappings, see [`campus-one-backend/docs/ANDROID_API_COMPATIBILITY.md`](campus-one-backend/docs/ANDROID_API_COMPATIBILITY.md).

---

## 9. Project Folder Structure

```text
.
├── .env.example                                  # Android Secrets Gradle Plugin template
├── .gitignore
├── build.gradle.kts                              # Root Gradle build configuration
├── gradle.properties
├── metadata.json                                 # AI Studio platform metadata
├── settings.gradle.kts                           # Root project name ("Campus One") & modules
├── gradle/
│   └── libs.versions.toml                        # Central dependency version catalog
├── app/
│   ├── build.gradle.kts                          # Android app config, signing, Secrets plugin, dependencies
│   ├── proguard-rules.pro
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml               # INTERNET, ACCESS_NETWORK_STATE, networkSecurityConfig
│       │   ├── java/com/example/
│       │   │   ├── MainActivity.kt               # Edge-to-edge Compose entry point
│       │   │   ├── core/
│       │   │   │   ├── data/
│       │   │   │   │   ├── CampusRepository.kt   # Auth, REST, S3 upload, Socket.IO orchestration
│       │   │   │   │   ├── PreviewCampusCatalog.kt
│       │   │   │   │   └── SessionPreferencesRepository.kt
│       │   │   │   ├── model/DomainModels.kt     # UserRole, ChatThread, ChatMessage, CampusUpdate, etc.
│       │   │   │   └── network/
│       │   │   │       ├── AwsBackendConfig.kt
│       │   │   │       ├── CampusOneApiService.kt
│       │   │   │       ├── CognitoAuthService.kt
│       │   │   │       ├── NetworkModule.kt
│       │   │   │       └── S3MediaUploadService.kt
│       │   │   └── ui/
│       │   │       ├── CampusOneApp.kt           # Root shell + NavHost + adaptive bar/rail
│       │   │       ├── components/CampusComponents.kt
│       │   │       ├── screens/
│       │   │       │   ├── AdminDashboardScreen.kt
│       │   │       │   ├── AuthScreen.kt
│       │   │       │   ├── CallScreen.kt
│       │   │       │   ├── ChatDetailScreen.kt
│       │   │       │   ├── ChatsScreen.kt
│       │   │       │   ├── CommunitiesScreen.kt
│       │   │       │   ├── NotificationsScreen.kt
│       │   │       │   ├── UpdatesScreen.kt
│       │       │       │   └── YouScreen.kt
│       │   │       ├── state/CampusOneViewModel.kt
│       │   │       └── theme/                    # Color.kt, Theme.kt, Type.kt
│       │   └── res/
│       │       ├── drawable/
│       │       ├── font/                         # inter.ttf, plus_jakarta_sans.ttf, jetbrains_mono.ttf
│       │       ├── mipmap-*/                     # Custom adaptive launcher icons
│       │       ├── values/strings.xml
│       │       └── xml/network_security_config.xml
│       ├── test/java/com/example/
│       │   ├── ExampleUnitTest.kt
│       │   └── ExampleRobolectricTest.kt
│       └── androidTest/java/com/example/ExampleInstrumentedTest.kt
└── campus-one-backend/
    ├── .env.example                              # Backend environment template
    ├── README.md                                 # Backend-focused quick README
    ├── package.json
    ├── tsconfig.json
    ├── docs/
    │   └── ANDROID_API_COMPATIBILITY.md
    ├── prisma/
    │   └── schema.prisma                         # PostgreSQL schema (13 models, 10 enums)
    ├── sql/
    │   ├── 001_stage1_baseline.sql               # Idempotent baseline PostgreSQL DDL
    │   └── 002_stage2_campus_one_extensions.sql  # Idempotent Stage 2 PostgreSQL DDL
    ├── src/
    │   ├── app.ts                                # Express middleware & /api + /v1 router mounts
    │   ├── server.ts                             # HTTP server + Socket.IO + graceful shutdown
    │   ├── config/                               # cognito.ts, database.ts, env.ts, s3.ts
    │   ├── controllers/                          # Stage 1 + v1/ controllers
    │   ├── middleware/                           # authenticate.ts, authorize.ts, errorHandler.ts, rateLimiter.ts, validateRequest.ts
    │   ├── routes/                               # Stage 1 (index, auth, user) + v1/ routes
    │   ├── services/                             # auth, user, roleResolver + v1/ services
    │   ├── socket/                               # index.ts (Socket.IO v4) + realtimeBus.ts
    │   ├── types/express.d.ts
    │   └── utils/                                # ApiError.ts, ApiResponse.ts, emailValidation.ts, logger.ts, timeFormat.ts
    └── tests/
        ├── stage1.test.ts                        # 10 Stage 1 tests
        └── stage2.test.ts                        # 18 Stage 2 tests
```

---

## 10. Database Schema & Prisma Documentation

Defined in [`campus-one-backend/prisma/schema.prisma`](campus-one-backend/prisma/schema.prisma) and mirrored by idempotent PostgreSQL DDL scripts in `campus-one-backend/sql/`.

### Tables Summary

| Table (`@@map`) | Prisma Model | Purpose | Key Columns |
| :--- | :--- | :--- | :--- |
| `users` | `User` | Core institutional accounts | `id` (UUID), `cognito_sub` (unique), `email` (unique), `role`, `branch`, `semester`, `enrollment_no` (unique), `account_status`, `profile_completed`, `is_online` |
| `trusted_role_records` | `TrustedRoleRecord` | Official roster mapping (`@mitsgwalior.in` Faculty/Alumni) | `id`, `email` (unique), `assigned_role`, `department`, `is_active` |
| `admin_allowlist` | `AdminAllowlist` | Explicit DB-backed admin emails | `id`, `email` (unique), `added_by_user_id`, `is_active` |
| `admin_audit_logs` | `AdminAuditLog` | Immutable audit trail of admin actions | `id`, `actor_user_id`, `action`, `target_type`, `target_id`, `metadata` (JSON), `ip_address` |
| `user_presence` | `UserPresence` | Real-time connection & socket counter | `user_id` (PK/FK), `is_online`, `last_seen`, `active_socket_count` |
| `chats` | `Chat` | 1-on-1, group, or community conversations | `id`, `chat_type`, `name`, `department`, `created_by`, `last_message_at` |
| `chat_members` | `ChatMember` | Per-user chat membership & state | `chat_id`, `user_id`, `is_admin`, `is_pinned`, `is_archived`, `is_muted`, `last_read_message_id` |
| `messages` | `Message` | Text, media, PDF, and voice-note messages | `id`, `chat_id`, `sender_id`, `content`, `s3_attachment_key`, `media_type`, `voice_duration_sec`, `client_message_id`, `status` |
| `message_reads` | `MessageRead` | Per-user message read timestamps | `message_id`, `user_id`, `read_at` |
| `updates` | `CampusUpdate` | Campus stories & official/faculty/branch notices | `id`, `user_id`, `title`, `content`, `category`, `visibility`, `is_official`, `ack_count`, `expires_at` |
| `communities` | `Community` | Student/department/alumni communities | `id`, `name` (unique), `category_tag`, `visibility`, `lead_user_id`, `unread_posts` |
| `community_members` | `CommunityMember` | Joined/pending community memberships | `community_id`, `user_id`, `status` (`JOINED`/`PENDING`), `can_manage` |
| `notifications` | `Notification` | User alerts, invites, and system notices | `id`, `user_id`, `title`, `body`, `notification_type`, `category`, `priority`, `action_community_id`, `is_read` |

### Entity-Relationship Diagram

```mermaid
erDiagram
    users ||--o| user_presence : has
    users ||--o{ admin_audit_logs : performs
    users ||--o{ chats : creates
    users ||--o{ chat_members : joins
    chats ||--o{ chat_members : contains
    chats ||--o{ messages : stores
    users ||--o{ messages : sends
    messages ||--o{ message_reads : tracked_by
    users ||--o{ message_reads : reads
    users ||--o{ updates : publishes
    users ||--o{ communities : leads
    communities ||--o{ community_members : has
    users ||--o{ community_members : belongs_to
    users ||--o{ notifications : receives

    trusted_role_records {
        uuid id PK
        string email UK
        enum assigned_role
        boolean is_active
    }

    admin_allowlist {
        uuid id PK
        string email UK
        boolean is_active
    }
```

---

## 11. Authentication & Authorization Rules

Role determination is implemented on the backend in [`roleResolver.service.ts`](campus-one-backend/src/services/roleResolver.service.ts) and enforced across both `/api/*` and `/v1/*`:

1. **Administrator (`ADMIN`):** Granted **only** when the verified email matches `ADMIN_ALLOWLIST_EMAILS` in backend `.env` or an active row in the PostgreSQL `admin_allowlist` table. Never assigned by client payload.
2. **Trusted Roster (`trusted_role_records`):** Active rows in `trusted_role_records` override domain defaults (used to distinguish Faculty vs. Alumni on `@mitsgwalior.in` or grant specific institutional roles).
3. **Shared Faculty & Alumni Domain (`@mitsgwalior.in`):** Because Faculty and Alumni may share `@mitsgwalior.in`, role is **never** guessed from domain alone. The email must match `trusted_role_records`, `FACULTY_ALLOWLIST_EMAILS`, or `ALUMNI_ALLOWLIST_EMAILS`; otherwise the backend returns **HTTP 403 (`TRUSTED_ROLE_MAPPING_REQUIRED`)**.
4. **Student Domain (`@mitsgwl.ac.in`):** Assigned `STUDENT` automatically once Cognito verifies the token and `email_verified` is `true`.
5. **Alumni Legacy Domain (`@mitsgwl.in`):** Recognized by Android email validation (`UserRole.ALUMNI`) for UI initiation; on the backend, emails outside `@mitsgwl.ac.in` / `@mitsgwalior.in` require an active entry in `trusted_role_records` or `admin_allowlist` unless mapped in the trusted institutional directory.
6. **Unauthorized Domains:** Any non-MITS domain (e.g., `gmail.com`, `yahoo.com`) is rejected with **HTTP 403 (`UNAUTHORIZED_EMAIL_DOMAIN`)**.
7. **Account Suspension:** If `users.account_status == SUSPENDED`, REST requests via `requireActiveUser` and Socket.IO connections are rejected with **HTTP 403 (`ACCOUNT_SUSPENDED`)**.

### Authentication Sequence Diagram

```mermaid
sequenceDiagram
    actor User
    participant App as Android App
    participant API as Backend (/api or /v1)
    participant Cognito as AWS Cognito (ap-southeast-2)
    participant DB as PostgreSQL

    User->>App: Enter college email (e.g., student@mitsgwl.ac.in)
    App->>App: Validate MITS domain format
    App->>API: POST /v1/auth/initiate { email }
    API->>Cognito: InitiateAuth (USER_AUTH, EMAIL_OTP)
    Cognito-->>User: Sends 6-digit OTP email
    Cognito-->>API: Challenge Session
    API-->>App: { challengeName, session, isReturningUser, allowedRoles }

    User->>App: Enter 6-digit OTP
    App->>API: POST /v1/auth/verify-email { email, otpCode, session }
    API->>Cognito: RespondToAuthChallenge (EMAIL_OTP_CODE)
    Cognito-->>API: AccessToken, IdToken, RefreshToken
    API->>Cognito: Verify JWT (JWKS / GetUser)
    API->>DB: Lookup admin_allowlist & trusted_role_records
    API->>DB: Upsert user & user_presence (backend-assigned role)
    API-->>App: { userId, accessToken, role, requiresOnboarding }

    alt Stage 1 Direct Client Sync
        App->>API: POST /api/auth/verify-user (Authorization: Bearer <Cognito JWT>)
        API->>Cognito: Verify JWT + email_verified
        API->>DB: Sync user & return snake_case profile + role
    end

    alt First-Time User (requiresOnboarding = true)
        User->>App: Fill full_name, branch, semester, enrollment_no
        App->>API: POST /v1/auth/onboarding (or POST /api/users/setup-profile)
        API->>DB: Validate & update profile_completed = true
        API-->>App: Completed User Profile
    end
```

---

## 12. Environment Variables Reference

### Backend Environment Variables (`campus-one-backend/.env`)

Validated on startup with Zod in [`campus-one-backend/src/config/env.ts`](campus-one-backend/src/config/env.ts).

| Variable | Required | Stage 1 Dev Default / Example | Description |
| :--- | :--- | :--- | :--- |
| `PORT` | No | `5000` | Express & Socket.IO HTTP port (`1–65535`) |
| `NODE_ENV` | No | `development` | `development`, `test`, or `production` |
| `DATABASE_URL` | **Yes** | `postgresql://USER:PASSWORD@HOST:5432/campus_one` | PostgreSQL connection URI (`postgresql://` or `postgres://`) |
| `AWS_REGION` | No | `ap-southeast-2` | AWS region for Cognito & S3 SDK clients |
| `AWS_COGNITO_USER_POOL_ID` | **Yes** | `ap-southeast-2_7P6En4J0x` | AWS Cognito User Pool ID |
| `AWS_COGNITO_CLIENT_ID` | **Yes** | `17fc1cbtaap4t1pmanqhukap9` | AWS Cognito App Client ID |
| `AWS_S3_MEDIA_BUCKET` | **Yes** | `campus-one-mits-media-dev` | Target S3 bucket for pre-signed uploads |
| `CORS_ALLOWED_ORIGINS` | No | `http://localhost:3000,http://10.0.2.2:5000` | Comma-separated origins (wildcard `*` stripped) |
| `ADMIN_ALLOWLIST_EMAILS` | No | *(empty)* | Comma-separated admin emails |
| `FACULTY_ALLOWLIST_EMAILS` | No | *(empty)* | Comma-separated `@mitsgwalior.in` faculty overrides |
| `ALUMNI_ALLOWLIST_EMAILS` | No | *(empty)* | Comma-separated `@mitsgwalior.in` alumni overrides |

> **AWS Credentials Note:** Do **not** hardcode AWS access keys in `.env` or source files. The backend uses the standard AWS SDK v3 credential provider chain (IAM instance role on EC2/ECS, or local AWS CLI profile / environment chain during development).

### Android Frontend Environment Variables (`.env` / `.env.example`)

Injected into `BuildConfig` by the **Secrets Gradle Plugin** (`app/build.gradle.kts`).

| Variable | Template Placeholder in `.env.example` | Recommended Local Dev Value (Emulator) | Description |
| :--- | :--- | :--- | :--- |
| `AWS_API_BASE_URL` | `YOUR_AWS_API_BASE_URL` | `http://10.0.2.2:5000` | Backend REST base URL (`https://...` in prod) |
| `AWS_COGNITO_REGION` | `ap-south-1` *(template placeholder)* | `ap-southeast-2` | Must match your active Cognito User Pool region |
| `AWS_COGNITO_USER_POOL_ID` | `YOUR_COGNITO_USER_POOL_ID` | `ap-southeast-2_7P6En4J0x` | Cognito User Pool ID |
| `AWS_COGNITO_CLIENT_ID` | `YOUR_COGNITO_CLIENT_ID` | `17fc1cbtaap4t1pmanqhukap9` | Cognito App Client ID |
| `SOCKET_IO_URL` | `YOUR_SOCKET_IO_URL` | `http://10.0.2.2:5000` | Socket.IO base URL (`ws://` / `wss://` auto-mapped) |
| `AWS_S3_MEDIA_BUCKET` | `YOUR_S3_MEDIA_BUCKET` | `campus-one-mits-media-dev` | S3 media bucket identifier |

---

## 13. API Documentation (Stage 1 `/api` & Stage 2 `/v1`)

### A. Stage 1 Baseline Endpoints (`/api/*`)

All authenticated Stage 1 routes require `Authorization: Bearer <cognito-id-or-access-token>` and enforce `snake_case` JSON envelopes.

#### 1. `GET /api/health`
Checks service health and executes `SELECT 1` against PostgreSQL.

- **Auth:** Public
- **200 OK (Healthy):**
```json
{
  "success": true,
  "message": "Campus One API is healthy.",
  "status": "ok",
  "database": "connected",
  "timestamp": "2026-04-01T10:15:30.000Z"
}
```
- **503 Service Unavailable (DB unreachable):**
```json
{
  "success": false,
  "message": "Service is running but PostgreSQL is currently unreachable.",
  "status": "degraded",
  "database": "disconnected",
  "timestamp": "2026-04-01T10:15:30.000Z"
}
```

#### 2. `POST /api/auth/verify-user`
Verifies the Cognito JWT signature/claims, resolves the trusted institutional role on the backend, and creates or updates the user and `user_presence` row in PostgreSQL.

- **Auth:** `Authorization: Bearer <cognito-jwt>`
- **Rate Limit:** `authRateLimiter` (30 requests / 15 min)
- **Request Body:** None required (claims extracted strictly from verified JWT)
- **201 Created (New User) / 200 OK (Returning User):**
```json
{
  "success": true,
  "message": "Campus One account initialized. Please complete your profile setup.",
  "role": "STUDENT",
  "profile_completed": false,
  "is_new_user": true,
  "user": {
    "id": "b14a7c92-3c1a-4f19-a9f8-82914c991001",
    "email": "student@mitsgwl.ac.in",
    "full_name": null,
    "role": "STUDENT",
    "branch": null,
    "semester": null,
    "enrollment_no": null,
    "avatar_url": null,
    "bio": null,
    "designation": null,
    "office_hours": null,
    "graduation_year": null,
    "current_company_role": null,
    "is_open_to_mentorship": false,
    "profile_completed": false,
    "is_online": true,
    "last_seen": "2026-04-01T10:16:00.000Z",
    "created_at": "2026-04-01T10:16:00.000Z",
    "updated_at": "2026-04-01T10:16:00.000Z"
  }
}
```
- **Error Responses:**
  - `401 MISSING_BEARER_HEADER` / `INVALID_TOKEN`
  - `403 EMAIL_NOT_VERIFIED` / `UNAUTHORIZED_EMAIL_DOMAIN` / `TRUSTED_ROLE_MAPPING_REQUIRED` / `ACCOUNT_SUSPENDED`
  - `429 RATE_LIMIT_EXCEEDED`

#### 3. `POST /api/users/setup-profile`
Completes or updates first-time profile setup (`profile_completed = true`). Rejects protected fields (`role`, `cognito_sub`, `cognitoSub`, `id`, `email`, `profile_completed`, `profileCompleted`) with `400 VALIDATION_ERROR`. For `STUDENT`, `enrollment_no` and `semester` are mandatory.

- **Auth:** `Authorization: Bearer <cognito-jwt>`
- **Request Body:**
```json
{
  "full_name": "Aarav Sharma",
  "branch": "Computer Science & Engineering",
  "semester": "6th Semester",
  "enrollment_no": "0901CS231042",
  "bio": "Competitive programmer & Android builder at MITS",
  "avatar_url": "https://campus-one-mits-media-dev.s3.ap-southeast-2.amazonaws.com/avatars/user/photo.jpg"
}
```
- **200 OK:**
```json
{
  "success": true,
  "message": "User profile setup completed successfully.",
  "role": "STUDENT",
  "profile_completed": true,
  "user": {
    "id": "b14a7c92-3c1a-4f19-a9f8-82914c991001",
    "email": "student@mitsgwl.ac.in",
    "full_name": "Aarav Sharma",
    "role": "STUDENT",
    "branch": "Computer Science & Engineering",
    "semester": "6th Semester",
    "enrollment_no": "0901CS231042",
    "profile_completed": true
  }
}
```
- **Error Responses:**
  - `400 VALIDATION_ERROR` / `ENROLLMENT_NUMBER_REQUIRED` / `SEMESTER_REQUIRED`
  - `404 USER_NOT_INITIALIZED`
  - `409 ENROLLMENT_NO_TAKEN`

#### 4. `GET /api/users/me`
Fetches the authenticated user's profile from PostgreSQL.

- **Auth:** `Authorization: Bearer <cognito-jwt>`
- **200 OK:**
```json
{
  "success": true,
  "message": "Authenticated user profile fetched successfully.",
  "role": "STUDENT",
  "profile_completed": true,
  "user": {
    "id": "b14a7c92-3c1a-4f19-a9f8-82914c991001",
    "email": "student@mitsgwl.ac.in",
    "full_name": "Aarav Sharma",
    "role": "STUDENT",
    "branch": "Computer Science & Engineering",
    "semester": "6th Semester",
    "enrollment_no": "0901CS231042",
    "profile_completed": true,
    "is_online": true
  }
}
```
- **Error Responses:** `401 INVALID_TOKEN`, `404 USER_NOT_FOUND`

---

### B. Stage 2 Android-Compatible Endpoints (`/v1/*`)

All `/v1/*` routes return direct `camelCase` JSON matching `CampusOneApiService.kt` DTOs. Routes other than `/v1/auth/initiate` and `/v1/auth/verify-email` require `Authorization: Bearer <cognito-jwt>` + active account status.

| Domain | Method & Path | Description |
| :--- | :--- | :--- |
| **Auth** | `POST /v1/auth/initiate` | Validates MITS email & initiates Cognito `EMAIL_OTP` |
| **Auth** | `POST /v1/auth/verify-email` | Verifies OTP with Cognito, resolves role, upserts DB user, returns tokens |
| **Auth** | `POST /v1/auth/onboarding` | Completes role-aware onboarding; returns `UserProfileDto` |
| **Users** | `GET /v1/users/me` | Returns `UserProfileDto` for the authenticated user |
| **Users** | `PUT /v1/users/me` | Updates editable profile fields (server ignores protected `role`/`email`/`id`) |
| **Chats** | `GET /v1/chats?filter=ALL\|UNREAD\|ARCHIVED` | Lists user chats sorted by pinned & `lastMessageAt` |
| **Chats** | `POST /v1/chats` | Creates a 1-on-1 or group chat (`ONE_TO_ONE` / `GROUP`) |
| **Messages** | `GET /v1/chats/:chatId/messages` | Returns chat messages (supports cursor pagination via query) |
| **Messages** | `POST /v1/chats/:chatId/messages` | Persists message (supports `clientMessageId` idempotency) & emits `message:new` |
| **Messages** | `POST /v1/chats/:chatId/messages/:messageId/read` | Marks message read & emits `message:read` |
| **Media** | `POST /v1/media/presign-upload` | Validates MIME/extension/scope (`chat-media`, `avatars`, `updates`, `communities`) & returns 300s S3 `PutObject` URL |
| **Updates** | `GET /v1/updates?category=ALL\|CENTRAL\|FACULTY\|BRANCH` | Fetches campus updates filtered by category & expiry |
| **Updates** | `POST /v1/updates` | Creates update (`CENTRAL` restricted to `ADMIN`; `FACULTY` restricted to `FACULTY`/`ADMIN`) |
| **Communities** | `GET /v1/communities` | Lists campus communities with membership status |
| **Communities** | `POST /v1/communities` | Creates a new campus community |
| **Communities** | `POST /v1/communities/:communityId/join` | Joins `PUBLIC` community or submits `PENDING` request for `PRIVATE` |
| **Notifications** | `GET /v1/notifications` | Lists authenticated user notifications |
| **Notifications** | `GET /v1/notifications/unread-count` | Returns `{ unreadCount }` |
| **Notifications** | `POST /v1/notifications/read-all` | Marks all user notifications read |
| **Notifications** | `POST /v1/notifications/:notificationId/read` | Marks a single notification read |
| **Admin (RBAC)** | `POST /v1/admin/announcements` | Publishes official campus broadcast + creates user notifications + emits `alert:official` |
| **Admin (RBAC)** | `GET /v1/admin/users` | Lists campus users for administration |
| **Admin (RBAC)** | `PATCH /v1/admin/users/:userId/verification` | Updates `isVerified` / `accountStatus` (`ACTIVE` / `PENDING` / `SUSPENDED`) with audit log |
| **Admin (RBAC)** | `GET /v1/admin/allowlist` | Lists active/inactive `admin_allowlist` entries |
| **Admin (RBAC)** | `POST /v1/admin/allowlist` | Adds an email to `admin_allowlist` with audit log |
| **Admin (RBAC)** | `DELETE /v1/admin/allowlist/:entryId` | Deactivates/removes an allowlist entry with audit log |
| **Admin (RBAC)** | `GET /v1/admin/audit-logs` | Reads immutable `admin_audit_logs` |

---

## 14. Real-Time Messaging & WebSocket / Socket.IO

The backend hosts a Socket.IO v4 server (`path: '/socket.io'`, `allowEIO3: false`) on the same HTTP server port (`PORT=5000`). The Android client connects via `RealtimeSocketClient` (`OkHttp` WebSocket to `/socket.io/?EIO=4&transport=websocket`), sending Engine.IO/Socket.IO frames (`40` namespace connect, `2`/`3` ping/pong, `42["event",{...}]`).

### Handshake Authentication
Every Socket.IO handshake validates:
1. Bearer token from `Authorization: Bearer <token>` header or `socket.handshake.auth.token`.
2. AWS Cognito JWT verification (`emailVerified === true`).
3. Non-suspended PostgreSQL user record; automatically joins `user:<userId>` and all member `chat:<chatId>` rooms and increments `user_presence.active_socket_count`.

### Socket Events Reference

| Direction | Event Name | Payload | Purpose |
| :--- | :--- | :--- | :--- |
| Server → Client | `connection:ready` | `{ userId, role, connectedAt }` | Confirms authenticated socket session |
| Client → Server | `chat:join` | `{ chatId }` | Verifies chat membership & joins `chat:<chatId>` room |
| Bidirectional | `typing:status` | `{ chatId, isTyping, userId? }` | Broadcasts typing state to other chat members |
| Bidirectional | `message:read` | `{ chatId, messageId, readByUserId? }` | Updates `message_reads` & emits blue-tick receipt |
| Server → Client | `message:new` | Serialized `ChatMessageDto` | Emitted after `POST /v1/chats/:chatId/messages` |
| Server → Client | `presence:update` | `{ userId, isOnline }` | Emitted on socket connect / final disconnect |
| Server → Client | `alert:official` | `{ title, message, ... }` | Emitted when admin publishes an official broadcast |
| Bidirectional | `webrtc:signal` | `{ targetUserId/fromUserId, signalType, payload }` | Relays `offer`, `answer`, `ice-candidate`, `call-end` (`<= 64 KB`) only between authorized users sharing a chat/community or Admin |
| Server → Client | `socket:error` | `{ code, message }` | Validation or authorization failure notification |

### Real-Time Message & S3 Attachment Flow

```mermaid
sequenceDiagram
    actor Sender
    participant Android as Android ChatDetailScreen
    participant API as Express /v1 API
    participant S3 as AWS S3 Bucket
    participant DB as PostgreSQL
    participant IO as Socket.IO Server
    participant Peer as Recipient Client

    opt Photo / PDF Attachment Selected
        Sender->>Android: Picks image (PickVisualMedia) or PDF (OpenDocument)
        Android->>API: POST /v1/media/presign-upload { fileName, contentType, scope }
        API-->>Android: { uploadUrl, objectKey, expiresInSeconds: 300 }
        Android->>S3: HTTP PUT <uploadUrl> (binary file bytes)
        S3-->>Android: 200 OK
    end

    Sender->>Android: Tap Send
    Android->>API: POST /v1/chats/:chatId/messages { body, s3AttachmentKey, attachmentType }
    API->>DB: Verify chat membership & insert message (idempotent clientMessageId)
    API->>IO: Emit "message:new" to room chat:<chatId>
    API-->>Android: 201 ChatMessageDto (status: SENT)
    IO-->>Peer: 42["message:new", { ... }]

    Peer->>IO: 42["message:read", { chatId, messageId }]
    IO->>DB: Upsert message_reads & update message status = READ
    IO-->>Android: 42["message:read", { chatId, messageId, readByUserId }]
```

---

## 15. AWS Integration Guide (Cognito, S3, RDS & Deployment)

### Active Stage 1 Development AWS Identifiers
- **AWS Region:** `ap-southeast-2`
- **Cognito User Pool ID:** `ap-southeast-2_7P6En4J0x`
- **Cognito App Client ID:** `17fc1cbtaap4t1pmanqhukap9`
- **S3 Media Bucket:** `campus-one-mits-media-dev`

### Integration Architecture

```mermaid
flowchart LR
    APP["Android App<br/>(.env via BuildConfig)"] -->|EMAIL_OTP Initiate/Verify| COG["AWS Cognito<br/>User Pool"]
    APP -->|Direct Pre-signed PUT| S3["AWS S3<br/>campus-one-mits-media-dev"]
    APP -->|HTTPS + Bearer JWT| LB["ALB / Reverse Proxy (TLS)"]
    LB --> NODE["Node.js / Express + Socket.IO<br/>(IAM Role / Instance Profile)"]
    NODE -->|JWKS + GetUser + InitiateAuth| COG
    NODE -->|Generate Pre-signed URLs| S3
    NODE -->|Prisma / TLS| RDS["Amazon RDS PostgreSQL"]
```

### S3 Media Upload Rules (`src/config/s3.ts`)
- **Allowed Scopes:** `chat-media`, `avatars`, `updates`, `communities`
- **Allowed MIME Types:** `image/jpeg`, `image/png`, `image/webp`, `application/pdf`, `audio/mp4`, `audio/m4a`, `audio/x-m4a`, `audio/mpeg`, `audio/aac`, `audio/ogg`, `audio/wav`, `video/mp4`
- **Max Upload Size:** `25 MB` (`MAX_UPLOAD_BYTES`)
- **Key Format:** `<scope>/<userId>/<uuid>-<sanitizedFileName>`
- **Security:** Path traversal (`..`, `/`, `\`) is rejected, file extensions must match MIME type, client-supplied `bucket` values are ignored, and pre-signed URLs expire in **300 seconds**.

---

## 16. Prerequisites

Install the following before setting up locally:

| Tool | Recommended Version | Purpose |
| :--- | :--- | :--- |
| **Node.js** | `20 LTS` or `22 LTS` (supports `--test` & ESM cleanly) | Running `campus-one-backend` |
| **npm** | `10+` | Managing backend dependencies |
| **PostgreSQL** | `15+` or `16+` | Primary relational database |
| **Java JDK** | `JDK 17` or `JDK 21` (Android Gradle `sourceCompatibility = 11`, AGP 9 requires JDK 17+) | Building Android app via Gradle |
| **Android Studio** | Latest stable (Ladybug / Meerkat+) with Android SDK Platform 36 | Running Android emulator & Compose preview |
| **Git** | Any recent version | Cloning and version control |

---

## 17. Backend Setup Guide

### Windows (PowerShell)

```powershell
cd campus-one-backend
npm install
Copy-Item .env.example .env
# Edit .env with your real PostgreSQL DATABASE_URL and allowlist emails
npm run prisma:generate
npm run prisma:migrate
npm run dev
```

### Linux / macOS

```bash
cd campus-one-backend
npm install
cp .env.example .env
# Edit .env with your real PostgreSQL DATABASE_URL and allowlist emails
npm run prisma:generate
npm run prisma:migrate
npm run dev
```

Verify the running server:

```bash
curl http://localhost:5000/api/health
```

---

## 18. PostgreSQL & Prisma Setup Guide

### 1. Create Database (PostgreSQL `psql`)

#### Windows (`psql` via SQL Shell or PowerShell) / Linux / macOS:
```sql
CREATE USER campus_one_user WITH PASSWORD 'replace_with_strong_password';
CREATE DATABASE campus_one OWNER campus_one_user;
GRANT ALL PRIVILEGES ON DATABASE campus_one TO campus_one_user;
```

Set `DATABASE_URL` in `campus-one-backend/.env`:
```env
DATABASE_URL=postgresql://campus_one_user:replace_with_strong_password@localhost:5432/campus_one?schema=public
```

### 2. Apply Schema via Prisma or Idempotent SQL

**Option A — Prisma Migrate (recommended for dev):**
```bash
cd campus-one-backend
npm run prisma:generate
npm run prisma:migrate
```

**Option B — Execute Raw Idempotent SQL Scripts Directly:**
```bash
psql "$DATABASE_URL" -f campus-one-backend/sql/001_stage1_baseline.sql
psql "$DATABASE_URL" -f campus-one-backend/sql/002_stage2_campus_one_extensions.sql
npm --prefix campus-one-backend run prisma:generate
```

---

## 19. Android Frontend Setup Guide

1. **Create `.env` in repository root** (do not commit `.env`):
   - **Linux / macOS:**
     ```bash
     cp .env.example .env
     ```
   - **Windows PowerShell:**
     ```powershell
     Copy-Item .env.example .env
     ```
2. **Configure `.env` for local backend + Stage 1 AWS Cognito & S3:**
   ```env
   AWS_API_BASE_URL=http://10.0.2.2:5000
   AWS_COGNITO_REGION=ap-southeast-2
   AWS_COGNITO_USER_POOL_ID=ap-southeast-2_7P6En4J0x
   AWS_COGNITO_CLIENT_ID=17fc1cbtaap4t1pmanqhukap9
   SOCKET_IO_URL=http://10.0.2.2:5000
   AWS_S3_MEDIA_BUCKET=campus-one-mits-media-dev
   ```
   *(Or leave `.env` with `.env.example` placeholders to evaluate the app immediately in **UI Preview Mode**.)*
3. **Open in Android Studio** (select the repository root) and run **Sync Project with Gradle Files**, or build from CLI:
   - **Linux / macOS:**
     ```bash
     ./gradlew assembleDebug
     ```
   - **Windows:**
     ```powershell
     .\gradlew.bat assembleDebug
     ```
4. **Launch on Android Emulator (API 24–36):** Click **Run `app`** in Android Studio.

---

## 20. Android Emulator Networking (`10.0.2.2` vs `localhost`)

Inside an Android Emulator, `localhost` (`127.0.0.1`) points to the **emulator device itself**, not your host computer running Node.js on port `5000`.

| Environment | API & Socket URL | Notes |
| :--- | :--- | :--- |
| **Android Emulator** | `http://10.0.2.2:5000` | `10.0.2.2` routes to host machine `127.0.0.1:5000`. |
| **Physical Android Device (USB)** | `http://127.0.0.1:5000` after `adb reverse tcp:5000 tcp:5000` | Or use your host machine's LAN IP (if cleartext config permits) / HTTPS tunnel. |
| **Physical Android Device / Prod** | `https://api.yourdomain.ac.in` | Production builds require HTTPS (cleartext blocked for external domains). |

`app/src/main/res/xml/network_security_config.xml` restricts cleartext HTTP strictly to `localhost`, `10.0.2.2`, and `127.0.0.1`, enforcing HTTPS for all other hosts.

---

## 21. Running Both Frontend and Backend Together

1. **Terminal 1 — Start PostgreSQL & Backend:**
   ```bash
   cd campus-one-backend
   npm run dev
   ```
   Confirm `Campus One backend server listening` on port `5000`.
2. **Terminal 2 / Android Studio — Start Emulator & App:**
   Ensure root `.env` sets `AWS_API_BASE_URL=http://10.0.2.2:5000` and `SOCKET_IO_URL=http://10.0.2.2:5000`, then install/run the Android app.
3. **Offline UI Fallback Behavior:**
   If `AWS_API_BASE_URL` points to a local dev host (`localhost`, `10.0.2.2`, `127.0.0.1`) and the backend is stopped (`IOException`), `CampusRepository` automatically enters `LocalOfflineFallback` (`UI Preview Mode`) so all 5 main tabs, role-aware layouts, chat bubbles, attachments, and call UI remain inspectable.

---

## 22. Testing & Verification Guide

### Backend Verification (`campus-one-backend`)

All backend checks run without requiring live AWS or local PostgreSQL (automated tests mock Prisma and AWS SDK calls):

```bash
cd campus-one-backend
npm run typecheck    # tsc --noEmit
npm run build        # tsc -> dist/
npm test             # tsx --test tests/*.test.ts (28 tests across stage1.test.ts & stage2.test.ts)
npm run prisma:validate
```

- **`tests/stage1.test.ts` (10 tests):** Domain rules (`@mitsgwl.ac.in`, `@mitsgwalior.in`), admin allowlist resolution, protected-field rejection in `/api/users/setup-profile`, JWT failure handling, and Stage 1 `snake_case` responses.
- **`tests/stage2.test.ts` (18 tests):** Stage 2 `/v1/*` DTO shapes, `camelCase` responses, RBAC enforcement, S3 pre-signed URL key sanitization/extension validation, idempotency, and Socket.IO auth/events/WebRTC authorization.

### Android Verification (`/app`)

```bash
# Linux / macOS
./gradlew testDebugUnitTest
./gradlew assembleDebug

# Windows
.\gradlew.bat testDebugUnitTest
.\gradlew.bat assembleDebug
```

- **`ExampleUnitTest.kt`:** Tests MITS email domain/role inference, `AwsBackendEnvironment` placeholder/dev/prod checks, unreachable localhost offline fallback, `PreviewCampusCatalog`, and role-aware profile metadata.
- **`ExampleRobolectricTest.kt`:** Robolectric SDK 36 test verifying Android application resources (`app_name = "Campus One"`).

---

## 23. Security Best Practices Implemented

- **Backend-Exclusive Role Assignment:** Client-supplied `role` / `requestedRole` values are never trusted; roles are derived from verified Cognito claims, `admin_allowlist`, `trusted_role_records`, and domain rules.
- **Cognito `email_verified` Enforcement:** Unverified Cognito tokens are blocked with `403 EMAIL_NOT_VERIFIED`.
- **No Hardcoded Secrets or AWS Keys:** Android injects config via `Secrets Gradle Plugin` + `.env`; backend relies on `.env` + AWS SDK IAM credential provider chain.
- **Mass-Assignment Protection:** Protected profile keys (`role`, `id`, `email`, `cognito_sub`, `profile_completed`) are explicitly rejected by Zod on profile setup and ignored on `PUT /v1/users/me`.
- **S3 Path & MIME Hardening:** Client-supplied `bucket` is ignored; file names are sanitized against traversal; MIME types and extensions must match; URLs expire after 300s.
- **Socket.IO Authorization:** Every socket handshake requires a valid Cognito JWT and active DB user; `chat:join`, `typing:status`, `message:read`, and `webrtc:signal` verify chat/community authorization and derive `senderId`/`fromUserId` strictly from `socket.data.user`.
- **HTTP Security Headers:** `helmet()` enabled and `x-powered-by` disabled.
- **Audit Logging:** Admin verification/suspension and allowlist mutations write immutable records to `admin_audit_logs`.

---

## 24. CORS & Network Security Rules

- **Backend CORS (`src/app.ts`):**
  - Reads comma-separated origins from `CORS_ALLOWED_ORIGINS` (default: `http://localhost:3000,http://10.0.2.2:5000`).
  - Explicitly strips wildcard `*`.
  - Permits requests with no `Origin` header (native Android OkHttp/Retrofit, `curl`, server-to-server calls) while rejecting unlisted browser origins with `403 CORS_FORBIDDEN`.
  - Allows headers: `Content-Type`, `Authorization`, `X-Cognito-Region`, `X-Cognito-Pool-Id`, `X-Cognito-Client-Id`, `X-S3-Media-Bucket`, `X-Idempotency-Key`.
- **Android Network Security (`app/src/main/res/xml/network_security_config.xml`):**
  - `<base-config cleartextTrafficPermitted="false" />` blocks unencrypted HTTP globally.
  - Cleartext HTTP is permitted **only** for `localhost`, `10.0.2.2`, and `127.0.0.1` for local backend testing.

---

## 25. Production Deployment Guide (EC2 / RDS / Cognito / S3 / HTTPS)

1. **Database (Amazon RDS PostgreSQL):**
   - Provision a private-subnet PostgreSQL RDS instance with SSL/TLS enabled.
   - Run `npm run prisma:deploy` (`prisma migrate deploy`) or apply `sql/001_stage1_baseline.sql` + `sql/002_stage2_campus_one_extensions.sql`.
2. **Backend Compute (EC2 / ECS / App Runner behind ALB):**
   - Build production bundle: `npm ci && npm run prisma:generate && npm run build`.
   - Start with `NODE_ENV=production node dist/server.js`.
   - Attach an IAM role permitting `cognito-idp:InitiateAuth`, `cognito-idp:RespondToAuthChallenge`, `cognito-idp:GetUser`, and `s3:PutObject` on `arn:aws:s3:::<bucket>/*`.
   - Terminate TLS (HTTPS + WSS) at an Application Load Balancer or Nginx reverse proxy forwarding WebSocket upgrade headers (`Upgrade`, `Connection`) for `/socket.io/`.
3. **AWS Cognito & S3:**
   - Enable `USER_AUTH` (`EMAIL_OTP`) flow on the Cognito App Client and verify SES email delivery quotas out of sandbox for MITS users.
   - Configure S3 bucket public-access block (`BlockAll`), server-side encryption (SSE-S3/KMS), and bucket CORS if browser uploads are added later.
4. **Android Release Build:**
   - Populate production `.env` with HTTPS `AWS_API_BASE_URL`, WSS/HTTPS `SOCKET_IO_URL`, production Cognito IDs, and production S3 bucket.
   - Build signed AAB/APK with `./gradlew bundleRelease` (supplying `KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD` via environment/Secrets).

---

## 26. Troubleshooting Guide

| Symptom | Root Cause | Resolution |
| :--- | :--- | :--- |
| `CLEARTEXT communication to ... not permitted by network security policy` | Calling HTTP on a LAN IP or domain not in `network_security_config.xml` | Use `http://10.0.2.2:5000` on Android Emulator, `adb reverse tcp:5000 tcp:5000` + `127.0.0.1:5000` over USB, or HTTPS in production. |
| Android enters **UI Preview Mode** instead of live login | Backend not running on port `5000` or `.env` still has `YOUR_*` placeholders | Start `campus-one-backend` (`npm run dev`), set `AWS_API_BASE_URL=http://10.0.2.2:5000` in root `.env`, and rebuild Android. |
| `403 TRUSTED_ROLE_MAPPING_REQUIRED` on `@mitsgwalior.in` | Email uses shared domain without Faculty/Alumni mapping | Insert row into `trusted_role_records` or add email to `FACULTY_ALLOWLIST_EMAILS` / `ALUMNI_ALLOWLIST_EMAILS` in backend `.env`. |
| `403 EMAIL_NOT_VERIFIED` | Cognito user's `email_verified` attribute is `false` | Confirm email verification in Cognito User Pool or complete `EMAIL_OTP` flow. |
| `503 Service is running but PostgreSQL is currently unreachable` | PostgreSQL stopped or invalid `DATABASE_URL` | Start PostgreSQL service, verify port `5432`, credentials, and `DATABASE_URL` in `campus-one-backend/.env`. |
| `Cognito region mismatch` / `Invalid Token` | Root `.env.example` defaults `AWS_COGNITO_REGION=ap-south-1` while Stage 1 pool is `ap-southeast-2` | Set `AWS_COGNITO_REGION=ap-southeast-2` in root `.env` to match `AWS_COGNITO_USER_POOL_ID`. |
| Socket.IO fails to connect (`PREVIEW_OFFLINE`) | `SOCKET_IO_URL` unconfigured, expired token, or missing WebSocket proxy upgrade headers | Ensure `SOCKET_IO_URL=http://10.0.2.2:5000` (dev) or `wss://...` (prod) and `user` exists via verify endpoint. |

---

## 27. Common Developer Mistakes to Avoid

- Using `http://localhost:5000` inside an Android Emulator `.env` instead of `http://10.0.2.2:5000`.
- Forgetting to update `AWS_COGNITO_REGION` from the `.env.example` placeholder (`ap-south-1`) to `ap-southeast-2`.
- Passing `role` or `profile_completed` in `POST /api/users/setup-profile` — the backend intentionally rejects protected keys with `400 VALIDATION_ERROR`.
- Calling `PUT /v1/users/me` or `POST /v1/*` before running `POST /api/auth/verify-user` or `POST /v1/auth/verify-email` to initialize the PostgreSQL user row.
- Committing `.env` files, AWS access keys, or release keystore credentials to Git.
- Modifying `signingConfigs` (`release` / `debugConfig`) in `app/build.gradle.kts` or deleting `debug.keystore.base64`.

---

## 28. Important Note About Unused Firebase Dependencies

In [`gradle/libs.versions.toml`](gradle/libs.versions.toml) and [`app/build.gradle.kts`](app/build.gradle.kts):
- The `com.google.gms.google-services` plugin (`4.5.0`) is applied with `MissingGoogleServicesStrategy.WARN`, and Firebase library entries (`firebase-bom`, `firebase-auth`, `firebase-firestore`, `firebase-ai`, etc.) exist in `libs.versions.toml` and as **commented-out lines** in `app/build.gradle.kts`.
- **No Firebase services, `google-services.json`, Firestore calls, or Firebase Auth are used at runtime.** Authentication, database storage, real-time messaging, and media storage run exclusively on **AWS Cognito, PostgreSQL + Prisma, Socket.IO, and AWS S3**.

---

## 29. Role Matrix (Student / Faculty / Alumni / Admin)

| Capability | `STUDENT` (`@mitsgwl.ac.in`) | `FACULTY` (`@mitsgwalior.in` + roster) | `ALUMNI` (trusted roster / `@mitsgwl.in`) | `ADMIN` (Allowlist only) |
| :--- | :--- | :--- | :--- | :--- |
| 1-on-1 & Group Chats | Yes | Yes | Yes | Yes |
| Personal Status Stories (`PERSONAL`) | Yes | Yes | Yes | Yes |
| Branch Updates (`BRANCH`) | Yes | Yes | Yes | Yes |
| Faculty Notices (`FACULTY`) | View | View & Publish | View | View & Publish |
| Central Official Notices (`CENTRAL`) | View | View | View | View & Publish |
| Communities (Join / Create) | Yes | Yes | Yes | Yes |
| Mentorship Availability Toggle | No | No | Yes | No |
| WebRTC Signaling (`webrtc:signal`) | Shared chat/community peers | Shared chat/community peers | Shared chat/community peers | Any active user |
| Admin Dashboard & `/v1/admin/*` | Denied (`403`) | Denied (`403`) | Denied (`403`) | Full RBAC + Audit Logs |

---

## 30. Data Validation & Input Sanitization

- **Backend (`validateRequest.ts` + Zod schemas):**
  - Strictly validates email format, MITS domain rules, UUID path/payload parameters, message lengths, `clientMessageId`, S3 filenames/MIME types/extensions, and WebRTC signaling payload size (`<= 64 KB`).
  - Uppercases and validates `enrollment_no` (`^[A-Za-z0-9_-]+$`, 4–40 chars) and requires HTTPS for `avatar_url`.
  - Rejects client-submitted protected fields (`role`, `id`, `email`, `cognito_sub`, `profile_completed`) on profile setup.
- **Android Frontend:**
  - Normalizes emails (`trim().lowercase()`), validates regex format and MITS domain before invoking Cognito/API calls, constrains OTP input to 6 characters, and strips/sanitizes form inputs before repository submission.

---

## 31. Rate Limiting & Error Handling Standards

### Rate Limiting (`src/middleware/rateLimiter.ts`)
- **General API (`/api/*` and `/v1/*`):** `120` requests per `60 seconds` per IP (`429 RATE_LIMIT_EXCEEDED`).
- **Authentication Routes (`/api/auth/verify-user`, `/v1/auth/initiate`, `/v1/auth/verify-email`):** `30` requests per `15 minutes` per IP (`429 RATE_LIMIT_EXCEEDED`).

### Standard Error Response Format (`src/middleware/errorHandler.ts`)
All handled HTTP errors, malformed JSON (`400 INVALID_JSON`), Prisma unique constraint conflicts (`409 UNIQUE_CONSTRAINT_VIOLATION`), missing records (`404 RECORD_NOT_FOUND`), and missing routes (`404 ROUTE_NOT_FOUND`) return a consistent JSON structure:

```json
{
  "success": false,
  "message": "Human-readable explanation of the error.",
  "error_code": "MACHINE_READABLE_ERROR_CODE"
}
```
Validation errors optionally include an `errors` array detailing offending fields (`{ field, message }`). Stack traces are never leaked in `NODE_ENV=production`.

---

## 32. Scripts & Commands Reference

### Backend (`campus-one-backend/package.json`)

| Command | Action |
| :--- | :--- |
| `npm run dev` | Starts development server with `tsx watch src/server.ts` |
| `npm run typecheck` | Runs `tsc --noEmit` strict TypeScript verification |
| `npm run build` | Compiles TypeScript into `dist/` |
| `npm start` | Runs compiled production server (`node dist/server.js`) |
| `npm run prisma:generate` | Generates Prisma Client from `prisma/schema.prisma` |
| `npm run prisma:migrate` | Runs `prisma migrate dev` (creates/applies migrations locally) |
| `npm run prisma:deploy` | Runs `prisma migrate deploy` (non-interactive production migrations) |
| `npm test` | Runs all backend test suites (`tsx --test tests/*.test.ts`) |

### Android (`/`)

| Command (Linux/macOS / Windows) | Action |
| :--- | :--- |
| `./gradlew assembleDebug` / `.\gradlew.bat assembleDebug` | Builds debug APK |
| `./gradlew testDebugUnitTest` / `.\gradlew.bat testDebugUnitTest` | Runs JUnit & Robolectric unit tests |
| `./gradlew bundleRelease` / `.\gradlew.bat bundleRelease` | Builds release Android App Bundle (`.aab`) |
| `./gradlew lintDebug` / `.\gradlew.bat lintDebug` | Runs Android Lint checks |

---

## 33. Roadmap & Future Enhancements

1. **Android Live Socket & Full `/v1` Mutation Sync:** Collect `RealtimeSocketClient.events` in `CampusOneViewModel` for live incoming messages, typing indicators, presence badges, and wire remaining local-preview mutations (pin/archive chat, status upload, community join/create, notification read/invite, profile `PUT /v1/users/me`, admin user status) directly to `/v1` endpoints.
2. **Native WebRTC Media Engine:** Integrate `org.webrtc` (`PeerConnectionFactory`, audio/video tracks, TURN/STUN ICE servers) on top of the existing `CallScreen.kt` UI and `webrtc:signal` Socket.IO relay.
3. **Hardware Voice-Note Recording & Playback:** Wire `MediaRecorder` / `ExoPlayer` (Media3) with `RECORD_AUDIO` runtime permission and S3 `VOICE_NOTE` upload.
4. **Push Notifications (FCM / SNS):** Add background push notifications for offline message/alert delivery.
5. **Production Web Client & Admin Dashboard:** Extend the shared `/api` and `/v1` backend to a standalone web portal and web admin console.

---

## 34. Contributing Guidelines

1. Create a feature branch from `main` (`feat/<scope>` or `fix/<scope>`).
2. Never commit `.env`, API keys, keystores, or `node_modules/`.
3. Preserve API contract parity between [`CampusOneApiService.kt`](app/src/main/java/com/example/core/network/CampusOneApiService.kt) and `/campus-one-backend/src/routes/v1/*`, as well as Stage 1 `/api/*` backward compatibility.
4. Run verification before opening a pull request:
   - Backend: `npm --prefix campus-one-backend run typecheck && npm --prefix campus-one-backend test`
   - Android: `./gradlew testDebugUnitTest assembleDebug`

---

## 35. License & Ownership

Copyright © 2026 **Campus One – MITS Gwalior**. Built for the Madhav Institute of Technology & Science, Gwalior academic community. No open-source license file (`LICENSE`) is currently included in this repository; all rights remain with the project owners unless a license is explicitly added.

---

## 36. Acknowledgements

- **Madhav Institute of Technology & Science (MITS), Gwalior** — institutional domain model and campus communication workflows.
- **Android Jetpack Compose & Material Design 3** — modern declarative Android UI, adaptive navigation, and accessibility primitives.
- **Node.js, Express, Prisma, Socket.IO & AWS SDK v3** — backend API, schema tooling, real-time messaging, and cloud integration stack.
