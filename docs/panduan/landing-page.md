# Landing page Kana (Kana Launcher dan Kana Parent)

Buka [`index.html`](../../apps/landing/index.html) di browser. Folder `apps/landing/` bisa disajikan sebagai situs statis dengan seluruh isi `assets/`, `styles.css`, dan `prices.js`.

Setelah URL Google Play tersedia, ganti kedua tombol `.play-button` di `index.html` dengan tautan ke URL tersebut dan hapus keterangan “Tautan unduhan menyusul.”

## Sebelum tayang

- **Domain dan email** masih asumsi: `https://kidslaunch.id/` (dipakai di `canonical`, Open Graph, JSON-LD, `robots.txt`, `sitemap.xml`) dan `admin@kidslaunch.id` (FAQ, footer, JSON-LD). Ganti semuanya jika berbeda, lalu pastikan kotak masuk email itu aktif.
- **Harga** di kartu dan JSON-LD dibaca dari `GET /subscription/prices` setiap halaman dimuat. `prices.js` memakai API lokal port 3999 untuk file lokal dan localhost, serta `https://api.kidslaunch.id` untuk hosting. Sesuaikan domain dan CORS saat publikasi. Saat API tidak tersedia, halaman menampilkan harga yang tertulis di `index.html` (Premium Rp29.000, Family Rp49.000). Perbarui angka itu bila harga di database berubah. [Panduan SQL](harga-paket.md). Batas fitur tetap mengikuti `apps/api/src/common/constants/subscription-limits.ts`.
- **Android minimum** (8.0) mengikuti `minSdk = 26` di kedua app.

## Font dan gambar berbagi

- `assets/nunito-latin.woff2` adalah subset `brand_nunito.ttf` dari pustaka Android bersama: karakter Latin dasar, Latin-1, tanda baca umum, dan panah, dengan rentang ketebalan 400–900 (44 KB, dari 277 KB). Buat ulang dengan fontTools:

  ```bash
  fonttools varLib.instancer brand_nunito.ttf wght=400:900 -o nunito-inst.ttf
  pyftsubset nunito-inst.ttf --unicodes="U+0020-007E,U+00A0-00FF,U+0131,U+0152-0153,U+02C6,U+02DA,U+02DC,U+2000-206F,U+20AC,U+2122,U+2190-2193,U+2212" --layout-features='*' --flavor=woff2 --output-file=assets/nunito-latin.woff2
  ```

- `assets/og-image.jpg` (1200×630) adalah gambar pratinjau saat tautan dibagikan, dirender dari logo, judul, dan ilustrasi pembuka.

## Rujukan isi

Studi kasus menggambarkan keluarga fiktif dan contoh pengaturan di aplikasi. Rujukan untuk konteksnya adalah [studi dasar tentang kebiasaan daring di Indonesia](https://www.unicef.org/indonesia/id/media/23591/file/pengetahuan-kebiasaan-daring-orang-tua-anak-Indonesia-studi-dasar-2023.pdf#page=145) dan [panduan rencana penggunaan media untuk keluarga](https://www.healthychildren.org/English/family-life/Media/Pages/How-to-Make-a-Family-Media-Use-Plan.aspx).

Bagian Screen time memakai sumber berikut, dibaca pada 23 Desember 2026:

- 42,25% anak usia dini menggunakan HP (2025): data BPS yang dikutip [GoodStats](https://data.goodstats.id/statistic/42-anak-usia-dini-indonesia-sudah-gunakan-handphone-EHoyX). Angka ini belum dicocokkan ke publikasi asli [Profil Anak Usia Dini 2025](https://www.bps.go.id/id/publication/2025/12/05/0aa15c4692d4dbc27049aa33/profil-anak-usia-dini-2025.html).
- Di bawah 2 tahun tanpa screen time: pernyataan Ketua Umum PP IDAI di [ANTARA](https://jogja.antaranews.com/berita/835196/anak-kurang-dari-dua-tahun-sebaiknya-tidak-terpapar-layar-sama-sekali).
- Usia 2–4 tahun paling lama 1 jam: [WHO](https://www.who.int/news/item/24-04-2019-to-grow-up-healthy-children-need-to-sit-less-and-play-more).
- Usia 5 tahun ke atas: [AAP](https://www.healthychildren.org/English/family-life/Media/Pages/helping-kids-thrive-in-a-digital-world-AAP-policy-explained.aspx) menekankan mutu, konteks, dan percakapan. Jangan menulis angka menit untuk usia ini tanpa sumber resmi.

Klaim fitur mengikuti kode: batas per aplikasi tersedia di semua paket. Kontrol jarak jauh berisi kunci, buka kunci, kirim pesan, dan tambah waktu (15/30/60 menit) untuk Premium dan Family. Kana Parent belum punya tombol blokir aplikasi, jadi jangan dicantumkan.

## Sumber visual

- [Ilustrasi keluarga](../../apps/landing/assets/family-hero.webp) dibuat dengan ImageGen bawaan. Referensinya adalah [ilustrasi keluarga Parent App](../../apps/parent-app/app/src/main/res/drawable-nodpi/family_reading_orange.png) dan [astronot Kana Launcher](../../apps/kids-launcher/app/src/main/res/drawable-nodpi/brand_astronaut_editorial.png).
- Pratinjau [anak mode gelap](../../apps/landing/assets/kids-home-dark.webp) dan [anak mode terang](../../apps/landing/assets/kids-home-light.webp) diambil dari harness debug `KidsUiReviewActivity` (layar `home-four`) di HP Android, memakai komponen Jetpack Compose asli dengan profil fiktif Bilal: 35 menit terpakai dari jatah 90 menit. Tangkapan `screencap` 1080×2388 diperkecil ke 648×1433 WebP. Status bar, tombol navigasi, dan pegangan sidebar HP ditimpa warna latar.
- [Beranda orang tua](../../apps/landing/assets/parent-dashboard.webp) dan [kontrol jarak jauh](../../apps/landing/assets/parent-remote.webp) diambil 23 Desember 2026 dari `ParentUiReviewActivity` (layar `dashboard` dan `remote`) di emulator 1080×2400 dengan data contoh. Status bar dan garis navigasi ditimpa warna latar. Layar kontrol dipotong di bagian bawah yang kosong. Kartu contoh batas aplikasi dibuat dengan HTML, bukan tangkapan layar.
- Logo dan font Nunito berasal dari pustaka Android bersama. [Lisensi Nunito](../../apps/landing/assets/OFL-Nunito.txt).

### Prompt ilustrasi pembuka

```text
Use case: illustration-story. Asset type: transparent hero illustration for the original Indonesian Kids Launcher site. Input image 1 is a style reference only for the established warm editorial family artwork; input image 2 is a style reference only for the existing astronaut and house-brand world. Create a fresh distinctive flat editorial cutout filling a near-square canvas, centered. Scene: Indonesian parent and elementary-age child seated together on a small softly rounded periwinkle living-room bench, sharing a gentle smile as they each look at or hold their own compact Android phone; the child wears a simple homemade cardboard astronaut helmet pushed back so the child's smiling face is visible. Cozy burnt-orange sweater on the parent, pale sky-blue outfit on the child. Use a large solid warm orange/apricot sun disc behind them with one thin cream orbital arc and two small gold four-point stars around the edge. The sun and the group form one bold silhouette. A very small pile of books at foot of bench grounds the scene. Composition: slightly asymmetrical group but centered with generous transparent margins and all elements fully in frame. Style: premium illustrated children's-book cover with simple bold shapes, subtle risograph paper grain inside fills, confident deep ink navy linework, warm human faces, believable body proportions and hands. Colors: saturated tangerine #FF890A, apricot, warm ivory #FFF4E5, periwinkle blue and deep navy #172A42. This art will sit on a navy web hero beside a headline, so make outer shapes legible against dark ink. Keep any phone screens abstract with a few colored squares and no copy. No captions, text, labels, letters, logos, hard rectangular frame, wallpaper, photographic background, gradients across the transparent canvas, drop shadow outside the artwork or watermark. Actual transparent alpha in every area outside the cutout and sun.
```
