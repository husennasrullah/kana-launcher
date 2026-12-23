import { Injectable } from '@nestjs/common';
import { PrismaService } from '../common/prisma/prisma.service';
import { DevicesService } from '../devices/devices.service';
import { SyncAppIconsDto, SyncInstalledAppsDto } from './installed-apps.dto';

@Injectable()
export class InstalledAppsService {
  constructor(private readonly prisma: PrismaService, private readonly devices: DevicesService) {}

  async sync(deviceId: string, dto: SyncInstalledAppsDto) {
    // Atomic full snapshot: removed apps disappear too; whitelist choices are preserved.
    const now = new Date();
    await this.prisma.childDevice.update({
      where: { id: deviceId },
      data: { installedApps: dto.apps.map(app => ({ packageName: app.packageName, appName: app.appName })), installedAppsSyncedAt: now, lastSeenAt: now },
    });
    const packages = dto.apps.map(app => app.packageName);
    await this.prisma.appIcon.deleteMany({ where: { childDeviceId: deviceId, packageName: { notIn: packages } } });
    const stored = await this.prisma.appIcon.findMany({ where: { childDeviceId: deviceId }, select: { packageName: true } });
    const known = new Set(stored.map(icon => icon.packageName));
    return { syncedAt: now, count: packages.length, missingIcons: packages.filter(name => !known.has(name)) };
  }

  /** Hanya aplikasi yang ada di daftar terakhir yang disimpan, jadi jumlah ikon ikut terbatas. */
  async syncIcons(deviceId: string, dto: SyncAppIconsDto) {
    const device = await this.prisma.childDevice.findUniqueOrThrow({ where: { id: deviceId }, select: { installedApps: true } });
    const installed = new Set(((device.installedApps ?? []) as unknown as { packageName: string }[]).map(app => app.packageName));
    const icons = dto.icons.filter(icon => installed.has(icon.packageName));
    await this.prisma.$transaction(icons.map(({ packageName, data }) => this.prisma.appIcon.upsert({
      where: { childDeviceId_packageName: { childDeviceId: deviceId, packageName } },
      create: { childDeviceId: deviceId, packageName, data },
      update: { data },
    })));
    return { count: icons.length };
  }

  async list(userId: string, deviceId: string) {
    await this.devices.findOwnedActiveDevice(userId, deviceId);
    const device = await this.prisma.childDevice.findUniqueOrThrow({
      where: { id: deviceId }, select: { installedApps: true, installedAppsSyncedAt: true, appIcons: { select: { packageName: true, data: true } } },
    });
    const icons = new Map(device.appIcons.map(icon => [icon.packageName, icon.data]));
    const apps = (device.installedApps ?? []) as unknown as { packageName: string; appName: string }[];
    return { apps: apps.map(app => ({ ...app, icon: icons.get(app.packageName) ?? null })), syncedAt: device.installedAppsSyncedAt };
  }
}
