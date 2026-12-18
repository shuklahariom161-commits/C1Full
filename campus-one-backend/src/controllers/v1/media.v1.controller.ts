import type { NextFunction, Request, Response } from 'express';
import {
  generatePresignedUploadV1,
  type PresignUploadV1Input,
} from '../../services/v1/media.v1.service.js';
import { ApiError } from '../../utils/ApiError.js';

export async function presignUploadV1Controller(
  req: Request,
  res: Response,
  next: NextFunction,
): Promise<void> {
  try {
    if (!req.currentUser) {
      throw ApiError.unauthorized('Authentication required.', 'UNAUTHORIZED');
    }
    const body = req.body as PresignUploadV1Input;
    const response = await generatePresignedUploadV1(req.currentUser.id, body);
    res.status(200).json(response);
  } catch (error) {
    next(error);
  }
}
