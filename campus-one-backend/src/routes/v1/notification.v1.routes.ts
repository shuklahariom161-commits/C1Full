import { Router } from 'express';
import {
  getNotificationsV1Controller,
  getUnreadNotificationCountV1Controller,
  markAllNotificationsReadV1Controller,
  markNotificationReadV1Controller,
} from '../../controllers/v1/notification.v1.controller.js';
import { authenticate } from '../../middleware/authenticate.js';
import { requireActiveUser } from '../../middleware/authorize.js';

const notificationV1Router = Router();

notificationV1Router.use(authenticate, requireActiveUser);

notificationV1Router.get('/', getNotificationsV1Controller);
notificationV1Router.get('/unread-count', getUnreadNotificationCountV1Controller);
notificationV1Router.post('/read-all', markAllNotificationsReadV1Controller);
notificationV1Router.post('/:notificationId/read', markNotificationReadV1Controller);

export { notificationV1Router };
