# Panduan Firebase Cloud Messaging untuk Kana

**Firebase Cloud Messaging (FCM) gratis.** Untuk kebutuhan push notification Kana, paket Spark cukup dan tidak memerlukan kartu pembayaran. Biaya hosting API dan layanan lain tetap terpisah. Lihat [harga resmi Firebase](https://firebase.google.com/pricing).

Gunakan **satu proyek Firebase** untuk Kana Launcher, Kana Parent, dan API. FCM membantu mengirim perintah ke HP anak dan notifikasi ke HP orang tua. Launcher tetap memeriksa perintah lewat API sekitar setiap 30 detik saat layanannya aktif. Kecepatan push bergantung pada koneksi dan kondisi perangkat.

## 1. Buat proyek Firebase

1. Buka [Firebase Console](https://console.firebase.google.com/) dan masuk dengan akun Google pengelola Kana.
2. Klik **Create a project** dan masukkan nama `Kana Launcher`.
3. Google Analytics boleh dinonaktifkan. Selesaikan pembuatan proyek dengan paket **Spark**.
4. Buka **Project settings → Cloud Messaging**. Pastikan **Firebase Cloud Messaging API (V1)** aktif. Jika belum, ikuti tautan ke Google Cloud Console untuk mengaktifkannya pada proyek yang sama.

## 2. Daftarkan kedua aplikasi Android

Di **Project Overview**, pilih **Add app → Android**. Ulangi untuk setiap baris. Salin package name persis seperti di tabel, termasuk huruf kecilnya. SHA-1 boleh dikosongkan untuk FCM.

| Nama aplikasi | Android package name | Lokasi file dari root repo |
|---|---|---|
| Kana Launcher | `com.kidslaunch.launcher` | `apps/kids-launcher/app/google-services.json` |
| Kana Parent | `com.kidslaunch.parent` | `apps/parent-app/app/google-services.json` |

1. Isi package name dan nama aplikasi, lalu klik **Register app**.
2. Unduh `google-services.json` dan pindahkan ke folder aplikasi yang sesuai sebelum mengunduh file berikutnya.
3. Pastikan namanya tepat `google-services.json`. Hapus akhiran seperti ` (1)` bila ditambahkan browser.

Kedua aplikasi sudah menyertakan SDK Firebase Messaging. Gradle mengaktifkan plugin Google Services bila file konfigurasi tersedia. Tidak perlu menambahkan dependensi lagi. Lihat [panduan Android Firebase](https://firebase.google.com/docs/android/setup).

## 3. Siapkan kredensial API NestJS

Backend Kana membaca file Firebase Admin dari `FIREBASE_SERVICE_ACCOUNT_FILE`. Jika variabel itu kosong, backend membaca `FIREBASE_SERVICE_ACCOUNT_JSON` untuk kompatibilitas deployment lama.

1. Di proyek yang sama, buka **Project settings → Service accounts → Firebase Admin SDK**.
2. Pilih **Node.js**, lalu **Generate new private key → Generate key**.
3. Simpan JSON di luar repo, misalnya `~/.config/kana/firebase-admin.json`. Batasi akses dengan `chmod 600 ~/.config/kana/firebase-admin.json`.

**File Admin berisi private key.** Jangan memasukkannya ke APK, Git, chat, tangkapan layar, atau log. File ini berbeda dari dua file Android. Jika bocor, cabut kunci tersebut dan ganti dengan yang baru. Lihat [panduan Firebase Admin SDK](https://firebase.google.com/docs/admin/setup).

### API lokal di laptop

Simpan path absolut di `apps/api/.env`. Ganti nama akun sesuai komputer. Jangan gunakan `~` dalam nilai variabel ini.

```dotenv
FIREBASE_SERVICE_ACCOUNT_FILE=/home/husen/.config/kana/firebase-admin.json
```

Jangan simpan salinan private key di repo. Setelah mengubah konfigurasi, jalankan ulang API dari `apps/api` dengan database pengembangan yang sudah disiapkan. Pastikan port 3999 tersedia.

```bash
cd apps/api
npm run build && PORT=3999 NODE_ENV=development node --env-file=.env dist/main
```

### API dengan Docker Compose

Compose membaca `.env` di root repo. Jika menggunakan file, pasang sebagai volume hanya-baca dan gunakan path di dalam container. Alternatifnya, kosongkan `FIREBASE_SERVICE_ACCOUNT_FILE`. Sediakan `FIREBASE_SERVICE_ACCOUNT_JSON` sebagai JSON satu baris yang diapit tanda petik tunggal agar escape `\n` di dalam private key tetap utuh. Buat ulang container API setelah perubahan environment. Jangan menaruh kredensial di `.env.example`.

## 4. Build dan pasang ulang kedua aplikasi

Jalankan dari root repo. Gunakan JDK 17 dan build satu per satu karena kedua aplikasi memakai modul bersama.

```bash
export JAVA_HOME="$HOME/Android/jdk"
export ANDROID_HOME="$HOME/Android/Sdk"
export PATH="$ANDROID_HOME/platform-tools:$PATH"

for app in kids-launcher parent-app; do
  apps/"$app"/gradlew -p apps/"$app" assembleDebug testDebugUnitTest \
    --offline --no-daemon --console=plain --max-workers=1 \
    -Dorg.gradle.jvmargs=-Xmx768m -Pkotlin.compiler.execution.strategy=in-process || break
done
adb devices -l
```

Jika Gradle melaporkan dependensi belum tersedia di cache, jalankan ulang tanpa `--offline`. Setelah kedua build berhasil, isi serial sesuai hasil ADB. Gunakan HP uji untuk Launcher dan perangkat lain atau emulator dengan Google APIs untuk Parent.

```bash
ANAK='SERIAL_HP_ANAK'
ORTU='SERIAL_EMULATOR_ATAU_HP_ORANG_TUA'

adb -s "$ANAK" install -r apps/kids-launcher/app/build/outputs/apk/debug/app-debug.apk
adb -s "$ORTU" install -r apps/parent-app/app/build/outputs/apk/debug/app-debug.apk
```

Opsi `-r` mempertahankan data aplikasi. Untuk APK debug dengan `api.baseUrl=http://localhost:3999/`, hubungkan kedua perangkat ke API laptop.

```bash
adb -s "$ANAK" reverse tcp:3999 tcp:3999
adb -s "$ORTU" reverse tcp:3999 tcp:3999
curl -fsS http://localhost:3999/health
```

Kedua perangkat juga memerlukan akses internet ke Firebase. Buka kedua aplikasi, izinkan notifikasi di Android 13 ke atas, lalu pastikan akun orang tua dan HP anak sudah terhubung. Sebelum memilih Kana Launcher sebagai layar utama, pastikan orang tua ingat PIN untuk keluar. Lihat [persiapan klien Android FCM](https://firebase.google.com/docs/cloud-messaging/android/get-started).

## 5. Uji pengiriman dua arah

| Uji | Langkah | Hasil yang diperiksa |
|---|---|---|
| Registrasi | Buka Parent dalam keadaan login dan buka Launcher yang sudah terhubung. | API menerima token melalui `PATCH /users/me/fcm-token` dan `PATCH /devices/me/fcm-token` atau saat pairing. Jangan mencetak nilai token. |
| Parent ke anak | Dengan akun Premium atau Family, buka **Kontrol jarak jauh → Kirim pesan**. | Pesan muncul di HP anak dan riwayat Parent menjadi **Sudah dijalankan**. |
| Anak ke Parent | Letakkan Parent di latar belakang. Saat jatah layar habis, tekan **Minta Izin ke Ayah/Bunda** di Launcher. | Notifikasi sistem muncul di HP orang tua. Periksa juga pusat notifikasi dalam aplikasi. |

Untuk membuktikan FCM, periksa bahwa handler `KidsFcmService.onMessageReceived` menerima pesan lewat debugger. Pesan yang muncul lewat polling juga bisa berstatus `EXECUTED`. Status `DELIVERED` hanya menunjukkan FCM menerima pengiriman dari API. Riwayat di pusat notifikasi Parent juga dapat dimuat lewat API tanpa push.

## Hasil uji lokal 23 Desember 2026

- Kedua APK debug terpasang dan token kedua aplikasi diterima API lokal. Firebase Admin berhasil mengautentikasi dengan file di luar repo.
- Notifikasi uji tampil di emulator API 37 saat Parent aktif dan saat berada di latar belakang. Paket data uji tanpa aksi mencapai `KidsFcmService` di Vivo V2248. Pesan uji tidak mengubah aturan, status kunci, atau paket langganan.
- Kontrol Premium sebelumnya diuji lewat polling. Uji perintah Premium melalui FCM dari UI Parent sampai konfirmasi eksekusi di Launcher masih terpisah. Log debug Launcher mencatat jenis perintah yang diterima tanpa menulis isi pesan atau token.
- Vivo kembali memakai launcher bawaan dan Kana Launcher dihentikan paksa setelah uji. Buka ulang Launcher saat siap menguji. Pastikan PIN orang tua diketahui sebelum memilihnya sebagai Home.

## Jika notifikasi belum masuk

- **Build berhasil tetapi Firebase belum aktif** — cek lokasi dan nama kedua file Android. Pastikan konfigurasi Android dan kredensial backend berasal dari proyek yang sama.
- **Perintah tetap menunggu** — cek akses internet, Google Play services, sambungan API, dan konfigurasi backend. Backend memulai Firebase saat pengiriman pertama, jadi respons health saja belum membuktikan FCM aktif.
- **Riwayat ada tetapi notifikasi sistem tidak muncul** — periksa izin notifikasi, kanal notifikasi Android, dan pembatasan baterai. Permintaan waktu berulang dari HP yang sama dibatasi sekali dalam 10 menit.
- **Setelah kabel USB dicabut** — cek ulang `adb devices -l` dan jalankan kembali `adb reverse` jika menggunakan API laptop.
