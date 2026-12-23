# Kesiapan Google Play

Diperbarui 2026-12-21 (Sub-Task 33). Melengkapi [audit enforcement](audit-enforcement.md). Ini daftar kerja, bukan jaminan lolos review.

## Sudah di kode

- `compileSdk`/`targetSdk` 36 di kedua aplikasi (AGP 8.10.1, Gradle 8.11.1).
- `QUERY_ALL_PACKAGES` dihapus, diganti `<queries>`: app ber-ikon launcher, launcher lain, keyboard, panggilan darurat. Tidak perlu deklarasi izin ini lagi.
- Metadata `isMonitoringTool=child_monitoring` di Kana Launcher.
- Hapus akun dan data dari aplikasi (Akun saya) dan web. URL untuk Play Console: `https://<domain-api>/hapus-akun`.
- Token perangkat anak dan orang tua dienkripsi dengan Android Keystore.

## Harus diisi pemilik di Play Console

| Deklarasi | Bahan |
| --- | --- |
| Accessibility API | Bukan alat aksesibilitas (`isAccessibilityTool=false`). Hanya membaca nama paket dan Activity yang sedang tampil untuk menegakkan aturan orang tua; tidak membaca teks, isi layar, atau notifikasi. Perlu video: layar persetujuan, aktivasi, pemblokiran. |
| Foreground service `specialUse` | Subtype `parental_control_screen_time_tracking`. Menghitung waktu layar dan menegakkan batas selama HP dipakai. Perlu video. |
| Data Safety | Dikirim ke server: email dan nama orang tua, nama anak, daftar app terpasang beserta ikonnya, riwayat pemakaian app, percobaan membuka app terblokir, token FCM. |
| Kebijakan privasi | URL publik; harus menyebut data di atas, data anak, dan cara menghapus akun. Backup database dan catatan transaksi di SumoPod tidak ikut terhapus; sebutkan masa simpannya. |
| Target audience / Families | Kana Launcher dipakai anak, jadi kebijakan Families berlaku. |

## Butuh keputusan atau fitur baru

1. **Pembayaran.** Kana Parent menjual langganan digital lewat WebView SumoPod (QRIS). Untuk distribusi lewat Play, perlu Play Billing atau program alternatif resmi yang berlaku di Indonesia. Belum diubah karena menyangkut model bisnis dan akun merchant.
2. **Penandatanganan rilis** dan AAB: butuh keystore milik pemilik.
3. **URL API HTTPS production** menggantikan localhost.
