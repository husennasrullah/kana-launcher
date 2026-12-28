# Rencana kerja

Diperbarui 28 Desember 2026. Fitur inti sudah ada di kode. Fokus berikutnya adalah keandalan perintah dan laporan, uji di perangkat nyata, persiapan rilis, dan beberapa keputusan pemilik. Riwayat pekerjaan ada di [arsip sub-task](riwayat-sub-task.md).

## Uji yang belum selesai

- [ ] Alur lengkap dengan dua HP fisik: hubungkan HP, PIN, izin, aturan, laporan, dan perintah (Sub-Task 22, 42).
- [ ] Perintah Premium lewat FCM dari Kana Parent sampai "Sudah dijalankan", serta notifikasi "Minta Izin" lewat FCM (32, 47).
- [ ] PIN benar membuka pemilih launcher, reboot, dan layanan dimatikan sistem (17, 28, 29).
- [ ] Mengetuk notifikasi aplikasi yang tidak diizinkan, misalnya WhatsApp (29).
- [ ] Hubungkan ulang HP lewat PIN, dan Aksesibilitas setelah `QUERY_ALL_PACKAGES` dihapus (31).
- [ ] HP selain Vivo untuk versi terbaru: Xiaomi, Samsung, Oppo atau Realme, dan Android 16 (29, 31).
- [ ] Ikon aplikasi asli di Kana Parent dengan akun nyata (33).
- [ ] TalkBack dan tablet (34).

## Staging backend

- [x] Siapkan [panduan staging](../panduan/deployment-staging.md), image API, Compose, Nginx dan GitHub Actions khusus branch `staging`. Pakai proyek Firebase saat ini dan SumoPod Sandbox.
- [x] Tetapkan domain API staging `kanakids.senlabs.web.id`.
- [x] DNS publik terdeteksi melalui Cloudflare dari laptop dan VPS.
- [x] Aktifkan HTTPS Kana di Nginx bersama (commit infra-files `cda4a06`). Jaringan `kana-staging-edge` terhubung, sertifikat origin dan Cloudflare terverifikasi, HTTP 308. Periksa kembali jaringan jika container Nginx dibuat ulang.
- [ ] Siapkan file rahasia VPS dan environment GitHub `staging`. Jalankan workflow backend dan pastikan `/health` berubah dari 502 ke 200. Periksa migrasi, harga paket, FCM serta webhook sandbox.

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

## Perbaikan 28 Desember 2026

- [x] Terapkan urutan kunci dan buka kunci serta batas usia 24 jam di FCM dan polling. Uji unit mencakup perintah terlambat.
- [x] Pertahankan waktu eksekusi pertama saat konfirmasi tambahan waktu melewati tengah malam WIB.
- [x] Tampilkan perintah yang ditolak sebagai “Tidak dijalankan” di Kana Parent.
- [x] Cegah laporan ganda untuk kiriman dengan ID event yang sama dari HP yang sama.
- [x] Tambahkan build dan uji unit Android ke workflow pull request. Eksekusi di GitHub Actions masih perlu diperiksa.
- [x] Hapus guard paket yang tidak dipakai dan abaikan kolom PIN lama di Prisma tanpa menghapus data.
- [ ] Terapkan migrasi `20261228000000_command_order_usage_retry` saat memperbarui lingkungan tujuan. Uji migrasi lokal memakai transaksi yang dibatalkan.

## Utang teknis

- Perintah `BLOCK_APP` didukung API, tetapi belum ada tombolnya di Kana Parent.
- Misi harian dan reward pernah direncanakan untuk paket Family, tetapi belum dibuat.
- Akun seed `ayah@demo.com` bertipe Premium tanpa tanggal kedaluwarsa, jadi API memperlakukannya sebagai Gratis.
- Dialog Kana Parent masih bergaya Material.
- Mode Device Owner untuk kiosk penuh baru berupa [rancangan](../rilis/audit-enforcement.md#rancangan-mode-perangkat-khusus-anak-belum-diimplementasikan).
