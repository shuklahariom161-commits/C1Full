import { z } from 'zod';
import {
  initiateCognitoEmailOtp,
  respondToCognitoEmailOtp,
  verifyCognitoJwt,
} from '../../config/cognito.js';
import { prisma } from '../../config/database.js';
import { getConfig } from '../../config/env.js';
import { ApiError } from '../../utils/ApiError.js';
import { type AndroidUserProfileDto, toAndroidUserProfileDto } from '../../utils/androidMappers.js';
import { verifyAndSyncCognitoUser } from '../auth.service.js';
import { createPrismaRoleLookup, resolveTrustedUserRole } from '../roleResolver.service.js';

export const initiateAuthV1Schema = z.object({
  email: z.string().trim().email('Enter a valid college email address.').max(254),
  // Accepted for Android DTO compatibility; never trusted by backend authorization
  requestedRole: z.string().trim().max(40).nullable().optional(),
});

export const verifyEmailV1Schema = z.object({
  email: z.string().trim().email('Enter a valid college email address.').max(254),
  otpCode: z.string().trim().regex(/^\d{8}$/, 'Verification code must be a 8-digit OTP.'),
  session: z.string().trim().min(1, 'Cognito challenge session is required.').max(4096),
});

export const completeOnboardingV1Schema = z.object({
  fullName: z.string().trim().min(2, 'Full name must be at least 2 characters.').max(100),
  // Accepted for Android DTO compatibility; strictly ignored on server
  requestedRole: z.string().trim().max(40).optional(),
  department: z.string().trim().min(2, 'Department is required.').max(100),
  academicLabel: z.string().trim().max(120).optional().default(''),
  institutionalId: z
    .string()
    .trim()
    .max(40)
    .regex(/^[A-Za-z0-9_-]*$/, 'Institutional ID may only contain letters, numbers, hyphens, and underscores.')
    .transform((v) => v.toUpperCase())
    .optional()
    .default(''),
  bio: z.string().trim().max(300).optional().default(''),
  semester: z.string().trim().max(40).optional().default(''),
  batch: z.string().trim().max(40).optional().default(''),
  designation: z.string().trim().max(100).optional().default(''),
  officeHours: z.string().trim().max(120).optional().default(''),
  graduationYear: z.string().trim().max(30).optional().default(''),
  currentCompanyRole: z.string().trim().max(140).optional().default(''),
  isOpenToMentorship: z.boolean().optional().default(false),
});

export interface InitiateAuthResponseDto {
  challengeName: string;
  session: string;
  isReturningUser: boolean;
  allowedRoles: string[];
}

export interface AuthSessionResponseDto {
  userId: string;
  accessToken: string;
  refreshToken: string;
  role: string;
  requiresOnboarding: boolean;
  expiresAtEpochMs: number;
}

export interface CognitoAuthOperations {
  initiateEmailOtp: typeof initiateCognitoEmailOtp;
  respondToEmailOtp: typeof respondToCognitoEmailOtp;
  verifyJwt: typeof verifyCognitoJwt;
}

const defaultCognitoOps: CognitoAuthOperations = {
  initiateEmailOtp: initiateCognitoEmailOtp,
  respondToEmailOtp: respondToCognitoEmailOtp,
  verifyJwt: verifyCognitoJwt,
};

export async function initiateAuthV1(
  input: z.infer<typeof initiateAuthV1Schema>,
  ops: CognitoAuthOperations = defaultCognitoOps,
): Promise<InitiateAuthResponseDto> {
  const config = getConfig();
  const roleLookup = createPrismaRoleLookup(prisma);
  const { normalizedEmail, role } = await resolveTrustedUserRole(input.email, config, roleLookup);

  const existingUser = await prisma.user.findUnique({
    where: { email: normalizedEmail },
    select: { profileCompleted: true, accountStatus: true },
  });

  if (existingUser?.accountStatus === 'SUSPENDED') {
    throw ApiError.forbidden(
      'Your Campus One account has been suspended by administration.',
      'ACCOUNT_SUSPENDED',
    );
  }

  const challenge = await ops.initiateEmailOtp(normalizedEmail);

  return {
    challengeName: challenge.challengeName,
    session: challenge.session,
    isReturningUser: Boolean(existingUser?.profileCompleted),
    allowedRoles: [role],
  };
}

export async function verifyEmailV1(
  input: z.infer<typeof verifyEmailV1Schema>,
  ops: CognitoAuthOperations = defaultCognitoOps,
): Promise<AuthSessionResponseDto> {
  const config = getConfig();
  const roleLookup = createPrismaRoleLookup(prisma);
  // Pre-validate email domain/allowlist before completing Cognito challenge
  await resolveTrustedUserRole(input.email, config, roleLookup);

  const tokens = await ops.respondToEmailOtp({
    email: input.email,
    otpCode: input.otpCode,
    session: input.session,
  });

  // Verify the Cognito token cryptographically using aws-jwt-verify before provisioning DB user
  const verificationToken = tokens.idToken || tokens.accessToken;
  const claims = await ops.verifyJwt(verificationToken);

  if (!claims.emailVerified) {
    throw ApiError.forbidden(
      'College email must be verified in AWS Cognito.',
      'EMAIL_NOT_VERIFIED',
    );
  }

  const synced = await verifyAndSyncCognitoUser(claims);

  return {
    userId: synced.user.id,
    accessToken: tokens.accessToken,
    refreshToken: tokens.refreshToken,
    role: synced.role,
    requiresOnboarding: !synced.profile_completed,
    expiresAtEpochMs: Date.now() + tokens.expiresInSeconds * 1000,
  };
}

export async function completeOnboardingV1(
  userId: string,
  input: z.infer<typeof completeOnboardingV1Schema>,
): Promise<AndroidUserProfileDto> {
  const existingUser = await prisma.user.findUnique({
    where: { id: userId },
  });

  if (!existingUser) {
    throw ApiError.notFound('Authenticated user not found.', 'USER_NOT_FOUND');
  }

  if (existingUser.role === 'STUDENT' && !input.institutionalId) {
    throw ApiError.badRequest(
      'Enrollment number is required for Student onboarding.',
      'ENROLLMENT_NUMBER_REQUIRED',
      [{ field: 'institutionalId', message: 'Enrollment number is required for Students.' }],
    );
  }

  if (input.institutionalId) {
    const conflicting = await prisma.user.findUnique({
      where: { enrollmentNo: input.institutionalId },
      select: { id: true },
    });
    if (conflicting && conflicting.id !== existingUser.id) {
      throw ApiError.conflict(
        'This enrollment / institutional ID is already linked to another account.',
        'ENROLLMENT_NO_TAKEN',
      );
    }
  }

  const updated = await prisma.user.update({
    where: { id: existingUser.id },
    data: {
      fullName: input.fullName,
      branch: input.department,
      academicLabel: input.academicLabel || existingUser.academicLabel,
      enrollmentNo: input.institutionalId || existingUser.enrollmentNo,
      bio: input.bio,
      semester: input.semester || existingUser.semester,
      batch: input.batch || existingUser.batch,
      designation: input.designation || existingUser.designation,
      officeHours: input.officeHours || existingUser.officeHours,
      graduationYear: input.graduationYear || existingUser.graduationYear,
      currentCompanyRole: input.currentCompanyRole || existingUser.currentCompanyRole,
      isOpenToMentorship: existingUser.role === 'ALUMNI' ? input.isOpenToMentorship : false,
      profileCompleted: true,
      isOnline: true,
      lastSeen: new Date(),
    },
  });

  return toAndroidUserProfileDto(updated);
}
