import { Prisma } from '@prisma/client';
import type { NextFunction, Request, Response } from 'express';
import { ApiError } from '../utils/ApiError.js';
import { logger } from '../utils/logger.js';

export function notFoundHandler(req: Request, _res: Response, next: NextFunction): void {
  next(ApiError.notFound(`Route ${req.method} ${req.originalUrl} not found.`, 'ROUTE_NOT_FOUND'));
}

export function errorHandler(
  err: unknown,
  req: Request,
  res: Response,
  _next: NextFunction,
): void {
  const isProd = process.env.NODE_ENV === 'production';

  if (err instanceof ApiError) {
    logger.warn('Handled API error', {
      statusCode: err.statusCode,
      errorCode: err.errorCode,
      path: req.originalUrl,
      method: req.method,
    });
    res.status(err.statusCode).json({
      success: false,
      message: err.message,
      error_code: err.errorCode,
      ...(err.errors ? { errors: err.errors } : {}),
    });
    return;
  }

  if (err instanceof SyntaxError && 'body' in err) {
    res.status(400).json({
      success: false,
      message: 'Malformed JSON request payload.',
      error_code: 'INVALID_JSON',
    });
    return;
  }

  if (err instanceof Prisma.PrismaClientKnownRequestError) {
    if (err.code === 'P2002') {
      const target = Array.isArray(err.meta?.target) ? err.meta.target.join(', ') : 'unique field';
      res.status(409).json({
        success: false,
        message: `A record with this ${target} already exists.`,
        error_code: 'UNIQUE_CONSTRAINT_VIOLATION',
      });
      return;
    }
    if (err.code === 'P2025') {
      res.status(404).json({
        success: false,
        message: 'Requested record was not found.',
        error_code: 'RECORD_NOT_FOUND',
      });
      return;
    }
  }

  logger.error('Unhandled server error', {
    path: req.originalUrl,
    method: req.method,
    errorName: err instanceof Error ? err.name : 'UnknownError',
    errorMessage: !isProd && err instanceof Error ? err.message : undefined,
  });

  res.status(500).json({
    success: false,
    message: isProd
      ? 'An unexpected internal error occurred.'
      : err instanceof Error
        ? err.message
        : 'Internal server error',
    error_code: 'INTERNAL_SERVER_ERROR',
  });
}
