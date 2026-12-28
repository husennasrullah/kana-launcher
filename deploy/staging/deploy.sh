#!/usr/bin/env bash
set -euo pipefail
umask 077
root=/opt/kana-staging
cd "$root"
export RELEASE=${1:?ID rilis wajib}
[[ $RELEASE =~ ^[0-9a-f]{40}-[0-9]+-[0-9]+$ ]] || exit 2
dir="$root/releases/$RELEASE"
exec 9>"$root/deploy.lock"
flock -n 9 || { echo "Deployment lain sedang berjalan" >&2; exit 1; }
test -s .env && test -f firebase-admin.json || { echo "Periksa .env dan Firebase Admin" >&2; exit 1; }
grep -qx "KANA_UID=$(id -u)" .env && [[ "$(id -u)" != 0 ]] || {
  echo "Jalankan sebagai akun deploy non-root yang membuat .env" >&2
  exit 1
}
domain=$(sed -n 's/^STAGING_DOMAIN=//p' .env)
[[ $domain =~ ^[a-z0-9][a-z0-9.-]*\.[a-z]{2,}$ ]] || exit 2
compose=(docker compose -p kana-staging --env-file "$root/.env" -f "$dir/compose.yaml")
"${compose[@]}" config --quiet
docker image inspect "kana-staging-api:$RELEASE" >/dev/null

for f in access.sha version.json site/index.html site/beta/index.html apks/kana-{launcher,parent}.apk; do
  test -s "$dir/beta/$f" || { echo "Distribusi beta tidak lengkap"; exit 1; }
done
# Periksa file sebagai user node di image sebelum migrasi.
"${compose[@]}" run --rm --no-deps -T api node -e '
  try {
    require("firebase-admin").credential.cert(process.env.FIREBASE_SERVICE_ACCOUNT_FILE);
  } catch {
    console.error("Firebase Admin tidak terbaca atau format tidak valid");
    process.exit(1);
  }
  if (Boolean(process.env.SUMOPOD_API_KEY) !== Boolean(process.env.SUMOPOD_WEBHOOK_SECRET))
    throw Error("Isi kedua nilai SumoPod Sandbox atau kosongkan keduanya");
'
"${compose[@]}" up -d --wait --wait-timeout 120 postgres redis
"${compose[@]}" run --rm --no-deps -T api ./node_modules/.bin/prisma migrate deploy
"${compose[@]}" up -d --no-deps --wait --wait-timeout 120 api
curl -fsS --max-time 10 http://127.0.0.1:13999/health >/dev/null
curl -fsS --max-time 10 http://127.0.0.1:13999/subscription/prices >/dev/null
curl -fsS --max-time 10 http://127.0.0.1:13999/download/version > /dev/null
curl -fsS --max-time 10 http://127.0.0.1:13999/beta/ > /dev/null
curl -fsS --max-time 15 "https://$domain/health" | grep -q '"status":"ok"'
ln -sfn "$dir" current
printf 'Staging aktif %s\n' "$RELEASE"
