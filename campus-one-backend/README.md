# Campus One – MITS Gwalior Backend (Stage 1)

Production-oriented Node.js + TypeScript + Express backend for **Campus One – MITS Gwalior**, backed by PostgreSQL (Prisma ORM), AWS Cognito JWT verification, AWS S3 presigned media URLs, and Socket.IO.

---

## Tech Stack

- **Runtime**: Node.js 22+ & TypeScript (`strict`, `NodeNext`)
- **HTTP Framework**: Express.js (`helmet`, `cors`, `express-rate-limit`, `zod`)
- **Database**: PostgreSQL + Prisma ORM
- **Authentication**: AWS Cognito (`aws-jwt-verify`, `@aws-sdk/client-cognito-identity-provider`)
- **Storage**: AWS S3 (`@aws-sdk/client-s3`, `@aws-sdk/s3-request-presigner`) using IAM roles / credential provider chain
- **Real-time**: Socket.IO (Cognito JWT handshake authentication)

---

## Project Structure

```text
campus-one-backend/
├── prisma/
│   └── schema.prisma
├── src/
│   ├── config/
│   │   ├── cognito.ts
│   │   ├── database.ts
│   │   ├── env.ts
│   │   └── s3.ts
│   ├── controllers/
│   │   ├── auth.controller.ts
│   │   └── user.controller.ts
│   ├── middleware/
│   │   ├── authenticate.ts
│   │   ├── authorize.ts
│   │   ├── errorHandler.ts
│   │   ├── rateLimiter.ts
│   │   └── validateRequest.ts
│   ├── routes/
│   │   ├── auth.routes.ts
│   │   ├── index.ts
│   │   └── user.routes.ts
│   ├── services/
│   │   ├── auth.service.ts
│   │   ├── roleResolver.service.ts
│   │   └── user.service.ts
│   ├── socket/
│   │   └── index.ts
│   ├── types/
│   │   └── express.d.ts
│   ├── utils/
│   │   ├── ApiError.ts
│   │   ├── ApiResponse.ts
│   │   ├── emailValidation.ts
│   │   └── logger.ts
│   ├── app.ts
│   └── server.ts
├── tests/
│   └── stage1.test.ts
├── .env.example
├── .gitignore
├── package.json
├── tsconfig.json
└── README.md
```

---

## Role Resolution & Email Rules

All email validation and role assignment run strictly on the backend after verifying the AWS Cognito JWT:

| Institutional Role | Email Rule | Enforcement |
| :--- | :--- | :--- |
| `STUDENT` | `@mitsgwl.ac.in` | Auto-assigned `STUDENT` (unless overridden in `trusted_role_records`) |
| `FACULTY` / `ALUMNI` | `@mitsgwalior.in` | Shared domain: requires a verified record in PostgreSQL `trusted_role_records` or `FACULTY_ALLOWLIST_EMAILS` / `ALUMNI_ALLOWLIST_EMAILS`. Unmapped `@mitsgwalior.in` emails receive **HTTP 403**. |
| `ADMIN` | Explicit allowlist only | Only via `ADMIN_ALLOWLIST_EMAILS` or an active `ADMIN` row in `trusted_role_records`. Never accepted from client payloads. |
| Unauthorized Domains | Any other domain | Rejected with **HTTP 403 (`UNAUTHORIZED_EMAIL_DOMAIN`)**. |

---

## Local Setup

1. **Install dependencies**:
   ```bash
   cd campus-one-backend
   npm install
   ```

2. **Configure environment variables**:
   ```bash
   cp .env.example .env
   ```
   Update `DATABASE_URL` with your PostgreSQL credentials and verify the AWS Cognito / S3 values:
   - `AWS_REGION=ap-southeast-2`
   - `AWS_COGNITO_USER_POOL_ID=ap-southeast-2_7P6En4J0x`
   - `AWS_COGNITO_CLIENT_ID=17fc1cbtaap4t1pmanqhukap9`
   - `AWS_S3_MEDIA_BUCKET=campus-one-mits-media-dev`

3. **Generate Prisma client & apply migrations**:
   ```bash
   npm run prisma:generate
   npm run prisma:migrate
   ```

4. **Seed trusted Faculty / Alumni / Admin records** (in `trusted_role_records`) or populate `ADMIN_ALLOWLIST_EMAILS`, `FACULTY_ALLOWLIST_EMAILS`, `ALUMNI_ALLOWLIST_EMAILS` in `.env`.

5. **Run development server or production build**:
   ```bash
   npm run dev
   # or
   npm run build && npm start
   ```

6. **Run tests**:
   ```bash
   npm test
   ```

---

## Stage 1 API Endpoints

### 1. Health Check
`GET /api/health`

```json
{
  "success": true,
  "message": "Campus One API is healthy.",
  "status": "ok",
  "database": "connected",
  "timestamp": "2026-12-12T06:00:00.000Z"
}
```

### 2. Verify Cognito User & Sync PostgreSQL Account
`POST /api/auth/verify-user`
- **Headers**: `Authorization: Bearer <Cognito-ID-or-Access-JWT>`
- **Response (`201 Created` or `200 OK`)**:
```json
{
  "success": true,
  "message": "Campus One account initialized. Please complete your profile setup.",
  "role": "STUDENT",
  "profile_completed": false,
  "is_new_user": true,
  "user": {
    "id": "b16f8e2e-4f10-4c6c-90d8-8f91d8e6f1a1",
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
    "last_seen": "2026-12-12T06:00:00.000Z",
    "created_at": "2026-12-12T06:00:00.000Z",
    "updated_at": "2026-12-12T06:00:00.000Z"
  }
}
```

### 3. Complete / Setup User Profile
`POST /api/users/setup-profile`
- **Headers**: `Authorization: Bearer <Cognito-JWT>`
- **Request Body**:
```json
{
  "full_name": "Aarav Sharma",
  "branch": "Computer Science & Engineering",
  "semester": "6th Semester",
  "enrollment_no": "0901CS231042",
  "bio": "Android & Cloud builder"
}
```
> Note: Protected keys (`role`, `cognito_sub`, `id`, `email`, `profile_completed`) are rejected with HTTP `400 VALIDATION_ERROR`.

### 4. Get Current Authenticated User Profile
`GET /api/users/me`
- **Headers**: `Authorization: Bearer <Cognito-JWT>`
- **Response (`200 OK`)**: Returns `{ success: true, message, role, profile_completed, user }`.

---

## Android Integration Notes

- **Local Android Emulator**: Point `AWS_API_BASE_URL` / `SOCKET_IO_URL` to `http://10.0.2.2:5000/` (already included in `CORS_ALLOWED_ORIGINS` and Android debug cleartext configuration).
- **Production**: Use HTTPS endpoints (e.g., behind AWS ALB / API Gateway) and pass the verified AWS Cognito JWT as `Authorization: Bearer <token>`.
- **Route Alignment Notice for Stage 2**: The existing Android `CampusOneApiService.kt` currently references `v1/auth/...` and `v1/users/me` routes with camelCase DTOs, whereas Stage 1 implements `/api/auth/verify-user`, `/api/users/setup-profile`, and `/api/users/me` with snake_case JSON fields. Keep Stage 1 contracts intact here and align route adapters in Stage 2 or Android configuration as needed.
