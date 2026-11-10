#!/usr/bin/env bash
# Smoke Phase 3.1.1 — CRUD kredit draft + debtor_id + DRAFT_INPUT
# Prasyarat: docker compose up -d + backend mvn spring-boot:run
# Usage: ./scripts/smoke-3.1.1.sh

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

echo "== Smoke 3.1.1 — Kredit draft CRUD =="
echo "API_BASE=$API_BASE"
echo

echo "[0] Health"
health="$(curl -sS -o /tmp/mk311_health.json -w "%{http_code}" "$API_BASE/actuator/health" || true)"
if [[ "$health" == "200" ]] && grep -q '"status":"UP"' /tmp/mk311_health.json; then
  ok "Health UP"
else
  ko "Health (HTTP $health)"
fi

echo "[1] Login SA"
login_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk311_login.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/auth/login" \
  -d '{"username":"admin","password":"Admin@123"}' || true)"
if [[ "$login_code" == "200" ]]; then
  ok "Login SA"
else
  ko "Login (HTTP $login_code)"
fi

echo "[2] Pastikan ada debitur aktif + buat produk uji bila katalog kosong"
NIK="7$(date +%s | tail -c 15)"
NIK="$(printf '%s' "$NIK" | cut -c1-16)"
while [[ ${#NIK} -lt 16 ]]; do NIK="${NIK}0"; done

create_deb="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk311_deb.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/debitur" \
  -d "{\"nik\":\"$NIK\",\"namaLengkap\":\"Kredit Draft Smoke\",\"nomorHandphone\":\"08131100001\"}" || true)"
DEBTOR_ID="$(grep -o '"id":[0-9]*' /tmp/mk311_deb.json | head -1 | cut -d: -f2 || true)"
if [[ "$create_deb" == "201" && -n "${DEBTOR_ID:-}" ]]; then
  ok "Debitur aktif id=$DEBTOR_ID"
else
  ko "Create debitur (HTTP $create_deb)"
fi

prod_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk311_prod.json -w "%{http_code}" \
  "$API_BASE/api/master/produk" || true)"
PRODUCT_ID=""
if [[ "$prod_code" == "200" ]] && grep -q 'PRD-SMOKE' /tmp/mk311_prod.json; then
  PRODUCT_ID="$(
    tr '{' '\n' < /tmp/mk311_prod.json | grep 'PRD-SMOKE' | grep -o '"id":[0-9]*' | head -1 | cut -d: -f2 || true
  )"
fi
if [[ -z "${PRODUCT_ID:-}" ]]; then
  create_prod="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
    -o /tmp/mk311_prod_create.json -w "%{http_code}" \
    -H "Content-Type: application/json" \
    -X POST "$API_BASE/api/master/produk" \
    -d '{"kode":"PRD-SMOKE","nama":"Kredit Motor Seken (Smoke)","aktif":true}' || true)"
  PRODUCT_ID="$(grep -o '"id":[0-9]*' /tmp/mk311_prod_create.json | head -1 | cut -d: -f2 || true)"
  if [[ "$create_prod" != "201" ]]; then
    ko "Buat produk uji (HTTP $create_prod). Body: $(cat /tmp/mk311_prod_create.json 2>/dev/null || true)"
  fi
fi
if [[ -n "${PRODUCT_ID:-}" ]]; then
  ok "Produk uji id=$PRODUCT_ID"
else
  ko "Produk uji tidak tersedia"
fi

echo "[3] POST draft tanpa debtor_id → 400"
bad_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk311_bad.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/kredit" \
  -d '{"plafon":10000000}' || true)"
if [[ "$bad_code" == "400" ]]; then
  ok "Tanpa debtor_id ditolak 400"
else
  ko "Tanpa debtor_id (HTTP $bad_code)"
fi

echo "[4] POST draft valid → DRAFT_INPUT + REF + debtor_id"
create_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk311_create.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/kredit" \
  -d "{\"debtorId\":${DEBTOR_ID:-0},\"productId\":${PRODUCT_ID:-null},\"plafon\":12000000,\"tenorBulan\":12,\"sukuBungaFlat\":18.0,\"keterangan\":\"smoke 3.1.1\"}" || true)"
LOAN_ID="$(grep -o '"id":[0-9]*' /tmp/mk311_create.json | head -1 | cut -d: -f2 || true)"
NO_REF="$(grep -o '"noReferensiInternal":"[^"]*"' /tmp/mk311_create.json | head -1 | cut -d'"' -f4 || true)"
STATUS="$(grep -o '"status":"[^"]*"' /tmp/mk311_create.json | head -1 | cut -d'"' -f4 || true)"
BOUND_DEBTOR="$(grep -o '"debtorId":[0-9]*' /tmp/mk311_create.json | head -1 | cut -d: -f2 || true)"

if [[ "$create_code" == "201" \
  && "$STATUS" == "DRAFT_INPUT" \
  && -n "${NO_REF:-}" \
  && "$BOUND_DEBTOR" == "$DEBTOR_ID" \
  && -n "${LOAN_ID:-}" ]]; then
  ok "Create draft id=$LOAN_ID ref=$NO_REF status=$STATUS debtor=$BOUND_DEBTOR"
else
  ko "Create (HTTP $create_code). Body: $(cat /tmp/mk311_create.json 2>/dev/null || true)"
fi

echo "[5] GET detail + list mengandung draft"
get_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk311_get.json -w "%{http_code}" \
  "$API_BASE/api/kredit/${LOAN_ID:-0}" || true)"
if [[ "$get_code" == "200" ]] && grep -q "\"debtorId\":$DEBTOR_ID" /tmp/mk311_get.json; then
  ok "GET detail terikat debtor_id"
else
  ko "GET detail (HTTP $get_code)"
fi

list_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk311_list.json -w "%{http_code}" \
  "$API_BASE/api/kredit" || true)"
if [[ "$list_code" == "200" ]] && grep -q "\"id\":$LOAN_ID" /tmp/mk311_list.json; then
  ok "List mengandung draft"
else
  ko "List (HTTP $list_code)"
fi

echo "[6] PUT update plafon"
upd_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk311_upd.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X PUT "$API_BASE/api/kredit/${LOAN_ID:-0}" \
  -d "{\"debtorId\":${DEBTOR_ID:-0},\"productId\":${PRODUCT_ID:-null},\"plafon\":15000000,\"tenorBulan\":18,\"sukuBungaFlat\":20.0,\"keterangan\":\"updated smoke\"}" || true)"
if [[ "$upd_code" == "200" ]] && grep -q '"plafon":15000000' /tmp/mk311_upd.json; then
  ok "Update plafon"
else
  ko "Update (HTTP $upd_code). Body: $(cat /tmp/mk311_upd.json 2>/dev/null || true)"
fi

echo "[7] Nonaktif debitur tidak boleh dipakai draft baru"
NIK2="8$(date +%s | tail -c 15)"
NIK2="$(printf '%s' "$NIK2" | cut -c1-16)"
while [[ ${#NIK2} -lt 16 ]]; do NIK2="${NIK2}0"; done
curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk311_deb2.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/debitur" \
  -d "{\"nik\":\"$NIK2\",\"namaLengkap\":\"Kredit Nonaktif Smoke\",\"nomorHandphone\":\"08131100002\"}" >/dev/null || true
DEBTOR2="$(grep -o '"id":[0-9]*' /tmp/mk311_deb2.json | head -1 | cut -d: -f2 || true)"
curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk311_off.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X PUT "$API_BASE/api/debitur/${DEBTOR2:-0}/aktif" \
  -d '{"aktif":false}' >/dev/null || true
off_create="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk311_off_create.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/kredit" \
  -d "{\"debtorId\":${DEBTOR2:-0},\"plafon\":1000}" || true)"
if [[ "$off_create" == "400" ]]; then
  ok "Debitur nonaktif ditolak"
else
  ko "Debitur nonaktif (HTTP $off_create)"
fi

echo "[8] DELETE draft"
del_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk311_del.json -w "%{http_code}" \
  -X DELETE "$API_BASE/api/kredit/${LOAN_ID:-0}" || true)"
get_gone="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk311_gone.json -w "%{http_code}" \
  "$API_BASE/api/kredit/${LOAN_ID:-0}" || true)"
if [[ "$del_code" == "200" && "$get_gone" == "404" ]]; then
  ok "Delete draft"
else
  ko "Delete (del=$del_code get=$get_gone)"
fi

echo "[9] Flyway V12 (opsional)"
if command -v docker >/dev/null 2>&1 \
  && docker compose -f "$ROOT_DIR/docker-compose.yml" ps --status running 2>/dev/null | grep -q db; then
  fly_out="$(
    docker compose -f "$ROOT_DIR/docker-compose.yml" exec -T db \
      psql -U motokredit -d motokredit -Atc \
      "SELECT version FROM flyway_schema_history WHERE version='12' AND success;" 2>/dev/null || true
  )"
  if [[ "$fly_out" == "12" ]]; then
    ok "Flyway V12 sukses"
  else
    ko "Flyway V12 (fly='$fly_out')"
  fi
else
  echo "  SKIP — docker/db tidak siap"
fi

echo
echo "== Ringkasan Smoke 3.1.1: PASS=$pass FAIL=$fail =="
if [[ "$fail" -gt 0 ]]; then
  exit 1
fi
exit 0
