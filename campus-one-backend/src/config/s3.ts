import crypto from 'node:crypto';
import path from 'node:path';
import { PutObjectCommand, S3Client } from '@aws-sdk/client-s3';
import { getSignedUrl } from '@aws-sdk/s3-request-presigner';
import { ApiError } from '../utils/ApiError.js';
import { getConfig } from './env.js';

let s3ClientInstance: S3Client | null = null;

export function getS3Client(): S3Client {
  if (!s3ClientInstance) {
    const config = getConfig();
    // Uses AWS IAM role or default credential provider chain (never hardcode keys)
    s3ClientInstance = new S3Client({ region: config.awsRegion });
  }
  return s3ClientInstance;
}

export const ALLOWED_S3_SCOPES = new Set(['chat-media', 'avatars', 'updates', 'communities']);

const MIME_TO_EXTENSIONS: Record<string, { canonical: string; allowed: string[] }> = {
  'image/jpeg': { canonical: '.jpg', allowed: ['.jpg', '.jpeg'] },
  'image/png': { canonical: '.png', allowed: ['.png'] },
  'image/webp': { canonical: '.webp', allowed: ['.webp'] },
  'application/pdf': { canonical: '.pdf', allowed: ['.pdf'] },
  'audio/mp4': { canonical: '.m4a', allowed: ['.m4a', '.mp4'] },
  'audio/m4a': { canonical: '.m4a', allowed: ['.m4a', '.mp4'] },
  'audio/x-m4a': { canonical: '.m4a', allowed: ['.m4a', '.mp4'] },
  'audio/mpeg': { canonical: '.mp3', allowed: ['.mp3'] },
  'audio/aac': { canonical: '.aac', allowed: ['.aac', '.m4a'] },
  'audio/ogg': { canonical: '.ogg', allowed: ['.ogg', '.opus'] },
  'audio/wav': { canonical: '.wav', allowed: ['.wav'] },
  'video/mp4': { canonical: '.mp4', allowed: ['.mp4'] },
};

export interface PresignedUploadResult {
  uploadUrl: string;
  objectKey: string;
  bucket: string;
  expiresInSeconds: number;
}

export type SignedUrlGenerator = (
  client: S3Client,
  command: PutObjectCommand,
  options: { expiresIn: number },
) => Promise<string>;

export function buildSafeS3ObjectKey(params: {
  userId: string;
  fileName: string;
  contentType: string;
  scope: string;
}): string {
  const normalizedScope = params.scope.trim().toLowerCase();
  if (!ALLOWED_S3_SCOPES.has(normalizedScope)) {
    throw ApiError.badRequest(
      `Invalid upload scope '${params.scope}'. Allowed scopes: chat-media, avatars, updates, communities.`,
      'INVALID_UPLOAD_SCOPE',
    );
  }

  const normalizedMime = params.contentType.split(';')[0]?.trim().toLowerCase() ?? '';
  const mimeRule = MIME_TO_EXTENSIONS[normalizedMime];
  if (!mimeRule) {
    throw ApiError.badRequest(
      `Unsupported media content type '${params.contentType}'.`,
      'UNSUPPORTED_MEDIA_TYPE',
    );
  }

  const rawTrimmed = params.fileName.trim();
  if (rawTrimmed.includes('..') || rawTrimmed.includes('/') || rawTrimmed.includes('\\')) {
    throw ApiError.badRequest('File name contains invalid path characters.', 'INVALID_FILE_NAME');
  }

  const base = path.posix
    .basename(rawTrimmed)
    .replace(/[^a-zA-Z0-9._-]/g, '_')
    .replace(/^\.+/, '')
    .slice(0, 90);

  if (!base) {
    throw ApiError.badRequest('Invalid file name.', 'INVALID_FILE_NAME');
  }

  const ext = path.posix.extname(base).toLowerCase();
  let finalFileName = base;
  if (ext) {
    if (!mimeRule.allowed.includes(ext)) {
      throw ApiError.badRequest(
        `File extension '${ext}' does not match content type '${normalizedMime}'.`,
        'FILE_EXTENSION_MISMATCH',
      );
    }
  } else {
    finalFileName = `${base}${mimeRule.canonical}`;
  }

  return `${normalizedScope}/${params.userId}/${crypto.randomUUID()}-${finalFileName}`;
}

export async function createPresignedMediaUploadUrl(
  params: {
    userId: string;
    fileName: string;
    contentType: string;
    scope: string;
    maxFileSizeBytes?: number;
  },
  deps?: {
    s3Client?: S3Client;
    signUrl?: SignedUrlGenerator;
  },
): Promise<PresignedUploadResult> {
  const config = getConfig();
  const normalizedMime = params.contentType.split(';')[0]?.trim().toLowerCase() ?? '';
  const objectKey = buildSafeS3ObjectKey({
    userId: params.userId,
    fileName: params.fileName,
    contentType: normalizedMime,
    scope: params.scope,
  });

  const expiresInSeconds = 300;

  const command = new PutObjectCommand({
    Bucket: config.s3MediaBucket,
    Key: objectKey,
    ContentType: normalizedMime,
  });

  const client = deps?.s3Client ?? getS3Client();
  const signer = deps?.signUrl ?? getSignedUrl;
  const uploadUrl = await signer(client, command, { expiresIn: expiresInSeconds });

  return {
    uploadUrl,
    objectKey,
    bucket: config.s3MediaBucket,
    expiresInSeconds,
  };
}
