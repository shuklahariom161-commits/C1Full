import { Router } from 'express';
import {
  createUpdateV1Controller,
  getUpdatesV1Controller,
} from '../../controllers/v1/update.v1.controller.js';
import { authenticate } from '../../middleware/authenticate.js';
import { requireActiveUser } from '../../middleware/authorize.js';
import { validateBody } from '../../middleware/validateRequest.js';
import { createUpdateV1Schema } from '../../services/v1/update.v1.service.js';

const updateV1Router = Router();

updateV1Router.use(authenticate, requireActiveUser);

updateV1Router.get('/', getUpdatesV1Controller);
updateV1Router.post('/', validateBody(createUpdateV1Schema), createUpdateV1Controller);

export { updateV1Router };
