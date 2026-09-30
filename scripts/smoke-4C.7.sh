#!/usr/bin/env bash
# Smoke Phase 4C.7 — Unified Reversal (XX 14) gate + overlimit OTOR_REVERSAL
# Happy-path reverse per sumber ada di 4C.1–4C.6; file ini uji API & negatif.
# Usage: ./scripts/smoke-4C.7.sh

set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
MK_TMP="mk4c7"
# shellcheck source=lib/smoke-4c-common.sh
source "$ROOT_DIR/scripts/lib/smoke-4c-common.sh"

mk4c_health_or_skip "Smoke 4C.7 — Reversal API 14 (gate + overlimit)" \
  "GET /api/teller/reversal/lookup?kode= — eligible hanya POSTED hari ini milik login" \
  "POST {kode,alasan} dalam limit → POSTED txnCode=14 + jurnal TELLER_REVERSAL" \
  "Bukti 14 tidak bisa di-reversal lagi" \
  "Overlimit limit_reversal + OTOR_REVERSAL tanpa assignee → 400" \
  "API lama /eligible + depositId sudah diganti (lihat rewrite vs 4A.3.1)"

mk4c_ensure_high_limits
mk4c_discover_noreks

echo "[1] Lookup kode invalid → 404/400"
bad_look="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o "/tmp/${MK_TMP}_badlook.json" -w "%{http_code}" \
  "$API_BASE/api/teller/reversal/lookup?kode=0000000000000000" || true)"
if [[ "$bad_look" == "404" || "$bad_look" == "400" ]]; then
  ok "Lookup kode invalid ditolak (HTTP $bad_look)"
else
  ko "Lookup invalid (HTTP $bad_look)"
fi

echo "[2] POST tanpa kode/alasan → 400"
bad_post="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o "/tmp/${MK_TMP}_badpost.json" -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/teller/reversal" \
  -d '{}' || true)"
[[ "$bad_post" == "400" ]] && ok "POST kosong ditolak" || ko "POST kosong (HTTP $bad_post)"

echo "[3] API lama GET /eligible harus tidak ada (404/405)"
legacy="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o "/tmp/${MK_TMP}_leg.json" -w "%{http_code}" \
  "$API_BASE/api/teller/reversal/eligible" || true)"
if [[ "$legacy" == "404" || "$legacy" == "405" ]]; then
  ok "Endpoint lama /eligible tidak tersedia (HTTP $legacy)"
else
  ko "Endpoint lama /eligible masih hidup? (HTTP $legacy)"
fi

if [[ -z "${NOREK_A:-}" ]]; then
  skip "Happy reverse gate skip — NOREK_A kosong"
  mk4c_finish
fi

echo "[4] Buat sumber 01 lalu reverse + pastikan 14 tidak reversible"
src="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o "/tmp/${MK_TMP}_src.json" -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/teller/setoran" \
  -d "{\"nomorRekeningKredit\":\"$NOREK_A\",\"nominal\":$NOMINAL,\"metode\":\"TUNAI\",\"keterangan\":\"smoke-4C.7-src\"}" || true)"
if ! mk4c_assert_posted_xx "$src" "/tmp/${MK_TMP}_src.json" "deposit" "01" "sumber 01"; then
  mk4c_finish
fi
SRC_KODE="$LAST_KODE"
mk4c_reverse_one "$SRC_KODE" "sumber 01"
REV_KODE="$LAST_KODE"

if [[ -n "${REV_KODE:-}" ]]; then
  echo "[5] Lookup bukti 14 → tidak eligible"
  look14="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o "/tmp/${MK_TMP}_l14.json" -w "%{http_code}" \
    "$API_BASE/api/teller/reversal/lookup?kode=$REV_KODE" || true)"
  elig="$(mk4c_py -c "import json; print(json.load(open('/tmp/${MK_TMP}_l14.json')).get('eligible'))" 2>/dev/null || echo true)"
  if [[ "$look14" == "200" && "$elig" != "True" && "$elig" != "true" ]]; then
    ok "Bukti 14 tidak eligible untuk reverse ulang"
  else
    # kalau lookup 404 juga OK (tidak reversible)
    if [[ "$look14" == "404" || "$look14" == "400" ]]; then
      ok "Bukti 14 ditolak lookup (HTTP $look14)"
    else
      ko "Bukti 14 masih eligible? HTTP $look14 eligible=$elig"
    fi
  fi
fi

echo "[6] Overlimit reversal"
mk4c_set_one_limit "limitReversal" 1
# buat sumber baru dulu (dalam limit setoran)
mk4c_restore_high_limits
src2="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o "/tmp/${MK_TMP}_src2.json" -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/teller/setoran" \
  -d "{\"nomorRekeningKredit\":\"$NOREK_A\",\"nominal\":$NOMINAL,\"metode\":\"TUNAI\",\"keterangan\":\"smoke-4C.7-src2\"}" || true)"
KODE2="$(mk4c_py -c "import json; print((json.load(open('/tmp/${MK_TMP}_src2.json')).get('deposit') or {}).get('kodeTransaksi') or '')" 2>/dev/null || true)"

if [[ "$src2" == "201" && -n "$KODE2" ]]; then
  mk4c_set_one_limit "limitReversal" 1
  ol="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o "/tmp/${MK_TMP}_rol.json" -w "%{http_code}" \
    -H "Content-Type: application/json" \
    -X POST "$API_BASE/api/teller/reversal" \
    -d "{\"kode\":\"$KODE2\",\"alasan\":\"smoke-4C.7-ol\"}" || true)"
  if [[ "$ol" == "400" ]] && grep -qi "limit\|tukang otor\|melebihi\|reversal" "/tmp/${MK_TMP}_rol.json"; then
    ok "Overlimit reversal tanpa assignee → 400"
  else
    ko "Overlimit reversal (HTTP $ol) — $(head -c 140 "/tmp/${MK_TMP}_rol.json")"
  fi
  kn="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o "/tmp/${MK_TMP}_kr.json" -w "%{http_code}" \
    "$API_BASE/api/otorisasi/kandidat?jenis=OTOR_REVERSAL&nominal=$NOMINAL" || true)"
  [[ "$kn" == "200" ]] && ok "Kandidat OTOR_REVERSAL+nominal" || ko "Kandidat OTOR_REVERSAL (HTTP $kn)"
  mk4c_restore_high_limits
  # bersihkan sumber agar tidak menumpuk: reverse dalam limit
  mk4c_reverse_one "$KODE2" "cleanup src2" || true
else
  ko "Gagal buat sumber untuk overlimit reverse (HTTP $src2)"
fi

mk4c_finish
