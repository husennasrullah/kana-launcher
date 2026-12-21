import { Injectable, UnauthorizedException } from '@nestjs/common';
import { ConfigService } from '@nestjs/config';
import { PassportStrategy } from '@nestjs/passport';
import { ExtractJwt, Strategy } from 'passport-jwt';
import { PrismaService } from '../../common/prisma/prisma.service';
import { effectiveTier } from '../../subscriptions/subscription-logic';
import { AuthUser, JwtPayload } from '../auth.types';

@Injectable()
export class JwtStrategy extends PassportStrategy(Strategy, 'jwt') {
  constructor(
    config: ConfigService,
    private readonly prisma: PrismaService,
  ) {
    super({
      jwtFromRequest: ExtractJwt.fromAuthHeaderAsBearerToken(),
      ignoreExpiration: false,
      secretOrKey: config.getOrThrow<string>('JWT_SECRET'),
    });
  }

  /**
   * Dipanggil setelah signature + expiry valid.
   * User dimuat dari DB agar subscriptionTier selalu terbaru
   * (penting untuk SubscriptionGuard di sub-task berikutnya).
   */
  async validate(payload: JwtPayload): Promise<AuthUser> {
    const user = await this.prisma.user.findUnique({
      where: { id: payload.sub },
      select: {
        id: true,
        email: true,
        name: true,
        subscriptionTier: true,
        subscriptionExpiresAt: true,
      },
    });

    if (!user) {
      throw new UnauthorizedException('User tidak ditemukan');
    }

    // Paket yang masa aktifnya sudah lewat dianggap FREE walau cron belum menurunkannya
    return {
      id: user.id,
      email: user.email,
      name: user.name,
      subscriptionTier: effectiveTier(user.subscriptionTier, user.subscriptionExpiresAt, new Date()),
    };
  }
}
