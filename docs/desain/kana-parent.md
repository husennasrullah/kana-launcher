# Tampilan Kana Parent

![Delapan layar Kana Parent](tangkapan-layar/kana-parent-delapan-layar.jpg)

Tangkapan memakai data contoh. Setelah itu menu bawah diubah menjadi navy mengambang dan ukuran teks diperkecil, seperti pada [empat tab terbaru](tangkapan-layar/kana-parent-empat-tab.jpg).

## Keputusan yang berlaku

- **Acuan:** [referensi dari pemilik](referensi/kana-parent-referensi.png). Tema hitam, teal, dan kartu bergaris dari revisi lama sudah tidak dipakai.
- **Warna:** latar putih hangat, kartu navy sebagai pusat perhatian, dan aksen oranye.
- **Navigasi:** Beranda, Anak, tombol tambah oranye, Laporan, dan Akun.
- **Beranda:** sapaan memakai nama akun. Tampilkan "terakhir aktif", bukan status online. Lonceng membuka pusat notifikasi.
- **Laporan:** hari ini memakai batang per aplikasi, sedangkan 7 dan 30 hari memakai grafik harian. Ajakan upgrade hanya untuk paket Gratis.
- **Kontrol jarak jauh:** "Sudah dijalankan" hanya muncul setelah HP anak mengonfirmasi.
- **Ikon aplikasi:** memakai ikon dari HP anak, dengan huruf awal bila ikon belum ada.

Komponen bersama ada di `ui/common/ParentComponents.kt` dan `ui/common/ParentNavigationBar.kt`. Dialog masih memakai gaya Material yang diwarnai tema.

## Aset

Semua ilustrasi dibuat dengan ImageGen, dibundel di `apps/parent-app/app/src/main/res/drawable-nodpi/`, dan memakai latar transparan.

<details>
<summary>Prompt ilustrasi login: family_tablet_login.png</summary>

> Use case: illustration-story. Asset for the Kana Parent Android login. Use only the upper-left illustration of the supplied UI board as style and composition reference. Draw an Indonesian mother in a vivid orange hijab and warm ochre top beside her smiling young son in an orange shirt, sharing a dark navy tablet held in landscape. Compact waist-up scene, child on left, mother on right, both looking at the tablet. Clean warm vector-like storybook illustration, confident rounded shapes, soft flat shading, dark brown hair, small cream-orange accent rays near the boy, crisp edges. Wide composition suitable for a 3:2 banner, centered, closely framed with all faces and tablet fully visible, grounded by a small pale peach shape at bottom. Genuine transparent background with clean alpha. Illustration only, no interface, lettering, logos, watermark or frame.

</details>

<details>
<summary>Prompt ilustrasi keluarga: family_reading_orange.png</summary>

> Use case: illustration-story. Asset type: locally bundled transparent editorial illustration for an Android parental-control app header. Primary request: a warm hand-drawn vignette of a friendly Indonesian mother and her young son sitting side by side, sharing a book, with a tiny potted plant beside them, a happy everyday family moment. Style: contemporary hand-drawn lifestyle editorial illustration for a sophisticated family organization mobile app, expressive slightly imperfect dark charcoal ink outlines, flat warm orange, pale apricot and cream color fills, a few soft sage details. Friendly natural faces, simplified forms, no 3D, no gradients, no photorealism. Composition: the entire mother and child and book are visible, waist-up seated vignette, compact horizontal composition, transparent background with generous clear margins. Intended to sit on a pale cream/orange header, readable at 140dp wide. No text, no letters, no UI, no logo, no frame, no watermark. Generate original characters and artwork.

</details>
