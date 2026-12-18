import type { Notification } from '@prisma/client';
import { z } from 'zod';
import { prisma } from '../../config/database.js';
import { ApiError } from '../../utils/ApiError.js';
import { formatTimestampLabel } from '../../utils/timestamps.js';

export interface AndroidCampusNotificationDto {
  id: string;
  title: string;
  message: string;
  category: string;
  priority: string;
  timestampLabel: string;
  isUnread: boolean;
  actionCommunityId: string | null;
}

export const notificationIdParamSchema = z.object({
  notificationId: z.string().uuid('Invalid notificationId UUID format.'),
});

function toAndroidNotificationDto(notification: Notification): AndroidCampusNotificationDto {
  return {
    id: notification.id,
    title: notification.title,
    message: notification.body,
    category: notification.category,
    priority: notification.priority,
    timestampLabel: formatTimestampLabel(notification.createdAt),
    isUnread: !notification.isRead,
    actionCommunityId: notification.actionCommunityId ?? null,
  };
}

export async function getNotificationsForUserV1(
  userId: string,
): Promise<{ notifications: AndroidCampusNotificationDto[]; unreadCount: number }> {
  const [notifications, unreadCount] = await Promise.all([
    prisma.notification.findMany({
      where: { userId },
      orderBy: { createdAt: 'desc' },
      take: 100,
    }),
    prisma.notification.count({
      where: { userId, isRead: false },
    }),
  ]);

  return {
    notifications: notifications.map(toAndroidNotificationDto),
    unreadCount,
  };
}

export async function getUnreadNotificationCountV1(userId: string): Promise<number> {
  return prisma.notification.count({
    where: { userId, isRead: false },
  });
}

export async function markAllNotificationsReadV1(userId: string): Promise<number> {
  const result = await prisma.notification.updateMany({
    where: { userId, isRead: false },
    data: { isRead: true },
  });
  return result.count;
}

export async function markNotificationReadV1(
  userId: string,
  notificationId: string,
): Promise<AndroidCampusNotificationDto> {
  const existing = await prisma.notification.findFirst({
    where: { id: notificationId, userId },
  });

  if (!existing) {
    throw ApiError.notFound('Notification not found.', 'NOTIFICATION_NOT_FOUND');
  }

  if (existing.isRead) {
    return toAndroidNotificationDto(existing);
  }

  const updated = await prisma.notification.update({
    where: { id: existing.id },
    data: { isRead: true },
  });

  return toAndroidNotificationDto(updated);
}
