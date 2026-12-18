import http from 'node:http';
import { createApp } from './app.js';
import { connectDatabase, disconnectDatabase } from './config/database.js';
import { getConfig } from './config/env.js';
import { createSocketServer } from './socket/index.js';
import { unregisterSocketServer } from './socket/realtimeBus.js';
import { logger } from './utils/logger.js';

async function bootstrap(): Promise<void> {
  const config = getConfig();
  await connectDatabase();

  const app = createApp(config);
  const httpServer = http.createServer(app);
  const io = createSocketServer(httpServer, config.corsAllowedOrigins);

  httpServer.listen(config.port, () => {
    logger.info('Campus One backend server listening', {
      port: config.port,
      nodeEnv: config.nodeEnv,
      awsRegion: config.awsRegion,
      cognitoUserPoolId: config.cognitoUserPoolId,
      s3Bucket: config.s3MediaBucket,
    });
  });

  let shuttingDown = false;
  const shutdown = async (signal: string) => {
    if (shuttingDown) return;
    shuttingDown = true;

    logger.info('Shutdown signal received, closing server gracefully', { signal });

    unregisterSocketServer();
    io.close(() => {
      logger.info('Socket.IO server closed');
    });

    httpServer.close(async (closeErr) => {
      if (closeErr) {
        logger.error('Error closing HTTP server', { error: closeErr.message });
      }
      try {
        await disconnectDatabase();
        process.exit(closeErr ? 1 : 0);
      } catch (dbErr) {
        logger.error('Error disconnecting PostgreSQL', {
          error: dbErr instanceof Error ? dbErr.message : 'unknown',
        });
        process.exit(1);
      }
    });

    setTimeout(() => {
      logger.error('Forced shutdown timeout reached');
      process.exit(1);
    }, 10_000).unref();
  };

  process.on('SIGINT', () => {
    void shutdown('SIGINT');
  });
  process.on('SIGTERM', () => {
    void shutdown('SIGTERM');
  });
}

bootstrap().catch((error) => {
  logger.error('Fatal startup error', {
    error: error instanceof Error ? error.message : 'unknown',
  });
  process.exit(1);
});
