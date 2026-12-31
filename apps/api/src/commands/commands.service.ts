import { change, activeFamily } from '../family/access';
import { BadRequestException, ForbiddenException, Injectable, NotFoundException } from '@nestjs/common';
import { CommandStatus, CommandType, Prisma } from '@prisma/client';
import { AuthUser } from '../auth/auth.types';
import { REMOTE_CONTROL_ALLOWED_BY_TIER } from '../common/constants/subscription-limits';
import { PrismaService } from '../common/prisma/prisma.service';
import { DevicesService } from '../devices/devices.service';
import { FcmService } from '../notifications/fcm.service';
import { validateCommandPayload } from './command-payload';
import { AckCommandDto } from './dto/ack-command.dto';
import { CreateCommandDto } from './dto/create-command.dto';

/** Command lebih tua dari ini tidak lagi ditawarkan ke device (mis. LOCK_NOW kemarin). */
const COMMAND_MAX_AGE_MS = 24 * 60 * 60 * 1000;
const PENDING_LIMIT = 50;
const HISTORY_LIMIT = 20;

const COMMAND_SELECT = {
  sequence: true,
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
    const validated = validateCommandPayload(dto.commandType, dto.payload);
    if (!validated.ok) {
      throw new BadRequestException(validated.error);
    }

    const { command, device, delegated } = await change(
      this.prisma,
      user.id,
      deviceId,
      'Perintah ' + dto.commandType,
      async (tx, { device, member, tier }) => {
        if (!REMOTE_CONTROL_ALLOWED_BY_TIER[tier])
          throw new ForbiddenException('Perlu paket Premium atau Family.');
        const command = await tx.remoteCommand.create({
          data: {
            childDeviceId: deviceId,
            memberId: member?.id,
            commandType: dto.commandType,
            payload: validated.payload ?? undefined,
          },
          select: COMMAND_SELECT,
        });

        return { command, device, delegated: !!member };
      },
    );
    if (!device.fcmToken) return command;

    const result = await this.fcm.sendData(
      device.fcmToken,
      delegated
        ? { event: 'COMMAND_AVAILABLE', deviceId }
        : {
            commandType: command.commandType,
            commandId: command.id,
            deviceId,
            sequence: String(command.sequence),
            payload: JSON.stringify(validated.payload ?? {}),
            timestamp: command.createdAt.toISOString(),
          },
    );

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
    const { member } = await this.devices.readable(userId, deviceId);
    return this.prisma.remoteCommand.findMany({
      where: { childDeviceId: deviceId, ...(member ? { memberId: member.id } : {}) },
      select: COMMAND_SELECT,
      orderBy: { sequence: 'desc' },
      take: HISTORY_LIMIT,
    });
  }

  /** Fallback polling Kana Launcher bila FCM tidak sampai. Urut dari yang terlama. */
  async getPendingCommands(deviceId: string, supported = false, known?: boolean) {
    if (supported !== known) {
      await this.prisma.childDevice.updateMany({
        where: { id: deviceId, fetchCommands: !supported },
        data: { fetchCommands: supported },
      });
    }
    const pending = await this.prisma.remoteCommand.findMany({
      where: {
        childDeviceId: deviceId,
        ...(!supported ? { memberId: null } : {}),
        status: { in: [CommandStatus.PENDING, CommandStatus.DELIVERED] },
        createdAt: { gt: new Date(Date.now() - COMMAND_MAX_AGE_MS) },
      },
      select: { ...COMMAND_SELECT, memberId: true },
      orderBy: { sequence: 'asc' },
      take: PENDING_LIMIT,
    });
    const ids = pending.flatMap((c) => (c.memberId ? [c.memberId] : []));
    const allowed = ids.length
      ? await this.prisma.deviceMember.findMany({
          where: {
            id: { in: ids },
            deviceId,
            role: 'CAREGIVER',
            validUntil: { gt: new Date() },
            device: { isActive: true, parent: activeFamily() },
          },
          select: { id: true },
        })
      : [];
    return pending.flatMap(({ memberId, ...command }) =>
      !memberId || allowed.some((m) => m.id === memberId) ? [command] : [],
    );
  }

  /**
   * Orang tua membuka kunci langsung di HP anak dengan PIN. Dicatat sebagai UNLOCK yang sudah EXECUTED
   * supaya riwayat di Kana Parent sinkron. Diabaikan bila sudah ada perintah kunci atau buka kunci yang
   * lebih baru dari [lockSequence], agar laporan yang terlambat tidak menimpa perintah orang tua.
   */
  async recordLocalUnlock(deviceId: string, lockSequence: number): Promise<void> {
    const newer = await this.prisma.remoteCommand.findFirst({
      where: {
        childDeviceId: deviceId,
        commandType: { in: [CommandType.LOCK_NOW, CommandType.UNLOCK] },
        sequence: { gt: lockSequence },
      },
      select: { id: true },
    });
    if (!newer) {
      const now = new Date();
      await this.prisma.remoteCommand.create({
        data: {
          childDeviceId: deviceId,
          commandType: CommandType.UNLOCK,
          payload: { source: 'DEVICE_PIN' },
          status: CommandStatus.EXECUTED,
          deliveredAt: now,
          executedAt: now,
        },
      });
    }
    await this.devices.touchLastSeen(deviceId);
  }

  /** Idempotent: ack ulang pada command yang sudah EXECUTED tetap sukses. */
  async acknowledgeCommand(deviceId: string, commandId: string, ack: AckCommandDto = {}): Promise<void> {
    const now = new Date();
    const reported = ack.executedAt ? new Date(ack.executedAt) : now;
    const executedAt = reported > now ? now : reported;
    const result = await this.prisma.remoteCommand.updateMany({
      where: {
        id: commandId,
        childDeviceId: deviceId,
        status: { in: [CommandStatus.PENDING, CommandStatus.DELIVERED] },
      },
      data:
        ack.status === 'FAILED'
          ? { status: CommandStatus.FAILED, executedAt: null }
          : { status: CommandStatus.EXECUTED, executedAt },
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
