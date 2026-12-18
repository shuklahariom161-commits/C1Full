import type { NextFunction, Request, Response } from 'express';
import {
  communityIdParamSchema,
  createCommunityV1,
  createCommunityV1Schema,
  getCommunitiesV1,
  joinCommunityV1,
} from '../../services/v1/community.v1.service.js';
import { ApiError } from '../../utils/ApiError.js';

export async function getCommunitiesV1Controller(
  req: Request,
  res: Response,
  next: NextFunction,
): Promise<void> {
  try {
    if (!req.currentUser) {
      throw ApiError.unauthorized('Authentication required.', 'UNAUTHORIZED');
    }
    const communities = await getCommunitiesV1(req.currentUser);
    res.status(200).json(communities);
  } catch (error) {
    next(error);
  }
}

export async function joinCommunityV1Controller(
  req: Request,
  res: Response,
  next: NextFunction,
): Promise<void> {
  try {
    if (!req.currentUser) {
      throw ApiError.unauthorized('Authentication required.', 'UNAUTHORIZED');
    }
    const parsedParams = communityIdParamSchema.safeParse(req.params);
    if (!parsedParams.success) {
      throw ApiError.badRequest('Invalid communityId parameter.', 'INVALID_COMMUNITY_ID');
    }

    const updated = await joinCommunityV1(req.currentUser, parsedParams.data.communityId);
    res.status(200).json(updated);
  } catch (error) {
    next(error);
  }
}

export async function createCommunityV1Controller(
  req: Request,
  res: Response,
  next: NextFunction,
): Promise<void> {
  try {
    if (!req.currentUser) {
      throw ApiError.unauthorized('Authentication required.', 'UNAUTHORIZED');
    }
    const body = req.body as ReturnType<typeof createCommunityV1Schema.parse>;
    const created = await createCommunityV1(req.currentUser, body);
    res.status(201).json(created);
  } catch (error) {
    next(error);
  }
}
