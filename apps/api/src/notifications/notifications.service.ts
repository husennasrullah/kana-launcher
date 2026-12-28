import {activeFamily} from '../family/access';
import { Injectable } from '@nestjs/common';
import { Prisma } from '@prisma/client';
import { PrismaService } from '../common/prisma/prisma.service';
import { RedisService } from '../common/redis/redis.service';
import { FcmService } from './fcm.service';

/** Satu jenis notifikasi per device hanya dikirim sekali dalam jendela ini. */
const THROTTLE_SECONDS = 10 * 60;

const BLOCKED_TITLE = 'Aplikasi diblokir';

function appNames(snapshot: Prisma.JsonValue) {
  const names = new Map<string, string>();
  if (!Array.isArray(snapshot)) return names;
  for (const app of snapshot) {
    if (!app || typeof app !== 'object' || Array.isArray(app)) continue;
    const { packageName, appName } = app;
    if (typeof packageName === 'string' && typeof appName === 'string' && appName.trim() && appName.trim() !== packageName) {
      names.set(packageName, appName.trim());
    }
  }
  return names;
}

function blockedBody(child: string, appName?: string) {
  return `${child} mencoba membuka ${appName ?? 'aplikasi yang diblokir'}.`;
}

@Injectable()
export class NotificationsService {
  constructor(
    private readonly prisma: PrismaService,
    private readonly redis: RedisService,
    private readonly fcm: FcmService,
  ) {}

  async list(userId: string) {
    const items = await this.prisma.parentNotification.findMany({
      where: { device: { parentUserId: userId, isActive: true } },
      select: { id: true, childDeviceId: true, type: true, title: true, body: true, createdAt: true },
      orderBy: [{ createdAt: 'desc' }, { id: 'desc' }],
      take: 50,
    });

    // Older entries only contain the package in the rendered body. Resolve once per device.
    const legacy = items.filter(item => item.type === 'BLOCKED_APP_ATTEMPT' && item.title === 'App diblokir dibuka');
    if (!legacy.length) return items;
    const devices = await this.prisma.childDevice.findMany({
      where: { parentUserId: userId, isActive: true, id: { in: [...new Set(legacy.map(item => item.childDeviceId))] } },
      select: { id: true, installedApps: true },
    });
    const names = new Map(devices.map(device => [device.id, appNames(device.installedApps)]));
    for (const item of legacy) {
      const match = /^(.+) mencoba membuka ([A-Za-z0-9_.]+)\.$/.exec(item.body);
      if (!match) continue;
      item.title = BLOCKED_TITLE;
      item.body = blockedBody(match[1], names.get(item.childDeviceId)?.get(match[2]));
    }
    return items;
  }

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
      BLOCKED_TITLE,
      blockedBody(device.deviceName, appNames(device.installedApps).get(packageName)),
      { type: 'BLOCKED_APP_ATTEMPT', deviceId, packageName },
    );
  }

  /** Anak menekan "Minta Izin ke Ayah/Bunda". Di-throttle supaya tombolnya tidak bisa dipakai spam. */
  async notifyTimeRequest(deviceId: string): Promise<void> {
    const isFirst = await this.redis.setIfAbsent(
      `notif:request-time:${deviceId}`,
      '1',
      THROTTLE_SECONDS,
    );
    if (!isFirst) return;

    const device = await this.loadDevice(deviceId);
    if (!device) return;

    await this.sendToParent(
      device.parentUserId,
      device.parent.fcmToken,
      'Minta tambahan waktu',
      `${device.deviceName} minta izin menambah waktu layar.`,
      { type: 'TIME_REQUEST', deviceId },
    );
  }

  async notifyMission(deviceId: string) {
    const device = await this.loadDevice(deviceId);
    if (device) await this.sendToParent(
      device.parentUserId, device.parent.fcmToken, 'Misi menunggu persetujuan',
      `${device.deviceName} sudah menyelesaikan misi. Buka Misi di halaman anak.`,
      { type: 'MISSION_SUBMITTED', deviceId },
    );
  }

  private loadDevice(deviceId: string) {
    return this.prisma.childDevice.findFirst({
      where: { id: deviceId, isActive: true },
      select: {
        deviceName: true,
        installedApps: true,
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
    await this.prisma.parentNotification.create({
      data: { childDeviceId: data.deviceId, type: data.type, title, body },
    });
    const members = await this.prisma.deviceMember.findMany({
      where: { deviceId: data.deviceId, validUntil: { gt: new Date() }, device: { isActive: true, parent: activeFamily() } },
      select: { user: { select: { fcmToken: true } } },
    });
    for (const { user } of members) {
      if (user.fcmToken && user.fcmToken !== token) {
        await this.fcm.sendNotification(user.fcmToken, "Akses keluarga", "Ada kabar baru. Buka Akses keluarga untuk melihatnya.", { type: "FAMILY_UPDATE" });
      }
    }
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
