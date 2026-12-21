import { ExecutionContext, HttpException } from '@nestjs/common';
import { Reflector } from '@nestjs/core';
import { RATE_LIMIT_KEY, RateLimitRule } from './rate-limit.decorator';
import { RateLimitGuard } from './rate-limit.guard';

describe('RateLimitGuard', () => {
  const counts = new Map<string, number>();
  const redis = {
    hit: jest.fn(async (key: string) => {
      const count = (counts.get(key) ?? 0) + 1;
      counts.set(key, count);
      return { count, ttlSeconds: 90 };
    }),
  };
  const setHeader = jest.fn();
  const guard = new RateLimitGuard(new Reflector(), redis as never);

  class TestController {}
  const contextFor = (rules: RateLimitRule[], ip: string, body: unknown = {}) => {
    const handler = function login() {};
    Reflect.defineMetadata(RATE_LIMIT_KEY, rules, handler);
    return {
      getHandler: () => handler,
      getClass: () => TestController,
      switchToHttp: () => ({ getRequest: () => ({ ip, body }), getResponse: () => ({ setHeader }) }),
    } as unknown as ExecutionContext;
  };

  beforeEach(() => {
    counts.clear();
    jest.clearAllMocks();
  });

  const perIp: RateLimitRule = { limit: 2, windowSeconds: 60, by: 'ip' };
  const perEmail: RateLimitRule = { limit: 2, windowSeconds: 60, by: 'ip+email' };

  it('meloloskan sampai batas lalu 429 dengan Retry-After', async () => {
    const ctx = contextFor([perIp], '1.1.1.1');
    await expect(guard.canActivate(ctx)).resolves.toBe(true);
    await expect(guard.canActivate(ctx)).resolves.toBe(true);
    const error = await guard.canActivate(ctx).catch((e: HttpException) => e);
    expect((error as HttpException).getStatus()).toBe(429);
    expect(setHeader).toHaveBeenCalledWith('Retry-After', '90');
  });

  it('menghitung tiap IP terpisah', async () => {
    for (const ip of ['1.1.1.1', '1.1.1.1', '2.2.2.2']) {
      await expect(guard.canActivate(contextFor([perIp], ip))).resolves.toBe(true);
    }
  });

  it('email yang sama dengan huruf/spasi berbeda dihitung satu; email lain terpisah', async () => {
    await guard.canActivate(contextFor([perEmail], '1.1.1.1', { email: 'a@b.id' }));
    await guard.canActivate(contextFor([perEmail], '1.1.1.1', { email: ' A@B.id ' }));
    await expect(guard.canActivate(contextFor([perEmail], '1.1.1.1', { email: 'a@b.id' }))).rejects.toThrow();
    await expect(guard.canActivate(contextFor([perEmail], '1.1.1.1', { email: 'c@d.id' }))).resolves.toBe(true);
  });

  it('body tanpa email atau bukan string tidak membuat error', async () => {
    await expect(guard.canActivate(contextFor([perEmail], '1.1.1.1', undefined))).resolves.toBe(true);
    await expect(guard.canActivate(contextFor([perEmail], '3.3.3.3', { email: { x: 1 } }))).resolves.toBe(true);
  });

  it('Redis gagal → request tetap diteruskan', async () => {
    redis.hit.mockRejectedValueOnce(new Error('down'));
    await expect(guard.canActivate(contextFor([perIp], '1.1.1.1'))).resolves.toBe(true);
  });
});
