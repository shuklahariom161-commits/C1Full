import { z } from 'zod';
import { prisma } from '../config/database.js';
import { ApiError } from '../utils/ApiError.js';
import { type SanitizedUserDto, toSanitizedUserDto } from './auth.service.js';

const PROTECTED_PROFILE_KEYS = new Set([
  'role',
  'cognito_sub',
  'cognitoSub',
  'id',
  'email',
  'profile_completed',
  'profileCompleted',
]);

export const setupProfileSchema = z
  .object({
    full_name: z
      .string()
      .trim()
      .min(2, 'Full name must be at least 2 characters.')
      .max(100, 'Full name cannot exceed 100 characters.'),
    branch: z
      .string()
      .trim()
      .min(2, 'Branch or department is required.')
      .max(100, 'Branch cannot exceed 100 characters.'),
    semester: z
      .string()
      .trim()
      .max(40, 'Semester cannot exceed 40 characters.')
      .optional(),
    enrollment_no: z
      .string()
      .trim()
      .min(4, 'Enrollment / ID number must be at least 4 characters.')
      .max(40, 'Enrollment / ID number cannot exceed 40 characters.')
      .regex(/^[A-Za-z0-9_-]+$/, 'Enrollment / ID number may only contain letters, numbers, hyphens, and underscores.')
      .transform((val) => val.toUpperCase())
      .optional(),
    avatar_url: z
      .string()
      .trim()
      .max(500, 'Avatar URL cannot exceed 500 characters.')
      .url('Avatar URL must be a valid HTTPS URL.')
      .refine((url) => url.startsWith('https://'), 'Avatar URL must use HTTPS.')
      .optional()
      .nullable(),
    bio: z.string().trim().max(300, 'Bio cannot exceed 300 characters.').optional(),
    designation: z.string().trim().max(100).optional(),
    office_hours: z.string().trim().max(120).optional(),
    graduation_year: z.string().trim().max(30).optional(),
    current_company_role: z.string().trim().max(140).optional(),
    is_open_to_mentorship: z.boolean().optional(),
  })
  .passthrough()
  .superRefine((obj, ctx) => {
    for (const key of Object.keys(obj)) {
      if (PROTECTED_PROFILE_KEYS.has(key)) {
        ctx.addIssue({
          code: z.ZodIssueCode.custom,
          path: [key],
          message: `Protected field '${key}' cannot be modified by clients.`,
        });
      }
    }
  });

export type SetupProfileInput = z.infer<typeof setupProfileSchema>;

export async function setupAuthenticatedUserProfile(
  cognitoSub: string,
  input: SetupProfileInput,
): Promise<SanitizedUserDto> {
  const existingUser = await prisma.user.findUnique({
    where: { cognitoSub },
  });

  if (!existingUser) {
    throw ApiError.notFound(
      'Authenticated user record not found. Verify account via /api/auth/verify-user first.',
      'USER_NOT_INITIALIZED',
    );
  }

  if (existingUser.role === 'STUDENT' && !input.enrollment_no) {
    throw ApiError.badRequest(
      'Enrollment number is required for Student profile setup.',
      'ENROLLMENT_NUMBER_REQUIRED',
      [{ field: 'enrollment_no', message: 'Enrollment number is required for Students.' }],
    );
  }

  if (existingUser.role === 'STUDENT' && !input.semester) {
    throw ApiError.badRequest(
      'Semester is required for Student profile setup.',
      'SEMESTER_REQUIRED',
      [{ field: 'semester', message: 'Semester is required for Students.' }],
    );
  }

  if (input.enrollment_no) {
    const conflictingOwner = await prisma.user.findUnique({
      where: { enrollmentNo: input.enrollment_no },
      select: { id: true },
    });
    if (conflictingOwner && conflictingOwner.id !== existingUser.id) {
      throw ApiError.conflict(
        'This enrollment / ID number is already linked to another account.',
        'ENROLLMENT_NO_TAKEN',
      );
    }
  }

  const updated = await prisma.user.update({
    where: { id: existingUser.id },
    data: {
      fullName: input.full_name,
      branch: input.branch,
      semester: input.semester ?? existingUser.semester,
      enrollmentNo: input.enrollment_no ?? existingUser.enrollmentNo,
      avatarUrl: input.avatar_url === undefined ? existingUser.avatarUrl : input.avatar_url,
      bio: input.bio ?? existingUser.bio,
      designation: input.designation ?? existingUser.designation,
      officeHours: input.office_hours ?? existingUser.officeHours,
      graduationYear: input.graduation_year ?? existingUser.graduationYear,
      currentCompanyRole: input.current_company_role ?? existingUser.currentCompanyRole,
      isOpenToMentorship:
        existingUser.role === 'ALUMNI'
          ? (input.is_open_to_mentorship ?? existingUser.isOpenToMentorship)
          : false,
      profileCompleted: true,
      isOnline: true,
      lastSeen: new Date(),
    },
  });

  return toSanitizedUserDto(updated);
}

export async function getAuthenticatedUserProfile(cognitoSub: string): Promise<SanitizedUserDto> {
  const user = await prisma.user.findUnique({
    where: { cognitoSub },
  });

  if (!user) {
    throw ApiError.notFound(
      'Authenticated user profile not found. Call /api/auth/verify-user first.',
      'USER_NOT_FOUND',
    );
  }

  return toSanitizedUserDto(user);
}
