import { plainToInstance } from 'class-transformer';
import { validate } from 'class-validator';
import { NotFoundException } from '@nestjs/common';
import { SyncInstalledAppsDto } from './installed-apps.dto';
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
    const prisma = { childDevice: { update: jest.fn().mockResolvedValue({}) } };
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
    const prisma = { childDevice: { findUniqueOrThrow: jest.fn().mockResolvedValue({ installedApps: null, installedAppsSyncedAt: null }) } };
    const devices = { findOwnedActiveDevice: jest.fn().mockResolvedValue({}) };
    const service = new InstalledAppsService(prisma as never, devices as never);
    expect(await service.list('parent', 'device')).toEqual({ apps: [], syncedAt: null });
    const now = new Date();
    prisma.childDevice.findUniqueOrThrow.mockResolvedValue({ installedApps: [], installedAppsSyncedAt: now });
    expect(await service.list('parent', 'device')).toEqual({ apps: [], syncedAt: now });
  });
});
