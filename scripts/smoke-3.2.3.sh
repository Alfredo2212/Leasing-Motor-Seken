#!/usr/bin/env bash
# Smoke Phase 3.2.3 — Tolak → DITOLAK; Revisi → DRAFT + keterangan; Inbox stub
# Prasyarat: docker compose up -d + backend mvn spring-boot:run
# Usage: ./scripts/smoke-3.2.3.sh

set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
API_BASE="${API_BASE:-http://localhost:8080}"
COOKIE_JAR="$(mktemp)"
trap 'rm -f "$COOKIE_JAR"' EXIT

pass=0
fail=0

ok() { echo "  PASS — $1"; pass=$((pass + 1)); }
ko() { echo "  FAIL — $1"; fail=$((fail + 1)); }

echo "== Smoke 3.2.3 — Putusan assignee Tolak / Revisi =="
echo "API_BASE=$API_BASE"
echo

echo "[0] Health + login"
health="$(curl -sS -o /tmp/mk323_health.json -w "%{http_code}" "$API_BASE/actuator/health" || true)"
[[ "$health" == "200" ]] && grep -q '"status":"UP"' /tmp/mk323_health.json && ok "Health UP" || ko "Health (HTTP $health)"

login_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk323_login.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/auth/login" \
  -d '{"username":"admin","password":"Admin@123"}' || true)"
[[ "$login_code" == "200" ]] && ok "Login SA" || ko "Login (HTTP $login_code)"

echo "[1] Setup PPKA + kandidat"
leaves="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk323_leaves.json -w "%{http_code}" "$API_BASE/api/master/coa/leaves" || true)"
ASET_ID="$(tr '{' '\n' < /tmp/mk323_leaves.json | grep '191101' | grep -o '"id":[0-9]*' | head -1 | cut -d: -f2 || true)"
BEBAN_ID="$(tr '{' '\n' < /tmp/mk323_leaves.json | grep '511101' | grep -o '"id":[0-9]*' | head -1 | cut -d: -f2 || true)"
PEND_ID="$(tr '{' '\n' < /tmp/mk323_leaves.json | grep '411101' | grep -o '"id":[0-9]*' | head -1 | cut -d: -f2 || true)"
curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk323_ppka.json -w "%{http_code}" \
  -H "Content-Type: application/json" -X PUT "$API_BASE/api/master/parameter/kolektibilitas/ppka" \
  -d "{\"coaAsetPencadanganId\":${ASET_ID:-0},\"coaBebanPencadanganId\":${BEBAN_ID:-0},\"coaPendapatanPemulihanId\":${PEND_ID:-0}}" >/dev/null || true
grep -q '"lengkap":true' /tmp/mk323_ppka.json && ok "PPKA lengkap" || ko "PPKA (leaves HTTP $leaves)"

curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk323_kand.json -w "%{http_code}" \
  "$API_BASE/api/otorisasi/kandidat?jenis=DROPPING_KREDIT" >/dev/null || true
ASSIGNEE_ID="$(grep -o '"userId":[0-9]*' /tmp/mk323_kand.json | head -1 | cut -d: -f2 || true)"
[[ -n "${ASSIGNEE_ID:-}" ]] && ok "Assignee=$ASSIGNEE_ID" || ko "Assignee kosong"

make_loan() {
  local suffix="$1"
  local nik="7$(date +%s | tail -c 12)${suffix}"
  nik="$(printf '%s' "$nik" | cut -c1-16)"
  while [[ ${#nik} -lt 16 ]]; do nik="${nik}0"; done
  curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o "/tmp/mk323_deb_${suffix}.json" -w "%{http_code}" \
    -H "Content-Type: application/json" -X POST "$API_BASE/api/debitur" \
    -d "{\"nik\":\"$nik\",\"namaLengkap\":\"Putusan Smoke $suffix\",\"nomorHandphone\":\"081323000${suffix}\"}" >/dev/null || true
  local deb="$(grep -o '"id":[0-9]*' "/tmp/mk323_deb_${suffix}.json" | head -1 | cut -d: -f2 || true)"
  curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o "/tmp/mk323_loan_${suffix}.json" -w "%{http_code}" \
    -H "Content-Type: application/json" -X POST "$API_BASE/api/kredit" \
    -d "{\"debtorId\":${deb:-0},\"plafon\":5000000,\"tenorBulan\":12}" >/dev/null || true
  grep -o '"id":[0-9]*' "/tmp/mk323_loan_${suffix}.json" | head -1 | cut -d: -f2
}

echo "[2] Tolak → DITOLAK"
LOAN_T="$(make_loan 1)"
curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk323_minta_t.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/kredit/${LOAN_T:-0}/dropping/minta-otorisasi" \
  -d "{\"assigneeUserId\":${ASSIGNEE_ID:-0}}" >/dev/null || true
REQ_T="$(grep -o '"id":[0-9]*' /tmp/mk323_minta_t.json | head -1 | cut -d: -f2 || true)"

tolak="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk323_tolak.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/otorisasi/${REQ_T:-0}/putusan" \
  -d '{"aksi":"TOLAK","password":"Admin@123","keterangan":"Dokumen tidak lengkap"}' || true)"
TOLAK_LOAN="$(grep -o '"loanStatus":"[^"]*"' /tmp/mk323_tolak.json | head -1 | cut -d'"' -f4 || true)"
TOLAK_REQ="$(grep -o '"status":"[^"]*"' /tmp/mk323_tolak.json | head -1 | cut -d'"' -f4 || true)"
if [[ "$tolak" == "200" && "$TOLAK_LOAN" == "DITOLAK" && "$TOLAK_REQ" == "DITOLAK" ]]; then
  ok "Tolak → kredit DITOLAK"
else
  ko "Tolak (HTTP $tolak). Body: $(cat /tmp/mk323_tolak.json 2>/dev/null || true)"
fi

get_t="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk323_get_t.json -w "%{http_code}" \
  "$API_BASE/api/kredit/${LOAN_T:-0}" || true)"
if [[ "$get_t" == "200" ]] && grep -q 'Tolak' /tmp/mk323_get_t.json && grep -q 'lastOtorKeterangan' /tmp/mk323_get_t.json; then
  ok "lastOtorKeterangan setelah Tolak"
else
  ko "GET kredit tolak (HTTP $get_t). Body: $(cat /tmp/mk323_get_t.json 2>/dev/null || true)"
fi

echo "[3] Revisi → DRAFT_INPUT + keterangan"
LOAN_R="$(make_loan 2)"
curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk323_minta_r.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/kredit/${LOAN_R:-0}/dropping/minta-otorisasi" \
  -d "{\"assigneeUserId\":${ASSIGNEE_ID:-0}}" >/dev/null || true
REQ_R="$(grep -o '"id":[0-9]*' /tmp/mk323_minta_r.json | head -1 | cut -d: -f2 || true)"

revisi="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk323_revisi.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/otorisasi/${REQ_R:-0}/putusan" \
  -d '{"aksi":"REVISI","password":"Admin@123","keterangan":"Perbaiki plafon"}' || true)"
REV_LOAN="$(grep -o '"loanStatus":"[^"]*"' /tmp/mk323_revisi.json | head -1 | cut -d'"' -f4 || true)"
REV_REQ="$(grep -o '"status":"[^"]*"' /tmp/mk323_revisi.json | head -1 | cut -d'"' -f4 || true)"
if [[ "$revisi" == "200" && "$REV_LOAN" == "DRAFT_INPUT" && "$REV_REQ" == "REVISI" ]]; then
  ok "Revisi → DRAFT_INPUT"
else
  ko "Revisi (HTTP $revisi). Body: $(cat /tmp/mk323_revisi.json 2>/dev/null || true)"
fi

get_r="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk323_get_r.json -w "%{http_code}" \
  "$API_BASE/api/kredit/${LOAN_R:-0}" || true)"
if [[ "$get_r" == "200" ]] && grep -q 'Revisi' /tmp/mk323_get_r.json; then
  ok "Keterangan Otorisasi mengandung Revisi"
else
  ko "GET kredit revisi (HTTP $get_r)"
fi

echo "[4] Inbox / Outbox stub"
# buat MENUNGGU baru untuk inbox
LOAN_I="$(make_loan 3)"
curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk323_minta_i.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/kredit/${LOAN_I:-0}/dropping/minta-otorisasi" \
  -d "{\"assigneeUserId\":${ASSIGNEE_ID:-0}}" >/dev/null || true
REQ_I="$(grep -o '"id":[0-9]*' /tmp/mk323_minta_i.json | head -1 | cut -d: -f2 || true)"

inbox="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk323_inbox.json -w "%{http_code}" \
  "$API_BASE/api/otorisasi/inbox" || true)"
if [[ "$inbox" == "200" ]] && grep -q "\"id\":$REQ_I" /tmp/mk323_inbox.json; then
  ok "Inbox mengandung request MENUNGGU"
else
  ko "Inbox (HTTP $inbox)"
fi

outbox="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk323_outbox.json -w "%{http_code}" \
  "$API_BASE/api/otorisasi/outbox" || true)"
if [[ "$outbox" == "200" ]] && grep -q "\"id\":$REQ_I" /tmp/mk323_outbox.json; then
  ok "Outbox mengandung request"
else
  ko "Outbox (HTTP $outbox)"
fi

echo "[5] Flyway V16 (opsional)"
if command -v docker >/dev/null 2>&1 \
  && docker compose -f "$ROOT_DIR/docker-compose.yml" ps --status running 2>/dev/null | grep -q db; then
  fly_out="$(
    docker compose -f "$ROOT_DIR/docker-compose.yml" exec -T db \
      psql -U motokredit -d motokredit -Atc \
      "SELECT version FROM flyway_schema_history WHERE version='16' AND success;" 2>/dev/null || true
  )"
  [[ "$fly_out" == "16" ]] && ok "Flyway V16" || ko "Flyway V16 (fly='$fly_out')"
else
  echo "  SKIP — docker/db tidak siap"
fi

echo
echo "== Ringkasan Smoke 3.2.3: PASS=$pass FAIL=$fail =="
[[ "$fail" -gt 0 ]] && exit 1
exit 0
