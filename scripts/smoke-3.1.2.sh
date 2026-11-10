#!/usr/bin/env bash
# Smoke Phase 3.1.2 — Biaya di draft kredit (pilih jenis Master Kredit + nominal)
# Prasyarat: docker compose up -d + backend mvn spring-boot:run (+ 3.1.1 OK)
# Catatan: stub {nama,nominal} diganti jenisBiayaId (Module 6.2.2).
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

echo "== Smoke 3.1.2 — Biaya kredit (jenis Master Kredit) =="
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

echo "[1] Siapkan debitur + produk uji + jenis biaya"
NIK="9$(date +%s)${RANDOM}"
NIK="$(printf '%s' "$NIK" | cut -c1-16)"
while [[ ${#NIK} -lt 16 ]]; do NIK="${NIK}0"; done

curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk312_deb.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/debitur" \
  -d "{\"nik\":\"$NIK\",\"namaLengkap\":\"Biaya Jenis Smoke\",\"nomorHandphone\":\"08131200001\"}" >/dev/null || true
DEBTOR_ID="$(grep -o '"id":[0-9]*' /tmp/mk312_deb.json | head -1 | cut -d: -f2 || true)"
[[ -n "${DEBTOR_ID:-}" ]] && ok "Debitur id=$DEBTOR_ID" || ko "Debitur"

curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk312_prod.json -w "%{http_code}" \
  "$API_BASE/api/master/produk" >/dev/null || true
PRODUCT_ID="$(
  tr '{' '\n' < /tmp/mk312_prod.json | grep 'PRD-SMOKE' | grep -o '"id":[0-9]*' | head -1 | cut -d: -f2 || true
)"
if [[ -z "${PRODUCT_ID:-}" ]]; then
  curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
    -o /tmp/mk312_prod_create.json -w "%{http_code}" \
    -H "Content-Type: application/json" \
    -X POST "$API_BASE/api/master/produk" \
    -d '{"kode":"PRD-SMOKE","nama":"Kredit Motor Seken (Smoke)","aktif":true}' >/dev/null || true
  PRODUCT_ID="$(grep -o '"id":[0-9]*' /tmp/mk312_prod_create.json | head -1 | cut -d: -f2 || true)"
fi
[[ -n "${PRODUCT_ID:-}" ]] && ok "Produk uji id=$PRODUCT_ID" || ko "Produk uji"

curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk312_leaves.json \
  "$API_BASE/api/master/coa/leaves" >/dev/null || true
id_beban="$(python3 -c "import json; d=json.load(open('/tmp/mk312_leaves.json')); print(next((x['id'] for x in d if x.get('kode')=='511101'), 0))" 2>/dev/null || echo 0)"
id_pendapatan="$(python3 -c "import json; d=json.load(open('/tmp/mk312_leaves.json')); print(next((x['id'] for x in d if x.get('kode')=='411101'), 0))" 2>/dev/null || echo 0)"

TS="$(date +%s)"
create_jenis() {
  local nama="$1"
  local out="$2"
  curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o "$out" -w "%{http_code}" \
    -H "Content-Type: application/json" -X POST "$API_BASE/api/master/kredit/jenis-biaya" \
    -d "{\"nama\":\"${nama}\",\"pair1CoaDebitId\":${id_beban},\"pair1CoaCreditId\":${id_pendapatan},\"pair2CoaDebitId\":null,\"pair2CoaCreditId\":null}" \
    >/dev/null || true
  python3 -c "import json; d=json.load(open('$out')); print(d.get('jenis',{}).get('id',''))" 2>/dev/null || true
}

JENIS_PROVISI="$(create_jenis "SMOKE312-PROVISI-$TS" /tmp/mk312_jp.json)"
JENIS_ADMIN="$(create_jenis "SMOKE312-ADMIN-$TS" /tmp/mk312_ja.json)"
JENIS_ASURANSI="$(create_jenis "SMOKE312-ASURANSI-$TS" /tmp/mk312_jas.json)"
if [[ -n "${JENIS_PROVISI:-}" && -n "${JENIS_ADMIN:-}" && -n "${JENIS_ASURANSI:-}" \
  && "$JENIS_PROVISI" != "0" && "$JENIS_ADMIN" != "0" && "$JENIS_ASURANSI" != "0" ]]; then
  ok "Jenis biaya provisi=$JENIS_PROVISI admin=$JENIS_ADMIN asuransi=$JENIS_ASURANSI"
else
  ko "Create jenis biaya (beban=$id_beban pendapatan=$id_pendapatan)"
fi

echo "[2] Create draft + 2 baris biaya (jenis Master Kredit)"
create_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk312_create.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/kredit" \
  -d "{\"debtorId\":${DEBTOR_ID:-0},\"productId\":${PRODUCT_ID:-null},\"plafon\":10000000,\"tenorBulan\":12,\"sukuBungaFlat\":18,\"biaya\":[{\"jenisBiayaId\":${JENIS_PROVISI:-0},\"nominal\":250000},{\"jenisBiayaId\":${JENIS_ADMIN:-0},\"nominal\":100000}]}" || true)"
LOAN_ID="$(grep -o '"id":[0-9]*' /tmp/mk312_create.json | head -1 | cut -d: -f2 || true)"

if [[ "$create_code" == "201" ]] \
  && grep -q "\"jenisBiayaId\":${JENIS_PROVISI}" /tmp/mk312_create.json \
  && grep -q '"nominal":250000' /tmp/mk312_create.json \
  && grep -q "\"jenisBiayaId\":${JENIS_ADMIN}" /tmp/mk312_create.json; then
  ok "Create + biaya jenis id=$LOAN_ID"
else
  ko "Create biaya (HTTP $create_code). Body: $(cat /tmp/mk312_create.json 2>/dev/null || true)"
fi

echo "[3] GET detail — biaya ikut"
get_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk312_get.json -w "%{http_code}" \
  "$API_BASE/api/kredit/${LOAN_ID:-0}" || true)"
if [[ "$get_code" == "200" ]] \
  && grep -q "\"jenisBiayaId\":${JENIS_PROVISI}" /tmp/mk312_get.json \
  && grep -q "\"jenisBiayaId\":${JENIS_ADMIN}" /tmp/mk312_get.json; then
  ok "GET detail berisi biaya"
else
  ko "GET detail (HTTP $get_code)"
fi

echo "[4] PUT replace biaya (1 baris)"
upd_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk312_upd.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X PUT "$API_BASE/api/kredit/${LOAN_ID:-0}" \
  -d "{\"debtorId\":${DEBTOR_ID:-0},\"productId\":${PRODUCT_ID:-null},\"plafon\":10000000,\"tenorBulan\":12,\"sukuBungaFlat\":18,\"biaya\":[{\"jenisBiayaId\":${JENIS_ASURANSI:-0},\"nominal\":50000}]}" || true)"
if [[ "$upd_code" == "200" ]] \
  && grep -q "\"jenisBiayaId\":${JENIS_ASURANSI}" /tmp/mk312_upd.json \
  && ! grep -q "\"jenisBiayaId\":${JENIS_PROVISI}" /tmp/mk312_upd.json; then
  ok "Replace biaya → asuransi saja"
else
  ko "Update biaya (HTTP $upd_code). Body: $(cat /tmp/mk312_upd.json 2>/dev/null || true)"
fi

echo "[5] Tanpa jenisBiayaId → 400"
bad_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk312_bad.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X PUT "$API_BASE/api/kredit/${LOAN_ID:-0}" \
  -d "{\"debtorId\":${DEBTOR_ID:-0},\"biaya\":[{\"nama\":\"Tanpa Jenis\",\"nominal\":1}]}" || true)"
if [[ "$bad_code" == "400" ]] && grep -qi 'Jenis biaya Master Kredit wajib dipilih' /tmp/mk312_bad.json; then
  ok "Tanpa jenisBiayaId ditolak"
else
  ko "Tanpa jenis (HTTP $bad_code). Body: $(cat /tmp/mk312_bad.json 2>/dev/null || true)"
fi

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
