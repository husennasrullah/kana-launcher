# Daftar aplikasi terpasang

> Catatan pengerjaan Sub-Task 23. "Kids Launcher" dan "Parent App" di sini adalah Kana Launcher dan Kana Parent. Jumlah tes dan status perangkat adalah hasil per 11 November 2026.

Implementasi dan verifikasi: 2026-11-11, Asia/Jakarta.

## Perilaku

Layar Tambah aplikasi Parent App memakai daftar aplikasi yang dilaporkan Kids Launcher pada perangkat anak yang dipilih. Daftar saran statis dan input package name manual di layar tersebut dihapus. Aplikasi yang sudah dipilih tidak ditawarkan lagi. Pencarian bekerja pada nama atau package name.

Yang dikirim adalah aplikasi yang mempunyai activity launcher dan bisa dibuka, termasuk aplikasi sistem yang punya ikon. Alias activity dideduplikasi per package. Kids Launcher dan semua aplikasi HOME dikecualikan. Label kosong memakai package name, label dipangkas maksimal 100 karakter.

Parent App menampilkan waktu sinkron, tombol Perbarui, kondisi belum tersinkron, hasil kosong dan kondisi semua aplikasi sudah dipilih. Refresh di layar ini berjalan tiap 15 detik ketika terlihat; tombol Perbarui mengambil snapshot server terbaru, bukan memaksa HP anak melakukan scan jarak jauh.

## Alur dan batasan

1. Kids Launcher membaca PackageManager pada dispatcher IO.
2. Upload snapshot penuh melalui `PUT /device/installed-apps` memakai device JWT. Identitas perangkat berasal dari token, bukan body.
3. Backend mengganti snapshot JSON dan waktu sinkron secara atomik pada ChildDevice. Snapshot kosong juga sah: semua aplikasi dapat hilang. Whitelist tidak otomatis dihapus ketika sebuah aplikasi di-uninstall.
4. Parent mengambil `GET /devices/:deviceId/installed-apps` dengan JWT orang tua. Server memverifikasi kepemilikan dan status aktif perangkat.

Upload dijadwalkan setelah pairing, saat launcher kembali ke foreground, ketika aplikasi dipasang/dihapus/berubah, serta saat launcher sendiri diperbarui. ConfigSyncWorker juga mencakup inventory sebagai fallback 15 menit. Worker membutuhkan koneksi dan mengikuti retry/penjadwalan Android; pembaruan tidak dijamin instan pada perangkat offline atau ketika background dibatasi MIUI.

Sejak Sub-Task 33, respons `PUT /device/installed-apps` berisi `missingIcons`, lalu HP anak mengirim ikonnya ke `PUT /device/installed-apps/icons`. Parent App memakai inisial bila ikon belum ada. Isi aplikasi tidak dikirim. Enforcement batas whitelist/tier tetap di backend yang sudah ada.

## Perubahan API dan DB

- Migrasi `20261111160000_installed_app_inventory`: tambah `installedApps JSONB` dan `installedAppsSyncedAt TIMESTAMP(3)` nullable di child_devices; data/pairing/PIN/whitelist lama dipertahankan.
- PUT body `{apps: [{packageName, appName}]}`: maksimal 1000 entri unik, validasi package name dan label, field tak dikenal ditolak.
- PUT mengembalikan `{syncedAt, count, missingIcons}` di dalam envelope API biasa.
- GET mengembalikan `{apps, syncedAt}`. `syncedAt: null` berarti belum pernah tersinkron; `apps: []` dengan tanggal berarti snapshot kosong yang sah.
- JSON parser dibatasi 512 KB agar snapshot sah dengan 1000 label tidak terpotong oleh default 100 KB Express. Pembatasan jumlah entri tetap berlaku.

## Bukti pengujian

- Backend: Nest build berhasil; 71 Jest test lolos.
- HTTP end-to-end ke Postgres/Redis dev: 26 pemeriksaan lolos. Termasuk snapshot kosong/penggantian snapshot, whitelist tetap tersimpan, auth device vs parent, parent lain 404, tanpa token 401, device nonaktif 401, duplikat/field asing/format invalid/1001 entri 400, serta snapshot sah lebih dari 100 KB. Akun sementara pengujian dihapus.
- Kids Launcher: assembleDebug dan 61 unit test lolos.
- Parent App: assembleDebug dan 41 unit test lolos.
- Kedua APK dipasang ulang dengan `-r` di Xiaomi dan Vivo; data aplikasi dipertahankan.
- Xiaomi M2101K7BNY benar-benar mengirim snapshot ke API (HTTP 200, InstalledAppsSyncWorker SUCCESS).
- Snapshot berisi 121 package unik, identik dengan hasil pembacaan launchable activities Xiaomi setelah mengecualikan aplikasi HOME/launcher sendiri.
- Parent App normal di Vivo membuka perangkat Bilal → Aplikasi yang diizinkan → Tambah aplikasi dan menampilkan 121 aplikasi tersedia, 0 sudah dipilih, serta status Sinkron Baru saja. Ini data nyata, bukan harness fixture.
- Pencarian aktual diperiksa menggunakan kalkulator Xiaomi. Tidak menambahkan atau menghapus pilihan whitelist pengguna untuk pengujian ini.

Belum menguji install/uninstall aplikasi tambahan secara fisik atau retry offline di HP; jalur penggantian/daftar kosong sudah diuji di API dan normalisasi/deduplikasi di unit test. Jangan menyamakan pemeriksaan tersebut dengan uji broadcast fisik yang belum dilakukan.

## File utama

- Backend: `apps/api/src/installed-apps/`, `apps/api/prisma/schema.prisma`, `apps/api/src/main.ts`.
- Kids: `domain/InstalledApps.kt`, `data/repository/InstalledAppsRepository.kt`, `service/SyncWorkers.kt`, `service/PackageChangedReceiver.kt`, `ui/HomeActivity.kt`.
- Parent: `domain/WhitelistLogic.kt`, `ui/whitelist/AddAppScreen.kt`, `AddAppViewModel.kt`, DTO/API/repository terkait.
