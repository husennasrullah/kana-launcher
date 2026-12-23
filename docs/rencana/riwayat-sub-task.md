# Riwayat Sub-Task 1–48

> **Arsip, bukan rencana aktif.** Pekerjaan yang masih terbuka ada di [rencana kerja](rencana-kerja.md).
>
> - "Kids Launcher" dan "Parent App" adalah nama lama Kana Launcher dan Kana Parent. Midtrans sudah diganti SumoPod di Sub-Task 32.
> - Ikuti baris **Status** tiap sub-task. Kotak `[ ]` di Sub-Task 1–7 dan 21 tidak pernah dicentang meskipun pekerjaannya selesai.
> - Sebagian gambar dan dokumen desain lama yang disebut di sini sudah dihapus. Sebagian besar masih ada di riwayat Git pada commit `ad569fd`.

## Top-Level Overview

**Tujuan:**
Membangun platform SaaS berbasis Android Launcher khusus untuk anak di bawah 10 tahun, dengan sistem kontrol orang tua jarak jauh, subscription freemium berbasis SumoPod (QRIS; semula Midtrans, diganti di Sub-Task 32), dan backend self-hosted di VPS.

**Scope:**
Tiga komponen utama dalam satu monorepo:
1. **Kids Launcher** — Android app yang berfungsi sebagai home screen penuh di HP anak
2. **Parent App** — Android app untuk orang tua memantau dan mengontrol dari jarak jauh
3. **Backend API** — NestJS REST API dengan PostgreSQL, Redis, self-hosted di VPS via Docker

**Target Pengguna:**
- Orang tua usia 28–40 tahun yang memberikan HP/tablet kepada anak usia 3–9 tahun
- Pasar utama: Indonesia

**Model Bisnis:**
- Free: 1 device, 5 app whitelist, screen time basic
- Premium (Rp 29.000/bulan): 2 device, unlimited app, remote control, laporan 30 hari
- Family (Rp 49.000/bulan): 5 device, semua fitur, misi harian, reward system

**Pendekatan Teknis:**
- Android: Kotlin + Jetpack Compose + MVVM + Hilt + Room + DataStore
- Backend: NestJS (TypeScript) + Prisma ORM + PostgreSQL + Redis
- Realtime push command: Firebase FCM
- Payment: SumoPod Managed Payment (QRIS)
- Deployment: VPS (Docker Compose + Nginx + Let's Encrypt)
- CI/CD: GitHub Actions → SSH deploy ke VPS

---

## Sub-Task 1 — Setup Monorepo & Infrastruktur Dasar

**Status:** [x] done

### Intent
Menyiapkan fondasi project: struktur folder monorepo, konfigurasi Docker Compose untuk semua service (API, PostgreSQL, Redis, Nginx), konfigurasi Nginx reverse proxy + SSL, dan pipeline CI/CD GitHub Actions ke VPS.

### Expected Outcomes
- Struktur folder monorepo `kids-saas/` terbentuk lengkap
- `docker-compose.yml` dapat menjalankan semua service sekaligus
- Nginx melayani HTTPS dengan Let's Encrypt
- GitHub Actions berhasil deploy ke VPS saat push ke branch `main`
- Environment variables terkelola rapi via `.env`

### Todo List
- [ ] Buat struktur folder root monorepo: `apps/api`, `apps/kids-launcher`, `apps/parent-app`, `packages/shared`
- [ ] Buat `docker-compose.yml` dengan service: `api`, `postgres`, `redis`, `nginx`
- [ ] Buat `docker-compose.override.yml` untuk kebutuhan local dev (port expose, hot reload)
- [ ] Buat `.env.example` dengan semua variabel yang dibutuhkan
- [ ] Buat konfigurasi Nginx: reverse proxy ke API port 3000, redirect HTTP → HTTPS
- [ ] Setup Certbot untuk otomasi SSL Let's Encrypt
- [ ] Buat `scripts/setup-vps.sh`: install Docker, Docker Compose, clone repo, setup env
- [ ] Buat `scripts/backup-db.sh`: dump PostgreSQL + upload ke Cloudflare R2/S3, jalankan via cron
- [ ] Buat `.github/workflows/deploy.yml`: build Docker image → push ke GHCR → SSH ke VPS → `docker compose up -d`
- [ ] Buat `.github/workflows/pr-check.yml`: lint + test pada setiap PR
- [ ] Buat `README.md` root dengan instruksi setup lokal dan deployment

### Relevant Context
- VPS: Ubuntu 24.04, Docker + Docker Compose
- Domain akan diarahkan ke IP VPS via DNS
- GitHub Container Registry (GHCR) digunakan sebagai image registry gratis
- SSL via Certbot (certbot/certbot Docker image)

---

## Sub-Task 2 — Backend API: Setup Project & Prisma Schema

**Status:** [x] done

### Intent
Menyiapkan project NestJS, mendefinisikan seluruh skema database via Prisma, dan memastikan koneksi ke PostgreSQL berjalan. Ini adalah fondasi untuk semua modul API berikutnya.

### Expected Outcomes
- Project NestJS berjalan di `apps/api/`
- `prisma/schema.prisma` mendefinisikan semua model dengan relasi yang benar
- Migration pertama berhasil dijalankan
- Seed data tersedia untuk development
- Swagger UI tersedia di `/api/docs`

### Todo List
- [ ] Init project NestJS dengan TypeScript strict mode
- [ ] Install dependencies: `@nestjs/config`, `@nestjs/jwt`, `@nestjs/swagger`, `class-validator`, `class-transformer`, `bcrypt`, `firebase-admin`, `ioredis`
- [ ] Install Prisma: `prisma`, `@prisma/client`
- [ ] Buat `prisma/schema.prisma` dengan model berikut:
  - `User` (id, email, name, passwordHash, subscriptionTier, subscriptionExpiresAt, stripeCustomerId, createdAt)
  - `ChildDevice` (id, parentUserId, deviceName, fcmToken, pinHash, isActive, lastSeenAt, createdAt)
  - `WhitelistedApp` (id, childDeviceId, packageName, appName, appIconUrl, dailyLimitMinutes, isEnabled)
  - `ScreenTimeRule` (id, childDeviceId, dayOfWeek, allowedFrom, allowedUntil, totalDailyLimitMinutes)
  - `UsageEvent` (id, childDeviceId, packageName, durationSeconds, eventType, createdAt)
  - `RemoteCommand` (id, childDeviceId, commandType, payload JSON, status, createdAt, executedAt)
  - `Subscription` (id, userId, plan, midtransOrderId, currentPeriodEnd, status)
  - `PairingCode` (id, userId, code, expiresAt, isUsed)
- [ ] Jalankan `prisma migrate dev` untuk migration pertama
- [ ] Buat `prisma/seed.ts` dengan data dummy: 1 user, 1 device, beberapa app whitelist
- [ ] Buat `PrismaService` sebagai singleton global
- [ ] Konfigurasi `ConfigModule` untuk baca `.env`
- [ ] Setup Swagger dengan `@ApiTags` di setiap controller
- [ ] Buat `ResponseInterceptor` untuk standard response format: `{ success, data, message }`
- [ ] Buat `HttpExceptionFilter` untuk standard error response

### Relevant Context
- File: `apps/api/prisma/schema.prisma`
- File: `apps/api/src/common/prisma/prisma.service.ts`
- File: `apps/api/src/common/interceptors/response.interceptor.ts`
- Enum `SubscriptionTier`: `FREE`, `PREMIUM`, `FAMILY`
- Enum `CommandType`: `LOCK_NOW`, `UNLOCK`, `SEND_MESSAGE`, `EXTEND_TIME`, `BLOCK_APP`
- Enum `CommandStatus`: `PENDING`, `DELIVERED`, `EXECUTED`

---

## Sub-Task 3 — Backend API: Auth Module

**Status:** [x] done

### Intent
Membangun sistem autentikasi lengkap untuk akun orang tua: registrasi, login, JWT access token + refresh token, dan logout. Ini diperlukan oleh semua modul lain sebagai guard.

### Expected Outcomes
- `POST /auth/register` membuat akun baru, return JWT
- `POST /auth/login` validasi kredensial, return JWT + refresh token
- `POST /auth/refresh` rotate refresh token
- `POST /auth/logout` invalidasi refresh token
- `JwtGuard` bisa dipakai di semua controller lain
- Password di-hash dengan bcrypt

### Todo List
- [ ] Buat `AuthModule` dengan import `JwtModule`, `PassportModule`
- [ ] Buat `RegisterDto`: email (email), name (string), password (min 8 char)
- [ ] Buat `LoginDto`: email, password
- [ ] Buat `AuthService.register()`: cek email duplikat, hash password, buat user, issue JWT
- [ ] Buat `AuthService.login()`: validasi email+password, issue access token (15 menit) + refresh token (7 hari)
- [ ] Buat `AuthService.refresh()`: validasi refresh token di Redis, issue token baru
- [ ] Buat `AuthService.logout()`: hapus refresh token dari Redis
- [ ] Buat `JwtStrategy` untuk validasi access token
- [ ] Buat `JwtGuard` (`@UseGuards(JwtAuthGuard)`)
- [ ] Buat `CurrentUser` decorator untuk ambil user dari request
- [ ] Buat `AuthController` dengan endpoint register, login, refresh, logout
- [ ] Simpan refresh token di Redis dengan key `refresh:{userId}`, TTL 7 hari

### Relevant Context
- File: `apps/api/src/auth/`
- File: `apps/api/src/common/guards/jwt.guard.ts`
- File: `apps/api/src/common/decorators/current-user.decorator.ts`
- Refresh token disimpan di Redis, bukan database (lebih cepat untuk invalidasi)

---

## Sub-Task 4 — Backend API: Device Pairing & Management

**Status:** [x] done

> **Catatan implementasi:** divalidasi dengan `tsc` + `nest build` saja; belum diuji end-to-end ke database. Detail desain device token ada di `AGENTS.md` bagian 7.F.

> **Verifikasi ke DB (2026-11-03):** diuji end-to-end ke Postgres 16 + Redis 7 sementara (container sudah dihapus), 39 dari 41 cek lolos; 2 sisanya salah ekspektasi skrip uji, bukan bug API. Tercakup: race pairing 5 request serentak dengan 1 kode (tepat 1 sukses), limit FREE (5 app, 403), duplikat whitelist (409), validasi screen time, agregasi `$queryRaw` zona WIB (batas tengah malam benar, `APP_OPEN` tidak dihitung, event masa depan dipotong), batas riwayat tier (403), alur command PENDING→EXECUTED, throttle Redis notif limit/blocked app, device token mati langsung (401) setelah device dihapus. **Tidak teruji:** pengiriman FCM sungguhan (tanpa service account), dan status DELIVERED.

### Intent
Membangun sistem pairing antara Kids Launcher dan akun orang tua. Orang tua generate pairing code dari Parent App, anak input kode tersebut di Kids Launcher untuk menghubungkan device.

### Expected Outcomes
- `POST /devices/generate-pairing-code` generate 6-karakter kode unik, expire 10 menit
- `POST /devices/pair` Kids Launcher kirim kode + FCM token → device terhubung ke akun
- `GET /devices` list semua device milik orang tua
- `PATCH /devices/:id` update nama device
- `DELETE /devices/:id` hapus device
- Free tier hanya boleh punya 1 device aktif
- Premium boleh 2 device, Family boleh 5 device

### Todo List
- [ ] Buat `DevicesModule`
- [ ] Buat `GeneratePairingCodeDto`, `PairDeviceDto` (code, fcmToken, deviceName)
- [ ] Buat `DevicesService.generatePairingCode()`: buat kode acak 6 karakter alfanumerik, simpan di DB dengan expiry 10 menit
- [ ] Buat `DevicesService.pairDevice()`: validasi kode belum expired + belum dipakai, cek limit tier, buat record `ChildDevice`, tandai kode terpakai
- [ ] Buat `DevicesService.getDevices()`: list device milik user yang sedang login
- [ ] Buat `DevicesService.updateDevice()`: update nama device
- [ ] Buat `DevicesService.removeDevice()`: soft delete (set `isActive = false`)
- [ ] Buat `SubscriptionGuard` yang cek jumlah device vs batas tier
- [ ] Buat `DevicesController` dengan semua endpoint
- [ ] Update `lastSeenAt` device saat Kids Launcher sync

### Relevant Context
- File: `apps/api/src/devices/`
- Pairing code disimpan di tabel `PairingCode` di PostgreSQL
- Device diidentifikasi oleh `id` (UUID) yang disimpan di Kids Launcher via DataStore
- FCM token disimpan di `ChildDevice.fcmToken` dan diupdate setiap kali token refresh

---

## Sub-Task 5 — Backend API: Whitelist, Screen Time & Usage Stats

**Status:** [x] done

> **Catatan implementasi:** divalidasi dengan `tsc` + `nest build` saja; belum diuji end-to-end ke database. Query agregasi usage memakai SQL mentah (`$queryRaw`) dengan zona `Asia/Jakarta`, jadi **wajib diuji ke Postgres sungguhan** sebelum dianggap benar. Hanya event `APP_CLOSE` yang dihitung ke durasi. Endpoint baca untuk Kids Launcher ada di `/device/apps` dan `/device/screen-time` (device token). Fitur "notifikasi ke orang tua saat limit tercapai" dipindah ke Sub-Task 6 karena butuh FCM; `getDailyTotal()` sudah tersedia untuk itu.

> **Verifikasi ke DB (2026-11-03):** diuji end-to-end ke Postgres 16 + Redis 7 sementara (container sudah dihapus), 39 dari 41 cek lolos; 2 sisanya salah ekspektasi skrip uji, bukan bug API. Tercakup: race pairing 5 request serentak dengan 1 kode (tepat 1 sukses), limit FREE (5 app, 403), duplikat whitelist (409), validasi screen time, agregasi `$queryRaw` zona WIB (batas tengah malam benar, `APP_OPEN` tidak dihitung, event masa depan dipotong), batas riwayat tier (403), alur command PENDING→EXECUTED, throttle Redis notif limit/blocked app, device token mati langsung (401) setelah device dihapus. **Tidak teruji:** pengiriman FCM sungguhan (tanpa service account), dan status DELIVERED.

### Intent
Tiga modul yang saling terkait: whitelist app yang boleh diakses anak, aturan screen time (jadwal + batas harian), dan penerimaan + agregasi data penggunaan yang dikirim Kids Launcher.

### Expected Outcomes
- CRUD whitelist app per device
- Free tier enforce max 5 app
- CRUD aturan screen time (per hari, jam boleh pakai, limit menit)
- `POST /usage` terima batch usage events dari Kids Launcher
- `GET /usage/:deviceId` return agregasi usage per app per hari (dengan filter date range)

### Todo List

**Whitelist:**
- [ ] Buat `WhitelistModule`
- [ ] Buat `AddAppDto`: packageName, appName, appIconUrl, dailyLimitMinutes (optional)
- [ ] Buat `WhitelistService.getApps()`: list app whitelist untuk device
- [ ] Buat `WhitelistService.addApp()`: cek limit free tier (max 5), tambah app
- [ ] Buat `WhitelistService.removeApp()`: hapus app dari whitelist
- [ ] Buat `WhitelistService.toggleApp()`: enable/disable app tanpa hapus
- [ ] Buat `WhitelistController`

**Screen Time:**
- [ ] Buat `ScreenTimeModule`
- [ ] Buat `UpsertScreenTimeRuleDto`: dayOfWeek (0-6), allowedFrom, allowedUntil, totalDailyLimitMinutes
- [ ] Buat `ScreenTimeService.getRules()`: list semua aturan untuk device
- [ ] Buat `ScreenTimeService.upsertRule()`: buat atau update aturan per hari
- [ ] Buat `ScreenTimeService.deleteRule()`: hapus aturan hari tertentu
- [ ] Buat `ScreenTimeController`

**Usage Stats:**
- [ ] Buat `UsageStatsModule`
- [ ] Buat `SyncUsageDto`: array of `{ packageName, durationSeconds, eventType, timestamp }`
- [ ] Buat `UsageStatsService.syncUsage()`: simpan batch events, update `lastSeenAt` device
- [ ] Buat `UsageStatsService.getUsageSummary()`: agregasi total per app per hari, return untuk parent dashboard
- [ ] Buat `UsageStatsService.getDailyTotal()`: total screen time hari ini untuk device tertentu (dipakai untuk enforce limit)
- [ ] Buat `UsageStatsController`
- [ ] Premium tier: history 30 hari. Free: hanya hari ini. Enforce di query.

### Relevant Context
- File: `apps/api/src/whitelist/`
- File: `apps/api/src/screen-time/`
- File: `apps/api/src/usage-stats/`
- Usage sync dilakukan Kids Launcher setiap 5 menit via background service
- `eventType` enum: `APP_OPEN`, `APP_CLOSE`, `DEVICE_LOCK`, `DEVICE_UNLOCK`

---

## Sub-Task 6 — Backend API: Remote Commands & Notifications

**Status:** [x] done

> **Catatan implementasi:** divalidasi dengan `tsc`, `nest build`, dan unit test `command-payload.spec.ts` (23 test lolos). **Belum diuji ke database/Redis/FCM sungguhan.** Perbedaan dari rencana awal: (1) endpoint ack dan pending untuk Kids Launcher ada di `GET /device/commands/pending` dan `PATCH /device/commands/:commandId/ack` (device token), bukan di `/devices/:id/...`; (2) ditambah `User.fcmToken` + `PATCH /users/me/fcm-token` dan `POST /device/blocked-attempt`; (3) `POST` command hanya untuk PREMIUM/FAMILY; (4) `FcmService` init malas dan tidak melempar bila `FIREBASE_SERVICE_ACCOUNT_JSON` kosong (command tetap tersimpan PENDING, bisa diambil lewat polling); (5) notifikasi limit dipicu di `UsageStatsService.syncUsage()` dan dibatasi sekali per hari lewat Redis `SET NX`.

> **Verifikasi ke DB (2026-11-03):** diuji end-to-end ke Postgres 16 + Redis 7 sementara (container sudah dihapus), 39 dari 41 cek lolos; 2 sisanya salah ekspektasi skrip uji, bukan bug API. Tercakup: race pairing 5 request serentak dengan 1 kode (tepat 1 sukses), limit FREE (5 app, 403), duplikat whitelist (409), validasi screen time, agregasi `$queryRaw` zona WIB (batas tengah malam benar, `APP_OPEN` tidak dihitung, event masa depan dipotong), batas riwayat tier (403), alur command PENDING→EXECUTED, throttle Redis notif limit/blocked app, device token mati langsung (401) setelah device dihapus. **Tidak teruji:** pengiriman FCM sungguhan (tanpa service account), dan status DELIVERED.

### Intent
Membangun sistem remote command yang memungkinkan orang tua mengirim perintah ke HP anak secara real-time via Firebase FCM. Perintah yang didukung: lock sekarang, unlock, kirim pesan, extend waktu, block app.

### Expected Outcomes
- `POST /devices/:id/commands` orang tua kirim command → langsung push via FCM ke HP anak
- Status command terlacak: `PENDING` → `DELIVERED` → `EXECUTED`
- `PATCH /devices/:id/commands/:commandId` Kids Launcher update status ke `EXECUTED`
- Orang tua dapat notifikasi FCM saat screen time anak habis
- Orang tua dapat notifikasi saat anak coba buka app yang diblokir

### Todo List
- [ ] Buat `NotificationsModule` dengan `FcmService` (Firebase Admin SDK)
- [ ] Buat `FcmService.sendToDevice()`: kirim data payload FCM ke single device token
- [ ] Buat `FcmService.sendToParent()`: kirim notifikasi ke FCM token parent device
- [ ] Buat `CommandsModule`
- [ ] Buat `CreateCommandDto`: commandType, payload (JSON optional), misal `{ message: "Makan dulu!" }` atau `{ packageName: "com.youtube" }`
- [ ] Buat `CommandsService.sendCommand()`: simpan command ke DB dengan status PENDING, trigger `FcmService.sendToDevice()` dengan data payload
- [ ] Buat `CommandsService.acknowledgeCommand()`: Kids Launcher call ini untuk update status ke EXECUTED
- [ ] Buat `CommandsService.getPendingCommands()`: Kids Launcher poll endpoint ini sebagai fallback jika FCM tidak diterima
- [ ] Buat `CommandsController`
- [ ] Tambahkan logika di `UsageStatsService`: saat daily total ≥ limit → trigger notifikasi ke FCM parent

### Relevant Context
- File: `apps/api/src/commands/`
- File: `apps/api/src/notifications/fcm.service.ts`
- FCM data payload format: `{ commandType: "LOCK_NOW", payload: "{...}" }`
- Firebase Admin SDK membutuhkan service account JSON dari environment variable

---

## Sub-Task 7 — Backend API: Subscription & Midtrans

**Status:** [x] done

> **Catatan implementasi:** divalidasi dengan `tsc`, `nest build`, dan 55 unit test (32 baru: mapping status Midtrans, perhitungan periode, `effectiveTier`, signature SHA512 dengan nilai referensi `sha512sum`). **Diuji ke Postgres 16 + Redis 7 (2026-11-03): 43 dari 43 cek webhook/aktivasi lolos**, ditambah cron downgrade (user kedaluwarsa → FREE, langganannya → EXPIRED; user yang masih aktif tidak tersentuh). Tercakup: signature salah 401, body tak lengkap 400, order tak dikenal 200, jumlah bayar tak cocok tidak mengaktifkan, replay + 5 replay serentak tidak menambah masa aktif, `cancel`/`expire` tidak mencabut order yang sudah ACTIVE, perpanjang (+30 hari dari expiry lama), ganti paket (mulai dari sekarang), 3 pembayaran serentak untuk satu user (= +90 hari, tidak saling menimpa, 1 ACTIVE tersisa), dan paket lewat masa aktif otomatis 403 di fitur berbayar sebelum cron jalan. **Belum teruji:** `POST /subscription/create` dengan kunci Midtrans sandbox asli. Dengan kunci palsu, request sampai ke Midtrans dan dijawab 401, lalu API mengembalikan 502 dan order ditandai CANCELED (perilaku yang benar), tapi respons sukses (`snapToken`/`redirectUrl`) belum pernah dilihat. Pembayaran sungguhan lewat Snap dan penembakan webhook dari Midtrans juga belum. Keputusan: (1) `MidtransService` memakai `fetch` bawaan Node 20 ke REST Snap, bukan SDK `midtrans-client` (hanya satu endpoint); URL sandbox/produksi dipilih dari `MIDTRANS_IS_PRODUCTION`. (2) Webhook mengaktifkan hanya bila `gross_amount` sama dengan harga paket dan hanya sekali per order (klaim `PENDING→ACTIVE` atomik, baris user dikunci `FOR UPDATE`). (3) Perpanjang paket yang sama menambah sisa masa aktif; ganti paket mulai dari sekarang (sisa tidak dibawa). (4) Periode 30 hari. (5) Cron `0 0 * * *` zona `Asia/Jakarta`. (6) Tambahan di luar plan: `effectiveTier()` dipakai `JwtStrategy` dan `DevicesService.pairDevice` supaya paket yang sudah lewat masa aktif langsung diperlakukan FREE tanpa menunggu cron tengah malam. (7) `SubscriptionGuard` + `@RequireTier()` tersedia tapi belum dipakai endpoint mana pun: enforcement tier yang ada masih lewat konstanta di service masing-masing.

### Intent
Membangun sistem subscription dengan payment gateway Midtrans Snap. Orang tua bisa upgrade plan dari Free ke Premium atau Family. Webhook dari Midtrans otomatis mengaktifkan premium setelah pembayaran berhasil.

### Expected Outcomes
- `POST /subscription/create` buat transaksi Midtrans, return `snap_token` untuk dibuka di WebView
- `POST /subscription/webhook` terima notifikasi Midtrans, update tier user
- `GET /subscription` return status subscription aktif
- Setelah periode habis, tier otomatis kembali ke FREE
- Fitur premium ter-enforce di semua endpoint yang relevan

### Todo List
- [ ] Buat `SubscriptionsModule`
- [ ] Buat `MidtransService`: wrapper Midtrans Node.js SDK untuk buat transaksi + verifikasi signature webhook
- [ ] Buat `CreateSubscriptionDto`: plan (`PREMIUM` | `FAMILY`)
- [ ] Buat `SubscriptionsService.createTransaction()`: generate order ID unik, buat Midtrans Snap transaction, simpan ke tabel `Subscription` dengan status PENDING
- [ ] Buat `SubscriptionsService.handleWebhook()`: verifikasi signature Midtrans, update `User.subscriptionTier` dan `User.subscriptionExpiresAt`
- [ ] Buat `SubscriptionsService.getActiveSubscription()`: return status subscription user yang sedang login
- [ ] Buat `SubscriptionsController`
- [ ] Buat scheduled job (cron setiap tengah malam): cek subscription yang sudah expired, downgrade ke FREE
- [ ] Buat `SubscriptionTierDecorator` dan `SubscriptionGuard` yang digunakan modul lain untuk enforce fitur

### Relevant Context
- File: `apps/api/src/subscriptions/`
- Midtrans Snap API: `https://app.midtrans.com/snap/v1/transactions`
- Webhook endpoint harus di-whitelist di dashboard Midtrans
- Harga: Premium Rp 29.000/bulan, Family Rp 49.000/bulan

---

## Sub-Task 8 — Kids Launcher: Setup Project & Fondasi

**Status:** [x] done (assembleDebug lolos; belum dijalankan di emulator/HP; FCM belum aktif karena belum ada google-services.json)

### Intent
Menyiapkan project Android untuk Kids Launcher dengan semua dependency, konfigurasi Hilt DI, Room database lokal, DataStore untuk preferensi, Retrofit untuk komunikasi API, dan AndroidManifest yang benar agar app bisa menjadi default launcher.

### Expected Outcomes
- Project Android Kotlin berjalan di `apps/kids-launcher/`
- App dapat di-set sebagai default launcher di Android
- Hilt DI terkonfigurasi
- Room database lokal tersedia untuk menyimpan whitelist dan usage events
- DataStore tersedia untuk menyimpan: device ID, pairing status, PIN hash, screen time settings
- Retrofit terkonfigurasi untuk komunikasi ke backend API
- Firebase SDK terkonfigurasi untuk terima FCM

### Todo List
- [x] Buat project Android dengan Kotlin + Jetpack Compose
- [x] Tambahkan dependencies di `build.gradle.kts`: Compose BOM, Hilt, Retrofit+Gson, Room, DataStore, Firebase BOM (messaging), Coil (load icon app)
- [x] Konfigurasi `AndroidManifest.xml`:
  - `QUERY_ALL_PACKAGES` permission untuk list semua app
  - `RECEIVE_BOOT_COMPLETED` permission untuk auto-start
  - `FOREGROUND_SERVICE` permission untuk usage tracking
  - `PACKAGE_USAGE_STATS` permission untuk UsageStatsManager
  - Intent filter `HOME` + `DEFAULT` di `HomeActivity` agar jadi launcher
- [x] Setup `AppModule.kt` (Hilt): provide Retrofit, Room, DataStore
- [x] Buat `AppDatabase.kt` (Room) dengan entity: `WhitelistedAppEntity`, `UsageEventEntity`
- [x] Buat `WhitelistedAppDao.kt`: query CRUD whitelist
- [x] Buat `UsageEventDao.kt`: insert event, query by date untuk sync
- [x] Buat `ChildSettingsDataStore.kt`: read/write deviceId, pairingToken, pinHash, lastSyncAt
- [x] Buat `ApiService.kt` (Retrofit interface): endpoint sync usage, get whitelist, get commands, pair device, ack command
- [x] Buat shared `android-library` module untuk konstanta bersama (CommandType, SubscriptionTier)

### Relevant Context
- File: `apps/kids-launcher/app/src/main/AndroidManifest.xml`
- File: `apps/kids-launcher/app/src/main/java/com/kidslaunch/launcher/di/AppModule.kt`
- `PACKAGE_USAGE_STATS` adalah permission yang harus di-grant manual di Settings → Special App Access
- Launcher intent filter: `android.intent.category.HOME` + `android.intent.category.DEFAULT`

---

## Sub-Task 9 — Kids Launcher: UI Screens

**Status:** [x] done (assembleDebug + 26 unit test lolos; BELUM dijalankan di HP/emulator, jadi tampilan, lock task, dan numpad belum diuji visual)

### Intent
Membangun semua layar Jetpack Compose di Kids Launcher dengan desain yang ramah anak: warna cerah, font besar/bulat, animasi sederhana. Semua layar harus responsif terhadap state (screen time, pesan, lock).

### Expected Outcomes
- Semua layar terbangun sesuai desain yang sudah dirancang
- Theme kids (warna + tipografi) teraplikasi konsisten
- Grid app responsif berdasarkan jumlah app whitelist
- Progress bar screen time berubah warna sesuai sisa waktu
- PIN dialog berfungsi dengan numpad 6 digit
- Pesan dari orang tua muncul sebagai overlay dialog
- Navigasi antar layar menggunakan Jetpack Navigation Compose

### Screens yang dibuat:

**Theme:**
- [x] Buat `KidsTheme.kt`: color palette cerah (Background: krem #FFF8F0, Primary: merah-oranye #FF6B6B, Secondary: teal #4ECDC4, Accent: kuning #FFE66D)
- [x] Buat `KidsTypography.kt`: Nunito font, ukuran besar (Greeting 28sp Bold, AppLabel 14sp SemiBold)
- [x] Buat `KidsShapes.kt`: corner radius besar, rounded

**Pairing Screen:**
- [x] `PairingActivity.kt`: TIDAK dibuat terpisah; pairing jadi route `pairing` di `KidsNavHost` dalam satu `HomeActivity` (dua Activity mempersulit kiosk mode). Ditambah `PinSetupScreen` (route `pin_setup`) agar PIN orang tua bisa dibuat setelah pairing.
- [x] `PairingScreen.kt`: input 6 karakter pairing code, tombol "Hubungkan", loading state
- [x] `PairingViewModel.kt`: call API pair, simpan deviceId ke DataStore

**Home Screen:**
- [x] `HomeActivity.kt`: set fullscreen, startLockTask(), setup back button disabled
- [x] `HomeScreen.kt`: greeting dinamis (pagi/siang/malam + nama anak), screen time progress bar, app grid, tombol parent lock (kecil pojok bawah)
- [x] `ScreenTimeBar.kt`: composable progress bar dengan warna dinamis (hijau → kuning → merah berdasarkan sisa waktu)
- [x] `AppGridItem.kt`: composable satu tile app (icon 80dp via Coil + PackageManager, label bawah, ripple tap)
- [x] `HomeViewModel.kt`: load whitelist dari Room, observe screen time state

**Screen Time Over Screen:**
- [x] `ScreenTimeOverScreen.kt`: karakter ilustrasi tidur, pesan ramah, info jam bisa main lagi, tombol "Minta Izin ke Ayah/Bunda" (kirim notifikasi ke parent)

**Bedtime Screen:**
- [x] `BedtimeScreen.kt`: ilustrasi malam hari (bulan + bintang), pesan, info waktu aktif besok

**Parent Unlock Dialog:**
- [x] `ParentUnlockDialog.kt`: overlay dialog, numpad 6 digit (tombol 0-9 + hapus + batal), animasi shake jika PIN salah, lockout 3x salah selama 1 menit
- [x] `ParentUnlockViewModel.kt`: validasi PIN via hash, handle lockout

**Parent Message Dialog:**
- [x] `ParentMessageDialog.kt`: overlay dialog muncul dari atas, ikon amplop, nama pengirim, isi pesan, tombol "Oke"

**Navigation:**
- [x] `KidsNavHost.kt`: routing antar screen berdasarkan state (paired?, screenTimeOver?, bedtime?, locked?)

### Relevant Context
- File: `apps/kids-launcher/app/src/main/java/com/kidslaunch/launcher/ui/`
- Grid layout: 2 kolom untuk 1-6 app, 3 kolom untuk 7+ app
- Screen time progress warna: sisa >50% = hijau, 25-50% = kuning, <25% = merah
- `startLockTask()` dipanggil di `HomeActivity.onResume()` untuk kiosk mode
- Status bar disembunyikan dengan `WindowCompat.setDecorFitsSystemWindows(window, false)`

---

## Sub-Task 10 — Kids Launcher: Background Services

**Status:** [x] done (assembleDebug + 50 unit test lolos; belum dijalankan di device/FCM sungguhan — lihat penyimpangan di bawah)

### Intent
Membangun foreground services yang berjalan terus-menerus di background untuk: melacak app yang sedang aktif, menghitung total screen time, mensinkronisasi data ke backend, dan menerima remote command dari orang tua via FCM.

### Expected Outcomes
- `UsageTrackingService` berjalan sebagai foreground service, deteksi app aktif setiap 3 detik
- Screen time terhitung akurat dan tersimpan lokal di Room
- Saat limit tercapai, layar anak otomatis terkunci
- Usage events di-sync ke backend setiap 5 menit
- Whitelist terbaru diambil dari backend setiap 15 menit
- Remote command dari FCM dieksekusi dalam <5 detik

### Todo List
- [x] Buat `UsageTrackingService.kt` (foreground service): gunakan `UsageStatsManager` untuk deteksi app foreground, simpan `UsageEventEntity` ke Room setiap pergantian app
- [x] Buat `ScreenTimeLockService.kt`: hitung total usage hari ini dari Room, bandingkan dengan limit dari DataStore, trigger lock screen jika limit tercapai, kirim notifikasi ke parent
- [x] Buat `SyncService.kt` (WorkManager periodic work): setiap 5 menit upload batch usage events ke `POST /usage`, setiap 15 menit fetch whitelist terbaru dari API dan update Room, update FCM token jika berubah
- [x] Buat `KidsFcmService.kt` (extends FirebaseMessagingService): terima data payload FCM, routing berdasarkan `commandType`: LOCK_NOW → show BedtimeScreen, UNLOCK → kembali ke HomeScreen, SEND_MESSAGE → show ParentMessageDialog, EXTEND_TIME → update screen time DataStore, call `POST /commands/:id/ack`
- [x] Buat `BootReceiver.kt` (BroadcastReceiver): auto-start `UsageTrackingService` dan `ScreenTimeLockService` setelah device reboot
- [x] Buat `ScreenOffReceiver.kt`: pause timer tracking saat layar mati, resume saat layar nyala
- [x] Buat notifikasi persistent (low priority) untuk foreground service agar tidak di-kill Android

### Catatan Penyimpangan dari Plan (Sub-Task 10)
- `ScreenTimeLockService` digabung ke `UsageTrackingService` (satu foreground service: deteksi app, hitung limit, tarik ke launcher, notifikasi).
- `SyncService` → `SyncWorkers.kt` (`UsageSyncWorker`, `ConfigSyncWorker`, `SyncScheduler`). Interval periodik **15 menit** (batas minimum WorkManager), bukan 5 menit; kekurangannya ditutup dengan sync langsung oleh service saat jatah habis.
- Polling `GET /device/commands/pending` tiap 30 detik sebagai fallback FCM; idempoten lewat `claimCommand()`.
- `ScreenOffReceiver` didaftarkan dinamis di service (bukan manifest).
- Ditambah layar `UsageAccessScreen` (route `USAGE_ACCESS`) untuk izin Usage Access.
- EXTEND_TIME dan BLOCK_APP disimpan lokal di DataStore (server tidak mengubah whitelist untuk BLOCK_APP).
- Belum teruji di device: foreground detection, tarik-pulang ke launcher, FCM, BootReceiver, WorkManager.

### Relevant Context
- File: `apps/kids-launcher/app/src/main/java/com/kidslaunch/launcher/service/`
- `UsageStatsManager` membutuhkan permission `PACKAGE_USAGE_STATS` (harus grant manual di Settings)
- WorkManager digunakan untuk periodic sync (lebih reliable dari AlarmManager)
- Foreground service notification channel harus dibuat di Application class

---

## Sub-Task 11 — Parent App: Setup Project & Navigasi

**Status:** [x] done (assembleDebug + 6 unit test lolos; belum dijalankan di device, FCM belum aktif)

### Intent
Menyiapkan project Android untuk Parent App: dependency, Hilt DI, Retrofit, DataStore untuk token auth, dan struktur navigasi utama menggunakan Jetpack Navigation Compose dengan bottom navigation bar.

### Expected Outcomes
- Project Android Kotlin berjalan di `apps/parent-app/`
- Auth flow: jika belum login → LoginScreen, jika sudah → DashboardScreen
- Bottom navigation bar dengan tab: Dashboard, Device, Report, Settings
- Token JWT tersimpan di DataStore, auto-attach ke setiap Retrofit request
- FCM terintegrasi untuk terima notifikasi dari backend

### Todo List
- [x] Buat project Android Kotlin + Compose untuk Parent App
- [x] Tambahkan dependencies: Compose BOM, Hilt, Retrofit+Gson, DataStore, Firebase BOM, Vico (chart library), Navigation Compose, Accompanist
- [x] Setup `AppModule.kt`: provide Retrofit dengan `AuthInterceptor` (attach JWT dari DataStore), provide DataStore
- [x] Buat `AuthDataStore.kt`: simpan accessToken, refreshToken, userId
- [x] Buat `AuthInterceptor.kt`: attach `Authorization: Bearer {token}` ke setiap request, handle 401 → auto refresh token
- [x] Buat `ApiService.kt` (Retrofit interface): semua endpoint yang dibutuhkan parent app
- [x] Buat `Screen.kt` sealed class: Login, Register, Dashboard, DeviceDetail, Whitelist, AddApp, ScreenTime, Report, RemoteControl, Pairing, Subscription, Settings
- [x] Buat `NavGraph.kt`: setup semua route, kondisi auth (jika tidak ada token → navigate ke Login)
- [x] Buat `MainViewModel.kt`: cek auth state saat app start
- [x] Buat `ParentFcmService.kt`: terima notifikasi dari backend (screen time habis, app diblokir)

### Catatan Implementasi (Sub-Task 11)
- Project di `apps/parent-app/` (package `com.kidslaunch.parent`), pola Gradle sama dengan Kids Launcher; modul `:android-shared` lewat `projectDir`. Vico 2.0.2 (`compose-m3`). Accompanist tidak dipasang (tidak dibutuhkan).
- `AuthInterceptor` memasang Bearer; refresh 401 ditangani `TokenAuthenticator` (OkHttp `Authenticator`, bukan di interceptor): diserialkan, token yang sudah diperbarui thread lain dipakai ulang, refresh ditolak (4xx) → sesi dihapus → UI kembali ke Login, error jaringan → sesi dipertahankan. Diuji dengan MockWebServer (6 tes).
- `Screen.kt`, `ParentNavGraph.kt` (bottom nav: Dashboard, Device, Laporan, Pengaturan); semua layar fitur masih `PlaceholderScreen` sampai Sub-Task 12–16. Nama file `NavGraph.kt` di plan menjadi `ParentNavGraph.kt`.
- `ParentFcmService` + `FcmRegistrar` + `ParentNotifications`; tanpa `google-services.json` Firebase tidak aktif dan registrasi token dilewati. Belum teruji dengan FCM sungguhan.
- Token belum dienkripsi di DataStore (utang teknis, sama seperti Kids Launcher).
- **Temuan backend:** `GET/PATCH /users/me` ada di kontrak (AGENTS.md bagian 6) tetapi folder `apps/api/src/users/` kosong → belum diimplementasi. Dibutuhkan Sub-Task 16 (profil/ganti password).

### Relevant Context
- File: `apps/parent-app/app/src/main/java/com/kidslaunch/parent/`
- Token refresh: jika access token expired, gunakan refresh token untuk dapat token baru sebelum retry request original
- Bottom nav tabs: Dashboard (home icon), Device (phone icon), Report (chart icon), Settings (gear icon)

---

## Sub-Task 12 — Parent App: Auth Screens

**Status:** [x] done (assembleDebug + 11 unit test lolos; belum dijalankan di device, belum diuji ke API sungguhan)

### Intent
Membangun layar login dan registrasi untuk orang tua dengan validasi form, penanganan error dari API, dan penyimpanan token setelah login berhasil.

### Expected Outcomes
- `LoginScreen` dengan form email + password, tombol login, link ke register
- `RegisterScreen` dengan form nama, email, password, konfirmasi password
- Error dari API ditampilkan sebagai snackbar atau inline error
- Setelah login/register berhasil, navigate ke DashboardScreen
- Loading state saat request sedang berjalan

### Todo List
- [x] Buat `AuthViewModel.kt`: state untuk loading, error, success; call `AuthRepository`
- [x] Buat `AuthRepository.kt`: call API login/register, simpan token ke DataStore
- [x] Buat `LoginScreen.kt`: form email + password, tombol login, link ke register, show error snackbar
- [x] Buat `RegisterScreen.kt`: form nama + email + password + konfirmasi password, validasi client-side, show error
- [x] Handle navigasi: `LoginScreen` → `DashboardScreen` setelah login sukses

### Catatan Implementasi (Sub-Task 12)
- `AuthViewModel` dipakai bersama Login & Register. Sukses tidak di-navigate manual: token tersimpan → `MainViewModel.authState` berubah → `ParentNavGraph` pindah ke Dashboard (satu sumber kebenaran, juga menangani logout/refresh ditolak).
- Validasi klien dipisah ke `domain/AuthValidation.kt` (email, nama ≤100, password 8–72 mengikuti `RegisterDto`; login hanya wajib diisi) dan diuji (5 tes). Error server (mis. "Email sudah terdaftar", "Email atau password salah") tampil sebagai snackbar.
- `AuthRepository.logout()` selalu menghapus sesi lokal walau panggilan server gagal.
- Belum teruji: tampilan visual, keyboard/IME, dan alur login/register ke API sungguhan (container `kl_` tidak dinyalakan).

### Relevant Context
- File: `apps/parent-app/app/src/main/java/com/kidslaunch/parent/ui/auth/`

---

## Sub-Task 13 — Parent App: Dashboard & Device Management

**Status:** [x] done (assembleDebug + 19 unit test lolos; belum dijalankan di device, belum diuji ke API sungguhan)

### Intent
Membangun layar utama Parent App yang menampilkan semua device anak beserta status real-time (app aktif, sisa screen time, last seen), dan layar untuk menambahkan device baru via pairing code.

### Expected Outcomes
- `DashboardScreen` menampilkan card per device: nama anak, app aktif saat ini, sisa screen time hari ini, last seen
- Tap card → masuk ke `DeviceDetailScreen`
- Tombol tambah device → `PairingScreen`
- `PairingScreen` generate + tampilkan pairing code 6 karakter (refresh setiap 10 menit)
- `DeviceDetailScreen` menampilkan tab: Usage Hari Ini, App, Aturan, Kontrol

### Todo List
- [x] Buat `DashboardViewModel.kt`: load list devices, poll usage summary setiap 30 detik
- [x] Buat `DeviceRepository.kt`: call API get devices, get usage summary
- [x] Buat `DashboardScreen.kt`: list `DeviceCard`, FAB tambah device, empty state jika belum ada device
- [x] Buat `DeviceCard.kt`: composable card dengan nama device, status app aktif, progress bar screen time, last seen time ago
- [x] Buat `PairingScreen.kt`: tampilkan pairing code dalam box besar, instruksi cara input di kids launcher, countdown timer sampai kode expire, tombol generate ulang
- [x] Buat `PairingViewModel.kt`: call `POST /devices/generate-pairing-code`, countdown timer
- [x] Buat `DeviceDetailScreen.kt`: top bar nama device, tab row (Usage, Apps, Aturan, Kontrol), konten per tab
- [x] Buat `DeviceDetailViewModel.kt`: load detail device, whitelist, screen time rules, usage summary

### Catatan Implementasi (Sub-Task 13)
- **"App aktif saat ini" TIDAK tersedia di backend** (API tidak menyimpan/menyajikan app foreground real-time). Kartu menampilkan "app paling sering hari ini" dari `GET /usage/:id`. Untuk app aktif sungguhan butuh endpoint/heartbeat baru di backend.
- Sisa screen time = `totalDailyLimitMinutes` aturan hari ini (WIB, 0=Minggu) dikurangi total detik hari ini dari `/usage`. Bila hari ini tanpa aturan → "tanpa batas". Perhitungan murni di `domain/DeviceLogic.kt` (8 tes). Catatan: tidak memperhitungkan EXTEND_TIME yang disimpan lokal di HP anak.
- Pairing: server menegakkan batas device saat anak memasukkan kode (bukan saat kode dibuat), jadi keberhasilan pairing dideteksi dengan polling `GET /devices` tiap 3 dtk selama kode berlaku; countdown 10 menit + tombol buat ulang (kode lama hangus di server).
- Polling dashboard/detail 30 dtk hanya saat layar STARTED (`PollWhileStarted`); jika refresh gagal tapi data lama ada, data lama dipertahankan. `DashboardViewModel.refresh()` tiap device mengambil usage + aturan paralel; kegagalan satu device tidak menggagalkan yang lain.
- Tab "Device" (CRUD: ganti nama, hapus dengan konfirmasi) ditambahkan karena bottom nav butuh isi. Tab Apps/Aturan/Kontrol di `DeviceDetailScreen` berisi ringkasan + tombol ke layar lengkap (Sub-Task 14–15).
- Belum teruji: tampilan visual dan seluruh alur ke API sungguhan.

### Relevant Context
- File: `apps/parent-app/app/src/main/java/com/kidslaunch/parent/ui/dashboard/`
- File: `apps/parent-app/app/src/main/java/com/kidslaunch/parent/ui/pairing/`
- Polling interval dashboard: 30 detik (tidak perlu WebSocket untuk MVP)

---

## Sub-Task 14 — Parent App: Whitelist & Screen Time Management

**Status:** [x] done (assembleDebug + 27 unit test lolos; belum dijalankan di device, belum diuji ke API sungguhan)

### Intent
Membangun layar untuk orang tua mengelola app yang boleh diakses anak (whitelist) dan mengatur jadwal + batas waktu penggunaan HP per hari.

### Expected Outcomes
- `WhitelistScreen` menampilkan list app yang sudah di-whitelist dengan toggle enable/disable
- `AddAppScreen` memungkinkan orang tua mencari dan menambah app baru (dari daftar app populer atau input manual package name)
- Free tier menampilkan prompt upgrade saat sudah 5 app
- `ScreenTimeScreen` menampilkan aturan per hari dalam bentuk card, orang tua bisa set jam boleh pakai + batas menit harian

### Todo List
- [x] Buat `WhitelistViewModel.kt`: load whitelist, toggle app, delete app
- [x] Buat `WhitelistScreen.kt`: list app dengan icon + nama + toggle, swipe-to-delete, FAB tambah app, banner upgrade untuk free tier
- [x] Buat `AddAppScreen.kt`: daftar app populer untuk anak (hardcoded + dari API), search by nama, tombol tambah
- [x] Buat `ScreenTimeViewModel.kt`: load rules, upsert rule, delete rule
- [x] Buat `ScreenTimeScreen.kt`: 7 card hari (Sen-Min), tiap card tampilkan jam aktif + limit menit, tap untuk edit
- [x] Buat `ScreenTimeRuleDialog.kt`: bottom sheet dialog untuk set `allowedFrom`, `allowedUntil`, `totalDailyLimitMinutes` dengan time picker

### Catatan Implementasi (Sub-Task 14)
- **Daftar app di `AddAppScreen`:** plan menyebut "hardcoded + dari API", tetapi backend tidak punya endpoint katalog app. Dipakai daftar saran hardcoded (`SUGGESTED_APPS`, 12 app) + input manual package name & nama. **Package name saran belum diverifikasi ke Play Store**; app harus terpasang di HP anak agar tampil di Kids Launcher. Ikon app tidak ada (`appIconUrl` tidak diisi), hanya nama + package.
- Batas FREE 5 app: banner upgrade + FAB mengarah ke Subscription ketika tier FREE & sudah 5 app. Ini hanya UX; yang menegakkan tetap server (403 → dialog "Batas paket tercapai"). Tier dibaca dari `GET /subscription`; bila gagal dimuat, tombol tambah tetap aktif dan server yang memutuskan.
- Swipe-to-delete selalu meminta konfirmasi (item tidak terhapus saat digeser) agar tidak terhapus tak sengaja.
- `ScreenTimeRuleDialog` memakai AlertDialog + Material3 `TimePicker` (24 jam), bukan bottom sheet, supaya tombol tetap terlihat di atas keyboard. Validasi: `allowedFrom < allowedUntil` (satu rentang dalam sehari, tidak melewati tengah malam — sesuai server), batas 1–1440 menit. Peringatan (bukan error) bila batas menit > lebar rentang jam.
- `dailyLimitMinutes` per-app tidak diatur dari UI (belum ditegakkan juga di Kids Launcher). Toggle `isEnabled` dan hapus app dikirim ke server; efek di HP anak muncul setelah sinkron config berikutnya (periodik 15 menit di Kids Launcher).
- Repository tambahan: `WhitelistRepository`, `ScreenTimeRepository`, `SubscriptionRepository` (dipakai juga Sub-Task 16).

### Relevant Context
- File: `apps/parent-app/app/src/main/java/com/kidslaunch/parent/ui/whitelist/`
- File: `apps/parent-app/app/src/main/java/com/kidslaunch/parent/ui/screentime/`

---

## Sub-Task 15 — Parent App: Reports & Remote Control

**Status:** [x] done (assembleDebug + 35 unit test lolos; grafik Vico & UI belum pernah dirender, belum diuji ke API sungguhan)

### Intent
Membangun layar laporan penggunaan dengan grafik batang per app per hari, dan layar remote control untuk orang tua mengambil tindakan langsung ke HP anak.

### Expected Outcomes
- `ReportScreen` menampilkan grafik batang usage per app, filter per hari/minggu, total screen time
- `RemoteControlScreen` memiliki tombol aksi: Lock Sekarang, Kirim Pesan, Tambah Waktu
- Setiap aksi memberikan feedback visual (loading → success/error)
- Premium-only features menampilkan paywall jika user Free

### Todo List
- [x] Buat `ReportViewModel.kt`: load usage summary dengan date range, format data untuk chart
- [x] Buat `ReportScreen.kt`: bar chart (Vico library) usage per app, selector hari/minggu, list detail per app (icon + nama + durasi), total screen time hari ini
- [x] Buat `RemoteControlViewModel.kt`: send command, track status
- [x] Buat `RemoteControlScreen.kt`:
  - Tombol "🔒 Kunci HP Sekarang" (merah)
  - Tombol "💌 Kirim Pesan" → bottom sheet input teks pesan
  - Tombol "⏱ Tambah Waktu" → dialog pilih +15/+30/+60 menit
  - Status last command (terkirim/dieksekusi)
- [x] Buat `SendMessageBottomSheet.kt`: text input + tombol kirim
- [x] Buat `ExtendTimeDialog.kt`: pilihan +15, +30, +60 menit
- [x] Enforce premium guard di RemoteControl: tampilkan `PaywallScreen` jika free tier

### Catatan Implementasi (Sub-Task 15)
- `ReportScreen` dipakai dua route: tab "Laporan" (device pertama dari daftar; belum ada device → pesan kosong) dan `device/{id}/report`. Selector Hari ini / 7 hari / 30 hari. Rentang di luar paket (FREE hanya hari ini) dikunci 🔒 dan menampilkan paywall tanpa memanggil server; bila server tetap membalas 403, paywall juga muncul. Tier dihitung dari `GET /subscription`.
- Grafik Vico 2.0.2 (`compose-m3`): 1 hari → batang per app (maks 6), rentang lebih panjang → batang per hari. **Hanya lolos kompilasi; belum pernah dirender**, jadi tampilan/label sumbu belum terverifikasi. Rincian per app diagregasi lintas hari (`aggregateApps`, diuji).
- Nama app dari `/usage` hanya terisi bila app ada di whitelist; selain itu ditampilkan package name.
- `RemoteControlScreen`: Kunci (dengan dialog konfirmasi), Buka Kunci (ditambahkan karena command UNLOCK ada di backend dan tanpa itu HP tak bisa dibuka lagi dari Parent App), Kirim Pesan (bottom sheet, maks 200 karakter), Tambah Waktu (+15/+30/+60). Riwayat command dipoll tiap 5 dtk. **Label status jujur:** "Sudah dijalankan" hanya untuk EXECUTED (ack HP anak); DELIVERED berarti server mengirim FCM, bukan bukti HP menerima.
- Free tier: layar menampilkan paywall (cermin aturan server); jika tier belum diketahui tombol tetap aktif dan server menolak dengan 403 → paywall.
- BLOCK_APP tidak dipasang di UI remote control (plan hanya meminta Lock, Pesan, Tambah Waktu).
- `hasUnfinished()` di `RemoteControlLogic` tersedia (diuji) tetapi polling 5 dtk dibuat tetap berjalan selama layar terlihat.

### Relevant Context
- File: `apps/parent-app/app/src/main/java/com/kidslaunch/parent/ui/reports/`
- File: `apps/parent-app/app/src/main/java/com/kidslaunch/parent/ui/remotecontrol/`
- Vico library untuk bar chart: `com.patrykandpatrick.vico:compose`
- Free tier hanya lihat usage hari ini, premium 30 hari, family 90 hari

---

## Sub-Task 16 — Parent App: Subscription & Settings

**Status:** [x] done (assembleDebug + 41 unit test Android & 60 test jest lolos; WebView Midtrans & UI belum pernah dijalankan, pembayaran sungguhan belum diuji)

### Intent
Membangun layar subscription untuk upgrade plan dan layar settings untuk manajemen akun.

### Expected Outcomes
- `SubscriptionScreen` menampilkan 3 plan (Free, Premium, Family) dengan perbandingan fitur, tombol upgrade membuka Midtrans Snap di WebView
- Setelah pembayaran sukses, tier user terupdate otomatis
- `SettingsScreen` menampilkan profil, ganti password, logout, versi app

### Todo List
- [x] Buat `SubscriptionViewModel.kt`: load status subscription, buat transaksi Midtrans, polling status setelah WebView ditutup
- [x] Buat `SubscriptionScreen.kt`: kartu 3 plan dengan highlight plan aktif, perbandingan fitur per row, tombol "Upgrade" untuk plan lebih tinggi
- [x] Buat `MidtransWebViewActivity.kt`: WebView untuk buka Midtrans Snap URL, handle callback `payment_finished`
- [x] Buat `SettingsScreen.kt`: section profil (nama, email, edit), section keamanan (ganti password), tombol logout (merah), versi app di footer
- [x] Handle deep link dari Midtrans setelah pembayaran selesai

### Catatan Implementasi (Sub-Task 16)
- **Backend ditambah (di luar scope Android):** `GET/PATCH /users/me` ternyata belum ada padahal tercantum di kontrak. Dibuat `apps/api/src/users/` (controller, service, DTO, module + `users.service.spec.ts` 5 tes). Ganti password mewajibkan `currentPassword` yang benar (401 bila salah). `tsc` bersih dan jest 60 tes lolos; **belum diuji ke DB sungguhan** (tes memakai mock Prisma).
- `SubscriptionScreen`: 3 kartu plan + tabel fitur (`PLAN_FEATURES`), plan aktif diberi border. Plan yang sama dengan paket aktif = "Perpanjang 30 hari", lebih tinggi = "Upgrade", turun paket tidak ditawarkan. Harga di tabel di-hardcode (cermin AGENTS.md bagian 4); jumlah resmi tetap dari server saat `create`.
- `MidtransWebViewActivity` membuka `redirectUrl` (hanya https), JavaScript aktif, skema non-http (e-wallet/bank) diteruskan ke app lain. Activity ini TIDAK tahu pembayaran berhasil; saat ditutup `SubscriptionViewModel.paymentClosed()` memoll `GET /subscription` (8x tiap 3 dtk) dan membandingkan tier/tanggal kedaluwarsa. Jika belum berubah, pesan jujur "belum terkonfirmasi" (transfer bank bisa lama), bukan "gagal".
- **Deep link dari Midtrans tidak dibuat:** backend tidak mengirim `callbacks.finish` ke Midtrans, jadi tidak ada redirect balik ke app; deteksi hanya lewat polling di atas. Todo "Handle deep link" dianggap selesai lewat mekanisme ini, bukan deep link sungguhan.
- `SettingsScreen`: profil (ubah nama), paket (ke Subscription), ganti password (validasi klien + password baru harus beda), logout dengan konfirmasi, versi app dari `BuildConfig`. Logout selalu menghapus sesi lokal walau server tak terjangkau.
- `PlaceholderScreen` dihapus; semua route kini punya layar sungguhan.
- Belum teruji: seluruh alur pembayaran (butuh `MIDTRANS_SERVER_KEY` sandbox dari pemilik), tampilan visual, dan semua layar terhadap API sungguhan.

### Relevant Context
- File: `apps/parent-app/app/src/main/java/com/kidslaunch/parent/ui/subscription/`
- Midtrans Snap dibuka di WebView dengan URL dari `snap_token`
- Setelah WebView ditutup, app poll `/subscription` untuk cek status terbaru

---

## Sub-Task 17 — Kids Launcher: Lepas Ketergantungan Screen Pinning

**Status:** [-] kode selesai + uji HP sebagian (lihat Catatan); belum ditutup

### Intent
Temuan uji di HP nyata (Vivo V2248, Android 15, 2026-11-04): saat anak membuka app whitelist, launcher memanggil `stopLockTask()` (`HomeActivity.exitKiosk()`), dan sistem meminta PIN/pola HP asli karena opsi "kunci layar saat melepas pin" aktif. Anak tidak bisa membuka app tanpa PIN HP. Screen pinning (`startLockTask()` tanpa Device Owner) tidak cocok sebagai mekanisme kiosk utama.

### Expected Outcomes
- Anak bisa membuka app whitelist dari launcher tanpa diminta PIN/pola HP.
- Launcher tidak lagi memanggil `startLockTask()`/`stopLockTask()` pada alur normal (tanpa Device Owner).
- Pembatasan tetap berjalan lewat: launcher sebagai home default, `UsageTrackingService` menarik pulang app non-whitelist/terkunci, status bar disembunyikan, tombol Back dimatikan di `HomeActivity`.
- Aturan 11.6 AGENTS.md ("tidak boleh bisa di-bypass") diperbarui agar mencerminkan mekanisme baru, atau dicatat sebagai batasan yang diketahui.
- Alur PIN orang tua (dialog 🔒 → Pengaturan sistem) tetap berfungsi tanpa `stopLockTask()`.

### Todo List
- [ ] Reproduksi dan catat perilaku sekarang di HP uji (buka app whitelist → minta PIN HP)
- [x] Hapus `enterKiosk()`/`exitKiosk()` dari `HomeActivity` (juga `parentMode` yang hanya dipakai untuk itu)
- [x] Pastikan `UsageTrackingService` tetap menarik pulang app non-whitelist (`bringHome()` tidak berubah; celah saat service dimatikan sistem belum diuji di HP)
- [ ] Uji di HP: buka tiap app whitelist, buka app non-whitelist (harus ditarik pulang), tombol Home/Back/Recents, reboot, dialog PIN orang tua
- [x] Sesuaikan dan perbarui unit test yang terkait (tidak ada test yang menyentuh lock task; 50 test tetap lolos)
- [x] Perbarui AGENTS.md (aturan 11.6, catatan Sub-Task 9 & 10) dan tabel status bagian 10

### Catatan
- Hasil uji HP (Vivo V2248, Android 15, 2026-11-05): Jam, Kalkulator, dan Kamera terbuka tanpa diminta PIN/pola HP, `mLockTaskModeState=NONE`; Home dari tiap app kembali ke launcher (launcher dijadikan default lewat `cmd role add-role-holder android.app.role.HOME`); Back di launcher tidak keluar; Recents dari dalam Jam berujung di launcher; dialog PIN orang tua (🔒) tampil dan tombol Batal menutupnya; tidak ada crash di logcat.
- Tarik-pulang app non-whitelist (Pengaturan): uji pertama ±4 dtk (kemungkinan outlier setelah install ulang; sempat terlihat `com.android.camera` di tengah polling, penyebab tidak diketahui), dua uji ulang 0,7 dtk dan 1,1 dtk.
- Belum diuji: PIN benar membuka Pengaturan (PIN tidak diketahui; tidak ditebak agar tidak memicu lockout), reboot (butuh restart HP), service dimatikan sistem, layar tidak interaktif lalu menyala lagi.
- Kiosk keras tanpa celah baru tercapai lewat Device Owner (`dpm set-device-owner`); tetap utang teknis terpisah, bukan bagian sub-task ini.
- Batasan background activity start Android 10+ bisa membuat tarik-pulang tidak instan; ukur latensinya saat uji.

### Relevant Context
- File: `apps/kids-launcher/app/src/main/java/com/kidslaunch/launcher/ui/HomeActivity.kt`
- File: `apps/kids-launcher/app/src/main/java/com/kidslaunch/launcher/service/` (`UsageTrackingService`)

---

## Sub-Task 18 — Kids Launcher: Polish UI

**Status:** [ ] berjalan — rombak visual diimplementasikan 2026-11-11; assembleDebug berhasil; APK terpasang dan terbuka di Vivo V2248; penilaian visual seluruh layar belum selesai

### Intent
Tampilan Kids Launcher dinilai kurang menarik saat dilihat di HP nyata (2026-11-04). UI sebelumnya hanya lolos kompilasi dan unit test, belum pernah dinilai visual, dan memakai emoji tanpa ilustrasi.

### Expected Outcomes
- Layar utama (greeting, grid app, ikon, tombol 🔒), pairing, setup PIN, Bedtime, dan ScreenTimeOver terlihat rapi, ramah anak usia 3–9 tahun, dan konsisten.
- Ukuran target sentuh, kontras warna, dan tipografi layak untuk anak kecil.
- Perubahan hanya visual; logika enforcement, alur layar, dan kontrak API tidak berubah.

### Todo List
- [ ] Kumpulkan daftar keluhan spesifik dari pemilik (warna, ikon, font, tata letak, terlalu kosong, dll.) + screenshot dari HP uji
- [x] Tentukan arah desain singkat (palet warna, bentuk kartu, ukuran ikon, gaya tombol)
- [x] Rapikan layar Home (grid app, greeting, empty state saat whitelist kosong)
- [x] Rapikan layar Pairing dan Setup PIN
- [x] Rapikan layar Bedtime dan ScreenTimeOver
- [ ] Verifikasi font Nunito (variable font) tampil benar di HP nyata
- [ ] Uji visual di HP uji dan minta persetujuan pemilik; pastikan unit test tetap lolos

### Catatan implementasi 2026-11-11
- Revisi terakhir: judul disatukan di samping astronot menjadi “Halo, [nama]!” dengan teks pendamping “Mau main apa hari ini?”. Header terpisah dan dua teks pendamping sebelumnya dihapus; menggantikan revisi sapaan di bawah.
- Revisi lanjutan pemilik: sapaan header tetap “Halo, [nama]!”, judul banner diganti menjadi “Mau main apa hari ini?” dan avatar beruang di header dihapus untuk menghindari sapaan ganda serta menyederhanakan header.
- **Arah desain aktif kini petualangan malam**, sesuai referensi kedua pemilik: slate navy, judul kuning hangat, tombol oranye, kartu kategori kebiruan, awan/bintang/bukit. Menggantikan arah pastel pada catatan sebelumnya di bawah.
- Ilustrasi astronot 3D transparan dibuat lewat skill imagegen (built-in), dibundel lokal sebagai `drawable-nodpi/night_astronaut.png`. Prompt dan provenance ada di `docs/design/night-theme-assets.md`; aplikasi tidak memakai layanan generasi gambar saat runtime.
- Dark color scheme diterapkan ke Home, kartu onboarding, PIN, dialog, indikator waktu dan layar istirahat. Kontrak API dan enforcement tidak berubah.
- Build Gradle `assembleDebug testDebugUnitTest --offline` berhasil (58 test). APK dipasang ke Vivo V2248 via ADB; render Home dan kategori Belajar dilihat langsung lewat screenshot. Screenshot ada di `docs/design/screenshots/`. Navigasi membuka kategori berhasil. Seluruh layar onboarding/PIN/istirahat belum diuji visual satu per satu.
- Revisi warna lolos `assembleDebug testDebugUnitTest --offline`, dipasang ulang via ADB (Success), dan HomeActivity diluncurkan (Status: ok). Peninjauan visual versi ini tertahan lock screen HP; pemilik perlu membuka kunci perangkat.
- Revisi berdasarkan referensi Thinkeo dari pemilik: kategori memakai lavender, hijau mint, pink, biru, kuning, dan turquoise yang lebih cerah; judul kategori extra-bold, tombol panah bulat, avatar kuning, banner lavender terang, dan backdrop beraksen hangat. Fitur belajar, badge, atau streak pada referensi tidak ditambahkan sebagai data palsu.
- Arah desain: dunia bermain lembut, palet lavender/mint/peach, Nunito, kartu besar dan maskot beruang. Ilustrasi dibuat langsung dengan Canvas Compose; emoji di layar utama dan ilustrasi onboarding diganti.
- Home memakai grid yang menggulir seluruh konten; kategori dua kolom di HP dan tiga di lebar >=600dp. Loading dan empty state dibuat terpisah. Nama app boleh dua baris.
- Backdrop, kartu, tombol dan field bersama ada di `KidsDesignSystem.kt`; tidak ada dependency baru. Preview ukuran 320dp, 393dp, tablet dan keadaan kosong ada di `HomePreviews.kt`.
- Validasi: seluruh source UI dan domain berhasil dikompilasi langsung memakai Kotlin 2.0.21 + plugin Compose dan dependency lokal. Seluruh 58 unit test yang ada lolos lewat JUnit 4.13.2. Ini tidak menggantikan build APK atau pengujian render.
- Perubahan logika backend/enforcement tidak termasuk pekerjaan ini.
- Build APK terbaru berhasil dengan Gradle `assembleDebug --offline` pada 2026-11-11 setelah batasan lingkungan dibuka (70 task, BUILD SUCCESSFUL). APK berhasil dipasang via adb install -r ke Vivo V2248 pada 2026-11-11; HomeActivity terbuka (Status: ok), tanpa error AndroidRuntime pada cuplikan log yang diperiksa. Penilaian visual pemilik dan pemeriksaan seluruh layar/font masih diperlukan.

### Catatan
- Disarankan setelah Sub-Task 17 supaya alur pakai sudah normal saat menilai tampilan.
- Layar utama berkategori sudah dikerjakan terpisah di Sub-Task 20; yang tersisa di sini: arah desain mockup (maskot, latar, ikon ilustrasi), Pairing/PIN, Bedtime, ScreenTimeOver.
- Ilustrasi/aset gambar butuh keputusan pemilik (buat sendiri, ikon bawaan, atau aset berlisensi).

### Relevant Context
- File: `apps/kids-launcher/app/src/main/java/com/kidslaunch/launcher/ui/`

---

## Sub-Task 19 — Parent App: Polish UI

**Status:** [-] revisi UI native terpasang 2026-11-11; build dan 41 unit test lolos; layar utama, grafik dan dialog ditinjau di HP dengan fixture debug; end-to-end API serta persetujuan pemilik masih terbuka

### Intent
Pemilik menilai tampilan Parent App "kacau" saat dijalankan di HP nyata (Vivo V2248, Android 15, 2026-11-04). Telusur semua layar lewat screenshot menunjukkan tidak ada crash, tetapi UI terasa mentah, kosong, dan tidak konsisten. Sebelumnya UI hanya lolos kompilasi dan unit test, belum pernah dinilai visual.

### Temuan dari penelusuran layar (screenshot HP nyata)
**Dashboard**
- Header "Dashboard" terlalu tinggi: ada ruang putih kosong besar di atas judul. Dugaan penyebab: padding status bar terhitung dua kali (`enableEdgeToEdge()` di `MainActivity` + `Scaffold` luar di `ParentNavGraph.kt` yang `innerPadding`-nya dipakai di `NavHost` + `Scaffold`/`TopAppBar` di tiap layar). Perlu diverifikasi sebelum diperbaiki.
- Kartu device BILAL hanya berisi teks (nama, "14 menit lalu", "Sisa 1 j dari 1 j", progress bar); tidak ada avatar/ikon anak, indikator online/offline, atau aksi cepat.
- Progress bar sisa waktu penuh berwarna lavender pucat dengan titik hijau di ujung; mirip slider dan membingungkan (tidak jelas ini sisa atau terpakai).
- Sisa layar kosong; FAB "+" tanpa label.

**Navigasi & tema**
- Ikon tab "Device" memakai gambar telepon (kurang cocok untuk "HP anak").
- Tema masih warna default Material 3 (ungu) di bottom bar/FAB, sedangkan tombol/tab/link di dalam memakai biru terpisah → dua palet bercampur, tidak ada identitas brand.
- Judul top bar besar dengan jarak vertikal berlebihan di semua layar.

**Daftar Device**
- Kartu device abu-abu pucat dengan ikon edit dan hapus berdampingan; ikon hapus merah mudah tersentuh tidak sengaja.

**Laporan**
- Nyaris kosong saat belum ada data: hanya "0 m" dan satu kalimat. Chip "7 hari 🔒" dan "30 hari 🔒" memakai emoji gembok tanpa penjelasan alasan. Grafik Vico belum pernah dirender dengan data.
- Layar Laporan di tab bawah tidak menampilkan nama anak/device yang dilaporkan.

**Pengaturan**
- "Ubah" dan "Kelola" berupa link biru kecil rata kanan, terpisah jauh dari labelnya; "Paket: Gratis" dan "Kelola" tidak sejajar vertikal.
- Gaya tombol "Ganti password" (outline) dan "Keluar" (merah penuh) serta pembagi tidak konsisten.

**Detail device (4 tab: Usage, Apps, Aturan, Kontrol)**
- Tab hanya berisi ringkasan + satu tombol biru untuk membuka layar lain (Lihat laporan lengkap, Kelola app, Atur jadwal, Buka kontrol). Terasa seperti menu, bukan konten; ada satu langkah ekstra tanpa alasan jelas.
- Teks semua tab berwarna biru; tab aktif hanya dibedakan garis bawah tipis.
- Tab Apps: status "Aktif" hijau tanpa ikon app; baris tanpa kartu/pemisah.

**Jadwal & batas waktu**
- Nama hari dan keterangan menempel tanpa jarak ("SeninTanpa batas", "Rabu06:00–23:59"); font nama hari lebih kecil dari keterangannya sehingga hierarki terbalik.
- Hanya satu hari punya aturan, tetapi tujuh kartu abu-abu terlihat sama; tidak ada penanda hari ini.

**App yang diizinkan (Kelola app)**
- Tidak ada ikon app; hanya nama dan package name. Kartu abu-abu pucat, switch biru murni, FAB "+" tanpa label.

**Kontrol jarak jauh (akun FREE)**
- Layar paywall hanya teks dan satu tombol "Lihat paket"; belum ada daftar manfaat atau harga.

### Expected Outcomes
- Header/status bar rapi di semua layar (tidak ada ruang kosong berlebih, tidak ada padding ganda).
- Satu sistem tema yang konsisten (palet warna, bentuk kartu, tipografi, ukuran target sentuh) di semua layar.
- Dashboard dan kartu device informatif: avatar/ikon, status online/offline, sisa waktu yang mudah dibaca.
- Tab detail device menampilkan konten langsung (bukan sekadar tombol navigasi), atau struktur diganti menjadi lebih sederhana.
- Jadwal, whitelist, laporan, pengaturan, dan paywall rapi, jelas, dan tidak terasa kosong saat data sedikit.
- Perubahan hanya visual/layout; logika, ViewModel, dan kontrak API tidak berubah.

### Todo List
- [x] Verifikasi penyebab ruang kosong di atas top bar (insets ganda di `MainActivity`, `ParentNavGraph`, dan `Scaffold` per layar), lalu perbaiki
- [x] Terapkan arah desain awal navy/teal, kartu putih, ikon Material dan tipografi konsisten; persetujuan pemilik tetap terbuka
- [x] Rapikan tema (`ui/theme`): warna, tipografi, shape; hapus campuran ungu default + biru
- [x] Rapikan Dashboard dan kartu device (inisial, waktu sinkron yang jujur, progress terpakai dengan label sisa/batas, empty state; API belum menyediakan status online real-time)
- [x] Rapikan daftar Device (jarak ikon edit-hapus, konfirmasi hapus tetap ada) dan ikon tab "Device"
- [x] Rapikan Detail Device: isi tab menampilkan konten langsung atau sederhanakan struktur
- [x] Rapikan Jadwal & batas waktu (spasi, hierarki font, penanda hari ini) dan Kelola app (ikon app, kartu)
- [ ] Rapikan Laporan (empty state, penjelasan fitur terkunci tanpa emoji gembok, tampilkan nama device; render grafik Vico dengan data nyata)
- [x] Rapikan Pengaturan (baris profil/paket/keamanan sejajar) dan paywall Kontrol jarak jauh
- [ ] Uji visual semua layar di HP uji, termasuk yang belum difoto (Login, Register, Pairing, Langganan, Midtrans WebView, Tambah app, Kontrol akun PREMIUM/FAMILY); minta persetujuan pemilik; pastikan unit test tetap lolos

### Catatan implementasi 2026-11-11
- **Revisi terbaru setelah referensi pemilik:** arah aktif berganti menjadi oranye/krem/ink, ilustrasi keluarga hand-drawn lokal, dock hitam dengan plus tengah untuk Pairing, strip minggu berjalan (indikator tanggal, bukan filter), angka terpakai/tersisa berdampingan, akses cepat perangkat/laporan, profil terpusat. Ini menggantikan desain navy/teal pada riwayat di bawah. Tidak menambah fitur task/streak/reward dari referensi.
- Referensi: `docs/design/references/parent-family-reference.png`. Aset/provenance: `docs/design/parent-orange-assets.md`. Screenshot revisi baru: `docs/design/screenshots/parent-orange/`.
- Build final oranye + 41 tes lolos, APK final terpasang (Success; SHA256 cocok). Render HP dengan fixture dan viewport 320dp/font 130% ditinjau; tombol plus dock membuka Pairing. Penolakan instalasi timeout sempat terjadi tetapi pemasangan final sudah berhasil. End-to-end/pembayaran nyata serta persetujuan pemilik masih terbuka.
- Sistem tema terang navy/teal dengan warna Material lengkap, tipografi khusus dan shape konsisten. Komponen bersama: `ui/common/ParentComponents.kt`.
- Insets: Scaffold navigasi luar tidak lagi memiliki inset atas/bawah bawaan; padding bottom bar dikonsumsi sebelum destination Scaffold menghitung inset sendiri. Judul memakai `ParentTopBar` yang konsisten.
- Beranda: banner, kartu anak dengan inisial dan waktu sinkron (bukan klaim online), progress terpakai tanpa titik slider, tombol tambah berlabel, empty/error state.
- Detail anak disederhanakan menjadi ringkasan pemakaian dan baris pengaturan; tab perantara dihapus. Lepas perangkat dipindahkan ke overflow menu dan tetap memakai konfirmasi.
- Jadwal: baris selebar layar, jarak/hierarki rapi, hari ini ditandai. Whitelist: inisial aplikasi, status aktif/nonaktif, tombol tambah berlabel; konfirmasi hapus dipertahankan.
- Pengaturan, login/register, pairing, tambah aplikasi, kontrol/paywall dan kartu paket mengikuti tema yang sama. Riwayat laporan diberi penjelasan paket dan ikon kunci Material; nama perangkat laporan ditampilkan lewat metadata dari endpoint perangkat yang sudah ada.
- Tidak ada perubahan backend/kontrak API, autentikasi, penegakan tier atau eksekusi command. ViewModel laporan hanya ditambah metadata nama untuk tampilan.
- Build + 41 unit test lolos. Backend tidak tersambung saat peninjauan; data contoh hanya lewat `ParentUiReviewActivity` di source set debug, tanpa jaringan/ViewModel/mutasi. Activity ini tidak ada pada release.
- Hasil akhir: build + 41 unit test lolos, APK terakhir terpasang via ADB (Success). Render layar utama/formulir/paywall, grafik dengan data contoh, dialog jadwal/lepas perangkat/kunci HP dan login dengan keyboard ditinjau di Vivo V2248. Viewport 320dp/font 130% diuji lewat harness tanpa mengubah setting HP. Bukti dan batasan di `docs/desain/kana-parent.md`; fixture bukan uji end-to-end API.

### Catatan
- Sudah difoto: Dashboard, Device, Laporan, Pengaturan, Detail (4 tab), Jadwal, Kelola app, Kontrol (paywall FREE).
- Belum difoto: Login, Register, Pairing, Langganan, Midtrans WebView, Tambah app, Kontrol akun PREMIUM/FAMILY, grafik Laporan dengan data.
- Dikerjakan terpisah dari Sub-Task 18 (Kids Launcher) karena kode UI-nya terpisah; bisa berbagi arah desain bila pemilik ingin satu identitas visual.
- Tidak mengubah Sub-Task 11–16 yang sudah done (aturan 13.4).

### Relevant Context
- File: `apps/parent-app/app/src/main/java/com/kidslaunch/parent/ui/` (folder per layar) dan `ui/theme/`
- File: `apps/parent-app/app/src/main/java/com/kidslaunch/parent/MainActivity.kt` (`enableEdgeToEdge()`)
- File: `apps/parent-app/app/src/main/java/com/kidslaunch/parent/ui/navigation/ParentNavGraph.kt` (`Scaffold` luar + `NavHost` dengan `padding`)

---


## Sub-Task 20 — Kids Launcher: Layar Utama Berkategori (otomatis lokal)

**Status:** [x] selesai (assembleDebug + 58 unit test lolos; diuji visual di Vivo V2248 dengan 3 app)

### Intent
Pemilik meminta tampilan baru dengan app dikelompokkan per kategori (referensi: mockup Belajar/Game/Video/Musik/Kreativitas/Baca). Kategori ditebak otomatis di sisi launcher dulu; pilihan kategori oleh orang tua menjadi Sub-Task 21.

### Expected Outcomes
- Layar utama menampilkan tile kategori (3 kolom, warna pastel, emoji, jumlah app); hanya kategori yang berisi app yang tampil.
- Tap kategori membuka daftar app di dalamnya dengan tombol kembali; tap app membuka app seperti biasa.
- Tidak ada perubahan backend, kontrak API, atau logika enforcement.

### Todo List
- [x] `domain/AppCategory.kt`: enum kategori + `classify()` dari kategori bawaan Android (`ApplicationInfo.category`) dan kata kunci package/nama
- [x] `HomeApp.category` diisi di `HomeViewModel` (di `Dispatchers.Default`)
- [x] `HomeScreen`: `CategoryGrid`, `CategoryTile`, header kategori dengan tombol kembali, fungsi murni `groupByCategory()`
- [x] Unit test: `AppCategoryTest` (5) dan `HomeScreenTest` (3 baru); total 58 lolos
- [x] Uji di HP: tile tampil (Kalkulator→Belajar, Kamera→Kreativitas, Jam→Lainnya), buka kategori, tombol kembali, buka app, Home kembali ke launcher

### Catatan
- Tebakan otomatis bisa salah (mis. Jam masuk "Lainnya"); inilah alasan Sub-Task 21.
- Belum meniru mockup sepenuhnya: tanpa avatar/maskot, latar gradien, ikon ilustrasi (masih emoji), dan kategori tidak muncul di layar Bedtime/ScreenTimeOver. Itu cakupan Sub-Task 18.
- Tombol back sistem di dalam kategori tidak dipakai (Back sengaja dimatikan); kembali hanya lewat tombol ←.
- Belum diuji dengan banyak app/kategori sekaligus dan rotasi layar.

### Relevant Context
- File: `apps/kids-launcher/app/src/main/java/com/kidslaunch/launcher/domain/AppCategory.kt`
- File: `apps/kids-launcher/app/src/main/java/com/kidslaunch/launcher/ui/home/HomeScreen.kt`, `HomeViewModel.kt`

---

## Sub-Task 21 — Kategori App Pilihan Orang Tua

**Status:** [x] dikerjakan di Sub-Task 32

### Intent
Orang tua memilih kategori tiap app dari Parent App, menimpa tebakan otomatis Sub-Task 20.

### Expected Outcomes
- Kolom `category` (nullable) di `WhitelistedApp` + migrasi Prisma; `POST/PATCH /devices/:id/apps` menerima kategori, `GET /device/apps` mengembalikannya.
- Parent App punya pemilih kategori di layar Kelola app.
- Kids Launcher memakai kategori dari server bila ada, jika tidak jatuh ke tebakan otomatis.
- Enforcement tier tetap di backend (aturan 11.5).

### Todo List
- [ ] Putuskan nilai kategori (enum Prisma vs string) dan samakan dengan `AppCategory` di `:android-shared`
- [ ] Prisma schema + migrasi + DTO + service + test jest
- [ ] Kids Launcher: simpan kategori di Room (migrasi), pakai di `HomeViewModel`
- [ ] Parent App: pemilih kategori di Kelola app + test
- [ ] Uji end-to-end di HP (butuh izin pemilik untuk menyalakan `kl_dev_pg`, `kl_dev_redis`, API)

### Catatan
- Butuh sub-task backend + dua app Android; kerjakan satu per satu bila terlalu besar.



## Sub-Task 22 — Uji Integrasi Dua HP

**Status:** [-] berjalan — 2026-11-11; backend siap, Parent App login dan launcher Xiaomi terpasang/terbuka; menunggu input kode pairing/PIN/izin di Xiaomi

### Intent
Permintaan pemilik: integrasikan Kids Launcher dengan Parent App menggunakan dua HP terpisah; Vivo untuk orang tua dan Xiaomi untuk anak.

### Expected Outcomes
- Kids Launcher terpasang dan terbuka di Xiaomi; Parent App normal di Vivo terhubung ke API yang sama.
- Pairing berjalan melalui alur aplikasi yang sebenarnya.
- Sinkronisasi aplikasi/jadwal/pemakaian dan kontrol sesuai tier dapat diperiksa setelah setup; bedakan hasil nyata dari fixture UI.

### Todo List
- [x] Identifikasi dua serial ADB dan peran perangkat tanpa mengganti data/PIN lama
- [x] Periksa endpoint APK, nyalakan dua container dev yang diizinkan, migrasi/build API dan health check
- [x] Terapkan reverse port 3999 di kedua HP
- [x] Pasang Kids Launcher di Xiaomi; instalasi akhirnya Success, SHA256 cocok dengan APK build dan HomeActivity terbuka
- [x] Login Parent App normal di Vivo melalui UI asli memakai akun uji baru FREE; dashboard dan kondisi belum ada perangkat terverifikasi
- [x] Pairing Xiaomi dengan akun orang tua Vivo terkonfirmasi sebagai Bilal melalui snapshot inventory nyata
- [ ] Verifikasi setup PIN/Usage Access/Home default bersama pemilik; jangan membaca atau mengubah PIN untuk pengujian
- [ ] Uji sinkronisasi whitelist/jadwal/pemakaian dan command sesuai tier (inventory nyata sudah teruji pada Sub-Task 23)
- [ ] Catat hasil aktual dan batasan yang tersisa

### Catatan
- Xiaomi M2101K7BNY, Android 13, serial `H6RW8PFIS8DU7D99`; Vivo V2248 serial `10DD650E990001K`.
- Instalasi Xiaomi sempat ditolak MIUI, kemudian berhasil via streamed install dengan installer identity shell setelah pemilik mengizinkan. Data/PIN lama tidak dihapus; checksum APK terpasang cocok. Input sentuhan ADB masih ditolak MIUI (`INJECT_EVENTS`), jadi pengisian kode/PIN/izin dilakukan pemilik di HP.
- APK cadangan tetap tersedia di Xiaomi `Download/KidsLauncher-session-20261111-2245.apk`. Kedua HP sudah terhubung kembali. Kode pairing asli berhasil dibuat melalui Parent App Vivo; pairing selesai dan setup Xiaomi belum terverifikasi.
- Backend dev port 3999 dan container `kl_dev_pg`/`kl_dev_redis` aktif. Aplikasi memakai `http://localhost:3999/` lewat ADB reverse; mapping perlu diulang jika kabel/ADB terputus.
- Jangan menghapus device lama atau mengubah tier untuk melewati batas pairing tanpa instruksi pemilik.

---

## Sub-Task 23 — Daftar Aplikasi Dinamis dari HP Anak

**Status:** [x] implementasi dan pengujian inti selesai — 2026-11-11; daftar nyata terverifikasi di dua HP

### Intent
Mengganti saran aplikasi hardcoded pada Parent App dengan aplikasi terpasang yang dilaporkan launcher perangkat anak.

### Todo List
- [x] Endpoint inventory per device dengan JWT device untuk upload dan ownership JWT parent untuk baca
- [x] Migrasi snapshot nullable dan timestamp; mengganti snapshot tanpa menghapus whitelist lama
- [x] Kids Launcher: baca launchable apps, dedup alias, kecualikan launcher/HOME, sync saat pairing/resume/package change dan fallback periodik
- [x] Parent App: daftar nyata per device, pencarian, waktu sinkron, tombol Perbarui, kondisi belum sinkron/kosong/semua dipilih; hapus saran statis dan input manual dari layar tambah
- [x] Backend build + 71 test, 26 pemeriksaan HTTP ke Postgres/Redis; Kids build + 61 test; Parent build + 41 test
- [x] Pasang kedua APK dan uji nyata Xiaomi → API → Parent Vivo; 121 package cocok dengan PackageManager, daftar/pencarian tampil
- [x] Perbarui dokumen dan konteks Codex

### Catatan
- Kontrak, sumber dan bukti: `docs/teknis/daftar-aplikasi-terpasang.md`.
- Tombol Perbarui mengambil snapshot server terbaru, bukan memaksa scan HP anak. Offline/batas background Android dapat menunda upload; waktu sinkron ditampilkan.
- Ikon belum dikirim antarperangkat; fallback inisial. Tidak menambah pilihan whitelist atau mengubah PIN pengguna selama verifikasi.
- Belum menguji broadcast install/uninstall fisik serta retry offline di HP; penggantian snapshot dan data kosong diuji di API, normalisasi diuji unit test.

---

## Sub-Task 24 — Sinkronisasi Konfigurasi Launcher Saat Aktif

**Status:** [x] selesai — 2026-11-11; build + 61 tes dan verifikasi polling/offline/pemulihan di Xiaomi lolos

### Intent
Pilihan aplikasi di Parent App sudah tersimpan tetapi launcher belum berubah. Perbaiki keterlambatan whitelist/aturan dan beri umpan balik bila server tidak terjangkau.

### Todo List
- [x] Konfirmasi pilihan backend, cache/tampilan HP dan koneksi ADB reverse
- [x] Ambil konfigurasi saat Activity resume dan menerima HOME intent pada instance aktif
- [x] Tambahkan refresh konfigurasi ke siklus polling service 30 detik
- [x] Serialisasi refresh; pertahankan cache saat request gagal/respons null
- [x] Tampilkan pesan gagal sinkron dan tombol retry pada Home
- [x] Build + 61 unit test lolos dan pasang pembaruan Xiaomi tanpa menghapus data/PIN
- [x] Verifikasi polling otomatis, cache offline dan pemulihan koneksi di HP
- [x] Perbarui hasil dan konteks setelah verifikasi akhir

### Catatan
- Penyebab konkret: Xiaomi sempat terputus USB; APK debug memakai localhost:3999 lewat ADB reverse. Versi sebelumnya juga bergantung pada init HomeViewModel dan worker 15 menit.
- Pemilik mengubah pilihan selama sesi: awal lima entri/empat aktif, pemeriksaan akhir tiga entri/dua aktif; launcher mengikuti jumlah aktif. Agent tidak mengubah pilihan whitelist.
- Batas Gratis menghitung semua entri whitelist, termasuk yang nonaktif. Untuk mengganti aplikasi perlu menghapus entri, bukan hanya menonaktifkan switch.
- Detail: `docs/teknis/sinkronisasi-aturan.md`.

---

## Sub-Task 25 — Identitas Visual Bersama

**Status:** [x] selesai — 2026-11-11; implementasi, build, 61/41 tes, pemasangan dua perangkat dan peninjauan render.

### Intent
Samakan identitas Kids Launcher Anak dan Kids Launcher Orang Tua sesuai usulan yang disetujui pemilik, sambil mempertahankan suasana malam/terang masing-masing.

### Todo List
- [x] Pusatkan palet oranye/navy/krem, font Nunito dan bentuk komponen di android-shared
- [x] Terapkan logo rumah-bintang, wordmark/peran dan ikon adaptif/notifikasi bersama
- [x] Selaraskan tombol, kartu, tipografi, onboarding dan istilah penghubung
- [x] Ganti astronot 3D dengan ilustrasi editorial dari imagegen bawaan
- [x] Build dan unit test kedua aplikasi; pasang dengan -r tanpa mereset data
- [x] Tinjau Home nyata dan layar setup melalui fixture debug; cek viewport 320dp/font 130%
- [x] Dokumentasikan aset/prompt, hasil dan batasan di docs/desain/identitas-visual.md

### Catatan
- PIN, pairing, whitelist, auth, kontrak API serta enforcement tidak diubah. Fixture setup tidak melakukan pairing baru.
- Grid anak memakai satu kolom saat ruang efektif kecil/font besar; header dan jumlah mendapat ruang terpisah.
- Penilaian akhir desain oleh pemilik dan integrasi menyeluruh Sub-Task 22 tetap terpisah.

---

## Sub-Task 26 — Respons Kontrol Jarak Jauh dengan Payload Null

**Status:** [x] selesai — 2026-11-11; build + 63/43 tes lolos, kunci/buka kunci terkonfirmasi perangkat

### Intent
Perbaiki error saat kunci HP pada Parent dan polling Anak ketika LOCK_NOW/UNLOCK memiliki payload null sesuai kontrak API.

### Todo List
- [x] Cocokkan error UI dengan command PENDING di backend
- [x] Terapkan adapter payload null-safe pada DTO kedua aplikasi
- [x] Tambah regresi lock/unlock null dan antrean campuran pada kedua aplikasi
- [x] Build/test dan pasang Kids; verifikasi command pengguna menjadi EXECUTED dan layar istirahat
- [x] Build/test dan pasang Parent; uji buka kunci melalui UI normal
- [x] Catat hasil dan batasan di docs/teknis/payload-perintah-null.md

---

## Sub-Task 27 — Permintaan Home Default Saat Setup

**Status:** [x] implementasi selesai — 2026-11-12; 67 tes lolos, terpasang Xiaomi; pilihan default di dialog sistem masih perlu dikonfirmasi pemilik

### Intent
Launcher belum meminta Home default sehingga tombol Home kembali ke MIUI. Tambahkan permintaan lewat UI sistem untuk perangkat baru maupun yang sudah pairing.

### Todo List
- [x] Konfirmasi Home default aktual Xiaomi dan manifest
- [x] Tambahkan route setup wajib, RoleManager/fallback, dan pemeriksaan ulang pilihan aktual
- [x] Pertahankan urutan pairing/PIN/Usage Access serta aturan setelah setup
- [x] Tambahkan tes regresi routing batal/perubahan default dan prioritas enforcement
- [x] Build/test, pasang Xiaomi tanpa reset data, dan tinjau setup nyata
- [x] Catat batasan konfirmasi pengguna serta perbarui konteks

---

## Sub-Task 28 — Pemilih Launcher Setelah PIN Orang Tua

**Status:** [x] implementasi selesai — 2026-11-12; build + 67 tes lolos, APK terpasang

### Intent
Atas permintaan pemilik, PIN orang tua yang benar langsung membuka pilihan launcher default agar mudah kembali ke launcher bawaan.

### Todo List
- [x] Ubah enterParentMode ke ACTION_HOME_SETTINGS, fallback Settings bila tidak tersedia
- [x] Pertahankan validasi PIN/lockout dan ParentSession yang ada
- [x] Build/test dan pasang pembaruan Xiaomi tanpa reset data
- [x] Catat hasil dan batasan pengujian PIN fisik

---

## Sub-Task 29 — Audit Enforcement dan Kesiapan Rilis

**Status:** [-] berjalan — 2026-11-12; perbaikan dipasang di Xiaomi, debug/release + 76 tes + lint lolos; Settings/WhatsApp biasa/whitelist/offline teruji. Ketukan notifikasi, reboot, process death sistem dan OEM lain belum; force-stop terbukti mematikan izin, pemilik sudah mengaktifkan kembali.

### Intent
Pemilik akan mempublish dan menjual aplikasi lintas merek. Audit jalur notifikasi/Recents/tautan/Settings/reboot, perkuat mode instal biasa, evaluasi batas klaim dan rancang mode Device Owner sebagai opsi terpisah.

### Todo List
- [x] Periksa service, Usage Access, Home default dan whitelist tanpa mengubah data/PIN
- [x] Reproduksi kegagalan dengan intent Settings dan catat penolakan background Home MIUI
- [x] Tambahkan Accessibility opt-in dengan disclosure terpisah, consent lokal, pilihan mode dasar dan aturan whitelist/lock yang sama
- [x] Pisahkan HTTP pelaporan dari enforcement dan perbaiki deteksi lifecycle Activity/sesi panjang
- [x] Build + 76 unit test; pasang `-r` ke Xiaomi dan cocokkan checksum
- [x] Verifikasi teks disclosure pada UI normal tanpa membaca pesan/notifikasi pribadi
- [x] Tulis audit rilis, matriks QA lintas OEM dan rancangan mode Device Owner di docs/rilis/audit-enforcement.md
- [x] Uji Settings 3/3 pada APK final (0,72–0,99 dtk), game whitelist, deep link Settings, serta enforcement saat reverse backend terputus sementara
- [x] Uji buka WhatsApp explicit Main: benar-benar terbuka lalu ditarik Home; tanpa membaca pesan, berbeda dari ketukan notifikasi
- [x] Uji force-stop, catat keterbatasan, buka Home kembali dan verifikasi pemilik mengaktifkan ulang izin melalui UI
- [x] Build release dan lintDebug (65 warning, nol error); cocokkan checksum APK final terpasang
- [x] Pemilik mengaktifkan layanan melalui Settings; enabled/bound terverifikasi termasuk setelah update final
- [x] Catat penilaian pemilik: hasil sementara cukup bagus (2026-11-12), belum persetujuan rilis
- [ ] Uji ulang WhatsApp melalui ketukan notifikasi fisik; penilaian umum pemilik belum dianggap konfirmasi kasus ini
- [ ] Uji fisik whitelist, Settings/intent, Home/Back/Recents, offline, izin dicabut, service mati dan reboot
- [ ] Validasi OEM/Android lain menggunakan perangkat khusus yang disetujui; Vivo tetap Parent
- [ ] Putuskan kelulusan closed testing/rilis berbayar dari hasil nyata, bukan build saja

### Batasan
Belum ada perubahan Device Owner/reset/perizinan paksa, backend atau Parent App. Accessibility bukan jaminan pencegahan launch di OS; deklarasi dan peninjauan Play tetap diperlukan. SDK35, billing Midtrans dan persyaratan data/distribusi dicatat sebagai pekerjaan rilis terpisah. Kasus WhatsApp berasal dari laporan pemilik, bukan pembacaan notifikasi oleh agent.

**Checkpoint pemilik:** perbaikan dinilai cukup bagus untuk sementara, lalu pemilik meminta update dokumen. Sub-Task 29 tetap berjalan untuk pengujian fisik yang tersisa dan validasi lintas OEM; tidak ditutup hanya karena build dan sebagian uji lulus.

---

## Sub-Task 30 — Parent App: Laporan, Sinkronisasi, UI dan Keamanan

**Status:** [~] implementasi, build, tes, lint, pemasangan dan QA visual fixture di Vivo selesai; pengujian multi-perangkat nyata dan pembayaran nyata belum.

- [x] Tab Laporan memilih perangkat, mempertahankan pilihan yang masih ada, dan memuat ulang saat layar dibuka. Route dari detail tetap pada perangkatnya; request lama dibatalkan saat pilihan berubah. Tes pemilihan mencakup perangkat terhapus dan route tetap.
- [x] Daftar aplikasi memberi label “Muat ulang” untuk pembacaan snapshot server. Whitelist dan jadwal menjelaskan bahwa perubahan berlaku setelah HP anak menyinkronkan aturan.
- [x] Beranda menampilkan kartu aktivitas anak sebelum kalender/banner; label aplikasi terlama dibuat akurat. Label navigasi bawah diperbesar dan dapat memakai dua baris.
- [x] Pembayaran menampilkan jumlah transaksi dari API sebelum WebView dibuka. URL awal dibatasi ke host Midtrans HTTPS, HTTP dan skema eksternal yang tidak dikenal diblokir; akses file/content dan mixed content WebView dimatikan. Lint error lama pada onBackPressed dibenahi.
- [x] Access/refresh token Parent dienkripsi memakai Android Keystore AES-GCM. Sesi lama dimigrasikan di tempat tanpa logout atau penghapusan profil.
- [x] `assembleDebug`, `assembleRelease`, `testDebugUnitTest` (44 tes, nol gagal), dan `lintDebug` (nol error, 15 warning) lulus memakai JDK 17/SDK lokal. APK release tidak dipasang/dipublikasikan.
- [x] Vivo USB `10DD650E990001K`: `adb install -r` berhasil; SHA256 APK lokal dan terpasang cocok (`83ea36e30d905d44a1cef5681955d5c807508358d3a7d918db6a484b4eda5f14`). MainActivity aktif tanpa AndroidRuntime crash pada log yang diperiksa. DataStore menunjukkan dua penanda token terenkripsi dan nol penanda JWT lama; isi token tidak dibaca atau dicatat.
- [x] Setelah pemilik membuka lockscreen Vivo, fixture debug Beranda menampilkan kartu anak sebelum kalender/banner; fixture Laporan dua anak menampilkan menu Bilal/Salsa dan teks/navigasi tetap terbaca pada font scale 1,5×. Bukti di `docs/design/screenshots/parent-improvements/`. App dikembalikan ke MainActivity. Ini render contoh, bukan validasi data akun nyata.
- [ ] Uji pembayaran nyata, terutama deeplink e-wallet/bank yang diizinkan, dan uji Laporan dengan dua perangkat nyata. Backend dan kontainer dev tidak dijalankan dalam pekerjaan ini.

**Batasan:** Parent App tetap memakai endpoint debug lokal dan harga daftar paket statis; jumlah transaksi final ditampilkan dari API sebelum membuka pembayaran. Ini belum menjadi persetujuan rilis produksi. Uji integrasi dua HP dan audit rilis Sub-Task 22/29 tetap terpisah.

---

## Sub-Task 31 — Perbaikan Temuan Review (2026-12-21)

**Status:** [~] kode, build, tes, dan uji Vivo selesai; sisa uji di bawah.

- [x] **Perlindungan tidak lepas karena 401 biasa.** Backend mengirim `code: DEVICE_REMOVED` hanya bila orang tua menghapus device; hanya itu yang memanggil `unpair()`. 401 lain menyimpan `needs_relink`: PIN, aturan, dan whitelist tetap berlaku. Orang tua memasukkan PIN → layar pairing → hubungkan ulang (device lama perlu dihapus dulu di Parent App bila batas paket tercapai).
- [x] **Rate limit** di Redis (`@RateLimit`): login 10/15 menit per IP+email dan 100/15 menit per IP, register 20/jam, refresh 300/15 menit, pairing 30/10 menit, ubah profil 20/15 menit. Redis mati → request diteruskan. `trust proxy` aktif di production.
- [x] **Batas harian per app** ditegakkan di kedua service; tile diredupkan. Tidak dilaporkan sebagai percobaan terlarang. EXTEND_TIME tidak menambah batas per app.
- [x] **deviceToken** dienkripsi Keystore (`KeystoreTokenCipher` bersama), token lama dimigrasikan di tempat.
- [x] **ESLint** dikonfigurasi; CI tidak lagi gagal karena konfigurasi hilang.
- [x] **Compose production** memakai `COMPOSE_FILE=docker-compose.yml`; sebelumnya override dev ikut termuat (port DB terbuka, nginx mati).
- [x] **SDK 36**, `QUERY_ALL_PACKAGES` dihapus, `isMonitoringTool` ditambahkan, Back di layar pembayaran dipindah ke dispatcher. Sisa Play Store: `docs/rilis/kesiapan-google-play.md`.
- [x] **Git lokal** + `.gitignore`.
- [x] Uji Vivo V2248/Android 15: token lama menjadi terenkripsi; secret device diganti → PIN/aturan/whitelist tetap ada; Kalkulator batas 1 menit ditarik pulang pada detik ke-71 dan ditolak saat dibuka lagi, Jam tanpa batas tetap terbuka; Settings diblokir dan dilaporkan; sesi Parent bertahan setelah force-stop.
- [ ] Uji hubungkan ulang lewat PIN sampai pairing baru; Accessibility tanpa `QUERY_ALL_PACKAGES`; Xiaomi/MIUI; Android 16.

---

## Sub-Task 32 — SumoPod QRIS, Hapus Akun, Minta Izin, Kategori (2026-12-21)

**Status:** [~] kode selesai; 73 Jest + 34 cek API ke DB dev + 82/46 tes Android, build debug/release, lint 0 error; migrasi Room v2 terkonfirmasi di Vivo (3 app, riwayat tetap ada)

- [x] **Midtrans diganti SumoPod** (`SumopodService`, docs resmi: https://docs.sumopod.com/api/managed-payment). Kolom `midtransOrderId` menjadi `orderId`, `snapToken` dihapus, `paymentId` ditambah. Nama dan email orang tua tidak dikirim ke SumoPod.
- [x] **Webhook** diverifikasi dengan signature Svix atas body mentah (`rawBody: true`). Pembayaran yang masuk setelah event expired tetap mengaktifkan paket; satu order hanya bisa aktif sekali.
- [x] **QRIS Instant:** kodenya tidak ada di docs publik (hanya `QRIS`). Metode diatur lewat `SUMOPOD_PAYMENT_METHOD`; salin kodenya dari tab Quick Start.
- [x] **Halaman bayar di Parent App:** tertutup sendiri setelah pembayaran; tombol unduh QR menyimpan ke Galeri (Android 10+), karena bayar dari HP yang sama butuh gambar QR.
- [x] **Hapus akun:** `POST /users/me/delete` (password), menu di Akun saya, dan halaman web `/hapus-akun`. ID device dicatat di `removed_devices` supaya HP anak dilepas; device yang hilang dari DB tanpa catatan itu tetap terkunci.
- [x] **Minta Izin:** `POST /device/request-time`, notifikasi "minta izin menambah waktu layar".
- [x] **Kategori pilihan orang tua:** `WhitelistedApp.category` (`AUTO` = tebakan), pemilih di Aplikasi yang diizinkan, migrasi Room 1→2 di Kids Launcher. `AppCategory` pindah ke `:android-shared`.
- [x] Bayar di sandbox (simulasi) dengan API key asli: webhook SumoPod lewat ngrok mengaktifkan PREMIUM 30 hari; webhook yang sama dikirim ulang tidak menambah masa aktif. API SumoPod menolak skema app untuk return URL, jadi dipakai `https://kidslaunch-parent.invalid/payment/...` yang ditangkap WebView.
- [x] Bayar dari Parent App di Vivo (Android 15): QRIS tampil, unduh QR tersimpan ke Galeri, simulasi bayar → halaman menutup sendiri ±5 detik dan paket PREMIUM tampil aktif. Perpanjang dan upgrade ke FAMILY lolos lewat API.
- [x] Halaman bayar menjadi popup di menu paket (`PaymentDialog.kt`, menggantikan Activity) dengan tombol Simpan QR ke Galeri; dialog konfirmasi terpisah dihapus, jumlah dari server tampil di judul popup. Diuji di Vivo.
- [ ] Mode Live dan metode QRIS Instant. Bila "Charge fee to customer" dinyalakan di SumoPod, pastikan dulu `amount` di webhook tetap harga paket; jumlah yang berbeda ditolak.
- [ ] Notifikasi FCM sungguhan untuk Minta Izin.

---

## Ringkasan Alur Sistem

### Pairing Flow (Pertama Kali Setup)
1. Orang tua buka Parent App → tap "Tambah Device" → generate pairing code
2. Anak input kode di Kids Launcher → device terhubung ke akun orang tua
3. Kids Launcher simpan `deviceId` + `authToken` ke DataStore
4. Orang tua set whitelist + screen time dari Parent App

### Daily Operation Flow
1. Anak buka HP → langsung masuk Kids Launcher (home screen)
2. Kids Launcher tampilkan hanya app yang di-whitelist
3. Background service hitung usage secara lokal
4. Setiap 5 menit, sync usage ke backend
5. Orang tua buka Parent App kapan saja → lihat usage real-time (polling 30 detik)

### Remote Lock Flow
1. Orang tua tap "Kunci HP Sekarang" di Remote Control
2. Parent App → `POST /devices/:id/commands` dengan `commandType: LOCK_NOW`
3. Backend simpan command, kirim FCM ke HP anak
4. `KidsFcmService` di Kids Launcher terima payload
5. Launcher tampilkan `BedtimeScreen`; `UsageTrackingService` menarik pulang app lain
6. Kids Launcher call `PATCH /commands/:id/ack` → status jadi EXECUTED
7. Parent App terima update status → tampilkan "HP Terkunci ✅"

---

## Dependency Antar Sub-Task

```
Sub-Task 1 (Infra)
    └── Sub-Task 2 (API Setup)
            ├── Sub-Task 3 (Auth)
            │       ├── Sub-Task 4 (Devices)
            │       │       ├── Sub-Task 5 (Whitelist + ScreenTime + Usage)
            │       │       ├── Sub-Task 6 (Commands + Notifications)
            │       │       └── Sub-Task 7 (Subscription)
            │       └── [semua endpoint siap]
            └── Sub-Task 8 (Kids Launcher Setup)
                    ├── Sub-Task 9 (Kids Launcher UI)
                    └── Sub-Task 10 (Kids Launcher Services)

Sub-Task 11 (Parent App Setup)
    ├── Sub-Task 12 (Auth Screens)
    ├── Sub-Task 13 (Dashboard + Device)
    ├── Sub-Task 14 (Whitelist + Screen Time)
    ├── Sub-Task 15 (Reports + Remote Control)
    └── Sub-Task 16 (Subscription + Settings)

Temuan uji perangkat nyata (setelah Sub-Task 1–16):
    ├── Sub-Task 17 (Kids Launcher: lepas ketergantungan screen pinning) ← butuh Sub-Task 9, 10
    ├── Sub-Task 18 (Kids Launcher: Polish UI)                          ← butuh Sub-Task 9; sebaiknya setelah 17
    └── Sub-Task 19 (Parent App: Polish UI)                             ← butuh Sub-Task 11–16
```

> Sub-Task 8–10 (Kids Launcher) dan Sub-Task 11–16 (Parent App) dapat dikerjakan paralel setelah Sub-Task 3 (Auth API) selesai karena API contract sudah jelas.


## Sub-Task 33 — Perbaikan Tampilan dan Ikon Aplikasi Asli (2026-12-21)

**Status:** [~] kode selesai; 76 Jest + 82/46 tes Android, build debug/release, lint 0 error

- [x] **Parent App:** ikon "Buka kunci" memakai gembok terbuka; kartu Jadwal, Paket, dan Anak punya garis tepi; kategori menjadi tombol; hapus aplikasi punya tombol sendiri (geser tetap bisa).
- [x] **Laporan:** hari ini memakai batang per aplikasi (nama utuh + ikon), grafik kolom hanya untuk 7/30 hari; ajakan upgrade hanya untuk paket Gratis.
- [x] **Bahasa:** "whitelist", "device", "server", "sinkron", dan "pairing" diganti kata sehari-hari di layar orang tua.
- [x] **Ikon asli:** Kids Launcher mengunggah ikon yang diminta `missingIcons` sekali saja; tabel `app_icons` (migrasi `20261221120000_app_icons`), ikut terhapus bersama perangkat atau saat aplikasinya dicopot. Parent App jatuh ke huruf awal bila ikon belum ada.
- [x] **Kids Launcher:** latar biru lebih cerah, gambar vektor digambar ulang mengikuti gaya astronot, teks layar kunci diringkas. Kartu kategori tetap memakai bentuk lama dengan warna gelap senada latar (versi pastel ditolak pemilik). Header beranda diam dan hanya kartu yang digulir (di layar pendek/huruf besar header ikut tergulir); ukuran astronot, sapaan, dan kartu diperkecil atas permintaan pemilik.

**Catatan:** migrasi dan API harus dipasang sebelum APK baru. Ikon tidak diperbarui bila aplikasi mengganti ikonnya, kecuali aplikasinya dicopot lalu dipasang lagi.

**Belum diuji:** ikon asli di Parent App dengan akun yang terhubung ke HP anak; beranda Kids Launcher sebagai Home dengan aplikasi asli; HP selain Vivo.

## Sub-Task 34 — Polish Dua Beranda dan Ikon Kategori (2026-12-22)

**Status** · Build debug dan 82/46 unit test lulus. Kedua APK dipasang melalui USB dan diuji dengan data contoh di Vivo. Pairing dua HP dan uji TalkBack serta tablet masih terbuka.

- [x] Kids Launcher memakai latar slate navy, strip sisa waktu, kartu kategori gelap yang sejajar, dan posisi gulir yang bisa dipulihkan saat kembali dari kategori.
- [x] Parent App memakai satu kartu waktu layar per anak serta pintasan pengaturan jadwal dan izin aplikasi untuk HP anak yang dipilih. Dock menyesuaikan ruang pada font besar.
- [x] Tujuh ilustrasi ImageGen transparan dipakai bersama pada kartu Kids dan pemilih kategori Parent.
- [x] Kode penghubung tampil lebih awal dengan instruksi kode → PIN → izin penggunaan → aplikasi Home. Status permintaan waktu dan perintah jarak jauh diberi teks sesuai tahapnya.

Acuan, prompt generasi aset, dan verifikasi perangkat ada di [review UI kedua app](../desain/kana-launcher.md).

## Sub-Task 35 — Mode Terang dan Gelap Kids Launcher (2026-12-22)

- [x] Tambahkan pilihan mode di beranda, dengan mode gelap sebagai bawaan dan preferensi lokal yang bertahan saat launcher dibuka ulang.
- [x] Terapkan palet terang krem/navy ke beranda, kategori, setup, dialog, dan layar istirahat, dengan aset kategori yang sama.
- [x] APK debug dibangun dengan satu worker, 82 unit test lulus, dan APK terpasang di Vivo melalui USB.
- [x] Uji perpindahan tema, pemulihan tema saat beranda dibuka ulang, serta tombol Orang tua dan dialog PIN pratinjau di Vivo.

[Acuan mode terang](../desain/kana-launcher.md).

## Sub-Task 36 — Landing Page Kids Launcher (2026-12-22)

- [x] Buat [halaman statis](../../apps/landing/index.html) berbahasa Indonesia dengan masalah yang dipecahkan, studi kasus ilustratif pengaturan jam main, cara memasangkan kedua HP, dan pertanyaan umum.
- [x] Gunakan ilustrasi ImageGen dan identitas produk bersama. Ambil pratinjau dari tampilan Compose asli di HP dengan APK pratinjau terpisah yang memakai data fiktif. Tampilkan beranda anak dalam mode gelap dan terang, serta satu dasbor orang tua dalam ukuran normal.
- [x] Tampilkan tombol Google Play tanpa tautan sampai URL resmi tersedia.
- [x] Periksa tampilan di Chrome lebar 320, 390, 768, 1024, dan 1440 piksel. Uji navigasi, pilihan tema dengan keyboard, dan buka-tutup FAQ.

[Cara pratinjau dan sumber aset](../panduan/landing-page.md).

## Sub-Task 37 — Landing Page: Harga, Kontak, Izin, SEO (2026-12-22)

- [x] Tambahkan bagian Harga (Gratis Rp0, Premium Rp29.000/30 hari, Family Rp49.000/30 hari) yang mengikuti `subscription-limits.ts` dan `subscription-logic.ts`. Sebutkan pembayaran QRIS tanpa perpanjangan otomatis.
- [x] Tambahkan kontak di FAQ dan footer, FAQ izin (Akses data penggunaan wajib, Aksesibilitas opsional), FAQ cara bayar, dan Android minimum 8.0 (`minSdk 26`).
- [x] Rapikan bahasa (istilah "jatah harian" diseragamkan; FAQ "Kapan aturan berlaku" kini menjawab "kurang dari satu menit").
- [x] Ganti font menjadi subset WOFF2 Latin dengan ketebalan 400–900 (277 KB → 44 KB). Tambahkan canonical, Open Graph, Twitter card, JSON-LD, `og-image.jpg`, `robots.txt`, dan `sitemap.xml`.
- [ ] Domain `kidslaunch.id` dan email `admin@kidslaunch.id` masih asumsi (lihat [README landing](../panduan/landing-page.md)). Tombol Google Play masih menunggu URL.

## Sub-Task 38 — Parent App: Permukaan Timbul dan Tipografi Tebal (2026-12-22)

- [x] Tema baru mengikuti landing: latar krem, blok navy sebagai pusat perhatian tiap layar, kartu berwarna tanpa garis tepi, dan judul Nunito Black (ketebalan Black ditambahkan ke `BrandFont` bersama).
- [x] Komponen `RaisedSurface`, `ParentButton` (Primary/Dark/Soft/Light/Danger), `HeroCard`, `Pill`, dan `FeatureRow` berwarna dipasang di semua layar Parent. `BrandButton` tidak lagi dipakai di Parent; Kids tidak berubah.
- [x] Build debug dan 46 unit test lulus, Kids tetap ter-compile. 12 layar fixture serta 320 dp/font 130% ditinjau di Vivo. [Catatan dan screenshot](../desain/kana-parent.md).
- [ ] Dialog masih memakai gaya Material yang diwarnai tema. Uji dengan akun dan API nyata baru sebatas login dan Beranda.

## Sub-Task 39 — Ganti Nama Menjadi Kana Launcher (2026-12-22)

- [x] Pemilik memilih merek **Kana** (dari "kanak-kanak"). App HP anak bernama **Kana Launcher** karena memang launcher; app HP orang tua bernama **Kana Parent** karena app kontrol biasa. Judul Play Store direncanakan "Kana Launcher: Beranda Anak" dan "Kana Parent: Parental Control". `BrandLockup` kini menampilkan nama app (dengan keterangan opsional), dan paket bayar bernama "Kana Premium"/"Kana Family".
- [x] Semua teks yang terlihat pengguna di Kids, Parent, API (nama paket pembayaran, halaman hapus akun, judul Swagger), dan landing diganti. `og-image.jpg` dan tiga screenshot landing diambil ulang dari harness debug di Vivo.
- [x] Build debug kedua app terpasang di Vivo, label APK terverifikasi, 76 Jest lulus, API dev direstart.
- [ ] Belum diubah, menunggu keputusan pemilik: package id Android (`com.kidslaunch.*`, mengubahnya sama dengan app baru di Play Store), nama kelas internal, domain `kidslaunch.id`. Domain kosong per 2026-12-22: `kanakids.id`, `kanaanak.id`, `kanalauncher.id`, `kanalauncher.com`, `kanakids.app` (cek ulang saat membeli). Merek di PDKI belum dicek.

## Sub-Task 40 — Kana Parent: Revisi Mengikuti Referensi UI Baru (2026-12-22)

- [x] Sesuaikan delapan layar acuan dengan palet navy dan oranye, permukaan terang, kartu berbayang lembut, serta navigasi bawah terang.
- [x] Gunakan ilustrasi ImageGen berlatar transparan untuk login. Tampilkan sapaan berdasarkan nama akun dan gunakan data penggunaan asli untuk ringkasan serta laporan.
- [x] Tinjau [delapan layar di Vivo V2248](../desain/tangkapan-layar/kana-parent-delapan-layar.jpg) melalui pratinjau data contoh. SHA256 APK terpasang cocok dengan build debug. API lokal sedang mati saat pemeriksaan.

[Referensi dan catatan implementasi](../desain/kana-parent.md).

## Sub-Task 41 — Kana Parent lebih ringkas (2026-12-22)

- [x] Perkecil teks utama, ikon dan jarak kartu. Kembalikan menu navy mengambang dengan tombol tambah oranye.
- [x] Build debug dan 46 unit test lulus. SHA256 APK terpasang cocok. [Empat tab pratinjau di Vivo](../desain/tangkapan-layar/kana-parent-empat-tab.jpg) memakai data contoh.

## Sub-Task 42 — Waktu layar, ikon dan pusat notifikasi

- [x] Menu tiga titik di aplikasi yang diizinkan menyediakan batas harian 1–1440 menit dan hapus batas. PATCH mengirim null eksplisit untuk menghapus.
- [x] Ringkasan penggunaan menyertakan ikon aplikasi terpakai dan jumlah tambahan waktu dengan status EXECUTED berdasarkan waktu konfirmasi server pada hari WIB berjalan. Jika jadwal gagal dimuat, batas ditampilkan sebagai belum tersedia.
- [x] Lonceng membuka 50 notifikasi terbaru dari perangkat aktif milik akun. Permintaan tambahan waktu membuka kontrol jarak jauh. Jalankan migrasi 20261222170000_parent_notifications sebelum memperbarui API.
- [x] Uji API lokal memakai dua akun sementara dan satu klien anak simulasi. Verifikasi tambah/hapus batas, ikon, pembatasan notifikasi berulang, pemisahan akun, konfirmasi berulang dan pergantian hari. Akun uji sudah dihapus.
- [x] Uji pratinjau di Vivo untuk simpan/hapus batas 25 menit dan navigasi ke kontrol jarak jauh. APK Parent terpasang sesuai checksum.
- [x] Periksa keberhasilan pengambilan token Firebase sebelum membaca hasil di kedua app. Lulus 80 tes API, 46 Parent dan 82 Launcher. Lint Parent 0 error dan 8 peringatan.
- [ ] Uji dua HP fisik, notifikasi Firebase dengan konfigurasi proyek asli, dan transaksi QRIS live. Pengujian pilihan gateway memakai simulasi HTTP.
- [x] 23 Desember 2026 WIB, Parent emulator API 37 dan Vivo V2248 mode dasar, akun FREE yang sudah terhubung. Batas Kalkulator 1 menit tersimpan di Room, aplikasi kembali ke Launcher setelah 66 detik tercatat dan muncul “Besok lagi ya”. Hapus batas dari Parent menghasilkan null di Room dan Kalkulator dapat dibuka lagi. Pusat notifikasi memuat riwayat akun.
- [x] Pulihkan pengiriman laporan setelah API tersedia lagi (Sub-Task 43). Kondisi sebelum perbaikan berikut. Vivo mencatat 1.203 detik hari ini belum terkirim, Parent menampilkan 0 menit. UsageSyncWorker mencatat 13 percobaan. Pemicu manual JobScheduler dijadwalkan ulang dengan jeda 4 jam 19 menit. Penyebab awal kegagalan belum terkonfirmasi. Hasil uji ulang ada di bawah.

## Sub-Task 43 — Pemulihan laporan pemakaian (2026-12-23)

- [x] Saat layanan Launcher aktif, kirim antrean Room setelah pengambilan aturan berhasil (polling sekitar 30 detik). Pengiriman berjalan terpisah dari pemeriksaan aplikasi dan perintah. Batasi percobaan worker pemakaian menjadi tiga per periode. Pekerjaan berkala lama yang tertunda tidak perlu dihapus.
- [x] Gunakan satu mutex untuk pemilihan, pengiriman dan konfirmasi batch. Tandai hanya batch dengan respons sukses dan jumlah diterima sesuai. Tes konkurensi, kegagalan di batch kedua dan konfirmasi parsial lulus.
- [x] Uji Vivo V2248 dengan reverse 3999 dilepas saat pembaruan APK, lalu dipulihkan. Antrean 1.084 event tetap utuh selama offline. Tanpa membuka ulang app, ketiga POST /usage mendapat HTTP 200 sekitar 25 detik setelah tersambung. Server dev bertambah dari 1.000 menjadi 2.084 event unik (+20.200 detik), tetap sama setelah polling berikutnya. Antrean lokal kosong. Hari ini 64 event, 1.203 detik di Room dan PostgreSQL, 20 menit di Laporan Parent.
- [x] Pertahankan polling Beranda Parent 30 detik saat aktif. Samakan tampilan sisa waktu Beranda dan detail dengan Launcher (batas dikurangi menit penuh yang terpakai), tanpa mengubah durasi asli.
- [x] Kedua build debug dan 85 tes Launcher + 47 tes Parent lulus. APK terpasang cocok SHA256 dengan build. Beranda dan detail anak di emulator API 37 menunjukkan terpakai 20 menit, sisa 40 menit sesuai Vivo.

Batas pengujian: mutex mencegah pengiriman bersamaan dalam satu proses. API belum memiliki ID event dari klien untuk mencegah duplikasi jika server menyimpan data lalu respons hilang. Pemulihan cepat membutuhkan layanan aktif dan koneksi API yang berfungsi. Penyebab awal 13 percobaan lama tidak diketahui.

## Sub-Task 44 — Uji kontrol Premium lokal (23 Desember 2026 WIB)

- [x] Parent emulator API 37 dan Launcher Vivo V2248 mode dasar. Paket FREE dinaikkan sementara di DB dev tanpa transaksi. Empat perintah dikonfirmasi EXECUTED lewat polling. Pesan tampil (22,2 detik), layar istirahat muncul (18,4 detik), Home kembali setelah buka kunci (27,4 detik), dan bonus 15 menit diterapkan (4,8 detik). Durasi diukur dari pembuatan hingga konfirmasi di server.
- [x] Ubah sementara jadwal Rabu lewat Parent. Setelah refresh Home, mulai 12.00 menampilkan waktu bermain berikutnya 12.00. Uji ini tidak menunggu pergantian jam alami. Batas 20 menit memunculkan layar istirahat. Minta Izin di Vivo menghasilkan notifikasi dalam aplikasi Parent. Ketukan membuka kontrol, tambahan waktu membuat kedua layar menunjukkan sisa 15 menit.
- [x] Matikan sementara izin Kalkulator. Pembukaan langsung lewat ADB kembali ke Launcher dan muncul di pusat notifikasi Parent dengan nama paket. Ini tidak menguji push FCM atau perintah BLOCK_APP.
- [x] Pulihkan izin Kalkulator, jadwal 06.00–23.59 dengan batas 60 menit dan paket Gratis tanpa kedaluwarsa. Bonus 15 menit tetap berlaku sampai hari WIB berganti. Kedua app menunjukkan 55 menit tersisa. Riwayat perintah dan notifikasi uji dipertahankan.
- [x] Tindak lanjut di Sub-Task 45. Setelah penurunan paket langsung di DB, halaman langganan sempat menunjukkan Gratis namun tab Akun masih Premium sampai Parent dibuka ulang.

## Sub-Task 45 — Status paket Akun dan nama aplikasi di notifikasi (23 Desember 2026 WIB)

- [x] GET dan PATCH profil memakai effectiveTier. Parent mengambil profil saat tab Akun aktif kembali dan tiap 30 detik ketika terlihat. Saat offline profil terakhir tetap tersedia.
- [x] Notifikasi percobaan membuka aplikasi memakai nama dari daftar HP terkait. Riwayat lama diterjemahkan saat dibaca tanpa migrasi. Jika nama tidak tersedia, tampilkan “aplikasi yang diblokir”.
- [x] Build API, lint API, 84 Jest, build debug Parent dan 47 tes Parent lulus. API dev diperbarui. APK Parent di emulator API 37 cocok dengan build.
- [x] Uji emulator dengan riwayat asli menampilkan “BILAL mencoba membuka Kalkulator.” Paket Gratis berubah ke Premium saat tab dibuka kembali dan menjadi Gratis saat masa uji berakhir, tab tetap terbuka dan PID sama. DB dev dikembalikan ke FREE tanpa tanggal kedaluwarsa. Tidak ada transaksi. Notifikasi baru diuji melalui Jest, Vivo tidak tersedia lewat ADB saat uji ini. Firebase ditunda.

## Sub-Task 46 — Harga paket langsung dari PostgreSQL (23 Desember 2026 WIB)

- [x] Migrasi dev menambah subscription_prices dan subscriptions.amount, mengisi 19 pesanan Premium dan 3 Family dengan harga tetap sebelumnya. Pengelolaan lewat SQL di docs/panduan/harga-paket.md.
- [x] Harga dibaca saat menampilkan paket dan membuat pesanan. Webhook memeriksa nominal pesanan. Parent mengirim expectedPrice dan memuat harga ulang bila berubah. Landing dan JSON-LD memuat harga API publik.
- [x] Build API, lint API, 86 Jest, build debug dan 48 tes Parent lulus. APK di emulator cocok dengan build. Uji perubahan DB Premium Rp19.900 tanpa restart API di Chrome dan emulator berhasil. Harga kembali Rp29.000 dan Rp49.000. Pengujian pembayaran memakai mock, tanpa transaksi nyata. Belum diterapkan ke produksi.

## Sub-Task 47 — Konfigurasi Firebase lokal (23 Desember 2026 WIB)

- [x] Konfigurasi kedua package diverifikasi. Backend mendukung FIREBASE_SERVICE_ACCOUNT_FILE dengan fallback JSON. Kredensial di luar repo, mode 0600. Autentikasi Google berhasil.
- [x] Build API, lint API, 86 Jest, 85 tes Launcher dan 48 tes Parent lulus. Kedua APK debug dengan Google Services terpasang dan checksum cocok. Registrasi token server HTTP 200 di kedua perangkat.
- [x] Dua pengiriman lewat FcmService muncul di notifikasi sistem Parent emulator (foreground dan background). Pesan data uji tanpa aksi mencapai handler Launcher Vivo. Akun tetap FREE. Launcher Vivo bawaan aktif dan Kana Launcher kembali dihentikan setelah tes.
- [ ] Saat siap mengaktifkan kembali Launcher dan menguji dengan akun Premium, verifikasi perintah dari UI Parent sampai ack melalui FCM. Deployment produksi belum dilakukan.

## Sub-Task 48 — Landing: screen time dan fitur unggulan (23 Desember 2026 WIB)

- [x] Tambah bagian Screen time (anjuran per usia, data BPS, kebiasaan keluarga), batas harian per aplikasi, dan kontrol jarak jauh. Sumber dicatat di README landing.
- [x] Ganti screenshot beranda Parent dan tambah layar kontrol jarak jauh. Sesuaikan kartu harga, langkah pemasangan, FAQ, meta, dan JSON-LD.
- [x] Hapus klaim blokir aplikasi dari paket Premium. API mendukung BLOCK_APP, tetapi Kana Parent belum punya tombolnya.
- [x] Periksa tata letak di Chrome pada 320, 375, 768, 1024, dan 1280 px. Tautan Google Play, domain, dan email masih menunggu pemilik.
