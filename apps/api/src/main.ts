import { Response } from 'express';
import { NestExpressApplication } from '@nestjs/platform-express';
import { NestFactory } from '@nestjs/core';
import { ValidationPipe } from '@nestjs/common';
import { SwaggerModule, DocumentBuilder } from '@nestjs/swagger';
import { AppModule } from './app.module';
import { ResponseInterceptor } from './common/interceptors/response.interceptor';
import { HttpExceptionFilter } from './common/filters/http-exception.filter';

async function bootstrap() {
  const app = await NestFactory.create<NestExpressApplication>(AppModule, {
    rawBody: true, // signature webhook pembayaran dihitung dari body mentah
  });

  // Di production API hanya bisa dicapai lewat Nginx (satu proxy), jadi IP asli klien ada di
  // X-Forwarded-For. Tanpa ini semua request tampak dari IP Nginx dan rate limit kena bersama.
  if (process.env.NODE_ENV === 'production') app.set('trust proxy', 1);

  // Bounded inventory snapshots can exceed Express default 100 KB.
  app.useBodyParser('json', { limit: '512kb' });

  // ── CORS ──────────────────────────────────────────────────
  app.enableCors({
    origin: process.env.ALLOWED_ORIGINS?.split(',') ?? '*',
    methods: ['GET', 'POST', 'PATCH', 'PUT', 'DELETE', 'OPTIONS'],
    credentials: true,
  });

  // ── Global Validation Pipe ────────────────────────────────
  app.useGlobalPipes(
    new ValidationPipe({
      whitelist: true,          // Strip properties not in DTO
      forbidNonWhitelisted: true,
      transform: true,          // Auto-transform payloads to DTO instances
      transformOptions: {
        enableImplicitConversion: true,
      },
    }),
  );

  // ── Global Interceptor: standard response format ──────────
  app.useGlobalInterceptors(new ResponseInterceptor());

  // ── Global Exception Filter: standard error format ────────
  app.useGlobalFilters(new HttpExceptionFilter());

  // ── Swagger Docs ──────────────────────────────────────────
  if (process.env.NODE_ENV !== 'production') {
    const config = new DocumentBuilder()
      .setTitle('Kana API')
      .setDescription(
        'REST API untuk Kana Launcher (HP anak) dan Kana Parent (HP orang tua) — parental control untuk anak usia 3–9 tahun',
      )
      .setVersion('1.0')
      .addBearerAuth(
        { type: 'http', scheme: 'bearer', bearerFormat: 'JWT' },
        'JWT',
      )
      .addTag('Auth', 'Registrasi, login, dan refresh token')
      .addTag('Users', 'Manajemen profil orang tua')
      .addTag('Devices', 'Pairing dan manajemen device anak')
      .addTag('Whitelist', 'Manajemen app yang diizinkan')
      .addTag('Screen Time', 'Aturan jadwal dan batas waktu')
      .addTag('Usage Stats', 'Laporan penggunaan app')
      .addTag('Commands', 'Remote command ke device anak')
      .addTag('Subscriptions', 'Manajemen subscription dan payment')
      .build();

    const document = SwaggerModule.createDocument(app, config);
    SwaggerModule.setup('api/docs', app, document, {
      swaggerOptions: { persistAuthorization: true },
    });

    console.log(`Swagger docs: http://localhost:${process.env.PORT ?? 3000}/api/docs`);
  }

  // ── Health Check endpoint ─────────────────────────────────
  // Dipakai oleh Docker healthcheck
  const httpAdapter = app.getHttpAdapter();
  httpAdapter.get('/health', (_req, res: Response) => {
    res.status(200).json({ status: 'ok', timestamp: new Date().toISOString() });
  });

  if (process.env.KANA_BETA_DIR) {
    app.useStaticAssets(process.env.KANA_BETA_DIR + "/site", {
      setHeaders: (res: Response) => {
        res.setHeader("X-Robots-Tag", "noindex, nofollow");
        res.setHeader("Cache-Control", "no-store");
      },
    });
  }

  const port = process.env.PORT ?? 3000;
  await app.listen(port);
  console.log(`🚀 API running on http://localhost:${port}`);
}

bootstrap();
