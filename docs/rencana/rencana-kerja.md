# Rencana kerja

Diperbarui 23 Desember 2026. Semua fitur inti sudah ada di kode. Yang tersisa adalah uji di perangkat nyata, persiapan rilis, dan beberapa keputusan pemilik. Riwayat pekerjaan ada di [arsip sub-task](riwayat-sub-task.md).

## Uji yang belum selesai

- [ ] Alur lengkap dengan dua HP fisik: hubungkan HP, PIN, izin, aturan, laporan, dan perintah (Sub-Task 22, 42).
- [ ] Perintah Premium lewat FCM dari Kana Parent sampai "Sudah dijalankan", serta notifikasi "Minta Izin" lewat FCM (32, 47).
- [ ] PIN benar membuka pemilih launcher, reboot, dan layanan dimatikan sistem (17, 28, 29).
- [ ] Mengetuk notifikasi aplikasi yang tidak diizinkan, misalnya WhatsApp (29).
- [ ] Hubungkan ulang HP lewat PIN, dan Aksesibilitas setelah `QUERY_ALL_PACKAGES` dihapus (31).
- [ ] HP selain Vivo untuk versi terbaru: Xiaomi, Samsung, Oppo atau Realme, dan Android 16 (29, 31).
- [ ] Ikon aplikasi asli di Kana Parent dengan akun nyata (33).
- [ ] TalkBack dan tablet (34).

## Sebelum rilis

- [ ] Pembayaran SumoPod mode Live dan QRIS Instant. Bila biaya dibebankan ke pelanggan, pastikan `amount` di webhook tetap sama dengan harga paket (32).
- [ ] Deployment production: VPS, domain, SSL, Firebase, dan migrasi. Lihat [panduan deployment](../panduan/deployment.md).
- [ ] Deklarasi Play Console, kebijakan privasi, keystore, dan AAB. Lihat [kesiapan Google Play](../rilis/kesiapan-google-play.md).
- [ ] URL Google Play di landing page.

## Menunggu keputusan pemilik

- [ ] Domain dan email. `kidslaunch.id` dan `admin@kidslaunch.id` masih asumsi (37, 39).
- [ ] Package id `com.kidslaunch.*`. Setelah terbit di Play Store, package id tidak bisa diganti (39).
- [ ] Play Billing atau program alternatif untuk penjualan lewat Google Play.
- [ ] Cek merek "Kana" di PDKI.
- [ ] Persetujuan akhir desain kedua aplikasi.

## Utang teknis

- API belum mencegah event pemakaian ganda bila respons hilang setelah data tersimpan.
- Perintah `BLOCK_APP` didukung API, tetapi belum ada tombolnya di Kana Parent.
- Misi harian dan reward pernah direncanakan untuk paket Family, tetapi belum dibuat.
- `SubscriptionGuard` dan kolom `ChildDevice.pinHash` tidak dipakai.
- Akun seed `ayah@demo.com` bertipe Premium tanpa tanggal kedaluwarsa, jadi API memperlakukannya sebagai Gratis.
- Dialog Kana Parent masih bergaya Material.
- Mode Device Owner untuk kiosk penuh baru berupa [rancangan](../rilis/audit-enforcement.md#rancangan-mode-perangkat-khusus-anak-belum-diimplementasikan).
