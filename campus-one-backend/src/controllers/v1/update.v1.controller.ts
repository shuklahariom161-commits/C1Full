import type { NextFunction, Request, Response } from 'express';
import {
  createUpdateV1,
  type CreateUpdateV1Input,
  getUpdatesV1,
} from '../../services/v1/update.v1.service.js';
import { ApiError } from '../../utils/ApiError.js';

export async function getUpdatesV1Controller(
  req: Request,
  res: Response,
  next: NextFunction,
): Promise<void> {
  try {
    if (!req.currentUser) {
      throw ApiError.unauthorized('Authentication required.', 'UNAUTHORIZED');
    }
    const category = typeof req.query.category === 'string' ? req.query.category : 'ALL';
    const updates = await getUpdatesV1(req.currentUser, category);
    res.status(200).json(updates);
  } catch (error) {
    next(error);
  }
}

export async function createUpdateV1Controller(
  req: Request,
  res: Response,
  next: NextFunction,
): Promise<void> {
  try {
    if (!req.currentUser) {
      throw ApiError.unauthorized('Authentication required.', 'UNAUTHORIZED');
    }
    const body = req.body as CreateUpdateV1Input;
    const created = await createUpdateV1(req.currentUser, body);
    res.status(201).json(created);
  } catch (error) {
    next(error);
  }
}
