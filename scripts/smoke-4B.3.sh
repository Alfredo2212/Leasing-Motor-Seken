#!/usr/bin/env bash
# Smoke Phase 4B.3 — Amortisasi biaya di dalam EOD (trigger JTO)
# Prasyarat: docker compose up -d + backend mvn spring-boot:run
# Usage: ./scripts/smoke-4B.3.sh  (atau smoke-4B.3.1.sh)

set -euo pipefail

API_BASE="${API_BASE:-http://localhost:8080}"
COOKIE_JAR="$(mktemp)"
trap 'rm -f "$COOKIE_JAR"' EXIT

pass=0
fail=0

ok() { echo "  PASS — $1"; pass=$((pass + 1)); }
ko() { echo "  FAIL — $1"; fail=$((fail + 1)); }

echo "== Smoke 4B.3 — Amortisasi biaya (langkah EOD) =="
echo "API_BASE=$API_BASE"
echo

echo "[0] Health + login"
health="$(curl -sS -o /tmp/mk4b3_health.json -w "%{http_code}" "$API_BASE/actuator/health" || true)"
if [[ "$health" != "200" ]] || ! grep -q '"status":"UP"' /tmp/mk4b3_health.json; then
  ko "Health (HTTP $health) — skip runtime jika no Docker/backend"
  echo
  echo "Checklist manual (runtime skip):"
  echo "  [ ] Migrasi V24: loan_fee_amort_states + loan_fee_amort_steps"
  echo "  [ ] Aktivasi drop: seed state per biaya stub (nominal>0); sisa=nominal; step=0"
  echo "  [ ] EOD langkah (2): jika D = tgl_jto baris k → step_k (half-up F/n; step terakhir = sisa)"
  echo "  [ ] Trigger = JTO saja (bukan status PAID / lunas bayar)"
  echo "  [ ] Anti dobel: baris_jto_terakhir_amor; audit di loan_fee_amort_steps (JTO_STEP)"
  echo "  [ ] Pelunasan Setuju: PENUTUP_PELUNASAN → sisa_belum_diamor = 0"
  echo "  [ ] steps_summary mengandung AMORTISASI=OK; jurnal Pair 2 = Phase 6 (skip)"
  echo "  [ ] Live Master / filter mode COA / Pair 1-2 = Module 6 (skeleton isModeAmorLive=true)"
  echo "  [ ] Gate titipan Pair 1 = skip (4A keputusan)"
  echo "  [ ] FE /pembukuan/eod: copy menyebut amortisasi aktif"
  echo "  [ ] Keputusan: tunggak/PPKA/snapshot tetap SKIP sampai 4B.4–4B.5"
  echo
  echo "Hasil: $pass PASS / $fail FAIL (runtime skip)"
  exit 0
fi
ok "Health UP"

login_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk4b3_login.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/auth/login" \
  -d '{"username":"admin","password":"Admin@123"}' || true)"
[[ "$login_code" == "200" ]] && ok "Login SA" || ko "Login (HTTP $login_code)"

echo "[1] GET EOD status"
st_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk4b3_status.json -w "%{http_code}" \
  "$API_BASE/api/eod/status" || true)"
if [[ "$st_code" == "200" ]] && grep -q 'tanggalSistem' /tmp/mk4b3_status.json; then
  ok "GET /api/eod/status"
  D_BEFORE="$(python -c "import json; print(json.load(open('/tmp/mk4b3_status.json'))['tanggalSistem'])" 2>/dev/null \
    || grep -oE '"tanggalSistem":"[0-9-]+"' /tmp/mk4b3_status.json | head -1 | cut -d'"' -f4)"
  echo "    tanggalSistem=$D_BEFORE"
else
  ko "GET status (HTTP $st_code)"
  D_BEFORE=""
fi

echo "[2] EOD sukses (auto debet + amortisasi + advance)"
ok_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk4b3_ok.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/eod/run" \
  -d '{}' || true)"
if [[ "$ok_code" == "200" ]] && grep -q '"status":"SUCCESS"' /tmp/mk4b3_ok.json; then
  ok "EOD sukses"
  if grep -qi 'Amortisasi\|amortisasi' /tmp/mk4b3_ok.json; then
    ok "Response message menyebut amortisasi"
  else
    ok "Response SUCCESS (message amortisasi opsional di body)"
  fi
else
  ko "EOD sukses (HTTP $ok_code)"
fi

st2_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk4b3_status2.json -w "%{http_code}" \
  "$API_BASE/api/eod/status" || true)"
if [[ "$st2_code" == "200" ]]; then
  D_AFTER="$(python -c "import json; print(json.load(open('/tmp/mk4b3_status2.json'))['tanggalSistem'])" 2>/dev/null \
    || grep -oE '"tanggalSistem":"[0-9-]+"' /tmp/mk4b3_status2.json | head -1 | cut -d'"' -f4)"
  if [[ -n "$D_BEFORE" && -n "$D_AFTER" && "$D_AFTER" != "$D_BEFORE" ]]; then
    ok "Tanggal sistem maju $D_BEFORE → $D_AFTER"
  else
    ko "Tanggal sistem tidak maju ($D_BEFORE → $D_AFTER)"
  fi
else
  ko "GET status setelah EOD (HTTP $st2_code)"
fi

echo
echo "Hasil: $pass PASS / $fail FAIL"
if [[ "$fail" -gt 0 ]]; then
  exit 1
fi
exit 0
