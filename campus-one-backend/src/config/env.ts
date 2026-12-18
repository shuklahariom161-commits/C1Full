import dotenv from 'dotenv';
import { z } from 'zod';
import { normalizeEmail } from '../utils/emailValidation.js';

dotenv.config();

const envSchema = z.object({
  PORT: z.coerce.number().int().min(1).max(65535).default(5000),
  NODE_ENV: z.enum(['development', 'test', 'production']).default('development'),
  DATABASE_URL: z
    .string()
    .min(1, 'DATABASE_URL is required')
    .refine(
      (val) => val.startsWith('postgresql://') || val.startsWith('postgres://'),
      'DATABASE_URL must be a PostgreSQL connection URI',
    ),
  AWS_REGION: z.string().min(1).default('ap-southeast-2'),
  AWS_COGNITO_USER_POOL_ID: z.string().min(1, 'AWS_COGNITO_USER_POOL_ID is required'),
  AWS_COGNITO_CLIENT_ID: z.string().min(1, 'AWS_COGNITO_CLIENT_ID is required'),
  AWS_S3_MEDIA_BUCKET: z.string().min(1, 'AWS_S3_MEDIA_BUCKET is required'),
  CORS_ALLOWED_ORIGINS: z.string().default('http://localhost:3000,http://10.0.2.2:5000'),
  ADMIN_ALLOWLIST_EMAILS: z.string().default(''),
  FACULTY_ALLOWLIST_EMAILS: z.string().default(''),
  ALUMNI_ALLOWLIST_EMAILS: z.string().default(''),
});

function parseEmailList(raw: string): Set<string> {
  return new Set(
    raw
      .split(',')
      .map((item) => normalizeEmail(item))
      .filter((item) => item.length > 0),
  );
}

function parseOrigins(raw: string): string[] {
  return raw
    .split(',')
    .map((origin) => origin.trim())
    .filter((origin) => origin.length > 0 && origin !== '*');
}

export interface AppConfig {
  port: number;
  nodeEnv: 'development' | 'test' | 'production';
  isProduction: boolean;
  databaseUrl: string;
  awsRegion: string;
  cognitoUserPoolId: string;
  cognitoClientId: string;
  s3MediaBucket: string;
  corsAllowedOrigins: string[];
  adminAllowlistEmails: Set<string>;
  facultyAllowlistEmails: Set<string>;
  alumniAllowlistEmails: Set<string>;
}

export function loadConfig(source: NodeJS.ProcessEnv = process.env): AppConfig {
  const parsed = envSchema.safeParse(source);
  if (!parsed.success) {
    const details = parsed.error.issues
      .map((issue) => `${issue.path.join('.')}: ${issue.message}`)
      .join('; ');
    throw new Error(`Invalid environment configuration: ${details}`);
  }

  const data = parsed.data;
  return {
    port: data.PORT,
    nodeEnv: data.NODE_ENV,
    isProduction: data.NODE_ENV === 'production',
    databaseUrl: data.DATABASE_URL,
    awsRegion: data.AWS_REGION,
    cognitoUserPoolId: data.AWS_COGNITO_USER_POOL_ID,
    cognitoClientId: data.AWS_COGNITO_CLIENT_ID,
    s3MediaBucket: data.AWS_S3_MEDIA_BUCKET,
    corsAllowedOrigins: parseOrigins(data.CORS_ALLOWED_ORIGINS),
    adminAllowlistEmails: parseEmailList(data.ADMIN_ALLOWLIST_EMAILS),
    facultyAllowlistEmails: parseEmailList(data.FACULTY_ALLOWLIST_EMAILS),
    alumniAllowlistEmails: parseEmailList(data.ALUMNI_ALLOWLIST_EMAILS),
  };
}

let cachedConfig: AppConfig | null = null;

export function getConfig(): AppConfig {
  if (!cachedConfig) {
    cachedConfig = loadConfig();
  }
  return cachedConfig;
}
