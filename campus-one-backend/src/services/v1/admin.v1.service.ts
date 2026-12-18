import type { AccountStatus, Prisma, User, UserRole } from '@prisma/client';
import { z } from 'zod';
import { prisma } from '../../config/database.js';
import { emitToAllAuthenticated } from '../../socket/realtimeBus.js';
import { ApiError } from '../../utils/ApiError.js';
import { type AndroidUserProfileDto, toAndroidUserProfileDto } from '../../utils/androidMappers.js';
import { isValidEmailFormat, normalizeEmail } from '../../utils/emailValidation.js';
import { type AndroidCampusUpdateDto, toAndroidCampusUpdateDto } from './update.v1.service.js';

export const adminBroadcastV1Schema = z.object({
  title: z.string().trim().min(3, 'Title must be at least 3 characters.').max(160),
  body: z.string().trim().min(3, 'Broadcast message must be at least 3 characters.').max(4000),
  category: z.enum(['ALL', 'BRANCH', 'FACULTY', 'CENTRAL']).default('CENTRAL'),
  priority: z.enum(['NORMAL', 'HIGH', 'CRITICAL']).default('HIGH'),
});

export const updateUserVerificationSchema = z.object({
  isVerified: z.boolean().optional(),
  accountStatus: z.enum(['ACTIVE', 'PENDING', 'SUSPENDED']).optional(),
  // Allow assigning FACULTY or ALUMNI via review, never self-privilege escalation or ADMIN via this endpoint
  assignedRole: z.enum(['STUDENT', 'FACULTY', 'ALUMNI']).optional(),
  notes: z.string().trim().max(300).optional(),
});

export const addAllowlistEntrySchema = z.object({
  type: z.enum(['ADMIN', 'TRUSTED_ROLE']).default('ADMIN'),
  email: z.string().trim().email('Valid email address is required.').max(254),
  assignedRole: z.enum(['STUDENT', 'FACULTY', 'ALUMNI', 'ADMIN']).optional(),
  department: z.string().trim().max(100).optional(),
  notes: z.string().trim().max(300).optional(),
});

export const targetIdParamSchema = z.object({
  id: z.string().uuid('Invalid UUID parameter.'),
});

async function recordAuditLog(
  tx: Prisma.TransactionClient,
  params: {
    actorUserId: string;
    action: string;
    targetType: string;
    targetId?: string;
    metadata?: Prisma.InputJsonValue;
    ipAddress?: string;
  },
) {
  await tx.adminAuditLog.create({
    data: {
      actorUserId: params.actorUserId,
      action: params.action,
      targetType: params.targetType,
      targetId: params.targetId ?? null,
      metadata: params.metadata,
      ipAddress: params.ipAddress ?? null,
    },
  });
}

export async function publishAdminBroadcastV1(
  adminUser: User,
  input: z.infer<typeof adminBroadcastV1Schema>,
  ipAddress?: string,
): Promise<AndroidCampusUpdateDto> {
  const category = input.category === 'ALL' ? 'CENTRAL' : input.category;
  const visibility =
    category === 'FACULTY' ? 'FACULTY' : category === 'BRANCH' ? 'BRANCH' : 'CENTRAL';

  const createdUpdate = await prisma.$transaction(async (tx) => {
    const update = await tx.campusUpdate.create({
      data: {
        userId: adminUser.id,
        title: input.title,
        content: input.body,
        authorName: adminUser.fullName?.trim() || 'MITS Central Administration',
        authorRole: 'ADMIN',
        departmentOrScope: 'Central Broadcast • Official',
        category,
        visibility,
        isOfficial: true,
        ackCount: 1,
      },
    });

    const activeUsers = await tx.user.findMany({
      where: { accountStatus: 'ACTIVE' },
      select: { id: true },
    });

    if (activeUsers.length > 0) {
      await tx.notification.createMany({
        data: activeUsers.map((u) => ({
          userId: u.id,
          title: input.title,
          body: input.body.slice(0, 300),
          notificationType: 'COLLEGE_ALERT',
          category: 'ALERTS',
          priority: input.priority,
          referenceId: update.id,
        })),
      });
    }

    await recordAuditLog(tx, {
      actorUserId: adminUser.id,
      action: 'PUBLISH_ANNOUNCEMENT',
      targetType: 'ANNOUNCEMENT',
      targetId: update.id,
      metadata: { category, priority: input.priority, recipientCount: activeUsers.length },
      ipAddress,
    });

    return update;
  });

  emitToAllAuthenticated('alert:official', {
    title: createdUpdate.title,
    message: createdUpdate.content,
    category: createdUpdate.category,
    priority: input.priority,
  });

  return toAndroidCampusUpdateDto(createdUpdate);
}

export async function listUsersForAdminV1(filters: {
  role?: string;
  status?: string;
  limit?: number;
}): Promise<Array<AndroidUserProfileDto & { accountStatus: AccountStatus; createdAt: string }>> {
  const roleFilter =
    filters.role && ['STUDENT', 'FACULTY', 'ALUMNI', 'ADMIN'].includes(filters.role.toUpperCase())
      ? (filters.role.toUpperCase() as UserRole)
      : undefined;
  const statusFilter =
    filters.status && ['ACTIVE', 'PENDING', 'SUSPENDED'].includes(filters.status.toUpperCase())
      ? (filters.status.toUpperCase() as AccountStatus)
      : undefined;

  const limit = Math.min(Math.max(1, filters.limit ?? 50), 200);

  const users = await prisma.user.findMany({
    where: {
      ...(roleFilter ? { role: roleFilter } : {}),
      ...(statusFilter ? { accountStatus: statusFilter } : {}),
    },
    orderBy: { createdAt: 'desc' },
    take: limit,
  });

  return users.map((u) => ({
    ...toAndroidUserProfileDto(u),
    accountStatus: u.accountStatus,
    createdAt: u.createdAt.toISOString(),
  }));
}

export async function updateUserVerificationForAdminV1(
  adminUser: User,
  targetUserId: string,
  input: z.infer<typeof updateUserVerificationSchema>,
  ipAddress?: string,
) {
  if (targetUserId === adminUser.id) {
    throw ApiError.forbidden(
      'Administrators cannot modify their own verification status or privileges.',
      'SELF_MODIFICATION_FORBIDDEN',
    );
  }

  const targetUser = await prisma.user.findUnique({ where: { id: targetUserId } });
  if (!targetUser) {
    throw ApiError.notFound('Target user not found.', 'USER_NOT_FOUND');
  }

  if (targetUser.role === 'ADMIN' && input.assignedRole) {
    throw ApiError.forbidden(
      'Cannot reassign an administrator role via user verification endpoint.',
      'ADMIN_ROLE_PROTECTED',
    );
  }

  const updated = await prisma.$transaction(async (tx) => {
    const user = await tx.user.update({
      where: { id: targetUserId },
      data: {
        ...(input.isVerified !== undefined ? { isVerified: input.isVerified } : {}),
        ...(input.accountStatus !== undefined ? { accountStatus: input.accountStatus } : {}),
        ...(input.assignedRole !== undefined ? { role: input.assignedRole } : {}),
      },
    });

    if (input.assignedRole) {
      await tx.trustedRoleRecord.upsert({
        where: { email: user.email },
        create: {
          email: user.email,
          assignedRole: input.assignedRole,
          department: user.branch,
          notes: input.notes ?? 'Reviewed by Campus One Admin',
          isActive: true,
        },
        update: {
          assignedRole: input.assignedRole,
          isActive: true,
          notes: input.notes ?? 'Updated by Campus One Admin',
        },
      });
    }

    await recordAuditLog(tx, {
      actorUserId: adminUser.id,
      action: 'UPDATE_USER_VERIFICATION',
      targetType: 'USER',
      targetId: targetUserId,
      metadata: {
        isVerified: user.isVerified,
        accountStatus: user.accountStatus,
        role: user.role,
      },
      ipAddress,
    });

    return user;
  });

  return {
    ...toAndroidUserProfileDto(updated),
    accountStatus: updated.accountStatus,
  };
}

export async function listAllowlistEntriesForAdminV1() {
  const [adminEntries, trustedRecords] = await Promise.all([
    prisma.adminAllowlist.findMany({ orderBy: { createdAt: 'desc' } }),
    prisma.trustedRoleRecord.findMany({ orderBy: { createdAt: 'desc' } }),
  ]);

  return {
    adminAllowlist: adminEntries.map((entry) => ({
      id: entry.id,
      email: entry.email,
      notes: entry.notes ?? '',
      isActive: entry.isActive,
      createdAt: entry.createdAt.toISOString(),
    })),
    trustedRoleRecords: trustedRecords.map((rec) => ({
      id: rec.id,
      email: rec.email,
      assignedRole: rec.assignedRole,
      department: rec.department ?? '',
      notes: rec.notes ?? '',
      isActive: rec.isActive,
      createdAt: rec.createdAt.toISOString(),
    })),
  };
}

export async function addAllowlistEntryForAdminV1(
  adminUser: User,
  input: z.infer<typeof addAllowlistEntrySchema>,
  ipAddress?: string,
) {
  const normalizedEmail = normalizeEmail(input.email);
  if (!isValidEmailFormat(normalizedEmail)) {
    throw ApiError.badRequest('Invalid email format.', 'INVALID_EMAIL_FORMAT');
  }

  return prisma.$transaction(async (tx) => {
    if (input.type === 'ADMIN') {
      const entry = await tx.adminAllowlist.upsert({
        where: { email: normalizedEmail },
        create: {
          email: normalizedEmail,
          notes: input.notes ?? null,
          addedByUserId: adminUser.id,
          isActive: true,
        },
        update: {
          notes: input.notes ?? undefined,
          isActive: true,
        },
      });

      await recordAuditLog(tx, {
        actorUserId: adminUser.id,
        action: 'ADD_ADMIN_ALLOWLIST',
        targetType: 'ADMIN_ALLOWLIST',
        targetId: entry.id,
        metadata: { email: normalizedEmail },
        ipAddress,
      });

      return {
        type: 'ADMIN',
        id: entry.id,
        email: entry.email,
        isActive: entry.isActive,
        createdAt: entry.createdAt.toISOString(),
      };
    }

    const assignedRole = input.assignedRole ?? 'FACULTY';
    const record = await tx.trustedRoleRecord.upsert({
      where: { email: normalizedEmail },
      create: {
        email: normalizedEmail,
        assignedRole,
        department: input.department ?? null,
        notes: input.notes ?? null,
        isActive: true,
      },
      update: {
        assignedRole,
        department: input.department ?? undefined,
        notes: input.notes ?? undefined,
        isActive: true,
      },
    });

    await recordAuditLog(tx, {
      actorUserId: adminUser.id,
      action: 'ADD_TRUSTED_ROLE_RECORD',
      targetType: 'TRUSTED_ROLE_RECORD',
      targetId: record.id,
      metadata: { email: normalizedEmail, assignedRole },
      ipAddress,
    });

    return {
      type: 'TRUSTED_ROLE',
      id: record.id,
      email: record.email,
      assignedRole: record.assignedRole,
      isActive: record.isActive,
      createdAt: record.createdAt.toISOString(),
    };
  });
}

export async function removeAllowlistEntryForAdminV1(
  adminUser: User,
  entryId: string,
  ipAddress?: string,
): Promise<{ removedId: string; type: 'ADMIN' | 'TRUSTED_ROLE' }> {
  return prisma.$transaction(async (tx) => {
    const adminEntry = await tx.adminAllowlist.findUnique({ where: { id: entryId } });
    if (adminEntry) {
      if (adminEntry.email === adminUser.email) {
        throw ApiError.forbidden(
          'Administrators cannot remove themselves from the admin allowlist.',
          'SELF_ALLOWLIST_REMOVAL_FORBIDDEN',
        );
      }

      await tx.adminAllowlist.update({
        where: { id: entryId },
        data: { isActive: false },
      });

      await recordAuditLog(tx, {
        actorUserId: adminUser.id,
        action: 'REMOVE_ADMIN_ALLOWLIST',
        targetType: 'ADMIN_ALLOWLIST',
        targetId: entryId,
        metadata: { email: adminEntry.email },
        ipAddress,
      });

      return { removedId: entryId, type: 'ADMIN' };
    }

    const trustedRecord = await tx.trustedRoleRecord.findUnique({ where: { id: entryId } });
    if (trustedRecord) {
      if (trustedRecord.email === adminUser.email) {
        throw ApiError.forbidden(
          'Administrators cannot remove their own institutional role record.',
          'SELF_ALLOWLIST_REMOVAL_FORBIDDEN',
        );
      }

      await tx.trustedRoleRecord.update({
        where: { id: entryId },
        data: { isActive: false },
      });

      await recordAuditLog(tx, {
        actorUserId: adminUser.id,
        action: 'REMOVE_TRUSTED_ROLE_RECORD',
        targetType: 'TRUSTED_ROLE_RECORD',
        targetId: entryId,
        metadata: { email: trustedRecord.email },
        ipAddress,
      });

      return { removedId: entryId, type: 'TRUSTED_ROLE' };
    }

    throw ApiError.notFound('Allowlist entry not found.', 'ALLOWLIST_ENTRY_NOT_FOUND');
  });
}

export async function getAdminAuditLogsV1(limit = 50) {
  const logs = await prisma.adminAuditLog.findMany({
    include: {
      actor: {
        select: { id: true, email: true, fullName: true },
      },
    },
    orderBy: { createdAt: 'desc' },
    take: Math.min(Math.max(1, limit), 200),
  });

  return logs.map((log) => ({
    id: log.id,
    action: log.action,
    targetType: log.targetType,
    targetId: log.targetId,
    metadata: log.metadata,
    actorUserId: log.actorUserId,
    actorEmail: log.actor.email,
    actorName: log.actor.fullName ?? log.actor.email,
    createdAt: log.createdAt.toISOString(),
  }));
}
