# Tampilan Kana Parent

![Delapan layar Kana Parent](tangkapan-layar/kana-parent-delapan-layar.jpg)

Tangkapan memakai data contoh. Gambar di atas dan [empat tab](tangkapan-layar/kana-parent-empat-tab.jpg) mendahului pembaruan kartu dan latar 29 Desember 2026.

## Keputusan yang berlaku

- **Acuan:** [referensi dari pemilik](referensi/kana-parent-referensi.png). Tema hitam, teal, dan kartu bergaris dari revisi lama sudah tidak dipakai.
- **Latar:** `ParentScaffold` memakai gradasi hangat dan motif orbit di tepi layar. Motif yang sama muncul pada kartu navy.
- **Kartu:** `HeroCard` untuk informasi utama, `ParentCard` untuk isi dan daftar, `FeatureRow` untuk navigasi, dan `ActionCard` untuk pintasan. `ActionPair` menumpuk dua tindakan saat ruang teks sempit.
- **Navigasi:** Beranda, Anak, tombol tambah oranye, Laporan, dan Akun.
- **Beranda:** sapaan memakai nama akun. Tampilkan "terakhir aktif", bukan status online. Lonceng membuka pusat notifikasi.
- **Laporan:** hari ini memakai batang per aplikasi, sedangkan 7 dan 30 hari memakai grafik harian. Ajakan upgrade hanya untuk paket Gratis.
- **Kontrol jarak jauh:** Kunci HP dan Buka kunci berbagi satu panel navy. Kirim pesan dan Tambah waktu mengikuti gaya pintasan beranda. Riwayat memakai teks status dan titik warna. "Sudah dijalankan" hanya muncul setelah HP anak mengonfirmasi.
- **Ikon aplikasi:** memakai ikon dari HP anak, dengan huruf awal bila ikon belum ada.

Komponen bersama ada di `ui/common/ParentComponents.kt` dan `ui/common/ParentNavigationBar.kt`. Dialog memakai `ParentAlertDialog` dan `DialogButton` di `ui/common/ParentDialogs.kt`. Beranda dengan beberapa HP anak memakai deretan pil nama.

## Aset

Ilustrasi keluarga dibuat dengan ImageGen dan disimpan di `apps/parent-app/app/src/main/res/drawable-nodpi/`. Ilustrasi tablet khusus login. Setiap `EmptyPanel` wajib menentukan ilustrasi sendiri. Beranda memakai roket, Anak memakai tas, dan Laporan tanpa HP memakai teleskop. Ilustrasi untuk daftar aplikasi, notifikasi, dan laporan kosong dibuat sebagai vektor Android di `res/drawable/empty_*.xml`.

<details>
<summary>Prompt ilustrasi login: family_tablet_login.png</summary>

> Use case: illustration-story. Asset for the Kana Parent Android login. Use only the upper-left illustration of the supplied UI board as style and composition reference. Draw an Indonesian mother in a vivid orange hijab and warm ochre top beside her smiling young son in an orange shirt, sharing a dark navy tablet held in landscape. Compact waist-up scene, child on left, mother on right, both looking at the tablet. Clean warm vector-like storybook illustration, confident rounded shapes, soft flat shading, dark brown hair, small cream-orange accent rays near the boy, crisp edges. Wide composition suitable for a 3:2 banner, centered, closely framed with all faces and tablet fully visible, grounded by a small pale peach shape at bottom. Genuine transparent background with clean alpha. Illustration only, no interface, lettering, logos, watermark or frame.

</details>

<details>
<summary>Prompt ilustrasi keluarga: family_reading_orange.png</summary>

> Use case: illustration-story. Asset type: locally bundled transparent editorial illustration for an Android parental-control app header. Primary request: a warm hand-drawn vignette of a friendly Indonesian mother and her young son sitting side by side, sharing a book, with a tiny potted plant beside them, a happy everyday family moment. Style: contemporary hand-drawn lifestyle editorial illustration for a sophisticated family organization mobile app, expressive slightly imperfect dark charcoal ink outlines, flat warm orange, pale apricot and cream color fills, a few soft sage details. Friendly natural faces, simplified forms, no 3D, no gradients, no photorealism. Composition: the entire mother and child and book are visible, waist-up seated vignette, compact horizontal composition, transparent background with generous clear margins. Intended to sit on a pale cream/orange header, readable at 140dp wide. No text, no letters, no UI, no logo, no frame, no watermark. Generate original characters and artwork.

</details>
