import { Injectable } from '@nestjs/common';
import { PrismaService } from '../common/prisma/prisma.service';
import { RedisService } from '../common/redis/redis.service';
import { FcmService } from './fcm.service';

/** Satu jenis notifikasi per device hanya dikirim sekali dalam jendela ini. */
const THROTTLE_SECONDS = 10 * 60;

@Injectable()
export class NotificationsService {
  constructor(
    private readonly prisma: PrismaService,
    private readonly redis: RedisService,
    private readonly fcm: FcmService,
  ) {}

  async registerParentToken(userId: string, fcmToken: string): Promise<void> {
    await this.prisma.user.update({ where: { id: userId }, data: { fcmToken } });
  }

  /** Daily limit habis. Dikirim sekali per device per hari (key memuat tanggal lokal). */
  async notifyDailyLimitReached(deviceId: string, localDate: string): Promise<void> {
    const isFirst = await this.redis.setIfAbsent(
      `notif:limit:${deviceId}:${localDate}`,
      '1',
      26 * 60 * 60,
    );
    if (!isFirst) return;

    const device = await this.loadDevice(deviceId);
    if (!device) return;

    await this.sendToParent(
      device.parentUserId,
      device.parent.fcmToken,
      'Waktu layar habis',
      `Waktu layar ${device.deviceName} hari ini sudah habis.`,
      { type: 'DAILY_LIMIT_REACHED', deviceId },
    );
  }

  /** Anak mencoba membuka app yang diblokir. Di-throttle agar orang tua tidak kebanjiran. */
  async notifyBlockedAppAttempt(deviceId: string, packageName: string): Promise<void> {
    const isFirst = await this.redis.setIfAbsent(
      `notif:blocked:${deviceId}:${packageName}`,
      '1',
      THROTTLE_SECONDS,
    );
    if (!isFirst) return;

    const device = await this.loadDevice(deviceId);
    if (!device) return;

    await this.sendToParent(
      device.parentUserId,
      device.parent.fcmToken,
      'App diblokir dibuka',
      `${device.deviceName} mencoba membuka ${packageName}.`,
      { type: 'BLOCKED_APP_ATTEMPT', deviceId, packageName },
    );
  }

  private loadDevice(deviceId: string) {
    return this.prisma.childDevice.findFirst({
      where: { id: deviceId, isActive: true },
      select: {
        deviceName: true,
        parentUserId: true,
        parent: { select: { fcmToken: true } },
      },
    });
  }

  private async sendToParent(
    userId: string,
    token: string | null,
    title: string,
    body: string,
    data: Record<string, string>,
  ): Promise<void> {
    if (!token) return;
    const result = await this.fcm.sendNotification(token, title, body, data);
    if (result.tokenInvalid) {
      await this.prisma.user.updateMany({
        where: { id: userId, fcmToken: token },
        data: { fcmToken: null },
      });
    }
  }
}
