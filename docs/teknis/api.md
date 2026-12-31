# API

Base URL lokal: `http://localhost:3000` lewat Docker Compose, atau `http://localhost:3999` untuk [API dev](../panduan/uji-perangkat.md#api-dev). Swagger ada di `/api/docs` selain di production. Untuk mencoba langsung, pakai [koleksi Postman](../postman/README.md).

## Format respons

```json
{ "success": true, "data": {}, "message": "OK" }
```

```json
{ "success": false, "data": null, "message": "Kode pairing tidak valid atau sudah kedaluwarsa",
  "statusCode": 400, "timestamp": "2026-12-23T08:00:00.000Z", "path": "/devices/pair" }
```

Sebagian error membawa `code`, misalnya `DEVICE_REMOVED`. `/health` dan `/hapus-akun` tidak memakai format ini. Field yang tidak dikenal di body akan ditolak dengan 400.

## Endpoint

Auth: **–** tanpa token, **Ortu** access token orang tua, **Anak** device token.

| Method | Path | Auth | Keterangan |
|---|---|---|---|
| GET | `/health` | – | Cek API hidup |
| POST | `/auth/register` | – | Daftar akun |
| POST | `/auth/login` | – | Masuk |
| POST | `/auth/refresh` | – | Tukar refresh token (sekali pakai) |
| POST | `/auth/logout` | Ortu | Batalkan refresh token |
| GET | `/users/me` | Ortu | Profil dan paket aktif |
| PATCH | `/users/me` | Ortu | Ubah nama atau password |
| POST | `/users/me/delete` | Ortu | Hapus akun permanen, 403 bila password salah |
| PATCH | `/users/me/fcm-token` | Ortu | Daftarkan token push |
| GET | `/users/me/notifications` | Ortu | 50 notifikasi terbaru |
| GET | `/hapus-akun` | – | Halaman web hapus akun |
| POST | `/devices/generate-pairing-code` | Ortu | Kode 6 karakter, berlaku 10 menit |
| POST | `/devices/pair` | – | HP anak memakai kode |
| GET | `/devices` | Ortu | Daftar HP anak |
| PATCH | `/devices/:id` | Ortu | Ubah nama HP |
| DELETE | `/devices/:id` | Ortu | Lepas HP |
| PATCH | `/devices/me/fcm-token` | Anak | Perbarui token push |
| GET | `/devices/:deviceId/apps` | Ortu | Aplikasi yang diizinkan |
| POST | `/devices/:deviceId/apps` | Ortu | Tambah aplikasi, Gratis maksimal 5 termasuk yang nonaktif |
| PATCH | `/devices/:deviceId/apps/:appId` | Ortu | Aktif/nonaktif, kategori, batas harian (`null` menghapus batas) |
| DELETE | `/devices/:deviceId/apps/:appId` | Ortu | Hapus aplikasi |
| GET | `/device/apps` | Anak | Aplikasi yang diizinkan |
| GET | `/devices/:deviceId/installed-apps` | Ortu | Aplikasi yang terpasang di HP anak |
| PUT | `/device/installed-apps` | Anak | Kirim daftar aplikasi, maksimal 1000 |
| PUT | `/device/installed-apps/icons` | Anak | Kirim ikon WebP base64, maksimal 25 |
| GET | `/devices/:deviceId/screen-time` | Ortu | Semua jadwal |
| PUT | `/devices/:deviceId/screen-time/:day` | Ortu | Simpan jadwal (0 = Minggu, 6 = Sabtu) |
| DELETE | `/devices/:deviceId/screen-time/:day` | Ortu | Hapus jadwal |
| GET | `/device/screen-time` | Anak | Semua jadwal |
| POST | `/usage` | Anak | Kirim 1–500 event pemakaian |
| GET | `/usage/:deviceId` | Ortu | Laporan, `?from=&to=` format `YYYY-MM-DD` WIB |
| POST | `/devices/:deviceId/commands` | Ortu | Kirim perintah, Premium atau Family |
| GET | `/devices/:deviceId/commands` | Ortu | 20 perintah terakhir |
| GET | `/device/commands/pending` | Anak | Perintah yang belum dijalankan |
| PATCH | `/device/commands/:commandId/ack` | Anak | Laporkan hasil perintah |
| POST | `/device/commands/local-unlock` | Anak | Lapor kunci dibuka dengan PIN di HP anak. Body `{ "lockSequence" }`. Dicatat sebagai `UNLOCK` berstatus `EXECUTED` dengan payload `{ "source": "DEVICE_PIN" }`. Diabaikan bila sudah ada perintah kunci atau buka kunci dengan nomor urut lebih besar |
| POST | `/device/blocked-attempt` | Anak | Lapor percobaan membuka aplikasi terblokir |
| POST | `/device/request-time` | Anak | Minta tambahan waktu |
| GET | `/subscription/prices` | – | Harga 30 hari |
| GET | `/subscription` | Ortu | Paket aktif dan harga |
| POST | `/subscription/create` | Ortu | Buat pembayaran, 409 bila `expectedPrice` berbeda |
| POST | `/subscription/redeem` | Ortu | Tukar kode coba gratis: Premium 7 hari, sekali per akun, hanya akun Gratis. Body `{ "code" }`. 404 tidak dikenal, 400 kedaluwarsa, 409 sudah berbayar, sudah pernah, atau kuota habis. Batas 10 per 10 menit per IP |
| POST | `/subscription/webhook` | Signature | Dipanggil SumoPod |

## Pengiriman ulang laporan

Setiap item `events` di `POST /usage` dapat menyertakan `eventId` berupa waktu kejadian dalam milidetik dan ID lokal Room yang dipisahkan titik dua, misalnya `1798000000000:123`. Pertahankan ID saat mencoba ulang. API menyimpan satu baris per pasangan HP dan ID. Nilai `accepted` mencakup kiriman ulang yang sudah tersimpan agar HP bisa menandainya selesai. Aplikasi lama tanpa ID tetap diterima dan belum terlindung dari duplikasi.

## Konfirmasi perintah

Respons perintah memuat `sequence` yang meningkat sesuai urutan pembuatan. Polling mengembalikan perintah berusia kurang dari 24 jam. Untuk kunci dan buka kunci, HP mengabaikan urutan yang lebih lama dari perintah kunci atau buka kunci terakhir yang diterapkan.

Kirim `PATCH /device/commands/:commandId/ack` dengan `{"status":"EXECUTED","executedAt":"2026-12-23T16:59:59Z"}` saat berhasil. Gunakan waktu eksekusi pertama dalam UTC meski konfirmasi diulang setelah tengah malam WIB. Waktu di masa depan dibatasi ke waktu penerimaan. Kirim `{"status":"FAILED"}` jika perintah ditolak. Konfirmasi ulang tidak mengubah hasil akhir. Permintaan lama tanpa body tetap dianggap berhasil pada waktu penerimaan.

## Payload perintah

| `commandType` | `payload` |
|---|---|
| `LOCK_NOW`, `UNLOCK` | Tidak perlu |
| `SEND_MESSAGE` | `{ "message": "..." }`, maksimal 200 karakter |
| `EXTEND_TIME` | `{ "minutes": 15 }`, 1–240 |
| `BLOCK_APP` | `{ "packageName": "com.contoh.app" }`, belum ada tombolnya di Kana Parent |

## Batas request

| Endpoint | Batas |
|---|---|
| Login | 10 per 15 menit per IP + email, 100 per 15 menit per IP |
| Register | 20 per jam per IP |
| Refresh | 300 per 15 menit per IP |
| Pairing | 30 per 10 menit per IP |
| Ubah profil, hapus akun | 20 per 15 menit per IP |

Notifikasi aplikasi terblokir dan permintaan waktu masing-masing dibatasi sekali per 10 menit. Bila Redis mati, batas request tidak diterapkan.

## Misi dan hadiah

Rute baru memerlukan migrasi `20261228090000_missions`. Keduanya memakai format respons standar. `deviceId` adalah HP anak milik akun yang login. Token HP anak hanya dapat mengajukan penyelesaian untuk HP itu sendiri.

| Metode dan rute | Token | Body atau hasil |
|---|---|---|
| GET `/devices/:deviceId/missions` | Orang tua | Daftar hari ini, jadwal dan 20 hadiah terakhir |
| POST `/devices/:deviceId/missions` | Orang tua | `{"title":"Membaca bersama","days":[1,2,3,4,5],"minutes":5}` |
| DELETE `/devices/:deviceId/missions/:templateId` | Orang tua | Hentikan jadwal berikutnya. Misi hari ini dan hadiah tetap tersimpan |
| GET `/device/missions/today` | Anak | Daftar dari akun pemilik HP |
| POST `/device/missions/:entryId/submit` | Anak | `{"revision":0}` |
| POST `/devices/:deviceId/missions/:entryId/decision` | Orang tua | `{"revision":1,"action":"APPROVE"}` atau `RETRY` |

Semua operasi mengembalikan papan misi terbaru dalam `data`. Gunakan `items[].id` dan `items[].revision` untuk pengajuan atau keputusan. Gunakan `templates[].id` untuk menghentikan jadwal. `date` memakai tanggal WIB. `history` berisi maksimal 20 hasil selesai, `stars` adalah total misi yang sudah disetujui sepanjang riwayat HP, dan `bonus` adalah jumlah menit misi yang disetujui hari ini. `timeAvailable` menandai adanya jadwal hari ini yang belum berakhir.

- Gratis atau kedaluwarsa mendapat `enabled=false` dan tidak dapat menulis (403). Pemilik Premium dan Family mendapat akses. Bonus yang sudah sah hari ini tetap dihitung.
- `title` satu baris sepanjang 1–60 karakter. `days` kosong berarti hari ini saja. Angka 0–6 berarti Minggu–Sabtu, tanpa duplikat. Maksimal lima misi sehari termasuk yang sudah diarsipkan hari ini.
- `minutes` bernilai 0, 5, 10 atau 15. Untuk hadiah menit, minimal satu hari pilihan harus punya jadwal. Bila hari ini tanpa aturan, jam sudah berakhir atau bonus akan melewati 30 menit, anak hanya menerima bintang.
- Status `OPEN` atau `RETRY` bisa diajukan menjadi `PENDING`. Hanya `PENDING` bisa dikembalikan untuk mencoba lagi. Orang tua dapat menyetujui langsung hingga `DONE`. Pengiriman ulang dengan revisi dan aksi identik tidak menambah hadiah. Revisi yang bertentangan menghasilkan 409. HP yang bukan milik pengguna atau misi di luar hari ini menghasilkan 404.
- Hari berganti pada 00.00 WIB. Misi lama tidak dapat disetujui lagi. Launcher mengambil total bonus hari ini saat pemeriksaan berkala dan menggabungkannya dengan tambahan manual. Angka persetujuan di API belum menjamin HP yang sedang offline telah menerima bonus. Gunakan APK terbaru di kedua sisi.

## Akses keluarga di staging

Gunakan JWT orang tua. `D` berarti `/devices/:id`. Daftar biasa `GET /devices` tetap khusus HP milik sendiri. Akses keluarga memerlukan pemilik dengan Family aktif. Batas sementara satu akun tambahan unik per pemilik untuk semua HP, termasuk pengamat.

| Metode dan jalur | Penggunaan |
|---|---|
| GET /family/devices | HP milik sendiri dan bersama, peran serta kesiapan Launcher |
| GET D/family | Peran dan 25 aktivitas terbaru. Hanya pemilik melihat daftar anggota dan permintaan |
| POST D/invites | Pemilik mengirim `{"role":"CAREGIVER"}` atau `{"role":"VIEWER"}`. Kode baru menggantikan undangan lama. Berlaku maksimal 24 jam dan dibatasi masa paket |
| POST /family/invites/preview | Kirim `{"code":"…"}` untuk melihat peran tanpa informasi anak |
| POST /family/invites/claim | Body sama. Klaim satu kali, tunggu konfirmasi pemilik |
| POST D/invites/:invite/confirm | Pemilik memeriksa nama dan email lalu menyetujui |
| DELETE D/invites/:invite | Batalkan undangan |
| PATCH D/members/:member | Ubah peran dengan body seperti pembuatan undangan |
| DELETE D/members/:member | Cabut akses. Pakai `me` untuk keluar sendiri |

Pengamat bisa membaca aturan, aplikasi, laporan dan misi. Pendamping juga bisa mengubah aturan, aplikasi, mengelola misi dan mengirim perintah bila HP mendukung pengambilan perintah. Ubah nama dan putuskan HP tetap khusus pemilik. Anggota hanya melihat riwayat perintah yang dikirimnya sendiri. Setelah dicabut, permintaan berikutnya ditolak (403 atau 404).

Launcher mengirim header `X-Kana-Commands: fetch-v1` pada `GET /device/commands/pending`. Perintah pendamping hanya mengirim sinyal FCM `COMMAND_AVAILABLE` dan ID HP. API memeriksa keanggotaan lagi saat HP mengambil perintah. Perubahan peran dan pencabutan membatalkan antrean anggota tersebut. Perintah yang sudah diterima HP mungkin tetap dijalankan.

## Unduhan beta Android

Khusus staging. Buka `/beta/` dari landing page. `GET /download/version` memberi data versi, waktu build UTC, ukuran dalam byte dan SHA-256 tiap APK. `POST /download/kana-parent.apk` dan `POST /download/kana-launcher.apk` menerima JSON dengan kolom `code` berisi kode beta. Gunakan HTTPS. Jangan taruh kode di URL atau simpan di koleksi bersama. Respons sukses berupa lampiran APK, bukan JSON. Kode salah menghasilkan 401, nama tidak dikenal 404, dan batas 60 percobaan per IP per 10 menit menghasilkan 429. Kode ini hanya untuk mengunduh aplikasi, terpisah dari kode penghubung HP.
