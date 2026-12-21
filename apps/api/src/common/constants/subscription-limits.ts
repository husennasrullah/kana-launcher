import { SubscriptionTier } from '@prisma/client';

/** Batas jumlah device aktif per tier subscription. */
export const MAX_DEVICES_BY_TIER: Record<SubscriptionTier, number> = {
  FREE: 1,
  PREMIUM: 2,
  FAMILY: 5,
};

/** Batas jumlah app whitelist per device. null = tanpa batas. */
export const MAX_WHITELIST_APPS_BY_TIER: Record<SubscriptionTier, number | null> = {
  FREE: 5,
  PREMIUM: null,
  FAMILY: null,
};

/** Remote control (lock, pesan, tambah waktu, blokir app) hanya untuk paket berbayar. */
export const REMOTE_CONTROL_ALLOWED_BY_TIER: Record<SubscriptionTier, boolean> = {
  FREE: false,
  PREMIUM: true,
  FAMILY: true,
};

/** Berapa hari ke belakang (termasuk hari ini) laporan usage boleh dilihat. */
export const USAGE_HISTORY_DAYS_BY_TIER: Record<SubscriptionTier, number> = {
  FREE: 1, // hanya hari ini
  PREMIUM: 30,
  FAMILY: 90,
};
