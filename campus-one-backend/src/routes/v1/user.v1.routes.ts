import { Router } from 'express';
import {
  getCurrentUserV1Controller,
  updateCurrentUserV1Controller,
} from '../../controllers/v1/user.v1.controller.js';
import { authenticate } from '../../middleware/authenticate.js';
import { requireActiveUser } from '../../middleware/authorize.js';
import { validateBody } from '../../middleware/validateRequest.js';
import { updateProfileV1Schema } from '../../services/v1/user.v1.service.js';

const userV1Router = Router();

userV1Router.get('/me', authenticate, requireActiveUser, getCurrentUserV1Controller);
userV1Router.put(
  '/me',
  authenticate,
  requireActiveUser,
  validateBody(updateProfileV1Schema),
  updateCurrentUserV1Controller,
);

export { userV1Router };
