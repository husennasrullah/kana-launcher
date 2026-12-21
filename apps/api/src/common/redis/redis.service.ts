import { Inject, Injectable } from '@nestjs/common';
import Redis from 'ioredis';

@Injectable()
export class RedisService {
  constructor(@Inject('REDIS_CLIENT') private readonly redis: Redis) {}

  async set(key: string, value: string, ttlSeconds?: number): Promise<void> {
    if (ttlSeconds) {
      await this.redis.set(key, value, 'EX', ttlSeconds);
    } else {
      await this.redis.set(key, value);
    }
  }

  async get(key: string): Promise<string | null> {
    return this.redis.get(key);
  }

  async del(key: string): Promise<void> {
    await this.redis.del(key);
  }

  /** SET NX: true jika kunci baru dibuat, false jika sudah ada. Untuk dedupe/throttle. */
  async setIfAbsent(key: string, value: string, ttlSeconds: number): Promise<boolean> {
    const result = await this.redis.set(key, value, 'EX', ttlSeconds, 'NX');
    return result === 'OK';
  }

  /** Naikkan penghitung dan pasang TTL saat pertama dibuat, atomik di Redis. Untuk rate limit. */
  async hit(key: string, windowSeconds: number): Promise<{ count: number; ttlSeconds: number }> {
    const [count, ttlSeconds] = (await this.redis.eval(
      `local c = redis.call('INCR', KEYS[1])
       if c == 1 then redis.call('EXPIRE', KEYS[1], ARGV[1]) end
       return { c, redis.call('TTL', KEYS[1]) }`,
      1,
      key,
      windowSeconds,
    )) as [number, number];
    return { count, ttlSeconds };
  }

  async exists(key: string): Promise<boolean> {
    const count = await this.redis.exists(key);
    return count > 0;
  }
}
