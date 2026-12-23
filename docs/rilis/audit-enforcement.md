# Audit enforcement

> Hasil audit Sub-Task 29 per 12 November 2026. "Kids Launcher" dan "Parent App" di sini adalah Kana Launcher dan Kana Parent. SDK 36, penghapusan `QUERY_ALL_PACKAGES`, metadata pemantauan, enkripsi token, dan hapus akun sudah selesai setelah audit. Status rilis terbaru ada di [kesiapan Google Play](kesiapan-google-play.md).

Tanggal: 2026-11-12, WIB. Permintaan: audit jalur keluar, perkuat mode instal biasa, uji perangkat yang tersedia, evaluasi sebelum dijual, dan rancang opsi perangkat khusus. Dokumen ini bukan persetujuan rilis atau jaminan lolos Google Play.

## Kesimpulan sementara

**Penilaian pemilik (2026-11-12):** hasil sementara dinilai “cukup bagus” dan pemilik meminta pembaruan catatan. Ini penerimaan sementara hasil perbaikan, bukan konfirmasi khusus bahwa ketukan notifikasi WhatsApp sudah lulus atau persetujuan rilis berbayar. Pengujian yang belum dilakukan pada matriks tetap terbuka.

Model awal mendeteksi aplikasi lewat Usage Access lalu memanggil `startActivity(HomeActivity)` dari foreground service. Home default dan foreground service saja tidak memberi jaminan panggilan tersebut diterima. Di Xiaomi Android 13 ditemukan penolakan sistem nyata meskipun service aktif dan Usage Access diizinkan. Produk belum dapat dipasarkan dengan janji semua aplikasi di luar whitelist pasti terblokir.

Mode instal biasa tetap menjadi produk utama. Penguatan berupa layanan Accessibility opsional dengan persetujuan terpisah, tetap tunduk pada kebijakan Android, OEM, dan persetujuan Google Play. Ini mengembalikan pengguna setelah aplikasi terbuka, bukan menangguhkan paket aplikasi di tingkat OS. Split screen, PiP, gelembung chat dan profil lain masih perlu audit tersendiri.

## Bukti sebelum perbaikan

- Xiaomi M2101K7BNY/Android 13: `UsageTrackingService` aktif (`isForeground=true`), `GET_USAGE_STATS: allow`, HOME resolve ke `com.kidslaunch.launcher/.ui.HomeActivity`.
- Reproduksi aman: buka Settings melalui intent eksternal, tanpa mengubah pengaturan. Pada 16:03:29 Settings mulai; launcher meminta Home pada 16:03:30, 16:03:33 dan seterusnya, tetapi Settings tetap menjadi `topResumedActivity`.
- Log sistem: `ActivityStarterImpl: MIUILOG- Permission Denied Activity` untuk intent HomeActivity dari UID launcher. Penolakan tidak harus melempar exception ke pemanggil, sehingga try/catch lama tidak mendeteksinya.
- Pemilik menyebut WhatsApp sebagai kasus notifikasi. Query terbatas pada whitelist akun uji memastikan WhatsApp tidak diizinkan. Agent tidak membaca percakapan/notifikasi WhatsApp dan belum menyatakan jalur notifikasi fisik itu berhasil direproduksi.
- Kode lama menunggu HTTP `reportBlockedAttempt` di dalam loop enforcement; timeout koneksi 15 detik/baca 30 detik dapat memperpanjang jeda pemeriksaan. Ini temuan kode, bukan pengukuran timeout di perangkat.
- Detektor lama membandingkan pause pada tingkat paket: pause terlambat dari Activity lama bisa menghapus resume Activity baru pada paket yang sama. Pencarian hanya satu jam juga kehilangan sesi tanpa event baru setelah satu jam.

## Implementasi

1. `AppProtectionService`: hanya event `TYPE_WINDOW_STATE_CHANGED`; memeriksa identitas Activity melalui PackageManager untuk mengabaikan jendela keyboard/toast/dialog yang bukan Activity. Aturan memakai cache whitelist, remote lock, screen time dan ParentSession yang sama. Belum ada snapshot cache berarti belum menjalankan aturan.
2. Jika Home default masih Kids Launcher, service meminta `GLOBAL_ACTION_HOME`. Jika Home berubah, mencoba HomeActivity untuk setup ulang, tanpa sengaja mengirim anak ke launcher lain. Ada retry maksimal sekali per detik, pemeriksaan layar/keyguard, serta pengecualian Activity emergency dial yang di-resolve sistem. Pengujian panggilan darurat fisik belum dilakukan; tidak menghubungi nomor darurat untuk QA.
3. Metadata layanan tidak meminta isi window, gesture, screenshot, event notifikasi, atau input teks; `isAccessibilityTool=false`. Paket target dan nama Activity hanya dipakai sementara di memori. Pelaporan percobaan ke backend hanya memakai paket aplikasi, seperti implementasi sebelumnya; isi pesan dan nama Activity tidak dikirim.
4. Disclosure tersendiri menjelaskan akses data, tujuan, pengiriman laporan dan cara menonaktifkan. Tombol persetujuan menyimpan consent versi 1 sebelum membuka Settings. Consent saja tidak mengaktifkan layanan Android; layanan juga tidak menegakkan aturan tanpa consent, pairing dan PIN yang sudah dibuat.
5. Orang tua dapat menolak dan memilih mode dasar. Home mode dasar menampilkan keterbatasan pemblokiran dan jalan kembali ke disclosure. Remote lock/bedtime/limit tetap diprioritaskan terhadap layar disclosure; menolak izin tidak menghapus aturan, PIN atau pairing.
6. Pelaporan blocked-attempt dipindah ke worker coroutine dengan antrean conflated (maksimal satu laporan menunggu). Jaringan lambat tidak menahan loop lokal dan antrean tidak tumbuh tanpa batas. Laporan ini best effort, bukan riwayat lengkap semua percobaan.
7. Deteksi UsageEvents membedakan paket+Activity, menyimpan foreground antar-query dan membaca incremental dengan overlap satu detik. Riwayat awal maksimal 24 jam; reboot/event shutdown dan jam mundur menghapus state lama. Ini tetap pengamatan best effort, bukan sumber kebenaran semua window/multi-resume.
8. Enforcement dilakukan sebelum penulisan usage; kegagalan tick dicatat dan loop mengulang, cancellation tetap dipropagasikan. Tidak menambahkan polling lebih rapat sebagai solusi penolakan activity.
9. Pengecualian seluruh `com.google.android.gms` dihapus; dialog izin sistem tetap dikecualikan. Pengecualian komponen sistem tetap merupakan batas kepercayaan yang perlu diuji.

## Validasi dan matriks

Build offline `assembleDebug testDebugUnitTest`: 76 tes, nol gagal/error. Regresi baru mencakup event Activity terlambat, shutdown, antrean laporan saat server tertahan, consent/mode dasar/permission dicabut, prioritas remote lock dan pengecualian GMS.

APK debug dipasang ke Xiaomi melalui ADB Wi-Fi dengan `-r -i com.android.shell`: Success. Tidak reset data, mengubah PIN/pairing/whitelist, memberi izin melalui ADB, atau memasang Kids Launcher ke Vivo. Parent Vivo tetap peran orang tua. Backend dev dan reverse 3999 aktif kembali; backend tidak diubah pada sub-task ini.

SHA256 APK awal terpasang sama dengan build: `c7098caad32321834c42f37503bdd0f9c0201b23885d1122e7b7e20aac1c6622`. UI normal memuat disclosure dan kedua pilihan (terima/tolak), diverifikasi melalui hierarchy aplikasi, tanpa screenshot/pembacaan pesan di luar aplikasi.

Aktivasi oleh pemilik kini terdeteksi: Accessibility bound dengan label **Perlindungan Aplikasi Anak**, `capabilities=0`, hanya `TYPE_WINDOW_STATE_CHANGED`. Tidak ada crashed service pada pemeriksaan tersebut. Pada Xiaomi, kategori yang dicari adalah Aksesibilitas → Umum → Aplikasi yang didownload (nama dapat berbeda antarversi), bukan mengaktifkan fitur terpisah **Menu Aksesibilitas**. Agent tidak mengubah enabled_accessibility_services.

Sesudah aktivasi, Settings melalui intent eksternal kembali ke Home pada 3/3 percobaan: **1,22 / 0,96 / 1,10 detik**. Log `AppProtectionService` mengonfirmasi permintaan global HOME diterima. Angka diukur dari mulai perintah ADB sampai sampling `topResumedActivity` kembali Home, termasuk overhead start/polling/jaringan; bukan SLA deteksi atau benchmark semua OEM. Game whitelist yang sudah dipilih pemilik tetap di Activity utama pada lima pengamatan selama sekitar 10 detik. Dengan reverse Xiaomi dilepas sementara, Settings tetap kembali (**1,49 detik**), reverse dipulihkan melalui `finally`. Deep link halaman detail aplikasi Settings kembali (**2,08 detik**), tanpa mengubah pengaturan.

Uji force-stop: service Accessibility tidak bound, Settings tetap terbuka setelah empat detik. Di Xiaomi ini daftar enabled service juga tidak lagi berisi AppProtectionService. Membuka HomeActivity secara eksplisit memulihkan foreground service dasar; Settings kemudian kembali (~0,86 detik), tetapi ini **bukan** bukti Accessibility pulih (layanan tetap tidak enabled/bound). Perlu pemilik mengaktifkan ulang melalui UI; permintaan sudah disampaikan. `run-as kill -9 PID` sebelumnya ditolak (`unknown pid`) sehingga bukan bukti uji process death sistem. Jangan menyamakan force-stop dengan low-memory kill atau reboot.

Pemilik kemudian mengaktifkan kembali layanan melalui UI; enabled dan bound terverifikasi. APK final dengan guard emergency pada kedua jalur dipasang `-r` (Success); SHA256 terpasang cocok: `af738f2b6f6a38bc3da554058fea1220b3277af7444704c7d7983c5327016734`. Service tetap bound setelah update. Smoke test script final lolos 3/3 Settings (**0,99 / 0,73 / 0,72 detik**) dan game whitelist tetap terbuka pada lima pengamatan. Tidak ada AndroidRuntime E pada PID aktif launcher yang diperiksa; ini bukan klaim bebas crash seluruh aplikasi.

WhatsApp: intent MAIN/LAUNCHER implisit tidak dapat di-resolve pada perangkat ini, sehingga percobaan awal yang hanya melihat Home **bukan** bukti pemblokiran WhatsApp. Uji eksplisit `com.whatsapp/.Main` pada user 0 berhasil (`Status: ok`, Activity aktual `com.whatsapp/.home.ui.HomeActivity`), lalu pengamatan berikutnya menunjukkan Home Kids Launcher dan log AppProtectionService global HOME diterima pada 16:24:19. Isi layar/pesan tidak dibaca. Ini membuktikan jalur buka biasa WhatsApp ditarik pulang, **belum** ketukan notifikasi atau WhatsApp pada profil kloning/ruang lain.

| Kasus | Xiaomi Android 13 | Vivo / OEM lain | Syarat lolos |
| --- | --- | --- | --- |
| Penolakan background Home sebelum fix | Terbukti melalui Settings dan log MIUI | Belum diaudit versi ini | Bukti sistem dipisah dari dugaan detektor |
| Build/unit test | 76 tes lolos pada host | Tidak sama dengan uji OEM | Nol gagal/error |
| Disclosure, terima/tolak, reconnect service | Disclosure terverifikasi; pemilik mengaktifkan, layanan bound; penolakan UI fisik belum diuji | Belum | Izin tidak aktif otomatis, consent wajib, mode dasar jelas |
| App non-whitelist melalui intent/Settings | Sesudah aktivasi 3/3 kembali Home (0,96–1,22 dtk) | Belum | Kembali Home dan ukur waktu, tanpa ADB menekan Home |
| WhatsApp dari notifikasi | Buka biasa explicit Main sudah ditarik Home; ketukan notifikasi fisik belum | Belum | Orang tua mengetuk, tidak membaca pesan; ukur kembali Home |
| App whitelist / pindah Activity / keyboard | Splash→Home game izin tetap terbuka 5 pengamatan/~10 dtk; keyboard belum | Belum | Tetap bisa dipakai; tidak menarik pulang keyboard |
| Home / Back / Recents / deep link | Deep link Settings kembali; keyevent Recents ditolak INJECT_EVENTS, perlu tap pemilik | Belum | Jalur app terlarang kembali Home; app izin tetap bekerja |
| Lock/bedtime/limit saat app izin terbuka | Unit policy lolos; fisik belum | Belum | Aturan lokal tetap berlaku dan tidak terhapus |
| Offline | Reverse Xiaomi dilepas: Settings kembali (1,49 dtk); reverse dipulihkan; HTTP tertahan diuji unit | Belum | Aturan cache tetap berlaku, tanpa mengubah whitelist |
| Proses mati / force-stop / reboot | Force-stop menghentikan perlindungan dan MIUI mencabut enabled service; pemilik sudah mengaktifkan kembali. Process death sistem/reboot belum | Belum | Bedakan restart sistem, force-stop pengguna dan boot; jangan janjikan anti-force-stop |
| Cabut izin / ganti Home / parent PIN | Routing unit lolos; fisik belum | Belum | Degradasi terlihat, tidak mengubah PIN atau memaksa izin |
| Layar terkunci, emergency, split screen, PiP, bubble | Baru guard kode; fisik belum | Belum | Tidak ganggu kunci/darurat; celah UI terdokumentasi |

Target QA rilis: Android 8–16 sesuai minSdk aktual, dengan fokus Android 13–16; setidaknya Xiaomi/HyperOS, Vivo/Funtouch, Samsung/One UI, Oppo/Realme dan Pixel/AOSP. Ini cakupan yang perlu disediakan, bukan klaim perangkat tersebut tersedia atau lulus. Tentukan batas latensi yang akan dijanjikan setelah mengukur beberapa pengulangan, bukan dari interval timer saja. Untuk uji service mati/reboot dan perubahan izin, lakukan berurutan dengan pemilik supaya akses perangkat dan jalur pemulihan tetap jelas.

Smoke test yang dapat diulang tersedia pada `scripts/audit-enforcement.py`. Pilih serial HP anak secara eksplisit; script memeriksa Home default dan layar terbuka, membuka Settings tanpa mengubah pengaturan, mengukur kembali Home dan opsional membuka Activity yang sudah di-whitelist. Script melaporkan status bound Accessibility secara terpisah: hasil kembali Home saja tidak membuktikan jalur Accessibility yang bekerja. Tidak membaca isi layar/notifikasi, mengubah izin, reboot atau force-stop. Contoh untuk perangkat yang **sudah** disiapkan:

```bash
python3 scripts/audit-enforcement.py --serial IP_HP_ANAK:5555 --output /tmp/enforcement-smoke.json
```

Pemeriksaan lint offline awal terhenti pada resolusi dependency AndroidTest yang belum ada di cache (`kotlin-stdlib-jdk7:1.8.22`, `androidx.collection:collection:1.4.0`, dan dependency Firebase/GMS lainnya), sebelum menghasilkan verdict lint aplikasi. Jangan menyebut lint lolos dari build/unit test. Build release diperiksa terpisah setelah koreksi guard emergency agar kedua jalur (Accessibility dan polling) mempertahankan Activity emergency sistem; tidak ada panggilan darurat yang ditempatkan.

Pemeriksaan akhir: **assembleDebug + testDebugUnitTest + assembleRelease offline lolos (76 tes, nol gagal/error); lintVitalRelease lolos.** `lintDebug` kemudian dijalankan dengan akses dependency jaringan dan **lolos**, dengan **65 warning, nol error** pada app. Warning pada konfigurasi baru: `isAccessibilityTool` hanya dipakai Android 31+, sementara minSdk 26; false sengaja eksplisit dan atribut diabaikan pada versi lebih lama. Laporan: `apps/kids-launcher/app/build/reports/lint-results-debug.html`. APK release yang dibangun belum ditandatangani untuk distribusi, belum AAB Play, dan tetap memakai endpoint dev dari local.properties; **jangan dipublish** sebagai hasil audit ini.

## Evaluasi rilis berbayar

Status: **tahan klaim pemblokiran kuat dan rilis produksi sampai matriks inti lulus**. Kode tambahan dan tes bukan bukti kelulusan Play atau kompatibilitas semua merek. Jalur awal yang disarankan adalah closed testing dengan orang tua yang mengetahui batasannya setelah kasus utama Xiaomi lolos.

Temuan rilis yang harus ditangani sebelum pengajuan, bukan semuanya diubah dalam perbaikan enforcement:

- Accessibility: deklarasi Play Console, video persetujuan/aktivasi/aturan statis, disclosure listing dan privacy policy yang sesuai. Launcher bukan accessibility tool untuk disabilitas; jangan menandai `isAccessibilityTool=true`. Aturan deterministik tidak otomatis mendapat persetujuan Play. Jangan memblokir kontrol keamanan Android atau menyembunyikan pemantauan.
- **[Selesai di Sub-Task 31, lihat [kesiapan Google Play](kesiapan-google-play.md)]** `QUERY_ALL_PACKAGES` masih ada. Evaluasi apakah `<queries>` MAIN/LAUNCHER cukup untuk inventory; bila broad visibility tetap diperlukan, siapkan justifikasi dan deklarasi. Data inventori termasuk data sensitif.
- Foreground service `specialUse` perlu deklarasi dan bukti fungsi di Console. Notifikasi pemantauan harus jelas; teks notifikasi bukan jaminan proses tidak bisa dimatikan.
- Audit metadata `isMonitoringTool=child_monitoring` untuk aplikasi pemantau sebelum rilis, disertai pemberitahuan transparan dan kebijakan privasi. Metadata bukan pengganti persetujuan atau izin.
- Source saat audit masih compile/target SDK 35. Persyaratan Google Play yang diperiksa 2026-11-12 menyebut target 36 untuk aplikasi mobile baru/update. Upgrade toolchain/target dan uji perubahan perilaku sebelum pengajuan; jangan menganggap build SDK35 siap submit.
- Parent memakai SumoPod (dulu Midtrans) untuk subscription digital. Distribusi Google Play memerlukan evaluasi Play Billing atau program alternatif resmi yang memenuhi syarat wilayah/program; WebView pembayaran yang ada belum otomatis memenuhi kebijakan.
- Endpoint localhost/USB reverse, secret dev dan tier uji bukan konfigurasi produksi. Siapkan HTTPS, autentikasi/secret produksi, push nyata dan observabilitas sebelum penjualan umum.
- Audit token lokal, penghapusan akun+data, Data Safety, target audience/Families, SDK dan kebijakan retensi. Ini temuan kesiapan rilis, bukan penetapan kepatuhan hukum.

## Rancangan mode perangkat khusus anak (belum diimplementasikan)

- Distribusikan sebagai opsi provisioning terpisah, dengan persetujuan orang tua, backup dan penjelasan konsekuensi sebelum setup perangkat. Jalur produksi normal memakai setup awal/perangkat baru atau factory reset; jangan menjadikan reset otomatis sebagai bagian update aplikasi biasa.
- Buat DPC/DeviceAdminReceiver dan provisioning yang sah. Verifikasi `isDeviceOwnerApp` sebelum memakai kebijakan perangkat; jika tidak, tetap mode biasa dan jelaskan status. Jangan memakai screen pinning biasa sebagai pengganti Device Owner.
- Terapkan whitelist beberapa aplikasi lewat `setLockTaskPackages`; atur fitur lock task termasuk notifikasi sesuai kebutuhan. HOME Kids Launcher ditetapkan melalui kebijakan yang tersedia bagi Device Owner. Perubahan whitelist dan aturan tetap memerlukan otorisasi parent/server dan diterapkan lokal saat offline.
- Mode orang tua memakai PIN yang ada, sesi terbatas dan jalur keluar/recovery yang diuji. Rancang uninstall/deprovision, update, migrasi, boot, kegagalan jaringan dan emergency sebelum menjual janji kiosk. Hindari `wipeData`, reset, suspend paket atau mengubah kebijakan perangkat dalam sesi audit ini.
- Persyaratan lulus tambahan: provisioning, update APK, reboot, whitelist multi-app, parent exit, rollback/deprovision dan akses darurat di perangkat khusus yang disetujui. Belum boleh dipasarkan sebagai mode aktif.

## Sumber resmi (diperiksa 2026-11-12)

- [Android background activity restrictions](https://developer.android.com/guide/components/activities/secure-bal)
- [UsageEvents: lifecycle per Activity](https://developer.android.com/reference/android/app/usage/UsageEvents.Event)
- [AccessibilityService / global actions](https://developer.android.com/reference/android/accessibilityservice/AccessibilityService)
- [Google Play Accessibility API, disclosure dan deklarasi](https://support.google.com/googleplay/android-developer/answer/10964491)
- [Package visibility permission](https://support.google.com/googleplay/android-developer/answer/10158779)
- [Foreground service requirements](https://support.google.com/googleplay/android-developer/answer/13392821)
- [Monitoring tool metadata](https://support.google.com/googleplay/android-developer/answer/12955211)
- [Target SDK requirements](https://developer.android.com/google/play/requirements/target-sdk)
- [Payments](https://support.google.com/googleplay/android-developer/answer/9858738)
- [User Data](https://support.google.com/googleplay/android-developer/answer/10144311)
- [Families](https://support.google.com/googleplay/android-developer/answer/9893335)
- [Lock task mode](https://developer.android.com/work/dpc/dedicated-devices/lock-task-mode)
- [Device provisioning](https://developers.google.com/android/work/play/emm-api/prov-devices)
