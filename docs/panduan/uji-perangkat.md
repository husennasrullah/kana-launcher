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

## Uji misi dan hadiah

Uji API lokal dari `apps/api` dengan PostgreSQL dev aktif dan `DATABASE_URL` lokal. Jalankan `npx prisma generate` lalu `node -r dotenv/config -r ts-node/register test/missions.integration.cjs`. Skrip menerapkan migrasi pada skema acak lalu menghapus skema uji itu. Token sementara dan notifikasi tiruan hanya dipakai di pengujian tersebut.

Untuk uji perangkat, pasang API beserta migrasi misi terlebih dahulu dan pakai APK terbaru kedua aplikasi dengan akun uji berbayar.

1. Di Kana Parent buka Anak → pilih HP → Misi & hadiah. Buat misi satu kali tanpa menit. Buat juga misi mingguan hari ini dengan bonus 5 menit setelah mengatur jadwal waktu layar.
2. Tunggu pemeriksaan berkala di Launcher, buka Misi hari ini dan ajukan misi. Pastikan notifikasi orang tua membuka misi HP yang benar.
3. Pilih Coba lagi, lalu ajukan ulang saat HP anak offline. Pastikan label belum terkirim muncul dan pengajuan terkirim setelah internet kembali.
4. Setujui sekali. Cocokkan total bintang, riwayat, dan bonus hari ini. Periksa lagi setelah Launcher dibuka ulang dan setelah melewati tengah malam WIB.
5. Uji dalam keadaan layar terkunci dan saat jam tidur. Pemberian bintang tidak boleh membuka akses aplikasi.
6. Hentikan jadwal dan periksa hari berikutnya. Hadiah lama tetap ada. Pastikan akun Gratis tidak bisa mengirim keputusan.

## Uji akses keluarga

1. Gunakan akun pemilik Family aktif dan akun kedua. Buka **Anak & perangkat → Akses keluarga**. Pilih HP milik sendiri, undang pengamat, lalu bagikan kode hanya kepada penerima yang dituju.
2. Di akun kedua, tempel kode di halaman yang sama, periksa peran, lalu ajukan akses. Sebelum disetujui, HP anak tidak boleh muncul. Pemilik memeriksa nama dan email sebelum menyetujui.
3. Pastikan pengamat hanya bisa membaca. Ubah peran menjadi pendamping, tunggu Launcher terbaru mengambil perintah. Uji jadwal, izin aplikasi, misi dan perintah di HP uji. Pastikan HP lain tetap tidak dapat diakses.
4. Cabut akses saat ada perintah tertunda. Setelah pemuatan ulang, HP hilang dari daftar bersama dan perintah yang belum diambil tidak boleh dikirim. Matikan jaringan HP pendamping untuk memeriksa data bersama disembunyikan. Uji keluar sendiri dengan undangan baru.
5. Untuk mengukur FCM, bandingkan waktu kirim dengan callback memakai satu jam acuan. Log debug KidsFcmService memakai selisih dua jam yang bisa berbeda. Bedakan waktu penerimaan sinyal dari waktu pelaksanaan perintah dan konfirmasi.
