import type { NextFunction, Request, Response } from 'express';
import {
  chatIdParamSchema,
  createChatV1Schema,
  createOrGetChatV1,
  getChatMessagesV1,
  getChatsForUserV1,
  markMessageReadV1,
  messageIdParamSchema,
  sendMessageV1,
  type SendMessageV1Input,
} from '../../services/v1/chat.v1.service.js';
import { ApiError } from '../../utils/ApiError.js';

export async function getChatsV1Controller(
  req: Request,
  res: Response,
  next: NextFunction,
): Promise<void> {
  try {
    if (!req.currentUser) {
      throw ApiError.unauthorized('Authentication required.', 'UNAUTHORIZED');
    }
    const filter = typeof req.query.filter === 'string' ? req.query.filter : 'ALL';
    const chats = await getChatsForUserV1(req.currentUser.id, filter);
    res.status(200).json(chats);
  } catch (error) {
    next(error);
  }
}

export async function createChatV1Controller(
  req: Request,
  res: Response,
  next: NextFunction,
): Promise<void> {
  try {
    if (!req.currentUser) {
      throw ApiError.unauthorized('Authentication required.', 'UNAUTHORIZED');
    }
    const body = req.body as ReturnType<typeof createChatV1Schema.parse>;
    const chat = await createOrGetChatV1(req.currentUser.id, body);
    res.status(201).json(chat);
  } catch (error) {
    next(error);
  }
}

export async function getChatMessagesV1Controller(
  req: Request,
  res: Response,
  next: NextFunction,
): Promise<void> {
  try {
    if (!req.currentUser) {
      throw ApiError.unauthorized('Authentication required.', 'UNAUTHORIZED');
    }
    const parsedParams = chatIdParamSchema.safeParse(req.params);
    if (!parsedParams.success) {
      throw ApiError.badRequest('Invalid chatId parameter.', 'INVALID_CHAT_ID');
    }

    const cursor = typeof req.query.cursor === 'string' ? req.query.cursor : undefined;
    const rawLimit = typeof req.query.limit === 'string' ? Number.parseInt(req.query.limit, 10) : undefined;
    const limit = Number.isFinite(rawLimit) ? rawLimit : undefined;

    const { messages, nextCursor } = await getChatMessagesV1(
      req.currentUser.id,
      parsedParams.data.chatId,
      { cursor, limit },
    );

    if (nextCursor) {
      res.setHeader('X-Next-Cursor', nextCursor);
    }
    res.status(200).json(messages);
  } catch (error) {
    next(error);
  }
}

export async function sendMessageV1Controller(
  req: Request,
  res: Response,
  next: NextFunction,
): Promise<void> {
  try {
    if (!req.currentUser) {
      throw ApiError.unauthorized('Authentication required.', 'UNAUTHORIZED');
    }
    const parsedParams = chatIdParamSchema.safeParse(req.params);
    if (!parsedParams.success) {
      throw ApiError.badRequest('Invalid chatId parameter.', 'INVALID_CHAT_ID');
    }

    const idempotencyHeader =
      typeof req.headers['x-idempotency-key'] === 'string'
        ? req.headers['x-idempotency-key']
        : undefined;

    const body = req.body as SendMessageV1Input;
    const message = await sendMessageV1(
      req.currentUser.id,
      parsedParams.data.chatId,
      body,
      idempotencyHeader,
    );
    res.status(201).json(message);
  } catch (error) {
    next(error);
  }
}

export async function markMessageReadV1Controller(
  req: Request,
  res: Response,
  next: NextFunction,
): Promise<void> {
  try {
    if (!req.currentUser) {
      throw ApiError.unauthorized('Authentication required.', 'UNAUTHORIZED');
    }
    const parsedParams = messageIdParamSchema.safeParse(req.params);
    if (!parsedParams.success) {
      throw ApiError.badRequest('Invalid chatId or messageId parameter.', 'INVALID_PARAMS');
    }

    const receipt = await markMessageReadV1(
      req.currentUser.id,
      parsedParams.data.chatId,
      parsedParams.data.messageId,
    );
    res.status(200).json(receipt);
  } catch (error) {
    next(error);
  }
}
