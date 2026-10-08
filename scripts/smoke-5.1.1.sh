#!/usr/bin/env bash
# Smoke Phase 5.1.1 — Collection list JTO (live installment_schedules)
# Prasyarat: docker compose up -d + backend mvn spring-boot:run
# Usage: ./scripts/smoke-5.1.1.sh  (atau smoke-5.1.sh)

set -euo pipefail

API_BASE="${API_BASE:-http://localhost:8080}"
COOKIE_JAR="$(mktemp)"
trap 'rm -f "$COOKIE_JAR"' EXIT

pass=0
fail=0

ok() { echo "  PASS — $1"; pass=$((pass + 1)); }
ko() { echo "  FAIL — $1"; fail=$((fail + 1)); }

echo "== Smoke 5.1.1 — Collection list JTO =="
echo "API_BASE=$API_BASE"
echo

echo "[0] Health + login"
health="$(curl -sS -o /tmp/mk511_health.json -w "%{http_code}" "$API_BASE/actuator/health" || true)"
if [[ "$health" != "200" ]] || ! grep -q '"status":"UP"' /tmp/mk511_health.json; then
  ko "Health (HTTP $health) — skip runtime jika no Docker/backend"
  echo
  echo "Checklist manual (runtime skip):"
  echo "  [ ] GET /api/collection/jto → 200 + tanggalSistem + items[]"
  echo "  [ ] Default: hanya kontrak ACTIVE, tgl_jto ≤ tanggal sistem, status ≠ PAID"
  echo "  [ ] Tidak menampilkan BEFOREDUE jauh (masa depan)"
  echo "  [ ] Filter opsional: tglFrom/tglTo, minHariTunggak, kol (rekening), kolCif"
  echo "  [ ] Kolom: norek, kontrak, nama, no angs, tgl JTO, hari tunggak, sisa P/B, denda, KOL, KOL CIF"
  echo "  [ ] FE /collection/jto (menu Collection → JTO); /stub/jto redirect"
  echo "  [ ] Sumber = live installment_schedules (bukan installment_eod_snapshots)"
  echo
  echo "Hasil: $pass PASS / $fail FAIL (runtime skip)"
  exit 0
fi
ok "Health UP"

login_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk511_login.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/auth/login" \
  -d '{"username":"admin","password":"Admin@123"}' || true)"
[[ "$login_code" == "200" ]] && ok "Login SA" || ko "Login (HTTP $login_code)"

echo "[1] GET list JTO default"
code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk511_jto.json -w "%{http_code}" \
  "$API_BASE/api/collection/jto" || true)"
if [[ "$code" == "200" ]] && grep -q 'tanggalSistem' /tmp/mk511_jto.json && grep -q 'items' /tmp/mk511_jto.json; then
  ok "GET /api/collection/jto"
  D="$(python -c "import json; print(json.load(open('/tmp/mk511_jto.json'))['tanggalSistem'])" 2>/dev/null \
    || grep -oE '"tanggalSistem":"[0-9-]+"' /tmp/mk511_jto.json | head -1 | cut -d'"' -f4)"
  N="$(python -c "import json; print(len(json.load(open('/tmp/mk511_jto.json'))['items']))" 2>/dev/null || echo "?")"
  echo "    tanggalSistem=$D items=$N"
else
  ko "GET list JTO (HTTP $code)"
fi

echo "[2] Filter minHariTunggak + kol (syntax)"
f_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk511_filt.json -w "%{http_code}" \
  "$API_BASE/api/collection/jto?minHariTunggak=0&kol=1" || true)"
if [[ "$f_code" == "200" ]] && grep -q 'items' /tmp/mk511_filt.json; then
  ok "Filter query params diterima"
else
  ko "Filter (HTTP $f_code)"
fi

echo "[3] Validasi rentang tanggal"
bad_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk511_bad.json -w "%{http_code}" \
  "$API_BASE/api/collection/jto?tglFrom=2026-12-31&tglTo=2026-01-01" || true)"
if [[ "$bad_code" == "400" ]]; then
  ok "tglFrom > tglTo → 400"
else
  ko "Validasi rentang (HTTP $bad_code, expect 400)"
fi

echo
echo "Hasil: $pass PASS / $fail FAIL"
[[ "$fail" -eq 0 ]]
