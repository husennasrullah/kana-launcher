# Uji di perangkat

## API dev

Dua container dev boleh dipakai dan hanya terbuka di localhost. Keduanya tidak menyala sendiri setelah reboot.

| Container | Alamat | Isi |
|---|---|---|
| `kl_dev_pg` | `127.0.0.1:5544` | PostgreSQL, user `kl`, password `kltest`, database `kltest` |
| `kl_dev_redis` | `127.0.0.1:6390` | Redis tanpa password |

Konfigurasi dev disimpan di `apps/api/.env`, yang tidak ikut Git. API dev memakai port **3999**.

```bash
docker start kl_dev_pg kl_dev_redis
cd apps/api
npx prisma migrate deploy && npm run build
PORT=3999 NODE_ENV=development node --env-file=.env dist/main
curl -fsS http://localhost:3999/health
```

Data di database dev adalah data uji. Untuk mencoba fitur berbayar tanpa transaksi, ubah paket akun uji lewat SQL dan isi masa aktifnya. Paket tanpa tanggal kedaluwarsa dianggap Gratis.

```sql
UPDATE users SET "subscriptionTier" = 'PREMIUM', "subscriptionExpiresAt" = now() + interval '1 day'
WHERE email = 'akun@test.id';
```

## Build dan pasang

JDK 17 ada di `~/Android/jdk` dan SDK di `~/Android/Sdk`. Build satu aplikasi pada satu waktu karena keduanya memakai modul bersama. Perintah build lengkap ada di [panduan Firebase](firebase.md#4-build-dan-pasang-ulang-kedua-aplikasi).

Untuk HP lewat USB, isi `api.baseUrl=http://localhost:3999/` di `local.properties` kedua aplikasi sebelum build.

```bash
adb devices -l
adb -s SERIAL install -r apps/kids-launcher/app/build/outputs/apk/debug/app-debug.apk
adb -s SERIAL reverse tcp:3999 tcp:3999
```

- Selalu pilih serial dengan `-s`. Pasang Kana Launcher hanya di HP yang boleh dikunci.
- `reverse` hilang saat kabel dicabut. Bila aplikasi tidak terhubung, periksa dengan `adb -s SERIAL reverse --list`.
- Xiaomi bisa menolak pemasangan. Setelah pemilik mengizinkan, coba tambahkan `-i com.android.shell`. Sentuhan lewat ADB juga ditolak, jadi kode dan PIN diisi langsung di HP.
- Aplikasi dan API harus sama-sama baru. Cocokkan SHA-256 APK bila koneksi sempat putus saat memasang.

## Uji alur lengkap

1. Daftar dan masuk di Kana Parent, lalu buat kode penghubung.
2. Masukkan kode di Kana Launcher, buat PIN, beri izin, dan pilih sebagai layar utama.
3. Izinkan beberapa aplikasi dan atur jadwal. Pastikan HP anak berubah dalam ±30 detik.
4. Buka aplikasi yang tidak diizinkan. HP harus kembali ke launcher.
5. Dengan akun Premium, kirim kunci, buka kunci, pesan, dan tambah waktu sampai statusnya "Sudah dijalankan".

HP anak juga bisa disimulasikan dengan [koleksi Postman](../postman/README.md). Uji cepat pemblokiran di HP yang sudah disiapkan:

```bash
python3 scripts/audit-enforcement.py --serial SERIAL_HP_ANAK
```

## Pratinjau layar tanpa login

Build debug punya layar pratinjau dengan data contoh. Pratinjau tidak memakai akun atau jaringan.

```bash
adb -s SERIAL shell am start -n com.kidslaunch.launcher/.KidsUiReviewActivity --es screen home-all
adb -s SERIAL shell am start -n com.kidslaunch.parent/.ParentUiReviewActivity --es screen dashboard --ei widthDp 320 --ef fontScale 1.3
```

- **Launcher:** `home-all`, `home-four`, `home-offline`, `pairing`, `pin`, `usage`, `bedtime`, `over`, `over-sent`, `over-failed`.
- **Parent:** `dashboard`, `dashboard-multi`, `devices`, `detail`, `schedule`, `whitelist`, `add-app`, `report`, `report-week`, `report-empty`, `remote`, `paywall`, `notifications`, `settings`, `subscription`, `pairing`, `pairing-expired`, `login`, `register`, `brand`, `empty`, `error`.

Ambil gambar dengan `adb exec-out screencap -p > layar.png`. Notifikasi pribadi bisa ikut terekam, jadi periksa dan potong gambarnya sebelum disimpan.

## Kondisi terakhir (23 Desember 2026)

- Vivo V2248 memakai launcher bawaan. PIN Kana Launcher di HP ini terlupa, jadi jangan aktifkan mode anak tanpa persetujuan pemilik.
- Kana Parent diuji di emulator API 37 dan Vivo. Xiaomi M2101K7BNY terakhir diuji pada 12 November 2026.
