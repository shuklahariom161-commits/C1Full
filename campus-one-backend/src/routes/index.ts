import { Router, type Request, type Response } from 'express';
import { prisma } from '../config/database.js';
import { authRouter } from './auth.routes.js';
import { userRouter } from './user.routes.js';

const apiRouter = Router();

apiRouter.get('/health', async (_req: Request, res: Response) => {
  try {
    await prisma.$queryRaw`SELECT 1`;
    res.status(200).json({
      success: true,
      message: 'Campus One API is healthy.',
      status: 'ok',
      database: 'connected',
      timestamp: new Date().toISOString(),
    });
  } catch {
    res.status(503).json({
      success: false,
      message: 'Service is running but PostgreSQL is currently unreachable.',
      status: 'degraded',
      database: 'disconnected',
      timestamp: new Date().toISOString(),
    });
  }
});

apiRouter.use('/auth', authRouter);
apiRouter.use('/users', userRouter);

export { apiRouter };
