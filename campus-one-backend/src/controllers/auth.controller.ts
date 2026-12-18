import type { NextFunction, Request, Response } from 'express';
import { verifyAndSyncCognitoUser } from '../services/auth.service.js';
import { ApiError } from '../utils/ApiError.js';
import { sendSuccess } from '../utils/ApiResponse.js';

export async function verifyUserController(
  req: Request,
  res: Response,
  next: NextFunction,
): Promise<void> {
  try {
    if (!req.auth) {
      throw ApiError.unauthorized('Authenticated Cognito claims are missing.', 'UNAUTHORIZED');
    }

    const result = await verifyAndSyncCognitoUser(req.auth);

    sendSuccess(res, result.is_new_user ? 201 : 200, {
      message: result.is_new_user
        ? 'Campus One account initialized. Please complete your profile setup.'
        : 'Campus One account verified successfully.',
      role: result.role,
      profile_completed: result.profile_completed,
      is_new_user: result.is_new_user,
      user: result.user,
    });
  } catch (error) {
    next(error);
  }
}
