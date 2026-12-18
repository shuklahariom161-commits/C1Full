import cors from 'cors';
import express, { type Express } from 'express';
import helmet from 'helmet';
import type { AppConfig } from './config/env.js';
import { errorHandler, notFoundHandler } from './middleware/errorHandler.js';
import { apiRateLimiter } from './middleware/rateLimiter.js';
import { apiRouter } from './routes/index.js';
import { v1Router } from './routes/v1/index.js';
import { ApiError } from './utils/ApiError.js';

export function createApp(config: AppConfig): Express {
  const app = express();
  const allowedOriginSet = new Set(config.corsAllowedOrigins);

  app.set('trust proxy', 1);
  app.disable('x-powered-by');

  app.use(helmet());

  app.use(
    cors({
      origin: (origin, callback) => {
        // Allow requests with no Origin header (e.g., native Android OkHttp/Retrofit, curl, server-to-server)
        // or explicitly allowlisted web origins.
        if (!origin || allowedOriginSet.has(origin)) {
          callback(null, true);
          return;
        }
        callback(ApiError.forbidden('Origin not allowed by CORS policy.', 'CORS_FORBIDDEN'));
      },
      credentials: true,
      methods: ['GET', 'POST', 'PUT', 'PATCH', 'DELETE', 'OPTIONS'],
      allowedHeaders: [
        'Content-Type',
        'Authorization',
        'X-Cognito-Region',
        'X-Cognito-Pool-Id',
        'X-Cognito-Client-Id',
        'X-S3-Media-Bucket',
        'X-Idempotency-Key',
      ],
    }),
  );

  app.use(express.json({ limit: '1mb' }));
  app.use(express.urlencoded({ extended: false, limit: '1mb' }));

  // Preserve Stage 1 endpoints (/api/health, /api/auth/verify-user, /api/users/*)
  app.use('/api', apiRateLimiter, apiRouter);

  // Mount Android-compatible /v1/* endpoints matching CampusOneApiService.kt
  app.use('/v1', apiRateLimiter, v1Router);

  app.use(notFoundHandler);
  app.use(errorHandler);

  return app;
}
