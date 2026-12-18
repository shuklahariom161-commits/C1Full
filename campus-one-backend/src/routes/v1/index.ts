import { Router } from 'express';
import { adminV1Router } from './admin.v1.routes.js';
import { authV1Router } from './auth.v1.routes.js';
import { chatV1Router } from './chat.v1.routes.js';
import { communityV1Router } from './community.v1.routes.js';
import { mediaV1Router } from './media.v1.routes.js';
import { notificationV1Router } from './notification.v1.routes.js';
import { updateV1Router } from './update.v1.routes.js';
import { userV1Router } from './user.v1.routes.js';

const v1Router = Router();

v1Router.use('/auth', authV1Router);
v1Router.use('/users', userV1Router);
v1Router.use('/chats', chatV1Router);
v1Router.use('/media', mediaV1Router);
v1Router.use('/updates', updateV1Router);
v1Router.use('/communities', communityV1Router);
v1Router.use('/notifications', notificationV1Router);
v1Router.use('/admin', adminV1Router);

export { v1Router };
