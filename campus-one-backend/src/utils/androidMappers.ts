import type { User } from '@prisma/client';

/**
 * Exact camelCase DTO matching Android `UserProfileDto` in CampusOneApiService.kt.
 * All string properties are guaranteed non-null (defaulting to "").
 */
export interface AndroidUserProfileDto {
  id: string;
  email: string;
  fullName: string;
  role: string;
  department: string;
  academicLabel: string;
  institutionalId: string;
  bio: string;
  isVerified: boolean;
  isOnline: boolean;
  semester: string;
  batch: string;
  designation: string;
  officeHours: string;
  graduationYear: string;
  currentCompanyRole: string;
  isOpenToMentorship: boolean;
}

export function toAndroidUserProfileDto(user: User): AndroidUserProfileDto {
  const department = user.branch ?? '';
  const defaultAcademicLabel =
    user.academicLabel ??
    (user.role === 'STUDENT'
      ? [user.semester, user.batch].filter(Boolean).join(' • ')
      : user.role === 'FACULTY'
        ? user.designation ?? ''
        : user.role === 'ALUMNI'
          ? user.graduationYear ?? ''
          : 'MITS Administration');

  return {
    id: user.id,
    email: user.email,
    fullName: user.fullName ?? '',
    role: user.role,
    department,
    academicLabel: defaultAcademicLabel,
    institutionalId: user.enrollmentNo ?? '',
    bio: user.bio ?? '',
    isVerified: user.isVerified,
    isOnline: user.isOnline,
    semester: user.semester ?? '',
    batch: user.batch ?? '',
    designation: user.designation ?? '',
    officeHours: user.officeHours ?? '',
    graduationYear: user.graduationYear ?? '',
    currentCompanyRole: user.currentCompanyRole ?? '',
    isOpenToMentorship: user.isOpenToMentorship,
  };
}
