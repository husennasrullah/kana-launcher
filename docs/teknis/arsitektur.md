# Arsitektur

```
Kana Parent ──JWT orang tua──►            ┌─ PostgreSQL
                               Nginx ─► API ─ Redis
Kana Launcher ──token HP anak─►            ├─ Firebase (push)
                                           └─ SumoPod (QRIS)
```

## Dua jenis token

| | Orang tua | HP anak |
|---|---|---|
| Didapat dari | `/auth/login`, `/auth/register` | `/devices/pair` |
| Secret | `JWT_SECRET` | `JWT_DEVICE_SECRET` |
| Masa berlaku | 15 menit, diperpanjang dengan refresh token 7 hari | 3650 hari |
| Guard | `JwtAuthGuard` | `DeviceAuthGuard` |
| Path | `/devices/:id/...` | `/device/...` |

- Refresh token hanya bisa dipakai sekali. Hash-nya disimpan di Redis, satu sesi per akun.
- Status HP anak dicek ke database di setiap request.
- 401 dengan `code: DEVICE_REMOVED` berarti orang tua melepas HP itu. Hanya kode ini yang membuat launcher melepas perlindungan. Untuk 401 lain, PIN dan aturan tetap berlaku sampai HP dihubungkan ulang.
- Kedua aplikasi mengenkripsi token dengan Android Keystore.

## Menghubungkan HP anak

1. Kana Parent meminta kode 6 karakter yang berlaku 10 menit.
2. Kana Launcher mengirim kode itu dan menerima `deviceId` serta `deviceToken`.
3. Orang tua membuat PIN 6 digit di HP anak, memberi akses data penggunaan, lalu memilih Kana Launcher sebagai layar utama.

Batas jumlah HP diperiksa saat kode dipakai, bukan saat dibuat. PIN di-hash dengan PBKDF2 dan hanya disimpan di HP anak. Salah tiga kali mengunci input selama satu menit.

## Waktu layar dan pemblokiran

- `UsageTrackingService` memeriksa aplikasi yang tampil setiap 3 detik lewat Usage Access.
- `AppProtectionService` adalah layanan Aksesibilitas opsional yang bereaksi saat jendela berganti. Ini penting di HP yang menolak launcher tampil dari latar belakang, misalnya Xiaomi.
- Prioritas layar: belum terhubung → belum ada PIN → izin dan layar utama → dikunci orang tua → di luar jam → jatah habis → beranda.
- Aturan tersimpan di HP, jadi tetap berlaku saat offline.
- "Hari" mengikuti WIB. Durasi hanya dihitung dari event `APP_CLOSE`.

## Sinkronisasi

| Data | Jalur utama | Cadangan |
|---|---|---|
| Aplikasi yang diizinkan dan jadwal | Saat launcher dibuka dan tiap ±30 detik selama layanan aktif | WorkManager 15 menit |
| Riwayat pemakaian | Setelah pengambilan aturan berhasil (±30 detik) | WorkManager 15 menit |
| Perintah jarak jauh | FCM | Polling ±30 detik |
| Daftar aplikasi terpasang | Saat aplikasi dipasang, dihapus, atau launcher dibuka | WorkManager 15 menit |

API belum menerima ID event dari HP. Bila data tersimpan tetapi responsnya hilang, event yang sama bisa terkirim dua kali.

## Perintah jarak jauh

`PENDING` (tersimpan) → `DELIVERED` (diterima Firebase) → `EXECUTED` (dikonfirmasi HP anak). Hanya `EXECUTED` yang berarti sudah dijalankan.

Data FCM berisi `commandType`, `commandId`, `payload` (JSON dalam bentuk string), dan `timestamp`. FCM dan polling memakai klaim yang sama, jadi satu perintah tidak dijalankan dua kali.

## Langganan

1. Kana Parent mengirim paket dan harga yang ditampilkan ke `/subscription/create`.
2. API menyimpan pesanan `PENDING` beserta nominalnya, lalu mengembalikan URL halaman QRIS SumoPod.
3. SumoPod memanggil `/subscription/webhook`. API memeriksa signature dan nominal, lalu mengaktifkan paket 30 hari.

Satu pesanan hanya bisa aktif sekali. Perpanjangan paket yang sama menambah sisa masa aktif, sedangkan ganti paket dihitung dari sekarang. `effectiveTier()` menganggap paket kedaluwarsa sebagai Gratis tanpa menunggu cron tengah malam.

## Model data

Sumber kebenarannya `apps/api/prisma/schema.prisma`.

| Model | Isi |
|---|---|
| `User` | Akun orang tua, paket, masa aktif, token FCM |
| `ChildDevice` | HP anak, daftar aplikasi terpasang, terakhir aktif |
| `WhitelistedApp` | Aplikasi yang diizinkan, batas harian, kategori |
| `ScreenTimeRule` | Jam dan jatah per hari (0 = Minggu) |
| `UsageEvent` | Catatan pemakaian |
| `RemoteCommand` | Perintah dan statusnya |
| `ParentNotification` | Riwayat notifikasi untuk orang tua |
| `AppIcon` | Ikon aplikasi, WebP base64 |
| `Subscription`, `SubscriptionPrice` | Pesanan dan harga aktif |
| `PairingCode` | Kode penghubung |
| `RemovedDevice` | ID HP yang terhapus bersama akun orang tuanya |

`ChildDevice.pinHash` tidak dipakai. `SubscriptionGuard` dan `@RequireTier()` tersedia, tetapi belum dipasang di endpoint mana pun. Batas paket diperiksa di masing-masing service.
