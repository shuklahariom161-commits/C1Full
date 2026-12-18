import { Router } from 'express';
import {
  createCommunityV1Controller,
  getCommunitiesV1Controller,
  joinCommunityV1Controller,
} from '../../controllers/v1/community.v1.controller.js';
import { authenticate } from '../../middleware/authenticate.js';
import { requireActiveUser } from '../../middleware/authorize.js';
import { validateBody } from '../../middleware/validateRequest.js';
import { createCommunityV1Schema } from '../../services/v1/community.v1.service.js';

const communityV1Router = Router();

communityV1Router.use(authenticate, requireActiveUser);

communityV1Router.get('/', getCommunitiesV1Controller);
communityV1Router.post('/', validateBody(createCommunityV1Schema), createCommunityV1Controller);
communityV1Router.post('/:communityId/join', joinCommunityV1Controller);

export { communityV1Router };
