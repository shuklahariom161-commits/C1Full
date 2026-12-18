import type { NextFunction, Request, Response } from 'express';
import {
  completeOnboardingV1,
  completeOnboardingV1Schema,
  initiateAuthV1,
  initiateAuthV1Schema,
  verifyEmailV1,
  verifyEmailV1Schema,
} from '../../services/v1/auth.v1.service.js';
import { ApiError } from '../../utils/ApiError.js';

export async function initiateAuthV1Controller(
  req: Request,
  res: Response,
  next: NextFunction,
): Promise<void> {
  try {
    const body = req.body as ReturnType<typeof initiateAuthV1Schema.parse>;
    const response = await initiateAuthV1(body);
    res.status(200).json(response);
  } catch (error) {
    next(error);
  }
}

export async function verifyEmailV1Controller(
  req: Request,
  res: Response,
  next: NextFunction,
): Promise<void> {
  try {
    const body = req.body as ReturnType<typeof verifyEmailV1Schema.parse>;
    const response = await verifyEmailV1(body);
    res.status(200).json(response);
  } catch (error) {
    next(error);
  }
}

export async function completeOnboardingV1Controller(
  req: Request,
  res: Response,
  next: NextFunction,
): Promise<void> {
  try {
    if (!req.currentUser) {
      throw ApiError.unauthorized('Authentication required.', 'UNAUTHORIZED');
    }
    const body = req.body as ReturnType<typeof completeOnboardingV1Schema.parse>;
    const profile = await completeOnboardingV1(req.currentUser.id, body);
    res.status(200).json(profile);
  } catch (error) {
    next(error);
  }
}
