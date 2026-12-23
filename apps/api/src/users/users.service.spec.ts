import { BadRequestException, ForbiddenException, UnauthorizedException } from '@nestjs/common';
import * as bcrypt from 'bcrypt';
import { UsersService } from './users.service';

describe('UsersService.update', () => {
  const profile = { id: 'u1', email: 'a@b.id', name: 'Budi', subscriptionTier: 'FREE', subscriptionExpiresAt: null };
  let hash: string;
  let prisma: { user: { findUniqueOrThrow: jest.Mock; update: jest.Mock } };
  let service: UsersService;

  beforeAll(async () => {
    hash = await bcrypt.hash('passwordlama', 4);
  });

  beforeEach(() => {
    prisma = {
      user: {
        findUniqueOrThrow: jest.fn().mockResolvedValue({ passwordHash: hash }),
        update: jest.fn().mockResolvedValue(profile),
      },
    };
    service = new UsersService(prisma as never, {} as never);
  });

  it('menolak bila tidak ada yang diubah', async () => {
    await expect(service.update('u1', {})).rejects.toBeInstanceOf(BadRequestException);
    expect(prisma.user.update).not.toHaveBeenCalled();
  });

  it('mengubah nama tanpa menyentuh password dan memangkas spasi', async () => {
    await service.update('u1', { name: '  Budi Baru  ' });
    expect(prisma.user.update).toHaveBeenCalledWith(
      expect.objectContaining({ data: { name: 'Budi Baru' } }),
    );
    expect(prisma.user.findUniqueOrThrow).not.toHaveBeenCalled();
  });

  it('ganti password tanpa password lama ditolak', async () => {
    await expect(service.update('u1', { newPassword: 'passwordbaru' })).rejects.toBeInstanceOf(BadRequestException);
    expect(prisma.user.update).not.toHaveBeenCalled();
  });

  it('password lama salah ditolak (401) dan tidak ada yang tersimpan', async () => {
    await expect(
      service.update('u1', { currentPassword: 'salah', newPassword: 'passwordbaru' }),
    ).rejects.toBeInstanceOf(UnauthorizedException);
    expect(prisma.user.update).not.toHaveBeenCalled();
  });

  it('password lama benar → hash baru disimpan (bukan teks asli)', async () => {
    await service.update('u1', { currentPassword: 'passwordlama', newPassword: 'passwordbaru' });
    const data = prisma.user.update.mock.calls[0][0].data as { passwordHash: string };
    expect(data.passwordHash).not.toBe('passwordbaru');
    expect(await bcrypt.compare('passwordbaru', data.passwordHash)).toBe(true);
  });
});

describe('UsersService.deleteAccount', () => {
  it('password salah tidak menghapus apa pun; password benar menghapus user dan sesi', async () => {
    const passwordHash = await bcrypt.hash('passwordlama', 4);
    const user = { findUniqueOrThrow: jest.fn().mockResolvedValue({ passwordHash, childDevices: [{ id: 'd1' }] }), delete: jest.fn() };
    const redis = { del: jest.fn() };
    const removedDevice = { createMany: jest.fn() };
    const prisma = { user, removedDevice, $transaction: jest.fn() };
    const service = new UsersService(prisma as never, redis as never);

    await expect(service.deleteAccount('u1', 'salah')).rejects.toBeInstanceOf(ForbiddenException);
    expect(user.delete).not.toHaveBeenCalled();
    expect(redis.del).not.toHaveBeenCalled();

    await service.deleteAccount('u1', 'passwordlama');
    expect(removedDevice.createMany).toHaveBeenCalledWith(expect.objectContaining({ data: [{ id: 'd1' }] }));
    expect(user.delete).toHaveBeenCalledWith({ where: { id: 'u1' } });
    expect(redis.del).toHaveBeenCalledWith('refresh:u1');
  });
});

describe('Paket efektif pada profil', () => {
  it.each([
    [new Date(0), 'FREE'],
    [new Date(Date.now() + 3600000), 'PREMIUM'],
  ])('menerapkan masa berlaku %s saat baca dan ubah profil', async (expiresAt, tier) => {
    const profile = { subscriptionTier: 'PREMIUM', subscriptionExpiresAt: expiresAt };
    const user = { findUniqueOrThrow: jest.fn().mockResolvedValue(profile), update: jest.fn().mockResolvedValue(profile) };
    const service = new UsersService({ user } as never, {} as never);
    expect((await service.getProfile('u')).subscriptionTier).toBe(tier);
    expect((await service.update('u', { name: 'Nara' })).subscriptionTier).toBe(tier);
  });
});
