#!/usr/bin/env bash
set -euo pipefail

root="$(cd "$(dirname "$0")/.." && pwd)"
dest="$root/Xentrix"

if [[ ! -d "$dest" ]]; then
  echo "Folder $dest tidak ada." >&2
  exit 1
fi

rsync -a --delete \
  --exclude target \
  --exclude data \
  --exclude Dockerfile \
  --exclude .dockerignore \
  "$root/backend/src/" "$dest/backend/src/"
cp "$root/backend/pom.xml" "$dest/backend/pom.xml"

rsync -a --delete \
  --exclude node_modules \
  --exclude dist \
  --exclude README.md \
  "$root/frontend/" "$dest/frontend/"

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
printf '%s\n' "$version" > "$dest/VERSION"
printf '%s\n' "$version" > "$dest/backend/src/main/resources/app.version"
# Jaga resources lokal selaras dengan VERSION root (sumber kebenaran).
printf '%s\n' "$version" > "$root/backend/src/main/resources/app.version"

echo "Paket produksi siap disalin:"
echo "  $dest"
echo "  Versi produk: $version"
echo
echo "Salin seluruh folder Xentrix ke C:\\Xentrix di PC server."
echo "Jangan salin .env laptop."
