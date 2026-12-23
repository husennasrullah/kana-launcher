# Layar utama default

> Catatan pengerjaan Sub-Task 27. "Kids Launcher" dan "Parent App" di sini adalah Kana Launcher dan Kana Parent. Pilihan layar utama kemudian berhasil dikonfirmasi pemilik di Xiaomi (Sub-Task 28). PIN yang benar membuka pemilih launcher.

Sub-Task 27, 2026-11-12. Pemilik melaporkan tombol Home masih keluar ke launcher Xiaomi. Pemeriksaan resolve HOME dan role holder menunjukkan `com.miui.home`; manifest Anak sudah memiliki MAIN/HOME/DEFAULT tetapi belum ada permintaan pilihan Home dalam setup.

## Perubahan

- KidsRoute.DEFAULT_HOME dan layar “Jadikan layar utama anak” setelah pairing, PIN, dan Usage Access. Berlaku juga untuk perangkat yang sudah pairing tetapi belum menjadi default.
- Tombol “Pilih layar utama” memakai RoleManager.ROLE_HOME pada Android 10+, atau ACTION_HOME_SETTINGS pada Android lama/fallback.
- Pengecekan aktual via resolveActivity MAIN/HOME/MATCH_DEFAULT_ONLY setiap onResume, onNewIntent dan callback pemilih. Tidak mengandalkan RESULT_OK atau flag setup tersimpan. Batal/tidak memilih tetap di setup; jika default dicabut akan diminta lagi.
- ParentSession sementara mengizinkan pemilih/pengaturan sistem tampil tanpa ditarik enforcement; sesi diakhiri saat kembali ke launcher seperti alur izin sebelumnya.
- Tidak memaksa default lewat ADB, tidak mereset pairing/PIN, dan tidak menggunakan screen pinning/Device Owner. Pilihan Home tetap harus dikonfirmasi pengguna di UI sistem.
- Tes prioritas routing: perangkat existing, batal/perubahan default, urutan setup sebelumnya, serta remote lock/screen-time tetap berlaku setelah memilih Home.

## Hasil

- Gradle assembleDebug + testDebugUnitTest offline berhasil; 67 tes Anak lolos, nol gagal/error (empat regresi routing baru).
- APK terpasang Xiaomi via install -r -i com.android.shell (Success), checksum cocok build final; HomeActivity Status ok. Tidak ada baris AndroidRuntime error pada PID aktif yang diperiksa.
- Hierarki UI normal Xiaomi menunjukkan “Jadikan layar utama anak” dan tombol “Pilih layar utama”, dengan pairing/PIN tetap tersimpan. Tidak menggunakan fixture untuk bukti ini.
- Intent pemilih role dan Home Settings tersedia pada Xiaomi (PermissionController). Pilihan aktual masih harus dikonfirmasi pemilik dengan menekan tombol dan memilih Kids Launcher Anak; interaksi sentuhan ADB Xiaomi dibatasi. Belum mengklaim default berhasil berubah atau tombol Home setelah pilihan sudah teruji.
- Tidak membangun ulang Parent/backend karena tidak berubah. Uji routing unit mencakup batal/perubahan pilihan; dialog sistem dan hasil pilihan fisik masih menunggu tindakan pemilik.
