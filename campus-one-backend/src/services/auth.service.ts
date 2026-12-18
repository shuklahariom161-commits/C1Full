import type { User, UserRole } from '@prisma/client';
import { prisma } from '../config/database.js';
import { getConfig } from '../config/env.js';
import type { VerifiedCognitoClaims } from '../types/express.js';
import { ApiError } from '../utils/ApiError.js';
import { createPrismaRoleLookup, resolveTrustedUserRole } from './roleResolver.service.js';

export interface SanitizedUserDto {
  id: string;
  email: string;
  full_name: string | null;
  role: UserRole;
  branch: string | null;
  semester: string | null;
  enrollment_no: string | null;
  avatar_url: string | null;
  bio: string | null;
  designation: string | null;
  office_hours: string | null;
  graduation_year: string | null;
  current_company_role: string | null;
  is_open_to_mentorship: boolean;
  profile_completed: boolean;
  is_online: boolean;
  last_seen: string | null;
  created_at: string;
  updated_at: string;
}

export function toSanitizedUserDto(user: User): SanitizedUserDto {
  return {
    id: user.id,
    email: user.email,
    full_name: user.fullName,
    role: user.role,
    branch: user.branch,
    semester: user.semester,
    enrollment_no: user.enrollmentNo,
    avatar_url: user.avatarUrl,
    bio: user.bio,
    designation: user.designation,
    office_hours: user.officeHours,
    graduation_year: user.graduationYear,
    current_company_role: user.currentCompanyRole,
    is_open_to_mentorship: user.isOpenToMentorship,
    profile_completed: user.profileCompleted,
    is_online: user.isOnline,
    last_seen: user.lastSeen ? user.lastSeen.toISOString() : null,
    created_at: user.createdAt.toISOString(),
    updated_at: user.updatedAt.toISOString(),
  };
}

export interface VerifyUserResult {
  user: SanitizedUserDto;
  role: UserRole;
  profile_completed: boolean;
  is_new_user: boolean;
}

export async function verifyAndSyncCognitoUser(
  claims: VerifiedCognitoClaims,
): Promise<VerifyUserResult> {
  const config = getConfig();
  const roleLookup = createPrismaRoleLookup(prisma);
  const { normalizedEmail, role } = await resolveTrustedUserRole(
    claims.email,
    config,
    roleLookup,
  );

  const now = new Date();
  const existingBySub = await prisma.user.findUnique({
    where: { cognitoSub: claims.sub },
  });

  if (existingBySub) {
    if (existingBySub.accountStatus === 'SUSPENDED') {
      throw ApiError.forbidden(
        'Your Campus One account has been suspended by administration.',
        'ACCOUNT_SUSPENDED',
      );
    }

    const updatedUser = await prisma.$transaction(async (tx) => {
      const user = await tx.user.update({
        where: { id: existingBySub.id },
        data: {
          email: normalizedEmail,
          role,
          isOnline: true,
          lastSeen: now,
        },
      });
      await tx.userPresence.upsert({
        where: { userId: user.id },
        create: { userId: user.id, isOnline: true, lastSeen: now, activeSocketCount: 0 },
        update: { isOnline: true, lastSeen: now },
      });
      return user;
    });

    return {
      user: toSanitizedUserDto(updatedUser),
      role: updatedUser.role,
      profile_completed: updatedUser.profileCompleted,
      is_new_user: false,
    };
  }

  const createdUser = await prisma.$transaction(async (tx) => {
    const user = await tx.user.create({
      data: {
        cognitoSub: claims.sub,
        email: normalizedEmail,
        role,
        isVerified: true,
        accountStatus: 'ACTIVE',
        isOnline: true,
        lastSeen: now,
        profileCompleted: false,
      },
    });
    await tx.userPresence.create({
      data: { userId: user.id, isOnline: true, lastSeen: now, activeSocketCount: 0 },
    });
    return user;
  });

  return {
    user: toSanitizedUserDto(createdUser),
    role: createdUser.role,
    profile_completed: createdUser.profileCompleted,
    is_new_user: true,
  };
}
