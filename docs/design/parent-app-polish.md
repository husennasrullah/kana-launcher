# Tampilan Kana Parent

## Revisi mengikuti referensi 2026-12-22

Login, Beranda, aplikasi yang diizinkan, jadwal, laporan, detail anak, akun, dan paket langganan mengikuti [referensi pemilik](references/ui-reference-new.png). Tema Compose memakai latar putih hangat, kartu navy dengan bayangan lembut, aksen oranye, dan navigasi bawah terang. Sapaan memakai nama profil lokal. Ikon lonceng membuka pengaturan notifikasi Kana Parent di Android.

Laporan harian menampilkan total dan penggunaan per aplikasi. Grafik memakai data rentang 7 atau 30 hari sesuai akses paket. Halaman langganan tetap memuat Gratis, Premium, dan Family karena ketiganya tersedia. Login menampilkan nama produk **Kana Parent** sesuai Sub-Task 39.

### Ilustrasi login

Tool ImageGen bawaan menghasilkan PNG beralfa untuk [ilustrasi ibu dan anak dengan tablet](../../apps/parent-app/app/src/main/res/drawable-nodpi/family_tablet_login.png). Tampilan kiri atas pada referensi menjadi acuan komposisi.

> Use case: illustration-story. Asset for the Kana Parent Android login. Use only the upper-left illustration of the supplied UI board as style and composition reference. Draw an Indonesian mother in a vivid orange hijab and warm ochre top beside her smiling young son in an orange shirt, sharing a dark navy tablet held in landscape. Compact waist-up scene, child on left, mother on right, both looking at the tablet. Clean warm vector-like storybook illustration, confident rounded shapes, soft flat shading, dark brown hair, small cream-orange accent rays near the boy, crisp edges. Wide composition suitable for a 3:2 banner, centered, closely framed with all faces and tablet fully visible, grounded by a small pale peach shape at bottom. Genuine transparent background with clean alpha. Illustration only, no interface, lettering, logos, watermark or frame.

## Revisi sebelumnya — permukaan timbul

Pemilik menilai versi oranye masih terasa seperti prototype: kartu putih bergaris tipis di latar putih, tombol Material bawaan, dan font yang terlihat biasa. Arah baru menyamakan bahasa visual dengan landing page.

- **Warna:** latar kertas krem `#FFF8EC`; blok navy malam `#172A42` untuk pusat perhatian tiap layar (kartu anak di Beranda, waktu layar di Detail, total di Laporan, profil, kode pairing, paket Premium, hari ini di Jadwal); kartu berwarna Sky/Peach/Mint/Rose/Butter untuk pintasan dan aksi.
- **Permukaan timbul** (`RaisedSurface`): kartu dan tombol tanpa garis tepi, dengan tepi bawah solid 3–5 dp yang turun saat ditekan. Blok navy bertepi oranye.
- **Tombol** (`ParentButton`, nada Primary/Dark/Soft/Light/Danger): tinggi 54 dp (44 dp versi ringkas), label ExtraBold. Menggantikan `BrandButton`/`BrandOutlinedButton` di Parent; Kids Launcher tidak berubah.
- **Tipografi:** judul Nunito Black/ExtraBold dengan tracking negatif, isi 15 sp. `BrandFont` bersama ditambah ketebalan Black (900) tanpa mengubah gaya yang sudah ada di Kids Launcher.
- Progress bar kustom tetap membawa `progressBarRangeInfo` untuk pembaca layar.

Verifikasi: build debug, 46 unit test Parent lolos, Kids Launcher tetap ter-compile. Fixture `ParentUiReviewActivity` dipasang di Vivo V2248 dan ditinjau untuk 12 layar, plus Beranda dan Langganan di 320 dp/font 130%. [Sebelum](screenshots/parent-raised/sheet-before.png) · [Sesudah](screenshots/parent-raised/sheet-after.png). Belum diuji dengan akun dan API nyata, dialog-dialog masih memakai gaya Material yang diwarnai tema, dan persetujuan desain pemilik masih terbuka.

## Revisi 2026-11-11 (riwayat)

Sub-Task 19. Arah awal sudah diimplementasikan; penilaian akhir pemilik tetap terbuka.

## Revisi aktif berdasarkan referensi pemilik

Pemilik menilai versi pertama masih terlalu sederhana, lalu memberikan referensi aplikasi keluarga dengan aksen oranye, ilustrasi editorial dan dock hitam. Arah aktif kini menggantikan navy/teal:

- Latar putih hangat, kartu abu krem, aksen oranye, teks ink. Tombol utama hitam dan aksen oranye dipakai untuk pusat perhatian; label teks tetap berkontras.
- Beranda: identitas kecil, tanggal nyata, strip minggu berjalan dengan hari ini disorot, hero keluarga bergambar, kartu anak dengan angka terpakai/tersisa berdampingan, serta dua akses cepat.
- Kalender merupakan indikator tanggal saja; tidak dibuat seolah filter riwayat. Akses cepat membuka fitur perangkat/laporan yang sudah tersedia.
- Dock hitam melengkung dengan label tab dan tombol plus oranye di tengah, yang membuka Pairing. Komponen yang sama dipakai aplikasi normal dan harness debug; inset tetap ditangani.
- Profil terpusat dengan inisial, nama dan email pengguna; tidak mengarang foto/avatar identitas.
- Ilustrasi keluarga asli dibuat dengan tool imagegen bawaan, dibundel lokal dan alpha dipertahankan. [Aset dan prompt](parent-orange-assets.md).
- [Referensi pemilik](references/parent-family-reference.png); screenshot revisi aktif berada di `screenshots/parent-orange/`.

### Status pemasangan revisi oranye

Build final `assembleDebug testDebugUnitTest --offline` berhasil; **41 tes lolos**, tanpa failure/error. APK final dipasang via `adb install --no-streaming -r` (Success), dan SHA256 APK terpasang cocok dengan build final.

Sempat ada penolakan instalasi karena pemeriksa Google Play timeout 5 detik. Percobaan pemasangan build final kemudian berhasil; kendala tersebut sudah teratasi tanpa mengubah pengaturan verifikasi.

Render oranye ditinjau di Vivo V2248 dengan fixture debug: Beranda, profil, detail, login, laporan dengan grafik, jadwal, aplikasi, perangkat, langganan dan kontrol. Beranda/login juga diperiksa pada viewport 320dp/font 130%; banner responsif disesuaikan agar teks tidak terlalu sempit. Tombol plus pada dock terverifikasi membuka pratinjau Pairing, dan akses cepat Laporan terverifikasi membuka laporan setelah scroll. `MainActivity` normal berhasil dibuka (Status: ok), header baru terverifikasi; tidak ada entri crash Parent App pada buffer yang diperiksa. Ini bukan uji pairing atau pembayaran sungguhan.

Screenshot baru di `screenshots/parent-orange/`. Bukti utama:

- [Beranda oranye](screenshots/parent-orange/dashboard.png)
- [Profil](screenshots/parent-orange/settings.png)
- [Laporan](screenshots/parent-orange/report.png)
- [Login](screenshots/parent-orange/login.png)
- [Beranda 320dp/font 130%](screenshots/parent-orange/small-dashboard.png)
- [Pairing dibuka dari tombol plus dock](screenshots/parent-orange/pairing-from-dock.png)

Backend tetap tidak dijalankan. Aplikasi normal memakai API; data contoh dan callback tanpa mutasi tetap terbatas pada harness debug. Persetujuan desain pemilik, uji API/pembayaran nyata dan batasan perangkat lain tetap terbuka.

## Perubahan revisi pertama (riwayat)


- Tema terang navy/teal, latar abu lembut, kartu putih, tipografi dan shape konsisten. Seluruh warna Material ditentukan agar tidak bercampur dengan ungu bawaan. Teks pendamping digelapkan agar kontras terhadap latar terang lebih baik.
- Insets navigasi diperbaiki: root Scaffold menyerahkan inset atas ke layar tujuan, lalu mengonsumsi padding bottom bar. `ParentTopBar` menjaga judul dan tombol kembali konsisten.
- Navigasi utama: Beranda, Anak, Laporan, Akun. Nama terakhir diringkas setelah peninjauan 320dp/font 130% menunjukkan “Pengaturan” terpotong menjadi dua baris.
- Beranda: banner, inisial anak, waktu sinkron, waktu terpakai, indikator tanpa titik slider, sisa dan batas yang eksplisit. Waktu sinkron tidak diklaim sebagai status online.
- Detail anak: ringkasan dan akses pengaturan dalam satu halaman; menghapus tab perantara. Daftar perangkat memakai overflow menu untuk rename/lepas perangkat; dialog konfirmasi dipertahankan.
- Jadwal: jarak dan hierarki teks diperbaiki, hari ini ditandai. Aplikasi: inisial, status aktif/nonaktif, switch bertema dan instruksi geser hapus. Inisial adalah fallback visual, bukan ikon asli aplikasi di HP anak.
- Laporan: nama perangkat, ringkasan dalam kartu, grafik Vico mengikuti tema, rincian per aplikasi dan empty state. Pilihan rentang dapat digulir pada layar sempit. Nama perangkat ditambahkan sebagai metadata tampilan dari endpoint yang sudah ada; pilihan device pertama pada tab Laporan tetap sama seperti sebelumnya.
- Pengaturan, login/register, pairing, tambah aplikasi, kartu paket dan penjelasan fitur berbayar konsisten. Harga hanya ditampilkan sekali per kartu paket.
- Kontrol jarak jauh: empat kartu aksi berikon; konfirmasi kunci dan makna status perintah dipertahankan.
- Tombol tambah diberi label; pada kondisi kosong hanya ada satu ajakan utama, tanpa FAB berulang.

Tidak mengubah backend, kontrak API, autentikasi, aturan tier, pembayaran, atau eksekusi command. Perubahan ViewModel hanya metadata nama perangkat laporan.

## Verifikasi

- Gradle `assembleDebug testDebugUnitTest --offline --no-daemon --console=plain`: berhasil.
- 41 unit test Parent App lolos, tanpa failure/error. Ini tes regresi logika yang sudah ada, bukan bukti seluruh UI/alur API bekerja.
- APK debug final dipasang dengan `adb install --no-streaming -r` di Vivo V2248 (Success); SHA256 APK terpasang identik dengan build terakhir. Data akun dipertahankan.
- `MainActivity` normal berhasil dibuka (Status: ok), navigasi Beranda/Akun dan kondisi offline baru terverifikasi lewat hierarchy serta screenshot. Tidak ada entri crash Parent App dalam buffer crash yang diperiksa.
- Sesi diakhiri dengan pratinjau Beranda berisi data contoh di HP untuk penilaian visual pemilik. Aplikasi normal tetap memakai API.
- Render di HP ditinjau untuk Beranda, detail anak, daftar perangkat, jadwal, whitelist, laporan dengan grafik, laporan kosong, pengaturan, login, register, pairing, langganan, tambah aplikasi, kontrol Premium, paywall, serta kondisi kosong/error.
- Pemeriksaan viewport 320dp dan font scale 1.3 melalui harness debug: Beranda, jadwal, login dan langganan. Tidak mengubah density atau font setting HP; ini simulasi constraints di dalam Activity, bukan uji hardware HP 320dp.
- Dialog jadwal, lepas perangkat dan kunci HP dibuka melalui pratinjau; aksi konfirmasi terhadap server tidak dijalankan. Login dengan keyboard juga diperiksa.

## Cara membedakan pratinjau dan aplikasi normal

Backend tidak tersambung saat pemeriksaan ini. `ParentUiReviewActivity` hanya ada di `src/debug`, memakai fixture di memori tanpa ViewModel, akun, jaringan, atau mutasi data. Activity berlabel **UI Review · Data Contoh** dan tidak ada di release. Semua angka, nama, kode pairing, email dan status perintah dalam screenshot fixture adalah contoh.

```bash
adb -s 10DD650E990001K shell am start -S -W \
  -n com.kidslaunch.parent/.ParentUiReviewActivity --es screen dashboard
```

Nilai `screen`: `dashboard`, `devices`, `detail`, `schedule`, `whitelist`, `report`, `report-empty`, `settings`, `login`, `register`, `pairing`, `subscription`, `add-app`, `remote`, `paywall`, `empty`, `error`.

Opsional: `--ei widthDp 320 --ef fontScale 1.3` untuk pemeriksaan viewport sempit tanpa mengubah konfigurasi HP. Pratinjau merender komponen produksi yang sama, tetapi callback contoh tidak mengirim atau menyimpan perubahan.

Aplikasi normal tetap `com.kidslaunch.parent/.MainActivity`. Belum menguji end-to-end login/pairing, mutasi aturan, command nyata, FCM, dan pembayaran Midtrans. WebView mengikuti tema aplikasi, tetapi pembayaran asli dan tampilannya belum diuji. Landscape/tablet nyata, TalkBack dan font scale yang lebih besar juga belum diverifikasi.

## Bukti visual

Screenshot ada di `screenshots/parent/`. `before-offline.png` dan `normal-offline.png` berasal dari aplikasi normal tanpa koneksi server; lainnya fixture debug:

- [Sebelum revisi, aplikasi normal offline](screenshots/parent/before-offline.png)
- [Sesudah revisi, aplikasi normal offline](screenshots/parent/normal-offline.png)

- [Beranda](screenshots/parent/dashboard.png)
- [Detail anak](screenshots/parent/detail.png)
- [Jadwal](screenshots/parent/schedule.png)
- [Aplikasi](screenshots/parent/whitelist.png)
- [Laporan dengan grafik contoh](screenshots/parent/report.png)
- [Pengaturan](screenshots/parent/settings.png)
- [Kontrol](screenshots/parent/remote.png)
- [Login](screenshots/parent/login.png)
- [Viewport 320dp/font 130%](screenshots/parent/small-dashboard.png)

Screenshot adalah bukti render pada revisi yang ditinjau, bukan bukti backend tersambung atau persetujuan desain pemilik.
