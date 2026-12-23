import { SubscriptionTier } from '@prisma/client';

export type PaidTier = Exclude<SubscriptionTier, 'FREE'>;

export const PERIOD_DAYS = 30;
const DAY_MS = 24 * 60 * 60 * 1000;

export function isPaidTier(value: unknown): value is PaidTier {
  return value === 'PREMIUM' || value === 'FAMILY';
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

/** Menerjemahkan `event_type` webhook SumoPod ke tindakan. `payment.test` dan event baru diabaikan. */
export function resolveNotificationAction(eventType: string): NotificationAction {
  switch (eventType) {
    case 'payment.completed':
      return 'ACTIVATE';
    case 'payment.failed':
      return 'CANCEL';
    case 'payment.expired':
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
