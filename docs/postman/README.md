# Koleksi Postman

| File | Isi |
|---|---|
| [kana-api.postman_collection.json](kana-api.postman_collection.json) | Semua endpoint, dikelompokkan sesuai urutan pemakaian |
| [kana-lokal.postman_environment.json](kana-lokal.postman_environment.json) | URL dan akun uji untuk API lokal |

## Cara pakai

1. Di Postman, pilih **Import** dan masukkan kedua file.
2. Pilih environment **Kana Lokal**. Ubah `baseUrl` ke `http://localhost:3000` bila API berjalan lewat Docker Compose.
3. Jalankan **Daftar** di folder 2. Bila akun sudah ada, jalankan **Masuk**.
4. Jalankan folder 3 untuk mensimulasikan HP anak. Setelah itu folder lain bisa dipakai.

Token, `deviceId`, `appId`, `commandId`, dan `orderId` tersimpan otomatis.

## Yang perlu diperhatikan

- **Kontrol jarak jauh** butuh paket Premium atau Family. Akun Gratis mendapat 403. Cara menaikkan paket akun uji ada di [panduan uji perangkat](../panduan/uji-perangkat.md#api-dev).
- **Buat pembayaran** menghubungi SumoPod dengan API key di server. Pakai kunci sandbox.
- **Webhook simulasi** butuh `webhookSecret`. Isi hanya di Postman dan jangan simpan nilainya di repo.
- **Folder 10** menghapus HP dan akun yang sedang dipakai. Jangan menjalankan seluruh koleksi dengan akun yang masih dibutuhkan.
