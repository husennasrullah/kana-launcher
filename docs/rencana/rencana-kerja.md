# Rencana kerja

Diperbarui 29 Desember 2026. Fitur inti sudah ada di kode. Fokus berikutnya adalah keandalan perintah dan laporan, uji di perangkat nyata, persiapan rilis, dan beberapa keputusan pemilik. Riwayat pekerjaan ada di [arsip sub-task](riwayat-sub-task.md).

## Tampilan Kana Parent 29 Desember 2026

- [x] 31 Desember 2026. Menu Kana Parent dirapikan agar tidak berulang. Beranda hanya punya kartu anak, satu pintasan Kontrol jarak jauh, dan aktivitas hari ini. Jadwal, aplikasi, dan misi hanya lewat detail anak. "Akses keluarga" pindah dari tab Anak ke tab Akun. Build debug dan unit test lulus. APK belum terpasang karena ADB menolak izin (`no permissions`, aturan udev). Belum diperiksa visual di HP.
- [x] 31 Desember 2026. Kana Launcher: saat HP dikunci jarak jauh, PIN orang tua yang benar menampilkan pilihan "Buka kunci" atau "Pengaturan launcher". "Buka kunci" hanya menghapus status kunci di HP anak. Status disinkronkan ke API lewat `POST /device/commands/local-unlock`, dicatat sebagai UNLOCK "Dibuka dengan PIN di HP anak" di riwayat Kana Parent, dan diulang bila HP anak offline. Build debug dan unit test kedua aplikasi serta Jest API lulus. Kana Parent terpasang di Vivo. Belum diuji end-to-end: API ini belum dideploy ke staging, dan Launcher belum dipasang di perangkat mana pun.
- [x] Revisi ilustrasi per halaman lulus build debug dan unit test. APK terpasang di Vivo V2248 dengan `-r`. Emulator kedua Kana_Anak_2 menjalankan Kana Launcher.
- [x] Beranda memakai pil nama per HP anak bila terhubung lebih dari satu. Kartu, pintasan, dan aktivitas mengikuti HP yang dipilih. Pintasan kini di atas aktivitas. Pesan gagal memperbarui jadi kartu rose dengan tombol. Tombol nonaktif memakai kertas abu hangat dengan teks yang terbaca. Build debug dan unit test lulus, APK terpasang di Vivo dengan `-r`. Belum diperiksa visual di HP.
- [x] Semua dialog Kana Parent memakai `ParentAlertDialog` dan `DialogButton` (kartu putih membulat, tombol sama lebar). Dialog pembayaran WebView tidak diubah.
- [x] Build debug staging kedua aplikasi berhasil. Hasil unit test 49 Parent dan 98 Launcher lulus (hasil Launcher digunakan kembali oleh Gradle). APK dipasang dengan `-r` pada Vivo V2248 dan emulator Android 17. SHA-256 masing-masing APK terpasang cocok dengan hasil lokal.
- [x] Pusatkan tampilan sukses dengan ilustrasi dua HP. Beranda setiap anak memiliki empat pintasan dan akses laporan dari kartu aktivitas.
- [x] Hapus emoji tangan dari sapaan beranda, termasuk saat nama akun kosong.
- [x] Ganti ikon telepon dengan ilustrasi berbeda per layar tanpa memakai ulang gambar login. Tambahkan ilustrasi vektor untuk notifikasi, laporan, dan daftar aplikasi kosong.
- [x] Seragamkan kartu dan latar di 16 layar, termasuk pintasan beranda, kontrol jarak jauh, dan riwayat perintah. Build debug dan 49 unit test lulus.
- [x] APK debug Kana Parent 0.1.0 terpasang dengan `-r` di Vivo V2248 pada 29 Desember 2026 pukul 14.36 WIB.
- [ ] Tinjau tampilan di HP, termasuk kontras latar, susunan tombol dengan teks besar, dan status saat mengirim perintah.

## Kana Launcher 29 Desember 2026

- [x] Di emulator Android 17, panel Misi hari ini menampilkan satu misi sesuai jadwal Selasa setelah diketuk. Pengajuan dan persetujuan belum diuji.

- [x] Recent Apps Quickstep tetap kembali ke beranda tanpa laporan pelanggaran. Build debug dan 98 unit test lulus. Diuji di emulator Android 17, belum di HP fisik.

## Uji staging 28 Desember 2026

- [x] Build APK staging dan pasang dengan `-r`. Pendaftaran di Kana Parent pada Vivo V2248, pembuatan kode dan koneksi ke Kana Launcher pada emulator Android 17 berhasil. Nama emulator tampil di halaman pengaturan anak. Setup PIN, akses penggunaan, Aksesibilitas dan Home dilakukan hanya di emulator.
- [x] Akun uji Premium staging 30 hari. Calendar yang diizinkan bisa dibuka dan pemakaian muncul di Vivo. Kunci, buka kunci dan tambah 15 menit dikonfirmasi di Kana Parent.
- [x] Pisahkan pengambilan perintah dari pembaruan aturan. Emulator menerima dua sinyal FCM uji tanpa perintah. Sinyal kedua teramati dalam 912 ms sejak awal SSH pada jam laptop. Saat layar aktif, log menunjukkan pengambilan cadangan sekitar 5 detik.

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

- [x] 29 Desember 2026. Batas akses VPS dan alur deploy melalui GitHub Actions dicatat di [aturan kerja](../../AGENTS.md).

- [x] 29 Desember 2026. Ikon Android dipakai di halaman beta. Pratinjau beranda tanpa nama sudah tayang di staging. Tiga gambar lama dihapus dari situs dan rilis cadangan. Ketiga URL lama mengembalikan HTTP 404. Tampilan lokal diperiksa di Chrome pada lebar 390 dan 1280 piksel.

- [x] 29 Desember 2026. Rilis `0ccd9a7` menyediakan [unduhan beta](https://kanakids.senlabs.web.id/beta/) versi 0.1.0-beta.1501. Kedua APK berhasil diunduh lewat HTTPS dengan kode beta. SHA-256 cocok dengan metadata API dan sertifikat cocok dengan build beta lokal. Pemasangan versi ini di HP belum diuji.

- [x] Siapkan [panduan staging](../panduan/deployment-staging.md), image API, Compose, Nginx dan GitHub Actions khusus branch `staging`. Pakai proyek Firebase saat ini dan SumoPod Sandbox.
- [x] Tetapkan domain API staging `kanakids.senlabs.web.id`.
- [x] DNS publik terdeteksi melalui Cloudflare dari laptop dan VPS.
- [x] Aktifkan HTTPS Kana di Nginx bersama (commit infra-files `cda4a06`). Jaringan `kana-staging-edge` terhubung, sertifikat origin dan Cloudflare terverifikasi, HTTP 308. Periksa kembali jaringan jika container Nginx dibuat ulang.
- [x] Environment GitHub staging dan file VPS siap. [Deploy f3afa63](https://github.com/husennasrullah/kana-launcher/actions/runs/52244041748) berhasil. API, PostgreSQL dan Redis sehat, 9 migrasi terpasang, health dan harga paket HTTP 200.
- [ ] Uji FCM di dua HP dan transaksi SumoPod Sandbox sampai webhook diterima.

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
- [x] Terapkan migrasi `20261228000000_command_order_usage_retry` di staging. Produksi masih terpisah.

## Fitur keluarga

- [x] Susun [rencana implementasi empat fitur](fitur-keluarga.md), hak akses, kontrak API usulan dan skenario penerimaan.
- [ ] K00 · Uji regresi otorisasi, kemampuan versi aplikasi dan cakupan laporan.
- [x] K10 · Implementasi akses keluarga per HP di API dan Kana Parent. Uji lokal pengamat, pendamping, batas akun unik, persetujuan serentak dan pencabutan antrean lolos.
- [x] K10 · Uji HTTPS staging dua akun QA lolos untuk klaim, konfirmasi, pengamat, perubahan peran, kompatibilitas Launcher, jadwal, perintah dan pencabutan akses. Kedua akun QA dihapus setelah uji.
- [ ] K10 · [Uji antarmuka dua akun](../panduan/uji-perangkat.md#uji-akses-keluarga), notifikasi, kondisi offline dan pencabutan pada HP fisik.
- [x] K20 · Implementasi lokal Misi & Reward untuk pemilik Premium dan Family di API, Kana Parent dan Kana Launcher. Uji HTTP, persetujuan serentak, pengiriman ulang dan batas hadiah lolos di PostgreSQL dev.
- [x] K20 · Migrasi dan API misi di staging. Uji HTTPS membuat, mengajukan dan menyetujui misi dua kali menghasilkan satu bintang. Kedua APK debug terpasang di emulator.
- [ ] K20 · Pasang APK dan [uji misi di HP](../panduan/uji-perangkat.md#uji-misi-dan-hadiah). Verifikasi notifikasi FCM, pengajuan offline, batas waktu, pergantian hari, dan tampilan layar kecil.
- [x] Buat [konsep awal Kana Pet](../desain/referensi/kana-pet-komet.png) dengan ImageGen. Nama dan desain masih menunggu persetujuan.
- [x] Siapkan [lima tahap evolusi Komi](../desain/referensi/komi/README.md) sebagai PNG transparan terpisah.
- [x] Siapkan [lima pose Little Komi](../desain/referensi/komi/README.md#ekspresi-little-komi) untuk beranda, hadiah, dan waktu istirahat.
- [x] Siapkan [lima aksesori Komi](../desain/referensi/komi/README.md#aksesori-komi) sebagai PNG transparan beserta usulan ambang bintang.
- [x] K30 · Tampilkan Komi di beranda Kana Launcher dengan lima tahap evolusi, ekspresi bahagia Little Komi saat koleksi dibuka, dan lima aksesori tersimpan lokal.
- [x] K30 · Tambahkan reaksi ketuk dan ganti aksesori, kedipan serta lompatan Little Komi, dan perayaan saat total bintang melampaui rekor lokal.
- [x] K30 · Gerak napas, kedipan Little Komi, sapaan, motivasi, bintang evolusi dan ilustrasi statis saat jam istirahat atau jatah habis.
- [x] K30 · Gerakkan telinga, ekor, tangan dan arah mata Little Komi. Sesuaikan letak kacamata dan topi dengan tahap evolusi dan pose.
- [x] Nonaktifkan sementara Komi di beranda dan layar istirahat Kana Launcher melalui `KOMI_ENABLED = false` di `ui/FeatureFlags.kt`. Misi, bintang dan data aksesori tetap dipertahankan.
- [ ] **K30 · Komi dijeda sejak 28 Desember 2026.** Hanya lanjutkan atas permintaan khusus pemilik. Pekerjaan tersisa mencakup validasi aksesori di API, profil per HP, kontrol di Parent, uji hadiah dari staging dan uji lintas perangkat.
- [x] Kode coba gratis Premium 7 hari dengan kuota (`POST /subscription/redeem`, kolom input di Paket langganan Kana Parent). Panduan [kode coba gratis](../panduan/kode-coba-gratis.md). Uji integrasi PostgreSQL dev lolos, termasuk penukaran bersamaan di kuota terakhir.
- [ ] Terapkan migrasi `20261228160000_promo_codes` di staging, buat kode pertama, dan uji penukaran di HP.
- [ ] K40 · Smart Parenting Insight dengan perbandingan dua pekan.
- [ ] K50 · Uji lintas perangkat, privasi dan rilis terbatas.

## Utang teknis

- Perintah `BLOCK_APP` didukung API, tetapi belum ada tombolnya di Kana Parent.
- Akun seed `ayah@demo.com` bertipe Premium tanpa tanggal kedaluwarsa, jadi API memperlakukannya sebagai Gratis.
- Mode Device Owner untuk kiosk penuh baru berupa [rancangan](../rilis/audit-enforcement.md#rancangan-mode-perangkat-khusus-anak-belum-diimplementasikan).
