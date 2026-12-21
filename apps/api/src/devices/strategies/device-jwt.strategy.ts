import { Injectable, UnauthorizedException } from '@nestjs/common';
import { ConfigService } from '@nestjs/config';
import { PassportStrategy } from '@nestjs/passport';
import { ExtractJwt, Strategy } from 'passport-jwt';
import { PrismaService } from '../../common/prisma/prisma.service';
import { DevicePayload, DeviceUser } from '../devices.types';

@Injectable()
export class DeviceJwtStrategy extends PassportStrategy(Strategy, 'device-jwt') {
  constructor(
    config: ConfigService,
    private readonly prisma: PrismaService,
  ) {
    super({
      jwtFromRequest: ExtractJwt.fromAuthHeaderAsBearerToken(),
      ignoreExpiration: false,
      secretOrKey: config.getOrThrow<string>('JWT_DEVICE_SECRET'),
    });
  }

  /**
   * Device token berumur panjang, jadi status device dicek ke DB di setiap
   * request: device yang sudah dihapus orang tua (isActive=false) langsung ditolak.
   */
  async validate(payload: DevicePayload): Promise<DeviceUser> {
    if (payload.type !== 'device') {
      throw new UnauthorizedException('Token device tidak valid');
    }

    const device = await this.prisma.childDevice.findUnique({
      where: { id: payload.sub },
      select: { id: true, parentUserId: true, isActive: true },
    });

    if (!device || !device.isActive) {
      throw new UnauthorizedException('Device tidak aktif');
    }

    return { deviceId: device.id, parentUserId: device.parentUserId };
  }
}
