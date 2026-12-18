import type { NextFunction, Request, Response } from 'express';
import {
  getNotificationsForUserV1,
  getUnreadNotificationCountV1,
  markAllNotificationsReadV1,
  markNotificationReadV1,
  notificationIdParamSchema,
} from '../../services/v1/notification.v1.service.js';
import { ApiError } from '../../utils/ApiError.js';

export async function getNotificationsV1Controller(
  req: Request,
  res: Response,
  next: NextFunction,
): Promise<void> {
  try {
    if (!req.currentUser) {
      throw ApiError.unauthorized('Authentication required.', 'UNAUTHORIZED');
    }
    const { notifications, unreadCount } = await getNotificationsForUserV1(req.currentUser.id);
    res.setHeader('X-Unread-Count', String(unreadCount));
    res.status(200).json(notifications);
  } catch (error) {
    next(error);
  }
}

export async function getUnreadNotificationCountV1Controller(
  req: Request,
  res: Response,
  next: NextFunction,
): Promise<void> {
  try {
    if (!req.currentUser) {
      throw ApiError.unauthorized('Authentication required.', 'UNAUTHORIZED');
    }
    const unreadCount = await getUnreadNotificationCountV1(req.currentUser.id);
    res.status(200).json({ unreadCount });
  } catch (error) {
    next(error);
  }
}

export async function markAllNotificationsReadV1Controller(
  req: Request,
  res: Response,
  next: NextFunction,
): Promise<void> {
  try {
    if (!req.currentUser) {
      throw ApiError.unauthorized('Authentication required.', 'UNAUTHORIZED');
    }
    await markAllNotificationsReadV1(req.currentUser.id);
    res.status(204).send();
  } catch (error) {
    next(error);
  }
}

export async function markNotificationReadV1Controller(
  req: Request,
  res: Response,
  next: NextFunction,
): Promise<void> {
  try {
    if (!req.currentUser) {
      throw ApiError.unauthorized('Authentication required.', 'UNAUTHORIZED');
    }
    const parsedParams = notificationIdParamSchema.safeParse(req.params);
    if (!parsedParams.success) {
      throw ApiError.badRequest('Invalid notificationId parameter.', 'INVALID_NOTIFICATION_ID');
    }
    const updated = await markNotificationReadV1(
      req.currentUser.id,
      parsedParams.data.notificationId,
    );
    res.status(200).json(updated);
  } catch (error) {
    next(error);
  }
}
