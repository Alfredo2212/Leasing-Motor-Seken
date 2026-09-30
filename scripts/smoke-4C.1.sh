#!/usr/bin/env bash
# Smoke Phase 4C.1 — Setoran Tunai/Non Tunai (XX 01–02) + reverse + jurnal + overlimit
# Prasyarat: backend UP, Master Teller mapping, ≥1 kredit ACTIVE
# Usage: ./scripts/smoke-4C.1.sh
# Opsional: NOREK_A=... COA_BANK_LEAF_ID=... NOMINAL=1000

set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
MK_TMP="mk4c1"
# shellcheck source=lib/smoke-4c-common.sh
source "$ROOT_DIR/scripts/lib/smoke-4c-common.sh"

mk4c_health_or_skip "Smoke 4C.1 — Setoran 01/02 + reverse + jurnal" \
  "POST setoran TUNAI → POSTED txnCode=01 + kode 16 digit + jurnal TELLER_DEPOSIT" \
  "POST setoran NON_TUNAI → POSTED txnCode=02 + jurnal" \
  "Reverse tiap sumber → bukti 14 + jurnal TELLER_REVERSAL; sumber REVERSED" \
  "Overlimit limit_setoran + OTOR_TELLER tanpa assignee → 400; REMOTE → 202"

mk4c_ensure_high_limits
mk4c_discover_noreks
mk4c_discover_bank_leaf "/api/teller/setoran/bank-options"

if [[ -z "${NOREK_A:-}" ]]; then
  mk4c_finish
fi

echo "[1] Lookup norek invalid → 404"
miss="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o "/tmp/${MK_TMP}_miss.json" -w "%{http_code}" \
  "$API_BASE/api/teller/setoran/lookup?norek=999999NOPE" || true)"
[[ "$miss" == "404" ]] && ok "Lookup norek invalid" || ko "Lookup invalid (HTTP $miss)"

echo "[2] XX 01 — Setoran TUNAI"
code01="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o "/tmp/${MK_TMP}_01.json" -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/teller/setoran" \
  -d "{\"nomorRekeningKredit\":\"$NOREK_A\",\"nominal\":$NOMINAL,\"metode\":\"TUNAI\",\"keterangan\":\"smoke-4C.1-01\"}" || true)"
if mk4c_assert_posted_xx "$code01" "/tmp/${MK_TMP}_01.json" "deposit" "01" "XX 01"; then
  KODE_01="$LAST_KODE"
  ID_01="$LAST_SOURCE_ID"
  mk4c_assert_jurnal "TELLER_DEPOSIT" "$ID_01" "TELLER_DEPOSIT" "XX 01"
  mk4c_reverse_one "$KODE_01" "XX 01"
fi

echo "[3] XX 02 — Setoran NON_TUNAI"
if [[ -z "${COA_BANK_LEAF_ID:-}" ]]; then
  skip "XX 02 skip — COA_BANK_LEAF_ID kosong"
else
  code02="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o "/tmp/${MK_TMP}_02.json" -w "%{http_code}" \
    -H "Content-Type: application/json" \
    -X POST "$API_BASE/api/teller/setoran" \
    -d "{\"nomorRekeningKredit\":\"$NOREK_A\",\"nominal\":$NOMINAL,\"metode\":\"NON_TUNAI\",\"coaBankLeafId\":$COA_BANK_LEAF_ID,\"keterangan\":\"smoke-4C.1-02\"}" || true)"
  if mk4c_assert_posted_xx "$code02" "/tmp/${MK_TMP}_02.json" "deposit" "02" "XX 02"; then
    mk4c_assert_jurnal "TELLER_DEPOSIT" "$LAST_SOURCE_ID" "TELLER_DEPOSIT" "XX 02"
    mk4c_reverse_one "$LAST_KODE" "XX 02"
  fi
fi

mk4c_overlimit_smoke \
  "limitSetoran" \
  "/api/teller/setoran" \
  "{\"nomorRekeningKredit\":\"$NOREK_A\",\"nominal\":$OVERLIMIT_NOMINAL,\"metode\":\"TUNAI\",\"keterangan\":\"smoke-4C.1-ol\"}" \
  "OTOR_TELLER" \
  "SETORAN" \
  "setoran"

mk4c_finish
