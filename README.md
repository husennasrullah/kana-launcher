# Kids Launcher SaaS

Platform Android launcher khusus anak usia 3–9 tahun dengan sistem parental control jarak jauh dan model bisnis freemium.

---

## 📦 Komponen

| App | Direktori | Deskripsi |
|---|---|---|
| Kids Launcher | `apps/kids-launcher/` | Android launcher di HP anak |
| Parent App | `apps/parent-app/` | Android app monitoring untuk orang tua |
| Backend API | `apps/api/` | NestJS REST API |

---

## 🚀 Quick Start (Local Development)

### Prerequisites
- Docker & Docker Compose
- Node.js 20 LTS
- Android Studio (untuk Android apps)

### 1. Clone & Setup

```bash
git clone https://github.com/username/kids-saas.git
cd kids-saas

# Salin dan isi environment variables
cp .env.example .env
# Edit .env — isi semua nilai yang diperlukan
```

### 2. Jalankan Backend

```bash
# Jalankan semua service (API + PostgreSQL + Redis)
docker compose up -d

# Cek status service
docker compose ps

# Lihat log API
docker compose logs -f api
```

API akan berjalan di: `http://localhost:3000`
Swagger docs: `http://localhost:3000/api/docs`

### 3. Jalankan Database Migration

```bash
docker compose exec api npx prisma migrate dev
docker compose exec api npx prisma db seed
```

### 4. Android Development

```bash
# Buka di Android Studio
# kids-launcher: open apps/kids-launcher/
# parent-app: open apps/parent-app/

# Ubah BASE_URL di local.properties
# api.base.url=http://10.0.2.2:3000  (untuk emulator)
# api.base.url=http://192.168.x.x:3000  (untuk device fisik)
```

---

## 🛠️ Tech Stack

**Backend:**
- NestJS (TypeScript) + Prisma ORM
- PostgreSQL 16 + Redis 7
- Firebase FCM untuk push notification. Lihat [panduan setup dan pengujian Firebase](docs/firebase-setup.md).
- SumoPod Managed Payment (QRIS) untuk payment gateway
- Docker + Nginx + Let's Encrypt

**Android:**
- Kotlin + Jetpack Compose
- MVVM + Hilt + Room + DataStore
- Retrofit + Coil + Firebase

---

## 🚢 Deployment ke VPS

### 1. Setup VPS Baru (jalankan sekali)

```bash
# Di VPS (Ubuntu 24.04)
curl -o setup-vps.sh https://raw.githubusercontent.com/username/kids-saas/main/scripts/setup-vps.sh
sudo bash setup-vps.sh
```

Script ini akan menginstall: Docker, Docker Compose, UFW firewall, Fail2Ban, dan setup cron backup.

### 2. Konfigurasi GitHub Secrets

Di repository → Settings → Secrets and variables → Actions, tambahkan:

| Secret | Nilai |
|---|---|
| `VPS_HOST` | IP address VPS |
| `VPS_USER` | Username SSH (biasanya `root` atau `ubuntu`) |
| `VPS_SSH_KEY` | Private key SSH (isi dengan `cat ~/.ssh/id_rsa`) |
| `VPS_PORT` | Port SSH (default: `22`) |

### 3. Deploy

Push ke branch `main` untuk trigger deploy otomatis:

```bash
git push origin main
```

Pipeline akan: test → build Docker image → push ke GHCR → deploy ke VPS via SSH.

> **Wajib di VPS:** `.env` harus berisi `COMPOSE_FILE=docker-compose.yml` (ditambahkan otomatis oleh `setup-vps.sh`).
> Tanpa itu, compose ikut memuat `docker-compose.override.yml` untuk dev: port PostgreSQL/Redis terbuka dan nginx mati.
> Jangan tambahkan baris ini di `.env` lokal.

### 4. Setup SSL (pertama kali)

```bash
# Di VPS, setelah DNS domain sudah diarahkan ke IP VPS
cd /opt/kids-saas
docker compose run --rm certbot certonly \
  --webroot -w /var/www/certbot \
  --email admin@kidslaunch.id \
  --agree-tos \
  -d api.kidslaunch.id
docker compose restart nginx
```

---

## 📁 Struktur Project

```
kids-saas/
├── AGENT.md                        ← Panduan kerja AI agent
├── kids-launcher-saas-plan.md      ← Plan implementasi
├── docker-compose.yml              ← Production services
├── docker-compose.override.yml     ← Local dev overrides
├── .env.example                    ← Template environment vars
├── nginx/conf.d/api.conf           ← Nginx reverse proxy config
├── scripts/
│   ├── setup-vps.sh                ← Initial VPS setup
│   └── backup-db.sh                ← Database backup script
├── .github/workflows/
│   ├── deploy.yml                  ← CI/CD deploy ke VPS
│   └── pr-check.yml                ← Lint + test setiap PR
├── apps/
│   ├── api/                        ← NestJS Backend
│   ├── kids-launcher/              ← Android Kotlin (HP anak)
│   └── parent-app/                 ← Android Kotlin (HP ortu)
└── packages/
    └── shared/
        ├── android-shared/         ← Shared Android library
        └── api-types/              ← Shared TypeScript types
```

---

## 🔧 Perintah Berguna

```bash
# Lihat log semua service
docker compose logs -f

# Restart hanya API
docker compose restart api

# Masuk ke container PostgreSQL
docker compose exec postgres psql -U kidslaunch_user -d kidslaunch

# Masuk ke container Redis
docker compose exec redis redis-cli

# Jalankan migration baru
docker compose exec api npx prisma migrate dev --name nama_migration

# Buka Prisma Studio (GUI database)
docker compose exec api npx prisma studio

# Backup manual
bash scripts/backup-db.sh
```

---

## 📝 Subscription Tiers

| Tier | Harga | Device | Whitelist |
|---|---|---|---|
| Free | Rp 0 | 1 | Max 5 app |
| Premium | Rp 29.000/bulan | 2 | Unlimited |
| Family | Rp 49.000/bulan | 5 | Unlimited |

---

## 📄 Lisensi

Private — All rights reserved.
