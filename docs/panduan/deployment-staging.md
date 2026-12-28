# Deploy backend Kana ke staging

Gunakan branch **`staging`**. Setiap push ke branch ini menjalankan [GitHub Actions staging](../../.github/workflows/staging.yml). Push ke `main` masih menjalankan workflow produksi. Jangan pakai `main` untuk mencoba staging.

Endpoint yang dituju adalah **`https://kanakids.senlabs.web.id/`**. Record A `kanakids` di zona Cloudflare `senlabs.web.id` harus menunjuk ke IPv4 VPS. Saat proxy Cloudflare aktif, hasil DNS publik berisi alamat Cloudflare. Verifikasi IP asal di dashboard Cloudflare. Gunakan IP VPS atau hostname SSH tersendiri untuk SSH dan SCP.

Periksa jalur publik dan sertifikat asal secara terpisah. Ganti `IP_VPS` dengan IPv4 VPS. Setelah deployment, kedua permintaan harus mendapat HTTP 200 dan JSON dengan status `ok`.

```bash
DOMAIN=kanakids.senlabs.web.id
VPS_IP=IP_VPS
curl -fsS "https://$DOMAIN/health"
curl -fsS --resolve "$DOMAIN:443:$VPS_IP" "https://$DOMAIN/health"
```

VPS memakai Ubuntu x86_64 dengan Docker dan Nginx dalam container yang sudah melayani port 80 dan 443. Jangan menyalakan Nginx kedua di host. Gunakan akun SSH non-root dengan akses Docker.

GitHub membangun image untuk Linux amd64, menguji migrasi di database sementara, lalu mengirim image terkompresi dan file rilis lewat SSH. VPS tidak perlu checkout repo atau login GHCR. [Compose staging](../../deploy/staging/compose.yaml) memakai project `kana-staging`, volume PostgreSQL dan Redis terpisah, serta API di `127.0.0.1:13999`. Aplikasi Android tetap dipasang sendiri di HP.

## 1. Persiapan satu kali di VPS

Arahkan DNS A subdomain ke VPS. Pasang AAAA hanya jika IPv6 juga berfungsi. Pastikan SSH bisa dijangkau runner GitHub, port 80 dan 443 tersedia untuk proxy, dan port lokal 13999 kosong. Periksa sebelum mengubah layanan VPS yang sudah ada.

```bash
uname -m
docker version
docker compose version
docker compose up --help | grep -- --wait
ss -lnt | grep -E ':(80|443|13999) ' || true
command -v curl openssl flock
sudo install -d -m 700 -o "$(id -un)" -g "$(id -gn)" /opt/kana-staging
```

Jalankan perintah berikut di **laptop dari root repo**. Gunakan akun deploy yang baru diperiksa dan sesuaikan port SSH. File Firebase Admin yang dipakai API lokal berada di lokasi yang ditunjuk `FIREBASE_SERVICE_ACCOUNT_FILE` dalam `apps/api/.env`. Ambil file itu tanpa menyalin seluruh `.env`.

```bash
VPS=ubuntu@IP_VPS
SSH_PORT=22
scp -P "$SSH_PORT" deploy/staging/{init-env.sh,nginx-docker.conf.template,nginx.conf.template} "$VPS:/opt/kana-staging/"
FIREBASE_FILE=$(python3 - <<'PY'
from pathlib import Path
for line in Path("apps/api/.env").read_text().splitlines():
    key, _, value = line.partition("=")
    if key.strip() == "FIREBASE_SERVICE_ACCOUNT_FILE":
        print(value.strip().strip(chr(34) + chr(39)))
        break
PY
)
test -f "$FIREBASE_FILE" && ssh -p "$SSH_PORT" "$VPS" \
  'cd /opt/kana-staging && umask 077 && set -C && cat > firebase-admin.json' < "$FIREBASE_FILE"
```

Kedua APK tetap memakai `google-services.json` yang sudah ada. Jangan mengunggah kunci Admin ke GitHub atau menyertakannya dalam APK. Perintah salin di atas menolak menimpa file Admin yang sudah ada.

## 2. Konfigurasi staging di VPS

Jalankan sebagai akun deploy yang sama, tanpa sudo. Skrip membuat `.env` dengan izin 600, UID/GID akun deploy, serta lima nilai acak terpisah untuk database, Redis dan JWT. Skrip menolak menimpa `.env`.

```bash
cd /opt/kana-staging
DOMAIN=kanakids.senlabs.web.id
bash init-env.sh "$DOMAIN"
chmod 600 firebase-admin.json
test -s firebase-admin.json
```

Untuk pembayaran, isi `SUMOPOD_API_KEY` dan `SUMOPOD_WEBHOOK_SECRET` melalui editor di VPS. Pakai kredensial **Sandbox** dan daftarkan webhook `https://kanakids.senlabs.web.id/subscription/webhook` di SumoPod Sandbox. Keduanya boleh dikosongkan untuk uji tanpa pembayaran. Compose menetapkan `SUMOPOD_IS_PRODUCTION=false` dan QRIS. `NODE_ENV=production` mengaktifkan pengaturan proxy NestJS dan menonaktifkan Swagger.

Simpan cadangan rahasia secara terpisah. Mengganti password di `.env` tidak otomatis mengubah password pada volume PostgreSQL yang sudah dibuat. Mengganti `JWT_DEVICE_SECRET` mengharuskan HP anak dihubungkan ulang.

## 3. HTTPS sebelum deploy pertama

[Template Nginx Docker](../../deploy/staging/nginx-docker.conf.template) memakai alias `kana-staging-api:3000`. Alamat `127.0.0.1:13999` hanya untuk pemeriksaan dari host. Di dalam container Nginx, loopback mengarah ke Nginx sendiri.

### Status VPS Kana pada 28 Desember 2026

Konfigurasi aktif ada di `/srv/senlabs/infra-files/nginx/conf.d/kanakids.senlabs.web.id.conf` pada commit `cda4a06` repo `infra-files`. Jaringan eksternal `kana-staging-edge` sudah dibuat dan Nginx sudah terhubung. HTTPS origin dan Cloudflare lulus verifikasi. HTTP mengalihkan ke HTTPS dengan kode 308. Sebelum API dideploy, akses `/health` menghasilkan 502.

- Compose proxy tidak diubah. Jika container Nginx dibuat ulang, periksa `docker network inspect kana-staging-edge --format '{{range .Containers}}{{println .Name}}{{end}}'`. Bila Nginx belum terhubung, dengan persetujuan pengelola jalankan `docker network connect kana-staging-edge infra-files-nginx-1`. Jangan sambungkan Nginx ke jaringan database.
- Certbot memakai webroot host `/srv/senlabs/infra-files/nginx/conf.d/acme` lewat mount yang sudah ada. Pertahankan lokasi HTTP challenge. Timer Certbot aktif dan hook pembaruan sertifikat Kana menguji konfigurasi sebelum reload Nginx. Periksa hook jika nama container berubah.
- Saat memperbarui proxy, pertahankan berkas `.disabled` di VPS dan uji `docker exec infra-files-nginx-1 nginx -t` sebelum reload.

### Alternatif khusus VPS lain tanpa proxy Docker

Lewati bagian ini di VPS Kana saat ini. Contoh untuk Nginx di host Ubuntu dengan direktori `sites-enabled`. Pasang paket hanya jika belum ada. Pastikan nama situs `kana-staging` belum digunakan.

```bash
sudo apt-get update
sudo apt-get install -y nginx certbot python3-certbot-nginx
cd /opt/kana-staging
DOMAIN=$(sed -n 's/^STAGING_DOMAIN=//p' .env)
sed "s/STAGING_DOMAIN/$DOMAIN/g" nginx.conf.template | sudo tee /etc/nginx/sites-available/kana-staging >/dev/null
sudo ln -s /etc/nginx/sites-available/kana-staging /etc/nginx/sites-enabled/kana-staging
sudo nginx -t && sudo systemctl reload nginx
sudo certbot --nginx --redirect -d "$DOMAIN"
sudo certbot renew --dry-run --cert-name "$DOMAIN"
```

Nginx bisa mengembalikan 502 sampai API pertama aktif. Jika VPS memakai firewall, biarkan port 13999, 5432, dan 6379 tertutup untuk publik. Template Nginx hanya disalin saat persiapan awal. Perubahan template berikutnya perlu diterapkan manual sambil mempertahankan konfigurasi TLS Certbot.

## 4. GitHub Actions

Di repo GitHub, buka **Settings → Environments → New environment**. Buat `staging`, batasi deployment ke branch `staging`, lalu isi **Environment secrets** berikut. Lindungi branch karena akun dengan akses Docker dapat mengendalikan host.

| Nama | Isi |
|---|---|
| `STAGING_HOST` | IP atau nama host SSH VPS, tanpa skema URL |
| `STAGING_USER` | Akun deploy non-root pemilik direktori staging |
| `STAGING_PORT` | Port SSH, opsional, default 22 |
| `STAGING_SSH_KEY` | Private key SSH khusus Actions tanpa passphrase, termasuk baris awal dan akhir. Pasang public key pasangannya di `~/.ssh/authorized_keys` akun deploy |
| `STAGING_KNOWN_HOSTS` | Baris known_hosts terverifikasi untuk host dan port tersebut |

Untuk mendapatkan baris known_hosts dari **konsol VPS tepercaya**, pakai nilai host dan port yang sama dengan GitHub.

```bash
HOST=IP_VPS
PORT=22
if [ "$PORT" != 22 ]; then HOST="[$HOST]:$PORT"; fi
awk -v host="$HOST" '{print host, $1, $2}' /etc/ssh/ssh_host_ed25519_key.pub
```

Jika perlu key deploy baru, buat di laptop dengan `ssh-keygen -t ed25519 -f ~/.ssh/kana-staging-actions` dan gunakan `ssh-copy-id -i ~/.ssh/kana-staging-actions.pub -p "$SSH_PORT" "$VPS"`. Simpan private key hanya di tempat aman dan secret GitHub yang sesuai.

## 5. Deploy dan verifikasi

1. Pastikan commit mencakup workflow, direktori `deploy/staging`, perubahan API, lockfile, dan seluruh migrasi termasuk `20261228000000_command_order_usage_retry`. Periksa agar file rahasia tidak ikut.
2. Push commit yang sudah ditinjau ke **`staging`**. Contoh dari commit lokal yang tepat adalah `git push origin HEAD:staging`. Hindari force push. Jika branch diproteksi, gunakan pull request.
3. Buka **Actions → Kana API staging**. CI menjalankan TypeScript, lint, Jest, build image, migrasi dan uji HTTP di runner. Deploy memeriksa file Admin sebagai pengguna container, menjalankan migrasi di VPS, memperbarui API, lalu memeriksa HTTP lokal dan HTTPS publik. Perubahan API satu container dapat menyebabkan jeda singkat.
4. Untuk mengulang, gunakan **Re-run jobs**. Jika workflow sudah tersedia di branch default, **Run workflow** juga dapat dipakai dengan memilih `staging`.

Di VPS, sesudah deploy berhasil, gunakan perintah berikut dalam satu sesi Bash.

```bash
cd /opt/kana-staging
export RELEASE=$(basename "$(readlink -f current)")
dc=(docker compose -p kana-staging --env-file "$PWD/.env" -f "$PWD/current/compose.yaml")
"${dc[@]}" ps
"${dc[@]}" exec -T api ./node_modules/.bin/prisma migrate status
DOMAIN=$(sed -n 's/^STAGING_DOMAIN=//p' .env)
curl -fsS "https://$DOMAIN/health"
curl -fsS "https://$DOMAIN/subscription/prices"
```

Harapkan status `ok`, daftar harga Premium dan Family, dan seluruh migrasi terpasang. Untuk kedua APK, atur `api.baseUrl=https://kanakids.senlabs.web.id/` di `apps/kids-launcher/local.properties` dan `apps/parent-app/local.properties`. Pertahankan baris lain. Ikuti [panduan uji HP](uji-perangkat.md) untuk build dan pemasangan. Gunakan akun uji staging. Data lokal dan akun development tidak berpindah otomatis.

Cek login, hubungan dua HP, perintah kunci dan buka kunci, laporan pemakaian, serta pembayaran sandbox bila diaktifkan. Validasi kredensial saat deploy hanya memeriksa keterbacaan file dan format. Pastikan pengiriman FCM benar-benar berhasil melalui [panduan Firebase](firebase.md), karena polling juga bisa menjalankan perintah.

## 6. Operasi dan pemulihan

Untuk cadangan sebelum perubahan berikutnya, jalankan di sesi yang sudah memiliki array `dc`. Salin hasil ke penyimpanan privat di luar VPS dan uji pemulihan di database terpisah.

```bash
umask 077
"${dc[@]}" exec -T postgres pg_dump -U kana -d kana_staging -Fc > "kana-$(date +%Y%m%d-%H%M%S).dump"
```

Jika deploy gagal, periksa langkah yang gagal di Actions. Di VPS, `current` menunjuk rilis terakhir yang lolos pemeriksaan. Container baru mungkin sudah menggantikan yang lama sebelum pemeriksaan HTTPS gagal. Untuk melihat percobaan pertama yang gagal, pilih direktori rilis terkait dari `ls -lt releases` dan gunakan ID lengkapnya.

```bash
cd /opt/kana-staging
ls -lt releases
export RELEASE=ID_RILIS_YANG_DIPERIKSA
dc=(docker compose -p kana-staging --env-file "$PWD/.env" -f "$PWD/releases/$RELEASE/compose.yaml")
"${dc[@]}" ps -a
"${dc[@]}" logs --tail=80 api
docker image ls kana-staging-api
```

Jangan bagikan log mentah atau hasil `docker compose config` yang memuat rahasia. Jika migrasi gagal, periksa `prisma migrate status` dan penyebabnya sebelum mencoba ulang. Jangan jalankan `migrate reset` atau `down -v`.

**Rollback API** hanya bila skema saat ini masih kompatibel. Gunakan ID rilis lama yang pernah berhasil dan masih punya image di VPS. Ini tidak membatalkan migrasi atau memulihkan data.

```bash
cd /opt/kana-staging
export RELEASE=ID_RILIS_LAMA
dir="$PWD/releases/$RELEASE"
docker image inspect "kana-staging-api:$RELEASE" >/dev/null &&
docker compose -p kana-staging --env-file "$PWD/.env" -f "$dir/compose.yaml" up -d --no-deps --wait api &&
curl -fsS "https://$(sed -n 's/^STAGING_DOMAIN=//p' .env)/health" &&
ln -sfn "$dir" current
```

Pantau ruang disk dengan `docker system df`. Image dan direktori rilis lama dipertahankan untuk rollback. Bersihkan hanya rilis Kana staging yang sudah tidak dibutuhkan.

## Distribusi APK beta

Halaman utama dan `/beta/` dilayani oleh API di domain staging. Hanya subfolder `site` yang publik. Setiap push ke staging membangun dua APK release tanpa mode debug dan menandatanganinya dengan kunci beta. Build membaca konfigurasi Firebase Android staging dan alamat API dari local.properties yang dibuat di runner. Kedua APK diverifikasi sebelum folder beta diunggah melalui SSH ke direktori rilis. Compose memasangnya hanya-baca. Versi dan berkas berpindah bersama ketika rilis berganti.

Secret environment GitHub `staging` berikut memakai base64 satu lapis dari masing-masing berkas.

- `BETA_SIGNING_P12` dan `BETA_SIGNING_PASSWORD` berisi keystore PKCS12 alias kana-beta dan berkas sandinya. Simpan cadangan terenkripsi di luar repo. Pertahankan kunci agar pembaruan dapat dipasang.
- `PARENT_FIREBASE_JSON` dan `LAUNCHER_FIREBASE_JSON` berasal dari google-services.json aplikasi masing-masing.
- `BETA_ACCESS_SHA` berasal dari berkas teks berisi SHA-256 heksadesimal kode beta tanpa baris baru. Kode asli hanya dibagikan lewat jalur privat. Untuk mengganti kode, perbarui hash di environment dan deploy ulang. QR hanya membuka halaman beta.

Kode versi mengikuti nomor run dan percobaan workflow. Jangan menjalankan ulang run lama untuk menerbitkan versi baru. APK debug lama dan beta memakai tanda tangan berbeda. Jangan mencopot APK atau menghapus data untuk memaksa pemasangan. Gunakan HP uji yang belum memiliki APK bertanda tangan lain.

Periksa `/download/version`, unduh kedua APK dari halaman beta dan cocokkan SHA-256 serta sertifikat dengan apksigner. Uji juga penolakan kode salah. Rollback ke rilis lama sebelum distribusi beta memerlukan compose dan deploy.sh dari rilis tersebut. Rilis lama mungkin belum menyediakan halaman unduhan.
