import assert from 'node:assert/strict';
import { describe, it } from 'node:test';
import { loadConfig } from '../src/config/env.js';
import {
  resolveTrustedUserRole,
  type TrustedRoleLookup,
} from '../src/services/roleResolver.service.js';
import { setupProfileSchema } from '../src/services/user.service.js';
import { ApiError } from '../src/utils/ApiError.js';
import {
  extractEmailDomain,
  isCampusEmailDomain,
  isValidEmailFormat,
  normalizeEmail,
} from '../src/utils/emailValidation.js';

describe('Campus One Stage 1 - Email & Domain Validation', () => {
  it('normalizes whitespace and casing', () => {
    assert.equal(normalizeEmail('  Aarav.CS23@MITSGWL.AC.IN  '), 'aarav.cs23@mitsgwl.ac.in');
  });

  it('validates official MITS domains and rejects public domains', () => {
    assert.equal(isValidEmailFormat('student@mitsgwl.ac.in'), true);
    assert.equal(extractEmailDomain('faculty@mitsgwalior.in'), 'mitsgwalior.in');
    assert.equal(isCampusEmailDomain('student@mitsgwl.ac.in'), true);
    assert.equal(isCampusEmailDomain('faculty@mitsgwalior.in'), true);
    assert.equal(isCampusEmailDomain('user@gmail.com'), false);
    assert.equal(isCampusEmailDomain('fake@sub.mitsgwl.ac.in'), false);
  });
});

describe('Campus One Stage 1 - Trusted Role Resolver', () => {
  const emptyLookup: TrustedRoleLookup = {
    async findActiveRoleByEmail() {
      return null;
    },
  };

  const baseConfig = {
    adminAllowlistEmails: new Set(['dean.admin@mitsgwalior.in']),
    facultyAllowlistEmails: new Set(['prof.sharma@mitsgwalior.in']),
    alumniAllowlistEmails: new Set(['alumnus.2019@mitsgwalior.in']),
  };

  it('assigns STUDENT to @mitsgwl.ac.in accounts', async () => {
    const res = await resolveTrustedUserRole('  Riya23@mitsgwl.ac.in ', baseConfig, emptyLookup);
    assert.equal(res.normalizedEmail, 'riya23@mitsgwl.ac.in');
    assert.equal(res.role, 'STUDENT');
  });

  it('assigns ADMIN strictly from explicit allowlist', async () => {
    const res = await resolveTrustedUserRole('dean.admin@mitsgwalior.in', baseConfig, emptyLookup);
    assert.equal(res.role, 'ADMIN');
  });

  it('assigns FACULTY or ALUMNI on @mitsgwalior.in via trusted database record', async () => {
    const dbLookup: TrustedRoleLookup = {
      async findActiveRoleByEmail(email) {
        if (email === 'dr.verma@mitsgwalior.in') return 'FACULTY';
        if (email === 'grad.2021@mitsgwalior.in') return 'ALUMNI';
        return null;
      },
    };

    const faculty = await resolveTrustedUserRole('dr.verma@mitsgwalior.in', baseConfig, dbLookup);
    assert.equal(faculty.role, 'FACULTY');

    const alumni = await resolveTrustedUserRole('grad.2021@mitsgwalior.in', baseConfig, dbLookup);
    assert.equal(alumni.role, 'ALUMNI');
  });

  it('assigns FACULTY or ALUMNI on @mitsgwalior.in via configured roster allowlists', async () => {
    const faculty = await resolveTrustedUserRole('prof.sharma@mitsgwalior.in', baseConfig, emptyLookup);
    assert.equal(faculty.role, 'FACULTY');

    const alumni = await resolveTrustedUserRole('alumnus.2019@mitsgwalior.in', baseConfig, emptyLookup);
    assert.equal(alumni.role, 'ALUMNI');
  });

  it('rejects unmapped @mitsgwalior.in emails with HTTP 403 instead of guessing Faculty vs Alumni', async () => {
    await assert.rejects(
      () => resolveTrustedUserRole('unknown.person@mitsgwalior.in', baseConfig, emptyLookup),
      (err: unknown) =>
        err instanceof ApiError &&
        err.statusCode === 403 &&
        err.errorCode === 'TRUSTED_ROLE_MAPPING_REQUIRED',
    );
  });

  it('rejects unauthorized external domains with HTTP 403', async () => {
    await assert.rejects(
      () => resolveTrustedUserRole('outsider@gmail.com', baseConfig, emptyLookup),
      (err: unknown) =>
        err instanceof ApiError &&
        err.statusCode === 403 &&
        err.errorCode === 'UNAUTHORIZED_EMAIL_DOMAIN',
    );
  });
});

describe('Campus One Stage 1 - Setup Profile Schema Security', () => {
  it('accepts valid student profile setup payload', () => {
    const parsed = setupProfileSchema.safeParse({
      full_name: 'Aarav Sharma',
      branch: 'Computer Science & Engineering',
      semester: '6th Semester',
      enrollment_no: '0901cs231042',
      bio: 'Android & Cloud enthusiast',
    });

    assert.equal(parsed.success, true);
    if (parsed.success) {
      assert.equal(parsed.data.enrollment_no, '0901CS231042');
    }
  });

  it('blocks privilege escalation attempts via protected keys in request body', () => {
    const parsed = setupProfileSchema.safeParse({
      full_name: 'Attacker User',
      branch: 'CSE',
      role: 'ADMIN',
    });

    assert.equal(parsed.success, false);
    if (!parsed.success) {
      assert.ok(parsed.error.issues.some((issue) => issue.path.includes('role')));
    }
  });

  it('rejects non-HTTPS avatar URLs', () => {
    const parsed = setupProfileSchema.safeParse({
      full_name: 'Aarav Sharma',
      branch: 'CSE',
      avatar_url: 'http://insecure.example.com/avatar.png',
    });

    assert.equal(parsed.success, false);
  });
});

describe('Campus One Stage 1 - Environment Config Loader', () => {
  it('validates complete env configuration', () => {
    const cfg = loadConfig({
      PORT: '5000',
      NODE_ENV: 'test',
      DATABASE_URL: 'postgresql://user:pass@localhost:5432/campus_one',
      AWS_REGION: 'ap-southeast-2',
      AWS_COGNITO_USER_POOL_ID: 'ap-southeast-2_7P6En4J0x',
      AWS_COGNITO_CLIENT_ID: '17fc1cbtaap4t1pmanqhukap9',
      AWS_S3_MEDIA_BUCKET: 'campus-one-mits-media-dev',
      ADMIN_ALLOWLIST_EMAILS: 'Admin@mitsgwalior.in',
    });

    assert.equal(cfg.port, 5000);
    assert.equal(cfg.adminAllowlistEmails.has('admin@mitsgwalior.in'), true);
  });

  it('throws on invalid DATABASE_URL', () => {
    assert.throws(() =>
      loadConfig({
        DATABASE_URL: 'mysql://localhost/bad',
        AWS_COGNITO_USER_POOL_ID: 'ap-southeast-2_7P6En4J0x',
        AWS_COGNITO_CLIENT_ID: '17fc1cbtaap4t1pmanqhukap9',
        AWS_S3_MEDIA_BUCKET: 'campus-one-mits-media-dev',
      }),
    );
  });
});

describe('Campus One Stage 1 - Express HTTP Smoke Tests', async () => {
  const { default: http } = await import('node:http');
  const { createApp } = await import('../src/app.js');

  const testConfig = loadConfig({
    PORT: '5000',
    NODE_ENV: 'test',
    DATABASE_URL: 'postgresql://user:pass@127.0.0.1:59999/campus_one',
    AWS_REGION: 'ap-southeast-2',
    AWS_COGNITO_USER_POOL_ID: 'ap-southeast-2_7P6En4J0x',
    AWS_COGNITO_CLIENT_ID: '17fc1cbtaap4t1pmanqhukap9',
    AWS_S3_MEDIA_BUCKET: 'campus-one-mits-media-dev',
    CORS_ALLOWED_ORIGINS: 'http://localhost:3000,http://10.0.2.2:5000',
  });

  async function withTestServer(fn: (baseUrl: string) => Promise<void>) {
    const app = createApp(testConfig);
    const server = http.createServer(app);
    await new Promise<void>((resolve) => server.listen(0, '127.0.0.1', resolve));
    const addr = server.address();
    assert.ok(addr && typeof addr === 'object');
    const baseUrl = `http://127.0.0.1:${addr.port}`;
    try {
      await fn(baseUrl);
    } finally {
      await new Promise<void>((resolve, reject) =>
        server.close((err) => (err ? reject(err) : resolve())),
      );
    }
  }

  it('rejects unauthenticated requests to protected Stage 1 endpoints with 401', async () => {
    await withTestServer(async (baseUrl) => {
      const verifyRes = await fetch(`${baseUrl}/api/auth/verify-user`, { method: 'POST' });
      assert.equal(verifyRes.status, 401);
      const verifyBody = (await verifyRes.json()) as { success: boolean; error_code: string };
      assert.equal(verifyBody.success, false);
      assert.equal(verifyBody.error_code, 'MISSING_BEARER_HEADER');

      const setupRes = await fetch(`${baseUrl}/api/users/setup-profile`, { method: 'POST' });
      assert.equal(setupRes.status, 401);

      const meRes = await fetch(`${baseUrl}/api/users/me`);
      assert.equal(meRes.status, 401);
    });
  });

  it('returns 404 JSON envelope for unknown routes and 400 for malformed JSON', async () => {
    await withTestServer(async (baseUrl) => {
      const notFoundRes = await fetch(`${baseUrl}/api/nonexistent`);
      assert.equal(notFoundRes.status, 404);
      const notFoundBody = (await notFoundRes.json()) as { error_code: string };
      assert.equal(notFoundBody.error_code, 'ROUTE_NOT_FOUND');

      const badJsonRes = await fetch(`${baseUrl}/api/auth/verify-user`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: '{bad-json',
      });
      assert.equal(badJsonRes.status, 400);
      const badJsonBody = (await badJsonRes.json()) as { error_code: string };
      assert.equal(badJsonBody.error_code, 'INVALID_JSON');
    });
  });

  it('blocks disallowed web CORS origins without crashing', async () => {
    await withTestServer(async (baseUrl) => {
      const corsRes = await fetch(`${baseUrl}/api/users/me`, {
        headers: { Origin: 'https://untrusted.example.com' },
      });
      assert.equal(corsRes.status, 403);
      const body = (await corsRes.json()) as { error_code: string };
      assert.equal(body.error_code, 'CORS_FORBIDDEN');
    });
  });
});

