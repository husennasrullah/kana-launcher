# Konteks kerja khusus Codex

Terakhir diperbarui **2026-12-23, Asia/Jakarta**. Pekerjaan terbaru ada di Sub-Task 47 pada `kids-launcher-saas-plan.md`.

File ini dibuat atas permintaan pemilik untuk menyimpan konteks lintas sesi Codex. Ini catatan proyek, bukan konfigurasi yang otomatis dimuat oleh Codex. Baca bersama `AGENT.md` dan bagian relevan di `kids-launcher-saas-plan.md`. Instruksi terbaru pemilik menjadi acuan jika ada catatan yang bertentangan.

## Mulai sesi

1. Baca file ini, `AGENT.md`, lalu sub-task yang sedang dikerjakan di plan.
2. Periksa kondisi source, toolchain, dan perangkat sebelum mengandalkan keadaan sesi sebelumnya.
3. Lanjutkan pekerjaan yang diminta pemilik; jangan menganggap daftar pekerjaan terbuka sebagai perintah untuk mengerjakan semuanya.
4. Setelah perubahan berarti, perbarui konteks ini dan status terkait di dokumen proyek. Pertahankan checklist yang sudah selesai; bedakan implementasi, build, unit test, uji perangkat, dan persetujuan desain.

## Cara bekerja dengan pemilik

- Untuk pengujian polish Sub-Task 34, gunakan HP USB melalui ADB. Pemilik meminta menghindari beban RAM emulator. Build Android dijalankan satu per satu, offline, dengan satu worker, heap Gradle maksimum 768 MB, dan kompilasi Kotlin dalam proses Gradle.
- Bahasa Indonesia, santai, singkat, dan jujur. Pemilik biasa menyapa “bro”.
- Ketika diminta bekerja, kerjakan sampai hasilnya konkret; jangan berhenti pada penjelasan kemampuan atau rencana.
- Beri kabar singkat saat mulai dan selama pekerjaan panjang. Jangan mengaku masih mengerjakan sesuatu jika sebenarnya baru memberikan usulan.
- Hindari konfirmasi berulang untuk langkah yang sudah diizinkan. Klarifikasi hanya bila informasi penting belum ada atau ada tindakan di luar izin.
- Pemilik telah meminta rombak Kids Launcher dan memasang pembaruannya di HP melalui ADB. Install ulang dengan `-r` untuk mempertahankan data; jangan uninstall, clear data, mengubah PIN, atau mengganti konfigurasi perangkat tanpa dasar izin yang jelas.
- Jangan menjalankan layanan/container lain tanpa izin yang berlaku. Pengecualian container dev dijelaskan di `AGENT.md`; jangan menyentuh container proyek lain milik pemilik.
- Jangan menyimpan secret, token, PIN, isi `.env`, atau notifikasi pribadi HP di catatan ini.
- Jangan spawn sub-agent tanpa permintaan pemilik atau instruksi lokal/skill yang memang mengharuskannya.

## Peta proyek

Kids Launcher SaaS untuk anak usia 3–9 tahun, terdiri dari:

| Bagian | Lokasi | Teknologi |
| --- | --- | --- |
| Launcher di HP anak | `apps/kids-launcher/` | Kotlin, Jetpack Compose, Hilt, Room, DataStore, Retrofit |
| Aplikasi orang tua | `apps/parent-app/` | Kotlin, Compose, MVVM, Hilt |
| Backend | `apps/api/` | NestJS, Prisma, PostgreSQL, Redis, FCM, SumoPod (QRIS) |
| Enum, desain dan adapter JSON Android bersama | `packages/shared/android-shared/` | Kotlin Android library |

Direktori ini tercatat bukan repository Git; jangan mengarang branch, commit, atau diff Git. Periksa ulang bila struktur berubah.

## Fokus dan hasil terbaru

**Sub-Task 47, 23 Desember 2026 WIB.** Firebase lokal aktif. API dev port 3999 memakai kredensial file di luar repo. Kedua APK debug dan token terverifikasi. Parent emulator menerima notifikasi saat aktif dan di latar belakang. Pesan data tanpa aksi mencapai handler Launcher Vivo. Akun FREE. Vivo memakai launcher bawaan, Kana Launcher dihentikan kembali untuk menjaga HP tetap bisa dipakai. Jangan aktifkan mode anak tanpa persetujuan pemilik, PIN orang tua terlupa. Perintah Premium via FCM belum diuji menyeluruh. Lihat docs/firebase-setup.md. Catatan lama mengenai Firebase belum aktif sudah digantikan.

**Sub-Task 46, 23 Desember 2026 WIB.** Pemilik ingin mengubah harga langsung di DB. Migrasi diterapkan di DB dev. API dev dan APK Parent emulator diperbarui. Uji Premium Rp19.900 berhasil di emulator dan Chrome lokal, sudah dikembalikan ke Rp29.000. Family Rp49.000. Lihat docs/harga-paket.md. Tidak ada dashboard, transaksi live, deploy produksi atau konfigurasi Firebase.

**Sub-Task 45, 23 Desember 2026 WIB.** Label paket Akun dan nama aplikasi di notifikasi sudah diperbaiki. API dev port 3999 dan Parent emulator diperbarui. Akun uji kembali Gratis. Vivo tidak terlihat di ADB saat pengujian. Pemilik menunda Firebase. Pertanyaan tentang harga dan promo dijawab tanpa mengubah harga atau alur transaksi.

**Sub-Task 44, 23 Desember 2026 WIB.** Uji Premium sementara berhasil melalui polling dari emulator ke Vivo. Paket Gratis, izin Kalkulator dan jadwal Rabu 06.00–23.59 (60 menit) sudah dipulihkan. Bonus uji 15 menit tetap berlaku sampai pergantian hari WIB. Kedua app di Beranda, sisa 55 menit saat pengecekan. Tab Akun sempat menampilkan Premium setelah perubahan DB langsung hingga Parent dibuka ulang. Lihat plan 44. Tidak ada perubahan kode, transaksi atau pengujian FCM.

**Sub-Task 43, 23 Desember 2026 WIB.** Antrean laporan pulih otomatis setelah reverse 3999 Vivo dipasang kembali. 1.084 catatan terkirim sekitar 25 detik setelah tersambung. Total hari ini 1.203 detik di Vivo dan API. Parent emulator menampilkan pemakaian 20 menit dan sisa 40 menit sesuai Vivo. Beranda Parent sudah mengambil ulang setiap 30 detik saat aktif. APK debug terbaru kedua perangkat cocok dengan build, 85 + 47 tes lulus. API dev, emulator dan kedua container tetap aktif saat pengujian selesai. Konfirmasi lagi koneksi ketika melanjutkan. Belum ada deduplikasi server jika respons hilang setelah penyimpanan.

**Uji 23 Desember 2026 WIB, setelah jeda.** Parent aktif di emulator API 37, Launcher terbaru terpasang di Vivo V2248 via USB dan menjadi Home default, mode dasar. Izin USB Linux sementara sampai kabel dicabut. API dev dan dua container aktif saat uji, reverse 3999 kedua perangkat teruji. Akun FREE, pairing lama. Batas Kalkulator berhasil diuji dan dikembalikan. Laporan Parent kosong saat Vivo mencatat 20 menit. Periksa pemulihan UsageSyncWorker setelah offline, detail di plan 42. Tidak mengubah PIN atau paket.

**Jeda 23 Desember 2026 WIB.** Pemilik meminta lanjut besok. Perubahan tersimpan lokal, belum di-commit. Sub-Task 42 lulus 80 tes API, 46 Parent dan 82 Launcher. Lint Parent 0 error, 8 peringatan. APK Parent terbaru terpasang di Vivo V2248 dan SHA256 cocok. Layar terakhir pratinjau notifikasi dengan data contoh. MainActivity terakhir menampilkan login. Perbaikan FCM Launcher sudah dikompilasi dan diuji lewat unit test, belum dipasang di HP anak.

Saat lanjut, cek ulang ADB nirkabel, reverse port 3999 dan API dev. Prioritas berikutnya uji dua HP dengan akun nyata. Konfigurasi Firebase kedua app dan backend belum tersedia. QRIS masih sandbox. Uji transaksi live menunggu persetujuan pemilik.

**Sub-Task 42.** Batas per aplikasi, waktu tambahan terkonfirmasi, ikon laporan dan notifikasi akun tersedia. Migrasi notifikasi diterapkan ke DB lokal. API dev di port 3999. Uji perangkat menggunakan pratinjau di Vivo. Pengujian produksi dan dua HP masih terbuka.

**Sub-Task 41.** Kana Parent memakai skala lebih ringkas dan menu bawah navy mengambang. Build debug dengan 46 tes lulus dan keempat tab ditinjau di Vivo menggunakan data contoh.

**2026-12-22, Sub-Task 40.** Delapan layar Kana Parent mengikuti [referensi dan ilustrasi login baru](docs/design/parent-app-polish.md). Build debug berhasil. Sebanyak 46 unit test dan lint lulus sebelum penyesuaian akhir waktu pembaruan Beranda dan pilihan daftar aplikasi laporan. APK terpasang lewat ADB nirkabel di Vivo V2248. Checksum cocok dan delapan layar diuji memakai data contoh.

**2026-12-22, Sub-Task 36.** [Landing page Kids Launcher](apps/landing/index.html) mencakup masalah yang dihadapi orang tua, studi kasus fiktif pengaturan hari sekolah dan akhir pekan, cara pemasangan, dan FAQ. Rujukan konteksnya UNICEF Indonesia dan American Academy of Pediatrics. Pemilik meminta tampilan Android asli dengan data baru yang fiktif. Aset pratinjau berasal dari tiga render Compose di Vivo, dua mode beranda anak dan satu dasbor orang tua, dengan profil fiktif Nara dari APK pratinjau terpisah. Ambil gambar dari jendela aplikasi agar notifikasi perangkat tidak ikut. Chrome memuat aset lokal dan lulus pemeriksaan tampilan pada lebar 320–1440 piksel. Tombol Google Play menunggu URL resmi. [Dokumentasi pratinjau, aset, dan rujukan](apps/landing/README.md).

**2026-12-03 — Sub-Task 30 Parent App:** Laporan kini memilih perangkat di tab dan memuat ulang saat dibuka; request lama dibatalkan saat perangkat/rentang berganti. Teks sinkronisasi whitelist, daftar aplikasi dan jadwal menjelaskan jeda penerapan di HP anak. Kartu perangkat naik ke awal Beranda; label aplikasi terlama dan navigasi bawah diperjelas. Pembayaran menampilkan jumlah dari server sebelum WebView, hanya menerima URL awal host Midtrans HTTPS, menolak HTTP dan skema eksternal yang tidak dikenal. Token Parent dienkripsi dengan Android Keystore dan sesi lama dimigrasikan tanpa reset. Build debug/release + 44 tes + lintDebug lulus (15 warning, nol error); APK debug dipasang `-r` ke Vivo USB `10DD650E990001K`, checksum lokal/terpasang `83ea36e30d905d44a1cef5681955d5c807508358d3a7d918db6a484b4eda5f14`. MainActivity berjalan; DataStore memiliki dua token format terenkripsi, tanpa penanda JWT lama. Setelah pemilik membuka lockscreen, fixture Beranda/Laporan dua anak ditinjau di Vivo; menu Bilal/Salsa dan font scale 1,5× terbaca. Screenshot contoh di docs/design/screenshots/parent-improvements/. App dikembalikan ke MainActivity. Pembayaran Midtrans nyata, pemilih multi-perangkat nyata, dan sinkronisasi dua HP belum diuji pada sesi ini. Tidak menjalankan backend/container, mengubah pairing/PIN/whitelist, atau reset data. Rincian di plan Sub-Task 30.

**Sesi aktif 2026-11-12 — Sub-Task 29 (uji fisik belum lengkap):** pemilik ingin menjual aplikasi lintas OEM dan meminta audit/perbaikan enforcement. ADB Wi-Fi: Xiaomi `172.16.17.113:5555`, Vivo `172.16.17.117:5555` (cek ulang IP). Reverse 3999 dan dua container dev/API aktif, log `/tmp/kids-api-wifi.log`. Akar kegagalan terbukti: MIUI menolak startActivity Home dari service walau Usage Access/Home benar. Ditambahkan AppProtectionService Accessibility opt-in (tanpa isi window/teks/notifikasi), disclosure + mode dasar, detektor Activity dan laporan nonblocking. Pemilik mengaktifkan izin lewat UI. Build debug/release + 76 tes nol gagal + lintDebug lolos (65 warning, nol error); APK final Xiaomi `-r` Success/checksum cocok `af738f2b6f6a38bc3da554058fea1220b3277af7444704c7d7983c5327016734`. Final Settings 3/3 kembali Home 0,72–0,99 dtk, game whitelist tetap terbuka; offline sementara/deep link Settings lolos. WhatsApp explicit Main benar-benar terbuka lalu ditarik Home; **ketukan notifikasi WhatsApp belum diuji**. Uji force-stop mematikan Accessibility dan menghapus enabled service di Xiaomi; pemilik sudah mengaktifkan ulang dan layanan bound kembali, termasuk sesudah update final. Jangan mengaktifkan izin via ADB atau menjanjikan anti-force-stop. Belum reboot/low-memory kill/multi-OEM/kloning/split-screen/PiP/darurat fisik. Vivo tetap Parent; PIN/pairing/whitelist tidak diubah. Rincian, matriks QA, blocker rilis SDK/billing/izin dan rancangan Device Owner: `docs/enforcement-release-audit.md`; smoke test `scripts/audit-enforcement.py`. Tidak publish/deploy/reset. APK release masih endpoint dev dan bukan artefak distribusi yang disetujui.

**Penilaian terbaru pemilik:** setelah Sub-Task 29, hasil sementara dinilai “cukup bagus” dan pemilik meminta update MD. Catat sebagai penerimaan sementara, bukan konfirmasi spesifik ketukan notifikasi WhatsApp, kelulusan semua OEM, atau izin rilis. Tidak melanjutkan uji perangkat/perubahan fitur dalam giliran pembaruan dokumen ini.

**Riwayat sebelumnya — Sub-Task 28:** PIN orang tua benar membuka pilihan launcher default (ACTION_HOME_SETTINGS), fallback Settings. Build + 67 tes Anak lolos, APK terpasang Xiaomi/checksum cocok; Home default Xiaomi terverifikasi Kids Launcher. Alur PIN fisik belum diuji agent. Integrasi menyeluruh Sub-Task 22 tetap terbuka.

Ringkasan sesi: daftar aplikasi dinamis (23), sinkronisasi konfigurasi aktif (24), identitas visual bersama (25), aktivasi Premium dev atas permintaan pemilik, dan perbaikan parsing command (26). Detail tiap pekerjaan ada di bawah. Ini hasil pemeriksaan sesi terakhir, bukan jaminan perangkat/API masih tersambung pada sesi berikutnya.

Pemilik menilai UI awal terlalu sederhana. Urutan referensi desain:

1. UI kategori sederhana dengan emoji → dinilai kurang menarik.
2. Referensi Thinkeo → sempat diterapkan tema pastel lebih colorful.
3. Referensi “Hi Buddy!” berwarna biru gelap → **arah aktif sekarang: petualangan malam**.

Jangan mengembalikan tema pastel berdasarkan catatan lama. Catatan awal di `AGENT.md`/plan masih mengandung riwayat yang sudah digantikan revisi terbaru.

### Desain aktif — revisi Sub-Task 25

- Acuan terbaru: logo rumah-bintang, Nunito, warna oranye #FF890A / navy #243957 / krem #FFF4E5 dan komponen bersama di `packages/shared/android-shared`. Label instalasi Kids Launcher Anak / Kids Launcher Orang Tua.
- Astronot editorial aktif: `brand_astronaut_editorial.png`, menggantikan 3D. Parent tetap ilustrasi keluarga editorial. Header/peran, pairing dan onboarding konsisten; suasana Anak malam, Orang Tua terang.
- Pairing/PIN/auth/pilihan pengguna tetap dipertahankan. Screenshot baru: `docs/design/screenshots/shared-brand/`. Setup ditinjau lewat fixture debug, bukan reset perangkat.
- Grid Home satu kolom untuk ruang efektif kecil/font besar; font grafik Parent juga mengikuti Nunito.

Riwayat revisi sebelumnya (detail 3D/warna lama di bawah sudah digantikan):

- Latar slate navy, awan, bintang, dan siluet bukit.
- Judul kuning hangat, tombol oranye, kartu kategori bernuansa biru.
- Maskot astronot 3D di Home. Revisi terakhir pemilik 2026-11-11: avatar beruang dan header terpisah dihapus. Satu blok di samping astronot berisi judul “Halo, [nama]!” dan teks pendamping “Mau main apa hari ini?”. Teks “Dunia seru menunggumu” dan “Belajar, bermain, dan temukan hal baru” dihapus untuk menyederhanakan bagian atas.
- Revisi sapaan/avatar lolos `assembleDebug --offline` dan dipasang via ADB `install --no-streaming -r` (Success); HomeActivity dibuka dengan Status: ok. Unit test tidak diulang untuk perubahan teks/layout ini.
- Revisi judul disatukan juga lolos build. ADB sempat terputus dan percobaan install ulang ditolak karena verifikasi Google Play timeout 5 detik (bukan dialog izin USB). Pemeriksaan SHA256 memastikan APK terpasang identik dengan build terakhir; HomeActivity berhasil dibuka. Jangan menyimpulkan install gagal hanya dari percobaan ulang bila koneksi putus pada percobaan awal; cocokkan APK terpasang.
- Font Nunito; kartu kategori dua kolom pada HP dan tiga pada lebar >=600dp.
- Seluruh Home dapat digulir. Kondisi loading dan whitelist kosong dibedakan.
- Tap kategori membuka daftar aplikasi; tombol panah kembali ke kategori. Back sistem tetap diblokir sesuai desain enforcement.
- Nama aplikasi dapat memakai dua baris. Tombol orang tua memiliki target minimal 48dp; numpad 60dp.
- Tema gelap juga diterapkan pada komponen onboarding, PIN, dialog, indikator waktu, dan layar istirahat.
- Tidak menambah data fiktif seperti badge, streak, atau fitur pelajaran dari referensi.
- Pekerjaan visual ini tidak mengubah backend, Parent App, kontrak API, atau logika enforcement.

### File utama untuk perubahan visual

Semua path Kotlin berikut relatif terhadap `apps/kids-launcher/app/src/main/java/com/kidslaunch/launcher/`:

| File | Peran |
| --- | --- |
| `ui/home/HomeScreen.kt` | Header, hero astronot, kategori, daftar aplikasi, loading/empty state |
| `ui/home/AppGridItem.kt` | Ikon terpasang via PackageManager, fallback URL, nama aplikasi |
| `ui/home/ScreenTimeBar.kt` | Sisa waktu dan indikator hijau/kuning/merah |
| `ui/home/HomePreviews.kt` | Preview HP 320dp, HP 393dp, tablet, dan kondisi kosong |
| `ui/components/KidsDesignSystem.kt` | Backdrop, kartu, tombol, field, ilustrasi Canvas |
| `ui/components/PinNumpad.kt` | Tombol PIN dan indikator input |
| `ui/theme/KidsTheme.kt` | Dark color scheme dan palet |
| `ui/pairing/`, `ui/setup/`, `ui/unlock/`, `ui/lock/` | Onboarding, izin, dialog, layar istirahat |
| `ui/KidsNavHost.kt` | Routing dan tombol orang tua |

### Aset dan bukti visual

- Aset **aktif**: `apps/kids-launcher/app/src/main/res/drawable-nodpi/brand_astronaut_editorial.png`; dibuat dengan imagegen bawaan. Prompt/provenance dan token desain: `docs/design/shared-brand.md`.
- Parent: `apps/parent-app/app/src/main/res/drawable-nodpi/family_reading_orange.png`.
- Bukti terbaru kedua Home: `docs/design/screenshots/shared-brand/comparison.jpg`; screenshot `child-actual.png` / `parent-actual.png` memakai aplikasi normal. Screenshot lain pada folder itu adalah fixture debug untuk peninjauan visual.
- Logo/ikon adalah vector native di resource android-shared; tidak dibuat dengan imagegen.

Riwayat aset malam sebelum Sub-Task 25:

- Aset lama (tidak lagi dirujuk UI aktif): `apps/kids-launcher/app/src/main/res/drawable-nodpi/night_astronaut.png`.
- Dibuat dengan skill imagegen memakai tool built-in; gambar transparan dibundel lokal, bukan dimuat dari layanan eksternal saat runtime.
- Prompt final dan provenance: `docs/design/night-theme-assets.md`.
- Screenshot Home di Vivo: `docs/design/screenshots/kids-night-home.png`.
- Screenshot kategori Belajar: `docs/design/screenshots/kids-night-category.png`.
- Screenshot kategori diambil sebelum koreksi terakhir warna panah kembali; APK terakhir sudah memuat koreksi panah menjadi terang.
- Preview Compose membantu peninjauan, tetapi keberadaan preview tidak membuktikan hasil render.

## Pengerjaan Parent App terbaru

Status aktif setelah Sub-Task 25/26: Parent memakai tinta/dock navy bersama, aksen oranye, latar terang/krem, Nunito termasuk label grafik, logo rumah-bintang dan role Orang Tua. Header, login/register serta pairing mengikuti identitas bersama; komposisi keluarga/editorial tetap dipertahankan. Backend nyata sudah tersambung pada sesi uji, akun Premium dev aktif, kontrol kunci/buka kunci berhasil. Catatan praintegrasi di bawah adalah riwayat, bukan kendala aktif.

### Referensi baru pemilik (revisi lanjutan 2026-11-11)

- Pemilik menilai revisi pertama cukup baik tetapi masih terlalu sederhana; mengirim contoh aplikasi keluarga beraksen oranye dengan ilustrasi editorial dan dock hitam. Referensi disimpan di `docs/design/references/parent-family-reference.png`.
- Arah aktif: putih hangat/krem/oranye dan teks ink; menggantikan navy/teal. Kalender minggu hanya penanda tanggal hari ini, bukan filter historis interaktif. Tidak menambahkan task, reward, streak atau data palsu ke aplikasi normal.
- `ui/common/ParentNavigationBar.kt` dipakai bersama oleh navigasi nyata dan harness debug. Tombol plus tengah membuka route Pairing yang sudah ada. Akses cepat Beranda membuka daftar perangkat dan laporan yang sudah ada.
- Ilustrasi keluarga dibuat dengan imagegen bawaan dan dibundel lokal: `drawable-nodpi/family_reading_orange.png`. Prompt/provenance di `docs/design/parent-orange-assets.md`.
- Pengujian navigasi fixture: plus dock membuka Pairing, akses cepat laporan bisa ditemukan setelah scroll dan membuka laporan. MainActivity normal dibuka dengan Status: ok dan header baru terverifikasi; tidak ada crash Parent App pada buffer yang diperiksa. Sesi diakhiri di pratinjau Beranda oranye dengan data contoh.
- Screenshot revisi oranye memakai folder `docs/design/screenshots/parent-orange/`; screenshot `parent/` adalah revisi navy/teal. Build final + 41 test lolos dan berhasil terpasang (Success); SHA256 APK terpasang cocok dengan build final. CTA hitam/label kontras, warna chart/switch eksplisit, format tanggal lintas bulan serta banner responsif 320dp sudah masuk versi final. Sempat ada penolakan verifikasi Google Play timeout 5 detik pada percobaan sebelumnya, kemudian pemasangan build final berhasil tanpa mengubah pengaturan verifikasi. Jadi kendala pemasangan tersebut tidak lagi aktif.


- Pemilik meminta pindah ke Parent App dan merapikan tampilan agar tidak seperti prototype. Implementasi Sub-Task 19 memakai Kotlin/Compose native; tidak mengubah Kids Launcher atau backend.
- Arah aktif terbaru mengikuti referensi aplikasi keluarga dari pemilik: oranye/krem/ink, ilustrasi keluarga hand-drawn, dock navigasi hitam dengan tombol tambah di tengah, strip minggu berjalan, kartu pemakaian terpakai/tersisa, profil terpusat. Menggantikan tema navy/teal sebelumnya. Komponen bersama `ui/common/ParentComponents.kt`, top bar/insets diperbaiki, nav Beranda/Anak/Laporan/Akun. Detail anak kini ringkasan + baris pengaturan, bukan empat tab navigasi perantara.
- Kartu anak menampilkan inisial dan waktu sinkron; jangan menyebut status online real-time. Progress menunjukkan waktu terpakai, bukan sisa, dan titik stop indicator dihapus.
- Jadwal, whitelist, pengaturan, login/register, pairing, tambah aplikasi, kontrol/paywall dan langganan diperbarui. Metadata nama perangkat ditambahkan ke state laporan; kontrak API/logika enforcement tidak berubah.
- Kids Launcher di-force-stop sementara untuk peninjauan Parent App di Vivo yang sama. Jangan menganggap pengujian ini pairing end-to-end dua perangkat.
- Backend tidak tersambung saat membuka Parent App lama. Source set debug memiliki `ParentUiReviewActivity` untuk render data contoh tanpa mengakses akun/jaringan atau mengirim command; tidak dimasukkan release.
- Sesi diakhiri dengan `ParentUiReviewActivity` menampilkan Beranda contoh di HP untuk penilaian desain. Aplikasi normal `MainActivity` juga dibuka dan navigasi/kondisi offline baru diverifikasi; backend tetap tidak dijalankan. Tidak ada entri crash Parent App dalam buffer yang diperiksa.
- Build final dan 41 unit test lolos, APK final terpasang via ADB (Success); SHA256 terpasang cocok dengan build terakhir. Layar utama, grafik, formulir, paywall dan dialog ditinjau di HP lewat fixture; viewport 320dp/font 130% juga diperiksa tanpa mengubah setting HP. Screenshot dan batasan di `docs/design/parent-app-polish.md`. Persetujuan pemilik dan uji API sungguhan tetap terbuka.

## Integrasi dua HP — sesi terbaru

- Pemilik meminta mengintegrasikan launcher dengan Parent App dan memasang launcher di Xiaomi yang baru tersambung.
- Vivo V2248 (`10DD650E990001K`) untuk Parent App. Xiaomi M2101K7BNY/rosemary, Android 13 (`H6RW8PFIS8DU7D99`) untuk Kids Launcher. Selalu pilih serial eksplisit; jangan memasang launcher baru ke Vivo untuk tugas ini.
- APK Kids Launcher yang akan dipakai: `apps/kids-launcher/app/build/outputs/apk/debug/app-debug.apk`; endpoint kedua APK terverifikasi `http://localhost:3999/`.
- Container dev `kl_dev_pg` dan `kl_dev_redis` dinyalakan sesuai izin dev yang sudah ada; binding localhost 5544/6390 diperiksa. Migrasi: tidak ada yang pending. Nest build berhasil.
- API dev dijalankan pada port 3999 mengikuti konfigurasi uji di AGENT.md bagian 14. Health endpoint mengembalikan status ok. Jangan mengklaim koneksi kedua aplikasi sudah teruji hanya dari health check host.
- `adb reverse tcp:3999 tcp:3999` diterapkan ke kedua serial. Mapping sempat hilang sekali dan dipasang ulang; cek `adb -s SERIAL reverse --list` jika aplikasi gagal terhubung.
- Parent App normal (`MainActivity`, bukan `ParentUiReviewActivity`) dibuka di Vivo. Sesi lama tidak diterima. Akun uji baru `xiaomi.uji.20261111@test.id` dibuat melalui endpoint register biasa (FREE, belum ada perangkat). Atas perintah pemilik, login diisi lewat UI asli dan berhasil; dashboard normal serta empty state perangkat terverifikasi. Jangan menyimpan password/token di catatan atau menyuntikkan data autentikasi ke DataStore.
- Pemasangan ADB Xiaomi sempat berulang kali ditolak MIUI dengan `INSTALL_FAILED_USER_RESTRICTED: Install canceled by user`. Setelah pemilik kembali mengizinkan, instalasi streamed dengan installer identity shell (`adb install -r -i com.android.shell ...`) berhasil (Success). `pm path` dan SHA256 mengonfirmasi APK terpasang sama dengan build Kids Launcher terbaru. HomeActivity terbuka (Status: ok) dan proses launcher aktif. Kendala instalasi sudah teratasi; jangan mengulang catatan lama sebagai status aktif.
- Alternatif konkret: APK disalin ke Xiaomi `/sdcard/Download/KidsLauncher-session-20261111-2245.apk`. MediaStore URI file: `content://media/external/file/1000254575`. Intent file:// tidak bisa di-resolve; intent content:// membuka InstallStart (Status ok), tetapi belum menghasilkan instalasi. Pemilik diminta membuka APK dari Download dan menyetujui pemasangan di HP.
- Xiaomi tersambung kembali dan launcher berhasil dipasang/dibuka. Parent App Vivo sudah login. Tombol tambah ditekan di Parent App normal dan kode pairing nyata berhasil dihasilkan (TTL 10 menit; jangan simpan kode kedaluwarsa di catatan). Pemilik perlu memasukkan kode pada Xiaomi, memilih PIN sendiri, dan memberi izin Usage Access. Input sentuhan ADB Xiaomi dibatasi (`INJECT_EVENTS` ditolak), jadi langkah interaktif dilakukan langsung di HP; jangan mengaktifkan pengaturan keamanan tambahan secara otomatis. Pairing kini sudah terkonfirmasi pada Sub-Task 23 melalui upload inventory perangkat Bilal. Setup PIN/Usage Access/Home default serta enforcement, usage dan command belum diaudit menyeluruh pada pasangan dua HP ini. Jangan menebak/mengubah PIN, menghapus pairing lama, atau menaikkan tier untuk melewati batas perangkat; jika batas tier tercapai, jelaskan lalu minta pilihan pemilik.
- API dan dua container dev dibiarkan hidup untuk melanjutkan integrasi. Jangan menyentuh container proyek lain.

## Daftar aplikasi dinamis — Sub-Task 23

- Permintaan pemilik: ganti daftar saran statis Parent App dengan aplikasi nyata dari HP anak. Implementasi selesai; detail di `docs/installed-apps-sync.md`.
- API baru: PUT `/device/installed-apps` (device JWT), GET `/devices/:deviceId/installed-apps` (parent JWT + ownership). Snapshot JSON dan timestamp pada ChildDevice, migrasi additive diterapkan. Whitelist/PIN/pairing lama tidak dihapus.
- Kids Launcher mengirim launchable apps unik, mengecualikan aplikasi HOME dan launcher sendiri. Sync setelah pairing/resume/package changes/self-update + ConfigSyncWorker periodik. Tetap mengikuti batas Android/network/retry.
- Parent App menghapus `SUGGESTED_APPS` dan form input package manual. Layar tambah memakai snapshot perangkat yang dipilih, waktu sync, pencarian, Perbarui, dan state belum sinkron/kosong/semua dipilih. Refresh tampilan 15 detik; Perbarui mengambil snapshot server, tidak memaksa scan jarak jauh.
- Kedua APK terbaru dipasang dengan `-r` di Xiaomi/Vivo (Success). Launcher Xiaomi berhasil PUT inventory (200, worker SUCCESS). Perangkat sudah benar-benar pairing sebagai Bilal. Snapshot 121 package unik cocok dengan PackageManager; HOME dikecualikan. Parent App normal (bukan fixture) menampilkan 121 app, 0 dipilih dan status sync; pencarian kalkulator nyata diperiksa.
- Validasi: backend build + 71 Jest test, 26 cek HTTP/DB (akun uji sementara dibersihkan), Kids build + 61 test, Parent build + 41 test lolos. Belum uji install/uninstall tambahan fisik atau retry offline; jangan mengklaim keduanya sudah diuji. Tidak mengubah pilihan whitelist pengguna selama verifikasi.
- API sekarang berjalan dari build baru, log sesi di `/tmp/kids-api-inventory.log`, port 3999. Container dev tetap aktif. Jangan memakai PID API lama 43605 yang sudah dihentikan untuk restart; periksa PID/cwd aktual jika perlu.
- Ikon antarperangkat belum diunggah; Parent memakai inisial. Tidak menyimpan daftar aplikasi pribadi lengkap di dokumentasi.

## Perbaikan konfigurasi launcher — Sub-Task 24

- Pemilik melaporkan pilihan Parent App belum muncul. Backend sudah menyimpan pilihan, tetapi Xiaomi sempat terputus USB; APK memakai localhost:3999 via reverse. Selain itu versi sebelumnya mengandalkan init HomeViewModel dan worker 15 menit.
- Setelah Xiaomi tersambung lagi, reverse dipulihkan. Kode sekarang refresh saat resume dan HOME intent singleTask, serta sesudah polling command pada service 30 detik. Refresh diserialkan Mutex, request gagal/respons null tidak menghapus cache.
- Home mendapat status error/retry nyata dari repository, bukan timer UI. Tidak ada perubahan desain besar, pairing, PIN atau pilihan whitelist pengguna.
- Build final + 61 unit test lolos, APK dipasang (Success) dan SHA256 terpasang cocok. Uji HP: cache bertahan saat reverse dilepas, warning muncul; reverse dipulihkan dan HOME intent menghapus warning. Respons GET /device/apps bertambah pada observasi 33 detik tanpa membuka ulang Activity (polling berjalan).
- Pemilik mengubah pilihan selama sesi: pengecekan terakhir tiga entri whitelist, dua aktif; Home Xiaomi menampilkan dua aplikasi, tanpa warning. Penghapusan/nonaktif oleh pemilik sudah terbaca; agent tidak mengubahnya.
- Untuk mengganti aplikasi pada FREE, hapus entri (geser kiri pada daftar App yang diizinkan, lalu konfirmasi). Menonaktifkan switch tetap memakai satu dari lima slot. Jangan menyebut limit sebagai lima app aktif.
- Selama backend lokal/localhost masih digunakan, Xiaomi dan Vivo perlu USB + reverse aktif. Tidak mengubah alamat backend ke LAN/hosting dalam pekerjaan ini.
- Detail dan hasil: `docs/launcher-config-sync.md`. Sub-Task 24 selesai; uji offline tidak mengubah konfigurasi keamanan/PIN. Endpoint backend dan Parent App tidak diubah pada perbaikan ini.

## Validasi terakhir

Pada 2026-11-11, setelah Sub-Task 26:

- Gradle `assembleDebug testDebugUnitTest --offline` berhasil pada kedua app: **63 tes Kids Launcher + 43 tes Parent = 106**, nol gagal/error. Empat tes baru mencakup LOCK_NOW/UNLOCK dengan payload null dan antrean campuran null/objek.
- Kedua APK dipasang `-r -i com.android.shell` (Success); SHA256 terpasang cocok dengan build final. Data, PIN dan pairing tidak direset.
- Home nyata kedua app ditinjau setelah penyamaan identitas. Setup Anak (pairing, PIN, Usage Access, bedtime, over) dan Parent (dashboard, login, pairing, brand, report) ditinjau melalui fixture debug, bukan menjalankan setup ulang pada akun pengguna.
- Viewport 320dp/font 130% Home dan pairing ditinjau; grid Anak diperbaiki menjadi satu kolom pada ruang efektif kecil/font besar.
- Kunci pengguna yang tertunda menjadi EXECUTED, Xiaomi masuk layar istirahat. Buka kunci melalui UI Parent normal juga EXECUTED; Xiaomi kembali ke “Halo, Bilal!”. Parent membaca riwayat campuran tanpa error parsing.
- Tidak ada baris AndroidRuntime error pada PID aktif kedua app yang diperiksa; ini bukan bukti seluruh aplikasi bebas bug.
- Backend terakhir diuji pada Sub-Task 23: build + 71 Jest test dan 26 cek HTTP/DB. Tidak diulang untuk perubahan Android pada Sub-Task 25/26.
- Belum diverifikasi: FCM sungguhan, pembayaran Midtrans, seluruh enforcement/reboot/lockout, landscape/tablet fisik, serta skenario background/offline kontrol jarak jauh menyeluruh. Penilaian akhir desain bersama oleh pemilik tetap terpisah dari build/test.

## Build dan pemasangan

Jalankan dari root proyek. Toolchain yang sudah tersedia:

```bash
JAVA_HOME=/home/husen/Android/jdk \
ANDROID_HOME=/home/husen/Android/Sdk \
apps/kids-launcher/gradlew \
  -p apps/kids-launcher assembleDebug testDebugUnitTest \
  --offline --no-daemon --console=plain
```

APK: `apps/kids-launcher/app/build/outputs/apk/debug/app-debug.apk`.

Perangkat aktif sesi terakhir: **Xiaomi untuk Anak**, **Vivo untuk Orang Tua**. Selalu jalankan `adb devices -l` dan pilih serial eksplisit. Jangan mengikuti contoh pemasangan launcher ke Vivo pada riwayat lama.

```bash
/home/husen/Android/Sdk/platform-tools/adb devices -l
/home/husen/Android/Sdk/platform-tools/adb -s H6RW8PFIS8DU7D99 install -r -i com.android.shell \
  apps/kids-launcher/app/build/outputs/apk/debug/app-debug.apk
/home/husen/Android/Sdk/platform-tools/adb -s 10DD650E990001K install -r -i com.android.shell \
  apps/parent-app/app/build/outputs/apk/debug/app-debug.apk
/home/husen/Android/Sdk/platform-tools/adb -s H6RW8PFIS8DU7D99 reverse tcp:3999 tcp:3999
/home/husen/Android/Sdk/platform-tools/adb -s 10DD650E990001K reverse tcp:3999 tcp:3999
/home/husen/Android/Sdk/platform-tools/adb -s H6RW8PFIS8DU7D99 shell am start -W \
  -n com.kidslaunch.launcher/.ui.HomeActivity
/home/husen/Android/Sdk/platform-tools/adb -s 10DD650E990001K shell am start -W \
  -n com.kidslaunch.parent/.MainActivity
```

Untuk Parent, ganti `-p apps/kids-launcher` pada perintah Gradle menjadi `-p apps/parent-app`; APK ada di `apps/parent-app/app/build/outputs/apk/debug/app-debug.apk`. Jalankan build kedua app berurutan karena output modul android-shared dipakai bersama. Pernah ada output incremental shared yang stale (`class already exists`) saat berpindah build app; bersihkan hanya output generated terkait bila error itu benar-benar muncul, lalu ulang build, bukan source/data pengguna.

Gunakan `exec-out screencap -p` untuk screenshot. Hindari mengambil/menyimpan layar di luar aplikasi; periksa foreground dan status lock screen terlebih dahulu. Jangan mencoba melewati PIN/pola lock screen. Bila terkunci, minta pemilik membuka HP untuk peninjauan.

### Kendala yang pernah terjadi

- Pada awal sesi, sandbox menghalangi native library/cache/socket Gradle. Batasan lingkungan kemudian dibuka dan build Gradle normal berhasil. **Jangan menganggap masalah ini masih aktif**; lihat izin dan error aktual.
- Pemeriksaan alternatif lewat compiler Kotlin + Compose langsung pernah dilakukan, tetapi setelah itu build dan tes Gradle penuh sudah berhasil. Untuk validasi berikutnya, utamakan Gradle.
- Cache salinan sementara `/tmp/kids-gradle-home` sudah dihapus; tidak perlu dibuat lagi tanpa alasan.
- HP pernah terlihat di `lsusb` sebagai Vivo/MTP tetapi kosong di `adb devices`. Setelah USB debugging diaktifkan/disetujui pemilik, ADB mendeteksi perangkat. USB tersambung belum tentu ADB siap.
- Screenshot hitam pernah terjadi karena layar HP mati; setelah dibangunkan sempat tampil lock screen. Jangan menyebutnya sebagai render launcher gagal tanpa memeriksa kondisi perangkat.

## Konteks teknis yang harus dipertahankan

- Dua jenis autentikasi: JWT orang tua vs JWT device. Endpoint launcher umumnya `/device/...`; endpoint pengelolaan orang tua `/devices/:id/...`.
- Response API dibungkus `{success, data, message}`.
- Perhitungan hari mengikuti WIB/Asia Jakarta.
- PIN orang tua enam digit, hash PBKDF2-HMAC-SHA256, disimpan lokal. Lockout tiga kesalahan berlangsung satu menit.
- Screen pinning sudah dilepas di Sub-Task 17; jangan menambahkan kembali `startLockTask()` hanya untuk perubahan tampilan.
- `UsageTrackingService` menarik pulang aplikasi yang tidak diizinkan/terkunci. Kiosk keras Device Owner belum diimplementasikan.
- Kategori sekarang ditebak otomatis lokal. Pilihan orang tua (Sub-Task 32) menimpa tebakan.
- WorkManager sync periodik 15 menit; catatan lama yang menyebut lima menit tidak menggambarkan implementasi.
- FCM sungguhan, pembayaran SumoPod asli, enkripsi token lokal, dan enforcement limit per aplikasi masih memiliki catatan keterbatasan di `AGENT.md`; jangan mengklaim sudah diverifikasi dalam pekerjaan UI ini.

## Pekerjaan terbuka

### Riwayat sesi ADB awal 2026-11-11 (sebelum integrasi dua HP)

- Pemilik meminta membuka Home sementara karena jatah layar 60 menit hari Rabu habis. Ditambahkan 1440 menit lokal untuk tanggal 2026-11-11; otomatis tidak berlaku pada hari WIB berikutnya. Jadwal, PIN, pairing dan riwayat usage dipertahankan.
- Penulisan awal tambahan waktu memakai field protobuf angka yang salah dan menyebabkan `CorruptionException: Value not set`. Dipulihkan dari cadangan asli dengan encoding integer DataStore yang benar (field 3), lalu launcher dibuka ulang. Jangan mengulangi penulisan protobuf tanpa memverifikasi skema.
- Setelah koreksi, proses launcher tetap hidup dan HomeActivity resumed; tidak ada crash baru pada buffer yang diperiksa. Verifikasi visual Home tertahan karena layar HP mati dan keyguard aktif; pemilik perlu membuka kunci HP. Jangan mengklaim Home sudah ditinjau pada sesi ini.

- Sub-Task 18: tindak lanjuti penilaian tema malam, cek seluruh layar dan variasi ukuran/font, serta verifikasi fungsi orang tua setelah perubahan visual.
- Sub-Task 17: masih ada pengujian PIN benar → Settings, reboot, dan service dihentikan sistem menurut catatan proyek.
- Sub-Task 19: desain Parent telah ditindaklanjuti melalui referensi keluarga dan Sub-Task 25. API nyata untuk inventory, whitelist dan kunci/buka kunci sudah diperiksa pada pekerjaan berikutnya; audit integrasi lengkap Sub-Task 22 serta persetujuan desain akhir tetap terpisah. Riwayat: `docs/design/parent-app-polish.md`.

Jangan menandai sub-task selesai hanya karena APK berhasil dibuat atau dipasang.

## Akses Premium dev — permintaan pemilik setelah Sub-Task 25

- Atas permintaan eksplisit untuk mencoba kontrol jarak jauh, akun uji `xiaomi.uji.20261111@test.id` pada database lokal kl_dev_pg dinaikkan FREE → PREMIUM selama 30 hari, berakhir 2026-12-11 16:44 UTC (23:44 WIB).
- Hanya kolom tier/expiry/updatedAt user dev yang diubah; tidak membuat transaksi pembayaran fiktif, tidak mengubah kode tier guard, PIN, pairing atau whitelist.
- Parent App normal dibuka ulang; layar Akun menampilkan Paket Premium. Kontrol jarak jauh perangkat Bilal dibuka untuk pengujian pemilik. Pada tahap aktivasi tier belum mengirim command; kemudian Sub-Task 26 menguji Buka kunci melalui UI normal setelah perintah kunci pengguna berhasil diproses.
- API masih localhost:3999 melalui USB reverse, polling launcher sekitar 30 detik; FCM belum dikonfigurasi.

## Perbaikan kontrol jarak jauh — Sub-Task 26

- Pemilik melaporkan error kunci HP. Parent UI menunjukkan Gson JsonObject vs JsonNull pada payload; LOCK_NOW tersimpan PENDING, SEND_MESSAGE sebelumnya EXECUTED. Kesalahan DTO ada di kedua app sehingga polling Anak juga gagal untuk command null.
- Adapter bersama `shared/json/CommandPayloadAdapter.kt` + @JsonAdapter null-safe pada RemoteCommandDto kedua app. Kontrak API tetap: LOCK_NOW/UNLOCK payload null.
- Build offline + 63 tes Anak dan 43 tes Parent lolos; APK terpasang Xiaomi/Vivo via -r (Success), checksum cocok.
- Command kunci pengguna menjadi EXECUTED, Xiaomi menampilkan Sampai jumpa nanti. Setelah Parent diperbarui, riwayat null/object terbaca tanpa error. Agent menekan Buka kunci melalui UI normal: UNLOCK EXECUTED dan Home Bilal kembali. Tidak mengubah PIN/whitelist/pairing.
- Tidak ada AndroidRuntime error pada PID aktif yang diperiksa. FCM masih tidak aktif; uji melalui polling/USB reverse. Dokumen `docs/remote-command-null-payload.md`. Parent ditinggalkan di kontrol jarak jauh, Xiaomi dalam kondisi terbuka kembali.

## FCM dan waktu respons kontrol — status terakhir

- **Kode FCM sudah ada**, tetapi konfigurasi/push nyata belum aktif atau teruji. Pemilik sudah diberi penjelasan ini; belum meminta pemasangan konfigurasi Firebase.
- Backend: `apps/api/src/notifications/fcm.service.ts` mengirim data command; `commands/commands.service.ts` menyimpan command dan tetap menyediakan polling jika pengiriman gagal. Status DELIVERED bukan bukti eksekusi; EXECUTED berarti ack dari Anak.
- Anak: `apps/kids-launcher/app/src/main/java/com/kidslaunch/launcher/fcm/KidsFcmService.kt` menerima command; pemrosesan juga tersedia melalui polling service. Jangan membuat jalur command terpisah yang melewati idempotensi yang sudah ada.
- Yang dibutuhkan untuk aktivasi: `apps/kids-launcher/app/google-services.json` dari project Firebase yang sesuai dan `FIREBASE_SERVICE_ACCOUNT_JSON` di environment backend. Plugin Google Services launcher diaktifkan kondisional jika file tersedia. Jangan menyimpan kredensial dalam dokumen/source.
- Saat ini fallback `UsageTrackingService` memeriksa command tiap **30 detik**; Parent `RemoteControlScreen` memperbarui status tiap **5 detik**. Dalam koneksi sehat/service aktif, perkiraan respons 1–30 detik dan konfirmasi UI dapat sekitar 35 detik. Bukan batas waktu yang dijamin: USB reverse terputus, jaringan atau pembatasan background dapat menundanya.
- FCM berpotensi mengurangi waktu tunggu polling; kecepatan dalam beberapa detik belum diukur pada proyek ini dan bergantung jaringan/perangkat.

## Peta hasil sesi terbaru

| Pekerjaan | Dokumen detail |
| --- | --- |
| Inventory aplikasi dinamis (23) | `docs/installed-apps-sync.md` |
| Sinkronisasi launcher aktif/cache offline (24) | `docs/launcher-config-sync.md` |
| Identitas bersama, aset dan prompt (25) | `docs/design/shared-brand.md` |
| Payload null command, regresi dan uji HP (26) | `docs/remote-command-null-payload.md` |

Kondisi akhir pengujian: Parent normal di layar kontrol jarak jauh; Xiaomi sudah dibuka kembali. Jumlah aplikasi/kategori dapat berubah karena pemilik melakukan pengaturan sendiri; jangan menganggap hitungan lama sebagai konfigurasi yang harus dipulihkan. Cek koneksi/API dan status aktual sebelum melanjutkan.

## Permintaan Home default — Sub-Task 27 (2026-11-12)

- Pemilik melaporkan Home masih keluar. ADB resolve HOME dan role holder menunjukkan com.miui.home, bukan Kids Launcher. Manifest sudah HOME/DEFAULT, tetapi sebelumnya belum ada permintaan Home pada setup.
- HomeActivity sekarang memakai RoleManager.ROLE_HOME (Android 10+) dan ACTION_HOME_SETTINGS untuk versi lama/fallback. Tombol pada DefaultHomeScreen membuka pemilih, ParentSession sementara mencegah pemilih ditarik pulang service.
- Urutan setup: pairing → PIN → Usage Access → Home default → aturan remote lock/screen-time → Home. Berlaku juga pada perangkat existing; batal/tidak memilih tetap setup. onResume, onNewIntent dan callback memeriksa resolveActivity HOME aktual, bukan RESULT_OK atau flag tersimpan.
- File: ui/setup/DefaultHomeScreen.kt, ui/HomeActivity.kt, ui/KidsRootViewModel.kt (KidsRoute.DEFAULT_HOME + resolveKidsRoute), ui/KidsNavHost.kt. Empat tes routing di DefaultHomeRoutingTest.kt mencakup existing, batal/perubahan default, prioritas setup, serta lock/jadwal tetap berlaku.
- Build offline + 67 tes Kids lolos, APK dipasang -r di Xiaomi (Success), checksum cocok. HomeActivity Status ok, UI normal menampilkan “Jadikan layar utama anak” / “Pilih layar utama”. Tidak ada AndroidRuntime error pada PID aktif yang diperiksa. Parent tetap build terakhir 43 tes; tidak dibangun ulang pada pekerjaan ini.
- Dialog role dan Home Settings tersedia di Xiaomi. Saat verifikasi awal Sub-Task 27 pilihan masih menunggu pemilik; pemeriksaan berikut pada Sub-Task 28 mengonfirmasi HOME telah menjadi com.kidslaunch.launcher/.ui.HomeActivity. Input ADB Xiaomi tetap dibatasi; penggantian melalui UI dilakukan pemilik.
- Tidak mengubah default paksa lewat ADB, pairing/PIN/whitelist atau Device Owner. Default Home bukan jaminan kiosk penuh. Detail `docs/default-home-setup.md`.

## Pemilih launcher setelah PIN — Sub-Task 28 (2026-11-12)

- Permintaan pemilik: sesudah PIN orang tua benar, langsung pilih default launcher. HomeActivity.enterParentMode sekarang membuka Settings.ACTION_HOME_SETTINGS, fallback ACTION_SETTINGS jika Activity tidak tersedia.
- Tetap lewat validasi PIN/lockout yang ada. ParentSession dimulai sebelum membuka sistem, durasi lima menit seperti sebelumnya; tidak menambahkan bypass PIN atau reset/pengubahan data.
- Build assembleDebug + testDebugUnitTest offline berhasil (67 tes, nol gagal/error). APK dipasang -r di Xiaomi Success, checksum cocok, HomeActivity Status ok. Tidak menambah tes yang hanya mencerminkan penggantian intent sederhana.
- Resolve HOME aktual kini com.kidslaunch.launcher/.ui.HomeActivity; pemilik telah memilih Kids Launcher setelah Sub-Task 27. ACTION_HOME_SETTINGS tersedia di Xiaomi melalui PermissionController HomeSettingsActivity. Ini memperbarui status Sub-Task 27 yang sebelumnya masih menunggu pilihan.
- Agent tidak memasukkan/menebak PIN atau mengganti default launcher selama verifikasi ini; alur PIN benar → pemilih dan pilihan launcher bawaan fisik belum ditap oleh agent. Pemilik dapat mencoba Orang tua → PIN → pilih Launcher sistem/launcher bawaan. Jika batal/kembali, Home tetap Kids Launcher.

## Penutupan sesi sebelumnya — 2026-11-12, sampai Sub-Task 28

- Pemilik meminta pembaruan catatan terakhir lalu mengakhiri sesi. Perubahan sampai Sub-Task 28 sudah tercatat.
- Tidak ada perintah mematikan API/container dev atau mengubah pairing/PIN/default launcher saat penutupan; tidak melakukan tindakan tersebut. Periksa ulang keadaan layanan dan perangkat pada sesi berikutnya.

## Checkpoint terbaru — 2026-11-12, setelah Sub-Task 29

- Pemilik menilai hasil sementara cukup bagus dan meminta pembaruan catatan. Implementasi/pemasangan, 76 tes, build debug/release, lint dan uji perangkat parsial tercatat di `docs/enforcement-release-audit.md`, `AGENT.md` dan plan.
- Pengujian ketukan notifikasi WhatsApp, reboot/process death sistem dan lintas OEM tetap terbuka; jangan menganggap penilaian umum sebagai kelulusan kasus-kasus tersebut.
- Kondisi terakhir yang diperiksa: Xiaomi menampilkan Kids Launcher, layanan perlindungan aktif kembali setelah diaktifkan pemilik; Vivo tetap Parent. Backend health OK dan reverse 3999 kedua HP tersedia lewat ADB Wi-Fi. Tidak mematikan API/container, mengubah konfigurasi HP atau menjalankan uji tambahan saat pembaruan catatan ini. Periksa ulang kondisi aktual saat melanjutkan.

## Sambungan ulang Vivo — 2026-11-17

- Atas permintaan pemilik, Vivo V2248 tersambung ADB Wi-Fi di `192.168.1.7:41801`; Parent MainActivity dibuka dengan Status ok.
- Container existing `kl_dev_pg` dan `kl_dev_redis` dinyalakan kembali, tanpa reset data. Prisma migrate deploy: tidak ada migrasi pending; Nest build berhasil.
- API dev port 3999 berjalan, health host status ok; PostgreSQL ready dan Redis PONG. Log `/tmp/kids-api-wifi-20261117.log`.
- Reverse `tcp:3999 tcp:3999` dipasang pada Vivo lewat ADB Wi-Fi; Parent dibuka ulang. Belum memverifikasi request autentikasi/dashboard dari UI. Xiaomi belum disambungkan pada sesi ini.
