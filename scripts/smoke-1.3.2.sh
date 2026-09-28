#!/usr/bin/env bash
# Smoke Phase 1.3.2 — HAK OTORISASI + Limit User
# Prasyarat: docker compose + backend (sama 1.2.1). Docker DB assert boleh SKIP.
# Usage: chmod +x scripts/smoke-1.3.2.sh && ./scripts/smoke-1.3.2.sh

set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
API_BASE="${API_BASE:-http://localhost:8080}"
COOKIE_JAR="$(mktemp)"
trap 'rm -f "$COOKIE_JAR"' EXIT

pass=0
fail=0

ok() { echo "  PASS — $1"; pass=$((pass + 1)); }
ko() { echo "  FAIL — $1"; fail=$((fail + 1)); }

echo "== Smoke 1.3.2 — HAK OTORISASI + Limit User =="
echo "API_BASE=$API_BASE"
echo

echo "[0] Health"
health="$(curl -sS -o /tmp/mk132_health.json -w "%{http_code}" "$API_BASE/actuator/health" || true)"
if [[ "$health" == "200" ]]; then ok "Health UP"; else ko "Health HTTP $health"; fi

echo "[1] Login SA"
login_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk132_login.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/auth/login" \
  -d '{"username":"admin","password":"Admin@123"}' || true)"
if [[ "$login_code" == "200" ]]; then ok "Login SA"; else ko "Login SA HTTP $login_code"; fi

echo "[2] /api/me — SA punya 4 HAK"
me_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk132_me.json -w "%{http_code}" "$API_BASE/api/me" || true)"
if [[ "$me_code" == "200" ]] \
  && grep -q 'DROPPING_KREDIT' /tmp/mk132_me.json \
  && grep -q 'OTOR_TELLER' /tmp/mk132_me.json \
  && grep -q 'OTOR_REVERSAL' /tmp/mk132_me.json \
  && grep -q 'OTOR_PELUNASAN_DIPERCEPAT' /tmp/mk132_me.json; then
  ok "SA punya semua 4 HAK di /api/me"
else
  ko "/api/me HAK SA (HTTP $me_code). Body: $(cat /tmp/mk132_me.json 2>/dev/null || true)"
fi

echo "[3] Set limit_teller + limit_reversal pada SA"
ADMIN_ID="$(grep -o '"id":[0-9]*' /tmp/mk132_me.json | head -1 | cut -d: -f2 || true)"
lim_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk132_lim.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X PUT "$API_BASE/api/users/${ADMIN_ID:-0}/limits" \
  -d '{"limitTeller":1500000,"limitReversal":500000}' || true)"
me2_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk132_me2.json -w "%{http_code}" "$API_BASE/api/me" || true)"
if [[ "$lim_code" == "200" ]] && [[ "$me2_code" == "200" ]] \
  && grep -q '1500000' /tmp/mk132_me2.json \
  && grep -q '500000' /tmp/mk132_me2.json; then
  ok "Limit tersimpan & terbaca di /api/me"
else
  ko "Limit (put=$lim_code me=$me2_code). Body: $(cat /tmp/mk132_me2.json 2>/dev/null || true)"
fi

echo "[4] User tanpa HAK tetap bisa punya menu (tiga sumbu terpisah)"
UNAME="uji132_$(date +%s)"
create_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk132_create.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/users" \
  -d "{\"username\":\"$UNAME\",\"password\":\"Uji@1234\",\"fullName\":\"User Uji 132\",\"active\":true,\"menuCodes\":[\"TELLER_SETORAN\"]}" || true)"
USER_ID="$(grep -o '"id":[0-9]*' /tmp/mk132_create.json | head -1 | cut -d: -f2 || true)"
# pastikan HAK kosong
hak_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk132_hak.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X PUT "$API_BASE/api/users/${USER_ID:-0}/hak" \
  -d '{"hakCodes":[]}' || true)"
get_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk132_get.json -w "%{http_code}" \
  "$API_BASE/api/users/${USER_ID:-0}" || true)"
if [[ "$create_code" == "201" ]] && [[ "$hak_code" == "200" ]] && [[ "$get_code" == "200" ]] \
  && grep -q 'TELLER_SETORAN' /tmp/mk132_get.json \
  && ! grep -q 'OTOR_TELLER' /tmp/mk132_get.json; then
  ok "Menu tanpa HAK OK (sumbu terpisah)"
else
  ko "Pemisahan menu/HAK (create=$create_code hak=$hak_code get=$get_code)"
fi

echo "[5] DB seed HAK SA (docker opsional)"
if command -v docker >/dev/null 2>&1; then
  hak_count="$(
    docker compose -f "$ROOT_DIR/docker-compose.yml" exec -T db \
      psql -U motokredit -d motokredit -Atc \
      "SELECT COUNT(*) FROM user_hak_otorisasi uh JOIN users u ON u.id=uh.user_id WHERE u.username='admin';" 2>/dev/null || true
  )"
  fly_out="$(
    docker compose -f "$ROOT_DIR/docker-compose.yml" exec -T db \
      psql -U motokredit -d motokredit -Atc \
      "SELECT version FROM flyway_schema_history WHERE version='4' AND success;" 2>/dev/null || true
  )"
  if [[ "$fly_out" == "4" ]] && [[ "${hak_count:-0}" -ge 4 ]]; then
    ok "Flyway V4 + SA HAK count=$hak_count"
  else
    ko "Flyway V4 / HAK seed (fly='$fly_out' count='$hak_count')"
  fi
else
  echo "  SKIP — docker tidak ada di PATH"
fi

echo
echo "Checklist manual UI 1.3.2:"
echo "  [ ] Tab HAK OTORISASI di form User — centang 4 jenis, simpan, reload tetap"
echo "  [ ] Tab Limit User — isi/kosongkan limit_teller & limit_reversal, simpan, reload tetap"
echo "  [ ] User bisa punya menu Teller tanpa HAK OTOR_TELLER"
echo
echo "== Ringkasan Smoke 1.3.2: PASS=$pass FAIL=$fail =="
if [[ "$fail" -gt 0 ]]; then exit 1; fi
exit 0
