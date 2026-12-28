import {
  BadRequestException,
  ConflictException,
  NotFoundException,
  ServiceUnavailableException,
  Injectable,
  Logger,
  UnauthorizedException,
} from '@nestjs/common';
import { Cron } from '@nestjs/schedule';
import { Prisma, SubscriptionStatus, SubscriptionTier } from '@prisma/client';
import { randomUUID } from 'crypto';
import { AuthUser } from '../auth/auth.types';
import { PrismaService } from '../common/prisma/prisma.service';
import {
  computePeriodEnd,
  effectiveTier,
  isPaidTier,
  NotificationAction,
  PaidTier,
  resolveNotificationAction,
} from './subscription-logic';
import { WebhookHeaders } from './sumopod-signature';
import { SumopodService } from './sumopod.service';

/** Field webhook SumoPod yang kita pakai; sisanya diabaikan. */
interface PaymentEvent {
  eventType: string;
  orderId: string;
  amount: unknown;
}

@Injectable()
export class SubscriptionsService {
  private readonly logger = new Logger(SubscriptionsService.name);

  constructor(
    private readonly prisma: PrismaService,
    private readonly sumopod: SumopodService,
  ) {}

  async getPrices() {
    const rows = await this.prisma.subscriptionPrice.findMany();
    return Object.fromEntries(rows.map(({ plan, price }) => [plan, price]));
  }

  /** Buat pembayaran. Baris disimpan dulu (PENDING) supaya webhook selalu menemukan order-nya. */
  async createTransaction(user: AuthUser, plan: PaidTier, expectedPrice?: number) {
    const row = await this.prisma.subscriptionPrice.findUnique({ where: { plan } });
    if (!row) throw new ServiceUnavailableException('Harga paket belum tersedia.');
    const { price } = row;
    if (expectedPrice !== undefined && expectedPrice !== price) {
      throw new ConflictException('Harga berubah. Periksa harga terbaru sebelum melanjutkan.');
    }
    const orderId = `KL-${randomUUID()}`;

    const subscription = await this.prisma.subscription.create({
      data: { userId: user.id, plan, orderId, amount: price, status: SubscriptionStatus.PENDING },
      select: { id: true },
    });

    try {
      const payment = await this.sumopod.createPayment(orderId, price);
      await this.prisma.subscription.update({
        where: { id: subscription.id },
        data: { paymentId: payment.paymentId },
      });
      return { orderId, plan, amount: price, redirectUrl: payment.paymentUrl };
    } catch (e) {
      await this.prisma.subscription.update({
        where: { id: subscription.id },
        data: { status: SubscriptionStatus.CANCELED },
      });
      throw e;
    }
  }

  async getActiveSubscription(userId: string) {
    const user = await this.prisma.user.findUniqueOrThrow({
      where: { id: userId },
      select: { subscriptionTier: true, subscriptionExpiresAt: true },
    });
    const now = new Date();
    const tier = effectiveTier(user.subscriptionTier, user.subscriptionExpiresAt, now);

    const subscription =
      tier === SubscriptionTier.FREE
        ? null
        : await this.prisma.subscription.findFirst({
            where: { userId, status: SubscriptionStatus.ACTIVE },
            orderBy: { createdAt: 'desc' },
            select: { id: true, plan: true, status: true, currentPeriodEnd: true },
          });

    return {
      tier,
      prices: await this.getPrices(),
      expiresAt: tier === SubscriptionTier.FREE ? null : user.subscriptionExpiresAt,
      subscription,
    };
  }

  /**
   * Tukar kode coba gratis Premium. Hanya untuk akun Gratis dan sekali per akun.
   * Kuota diklaim dengan satu UPDATE bersyarat supaya pemakaian bersamaan tidak melewati batas.
   */
  async redeemPromo(userId: string, rawCode: string) {
    const code = rawCode.trim().toUpperCase();
    return this.prisma.$transaction(async (tx) => {
      await tx.$queryRaw(Prisma.sql`SELECT id FROM "users" WHERE id = ${userId} FOR UPDATE`);
      const user = await tx.user.findUniqueOrThrow({
        where: { id: userId },
        select: { subscriptionTier: true, subscriptionExpiresAt: true },
      });
      const now = new Date();
      if (effectiveTier(user.subscriptionTier, user.subscriptionExpiresAt, now) !== SubscriptionTier.FREE) {
        throw new ConflictException('Kode coba gratis hanya untuk akun Gratis.');
      }
      if (await tx.promoRedemption.findUnique({ where: { userId }, select: { id: true } })) {
        throw new ConflictException('Akun ini sudah pernah memakai kode coba gratis.');
      }
      const promo = await tx.promoCode.findUnique({ where: { code } });
      if (!promo) throw new NotFoundException('Kode tidak dikenali.');
      if (promo.expiresAt && promo.expiresAt <= now) throw new BadRequestException('Kode sudah kedaluwarsa.');

      const claimed = await tx.$executeRaw(Prisma.sql`
        UPDATE "promo_codes" SET "redeemedCount" = "redeemedCount" + 1
        WHERE id = ${promo.id} AND "redeemedCount" < quota`);
      if (claimed === 0) throw new ConflictException('Kuota kode sudah habis.');

      const expiresAt = new Date(now.getTime() + promo.durationDays * 24 * 60 * 60 * 1000);
      await tx.promoRedemption.create({ data: { promoCodeId: promo.id, userId } });
      await tx.user.update({
        where: { id: userId },
        data: { subscriptionTier: SubscriptionTier.PREMIUM, subscriptionExpiresAt: expiresAt },
      });
      return { tier: SubscriptionTier.PREMIUM, expiresAt };
    });
  }

  /**
   * Memproses webhook SumoPod. Aman dipanggil berulang (bisa dikirim ulang dari dashboard):
   * aktivasi hanya terjadi sekali per order.
   */
  async handleWebhook(headers: WebhookHeaders, rawBody: Buffer, body: Record<string, unknown>) {
    if (!this.sumopod.isValidWebhook(headers, rawBody)) {
      this.logger.warn('Signature webhook pembayaran tidak valid');
      throw new UnauthorizedException('Signature tidak valid');
    }

    const event = this.parseEvent(body);
    const action = event ? resolveNotificationAction(event.eventType) : 'IGNORE';
    // Mis. tombol "Save & Test" di dashboard. 2xx supaya tidak dianggap gagal.
    if (!event || action === 'IGNORE') return { handled: false };

    const subscription = await this.prisma.subscription.findUnique({
      where: { orderId: event.orderId },
      select: { id: true, userId: true, plan: true, amount: true },
    });
    if (!subscription) {
      this.logger.warn(`Webhook ${event.eventType} untuk order tak dikenal: ${event.orderId}`);
      return { handled: false };
    }

    if (action === 'ACTIVATE') {
      const plan = subscription.plan;
      if (!isPaidTier(plan) || event.amount !== subscription.amount) {
        this.logger.error(
          `Jumlah bayar tidak cocok untuk order ${event.orderId}: ${String(event.amount)} (paket ${plan}). Tidak diaktifkan.`,
        );
        return { handled: false };
      }
      const activated = await this.activate(subscription.id, subscription.userId, plan);
      return { handled: true, activated };
    }

    await this.closePending(subscription.id, action);
    return { handled: true };
  }

  /** Setiap tengah malam WIB: turunkan user yang masa aktifnya habis dan tandai langganannya EXPIRED. */
  @Cron('0 0 * * *', { timeZone: 'Asia/Jakarta' })
  async expireSubscriptions(): Promise<void> {
    const now = new Date();
    try {
      const users = await this.prisma.user.updateMany({
        where: { subscriptionTier: { not: SubscriptionTier.FREE }, subscriptionExpiresAt: { lt: now } },
        data: { subscriptionTier: SubscriptionTier.FREE },
      });
      const subs = await this.prisma.subscription.updateMany({
        where: { status: SubscriptionStatus.ACTIVE, currentPeriodEnd: { lt: now } },
        data: { status: SubscriptionStatus.EXPIRED },
      });
      this.logger.log(`Downgrade ke FREE: ${users.count} user, ${subs.count} langganan kedaluwarsa`);
    } catch (e) {
      this.logger.error(`Cron downgrade gagal: ${String(e)}`);
    }
  }

  /** @returns true jika aktivasi baru terjadi, false jika order sudah pernah diproses. */
  private async activate(subscriptionId: string, userId: string, plan: PaidTier): Promise<boolean> {
    return this.prisma.$transaction(async (tx) => {
      // Klaim: hanya satu pemanggil yang berhasil mengaktifkan. currentPeriodEnd kosong = belum pernah
      // aktif, jadi uang yang masuk setelah event expired/failed (urutan tertukar) tetap dihitung.
      const claimed = await tx.subscription.updateMany({
        where: {
          id: subscriptionId,
          status: { not: SubscriptionStatus.ACTIVE },
          currentPeriodEnd: null,
        },
        data: { status: SubscriptionStatus.ACTIVE },
      });
      if (claimed.count === 0) return false;

      // Kunci baris user supaya dua pembayaran bersamaan tidak saling menimpa masa aktif
      await tx.$queryRaw(Prisma.sql`SELECT id FROM "users" WHERE id = ${userId} FOR UPDATE`);

      const user = await tx.user.findUniqueOrThrow({
        where: { id: userId },
        select: { subscriptionTier: true, subscriptionExpiresAt: true },
      });
      const now = new Date();
      const periodEnd = computePeriodEnd(now, plan, {
        tier: user.subscriptionTier,
        expiresAt: user.subscriptionExpiresAt,
      });

      await tx.user.update({
        where: { id: userId },
        data: { subscriptionTier: plan, subscriptionExpiresAt: periodEnd },
      });
      if (user.subscriptionTier === "FAMILY") {
        const device = { parentUserId: userId };
        if (plan === "FAMILY" && user.subscriptionExpiresAt && user.subscriptionExpiresAt > now) {
          await tx.deviceMember.updateMany({where: { device, validUntil: {gt: now} }, data: { validUntil: periodEnd }});
        } else {
          await tx.deviceMember.deleteMany({ where: { device } });
          await tx.familyInvite.deleteMany({ where: { device } });
        }
      }
      await tx.subscription.update({
        where: { id: subscriptionId },
        data: { currentPeriodEnd: periodEnd },
      });
      // Langganan sebelumnya sudah digantikan (diperpanjang atau diganti paket)
      await tx.subscription.updateMany({
        where: { userId, status: SubscriptionStatus.ACTIVE, id: { not: subscriptionId } },
        data: { status: SubscriptionStatus.EXPIRED },
      });
      return true;
    });
  }

  /** Hanya order yang masih PENDING yang bisa dibatalkan/kedaluwarsa; yang sudah ACTIVE tidak disentuh. */
  private async closePending(subscriptionId: string, action: NotificationAction): Promise<void> {
    await this.prisma.subscription.updateMany({
      where: { id: subscriptionId, status: SubscriptionStatus.PENDING },
      data: { status: action === 'EXPIRE' ? SubscriptionStatus.EXPIRED : SubscriptionStatus.CANCELED },
    });
  }

  private parseEvent(body: Record<string, unknown>): PaymentEvent | null {
    const data = body?.data as Record<string, unknown> | null | undefined;
    if (typeof body?.event_type !== 'string') throw new BadRequestException('Webhook tidak lengkap');
    if (typeof data?.order_id !== 'string') return null;
    return { eventType: body.event_type, orderId: data.order_id, amount: data.amount };
  }
}
