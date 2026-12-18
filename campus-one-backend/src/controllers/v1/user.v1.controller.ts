import type { NextFunction, Request, Response } from 'express';
import {
  getCurrentUserV1,
  updateCurrentUserV1,
  type UpdateProfileV1Input,
} from '../../services/v1/user.v1.service.js';
import { ApiError } from '../../utils/ApiError.js';

export async function getCurrentUserV1Controller(
  req: Request,
  res: Response,
  next: NextFunction,
): Promise<void> {
  try {
    if (!req.currentUser) {
      throw ApiError.unauthorized('Authentication required.', 'UNAUTHORIZED');
    }
    res.status(200).json(getCurrentUserV1(req.currentUser));
  } catch (error) {
    next(error);
  }
}

export async function updateCurrentUserV1Controller(
  req: Request,
  res: Response,
  next: NextFunction,
): Promise<void> {
  try {
    if (!req.currentUser) {
      throw ApiError.unauthorized('Authentication required.', 'UNAUTHORIZED');
    }
    const body = req.body as UpdateProfileV1Input;
    const updated = await updateCurrentUserV1(req.currentUser, body);
    res.status(200).json(updated);
  } catch (error) {
    next(error);
  }
}
