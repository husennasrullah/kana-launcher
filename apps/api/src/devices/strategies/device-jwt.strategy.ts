import { Injectable, UnauthorizedException } from '@nestjs/common';
import { ConfigService } from '@nestjs/config';
import { PassportStrategy } from '@nestjs/passport';
import { ExtractJwt, Strategy } from 'passport-jwt';
import { PrismaService } from '../../common/prisma/prisma.service';
import { DevicePayload, DeviceUser } from '../devices.types';

/** Kontrak dengan Kana Launcher (`KidsRepository`): jangan diubah tanpa memperbarui aplikasinya. */
export const DEVICE_REMOVED = 'DEVICE_REMOVED';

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
      select: { id: true, parentUserId: true, isActive: true, fetchCommands: true },
    });

    if (!device) {
      const removed = await this.prisma.removedDevice.findUnique({ where: { id: payload.sub } });
      if (!removed) throw new UnauthorizedException('Device tidak dikenal');
    }
    if (!device?.isActive) {
      // Satu-satunya 401 yang membuat Kana Launcher melepas perlindungan dan menghapus PIN.
      throw new UnauthorizedException({ message: 'Device sudah dihapus orang tua', code: DEVICE_REMOVED });
    }

    return { deviceId: device.id, parentUserId: device.parentUserId, fetchCommands: device.fetchCommands };
  }
}
