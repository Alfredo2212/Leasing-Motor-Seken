#!/usr/bin/env bash
# Smoke Phase 4C.3 — Pemindahbukuan (XX 05) + reverse + jurnal + overlimit
# Prasyarat: ≥2 kredit ACTIVE (NOREK_A / NOREK_B), saldo di sumber
# Usage: ./scripts/smoke-4C.3.sh

set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
MK_TMP="mk4c3"
# shellcheck source=lib/smoke-4c-common.sh
source "$ROOT_DIR/scripts/lib/smoke-4c-common.sh"

mk4c_health_or_skip "Smoke 4C.3 — Pemindahbukuan 05 + reverse + jurnal" \
  "POST pemindahbukuan → POSTED txnCode=05 + jurnal TELLER_TRANSFER (allowSameCoa)" \
  "Reverse → 14 + jurnal TELLER_REVERSAL" \
  "Overlimit limit_pemindahbukuan + OTOR_TELLER"

mk4c_ensure_high_limits
mk4c_discover_noreks

if [[ -z "${NOREK_A:-}" || -z "${NOREK_B:-}" ]]; then
  ko "Butuh NOREK_A dan NOREK_B (2 kredit ACTIVE)"
  mk4c_finish
fi

echo "[1] Seed saldo sumber bila perlu"
curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o "/tmp/${MK_TMP}_lu.json" "$API_BASE/api/teller/pemindahbukuan/lookup?norek=$NOREK_A" >/dev/null || true
SALDO="$(mk4c_py -c "import json; print(json.load(open('/tmp/${MK_TMP}_lu.json')).get('saldoTitipan') or 0)" 2>/dev/null || echo 0)"
if mk4c_py -c "import sys; sys.exit(0 if float('$SALDO') >= float('$NOMINAL') else 1)" 2>/dev/null; then
  ok "Saldo sumber cukup ($SALDO)"
else
  seed="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o "/tmp/${MK_TMP}_seed.json" -w "%{http_code}" \
    -H "Content-Type: application/json" \
    -X POST "$API_BASE/api/teller/setoran" \
    -d "{\"nomorRekeningKredit\":\"$NOREK_A\",\"nominal\":$NOMINAL,\"metode\":\"TUNAI\",\"keterangan\":\"smoke-4C.3-seed\"}" || true)"
  [[ "$seed" == "201" ]] && ok "Seed setoran sumber" || ko "Seed setoran (HTTP $seed)"
fi

echo "[2] XX 05 — Pemindahbukuan"
code05="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o "/tmp/${MK_TMP}_05.json" -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/teller/pemindahbukuan" \
  -d "{\"nomorRekeningSumber\":\"$NOREK_A\",\"nomorRekeningTujuan\":\"$NOREK_B\",\"nominal\":$NOMINAL,\"keterangan\":\"smoke-4C.3-05\"}" || true)"
if mk4c_assert_posted_xx "$code05" "/tmp/${MK_TMP}_05.json" "transfer" "05" "XX 05"; then
  mk4c_assert_jurnal "TELLER_TRANSFER" "$LAST_SOURCE_ID" "TELLER_TRANSFER" "XX 05"
  mk4c_reverse_one "$LAST_KODE" "XX 05"
fi

mk4c_overlimit_smoke \
  "limitPemindahbukuan" \
  "/api/teller/pemindahbukuan" \
  "{\"nomorRekeningSumber\":\"$NOREK_A\",\"nomorRekeningTujuan\":\"$NOREK_B\",\"nominal\":$OVERLIMIT_NOMINAL,\"keterangan\":\"smoke-4C.3-ol\"}" \
  "OTOR_TELLER" \
  "PEMINDAHBUKUAN" \
  "pemindahbukuan"

mk4c_finish
