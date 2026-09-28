#!/usr/bin/env bash
# Smoke Phase 2.1.3 — Handoff Module 3 (lookup aktif + wilayah sample)
# Prasyarat: docker compose up -d + backend mvn spring-boot:run
# Usage: ./scripts/smoke-2.1.3.sh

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

echo "== Smoke 2.1.3 — Lookup + wilayah sample (handoff M3) =="
echo "API_BASE=$API_BASE"
echo

echo "[0] Health"
health="$(curl -sS -o /tmp/mk213_health.json -w "%{http_code}" "$API_BASE/actuator/health" || true)"
if [[ "$health" == "200" ]] && grep -q '"status":"UP"' /tmp/mk213_health.json; then
  ok "Health UP"
else
  ko "Health (HTTP $health)"
fi

echo "[1] Login SA"
login_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk213_login.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/auth/login" \
  -d '{"username":"admin","password":"Admin@123"}' || true)"
if [[ "$login_code" == "200" ]]; then
  ok "Login SA"
else
  ko "Login (HTTP $login_code)"
fi

echo "[2] Create 2 debitur (aktif + nanti nonaktif)"
NIK_A="5$(date +%s | tail -c 15)"
NIK_A="$(printf '%s' "$NIK_A" | cut -c1-16)"
while [[ ${#NIK_A} -lt 16 ]]; do NIK_A="${NIK_A}0"; done
NIK_B="6$(date +%s | tail -c 15)"
NIK_B="$(printf '%s' "$NIK_B" | cut -c1-16)"
while [[ ${#NIK_B} -lt 16 ]]; do NIK_B="${NIK_B}0"; done

create_a="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk213_a.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/debitur" \
  -d "{\"nik\":\"$NIK_A\",\"namaLengkap\":\"Lookup Aktif Smoke\",\"nomorHandphone\":\"08100000001\"}" || true)"
ID_A="$(grep -o '"id":[0-9]*' /tmp/mk213_a.json | head -1 | cut -d: -f2 || true)"
CIF_A="$(grep -o '"cif":"[0-9]*"' /tmp/mk213_a.json | head -1 | cut -d'"' -f4 || true)"

create_b="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk213_b.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/debitur" \
  -d "{\"nik\":\"$NIK_B\",\"namaLengkap\":\"Lookup Nonaktif Smoke\",\"nomorHandphone\":\"08100000002\"}" || true)"
ID_B="$(grep -o '"id":[0-9]*' /tmp/mk213_b.json | head -1 | cut -d: -f2 || true)"
CIF_B="$(grep -o '"cif":"[0-9]*"' /tmp/mk213_b.json | head -1 | cut -d'"' -f4 || true)"

if [[ "$create_a" == "201" && "$create_b" == "201" && -n "${ID_A:-}" && -n "${ID_B:-}" ]]; then
  ok "Create A=$ID_A CIF=$CIF_A B=$ID_B CIF=$CIF_B"
else
  ko "Create (A HTTP $create_a, B HTTP $create_b)"
fi

echo "[3] Nonaktifkan B"
off_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk213_off.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X PUT "$API_BASE/api/debitur/${ID_B:-0}/aktif" \
  -d '{"aktif":false}' || true)"
if [[ "$off_code" == "200" ]]; then
  ok "B nonaktif"
else
  ko "Nonaktif B (HTTP $off_code)"
fi

echo "[4] GET /api/debitur/lookup?aktifOnly=true — hanya aktif"
look_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk213_look.json -w "%{http_code}" \
  "$API_BASE/api/debitur/lookup?aktifOnly=true&q=Lookup" || true)"
if [[ "$look_code" == "200" ]] \
  && grep -q "\"cif\":\"$CIF_A\"" /tmp/mk213_look.json \
  && ! grep -q "\"cif\":\"$CIF_B\"" /tmp/mk213_look.json; then
  ok "Lookup aktifOnly=true: A ada, B tidak"
else
  ko "Lookup aktif (HTTP $look_code). Body: $(cat /tmp/mk213_look.json 2>/dev/null || true)"
fi

echo "[5] Lookup by CIF exact-ish"
cif_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk213_cif.json -w "%{http_code}" \
  "$API_BASE/api/debitur/lookup?q=${CIF_A}&aktifOnly=true" || true)"
if [[ "$cif_code" == "200" ]] && grep -q "\"cif\":\"$CIF_A\"" /tmp/mk213_cif.json; then
  ok "Lookup by CIF"
else
  ko "Lookup CIF (HTTP $cif_code)"
fi

echo "[6] Lookup aktifOnly=false — nonaktif ikut"
all_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk213_all.json -w "%{http_code}" \
  -G "$API_BASE/api/debitur/lookup" \
  --data-urlencode "aktifOnly=false" \
  --data-urlencode "q=Lookup Nonaktif" || true)"
if [[ "$all_code" == "200" ]] && grep -q "\"cif\":\"$CIF_B\"" /tmp/mk213_all.json; then
  ok "Lookup aktifOnly=false termasuk B"
else
  ko "Lookup all (HTTP $all_code)"
fi

echo "[7] Wilayah sample cascade"
wil1="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk213_wil1.json -w "%{http_code}" \
  "$API_BASE/api/wilayah?level=1" || true)"
if [[ "$wil1" == "200" ]] && grep -qi 'JAKARTA' /tmp/mk213_wil1.json; then
  ok "Wilayah level=1 ada DKI JAKARTA"
else
  ko "Wilayah L1 (HTTP $wil1). Body: $(cat /tmp/mk213_wil1.json 2>/dev/null || true)"
fi

PROV_ID="$(grep -o '"id":[0-9]*' /tmp/mk213_wil1.json | head -1 | cut -d: -f2 || true)"
wil2="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk213_wil2.json -w "%{http_code}" \
  "$API_BASE/api/wilayah?parentId=${PROV_ID:-0}" || true)"
if [[ "$wil2" == "200" ]] && grep -qi 'JAKARTA PUSAT' /tmp/mk213_wil2.json; then
  ok "Wilayah cascade parentId=$PROV_ID → kab/kota"
else
  ko "Wilayah L2 (HTTP $wil2)"
fi

echo "[8] Flyway V10 (opsional)"
if command -v docker >/dev/null 2>&1 \
  && docker compose -f "$ROOT_DIR/docker-compose.yml" ps --status running 2>/dev/null | grep -q db; then
  fly_out="$(
    docker compose -f "$ROOT_DIR/docker-compose.yml" exec -T db \
      psql -U motokredit -d motokredit -Atc \
      "SELECT version FROM flyway_schema_history WHERE version='10' AND success;" 2>/dev/null || true
  )"
  if [[ "$fly_out" == "10" ]]; then
    ok "Flyway V10 sukses"
  else
    ko "Flyway V10 (fly='$fly_out')"
  fi
else
  echo "  SKIP — docker/db tidak siap"
fi

echo
echo "Checklist Module 3:"
echo "  [ ] Form kredit: lookupDebitur({ q, aktifOnly: true }) → pilih id sebagai debtorId"
echo "  [ ] FK kolom: debtor_id → debitur(id) (ikut blueprint) — jangan buat tabel nasabah"
echo "  [ ] User hanya menu KREDIT (tanpa NASABAH) tetap bisa lookup + GET detail"
echo
echo "== Ringkasan Smoke 2.1.3: PASS=$pass FAIL=$fail =="
if [[ "$fail" -gt 0 ]]; then
  exit 1
fi
exit 0
