# Identitas bersama Kids Launcher

Sub-Task 25, disetujui pemilik 2026-11-11. Satu merek dengan dua suasana: Anak bertema malam, Orang Tua bertema terang.

## Sumber bersama

`packages/shared/android-shared/src/main/java/com/kidslaunch/shared/brand/BrandDesign.kt`:

- Oranye `#FF890A`, navy `#243957`, krem `#FFF4E5`; oranye gelap untuk teks pada latar terang.
- Nunito variable pada `res/font/brand_nunito.ttf`, dipakai kedua aplikasi untuk seluruh gaya Material. Kode penghubung tetap monospace untuk keterbacaan.
- Shape: field 16dp, tombol 20dp, kartu 24dp, dialog 28dp. Ukuran huruf/tombol anak tetap lebih besar sesuai perannya.
- BrandMark dan BrandLockup untuk logo/wordmark identik. Role tertulis Anak dan Orang Tua.
- BrandButton dan BrandOutlinedButton untuk bentuk/target sentuh bersama.

Tidak mengubah applicationId, pairing, PIN, auth, kontrak API, sinkronisasi atau enforcement. Modul bersama memakai versi Compose/lifecycle/core/coroutines yang sama dengan kedua aplikasi; dependency runtime disejajarkan agar tidak menarik versi transitif lama pada build offline.

## Logo dan ikon

Logo orisinal rumah dengan bintang dibuat sebagai VectorDrawable native, bukan raster generatif. Sumber di resource bersama:

- `drawable/brand_mark.xml`, `brand_mark_light.xml`.
- `mipmap-anydpi-v26/brand_launcher_child.xml` dan `brand_launcher_parent.xml`: ikon adaptif dari simbol sama dengan latar/penanda peran berbeda.
- `drawable/brand_icon_child.xml` dan `brand_icon_parent.xml`: foreground ikon. Penanda anak berupa bintang, orang tua berupa dua figur.
- `drawable/brand_notification.xml`: siluet notifikasi monokrom bersama; resource lama di masing-masing app menjadi alias.

Nama instalasi: **Kids Launcher Anak** dan **Kids Launcher Orang Tua**. Package tetap sama agar data lama dipertahankan saat install `-r`.

## Penerapan UI

- Header utama kedua app memakai BrandLockup. Sapaan personal anak tetap satu blok dengan ajakan bermain.
- Parent App mempertahankan komposisi editorial, kalender dan dock; tinta/dock/tombol menjadi navy bersama, aksen oranye dan permukaan krem tetap ada.
- Launcher mempertahankan backdrop malam/kategori; judul krem, tombol oranye, bidang navy. Ilustrasi kategori Canvas memakai warna keluarga dan kontur tinta.
- Pairing di kedua app memakai judul “Hubungkan perangkat”, logo dan istilah Kids Launcher Anak / Kids Launcher Orang Tua. PIN/Usage Access/layar istirahat juga diberi identitas yang sama.
- Pengujian layar setup memakai fixture debug terpisah, tidak mereset pairing/PIN pengguna. KidsUiReviewActivity hanya ada pada source set debug dan tidak menyentuh jaringan/data pengguna; Parent memakai harness debug yang sudah ada.

## Ilustrasi

Ilustrasi keluarga Parent tetap memakai aset editorial yang sudah disetujui: `apps/parent-app/app/src/main/res/drawable-nodpi/family_reading_orange.png`, provenance di `parent-orange-assets.md`.

Astronot 3D diganti aset gambar tangan baru dari **tool imagegen bawaan**:

`apps/kids-launcher/app/src/main/res/drawable-nodpi/brand_astronaut_editorial.png`

PNG asli disalin ke workspace tanpa mengubah alpha. Aset lama `night_astronaut.png` dipertahankan untuk riwayat, tetapi tidak lagi dirujuk UI aktif. Tidak ada layanan generasi gambar saat aplikasi berjalan.

### Prompt final astronot

Use case: illustration-story. Asset type: transparent hero illustration bundled locally in the children's edition of a family Android app. Primary request: one friendly little astronaut companion sitting on a small crescent moon and waving, with a tiny orange star beside the astronaut. The entire original character, crescent and star visible, compact centered vignette, generous transparent margins. Style: warm hand-drawn lifestyle editorial illustration, slightly imperfect charcoal/navy ink outlines, subtle paper-pencil texture within filled shapes, flat cream, warm orange #FF890A, muted periwinkle and navy #243957 fills. Sophisticated yet friendly family organization app aesthetic, matching an ink-and-flat-color editorial drawing of an Indonesian mother and child sharing a book. Friendly simple smiling face visible inside a round helmet, cream suit, orange details. Must read clearly on a dark navy mobile app background at 150dp; predominantly light cream shapes with crisp dark contours. No 3D, no clay toy, no photorealism, no gradients. Transparent background, no scenery, no lettering, no text, no logo, no UI, no frame, no watermark.

## Verifikasi

- Build offline `assembleDebug testDebugUnitTest` kedua app berhasil: Kids 61 tes, Parent 41 tes; nol gagal/error/skip.
- Kedua APK final terpasang `install -r -i com.android.shell` (Success), Anak di Xiaomi dan Orang Tua di Vivo. Reverse localhost:3999 dipulihkan; API health ok.
- Home normal pada kedua perangkat ditinjau. Kids mempertahankan Bilal dan dua aplikasi aktif; Parent tetap memuat perangkat nyata. Tidak ada reset data.
- Render fixture debug: Anak Home/pairing/PIN/Usage Access/bedtime/over, Parent dashboard/login/pairing/brand/report. Viewport 320dp/font 130% ditinjau untuk Home dan pairing; grid anak diperbaiki menjadi satu kolom pada ruang efektif kecil untuk mencegah tabrakan teks.
- Screenshot di `screenshots/shared-brand/`; `actual` adalah aplikasi normal, nama lain fixture. `brand` merender vector ikon yang benar-benar dipakai aplikasi.
- Pengujian ini tidak mengulangi pairing/PIN/enforcement/remote command atau pembayaran secara menyeluruh. Persetujuan visual akhir pemilik tetap terpisah.

- SHA256 kedua APK terpasang cocok build final; tidak ada baris AndroidRuntime error pada PID aktif saat pemeriksaan. Perbandingan Home: `screenshots/shared-brand/comparison.jpg`.
