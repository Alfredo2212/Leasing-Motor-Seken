#!/usr/bin/env bash
# Smoke Phase 4C.4 — Pendapatan Tunai/Non Tunai/Titipan (XX 06–08) + reverse + jurnal + overlimit
# Usage: ./scripts/smoke-4C.4.sh
# Opsional: COA_PENEMPATAN_ID=... COA_BANK_LEAF_ID=... NOREK_A=...

set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
MK_TMP="mk4c4"
# shellcheck source=lib/smoke-4c-common.sh
source "$ROOT_DIR/scripts/lib/smoke-4c-common.sh"

mk4c_health_or_skip "Smoke 4C.4 — Pendapatan 06/07/08 + reverse + jurnal" \
  "POST pendapatan TUNAI → txnCode=06 + jurnal TELLER_INCOME" \
  "NON_TUNAI → 07; TITIPAN → 08" \
  "Reverse tiap sumber → 14 + jurnal TELLER_REVERSAL" \
  "Overlimit limit_pendapatan + OTOR_TELLER"

mk4c_ensure_high_limits
mk4c_discover_noreks
mk4c_discover_bank_leaf "/api/teller/pendapatan/bank-options"

echo "[1] Discover COA penempatan (tunai)"
if [[ -n "${COA_PENEMPATAN_ID:-}" ]]; then
  ok "COA_PENEMPATAN_ID dari env=$COA_PENEMPATAN_ID"
else
  mk4c_discover_first_coa_id "/api/teller/pendapatan/penempatan-options" COA_PENEMPATAN_ID
  export COA_PENEMPATAN_ID
fi

if [[ -z "${COA_PENEMPATAN_ID:-}" ]]; then
  ko "COA_PENEMPATAN_ID wajib — mapping Master Teller / penempatan kosong"
  mk4c_finish
fi

echo "[2] XX 06 — Pendapatan TUNAI"
code06="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o "/tmp/${MK_TMP}_06.json" -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/teller/pendapatan" \
  -d "{\"coaPenempatanId\":$COA_PENEMPATAN_ID,\"nominal\":$NOMINAL,\"keterangan\":\"smoke-4C.4-06\"}" || true)"
if mk4c_assert_posted_xx "$code06" "/tmp/${MK_TMP}_06.json" "income" "06" "XX 06"; then
  mk4c_assert_jurnal "TELLER_INCOME" "$LAST_SOURCE_ID" "TELLER_INCOME" "XX 06"
  mk4c_reverse_one "$LAST_KODE" "XX 06"
fi

echo "[3] XX 07 — Pendapatan NON_TUNAI"
if [[ -z "${COA_BANK_LEAF_ID:-}" ]]; then
  skip "XX 07 skip — COA_BANK_LEAF_ID kosong"
else
  # penempatan bisa berbeda per channel — refresh options
  P07="$COA_PENEMPATAN_ID"
  mk4c_discover_first_coa_id \
    "/api/teller/pendapatan/penempatan-options?coaBankLeafId=$COA_BANK_LEAF_ID" P07_OPT || true
  [[ -n "${P07_OPT:-}" ]] && P07="$P07_OPT"
  code07="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o "/tmp/${MK_TMP}_07.json" -w "%{http_code}" \
    -H "Content-Type: application/json" \
    -X POST "$API_BASE/api/teller/pendapatan" \
    -d "{\"coaBankLeafId\":$COA_BANK_LEAF_ID,\"coaPenempatanId\":$P07,\"nominal\":$NOMINAL,\"keterangan\":\"smoke-4C.4-07\"}" || true)"
  if mk4c_assert_posted_xx "$code07" "/tmp/${MK_TMP}_07.json" "income" "07" "XX 07"; then
    mk4c_assert_jurnal "TELLER_INCOME" "$LAST_SOURCE_ID" "TELLER_INCOME" "XX 07"
    mk4c_reverse_one "$LAST_KODE" "XX 07"
  fi
fi

echo "[4] XX 08 — Pendapatan via Titipan"
if [[ -z "${NOREK_A:-}" ]]; then
  skip "XX 08 skip — NOREK_A kosong"
else
  # pastikan saldo cukup
  curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
    -o "/tmp/${MK_TMP}_lu.json" "$API_BASE/api/teller/pendapatan/lookup?norek=$NOREK_A" >/dev/null || true
  SALDO="$(mk4c_py -c "import json; print(json.load(open('/tmp/${MK_TMP}_lu.json')).get('saldoTitipan') or 0)" 2>/dev/null || echo 0)"
  if ! mk4c_py -c "import sys; sys.exit(0 if float('$SALDO') >= float('$NOMINAL') else 1)" 2>/dev/null; then
    curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o "/tmp/${MK_TMP}_seed.json" -w "%{http_code}" \
      -H "Content-Type: application/json" \
      -X POST "$API_BASE/api/teller/setoran" \
      -d "{\"nomorRekeningKredit\":\"$NOREK_A\",\"nominal\":$NOMINAL,\"metode\":\"TUNAI\",\"keterangan\":\"smoke-4C.4-seed\"}" >/dev/null || true
  fi
  P08="$COA_PENEMPATAN_ID"
  mk4c_discover_first_coa_id \
    "/api/teller/pendapatan/penempatan-options?norek=$NOREK_A" P08_OPT || true
  [[ -n "${P08_OPT:-}" ]] && P08="$P08_OPT"
  code08="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o "/tmp/${MK_TMP}_08.json" -w "%{http_code}" \
    -H "Content-Type: application/json" \
    -X POST "$API_BASE/api/teller/pendapatan" \
    -d "{\"nomorRekeningKredit\":\"$NOREK_A\",\"coaPenempatanId\":$P08,\"nominal\":$NOMINAL,\"keterangan\":\"smoke-4C.4-08\"}" || true)"
  if mk4c_assert_posted_xx "$code08" "/tmp/${MK_TMP}_08.json" "income" "08" "XX 08"; then
    mk4c_assert_jurnal "TELLER_INCOME" "$LAST_SOURCE_ID" "TELLER_INCOME" "XX 08"
    mk4c_reverse_one "$LAST_KODE" "XX 08"
  fi
fi

mk4c_overlimit_smoke \
  "limitPendapatan" \
  "/api/teller/pendapatan" \
  "{\"coaPenempatanId\":$COA_PENEMPATAN_ID,\"nominal\":$OVERLIMIT_NOMINAL,\"keterangan\":\"smoke-4C.4-ol\"}" \
  "OTOR_TELLER" \
  "PENDAPATAN" \
  "pendapatan"

mk4c_finish
