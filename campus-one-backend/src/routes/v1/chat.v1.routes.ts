import { Router } from 'express';
import {
  createChatV1Controller,
  getChatMessagesV1Controller,
  getChatsV1Controller,
  markMessageReadV1Controller,
  sendMessageV1Controller,
} from '../../controllers/v1/chat.v1.controller.js';
import { authenticate } from '../../middleware/authenticate.js';
import { requireActiveUser } from '../../middleware/authorize.js';
import { validateBody } from '../../middleware/validateRequest.js';
import { createChatV1Schema, sendMessageV1Schema } from '../../services/v1/chat.v1.service.js';

const chatV1Router = Router();

chatV1Router.use(authenticate, requireActiveUser);

chatV1Router.get('/', getChatsV1Controller);
chatV1Router.post('/', validateBody(createChatV1Schema), createChatV1Controller);
chatV1Router.get('/:chatId/messages', getChatMessagesV1Controller);
chatV1Router.post('/:chatId/messages', validateBody(sendMessageV1Schema), sendMessageV1Controller);
chatV1Router.post('/:chatId/messages/:messageId/read', markMessageReadV1Controller);

export { chatV1Router };
