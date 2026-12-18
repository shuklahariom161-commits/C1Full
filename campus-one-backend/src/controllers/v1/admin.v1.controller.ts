import type { NextFunction, Request, Response } from 'express';
import {
  addAllowlistEntryForAdminV1,
  addAllowlistEntrySchema,
  adminBroadcastV1Schema,
  getAdminAuditLogsV1,
  listAllowlistEntriesForAdminV1,
  listUsersForAdminV1,
  publishAdminBroadcastV1,
  removeAllowlistEntryForAdminV1,
  targetIdParamSchema,
  updateUserVerificationForAdminV1,
  updateUserVerificationSchema,
} from '../../services/v1/admin.v1.service.js';
import { ApiError } from '../../utils/ApiError.js';

export async function publishAdminBroadcastV1Controller(
  req: Request,
  res: Response,
  next: NextFunction,
): Promise<void> {
  try {
    if (!req.currentUser) {
      throw ApiError.unauthorized('Authentication required.', 'UNAUTHORIZED');
    }
    const body = req.body as ReturnType<typeof adminBroadcastV1Schema.parse>;
    const update = await publishAdminBroadcastV1(req.currentUser, body, req.ip);
    res.status(201).json(update);
  } catch (error) {
    next(error);
  }
}

export async function listAdminUsersV1Controller(
  req: Request,
  res: Response,
  next: NextFunction,
): Promise<void> {
  try {
    const role = typeof req.query.role === 'string' ? req.query.role : undefined;
    const status = typeof req.query.status === 'string' ? req.query.status : undefined;
    const rawLimit = typeof req.query.limit === 'string' ? Number.parseInt(req.query.limit, 10) : undefined;
    const users = await listUsersForAdminV1({
      role,
      status,
      limit: Number.isFinite(rawLimit) ? rawLimit : undefined,
    });
    res.status(200).json(users);
  } catch (error) {
    next(error);
  }
}

export async function updateAdminUserVerificationV1Controller(
  req: Request,
  res: Response,
  next: NextFunction,
): Promise<void> {
  try {
    if (!req.currentUser) {
      throw ApiError.unauthorized('Authentication required.', 'UNAUTHORIZED');
    }
    const parsedParams = targetIdParamSchema.safeParse({ id: req.params.userId });
    if (!parsedParams.success) {
      throw ApiError.badRequest('Invalid userId parameter.', 'INVALID_USER_ID');
    }
    const body = req.body as ReturnType<typeof updateUserVerificationSchema.parse>;
    const updated = await updateUserVerificationForAdminV1(
      req.currentUser,
      parsedParams.data.id,
      body,
      req.ip,
    );
    res.status(200).json(updated);
  } catch (error) {
    next(error);
  }
}

export async function listAllowlistV1Controller(
  _req: Request,
  res: Response,
  next: NextFunction,
): Promise<void> {
  try {
    const result = await listAllowlistEntriesForAdminV1();
    res.status(200).json(result);
  } catch (error) {
    next(error);
  }
}

export async function addAllowlistV1Controller(
  req: Request,
  res: Response,
  next: NextFunction,
): Promise<void> {
  try {
    if (!req.currentUser) {
      throw ApiError.unauthorized('Authentication required.', 'UNAUTHORIZED');
    }
    const body = req.body as ReturnType<typeof addAllowlistEntrySchema.parse>;
    const created = await addAllowlistEntryForAdminV1(req.currentUser, body, req.ip);
    res.status(201).json(created);
  } catch (error) {
    next(error);
  }
}

export async function removeAllowlistV1Controller(
  req: Request,
  res: Response,
  next: NextFunction,
): Promise<void> {
  try {
    if (!req.currentUser) {
      throw ApiError.unauthorized('Authentication required.', 'UNAUTHORIZED');
    }
    const parsedParams = targetIdParamSchema.safeParse({ id: req.params.entryId });
    if (!parsedParams.success) {
      throw ApiError.badRequest('Invalid entryId parameter.', 'INVALID_ENTRY_ID');
    }
    const result = await removeAllowlistEntryForAdminV1(
      req.currentUser,
      parsedParams.data.id,
      req.ip,
    );
    res.status(200).json(result);
  } catch (error) {
    next(error);
  }
}

export async function getAdminAuditLogsV1Controller(
  req: Request,
  res: Response,
  next: NextFunction,
): Promise<void> {
  try {
    const rawLimit = typeof req.query.limit === 'string' ? Number.parseInt(req.query.limit, 10) : 50;
    const logs = await getAdminAuditLogsV1(Number.isFinite(rawLimit) ? rawLimit : 50);
    res.status(200).json(logs);
  } catch (error) {
    next(error);
  }
}
