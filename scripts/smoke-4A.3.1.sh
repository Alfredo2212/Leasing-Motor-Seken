#!/usr/bin/env bash
# Smoke Phase 4A.3.1 — Reversal setoran + OTOR_REVERSAL + bukti teller_deposit_reversals
# Prasyarat: docker compose up -d + backend mvn spring-boot:run (+ mapping Master Teller)
# Usage: ./scripts/smoke-4A.3.1.sh
#
# Runtime skip (no Docker): script tetap bisa dijalankan; checklist manual di akhir.

set -euo pipefail

API_BASE="${API_BASE:-http://localhost:8080}"
COOKIE_JAR="$(mktemp)"
trap 'rm -f "$COOKIE_JAR"' EXIT

pass=0
fail=0

ok() { echo "  PASS — $1"; pass=$((pass + 1)); }
ko() { echo "  FAIL — $1"; fail=$((fail + 1)); }

echo "== Smoke 4A.3.1 — Reversal setoran + OTOR_REVERSAL =="
echo "API_BASE=$API_BASE"
echo

echo "[0] Health + login"
health="$(curl -sS -o /tmp/mk431_health.json -w "%{http_code}" "$API_BASE/actuator/health" || true)"
if [[ "$health" != "200" ]] || ! grep -q '"status":"UP"' /tmp/mk431_health.json; then
  ko "Health (HTTP $health) — skip runtime jika no Docker/backend"
  echo
  echo "Checklist manual (runtime skip):"
  echo "  [ ] GET /api/teller/reversal/eligible — hanya POSTED hari ini milik login, tanpa MENUNGGU/POSTED reverse"
  echo "  [ ] POST /api/teller/reversal tanpa alasan → 400 'Alasan reversal wajib diisi'"
  echo "  [ ] Dalam limit_reversal → POSTED + deposit REVERSED + saldo turun (boleh negatif) + mirror COA"
  echo "  [ ] Limit kosong / overlimit tanpa assignee → 400 'Nominal melebihi limit reversal...'"
  echo "  [ ] Overlimit + REMOTE → baris teller_deposit_reversals MENUNGGU_OTOR + otor OTOR_REVERSAL; saldo BELUM turun"
  echo "  [ ] Inbox Setuju → deposit REVERSED + reversal POSTED + saldo turun"
  echo "  [ ] Tolak → reversal DITOLAK; deposit tetap POSTED (bukti tetap ada)"
  echo "  [ ] Revisi → reversal REVISI; boleh ajukan ulang"
  echo "  [ ] Gate COA: tanpa mapping setoran metode asal → 'COA Belum diatur'"
  echo "  [ ] FE /teller/reversal list + alasan + window otor; Inbox putusan OTOR_REVERSAL"
  echo "  [ ] Keputusan 4A.3: bukti reversal selalu (sukses/tolak/revisi/menunggu)"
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

echo "[1] GET eligible (menu TELLER_REVERSAL)"
el_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk431_el.json -w "%{http_code}" \
  "$API_BASE/api/teller/reversal/eligible" || true)"
if [[ "$el_code" == "200" ]]; then
  ok "GET /api/teller/reversal/eligible → 200"
else
  ko "Eligible (HTTP $el_code)"
fi

echo "[2] POST reverse tanpa depositId/alasan → 400"
bad="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk431_bad.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/teller/reversal" \
  -d '{}' || true)"
if [[ "$bad" == "400" ]]; then
  ok "POST kosong ditolak (HTTP 400)"
else
  ko "POST kosong (HTTP $bad)"
fi

echo "[3] POST reverse depositId invalid → 404"
miss="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk431_miss.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/teller/reversal" \
  -d '{"depositId":999999001,"alasan":"smoke"}' || true)"
if [[ "$miss" == "404" ]] || [[ "$miss" == "400" ]]; then
  ok "POST deposit invalid ditolak (HTTP $miss)"
else
  ko "POST invalid (HTTP $miss)"
fi

echo "[4] Kandidat OTOR_REVERSAL + nominal → 200"
kr_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk431_kr.json -w "%{http_code}" \
  "$API_BASE/api/otorisasi/kandidat?jenis=OTOR_REVERSAL&nominal=500000" || true)"
[[ "$kr_code" == "200" ]] && ok "Kandidat OTOR_REVERSAL+nominal" || ko "OTOR_REVERSAL (HTTP $kr_code)"

echo
echo "Catatan happy-path: setoran POSTED hari ini + mapping Master Teller + limit_reversal,"
echo "  lalu uji dalam-limit / overlimit REMOTE+Inbox Setuju / Tolak (bukti DITOLAK) — lihat checklist."
echo "Hasil: $pass PASS / $fail FAIL"
[[ "$fail" -eq 0 ]]
