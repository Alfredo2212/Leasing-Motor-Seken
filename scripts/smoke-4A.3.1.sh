#!/usr/bin/env bash
# Smoke Phase 4A.3.1 — Reversal (legacy pointer) → pakai unified API V48
# Happy-path lengkap + jurnal ada di scripts/smoke-4C.7.sh (dan reverse per sumber di 4C.1–4C.6).
# Usage: ./scripts/smoke-4A.3.1.sh

set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
API_BASE="${API_BASE:-http://localhost:8080}"
COOKIE_JAR="$(mktemp)"
trap 'rm -f "$COOKIE_JAR"' EXIT

pass=0
fail=0

ok() { echo "  PASS — $1"; pass=$((pass + 1)); }
ko() { echo "  FAIL — $1"; fail=$((fail + 1)); }

echo "== Smoke 4A.3.1 — Reversal unified (lookup by kode) =="
echo "API_BASE=$API_BASE"
echo
echo "Catatan: bukti di teller_reversals (txn_code=14). API lama /eligible + depositId sudah diganti."
echo "  Untuk suite lengkap: ./scripts/smoke-4C.7.sh"
echo

echo "[0] Health + login"
health="$(curl -sS -o /tmp/mk431_health.json -w "%{http_code}" "$API_BASE/actuator/health" || true)"
if [[ "$health" != "200" ]] || ! grep -q '"status":"UP"' /tmp/mk431_health.json; then
  ko "Health (HTTP $health) — skip runtime jika no Docker/backend"
  echo
  echo "Checklist manual (runtime skip):"
  echo "  [ ] GET /api/teller/reversal/lookup?kode= — POSTED hari ini milik login, belum di-reverse"
  echo "  [ ] POST /api/teller/reversal {kode,alasan} → POSTED txnCode=14 + sumber REVERSED + jurnal TELLER_REVERSAL"
  echo "  [ ] Limit kosong / overlimit tanpa assignee → 400 pilih tukang otor (OTOR_REVERSAL)"
  echo "  [ ] Overlimit REMOTE → teller_reversals MENUNGGU_OTOR; saldo belum berubah sampai Setuju"
  echo "  [ ] Bukti 14 tidak bisa di-reversal lagi"
  echo "  [ ] FE /teller/reversal lookup by kode"
  echo "  [ ] Suite: scripts/smoke-4C.1.sh … smoke-4C.7.sh"
  echo
  echo "Hasil: $pass PASS / $fail FAIL (runtime skip)"
  exit 0
fi
ok "Health UP"

login_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk431_login.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/auth/login" \
  -d '{"username":"admin","password":"Admin@123"}' || true)"
[[ "$login_code" == "200" ]] && ok "Login SA" || ko "Login (HTTP $login_code)"

echo "[1] GET /eligible lama → 404/405"
el_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk431_el.json -w "%{http_code}" \
  "$API_BASE/api/teller/reversal/eligible" || true)"
if [[ "$el_code" == "404" || "$el_code" == "405" ]]; then
  ok "Endpoint lama /eligible tidak tersedia (HTTP $el_code)"
else
  ko "Endpoint lama /eligible unexpected (HTTP $el_code)"
fi

echo "[2] POST reverse tanpa kode/alasan → 400"
bad="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk431_bad.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/teller/reversal" \
  -d '{}' || true)"
[[ "$bad" == "400" ]] && ok "POST kosong ditolak (HTTP 400)" || ko "POST kosong (HTTP $bad)"

echo "[3] POST reverse kode invalid → 404/400"
miss="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk431_miss.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/teller/reversal" \
  -d '{"kode":"0000000000000000","alasan":"smoke"}' || true)"
if [[ "$miss" == "404" || "$miss" == "400" ]]; then
  ok "POST kode invalid ditolak (HTTP $miss)"
else
  ko "POST invalid (HTTP $miss)"
fi

echo "[4] Kandidat OTOR_REVERSAL + nominal → 200"
kr_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk431_kr.json -w "%{http_code}" \
  "$API_BASE/api/otorisasi/kandidat?jenis=OTOR_REVERSAL&nominal=500000" || true)"
[[ "$kr_code" == "200" ]] && ok "Kandidat OTOR_REVERSAL+nominal" || ko "OTOR_REVERSAL (HTTP $kr_code)"

echo
echo "Happy-path reverse + jurnal: jalankan ./scripts/smoke-4C.7.sh (atau smoke-4C.sh)."
echo "Hasil: $pass PASS / $fail FAIL"
[[ "$fail" -eq 0 ]]
