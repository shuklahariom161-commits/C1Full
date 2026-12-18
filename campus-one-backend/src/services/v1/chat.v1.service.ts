import type { MediaType, Message, Prisma, User } from '@prisma/client';
import { z } from 'zod';
import { prisma } from '../../config/database.js';
import { emitToRoom } from '../../socket/realtimeBus.js';
import { ApiError } from '../../utils/ApiError.js';
import { formatTimestampLabel } from '../../utils/timestamps.js';

export interface AndroidChatThreadDto {
  id: string;
  participantId: string;
  participantName: string;
  participantRole: string;
  participantDepartment: string;
  lastMessage: string;
  timestampLabel: string;
  unreadCount: number;
  isPinned: boolean;
  isArchived: boolean;
  isOnline: boolean;
}

export interface AndroidChatMessageDto {
  id: string;
  chatId: string;
  senderId: string;
  senderName: string;
  body: string;
  timestampLabel: string;
  isFromMe: boolean;
  status: string;
  attachmentLabel: string | null;
  attachmentType: string | null;
  voiceDurationSec: number | null;
}

export const chatIdParamSchema = z.object({
  chatId: z.string().uuid('Invalid chatId UUID format.'),
});

export const messageIdParamSchema = z.object({
  chatId: z.string().uuid('Invalid chatId UUID format.'),
  messageId: z.string().uuid('Invalid messageId UUID format.'),
});

export const createChatV1Schema = z.object({
  chatType: z.enum(['ONE_TO_ONE', 'GROUP']).default('ONE_TO_ONE'),
  participantId: z.string().uuid().optional(),
  participantIds: z.array(z.string().uuid()).max(100).optional(),
  name: z.string().trim().min(2).max(120).optional(),
  department: z.string().trim().max(100).optional(),
});

export const sendMessageV1Schema = z.object({
  body: z.string().trim().max(4000, 'Message cannot exceed 4000 characters.').default(''),
  s3AttachmentKey: z.string().trim().max(400).nullable().optional(),
  attachmentLabel: z.string().trim().max(180).nullable().optional(),
  attachmentType: z.enum(['IMAGE', 'PDF', 'VOICE_NOTE']).nullable().optional(),
  voiceDurationSec: z.number().int().min(1).max(3600).nullable().optional(),
  clientMessageId: z.string().trim().min(1).max(120).optional(),
});

export type SendMessageV1Input = z.infer<typeof sendMessageV1Schema>;

function mapAttachmentTypeToMediaType(
  attachmentType: 'IMAGE' | 'PDF' | 'VOICE_NOTE' | null | undefined,
): MediaType | null {
  if (!attachmentType) return null;
  if (attachmentType === 'IMAGE') return 'IMAGE';
  if (attachmentType === 'PDF') return 'PDF';
  return 'VOICE_NOTE';
}

function mapMediaTypeToAttachmentType(mediaType: MediaType | null): string | null {
  if (!mediaType) return null;
  if (mediaType === 'IMAGE' || mediaType === 'VIDEO') return 'IMAGE';
  if (mediaType === 'PDF' || mediaType === 'DOCUMENT') return 'PDF';
  if (mediaType === 'VOICE_NOTE' || mediaType === 'AUDIO') return 'VOICE_NOTE';
  return null;
}

export function toAndroidChatMessageDto(
  message: Message & { sender: Pick<User, 'id' | 'fullName' | 'email'> },
  viewerUserId: string,
): AndroidChatMessageDto {
  return {
    id: message.id,
    chatId: message.chatId,
    senderId: message.senderId,
    senderName: message.sender.fullName?.trim() || message.sender.email,
    body: message.content ?? '',
    timestampLabel: formatTimestampLabel(message.createdAt),
    isFromMe: message.senderId === viewerUserId,
    status: message.status,
    attachmentLabel: message.attachmentLabel ?? null,
    attachmentType: mapMediaTypeToAttachmentType(message.mediaType),
    voiceDurationSec: message.voiceDurationSec ?? null,
  };
}

export async function assertChatMembership(chatId: string, userId: string) {
  const chat = await prisma.chat.findUnique({
    where: { id: chatId },
    select: { id: true, chatType: true, name: true },
  });

  if (!chat) {
    throw ApiError.notFound('Chat conversation not found.', 'CHAT_NOT_FOUND');
  }

  const membership = await prisma.chatMember.findUnique({
    where: { chatId_userId: { chatId, userId } },
  });

  if (!membership) {
    throw ApiError.forbidden(
      'You are not a member of this conversation.',
      'NOT_CHAT_MEMBER',
    );
  }

  return { chat, membership };
}

export async function getChatsForUserV1(
  userId: string,
  rawFilter?: string,
): Promise<AndroidChatThreadDto[]> {
  const normalizedFilter = (rawFilter ?? 'ALL').trim().toUpperCase();
  const filter: 'ALL' | 'UNREAD' | 'ARCHIVED' =
    normalizedFilter === 'UNREAD' || normalizedFilter === 'ARCHIVED' ? normalizedFilter : 'ALL';

  const memberships = await prisma.chatMember.findMany({
    where: { userId },
    include: {
      chat: {
        include: {
          members: {
            include: {
              user: {
                select: {
                  id: true,
                  fullName: true,
                  email: true,
                  role: true,
                  branch: true,
                  isOnline: true,
                },
              },
            },
          },
          messages: {
            orderBy: { createdAt: 'desc' },
            take: 1,
          },
        },
      },
    },
    orderBy: [{ isPinned: 'desc' }, { chat: { lastMessageAt: 'desc' } }, { joinedAt: 'desc' }],
  });

  if (memberships.length === 0) {
    return [];
  }

  const chatIds = memberships.map((m) => m.chatId);
  const unreadRows = await prisma.message.groupBy({
    by: ['chatId'],
    where: {
      chatId: { in: chatIds },
      senderId: { not: userId },
      reads: { none: { userId } },
    },
    _count: { _all: true },
  });

  const unreadByChatId = new Map<string, number>();
  for (const row of unreadRows) {
    unreadByChatId.set(row.chatId, row._count._all);
  }

  const threads: AndroidChatThreadDto[] = [];

  for (const member of memberships) {
    const unreadCount = unreadByChatId.get(member.chatId) ?? 0;

    if (filter === 'ARCHIVED' && !member.isArchived) continue;
    if (filter === 'ALL' && member.isArchived) continue;
    if (filter === 'UNREAD' && (member.isArchived || unreadCount === 0)) continue;

    const { chat } = member;
    const latestMessage = chat.messages[0] ?? null;
    const otherMembers = chat.members.filter((m) => m.userId !== userId);
    const primaryPeer = otherMembers[0]?.user ?? member.userId;

    const isDirect = chat.chatType === 'ONE_TO_ONE';
    const peerUser = otherMembers[0]?.user;

    const participantId = isDirect && peerUser ? peerUser.id : chat.id;
    const participantName =
      isDirect && peerUser
        ? peerUser.fullName?.trim() || peerUser.email
        : chat.name?.trim() || 'MITS Group Chat';
    const participantRole = isDirect && peerUser ? peerUser.role : 'STUDENT';
    const participantDepartment =
      isDirect && peerUser
        ? peerUser.branch?.trim() || 'MITS Gwalior'
        : chat.department?.trim() || `${chat.members.length} members`;
    const isOnline = isDirect && peerUser ? peerUser.isOnline : otherMembers.some((m) => m.user.isOnline);

    const lastMessagePreview =
      latestMessage?.content?.trim() ||
      latestMessage?.attachmentLabel?.trim() ||
      (latestMessage?.mediaType === 'VOICE_NOTE'
        ? `Voice note (${latestMessage.voiceDurationSec ?? 0}s)`
        : 'Start the conversation');

    const timestampRef = latestMessage?.createdAt ?? chat.lastMessageAt ?? chat.createdAt;

    threads.push({
      id: chat.id,
      participantId,
      participantName,
      participantRole,
      participantDepartment,
      lastMessage: lastMessagePreview,
      timestampLabel: formatTimestampLabel(timestampRef),
      unreadCount,
      isPinned: member.isPinned,
      isArchived: member.isArchived,
      isOnline: Boolean(isOnline),
    });

    void primaryPeer;
  }

  return threads;
}

export async function createOrGetChatV1(
  currentUserId: string,
  input: z.infer<typeof createChatV1Schema>,
): Promise<AndroidChatThreadDto> {
  if (input.chatType === 'ONE_TO_ONE') {
    if (!input.participantId) {
      throw ApiError.badRequest('participantId is required for 1-on-1 chats.', 'PARTICIPANT_REQUIRED');
    }
    if (input.participantId === currentUserId) {
      throw ApiError.badRequest('Cannot create a 1-on-1 chat with yourself.', 'INVALID_PARTICIPANT');
    }

    const peer = await prisma.user.findUnique({
      where: { id: input.participantId },
      select: { id: true, fullName: true, email: true, role: true, branch: true, isOnline: true, accountStatus: true },
    });
    if (!peer || peer.accountStatus === 'SUSPENDED') {
      throw ApiError.notFound('Target participant account not found.', 'USER_NOT_FOUND');
    }

    const existingDirectChat = await prisma.chat.findFirst({
      where: {
        chatType: 'ONE_TO_ONE',
        AND: [
          { members: { some: { userId: currentUserId } } },
          { members: { some: { userId: peer.id } } },
        ],
      },
      include: {
        messages: { orderBy: { createdAt: 'desc' }, take: 1 },
      },
    });

    if (existingDirectChat) {
      const latest = existingDirectChat.messages[0];
      return {
        id: existingDirectChat.id,
        participantId: peer.id,
        participantName: peer.fullName?.trim() || peer.email,
        participantRole: peer.role,
        participantDepartment: peer.branch?.trim() || 'MITS Gwalior',
        lastMessage: latest?.content ?? 'Start the conversation',
        timestampLabel: formatTimestampLabel(latest?.createdAt ?? existingDirectChat.createdAt),
        unreadCount: 0,
        isPinned: false,
        isArchived: false,
        isOnline: peer.isOnline,
      };
    }

    const created = await prisma.$transaction(async (tx) => {
      return tx.chat.create({
        data: {
          chatType: 'ONE_TO_ONE',
          createdBy: currentUserId,
          members: {
            create: [
              { userId: currentUserId, isAdmin: true },
              { userId: peer.id, isAdmin: false },
            ],
          },
        },
      });
    });

    return {
      id: created.id,
      participantId: peer.id,
      participantName: peer.fullName?.trim() || peer.email,
      participantRole: peer.role,
      participantDepartment: peer.branch?.trim() || 'MITS Gwalior',
      lastMessage: 'Start the conversation',
      timestampLabel: formatTimestampLabel(created.createdAt),
      unreadCount: 0,
      isPinned: false,
      isArchived: false,
      isOnline: peer.isOnline,
    };
  }

  // GROUP chat creation
  if (!input.name) {
    throw ApiError.badRequest('Group name is required.', 'GROUP_NAME_REQUIRED');
  }
  const uniqueMemberIds = Array.from(
    new Set([currentUserId, ...(input.participantIds ?? [])]),
  );

  const validUsers = await prisma.user.findMany({
    where: { id: { in: uniqueMemberIds }, accountStatus: { not: 'SUSPENDED' } },
    select: { id: true },
  });
  const validIdSet = new Set(validUsers.map((u) => u.id));
  const memberIdsToInsert = uniqueMemberIds.filter((id) => validIdSet.has(id));

  const createdGroup = await prisma.$transaction(async (tx) => {
    return tx.chat.create({
      data: {
        chatType: 'GROUP',
        name: input.name,
        department: input.department,
        createdBy: currentUserId,
        members: {
          create: memberIdsToInsert.map((id) => ({
            userId: id,
            isAdmin: id === currentUserId,
          })),
        },
      },
    });
  });

  return {
    id: createdGroup.id,
    participantId: createdGroup.id,
    participantName: createdGroup.name ?? 'MITS Group',
    participantRole: 'STUDENT',
    participantDepartment: createdGroup.department ?? `${memberIdsToInsert.length} members`,
    lastMessage: 'Group created',
    timestampLabel: formatTimestampLabel(createdGroup.createdAt),
    unreadCount: 0,
    isPinned: false,
    isArchived: false,
    isOnline: true,
  };
}

export async function getChatMessagesV1(
  userId: string,
  chatId: string,
  pagination?: { cursor?: string; limit?: number },
): Promise<{ messages: AndroidChatMessageDto[]; nextCursor: string | null }> {
  await assertChatMembership(chatId, userId);

  const rawLimit = pagination?.limit ?? 50;
  const take = Math.min(Math.max(1, rawLimit), 100);

  let cursorCondition: Prisma.MessageWhereInput = {};
  if (pagination?.cursor) {
    const parsedCursor = z.string().uuid().safeParse(pagination.cursor);
    if (!parsedCursor.success) {
      throw ApiError.badRequest('Invalid cursor UUID.', 'INVALID_CURSOR');
    }
    const anchor = await prisma.message.findFirst({
      where: { id: parsedCursor.data, chatId },
      select: { createdAt: true },
    });
    if (anchor) {
      cursorCondition = { createdAt: { lt: anchor.createdAt } };
    }
  }

  const rows = await prisma.message.findMany({
    where: {
      chatId,
      ...cursorCondition,
    },
    include: {
      sender: { select: { id: true, fullName: true, email: true } },
    },
    orderBy: [{ createdAt: 'desc' }, { id: 'desc' }],
    take: take + 1,
  });

  const hasMore = rows.length > take;
  const slice = hasMore ? rows.slice(0, take) : rows;
  const nextCursor = hasMore ? slice[slice.length - 1]?.id ?? null : null;

  // Chronological oldest -> newest for chat screen rendering
  const ordered = [...slice].reverse();

  return {
    messages: ordered.map((msg) => toAndroidChatMessageDto(msg, userId)),
    nextCursor,
  };
}

export async function sendMessageV1(
  userId: string,
  chatId: string,
  input: SendMessageV1Input,
  headerIdempotencyKey?: string,
): Promise<AndroidChatMessageDto> {
  await assertChatMembership(chatId, userId);

  const trimmedBody = input.body.trim();
  const hasAttachment = Boolean(input.s3AttachmentKey || input.attachmentLabel || input.attachmentType);
  if (!trimmedBody && !hasAttachment) {
    throw ApiError.badRequest('Message body or attachment is required.', 'EMPTY_MESSAGE');
  }

  if (input.s3AttachmentKey) {
    const key = input.s3AttachmentKey.trim();
    if (key.includes('..') || key.startsWith('/') || !key.startsWith(`chat-media/${userId}/`)) {
      throw ApiError.forbidden(
        'Invalid attachment S3 key ownership or path.',
        'INVALID_ATTACHMENT_KEY',
      );
    }
  }

  const clientMessageId = input.clientMessageId?.trim() || headerIdempotencyKey?.trim() || null;

  const { message, isDuplicate, otherMemberIds } = await prisma.$transaction(async (tx) => {
    if (clientMessageId) {
      const existing = await tx.message.findUnique({
        where: {
          chatId_senderId_clientMessageId: {
            chatId,
            senderId: userId,
            clientMessageId,
          },
        },
        include: {
          sender: { select: { id: true, fullName: true, email: true } },
        },
      });
      if (existing) {
        return { message: existing, isDuplicate: true, otherMemberIds: [] as string[] };
      }
    }

    const resolvedBody =
      trimmedBody ||
      (input.attachmentType === 'VOICE_NOTE'
        ? `Voice note (${input.voiceDurationSec ?? 0}s)`
        : input.attachmentLabel || 'Shared attachment');

    const created = await tx.message.create({
      data: {
        chatId,
        senderId: userId,
        content: resolvedBody,
        s3AttachmentKey: input.s3AttachmentKey ?? null,
        attachmentLabel: input.attachmentLabel ?? null,
        mediaType: mapAttachmentTypeToMediaType(input.attachmentType),
        voiceDurationSec: input.voiceDurationSec ?? null,
        clientMessageId,
        status: 'SENT',
      },
      include: {
        sender: { select: { id: true, fullName: true, email: true } },
      },
    });

    await tx.chat.update({
      where: { id: chatId },
      data: { lastMessageAt: created.createdAt },
    });

    // Sender has implicitly read their own message
    await tx.messageRead.create({
      data: { messageId: created.id, userId, readAt: created.createdAt },
    });

    const members = await tx.chatMember.findMany({
      where: { chatId, userId: { not: userId } },
      select: { userId: true },
    });
    const recipientIds = members.map((m) => m.userId);

    if (recipientIds.length > 0) {
      const senderLabel = created.sender.fullName?.trim() || created.sender.email;
      await tx.notification.createMany({
        data: recipientIds.map((recipientId) => ({
          userId: recipientId,
          title: `New message from ${senderLabel}`,
          body: resolvedBody.slice(0, 180),
          notificationType: 'DIRECT_MESSAGE',
          category: 'SYSTEM',
          priority: 'NORMAL',
          referenceId: chatId,
        })),
      });
    }

    return { message: created, isDuplicate: false, otherMemberIds: recipientIds };
  });

  const dto = toAndroidChatMessageDto(message, userId);

  if (!isDuplicate) {
    const realtimePayload = {
      id: message.id,
      chatId: message.chatId,
      senderId: message.senderId,
      senderName: dto.senderName,
      body: dto.body,
      timestampLabel: dto.timestampLabel,
      status: message.status,
      attachmentLabel: dto.attachmentLabel,
      attachmentType: dto.attachmentType,
      voiceDurationSec: dto.voiceDurationSec,
    };

    emitToRoom(`chat:${chatId}`, 'message:new', realtimePayload);
    for (const memberId of otherMemberIds) {
      emitToRoom(`user:${memberId}`, 'message:new', realtimePayload);
    }
  }

  return dto;
}

export async function markMessageReadV1(
  userId: string,
  chatId: string,
  messageId: string,
): Promise<{ chatId: string; messageId: string; readByUserId: string }> {
  await assertChatMembership(chatId, userId);

  const msg = await prisma.message.findFirst({
    where: { id: messageId, chatId },
    select: { id: true, senderId: true, status: true },
  });

  if (!msg) {
    throw ApiError.notFound('Message not found in this chat.', 'MESSAGE_NOT_FOUND');
  }

  await prisma.$transaction(async (tx) => {
    await tx.messageRead.upsert({
      where: { messageId_userId: { messageId, userId } },
      create: { messageId, userId },
      update: {},
    });

    await tx.chatMember.update({
      where: { chatId_userId: { chatId, userId } },
      data: { lastReadMessageId: messageId },
    });

    if (msg.senderId !== userId && msg.status !== 'READ') {
      await tx.message.update({
        where: { id: messageId },
        data: { status: 'READ' },
      });
    }
  });

  const receipt = { chatId, messageId, readByUserId: userId };
  emitToRoom(`chat:${chatId}`, 'message:read', receipt);
  return receipt;
}
