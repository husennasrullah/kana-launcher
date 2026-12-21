import { BadRequestException, UnauthorizedException } from '@nestjs/common';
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
    service = new UsersService(prisma as never);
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
