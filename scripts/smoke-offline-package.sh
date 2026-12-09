#!/usr/bin/env bash
# Smoke paket offline: jar + dist + image runtime + image aplikasi.
# Tidak menyimpan tar dan tidak menyalakan compose (supaya tidak menimpa motokredit-db laptop).
set -euo pipefail

root="$(cd "$(dirname "$0")/.." && pwd)"
dest="$root/Xentrix"
platform="linux/amd64"

ok() { echo "  OK  $*"; }
ko() { echo "  FAIL $*"; exit 1; }

echo "== smoke-offline-package =="

echo "[1] Kontrak buyer tanpa unduhan"
grep -q 'pull_policy: never' "$dest/docker-compose.yml" || ko "compose tidak menolak pull"
grep -q 'FROM xentrix-backend-runtime:offline' "$dest/app/backend/Dockerfile" || ko "Dockerfile API bukan salinan jar"
grep -q 'FROM xentrix-web-runtime:offline' "$dest/app/web/Dockerfile" || ko "Dockerfile web bukan salinan dist"
if grep -E 'mvn |npm |apt-get |pip3 ' "$dest/app/backend/Dockerfile" "$dest/app/web/Dockerfile"; then
  ko "Dockerfile buyer masih mengunduh atau mengompilasi"
fi
if grep -q 'Get-RemoteFile' "$dest/scripts/Start-Server.ps1"; then
  ko "Init masih punya jalur unduh"
fi
grep -q -- '--pull never' "$dest/scripts/Start-Server.ps1" || ko "Init tidak memakai --pull never"
grep -q -- '--pull never' "$dest/scripts/Update-Server.ps1" || ko "Update tidak memakai --pull never"
ok "compose, Dockerfile buyer, init, update"

for cmd in mvn npm docker; do
  command -v "$cmd" >/dev/null || ko "$cmd tidak ada"
done
docker info >/dev/null 2>&1 || ko "Docker belum jalan"
ok "mvn, npm, docker"

version="$(tr -d '[:space:]' < "$root/VERSION")"
[[ -n "$version" ]] || ko "VERSION kosong"
printf '%s\n' "$version" > "$root/backend/src/main/resources/app.version"
printf '%s\n' "$version" > "$dest/VERSION"

echo "[2] Jar backend"
mvn -DskipTests -f "$root/backend/pom.xml" package
shopt -s nullglob
jars=( "$root/backend/target"/motokredit-backend-*.jar )
shopt -u nullglob
[[ ${#jars[@]} -gt 0 ]] || ko "jar tidak terbentuk"
mkdir -p "$dest/app/backend"
cp "${jars[0]}" "$dest/app/backend/app.jar"
[[ -d "$root/backend/target/lib" ]] || ko "target/lib tidak ada"
if unzip -l "${jars[0]}" | grep 'BOOT-INF/lib/.*\.jar' | grep -vq 'spring-boot-jarmode-tools'; then
  ko "app.jar masih berisi library"
fi
rm -rf "$dest/app/backend/lib"
mkdir -p "$dest/app/backend/lib"
cp "$root/backend/target/lib/"*.jar "$dest/app/backend/lib/"
ok "app.jar ($(du -h "$dest/app/backend/app.jar" | awk '{print $1}')) + lib ($(du -sh "$dest/app/backend/lib" | awk '{print $1}'))"

echo "[3] Tampilan"
(cd "$root/frontend" && npm ci --no-fund --no-audit && npm run build)
[[ -f "$root/frontend/dist/index.html" ]] || ko "dist/index.html tidak ada"
rm -rf "$dest/app/web/dist"
mkdir -p "$dest/app/web"
cp -a "$root/frontend/dist" "$dest/app/web/dist"
ok "dist"

echo "[4] Image runtime $platform"
docker build --platform "$platform" \
  -f "$root/scripts/offline/Dockerfile.backend-runtime" \
  -t xentrix-backend-runtime:offline \
  "$root/backend/src/main/resources/model-ai"
docker build --platform "$platform" \
  -f "$root/scripts/offline/Dockerfile.web-runtime" \
  -t xentrix-web-runtime:offline \
  "$dest/deploy/nginx"
docker pull --platform "$platform" postgres:16
if [[ "$(docker image inspect postgres:16 --format '{{.Architecture}}')" != "amd64" ]]; then
  docker build --platform "$platform" -t postgres:16 - <<'EOF'
FROM postgres:16
EOF
fi

require_arch() {
  local ref="$1"
  local arch
  arch="$(docker image inspect "$ref" --format '{{.Architecture}}')"
  [[ "$arch" == "amd64" ]] || ko "$ref arsitektur $arch, harus amd64"
  ok "$ref amd64"
}
require_arch xentrix-backend-runtime:offline
require_arch xentrix-web-runtime:offline
require_arch postgres:16

echo "[5] Image aplikasi tanpa pull"
docker build --platform "$platform" --pull=false \
  -t xentrix-api:offline "$dest/app/backend"
docker build --platform "$platform" --pull=false \
  -t xentrix-web:offline "$dest/app/web"
ok "xentrix-api:offline dan xentrix-web:offline"

echo "[6] Isi image"
docker run --rm --platform "$platform" --entrypoint sh xentrix-backend-runtime:offline \
  -c "java -version && python3 -c 'import torch,PIL; print(torch.__version__)' && test -f /opt/xentrix/foto_agunan.py"
ok "runtime: java, torch, foto_agunan.py"
docker run --rm --platform "$platform" --entrypoint python3 xentrix-api:offline \
  -c 'import os,zipfile; names=zipfile.ZipFile("/app/app.jar").namelist(); assert any(n.endswith("app.version") for n in names); assert not any(n.startswith("BOOT-INF/lib/") for n in names); assert any(n.endswith(".jar") for n in os.listdir("/app/lib"))'
ok "api: app.jar tipis berisi app.version, library di /app/lib"
docker run --rm --platform "$platform" --entrypoint sh xentrix-web:offline \
  -c "test -s /usr/share/nginx/html/index.html"
ok "web: index.html"

echo
echo "PASS smoke-offline-package"
echo "Tar images/*.tar belum dibuat. Jalankan ./scripts/package-prod.sh bila smoke ini lulus dan paket buyer perlu disimpan."
