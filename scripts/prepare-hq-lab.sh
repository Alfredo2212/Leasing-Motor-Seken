#!/usr/bin/env bash
# Persiapan lab Xentrix HQ (DB + npm + cek kunci + opsi Full zip).
# Tidak men-start server (itu dua terminal — lihat docs/lab-hq/01-persiapan-hq.md).
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

ok() { echo "  OK  $*"; }
warn() { echo "  WARN $*"; }
ko() { echo "  FAIL $*"; exit 1; }

WITH_FULL_ZIP=0
if [[ "${1:-}" == "--with-full-zip" ]]; then
  WITH_FULL_ZIP=1
fi

echo "== prepare-hq-lab =="

echo "[1] Prasyarat CLI"
command -v java >/dev/null || ko "java tidak ada"
command -v mvn >/dev/null || ko "mvn tidak ada"
command -v node >/dev/null || ko "node tidak ada"
command -v npm >/dev/null || ko "npm tidak ada"
command -v docker >/dev/null || ko "docker tidak ada"
ok "java / mvn / node / docker"

echo "[2] Postgres lab (docker compose db)"
if ! docker info >/dev/null 2>&1; then
  ko "Docker daemon tidak jalan. Buka Docker Desktop dulu."
fi
docker compose up -d db >/dev/null
# tunggu healthy
for i in $(seq 1 30); do
  if docker exec motokredit-db pg_isready -U motokredit >/dev/null 2>&1; then
    break
  fi
  sleep 1
  if [[ "$i" -eq 30 ]]; then
    ko "Postgres belum siap di container motokredit-db"
  fi
done
ok "container motokredit-db siap"

echo "[3] Database xentrix_hq"
if docker exec motokredit-db psql -U motokredit -d postgres -tAc \
  "SELECT 1 FROM pg_database WHERE datname='xentrix_hq'" | grep -q 1; then
  ok "xentrix_hq sudah ada"
else
  docker exec motokredit-db psql -U motokredit -d postgres -c "CREATE DATABASE xentrix_hq;" >/dev/null
  ok "xentrix_hq dibuat"
fi

echo "[4] Private key lisensi"
if [[ -f tools/license/private.pem ]]; then
  ok "tools/license/private.pem ada"
else
  warn "tools/license/private.pem HILANG — tab Lisensi gagal sign."
  warn "Salin kunci lama yang berpasangan dengan tools/license/public.pem (jangan genrsa baru)."
fi

echo "[5] npm install hq/frontend"
(cd hq/frontend && npm install --no-fund --no-audit)
ok "hq/frontend"

echo "[6] Arsip Full"
ARCHIVE_DIR="releases/patches/archive"
mkdir -p "$ARCHIVE_DIR"
VERSION="$(tr -d '[:space:]' < VERSION)"
FULL_ZIP="$ARCHIVE_DIR/Xentrix-full-${VERSION}.zip"
if [[ -f "$FULL_ZIP" ]]; then
  ok "sudah ada $FULL_ZIP"
  # Zip lama (flat, tanpa root Xentrix/) → Extract All bisa salah folder; rebuild disarankan.
  if ! unzip -l "$FULL_ZIP" 2>/dev/null | awk '{print $4}' | grep -q '^Xentrix/'; then
    warn "zip lama tampak tanpa root Xentrix/ — rebuild: rm \"$FULL_ZIP\" && $0 --with-full-zip"
  fi
elif [[ "$WITH_FULL_ZIP" -eq 1 ]]; then
  echo "    package-prod + zip Full @ ${VERSION} (bisa lama / besar)…"
  ./scripts/package-prod.sh
  command -v zip >/dev/null || ko "zip tidak ada (install zip)"
  # Root folder Xentrix/ di dalam zip → Extract All / extract ke C:\ = folder Xentrix
  # (bukan flat files yang membuat folder dari nama zip versi).
  # installers/ ikut (WSL + Docker) supaya init pertama lengkap; .env tidak.
  zip -r "$FULL_ZIP" Xentrix \
    -x "*.DS_Store" -x "**/.DS_Store" -x "__MACOSX/*" \
    -x "Xentrix/.env"
  ok "dibuat $FULL_ZIP"
else
  warn "belum ada $FULL_ZIP"
  warn "jalankan: ./scripts/prepare-hq-lab.sh --with-full-zip"
fi

echo
echo "Lanjut boot (dua terminal):"
echo "  cd hq/backend && mvn spring-boot:run"
echo "  cd hq/frontend && npm run dev"
echo "UI: http://localhost:5175   API: http://localhost:8091"
echo "Login lab: admin / Admin@123"
echo "Panduan: docs/lab-hq/01-persiapan-hq.md"
echo
echo "PASS prepare-hq-lab"
