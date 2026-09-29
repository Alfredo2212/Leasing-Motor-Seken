#!/usr/bin/env bash
# Smoke Phase 3.2.1 — Gate COA PPKA + kandidat DROPPING_KREDIT
# Prasyarat: docker compose up -d + backend mvn spring-boot:run
# Usage: ./scripts/smoke-3.2.1.sh
# Catatan: jika tidak ada Docker/DB, centang overview "smoke runtime skip (no Docker)"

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

echo "== Smoke 3.2.1 — Dropping gate PPKA + kandidat HAK =="
echo "API_BASE=$API_BASE"
echo

echo "[0] Health"
health="$(curl -sS -o /tmp/mk321_health.json -w "%{http_code}" "$API_BASE/actuator/health" || true)"
if [[ "$health" == "200" ]] && grep -q '"status":"UP"' /tmp/mk321_health.json; then
  ok "Health UP"
else
  ko "Health (HTTP $health) — jika no Docker/DB, skip runtime & centang overview"
fi

echo "[1] Login SA"
login_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk321_login.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/auth/login" \
  -d '{"username":"admin","password":"Admin@123"}' || true)"
if [[ "$login_code" == "200" ]]; then
  ok "Login SA"
else
  ko "Login (HTTP $login_code)"
fi

echo "[2] Pastikan mapping PPKA kosong (clear)"
clear_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk321_ppka_clear.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X PUT "$API_BASE/api/master/parameter/kolektibilitas/ppka" \
  -d '{"coaAsetPencadanganId":null,"coaBebanPencadanganId":null,"coaPendapatanPemulihanId":null}' || true)"
if [[ "$clear_code" == "200" ]]; then
  ok "Clear mapping PPKA"
else
  ko "Clear PPKA (HTTP $clear_code). Body: $(cat /tmp/mk321_ppka_clear.json 2>/dev/null || true)"
fi

echo "[3] Buat draft kredit untuk preflight"
NIK="7$(date +%s | tail -c 15)"
NIK="$(printf '%s' "$NIK" | cut -c1-16)"
while [[ ${#NIK} -lt 16 ]]; do NIK="${NIK}0"; done

create_deb="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk321_deb.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/debitur" \
  -d "{\"nik\":\"$NIK\",\"namaLengkap\":\"Dropping Gate Smoke\",\"nomorHandphone\":\"08132100001\"}" || true)"
DEBTOR_ID="$(grep -o '"id":[0-9]*' /tmp/mk321_deb.json | head -1 | cut -d: -f2 || true)"

create_loan="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk321_loan.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/kredit" \
  -d "{\"debtorId\":${DEBTOR_ID:-0},\"plafon\":10000000,\"tenorBulan\":12,\"sukuBungaFlat\":18.0}" || true)"
LOAN_ID="$(grep -o '"id":[0-9]*' /tmp/mk321_loan.json | head -1 | cut -d: -f2 || true)"
if [[ "$create_loan" == "201" && -n "${LOAN_ID:-}" ]]; then
  ok "Draft kredit id=$LOAN_ID"
else
  ko "Create draft (HTTP $create_loan). Body: $(cat /tmp/mk321_loan.json 2>/dev/null || true)"
fi

echo "[4] Preflight TANPA mapping PPKA → 400 COA Belum diatur"
pre_bad="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk321_pre_bad.json -w "%{http_code}" \
  "$API_BASE/api/kredit/${LOAN_ID:-0}/dropping/preflight" || true)"
if [[ "$pre_bad" == "400" ]] && grep -q 'COA Belum diatur' /tmp/mk321_pre_bad.json; then
  ok "Gate PPKA kosong → COA Belum diatur"
else
  ko "Preflight tanpa PPKA (HTTP $pre_bad). Body: $(cat /tmp/mk321_pre_bad.json 2>/dev/null || true)"
fi

echo "[5] Isi mapping PPKA dari leaf smoke"
leaves_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk321_leaves.json -w "%{http_code}" \
  "$API_BASE/api/master/coa/leaves" || true)"
ASET_ID="$(tr '{' '\n' < /tmp/mk321_leaves.json | grep '191101' | grep -o '"id":[0-9]*' | head -1 | cut -d: -f2 || true)"
BEBAN_ID="$(tr '{' '\n' < /tmp/mk321_leaves.json | grep '511101' | grep -o '"id":[0-9]*' | head -1 | cut -d: -f2 || true)"
PEND_ID="$(tr '{' '\n' < /tmp/mk321_leaves.json | grep '411101' | grep -o '"id":[0-9]*' | head -1 | cut -d: -f2 || true)"

if [[ "$leaves_code" == "200" && -n "${ASET_ID:-}" && -n "${BEBAN_ID:-}" && -n "${PEND_ID:-}" ]]; then
  ok "Leaf smoke aset=$ASET_ID beban=$BEBAN_ID pend=$PEND_ID"
else
  ko "Leaf smoke (HTTP $leaves_code). Body: $(cat /tmp/mk321_leaves.json 2>/dev/null || true)"
fi

put_ppka="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk321_ppka_put.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X PUT "$API_BASE/api/master/parameter/kolektibilitas/ppka" \
  -d "{\"coaAsetPencadanganId\":${ASET_ID:-0},\"coaBebanPencadanganId\":${BEBAN_ID:-0},\"coaPendapatanPemulihanId\":${PEND_ID:-0}}" || true)"
if [[ "$put_ppka" == "200" ]] && grep -q '"lengkap":true' /tmp/mk321_ppka_put.json; then
  ok "Mapping PPKA lengkap"
else
  ko "PUT PPKA (HTTP $put_ppka). Body: $(cat /tmp/mk321_ppka_put.json 2>/dev/null || true)"
fi

echo "[6] Preflight DENGAN mapping → 200 siap"
pre_ok="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk321_pre_ok.json -w "%{http_code}" \
  "$API_BASE/api/kredit/${LOAN_ID:-0}/dropping/preflight" || true)"
if [[ "$pre_ok" == "200" ]] && grep -q '"siap":true' /tmp/mk321_pre_ok.json; then
  ok "Preflight siap"
else
  ko "Preflight dengan PPKA (HTTP $pre_ok). Body: $(cat /tmp/mk321_pre_ok.json 2>/dev/null || true)"
fi

echo "[7] GET kandidat DROPPING_KREDIT → mengandung SA"
kand_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk321_kand.json -w "%{http_code}" \
  "$API_BASE/api/otorisasi/kandidat?jenis=DROPPING_KREDIT" || true)"
if [[ "$kand_code" == "200" ]] && grep -q '"username":"admin"' /tmp/mk321_kand.json; then
  ok "Kandidat berisi admin (HAK DROPPING_KREDIT)"
else
  ko "Kandidat (HTTP $kand_code). Body: $(cat /tmp/mk321_kand.json 2>/dev/null || true)"
fi

echo "[8] Flyway V14 (opsional)"
if command -v docker >/dev/null 2>&1 \
  && docker compose -f "$ROOT_DIR/docker-compose.yml" ps --status running 2>/dev/null | grep -q db; then
  fly_out="$(
    docker compose -f "$ROOT_DIR/docker-compose.yml" exec -T db \
      psql -U motokredit -d motokredit -Atc \
      "SELECT version FROM flyway_schema_history WHERE version='14' AND success;" 2>/dev/null || true
  )"
  if [[ "$fly_out" == "14" ]]; then
    ok "Flyway V14 sukses"
  else
    ko "Flyway V14 (fly='$fly_out')"
  fi
else
  echo "  SKIP — docker/db tidak siap"
fi

echo
echo "== Ringkasan Smoke 3.2.1: PASS=$pass FAIL=$fail =="
if [[ "$fail" -gt 0 ]]; then
  exit 1
fi
exit 0
