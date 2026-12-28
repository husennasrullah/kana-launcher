# Deployment produksi ke VPS

Untuk branch `staging`, ikuti [panduan staging](deployment-staging.md). Staging punya workflow dan file Compose sendiri.

Belum pernah dijalankan ke production. Langkah di bawah berasal dari skrip dan workflow di repo, jadi uji dulu di server percobaan.

## 1. Siapkan VPS

Di Ubuntu 24.04, salin `scripts/setup-vps.sh` ke server lalu jalankan:

```bash
sudo bash setup-vps.sh
```

Skrip memasang Docker, UFW, Fail2Ban, dan cron backup harian. Project ditempatkan di `/opt/kids-saas`. Skrip menawarkan SSL di akhir; lewati dulu dan ikuti langkah 3.

## 2. Isi `.env`

Isi `/opt/kids-saas/.env` berdasarkan `.env.example`. Perhatikan:

- **`COMPOSE_FILE=docker-compose.yml` wajib ada.** `setup-vps.sh` menambahkannya otomatis bila `.env` dibuat oleh skrip. Tanpa itu, Compose memuat konfigurasi dev: port PostgreSQL dan Redis terbuka, dan Nginx mati. Jangan tambahkan di `.env` lokal.
- **`GITHUB_REPOSITORY`** harus sama dengan nama repo di GitHub (huruf kecil), karena dipakai sebagai alamat image.
- **`JWT_SECRET`, `JWT_REFRESH_SECRET`, dan `JWT_DEVICE_SECRET`** harus berbeda. Mengganti `JWT_DEVICE_SECRET` memaksa semua HP anak dihubungkan ulang.
- **Firebase:** lihat [panduan Firebase](firebase.md#api-dengan-docker-compose).

## 3. SSL pertama kali

Nginx tidak bisa menyala sebelum sertifikat ada. Ambil sertifikat pertama dengan port 80 kosong, setelah DNS mengarah ke VPS:

```bash
cd /opt/kids-saas
docker compose stop nginx
docker compose run --rm -p 80:80 --entrypoint certbot certbot certonly \
  --standalone --agree-tos --no-eff-email \
  --email admin@kidslaunch.id -d api.kidslaunch.id
docker compose up -d
```

Container `certbot` memeriksa perpanjangan setiap 12 jam. Nginx perlu `docker compose restart nginx` untuk memuat sertifikat baru.

## 4. GitHub Actions

Tambahkan secret di **Settings → Secrets and variables → Actions**:

| Secret | Isi |
|---|---|
| `VPS_HOST` | IP VPS |
| `VPS_USER` | Username SSH |
| `VPS_SSH_KEY` | Private key SSH khusus deploy |
| `VPS_PORT` | Port SSH, default 22 |

Setiap push ke `main` menjalankan lint dan tes, membuat image, mengirimnya ke GHCR, menjalankan migrasi, lalu mengganti container API. Workflow tidak memperbarui `docker-compose.yml`, `nginx/`, atau `scripts/` di server, jadi perubahan file itu perlu disalin sendiri. Bila image privat, jalankan `docker login ghcr.io` sekali di VPS.

Pasang migrasi dan API **sebelum** membagikan APK baru.

## 5. Perintah harian

```bash
docker compose ps
docker compose logs -f api
docker compose restart api
docker compose exec postgres psql -U kidslaunch_user -d kidslaunch
bash scripts/backup-db.sh
```

Backup diunggah ke bucket `BACKUP_BUCKET_NAME` dan disimpan 30 hari.
