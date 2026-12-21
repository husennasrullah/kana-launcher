import { applyDecorators, SetMetadata, UseGuards } from '@nestjs/common';
import { RateLimitGuard } from './rate-limit.guard';

export const RATE_LIMIT_KEY = 'rateLimit';

export interface RateLimitRule {
  limit: number;
  windowSeconds: number;
  /** 'ip' = per alamat IP; 'ip+email' = per IP dan email di body, supaya satu akun tidak bisa ditebak terus. */
  by: 'ip' | 'ip+email';
}

/** Batasi endpoint sensitif. Semua aturan harus lolos; melewati salah satunya → 429. */
export const RateLimit = (...rules: RateLimitRule[]) =>
  applyDecorators(SetMetadata(RATE_LIMIT_KEY, rules), UseGuards(RateLimitGuard));
