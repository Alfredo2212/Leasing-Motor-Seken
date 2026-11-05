#!/usr/bin/env bash
set -euo pipefail

root="$(cd "$(dirname "$0")/.." && pwd)"
dest="$root/motokredit_prod"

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

echo "Paket produksi siap disalin:"
echo "  $dest"
echo
echo "Salin seluruh folder motokredit_prod ke C:\\motokredit di PC server."
echo "Jangan salin .env laptop."
