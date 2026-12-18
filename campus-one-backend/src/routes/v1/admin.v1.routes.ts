import { Router } from 'express';
import {
  addAllowlistV1Controller,
  getAdminAuditLogsV1Controller,
  listAllowlistV1Controller,
  listAdminUsersV1Controller,
  publishAdminBroadcastV1Controller,
  removeAllowlistV1Controller,
  updateAdminUserVerificationV1Controller,
} from '../../controllers/v1/admin.v1.controller.js';
import { authenticate } from '../../middleware/authenticate.js';
import { authorizeRoles } from '../../middleware/authorize.js';
import { validateBody } from '../../middleware/validateRequest.js';
import {
  addAllowlistEntrySchema,
  adminBroadcastV1Schema,
  updateUserVerificationSchema,
} from '../../services/v1/admin.v1.service.js';

const adminV1Router = Router();

// Strictly protect every admin route with Cognito JWT verification + DB-backed ADMIN RBAC
adminV1Router.use(authenticate, authorizeRoles('ADMIN'));

adminV1Router.post(
  '/announcements',
  validateBody(adminBroadcastV1Schema),
  publishAdminBroadcastV1Controller,
);
adminV1Router.get('/users', listAdminUsersV1Controller);
adminV1Router.patch(
  '/users/:userId/verification',
  validateBody(updateUserVerificationSchema),
  updateAdminUserVerificationV1Controller,
);
adminV1Router.get('/allowlist', listAllowlistV1Controller);
adminV1Router.post(
  '/allowlist',
  validateBody(addAllowlistEntrySchema),
  addAllowlistV1Controller,
);
adminV1Router.delete('/allowlist/:entryId', removeAllowlistV1Controller);
adminV1Router.get('/audit-logs', getAdminAuditLogsV1Controller);

export { adminV1Router };
