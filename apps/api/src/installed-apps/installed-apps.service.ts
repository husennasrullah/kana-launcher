import { Injectable } from '@nestjs/common';
import { PrismaService } from '../common/prisma/prisma.service';
import { DevicesService } from '../devices/devices.service';
import { SyncInstalledAppsDto } from './installed-apps.dto';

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
    return { syncedAt: now, count: dto.apps.length };
  }

  async list(userId: string, deviceId: string) {
    await this.devices.findOwnedActiveDevice(userId, deviceId);
    const device = await this.prisma.childDevice.findUniqueOrThrow({
      where: { id: deviceId }, select: { installedApps: true, installedAppsSyncedAt: true },
    });
    return { apps: device.installedApps ?? [], syncedAt: device.installedAppsSyncedAt };
  }
}
