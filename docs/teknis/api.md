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
| POST | `/device/blocked-attempt` | Anak | Lapor percobaan membuka aplikasi terblokir |
| POST | `/device/request-time` | Anak | Minta tambahan waktu |
| GET | `/subscription/prices` | – | Harga 30 hari |
| GET | `/subscription` | Ortu | Paket aktif dan harga |
| POST | `/subscription/create` | Ortu | Buat pembayaran, 409 bila `expectedPrice` berbeda |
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
