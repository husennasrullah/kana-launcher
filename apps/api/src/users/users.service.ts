import { BadRequestException, Injectable, UnauthorizedException } from '@nestjs/common';
import * as bcrypt from 'bcrypt';
import { PrismaService } from '../common/prisma/prisma.service';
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
  constructor(private readonly prisma: PrismaService) {}

  getProfile(userId: string) {
    return this.prisma.user.findUniqueOrThrow({ where: { id: userId }, select: PROFILE_SELECT });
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

    return this.prisma.user.update({ where: { id: userId }, data, select: PROFILE_SELECT });
  }
}
