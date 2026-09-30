#!/usr/bin/env bash
# Smoke Phase 4C.2 — Penarikan Tunai/Non Tunai (XX 03–04) + reverse + jurnal + overlimit
# Prasyarat: backend UP, Master Teller, kredit ACTIVE dengan saldo titipan (script setor dulu bila perlu)
# Usage: ./scripts/smoke-4C.2.sh

set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
MK_TMP="mk4c2"
# shellcheck source=lib/smoke-4c-common.sh
source "$ROOT_DIR/scripts/lib/smoke-4c-common.sh"

mk4c_health_or_skip "Smoke 4C.2 — Penarikan 03/04 + reverse + jurnal" \
  "Setor dulu bila saldo kurang → penarikan TUNAI POSTED txnCode=03 + jurnal TELLER_WITHDRAWAL" \
  "Penarikan NON_TUNAI → txnCode=04 + jurnal" \
  "Reverse tiap sumber → 14 + jurnal TELLER_REVERSAL" \
  "Overlimit limit_penarikan + OTOR_TELLER"

mk4c_ensure_high_limits
mk4c_discover_noreks
mk4c_discover_bank_leaf "/api/teller/penarikan/bank-options"

if [[ -z "${NOREK_A:-}" ]]; then
  mk4c_finish
fi

echo "[1] Pastikan saldo titipan cukup (setor TUNAI bila perlu)"
curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o "/tmp/${MK_TMP}_lu.json" "$API_BASE/api/teller/penarikan/lookup?norek=$NOREK_A" >/dev/null || true
SALDO="$(mk4c_py -c "import json; print(json.load(open('/tmp/${MK_TMP}_lu.json')).get('saldoTitipan') or 0)" 2>/dev/null || echo 0)"
NEED="$(mk4c_py -c "print(float('$NOMINAL')*3)" 2>/dev/null || echo 3000)"
if mk4c_py -c "import sys; sys.exit(0 if float('$SALDO') >= float('$NEED') else 1)" 2>/dev/null; then
  ok "Saldo titipan cukup ($SALDO)"
else
  seed="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o "/tmp/${MK_TMP}_seed.json" -w "%{http_code}" \
    -H "Content-Type: application/json" \
    -X POST "$API_BASE/api/teller/setoran" \
    -d "{\"nomorRekeningKredit\":\"$NOREK_A\",\"nominal\":$NEED,\"metode\":\"TUNAI\",\"keterangan\":\"smoke-4C.2-seed\"}" || true)"
  [[ "$seed" == "201" ]] && ok "Seed setoran untuk penarikan (HTTP 201)" || ko "Seed setoran (HTTP $seed)"
fi

echo "[2] XX 03 — Penarikan TUNAI"
code03="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o "/tmp/${MK_TMP}_03.json" -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/teller/penarikan" \
  -d "{\"nomorRekeningKredit\":\"$NOREK_A\",\"nominal\":$NOMINAL,\"metode\":\"TUNAI\",\"keterangan\":\"smoke-4C.2-03\"}" || true)"
if mk4c_assert_posted_xx "$code03" "/tmp/${MK_TMP}_03.json" "withdrawal" "03" "XX 03"; then
  mk4c_assert_jurnal "TELLER_WITHDRAWAL" "$LAST_SOURCE_ID" "TELLER_WITHDRAWAL" "XX 03"
  mk4c_reverse_one "$LAST_KODE" "XX 03"
fi

echo "[3] XX 04 — Penarikan NON_TUNAI"
if [[ -z "${COA_BANK_LEAF_ID:-}" ]]; then
  skip "XX 04 skip — COA_BANK_LEAF_ID kosong"
else
  # reverse 03 mengembalikan saldo; tetap pastikan cukup
  code04="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o "/tmp/${MK_TMP}_04.json" -w "%{http_code}" \
    -H "Content-Type: application/json" \
    -X POST "$API_BASE/api/teller/penarikan" \
    -d "{\"nomorRekeningKredit\":\"$NOREK_A\",\"nominal\":$NOMINAL,\"metode\":\"NON_TUNAI\",\"coaBankLeafId\":$COA_BANK_LEAF_ID,\"keterangan\":\"smoke-4C.2-04\"}" || true)"
  if mk4c_assert_posted_xx "$code04" "/tmp/${MK_TMP}_04.json" "withdrawal" "04" "XX 04"; then
    mk4c_assert_jurnal "TELLER_WITHDRAWAL" "$LAST_SOURCE_ID" "TELLER_WITHDRAWAL" "XX 04"
    mk4c_reverse_one "$LAST_KODE" "XX 04"
  fi
fi

mk4c_overlimit_smoke \
  "limitPenarikan" \
  "/api/teller/penarikan" \
  "{\"nomorRekeningKredit\":\"$NOREK_A\",\"nominal\":$OVERLIMIT_NOMINAL,\"metode\":\"TUNAI\",\"keterangan\":\"smoke-4C.2-ol\"}" \
  "OTOR_TELLER" \
  "PENARIKAN" \
  "penarikan"

mk4c_finish
