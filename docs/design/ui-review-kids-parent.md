# Review UI Kids Launcher dan Parent App

**22 Desember 2026** · Audit layar utama, penghubungan dua HP, dan status harian.

Identitas kedua app sudah konsisten lewat logo rumah-bintang, Nunito, dan aksen oranye. Pertahankan tema malam dan kartu kategori gelap di Kids Launcher, serta permukaan terang dan dock navy di Parent App. Prioritasnya adalah memperjelas apa yang harus dilakukan berikutnya, mulai dari menghubungkan HP sampai memilih aplikasi atau mengatur jadwal.

## Temuan

| Prioritas | Area | Temuan dan dampak |
| --- | --- | --- |
| P0 | Hubungkan HP anak | Parent meminta perangkat dijadikan aplikasi Home sebelum kode dimasukkan. Kids Launcher justru membuka kode lebih dulu, lalu PIN, izin akses penggunaan, dan pengaturan Home. Di screenshot HP kecil, banner dan instruksi berulang juga mendorong kode ke bawah. Pembaca yang mengikuti panduan bisa mencari pengaturan yang belum waktunya dibuka. [Instruksi Parent](../../apps/parent-app/app/src/main/java/com/kidslaunch/parent/ui/pairing/PairingScreen.kt#L121) · [Urutan Kids](../../apps/kids-launcher/app/src/main/java/com/kidslaunch/launcher/ui/KidsRootViewModel.kt#L168) · [Screenshot](screenshots/shared-brand/parent-small-pairing.png) |
| P1 | Beranda Kids | Ilustrasi kategori sudah membantu anak mengenali pilihan. Logo, sapaan, astronot, dan kartu waktu menghabiskan ruang sebelum pilihan pertama. Kode terbaru sudah mengecilkan ilustrasi dan membuat header ikut bergulir di layar pendek atau font besar. Ukur lagi ruang yang tersisa untuk kartu ketika header berisi peringatan koneksi. Label “Waktu bermainmu” bisa dibuat lebih spesifik menjadi “Sisa waktu bermain”. [Beranda](../../apps/kids-launcher/app/src/main/java/com/kidslaunch/launcher/ui/home/HomeScreen.kt#L61) · [Indikator waktu](../../apps/kids-launcher/app/src/main/java/com/kidslaunch/launcher/ui/home/ScreenTimeBar.kt#L29) · [Screenshot font besar](screenshots/shared-brand/child-small-home.png) |
| P1 | Beranda Parent | Kartu anak sudah muncul sebelum kalender dan banner pada screenshot Desember. Kalender hanya menyorot tanggal hari ini, sedangkan tindakan rutin seperti mengatur jadwal dan izin aplikasi ada di detail anak. Label “Terhubung” memakai `lastSeenAt` dan bisa menghasilkan “Terhubung Belum pernah terhubung” jika tanggal kosong. Gunakan “Terakhir aktif …” saat tanggal tersedia, dengan kalimat tersendiri untuk tanggal kosong. [Screenshot](screenshots/parent-improvements/dashboard.png) · [Dashboard](../../apps/parent-app/app/src/main/java/com/kidslaunch/parent/ui/dashboard/DashboardScreen.kt#L44) · [Kartu anak](../../apps/parent-app/app/src/main/java/com/kidslaunch/parent/ui/dashboard/DeviceCard.kt#L30) |
| P2 | Waktu habis dan kontrol jarak jauh | Layar waktu habis memberi anak satu tindakan jelas. Setelah permintaan berhasil di API, teks “Ayah/Bunda sudah diberi tahu” menyiratkan kepastian yang belum ditunjukkan oleh status di layar. Parent sudah membedakan pengiriman dan eksekusi di riwayat, tetapi harus menjelaskannya lewat paragraf. Perjelas status langsung pada tindakan dan gunakan “Permintaan terkirim” di layar anak. [Layar istirahat](../../apps/kids-launcher/app/src/main/java/com/kidslaunch/launcher/ui/lock/LockScreens.kt#L60) · [Status permintaan](../../apps/kids-launcher/app/src/main/java/com/kidslaunch/launcher/ui/KidsRootViewModel.kt#L145) · [Kontrol jarak jauh](../../apps/parent-app/app/src/main/java/com/kidslaunch/parent/ui/remotecontrol/RemoteControlScreen.kt#L108) |

Laporan versi terbaru sudah memakai batang per aplikasi untuk **Hari ini**, grafik harian untuk rentang **7/30 hari**, dan keterangan paket yang sesuai. Gunakan struktur itu saat memverifikasi laporan. Screenshot Desember masih menampilkan versi grafik sebelumnya. [Kode laporan](../../apps/parent-app/app/src/main/java/com/kidslaunch/parent/ui/reports/ReportScreen.kt#L146) · [Catatan revisi](../../kids-launcher-saas-plan.md#sub-task-33--perbaikan-tampilan-dan-ikon-aplikasi-asli-2026-12-21)

## Usulan visual

### Kids Launcher

- **Latar lebih tenang.** Coba versi slate navy yang lebih redup dari biru sekarang. Fokuskan cahaya dan beberapa bintang di sekitar astronot. Redupkan awan yang melintas di belakang sapaan dan sederhanakan tekstur di area grid. Judul krem dan ilustrasi akan lebih menonjol. [Latar sekarang](../../apps/kids-launcher/app/src/main/java/com/kidslaunch/launcher/ui/components/KidsDesignSystem.kt#L57)
- **Kartu lebih seragam.** Pertahankan bentuk kartu gelap yang disukai pemilik. Dekatkan tingkat terang biru, oker, ungu, dan hijau tua agar satu kategori tidak terlihat seperti tombol utama. Samakan ukuran optis ilustrasi dan ketebalan garisnya. Sejajarkan judul, jumlah aplikasi, dan posisi panah di setiap baris, termasuk saat ajakan membungkus. [Kartu kategori](../../apps/kids-launcher/app/src/main/java/com/kidslaunch/launcher/ui/home/HomeScreen.kt#L169)
- **Tipografi lebih jelas.** Gunakan sapaan sebagai teks terbesar, judul kategori sebagai elemen terkuat di dalam kartu, dan metadata sebagai teks sekunder dengan kontras yang cukup. Pada indikator waktu, tonjolkan angka dan gunakan satu baris label. [Tipografi tema](../../apps/kids-launcher/app/src/main/java/com/kidslaunch/launcher/ui/theme/KidsTypography.kt) · [Indikator waktu](../../apps/kids-launcher/app/src/main/java/com/kidslaunch/launcher/ui/home/ScreenTimeBar.kt#L29)

### Parent App

- **Kurangi lapisan kartu.** Di beranda, angka waktu layar saat ini berada dalam kartu putih di dalam kartu abu hangat. Coba satu kartu putih dengan garis tepi tipis di atas latar krem. Gunakan satu garis pemisah untuk nama anak dan pemakaian, serta jarak vertikal yang konsisten untuk mengelompokkan isi. [Kartu perangkat](../../apps/parent-app/app/src/main/java/com/kidslaunch/parent/ui/dashboard/DeviceCard.kt#L30)
- **Perjelas hierarki warna dan angka.** Besarkan nama anak dan dua angka waktu layar, pertahankan label dengan gaya kalimat, serta ganti huruf kapital penuh pada judul ringkasan. Gunakan navy untuk teks utama dan oranye untuk progres serta tindakan utama. Pakai ilustrasi keluarga di onboarding atau saat belum ada HP anak terhubung agar ilustrasi punya ruang tampil. [Dashboard](../../apps/parent-app/app/src/main/java/com/kidslaunch/parent/ui/dashboard/DashboardScreen.kt#L44)
- **Rapikan dock.** Pertahankan bentuk navy dan tombol tambah oranye. Ringankan bayangan, pakai keluarga ikon dengan bobot yang konsisten, samakan posisi label, serta cek keterbacaan tab aktif dan nonaktif. [Screenshot dock](screenshots/parent-improvements/dashboard.png)

Mulai dengan perbandingan beranda pada ukuran yang sama menggunakan fixture yang sama. Di Kids, periksa apakah ilustrasi dan label kategori terbaca sebagai satu kelompok dan semua panah rata. Di Parent, periksa apakah mata langsung menemukan nama anak dan angka waktu layar. Setelah itu, terapkan keputusan warna, garis tepi, dan tipografi ke layar penghubungan serta laporan. Slate navy yang lebih redup dan kartu Parent satu lapis adalah usulan yang terlihat di mockup.

## Rencana improvement

1. **P0 · Samakan panduan penghubungan HP.** Taruh kode dan waktu berlaku tepat setelah judul di Parent. Pakai “Hubungkan HP anak” untuk tindakan di HP orang tua dan “Masukkan kode penghubung” untuk instruksi di HP anak. Jelaskan urutan kode → PIN → izin penggunaan → pilih aplikasi Home. Tampilkan hasil penghubungan dan langkah berikutnya. Selesai ketika orang tua bisa mengikuti alur dua HP, termasuk kode salah atau kedaluwarsa, dengan tombol pemulihan yang terlihat.
2. **P1 · Padatkan beranda Kids.** Mulai dari jarak antarelemen dan tinggi gabungan area sapaan serta waktu. Pakai satu strip “Sisa waktu bermain” dengan angka dominan dan progres yang bisa dibaca TalkBack. Pertahankan bentuk kartu, ilustrasi, ajakan, jumlah aplikasi, serta panah. Di viewport 390dp dengan font 100%, targetkan dua baris kartu utuh bila fixture punya empat kategori. Di 320dp atau font 150%, prioritaskan keterbacaan, gulir yang lancar, dan akses ke kategori. Uji buka aplikasi dan kembali ke posisi kategori semula. Ikon dan label kategori yang konsisten juga dipakai Google Kids Space untuk membantu anak menemukan jenis konten. [Google Kids Space](https://support.google.com/kidsspace/answer/14104155?hl=en)
3. **P1 · Dekatkan tindakan Parent ke kartu anak.** Padatkan kartu ke nama, aktivitas terakhir, dan waktu layar. Letakkan “Atur jadwal” dan “Kelola aplikasi” di kartu anak atau tepat setelahnya, dengan konteks anak yang jelas untuk akun multi-HP. Pindahkan kalender dekoratif dari beranda dan gunakan ilustrasi keluarga di layar awal atau keadaan belum terhubung. Selesai ketika dua pengaturan itu dapat dibuka sekali ketuk dari kartu yang benar serta ringkasan tetap jelas saat data lama, kosong, atau tanpa batas harian. Family Link memberi contoh pengelompokan jadwal di bawah waktu layar anak. [Family Link](https://support.google.com/families/answer/15938652?hl=en)
4. **P2 · Perjelas status dan uji perangkat.** Gunakan status spesifik untuk permintaan waktu dan perintah jarak jauh sesuai respons yang tersedia, seperti “Menunggu HP anak” dan “Sudah dijalankan”. Cek Kids dengan aplikasi asli, kategori panjang, akses waktu habis, dan jaringan putus. Cek Parent dengan 0/1/beberapa HP anak, data pemakaian lama, nama panjang, laporan tiap rentang, serta perangkat yang belum mengonfirmasi perintah. Uji kedua app di 320 dan sekitar 390dp, font 100% dan 150%, gesture serta navigasi tiga tombol, dan TalkBack. Tambahkan uji grid Kids di lebar 600dp. Target sentuh kontrol minimal 48dp. [Aksesibilitas Compose](https://developer.android.com/develop/ui/compose/accessibility/api-defaults#minimum-touch-targets) · [Ukuran layar Android](https://developer.android.com/develop/adaptive-apps/guides/use-window-size-classes)

## Mockup beranda

[Konsep beranda Kids dan Parent](references/kids-parent-home-concept.png) · 1448 × 1086 px · ImageGen bawaan.

Kiri menampilkan beranda anak dengan empat kategori gelap, astronot, dan sisa waktu bermain. Kanan menempatkan aktivitas serta dua pengaturan rutin di dekat kartu anak. Nama dan angka adalah data contoh. Mockup mengeksplorasi navy yang lebih redup dan memperlihatkan inset Android generik. Gunakan token warna, aset, ikon aplikasi asli, dan perilaku layar penuh dari aplikasi saat implementasi. Baris “55 dari 90 menit” di bawah progres Kids bisa dihapus karena angka sisa sudah terlihat di atasnya.

<details>
<summary>Prompt ImageGen</summary>

```text
Use case: ui-mockup
Asset type: one high-fidelity side-by-side design review image with two original Android portrait app screenshots, Kids Launcher Anak and Kids Launcher Orang Tua. This is an incremental visual proposal for the supplied original app.
Input images: first image is the archived left-screen Kids Home design reference (house-star mark, astronaut illustration, outlined category graphics and card shape), second image is the archived right-screen Parent dashboard design reference (house-star mark, typography, warm surfaces and navy dock). Treat both only as visual references for existing brand, composition and components. Use only fictitious fixture data Bilal and usage 35 min of 90 min.
Composition: wide white or warm gray canvas with exactly two equal, straight-on full rectangular portrait app surfaces side by side and small gutters, no device frames, no presentation headers, no perspective. Each is a realistic approx 390×844dp viewport at common scale, with Android navigation inset at bottom. Faithful Nunito-style typography, real Compose feasible spacing. Readable Indonesian text.
Left screen: logo lockup “Kids Launcher” and small “Anak” with original house-star emblem. Dark slate navy night backdrop with a few subdued stars. Compact greeting row “Halo, Bilal!” and “Mau main apa hari ini?” with the same friendly flat editorial astronaut on the right, 115–130dp tall. One compact darker blue strip “Sisa waktu bermain” with a prominent “55 menit” and a thin mint progress bar showing 55/90 remaining. Then “Jelajahi duniamu” and a functional two-column grid, four complete cards before the fold. Preserve original rounded tablet card geometry and illustration, centered warm-cream names, original one-line invitation below each, bottom row tiny application count and orange arrow; dark tone-on-tone rich backplates (muted blue, ochre, plum and teal), hand-drawn dark-outline category illustrations for “Belajar” with “Temukan hal baru”, “Game” with “Saatnya seru-seruan”, “Kreativitas” with “Buat karya hebat” and “Baca” with “Jelajahi cerita”. Small counts once per card: “2 aplikasi”, “1 aplikasi”, “2 aplikasi”, “1 aplikasi” respectively. Control touches comfortably large. Keep colors dark, no pastels, no fuzzy glow.
Right screen: bright cream quiet family companion. Identical lockup “Kids Launcher” and small “Orang Tua”. A compact heading “Aktivitas anak”. One mostly-white lightly outlined card, little round B initial, “Bilal”, “Terakhir aktif 2 menit lalu”, and a chevron to device detail. “Waktu layar hari ini”, “35 menit” with small “Terpakai”, and “55 menit” with small “Tersisa”; thin orange bar filled about 39%, small “Batas harian 90 menit”. Keep all these within the one grouped card; no deep nested cards. Immediately below, two calm native-looking outlined shortcuts “Atur jadwal” and “Kelola aplikasi”. A small flat section “Paling lama hari ini”, with one row “Khan Academy” and “21 menit”. Leave natural breathing room. Retain the existing fixed navy bottom dock with four destinations “Beranda”, “Anak”, “Laporan”, “Akun”, and the central orange plus control for connecting a device, roughly as the reference. Only marks and controls described, no calendar, fictional analytics, or lifestyle banner. No brand names outside described content. Text should be spelled verbatim and sized as real app UI. Flat polished native render, crisp pixels, no generated nonsense, no shadows beyond subtle native elevation.
```

</details>

### Revisi polish

[Mockup polish dua beranda](references/kids-parent-home-polish.png) · 1448 × 1086 px · ImageGen bawaan, revisi dari konsep di atas.

Kids memakai latar slate navy yang lebih tenang, indikator waktu yang lebih ringkas, dan grid kategori yang sejajar. Parent memakai kartu aktivitas putih satu lapis, label bergaya kalimat, angka waktu yang menonjol, dan dock navy. Mockup menggunakan data contoh dan ukuran ilustratif. Proporsi, jarak, dan target sentuh akan diperiksa lewat render native saat implementasi.

<details>
<summary>Prompt revisi ImageGen</summary>

```text
Use case: ui-mockup, refined design preview for two original Android apps.
Primary request: render one high-fidelity image of both proposed Kids Launcher home screens, side by side. The provided prior concept board is the visual reference and is to be refined. Retain the brand, familiar placements, original astronaut and hand-drawn icons, dark kids theme, and light parent theme. These are realistic product screens with fixture content, not a presentation poster. Show each full flat 390×844dp phone viewport at matching scale on a clean wide ivory canvas, small gutter, no hardware frames, no perspective, no extra captions. Compose-like Nunito typography, consistent stroke widths and spacing. Preserve the original house-star mark and wordmark on both screens. Nav elements should have practical touch targets. Keep clear Android safe areas.
LEFT, Kids Launcher Anak. Quiet matte slate navy, with a few little stars around the original small editorial astronaut, and a subtle dark hill silhouette near the bottom. Keep the field behind the greeting and cards calm and solid. Text in order: “Kids Launcher”, “Anak”, “Halo, Bilal!”, “Mau main apa hari ini?”. Then a single compact navy-raised strip with “Sisa waktu bermain” on the left and “55 menit” on the right. Thin mint progress bar about 61 percent filled directly underneath. No repeated 55/90 caption. Then “Jelajahi duniamu” and a balanced grid with four complete equal-height cards. Keep existing round-corner shape and equal darkness across muted blue, ochre, plum and teal backgrounds. Align all four simple hand-drawn outlined icons at the same optical size, the names on a line, and the app counts and small orange arrow circles on the same baseline. Card text verbatim: “Belajar” / “Temukan hal baru” / “2 aplikasi”; “Game” / “Saatnya seru-seruan” / “1 aplikasi”; “Kreativitas” / “Buat karya hebat” / “2 aplikasi”; “Baca” / “Jelajahi cerita” / “1 aplikasi”. Transform the cloudy wallpaper of the reference into the calmer backdrop, keep existing kid-friendly character.
RIGHT, Kids Launcher Orang Tua. Warm barely cream background, white card, dark navy text, orange reserved for meaningful accents. Keep the brand header “Kids Launcher”, “Orang Tua” on one compact block and section title “Aktivitas anak”. One single flat card outlined lightly with the circular “B” initials, “Bilal”, “Terakhir aktif 2 menit lalu”, chevron, and a light divider. Within the same white surface, use sentence case “Waktu layar hari ini”, prominent “35 menit” and “55 menit” with labels “Terpakai” and “Tersisa”. Add a thin orange progress bar about 39 percent filled and small secondary text “Batas harian 90 menit”. Outside the single card and immediately below, retain two tidy quiet outline shortcuts “Atur jadwal” and “Kelola aplikasi”. Then a simple row with “Paling lama hari ini”, “Khan Academy”, and “21 menit”. Anchor the original navy dock with consistently weighted icons and labels “Beranda”, “Anak”, “Laporan”, and “Akun”, and a central orange plus. Keep subtle native elevation only under the dock. No calendar, marketing banner, extra stats, or decorative text. Spell all Indonesian words exactly. Keep Polish modest and feasible in Android Compose, no gradients on cards, no gloss, no effects.
```

</details>

## Aset ikon kategori

ImageGen bawaan menghasilkan tujuh ilustrasi transparan, satu generasi per kategori, dengan [mockup polish](references/kids-parent-home-polish.png) sebagai acuan gaya. Aset dinormalisasi ke 256 × 256 px, disimpan sebagai WebP lossless dengan alpha di modul Android bersama, lalu dipakai oleh kartu Kids dan pemilih kategori Parent. Bintang emas empat sudut, garis navy tebal, dan highlight krem mengikat keseluruhan set. Belajar memakai buku catatan planet agar mudah dibedakan dari Baca yang memakai buku cerita terbuka.

| Kategori | Aset |
| --- | --- |
| Belajar | [belajar](../../packages/shared/android-shared/src/main/res/drawable-nodpi/category_belajar.webp) |
| Game | [game](../../packages/shared/android-shared/src/main/res/drawable-nodpi/category_game.webp) |
| Video | [video](../../packages/shared/android-shared/src/main/res/drawable-nodpi/category_video.webp) |
| Musik | [musik](../../packages/shared/android-shared/src/main/res/drawable-nodpi/category_musik.webp) |
| Kreativitas | [kreativitas](../../packages/shared/android-shared/src/main/res/drawable-nodpi/category_kreativitas.webp) |
| Baca | [baca](../../packages/shared/android-shared/src/main/res/drawable-nodpi/category_baca.webp) |
| Lainnya | [lainnya](../../packages/shared/android-shared/src/main/res/drawable-nodpi/category_lainnya.webp) |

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

## Verifikasi di Vivo melalui ADB

Kedua APK debug terpasang di Vivo V2248, Android 15. SHA-256 APK di HP cocok dengan build. Build dilakukan bergantian dengan satu worker dan heap maksimum 768 MB. Unit test lulus sebanyak 82 di Kids dan 46 di Parent. Tangkapan memakai fixture dari app native dengan lebar 390 dp/font 100% dan 320 dp/font 150%. Area status bar Parent disamarkan untuk menjaga privasi.

- **Kids** — Empat kartu tampil utuh di beranda. Ketujuh ikon bisa dilihat dengan menggulir grid. Ketukan kategori dan tombol kembali mengembalikan posisi grid yang sama. Form kode, peringatan offline, dan status permintaan waktu juga diperiksa. [Beranda](screenshots/polish-vivo/kids-home.png) · [Setelah kembali dari kategori](screenshots/polish-vivo/kids-back-category.png) · [Offline dan font 150%](screenshots/polish-vivo/kids-small-offline.png)
- **Parent** — Pintasan jadwal dan aplikasi membuka layar fixture yang tepat. Tujuh ikon muncul di pemilih kategori. Ketukan buat ulang kode memperlihatkan kondisi aktif setelah kode kedaluwarsa. Pada 320 dp/font 150%, label dock terbaca utuh dan daftar bisa digulir ke kartu HP kedua. [Beranda](screenshots/polish-vivo/parent-home.png) · [Font 150%](screenshots/polish-vivo/parent-small-multi.png) · [Pemilih kategori](screenshots/polish-vivo/parent-category.png)

[Catatan bukti dan checksum](screenshots/polish-vivo/visual-evidence.json) mencakup dua app, sepuluh pemeriksaan fixture, dan file sumber yang dirender. Pairing dua HP dengan backend, TalkBack manual, layout tablet, dan launcher yang berjalan sebagai Home anak dengan aplikasi asli masih perlu diuji.

## Mode terang dan gelap Kids Launcher

[Konsep mode terang](references/kids-home-light-concept.png) · 844 × 1864 px · ImageGen bawaan, dengan beranda gelap yang dirender di Vivo sebagai referensi. Implementasi memakai ulang logo, ilustrasi astronot, dan tujuh ikon kategori. Kedua mode punya latar, warna teks, permukaan, dan indikator waktu yang sesuai. Ikon matahari atau bulan di kanan atas beranda mengganti mode. Gelap adalah nilai bawaan. Pilihan disimpan di DataStore `launcher_appearance` di HP anak.

Di Vivo, pergantian tema dan buka ulang beranda sudah diuji lewat ADB. Tombol Orang tua memakai komponen yang sama di launcher biasa dan pratinjau. Dialog di pratinjau hanya menampilkan layout PIN, dengan tombol Batal yang bisa ditekan. [Mode gelap](screenshots/kids-appearance-vivo/parent-button-dark.png) · [Mode terang](screenshots/kids-appearance-vivo/parent-button-light.png) · [Bukti pengujian](screenshots/kids-appearance-vivo/visual-evidence.json)

<details>
<summary>Prompt ImageGen</summary>

```text
Use case: ui-mockup. One portrait Android screen of Kids Launcher Anak in its proposed Light mode. Input image is the existing approved implementation's dark Home screenshot and is the exact layout and character reference. Make a color-mode translation and add one reachable moon icon toggle in the top right, balanced with the existing Kids Launcher wordmark. Preserve the existing astronaut illustration, Nunito-style type, location and proportions of the header, four rounded category cards, original recognizable category drawings, and circle orange arrow accents. Use warm ivory #FFF7EB to pale cream #F8EBD9 for the background, a quiet almost unnoticeable warm tonal landscape at bottom, no heavy starfield, navy #243957 typography, pale white/cream card surfaces #FFFCF6 with thin perceptible outline whose tint echoes each category instead of rainbow pastel fills, a warm cream time strip with deep forest green label and progress. Preserve the labels verbatim: “Kids Launcher”, “Anak”, “Halo, Bilal!”, “Mau main apa hari ini?”, “Sisa waktu bermain”, “55 menit”, “Jelajahi duniamu”, “Belajar”, “Temukan hal baru”, “Game”, “Saatnya seru-seruan”, “Kreativitas”, “Buat karya hebat”, “Baca”, “Jelajahi cerita”, “1 aplikasi”. No extra labels or headings. No device frame, poster text, gradients on controls, or shadows. Flat exact viewport, practical native UI controls and contrast. The screenshot fills the generated image.
```

</details>
