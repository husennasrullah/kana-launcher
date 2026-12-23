# AGENT.md — Arahan Kerja Kana Launcher (dulu Kids Launcher SaaS)

> Konteks khusus Codex dan status sesi terbaru: [`codex-agent.md`](codex-agent.md). Baca bersama panduan ini saat melanjutkan pekerjaan dengan Codex.

Dokumen ini adalah panduan kerja utama selama implementasi. Baca file ini di awal setiap sesi kerja sebelum melakukan apapun. Jangan berasumsi — selalu rujuk file ini dan plan file untuk konteks.

---

## 1. Tentang Project Ini

**Nama:** Kana Launcher (sejak 2026-12-22, Sub-Task 39; sebelumnya Kids Launcher SaaS). Merek **Kana** dengan dua app: **Kana Launcher** (launcher di HP anak) dan **Kana Parent** (app kontrol biasa di HP orang tua; judul Play Store yang direncanakan "Kana Parent: Parental Control"). Paket bayar bernama "Kana Premium" dan "Kana Family". Package id `com.kidslaunch.*`, nama kelas, folder `apps/kids-launcher/`, dan domain `kidslaunch.id` sengaja belum diganti. Di dokumen ini, "Kids Launcher" tetap berarti komponen app anak.
**Deskripsi:** Platform Android launcher khusus anak usia 3–9 tahun dengan sistem parental control jarak jauh dan model bisnis freemium.

**Tiga komponen utama:**
- `apps/kids-launcher/` — Android launcher yang menggantikan home screen HP anak
- `apps/parent-app/` — Android app monitoring dan kontrol untuk orang tua
- `apps/api/` — REST API backend NestJS, self-hosted di VPS

**File plan lengkap:** [`kids-launcher-saas-plan.md`](kids-launcher-saas-plan.md)
> Sebelum mengerjakan apapun, baca sub-task yang relevan di plan file tersebut.

---

## 2. Struktur Monorepo

```
kids-saas/                          ← root project
├── AGENT.md                        ← file ini
├── kids-launcher-saas-plan.md      ← plan implementasi lengkap
├── docker-compose.yml
├── docker-compose.override.yml
├── .env.example
├── .env                            ← JANGAN commit ke git
├── nginx/
│   └── conf.d/
│       └── api.conf
├── scripts/
│   ├── setup-vps.sh
│   └── backup-db.sh
├── .github/
│   └── workflows/
│       ├── deploy.yml
│       └── pr-check.yml
├── apps/
│   ├── api/                        ← NestJS Backend
│   ├── kids-launcher/              ← Android Kotlin (HP anak)
│   └── parent-app/                 ← Android Kotlin (HP orang tua)
└── packages/
    └── shared/
        ├── android-shared/         ← Android library: konstanta bersama
        └── api-types/              ← TypeScript types bersama
```

---

## 3. Tech Stack

### Backend (`apps/api/`)
| Komponen | Teknologi |
|---|---|
| Runtime | Node.js 20 LTS |
| Framework | NestJS (TypeScript) |
| ORM | Prisma |
| Database | PostgreSQL 16 |
| Cache | Redis 7 |
| Auth | JWT (access 15 menit) + Refresh Token (7 hari di Redis) |
| Push Notification | Firebase Admin SDK (FCM) |
| Payment | SumoPod Managed Payment (QRIS) |
| Reverse Proxy | Nginx + Let's Encrypt (Certbot) |
| Container | Docker + Docker Compose |
| CI/CD | GitHub Actions → SSH deploy ke VPS |

### Android Apps (`apps/kids-launcher/` & `apps/parent-app/`)
| Komponen | Teknologi |
|---|---|
| Language | Kotlin |
| UI | Jetpack Compose |
| Architecture | MVVM + Clean Architecture |
| DI | Hilt |
| Local DB | Room |
| Preferences | DataStore |
| Networking | Retrofit + Gson |
| Image loading | Coil |
| Firebase | FCM (Firebase Messaging) |
| Chart (parent only) | Vico |

---

## 4. Model Bisnis & Subscription Tier

Harga tabel adalah nilai awal. Harga aktif berasal dari `subscription_prices` di PostgreSQL. [Panduan mengubah harga](docs/harga-paket.md).

| Tier | Harga | Device | Whitelist | Fitur |
|---|---|---|---|---|
| FREE | Rp 0 | 1 device | Max 5 app | Screen time basic, no remote control |
| PREMIUM | Rp 29.000/bulan | 2 device | Unlimited | Remote control, laporan 30 hari, bedtime |
| FAMILY | Rp 49.000/bulan | 5 device | Unlimited | Semua + misi harian, reward, laporan 90 hari |

**Enforcement:** `SubscriptionGuard` di NestJS mengecek tier sebelum eksekusi endpoint premium.

---

## 5. Database Models (Prisma)

Model utama di `apps/api/prisma/schema.prisma`:

- **User** — akun orang tua (email, passwordHash, subscriptionTier, subscriptionExpiresAt)
- **ChildDevice** — device anak yang dipasangkan (parentUserId, fcmToken, pinHash, isActive, lastSeenAt)
- **WhitelistedApp** — app yang boleh diakses anak (childDeviceId, packageName, dailyLimitMinutes, isEnabled, category; `AUTO` = ditebak Kids Launcher)
- **ScreenTimeRule** — aturan jadwal per hari (childDeviceId, dayOfWeek, allowedFrom, allowedUntil, totalDailyLimitMinutes)
- **UsageEvent** — catatan penggunaan app (childDeviceId, packageName, durationSeconds, eventType)
- **RemoteCommand** — perintah jarak jauh (childDeviceId, commandType, payload, status: PENDING→DELIVERED→EXECUTED)
- **Subscription** — data pembayaran SumoPod (userId, plan, orderId, paymentId, currentPeriodEnd, status)
- **PairingCode** — kode pairing sementara (userId, code, expiresAt, isUsed)
- **RemovedDevice** — ID device yang terhapus bersama akun orang tuanya; membuat Kids Launcher melepas perlindungan (`DEVICE_REMOVED`)
- **AppIcon** — ikon aplikasi dari HP anak (childDeviceId, packageName, data WebP base64)

**Enum penting:**
- `SubscriptionTier`: `FREE`, `PREMIUM`, `FAMILY`
- `CommandType`: `LOCK_NOW`, `UNLOCK`, `SEND_MESSAGE`, `EXTEND_TIME`, `BLOCK_APP`
- `CommandStatus`: `PENDING`, `DELIVERED`, `EXECUTED`
- `UsageEventType`: `APP_OPEN`, `APP_CLOSE`, `DEVICE_LOCK`, `DEVICE_UNLOCK`

---

## 6. API Endpoints

Endpoint orang tua memakai `Authorization: Bearer {JWT}` (user token). Kecuali `/auth/*`, `/devices/pair`, dan `/subscription/webhook` yang tanpa auth. Endpoint yang dipanggil Kids Launcher (selain pair) memakai **device token** (lihat 7.F).

```
AUTH
  POST   /auth/register           → daftar akun orang tua
  POST   /auth/login              → login, return JWT + refresh token
  POST   /auth/refresh            → rotate refresh token
  POST   /auth/logout             → invalidasi refresh token

USERS
  GET    /users/me                → profil user saat ini
  PATCH  /users/me                → update nama / password

DEVICES
  POST   /devices/generate-pairing-code   → buat pairing code (expire 10 menit)
  POST   /devices/pair                    → Kids Launcher pair dengan kode (no auth) → deviceId + deviceToken
  PATCH  /devices/me/fcm-token            → Kids Launcher update FCM token (deviceToken)
  GET    /devices                         → list device anak
  PATCH  /devices/:id                     → update nama device
  DELETE /devices/:id                     → hapus device

WHITELIST
  GET    /devices/:id/apps                → get whitelist (orang tua)
  POST   /devices/:id/apps                → tambah app (FREE maks 5 app)
  PATCH  /devices/:id/apps/:appId         → toggle isEnabled / ubah dailyLimitMinutes (null = hapus batas)
  DELETE /devices/:id/apps/:appId         → hapus dari whitelist
  GET    /device/apps                     → Kids Launcher ambil whitelist (device token)
  PUT    /device/installed-apps           → daftar app di HP anak; balasan `missingIcons` = ikon yang belum ada
  PUT    /device/installed-apps/icons     → unggah ikon WebP base64 (maks 25 per request, 16.000 karakter per ikon)

SCREEN TIME
  GET    /devices/:id/screen-time         → get semua aturan (orang tua)
  PUT    /devices/:id/screen-time/:day    → upsert aturan hari tertentu (0=Min, 6=Sab); allowedFrom < allowedUntil
  DELETE /devices/:id/screen-time/:day    → hapus aturan hari tertentu
  GET    /device/screen-time              → Kids Launcher ambil aturan (device token)

USAGE STATS
  POST   /usage                           → Kids Launcher sync batch (device token, maks 500 event)
  GET    /usage/:deviceId                 → laporan per hari & per app (orang tua; ?from=&to= YYYY-MM-DD WIB)
                                            Riwayat dibatasi tier: FREE 1 hari, PREMIUM 30, FAMILY 90 (di luar batas → 403)

REMOTE COMMANDS & NOTIFIKASI
  POST   /devices/:id/commands            → kirim remote command (orang tua; hanya PREMIUM/FAMILY → FREE 403)
  GET    /devices/:id/commands            → riwayat command (orang tua)
  GET    /device/commands/pending         → Kids Launcher poll command PENDING/DELIVERED (device token, fallback FCM)
  PATCH  /device/commands/:commandId/ack  → Kids Launcher ack command → EXECUTED (device token)
  PATCH  /users/me/fcm-token              → Parent App daftarkan FCM token (orang tua)
  POST   /device/blocked-attempt          → Kids Launcher lapor anak coba buka app terblokir (device token; notif ke ortu, throttle 10 menit)
  POST   /device/request-time             → tombol "Minta Izin" (device token, tanpa body; notif ke ortu, throttle 10 menit)

  Payload command:
    SEND_MESSAGE {message: string ≤200}   EXTEND_TIME {minutes: int 1-240}
    BLOCK_APP {packageName}               LOCK_NOW / UNLOCK (tanpa payload)
  Status: PENDING → DELIVERED (FCM menerima pesan) → EXECUTED (di-ack device)
  Notif "waktu layar habis" dikirim otomatis dari POST /usage saat total hari ini ≥ limit (sekali per hari).

AKUN
  POST   /users/me/delete                 → body {password} → hapus akun permanen (403 bila password salah)
  GET    /hapus-akun                      → halaman web hapus akun (publik, syarat Google Play)

SUBSCRIPTION
  GET    /subscription                    → {tier, expiresAt, subscription, prices} (tier sudah memperhitungkan masa aktif)
  GET    /subscription/prices             → harga 30 hari dalam rupiah (publik)
  POST   /subscription/create             → body {plan: "PREMIUM"|"FAMILY", expectedPrice?: number} → {orderId, plan, amount, redirectUrl}
                                            Buka redirectUrl di WebView. Harga DB untuk 30 hari. Jika expectedPrice berbeda, API menolak dengan 409.
  POST   /subscription/webhook            → webhook SumoPod (no auth, diverifikasi header svix-* dengan HMAC-SHA256 atas body mentah)
                                            Selalu 200 untuk order tak dikenal / status yang diabaikan; 401 bila signature salah.
```

---

## 7. Alur Kritis Sistem

### A. Pairing Flow
```
Parent App → POST /devices/generate-pairing-code → dapat kode 6 char
Kids Launcher → input kode → POST /devices/pair → dapat deviceId + authToken
Kids Launcher → simpan deviceId + authToken ke DataStore
```

### B. Screen Time Enforcement
```
UsageTrackingService (foreground) → deteksi app aktif tiap 3 detik
→ simpan UsageEventEntity ke Room
ScreenTimeLockService → hitung total usage hari ini dari Room
→ jika total >= limit → tampilkan ScreenTimeOverScreen; UsageTrackingService menarik pulang app lain
→ kirim notifikasi ke parent via backend
SyncService (WorkManager, tiap 5 menit) → upload batch events ke POST /usage
```

### C. Remote Command Flow
```
Parent App → POST /devices/:id/commands {commandType: "LOCK_NOW"}
Backend → simpan RemoteCommand (PENDING) → FCM push ke HP anak
KidsFcmService → terima payload → eksekusi command (tampilkan BedtimeScreen)
Kids Launcher → PATCH /device/commands/:id/ack → status jadi EXECUTED
Parent App → polling atau FCM notif → tampilkan "HP Terkunci ✅"
```

### D. FCM Payload Format
```json
{
  "data": {
    "commandType": "LOCK_NOW | UNLOCK | SEND_MESSAGE | EXTEND_TIME | BLOCK_APP",
    "commandId": "uuid",
    "payload": "{\"message\": \"Makan dulu!\"}",
    "timestamp": "2026-11-02T08:00:00Z"
  }
}
```

### E. SumoPod Webhook Flow
```
User scan QRIS di halaman SumoPod (WebView)
SumoPod → POST /subscription/webhook
Backend → verifikasi signature → update User.subscriptionTier + subscriptionExpiresAt
Cron job tiap tengah malam → downgrade expired subscription ke FREE
```

### F. Device Token (autentikasi Kids Launcher)
```
POST /devices/pair sukses → server terbitkan deviceToken (JWT, type "device",
  secret JWT_DEVICE_SECRET, umur 3650 hari karena device tidak punya alur login ulang)
Kids Launcher simpan deviceToken di DataStore → kirim sebagai Bearer di endpoint device
Guard: DeviceAuthGuard (strategi 'device-jwt') → request.user = { deviceId, parentUserId }
Setiap request dicek ke DB: device isActive=false (dihapus ortu) → 401 langsung
```
Endpoint yang dipakai Kids Launcher di sub-task berikutnya (usage sync, ack command, get whitelist/aturan) harus memakai `DeviceAuthGuard`, bukan `JwtAuthGuard`.

---

## 8. Konvensi Kode

### NestJS / TypeScript
- Semua endpoint dibungkus `ResponseInterceptor` → format: `{ success, data, message }`
- Error response dari `HttpExceptionFilter` → format: `{ success: false, error, message }`
- DTO wajib pakai `class-validator` decorator
- Setiap controller wajib punya `@ApiTags()` untuk Swagger
- Guard urutan: `JwtGuard` → `SubscriptionGuard` → handler

### Android / Kotlin
- Architecture: ViewModel → UseCase → Repository → (Remote/Local) DataSource
- Semua IO operation di Coroutines dengan `Dispatchers.IO`
- State management menggunakan `StateFlow` / `UiState` sealed class
- Composable screen menerima state dan lambda callback (no direct ViewModel di composable)
- Naming: `XxxScreen.kt` untuk composable, `XxxViewModel.kt`, `XxxRepository.kt`

### Git
- Branch utama: `main` (production-ready)
- Branch development: `develop`
- Branch fitur: `feature/subtask-{N}-{nama-singkat}`
- Commit message: `feat(api): add device pairing endpoint`

---

## 9. Environment Variables

Semua variabel tersimpan di `.env` (root project). Jangan pernah commit file ini.

```bash
# Database
DATABASE_URL=postgresql://user:password@postgres:5432/kidslaunch

# Redis
REDIS_URL=redis://redis:6379

# JWT
JWT_SECRET=ganti_dengan_secret_panjang_random
JWT_REFRESH_SECRET=ganti_dengan_secret_lain
JWT_DEVICE_SECRET=ganti_dengan_secret_ketiga

# Firebase
FIREBASE_SERVICE_ACCOUNT_FILE=/path/to/firebase-admin.json
# Alternatif bila FILE kosong: FIREBASE_SERVICE_ACCOUNT_JSON

# SumoPod
SUMOPOD_API_KEY=xxx
SUMOPOD_WEBHOOK_SECRET=whsec_xxx
SUMOPOD_IS_PRODUCTION=false
SUMOPOD_PAYMENT_METHOD=QRIS

# App
API_BASE_URL=https://api.kidslaunch.id
PORT=3000
```

---

## 10. Status Implementasi Sub-Task

Update status di sini setiap kali sub-task selesai. Selalu update juga status di `kids-launcher-saas-plan.md`.

| # | Sub-Task | Status |
|---|---|---|
| 1 | Setup Monorepo & Infrastruktur Dasar | ✅ done |
| 2 | Backend API: Setup Project & Prisma Schema | ✅ done |
| 3 | Backend API: Auth Module | ✅ done |
| 4 | Backend API: Device Pairing & Management | ✅ done (teruji ke DB) |
| 5 | Backend API: Whitelist, Screen Time & Usage Stats | ✅ done (teruji ke DB) |
| 6 | Backend API: Remote Commands & Notifications | ✅ done (teruji ke DB; FCM sungguhan belum) |
| 7 | Backend API: Subscription & Midtrans | ✅ done (teruji ke DB; create dengan kunci Midtrans asli belum) |
| 8 | Kids Launcher: Setup Project & Fondasi | ✅ done (assembleDebug lolos; belum dijalankan di device; FCM belum aktif) |
| 9 | Kids Launcher: UI Screens | ✅ done (assembleDebug + 26 unit test lolos; belum dijalankan di device, tampilan belum diuji visual) |
| 10 | Kids Launcher: Background Services | ✅ done (assembleDebug + 50 unit test lolos; service/FCM/WorkManager belum dijalankan di device) |
| 11 | Parent App: Setup Project & Navigasi | ✅ done (assembleDebug + 6 unit test lolos; belum dijalankan di device, FCM belum aktif) |
| 12 | Parent App: Auth Screens | ✅ done (assembleDebug + 11 unit test lolos; belum dijalankan di device, belum diuji ke API sungguhan) |
| 13 | Parent App: Dashboard & Device Management | ✅ done (assembleDebug + 19 unit test lolos; belum dijalankan di device, belum diuji ke API sungguhan) |
| 14 | Parent App: Whitelist & Screen Time Management | ✅ done (assembleDebug + 27 unit test lolos; belum dijalankan di device, belum diuji ke API sungguhan) |
| 15 | Parent App: Reports & Remote Control | ✅ done (assembleDebug + 35 unit test lolos; grafik Vico & UI belum pernah dirender, belum diuji ke API sungguhan) |
| 16 | Parent App: Subscription & Settings | ✅ done (assembleDebug + 41 unit test Android & 60 test jest lolos; WebView Midtrans & UI belum pernah dijalankan, pembayaran sungguhan belum diuji) |
| 17 | Kids Launcher: Lepas Ketergantungan Screen Pinning | 🟡 kode selesai (50 unit test lolos); uji HP: app whitelist tanpa PIN HP ✅, tarik-pulang 0,7–1,1 dtk ✅, Home/Back/Recents ✅, dialog PIN tampil ✅; belum: PIN benar → Pengaturan, reboot, service dimatikan sistem |
| 18 | Kids Launcher: Polish UI | 🟡 tema petualangan malam aktif (2026-11-11); assembleDebug + 58 test lolos; terpasang di Vivo V2248; Home dan kategori ditinjau via screenshot; penilaian pemilik dan uji layar lain masih diperlukan |
| 19 | Parent App: Polish UI | 🟡 revisi oranye sesuai referensi pemilik (2026-11-11): ilustrasi keluarga, dock hitam, kalender mingguan dan kartu baru; build final + 41 tes lolos, APK final terpasang (checksum cocok); render ditinjau lewat fixture debug; end-to-end dan persetujuan pemilik masih terbuka |
| 20 | Kids Launcher: Layar Utama Berkategori (otomatis lokal) | ✅ done (assembleDebug + 58 unit test lolos; diuji visual di HP nyata dengan 3 app; kategori masih tebakan otomatis) |
| 21 | Kategori App Pilihan Orang Tua | ✅ dikerjakan di Sub-Task 32 |
| 22 | Uji Integrasi Dua HP (Vivo Parent + Xiaomi Kids) | 🟡 Parent Vivo login, Xiaomi terpasang dan sudah pairing sebagai Bilal; sinkron inventory nyata teruji pada Sub-Task 23; pengujian enforcement/usage/command menyeluruh masih terbuka |
| 23 | Daftar Aplikasi Dinamis dari HP Anak | ✅ implementasi + build + unit test + 26 cek API lolos; Xiaomi mengirim 121 app dan Parent Vivo menampilkan daftar nyata; uji broadcast install/uninstall fisik dan retry offline belum dilakukan |
| 24 | Sinkronisasi Whitelist/Aturan Launcher Saat Aktif | ✅ build + 61 tes lolos; APK terpasang/checksum cocok; polling 30 detik, cache offline, warning dan pemulihan diuji di Xiaomi; jumlah aplikasi Home sesuai pilihan aktif terakhir |
| 25 | Identitas Visual Bersama Anak dan Orang Tua | ✅ palet/font/logo/komponen bersama; ilustrasi editorial, pairing dan ikon konsisten; build + 61/41 tes lolos; dipasang di Xiaomi/Vivo; bukti dan batasan di docs/design/shared-brand.md |
| 26 | Perbaikan Payload Null Kontrol Jarak Jauh | ✅ adapter payload null-safe kedua DTO; build + 63/43 tes lolos; APK terpasang/checksum cocok; LOCK_NOW dan UNLOCK EXECUTED pada Xiaomi lewat polling, Parent membaca riwayat tanpa error |
| 27 | Permintaan Home Default Saat Setup | ✅ setup Home default + RoleManager/fallback; build + 67 tes lolos; APK terpasang/checksum cocok; layar setup nyata terverifikasi, konfirmasi pilihan sistem oleh pemilik belum diuji |
| 28 | Pemilih Launcher Setelah PIN Orang Tua | ✅ PIN benar membuka ACTION_HOME_SETTINGS dengan fallback Settings; build + 67 tes lolos; terpasang Xiaomi/checksum cocok; PIN fisik belum dimasukkan agent |
| 29 | Audit Enforcement dan Kesiapan Rilis | 🟡 Accessibility opt-in + disclosure/mode dasar, detektor Activity dan antrean laporan diperbaiki; debug/release + 76 tes + lintDebug lolos (65 warning); APK Xiaomi terpasang/checksum cocok; Settings/WhatsApp biasa ditarik Home, whitelist/offline lolos; force-stop mematikan izin (sudah diaktifkan ulang pemilik); pemilik menilai cukup bagus sementara; notifikasi fisik/reboot/OEM lain belum, lihat docs/enforcement-release-audit.md |
| 30 | Parent App: Laporan, Sinkronisasi, UI dan Keamanan | 🟡 kode selesai; 44 unit test + build debug/release + lintDebug lolos (15 warning, 0 error); APK debug terpasang ulang di Vivo USB/checksum cocok; token lama terenkripsi tanpa logout; fixture Beranda/Laporan ditinjau di Vivo termasuk font scale 1,5×; multi-perangkat nyata dan pembayaran nyata belum diuji, lihat plan Sub-Task 30 |
| 31 | Perbaikan Temuan Review: Perlindungan, Rate Limit, Batas per App, Enkripsi, CI, SDK 36 | 🟡 kode selesai; 78 Jest + 81/44 tes Android, build debug/release, lint 0 error; diuji di Vivo Android 15; alur hubungkan ulang lewat PIN, Accessibility tanpa QUERY_ALL_PACKAGES, dan Xiaomi belum diuji; lihat plan Sub-Task 31 |
| 32 | SumoPod QRIS, Hapus Akun, Minta Izin, Kategori Pilihan Orang Tua | 🟡 kode selesai; 73 Jest + 34 cek API ke DB dev + 82/46 tes Android, build debug/release, lint 0 error; migrasi Room v2 terkonfirmasi di Vivo; pembayaran sandbox + webhook asli lolos (simulasi), termasuk dari Parent App di Vivo; mode Live belum; lihat plan Sub-Task 32 |
| 33 | Perbaikan Tampilan Kedua App + Ikon Aplikasi Asli | 🟡 kode selesai; 76 Jest + 82/46 tes Android, build debug/release, lint 0 error; beranda Kids: header diam, hanya kartu yang digulir, ukuran diperkecil; pratinjau data contoh dilihat di Vivo (layar Jadwal belum); ikon asli terkirim dari Vivo ke server dev, tampilannya di Parent App dengan akun nyata belum dilihat; lihat plan Sub-Task 33 |
| 34 | Polish Dua Beranda dan Ikon Kategori | 🟡 82/46 tes dan kedua build debug lulus; APK identik dengan hasil build terpasang di Vivo via ADB. Fixture beranda, ikon, navigasi, dan kode kedaluwarsa diuji di 390/320 dp hingga font 150%. Pairing nyata dua HP dan tablet masih terbuka. [Bukti](docs/design/ui-review-kids-parent.md#verifikasi-di-vivo-melalui-adb) |
| 35 | Mode Terang dan Gelap Kids Launcher | 🟡 Build debug dan 82 unit test lulus; APK Vivo cocok dengan build. Ganti tema, buka ulang, tombol Orang tua di kedua mode, dan dialog PIN pratinjau sudah diuji lewat ADB. [Acuan dan bukti](docs/design/ui-review-kids-parent.md#mode-terang-dan-gelap-kids-launcher) |
| 36 | Landing page Kids Launcher | ✅ [Halaman statis](apps/landing/index.html) mencakup masalah orang tua, pratinjau Android asli dengan data fiktif, dan studi kasus ilustratif. Chrome diuji pada lebar 320–1440 piksel. Tautan Google Play menunggu URL resmi. |
| 37 | Landing: Harga, Kontak, FAQ Izin, Font, SEO | 🟡 harga/kontak/FAQ izin/Android 8.0+, font WOFF2 44 KB, OG/JSON-LD/robots/sitemap; dicek di Chrome 1280 dan 375 px. Domain dan email kontak masih asumsi, tombol Google Play menunggu URL |
| 38 | Parent App: Permukaan Timbul dan Tipografi Tebal | 🟡 tema krem/navy, `RaisedSurface`/`ParentButton`/`HeroCard` di semua layar, judul Nunito Black; build + 46 tes lulus, 12 layar fixture dan 320 dp/font 130% ditinjau di Vivo; dialog masih gaya Material; persetujuan pemilik terbuka. [Catatan](docs/design/parent-app-polish.md) |
| 39 | Ganti Nama Menjadi Kana Launcher | 🟡 HP anak "Kana Launcher", HP orang tua "Kana Parent"; teks pengguna Kids/Parent/API/landing diganti, label APK terverifikasi, 76 Jest lulus, screenshot landing diambil ulang; package id, nama kelas, dan domain belum diganti (menunggu keputusan pemilik) |
| 40 | Revisi tampilan Kana Parent | 🟡 Delapan layar mengikuti [referensi baru](docs/design/references/ui-reference-new.png). Build debug berhasil. APK terpasang dan delapan layar pratinjau ditinjau di Vivo V2248. |
| 41 | Kana Parent lebih ringkas | ✅ Menu bawah navy mengambang, build debug dan 46 tes lulus, empat tab ditinjau di Vivo. |
| 42 | Waktu layar, ikon dan pusat notifikasi | 🟡 208 tes lulus, lint Parent 0 error, 8 peringatan. Parent di emulator API 37 dan Launcher di Vivo berhasil menerapkan dan menghapus batas Kalkulator. Laporan tertunda ditangani di Sub-Task 43. Uji dua HP fisik, FCM dan pembayaran live masih terbuka. |
| 43 | Pemulihan laporan setelah offline | ✅ 85 tes Launcher dan 47 Parent lulus. Vivo mengirim otomatis 1.084 event tertunda tanpa duplikasi teramati. Parent emulator dan Vivo menunjukkan sisa 40 menit. Batas uji di plan. |
| 44 | Uji kontrol Premium lokal | ✅ Empat perintah EXECUTED, jadwal, permintaan waktu dan notifikasi dalam aplikasi diuji pada emulator dan Vivo. Paket Gratis dipulihkan. Catatan label paket di plan. |
| 45 | Status paket Akun dan nama aplikasi di notifikasi | ✅ API dan Parent diperbarui. 84 Jest dan 47 tes Parent lulus. Kedaluwarsa otomatis dan nama Kalkulator pada riwayat lama teruji di emulator. |
| 46 | Harga paket di PostgreSQL | ✅ Harga di API, Parent dan landing mengikuti DB. Pesanan menyimpan nominal awal. Migrasi dev, 86 Jest, 48 tes Parent, emulator dan Chrome lulus. [Panduan SQL](docs/harga-paket.md) |
| 47 | Firebase Cloud Messaging lokal | 🟡 Token kedua app, push Parent di emulator dan pesan data di Vivo terverifikasi. 86 Jest dan 85/48 tes Android lulus. Perintah Premium lewat FCM belum diuji sampai ack. [Panduan](docs/firebase-setup.md) |
| 48 | Landing: screen time dan fitur unggulan | ✅ Bagian screen time bersumber WHO/IDAI/AAP/BPS, batas per aplikasi, kontrol jarak jauh, dua screenshot Parent baru. Klaim blokir aplikasi dihapus karena tombolnya belum ada. Chrome dicek pada 320–1280 px. [Rujukan](apps/landing/README.md#rujukan-isi) |

---

## 11. Aturan Penting Selama Implementasi

1. **Baca plan sebelum mulai.** Setiap sub-task punya Intent, Expected Outcomes, dan Todo List yang detail di `kids-launcher-saas-plan.md`. Jangan mulai koding sebelum memahami scope-nya.

2. **Satu sub-task per sesi.** Selesaikan satu sub-task penuh, update statusnya, baru lanjut ke berikutnya.

3. **Update status setelah selesai.** Tandai `[x]` di plan file dan tabel di atas setelah sub-task benar-benar selesai.

4. **Jangan skip dependency.** Lihat diagram dependency di bagian bawah plan file. Sub-task backend (2–7) harus selesai sebelum Android apps bisa dikoneksi ke API.

5. **Enforce tier di backend, bukan di Android.** Validasi subscription tier selalu di sisi API. Android hanya tampilkan UI sesuai response dari server.

6. **Kids Launcher tidak boleh bisa di-bypass.** Pastikan back button override dan status bar hiding selalu aktif di `HomeActivity`, dan `UsageTrackingService` menarik pulang app non-whitelist/terkunci. `startLockTask()` tidak dipakai lagi (Sub-Task 17); kiosk keras hanya lewat Device Owner (utang teknis).

7. **Secrets tidak pernah di-hardcode.** Semua key/token dari environment variables atau Android `local.properties`.

8. **Test pairing flow di emulator berbeda.** Kids Launcher dan Parent App harus ditest di dua emulator/device terpisah.

---

## 12. Referensi File Kunci

| File | Keterangan |
|---|---|
| `kids-launcher-saas-plan.md` | Plan implementasi lengkap dengan semua todo list |
| `AGENT.md` | File ini — arahan kerja dan konteks keseluruhan |
| `apps/api/prisma/schema.prisma` | Source of truth struktur database |
| `apps/api/src/app.module.ts` | Root module NestJS — daftar semua modul |
| `apps/kids-launcher/.../HomeActivity.kt` | Entry point Kids Launcher |
| `apps/kids-launcher/.../KidsFcmService.kt` | Handler FCM command dari orang tua |
| `apps/parent-app/.../NavGraph.kt` | Routing semua layar Parent App |
| `docker-compose.yml` | Definisi semua service untuk deployment |
| `.github/workflows/deploy.yml` | Pipeline CI/CD ke VPS |

---

## 13. Aturan Kerja dengan Pemilik Project (WAJIB)

1. **Dilarang menjalankan container, database, atau proses di mesin pemilik tanpa bertanya dulu.** Pelanggaran pernah terjadi (Docker dijalankan tanpa izin) dan pemilik marah. Pengecualian yang SUDAH diizinkan: dua container dev di bagian 14. Selain itu, tanya dulu.
2. **Jangan sentuh container milik pemilik** yang sudah ada di Docker (`keluarga_*`, `resto_*`, `otel-collector`, `jaeger`, `portainer`, `stirling-pdf`).
3. **Jawaban singkat dan jujur.** Sebut dengan jelas apa yang sudah diuji dan apa yang belum. Jangan defensif, jangan mengklaim "selesai" untuk hal yang cuma lolos `tsc`.
4. **Satu sub-task per giliran.** Setelah selesai, update status di tabel bagian 10 DAN di `kids-launcher-saas-plan.md`. Jangan edit sub-task yang sudah done; fitur tambahan dibuat sebagai sub-task baru.
5. **Todo list (`update_todo_list`) tidak boleh menghapus item `[x]`.** Selalu sertakan semua item lama.
6. **Pengguna berbahasa Indonesia, gaya santai.** Balas dalam Bahasa Indonesia.
7. `.gitignore` tidak bisa ditulis lewat tool (diblokir pola ignore). Sejak 2026-12-21 folder ini repo git lokal (branch `main`, tanpa remote) dan `.gitignore` sudah ada.
8. Edit dokumen panjang: `apply_diff` multi-baris sering gagal mencocokkan. Pakai `search_and_replace` untuk potongan satu baris, dan selalu cek nomor baris dengan `grep` dulu.

---

## 14. Lingkungan Dev Backend (sudah disetujui pemilik)

Dua container dev **dibiarkan menyala selama development**. Pemilik akan menyuruh mematikannya saat tidak perlu lagi. Jangan dihapus tanpa perintah.

| Container | Image | Alamat | Catatan |
|---|---|---|---|
| `kl_dev_pg` | `postgres:16-alpine` | `127.0.0.1:5544` | user `kl`, password `kltest`, db `kltest`, volume `kl_dev_pgdata` |
| `kl_dev_redis` | `redis:7-alpine` | `127.0.0.1:6390` | tanpa password |

- Bind ke localhost saja, tanpa auto-restart (tidak menyala sendiri setelah reboot; cek dengan `docker ps | grep kl_`).
- Menjalankan API untuk uji (port **3999**, bukan 3000):
  ```bash
  cd apps/api && export DATABASE_URL="postgresql://kl:kltest@127.0.0.1:5544/kltest"
  npx prisma migrate deploy && npx nest build
  REDIS_URL=redis://127.0.0.1:6390 JWT_SECRET=a JWT_REFRESH_SECRET=b JWT_DEVICE_SECRET=c \
    JWT_ACCESS_EXPIRES_IN=15m JWT_REFRESH_EXPIRES_IN=7d SUMOPOD_API_KEY=fake SUMOPOD_WEBHOOK_SECRET=whsec_dGVzdA== \
    PORT=3999 NODE_ENV=development node dist/main
  ```
- Mematikan API: `kill $(pgrep -f "^node dist/main")`. **Jangan** pakai `pkill -f "node dist/main"` (membunuh shell sendiri).
- Setelah uji: `rm -rf apps/api/dist apps/api/tsconfig.tsbuildinfo`. Skrip uji ditulis di `/tmp`, bukan di repo.
- Validasi tanpa DB: `npx tsc --noEmit -p tsconfig.json`, `npx jest`, `npx nest build`.
- DB dev berisi data uji (user `*@test.id`, dll). Aman dihapus/di-reset kapan saja.

---

## 15. Temuan Teknis yang Perlu Diingat

- **Zona waktu:** "hari" = WIB (UTC+7) lewat `src/common/utils/local-time.ts`. SQL mentah usage memakai `AT TIME ZONE 'Asia/Jakarta'`. Hanya event `APP_CLOSE` dihitung ke durasi. Timestamp event masa depan dipotong ke "sekarang".
- **Dua jenis token:** user (`JWT_SECRET`, `JwtAuthGuard`) untuk orang tua; device (`JWT_DEVICE_SECRET`, `DeviceAuthGuard`, 3650 hari) untuk Kids Launcher. Endpoint Kids Launcher ada di path **`/device/...` (tunggal)**, endpoint orang tua di `/devices/:id/...` (jamak).
- **Tier efektif:** selalu pakai `effectiveTier()` (`src/subscriptions/subscription-logic.ts`) saat membaca tier dari DB, supaya paket yang lewat masa aktif langsung dianggap FREE tanpa menunggu cron. `JwtStrategy` sudah melakukannya, jadi `request.user.subscriptionTier` aman dipakai.
- **Response API** dibungkus `{success, data, message}`. Contoh: `ack` command mengembalikan `data: null` (memang begitu).
- **Pairing:** kode 6 karakter, TTL 10 menit, klaim atomik (`updateMany where isUsed=false`) di dalam transaksi bersama pengecekan limit device.
- **SumoPod (Sub-Task 32, menggantikan Midtrans):** tanpa SDK, satu endpoint REST; tidak ada endpoint cek status, jadi aktivasi hanya lewat webhook. Idempotent (order hanya bisa aktif sekali; `currentPeriodEnd` kosong = belum pernah aktif, jadi pembayaran yang datang setelah event expired tetap dihitung), mengecek `amount` = nominal tersimpan di pesanan, user dikunci `FOR UPDATE`. Perpanjang paket sama = tambah 30 hari dari expiry lama; ganti paket = mulai dari sekarang.
- **FCM:** `FcmService` init malas dan tidak melempar bila file maupun JSON kredensial tidak dikonfigurasi (command tetap `PENDING`, bisa diambil lewat polling `GET /device/commands/pending`).
- **Bug yang pernah ketemu:** rotasi refresh token butuh `jwtid: randomUUID()`; `tsconfig.json` butuh `include/exclude` supaya `dist/main` terbentuk; `redis.module.ts` pakai `getOrThrow`.
- **Gradle Android (incremental):** kadang `compileDebugKotlin` melaporkan puluhan `Unresolved reference` palsu setelah file disunting. Jalankan ulang sekali sebelum mencari penyebab; error asli biasanya satu-dua baris. JDK wajib `JAVA_HOME=$HOME/Android/jdk` (sistem masih Java 11).
- **ADB isi form login:** kolom Compose bergeser saat keyboard muncul, jadi `input tap` ke kolom kedua bisa mengenai keyboard. Isi kolom pertama, pindah dengan `input keyevent 66` (aksi Next), lalu tutup keyboard dengan `keyevent 4` sebelum menekan tombol. Kosongkan kolom dengan `input keycombination 113 29` lalu `keyevent 67`.
- **Screenshot Vivo:** pegangan sidebar Vivo ikut tertangkap di tepi kanan (y kira-kira 150–650 px). Harness `ParentUiReviewActivity` tidak menyembunyikan status bar; `KidsUiReviewActivity` menyembunyikannya.

### Belum teruji / utang teknis
- Pembayaran SumoPod mode Live dan QRIS Instant (sandbox QRIS + webhook asli sudah lolos, Sub-Task 32).
- Verifikasi status `DELIVERED` dan `EXECUTED` pada perintah Premium melalui FCM. Push dasar teruji di Sub-Task 47.
- ESLint: `apps/api/.eslintrc.js` (Sub-Task 31). `npm run lint` hanya memeriksa; `npm run lint:fix` memperbaiki.
- `SubscriptionGuard` / `@RequireTier()` sudah ada tapi belum dipakai endpoint mana pun.
- Kids Launcher sudah berjalan di Vivo dan Xiaomi (lihat status Sub-Task 17, 29, 31). Konfigurasi Firebase lokal terpasang di Sub-Task 47. Jangan commit file konfigurasi.
- Keputusan Sub-Task 9: PIN di-hash PBKDF2-HMAC-SHA256 (100k iterasi, salt acak) dan disimpan hanya lokal di DataStore, tidak dikirim ke server (kolom `ChildDevice.pinHash` di backend tidak dipakai). `deviceToken` belum dienkripsi di DataStore (utang teknis, bisa diganti Keystore/EncryptedPrefs nanti).

### Langkah berikutnya
**Semua 16 sub-task selesai (kode + build + unit test).** Langkah berikutnya = **uji di perangkat nyata** (tanya pemilik dulu; lihat bagian 16): `adb install` ke HP anak & HP orang tua, nyalakan API/DB (`kl_dev_pg`, `kl_dev_redis`, port 3999) hanya dengan izin, `adb reverse tcp:3999 tcp:3999`. Setelah itu perbaiki bug yang muncul sebagai sub-task baru.

### Belum teruji / utang teknis (Parent App, Sub-Task 11-16)
- UI kedua app dan grafik Vico sudah dilihat di Vivo lewat pratinjau data contoh (Sub-Task 33); langganan dan pembayaran sandbox sudah diuji dari Parent App ke API dev. Alur dua HP nyata (pairing, command, laporan) belum diuji end-to-end.
- FCM butuh `google-services.json` tiap app + service account di backend. `GET/PATCH /users/me` baru diuji dengan mock Prisma. Pembayaran: lihat Sub-Task 32.
- Belum Device Owner (kiosk keras). Enkripsi token dan batas per app selesai di Sub-Task 30/31.
- Kartu dashboard menampilkan "app paling sering hari ini" (backend tidak punya "app aktif saat ini"); sisa waktu di Parent App belum memperhitungkan EXTEND_TIME lokal; sync usage tiap 15 menit (batas WorkManager), bukan 5; package name saran app belum diverifikasi ke Play Store.

### Toolchain Android (terpasang di home, tanpa sudo)
- JDK 17 di `~/Android/jdk`, SDK di `~/Android/Sdk` (platform 35 dan 36, build-tools 35.0.0 + 34.0.0 dipasang otomatis oleh AGP), Gradle 8.11.1 lewat `./gradlew` (wajib sejak AGP 8.10.1; `~/Android/gradle-8.10.2` tidak bisa dipakai lagi). JDK bawaan sistem (11) tidak dipakai.
- Build (jaringan lambat; build pertama ±20 menit, jalankan di background):
  ```bash
  cd apps/kids-launcher && export JAVA_HOME=$HOME/Android/jdk ANDROID_HOME=$HOME/Android/Sdk
  ./gradlew assembleDebug --console=plain
  ```
- `apps/kids-launcher/local.properties` berisi `sdk.dir` (jangan di-commit); bisa ditambah `api.baseUrl=http://...` (default emulator `http://10.0.2.2:3000/`).
- Modul `:android-shared` ada di `packages/shared/android-shared` (enum SubscriptionTier, CommandType, CommandStatus, UsageEventType), di-include dari `settings.gradle.kts` lewat `projectDir`. Parent App memakai cara yang sama.
- Hapus artefak build bila perlu: `apps/kids-launcher/{build,app/build,.gradle,.kotlin}`.

---

## 16. Strategi Uji Coba Aplikasi Android

Status mesin (dicek 2026-11-03): emulator **belum** terpasang (`~/Android/Sdk/emulator` dan `system-images` tidak ada). CPU mendukung virtualisasi dan `/dev/kvm` ada, tapi user `husen` **belum di grup `kvm`** → emulator lambat tanpa akselerasi. Perbaikan (butuh sudo dari pemilik): `sudo usermod -aG kvm husen`, lalu logout/login. Belum ada HP yang terdeteksi lewat USB. `adb` sudah ada. RAM kosong hanya ±6 GB.

### Pembagian perangkat
| Komponen | Perangkat | Alasan |
|---|---|---|
| Kids Launcher | **HP/tablet fisik** (USB debugging) | Default home, `PACKAGE_USAGE_STATS`, FCM, dan daftar app asli paling akurat di device nyata |
| Parent App | Emulator, atau HP pemilik | Layar biasa; sesuai aturan 11.8 keduanya harus di dua perangkat terpisah |
| Backend | Mesin ini (container dev bagian 14, API port 3999) | Sudah disetujui |

### Koneksi ke API di mesin ini
- Emulator: `http://10.0.2.2:3999/` (set `api.baseUrl` di `apps/kids-launcher/local.properties`).
- HP fisik via USB: `adb reverse tcp:3999 tcp:3999`, lalu `api.baseUrl=http://localhost:3999/`. Alternatif: satu WiFi dengan mesin ini.
- Cleartext HTTP hanya diizinkan di build debug (`src/debug/AndroidManifest.xml`).

### Kondisi Vivo V2248 (`10DD650E990001K`) per 2026-12-22
- Kedua APK debug terbaru (Kana Launcher dan Kana Parent) terpasang. Parent App login dengan `ortu1@test.id` (FREE, satu HP anak "Bilal"). Password akun ini direset atas izin pemilik; tanyakan ke pemilik, jangan dicatat di dokumen.
- **Beranda HP dikembalikan ke launcher bawaan** (`com.android.launcher3/.Launcher`) atas permintaan pemilik, karena PIN Kids Launcher tidak diketahui. Data, pairing, dan PIN Kids tetap ada. Kembalikan dengan `adb shell cmd package set-home-activity com.kidslaunch.launcher/.ui.HomeActivity`.
- Batas layar mati diubah ke 10 menit lewat ADB tanpa catatan nilai asli; pemilik sudah diberi tahu.
- API dev menyala di port 3999 dengan `adb reverse tcp:3999 tcp:3999`; perlu dinyalakan ulang setelah reboot atau kabel dicabut.

### Urutan uji (setelah Sub-Task 9–10)
1. Tanya pemilik, lalu nyalakan `kl_dev_pg`, `kl_dev_redis`, dan API (bagian 14).
2. `./gradlew assembleDebug` → `adb install -r app/build/outputs/apk/debug/app-debug.apk`.
3. Tekan Home di HP → pilih Kids Launcher sebagai default.
4. Pairing tanpa Parent App: register + login lewat `curl`, `POST /devices/generate-pairing-code`, masukkan kode 6 karakter di Kids Launcher.
5. Cek whitelist dan screen time (isi lewat API), lalu uji lock saat batas habis.
6. Kirim remote command lewat `POST /devices/:id/commands` (akun PREMIUM/FAMILY) dan pastikan HP bereaksi. Tanpa FCM, andalkan polling `GET /device/commands/pending`.
7. Parent App sudah ada (Sub-Task 11–16, `apps/parent-app/`): uji pairing end-to-end di dua perangkat (install `app-debug.apk` Parent App di HP orang tua, set `api.baseUrl` di `apps/parent-app/local.properties`).

### Syarat yang belum ada
- **Firebase produksi** memerlukan konfigurasi deployment tersendiri. Lihat [panduan FCM](docs/firebase-setup.md).
- **SumoPod sandbox** (untuk uji bayar): `SUMOPOD_API_KEY`, `SUMOPOD_WEBHOOK_SECRET`, dan URL webhook publik dari pemilik.
- **Perangkat uji**: tanya pemilik HP/tablet mana yang boleh dipakai (HP Kids Launcher akan dikunci, jadi jangan pakai HP utama).
- **Emulator** (opsional): pasang `emulator` + `system-images;android-35;google_apis;x86_64` lewat `sdkmanager` (±1–2 GB) setelah KVM beres. Jangan dijalankan tanpa izin pemilik (aturan 13.1).

### Catatan Sub-Task 9 (UI Kids Launcher)
- **Satu Activity.** Pairing, setup PIN, home, dan layar lock adalah route di `KidsNavHost` dalam `HomeActivity` (bukan `PairingActivity` terpisah). Prioritas layar ada di `KidsRootViewModel`: belum pairing → belum ada PIN → remote lock → di luar jam (Bedtime) → jatah habis (Over) → Home.
- **Alur PIN:** setelah pairing, orang tua membuat PIN 6 digit (dua kali). PIN benar di dialog 🔒 → `stopLockTask()` + buka Pengaturan sistem. Lockout 3x salah = 1 menit, disimpan di DataStore sehingga tidak bisa di-reset dengan menutup app.
- **"Minta Izin ke Ayah/Bunda"** memakai `POST /device/request-time` (Sub-Task 32), throttle 10 menit.
- **fcmToken placeholder:** bila `google-services.json` belum ada, pairing mengirim `no-fcm-token`; token asli menyusul lewat `KidsFcmService.onNewToken`.
- **[Diganti Sub-Task 17] Screen pinning tidak dipakai lagi.** `startLockTask()`/`stopLockTask()` dihapus dari `HomeActivity` karena melepas pin di HP nyata memicu permintaan PIN/pola HP asli. Pembatasan kini: launcher sebagai home default, Back dimatikan, status bar disembunyikan, `UsageTrackingService` menarik pulang app non-whitelist. Kiosk keras butuh Device Owner (`dpm set-device-owner`), belum dikerjakan.
- **Belum teruji:** semua tampilan Compose, animasi shake, fullscreen, ikon app asli, font Nunito (variable font), dan alur pairing sungguhan. Yang teruji hanya logika murni (26 unit test) dan kompilasi.
- **Belum ada:** `deviceToken` belum dienkripsi; blokir app berdasarkan `dailyLimitMinutes` per-app belum dihitung (butuh data usage dari Sub-Task 10); tidak ada ilustrasi gambar (memakai emoji).

### Catatan Sub-Task 10 (Background Services Kids Launcher)
- **`UsageTrackingService`** (foreground `specialUse`) menggantikan `ScreenTimeLockService` dari plan. Poll app foreground tiap 3 dtk lewat `UsageStatsManager`; `UsageSessionTracker` menulis APP_OPEN/APP_CLOSE ke Room (checkpoint 60 dtk). App non-whitelist/terkunci ditarik ke launcher. Sync langsung saat jatah habis; polling command tiap 30 dtk.
- **Sync periodik 15 menit** (`SyncWorkers.kt`), bukan 5 menit (batas WorkManager). Retensi event lokal 7 hari, batch upload 500.
- **Command:** FCM dan polling lewat `CommandInterpreter` + `claimCommand()` (idempoten), lalu ack. LOCK_NOW/UNLOCK → `setRemoteLocked`, SEND_MESSAGE → pesan tertunda, EXTEND_TIME → `extraMinutes` harian, BLOCK_APP → `blockedPackages` lokal.
- **Izin:** Usage Access (layar `UsageAccessScreen`, dicek di `onResume`), `POST_NOTIFICATIONS`. `ParentSession` (5 menit) mengizinkan orang tua keluar dari launcher; di-`end()` saat `HomeActivity.onResume`.
- **Teruji:** logika murni (UsageSessionTracker, CommandInterpreter, EnforcementPolicy, ScreenTimeExtend) + kompilasi, total 50 unit test.
- **Belum teruji di device:** foreground detection, tarik-pulang (batasan background activity start Android 10+ bisa menggagalkan), FCM sungguhan (butuh `google-services.json` + service account), BootReceiver, WorkManager, UI visual.
- **Utang teknis:** belum Device Owner.

### Catatan Parent App (Sub-Task 11–16)
- **Lokasi/paket:** `apps/parent-app/`, package `com.kidslaunch.parent`. Pola sama dengan Kids Launcher (Hilt, Retrofit, DataStore, `:android-shared` lewat `projectDir`). Grafik memakai Vico `compose-m3:2.0.2`.
- **Auth:** `AuthInterceptor` + `TokenAuthenticator` (auto-refresh saat 401, diserialkan; refresh token satu kali pakai/dirotasi). Layar: Login, Register, Dashboard, Pairing (poll 3 dtk), Device Detail 4 tab (Whitelist, Screen Time, Laporan, Kontrol), Langganan (WebView Midtrans), Pengaturan.
- **Remote control:** label status jujur. "Sudah dijalankan" hanya untuk `EXECUTED` (ack HP anak); `DELIVERED` hanya berarti server mengirim FCM. Riwayat command dipoll tiap 5 dtk.
- **Backend tambahan:** `apps/api/src/users/` (`GET/PATCH /users/me`; ganti password wajib mengirim password lama), didaftarkan di `app.module.ts`.
- **Temuan backend:** tidak ada "app aktif saat ini" dan tidak ada katalog app; tidak mengirim `callbacks.finish` ke Midtrans (Parent App polling `/subscription` setelah WebView ditutup); batas device FREE ditegakkan saat anak memasukkan kode pairing, bukan saat kode dibuat.
- **Teruji:** 41 unit test Android (TokenAuthenticator via MockWebServer, validasi auth, logika device/management/report/command/subscription) + 60 test jest backend (termasuk `users.service.spec.ts` dengan mock Prisma).
- **Belum teruji:** semua UI, grafik Vico, seluruh alur ke API sungguhan, FCM, pembayaran Midtrans (lihat "Belum teruji / utang teknis (Parent App…)" di bagian 15).

### Rombak visual Kids Launcher (2026-11-11, Sub-Task 18)
- Home memakai backdrop gradien dekoratif, banner ungu dengan maskot beruang vektor, kartu kategori dua kolom pada HP/tiga pada tablet, dan indikator waktu ringkas. Semua bagian masuk satu grid yang bisa digulir.
- `ui/components/KidsDesignSystem.kt`: komponen backdrop, kartu, tombol, field, dan ilustrasi Canvas (buku, gamepad, video, headphone, palet, balok, bulan, gembok, beruang). Tidak membutuhkan gambar eksternal atau dependency baru. File ini juga melengkapi referensi komponen yang sebelumnya belum tersedia.
- Pairing, PIN, Usage Access, pesan orang tua, serta layar istirahat mengikuti gaya baru. Tombol orang tua berlabel dan target minimal 48dp; numpad 60dp agar muat di HP kecil.
- `HomePreviews.kt` menyediakan fixture Compose Preview untuk HP biasa, HP 320dp, tablet, dan whitelist kosong; preview bukan bukti render di perangkat.
- Backend, Parent App, kontrak API, PIN/auth, dan logika enforcement tidak diubah. Gradle assembleDebug berhasil setelah batasan lingkungan dibuka. APK dipasang dengan adb install -r (Success) ke Vivo V2248 pada 2026-11-11, HomeActivity dibuka dengan Status: ok; tidak ada error AndroidRuntime di cuplikan log yang diperiksa. Penilaian visual pemilik dan uji seluruh layar masih diperlukan.

### Revisi aktif Sub-Task 18: petualangan malam
- Referensi kedua pemilik menggantikan tema pastel. Home memakai slate navy, teks kuning, tombol oranye, awan/bintang/bukit, dan ilustrasi astronot 3D transparan. Kartu/field/dialog mengikuti dark color scheme.
- Aset dan prompt imagegen: `docs/design/night-theme-assets.md`. Aset final dibundel di `apps/kids-launcher/app/src/main/res/drawable-nodpi/night_astronaut.png`.
- Build + 58 unit test Gradle lolos; dipasang di Vivo V2248. Render Home dan kategori Belajar sudah dilihat melalui screenshot di `docs/design/screenshots/`. Uji visual seluruh layar lain dan penilaian pemilik masih terbuka.

### Tampilan saat ini (2026-12-21, Sub-Task 33) — mengalahkan catatan visual di atas bila berbeda
- **Selera pemilik:** kartu kategori pastel/cerah **tidak disukai** (tema pastel diganti lewat referensi pemilik di Sub-Task 18, kartu pastel ditolak di Sub-Task 33). Kartu tetap gelap senada latar dengan teks krem, tulisan ajakan, jumlah aplikasi, dan tombol panah. Jangan mengubah bentuk kartu tanpa diminta.
- **Beranda Kids (`HomeScreen.kt`):** header (logo, sapaan, waktu bermain, judul) diam; hanya grid kartu yang digulir. Bila `maxHeight / fontScale < 600dp`, header ikut tergulir. Ukuran sengaja diperkecil atas permintaan pemilik: astronot 140dp, gambar kartu 64dp.
- **Warna Kids:** ada di `KidsColors` (`KidsTheme.kt`), latar biru. Ini usulan agen, bukan permintaan pemilik; referensi pemilik di Sub-Task 18 adalah slate navy, jadi kembalikan bila diminta. Navy `BrandColors` tetap untuk Parent App dan garis tepi gambar.
- **Gambar:** `PlayIllustration` digambar di Canvas dengan garis tepi navy tebal, mengikuti gaya astronot.
- **Laporan Parent:** hari ini = batang per aplikasi (`AppUsageRow`), 7/30 hari = grafik Vico per hari. Ajakan upgrade hanya untuk FREE.
- **Bahasa layar orang tua:** hindari "whitelist", "device", "server", "sinkron", "pairing"; pakai "aplikasi yang diizinkan", "HP anak", "terhubung ke internet".
- **Ikon aplikasi:** HP anak mengunggah WebP 96px yang diminta `missingIcons`; disimpan di tabel `app_icons`, terhapus bersama perangkat atau saat aplikasi dicopot. Parent App memakai `AppIconBadge` (huruf awal bila ikon belum ada). Pasang migrasi dan API **sebelum** APK baru. Ikon yang diganti pembuat aplikasinya tidak ikut diperbarui.
- **Melihat layar tanpa login (debug):** `adb shell am start -n com.kidslaunch.launcher/.KidsUiReviewActivity --es screen home-all --ef fontScale 1.5`; Parent: `com.kidslaunch.parent/.ParentUiReviewActivity`, mis. `--es screen report-week`. Tangkapan layar di HP pemilik bisa ikut merekam notifikasi pribadi: potong bagian atas dan hapus setelah dipakai.
- **Belum diuji:** ikon asli di Parent App dengan akun yang terhubung ke HP anak, gulir di dalam satu kategori, beranda sebagai Home dengan aplikasi asli, HP selain Vivo.
