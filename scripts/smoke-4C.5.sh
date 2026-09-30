#!/usr/bin/env bash
# Smoke Phase 4C.5 — Biaya Tunai/Non Tunai/Titipan (XX 09–11) + reverse + jurnal + overlimit
# Usage: ./scripts/smoke-4C.5.sh
# Opsional: COA_SUMBER_ID=... COA_BANK_LEAF_ID=... NOREK_A=...

set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
MK_TMP="mk4c5"
# shellcheck source=lib/smoke-4c-common.sh
source "$ROOT_DIR/scripts/lib/smoke-4c-common.sh"

mk4c_health_or_skip "Smoke 4C.5 — Biaya 09/10/11 + reverse + jurnal" \
  "POST biaya TUNAI → txnCode=09 + jurnal TELLER_EXPENSE" \
  "NON_TUNAI → 10; TITIPAN → 11" \
  "Reverse tiap sumber → 14 + jurnal TELLER_REVERSAL" \
  "Overlimit limit_biaya + OTOR_TELLER"

mk4c_ensure_high_limits
mk4c_discover_noreks
mk4c_discover_bank_leaf "/api/teller/biaya/bank-options"

echo "[1] Discover COA sumber (tunai)"
if [[ -n "${COA_SUMBER_ID:-}" ]]; then
  ok "COA_SUMBER_ID dari env=$COA_SUMBER_ID"
else
  mk4c_discover_first_coa_id "/api/teller/biaya/sumber-options" COA_SUMBER_ID
  export COA_SUMBER_ID
fi

if [[ -z "${COA_SUMBER_ID:-}" ]]; then
  ko "COA_SUMBER_ID wajib — mapping Master Teller / sumber kosong"
  mk4c_finish
fi

echo "[2] XX 09 — Biaya TUNAI"
code09="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o "/tmp/${MK_TMP}_09.json" -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/teller/biaya" \
  -d "{\"coaSumberId\":$COA_SUMBER_ID,\"nominal\":$NOMINAL,\"keterangan\":\"smoke-4C.5-09\"}" || true)"
if mk4c_assert_posted_xx "$code09" "/tmp/${MK_TMP}_09.json" "expense" "09" "XX 09"; then
  mk4c_assert_jurnal "TELLER_EXPENSE" "$LAST_SOURCE_ID" "TELLER_EXPENSE" "XX 09"
  mk4c_reverse_one "$LAST_KODE" "XX 09"
fi

echo "[3] XX 10 — Biaya NON_TUNAI"
if [[ -z "${COA_BANK_LEAF_ID:-}" ]]; then
  skip "XX 10 skip — COA_BANK_LEAF_ID kosong"
else
  S10="$COA_SUMBER_ID"
  mk4c_discover_first_coa_id \
    "/api/teller/biaya/sumber-options?coaBankLeafId=$COA_BANK_LEAF_ID" S10_OPT || true
  [[ -n "${S10_OPT:-}" ]] && S10="$S10_OPT"
  code10="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o "/tmp/${MK_TMP}_10.json" -w "%{http_code}" \
    -H "Content-Type: application/json" \
    -X POST "$API_BASE/api/teller/biaya" \
    -d "{\"coaBankLeafId\":$COA_BANK_LEAF_ID,\"coaSumberId\":$S10,\"nominal\":$NOMINAL,\"keterangan\":\"smoke-4C.5-10\"}" || true)"
  if mk4c_assert_posted_xx "$code10" "/tmp/${MK_TMP}_10.json" "expense" "10" "XX 10"; then
    mk4c_assert_jurnal "TELLER_EXPENSE" "$LAST_SOURCE_ID" "TELLER_EXPENSE" "XX 10"
    mk4c_reverse_one "$LAST_KODE" "XX 10"
  fi
fi

echo "[4] XX 11 — Biaya via Titipan"
if [[ -z "${NOREK_A:-}" ]]; then
  skip "XX 11 skip — NOREK_A kosong"
else
  curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
    -o "/tmp/${MK_TMP}_lu.json" "$API_BASE/api/teller/biaya/lookup?norek=$NOREK_A" >/dev/null || true
  SALDO="$(mk4c_py -c "import json; print(json.load(open('/tmp/${MK_TMP}_lu.json')).get('saldoTitipan') or 0)" 2>/dev/null || echo 0)"
  if ! mk4c_py -c "import sys; sys.exit(0 if float('$SALDO') >= float('$NOMINAL') else 1)" 2>/dev/null; then
    curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o "/tmp/${MK_TMP}_seed.json" -w "%{http_code}" \
      -H "Content-Type: application/json" \
      -X POST "$API_BASE/api/teller/setoran" \
      -d "{\"nomorRekeningKredit\":\"$NOREK_A\",\"nominal\":$NOMINAL,\"metode\":\"TUNAI\",\"keterangan\":\"smoke-4C.5-seed\"}" >/dev/null || true
  fi
  S11="$COA_SUMBER_ID"
  mk4c_discover_first_coa_id \
    "/api/teller/biaya/sumber-options?norek=$NOREK_A" S11_OPT || true
  [[ -n "${S11_OPT:-}" ]] && S11="$S11_OPT"
  code11="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o "/tmp/${MK_TMP}_11.json" -w "%{http_code}" \
    -H "Content-Type: application/json" \
    -X POST "$API_BASE/api/teller/biaya" \
    -d "{\"nomorRekeningKredit\":\"$NOREK_A\",\"coaSumberId\":$S11,\"nominal\":$NOMINAL,\"keterangan\":\"smoke-4C.5-11\"}" || true)"
  if mk4c_assert_posted_xx "$code11" "/tmp/${MK_TMP}_11.json" "expense" "11" "XX 11"; then
    mk4c_assert_jurnal "TELLER_EXPENSE" "$LAST_SOURCE_ID" "TELLER_EXPENSE" "XX 11"
    mk4c_reverse_one "$LAST_KODE" "XX 11"
  fi
fi

mk4c_overlimit_smoke \
  "limitBiaya" \
  "/api/teller/biaya" \
  "{\"coaSumberId\":$COA_SUMBER_ID,\"nominal\":$OVERLIMIT_NOMINAL,\"keterangan\":\"smoke-4C.5-ol\"}" \
  "OTOR_TELLER" \
  "BIAYA" \
  "biaya"

mk4c_finish
