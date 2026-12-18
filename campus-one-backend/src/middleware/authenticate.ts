import type { NextFunction, Request, Response } from 'express';
import { verifyCognitoJwt } from '../config/cognito.js';
import { ApiError } from '../utils/ApiError.js';

export async function authenticate(
  req: Request,
  _res: Response,
  next: NextFunction,
): Promise<void> {
  try {
    const authHeader = req.headers.authorization;
    if (!authHeader || !authHeader.startsWith('Bearer ')) {
      throw ApiError.unauthorized(
        'Authorization header must use Bearer <cognito-jwt> format.',
        'MISSING_BEARER_HEADER',
      );
    }

    const token = authHeader.slice('Bearer '.length).trim();
    const claims = await verifyCognitoJwt(token);

    if (!claims.emailVerified) {
      throw ApiError.forbidden(
        'Your college email address must be verified in AWS Cognito before accessing Campus One.',
        'EMAIL_NOT_VERIFIED',
      );
    }

    req.auth = claims;
    next();
  } catch (error) {
    next(error);
  }
}
