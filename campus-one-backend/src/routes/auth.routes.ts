import { Router } from 'express';
import { verifyUserController } from '../controllers/auth.controller.js';
import { authenticate } from '../middleware/authenticate.js';
import { authRateLimiter } from '../middleware/rateLimiter.js';

const authRouter = Router();

authRouter.post('/verify-user', authRateLimiter, authenticate, verifyUserController);

export { authRouter };
