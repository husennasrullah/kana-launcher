import {
  BadRequestException,
  ConflictException,
  ForbiddenException,
  Injectable,
  NotFoundException,
} from '@nestjs/common';
import { Prisma } from '@prisma/client';
import { PrismaService } from '../common/prisma/prisma.service';
import { localDayOfWeek, startOfLocalDay, toLocalDateString } from '../common/utils/local-time';
import { NotificationsService } from '../notifications/notifications.service';
import { effectiveTier } from '../subscriptions/subscription-logic';
import { CreateMissionDto, DecisionDto } from './missions.dto';

type Change =
  | { kind: 'create'; input: CreateMissionDto }
  | { kind: 'archive'; id: string }
  | { kind: 'submit'; id: string; revision: number }
  | { kind: 'decide'; id: string; input: DecisionDto };

export function reward(minutes: number, used: number, allowed: boolean) {
  return allowed && used + minutes <= 30 ? minutes : 0;
}

export function nextStatus(status: string, action: 'SUBMIT' | 'APPROVE' | 'RETRY') {
  if (action === 'APPROVE' && status !== 'DONE') return 'DONE';
  if (action === 'RETRY' && status === 'PENDING') return 'RETRY';
  if (action === 'SUBMIT' && ['OPEN', 'RETRY'].includes(status)) return 'PENDING';
  throw new ConflictException('Misi sudah berubah. Muat ulang daftar.');
}

@Injectable()
export class MissionsService {
  constructor(
    private db: PrismaService,
    private notifications: NotificationsService,
  ) {}

  async board(parentId: string, deviceId: string, change?: Change) {
    let notify = false;
    const board = await this.db.$transaction(async (tx) => {
      // Serialize submissions, approvals and the daily cap for one device.
      const rows = await tx.$queryRaw<{ id: string }[]>`SELECT id FROM child_devices
        WHERE id = ${deviceId} AND "parentUserId" = ${parentId} AND "isActive" FOR UPDATE`;
      if (!rows.length) throw new NotFoundException('HP tidak ditemukan');
      const user = await tx.user.findUniqueOrThrow({
        where: { id: parentId },
        select: { subscriptionTier: true, subscriptionExpiresAt: true },
      });
      const now = new Date();
      const date = toLocalDateString(now);
      const day = localDayOfWeek(now);
      const enabled = effectiveTier(user.subscriptionTier, user.subscriptionExpiresAt, now) !== 'FREE';
      const where = { mission: { childDeviceId: deviceId } };
      const totals = await tx.missionDay.aggregate({
        where: { ...where, date, status: 'DONE' },
        _sum: { bonus: true },
      });
      let bonus = totals._sum.bonus ?? 0;
      if (!enabled) {
        if (change) throw new ForbiddenException('Misi tersedia di Premium dan Family.');
        return {
          enabled,
          date,
          bonus,
          stars: 0,
          items: [],
          templates: [],
          history: [],
          timeAvailable: false,
        };
      }
      const rule = await tx.screenTimeRule.findUnique({
        where: { childDeviceId_dayOfWeek: { childDeviceId: deviceId, dayOfWeek: day } },
      });
      const minute = Math.floor((now.getTime() - startOfLocalDay(now).getTime()) / 60000);
      const hhmm = [Math.floor(minute / 60), minute % 60].map((n) => String(n).padStart(2, '0')).join(':');
      const timeAvailable = !!rule && hhmm < rule.allowedUntil;
      if (change?.kind === 'archive') {
        const archived = await tx.mission.updateMany({
          where: { id: change.id, childDeviceId: deviceId },
          data: { archived: true },
        });
        if (!archived.count) throw new NotFoundException('Misi tidak ditemukan');
      }
      const active = {
        childDeviceId: deviceId,
        archived: false,
        OR: [{ days: { isEmpty: false } }, { startDate: date }],
      };
      const templates = await tx.mission.findMany({ where: active, orderBy: { createdAt: 'asc' } });
      if (change?.kind === 'create') {
        const input = change.input;
        const days = input.days.length ? input.days : [day];
        const archivedToday = days.includes(day)
          ? await tx.missionDay.count({
              where: { date, mission: { childDeviceId: deviceId, archived: true } },
            })
          : 0;
        for (const d of days) {
          const count = templates.filter((t) => (t.days.length ? t.days.includes(d) : d === day)).length;
          if (count + (d === day ? archivedToday : 0) >= 5)
            throw new BadRequestException('Maksimal lima misi pada hari yang sama.');
        }
        if (
          input.minutes &&
          !(await tx.screenTimeRule.count({ where: { childDeviceId: deviceId, dayOfWeek: { in: days } } }))
        ) {
          throw new BadRequestException('Atur jadwal waktu layar untuk hari misi terlebih dahulu.');
        }
        templates.push(
          await tx.mission.create({ data: { ...input, childDeviceId: deviceId, startDate: date } }),
        );
      }
      const scheduled = templates.filter((t) => !t.days.length || t.days.includes(day));
      if (scheduled.length) {
        const existing = await tx.missionDay.findMany({
          where: { ...where, date },
          select: { missionId: true },
        });
        const missing = scheduled.filter((t) => !existing.some((row) => row.missionId === t.id));
        if (missing.length)
          await tx.missionDay.createMany({ data: missing.map((t) => ({ missionId: t.id, date })) });
      }
      if (change?.kind === 'submit' || change?.kind === 'decide') {
        const item = await tx.missionDay.findFirst({
          where: { id: change.id, date, ...where },
          include: { mission: true },
        });
        if (!item) throw new NotFoundException('Misi hari ini tidak ditemukan');
        const revision = change.kind === 'submit' ? change.revision : change.input.revision;
        const action = change.kind === 'submit' ? 'SUBMIT' : change.input.action;
        const replay =
          item.revision === revision + 1 &&
          item.status === { SUBMIT: 'PENDING', APPROVE: 'DONE', RETRY: 'RETRY' }[action];
        if (!replay) {
          if (item.revision !== revision)
            throw new ConflictException('Misi sudah berubah. Muat ulang daftar.');
          const status = nextStatus(item.status, action);
          const granted = status === 'DONE' ? reward(item.mission.minutes, bonus, timeAvailable) : 0;
          await tx.missionDay.update({
            where: { id: item.id },
            data: {
              status,
              bonus: granted,
              revision: { increment: 1 },
              decidedAt: status === 'DONE' ? now : null,
            },
          });
          bonus += granted;
          notify = status === 'PENDING';
        }
      }
      const items = await this.entries(tx, deviceId, date);
      const history = await this.entries(tx, deviceId);
      const stars = await tx.missionDay.count({ where: { ...where, status: 'DONE' } });
      return { enabled, date, bonus, stars, items, templates, history, timeAvailable };
    });
    if (notify) await this.notifications.notifyMission(deviceId).catch(() => undefined);
    return board;
  }

  private async entries(tx: Prisma.TransactionClient, deviceId: string, date?: string) {
    const entries = await tx.missionDay.findMany({
      where: { mission: { childDeviceId: deviceId }, ...(date ? { date } : { status: 'DONE' }) },
      include: { mission: true },
      orderBy: date ? { mission: { createdAt: 'asc' } } : { decidedAt: 'desc' },
      take: date ? undefined : 20,
    });
    return entries.map(({ mission, ...entry }) => ({
      ...entry,
      title: mission.title,
      minutes: mission.minutes,
    }));
  }
}
