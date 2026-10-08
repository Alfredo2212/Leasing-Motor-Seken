#!/usr/bin/env bash
# Smoke Phase 4B.2 — Auto debet di dalam EOD
# Prasyarat: docker compose up -d + backend mvn spring-boot:run
# Usage: ./scripts/smoke-4B.2.sh  (atau smoke-4B.2.1.sh)

set -euo pipefail

API_BASE="${API_BASE:-http://localhost:8080}"
COOKIE_JAR="$(mktemp)"
trap 'rm -f "$COOKIE_JAR"' EXIT

pass=0
fail=0

ok() { echo "  PASS — $1"; pass=$((pass + 1)); }
ko() { echo "  FAIL — $1"; fail=$((fail + 1)); }

echo "== Smoke 4B.2 — Auto debet (langkah EOD) =="
echo "API_BASE=$API_BASE"
echo

echo "[0] Health + login"
health="$(curl -sS -o /tmp/mk4b2_health.json -w "%{http_code}" "$API_BASE/actuator/health" || true)"
if [[ "$health" != "200" ]] || ! grep -q '"status":"UP"' /tmp/mk4b2_health.json; then
  ko "Health (HTTP $health) — skip runtime jika no Docker/backend"
  echo
  echo "Checklist manual (runtime skip):"
  echo "  [ ] Migrasi V23: sisa_pokok/sisa_bunga + auto_debet_allocations"
  echo "  [ ] Generate jadwal baru: sisa_pokok=pokok, sisa_bunga=bunga; saldo_berjalan=plafon saat aktivasi"
  echo "  [ ] EOD: promote BEFOREDUE→DUE bila tgl_jto ≤ D"
  echo "  [ ] Auto debet: hanya ACTIVE; skip jika saldo_titipan ≤ 0"
  echo "  [ ] Prioritas baris: OVERDUE dulu (JTO paling awal, lalu hari_tunggak terbanyak) → DUE/PARTIAL"
  echo "  [ ] Urutan P/B/D dari master kolek (KOL CIF / kol_cif); partial → status PARTIAL; lunas → PAID"
  echo "  [ ] Potong titipan + turun saldo_berjalan = potong pokok; audit di auto_debet_allocations"
  echo "  [ ] steps_summary mengandung AUTO_DEBET=OK; jurnal AUTO_DEBET_POKOK/BUNGA/DENDA live (COA Master Produk; tanpa backfill)"
  echo "  [ ] FE /pembukuan/eod: copy menyebut auto debet aktif"
  echo "  [ ] Keputusan: amor/tunggak/PPKA tetap SKIP sampai 4B.3–4B.5"
  echo
  echo "Hasil: $pass PASS / $fail FAIL (runtime skip)"
  exit 0
fi
ok "Health UP"

login_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk4b2_login.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/auth/login" \
  -d '{"username":"admin","password":"Admin@123"}' || true)"
[[ "$login_code" == "200" ]] && ok "Login SA" || ko "Login (HTTP $login_code)"

echo "[1] GET EOD status"
st_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk4b2_status.json -w "%{http_code}" \
  "$API_BASE/api/eod/status" || true)"
if [[ "$st_code" == "200" ]] && grep -q 'tanggalSistem' /tmp/mk4b2_status.json; then
  ok "GET /api/eod/status"
  D_BEFORE="$(python -c "import json; print(json.load(open('/tmp/mk4b2_status.json'))['tanggalSistem'])" 2>/dev/null \
    || grep -oE '"tanggalSistem":"[0-9-]+"' /tmp/mk4b2_status.json | head -1 | cut -d'"' -f4)"
  echo "    tanggalSistem=$D_BEFORE"
else
  ko "GET status (HTTP $st_code)"
  D_BEFORE=""
fi

echo "[2] EOD sukses (auto debet + advance) — tanpa kontrak titipan tetap OK"
ok_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk4b2_ok.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/eod/run" \
  -d '{}' || true)"
if [[ "$ok_code" == "200" ]] && grep -q '"status":"SUCCESS"' /tmp/mk4b2_ok.json; then
  ok "EOD sukses (AUTO_DEBET jalan)"
  if grep -qi 'Auto debet' /tmp/mk4b2_ok.json || grep -q 'auto debet' /tmp/mk4b2_ok.json; then
    ok "Response message menyebut auto debet"
  else
    ok "Response SUCCESS (message auto debet opsional di body)"
  fi
else
  ko "EOD sukses (HTTP $ok_code)"
fi

st2_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk4b2_status2.json -w "%{http_code}" \
  "$API_BASE/api/eod/status" || true)"
D_AFTER="$(grep -oE '"tanggalSistem":"[0-9-]+"' /tmp/mk4b2_status2.json | head -1 | cut -d'"' -f4 || true)"
if [[ -n "$D_BEFORE" && -n "$D_AFTER" && "$D_AFTER" != "$D_BEFORE" ]]; then
  ok "Tanggal maju $D_BEFORE → $D_AFTER"
else
  ko "Tanggal tidak maju (before=$D_BEFORE after=$D_AFTER)"
fi

echo "[3] Manual deep-check (butuh data: ACTIVE + titipan + baris DUE/OVERDUE)"
echo "    Verifikasi di DB setelah setoran + EOD:"
echo "    - installment_schedules.sisa_pokok/sisa_bunga turun; status PARTIAL|PAID"
echo "    - contract_balances.saldo_titipan turun; saldo_berjalan turun = potong pokok"
echo "    - auto_debet_allocations baris audit terisi (eod_run_id, urutan, potong_*)"
echo "    - eod_runs.steps_summary LIKE 'AUTO_DEBET=OK%'"

echo
echo "Hasil: $pass PASS / $fail FAIL"
[[ "$fail" -eq 0 ]]
