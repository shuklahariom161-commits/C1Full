import type { Server as HttpServer } from 'node:http';
import type { UserRole } from '@prisma/client';
import { Server, type Socket } from 'socket.io';
import { z } from 'zod';
import { verifyCognitoJwt } from '../config/cognito.js';
import { prisma } from '../config/database.js';
import type { VerifiedCognitoClaims } from '../types/express.js';
import { logger } from '../utils/logger.js';
import { registerSocketServer } from './realtimeBus.js';

export interface SocketUserContext {
  userId: string;
  cognitoSub: string;
  email: string;
  fullName: string;
  role: UserRole;
}

interface CampusOneSocketData {
  user?: SocketUserContext;
}

type AuthenticatedSocket = Socket<
  Record<string, (...args: unknown[]) => void>,
  Record<string, (...args: unknown[]) => void>,
  Record<string, never>,
  CampusOneSocketData
>;

export interface SocketServerDeps {
  verifyToken?: (token: string) => Promise<VerifiedCognitoClaims>;
  findUserByCognitoSub?: (sub: string) => Promise<{
    id: string;
    cognitoSub: string;
    email: string;
    fullName: string | null;
    role: UserRole;
    accountStatus: string;
  } | null>;
  getUserChatIds?: (userId: string) => Promise<string[]>;
  isChatMember?: (chatId: string, userId: string) => Promise<boolean>;
  markMessageRead?: (userId: string, chatId: string, messageId: string) => Promise<boolean>;
  canSignalTarget?: (senderId: string, senderRole: UserRole, targetUserId: string) => Promise<boolean>;
  setPresence?: (userId: string, delta: 1 | -1) => Promise<{ isOnline: boolean }>;
}

const typingPayloadSchema = z.object({
  chatId: z.string().uuid(),
  isTyping: z.boolean(),
});

const messageReadPayloadSchema = z.object({
  chatId: z.string().uuid(),
  messageId: z.string().uuid(),
});

const joinChatPayloadSchema = z.object({
  chatId: z.string().uuid(),
});

const webrtcSignalPayloadSchema = z.object({
  targetUserId: z.string().uuid(),
  signalType: z.enum(['offer', 'answer', 'ice-candidate', 'call-end']),
  payload: z.string().max(65_536, 'WebRTC signal payload exceeds 64 KB limit.'),
});

function extractHandshakeToken(socket: Socket): string | null {
  const headerAuth = socket.handshake.headers.authorization;
  if (typeof headerAuth === 'string' && headerAuth.startsWith('Bearer ')) {
    const token = headerAuth.slice('Bearer '.length).trim();
    if (token.length > 0) return token;
  }

  const authToken = socket.handshake.auth?.token;
  if (typeof authToken === 'string' && authToken.trim().length > 0) {
    return authToken.replace(/^Bearer\s+/i, '').trim();
  }

  return null;
}

const defaultDeps: Required<SocketServerDeps> = {
  verifyToken: verifyCognitoJwt,
  findUserByCognitoSub: (sub: string) =>
    prisma.user.findUnique({
      where: { cognitoSub: sub },
      select: {
        id: true,
        cognitoSub: true,
        email: true,
        fullName: true,
        role: true,
        accountStatus: true,
      },
    }),
  getUserChatIds: async (userId: string) => {
    const memberships = await prisma.chatMember.findMany({
      where: { userId },
      select: { chatId: true },
    });
    return memberships.map((m) => m.chatId);
  },
  isChatMember: async (chatId: string, userId: string) => {
    const row = await prisma.chatMember.findUnique({
      where: { chatId_userId: { chatId, userId } },
      select: { id: true },
    });
    return Boolean(row);
  },
  markMessageRead: async (userId: string, chatId: string, messageId: string) => {
    const msg = await prisma.message.findFirst({
      where: { id: messageId, chatId },
      select: { id: true, senderId: true, status: true },
    });
    if (!msg) return false;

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
    return true;
  },
  canSignalTarget: async (senderId: string, senderRole: UserRole, targetUserId: string) => {
    if (senderId === targetUserId) return false;
    const target = await prisma.user.findUnique({
      where: { id: targetUserId },
      select: { id: true, accountStatus: true },
    });
    if (!target || target.accountStatus === 'SUSPENDED') return false;
    if (senderRole === 'ADMIN') return true;

    const sharedChat = await prisma.chat.findFirst({
      where: {
        AND: [
          { members: { some: { userId: senderId } } },
          { members: { some: { userId: targetUserId } } },
        ],
      },
      select: { id: true },
    });
    if (sharedChat) return true;

    const sharedCommunity = await prisma.community.findFirst({
      where: {
        AND: [
          { members: { some: { userId: senderId, status: 'JOINED' } } },
          { members: { some: { userId: targetUserId, status: 'JOINED' } } },
        ],
      },
      select: { id: true },
    });
    return Boolean(sharedCommunity);
  },
  setPresence: async (userId: string, delta: 1 | -1) => {
    const now = new Date();
    return prisma.$transaction(async (tx) => {
      const existing = await tx.userPresence.findUnique({
        where: { userId },
        select: { activeSocketCount: true },
      });
      const currentCount = existing?.activeSocketCount ?? 0;
      const nextCount = Math.max(0, currentCount + delta);
      const isOnline = nextCount > 0;

      await tx.userPresence.upsert({
        where: { userId },
        create: {
          userId,
          isOnline,
          lastSeen: now,
          activeSocketCount: nextCount,
        },
        update: {
          isOnline,
          lastSeen: now,
          activeSocketCount: nextCount,
        },
      });

      await tx.user.update({
        where: { id: userId },
        data: { isOnline, lastSeen: now },
      });

      return { isOnline };
    });
  },
};

export function createSocketServer(
  httpServer: HttpServer,
  corsAllowedOrigins: string[],
  customDeps?: SocketServerDeps,
): Server {
  const deps: Required<SocketServerDeps> = { ...defaultDeps, ...customDeps };
  const allowedOriginSet = new Set(corsAllowedOrigins);

  const io = new Server(httpServer, {
    path: '/socket.io',
    allowEIO3: false,
    cors: {
      origin: (origin, callback) => {
        if (!origin || allowedOriginSet.has(origin)) {
          callback(null, true);
          return;
        }
        callback(new Error('Socket origin not permitted by CORS policy.'));
      },
      credentials: true,
    },
    transports: ['websocket', 'polling'],
  });

  registerSocketServer(io);

  // Authenticate every Engine.IO / Socket.IO connection via AWS Cognito JWT + PostgreSQL user lookup
  io.use(async (socket: AuthenticatedSocket, next) => {
    try {
      const token = extractHandshakeToken(socket);
      if (!token) {
        next(new Error('UNAUTHORIZED: Missing Cognito bearer token.'));
        return;
      }

      const claims = await deps.verifyToken(token);
      if (!claims.emailVerified) {
        next(new Error('FORBIDDEN: Email must be verified in AWS Cognito.'));
        return;
      }

      const dbUser = await deps.findUserByCognitoSub(claims.sub);
      if (!dbUser) {
        next(new Error('FORBIDDEN: Account not initialized via verify endpoint.'));
        return;
      }
      if (dbUser.accountStatus === 'SUSPENDED') {
        next(new Error('FORBIDDEN: Account suspended.'));
        return;
      }

      socket.data.user = {
        userId: dbUser.id,
        cognitoSub: dbUser.cognitoSub,
        email: dbUser.email,
        fullName: dbUser.fullName?.trim() || dbUser.email,
        role: dbUser.role,
      };

      next();
    } catch {
      next(new Error('UNAUTHORIZED: Invalid or expired Cognito token.'));
    }
  });

  io.on('connection', async (socket: AuthenticatedSocket) => {
    const user = socket.data.user;
    if (!user) {
      socket.disconnect(true);
      return;
    }

    const userRoom = `user:${user.userId}`;
    await socket.join(userRoom);

    let chatIds: string[] = [];
    try {
      chatIds = await deps.getUserChatIds(user.userId);
      for (const chatId of chatIds) {
        await socket.join(`chat:${chatId}`);
      }
    } catch (err) {
      logger.warn('Failed to join user chat rooms on socket connect', {
        userId: user.userId,
        error: err instanceof Error ? err.message : 'unknown',
      });
    }

    try {
      const presence = await deps.setPresence(user.userId, 1);
      if (presence.isOnline) {
        for (const chatId of chatIds) {
          socket.to(`chat:${chatId}`).emit('presence:update', {
            userId: user.userId,
            isOnline: true,
          });
        }
      }
    } catch (err) {
      logger.warn('Failed to update user online presence on socket connect', {
        userId: user.userId,
        error: err instanceof Error ? err.message : 'unknown',
      });
    }

    logger.info('Socket client connected', {
      socketId: socket.id,
      userId: user.userId,
      role: user.role,
      joinedChats: chatIds.length,
    });

    socket.emit('connection:ready', {
      userId: user.userId,
      role: user.role,
      connectedAt: new Date().toISOString(),
    });

    socket.on('chat:join', async (rawPayload: unknown) => {
      const parsed = joinChatPayloadSchema.safeParse(rawPayload);
      if (!parsed.success) {
        socket.emit('socket:error', { code: 'INVALID_PAYLOAD', message: 'Invalid chatId.' });
        return;
      }

      const isMember = await deps.isChatMember(parsed.data.chatId, user.userId);
      if (!isMember) {
        socket.emit('socket:error', {
          code: 'FORBIDDEN',
          message: 'Cannot subscribe to a chat you are not a member of.',
        });
        return;
      }

      await socket.join(`chat:${parsed.data.chatId}`);
    });

    socket.on('typing:status', async (rawPayload: unknown) => {
      const parsed = typingPayloadSchema.safeParse(rawPayload);
      if (!parsed.success) {
        socket.emit('socket:error', { code: 'INVALID_PAYLOAD', message: 'Invalid typing payload.' });
        return;
      }

      const { chatId, isTyping } = parsed.data;
      const isMember = await deps.isChatMember(chatId, user.userId);
      if (!isMember) {
        socket.emit('socket:error', {
          code: 'FORBIDDEN',
          message: 'Not authorized to send typing indicator in this chat.',
        });
        return;
      }

      socket.to(`chat:${chatId}`).emit('typing:status', {
        chatId,
        isTyping,
        userId: user.userId,
      });
    });

    socket.on('message:read', async (rawPayload: unknown) => {
      const parsed = messageReadPayloadSchema.safeParse(rawPayload);
      if (!parsed.success) {
        socket.emit('socket:error', { code: 'INVALID_PAYLOAD', message: 'Invalid read receipt payload.' });
        return;
      }

      const { chatId, messageId } = parsed.data;
      const isMember = await deps.isChatMember(chatId, user.userId);
      if (!isMember) {
        socket.emit('socket:error', {
          code: 'FORBIDDEN',
          message: 'Not authorized to mark messages read in this chat.',
        });
        return;
      }

      const updated = await deps.markMessageRead(user.userId, chatId, messageId);
      if (!updated) {
        socket.emit('socket:error', {
          code: 'MESSAGE_NOT_FOUND',
          message: 'Message not found in chat.',
        });
        return;
      }

      io.to(`chat:${chatId}`).emit('message:read', {
        chatId,
        messageId,
        readByUserId: user.userId,
      });
    });

    socket.on('webrtc:signal', async (rawPayload: unknown) => {
      const parsed = webrtcSignalPayloadSchema.safeParse(rawPayload);
      if (!parsed.success) {
        socket.emit('socket:error', {
          code: 'INVALID_WEBRTC_SIGNAL',
          message: 'Invalid WebRTC signaling payload.',
        });
        return;
      }

      const { targetUserId, signalType, payload } = parsed.data;
      const allowed = await deps.canSignalTarget(user.userId, user.role, targetUserId);
      if (!allowed) {
        socket.emit('socket:error', {
          code: 'FORBIDDEN',
          message: 'Not authorized to send WebRTC signaling to target user.',
        });
        return;
      }

      // Strictly derive `fromUserId` from authenticated socket context (never trust client identity)
      io.to(`user:${targetUserId}`).emit('webrtc:signal', {
        fromUserId: user.userId,
        signalType,
        payload,
      });
    });

    socket.on('disconnect', async (reason) => {
      try {
        const presence = await deps.setPresence(user.userId, -1);
        if (!presence.isOnline) {
          const memberChats = await deps.getUserChatIds(user.userId);
          for (const chatId of memberChats) {
            io.to(`chat:${chatId}`).emit('presence:update', {
              userId: user.userId,
              isOnline: false,
            });
          }
        }
      } catch (err) {
        logger.warn('Failed to update user offline presence on socket disconnect', {
          userId: user.userId,
          error: err instanceof Error ? err.message : 'unknown',
        });
      }

      logger.info('Socket client disconnected', {
        socketId: socket.id,
        userId: user.userId,
        reason,
      });
    });
  });

  return io;
}
