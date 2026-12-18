import type { Response } from 'express';

export interface SuccessEnvelope<T extends Record<string, unknown>> {
  success: true;
  message: string;
  data?: unknown;
}

export function sendSuccess<T extends Record<string, unknown>>(
  res: Response,
  statusCode: number,
  payload: { success?: true; message: string } & T,
): Response {
  return res.status(statusCode).json({
    success: true,
    ...payload,
  });
}
