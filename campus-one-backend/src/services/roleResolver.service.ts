import type { PrismaClient, UserRole } from '@prisma/client';
import type { AppConfig } from '../config/env.js';
import { ApiError } from '../utils/ApiError.js';
import {
  extractEmailDomain,
  FACULTY_ALUMNI_EMAIL_DOMAIN,
  isValidEmailFormat,
  normalizeEmail,
  STUDENT_EMAIL_DOMAIN,
} from '../utils/emailValidation.js';

export interface TrustedRoleLookup {
  findActiveRoleByEmail(normalizedEmail: string): Promise<UserRole | null>;
}

export function createPrismaRoleLookup(prismaClient: PrismaClient): TrustedRoleLookup {
  return {
    async findActiveRoleByEmail(normalizedEmail: string): Promise<UserRole | null> {
      const adminEntry = await prismaClient.adminAllowlist.findUnique({
        where: { email: normalizedEmail },
        select: { isActive: true },
      });
      if (adminEntry?.isActive) {
        return 'ADMIN';
      }

      const record = await prismaClient.trustedRoleRecord.findUnique({
        where: { email: normalizedEmail },
        select: { assignedRole: true, isActive: true },
      });
      if (!record || !record.isActive) {
        return null;
      }
      return record.assignedRole;
    },
  };
}

/**
 * Strictly resolves an account's institutional role on the backend.
 *
 * Rules:
 * 1. ADMIN: Only explicitly authorized administrator allowlist emails (env or active DB record).
 * 2. @mitsgwalior.in: Assigned FACULTY by default (unless explicitly mapped as ALUMNI or in DB records).
 * 3. @mitsgwl.ac.in: Assigned STUDENT (unless explicitly mapped in trusted records).
 * 4. Any other domain (not explicitly admin-allowlisted): Rejected with HTTP 403.
 */
export async function resolveTrustedUserRole(
  rawEmail: string,
  config: Pick<
    AppConfig,
    'adminAllowlistEmails' | 'facultyAllowlistEmails' | 'alumniAllowlistEmails'
  >,
  roleLookup: TrustedRoleLookup,
): Promise<{ normalizedEmail: string; role: UserRole }> {
  const normalizedEmail = normalizeEmail(rawEmail);

  if (!isValidEmailFormat(normalizedEmail)) {
    throw ApiError.forbidden('Invalid college email format.', 'INVALID_EMAIL_FORMAT');
  }

  // 1. Explicit administrator allowlist (environment configuration)
  if (config.adminAllowlistEmails.has(normalizedEmail)) {
    return { normalizedEmail, role: 'ADMIN' };
  }

  // 2. Trusted PostgreSQL institutional roster / allowlist
  const trustedRecordRole = await roleLookup.findActiveRoleByEmail(normalizedEmail);
  if (trustedRecordRole) {
    return { normalizedEmail, role: trustedRecordRole };
  }

  const domain = extractEmailDomain(normalizedEmail);

  // 3. @mitsgwalior.in domain directly assigned as FACULTY (unless mapped as ALUMNI)
  if (domain === FACULTY_ALUMNI_EMAIL_DOMAIN) {
    if (config.alumniAllowlistEmails.has(normalizedEmail)) {
      return { normalizedEmail, role: 'ALUMNI' };
    }
    return { normalizedEmail, role: 'FACULTY' };
  }

  // 4. Student domain @mitsgwl.ac.in
  if (domain === STUDENT_EMAIL_DOMAIN) {
    return { normalizedEmail, role: 'STUDENT' };
  }

  // 5. Reject any non-MITS domain
  throw ApiError.forbidden(
    'Unauthorized email domain. Use an official MITS Gwalior college email address.',
    'UNAUTHORIZED_EMAIL_DOMAIN',
  );
}