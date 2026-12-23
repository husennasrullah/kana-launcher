import { plainToInstance } from 'class-transformer';
import { validate } from 'class-validator';
import { NotFoundException } from '@nestjs/common';
import { SyncAppIconsDto, SyncInstalledAppsDto } from './installed-apps.dto';
import { InstalledAppsService } from './installed-apps.service';

const app = { packageName: 'com.example.reader', appName: 'Reader' };

describe('Installed app inventory', () => {
  it('accepts an empty snapshot (all apps removed)', async () => {
    expect(await validate(plainToInstance(SyncInstalledAppsDto, { apps: [] }))).toHaveLength(0);
  });
  it.each([
    {}, { apps: null }, { apps: [{ packageName: 'invalid', appName: 'Name' }] },
    { apps: [{ ...app, appName: '' }] }, { apps: [app, app] }, { apps: [null] },
    { apps: Array.from({ length: 1001 }, (_, i) => ({ ...app, packageName: `com.example.app${i}` })) },
  ])('rejects malformed, duplicate or excessive snapshots', async (body) => {
    expect((await validate(plainToInstance(SyncInstalledAppsDto, body))).length).toBeGreaterThan(0);
  });
  it('replaces the full snapshot without changing whitelist selections', async () => {
    const prisma = {
      childDevice: { update: jest.fn().mockResolvedValue({}) },
      appIcon: { deleteMany: jest.fn(), findMany: jest.fn().mockResolvedValue([]) },
    };
    const service = new InstalledAppsService(prisma as never, {} as never);
    await service.sync('device-a', { apps: [app] });
    await service.sync('device-a', { apps: [] });
    expect(prisma.childDevice.update.mock.calls[1][0]).toEqual({
      where: { id: 'device-a' },
      data: { installedApps: [], installedAppsSyncedAt: expect.any(Date), lastSeenAt: expect.any(Date) },
    });
  });
  it('does not expose another parent device inventory', async () => {
    const prisma = { childDevice: { findUniqueOrThrow: jest.fn() } };
    const devices = { findOwnedActiveDevice: jest.fn().mockRejectedValue(new NotFoundException()) };
    const service = new InstalledAppsService(prisma as never, devices as never);
    await expect(service.list('other-parent', 'device-a')).rejects.toBeInstanceOf(NotFoundException);
    expect(prisma.childDevice.findUniqueOrThrow).not.toHaveBeenCalled();
  });
  it('distinguishes never synced from a synced empty device', async () => {
    const prisma = { childDevice: { findUniqueOrThrow: jest.fn().mockResolvedValue({ installedApps: null, installedAppsSyncedAt: null, appIcons: [] }) } };
    const devices = { findOwnedActiveDevice: jest.fn().mockResolvedValue({}) };
    const service = new InstalledAppsService(prisma as never, devices as never);
    expect(await service.list('parent', 'device')).toEqual({ apps: [], syncedAt: null });
    const now = new Date();
    prisma.childDevice.findUniqueOrThrow.mockResolvedValue({ installedApps: [], installedAppsSyncedAt: now, appIcons: [] });
    expect(await service.list('parent', 'device')).toEqual({ apps: [], syncedAt: now });
  });

  const icon = { packageName: app.packageName, data: 'UklGRhIAAABXRUJQ' };
  it('accepts WebP icons only, in small unique batches', async () => {
    const errors = async (body: object) => (await validate(plainToInstance(SyncAppIconsDto, body))).length;
    expect(await errors({ icons: [icon] })).toBe(0);
    for (const icons of [[], [icon, icon], [{ ...icon, data: 'PHN2Zz4=' }], [{ ...icon, data: `UklGR${'A'.repeat(16_000)}` }],
      Array.from({ length: 26 }, (_, i) => ({ ...icon, packageName: `com.example.app${i}` }))]) {
      expect(await errors({ icons })).toBeGreaterThan(0);
    }
  });
  it('asks only for missing icons and drops icons of removed apps', async () => {
    const prisma = {
      childDevice: { update: jest.fn() },
      appIcon: { deleteMany: jest.fn(), findMany: jest.fn().mockResolvedValue([{ packageName: app.packageName }]) },
    };
    const service = new InstalledAppsService(prisma as never, {} as never);
    const result = await service.sync('device-a', { apps: [app, { packageName: 'com.example.new', appName: 'New' }] });
    expect(result.missingIcons).toEqual(['com.example.new']);
    expect(prisma.appIcon.deleteMany).toHaveBeenCalledWith({
      where: { childDeviceId: 'device-a', packageName: { notIn: [app.packageName, 'com.example.new'] } },
    });
  });
  it('ignores icons of apps that are not installed on the device', async () => {
    const prisma = {
      childDevice: { findUniqueOrThrow: jest.fn().mockResolvedValue({ installedApps: [app] }) },
      appIcon: { upsert: jest.fn() }, $transaction: jest.fn(),
    };
    const service = new InstalledAppsService(prisma as never, {} as never);
    expect(await service.syncIcons('device-a', { icons: [icon, { ...icon, packageName: 'com.example.other' }] })).toEqual({ count: 1 });
    expect(prisma.appIcon.upsert).toHaveBeenCalledTimes(1);
  });
});
