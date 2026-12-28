import { BadRequestException, ForbiddenException, Injectable, Logger } from '@nestjs/common';
import { validateCommandPayload } from '../commands/command-payload';
import { CommandType, UsageEventType } from '@prisma/client';
import { AuthUser } from '../auth/auth.types';
import { USAGE_HISTORY_DAYS_BY_TIER } from '../common/constants/subscription-limits';
import { PrismaService } from '../common/prisma/prisma.service';
import {
  addDays,
  localDayOfWeek,
  parseLocalDate,
  startOfLocalDay,
  toLocalDateString,
} from '../common/utils/local-time';
import { DevicesService } from '../devices/devices.service';
import { NotificationsService } from '../notifications/notifications.service';
import { GetUsageQueryDto } from './dto/get-usage-query.dto';
import { SyncUsageDto } from './dto/sync-usage.dto';

interface DailyAppRow {
  day: string; // YYYY-MM-DD (WIB)
  packageName: string;
  seconds: number;
}

@Injectable()
export class UsageStatsService {
  private readonly logger = new Logger(UsageStatsService.name);

  constructor(
    private readonly prisma: PrismaService,
    private readonly devices: DevicesService,
    private readonly notifications: NotificationsService,
  ) {}

  /**
   * Menyimpan batch event dari Kana Launcher.
   * Timestamp di masa depan (jam device salah) dipotong ke "sekarang" supaya satu
   * event buruk tidak membuat seluruh batch ditolak dan tertahan terus di device.
   */
  async syncUsage(deviceId: string, dto: SyncUsageDto) {
    const now = new Date();

    const data = dto.events.map((event) => {
      const at = new Date(event.timestamp);
      return {
        childDeviceId: deviceId,
        eventId: event.eventId,
        packageName: event.packageName,
        durationSeconds: event.durationSeconds,
        eventType: event.eventType,
        createdAt: at > now ? now : at,
      };
    });

    await this.prisma.usageEvent.createMany({ data, skipDuplicates: true });
    await this.devices.touchLastSeen(deviceId);

    // Notifikasi gagal tidak boleh membuat sync gagal (event sudah tersimpan)
    await this.checkDailyLimit(deviceId, now).catch((error) =>
      this.logger.warn(`Cek batas harian gagal untuk device ${deviceId}: ${String(error)}`),
    );

    return { accepted: data.length };
  }

  private async extraMinutes(deviceId: string, at: Date): Promise<number> {
    const start = startOfLocalDay(at);
    const commands = await this.prisma.remoteCommand.findMany({
      where: {
        childDeviceId: deviceId,
        commandType: CommandType.EXTEND_TIME,
        status: 'EXECUTED',
        executedAt: { gte: start, lt: addDays(start, 1) },
      },
      select: { payload: true },
    });
    const missions = await this.prisma.missionDay.aggregate({
      where: { mission: { childDeviceId: deviceId }, date: toLocalDateString(at), status: 'DONE' },
      _sum: { bonus: true },
    });
    return commands.reduce((sum, command) => {
      const parsed = validateCommandPayload(CommandType.EXTEND_TIME, command.payload);
      return parsed.ok ? sum + Number(parsed.payload?.minutes) : sum;
    }, missions._sum.bonus ?? 0);
  }

  /** Jika total pemakaian hari ini sudah mencapai batas, beri tahu orang tua (sekali per hari). */
  private async checkDailyLimit(deviceId: string, now: Date): Promise<void> {
    const rule = await this.prisma.screenTimeRule.findUnique({
      where: { childDeviceId_dayOfWeek: { childDeviceId: deviceId, dayOfWeek: localDayOfWeek(now) } },
      select: { totalDailyLimitMinutes: true },
    });
    if (!rule) return;

    const usedSeconds = await this.getDailyTotal(deviceId, now);
    if (usedSeconds >= (rule.totalDailyLimitMinutes + await this.extraMinutes(deviceId, now)) * 60) {
      await this.notifications.notifyDailyLimitReached(deviceId, toLocalDateString(startOfLocalDay(now)));
    }
  }

  /** Laporan untuk Parent App: total per hari, per app. Riwayat dibatasi sesuai tier. */
  async getUsageSummary(user: AuthUser, deviceId: string, query: GetUsageQueryDto) {
    await this.devices.findOwnedActiveDevice(user.id, deviceId);

    const today = startOfLocalDay(new Date());
    const historyDays = USAGE_HISTORY_DAYS_BY_TIER[user.subscriptionTier];
    const earliest = addDays(today, -(historyDays - 1));

    let toDay = query.to ? this.parseDay(query.to, 'to') : today;
    if (toDay > today) toDay = today;
    const fromDay = query.from ? this.parseDay(query.from, 'from') : toDay;

    if (fromDay > toDay) {
      throw new BadRequestException('from tidak boleh setelah to');
    }
    if (fromDay < earliest) {
      throw new ForbiddenException(
        `Paket ${user.subscriptionTier} hanya dapat melihat riwayat ${historyDays} hari terakhir. Upgrade paket untuk riwayat lebih panjang.`,
      );
    }

    const end = addDays(toDay, 1);

    const [rows, whitelist, extraMinutesToday] = await Promise.all([
      this.queryDailyApps(deviceId, fromDay, end),
      this.prisma.whitelistedApp.findMany({
        where: { childDeviceId: deviceId },
        select: { packageName: true, appName: true },
      }),
      this.extraMinutes(deviceId, today),
    ]);

    const packages = [...new Set(rows.map(row => row.packageName))];
    const icons = packages.length ? await this.prisma.appIcon.findMany({
      where: { childDeviceId: deviceId, packageName: { in: packages } },
      select: { packageName: true, data: true },
    }) : [];
    const appNames = new Map(whitelist.map((app) => [app.packageName, app.appName]));

    // Isi semua hari di rentang (termasuk yang kosong) agar grafik di client tidak bolong
    const byDay = new Map<
      string,
      { date: string; totalSeconds: number; apps: { packageName: string; appName: string | null; seconds: number }[] }
    >();
    for (let d = fromDay; d < end; d = addDays(d, 1)) {
      const date = toLocalDateString(d);
      byDay.set(date, { date, totalSeconds: 0, apps: [] });
    }

    let totalSeconds = 0;
    for (const row of rows) {
      const day = byDay.get(row.day);
      if (!day) continue;
      day.apps.push({
        packageName: row.packageName,
        appName: appNames.get(row.packageName) ?? null,
        seconds: row.seconds,
      });
      day.totalSeconds += row.seconds;
      totalSeconds += row.seconds;
    }

    for (const day of byDay.values()) {
      day.apps.sort((a, b) => b.seconds - a.seconds);
    }

    return {
      deviceId,
      from: toLocalDateString(fromDay),
      to: toLocalDateString(toDay),
      totalSeconds,
      days: [...byDay.values()],
      extraMinutesToday,
      icons: Object.fromEntries(icons.map(icon => [icon.packageName, icon.data])),
    };
  }

  /** Total detik pemakaian hari ini (WIB). Dipakai untuk menegakkan batas harian. */
  async getDailyTotal(deviceId: string, at: Date = new Date()): Promise<number> {
    const start = startOfLocalDay(at);
    const result = await this.prisma.usageEvent.aggregate({
      _sum: { durationSeconds: true },
      where: {
        childDeviceId: deviceId,
        eventType: UsageEventType.APP_CLOSE,
        createdAt: { gte: start, lt: addDays(start, 1) },
      },
    });
    return result._sum.durationSeconds ?? 0;
  }

  /**
   * Agregasi per hari + app langsung di database.
   * "Hari" mengikuti WIB; harus konsisten dengan offset di common/utils/local-time.ts.
   * Hanya APP_CLOSE yang membawa durasi sesi, jadi event lain tidak dihitung.
   */
  private queryDailyApps(deviceId: string, from: Date, toExclusive: Date) {
    return this.prisma.$queryRaw<DailyAppRow[]>`
      SELECT
        to_char(("createdAt" AT TIME ZONE 'UTC') AT TIME ZONE 'Asia/Jakarta', 'YYYY-MM-DD') AS "day",
        "packageName" AS "packageName",
        SUM("durationSeconds")::int AS "seconds"
      FROM "usage_events"
      WHERE "childDeviceId" = ${deviceId}
        AND "eventType" = 'APP_CLOSE'
        AND "createdAt" >= ${from}
        AND "createdAt" < ${toExclusive}
      GROUP BY 1, 2
      ORDER BY 1, 2
    `;
  }

  private parseDay(value: string, field: string): Date {
    const parsed = parseLocalDate(value);
    // Round-trip menolak tanggal yang tidak ada, mis. 2026-02-30
    if (!parsed || toLocalDateString(parsed) !== value) {
      throw new BadRequestException(`${field} bukan tanggal yang valid`);
    }
    return parsed;
  }
}
