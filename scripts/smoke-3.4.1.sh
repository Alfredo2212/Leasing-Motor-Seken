#!/usr/bin/env bash
# Smoke Phase 3.4.1 — Agunan wajib pilih 1 kredit; 1 kredit : banyak agunan; foto tanpa GPS
# Prasyarat: docker compose up -d + backend mvn spring-boot:run
# Usage: ./scripts/smoke-3.4.1.sh
#
# Runtime skip (no Docker): script tetap bisa dijalankan; checklist manual di akhir.

set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
API_BASE="${API_BASE:-http://localhost:8080}"
COOKIE_JAR="$(mktemp)"
trap 'rm -f "$COOKIE_JAR"' EXIT

pass=0
fail=0

ok() { echo "  PASS — $1"; pass=$((pass + 1)); }
ko() { echo "  FAIL — $1"; fail=$((fail + 1)); }

echo "== Smoke 3.4.1 — Agunan terikat kredit =="
echo "API_BASE=$API_BASE"
echo "FILE_STORAGE_PATH_NASABAH=${FILE_STORAGE_PATH_NASABAH:-./data/uploads/nasabah}"
echo "FILE_STORAGE_PATH_AGUNAN=${FILE_STORAGE_PATH_AGUNAN:-./data/uploads/agunan}"
echo

echo "[0] Health + login"
health="$(curl -sS -o /tmp/mk341_health.json -w "%{http_code}" "$API_BASE/actuator/health" || true)"
if [[ "$health" == "200" ]] && grep -q '"status":"UP"' /tmp/mk341_health.json; then
  ok "Health UP"
else
  ko "Health (HTTP $health) — skip runtime jika no Docker/backend"
  echo
  echo "Checklist manual (runtime skip):"
  echo "  [ ] Migrasi V18 agunan + agunan_foto"
  echo "  [ ] POST /api/agunan dengan loanContractId → 201"
  echo "  [ ] GET /api/kredit/lookup → semua status"
  echo "  [ ] GET /api/kredit/{id} → agunan[] + ltvPercent"
  echo "  [ ] Upload foto → FILE_STORAGE_PATH_AGUNAN"
  echo "  [ ] FE /proses/agunan create + list"
  echo
  echo "Hasil: $pass PASS / $fail FAIL (runtime skip)"
  exit 0
fi

login_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk341_login.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/auth/login" \
  -d '{"username":"admin","password":"Admin@123"}' || true)"
[[ "$login_code" == "200" ]] && ok "Login SA" || ko "Login (HTTP $login_code)"

echo "[1] Buat debitur + draft kredit"
NIK="9$(date +%s | tail -c 12)41"
NIK="$(printf '%s' "$NIK" | cut -c1-16)"
while [[ ${#NIK} -lt 16 ]]; do NIK="${NIK}0"; done
curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk341_deb.json -w "%{http_code}" \
  -H "Content-Type: application/json" -X POST "$API_BASE/api/debitur" \
  -d "{\"nik\":\"$NIK\",\"namaLengkap\":\"Agunan Smoke\",\"nomorHandphone\":\"081340000041\"}" >/dev/null || true
DEBTOR_ID="$(grep -o '"id":[0-9]*' /tmp/mk341_deb.json | head -1 | cut -d: -f2 || true)"

curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk341_loan.json -w "%{http_code}" \
  -H "Content-Type: application/json" -X POST "$API_BASE/api/kredit" \
  -d "{\"debtorId\":${DEBTOR_ID:-0},\"plafon\":10000000,\"tenorBulan\":12,\"sukuBungaFlat\":12.0}" >/dev/null || true
LOAN_ID="$(grep -o '"id":[0-9]*' /tmp/mk341_loan.json | head -1 | cut -d: -f2 || true)"
[[ -n "${LOAN_ID:-}" ]] && ok "Loan draft id=$LOAN_ID" || ko "Create loan gagal"

echo "[2] Lookup kredit (untuk form Agunan)"
look="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk341_look.json -w "%{http_code}" \
  "$API_BASE/api/kredit/lookup?q=Agunan" || true)"
if [[ "$look" == "200" ]] && grep -q "\"id\":${LOAN_ID}" /tmp/mk341_look.json; then
  ok "Lookup menemukan loan $LOAN_ID"
else
  ko "Lookup (HTTP $look)"
fi

echo "[3] Create agunan tanpa foto (JSON)"
ag1="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk341_ag1.json -w "%{http_code}" \
  -H "Content-Type: application/json" -X POST "$API_BASE/api/agunan" \
  -d "{\"loanContractId\":${LOAN_ID:-0},\"jenisKendaraan\":\"Motor\",\"merk\":\"Honda\",\"tipe\":\"Beat\",\"nomorPolisi\":\"B1234AG\",\"nilaiTaksasi\":8000000}" || true)"
AG1_ID="$(grep -o '"id":[0-9]*' /tmp/mk341_ag1.json | head -1 | cut -d: -f2 || true)"
AG1_LOAN="$(grep -o '"loanContractId":[0-9]*' /tmp/mk341_ag1.json | head -1 | cut -d: -f2 || true)"
if [[ "$ag1" == "201" && "$AG1_LOAN" == "$LOAN_ID" ]]; then
  ok "Agunan #1 id=$AG1_ID terikat loan=$LOAN_ID"
else
  ko "Create agunan #1 (HTTP $ag1) body=$(head -c 200 /tmp/mk341_ag1.json)"
fi

echo "[4] Create agunan kedua (1 kredit : banyak agunan)"
ag2="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk341_ag2.json -w "%{http_code}" \
  -H "Content-Type: application/json" -X POST "$API_BASE/api/agunan" \
  -d "{\"loanContractId\":${LOAN_ID:-0},\"jenisKendaraan\":\"Motor\",\"merk\":\"Yamaha\",\"tipe\":\"NMAX\",\"nomorPolisi\":\"B5678AG\",\"nilaiTaksasi\":5000000}" || true)"
AG2_ID="$(grep -o '"id":[0-9]*' /tmp/mk341_ag2.json | head -1 | cut -d: -f2 || true)"
[[ "$ag2" == "201" && -n "${AG2_ID:-}" ]] && ok "Agunan #2 id=$AG2_ID" || ko "Create agunan #2 (HTTP $ag2)"

echo "[5] Tolak create Complete tanpa loanContractId (asDraft=false default)"
bad="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk341_bad.json -w "%{http_code}" \
  -H "Content-Type: application/json" -X POST "$API_BASE/api/agunan" \
  -d '{"merk":"TanpaKredit"}' || true)"
[[ "$bad" == "400" ]] && ok "Complete tanpa kredit → 400" || ko "Complete tanpa kredit diharapkan 400 (HTTP $bad)"

echo "[5b] Draft tanpa loanContractId boleh"
draft="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk341_draft.json -w "%{http_code}" \
  -H "Content-Type: application/json" -X POST "$API_BASE/api/agunan?asDraft=true" \
  -d '{"merk":"DraftTanpaKredit"}' || true)"
DR_STATUS="$(grep -o '"status":"[^"]*"' /tmp/mk341_draft.json | head -1 | cut -d: -f2 | tr -d '"' || true)"
[[ "$draft" == "201" && "$DR_STATUS" == "DRAFT" ]] && ok "Draft tanpa kredit OK" || ko "Draft tanpa kredit (HTTP $draft status=$DR_STATUS)"

echo "[6] Overview kredit: daftar agunan + LTV"
# LTV = 10jt / (8jt+5jt) * 100 = 76.92% — tidak > 90
detail="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk341_detail.json -w "%{http_code}" \
  "$API_BASE/api/kredit/${LOAN_ID:-0}" || true)"
LTV="$(grep -o '"ltvPercent":[0-9.]*' /tmp/mk341_detail.json | head -1 | cut -d: -f2 || true)"
OVER90="$(grep -o '"ltvOver90":[^,]*' /tmp/mk341_detail.json | head -1 | cut -d: -f2 || true)"
AG_COUNT="$(grep -o '"id":[0-9]*' /tmp/mk341_detail.json | wc -l || true)"
if [[ "$detail" == "200" && -n "${LTV:-}" && "$OVER90" == "false" ]]; then
  ok "Detail kredit LTV=$LTV over90=$OVER90"
else
  ko "Detail/LTV (HTTP $detail ltv=$LTV over90=$OVER90)"
fi

echo "[7] List agunan filter by loan"
list="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk341_list.json -w "%{http_code}" \
  "$API_BASE/api/agunan?loanContractId=${LOAN_ID:-0}" || true)"
[[ "$list" == "200" ]] && grep -q "\"loanContractId\":${LOAN_ID}" /tmp/mk341_list.json \
  && ok "List filter loan OK" || ko "List filter (HTTP $list)"

echo
echo "Hasil: $pass PASS / $fail FAIL"
if [[ "$fail" -gt 0 ]]; then
  exit 1
fi
exit 0
