import { CanActivate, ExecutionContext, HttpException, HttpStatus, Injectable, Logger } from '@nestjs/common';
import { Reflector } from '@nestjs/core';
import { createHash } from 'crypto';
import { Request, Response } from 'express';
import { RedisService } from '../redis/redis.service';
import { RATE_LIMIT_KEY, RateLimitRule } from './rate-limit.decorator';

/**
 * Penghitung per jendela waktu di Redis, dipasang lewat @RateLimit().
 * Batas per IP sengaja longgar: banyak pelanggan seluler berbagi satu IP publik (CGNAT).
 */
@Injectable()
export class RateLimitGuard implements CanActivate {
  private readonly logger = new Logger(RateLimitGuard.name);

  constructor(
    private readonly reflector: Reflector,
    private readonly redis: RedisService,
  ) {}

  async canActivate(context: ExecutionContext): Promise<boolean> {
    const rules = this.reflector.get<RateLimitRule[]>(RATE_LIMIT_KEY, context.getHandler()) ?? [];
    const request = context.switchToHttp().getRequest<Request>();
    const route = `${context.getClass().name}.${context.getHandler().name}`;

    for (const rule of rules) {
      const key = `ratelimit:${route}:${rule.by}:${this.subject(rule, request)}`;
      let hit: { count: number; ttlSeconds: number };
      try {
        hit = await this.redis.hit(key, rule.windowSeconds);
      } catch (e) {
        // Redis mati tidak boleh ikut mematikan login/pairing
        this.logger.error(`Rate limit dilewati, Redis gagal: ${String(e)}`);
        return true;
      }
      if (hit.count > rule.limit) {
        context.switchToHttp().getResponse<Response>().setHeader('Retry-After', String(hit.ttlSeconds));
        const minutes = Math.max(1, Math.ceil(hit.ttlSeconds / 60));
        throw new HttpException(
          `Terlalu banyak percobaan. Coba lagi dalam ${minutes} menit.`,
          HttpStatus.TOO_MANY_REQUESTS,
        );
      }
    }
    return true;
  }

  /** Guard berjalan sebelum ValidationPipe, jadi email di body belum tentu string. */
  private subject(rule: RateLimitRule, request: Request): string {
    const ip = request.ip ?? 'unknown';
    if (rule.by === 'ip') return ip;
    const email: unknown = request.body?.email;
    const normalized = typeof email === 'string' ? email.trim().toLowerCase() : '';
    return `${ip}:${createHash('sha256').update(normalized).digest('hex')}`;
  }
}
