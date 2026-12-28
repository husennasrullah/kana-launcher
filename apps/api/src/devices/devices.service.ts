import { access } from '../family/access';
import {
  BadRequestException,
  ForbiddenException,
  Injectable,
  NotFoundException,
} from '@nestjs/common';
import { ConfigService } from '@nestjs/config';
import { JwtService } from '@nestjs/jwt';
import { Prisma } from '@prisma/client';
import { randomInt } from 'crypto';
import { MAX_DEVICES_BY_TIER } from '../common/constants/subscription-limits';
import { PrismaService } from '../common/prisma/prisma.service';
import { effectiveTier } from '../subscriptions/subscription-logic';
import { PairDeviceDto } from './dto/pair-device.dto';
import { DevicePayload } from './devices.types';

/** Tanpa karakter yang mudah tertukar (0/O, 1/I) agar mudah diketik anak/orang tua. */
const CODE_ALPHABET = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789';
const CODE_LENGTH = 6;
const CODE_TTL_MS = 10 * 60 * 1000; // 10 menit
const CODE_MAX_ATTEMPTS = 5;
const DEVICE_TOKEN_EXPIRES_IN = '3650d'; // device tidak punya alur login ulang

const INVALID_CODE_MESSAGE = 'Kode pairing tidak valid atau sudah kedaluwarsa';

/** Field device yang aman dikirim ke client (tanpa pinHash / fcmToken). */
const DEVICE_SELECT = {
  id: true,
  deviceName: true,
  isActive: true,
  lastSeenAt: true,
  createdAt: true,
} satisfies Prisma.ChildDeviceSelect;

@Injectable()
export class DevicesService {
  readable(userId: string, deviceId: string) {
    return access(this.prisma, userId, deviceId);
  }

  constructor(
    private readonly prisma: PrismaService,
    private readonly jwt: JwtService,
    private readonly config: ConfigService,
  ) {}

  async generatePairingCode(userId: string) {
    // Satu kode aktif per user: kode lama yang belum terpakai dibuang
    await this.prisma.pairingCode.deleteMany({
      where: { userId, isUsed: false },
    });

    const expiresAt = new Date(Date.now() + CODE_TTL_MS);

    for (let attempt = 0; attempt < CODE_MAX_ATTEMPTS; attempt++) {
      const code = this.randomCode();
      try {
        await this.prisma.pairingCode.create({
          data: { userId, code, expiresAt },
        });
        return { code, expiresAt };
      } catch (e) {
        // P2002 = bentrok unique constraint (kode sudah ada), coba kode lain
        if (
          e instanceof Prisma.PrismaClientKnownRequestError &&
          e.code === 'P2002'
        ) {
          continue;
        }
        throw e;
      }
    }

    throw new Error('Gagal membuat kode pairing unik');
  }

  async pairDevice(dto: PairDeviceDto) {
    const now = new Date();

    const device = await this.prisma.$transaction(async (tx) => {
      const pairing = await tx.pairingCode.findUnique({
        where: { code: dto.code },
        include: { user: { select: { subscriptionTier: true, subscriptionExpiresAt: true } } },
      });

      if (!pairing || pairing.isUsed || pairing.expiresAt <= now) {
        throw new BadRequestException(INVALID_CODE_MESSAGE);
      }

      // Klaim atomik: hanya satu request yang bisa memakai kode yang sama
      const claimed = await tx.pairingCode.updateMany({
        where: { id: pairing.id, isUsed: false },
        data: { isUsed: true },
      });
      if (claimed.count === 0) {
        throw new BadRequestException(INVALID_CODE_MESSAGE);
      }

      const tier = effectiveTier(pairing.user.subscriptionTier, pairing.user.subscriptionExpiresAt, now);
      const max = MAX_DEVICES_BY_TIER[tier];
      const activeCount = await tx.childDevice.count({
        where: { parentUserId: pairing.userId, isActive: true },
      });
      if (activeCount >= max) {
        // Melempar error di dalam transaksi ikut membatalkan klaim kode di atas
        throw new ForbiddenException(
          `Batas ${max} device untuk paket ${tier} sudah tercapai. Upgrade paket untuk menambah device.`,
        );
      }

      return tx.childDevice.create({
        data: {
          parentUserId: pairing.userId,
          deviceName: dto.deviceName,
          fcmToken: dto.fcmToken,
          lastSeenAt: now,
        },
        select: DEVICE_SELECT,
      });
    });

    const payload: DevicePayload = { sub: device.id, type: 'device' };
    const deviceToken = await this.jwt.signAsync(payload, {
      secret: this.config.getOrThrow<string>('JWT_DEVICE_SECRET'),
      expiresIn: DEVICE_TOKEN_EXPIRES_IN,
    });

    return { deviceId: device.id, deviceName: device.deviceName, deviceToken };
  }

  getDevices(userId: string) {
    return this.prisma.childDevice.findMany({
      where: { parentUserId: userId, isActive: true },
      select: DEVICE_SELECT,
      orderBy: { createdAt: 'asc' },
    });
  }

  async updateDevice(userId: string, deviceId: string, deviceName: string) {
    await this.findOwnedActiveDevice(userId, deviceId);
    return this.prisma.childDevice.update({
      where: { id: deviceId },
      data: { deviceName },
      select: DEVICE_SELECT,
    });
  }

  /** Soft delete: riwayat usage tetap ada, token device langsung tidak berlaku. */
  async removeDevice(userId: string, deviceId: string): Promise<void> {
    await this.findOwnedActiveDevice(userId, deviceId);
    await this.prisma.childDevice.update({
      where: { id: deviceId },
      data: { isActive: false, fcmToken: null },
    });
  }

  /** Dipanggil Kana Launcher saat FCM token berubah. */
  async updateFcmToken(deviceId: string, fcmToken: string): Promise<void> {
    await this.prisma.childDevice.update({
      where: { id: deviceId },
      data: { fcmToken, lastSeenAt: new Date() },
    });
  }

  /** Dipakai modul lain (usage sync, dst.) setiap kali device menghubungi server. */
  async touchLastSeen(deviceId: string): Promise<void> {
    await this.prisma.childDevice.update({
      where: { id: deviceId },
      data: { lastSeenAt: new Date() },
    });
  }

  /** Memastikan device aktif dan milik user; dipakai juga oleh modul lain. */
  async findOwnedActiveDevice(userId: string, deviceId: string) {
    const device = await this.prisma.childDevice.findFirst({
      where: { id: deviceId, parentUserId: userId, isActive: true },
      select: { id: true, fcmToken: true },
    });
    if (!device) {
      throw new NotFoundException('Device tidak ditemukan');
    }
    return device;
  }

  private randomCode(): string {
    let code = '';
    for (let i = 0; i < CODE_LENGTH; i++) {
      code += CODE_ALPHABET[randomInt(CODE_ALPHABET.length)];
    }
    return code;
  }
}
