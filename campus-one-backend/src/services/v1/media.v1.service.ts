import { z } from 'zod';
import { createPresignedMediaUploadUrl } from '../../config/s3.js';
import { ApiError } from '../../utils/ApiError.js';

export const MAX_UPLOAD_BYTES = 25 * 1024 * 1024; // 25 MB

export const presignUploadV1Schema = z.object({
  fileName: z.string().trim().min(1, 'fileName is required.').max(150),
  contentType: z.string().trim().min(3, 'contentType is required.').max(100),
  scope: z.string().trim().min(1).max(40).default('chat-media'),
  // Accepted for Android DTO compatibility; NEVER trusted by server
  bucket: z.string().trim().max(120).optional().default(''),
  fileSizeBytes: z.number().int().positive().max(MAX_UPLOAD_BYTES).optional(),
});

export type PresignUploadV1Input = z.infer<typeof presignUploadV1Schema>;

export interface AndroidPresignedUploadResponseDto {
  uploadUrl: string;
  objectKey: string;
  expiresInSeconds: number;
}

export async function generatePresignedUploadV1(
  userId: string,
  input: PresignUploadV1Input,
  presignFn: typeof createPresignedMediaUploadUrl = createPresignedMediaUploadUrl,
): Promise<AndroidPresignedUploadResponseDto> {
  if (input.fileSizeBytes !== undefined && input.fileSizeBytes > MAX_UPLOAD_BYTES) {
    throw ApiError.badRequest('File size exceeds maximum limit of 25 MB.', 'FILE_TOO_LARGE');
  }

  // Always ignore client-supplied `bucket` and sign using server-configured AWS_S3_MEDIA_BUCKET
  const result = await presignFn({
    userId,
    fileName: input.fileName,
    contentType: input.contentType,
    scope: input.scope,
  });

  return {
    uploadUrl: result.uploadUrl,
    objectKey: result.objectKey,
    expiresInSeconds: result.expiresInSeconds,
  };
}
