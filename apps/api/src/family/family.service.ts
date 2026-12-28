import {
  BadRequestException,
  ConflictException,
  ForbiddenException,
  Injectable,
  NotFoundException,
} from '@nestjs/common';
import { FamilyRole, Prisma } from '@prisma/client';
import { createHash, randomBytes } from 'crypto';
import { PrismaService } from '../common/prisma/prisma.service';
import { access, activeFamily, logAction } from './access';

const digest = (code: string) => createHash('sha256').update(code).digest('hex');
const identity = { name: true, email: true };
const invalid = () => new BadRequestException('Undangan tidak berlaku');
@Injectable()
export class FamilyService {
  constructor(private db: PrismaService) {}
  async list(userId: string) {
    const now = new Date();
    const devices = await this.db.childDevice.findMany({
      where: {
        isActive: true,
        OR: [
          { parentUserId: userId },
          { members: { some: { userId, validUntil: { gt: now } } }, parent: activeFamily(now) },
        ],
      },
      select: {
        id: true,
        deviceName: true,
        parentUserId: true,
        fetchCommands: true,
        members: { where: { userId }, select: { role: true } },
      },
    });
    return devices.map((d) => ({
      id: d.id,
      deviceName: d.deviceName,
      role: d.parentUserId === userId ? 'OWNER' : d.members[0].role,
      ready: d.fetchCommands,
    }));
  }
  async detail(actor: string, id: string) {
    const { member, tier, device } = await access(this.db, actor, id);
    const now = new Date();
    const activity = await this.db.familyActivity.findMany({
      where: { deviceId: id },
      select: { actor: { select: { name: true } }, action: true, createdAt: true },
      orderBy: { createdAt: 'desc' },
      take: 25,
    });
    if (member) return { role: member.role, ready: device.fetchCommands, activity, members: [], invites: [] };
    const members = await this.db.deviceMember.findMany({
      where: { deviceId: id, validUntil: { gt: now } },
      select: { id: true, role: true, user: { select: identity } },
    });
    const invites = await this.db.familyInvite.findMany({
      where: { deviceId: id, expiresAt: { gt: now } },
      select: { id: true, role: true, expiresAt: true, claimant: { select: identity } },
    });
    return { role: 'OWNER', ready: device.fetchCommands, enabled: tier === 'FAMILY', members, invites, activity };
  }
  private async owner(tx: Prisma.TransactionClient, actor: string, id: string) {
    await tx.$queryRaw`SELECT id FROM users WHERE id=${actor} FOR UPDATE`;
    const grant = await access(tx, actor, id, true);
    if (grant.member || grant.tier !== 'FAMILY') throw new ForbiddenException('Hanya pemilik paket Family');
    return grant.device.parent.subscriptionExpiresAt!;
  }
  invite(actor: string, id: string, role: FamilyRole) {
    return this.db.$transaction(async (tx) => {
      const until = await this.owner(tx, actor, id);
      const code = randomBytes(24).toString('hex');
      const expiresAt = new Date(Math.min(Date.now() + 86400000, until.getTime()));
      await tx.familyInvite.deleteMany({ where: { deviceId: id } });
      await tx.familyInvite.create({ data: { deviceId: id, role, expiresAt, digest: digest(code) } });
      await logAction(tx, id, actor, 'Membuat undangan');
      return { code, expiresAt, role };
    });
  }
  async claim(actor: string, code: string, preview: boolean) {
    const where = {
      digest: digest(code),
      claimantId: null,
      expiresAt: { gt: new Date() },
      device: { isActive: true, parentUserId: { not: actor }, parent: activeFamily() },
    };
    const invitation = await this.db.familyInvite.findFirst({ where, select: { role: true, id: true } });
    if (!invitation) throw invalid();
    if (!preview) {
      const claimed = await this.db.familyInvite.updateMany({
        where: { ...where, id: invitation.id },
        data: { claimantId: actor },
      });
      if (!claimed.count) throw invalid();
    }
    return { role: invitation.role };
  }
  confirm(actor: string, id: string, inviteId: string) {
    return this.db.$transaction(async (tx) => {
      const validUntil = await this.owner(tx, actor, id);
      const now = new Date();
      const invite = await tx.familyInvite.findFirst({
        where: { id: inviteId, deviceId: id, expiresAt: { gt: now } },
      });
      if (!invite?.claimantId || invite.claimantId === actor) throw invalid();
      const userId = invite.claimantId;
      const other = await tx.deviceMember.findFirst({
        where: {
          userId: { not: userId },
          validUntil: { gt: now },
          device: { parentUserId: actor, isActive: true },
        },
      });
      if (other) throw new ConflictException('Family hanya untuk satu akun tambahan');
      await tx.deviceMember.deleteMany({ where: { deviceId: id, userId, validUntil: { lte: now } } });
      if (await tx.deviceMember.findFirst({ where: { deviceId: id, userId } }))
        throw new ConflictException('Sudah menjadi anggota');
      await tx.deviceMember.create({ data: { deviceId: id, userId, role: invite.role, validUntil } });
      await tx.familyInvite.delete({ where: { id: inviteId } });
      await logAction(tx, id, actor, 'Menyetujui anggota');
      return { ok: true };
    });
  }
  cancel(actor: string, id: string, inviteId: string) {
    return this.db.$transaction(async (tx) => {
      await this.owner(tx, actor, id);
      const result = await tx.familyInvite.deleteMany({ where: { deviceId: id, id: inviteId } });
      if (!result.count) throw invalid();
      return { ok: true };
    });
  }
  manage(actor: string, id: string, memberId: string, role?: FamilyRole) {
    return this.db.$transaction(async (tx) => {
      await tx.$queryRaw`SELECT id FROM child_devices WHERE id=${id} FOR UPDATE`;
      const member = await tx.deviceMember.findFirst({
        where: { deviceId: id, ...(memberId === 'me' ? { userId: actor } : { id: memberId }) },
        include: { device: { select: { parentUserId: true } } },
      });
      if (!member) throw new NotFoundException('Anggota tidak ditemukan');
      if (member.device.parentUserId !== actor && (role || member.userId !== actor))
        throw new ForbiddenException();
      if (role) {
        const grant = await access(tx, actor, id);
        if (grant.tier !== 'FAMILY' || member.validUntil <= new Date()) throw new ForbiddenException();
        await tx.deviceMember.update({ where: { id: member.id }, data: { role } });
      } else await tx.deviceMember.delete({ where: { id: member.id } });
      await tx.remoteCommand.updateMany({
        where: { childDeviceId: id, memberId: member.id, status: { in: ['PENDING', 'DELIVERED'] } },
        data: { status: 'FAILED' },
      });
      await tx.familyInvite.deleteMany({
        where: { deviceId: id, ...(actor === member.userId ? { claimantId: actor } : {}) },
      });
      await logAction(tx, id, actor, role ? 'Mengubah peran' : 'Mengakhiri akses');
      return { ok: true };
    });
  }
}
