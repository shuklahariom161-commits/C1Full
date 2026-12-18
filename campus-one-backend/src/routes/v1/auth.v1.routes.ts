import { Router } from 'express';
import {
  completeOnboardingV1Controller,
  initiateAuthV1Controller,
  verifyEmailV1Controller,
} from '../../controllers/v1/auth.v1.controller.js';
import { authenticate } from '../../middleware/authenticate.js';
import { requireActiveUser } from '../../middleware/authorize.js';
import { authRateLimiter } from '../../middleware/rateLimiter.js';
import { validateBody } from '../../middleware/validateRequest.js';
import {
  completeOnboardingV1Schema,
  initiateAuthV1Schema,
  verifyEmailV1Schema,
} from '../../services/v1/auth.v1.service.js';

const authV1Router = Router();

authV1Router.post(
  '/initiate',
  authRateLimiter,
  validateBody(initiateAuthV1Schema),
  initiateAuthV1Controller,
);

authV1Router.post(
  '/verify-email',
  authRateLimiter,
  validateBody(verifyEmailV1Schema),
  verifyEmailV1Controller,
);

authV1Router.post(
  '/onboarding',
  authenticate,
  requireActiveUser,
  validateBody(completeOnboardingV1Schema),
  completeOnboardingV1Controller,
);

export { authV1Router };
