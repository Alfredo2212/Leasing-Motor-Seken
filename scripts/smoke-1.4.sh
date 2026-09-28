#!/usr/bin/env bash
# Smoke Section 1.4 — jalankan semua Phase 1.4.x (+ penutup Module 1 ringan)
# Usage: chmod +x scripts/smoke-1.4.sh && ./scripts/smoke-1.4.sh

set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
API_BASE="${API_BASE:-http://localhost:8080}"

echo "== Smoke Section 1.4 — Setting & Master seed =="
echo

bash "$ROOT_DIR/scripts/smoke-1.4.1.sh"
echo
bash "$ROOT_DIR/scripts/smoke-1.4.2.sh"
echo
bash "$ROOT_DIR/scripts/smoke-1.4.3.sh"
echo
bash "$ROOT_DIR/scripts/smoke-1.4.4.sh"

echo
echo "== Bonus penutup Module 1: SA buka endpoint Setting/Master kunci =="
COOKIE_JAR="$(mktemp)"
trap 'rm -f "$COOKIE_JAR"' EXIT

curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/auth/login" \
  -d '{"username":"admin","password":"Admin@123"}' >/dev/null

endpoints=(
  /api/penomoran
  /api/master/pusat
  /api/master/produk
  /api/master/bank-kas
  /api/master/parameter/auto-debet
  /api/master/coa
  /api/master/teller
  /api/master/kredit-mapping
)

bonus_fail=0
for ep in "${endpoints[@]}"; do
  code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /dev/null -w "%{http_code}" "$API_BASE$ep" || true)"
  if [[ "$code" == "200" ]]; then
    echo "  PASS — SA GET $ep"
  else
    echo "  FAIL — SA GET $ep (HTTP $code)"
    bonus_fail=$((bonus_fail + 1))
  fi
done

if [[ "$bonus_fail" -gt 0 ]]; then
  echo "== Section 1.4 PASS phases, tetapi bonus Module 1 gagal ($bonus_fail) =="
  exit 1
fi

echo
echo "== Section 1.4 SEMUA PHASE PASS (+ bonus Module 1) =="
exit 0
