import { SetMetadata } from '@nestjs/common';
import { SubscriptionTier } from '@prisma/client';

export const REQUIRED_TIERS_KEY = 'requiredTiers';

/** Pakai bersama JwtAuthGuard + SubscriptionGuard: @RequireTier('PREMIUM', 'FAMILY') */
export const RequireTier = (...tiers: SubscriptionTier[]) => SetMetadata(REQUIRED_TIERS_KEY, tiers);
