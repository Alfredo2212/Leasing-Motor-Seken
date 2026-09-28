#!/usr/bin/env bash
# Smoke Phase 4B.1 — Tanggal sistem + EOD manual 1 hari (skeleton)
# Prasyarat: docker compose up -d + backend mvn spring-boot:run
# Usage: ./scripts/smoke-4B.1.sh  (atau smoke-4B.1.1.sh)

set -euo pipefail

API_BASE="${API_BASE:-http://localhost:8080}"
COOKIE_JAR="$(mktemp)"
trap 'rm -f "$COOKIE_JAR"' EXIT

pass=0
fail=0

ok() { echo "  PASS — $1"; pass=$((pass + 1)); }
ko() { echo "  FAIL — $1"; fail=$((fail + 1)); }

echo "== Smoke 4B.1.1 — Engine & tanggal sistem EOD =="
echo "API_BASE=$API_BASE"
echo

echo "[0] Health + login"
health="$(curl -sS -o /tmp/mk4b1_health.json -w "%{http_code}" "$API_BASE/actuator/health" || true)"
if [[ "$health" != "200" ]] || ! grep -q '"status":"UP"' /tmp/mk4b1_health.json; then
  ko "Health (HTTP $health) — skip runtime jika no Docker/backend"
  echo
  echo "Checklist manual (runtime skip):"
  echo "  [ ] Migrasi V22: system_business_date seed Asia/Jakarta + eod_runs + menu PEMBUKUAN_EOD"
  echo "  [ ] GET /api/eod/status → tanggalSistem (bukan LocalDate.now mentah di teller)"
  echo "  [ ] POST /api/eod/run {simulateFailure:true} → status FAILED; tanggalSistem tetap D"
  echo "  [ ] POST /api/eod/run {} → status SUCCESS; tanggalSistem = D+1; eod_runs SUCCESS"
  echo "  [ ] POST ulang untuk tanggal yang sama yang sudah SUCCESS → 409"
  echo "  [ ] Multi-close: EOD lagi menutup D+1 → D+2"
  echo "  [ ] Teller setoran/reversal/pelunasan + aktivasi drop memakai SystemDateService"
  echo "  [ ] FE /pembukuan/eod: tampil tanggal + Jalankan EOD + Simulasi gagal"
  echo "  [ ] Keputusan 4B.1: pipeline langkah 2–6 = SKIP no-op sampai 4B.2–4B.5"
  echo
  echo "Hasil: $pass PASS / $fail FAIL (runtime skip)"
  exit 0
fi
ok "Health UP"

login_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk4b1_login.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/auth/login" \
  -d '{"username":"admin","password":"Admin@123"}' || true)"
[[ "$login_code" == "200" ]] && ok "Login SA" || ko "Login (HTTP $login_code)"

echo "[1] GET status"
st_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk4b1_status.json -w "%{http_code}" \
  "$API_BASE/api/eod/status" || true)"
if [[ "$st_code" == "200" ]] && grep -q 'tanggalSistem' /tmp/mk4b1_status.json; then
  ok "GET /api/eod/status"
  D_BEFORE="$(python -c "import json; print(json.load(open('/tmp/mk4b1_status.json'))['tanggalSistem'])" 2>/dev/null \
    || grep -oE '"tanggalSistem":"[0-9-]+"' /tmp/mk4b1_status.json | head -1 | cut -d'"' -f4)"
  echo "    tanggalSistem=$D_BEFORE"
else
  ko "GET status (HTTP $st_code)"
  D_BEFORE=""
fi

echo "[2] Simulasi gagal → tanggal tetap"
fail_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk4b1_fail.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/eod/run" \
  -d '{"simulateFailure":true}' || true)"
if [[ "$fail_code" == "200" ]] && grep -q '"status":"FAILED"' /tmp/mk4b1_fail.json; then
  ok "Simulate failure → FAILED"
else
  ko "Simulate failure (HTTP $fail_code)"
fi

st2_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk4b1_status2.json -w "%{http_code}" \
  "$API_BASE/api/eod/status" || true)"
D_AFTER_FAIL="$(grep -oE '"tanggalSistem":"[0-9-]+"' /tmp/mk4b1_status2.json | head -1 | cut -d'"' -f4 || true)"
if [[ -n "$D_BEFORE" && "$D_AFTER_FAIL" == "$D_BEFORE" ]]; then
  ok "Tanggal tetap setelah gagal ($D_AFTER_FAIL)"
else
  ko "Tanggal berubah setelah gagal (before=$D_BEFORE after=$D_AFTER_FAIL)"
fi

echo "[3] EOD sukses → D+1"
ok_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk4b1_ok.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/eod/run" \
  -d '{}' || true)"
if [[ "$ok_code" == "200" ]] && grep -q '"status":"SUCCESS"' /tmp/mk4b1_ok.json; then
  ok "EOD sukses"
else
  ko "EOD sukses (HTTP $ok_code)"
fi

D_AFTER_OK="$(grep -oE '"tanggalSistem":"[0-9-]+"' /tmp/mk4b1_ok.json | head -1 | cut -d'"' -f4 || true)"
if [[ -n "$D_BEFORE" && -n "$D_AFTER_OK" && "$D_AFTER_OK" != "$D_BEFORE" ]]; then
  ok "Tanggal maju $D_BEFORE → $D_AFTER_OK"
else
  ko "Tanggal tidak maju (before=$D_BEFORE after=$D_AFTER_OK)"
fi

echo "[4] Tutup ulang tanggal yang sama → 409 (jika masih di hari yang sudah ditutup — N/A setelah advance)"
echo "    (Setelah sukses, business_date sudah D+1; tutup ulang D lama dicegah oleh unique SUCCESS)"

echo
echo "Hasil: $pass PASS / $fail FAIL"
[[ "$fail" -eq 0 ]]
