import { SubscriptionTier } from '@prisma/client';

export type PaidTier = Exclude<SubscriptionTier, 'FREE'>;

/** Harga dalam Rupiah (integer, sesuai gross_amount Midtrans) dan lama periode. */
export const SUBSCRIPTION_PLANS: Record<PaidTier, { name: string; price: number }> = {
  PREMIUM: { name: 'Kids Launcher Premium (1 bulan)', price: 29_000 },
  FAMILY: { name: 'Kids Launcher Family (1 bulan)', price: 49_000 },
};

export const PERIOD_DAYS = 30;
const DAY_MS = 24 * 60 * 60 * 1000;

export function isPaidTier(value: unknown): value is PaidTier {
  return typeof value === 'string' && Object.prototype.hasOwnProperty.call(SUBSCRIPTION_PLANS, value);
}

/**
 * Tier yang berlaku saat ini. Cron downgrade hanya jalan tiap tengah malam, jadi tanpa ini
 * user yang masa aktifnya habis siang hari masih menikmati fitur berbayar sampai tengah malam.
 */
export function effectiveTier(
  tier: SubscriptionTier,
  expiresAt: Date | null,
  now: Date,
): SubscriptionTier {
  if (tier === 'FREE') return tier;
  return expiresAt !== null && expiresAt > now ? tier : 'FREE';
}

export type NotificationAction = 'ACTIVATE' | 'CANCEL' | 'EXPIRE' | 'IGNORE';

/**
 * Menerjemahkan status notifikasi Midtrans ke tindakan.
 * - settlement: pembayaran lunas.
 * - capture (kartu kredit): lunas hanya bila fraud_status = accept; "challenge" menunggu
 *   keputusan merchant (notifikasi berikutnya), jadi diabaikan dulu.
 * - pending, refund, chargeback, dll: tidak mengubah apa pun.
 */
export function resolveNotificationAction(
  transactionStatus: string,
  fraudStatus?: string,
): NotificationAction {
  switch (transactionStatus) {
    case 'settlement':
      return 'ACTIVATE';
    case 'capture':
      if (fraudStatus === 'accept') return 'ACTIVATE';
      if (fraudStatus === 'deny') return 'CANCEL';
      return 'IGNORE';
    case 'deny':
    case 'cancel':
    case 'failure':
      return 'CANCEL';
    case 'expire':
      return 'EXPIRE';
    default:
      return 'IGNORE';
  }
}

/**
 * Akhir periode berbayar yang baru.
 * Perpanjang paket yang sama yang masih aktif -> sisa masa aktif ditambahkan.
 * Selain itu (pertama kali, sudah habis, atau ganti paket) -> mulai dari sekarang.
 */
export function computePeriodEnd(
  now: Date,
  plan: PaidTier,
  current: { tier: SubscriptionTier; expiresAt: Date | null },
): Date {
  const stillActiveSamePlan =
    current.tier === plan && current.expiresAt !== null && current.expiresAt > now;
  const base = stillActiveSamePlan ? (current.expiresAt as Date) : now;
  return new Date(base.getTime() + PERIOD_DAYS * DAY_MS);
}
