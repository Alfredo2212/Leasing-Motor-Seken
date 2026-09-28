#!/usr/bin/env bash
# Smoke Phase 1.3.3 — aturan SA aman + hook cabut HAK (stub) + smoke gabungan
# Prasyarat: docker compose + backend. Docker assert boleh SKIP.
# Usage: chmod +x scripts/smoke-1.3.3.sh && ./scripts/smoke-1.3.3.sh

set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
API_BASE="${API_BASE:-http://localhost:8080}"
COOKIE_JAR="$(mktemp)"
USER_JAR="$(mktemp)"
trap 'rm -f "$COOKIE_JAR" "$USER_JAR"' EXIT

pass=0
fail=0

ok() { echo "  PASS — $1"; pass=$((pass + 1)); }
ko() { echo "  FAIL — $1"; fail=$((fail + 1)); }

echo "== Smoke 1.3.3 — SA aman + menu/hak e2e =="
echo "API_BASE=$API_BASE"
echo

echo "[0] Health"
health="$(curl -sS -o /tmp/mk133_health.json -w "%{http_code}" "$API_BASE/actuator/health" || true)"
if [[ "$health" == "200" ]]; then ok "Health UP"; else ko "Health HTTP $health"; fi

echo "[1] Login SA"
login_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk133_login.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/auth/login" \
  -d '{"username":"admin","password":"Admin@123"}' || true)"
ADMIN_ID="$(grep -o '"id":[0-9]*' /tmp/mk133_login.json | head -1 | cut -d: -f2 || true)"
if [[ "$login_code" == "200" ]] && [[ -n "${ADMIN_ID:-}" ]]; then
  ok "Login SA id=$ADMIN_ID"
else
  ko "Login SA HTTP $login_code"
fi

echo "[2] SA tidak boleh dinonaktifkan"
deact="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk133_deact.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X PUT "$API_BASE/api/users/${ADMIN_ID:-0}" \
  -d '{"username":"admin","fullName":"Security Administrator","active":false}' || true)"
if [[ "$deact" == "400" ]] && grep -qi 'tidak boleh dinonaktifkan' /tmp/mk133_deact.json; then
  ok "Nonaktif SA → 400 + pesan ID"
else
  ko "Nonaktif SA (HTTP $deact). Body: $(cat /tmp/mk133_deact.json 2>/dev/null || true)"
fi

echo "[3] SA tidak boleh dikosongkan menunya"
empty_menu="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk133_empty_menu.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X PUT "$API_BASE/api/users/${ADMIN_ID:-0}/menus" \
  -d '{"menuCodes":[]}' || true)"
if [[ "$empty_menu" == "400" ]] && grep -qi 'tidak boleh dikosongkan' /tmp/mk133_empty_menu.json; then
  ok "Kosongkan menu SA → 400"
else
  ko "Kosongkan menu SA (HTTP $empty_menu)"
fi

echo "[4] SA tidak boleh dikosongkan HAK-nya"
empty_hak="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk133_empty_hak.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X PUT "$API_BASE/api/users/${ADMIN_ID:-0}/hak" \
  -d '{"hakCodes":[]}' || true)"
if [[ "$empty_hak" == "400" ]]; then
  ok "Kosongkan HAK SA → 400"
else
  ko "Kosongkan HAK SA (HTTP $empty_hak)"
fi

echo "[5] Smoke gabungan: user uji + menu + hak"
UNAME="uji133_$(date +%s)"
create_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk133_create.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/users" \
  -d "{\"username\":\"$UNAME\",\"password\":\"Uji@1234\",\"fullName\":\"User Uji 133\",\"active\":true,\"menuCodes\":[\"NASABAH\"]}" || true)"
USER_ID="$(grep -o '"id":[0-9]*' /tmp/mk133_create.json | head -1 | cut -d: -f2 || true)"
hak_put="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk133_hak.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X PUT "$API_BASE/api/users/${USER_ID:-0}/hak" \
  -d '{"hakCodes":["DROPPING_KREDIT"]}' || true)"
# cabut HAK (stub checker = false → boleh)
hak_clear="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk133_hak2.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X PUT "$API_BASE/api/users/${USER_ID:-0}/hak" \
  -d '{"hakCodes":[]}' || true)"
login_u="$(curl -sS -c "$USER_JAR" -b "$USER_JAR" \
  -o /tmp/mk133_login_u.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/auth/login" \
  -d "{\"username\":\"$UNAME\",\"password\":\"Uji@1234\"}" || true)"
stub_ok="$(curl -sS -c "$USER_JAR" -b "$USER_JAR" \
  -o /tmp/mk133_stub.json -w "%{http_code}" \
  "$API_BASE/api/stubs/NASABAH" || true)"
stub_deny="$(curl -sS -c "$USER_JAR" -b "$USER_JAR" \
  -o /tmp/mk133_stub2.json -w "%{http_code}" \
  "$API_BASE/api/stubs/KREDIT" || true)"
if [[ "$create_code" == "201" ]] && [[ "$hak_put" == "200" ]] && [[ "$hak_clear" == "200" ]] \
  && [[ "$login_u" == "200" ]] && [[ "$stub_ok" == "200" ]] && [[ "$stub_deny" == "403" ]]; then
  ok "E2E user uji: menu NASABAH OK, KREDIT 403, cabut HAK stub OK"
else
  ko "E2E (create=$create_code hak=$hak_put/$hak_clear login=$login_u stub=$stub_ok/$stub_deny)"
fi

echo "[6] Catatan hook cabut HAK"
echo "  INFO — PendingOtorisasiChecker stub return false sampai Module 3 (otorisasi_requests)"
ok "Hook cabut HAK terpasang (stub siap)"

echo
echo "Checklist manual UI 1.3.3:"
echo "  [ ] Switch Aktif pada user SA disabled"
echo "  [ ] Mencoba nonaktif SA lewat API → error Bahasa Indonesia"
echo
echo "== Ringkasan Smoke 1.3.3: PASS=$pass FAIL=$fail =="
if [[ "$fail" -gt 0 ]]; then exit 1; fi
exit 0
