import type { User } from '@prisma/client';
import { z } from 'zod';
import { prisma } from '../../config/database.js';
import { ApiError } from '../../utils/ApiError.js';
import { type AndroidUserProfileDto, toAndroidUserProfileDto } from '../../utils/androidMappers.js';

export const updateProfileV1Schema = z.object({
  id: z.string().optional(),
  email: z.string().optional(),
  fullName: z.string().trim().min(2, 'Full name must be at least 2 characters.').max(100),
  role: z.string().trim().optional(),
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
  isVerified: z.boolean().optional(),
  isOnline: z.boolean().optional(),
  semester: z.string().trim().max(40).optional().default(''),
  batch: z.string().trim().max(40).optional().default(''),
  designation: z.string().trim().max(100).optional().default(''),
  officeHours: z.string().trim().max(120).optional().default(''),
  graduationYear: z.string().trim().max(30).optional().default(''),
  currentCompanyRole: z.string().trim().max(140).optional().default(''),
  isOpenToMentorship: z.boolean().optional().default(false),
});

export type UpdateProfileV1Input = z.infer<typeof updateProfileV1Schema>;

export function getCurrentUserV1(user: User): AndroidUserProfileDto {
  return toAndroidUserProfileDto(user);
}

export async function updateCurrentUserV1(
  currentUser: User,
  input: UpdateProfileV1Input,
): Promise<AndroidUserProfileDto> {
  // Strictly block users from modifying their own role via profile updates
  if (input.role && input.role.toUpperCase() !== currentUser.role) {
    throw ApiError.forbidden(
      'Users cannot modify their own institutional role.',
      'ROLE_MODIFICATION_FORBIDDEN',
    );
  }

  if (input.institutionalId && input.institutionalId !== currentUser.enrollmentNo) {
    const conflicting = await prisma.user.findUnique({
      where: { enrollmentNo: input.institutionalId },
      select: { id: true },
    });
    if (conflicting && conflicting.id !== currentUser.id) {
      throw ApiError.conflict(
        'This enrollment / institutional ID is already linked to another account.',
        'ENROLLMENT_NO_TAKEN',
      );
    }
  }

  const updated = await prisma.user.update({
    where: { id: currentUser.id },
    data: {
      fullName: input.fullName,
      branch: input.department,
      academicLabel: input.academicLabel || currentUser.academicLabel,
      enrollmentNo: input.institutionalId || currentUser.enrollmentNo,
      bio: input.bio,
      semester: input.semester || currentUser.semester,
      batch: input.batch || currentUser.batch,
      designation: input.designation || currentUser.designation,
      officeHours: input.officeHours || currentUser.officeHours,
      graduationYear: input.graduationYear || currentUser.graduationYear,
      currentCompanyRole: input.currentCompanyRole || currentUser.currentCompanyRole,
      isOpenToMentorship: currentUser.role === 'ALUMNI' ? input.isOpenToMentorship : false,
      lastSeen: new Date(),
    },
  });

  return toAndroidUserProfileDto(updated);
}
