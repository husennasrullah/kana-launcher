import { change } from '../family/access';
import { BadRequestException, Injectable, NotFoundException } from '@nestjs/common';
import { Prisma } from '@prisma/client';
import { PrismaService } from '../common/prisma/prisma.service';
import { DevicesService } from '../devices/devices.service';
import { UpsertScreenTimeRuleDto } from './dto/upsert-screen-time-rule.dto';

const RULE_SELECT = {
  id: true,
  dayOfWeek: true,
  allowedFrom: true,
  allowedUntil: true,
  totalDailyLimitMinutes: true,
} satisfies Prisma.ScreenTimeRuleSelect;

@Injectable()
export class ScreenTimeService {
  constructor(
    private readonly prisma: PrismaService,
    private readonly devices: DevicesService,
  ) {}

  /** Untuk Parent App. */
  async getRules(userId: string, deviceId: string) {
    await this.devices.readable(userId, deviceId);
    return this.listRules(deviceId);
  }

  /** Untuk Kana Launcher (device sudah terautentikasi). */
  listRules(deviceId: string) {
    return this.prisma.screenTimeRule.findMany({
      where: { childDeviceId: deviceId },
      select: RULE_SELECT,
      orderBy: { dayOfWeek: 'asc' },
    });
  }

  async upsertRule(userId: string, deviceId: string, dayOfWeek: number, dto: UpsertScreenTimeRuleDto) {
    this.assertValidDay(dayOfWeek);
    if (dto.allowedFrom >= dto.allowedUntil) {
      // Format HH:mm berpadding nol, jadi perbandingan string = perbandingan waktu
      throw new BadRequestException('allowedFrom harus lebih awal dari allowedUntil');
    }
    return change(this.prisma, userId, deviceId, 'Mengatur waktu layar', async (tx) => {
      const data = {
        allowedFrom: dto.allowedFrom,
        allowedUntil: dto.allowedUntil,
        totalDailyLimitMinutes: dto.totalDailyLimitMinutes,
      };

      return tx.screenTimeRule.upsert({
        where: { childDeviceId_dayOfWeek: { childDeviceId: deviceId, dayOfWeek } },
        update: data,
        create: { childDeviceId: deviceId, dayOfWeek, ...data },
        select: RULE_SELECT,
      });
    });
  }

  async deleteRule(userId: string, deviceId: string, dayOfWeek: number): Promise<void> {
    this.assertValidDay(dayOfWeek);
    return change(this.prisma, userId, deviceId, 'Menghapus jadwal', async (tx) => {
      const result = await tx.screenTimeRule.deleteMany({
        where: { childDeviceId: deviceId, dayOfWeek },
      });
      if (result.count === 0) {
        throw new NotFoundException('Aturan untuk hari ini tidak ditemukan');
      }
    });
  }

  private assertValidDay(dayOfWeek: number) {
    if (!Number.isInteger(dayOfWeek) || dayOfWeek < 0 || dayOfWeek > 6) {
      throw new BadRequestException('day harus bilangan bulat 0 (Minggu) sampai 6 (Sabtu)');
    }
  }
}
