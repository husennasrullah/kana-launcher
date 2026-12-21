import { CanActivate, ExecutionContext, ForbiddenException, Injectable } from '@nestjs/common';
import { Reflector } from '@nestjs/core';
import { SubscriptionTier } from '@prisma/client';
import { REQUIRED_TIERS_KEY } from './require-tier.decorator';

/**
 * Menolak (403) user yang tier-nya tidak termasuk @RequireTier(...).
 * Harus dipasang SETELAH JwtAuthGuard: UseGuards(JwtAuthGuard, SubscriptionGuard).
 * request.user.subscriptionTier sudah memperhitungkan masa aktif (lihat JwtStrategy).
 */
@Injectable()
export class SubscriptionGuard implements CanActivate {
  constructor(private readonly reflector: Reflector) {}

  canActivate(context: ExecutionContext): boolean {
    const required = this.reflector.getAllAndOverride<SubscriptionTier[] | undefined>(
      REQUIRED_TIERS_KEY,
      [context.getHandler(), context.getClass()],
    );
    if (!required || required.length === 0) return true;

    const tier: SubscriptionTier | undefined = context.switchToHttp().getRequest().user?.subscriptionTier;
    if (!tier || !required.includes(tier)) {
      throw new ForbiddenException('Fitur ini membutuhkan paket berbayar. Upgrade paket Anda.');
    }
    return true;
  }
}
