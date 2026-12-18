import type { User, UserRole } from '@prisma/client';

export interface VerifiedCognitoClaims {
  sub: string;
  email: string;
  emailVerified: boolean;
  tokenUse: 'id' | 'access';
  cognitoGroups: string[];
}

export type SafeUserProfile = Omit<User, never> & {
  role: UserRole;
};

declare global {
  namespace Express {
    interface Request {
      auth?: VerifiedCognitoClaims;
      currentUser?: User;
    }
  }
}

export {};
