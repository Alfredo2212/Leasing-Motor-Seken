#!/usr/bin/env bash
# Smoke Phase 3.1.2 — Stub biaya (nama + nominal) di draft kredit
# Prasyarat: docker compose up -d + backend mvn spring-boot:run (+ 3.1.1 OK)
# Usage: ./scripts/smoke-3.1.2.sh

set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
API_BASE="${API_BASE:-http://localhost:8080}"
COOKIE_JAR="$(mktemp)"
trap 'rm -f "$COOKIE_JAR"' EXIT

pass=0
fail=0

ok() {
  echo "  PASS — $1"
  pass=$((pass + 1))
}

ko() {
  echo "  FAIL — $1"
  fail=$((fail + 1))
}

echo "== Smoke 3.1.2 — Stub biaya kredit =="
echo "API_BASE=$API_BASE"
echo

echo "[0] Health + login"
health="$(curl -sS -o /tmp/mk312_health.json -w "%{http_code}" "$API_BASE/actuator/health" || true)"
[[ "$health" == "200" ]] && ok "Health UP" || ko "Health (HTTP $health)"

login_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk312_login.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/auth/login" \
  -d '{"username":"admin","password":"Admin@123"}' || true)"
[[ "$login_code" == "200" ]] && ok "Login SA" || ko "Login (HTTP $login_code)"

echo "[1] Siapkan debitur + produk"
NIK="9$(date +%s | tail -c 15)"
NIK="$(printf '%s' "$NIK" | cut -c1-16)"
while [[ ${#NIK} -lt 16 ]]; do NIK="${NIK}0"; done

curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk312_deb.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/debitur" \
  -d "{\"nik\":\"$NIK\",\"namaLengkap\":\"Biaya Stub Smoke\",\"nomorHandphone\":\"08131200001\"}" >/dev/null || true
DEBTOR_ID="$(grep -o '"id":[0-9]*' /tmp/mk312_deb.json | head -1 | cut -d: -f2 || true)"
[[ -n "${DEBTOR_ID:-}" ]] && ok "Debitur id=$DEBTOR_ID" || ko "Debitur"

curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk312_prod.json -w "%{http_code}" \
  "$API_BASE/api/master/produk" >/dev/null || true
PRODUCT_ID="$(
  tr '{' '\n' < /tmp/mk312_prod.json | grep 'PRD-SMOKE' | grep -o '"id":[0-9]*' | head -1 | cut -d: -f2 || true
)"
[[ -n "${PRODUCT_ID:-}" ]] && ok "Produk id=$PRODUCT_ID" || ko "Produk PRD-SMOKE"

echo "[2] Create draft + 2 baris biaya stub"
create_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk312_create.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/kredit" \
  -d "{\"debtorId\":${DEBTOR_ID:-0},\"productId\":${PRODUCT_ID:-null},\"plafon\":10000000,\"tenorBulan\":12,\"sukuBungaFlat\":18,\"biaya\":[{\"nama\":\"Provisi\",\"nominal\":250000},{\"nama\":\"Administrasi\",\"nominal\":100000}]}" || true)"
LOAN_ID="$(grep -o '"id":[0-9]*' /tmp/mk312_create.json | head -1 | cut -d: -f2 || true)"

if [[ "$create_code" == "201" ]] \
  && grep -q '"nama":"Provisi"' /tmp/mk312_create.json \
  && grep -q '"nominal":250000' /tmp/mk312_create.json \
  && grep -q '"nama":"Administrasi"' /tmp/mk312_create.json; then
  ok "Create + biaya stub id=$LOAN_ID"
else
  ko "Create biaya (HTTP $create_code). Body: $(cat /tmp/mk312_create.json 2>/dev/null || true)"
fi

echo "[3] GET detail — biaya ikut"
get_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk312_get.json -w "%{http_code}" \
  "$API_BASE/api/kredit/${LOAN_ID:-0}" || true)"
if [[ "$get_code" == "200" ]] \
  && grep -q '"nama":"Provisi"' /tmp/mk312_get.json \
  && grep -q '"nama":"Administrasi"' /tmp/mk312_get.json; then
  ok "GET detail berisi biaya"
else
  ko "GET detail (HTTP $get_code)"
fi

echo "[4] PUT replace biaya (1 baris)"
upd_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk312_upd.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X PUT "$API_BASE/api/kredit/${LOAN_ID:-0}" \
  -d "{\"debtorId\":${DEBTOR_ID:-0},\"productId\":${PRODUCT_ID:-null},\"plafon\":10000000,\"tenorBulan\":12,\"sukuBungaFlat\":18,\"biaya\":[{\"nama\":\"Asuransi\",\"nominal\":50000}]}" || true)"
if [[ "$upd_code" == "200" ]] \
  && grep -q '"nama":"Asuransi"' /tmp/mk312_upd.json \
  && ! grep -q '"nama":"Provisi"' /tmp/mk312_upd.json; then
  ok "Replace biaya → Asuransi saja"
else
  ko "Update biaya (HTTP $upd_code). Body: $(cat /tmp/mk312_upd.json 2>/dev/null || true)"
fi

echo "[5] Nama biaya kosong → 400"
bad_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk312_bad.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X PUT "$API_BASE/api/kredit/${LOAN_ID:-0}" \
  -d "{\"debtorId\":${DEBTOR_ID:-0},\"biaya\":[{\"nama\":\"\",\"nominal\":1}]}" || true)"
[[ "$bad_code" == "400" ]] && ok "Nama kosong ditolak" || ko "Nama kosong (HTTP $bad_code)"

echo "[6] Flyway V13 (opsional)"
if command -v docker >/dev/null 2>&1 \
  && docker compose -f "$ROOT_DIR/docker-compose.yml" ps --status running 2>/dev/null | grep -q db; then
  fly_out="$(
    docker compose -f "$ROOT_DIR/docker-compose.yml" exec -T db \
      psql -U motokredit -d motokredit -Atc \
      "SELECT version FROM flyway_schema_history WHERE version='13' AND success;" 2>/dev/null || true
  )"
  [[ "$fly_out" == "13" ]] && ok "Flyway V13 sukses" || ko "Flyway V13 (fly='$fly_out')"
else
  echo "  SKIP — docker/db tidak siap"
fi

echo
echo "== Ringkasan Smoke 3.1.2: PASS=$pass FAIL=$fail =="
if [[ "$fail" -gt 0 ]]; then
  exit 1
fi
exit 0
