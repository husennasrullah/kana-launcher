#!/usr/bin/env bash
set -euo pipefail
umask 077
domain=${1:-kanakids.senlabs.web.id}
[[ $domain =~ ^[a-z0-9][a-z0-9.-]*\.[a-z]{2,}$ ]] || { echo "Domain tidak valid" >&2; exit 1; }
set -o noclobber
{
  printf 'STAGING_DOMAIN=%s\n' "$domain"
  printf 'KANA_UID=%s\nKANA_GID=%s\n' "$(id -u)" "$(id -g)"
  for name in DB_PASSWORD REDIS_PASSWORD JWT_SECRET JWT_REFRESH_SECRET JWT_DEVICE_SECRET; do
    value=$(openssl rand -hex 32)
    printf '%s=%s\n' "$name" "$value"
  done
  printf 'SUMOPOD_API_KEY=\nSUMOPOD_WEBHOOK_SECRET=\n'
} > .env
