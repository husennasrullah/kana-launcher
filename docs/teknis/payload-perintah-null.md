# Payload perintah null

> Catatan pengerjaan Sub-Task 26. "Kids Launcher" dan "Parent App" di sini adalah Kana Launcher dan Kana Parent. FCM baru dikonfigurasi di Sub-Task 47, jadi catatan "FCM belum aktif" di bawah hanya berlaku saat pengujian ini.

Sub-Task 26, 2026-11-11. Pemilik melaporkan error ketika mengunci HP.

## Penyebab yang ditemukan

UI Parent menampilkan `Expected a com.google.gson.JsonObject but was com.google.gson.JsonNull; at path $.data[0].payload`.
Database dev menunjukkan LOCK_NOW sudah tersimpan PENDING, sedangkan SEND_MESSAGE sebelumnya EXECUTED. Jadi kegagalan terjadi ketika membaca respons, bukan penolakan Premium atau kegagalan menyimpan command.

Gson 2.11 membaca field JsonObject dengan adapter hierarki JsonElement yang menolak JSON null untuk subtype JsonObject. Anotasi Kotlin nullable tidak mengubah adapter Gson. LOCK_NOW/UNLOCK memang memakai payload null sesuai kontrak API. DTO yang sama polanya digunakan Parent untuk respons/riwayat dan Anak untuk polling; satu command null dapat menggagalkan pembacaan seluruh antrean.

## Perubahan

- Adapter JsonObject bersama di android-shared, dipakai lewat @JsonAdapter yang null-safe pada field payload kedua RemoteCommandDto.
- JSON null menjadi null; payload objek tetap dibaca seperti biasa. Request, endpoint, tier guard, isi command, pairing dan PIN tetap mengikuti kontrak yang ada.
- Tes regresi pada kedua aplikasi untuk LOCK_NOW/UNLOCK null serta antrean campuran dengan pesan dan tambahan waktu.

## Verifikasi

- Kedua build offline `assembleDebug testDebugUnitTest` berhasil. Kids 63 tes dan Parent 43 tes lolos, termasuk empat tes regresi baru (dua per aplikasi).
- APK dipasang `-r -i com.android.shell` dengan Success pada Xiaomi/Vivo tanpa reset data.
- LOCK_NOW pengguna yang sebelumnya PENDING berubah EXECUTED setelah pembaruan Anak; UI normal Xiaomi menampilkan “WAKTU TENANG / Sampai jumpa nanti”.
- Parent normal dapat membaca riwayat campuran LOCK_NOW null dan SEND_MESSAGE objek, keduanya “Sudah dijalankan”, tanpa error parsing lama.
- UNLOCK dikirim melalui tombol Buka kunci pada Parent normal: respons terbaca tanpa error, awalnya Menunggu HP anak, kemudian backend EXECUTED. Xiaomi kembali ke Home “Halo, Bilal!”.
- SHA256 APK terpasang cocok build final pada kedua perangkat; tidak ada baris AndroidRuntime error pada PID aktif yang diperiksa.
- FCM belum aktif; pengujian memakai fallback polling dan USB reverse ke backend dev. Tidak mengklaim push FCM atau jaringan produksi sudah teruji.
