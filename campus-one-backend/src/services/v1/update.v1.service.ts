import type { CampusUpdate, Prisma, UpdateCategory, User } from '@prisma/client';
import { z } from 'zod';
import { prisma } from '../../config/database.js';
import { ApiError } from '../../utils/ApiError.js';
import { formatTimestampLabel } from '../../utils/timestamps.js';

export interface AndroidCampusUpdateDto {
  id: string;
  title: string;
  body: string;
  authorName: string;
  authorRole: string;
  departmentOrScope: string;
  category: string;
  timestampLabel: string;
  isOfficial: boolean;
  attachmentTitle: string | null;
  ackCount: number;
}

export const createUpdateV1Schema = z.object({
  title: z.string().trim().min(3, 'Title must be at least 3 characters.').max(150),
  body: z.string().trim().min(3, 'Update body must be at least 3 characters.').max(3000),
  category: z.enum(['BRANCH', 'FACULTY', 'CENTRAL']).default('BRANCH'),
  departmentOrScope: z.string().trim().max(120).optional(),
  isOfficial: z.boolean().optional().default(false),
  attachmentTitle: z.string().trim().max(150).nullable().optional(),
  expiresInHours: z.number().int().min(1).max(24 * 90).optional(),
});

export type CreateUpdateV1Input = z.infer<typeof createUpdateV1Schema>;

export function toAndroidCampusUpdateDto(update: CampusUpdate): AndroidCampusUpdateDto {
  return {
    id: update.id,
    title: update.title || 'Campus Update',
    body: update.content,
    authorName: update.authorName,
    authorRole: update.authorRole,
    departmentOrScope: update.departmentOrScope,
    category: update.category === 'ALL' ? 'CENTRAL' : update.category,
    timestampLabel: formatTimestampLabel(update.createdAt),
    isOfficial: update.isOfficial,
    attachmentTitle: update.attachmentTitle ?? null,
    ackCount: update.ackCount,
  };
}

export async function getUpdatesV1(
  currentUser: User,
  rawCategory?: string,
): Promise<AndroidCampusUpdateDto[]> {
  const normalized = (rawCategory ?? 'ALL').trim().toUpperCase();
  const categoryFilter: UpdateCategory | null =
    normalized === 'BRANCH' || normalized === 'FACULTY' || normalized === 'CENTRAL'
      ? normalized
      : null;

  const now = new Date();
  const userBranch = currentUser.branch?.trim();

  const visibilityOr: Prisma.CampusUpdateWhereInput[] = [
    { visibility: 'CENTRAL' },
    { visibility: 'FACULTY' },
    { userId: currentUser.id },
  ];

  if (currentUser.role === 'ADMIN') {
    visibilityOr.push({ visibility: 'BRANCH' });
  } else if (userBranch) {
    visibilityOr.push({
      visibility: 'BRANCH',
      OR: [
        { departmentOrScope: { equals: userBranch, mode: 'insensitive' } },
        { departmentOrScope: { equals: 'MITS Gwalior', mode: 'insensitive' } },
        { departmentOrScope: { equals: 'All Branches', mode: 'insensitive' } },
      ],
    });
  } else {
    visibilityOr.push({ visibility: 'BRANCH' });
  }

  const updates = await prisma.campusUpdate.findMany({
    where: {
      AND: [
        { OR: [{ expiresAt: null }, { expiresAt: { gt: now } }] },
        { OR: visibilityOr },
        ...(categoryFilter ? [{ category: categoryFilter }] : []),
      ],
    },
    orderBy: [{ isOfficial: 'desc' }, { createdAt: 'desc' }],
    take: 100,
  });

  return updates.map(toAndroidCampusUpdateDto);
}

export async function createUpdateV1(
  currentUser: User,
  input: CreateUpdateV1Input,
): Promise<AndroidCampusUpdateDto> {
  const isStaff = currentUser.role === 'ADMIN' || currentUser.role === 'FACULTY';

  // Prevent Students/Alumni from publishing official notices or impersonating faculty/central alerts
  if (!isStaff && (input.isOfficial || input.category === 'FACULTY' || input.category === 'CENTRAL')) {
    throw ApiError.forbidden(
      'Only authorized Faculty or Administrator accounts can publish official or central announcements.',
      'OFFICIAL_ANNOUNCEMENT_FORBIDDEN',
    );
  }

  const visibility =
    input.category === 'CENTRAL'
      ? 'CENTRAL'
      : input.category === 'FACULTY'
        ? 'FACULTY'
        : isStaff
          ? 'BRANCH'
          : 'PERSONAL';

  const expiresAt = input.expiresInHours
    ? new Date(Date.now() + input.expiresInHours * 3_600_000)
    : visibility === 'PERSONAL'
      ? new Date(Date.now() + 24 * 3_600_000)
      : null;

  const created = await prisma.campusUpdate.create({
    data: {
      userId: currentUser.id,
      title: input.title,
      content: input.body,
      authorName: currentUser.fullName?.trim() || currentUser.email,
      authorRole: currentUser.role,
      departmentOrScope:
        input.departmentOrScope?.trim() || currentUser.branch?.trim() || 'MITS Gwalior',
      category: input.category,
      visibility,
      isOfficial: isStaff ? input.isOfficial : false,
      attachmentTitle: input.attachmentTitle ?? null,
      expiresAt,
    },
  });

  return toAndroidCampusUpdateDto(created);
}
