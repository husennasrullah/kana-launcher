import { BadRequestException, ForbiddenException, Injectable, NotFoundException } from '@nestjs/common';
import { CommandStatus, Prisma } from '@prisma/client';
import { AuthUser } from '../auth/auth.types';
import { REMOTE_CONTROL_ALLOWED_BY_TIER } from '../common/constants/subscription-limits';
import { PrismaService } from '../common/prisma/prisma.service';
import { DevicesService } from '../devices/devices.service';
import { FcmService } from '../notifications/fcm.service';
import { validateCommandPayload } from './command-payload';
import { CreateCommandDto } from './dto/create-command.dto';

/** Command lebih tua dari ini tidak lagi ditawarkan ke device (mis. LOCK_NOW kemarin). */
const COMMAND_MAX_AGE_MS = 24 * 60 * 60 * 1000;
const PENDING_LIMIT = 50;
const HISTORY_LIMIT = 20;

const COMMAND_SELECT = {
  id: true,
  commandType: true,
  payload: true,
  status: true,
  createdAt: true,
  deliveredAt: true,
  executedAt: true,
} satisfies Prisma.RemoteCommandSelect;

@Injectable()
export class CommandsService {
  constructor(
    private readonly prisma: PrismaService,
    private readonly devices: DevicesService,
    private readonly fcm: FcmService,
  ) {}

  /**
   * Menyimpan command lalu mendorongnya lewat FCM.
   * Status DELIVERED berarti FCM menerima pesan, bukan bukti device sudah menerimanya;
   * bukti eksekusi hanya EXECUTED (setelah ack dari device).
   * Jika FCM gagal, command tetap PENDING dan bisa diambil device lewat polling.
   */
  async sendCommand(user: AuthUser, deviceId: string, dto: CreateCommandDto) {
    if (!REMOTE_CONTROL_ALLOWED_BY_TIER[user.subscriptionTier]) {
      throw new ForbiddenException(
        'Remote control hanya tersedia untuk paket PREMIUM atau FAMILY. Upgrade paket untuk menggunakannya.',
      );
    }

    const device = await this.devices.findOwnedActiveDevice(user.id, deviceId);

    const validated = validateCommandPayload(dto.commandType, dto.payload);
    if (!validated.ok) {
      throw new BadRequestException(validated.error);
    }

    const command = await this.prisma.remoteCommand.create({
      data: {
        childDeviceId: deviceId,
        commandType: dto.commandType,
        payload: validated.payload ?? undefined,
      },
      select: COMMAND_SELECT,
    });

    if (!device.fcmToken) return command;

    const result = await this.fcm.sendData(device.fcmToken, {
      commandType: command.commandType,
      commandId: command.id,
      payload: JSON.stringify(validated.payload ?? {}),
      timestamp: command.createdAt.toISOString(),
    });

    if (result.tokenInvalid) {
      await this.prisma.childDevice.updateMany({
        where: { id: deviceId, fcmToken: device.fcmToken },
        data: { fcmToken: null },
      });
    }

    if (!result.ok) return command;

    // Hanya dari PENDING: jika device sudah sempat ack (EXECUTED), jangan ditimpa mundur
    await this.prisma.remoteCommand.updateMany({
      where: { id: command.id, status: CommandStatus.PENDING },
      data: { status: CommandStatus.DELIVERED, deliveredAt: new Date() },
    });

    return this.prisma.remoteCommand.findUniqueOrThrow({
      where: { id: command.id },
      select: COMMAND_SELECT,
    });
  }

  /** Riwayat command terbaru, agar Parent App bisa menampilkan statusnya. */
  async listCommands(userId: string, deviceId: string) {
    await this.devices.findOwnedActiveDevice(userId, deviceId);
    return this.prisma.remoteCommand.findMany({
      where: { childDeviceId: deviceId },
      select: COMMAND_SELECT,
      orderBy: { createdAt: 'desc' },
      take: HISTORY_LIMIT,
    });
  }

  /** Fallback polling Kids Launcher bila FCM tidak sampai. Urut dari yang terlama. */
  getPendingCommands(deviceId: string) {
    return this.prisma.remoteCommand.findMany({
      where: {
        childDeviceId: deviceId,
        status: { in: [CommandStatus.PENDING, CommandStatus.DELIVERED] },
        createdAt: { gte: new Date(Date.now() - COMMAND_MAX_AGE_MS) },
      },
      select: COMMAND_SELECT,
      orderBy: { createdAt: 'asc' },
      take: PENDING_LIMIT,
    });
  }

  /** Idempotent: ack ulang pada command yang sudah EXECUTED tetap sukses. */
  async acknowledgeCommand(deviceId: string, commandId: string): Promise<void> {
    const result = await this.prisma.remoteCommand.updateMany({
      where: {
        id: commandId,
        childDeviceId: deviceId,
        status: { in: [CommandStatus.PENDING, CommandStatus.DELIVERED] },
      },
      data: { status: CommandStatus.EXECUTED, executedAt: new Date() },
    });

    if (result.count === 0) {
      const existing = await this.prisma.remoteCommand.findFirst({
        where: { id: commandId, childDeviceId: deviceId },
        select: { status: true },
      });
      if (!existing) throw new NotFoundException('Command tidak ditemukan');
      // sudah EXECUTED/FAILED: tidak ada yang perlu diubah
    }

    await this.devices.touchLastSeen(deviceId);
  }
}
