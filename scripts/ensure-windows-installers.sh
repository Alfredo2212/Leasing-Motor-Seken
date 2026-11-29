#!/usr/bin/env bash
# Unduh pemasang WSL + Docker Desktop ke Xentrix/installers/ (mesin penyiapan, punya internet).
# File ini ikut zip Full HQ; tidak di-commit. Init buyer tidak mengunduh.
set -euo pipefail

root="$(cd "$(dirname "$0")/.." && pwd)"
dest="$root/Xentrix/installers"
mkdir -p "$dest"

wsl_name="wsl.3.0.3.0.x64.msi"
docker_name="Docker Desktop Installer.exe"
wsl_url="https://github.com/microsoft/WSL/releases/download/3.0.3/wsl.3.0.3.0.x64.msi"
docker_url="https://desktop.docker.com/win/main/amd64/Docker%20Desktop%20Installer.exe"

fetch() {
  local url="$1" out="$2" min_bytes="$3"
  if [[ -f "$out" ]]; then
    local sz
    sz="$(wc -c < "$out" | tr -d ' ')"
    if [[ "$sz" -ge "$min_bytes" ]]; then
      echo "  sudah ada $(basename "$out") (${sz} byte)"
      return
    fi
    echo "  $(basename "$out") terlalu kecil (${sz} byte) — unduh ulang"
    rm -f "$out"
  fi
  echo "  mengunduh $(basename "$out") …"
  curl -fL --retry 3 --retry-delay 2 -o "$out" "$url"
  local sz
  sz="$(wc -c < "$out" | tr -d ' ')"
  if [[ "$sz" -lt "$min_bytes" ]]; then
    echo "Berkas $(basename "$out") terlalu kecil (${sz} byte). Unduhan gagal." >&2
    exit 1
  fi
}

if ! command -v curl >/dev/null 2>&1; then
  echo "curl tidak ada. Perlu unduh pemasang Windows ke $dest." >&2
  exit 1
fi

echo "== pemasang Windows (WSL + Docker) =="
fetch "$wsl_url" "$dest/$wsl_name" 1000000
fetch "$docker_url" "$dest/$docker_name" 50000000
echo "  $dest"
