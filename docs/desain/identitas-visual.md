# Identitas visual

Satu merek dengan dua suasana: Kana Launcher bertema malam (dengan pilihan terang) dan Kana Parent bertema terang.

## Nama

- **Kana Launcher** untuk aplikasi di HP anak. Rencana judul Play Store: "Kana Launcher: Beranda Anak".
- **Kana Parent** untuk aplikasi di HP orang tua. Rencana judul Play Store: "Kana Parent: Parental Control".
- Paket berbayar bernama **Kana Premium** dan **Kana Family**.

## Warna, font, dan bentuk

Sumbernya `packages/shared/android-shared/src/main/java/com/kidslaunch/shared/brand/BrandDesign.kt`.

| Token | Nilai |
|---|---|
| Oranye | `#FF890A` |
| Oranye untuk teks | `#A84B00` |
| Navy | `#243957` |
| Krem | `#FFF4E5` |

- Font Nunito (`res/font/brand_nunito.ttf`) dipakai di kedua aplikasi. Kode penghubung memakai monospace.
- Sudut: field 16 dp, tombol 20 dp, kartu 24 dp, dialog 28 dp.
- `BrandLockup` menampilkan logo dan nama aplikasi.

## Logo dan ikon

Logo rumah dengan bintang dibuat sebagai VectorDrawable di resource `android-shared`:

- `drawable/brand_mark.xml` dan `brand_mark_light.xml`: logo.
- `mipmap-anydpi-v26/brand_launcher_child.xml` dan `brand_launcher_parent.xml`: ikon aplikasi.
- `drawable/brand_icon_child.xml` dan `brand_icon_parent.xml`: gambar depan ikon. Bintang untuk anak, dua figur untuk orang tua.
- `drawable/brand_notification.xml`: ikon notifikasi.

## Ilustrasi

Astronot di Kana Launcher adalah `brand_astronaut_editorial.png`, dibuat dengan ImageGen. Ilustrasi Kana Parent dan prompt-nya ada di [dokumen Kana Parent](kana-parent.md#aset).

### Prompt final astronot

> Use case: illustration-story. Asset type: transparent hero illustration bundled locally in the children's edition of a family Android app. Primary request: one friendly little astronaut companion sitting on a small crescent moon and waving, with a tiny orange star beside the astronaut. The entire original character, crescent and star visible, compact centered vignette, generous transparent margins. Style: warm hand-drawn lifestyle editorial illustration, slightly imperfect charcoal/navy ink outlines, subtle paper-pencil texture within filled shapes, flat cream, warm orange #FF890A, muted periwinkle and navy #243957 fills. Sophisticated yet friendly family organization app aesthetic, matching an ink-and-flat-color editorial drawing of an Indonesian mother and child sharing a book. Friendly simple smiling face visible inside a round helmet, cream suit, orange details. Must read clearly on a dark navy mobile app background at 150dp; predominantly light cream shapes with crisp dark contours. No 3D, no clay toy, no photorealism, no gradients. Transparent background, no scenery, no lettering, no text, no logo, no UI, no frame, no watermark.
