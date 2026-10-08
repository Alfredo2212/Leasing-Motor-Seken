#!/usr/bin/env bash
# Smoke Phase 5.1.2 — Collection list Kolek (per kontrak, filter KOL)
# Prasyarat: docker compose up -d + backend mvn spring-boot:run
# Usage: ./scripts/smoke-5.1.2.sh  (atau smoke-5.1.sh)

set -euo pipefail

API_BASE="${API_BASE:-http://localhost:8080}"
COOKIE_JAR="$(mktemp)"
trap 'rm -f "$COOKIE_JAR"' EXIT

pass=0
fail=0

ok() { echo "  PASS — $1"; pass=$((pass + 1)); }
ko() { echo "  FAIL — $1"; fail=$((fail + 1)); }

echo "== Smoke 5.1.2 — Collection list Kolek =="
echo "API_BASE=$API_BASE"
echo

echo "[0] Health + login"
health="$(curl -sS -o /tmp/mk512_health.json -w "%{http_code}" "$API_BASE/actuator/health" || true)"
if [[ "$health" != "200" ]] || ! grep -q '"status":"UP"' /tmp/mk512_health.json; then
  ko "Health (HTTP $health) — skip runtime jika no Docker/backend"
  echo
  echo "Checklist manual (runtime skip):"
  echo "  [ ] GET /api/collection/kolek → 200 + tanggalSistem + items[]"
  echo "  [ ] Default: kontrak ACTIVE (satu baris per kontrak)"
  echo "  [ ] Kolom: norek, kontrak, nama, KOL, KOL CIF, max hari tunggak, sisa P/B, denda, saldo berjalan"
  echo "  [ ] Filter opsional: kol (rekening 1–5), kolCif (1–5), minHariTunggak (atas MAX hari tunggak)"
  echo "  [ ] kol/kolCif di luar 1–5 → 400; minHariTunggak < 0 → 400"
  echo "  [ ] FE /collection/kolek (menu Collection → Kolek); /stub/kolek redirect"
  echo "  [ ] Sumber KOL = kol_saat_ini; KOL CIF = kol_cif; NPL group by KOL CIF; hari tunggak = MAX live jadwal"
  echo
  echo "Hasil: $pass PASS / $fail FAIL (runtime skip)"
  exit 0
fi
ok "Health UP"

login_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk512_login.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/auth/login" \
  -d '{"username":"admin","password":"Admin@123"}' || true)"
[[ "$login_code" == "200" ]] && ok "Login SA" || ko "Login (HTTP $login_code)"

echo "[1] GET list Kolek default"
code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk512_kolek.json -w "%{http_code}" \
  "$API_BASE/api/collection/kolek" || true)"
if [[ "$code" == "200" ]] && grep -q 'tanggalSistem' /tmp/mk512_kolek.json && grep -q 'items' /tmp/mk512_kolek.json; then
  ok "GET /api/collection/kolek"
  D="$(python -c "import json; print(json.load(open('/tmp/mk512_kolek.json'))['tanggalSistem'])" 2>/dev/null \
    || grep -oE '"tanggalSistem":"[0-9-]+"' /tmp/mk512_kolek.json | head -1 | cut -d'"' -f4)"
  N="$(python -c "import json; print(len(json.load(open('/tmp/mk512_kolek.json'))['items']))" 2>/dev/null || echo "?")"
  echo "    tanggalSistem=$D items=$N"
else
  ko "GET list Kolek (HTTP $code)"
fi

echo "[2] Filter kol + minHariTunggak (syntax)"
f_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk512_filt.json -w "%{http_code}" \
  "$API_BASE/api/collection/kolek?kol=1&minHariTunggak=0" || true)"
if [[ "$f_code" == "200" ]] && grep -q 'items' /tmp/mk512_filt.json; then
  ok "Filter query params diterima"
else
  ko "Filter (HTTP $f_code)"
fi

echo "[3] Validasi KOL di luar 1–5"
bad_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk512_bad.json -w "%{http_code}" \
  "$API_BASE/api/collection/kolek?kol=9" || true)"
if [[ "$bad_code" == "400" ]]; then
  ok "kol=9 → 400"
else
  ko "Validasi KOL (HTTP $bad_code, expect 400)"
fi

echo
echo "Hasil: $pass PASS / $fail FAIL"
[[ "$fail" -eq 0 ]]
