import type { Community, User } from '@prisma/client';
import { z } from 'zod';
import { prisma } from '../../config/database.js';
import { ApiError } from '../../utils/ApiError.js';

export interface AndroidCommunityGroupDto {
  id: string;
  name: string;
  description: string;
  categoryTag: string;
  visibility: string;
  memberCount: number;
  isJoined: boolean;
  isPendingRequest: boolean;
  canManage: boolean;
  unreadPosts: number;
  leadName: string;
}

export const communityIdParamSchema = z.object({
  communityId: z.string().uuid('Invalid communityId UUID format.'),
});

export const createCommunityV1Schema = z.object({
  name: z.string().trim().min(3, 'Community name must be at least 3 characters.').max(100),
  description: z.string().trim().min(5, 'Description must be at least 5 characters.').max(500),
  categoryTag: z.enum(['Department', 'Batch', 'Club', 'Alumni', 'Campus']).default('Club'),
  department: z.string().trim().max(100).optional(),
  batch: z.string().trim().max(40).optional(),
  visibility: z.enum(['PUBLIC', 'PRIVATE']).default('PUBLIC'),
});

function toAndroidCommunityDto(
  community: Community,
  memberCount: number,
  currentUser: User,
  membership: { status: 'JOINED' | 'PENDING'; canManage: boolean } | null,
): AndroidCommunityGroupDto {
  return {
    id: community.id,
    name: community.name,
    description: community.description,
    categoryTag: community.categoryTag,
    visibility: community.visibility,
    memberCount,
    isJoined: membership?.status === 'JOINED',
    isPendingRequest: membership?.status === 'PENDING',
    canManage:
      currentUser.role === 'ADMIN' ||
      community.leadUserId === currentUser.id ||
      Boolean(membership?.canManage),
    unreadPosts: community.unreadPosts,
    leadName: community.leadName,
  };
}

export async function getCommunitiesV1(currentUser: User): Promise<AndroidCommunityGroupDto[]> {
  const communities = await prisma.community.findMany({
    include: {
      members: {
        where: {
          OR: [{ status: 'JOINED' }, { userId: currentUser.id }],
        },
        select: {
          userId: true,
          status: true,
          canManage: true,
        },
      },
    },
    orderBy: [{ createdAt: 'desc' }],
  });

  return communities.map((community) => {
    const joinedCount = community.members.filter((m) => m.status === 'JOINED').length;
    const userMembership = community.members.find((m) => m.userId === currentUser.id) ?? null;

    return toAndroidCommunityDto(
      community,
      joinedCount,
      currentUser,
      userMembership
        ? { status: userMembership.status, canManage: userMembership.canManage }
        : null,
    );
  });
}

export async function joinCommunityV1(
  currentUser: User,
  communityId: string,
): Promise<AndroidCommunityGroupDto> {
  return prisma.$transaction(async (tx) => {
    const community = await tx.community.findUnique({
      where: { id: communityId },
    });

    if (!community) {
      throw ApiError.notFound('Community not found.', 'COMMUNITY_NOT_FOUND');
    }

    // Eligibility checks for department-scoped or batch-scoped communities
    if (
      community.department &&
      currentUser.role !== 'ADMIN' &&
      currentUser.role !== 'FACULTY' &&
      currentUser.branch &&
      currentUser.branch.trim().toLowerCase() !== community.department.trim().toLowerCase()
    ) {
      throw ApiError.forbidden(
        `This community is restricted to the ${community.department} department.`,
        'COMMUNITY_ELIGIBILITY_DENIED',
      );
    }

    if (
      community.batch &&
      currentUser.role === 'STUDENT' &&
      currentUser.batch &&
      currentUser.batch.trim().toLowerCase() !== community.batch.trim().toLowerCase()
    ) {
      throw ApiError.forbidden(
        `This community is restricted to batch ${community.batch}.`,
        'COMMUNITY_BATCH_ELIGIBILITY_DENIED',
      );
    }

    const existingMembership = await tx.communityMember.findUnique({
      where: {
        communityId_userId: {
          communityId,
          userId: currentUser.id,
        },
      },
    });

    if (existingMembership) {
      if (existingMembership.status === 'JOINED') {
        throw ApiError.conflict(
          'You are already a member of this community.',
          'ALREADY_COMMUNITY_MEMBER',
        );
      }
      throw ApiError.conflict(
        'Your join request for this private community is already pending.',
        'JOIN_REQUEST_ALREADY_PENDING',
      );
    }

    const targetStatus = community.visibility === 'PUBLIC' ? 'JOINED' : 'PENDING';
    const createdMember = await tx.communityMember.create({
      data: {
        communityId,
        userId: currentUser.id,
        status: targetStatus,
        canManage: false,
      },
    });

    if (targetStatus === 'PENDING' && community.leadUserId !== currentUser.id) {
      const requesterName = currentUser.fullName?.trim() || currentUser.email;
      await tx.notification.create({
        data: {
          userId: community.leadUserId,
          title: `Join request for ${community.name}`,
          body: `${requesterName} requested to join ${community.name}.`,
          notificationType: 'GROUP_INVITATION',
          category: 'INVITES',
          priority: 'NORMAL',
          actionCommunityId: community.id,
        },
      });
    }

    const memberCount = await tx.communityMember.count({
      where: { communityId, status: 'JOINED' },
    });

    return toAndroidCommunityDto(community, memberCount, currentUser, {
      status: createdMember.status,
      canManage: createdMember.canManage,
    });
  });
}

export async function createCommunityV1(
  currentUser: User,
  input: z.infer<typeof createCommunityV1Schema>,
): Promise<AndroidCommunityGroupDto> {
  const existing = await prisma.community.findUnique({
    where: { name: input.name },
    select: { id: true },
  });
  if (existing) {
    throw ApiError.conflict('A community with this name already exists.', 'COMMUNITY_NAME_TAKEN');
  }

  const created = await prisma.$transaction(async (tx) => {
    const community = await tx.community.create({
      data: {
        name: input.name,
        description: input.description,
        categoryTag: input.categoryTag,
        department: input.department ?? null,
        batch: input.batch ?? null,
        visibility: input.visibility,
        leadUserId: currentUser.id,
        leadName: currentUser.fullName?.trim() || currentUser.email,
      },
    });

    await tx.communityMember.create({
      data: {
        communityId: community.id,
        userId: currentUser.id,
        status: 'JOINED',
        canManage: true,
      },
    });

    return community;
  });

  return toAndroidCommunityDto(created, 1, currentUser, {
    status: 'JOINED',
    canManage: true,
  });
}
