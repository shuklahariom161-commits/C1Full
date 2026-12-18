import type { UserRole } from '@prisma/client';
import type { NextFunction, Request, Response } from 'express';
import { prisma } from '../config/database.js';
import { verifyAndSyncCognitoUser } from '../services/auth.service.js';
import { ApiError } from '../utils/ApiError.js';

/**
 * Loads the authoritative PostgreSQL user record for an authenticated Cognito JWT.
 * If the verified MITS Cognito user does not yet have a local row, initializes it via
 * strict backend role resolution. Blocks SUSPENDED accounts.
 */
export async function requireActiveUser(
  req: Request,
  _res: Response,
  next: NextFunction,
): Promise<void> {
  try {
    const claims = req.auth;
    if (!claims) {
      throw ApiError.unauthorized('Authentication required.', 'UNAUTHORIZED');
    }

    let user =
      req.currentUser ??
      (await prisma.user.findUnique({
        where: { cognitoSub: claims.sub },
      }));

    if (!user) {
      await verifyAndSyncCognitoUser(claims);
      user = await prisma.user.findUnique({
        where: { cognitoSub: claims.sub },
      });
    }

    if (!user) {
      throw ApiError.forbidden(
        'Account is not authorized in Campus One.',
        'ACCOUNT_NOT_INITIALIZED',
      );
    }

    if (user.accountStatus === 'SUSPENDED') {
      throw ApiError.forbidden(
        'Your Campus One account has been suspended by administration.',
        'ACCOUNT_SUSPENDED',
      );
    }

    req.currentUser = user;
    next();
  } catch (error) {
    next(error);
  }
}

/**
 * Enforces backend RBAC using the trusted PostgreSQL user record (never client headers or request bodies).
 */
export function authorizeRoles(...allowedRoles: UserRole[]) {
  return async (req: Request, _res: Response, next: NextFunction): Promise<void> => {
    try {
      const cognitoSub = req.auth?.sub;
      if (!cognitoSub) {
        throw ApiError.unauthorized('Authentication required.', 'UNAUTHORIZED');
      }

      const user =
        req.currentUser ??
        (await prisma.user.findUnique({
          where: { cognitoSub },
        }));

      if (!user) {
        throw ApiError.forbidden(
          'Account is not verified in Campus One yet. Call /v1/auth/verify-email or /api/auth/verify-user first.',
          'ACCOUNT_NOT_INITIALIZED',
        );
      }

      if (user.accountStatus === 'SUSPENDED') {
        throw ApiError.forbidden(
          'Your Campus One account has been suspended by administration.',
          'ACCOUNT_SUSPENDED',
        );
      }

      req.currentUser = user;

      if (!allowedRoles.includes(user.role)) {
        throw ApiError.forbidden(
          'You do not have permission to perform this action.',
          'INSUFFICIENT_ROLE_PRIVILEGES',
        );
      }

      next();
    } catch (error) {
      next(error);
    }
  };
}
