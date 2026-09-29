#!/usr/bin/env bash
# Smoke Phase 3.2.2 — Minta Otorisasi → MENUNGGU_OTORISASI_DROPPING; cabut; setuju langsung
# Prasyarat: docker compose up -d + backend mvn spring-boot:run
# Usage: ./scripts/smoke-3.2.2.sh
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

echo "== Smoke 3.2.2 — Window otor Minta / langsung / cabut =="
echo "API_BASE=$API_BASE"
echo

echo "[0] Health + login SA"
health="$(curl -sS -o /tmp/mk322_health.json -w "%{http_code}" "$API_BASE/actuator/health" || true)"
if [[ "$health" == "200" ]] && grep -q '"status":"UP"' /tmp/mk322_health.json; then
  ok "Health UP"
else
  ko "Health (HTTP $health) — jika no Docker/DB, skip runtime & centang overview"
fi

login_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk322_login.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/auth/login" \
  -d '{"username":"admin","password":"Admin@123"}' || true)"
if [[ "$login_code" == "200" ]]; then
  ok "Login SA"
else
  ko "Login (HTTP $login_code)"
fi

ADMIN_ID="$(grep -o '"id":[0-9]*' /tmp/mk322_login.json | head -1 | cut -d: -f2 || true)"
if [[ -z "${ADMIN_ID:-}" ]]; then
  # fallback dari /api/auth/me jika ada — pakai kandidat list
  ADMIN_ID=""
fi

echo "[1] Pastikan mapping PPKA lengkap + draft kredit"
leaves_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk322_leaves.json -w "%{http_code}" \
  "$API_BASE/api/master/coa/leaves" || true)"
ASET_ID="$(tr '{' '\n' < /tmp/mk322_leaves.json | grep '191101' | grep -o '"id":[0-9]*' | head -1 | cut -d: -f2 || true)"
BEBAN_ID="$(tr '{' '\n' < /tmp/mk322_leaves.json | grep '511101' | grep -o '"id":[0-9]*' | head -1 | cut -d: -f2 || true)"
PEND_ID="$(tr '{' '\n' < /tmp/mk322_leaves.json | grep '411101' | grep -o '"id":[0-9]*' | head -1 | cut -d: -f2 || true)"

curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk322_ppka.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X PUT "$API_BASE/api/master/parameter/kolektibilitas/ppka" \
  -d "{\"coaAsetPencadanganId\":${ASET_ID:-0},\"coaBebanPencadanganId\":${BEBAN_ID:-0},\"coaPendapatanPemulihanId\":${PEND_ID:-0}}" >/dev/null || true

if grep -q '"lengkap":true' /tmp/mk322_ppka.json 2>/dev/null; then
  ok "Mapping PPKA lengkap"
else
  ko "Mapping PPKA (leaves HTTP $leaves_code)"
fi

kand_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk322_kand.json -w "%{http_code}" \
  "$API_BASE/api/otorisasi/kandidat?jenis=DROPPING_KREDIT" || true)"
ASSIGNEE_ID="$(grep -o '"userId":[0-9]*' /tmp/mk322_kand.json | head -1 | cut -d: -f2 || true)"
if [[ "$kand_code" == "200" && -n "${ASSIGNEE_ID:-}" ]]; then
  ok "Kandidat assignee id=$ASSIGNEE_ID"
else
  ko "Kandidat (HTTP $kand_code)"
fi

NIK="7$(date +%s)${RANDOM}"
NIK="$(printf '%s' "$NIK" | cut -c1-16)"
while [[ ${#NIK} -lt 16 ]]; do NIK="${NIK}0"; done
curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk322_deb.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/debitur" \
  -d "{\"nik\":\"$NIK\",\"namaLengkap\":\"Otor Window Smoke\",\"nomorHandphone\":\"08132200001\"}" >/dev/null || true
DEBTOR_ID="$(grep -o '"id":[0-9]*' /tmp/mk322_deb.json | head -1 | cut -d: -f2 || true)"

create_loan="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk322_loan.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/kredit" \
  -d "{\"debtorId\":${DEBTOR_ID:-0},\"plafon\":9000000,\"tenorBulan\":12,\"sukuBungaFlat\":18.0,\"tanggalMulai\":\"2026-02-01\"}" || true)"
LOAN_ID="$(grep -o '"id":[0-9]*' /tmp/mk322_loan.json | head -1 | cut -d: -f2 || true)"
if [[ "$create_loan" == "201" && -n "${LOAN_ID:-}" ]]; then
  ok "Draft kredit id=$LOAN_ID"
else
  ko "Create draft (HTTP $create_loan). Body: $(cat /tmp/mk322_loan.json 2>/dev/null || true)"
fi

echo "[2] Minta Otorisasi → MENUNGGU_OTORISASI_DROPPING"
minta="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk322_minta.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/kredit/${LOAN_ID:-0}/dropping/minta-otorisasi" \
  -d "{\"assigneeUserId\":${ASSIGNEE_ID:-0}}" || true)"
LOAN_STATUS="$(grep -o '"loanStatus":"[^"]*"' /tmp/mk322_minta.json | head -1 | cut -d'"' -f4 || true)"
REQ_STATUS="$(grep -o '"status":"[^"]*"' /tmp/mk322_minta.json | head -1 | cut -d'"' -f4 || true)"
if [[ "$minta" == "201" \
  && "$LOAN_STATUS" == "MENUNGGU_OTORISASI_DROPPING" \
  && "$REQ_STATUS" == "MENUNGGU" ]]; then
  ok "Minta Otorisasi → loan=$LOAN_STATUS request=$REQ_STATUS"
else
  ko "Minta Otorisasi (HTTP $minta). Body: $(cat /tmp/mk322_minta.json 2>/dev/null || true)"
fi

echo "[3] Cabut → DRAFT_INPUT"
cabut="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk322_cabut.json -w "%{http_code}" \
  -X POST "$API_BASE/api/kredit/${LOAN_ID:-0}/dropping/cabut" || true)"
CABUT_STATUS="$(grep -o '"loanStatus":"[^"]*"' /tmp/mk322_cabut.json | head -1 | cut -d'"' -f4 || true)"
if [[ "$cabut" == "200" && "$CABUT_STATUS" == "DRAFT_INPUT" ]]; then
  ok "Cabut → DRAFT_INPUT"
else
  ko "Cabut (HTTP $cabut). Body: $(cat /tmp/mk322_cabut.json 2>/dev/null || true)"
fi

echo "[4] Minta ulang + Setuju langsung (password SA)"
curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk322_minta2.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/kredit/${LOAN_ID:-0}/dropping/minta-otorisasi" \
  -d "{\"assigneeUserId\":${ASSIGNEE_ID:-0}}" >/dev/null || true

setuju="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk322_setuju.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/kredit/${LOAN_ID:-0}/dropping/setuju-langsung" \
  -d "{\"assigneeUserId\":${ASSIGNEE_ID:-0},\"password\":\"Admin@123\"}" || true)"
SETUJU_REQ="$(grep -o '"status":"[^"]*"' /tmp/mk322_setuju.json | head -1 | cut -d'"' -f4 || true)"
SETUJU_LOAN="$(grep -o '"loanStatus":"[^"]*"' /tmp/mk322_setuju.json | head -1 | cut -d'"' -f4 || true)"
if [[ "$setuju" == "200" \
  && "$SETUJU_REQ" == "DISETUJUI" \
  && "$SETUJU_LOAN" == "ACTIVE" ]]; then
  ok "Setuju langsung → request DISETUJUI, loan ACTIVE"
else
  ko "Setuju langsung (HTTP $setuju). Body: $(cat /tmp/mk322_setuju.json 2>/dev/null || true)"
fi

echo "[5] Password salah → ditolak"
# buat draft baru untuk uji password
NIK2="8$(date +%s)${RANDOM}"
NIK2="$(printf '%s' "$NIK2" | cut -c1-16)"
while [[ ${#NIK2} -lt 16 ]]; do NIK2="${NIK2}0"; done
curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk322_deb2.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/debitur" \
  -d "{\"nik\":\"$NIK2\",\"namaLengkap\":\"Otor Bad Pass\",\"nomorHandphone\":\"08132200002\"}" >/dev/null || true
DEBTOR2="$(grep -o '"id":[0-9]*' /tmp/mk322_deb2.json | head -1 | cut -d: -f2 || true)"
curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk322_loan2.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/kredit" \
  -d "{\"debtorId\":${DEBTOR2:-0},\"plafon\":1000,\"tenorBulan\":12,\"sukuBungaFlat\":12.0,\"tanggalMulai\":\"2026-02-01\"}" >/dev/null || true
LOAN2="$(grep -o '"id":[0-9]*' /tmp/mk322_loan2.json | head -1 | cut -d: -f2 || true)"

bad_pass="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk322_badpass.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/kredit/${LOAN2:-0}/dropping/setuju-langsung" \
  -d "{\"assigneeUserId\":${ASSIGNEE_ID:-0},\"password\":\"salah-total\"}" || true)"
if [[ "$bad_pass" == "401" ]]; then
  ok "Password salah → 401"
else
  ko "Password salah (HTTP $bad_pass)"
fi

echo "[6] Flyway V15 (opsional)"
if command -v docker >/dev/null 2>&1 \
  && docker compose -f "$ROOT_DIR/docker-compose.yml" ps --status running 2>/dev/null | grep -q db; then
  fly_out="$(
    docker compose -f "$ROOT_DIR/docker-compose.yml" exec -T db \
      psql -U motokredit -d motokredit -Atc \
      "SELECT version FROM flyway_schema_history WHERE version='15' AND success;" 2>/dev/null || true
  )"
  if [[ "$fly_out" == "15" ]]; then
    ok "Flyway V15 sukses"
  else
    ko "Flyway V15 (fly='$fly_out')"
  fi
else
  echo "  SKIP — docker/db tidak siap"
fi

echo
echo "== Ringkasan Smoke 3.2.2: PASS=$pass FAIL=$fail =="
if [[ "$fail" -gt 0 ]]; then
  exit 1
fi
exit 0
