import { change } from '../family/access';
import { ConflictException, ForbiddenException, Injectable, NotFoundException } from '@nestjs/common';
import { Prisma } from '@prisma/client';
import { AuthUser } from '../auth/auth.types';
import { MAX_WHITELIST_APPS_BY_TIER } from '../common/constants/subscription-limits';
import { PrismaService } from '../common/prisma/prisma.service';
import { DevicesService } from '../devices/devices.service';
import { AddAppDto } from './dto/add-app.dto';
import { UpdateAppDto } from './dto/update-app.dto';

const APP_SELECT = {
  id: true,
  packageName: true,
  appName: true,
  appIconUrl: true,
  dailyLimitMinutes: true,
  isEnabled: true,
  category: true,
  createdAt: true,
} satisfies Prisma.WhitelistedAppSelect;

@Injectable()
export class WhitelistService {
  constructor(
    private readonly prisma: PrismaService,
    private readonly devices: DevicesService,
  ) {}

  /** Untuk Parent App. */
  async getApps(userId: string, deviceId: string) {
    await this.devices.readable(userId, deviceId);
    return this.listApps(deviceId);
  }

  /** Untuk Kana Launcher (device sudah terautentikasi, tanpa cek ownership). */
  listApps(deviceId: string) {
    return this.prisma.whitelistedApp.findMany({
      where: { childDeviceId: deviceId },
      select: APP_SELECT,
      orderBy: { createdAt: 'asc' },
    });
  }

  async addApp(user: AuthUser, deviceId: string, dto: AddAppDto) {
    try {
      return await change(this.prisma, user.id, deviceId, 'Menambah aplikasi', async (tx, { tier }) => {
        const max = MAX_WHITELIST_APPS_BY_TIER[tier];
        if (max !== null) {
          const count = await tx.whitelistedApp.count({
            where: { childDeviceId: deviceId },
          });
          if (count >= max) {
            throw new ForbiddenException(
              `Batas ${max} app untuk paket ${tier} sudah tercapai. Upgrade paket untuk menambah app.`,
            );
          }
        }

        return tx.whitelistedApp.create({
          data: {
            childDeviceId: deviceId,
            packageName: dto.packageName,
            appName: dto.appName,
            appIconUrl: dto.appIconUrl,
            dailyLimitMinutes: dto.dailyLimitMinutes,
            category: dto.category,
          },
          select: APP_SELECT,
        });
      });
    } catch (e) {
      // P2002 = unique (childDeviceId, packageName) bentrok
      if (e instanceof Prisma.PrismaClientKnownRequestError && e.code === 'P2002') {
        throw new ConflictException('Aplikasi ini sudah ada di daftar');
      }
      throw e;
    }
  }

  async updateApp(userId: string, deviceId: string, appId: string, dto: UpdateAppDto) {
    return change(this.prisma, userId, deviceId, 'Mengubah izin aplikasi', async (tx) => {
      // Field undefined diabaikan Prisma; null pada dailyLimitMinutes menghapus batas
      const result = await tx.whitelistedApp.updateMany({
        where: { id: appId, childDeviceId: deviceId },
        data: {
          isEnabled: dto.isEnabled,
          dailyLimitMinutes: dto.dailyLimitMinutes,
          category: dto.category,
        },
      });
      if (result.count === 0) {
        throw new NotFoundException('Aplikasi tidak ditemukan di daftar');
      }

      return tx.whitelistedApp.findUniqueOrThrow({
        where: { id: appId },
        select: APP_SELECT,
      });
    });
  }

  async removeApp(userId: string, deviceId: string, appId: string): Promise<void> {
    return change(this.prisma, userId, deviceId, 'Menghapus aplikasi', async (tx) => {
      const result = await tx.whitelistedApp.deleteMany({
        where: { id: appId, childDeviceId: deviceId },
      });
      if (result.count === 0) {
        throw new NotFoundException('Aplikasi tidak ditemukan di daftar');
      }
    });
  }
}
