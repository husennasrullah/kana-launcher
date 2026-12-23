import {
  BadRequestException,
  ForbiddenException,
  Injectable,
  UnauthorizedException,
} from '@nestjs/common';
import * as bcrypt from 'bcrypt';
import { refreshKey } from '../auth/auth.types';
import { PrismaService } from '../common/prisma/prisma.service';
import { RedisService } from '../common/redis/redis.service';
import { effectiveTier } from '../subscriptions/subscription-logic';
import { UpdateUserDto } from './dto/update-user.dto';

const BCRYPT_ROUNDS = 10; // sama dengan AuthService

const PROFILE_SELECT = {
  id: true,
  email: true,
  name: true,
  subscriptionTier: true,
  subscriptionExpiresAt: true,
} as const;

@Injectable()
export class UsersService {
  constructor(
    private readonly prisma: PrismaService,
    private readonly redis: RedisService,
  ) {}

  async getProfile(userId: string) {
    const profile = await this.prisma.user.findUniqueOrThrow({ where: { id: userId }, select: PROFILE_SELECT });
    return { ...profile, subscriptionTier: effectiveTier(profile.subscriptionTier, profile.subscriptionExpiresAt, new Date()) };
  }

  /** Ubah nama dan/atau password. Ganti password wajib menyertakan password lama yang benar. */
  async update(userId: string, dto: UpdateUserDto) {
    if (dto.name === undefined && dto.newPassword === undefined) {
      throw new BadRequestException('Tidak ada yang diubah');
    }
    if (dto.newPassword !== undefined && dto.currentPassword === undefined) {
      throw new BadRequestException('currentPassword wajib diisi untuk mengganti password');
    }

    const data: { name?: string; passwordHash?: string } = {};
    if (dto.name !== undefined) data.name = dto.name.trim();

    if (dto.newPassword !== undefined) {
      const user = await this.prisma.user.findUniqueOrThrow({
        where: { id: userId },
        select: { passwordHash: true },
      });
      const valid = await bcrypt.compare(dto.currentPassword as string, user.passwordHash);
      if (!valid) throw new UnauthorizedException('Password lama salah');
      data.passwordHash = await bcrypt.hash(dto.newPassword, BCRYPT_ROUNDS);
    }

    const profile = await this.prisma.user.update({ where: { id: userId }, data, select: PROFILE_SELECT });
    return { ...profile, subscriptionTier: effectiveTier(profile.subscriptionTier, profile.subscriptionExpiresAt, new Date()) };
  }

  /**
   * Hapus permanen. Device anak, aturan, riwayat, dan langganan ikut terhapus (onDelete: Cascade).
   * ID device dicatat supaya token yang tersisa ditolak dengan DEVICE_REMOVED dan HP anak dilepas.
   */
  async deleteAccount(userId: string, password: string): Promise<void> {
    const user = await this.prisma.user.findUniqueOrThrow({
      where: { id: userId },
      select: { passwordHash: true, childDevices: { select: { id: true } } },
    });
    // 403, bukan 401: 401 membuat Parent App mencoba refresh token lalu mengulang permintaan
    if (!(await bcrypt.compare(password, user.passwordHash))) {
      throw new ForbiddenException('Password salah');
    }
    await this.prisma.$transaction([
      this.prisma.removedDevice.createMany({ data: user.childDevices, skipDuplicates: true }),
      this.prisma.user.delete({ where: { id: userId } }),
    ]);
    await this.redis.del(refreshKey(userId));
  }
}
