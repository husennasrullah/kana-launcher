import {
  computePeriodEnd,
  effectiveTier,
  isPaidTier,
  PERIOD_DAYS,
  resolveNotificationAction,
} from './subscription-logic';
import { isValidSumopodSignature } from './sumopod-signature';

const DAY = 24 * 60 * 60 * 1000;
const NOW = new Date('2026-11-03T05:00:00Z');

describe('resolveNotificationAction', () => {
  it.each([
    ['payment.completed', 'ACTIVATE'],
    ['payment.failed', 'CANCEL'],
    ['payment.expired', 'EXPIRE'],
    ['payment.test', 'IGNORE'],
    ['payment.sesuatu_baru', 'IGNORE'],
  ])('%s -> %s', (event, expected) => {
    expect(resolveNotificationAction(event)).toBe(expected);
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

describe('isPaidTier', () => {
  it('hanya PREMIUM dan FAMILY', () => {
    expect(isPaidTier('PREMIUM')).toBe(true);
    expect(isPaidTier('FAMILY')).toBe(true);
    expect(isPaidTier('FREE')).toBe(false);
    expect(isPaidTier('toString')).toBe(false);
    expect(isPaidTier(undefined)).toBe(false);
  });

});

describe('SumoPod signature', () => {
  // Contoh publik dari dokumentasi Svix, bukan hasil hitungan kode ini
  const secret = 'whsec_MfKQ9r8GKYqrTwjUPD8ILPZIo2LaLaSw';
  const valid = 'v1,g0hM9SsE+OTPJTGt/tmIKtSyZlE3uFJELVlNIOLJ1OE=';
  const headers = { id: 'msg_p5jXN8AQM9LWM0D4loKWxJek', timestamp: '1614265330', signature: valid };
  const body = Buffer.from('{"test": 2432232314}');

  it('menerima contoh referensi', () => {
    expect(isValidSumopodSignature(secret, headers, body)).toBe(true);
  });

  it('menerima bila salah satu dari beberapa signature cocok (rotasi secret)', () => {
    const signature = `v1,c2FsYWg= ${valid}`;
    expect(isValidSumopodSignature(secret, { ...headers, signature }, body)).toBe(true);
  });

  it.each([
    ['id diubah', { ...headers, id: 'msg_lain' }, body, secret],
    ['timestamp diubah', { ...headers, timestamp: '1614265331' }, body, secret],
    ['body diubah', headers, Buffer.from('{"test":2432232314}'), secret],
    ['secret salah', headers, body, 'whsec_AAAA'],
    ['versi lain', { ...headers, signature: valid.replace('v1', 'v2') }, body, secret],
    ['signature kosong', { ...headers, signature: '' }, body, secret],
    ['tanpa header', {}, body, secret],
  ])('menolak bila %s', (_n, h, b, key) => {
    expect(isValidSumopodSignature(key, h, b)).toBe(false);
  });
});
