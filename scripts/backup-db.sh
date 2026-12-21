#!/bin/bash
# =============================================================
# backup-db.sh — Backup PostgreSQL ke Cloudflare R2 / AWS S3
# Jadwal: cron setiap hari jam 02:00
# Log: /var/log/kidslaunch-backup.log
# =============================================================

set -e

# --- Load environment variables ---
PROJECT_DIR="/opt/kids-saas"
if [ -f "$PROJECT_DIR/.env" ]; then
  export $(grep -v '^#' "$PROJECT_DIR/.env" | grep -v '^$' | xargs)
fi

# --- Konfigurasi ---
BACKUP_DIR="/tmp/kidslaunch-backups"
TIMESTAMP=$(date +"%Y%m%d_%H%M%S")
FILENAME="kidslaunch_${TIMESTAMP}.sql.gz"
RETENTION_DAYS=30  # Hapus backup lebih dari 30 hari

mkdir -p "$BACKUP_DIR"

echo "[$(date)] ====== Mulai backup database ======"

# =============================================================
# 1. Dump database dari container PostgreSQL
# =============================================================
echo "[$(date)] Dumping database..."
docker exec kidslaunch_postgres pg_dump \
  -U "$DB_USER" \
  -d "$DB_NAME" \
  --no-password \
  | gzip > "$BACKUP_DIR/$FILENAME"

FILE_SIZE=$(du -sh "$BACKUP_DIR/$FILENAME" | cut -f1)
echo "[$(date)] Dump selesai. Ukuran file: $FILE_SIZE"

# =============================================================
# 2. Upload ke Cloudflare R2 / AWS S3
# =============================================================
echo "[$(date)] Upload ke storage bucket..."
aws s3 cp "$BACKUP_DIR/$FILENAME" \
  "s3://${BACKUP_BUCKET_NAME}/daily/$FILENAME" \
  --endpoint-url "$AWS_ENDPOINT_URL" \
  --storage-class STANDARD

echo "[$(date)] Upload berhasil: s3://${BACKUP_BUCKET_NAME}/daily/$FILENAME"

# =============================================================
# 3. Hapus backup lokal setelah upload berhasil
# =============================================================
rm -f "$BACKUP_DIR/$FILENAME"
echo "[$(date)] File lokal dihapus."

# =============================================================
# 4. Hapus backup lama di S3 (lebih dari RETENTION_DAYS hari)
# =============================================================
echo "[$(date)] Membersihkan backup lama (>${RETENTION_DAYS} hari)..."
CUTOFF_DATE=$(date -d "$RETENTION_DAYS days ago" +"%Y-%m-%dT%H:%M:%SZ" 2>/dev/null || \
              date -v-"${RETENTION_DAYS}d" +"%Y-%m-%dT%H:%M:%SZ")

aws s3 ls "s3://${BACKUP_BUCKET_NAME}/daily/" \
  --endpoint-url "$AWS_ENDPOINT_URL" | \
  awk '{print $4}' | \
  while read -r FILE; do
    FILE_DATE=$(echo "$FILE" | grep -oP '\d{8}')
    if [[ -n "$FILE_DATE" ]]; then
      FILE_TIMESTAMP=$(date -d "${FILE_DATE}" +%s 2>/dev/null || \
                       date -j -f "%Y%m%d" "${FILE_DATE}" +%s)
      CUTOFF_TIMESTAMP=$(date -d "$CUTOFF_DATE" +%s 2>/dev/null || \
                         date -j -f "%Y-%m-%dT%H:%M:%SZ" "$CUTOFF_DATE" +%s)
      if [[ "$FILE_TIMESTAMP" -lt "$CUTOFF_TIMESTAMP" ]]; then
        echo "[$(date)] Hapus backup lama: $FILE"
        aws s3 rm "s3://${BACKUP_BUCKET_NAME}/daily/$FILE" \
          --endpoint-url "$AWS_ENDPOINT_URL"
      fi
    fi
  done

echo "[$(date)] ====== Backup selesai ======"
