import assert from 'node:assert/strict';
import crypto from 'node:crypto';
import http from 'node:http';
import { afterEach, describe, it } from 'node:test';
import type { User } from '@prisma/client';
import { WebSocket } from 'ws';
import { createApp } from '../src/app.js';
import { getVerifiers } from '../src/config/cognito.js';
import { prisma } from '../src/config/database.js';
import { loadConfig } from '../src/config/env.js';
import { buildSafeS3ObjectKey, createPresignedMediaUploadUrl } from '../src/config/s3.js';
import { initiateAuthV1 } from '../src/services/v1/auth.v1.service.js';
import { generatePresignedUploadV1 } from '../src/services/v1/media.v1.service.js';
import { createSocketServer } from '../src/socket/index.js';
import { emitToAllAuthenticated, unregisterSocketServer } from '../src/socket/realtimeBus.js';
import { ApiError } from '../src/utils/ApiError.js';

const TEST_POOL_ID = 'ap-southeast-2_7P6En4J0x';
const TEST_CLIENT_ID = '17fc1cbtaap4t1pmanqhukap9';
const TEST_REGION = 'ap-southeast-2';

process.env.PORT = '5000';
process.env.NODE_ENV = 'test';
process.env.DATABASE_URL = 'postgresql://user:pass@127.0.0.1:59999/campus_one';
process.env.AWS_REGION = TEST_REGION;
process.env.AWS_COGNITO_USER_POOL_ID = TEST_POOL_ID;
process.env.AWS_COGNITO_CLIENT_ID = TEST_CLIENT_ID;
process.env.AWS_S3_MEDIA_BUCKET = 'campus-one-mits-media-dev';
process.env.CORS_ALLOWED_ORIGINS = 'http://localhost:3000,http://10.0.2.2:5000';
process.env.ADMIN_ALLOWLIST_EMAILS = 'admin@mitsgwalior.in';

const testConfig = loadConfig(process.env);

// Ephemeral RSA keypair for real cryptographic RS256 Cognito JWT verification via aws-jwt-verify
const { privateKey, publicKey } = crypto.generateKeyPairSync('rsa', { modulusLength: 2048 });
const testKid = 'test-stage2-kid';
const publicJwk = {
  ...(publicKey.export({ format: 'jwk' }) as Record<string, unknown>),
  kid: testKid,
  use: 'sig',
  alg: 'RS256',
};

const { idTokenVerifier } = getVerifiers();
idTokenVerifier.cacheJwks({
  keys: [publicJwk as unknown as Parameters<typeof idTokenVerifier.cacheJwks>[0]['keys'][number]],
});

function signTestCognitoIdToken(claims: { sub: string; email: string; emailVerified?: boolean }): string {
  const nowSec = Math.floor(Date.now() / 1000);
  const header = Buffer.from(JSON.stringify({ alg: 'RS256', kid: testKid, typ: 'JWT' })).toString(
    'base64url',
  );
  const payload = Buffer.from(
    JSON.stringify({
      sub: claims.sub,
      aud: TEST_CLIENT_ID,
      email: claims.email,
      email_verified: claims.emailVerified ?? true,
      token_use: 'id',
      iss: `https://cognito-idp.${TEST_REGION}.amazonaws.com/${TEST_POOL_ID}`,
      iat: nowSec,
      exp: nowSec + 3600,
    }),
  ).toString('base64url');
  const data = `${header}.${payload}`;
  const signature = crypto.sign('RSA-SHA256', Buffer.from(data), privateKey).toString('base64url');
  return `${data}.${signature}`;
}

function makeMockUser(overrides: Partial<User> = {}): User {
  const now = new Date('2026-12-12T06:00:00.000Z');
  return {
    id: '11111111-1111-4111-8111-111111111111',
    cognitoSub: 'sub-student-1',
    email: 'aarav.cs23@mitsgwl.ac.in',
    fullName: 'Aarav Sharma',
    role: 'STUDENT',
    branch: 'Computer Science & Engineering',
    academicLabel: 'B.Tech • 6th Semester',
    batch: '2023-2027',
    semester: '6th Semester',
    enrollmentNo: '0901CS231042',
    avatarUrl: null,
    bio: 'Building Campus One',
    designation: null,
    officeHours: null,
    graduationYear: null,
    currentCompanyRole: null,
    isOpenToMentorship: false,
    isVerified: true,
    accountStatus: 'ACTIVE',
    profileCompleted: true,
    isOnline: true,
    lastSeen: now,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

// Clean Prisma property stubbing helper (Prisma delegates use Proxy traps incompatible with mock.method)
const restorers: Array<() => void> = [];

function stubPrismaProperty<K extends keyof typeof prisma>(
  prop: K,
  value: unknown,
): void {
  const existed = Object.prototype.hasOwnProperty.call(prisma, prop);
  const prevDescriptor = existed ? Object.getOwnPropertyDescriptor(prisma, prop) : undefined;
  Object.defineProperty(prisma, prop, {
    value,
    configurable: true,
    writable: true,
  });
  restorers.push(() => {
    if (existed && prevDescriptor) {
      Object.defineProperty(prisma, prop, prevDescriptor);
    } else {
      delete (prisma as unknown as Record<string, unknown>)[prop as string];
    }
  });
}

function stubTransactionPassThrough(): void {
  stubPrismaProperty('$transaction', async (fn: (tx: typeof prisma) => Promise<unknown>) =>
    fn(prisma),
  );
}

afterEach(() => {
  while (restorers.length > 0) {
    restorers.pop()?.();
  }
});

describe('Stage 2 - S3 Pre-signed Media Upload & Security', () => {
  it('validates MIME types, extensions, scopes, and prevents path traversal', () => {
    const key = buildSafeS3ObjectKey({
      userId: '11111111-1111-4111-8111-111111111111',
      fileName: 'campus_attachment',
      contentType: 'audio/mp4',
      scope: 'chat-media',
    });
    assert.ok(key.startsWith('chat-media/11111111-1111-4111-8111-111111111111/'));
    assert.ok(key.endsWith('-campus_attachment.m4a'));

    assert.throws(
      () =>
        buildSafeS3ObjectKey({
          userId: 'u1',
          fileName: '../secrets.pdf',
          contentType: 'application/pdf',
          scope: 'chat-media',
        }),
      (err: unknown) => err instanceof ApiError && err.statusCode === 400,
    );

    assert.throws(
      () =>
        buildSafeS3ObjectKey({
          userId: 'u1',
          fileName: 'payload.exe',
          contentType: 'application/pdf',
          scope: 'chat-media',
        }),
      (err: unknown) => err instanceof ApiError && err.errorCode === 'FILE_EXTENSION_MISMATCH',
    );
  });

  it('ignores client-supplied bucket and returns exact camelCase PresignedUploadResponseDto', async () => {
    let signedCommandBucket = '';
    let signedCommandContentType = '';
    let signedCommandKey = '';

    const response = await generatePresignedUploadV1(
      '11111111-1111-4111-8111-111111111111',
      {
        fileName: 'notes.pdf',
        contentType: 'application/pdf',
        scope: 'chat-media',
        bucket: 'attacker-controlled-bucket',
      },
      (params) =>
        createPresignedMediaUploadUrl(params, {
          signUrl: async (_client, command) => {
            signedCommandBucket = command.input.Bucket ?? '';
            signedCommandContentType = command.input.ContentType ?? '';
            signedCommandKey = command.input.Key ?? '';
            return `https://${signedCommandBucket}.s3.ap-southeast-2.amazonaws.com/${signedCommandKey}?X-Amz-Signature=mock`;
          },
        }),
    );

    assert.equal(signedCommandBucket, 'campus-one-mits-media-dev');
    assert.equal(signedCommandContentType, 'application/pdf');
    assert.deepEqual(Object.keys(response).sort(), ['expiresInSeconds', 'objectKey', 'uploadUrl']);
    assert.equal(response.expiresInSeconds, 300);
    assert.equal(response.objectKey, signedCommandKey);
    assert.ok(response.objectKey.startsWith('chat-media/11111111-1111-4111-8111-111111111111/'));
  });
});

describe('Stage 2 - Android /v1 REST API Integration & Authorization', () => {
  async function withHttpServer(fn: (baseUrl: string) => Promise<void>) {
    const app = createApp(testConfig);
    const server = http.createServer(app);
    await new Promise<void>((resolve) => server.listen(0, '127.0.0.1', resolve));
    const addr = server.address();
    assert.ok(addr && typeof addr === 'object');
    try {
      await fn(`http://127.0.0.1:${addr.port}`);
    } finally {
      await new Promise<void>((resolve, reject) =>
        server.close((err) => (err ? reject(err) : resolve())),
      );
    }
  }

  it('ignores requestedRole on POST /v1/auth/initiate and enforces institutional domain policy', async () => {
    stubPrismaProperty('adminAllowlist', { findUnique: async () => null });
    stubPrismaProperty('trustedRoleRecord', { findUnique: async () => null });
    stubPrismaProperty('user', { findUnique: async () => null });

    const res = await initiateAuthV1(
      { email: 'aarav.cs23@mitsgwl.ac.in', requestedRole: 'ADMIN' },
      {
        initiateEmailOtp: async () => ({ challengeName: 'EMAIL_OTP', session: 'sess-123' }),
        respondToEmailOtp: async () => ({
          accessToken: 'a',
          idToken: 'i',
          refreshToken: 'r',
          expiresInSeconds: 3600,
        }),
        verifyJwt: async () => ({
          sub: 'sub-1',
          email: 'aarav.cs23@mitsgwl.ac.in',
          emailVerified: true,
          tokenUse: 'id',
          cognitoGroups: [],
        }),
      },
    );

    assert.deepEqual(res.allowedRoles, ['STUDENT']);
    assert.equal(res.challengeName, 'EMAIL_OTP');
    assert.equal(res.session, 'sess-123');
    assert.equal(res.isReturningUser, false);
  });

  it('rejects unauthenticated requests across all protected /v1 endpoints with 401', async () => {
    await withHttpServer(async (baseUrl) => {
      const checks: Array<[string, string]> = [
        ['GET', '/v1/users/me'],
        ['GET', '/v1/chats?filter=ALL'],
        ['GET', '/v1/chats/11111111-1111-4111-8111-111111111111/messages'],
        ['POST', '/v1/media/presign-upload'],
        ['GET', '/v1/updates?category=ALL'],
        ['GET', '/v1/communities'],
        ['POST', '/v1/communities/11111111-1111-4111-8111-111111111111/join'],
        ['GET', '/v1/notifications'],
        ['POST', '/v1/notifications/read-all'],
        ['POST', '/v1/admin/announcements'],
      ];

      for (const [method, path] of checks) {
        const res = await fetch(`${baseUrl}${path}`, { method });
        assert.equal(res.status, 401, `${method} ${path} should require auth`);
      }
    });
  });

  it('returns camelCase UserProfileDto on GET /v1/users/me and blocks role escalation on PUT /v1/users/me and onboarding', async () => {
    const student = makeMockUser();
    const token = signTestCognitoIdToken({ sub: student.cognitoSub, email: student.email });

    stubPrismaProperty('user', {
      findUnique: async () => student,
      update: async ({ data }: { data: Record<string, unknown> }) => ({
        ...student,
        fullName: (data.fullName as string) ?? student.fullName,
        profileCompleted: true,
      }),
    });

    await withHttpServer(async (baseUrl) => {
      const meRes = await fetch(`${baseUrl}/v1/users/me`, {
        headers: {
          Authorization: `Bearer ${token}`,
          'X-Cognito-Region': TEST_REGION,
          'X-Cognito-Pool-Id': TEST_POOL_ID,
          'X-Cognito-Client-Id': TEST_CLIENT_ID,
          'X-S3-Media-Bucket': 'campus-one-mits-media-dev',
        },
      });
      assert.equal(meRes.status, 200);
      const profile = (await meRes.json()) as Record<string, unknown>;
      assert.equal(profile.fullName, 'Aarav Sharma');
      assert.equal(profile.department, 'Computer Science & Engineering');
      assert.equal(profile.institutionalId, '0901CS231042');
      assert.equal(profile.role, 'STUDENT');

      // Attempt privilege escalation to ADMIN via PUT /v1/users/me
      const tamperRes = await fetch(`${baseUrl}/v1/users/me`, {
        method: 'PUT',
        headers: {
          'Content-Type': 'application/json',
          Authorization: `Bearer ${token}`,
        },
        body: JSON.stringify({ ...profile, role: 'ADMIN' }),
      });
      assert.equal(tamperRes.status, 403);
      const errBody = (await tamperRes.json()) as { error_code: string };
      assert.equal(errBody.error_code, 'ROLE_MODIFICATION_FORBIDDEN');

      // Onboarding accepts requestedRole in DTO structurally but preserves DB role STUDENT
      const onboardRes = await fetch(`${baseUrl}/v1/auth/onboarding`, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          Authorization: `Bearer ${token}`,
        },
        body: JSON.stringify({
          fullName: 'Aarav Sharma',
          requestedRole: 'ADMIN',
          department: 'Computer Science & Engineering',
          academicLabel: 'B.Tech • 6th Sem',
          institutionalId: '0901CS231042',
          bio: 'MITS Student',
          semester: '6th Semester',
          batch: '2023-2027',
        }),
      });
      assert.equal(onboardRes.status, 200);
      const onboardProfile = (await onboardRes.json()) as Record<string, unknown>;
      assert.equal(onboardProfile.role, 'STUDENT');
    });
  });

  it('enforces chat membership on GET/POST /v1/chats/:chatId/messages and returns exact ChatMessageDto', async () => {
    const student = makeMockUser();
    const token = signTestCognitoIdToken({ sub: student.cognitoSub, email: student.email });
    const chatId = '22222222-2222-4222-8222-222222222222';

    stubPrismaProperty('user', { findUnique: async () => student });
    stubPrismaProperty('chat', {
      findUnique: async () => ({ id: chatId, chatType: 'ONE_TO_ONE', name: null }),
      update: async () => ({}),
    });

    // Case 1: Non-member blocked with 403
    stubPrismaProperty('chatMember', { findUnique: async () => null });
    await withHttpServer(async (baseUrl) => {
      const forbiddenRes = await fetch(`${baseUrl}/v1/chats/${chatId}/messages`, {
        headers: { Authorization: `Bearer ${token}` },
      });
      assert.equal(forbiddenRes.status, 403);
      const err = (await forbiddenRes.json()) as { error_code: string };
      assert.equal(err.error_code, 'NOT_CHAT_MEMBER');
    });

    // Case 2: Valid member receives camelCase ChatMessageDto[] & sends VOICE_NOTE message
    stubTransactionPassThrough();
    stubPrismaProperty('chatMember', {
      findUnique: async () => ({
        id: 'mem-1',
        chatId,
        userId: student.id,
        joinedAt: new Date(),
        isAdmin: false,
        isPinned: false,
        isArchived: false,
        isMuted: false,
        lastReadMessageId: null,
      }),
      findMany: async () => [{ userId: 'bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb' }],
    });
    stubPrismaProperty('message', {
      findMany: async () => [
        {
          id: '33333333-3333-4333-8333-333333333333',
          chatId,
          senderId: student.id,
          content: 'Voice update attached',
          mediaUrl: null,
          s3AttachmentKey: `chat-media/${student.id}/voice.m4a`,
          attachmentLabel: 'LabVoice.m4a',
          mediaType: 'VOICE_NOTE',
          voiceDurationSec: 12,
          clientMessageId: null,
          status: 'READ',
          createdAt: new Date(),
          updatedAt: new Date(),
          sender: { id: student.id, fullName: student.fullName, email: student.email },
        },
      ],
      create: async ({ data }: { data: Record<string, unknown> }) => ({
        id: '33333333-3333-4333-8333-333333333334',
        chatId,
        senderId: student.id,
        content: data.content,
        mediaUrl: null,
        s3AttachmentKey: data.s3AttachmentKey,
        attachmentLabel: data.attachmentLabel,
        mediaType: data.mediaType,
        voiceDurationSec: data.voiceDurationSec,
        clientMessageId: data.clientMessageId,
        status: 'SENT',
        createdAt: new Date(),
        updatedAt: new Date(),
        sender: { id: student.id, fullName: student.fullName, email: student.email },
      }),
    });
    stubPrismaProperty('messageRead', { create: async () => ({}) });
    stubPrismaProperty('notification', { createMany: async () => ({ count: 1 }) });

    await withHttpServer(async (baseUrl) => {
      const okRes = await fetch(`${baseUrl}/v1/chats/${chatId}/messages`, {
        headers: { Authorization: `Bearer ${token}` },
      });
      assert.equal(okRes.status, 200);
      const msgs = (await okRes.json()) as Array<Record<string, unknown>>;
      assert.equal(msgs.length, 1);
      assert.equal(msgs[0]?.attachmentType, 'VOICE_NOTE');
      assert.equal(msgs[0]?.voiceDurationSec, 12);
      assert.equal(msgs[0]?.isFromMe, true);
      assert.equal(msgs[0]?.status, 'READ');

      const sendRes = await fetch(`${baseUrl}/v1/chats/${chatId}/messages`, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          Authorization: `Bearer ${token}`,
        },
        body: JSON.stringify({
          body: 'Voice note',
          s3AttachmentKey: `chat-media/${student.id}/clip.m4a`,
          attachmentLabel: 'clip.m4a',
          attachmentType: 'VOICE_NOTE',
          voiceDurationSec: 8,
        }),
      });
      assert.equal(sendRes.status, 201);
      const createdMsg = (await sendRes.json()) as Record<string, unknown>;
      assert.equal(createdMsg.attachmentType, 'VOICE_NOTE');
      assert.equal(createdMsg.status, 'SENT');
    });
  });

  it('prevents duplicate community membership with 409 and enforces department eligibility', async () => {
    const student = makeMockUser({ branch: 'Mechanical Engineering' });
    const token = signTestCognitoIdToken({ sub: student.cognitoSub, email: student.email });
    const communityId = '44444444-4444-4444-8444-444444444444';

    stubPrismaProperty('user', { findUnique: async () => student });
    stubTransactionPassThrough();
    stubPrismaProperty('community', {
      findUnique: async () => ({
        id: communityId,
        name: 'CSE Coding Club',
        description: 'CSE only',
        categoryTag: 'Department',
        department: 'Computer Science & Engineering',
        batch: null,
        visibility: 'PUBLIC',
        leadUserId: '99999999-9999-4999-8999-999999999999',
        leadName: 'Dr. Verma',
        unreadPosts: 0,
        createdAt: new Date(),
        updatedAt: new Date(),
      }),
    });

    await withHttpServer(async (baseUrl) => {
      const deniedRes = await fetch(`${baseUrl}/v1/communities/${communityId}/join`, {
        method: 'POST',
        headers: { Authorization: `Bearer ${token}` },
      });
      assert.equal(deniedRes.status, 403);
      const err = (await deniedRes.json()) as { error_code: string };
      assert.equal(err.error_code, 'COMMUNITY_ELIGIBILITY_DENIED');
    });

    const cseStudent = makeMockUser({ branch: 'Computer Science & Engineering' });
    stubPrismaProperty('user', { findUnique: async () => cseStudent });
    stubPrismaProperty('communityMember', {
      findUnique: async () => ({
        id: 'cm-1',
        communityId,
        userId: cseStudent.id,
        status: 'JOINED',
        canManage: false,
        joinedAt: new Date(),
      }),
    });

    await withHttpServer(async (baseUrl) => {
      const dupRes = await fetch(`${baseUrl}/v1/communities/${communityId}/join`, {
        method: 'POST',
        headers: { Authorization: `Bearer ${token}` },
      });
      assert.equal(dupRes.status, 409);
      const err = (await dupRes.json()) as { error_code: string };
      assert.equal(err.error_code, 'ALREADY_COMMUNITY_MEMBER');
    });
  });

  it('blocks non-ADMIN users from /v1/admin/* and students from official updates', async () => {
    const student = makeMockUser({ role: 'STUDENT' });
    const studentToken = signTestCognitoIdToken({ sub: student.cognitoSub, email: student.email });

    stubPrismaProperty('user', { findUnique: async () => student });

    await withHttpServer(async (baseUrl) => {
      const adminRes = await fetch(`${baseUrl}/v1/admin/announcements`, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          Authorization: `Bearer ${studentToken}`,
        },
        body: JSON.stringify({
          title: 'Fake Exam Notice',
          body: 'Holiday tomorrow',
          category: 'CENTRAL',
          priority: 'CRITICAL',
        }),
      });
      assert.equal(adminRes.status, 403);
      const adminErr = (await adminRes.json()) as { error_code: string };
      assert.equal(adminErr.error_code, 'INSUFFICIENT_ROLE_PRIVILEGES');

      const updateRes = await fetch(`${baseUrl}/v1/updates`, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          Authorization: `Bearer ${studentToken}`,
        },
        body: JSON.stringify({
          title: 'Impersonated Official Notice',
          body: 'Official college alert',
          category: 'CENTRAL',
          isOfficial: true,
        }),
      });
      assert.equal(updateRes.status, 403);
      const updateErr = (await updateRes.json()) as { error_code: string };
      assert.equal(updateErr.error_code, 'OFFICIAL_ANNOUNCEMENT_FORBIDDEN');
    });
  });

  it('allows ADMIN to publish official announcements with audit logging and blocks self-modification', async () => {
    const admin = makeMockUser({
      id: '99999999-9999-4999-8999-999999999999',
      cognitoSub: 'sub-admin-1',
      email: 'admin@mitsgwalior.in',
      fullName: 'MITS Dean Admin',
      role: 'ADMIN',
    });
    const adminToken = signTestCognitoIdToken({ sub: admin.cognitoSub, email: admin.email });

    let auditLogged = false;
    stubPrismaProperty('user', {
      findUnique: async () => admin,
      findMany: async () => [{ id: admin.id }],
    });
    stubTransactionPassThrough();
    stubPrismaProperty('campusUpdate', {
      create: async () => ({
        id: '55555555-5555-4555-8555-555555555555',
        userId: admin.id,
        title: 'End-Sem Timetable',
        content: 'Schedule published on portal.',
        authorName: admin.fullName ?? 'MITS Admin',
        authorRole: 'ADMIN',
        departmentOrScope: 'Central Broadcast • Official',
        category: 'CENTRAL',
        mediaUrl: null,
        mediaType: null,
        attachmentTitle: null,
        visibility: 'CENTRAL',
        isOfficial: true,
        ackCount: 1,
        expiresAt: null,
        createdAt: new Date(),
        updatedAt: new Date(),
      }),
    });
    stubPrismaProperty('notification', { createMany: async () => ({ count: 1 }) });
    stubPrismaProperty('adminAuditLog', {
      create: async () => {
        auditLogged = true;
        return {};
      },
    });

    await withHttpServer(async (baseUrl) => {
      const okRes = await fetch(`${baseUrl}/v1/admin/announcements`, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          Authorization: `Bearer ${adminToken}`,
        },
        body: JSON.stringify({
          title: 'End-Sem Timetable',
          body: 'Schedule published on portal.',
          category: 'CENTRAL',
          priority: 'HIGH',
        }),
      });
      assert.equal(okRes.status, 201);
      assert.equal(auditLogged, true);
      const dto = (await okRes.json()) as Record<string, unknown>;
      assert.equal(dto.isOfficial, true);
      assert.equal(dto.authorRole, 'ADMIN');

      const selfRes = await fetch(`${baseUrl}/v1/admin/users/${admin.id}/verification`, {
        method: 'PATCH',
        headers: {
          'Content-Type': 'application/json',
          Authorization: `Bearer ${adminToken}`,
        },
        body: JSON.stringify({ accountStatus: 'SUSPENDED' }),
      });
      assert.equal(selfRes.status, 403);
      const err = (await selfRes.json()) as { error_code: string };
      assert.equal(err.error_code, 'SELF_MODIFICATION_FORBIDDEN');
    });
  });

  it('scopes notifications strictly to authenticated user and marks all read with 204', async () => {
    const student = makeMockUser();
    const token = signTestCognitoIdToken({ sub: student.cognitoSub, email: student.email });
    let queriedUserId = '';

    stubPrismaProperty('user', { findUnique: async () => student });
    stubPrismaProperty('notification', {
      findMany: async (args: { where?: { userId?: string } }) => {
        queriedUserId = args?.where?.userId ?? '';
        return [
          {
            id: '66666666-6666-4666-8666-666666666666',
            userId: student.id,
            title: 'Campus Alert',
            body: 'Exam hall updated',
            notificationType: 'COLLEGE_ALERT',
            category: 'ALERTS',
            priority: 'HIGH',
            referenceId: null,
            actionCommunityId: null,
            isRead: false,
            createdAt: new Date(),
          },
        ];
      },
      count: async () => 1,
      updateMany: async () => ({ count: 1 }),
    });

    await withHttpServer(async (baseUrl) => {
      const res = await fetch(`${baseUrl}/v1/notifications`, {
        headers: { Authorization: `Bearer ${token}` },
      });
      assert.equal(res.status, 200);
      assert.equal(res.headers.get('x-unread-count'), '1');
      assert.equal(queriedUserId, student.id);
      const list = (await res.json()) as Array<Record<string, unknown>>;
      assert.equal(list[0]?.isUnread, true);
      assert.equal(list[0]?.message, 'Exam hall updated');

      const readAllRes = await fetch(`${baseUrl}/v1/notifications/read-all`, {
        method: 'POST',
        headers: { Authorization: `Bearer ${token}` },
      });
      assert.equal(readAllRes.status, 204);
    });
  });

  it('returns exact Android camelCase arrays for GET /v1/chats, /v1/updates, /v1/communities and validates /v1/media/presign-upload', async () => {
    const student = makeMockUser();
    const token = signTestCognitoIdToken({ sub: student.cognitoSub, email: student.email });
    const peerId = '77777777-7777-4777-8777-777777777777';
    const chatId = '88888888-8888-4888-8888-888888888888';

    stubPrismaProperty('user', { findUnique: async () => student });
    stubPrismaProperty('chatMember', {
      findMany: async () => [
        {
          id: 'cm-chat-1',
          chatId,
          userId: student.id,
          isPinned: true,
          isArchived: false,
          isMuted: false,
          joinedAt: new Date(),
          chat: {
            id: chatId,
            chatType: 'ONE_TO_ONE',
            name: null,
            department: null,
            lastMessageAt: new Date(),
            createdAt: new Date(),
            members: [
              { userId: student.id, user: { id: student.id, fullName: student.fullName, email: student.email, role: 'STUDENT', branch: 'CSE', isOnline: true } },
              { userId: peerId, user: { id: peerId, fullName: 'Dr. Anurag Verma', email: 'verma@mitsgwalior.in', role: 'FACULTY', branch: 'CSE', isOnline: true } },
            ],
            messages: [{ content: 'See you in lab', attachmentLabel: null, mediaType: null, voiceDurationSec: null, createdAt: new Date() }],
          },
        },
      ],
    });
    stubPrismaProperty('message', {
      groupBy: async () => [{ chatId, _count: { _all: 2 } }],
    });
    stubPrismaProperty('campusUpdate', {
      findMany: async () => [
        {
          id: 'upd-1',
          userId: peerId,
          title: 'Campus Wi-Fi Upgrade',
          content: 'Core router maintenance tonight.',
          authorName: 'MITS IT Cell',
          authorRole: 'ADMIN',
          departmentOrScope: 'Central Broadcast',
          category: 'CENTRAL',
          mediaUrl: null,
          mediaType: null,
          attachmentTitle: null,
          visibility: 'CENTRAL',
          isOfficial: true,
          ackCount: 15,
          expiresAt: null,
          createdAt: new Date(),
          updatedAt: new Date(),
        },
      ],
    });
    stubPrismaProperty('community', {
      findMany: async () => [
        {
          id: 'comm-1',
          name: 'MITS AI & Robotics Club',
          description: 'ML & Robotics builders',
          categoryTag: 'Club',
          department: null,
          batch: null,
          visibility: 'PUBLIC',
          leadUserId: peerId,
          leadName: 'Dr. Anurag Verma',
          unreadPosts: 3,
          createdAt: new Date(),
          updatedAt: new Date(),
          members: [{ userId: student.id, status: 'JOINED', canManage: false }],
        },
      ],
    });

    await withHttpServer(async (baseUrl) => {
      const chatsRes = await fetch(`${baseUrl}/v1/chats?filter=UNREAD`, {
        headers: { Authorization: `Bearer ${token}` },
      });
      assert.equal(chatsRes.status, 200);
      const chats = (await chatsRes.json()) as Array<Record<string, unknown>>;
      assert.equal(chats.length, 1);
      assert.equal(chats[0]?.participantName, 'Dr. Anurag Verma');
      assert.equal(chats[0]?.unreadCount, 2);
      assert.equal(chats[0]?.isPinned, true);

      const updatesRes = await fetch(`${baseUrl}/v1/updates?category=CENTRAL`, {
        headers: { Authorization: `Bearer ${token}` },
      });
      assert.equal(updatesRes.status, 200);
      const updates = (await updatesRes.json()) as Array<Record<string, unknown>>;
      assert.equal(updates[0]?.title, 'Campus Wi-Fi Upgrade');
      assert.equal(updates[0]?.isOfficial, true);

      const commRes = await fetch(`${baseUrl}/v1/communities`, {
        headers: { Authorization: `Bearer ${token}` },
      });
      assert.equal(commRes.status, 200);
      const communities = (await commRes.json()) as Array<Record<string, unknown>>;
      assert.equal(communities[0]?.memberCount, 1);
      assert.equal(communities[0]?.isJoined, true);

      const badMimeRes = await fetch(`${baseUrl}/v1/media/presign-upload`, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          Authorization: `Bearer ${token}`,
        },
        body: JSON.stringify({
          fileName: 'exploit.html',
          contentType: 'text/html',
          scope: 'chat-media',
          bucket: 'anything',
        }),
      });
      assert.equal(badMimeRes.status, 400);
      const badMimeErr = (await badMimeRes.json()) as { error_code: string };
      assert.equal(badMimeErr.error_code, 'UNSUPPORTED_MEDIA_TYPE');
    });
  });
});

describe('Stage 2 - Engine.IO v4 / Socket.IO WebSocket Compatibility & WebRTC Signaling', () => {
  const userA = 'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa';
  const userB = 'bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb';
  const sharedChatId = 'cccccccc-cccc-4ccc-8ccc-cccccccccccc';
  const msgId = 'dddddddd-dddd-4ddd-8ddd-dddddddddddd';
  const unauthorizedTarget = 'eeeeeeee-eeee-4eee-8eee-eeeeeeeeeeee';

  async function connectAndroidStyleSocket(
    port: number,
    token: string,
  ): Promise<{
    ws: WebSocket;
    events: Array<{ event: string; payload: Record<string, unknown> }>;
    waitForEvent: (name: string, timeoutMs?: number) => Promise<Record<string, unknown>>;
  }> {
    const events: Array<{ event: string; payload: Record<string, unknown> }> = [];
    const waiters: Array<{
      name: string;
      resolve: (payload: Record<string, unknown>) => void;
    }> = [];

    const ws = new WebSocket(`ws://127.0.0.1:${port}/socket.io/?EIO=4&transport=websocket`, {
      headers: { Authorization: `Bearer ${token}` },
    });

    await new Promise<void>((resolve, reject) => {
      const timer = setTimeout(() => reject(new Error('Socket connect timeout')), 4000);
      ws.on('open', () => {
        ws.send('40');
      });
      ws.on('message', (data) => {
        const text = data.toString();
        if (text === '2') {
          ws.send('3');
          return;
        }
        if (text.startsWith('40')) {
          clearTimeout(timer);
          resolve();
          return;
        }
        if (text.startsWith('41') || text.startsWith('44')) {
          clearTimeout(timer);
          reject(new Error(`Socket rejected: ${text}`));
          return;
        }
        if (text.startsWith('42')) {
          const parsed = JSON.parse(text.slice(2)) as [string, Record<string, unknown>];
          const [event, payload] = parsed;
          const idx = waiters.findIndex((w) => w.name === event);
          if (idx >= 0) {
            const [w] = waiters.splice(idx, 1);
            w?.resolve(payload);
          } else {
            events.push({ event, payload });
          }
        }
      });
      ws.on('error', (err) => {
        clearTimeout(timer);
        reject(err);
      });
    });

    const waitForEvent = (name: string, timeoutMs = 4000): Promise<Record<string, unknown>> => {
      const existingIdx = events.findIndex((e) => e.event === name);
      if (existingIdx >= 0) {
        const [item] = events.splice(existingIdx, 1);
        return Promise.resolve(item!.payload);
      }
      return new Promise((resolve, reject) => {
        const timer = setTimeout(
          () => reject(new Error(`Timed out waiting for event '${name}'`)),
          timeoutMs,
        );
        waiters.push({
          name,
          resolve: (payload) => {
            clearTimeout(timer);
            resolve(payload);
          },
        });
      });
    };

    return { ws, events, waitForEvent };
  }

  it('supports Android Engine.IO v4 WebSocket handshake, typing, read receipts, official alerts, presence, and authorized WebRTC signaling', async () => {
    const app = createApp(testConfig);
    const httpServer = http.createServer(app);
    const counts = new Map<string, number>();

    const io = createSocketServer(httpServer, testConfig.corsAllowedOrigins, {
      verifyToken: async (token) => {
        if (token === 'token-a') {
          return {
            sub: 'sub-a',
            email: 'a@mitsgwl.ac.in',
            emailVerified: true,
            tokenUse: 'access',
            cognitoGroups: [],
          };
        }
        if (token === 'token-b') {
          return {
            sub: 'sub-b',
            email: 'b@mitsgwl.ac.in',
            emailVerified: true,
            tokenUse: 'access',
            cognitoGroups: [],
          };
        }
        throw new Error('Bad token');
      },
      findUserByCognitoSub: async (sub) => {
        if (sub === 'sub-a') {
          return {
            id: userA,
            cognitoSub: 'sub-a',
            email: 'a@mitsgwl.ac.in',
            fullName: 'User A',
            role: 'STUDENT',
            accountStatus: 'ACTIVE',
          };
        }
        if (sub === 'sub-b') {
          return {
            id: userB,
            cognitoSub: 'sub-b',
            email: 'b@mitsgwl.ac.in',
            fullName: 'User B',
            role: 'FACULTY',
            accountStatus: 'ACTIVE',
          };
        }
        return null;
      },
      getUserChatIds: async () => [sharedChatId],
      isChatMember: async (chatId, userId) =>
        chatId === sharedChatId && (userId === userA || userId === userB),
      markMessageRead: async () => true,
      canSignalTarget: async (senderId, _role, targetId) =>
        senderId === userA && targetId === userB,
      setPresence: async (userId, delta) => {
        const next = Math.max(0, (counts.get(userId) ?? 0) + delta);
        counts.set(userId, next);
        return { isOnline: next > 0 };
      },
    });

    await new Promise<void>((resolve) => httpServer.listen(0, '127.0.0.1', resolve));
    const addr = httpServer.address();
    assert.ok(addr && typeof addr === 'object');
    const port = addr.port;

    try {
      await assert.rejects(() => connectAndroidStyleSocket(port, 'invalid-token'));

      const clientA = await connectAndroidStyleSocket(port, 'token-a');
      const readyA = await clientA.waitForEvent('connection:ready');
      assert.equal(readyA.userId, userA);

      const clientB = await connectAndroidStyleSocket(port, 'token-b');
      await clientB.waitForEvent('connection:ready');

      const presenceOnline = await clientA.waitForEvent('presence:update');
      assert.equal(presenceOnline.userId, userB);
      assert.equal(presenceOnline.isOnline, true);

      clientA.ws.send(
        `42${JSON.stringify(['typing:status', { chatId: sharedChatId, isTyping: true }])}`,
      );
      const typingEvt = await clientB.waitForEvent('typing:status');
      assert.equal(typingEvt.chatId, sharedChatId);
      assert.equal(typingEvt.isTyping, true);

      clientB.ws.send(
        `42${JSON.stringify(['message:read', { chatId: sharedChatId, messageId: msgId }])}`,
      );
      const readEvt = await clientA.waitForEvent('message:read');
      assert.equal(readEvt.chatId, sharedChatId);
      assert.equal(readEvt.messageId, msgId);
      assert.equal(readEvt.readByUserId, userB);

      emitToAllAuthenticated('alert:official', {
        title: 'Campus Alert',
        message: 'Library open 24x7 during exams',
      });
      const alertEvt = await clientA.waitForEvent('alert:official');
      assert.equal(alertEvt.title, 'Campus Alert');
      assert.equal(alertEvt.message, 'Library open 24x7 during exams');

      clientA.ws.send(
        `42${JSON.stringify([
          'webrtc:signal',
          { targetUserId: userB, signalType: 'offer', payload: '{"sdp":"v=0..."}' },
        ])}`,
      );
      const rtcEvt = await clientB.waitForEvent('webrtc:signal');
      assert.equal(rtcEvt.fromUserId, userA);
      assert.equal(rtcEvt.signalType, 'offer');
      assert.equal(rtcEvt.payload, '{"sdp":"v=0..."}');

      clientA.ws.send(
        `42${JSON.stringify([
          'webrtc:signal',
          { targetUserId: unauthorizedTarget, signalType: 'offer', payload: 'x' },
        ])}`,
      );
      const errEvt = await clientA.waitForEvent('socket:error');
      assert.equal(errEvt.code, 'FORBIDDEN');

      clientB.ws.close();
      const presenceOffline = await clientA.waitForEvent('presence:update');
      assert.equal(presenceOffline.userId, userB);
      assert.equal(presenceOffline.isOnline, false);

      clientA.ws.close();
    } finally {
      unregisterSocketServer();
      await new Promise<void>((resolve) => io.close(() => resolve()));
      await new Promise<void>((resolve) => httpServer.close(() => resolve()));
    }
  });
});
