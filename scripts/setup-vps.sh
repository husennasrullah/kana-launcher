#!/bin/bash
# =============================================================
# setup-vps.sh — Initial VPS Setup untuk Kids Launcher SaaS
# Jalankan sekali di VPS baru: bash setup-vps.sh
# Tested on: Ubuntu 24.04 LTS
# =============================================================

set -e  # Stop on any error

# --- Warna output ---
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

log()  { echo -e "${GREEN}[SETUP]${NC} $1"; }
warn() { echo -e "${YELLOW}[WARN]${NC} $1"; }
err()  { echo -e "${RED}[ERROR]${NC} $1"; exit 1; }

# --- Cek root ---
if [ "$EUID" -ne 0 ]; then
  err "Jalankan script ini sebagai root: sudo bash setup-vps.sh"
fi

# =============================================================
# 1. Update sistem
# =============================================================
log "Update sistem..."
apt-get update -qq && apt-get upgrade -y -qq

# =============================================================
# 2. Install dependencies dasar
# =============================================================
log "Install dependencies dasar..."
apt-get install -y -qq \
  curl \
  git \
  ufw \
  fail2ban \
  unzip \
  awscli

# =============================================================
# 3. Install Docker
# =============================================================
if ! command -v docker &> /dev/null; then
  log "Install Docker..."
  curl -fsSL https://get.docker.com | sh
  systemctl enable docker
  systemctl start docker
  log "Docker berhasil diinstall: $(docker --version)"
else
  log "Docker sudah terinstall: $(docker --version)"
fi

# =============================================================
# 4. Install Docker Compose plugin
# =============================================================
if ! docker compose version &> /dev/null; then
  log "Install Docker Compose plugin..."
  apt-get install -y -qq docker-compose-plugin
  log "Docker Compose berhasil diinstall: $(docker compose version)"
else
  log "Docker Compose sudah terinstall: $(docker compose version)"
fi

# =============================================================
# 5. Konfigurasi Firewall (UFW)
# =============================================================
log "Konfigurasi firewall..."
ufw --force reset
ufw default deny incoming
ufw default allow outgoing
ufw allow ssh
ufw allow 80/tcp    # HTTP
ufw allow 443/tcp   # HTTPS
ufw --force enable
log "Firewall aktif. Status:"
ufw status

# =============================================================
# 6. Konfigurasi Fail2Ban (anti brute-force SSH)
# =============================================================
log "Konfigurasi Fail2Ban..."
systemctl enable fail2ban
systemctl start fail2ban

# =============================================================
# 7. Buat direktori project
# =============================================================
PROJECT_DIR="/opt/kids-saas"
log "Buat direktori project di $PROJECT_DIR..."
mkdir -p "$PROJECT_DIR"
mkdir -p "$PROJECT_DIR/certbot/www"
mkdir -p "$PROJECT_DIR/certbot/conf"

# =============================================================
# 8. Clone repository (opsional — bisa skip jika manual upload)
# =============================================================
warn "Clone repository? (y/n)"
read -r CLONE_REPO

if [ "$CLONE_REPO" = "y" ]; then
  warn "Masukkan URL repository git (contoh: https://github.com/user/kids-saas.git):"
  read -r REPO_URL
  git clone "$REPO_URL" "$PROJECT_DIR"
  log "Repository berhasil di-clone ke $PROJECT_DIR"
else
  warn "Skipped clone. Upload file project secara manual ke $PROJECT_DIR"
fi

# =============================================================
# 9. Setup environment variables
# =============================================================
if [ -f "$PROJECT_DIR/.env.example" ] && [ ! -f "$PROJECT_DIR/.env" ]; then
  cp "$PROJECT_DIR/.env.example" "$PROJECT_DIR/.env"
  warn "File .env dibuat dari .env.example"
  warn "PENTING: Edit $PROJECT_DIR/.env dan isi semua nilai sebelum menjalankan docker compose!"
fi

# Production hanya memakai docker-compose.yml. Tanpa ini compose otomatis memuat
# docker-compose.override.yml: API mode dev, port PostgreSQL/Redis terbuka, nginx mati.
if [ -f "$PROJECT_DIR/.env" ] && ! grep -q '^COMPOSE_FILE=' "$PROJECT_DIR/.env"; then
  printf '\nCOMPOSE_FILE=docker-compose.yml\n' >> "$PROJECT_DIR/.env"
  log "COMPOSE_FILE=docker-compose.yml ditambahkan ke .env"
fi

# =============================================================
# 10. Setup cron job untuk backup database
# =============================================================
log "Setup cron job backup database (setiap hari jam 02:00)..."
CRON_JOB="0 2 * * * /bin/bash $PROJECT_DIR/scripts/backup-db.sh >> /var/log/kidslaunch-backup.log 2>&1"
(crontab -l 2>/dev/null | grep -v "backup-db.sh"; echo "$CRON_JOB") | crontab -
log "Cron job berhasil ditambahkan"

# =============================================================
# 11. Setup SSL dengan Certbot (via Docker)
# =============================================================
warn "Setup SSL sekarang? Pastikan domain sudah diarahkan ke IP VPS ini. (y/n)"
read -r SETUP_SSL

if [ "$SETUP_SSL" = "y" ]; then
  warn "Masukkan domain (contoh: api.kidslaunch.id):"
  read -r DOMAIN
  warn "Masukkan email untuk notifikasi SSL:"
  read -r EMAIL

  log "Menjalankan Certbot untuk domain $DOMAIN..."
  docker run --rm \
    -v "$PROJECT_DIR/certbot/conf:/etc/letsencrypt" \
    -v "$PROJECT_DIR/certbot/www:/var/www/certbot" \
    certbot/certbot certonly \
    --webroot \
    --webroot-path=/var/www/certbot \
    --email "$EMAIL" \
    --agree-tos \
    --no-eff-email \
    -d "$DOMAIN"

  log "SSL certificate berhasil dibuat untuk $DOMAIN"
else
  warn "Skipped SSL setup. Jalankan manual setelah DNS sudah propagate."
fi

# =============================================================
# SELESAI
# =============================================================
echo ""
log "=============================================="
log "  VPS Setup Selesai!"
log "=============================================="
log "Langkah selanjutnya:"
log "  1. Edit /opt/kids-saas/.env"
log "  2. cd /opt/kids-saas"
log "  3. docker compose up -d"
log ""
warn "Catatan: Pastikan DNS domain sudah diarahkan ke IP VPS ini sebelum setup SSL."
