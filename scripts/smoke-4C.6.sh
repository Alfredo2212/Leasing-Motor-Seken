#!/usr/bin/env bash
# Smoke Phase 4C.6 — Kas Kasanah Penerimaan/Pengembalian (XX 12–13) + reverse + jurnal + overlimit
# Usage: ./scripts/smoke-4C.6.sh

set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
MK_TMP="mk4c6"
# shellcheck source=lib/smoke-4c-common.sh
source "$ROOT_DIR/scripts/lib/smoke-4c-common.sh"

mk4c_health_or_skip "Smoke 4C.6 — Kas Kasanah 12/13 + reverse + jurnal" \
  "POST PENERIMAAN → txnCode=12 + jurnal TELLER_KAS_KASANAH" \
  "POST PENGEMBALIAN → txnCode=13 + jurnal" \
  "Reverse tiap sumber → 14 + jurnal TELLER_REVERSAL" \
  "Overlimit limit_kas_kasanah + OTOR_TELLER" \
  "Mapping Master Teller KAS_TELLER + KAS_KASANAH wajib lengkap"

mk4c_ensure_high_limits

echo "[1] XX 12 — Penerimaan Kas Kasanah"
code12="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o "/tmp/${MK_TMP}_12.json" -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/teller/kas-kasanah" \
  -d "{\"jenis\":\"PENERIMAAN\",\"nominal\":$NOMINAL,\"keterangan\":\"smoke-4C.6-12\"}" || true)"
if mk4c_assert_posted_xx "$code12" "/tmp/${MK_TMP}_12.json" "movement" "12" "XX 12"; then
  mk4c_assert_jurnal "TELLER_KAS_KASANAH" "$LAST_SOURCE_ID" "TELLER_KAS_KASANAH" "XX 12"
  mk4c_reverse_one "$LAST_KODE" "XX 12"
fi

echo "[2] XX 13 — Pengembalian Kas Kasanah"
code13="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o "/tmp/${MK_TMP}_13.json" -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/teller/kas-kasanah" \
  -d "{\"jenis\":\"PENGEMBALIAN\",\"nominal\":$NOMINAL,\"keterangan\":\"smoke-4C.6-13\"}" || true)"
if mk4c_assert_posted_xx "$code13" "/tmp/${MK_TMP}_13.json" "movement" "13" "XX 13"; then
  mk4c_assert_jurnal "TELLER_KAS_KASANAH" "$LAST_SOURCE_ID" "TELLER_KAS_KASANAH" "XX 13"
  mk4c_reverse_one "$LAST_KODE" "XX 13"
fi

mk4c_overlimit_smoke \
  "limitKasKasanah" \
  "/api/teller/kas-kasanah" \
  "{\"jenis\":\"PENERIMAAN\",\"nominal\":$OVERLIMIT_NOMINAL,\"keterangan\":\"smoke-4C.6-ol\"}" \
  "OTOR_TELLER" \
  "KAS_KASANAH" \
  "kas-kasanah"

mk4c_finish
