import {
  ConflictException,
  Injectable,
  UnauthorizedException,
} from '@nestjs/common';
import { ConfigService } from '@nestjs/config';
import { JwtService } from '@nestjs/jwt';
import * as bcrypt from 'bcrypt';
import { createHash, randomUUID } from 'crypto';
import { PrismaService } from '../common/prisma/prisma.service';
import { RedisService } from '../common/redis/redis.service';
import { LoginDto } from './dto/login.dto';
import { RegisterDto } from './dto/register.dto';
import { AuthTokens, JwtPayload } from './auth.types';

const BCRYPT_ROUNDS = 10;
const REFRESH_TTL_SECONDS = 7 * 24 * 60 * 60; // 7 hari
const refreshKey = (userId: string) => `refresh:${userId}`;

@Injectable()
export class AuthService {
  constructor(
    private readonly prisma: PrismaService,
    private readonly redis: RedisService,
    private readonly jwt: JwtService,
    private readonly config: ConfigService,
  ) {}

  async register(dto: RegisterDto) {
    const email = dto.email.toLowerCase();

    const existing = await this.prisma.user.findUnique({ where: { email } });
    if (existing) {
      throw new ConflictException('Email sudah terdaftar');
    }

    const passwordHash = await bcrypt.hash(dto.password, BCRYPT_ROUNDS);
    const user = await this.prisma.user.create({
      data: { email, name: dto.name, passwordHash },
      select: { id: true, email: true, name: true, subscriptionTier: true },
    });

    const tokens = await this.issueTokens({ sub: user.id, email: user.email });
    return { user, ...tokens };
  }

  async login(dto: LoginDto) {
    const email = dto.email.toLowerCase();

    const found = await this.prisma.user.findUnique({ where: { email } });
    // Pesan sama untuk email salah / password salah agar tidak membocorkan akun
    const valid =
      found && (await bcrypt.compare(dto.password, found.passwordHash));
    if (!found || !valid) {
      throw new UnauthorizedException('Email atau password salah');
    }

    const tokens = await this.issueTokens({ sub: found.id, email: found.email });
    return {
      user: {
        id: found.id,
        email: found.email,
        name: found.name,
        subscriptionTier: found.subscriptionTier,
      },
      ...tokens,
    };
  }

  /** Rotate: refresh token lama dibatalkan, pasangan token baru diterbitkan. */
  async refresh(refreshToken: string): Promise<AuthTokens> {
    let payload: JwtPayload;
    try {
      payload = await this.jwt.verifyAsync<JwtPayload>(refreshToken, {
        secret: this.config.getOrThrow<string>('JWT_REFRESH_SECRET'),
      });
    } catch {
      throw new UnauthorizedException('Refresh token tidak valid');
    }

    const storedHash = await this.redis.get(refreshKey(payload.sub));
    if (!storedHash || storedHash !== this.hashToken(refreshToken)) {
      throw new UnauthorizedException('Refresh token tidak valid');
    }

    return this.issueTokens({ sub: payload.sub, email: payload.email });
  }

  async logout(userId: string): Promise<void> {
    await this.redis.del(refreshKey(userId));
  }

  private async issueTokens(payload: JwtPayload): Promise<AuthTokens> {
    const [accessToken, refreshToken] = await Promise.all([
      this.jwt.signAsync(payload, {
        secret: this.config.getOrThrow<string>('JWT_SECRET'),
        expiresIn: this.config.get<string>('JWT_ACCESS_EXPIRES_IN') ?? '15m',
      }),
      this.jwt.signAsync(payload, {
        secret: this.config.getOrThrow<string>('JWT_REFRESH_SECRET'),
        expiresIn: this.config.get<string>('JWT_REFRESH_EXPIRES_IN') ?? '7d',
        jwtid: randomUUID(), // pastikan setiap refresh token unik agar rotasi efektif
      }),
    ]);

    // Simpan hash (bukan token mentah) di Redis
    await this.redis.set(
      refreshKey(payload.sub),
      this.hashToken(refreshToken),
      REFRESH_TTL_SECONDS,
    );

    return { accessToken, refreshToken };
  }

  private hashToken(token: string): string {
    return createHash('sha256').update(token).digest('hex');
  }
}
