import { SubscriptionTier } from '@prisma/client';

/** Payload yang disimpan di dalam JWT (access maupun refresh). */
export interface JwtPayload {
  sub: string; // user id
  email: string;
}

/** Objek user yang di-attach ke request.user oleh JwtStrategy. */
export interface AuthUser {
  id: string;
  email: string;
  name: string;
  subscriptionTier: SubscriptionTier;
}

export interface AuthTokens {
  accessToken: string;
  refreshToken: string;
}

/** Kunci Redis untuk hash refresh token yang masih berlaku. */
export const refreshKey = (userId: string) => `refresh:${userId}`;
