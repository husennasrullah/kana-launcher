# AGENTS.md — Panduan kerja AI agent

Panduan ini berlaku untuk semua agent (Codex, Claude Code, Bob, dan lainnya). Isinya aturan dan fakta yang masih berlaku. Bila berbeda dengan kode, percayai kode lalu perbaiki dokumennya.

| Butuh | Baca |
|---|---|
| Daftar semua dokumen | [docs/README.md](docs/README.md) |
| Pekerjaan yang masih terbuka | [docs/rencana/rencana-kerja.md](docs/rencana/rencana-kerja.md) |
| Alur sistem, database, token | [docs/teknis/arsitektur.md](docs/teknis/arsitektur.md) |
| Endpoint dan contoh request | [docs/teknis/api.md](docs/teknis/api.md) dan [koleksi Postman](docs/postman/) |
| Build, pasang APK, uji di HP | [docs/panduan/uji-perangkat.md](docs/panduan/uji-perangkat.md) |
| Alasan keputusan lama | [docs/rencana/riwayat-sub-task.md](docs/rencana/riwayat-sub-task.md) (arsip) |

## Produk

**Kana** adalah parental control untuk anak usia 3–9 tahun, dengan dua aplikasi Android dan satu API.

| Komponen | Folder | Package id | Peran |
|---|---|---|---|
| **Kana Launcher** | `apps/kids-launcher/` | `com.kidslaunch.launcher` | Launcher di HP anak, menggantikan layar utama |
| **Kana Parent** | `apps/parent-app/` | `com.kidslaunch.parent` | Aplikasi kontrol di HP orang tua |
| **API** | `apps/api/` | – | NestJS, Prisma, PostgreSQL, Redis |
| Pustaka Android bersama | `packages/shared/android-shared/` | – | Enum, desain, adapter JSON, enkripsi token |
| Landing page | `apps/landing/` | – | Situs statis |

- Kana Parent **bukan** launcher. Jangan menyebutnya launcher.
- Package id, nama kelas, folder `kids-launcher`, dan domain `kidslaunch.id` sengaja belum diganti. Tanya pemilik sebelum mengubahnya.
- Dokumen lama memakai nama "Kids Launcher" dan "Parent App" untuk dua aplikasi yang sama.

## Aturan kerja dengan pemilik (wajib)

1. **Jangan menjalankan container, database, atau proses di mesin pemilik tanpa bertanya.** Yang sudah diizinkan hanya container dev `kl_dev_pg` dan `kl_dev_redis` beserta API dev. Jangan dihapus tanpa perintah.
2. **Jangan sentuh container proyek lain** (`keluarga_*`, `resto_*`, `otel-collector`, `jaeger`, `portainer`, `stirling-pdf`).
3. **Jawab dalam bahasa Indonesia, santai, singkat, dan jujur.** Sebut apa yang sudah diuji dan apa yang belum. Lolos build atau `tsc` belum berarti selesai.
4. **Kerjakan sampai ada hasil konkret.** Jangan berhenti di usulan, dan jangan meminta konfirmasi ulang untuk langkah yang sudah diizinkan.
5. **Satu pekerjaan per giliran.** Daftar pekerjaan terbuka bukan perintah untuk mengerjakan semuanya. Setelah selesai, perbarui `rencana-kerja.md` dan jangan menghapus item todo yang sudah dicentang.
6. **HP pemilik:** pasang APK dengan `-r`. Jangan uninstall, menghapus data, menebak atau mengubah PIN, mengganti launcher bawaan, atau memberi izin lewat ADB tanpa persetujuan.
7. **Hemat RAM:** pilih HP lewat ADB daripada emulator, dan build Android satu per satu.
8. **Jangan menulis rahasia di dokumen:** token, password, PIN, isi `.env`, atau kredensial Firebase.
9. **Tangkapan layar HP bisa merekam notifikasi pribadi.** Periksa dan potong gambarnya sebelum disimpan di repo.
10. Jangan menjalankan sub-agent kecuali diminta.
11. **Komi (Kana Pet, K30) dijeda sejak 28 Desember 2026.** Komi dinonaktifkan sementara di Kana Launcher (`KOMI_ENABLED = false`). Pertahankan kode, aset, dan progres. Aktifkan kembali atau lanjutkan pengembangan hanya jika pemilik secara khusus meminta melanjutkan Komi.

12. **Jangan mengerjakan perubahan aplikasi langsung di VPS.** Akses VPS hanya untuk konfigurasi yang diminta secara eksplisit oleh pemilik. Jangan mengedit, mengunggah, atau menghapus kode, aset, maupun berkas rilis aktif atau cadangan secara manual di VPS. Kerjakan dan uji perubahan di lokal. Saat diminta deploy ke staging, commit dan push ke branch `staging`, lalu verifikasi GitHub Actions. Jika push atau workflow gagal, laporkan kendalanya. Jangan beralih ke deploy manual.

## Aturan produk

- **Batas paket ditegakkan di API.** Aplikasi Android hanya menampilkan UI sesuai respons server.
- **Perlindungan anak tidak boleh mudah dilewati.** Back dimatikan di `HomeActivity`. `UsageTrackingService` dan `AppProtectionService` menarik pulang aplikasi yang tidak diizinkan.
- **Jangan menambahkan kembali `startLockTask()`.** Screen pinning memicu permintaan PIN HP dan sudah dilepas. Kiosk penuh butuh Device Owner, yang belum dikerjakan.
- **Jangan menjanjikan pemblokiran 100%.** Force-stop mematikan perlindungan. Lihat [audit enforcement](docs/rilis/audit-enforcement.md).
- **Bahasa di layar orang tua:** hindari "whitelist", "device", "server", "sinkron", dan "pairing". Pakai "aplikasi yang diizinkan", "HP anak", dan "terhubung ke internet".
- **Desain:** kartu kategori pastel sudah ditolak pemilik. Jangan mengubah bentuk kartu tanpa diminta. Acuannya ada di [docs/desain](docs/desain/).
- **Jangan menampilkan data atau fitur palsu** seperti badge, streak, atau status online real-time.

## Konvensi kode

**API**
- Respons sukses dibungkus `ResponseInterceptor`, error dibungkus `HttpExceptionFilter`.
- Input lewat DTO dengan `class-validator`. Setiap controller punya `@ApiTags()`.
- Endpoint orang tua memakai `JwtAuthGuard` di `/devices/:id/...`. Endpoint HP anak memakai `DeviceAuthGuard` di `/device/...`.
- Baca paket lewat `effectiveTier()`, jangan langsung dari kolom `subscriptionTier`.
- "Hari" berarti WIB. Pakai `src/common/utils/local-time.ts`.
- Endpoint baru atau berubah: perbarui `docs/teknis/api.md` dan koleksi Postman.

**Android**
- Alurnya ViewModel → Repository → sumber data lokal atau remote. State memakai `StateFlow`.
- Composable layar menerima state dan callback, bukan ViewModel.
- Penamaan: `XxxScreen.kt`, `XxxViewModel.kt`, `XxxRepository.kt`.
- URL API dibaca dari `api.baseUrl` di `local.properties`, tidak ditulis di kode.

**Git**
- Branch utama `main`. Push ke `main` memicu workflow deploy, jadi jangan push tanpa diminta.
- Format commit: `feat(api): ...`, `fix: ...`, `docs: ...`.

## Pemeriksaan sebelum selesai

```bash
# API, dari apps/api
npx tsc --noEmit -p tsconfig.json && npm run lint && npx jest

# Android, dari root repo. Ganti kids-launcher dengan parent-app untuk Kana Parent.
JAVA_HOME=$HOME/Android/jdk ANDROID_HOME=$HOME/Android/Sdk \
apps/kids-launcher/gradlew -p apps/kids-launcher assembleDebug testDebugUnitTest \
  --offline --no-daemon --console=plain --max-workers=1 \
  -Dorg.gradle.jvmargs=-Xmx768m -Pkotlin.compiler.execution.strategy=in-process
```

## Jebakan yang pernah terjadi

- **`Unresolved reference` palsu di Gradle** setelah file disunting. Jalankan ulang sekali sebelum mencari penyebab.
- **`class already exists` di `android-shared`** saat berpindah build aplikasi. Bersihkan hanya output build modul itu.
- **`pkill -f "node dist/main"` membunuh shell sendiri.** Pakai `kill $(pgrep -f "^node dist/main")`.
- **Refresh token butuh `jwtid` acak** supaya rotasinya efektif.
- **Hanya `DEVICE_REMOVED` yang melepas perlindungan HP anak.** Error 401 lain harus tetap mempertahankan PIN dan aturan.
- **DataStore jangan ditulis manual** lewat protobuf. Pernah merusak data launcher.
