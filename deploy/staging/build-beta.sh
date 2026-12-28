#!/usr/bin/env bash
set -euo pipefail
root=$(pwd)
dest=${1:?output directory}
code=${2:?version code}
tools=${ANDROID_HOME:?}/build-tools/36.0.0
[[ $code =~ ^[1-9][0-9]{0,8}$ ]] || exit 2
version="0.1.0-beta.$code"
mkdir -p "$dest/apks" "$dest/site"
cp -R apps/landing/. "$dest/site/"
for app in parent-app kids-launcher; do
  base="$root/apps/$app"
  test -s "$base/app/google-services.json"
  grep -qx 'api.baseUrl=https://kanakids.senlabs.web.id/' "$base/local.properties"
  if [[ "$app" = parent-app ]]; then name=parent; else name=launcher; fi
  "$base/gradlew" -p "$base" assembleRelease --no-daemon --max-workers=1 \
    -PkanaVersionCode="$code" -PkanaVersionName="$version" "${@:3}"
  apk="$dest/apks/kana-$name.apk"
  "$tools/apksigner" sign --ks "$BETA_KEY" --ks-pass file:"$BETA_PASSWORD" --ks-key-alias kana-beta \
    --v4-signing-enabled false --out "$apk" "$base/app/build/outputs/apk/release/app-release-unsigned.apk"
  "$tools/apksigner" verify "$apk"
  "$tools/aapt" dump badging "$apk" | grep "^package: name='com.kidslaunch.$name' versionCode='$code'"
done
cp "$BETA_ACCESS_HASH" "$dest/access.sha"
node - "$dest" "$version" "$code" <<'NODE'
const fs = require('node:fs');
const { createHash } = require('node:crypto');
const [dir, version, code] = process.argv.slice(2);
const files = ['parent','launcher'].map(id => {
  const data = fs.readFileSync(dir+'/apks/kana-'+id+'.apk');
  return {id, bytes:data.length, sha256:createHash('sha256').update(data).digest('hex')};
});
fs.writeFileSync(dir+'/version.json', JSON.stringify({version, code:Number(code), date:new Date(),files}));
NODE
