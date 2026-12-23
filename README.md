<div align="center">

<img src="apps/landing/assets/brand-mark.png" width="96" alt="Logo Kana">

# Kana

**Jam main yang jelas di HP anak.**<br>
Beranda Android khusus anak usia 3–9 tahun, diatur dari HP orang tua.

![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B-243957?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack_Compose-FF890A?logo=kotlin&logoColor=white)
![NestJS](https://img.shields.io/badge/NestJS-API-243957?logo=nestjs&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-FF890A?logo=postgresql&logoColor=white)

[Fitur](#fitur) · [Cara kerja](#cara-kerja) · [Menjalankan di lokal](#menjalankan-di-lokal) · [Dokumentasi](docs/README.md)

<img src="apps/landing/assets/kids-home-dark.webp" width="200" alt="Beranda Kana Launcher mode gelap">
<img src="apps/landing/assets/kids-home-light.webp" width="200" alt="Beranda Kana Launcher mode terang">
<img src="apps/landing/assets/parent-dashboard.webp" width="200" alt="Beranda Kana Parent">

</div>

> **Status:** dalam pengembangan dan belum dirilis di Google Play. Lihat [rencana kerja](docs/rencana/rencana-kerja.md).

## Fitur

**Kana Launcher, di HP anak**
- Beranda berisi aplikasi yang diizinkan, dikelompokkan per kategori
- Sisa waktu bermain, jam istirahat, dan batas per aplikasi
- Kembali ke beranda saat anak membuka aplikasi yang tidak diizinkan
- Tombol "Minta Izin" saat waktu habis, dan PIN untuk orang tua
- Aturan terakhir tetap berlaku saat offline

**Kana Parent, di HP orang tua**
- Pilih aplikasi dari daftar yang benar-benar terpasang di HP anak
- Atur jadwal dan jatah waktu per hari
- Laporan pemakaian harian, 7 hari, dan 30 hari
- Kunci HP, buka kunci, kirim pesan, dan tambah waktu dari jauh
- Beberapa HP anak dalam satu akun

## Cara kerja

```mermaid
flowchart LR
    P["Kana Parent<br>HP orang tua"] <--> A["API<br>NestJS"]
    L["Kana Launcher<br>HP anak"] <--> A
    A --> D[("PostgreSQL<br>Redis")]
    A --> F["Firebase"]
    F -. push .-> P
    F -. perintah .-> L
    A <--> S["SumoPod<br>QRIS"]
```

Detailnya ada di [dokumen arsitektur](docs/teknis/arsitektur.md).

## Paket

| | Gratis | Kana Premium | Kana Family |
|---|:---:|:---:|:---:|
| Harga awal per 30 hari | Rp0 | Rp29.000 | Rp49.000 |
| HP anak | 1 | 2 | 5 |
| Aplikasi diizinkan per HP | 5 | Tanpa batas | Tanpa batas |
| Jadwal dan batas waktu | ✓ | ✓ | ✓ |
| Kontrol jarak jauh | – | ✓ | ✓ |
| Riwayat laporan di API | Hari ini | 30 hari | 90 hari |

## Menjalankan di lokal

Butuh Docker, JDK 17, dan Android Studio.

**1. Jalankan API**

```bash
git clone https://github.com/husennasrullah/kana-launcher.git
cd kana-launcher
cp .env.example .env        # lalu isi nilainya
docker compose up -d
docker compose exec api npx prisma migrate deploy
docker compose exec api npx prisma db seed
```

API tersedia di `http://localhost:3000` dan Swagger di `http://localhost:3000/api/docs`. Akun contohnya `ayah@demo.com` dengan password `password123`.

**2. Jalankan aplikasi Android**

Isi `local.properties` di `apps/kids-launcher/` dan `apps/parent-app/`, lalu buka masing-masing folder di Android Studio. Garis miring di akhir URL wajib ada.

```properties
sdk.dir=/path/ke/Android/Sdk
api.baseUrl=http://10.0.2.2:3000/
```

Alamat `10.0.2.2` berlaku untuk emulator. Untuk HP fisik, ikuti [panduan uji perangkat](docs/panduan/uji-perangkat.md).

**3. Coba API dengan Postman**

Impor koleksi dan environment dari [`docs/postman/`](docs/postman/README.md).

## Struktur project

```
├── apps/
│   ├── api/             Backend NestJS dan Prisma
│   ├── kids-launcher/   Kana Launcher
│   ├── parent-app/      Kana Parent
│   └── landing/         Landing page
├── packages/shared/     Pustaka Android bersama
├── docs/                Dokumentasi dan koleksi Postman
├── promo/               Video promo
├── nginx/               Reverse proxy
└── scripts/             Setup VPS, backup, dan uji pemblokiran
```

## Dokumentasi

| Topik | Dokumen |
|---|---|
| Semua dokumen | [docs/README.md](docs/README.md) |
| Endpoint API | [docs/teknis/api.md](docs/teknis/api.md) |
| Push notification | [docs/panduan/firebase.md](docs/panduan/firebase.md) |
| Deployment | [docs/panduan/deployment.md](docs/panduan/deployment.md) |
| Panduan AI agent | [AGENTS.md](AGENTS.md) |

## Lisensi

Private. All rights reserved.
