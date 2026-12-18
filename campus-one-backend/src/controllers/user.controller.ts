import type { NextFunction, Request, Response } from 'express';
import {
  getAuthenticatedUserProfile,
  setupAuthenticatedUserProfile,
  type SetupProfileInput,
} from '../services/user.service.js';
import { ApiError } from '../utils/ApiError.js';
import { sendSuccess } from '../utils/ApiResponse.js';

export async function setupProfileController(
  req: Request,
  res: Response,
  next: NextFunction,
): Promise<void> {
  try {
    if (!req.auth) {
      throw ApiError.unauthorized('Authentication required.', 'UNAUTHORIZED');
    }

    const payload = req.body as SetupProfileInput;
    const user = await setupAuthenticatedUserProfile(req.auth.sub, payload);

    sendSuccess(res, 200, {
      message: 'User profile setup completed successfully.',
      role: user.role,
      profile_completed: user.profile_completed,
      user,
    });
  } catch (error) {
    next(error);
  }
}

export async function getMeController(
  req: Request,
  res: Response,
  next: NextFunction,
): Promise<void> {
  try {
    if (!req.auth) {
      throw ApiError.unauthorized('Authentication required.', 'UNAUTHORIZED');
    }

    const user = await getAuthenticatedUserProfile(req.auth.sub);

    sendSuccess(res, 200, {
      message: 'Authenticated user profile fetched successfully.',
      role: user.role,
      profile_completed: user.profile_completed,
      user,
    });
  } catch (error) {
    next(error);
  }
}
