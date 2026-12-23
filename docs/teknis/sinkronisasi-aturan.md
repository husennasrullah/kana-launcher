# Sinkronisasi aturan launcher

> Catatan pengerjaan Sub-Task 24. "Kids Launcher" dan "Parent App" di sini adalah Kana Launcher dan Kana Parent. Ringkasan jalur sinkronisasi terbaru ada di [arsitektur](arsitektur.md#sinkronisasi).

Permintaan pemilik 2026-11-11: aplikasi sudah dipilih di Parent App, tetapi launcher belum berubah.

## Penyebab yang ditemukan

- Lima aplikasi aktif tersimpan di backend untuk perangkat Bilal.
- Xiaomi tidak terdeteksi di ADB saat keluhan diperiksa. Kedua APK debug memakai `http://localhost:3999/` melalui ADB reverse. WiFi/internet HP saja tidak menghubungkan alamat localhost tersebut ke komputer; kabel dan mapping reverse harus aktif selama memakai konfigurasi dev ini.
- Versi sebelumnya mengambil konfigurasi ketika HomeViewModel pertama dibuat dan melalui ConfigSyncWorker minimal 15 menit. Polling service hanya mengambil command, sehingga whitelist dapat lama tertinggal saat ViewModel tetap hidup.
- Setelah Xiaomi tersambung ulang dan reverse dipulihkan, membuka ulang launcher menampilkan lima aplikasi dalam dua kategori (1 + 4). Saat pemilik menonaktifkan satu switch, backend memiliki lima entri dengan empat aktif dan launcher menampilkan empat aplikasi (1 + 3). Tidak mengubah pilihan whitelist pemilik untuk pengujian.

## Perbaikan

- HomeActivity mengambil konfigurasi saat resume, serta ketika menerima HOME intent saat sudah resumed (singleTask/onNewIntent).
- UsageTrackingService mengambil whitelist/aturan setelah polling command pada siklus 30 detik. Ini juga bekerja ketika HomeViewModel tetap hidup atau aplikasi anak sedang terbuka, selama service aktif dan API terjangkau. Interval sesungguhnya mencakup waktu request, jadi bukan jaminan real-time tepat 30 detik.
- Refresh repository diserialkan dengan Mutex agar Activity, service, ViewModel dan worker tidak saling menimpa hasil.
- Kegagalan request atau respons data null mempertahankan cache; hanya respons sah yang mengganti whitelist/aturan. Snapshot kosong yang sah tetap boleh mengosongkan whitelist.
- Status refresh/error berasal dari repository bersama, ditampilkan di Home lewat pesan “Perubahan belum tersinkron” dan tombol “Coba sinkron lagi”. Error dibersihkan setelah refresh berhasil.
- WorkManager 15 menit tetap menjadi fallback. Tidak mengubah pairing, PIN, whitelist pilihan pengguna, atau mekanisme tier.

## Catatan koneksi dev

```bash
adb -s H6RW8PFIS8DU7D99 reverse tcp:3999 tcp:3999
adb -s 10DD650E990001K reverse tcp:3999 tcp:3999
```

Mapping dapat hilang saat USB/ADB terputus. Untuk pengujian tanpa kabel perlu konfigurasi alamat backend yang dapat diakses melalui jaringan, atau hosting backend; ini belum diubah dalam pekerjaan ini.

## Hasil verifikasi akhir

- `assembleDebug testDebugUnitTest --offline` berhasil; 61 unit test Kids Launcher lolos.
- APK perbaikan dipasang di Xiaomi (Success); SHA256 terpasang identik dengan build final.
- Uji di HP: Home tampil dengan cache; reverse USB dilepas untuk simulasi server tidak terjangkau (cold start supaya koneksi HTTP lama tidak terpakai), pesan gagal sinkron muncul dan aplikasi cache tetap tampil. Reverse selalu dipulihkan di blok finally.
- Setelah reverse dipulihkan dan HOME intent dikirim ke instance yang sudah aktif, warning hilang dan konfigurasi terambil kembali.
- Tanpa membuka ulang Activity, jumlah respons sukses `GET /device/apps` bertambah pada observasi 33 detik: polling konfigurasi service berjalan.
- Pemilik mengubah pilihannya selama sesi. Pengecekan akhir: tiga entri whitelist tersimpan, dua aktif, dan launcher menampilkan dua aplikasi tanpa warning sinkron. Agent tidak mengubah pilihan tersebut.
- Batas Gratis tetap menghitung semua entri whitelist, termasuk yang dinonaktifkan. Hapus entri membuka slot; switch nonaktif tidak membuka slot.
- Tidak mengubah PIN, pairing atau konfigurasi keamanan Xiaomi.
