import {
  BadRequestException,
  Injectable,
  Logger,
  UnauthorizedException,
} from '@nestjs/common';
import { Cron } from '@nestjs/schedule';
import { Prisma, SubscriptionStatus, SubscriptionTier } from '@prisma/client';
import { randomUUID } from 'crypto';
import { AuthUser } from '../auth/auth.types';
import { PrismaService } from '../common/prisma/prisma.service';
import { MidtransService } from './midtrans.service';
import {
  computePeriodEnd,
  effectiveTier,
  isPaidTier,
  NotificationAction,
  PaidTier,
  resolveNotificationAction,
  SUBSCRIPTION_PLANS,
} from './subscription-logic';

/** Field notifikasi Midtrans yang kita pakai. Midtrans mengirim banyak field lain; diabaikan. */
interface MidtransNotification {
  orderId: string;
  statusCode: string;
  grossAmount: string;
  signatureKey: string;
  transactionStatus: string;
  fraudStatus?: string;
}

@Injectable()
export class SubscriptionsService {
  private readonly logger = new Logger(SubscriptionsService.name);

  constructor(
    private readonly prisma: PrismaService,
    private readonly midtrans: MidtransService,
  ) {}

  /** Buat transaksi Snap. Baris disimpan dulu (PENDING) supaya webhook selalu menemukan order-nya. */
  async createTransaction(user: AuthUser, plan: PaidTier) {
    const { name, price } = SUBSCRIPTION_PLANS[plan];
    const orderId = `KL-${randomUUID()}`; // 39 karakter, batas Midtrans 50

    const subscription = await this.prisma.subscription.create({
      data: { userId: user.id, plan, midtransOrderId: orderId, status: SubscriptionStatus.PENDING },
      select: { id: true },
    });

    try {
      const snap = await this.midtrans.createSnapTransaction({
        orderId,
        grossAmount: price,
        itemId: plan,
        itemName: name,
        customerName: user.name,
        customerEmail: user.email,
      });

      await this.prisma.subscription.update({
        where: { id: subscription.id },
        data: { snapToken: snap.token },
      });

      return {
        orderId,
        plan,
        amount: price,
        snapToken: snap.token,
        redirectUrl: snap.redirectUrl,
      };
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
      expiresAt: tier === SubscriptionTier.FREE ? null : user.subscriptionExpiresAt,
      subscription,
    };
  }

  /**
   * Memproses notifikasi Midtrans. Aman dipanggil berulang (Midtrans mengirim ulang
   * bila tidak mendapat 2xx): aktivasi hanya terjadi sekali per order.
   */
  async handleWebhook(rawBody: Record<string, unknown>) {
    const n = this.parseNotification(rawBody);

    if (!this.midtrans.isValidSignature(n.signatureKey, n.orderId, n.statusCode, n.grossAmount)) {
      this.logger.warn(`Signature webhook tidak valid untuk order ${n.orderId}`);
      throw new UnauthorizedException('Signature tidak valid');
    }

    const subscription = await this.prisma.subscription.findUnique({
      where: { midtransOrderId: n.orderId },
      select: { id: true, userId: true, plan: true, status: true },
    });
    if (!subscription) {
      // Mis. "Test notification" dari dashboard Midtrans. 2xx supaya tidak di-retry terus.
      this.logger.warn(`Webhook untuk order tak dikenal: ${n.orderId}`);
      return { handled: false };
    }

    const action = resolveNotificationAction(n.transactionStatus, n.fraudStatus);

    if (action === 'ACTIVATE') {
      const plan = subscription.plan;
      if (!isPaidTier(plan) || Number(n.grossAmount) !== SUBSCRIPTION_PLANS[plan].price) {
        this.logger.error(
          `Jumlah bayar tidak cocok untuk order ${n.orderId}: ${n.grossAmount} (paket ${plan}). Tidak diaktifkan.`,
        );
        return { handled: false };
      }
      const activated = await this.activate(subscription.id, subscription.userId, plan);
      return { handled: true, activated };
    }

    if (action === 'CANCEL' || action === 'EXPIRE') {
      await this.closePending(subscription.id, action);
      return { handled: true };
    }

    return { handled: false };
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
      // Klaim: hanya satu pemanggil yang berhasil mengubah PENDING -> ACTIVE
      const claimed = await tx.subscription.updateMany({
        where: { id: subscriptionId, status: SubscriptionStatus.PENDING },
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

  private parseNotification(raw: Record<string, unknown>): MidtransNotification {
    const str = (key: string): string | undefined =>
      typeof raw?.[key] === 'string' && (raw[key] as string).length > 0 ? (raw[key] as string) : undefined;

    const orderId = str('order_id');
    const statusCode = str('status_code');
    const grossAmount = str('gross_amount');
    const signatureKey = str('signature_key');
    const transactionStatus = str('transaction_status');
    if (!orderId || !statusCode || !grossAmount || !signatureKey || !transactionStatus) {
      throw new BadRequestException('Notifikasi tidak lengkap');
    }
    return {
      orderId,
      statusCode,
      grossAmount,
      signatureKey,
      transactionStatus,
      fraudStatus: str('fraud_status'),
    };
  }
}
