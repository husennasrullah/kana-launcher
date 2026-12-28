import { ForbiddenException, NotFoundException } from '@nestjs/common';
import { Prisma } from '@prisma/client';
import { effectiveTier } from '../subscriptions/subscription-logic';
import { PrismaService } from '../common/prisma/prisma.service';

export const familyPlan = { subscriptionTier: true, subscriptionExpiresAt: true } as const;
export const activeFamily = (now = new Date()) => ({
  subscriptionTier: 'FAMILY' as const,
  subscriptionExpiresAt: { gt: now },
});

export async function access(tx: Prisma.TransactionClient, userId: string, deviceId: string, write = false) {
  if (write) await tx.$queryRaw`SELECT id FROM child_devices WHERE id = ${deviceId} FOR UPDATE`;
  const device = await tx.childDevice.findFirst({
    where: { id: deviceId, isActive: true },
    select: {
      parentUserId: true,
      parent: { select: familyPlan },
      fcmToken: true,
      fetchCommands: true,
      members: { where: { userId }, select: { id: true, role: true, validUntil: true } },
    },
  });
  if (!device) throw new NotFoundException('HP tidak ditemukan');
  const now = new Date();
  const tier = effectiveTier(device.parent.subscriptionTier, device.parent.subscriptionExpiresAt, now);
  const member = device.parentUserId === userId ? undefined : device.members[0];
  if (device.parentUserId !== userId && !member) throw new NotFoundException('HP tidak ditemukan');
  if (
    device.parentUserId !== userId &&
    (!member ||
      tier !== 'FAMILY' ||
      member.validUntil <= now ||
      (write && (member.role !== 'CAREGIVER' || !device.fetchCommands)))
  ) {
    throw new ForbiddenException('Akses HP ini tidak tersedia');
  }
  return { device, member, tier };
}

export const logAction = (tx: Prisma.TransactionClient, deviceId: string, actorId: string, action: string) =>
  tx.familyActivity.create({ data: { deviceId, actorId, action } });

export function change<T>(
  db: PrismaService,
  actor: string,
  id: string,
  action: string,
  run: (tx: Prisma.TransactionClient, grant: Awaited<ReturnType<typeof access>>) => Promise<T>,
) {
  return db.$transaction(async (tx) => {
    const grant = await access(tx, actor, id, true);
    const value = await run(tx, grant);
    await logAction(tx, id, actor, action);
    return value;
  });
}
