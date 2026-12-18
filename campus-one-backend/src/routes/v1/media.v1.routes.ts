import { Router } from 'express';
import { presignUploadV1Controller } from '../../controllers/v1/media.v1.controller.js';
import { authenticate } from '../../middleware/authenticate.js';
import { requireActiveUser } from '../../middleware/authorize.js';
import { validateBody } from '../../middleware/validateRequest.js';
import { presignUploadV1Schema } from '../../services/v1/media.v1.service.js';

const mediaV1Router = Router();

mediaV1Router.post(
  '/presign-upload',
  authenticate,
  requireActiveUser,
  validateBody(presignUploadV1Schema),
  presignUploadV1Controller,
);

export { mediaV1Router };
