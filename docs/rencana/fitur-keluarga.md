# Rencana fitur keluarga Kana

28 Desember 2026 · Rencana fitur keluarga

**Status K10 dan K20** — API misi sudah berjalan di staging. Akses keluarga memakai kode sekali pakai lewat menu berbagi Android yang ditempel di Kana Parent. Lihat [kontrak akses keluarga](../teknis/api.md#akses-keluarga-di-staging). Komi tetap dinonaktifkan. Insight masih direncanakan.

Versi awal memakai `Mission` dan `MissionDay`. Satu status selesai bernilai satu bintang. Bonus disimpan pada kejadian misi, dikirim sebagai total harian lewat pemeriksaan berkala, lalu dijumlahkan dengan menit manual. Tidak ada perintah tambahan per persetujuan. Pengajuan offline memakai ID kejadian dan revisi yang disimpan di DataStore. Konfirmasi penerimaan menit di HP anak belum tersedia. Jadwal bisa dihentikan dan dibuat ulang. Pengeditan langsung dan audit seluruh percobaan belum tersedia.

**Hasil yang dituju** — Orang tua bisa berbagi tanggung jawab, menyepakati kegiatan di luar layar, dan memahami pemakaian HP anak. Anak bisa mengajukan misi selesai dan merawat satu teman virtual tanpa kehilangan hadiah saat beristirahat.

Contoh alur yang harus berhasil saat demo akhir

1. Ayah mengundang Ibu untuk mengelola HP Dika saja. Ibu masuk dengan akunnya sendiri.
2. Ibu membuat misi “Baca buku bersama” untuk hari sekolah. Hadiahnya satu bintang dan lima menit tambahan jika ada jatah harian.
3. Dika mengetuk “Sudah selesai”. Kedua orang tua melihat satu permintaan. Ayah menyetujui. Jika Ibu juga mengetuk tombol, aplikasi menampilkan keputusan Ayah.
4. Dika menerima satu bintang dan satu tambahan waktu. Jika ini bintang ketiga, topi terbuka untuk Kana Pet. Jam tidur dan kunci orang tua tetap berlaku.
5. Di laporan mingguan, orang tua bisa memeriksa angka pemakaian yang mendasari setiap ringkasan. Kana tidak menyimpulkan penyebab perubahan dari jumlah misi.

## Keputusan produk untuk dikonfirmasi sebelum rilis

Angka di bawah adalah usulan awal untuk pengujian. Harga dan manfaat paket yang sudah dijual tetap berlaku.

| Pertanyaan | Usulan untuk versi pertama | Konsekuensi |
|---|---|---|
| Siapa mendapat akses? | Premium dan Family mendapat misi, pet, dan ringkasan mingguan. Family mendapat satu orang tua tambahan | Perlu akun Family untuk menguji akses bersama. Uji akun Premium juga agar pembatasan benar |
| Siapa pemilik data? | Pemilik HP anak yang terdaftar tetap pemilik. Hak orang tua kedua ditentukan per HP | Dua HP milik satu anak masih punya misi dan pet terpisah. Profil lintas HP ditunda |
| Hadiah apa yang tersedia? | Satu bintang per persetujuan. Tambahan waktu opsional 0, 5, 10 atau 15 menit, maksimal 30 menit per HP per hari WIB | Bintang tetap diberikan saat waktu tidak dapat diberikan. Tambahan manual lama tetap terpisah |
| Seberapa sering? | Maksimal 5 misi per HP per hari, sekali atau berulang pada hari pilihan. Hari berakhir pukul 00.00 WIB | Tidak ada utang misi atau hukuman esok hari |
| Bentuk pet? | Satu karakter orisinal, satu ekspresi istirahat, satu ekspresi senang, tiga aksesori | Nama, bentuk karakter, ikon dan penempatan di layar perlu persetujuan desain sebelum produksi aset |
| Apa yang terjadi saat paket turun? | Bekukan akses berbayar dan berbagi, pertahankan riwayat sesuai kebijakan retensi, bintang serta tampilan pet terakhir | Orang tua tambahan harus diundang ulang. Tidak ada perubahan otomatis pada perlindungan HP |

Bila paket belum diputuskan, kerjakan dengan sakelar fitur di staging. Jangan ubah harga, landing page, atau klaim manfaat paket sebelum keputusan final.

## Urutan eksekusi

Estimasi untuk satu pengembang yang menangani NestJS, dua aplikasi Android dan pengujian. Satuan hari kerja aktif, termasuk tes per tahap. Belum termasuk waktu tunggu keputusan, pembuatan ilustrasi final, maupun tinjauan toko aplikasi.

| Tahap | Hasil yang bisa dicoba | Bergantung pada | Estimasi |
|---|---|---|---|
| 0 | Hak akses pemilik tetap berfungsi, fitur baru bisa dinyalakan per akun uji | Akses staging | 3–5 hari |
| 1 | Dua akun mengelola satu HP dan pemilik bisa mencabut akses | 0 | 6–9 hari |
| 2 | Anak mengajukan misi dan mendapat hadiah tepat sekali | 0, 1 untuk uji dua orang tua | 9–13 hari |
| 3 | Bintang membuka aksesori dan pet bisa dipakai saat offline | 2 dan aset yang disetujui | 5–8 hari |
| 4 | Laporan dua pekan dengan penjelasan dan data pendukung | 0 dan data penggunaan | 5–8 hari |
| 5 | Uji dua HP fisik, simulasi gangguan dan rilis terbatas | 1–4 | 3–5 hari |

**Total 31–48 hari kerja** jika dikerjakan berurutan. Mulai pencatatan kelengkapan laporan pada tahap 0 agar 14 hari data bisa terkumpul sambil membuat fitur lain. Jika ilustrasi belum siap, dahulukan tahap 4. Setiap tiket di bawah bisa dijadikan satu PR atau dipecah per komponen.

## 0. Dasar akses, kompatibilitas dan data

Landasan kode saat ini

- `apps/api/prisma/schema.prisma` mengaitkan `ChildDevice.parentUserId` ke satu pemilik. `ParentNotification` terkait HP, sedangkan token FCM orang tua disimpan per akun.
- `apps/api/src/devices/devices.service.ts` menyediakan `findOwnedActiveDevice()`. Audit juga query langsung ke `parentUserId`, daftar HP, notifikasi, penghapusan akun dan perintah tertunda.
- `apps/api/src/common/constants/subscription-limits.ts` memberi riwayat 1, 30, dan 90 hari untuk Gratis, Premium, dan Family. Pertahankan batas 1, 2, dan 5 HP aktif.
- `UsageStatsService` menghitung durasi dari `APP_CLOSE`. `ScreenTimeCalculator` mengabaikan tambahan waktu pada hari tanpa aturan, dan jam tidur tetap mengalahkan jatah.
- FCM pernah terlambat di emulator. Aplikasi harus dapat membaca ulang status dari API setelah dibuka atau kembali terhubung.

### Tiket

- [ ] **K00-1** Buat data uji terisolasi di staging. Pemilik Family A punya HP X dan Y, orang tua B punya akun Gratis sendiri, C tidak punya akses, D pemilik Premium. Simpan hasil tes awal daftar HP, aturan, laporan, perintah, penghapusan, dan pemulihan koneksi.
- [ ] **K00-2** Tambahkan layanan otorisasi terpusat dengan masukan akun, HP dan tindakan. Hasil berisi peran, hak efektif, dan paket pemilik melalui `effectiveTier()`. Pertahankan fungsi khusus pemilik untuk tindakan sensitif. Jangan menimpa paket pribadi B pada JWT.
- [ ] **K00-3** Tambahkan `role`, `permissions` dan `features` pada respons detail HP secara aditif. API memeriksa setiap tindakan. Kedua aplikasi menyembunyikan fitur bila field belum tersedia. Tulis sakelar terpisah per fitur dan daftar akun uji di API.
- [ ] **K00-4** Catat kapan antrean penggunaan HP terakhir berhasil dikirim sampai habis, versi aplikasi, tanggal cakupan dan gangguan yang diketahui. Kirim penanda harian meskipun tidak ada event. Simpan per HP dan tanggal WIB. Penanda pengiriman tidak menjamin layanan pemantauan selalu hidup.
- [ ] **K00-5** Buat kontrak DTO, contoh respons di Postman dan tes kompatibilitas versi lama. Tinjau penghapusan akun dan HP untuk setiap tabel baru. Jangan mengirim PIN, token, teks misi atau nama anak ke log analitik.

**Syarat lanjut** — Dengan seluruh sakelar mati, pengguna lama tetap bisa mengelola HP miliknya. Akses lintas akun tetap ditolak. Migrasi berhasil pada database kosong dan salinan data uji lama.

## 1. Co-Parenting

### Hak akses versi pertama

| Tindakan untuk HP yang dibagikan | Pemilik | Pendamping | Pengamat |
|---|---|---|---|
| Lihat aturan, laporan, ringkasan dan misi | Ya | Ya | Ya |
| Ubah jadwal dan aplikasi, kirim perintah | Ya | Ya | Tidak |
| Buat misi, putuskan permintaan dan hadiah | Ya | Ya | Tidak |
| Undang, ubah peran, cabut akses, putuskan HP | Ya | Tidak | Tidak |
| Kelola pembayaran dan hapus akun pemilik | Ya | Tidak | Tidak |
| Keluar dari akses bersama | Tidak berlaku | Ya | Ya |

PIN tetap lokal di HP anak. Tidak ada fitur membaca atau membagikan PIN. Akses ke X tidak membuka Y. Kuota HP dan paket B sendiri tidak berubah.

### Alur dan tiket

- [ ] **K10-1 · API** Buat `FamilyInvite`, `DeviceMember` dan `FamilyActivity`. Undangan menyimpan pemilik, HP, peran, hash kode, masa berlaku, status dan penerima yang mengklaim. Satu keanggotaan aktif per pasangan HP dan akun. Batasi jumlah pendamping berdasarkan akun unik per pemilik, termasuk pengamat. Gunakan transaksi untuk penerimaan bersamaan.
- [ ] **K10-2 · Undangan** Pemilik memilih HP dan peran di “Akses keluarga”. Buat tautan sekali pakai, berlaku 24 jam, bagikan lewat menu berbagi Android. Penerima login, meninjau peran dan mengajukan akses. Pemilik memeriksa identitas pemohon lalu mengonfirmasi. Sebelum konfirmasi, jangan tampilkan laporan atau nama anak. Batasi percobaan dan izinkan pembatalan. Pisahkan dari kode penghubung HP anak.
- [ ] **K10-3 · Otorisasi** Gunakan pemeriksaan akses di daftar dan detail HP, aturan, ikon, daftar aplikasi terpasang, laporan, notifikasi, perintah dan misi. Tambahkan pelaku pada perubahan aturan dan perintah. Riwayat menampilkan tindakan, pelaku, waktu dan hasil. Jangan tampilkan isi pesan pribadi pada riwayat bersama.
- [ ] **K10-4 · Pencabutan** Periksa ulang izin saat menyimpan perubahan. Batalkan perintah pendamping yang belum diambil dan undangan tertunda saat akses dicabut. Untuk perintah delegasi, kirim pemberitahuan pengambilan saja lewat FCM dan validasi lagi di API sebelum menyerahkan payload. Tunda akses kontrol bersama pada Launcher lama yang belum mendukung alur ini. Perintah yang sudah diterima HP mungkin tetap berjalan.
- [ ] **K10-5 · Kana Parent** Tambah halaman anggota, undangan masuk, konfirmasi pemilik dan riwayat. Bedakan HP sendiri dari HP bersama. Pada 403 akses dicabut, hentikan pembaruan, bersihkan cache HP terkait dan kembali ke daftar. Jangan menghapus sesi pribadi. Saat offline, jangan tampilkan data bersama yang belum diverifikasi ulang.
- [ ] **K10-6 · Notifikasi** Kirim ke akun yang masih berhak. Simpan status dibaca per penerima bila diperlukan. Ketukan notifikasi lama selalu memeriksa akses ulang. Jika pendamping menghapus akun, hapus keanggotaannya saja. Jika pemilik menghapus akun, ikuti penghapusan perangkat yang ada tanpa memindahkan kepemilikan.

**Uji penerimaan** — A berbagi X ke B. B mengubah jadwal X, tidak bisa membaca Y lewat URL langsung atau menghapus X. Pengamat mendapat penolakan untuk semua operasi tulis meski memanggil API langsung. C tidak bisa memakai ulang tautan. Setelah pencabutan atau Family berakhir, token B yang belum kedaluwarsa tetap ditolak untuk X. X tetap terlindungi.

## 2. Misi & Reward

### Perjalanan pengguna

**Kana Parent** — Dari detail anak, buka “Misi”, pilih contoh atau tulis judul singkat, pilih hari, hadiah dan simpan. Pratinjau menampilkan jatah dan jam yang berlaku. Saat anak mengajukan, tab “Menunggu” menawarkan “Setujui” dan “Coba lagi”. Orang tua bisa menyetujui langsung bila anak sudah selesai saat HP terkunci.

**Kana Launcher** — Satu pintasan “Misi hari ini” tanpa merombak kartu kategori. Gunakan ikon dan kalimat pendek agar orang tua bisa membacakan. Ketuk misi lalu “Sudah selesai”. Tampilkan “Belum terkirim”, “Menunggu Ayah/Bunda”, “Coba lagi” atau “Selesai” sesuai keadaan nyata. Tidak perlu foto, rekaman, lokasi atau akses kamera.

### Status dan aturan

| Keadaan | Aksi | Hasil |
|---|---|---|
| Tersedia | Anak mengajukan | Menunggu persetujuan |
| Menunggu | Orang tua memilih coba lagi | Kembali tersedia dengan catatan percobaan |
| Menunggu atau tersedia | Orang tua menyetujui | Selesai dan hadiah tercatat sekali |
| Belum selesai saat hari berganti | API mengecek tanggal | Kedaluwarsa, tidak menghasilkan hadiah |
| Template diarsipkan | Orang tua mengonfirmasi | Hentikan kemunculan berikutnya, jaga histori yang selesai |

- [ ] **K20-1 · Data** Buat `MissionTemplate`, `MissionOccurrence`, `MissionSubmission` dan `RewardGrant`. Simpan salinan judul dan hadiah per tanggal. Unik pada template dan tanggal WIB, serta pada kejadian dan jenis hadiah. Perubahan template berlaku mulai hari berikutnya. Buat kejadian hari ini secara idempoten ketika daftar diminta.
- [ ] **K20-2 · Kirim dan putuskan** HP anak hanya boleh mengajukan misi miliknya. Simpan ID permintaan stabil dari Room saat offline. Periksa tanggal, versi dan status ketika terkirim. Tolak pengajuan lama setelah tengah malam. Batasi notifikasi berulang. Kembalikan hasil lama untuk permintaan identik dan konflik 409 untuk keputusan berbeda yang sudah final.
- [ ] **K20-3 · Transaksi** Kunci catatan HP dan misi dalam urutan konsisten. Validasi peran, tanggal, batas harian dan perubahan serentak. Simpan keputusan, hadiah, aktivitas dan antrean pengiriman dalam satu transaksi. Kirim FCM sesudah commit. Bila jaringan gagal, ulangi pengiriman dengan ID sama. Jangan mengirim efek dari dua jalur terpisah.
- [ ] **K20-4 · Tambahan waktu** Gunakan mekanisme perintah yang sudah ada dengan sumber `MISSION`, ID hadiah unik dan tanggal berlaku WIB. API dan Launcher menolak bonus kedaluwarsa sebelum menerapkan efek. DataStore mencatat ID hadiah dan waktu pertama secara atomik, terpisah dari batas 100 perintah terakhir. ACK terlambat mempertahankan tanggal eksekusi asli. Versi lama yang tidak mendukung tanggal hanya menerima bintang.
- [ ] **K20-5 · Aturan konflik** Tanpa aturan harian, jangan tawarkan bonus menit. Jika aturan dihapus, batas terlampaui atau jam penggunaan sudah berakhir, tampilkan alasan dan berikan bintang saja. Jangan memotong hadiah diam-diam. Bonus tidak membuka kunci manual, mengubah jam tidur atau melewati batas aplikasi. Tampilkan menit menunggu, diterapkan, atau kedaluwarsa secara terpisah dari status misi.
- [ ] **K20-6 · Layar dan notifikasi** Bangun formulir, daftar, keputusan, dan riwayat di Parent. Bangun daftar serta antrean pengajuan di Launcher. Saat layar terkunci, kembali ke layar penguncian setelah interaksi yang diizinkan. Jangan menambah jalur ke Setelan Android. Perbarui daftar lewat FCM dan saat aplikasi kembali aktif.

**Uji penerimaan** — Dua orang tua menyetujui bersamaan, HP kehilangan respons dan mengulang, FCM dan polling menerima perintah sama. Hasil akhir satu bintang dan satu bonus. Uji 23.59 hingga 00.01 WIB, aturan dihapus saat menunggu, total bonus sudah 30 menit, kunci manual, tanpa internet dan aplikasi versi lama.

## 3. Kana Pet

> **Dijeda sejak 28 Desember 2026 atas permintaan pemilik.** Komi dinonaktifkan sementara di Kana Launcher melalui `KOMI_ENABLED = false`. Deskripsi berikut berlaku saat fitur aktif. Semua pekerjaan K30 berikut menunggu permintaan khusus pemilik untuk melanjutkan. Jika efek suara dikerjakan kelak, tidak ada pengaturan suara Komi di Kana Parent.

Versi lokal Kana Launcher membaca total misi DONE lintas hari dari MissionBoard.stars, termasuk data yang tersimpan saat offline. [Katalog Komi](../desain/referensi/komi/README.md) memakai ambang evolusi 0, 1, 5, 15, 30 dan aksesori 3, 7, 10, 14, 20 bintang. Satu pilihan aksesori disimpan di DataStore. Profil API masih direncanakan.

Ketuk Komi di koleksi atau ganti aksesori untuk memicu reaksi singkat. Saat animasi Android dimatikan, teks tetap muncul. DataStore mencatat total bintang tertinggi yang sudah dilihat per koneksi HP. Pembacaan pertama menjadi titik awal. Kenaikan berikutnya dirayakan sekali secara gabungan. Bila total turun, perayaan baru muncul lagi setelah rekor lama terlampaui.

Di beranda aktif, Komi menyapa sekali saat kartu pertama kali muncul. Pesan motivasi singkat muncul setelah satu menit. Komi yang menetas bernapas pelan dan Little Komi berkedip setiap 3,5–7,2 detik. Kenaikan yang melewati ambang evolusi memunculkan bintang. Saat jatah habis atau di luar jadwal, layar menampilkan telur atau satu ilustrasi tidur bersama untuk semua tahap yang sudah menetas. Koleksi tidak tersedia di layar ini.

Pada tahap Little Komi (5–14 bintang), telinga, ekor dan tangan bergerak otomatis. Di koleksi, tahan lalu geser jari di atas karakter untuk mengarahkan mata. Ketuk untuk melompat dan memeluk bintang. Bingkai kacamata mengikuti garis mata dan topi mengikuti kemiringan kepala.

- [ ] **K30-1 · Desain** Siapkan dua sketsa karakter orisinal dan pratinjau di layar kecil. Pilih satu bersama pemilik. Tentukan gambar diam, senang, istirahat dan tiga aksesori yang terbaca pada ukuran kecil. Pertahankan bentuk kartu yang sudah disetujui.
- [ ] **K30-2 · Progres** Gunakan jumlah bintang sah di `RewardGrant` sebagai sumber progres. Bintang dari misi sebelum pet dirilis tetap dihitung. Usulan ambang 3, 7, dan 14 membuka topi, syal, dan latar. Bintang tidak habis saat dipakai. Tidak ada pembelian acak, hukuman, atau kewajiban membuka aplikasi tiap hari.
- [ ] **K30-3 · Data dan API** Simpan `PetProfile` per HP dengan karakter, aksesori terpasang dan versi. Katalog aset dikemas lokal dengan ID stabil. API menghitung aksesori terbuka dan menolak pilihan yang belum dimiliki. Perangkat hanya mengubah tampilan, tidak bisa menambah bintang.
- [ ] **K30-4 · Launcher** Tampilkan pet kecil dekat sapaan. Ketuk untuk melihat koleksi. Setelah persetujuan, tampilkan satu respons singkat yang bisa dilewati. Simpan ID hadiah terakhir yang sudah ditampilkan. Hormati pengurangan animasi, sediakan label TalkBack dan gambar pengganti bila aset tidak tersedia.
- [ ] **K30-5 · Offline dan malam** Tampilkan tampilan terakhir saat offline. Izinkan memilih aksesori yang sudah diketahui terbuka, lalu cocokkan ulang saat tersambung. Saat terkunci, gunakan gambar istirahat statis tanpa akses koleksi. Di Parent, sediakan pilihan menyembunyikan pet.

**Uji penerimaan** — Dari dua bintang, satu persetujuan membuka topi sekali. Muat ulang, reboot, pergantian hari dan pengiriman ulang tidak menggandakan efek. Aksesori ilegal ditolak. Pet tidak menghalangi ketukan aplikasi atau tombol akses orang tua.

## 4. Smart Parenting Insight

Versi pertama memakai perhitungan deterministik di API dan teks Indonesia di Kana Parent. Tidak perlu mengirim data anak ke layanan AI eksternal.

- [ ] **K40-1 · Periode** Bandingkan tujuh hari WIB penuh terakhir dengan tujuh hari sebelumnya, tanpa hari ini. Tampilkan rentang tanggal eksplisit. Terapkan hak akses dan batas riwayat pemilik sebelum membaca 14 hari data. Gunakan agregasi durasi yang sama dengan laporan.
- [ ] **K40-2 · Kualitas** Pisahkan hari dengan data, hari nol yang terkonfirmasi, dan hari yang belum dilaporkan. Abaikan isian nol buatan grafik sebagai bukti. Bila satu periode belum lengkap, tampilkan jumlah hari tersedia serta ringkasan terbatas, sembunyikan persentase dan rekomendasi perbandingan. Hitung ulang jika laporan terlambat tiba.
- [ ] **K40-3 · Angka** Jumlahkan detik sebelum pembulatan. Perubahan = (periode terbaru − periode sebelumnya) ÷ periode sebelumnya × 100. Bila pembanding nol, gunakan selisih menit. Urutkan aplikasi menurut durasi dan gunakan nama paket sebagai penentu urutan seri. Bedakan menit pemakaian dari jatah hadiah.
- [ ] **K40-4 · Penyajian** Maksimal tiga temuan berupa total mingguan, aplikasi terlama dan hari dengan pemakaian tertinggi. Setiap temuan memiliki “Lihat rincian” menuju periode dan HP yang sama. Saran membuka pengaturan hanya untuk peran yang berhak. Jangan mengubah aturan otomatis.
- [ ] **K40-5 · Batas interpretasi** Jangan memberi diagnosis, membandingkan anak, menebak jam tidur, atau menyimpulkan membaiknya perilaku. Tunda analisis menjelang tidur sampai interval sesi dan riwayat jadwal cukup akurat. Gunakan teks netral dan tampilkan waktu pembaruan data.

**Contoh uji, bukan data pengguna** — 500 menit menjadi 410 menit menghasilkan “Waktu layar berkurang 90 menit (18%) dibanding tujuh hari sebelumnya.” Bila satu hari hilang, tampilkan “Laporan tersedia untuk 6 dari 7 hari.” Uji juga 0 ke 0, 0 ke 30, aplikasi berganti nama, dua aplikasi seri, serta laporan lewat tengah malam.

## Kontrak API yang diusulkan

Untuk K10 dan K20 gunakan kontrak aktual di docs/teknis/api.md. Tabel ini menyimpan usulan awal. Gunakan DTO tervalidasi, `@ApiTags()`, respons dan filter standar. Orang tua memakai `JwtAuthGuard`, HP anak memakai `DeviceAuthGuard` dan identitas HP dari token. Gunakan `D` di tabel sebagai singkatan `/devices/:id`.

| Area | Operasi awal | Pemeriksaan utama |
|---|---|---|
| Berbagi | `POST D/invites`, `POST /family/invites/claim`, `POST D/invites/:inviteId/confirm`, `DELETE D/invites/:inviteId` | Hanya pemilik membuat dan mengonfirmasi. Klaim memakai kode dalam body |
| Anggota | `GET D/members`, `PATCH D/members/:memberId`, `DELETE D/members/:memberId`, `GET D/activity` | Pemilik mengelola, anggota boleh keluar sendiri |
| Misi orang tua | `GET/POST D/missions`, `PATCH/DELETE D/missions/:templateId`, `GET D/mission-days`, `POST D/mission-days/:occurrenceId/decision` | Hak tulis, versi, tanggal, kunci idempotensi |
| Misi anak | `GET /device/missions/today`, `POST /device/missions/:occurrenceId/submit` | Ikatan HP dan ID pengajuan stabil |
| Pet | `GET /device/pet`, `PATCH /device/pet/equipment`, `PATCH D/pet/visibility` | Validasi kepemilikan aksesori dan hak orang tua |
| Insight | `POST /device/usage-coverage`, `GET D/insights/weekly` | Cakupan berasal dari HP dan periode dibatasi API |

Perubahan endpoint lama meliputi daftar HP, notifikasi, pengambilan perintah, ACK dan ringkasan laporan. Setiap PR yang mengubah kontrak harus memperbarui `docs/teknis/api.md` dan koleksi Postman bersamaan. Gunakan kode error stabil dan pesan ramah pengguna. Jangan membedakan HP milik orang lain dari ID yang tidak ditemukan bagi akun tanpa akses.

## 5. Pengujian dan rilis bertahap

| Skenario | Bukti lulus |
|---|---|
| Akses bersama | Dua akun orang tua dan dua HP anak uji, seluruh kombinasi peran diperiksa lewat UI dan API langsung |
| Hadiah | Uji transaksi PostgreSQL nyata dengan dua persetujuan serentak, pengiriman ulang, dan pemulihan setelah proses berhenti |
| Perlindungan | Kunci manual, jam tidur, batas habis, tombol Back, reboot dan matinya FCM tidak memberi jalan keluar baru |
| Laporan | Perhitungan dibandingkan dengan kumpulan data uji yang hasilnya diketahui, termasuk hari kosong dan data terlambat |
| Android | Unit test dua aplikasi, migrasi Room, TalkBack, teks besar, layar kecil, satu HP anak fisik dan dua akun orang tua |
| Operasi | Catat jeda pengajuan ke keputusan dan keputusan ke penerapan, jumlah gagal, keterlambatan ACK serta duplikasi. Pisahkan jalur FCM dari polling |

- [ ] **K50-1** Jalankan TypeScript, lint, Jest, tes integrasi PostgreSQL dan build debug serta unit test Android satu per satu. Uji API baru dengan APK lama sebelum membagikan APK baru.
- [ ] **K50-2** Pasang migrasi aditif dan API lebih dulu, lalu Kana Parent dan Kana Launcher di staging. Aktifkan satu fitur untuk keluarga uji. Pastikan data staging tidak dipakai produksi.
- [ ] **K50-3** Hentikan perluasan bila ada akses lintas keluarga, hadiah ganda, angka laporan salah atau pelanggaran batas. Tutup akses di API, hentikan penerbitan hadiah baru dan selesaikan rekonsiliasi transaksi lama. Pertahankan aturan lokal, PIN dan hadiah yang sudah sah. Rollback aplikasi hanya bila skema kompatibel.
- [ ] **K50-4** Sebelum rilis, tinjau privasi data bersama, retensi, penghapusan akun, salinan notifikasi dan persetujuan desain. Perbarui dokumentasi serta manfaat paket setelah fitur benar-benar aktif.

## Pekerjaan pertama yang bisa langsung diambil

Mulai dari **K00-1 dan K00-2**. Buat PR pertama berisi matriks tes akses pemilik saat ini dan layanan otorisasi yang masih hanya memberi izin kepada pemilik. Jangan buka akses untuk akun kedua pada PR pertama. Bukti selesai berupa tes akses X dan Y, penolakan C, paket kedaluwarsa, dan tidak ada perubahan respons untuk APK lama. PR berikutnya menambahkan keanggotaan dan undangan di balik sakelar staging.
