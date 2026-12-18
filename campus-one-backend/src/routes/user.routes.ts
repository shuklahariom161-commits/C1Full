import { Router } from 'express';
import { getMeController, setupProfileController } from '../controllers/user.controller.js';
import { authenticate } from '../middleware/authenticate.js';
import { validateBody } from '../middleware/validateRequest.js';
import { setupProfileSchema } from '../services/user.service.js';

const userRouter = Router();

userRouter.post('/setup-profile', authenticate, validateBody(setupProfileSchema), setupProfileController);
userRouter.get('/me', authenticate, getMeController);

export { userRouter };
