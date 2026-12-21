import {
  computePeriodEnd,
  effectiveTier,
  isPaidTier,
  PERIOD_DAYS,
  resolveNotificationAction,
  SUBSCRIPTION_PLANS,
} from './subscription-logic';
import { computeMidtransSignature, isValidMidtransSignature } from './midtrans-signature';

const DAY = 24 * 60 * 60 * 1000;
const NOW = new Date('2026-11-03T05:00:00Z');

describe('resolveNotificationAction', () => {
  it.each([
    ['settlement', undefined, 'ACTIVATE'],
    ['capture', 'accept', 'ACTIVATE'],
    ['capture', 'challenge', 'IGNORE'],
    ['capture', undefined, 'IGNORE'],
    ['capture', 'deny', 'CANCEL'],
    ['deny', undefined, 'CANCEL'],
    ['cancel', undefined, 'CANCEL'],
    ['failure', undefined, 'CANCEL'],
    ['expire', undefined, 'EXPIRE'],
    ['pending', undefined, 'IGNORE'],
    ['refund', undefined, 'IGNORE'],
    ['chargeback', undefined, 'IGNORE'],
    ['sesuatu_baru', undefined, 'IGNORE'],
  ])('%s / fraud=%s -> %s', (status, fraud, expected) => {
    expect(resolveNotificationAction(status, fraud)).toBe(expected);
  });
});

describe('computePeriodEnd', () => {
  it('pertama kali: sekarang + 30 hari', () => {
    const end = computePeriodEnd(NOW, 'PREMIUM', { tier: 'FREE', expiresAt: null });
    expect(end.getTime()).toBe(NOW.getTime() + PERIOD_DAYS * DAY);
  });

  it('perpanjang paket sama yang masih aktif: sisa masa aktif ditambahkan', () => {
    const expiresAt = new Date(NOW.getTime() + 10 * DAY);
    const end = computePeriodEnd(NOW, 'PREMIUM', { tier: 'PREMIUM', expiresAt });
    expect(end.getTime()).toBe(expiresAt.getTime() + PERIOD_DAYS * DAY);
  });

  it('paket sama tapi sudah habis: mulai dari sekarang', () => {
    const expiresAt = new Date(NOW.getTime() - 2 * DAY);
    const end = computePeriodEnd(NOW, 'PREMIUM', { tier: 'PREMIUM', expiresAt });
    expect(end.getTime()).toBe(NOW.getTime() + PERIOD_DAYS * DAY);
  });

  it('ganti paket (PREMIUM -> FAMILY): mulai dari sekarang, sisa tidak dibawa', () => {
    const expiresAt = new Date(NOW.getTime() + 10 * DAY);
    const end = computePeriodEnd(NOW, 'FAMILY', { tier: 'PREMIUM', expiresAt });
    expect(end.getTime()).toBe(NOW.getTime() + PERIOD_DAYS * DAY);
  });

  it('tier berbayar tanpa expiresAt (data rusak): mulai dari sekarang', () => {
    const end = computePeriodEnd(NOW, 'PREMIUM', { tier: 'PREMIUM', expiresAt: null });
    expect(end.getTime()).toBe(NOW.getTime() + PERIOD_DAYS * DAY);
  });
});

describe('effectiveTier', () => {
  it('FREE tetap FREE', () => {
    expect(effectiveTier('FREE', null, NOW)).toBe('FREE');
    expect(effectiveTier('FREE', new Date(NOW.getTime() + DAY), NOW)).toBe('FREE');
  });
  it('berbayar & belum habis -> tier-nya', () => {
    expect(effectiveTier('FAMILY', new Date(NOW.getTime() + 1), NOW)).toBe('FAMILY');
  });
  it('berbayar & sudah habis (termasuk tepat sekarang) -> FREE', () => {
    expect(effectiveTier('PREMIUM', new Date(NOW.getTime() - 1), NOW)).toBe('FREE');
    expect(effectiveTier('PREMIUM', NOW, NOW)).toBe('FREE');
  });
  it('berbayar tanpa expiresAt -> FREE', () => {
    expect(effectiveTier('PREMIUM', null, NOW)).toBe('FREE');
  });
});

describe('isPaidTier / harga', () => {
  it('hanya PREMIUM dan FAMILY', () => {
    expect(isPaidTier('PREMIUM')).toBe(true);
    expect(isPaidTier('FAMILY')).toBe(true);
    expect(isPaidTier('FREE')).toBe(false);
    expect(isPaidTier('toString')).toBe(false);
    expect(isPaidTier(undefined)).toBe(false);
  });
  it('harga sesuai paket', () => {
    expect(SUBSCRIPTION_PLANS.PREMIUM.price).toBe(29000);
    expect(SUBSCRIPTION_PLANS.FAMILY.price).toBe(49000);
  });
});

describe('Midtrans signature', () => {
  const key = 'SB-Mid-server-test';

  it('SHA512 hex 128 karakter, deterministik', () => {
    const sig = computeMidtransSignature('ORDER-1', '200', '29000.00', key);
    expect(sig).toMatch(/^[0-9a-f]{128}$/);
    expect(computeMidtransSignature('ORDER-1', '200', '29000.00', key)).toBe(sig);
  });

  it('cocok dengan nilai referensi dari sha512sum("ORDER-120029000.00SB-Mid-server-test")', () => {
    expect(computeMidtransSignature('ORDER-1', '200', '29000.00', key)).toBe(
      '3ea510c91829b4d284428c77e604374e8abca3c62cad4f079943d734845f51e02b5ff4b920e744e827210a20deb549bceb43a8200f6700bd5e01dbbc433e7a58',
    );
  });

  it('menerima signature yang benar', () => {
    const sig = computeMidtransSignature('ORDER-1', '200', '29000.00', key);
    expect(isValidMidtransSignature(sig, 'ORDER-1', '200', '29000.00', key)).toBe(true);
  });

  it.each([
    ['order_id diubah', 'ORDER-2', '200', '29000.00', key],
    ['status_code diubah', 'ORDER-1', '201', '29000.00', key],
    ['gross_amount diubah', 'ORDER-1', '200', '1.00', key],
    ['server key salah', 'ORDER-1', '200', '29000.00', 'kunci-lain'],
  ])('menolak bila %s', (_n, orderId, status, amount, k) => {
    const sig = computeMidtransSignature('ORDER-1', '200', '29000.00', key);
    expect(isValidMidtransSignature(sig, orderId, status, amount, k)).toBe(false);
  });

  it('menolak signature kosong / panjang berbeda tanpa melempar', () => {
    expect(isValidMidtransSignature('', 'ORDER-1', '200', '29000.00', key)).toBe(false);
    expect(isValidMidtransSignature('abc', 'ORDER-1', '200', '29000.00', key)).toBe(false);
  });
});
