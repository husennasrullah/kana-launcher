import { NotificationsService } from './notifications.service';

describe('Nama aplikasi di notifikasi', () => {
  const packageName = 'com.vivo.calculator';
  const installedApps = [{ packageName, appName: 'Kalkulator' }];

  it('menyimpan nama aplikasi ketika percobaan diblokir', async () => {
    const create = jest.fn();
    const prisma = {
      childDevice: { findFirst: jest.fn().mockResolvedValue({
        deviceName: 'Nara', parentUserId: 'p', parent: { fcmToken: null }, installedApps,
      }) },
      parentNotification: { create },
      deviceMember: { findMany: jest.fn().mockResolvedValue([]) },
    };
    const redis = { setIfAbsent: jest.fn().mockResolvedValue(true) };
    const service = new NotificationsService(prisma as never, redis as never, {} as never);
    await service.notifyBlockedAppAttempt('d1', packageName);
    expect(create).toHaveBeenCalledWith({ data: {
      childDeviceId: 'd1', type: 'BLOCKED_APP_ATTEMPT', title: 'Aplikasi diblokir',
      body: 'Nara mencoba membuka Kalkulator.',
    } });
  });

  it('menggunakan daftar masing-masing HP untuk riwayat lama dan menjaga jenis lain', async () => {
    const legacy = {
      type: 'BLOCKED_APP_ATTEMPT', title: 'App diblokir dibuka',
      body: 'Nara mencoba membuka com.vivo.calculator.',
    };
    const request = { type: 'TIME_REQUEST', body: 'Minta waktu' };
    const findMany = jest.fn().mockResolvedValue([
      { id: 'a', installedApps }, { id: 'b', installedApps: null },
    ]);
    const prisma = {
      parentNotification: { findMany: jest.fn().mockResolvedValue([
        { ...legacy, childDeviceId: 'a' }, { ...legacy, childDeviceId: 'b' }, request,
      ]) },
      childDevice: { findMany },
    };
    const service = new NotificationsService(prisma as never, {} as never, {} as never);
    const result = await service.list('p');
    expect(result.map(item => item.body)).toEqual([
      'Nara mencoba membuka Kalkulator.', 'Nara mencoba membuka aplikasi yang diblokir.', 'Minta waktu',
    ]);
    expect(findMany).toHaveBeenCalledWith(expect.objectContaining({
      where: { parentUserId: 'p', isActive: true, id: { in: ['a', 'b'] } },
    }));
  });
});
