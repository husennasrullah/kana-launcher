# Kode coba gratis Premium

Kode ini memberi Premium 7 hari ke akun Gratis. Satu kode bisa dipakai banyak akun sampai kuotanya habis. Satu akun hanya bisa memakai kode coba gratis satu kali, dan akun yang sedang berlangganan ditolak. Setelah 7 hari paket kembali Gratis otomatis. Kode ditukar di Kana Parent, halaman Paket langganan.

Kode dibuat lewat SQL di database lingkungan yang dituju. Untuk database pengembangan lokal: `docker exec -it kl_dev_pg psql -U kl -d kltest`. Tulis kode dengan huruf besar. Penukaran tidak membedakan huruf besar atau kecil.

## Buat kode

Contoh kode `KANA-COBA` untuk 100 akun. `quota` wajib diisi. `durationDays` bawaannya 7. `expiresAt` opsional, batas akhir kode bisa ditukar.

```sql
INSERT INTO promo_codes (code, quota, "expiresAt")
VALUES ('KANA-COBA', 100, '2027-01-31 16:59:59+00')
RETURNING code, quota, "expiresAt";
```

Pakai kode yang sulit ditebak, bukan kata umum. Penukaran dibatasi 10 percobaan per 10 menit per IP.

## Cek pemakaian

```sql
SELECT code, "redeemedCount", quota, "expiresAt" FROM promo_codes ORDER BY "createdAt" DESC;
```

## Tambah kuota atau hentikan kode

```sql
UPDATE promo_codes SET quota = 200 WHERE code = 'KANA-COBA';
UPDATE promo_codes SET "expiresAt" = now() WHERE code = 'KANA-COBA';
```

Menghentikan kode tidak mencabut Premium akun yang sudah menukarnya. Masa aktifnya tetap 7 hari sejak penukaran.
