#!/usr/bin/env bash
# Paket PC buyer: jar + dist + image runtime. Buyer tidak menjalankan Maven/npm dan tidak pull image.
set -euo pipefail

root="$(cd "$(dirname "$0")/.." && pwd)"
dest="$root/Xentrix"
platform="linux/amd64"

if [[ ! -d "$dest" ]]; then
  echo "Folder $dest tidak ada." >&2
  exit 1
fi

for cmd in mvn npm docker; do
  if ! command -v "$cmd" >/dev/null 2>&1; then
    echo "$cmd tidak ada. Paket offline dibangun di mesin penyiapan, bukan di PC buyer." >&2
    exit 1
  fi
done

if ! docker info >/dev/null 2>&1; then
  echo "Docker belum jalan. Nyalakan Docker Desktop di mesin penyiapan." >&2
  exit 1
fi

version_file="$root/VERSION"
if [[ ! -f "$version_file" ]]; then
  echo "File VERSION tidak ada di root repo." >&2
  exit 1
fi
version="$(tr -d '[:space:]' < "$version_file")"
if [[ -z "$version" ]]; then
  echo "File VERSION kosong." >&2
  exit 1
fi

printf '%s\n' "$version" > "$root/backend/src/main/resources/app.version"
printf '%s\n' "$version" > "$dest/VERSION"

echo "== jar backend =="
mvn -DskipTests -f "$root/backend/pom.xml" package
shopt -s nullglob
jars=( "$root/backend/target"/motokredit-backend-*.jar )
shopt -u nullglob
if [[ ${#jars[@]} -eq 0 ]]; then
  echo "Jar backend tidak ditemukan di backend/target." >&2
  exit 1
fi
jar="${jars[0]}"
mkdir -p "$dest/app/backend"
cp "$jar" "$dest/app/backend/app.jar"
if [[ ! -d "$root/backend/target/lib" ]]; then
  echo "Folder library backend/target/lib tidak ada. Jar tipis butuh salinan dependency." >&2
  exit 1
fi
rm -rf "$dest/app/backend/lib"
mkdir -p "$dest/app/backend/lib"
cp "$root/backend/target/lib/"*.jar "$dest/app/backend/lib/"

echo "== tampilan web =="
(cd "$root/frontend" && npm ci --no-fund --no-audit && npm run build)
if [[ ! -f "$root/frontend/dist/index.html" ]]; then
  echo "frontend/dist/index.html tidak ada setelah npm run build." >&2
  exit 1
fi
rm -rf "$dest/app/web/dist"
mkdir -p "$dest/app/web"
cp -a "$root/frontend/dist" "$dest/app/web/dist"

echo "== image runtime ($platform) =="
docker build --platform "$platform" \
  -f "$root/scripts/offline/Dockerfile.backend-runtime" \
  -t xentrix-backend-runtime:offline \
  "$root/backend/src/main/resources/model-ai"
docker build --platform "$platform" \
  -f "$root/scripts/offline/Dockerfile.web-runtime" \
  -t xentrix-web-runtime:offline \
  "$dest/deploy/nginx"
docker pull --platform "$platform" postgres:16
# Containerd menyimpan indeks multi-arch. Tanpa ini, tar buyer ikut memuat arm, 386, dan lainnya.
if [[ "$(docker image inspect postgres:16 --format '{{.Architecture}}')" != "amd64" ]]; then
  docker build --platform "$platform" -t postgres:16 - <<'EOF'
FROM postgres:16
EOF
fi

require_arch() {
  local ref="$1"
  local arch
  arch="$(docker image inspect "$ref" --format '{{.Architecture}}')"
  if [[ "$arch" != "amd64" ]]; then
    echo "Image $ref berarsitektur $arch, yang dipakai PC buyer adalah amd64." >&2
    exit 1
  fi
}
require_arch xentrix-backend-runtime:offline
require_arch xentrix-web-runtime:offline
require_arch postgres:16

mkdir -p "$dest/images"
docker save -o "$dest/images/xentrix-backend-runtime.tar" xentrix-backend-runtime:offline
docker save -o "$dest/images/xentrix-web-runtime.tar" xentrix-web-runtime:offline
docker save -o "$dest/images/postgres-16.tar" postgres:16

# Sisa salinan sumber dari paket lama tidak boleh ikut ke PC buyer.
rm -rf "$dest/backend/src" "$dest/frontend"
rm -f "$dest/backend/pom.xml" "$dest/backend/Dockerfile" "$dest/deploy/Dockerfile.web"

"$root/scripts/ensure-windows-installers.sh"

echo
echo "Paket offline siap:"
echo "  $dest"
echo "  Versi produk: $version"
echo "  app/backend/app.jar  (kelas aplikasi, tanpa library)"
echo "  app/backend/lib/     (library; ikut Full, dan ikut Delta hanya saat pertama kali atau saat dependency berubah)"
echo "  app/web/dist/"
echo "  images/*.tar  (runtime, nginx, postgres — linux/amd64)"
echo "  installers/  (WSL MSI + Docker Desktop — untuk init pertama)"
echo
echo "PC buyer tidak mengunduh Maven, npm, image, WSL, atau Docker."
echo "Full ke HQ: zip folder Xentrix/ (root di dalam zip) → archive/Xentrix-full-{ver}.zip"
echo "  Sertakan installers/; jangan sertakan .env."
echo "  Unduhan buyer lewat HQ = Xentrix.zip → extract ke C:\\ (OK to all)."
echo "  Overlay: .env tidak di zip jadi password aman. Delta tidak menimpa installers."
echo
echo "Update berurutan (Delta): payload = app/backend/app.jar + app/web/dist/"
echo "Delta pertama setelah jar tipis juga wajib membawa app/backend/lib/ dan app/backend/Dockerfile."
echo "Delta berikutnya tidak mengirim lib/ lagi, kecuali dependency berubah."
echo "Sertakan images/*.tar di payload hanya jika runtime (torch, nginx, postgres) berubah."
