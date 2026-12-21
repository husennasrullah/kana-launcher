/**
 * Acuan "hari" untuk laporan usage dan batas harian: WIB (UTC+7).
 * Target pasar Indonesia dan WIB tidak memakai DST, jadi offset tetap sudah cukup.
 */
const APP_UTC_OFFSET_MS = 7 * 60 * 60 * 1000;
const DAY_MS = 24 * 60 * 60 * 1000;

/** Instant UTC untuk pukul 00:00 waktu lokal pada hari yang memuat `date`. */
export function startOfLocalDay(date: Date): Date {
  const shifted = new Date(date.getTime() + APP_UTC_OFFSET_MS);
  shifted.setUTCHours(0, 0, 0, 0);
  return new Date(shifted.getTime() - APP_UTC_OFFSET_MS);
}

/** Hari dalam seminggu menurut waktu lokal: 0 = Minggu ... 6 = Sabtu (sama dengan ScreenTimeRule.dayOfWeek). */
export function localDayOfWeek(date: Date): number {
  return new Date(date.getTime() + APP_UTC_OFFSET_MS).getUTCDay();
}

export function addDays(date: Date, days: number): Date {
  return new Date(date.getTime() + days * DAY_MS);
}

/** Format YYYY-MM-DD menurut waktu lokal. */
export function toLocalDateString(date: Date): string {
  return new Date(date.getTime() + APP_UTC_OFFSET_MS).toISOString().slice(0, 10);
}

/** Parse YYYY-MM-DD (waktu lokal) menjadi instant awal hari; null jika tidak valid. */
export function parseLocalDate(value: string): Date | null {
  const parsed = new Date(`${value}T00:00:00+07:00`);
  return Number.isNaN(parsed.getTime()) ? null : parsed;
}
