# Tampilan Kana Launcher

| Gelap (bawaan) | Terang |
|---|---|
| <img src="../../apps/landing/assets/kids-home-dark.webp" width="260" alt="Beranda mode gelap"> | <img src="../../apps/landing/assets/kids-home-light.webp" width="260" alt="Beranda mode terang"> |

Tangkapan memakai data contoh dan dipakai juga di landing page.

## Keputusan yang berlaku

- **Suasana:** malam dengan latar slate navy. Mode terang memakai krem dan navy. Ikon matahari atau bulan di kanan atas mengganti mode, dan pilihannya tersimpan di HP.
- **Kartu kategori:** mode gelap memakai warna gelap yang senada dengan latar, berisi ilustrasi, ajakan, jumlah aplikasi, dan panah. Kartu pastel sudah ditolak pemilik.
- **Header:** logo, sapaan, astronot, dan sisa waktu tetap diam saat kartu digulir. Di layar pendek atau huruf besar, header ikut bergulir dan kartu menjadi satu kolom. [Contoh huruf besar dan offline](tangkapan-layar/kana-launcher-offline-font-besar.png).
- **Data:** tidak ada badge, streak, atau fitur contoh yang tidak benar-benar tersedia.
- **Ukuran sentuh:** tombol orang tua minimal 48 dp, angka PIN 60 dp.

Kode utama ada di `ui/home/`, `ui/components/KidsDesignSystem.kt`, dan `ui/theme/KidsTheme.kt`.

## Acuan

- [Konsep beranda kedua aplikasi](referensi/beranda-kedua-app-konsep.png)
- [Konsep mode terang](referensi/kana-launcher-konsep-terang.png)

Keduanya mockup ImageGen dengan data contoh, bukan tangkapan aplikasi.

## Aset

- **Astronot:** `brand_astronaut_editorial.png`. Prompt ada di [identitas visual](identitas-visual.md#prompt-final-astronot).
- **Ikon kategori:** tujuh ilustrasi `category_*.webp` di `packages/shared/android-shared/`, dipakai juga oleh Kana Parent. Ukurannya 256 × 256 px, WebP lossless dengan alpha.

<details>
<summary>Prompt ImageGen per ikon</summary>

Prompt tetap, dengan `SUBJECT` diganti sesuai kategori.

```text
Use case: illustration-story. Asset: a single transparent category icon, intended for a 64dp Android launcher card for ages 3–9. Reference image is the approved two-app mockup, use the flat editorial astronaut and left grid illustration style for inspiration. Subject: SUBJECT. Draw one compact centered silhouette in a square canvas with uniform approximately 12% fully transparent padding. Characteristic signature shared across the series: one tiny floating golden four-point star with a deep-navy contour in the upper-right corner, clearly separated from the subject; a small warm-cream highlight inside the subject. Style: flat graphic storybook sticker, thick smooth dark slate navy outline about 3–4% of subject width and thin darker internal lines, simple rounded geometric shapes, high contrast, 3–4 flat colors matching approved mockup, flat fill. Subject legible at 64dp with minimal details. Slightly asymmetrical hand-drawn charm, consistent stroke and perspective. Truly transparent background with alpha, including gaps; no background tile, shadow, roots, texture, gradient, gloss, 3D, words, frame or other elements. Give the main silhouette about 70% of square width and center it optically.
```

- **belajar** — a closed periwinkle school notebook with a bold cream planetary-orbit emblem and a chunky golden pencil resting diagonally on it, clearly a learning kit
- **game** — a chunky cream game controller with a navy d-pad and a pair of orange and cyan buttons
- **video** — a small front-facing coral cinema clapperboard with thick striped top and a bold cream play triangle centered on the lower body
- **musik** — a pair of rounded mint over-ear headphones with golden earpad accents and a simple navy band
- **kreativitas** — a round cream painter's palette with three bold coral, blue and yellow paint wells plus a thick orange-tipped diagonal brush
- **baca** — an open mint storybook in straight-on view, with cream page edges and two large simple curved cream marks per page
- **lainnya** — an open compact periwinkle toy treasure chest from which a large orange four-point star peeks out, representing the collection of other apps

</details>
