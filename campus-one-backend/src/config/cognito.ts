import dns from 'node:dns';
dns.setDefaultResultOrder('ipv4first');

import {
  AdminCreateUserCommand,
  CognitoIdentityProviderClient,
  GetUserCommand,
  InitiateAuthCommand,
  RespondToAuthChallengeCommand,
} from '@aws-sdk/client-cognito-identity-provider';
import { CognitoJwtVerifier } from 'aws-jwt-verify';
import { SimpleJwksCache } from 'aws-jwt-verify/jwk';
import { SimpleJsonFetcher } from 'aws-jwt-verify/https';
import type { VerifiedCognitoClaims } from '../types/express.js';
import { ApiError } from '../utils/ApiError.js';
import { normalizeEmail } from '../utils/emailValidation.js';
import { getConfig } from './env.js';

let idTokenVerifier: ReturnType<typeof CognitoJwtVerifier.create> | null = null;
let accessTokenVerifier: ReturnType<typeof CognitoJwtVerifier.create> | null = null;
let cognitoIdpClient: CognitoIdentityProviderClient | null = null;

function createJwksCacheWithTimeout() {
  return new SimpleJwksCache({
    fetcher: new SimpleJsonFetcher({
      defaultRequestOptions: {
        responseTimeout: 10000,
      },
    }),
  });
}

export function getCognitoIdpClient(): CognitoIdentityProviderClient {
  if (!cognitoIdpClient) {
    const config = getConfig();
    cognitoIdpClient = new CognitoIdentityProviderClient({
      region: config.awsRegion,
    });
  }
  return cognitoIdpClient;
}

export function getVerifiers() {
  const config = getConfig();
  if (!idTokenVerifier) {
    idTokenVerifier = CognitoJwtVerifier.create(
      {
        userPoolId: config.cognitoUserPoolId,
        tokenUse: 'id',
        clientId: config.cognitoClientId,
      },
      {
        jwksCache: createJwksCacheWithTimeout(),
      },
    );
  }
  if (!accessTokenVerifier) {
    accessTokenVerifier = CognitoJwtVerifier.create(
      {
        userPoolId: config.cognitoUserPoolId,
        tokenUse: 'access',
        clientId: config.cognitoClientId,
      },
      {
        jwksCache: createJwksCacheWithTimeout(),
      },
    );
  }
  return {
    idTokenVerifier,
    accessTokenVerifier,
    cognitoIdpClient: getCognitoIdpClient(),
  };
}

function extractCognitoGroups(rawGroups: unknown): string[] {
  if (!Array.isArray(rawGroups)) return [];
  return rawGroups.filter((item): item is string => typeof item === 'string');
}

export interface CognitoOtpChallengeResult {
  challengeName: string;
  session: string;
}

export interface CognitoOtpTokensResult {
  accessToken: string;
  idToken: string;
  refreshToken: string;
  expiresInSeconds: number;
}

async function ensureCognitoUserExists(
  email: string,
  client: CognitoIdentityProviderClient,
  userPoolId: string,
): Promise<void> {
  try {
    await client.send(
      new AdminCreateUserCommand({
        UserPoolId: userPoolId,
        Username: email,
        MessageAction: 'SUPPRESS',
        UserAttributes: [
          { Name: 'email', Value: email },
          { Name: 'email_verified', Value: 'true' },
          { Name: 'name', Value: email.split('@')[0] || 'MITS User' },
        ],
      }),
    );
  } catch (err) {
    const name = err instanceof Error ? err.name : '';
    if (name !== 'UsernameExistsException') {
      console.error('AdminCreateUserCommand warning:', err);
    }
  }
}

export async function initiateCognitoEmailOtp(
  normalizedEmail: string,
  client: CognitoIdentityProviderClient = getCognitoIdpClient(),
): Promise<CognitoOtpChallengeResult> {
  const config = getConfig();

  await ensureCognitoUserExists(normalizedEmail, client, config.cognitoUserPoolId);

  try {
    const response = await client.send(
      new InitiateAuthCommand({
        AuthFlow: 'USER_AUTH',
        ClientId: config.cognitoClientId,
        AuthParameters: {
          USERNAME: normalizedEmail,
          PREFERRED_CHALLENGE: 'EMAIL_OTP',
        },
      }),
    );

    if (!response.Session) {
      throw ApiError.badGateway(
        'AWS Cognito did not return an authentication session.',
        'COGNITO_SESSION_MISSING',
      );
    }

    return {
      challengeName: response.ChallengeName ?? 'EMAIL_OTP',
      session: response.Session,
    };
  } catch (error) {
    console.error('Cognito InitiateAuth Error:', error);
    if (error instanceof ApiError) throw error;
    const errName = error instanceof Error ? error.name : 'CognitoError';
    const errMsg = error instanceof Error ? error.message : 'Unable to initiate AWS Cognito email verification.';

    if (errName === 'TooManyRequestsException' || errName === 'LimitExceededException') {
      throw ApiError.badRequest(
        'Too many OTP requests to AWS Cognito. Please wait before retrying.',
        'COGNITO_RATE_LIMIT',
      );
    }
    throw ApiError.unauthorized(errMsg, 'COGNITO_INITIATE_FAILED');
  }
}

export async function respondToCognitoEmailOtp(
  params: { email: string; otpCode: string; session: string },
  client: CognitoIdentityProviderClient = getCognitoIdpClient(),
): Promise<CognitoOtpTokensResult> {
  const config = getConfig();
  try {
    const response = await client.send(
      new RespondToAuthChallengeCommand({
        ChallengeName: 'EMAIL_OTP',
        ClientId: config.cognitoClientId,
        Session: params.session,
        ChallengeResponses: {
          USERNAME: normalizeEmail(params.email),
          EMAIL_OTP_CODE: params.otpCode.trim(),
        },
      }),
    );

    const authResult = response.AuthenticationResult;
    if (!authResult?.AccessToken) {
      throw ApiError.unauthorized(
        'Invalid or incomplete Cognito OTP verification.',
        'COGNITO_AUTH_INCOMPLETE',
      );
    }

    return {
      accessToken: authResult.AccessToken,
      idToken: authResult.IdToken ?? '',
      refreshToken: authResult.RefreshToken ?? '',
      expiresInSeconds: authResult.ExpiresIn ?? 3600,
    };
  } catch (error) {
    if (error instanceof ApiError) throw error;
    const errName = error instanceof Error ? error.name : 'CognitoError';
    if (errName === 'CodeMismatchException' || errName === 'NotAuthorizedException') {
      throw ApiError.unauthorized('Invalid or expired verification code.', 'INVALID_OTP_CODE');
    }
    if (errName === 'ExpiredCodeException') {
      throw ApiError.unauthorized('Verification code has expired. Request a new code.', 'EXPIRED_OTP_CODE');
    }
    throw ApiError.unauthorized('AWS Cognito verification failed.', 'COGNITO_VERIFY_FAILED');
  }
}

export async function verifyCognitoJwt(bearerToken: string): Promise<VerifiedCognitoClaims> {
  const token = bearerToken.trim();
  if (!token) {
    throw ApiError.unauthorized('Missing Cognito bearer token.', 'MISSING_TOKEN');
  }

  const { idTokenVerifier: idVerifier, accessTokenVerifier: accessVerifier, cognitoIdpClient: idp } =
    getVerifiers();

  try {
    const payload = await idVerifier.verify(token);
    const rawEmail = typeof payload.email === 'string' ? payload.email : '';
    const emailVerified = payload.email_verified === true;

    if (!rawEmail) {
      throw ApiError.unauthorized('Verified email claim missing from Cognito ID token.', 'MISSING_EMAIL_CLAIM');
    }

    return {
      sub: payload.sub,
      email: normalizeEmail(rawEmail),
      emailVerified,
      tokenUse: 'id',
      cognitoGroups: extractCognitoGroups(payload['cognito:groups']),
    };
  } catch (idError) {
    if (idError instanceof ApiError) {
      throw idError;
    }
  }

  try {
    const accessPayload = await accessVerifier.verify(token);
    const userRes = await idp.send(new GetUserCommand({ AccessToken: token }));
    const attributes = userRes.UserAttributes ?? [];
    const emailAttr = attributes.find((attr) => attr.Name === 'email')?.Value ?? '';
    const verifiedAttr = attributes.find((attr) => attr.Name === 'email_verified')?.Value === 'true';

    if (!emailAttr) {
      throw ApiError.unauthorized('Email attribute missing in Cognito user record.', 'MISSING_EMAIL_CLAIM');
    }

    return {
      sub: accessPayload.sub,
      email: normalizeEmail(emailAttr),
      emailVerified: verifiedAttr,
      tokenUse: 'access',
      cognitoGroups: extractCognitoGroups(accessPayload['cognito:groups']),
    };
  } catch (accessError) {
    console.error('Access Token Error:', accessError);
    if (accessError instanceof ApiError) {
      throw accessError;
    }
    throw ApiError.unauthorized('Invalid or expired AWS Cognito token.', 'INVALID_TOKEN');
  }
}