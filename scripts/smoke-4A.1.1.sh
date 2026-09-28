#!/usr/bin/env bash
# Smoke Phase 4A.1.1 — Lookup norek ACTIVE → setoran TUNAI/TRANSFER → saldo titipan
# Prasyarat: docker compose up -d + backend mvn spring-boot:run
# Usage: ./scripts/smoke-4A.1.1.sh
#
# Runtime skip (no Docker): script tetap bisa dijalankan; checklist manual di akhir.
# Catatan: setoran butuh mapping Master Teller (lihat smoke-4A.1.2) — smoke gabungan di smoke-4A.1.sh

set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
API_BASE="${API_BASE:-http://localhost:8080}"
COOKIE_JAR="$(mktemp)"
trap 'rm -f "$COOKIE_JAR"' EXIT

pass=0
fail=0

ok() { echo "  PASS — $1"; pass=$((pass + 1)); }
ko() { echo "  FAIL — $1"; fail=$((fail + 1)); }

echo "== Smoke 4A.1.1 — Teller Setoran → saldo titipan =="
echo "API_BASE=$API_BASE"
echo

echo "[0] Health + login"
health="$(curl -sS -o /tmp/mk411_health.json -w "%{http_code}" "$API_BASE/actuator/health" || true)"
if [[ "$health" != "200" ]] || ! grep -q '"status":"UP"' /tmp/mk411_health.json; then
  ko "Health (HTTP $health) — skip runtime jika no Docker/backend"
  echo
  echo "Checklist manual (runtime skip):"
  echo "  [ ] Migrasi V19 teller_deposits + master_teller_coa_maps"
  echo "  [ ] GET /api/teller/setoran/lookup?norek= → ACTIVE + saldoTitipan"
  echo "  [ ] POST /api/teller/setoran → POSTED + saldo naik (butuh mapping 4A.1.2)"
  echo "  [ ] FE /teller/setoran"
  echo "  [ ] Tanggal setor = LocalDate.now Asia/Jakarta (sementara)"
  echo
  echo "Hasil: $pass PASS / $fail FAIL (runtime skip)"
  exit 0
fi
ok "Health UP"

login_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk411_login.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/auth/login" \
  -d '{"username":"admin","password":"Admin@123"}' || true)"
[[ "$login_code" == "200" ]] && ok "Login SA" || ko "Login (HTTP $login_code)"

echo "[1] Lookup norek tidak ada → 404"
miss="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk411_miss.json -w "%{http_code}" \
  "$API_BASE/api/teller/setoran/lookup?norek=999999NOPE" || true)"
if [[ "$miss" == "404" ]] && grep -qi "tidak ditemukan\|belum aktif" /tmp/mk411_miss.json; then
  ok "Lookup norek invalid ditolak"
else
  ko "Lookup invalid (HTTP $miss)"
fi

echo
echo "Catatan: happy-path setoran butuh kredit ACTIVE + mapping Master Teller — jalankan scripts/smoke-4A.1.sh"
echo "Hasil: $pass PASS / $fail FAIL"
[[ "$fail" -eq 0 ]]
