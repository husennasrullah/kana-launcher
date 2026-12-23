# Mengubah harga Kana

Harga Premium dan Family untuk 30 hari dibaca dari PostgreSQL. Paket Gratis tetap Rp0. Gunakan database lingkungan yang ingin diubah. Untuk membuka database pengembangan lokal dari terminal, jalankan `docker exec -it kl_dev_pg psql -U kl -d kltest`.

## Cek harga

```sql
SELECT plan, price FROM subscription_prices ORDER BY plan;
```

## Ubah satu paket

Contoh mengubah Premium menjadi Rp19.900. Isi angka dalam rupiah bulat positif, tanpa titik atau koma. Gunakan `'FAMILY'` untuk paket Family.

```sql
UPDATE subscription_prices
SET price = 19900
WHERE plan = 'PREMIUM'
RETURNING plan, price;
```

Pastikan hasilnya satu baris. Simpan harga sebelumnya jika akan mengembalikannya. Untuk mengakhiri promo, jalankan kembali perintah yang sama dengan harga sebelumnya. Tidak ada penjadwalan otomatis.

Buka ulang halaman Paket langganan di Kana Parent atau muat ulang landing page. Harga baru berlaku untuk pesanan baru. Jika harga berubah ketika halaman masih terbuka, Kana Parent terbaru menampilkan harga baru dan pengguna perlu memilih lagi. Masa aktif pelanggan tidak berubah. Jangan mengedit `subscriptions.amount` untuk mengubah harga katalog. Kolom itu menyimpan nominal tiap pesanan untuk memeriksa pembayaran.

## Pemasangan awal

Terapkan migrasi `20261223050000_subscription_prices` dan API baru dalam satu jendela pemeliharaan sebelum memperbarui aplikasi dan landing page. Hentikan sementara pembuatan pesanan di API lama selama migrasi. Migrasi mengisi pesanan lama berdasarkan harga tetap sebelumnya, Premium Rp29.000 dan Family Rp49.000. Verifikasi harga historis lebih dahulu bila lingkungan pernah menggunakan harga berbeda.

API menyediakan `GET /subscription/prices` tanpa login untuk halaman publik. Pastikan origin landing diizinkan CORS. Perubahan harga berikutnya cukup lewat SQL tanpa build atau restart. APK lama masih memuat label harga tetap, jadi distribusikan versi baru sebelum mengganti harga.
