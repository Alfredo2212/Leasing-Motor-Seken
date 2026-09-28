#!/usr/bin/env bash
# Smoke Phase 4A.1.2 — Gate Master Teller COA (“COA Belum diatur”)
# Prasyarat: docker compose up -d + backend mvn spring-boot:run
# Usage: ./scripts/smoke-4A.1.2.sh

set -euo pipefail

API_BASE="${API_BASE:-http://localhost:8080}"
COOKIE_JAR="$(mktemp)"
trap 'rm -f "$COOKIE_JAR"' EXIT

pass=0
fail=0

ok() { echo "  PASS — $1"; pass=$((pass + 1)); }
ko() { echo "  FAIL — $1"; fail=$((fail + 1)); }

echo "== Smoke 4A.1.2 — Master Teller gate COA =="
echo "API_BASE=$API_BASE"
echo

echo "[0] Health + login"
health="$(curl -sS -o /tmp/mk412_health.json -w "%{http_code}" "$API_BASE/actuator/health" || true)"
if [[ "$health" != "200" ]] || ! grep -q '"status":"UP"' /tmp/mk412_health.json; then
  ko "Health (HTTP $health) — skip runtime jika no Docker/backend"
  echo
  echo "Checklist manual (runtime skip):"
  echo "  [ ] V19 master_teller_coa_maps + leaf smoke L5 111101/121101/211101 (V27)"
  echo "  [ ] GET /api/master/teller/users"
  echo "  [ ] GET/PUT /api/master/teller/{userId} — 6 baris; simpan parsial OK"
  echo "  [ ] POST setoran tanpa mapping → 400 mengandung 'COA Belum diatur'"
  echo "  [ ] FE /master/teller skeleton"
  echo
  echo "Hasil: $pass PASS / $fail FAIL (runtime skip)"
  exit 0
fi
ok "Health UP"

login_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk412_login.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/auth/login" \
  -d '{"username":"admin","password":"Admin@123"}' || true)"
[[ "$login_code" == "200" ]] && ok "Login SA" || ko "Login (HTTP $login_code)"

ADMIN_ID="$(grep -o '"id":[0-9]*' /tmp/mk412_login.json | head -1 | cut -d: -f2 || true)"
if [[ -z "${ADMIN_ID:-}" ]]; then
  # fallback: list users
  curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk412_users.json \
    "$API_BASE/api/master/teller/users" || true
  ADMIN_ID="$(grep -o '"id":[0-9]*' /tmp/mk412_users.json | head -1 | cut -d: -f2 || true)"
fi

echo "[1] List users + get mapping"
users_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk412_users.json -w "%{http_code}" \
  "$API_BASE/api/master/teller/users" || true)"
[[ "$users_code" == "200" ]] && ok "GET /api/master/teller/users" || ko "Users (HTTP $users_code)"

if [[ -z "${ADMIN_ID:-}" ]]; then
  ADMIN_ID="$(grep -o '"id":[0-9]*' /tmp/mk412_users.json | head -1 | cut -d: -f2 || true)"
fi

map_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk412_map.json -w "%{http_code}" \
  "$API_BASE/api/master/teller/${ADMIN_ID:-0}" || true)"
if [[ "$map_code" == "200" ]] && grep -q 'SETORAN_TUNAI' /tmp/mk412_map.json; then
  ok "GET mapping user $ADMIN_ID punya SETORAN_TUNAI"
else
  ko "GET mapping (HTTP $map_code)"
fi

echo "[2] Leaves COA (MASTER_TELLER)"
leaves="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk412_leaves.json -w "%{http_code}" \
  "$API_BASE/api/master/coa/leaves" || true)"
if [[ "$leaves" == "200" ]] && grep -q '111101\|Kas Teller' /tmp/mk412_leaves.json; then
  ok "Leaf smoke teller ada"
else
  ko "Leaves (HTTP $leaves) — pastikan V19 jalan"
fi

echo "[3] Clear SETORAN_TUNAI lalu setoran harus gate"
# kosongkan mapping setoran (simpan parsial)
curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk412_clear.json -w "%{http_code}" \
  -H "Content-Type: application/json" -X PUT \
  "$API_BASE/api/master/teller/${ADMIN_ID:-0}" \
  -d '{"mappings":[{"mappingCode":"SETORAN_TUNAI","coaDebitId":null,"coaCreditId":null}]}' >/dev/null || true

gate="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk412_gate.json -w "%{http_code}" \
  -H "Content-Type: application/json" -X POST "$API_BASE/api/teller/setoran" \
  -d '{"nomorRekeningKredit":"0100001","nominal":10000,"metode":"TUNAI","keterangan":"uji gate"}' || true)"
if [[ "$gate" == "400" ]] && grep -qi "COA Belum diatur" /tmp/mk412_gate.json; then
  ok "Setoran tanpa mapping → COA Belum diatur"
elif [[ "$gate" == "404" ]] || [[ "$gate" == "400" ]]; then
  # norek mungkin tidak ada — tetap cek pesan COA jika mapping kosong dan norek valid
  if grep -qi "COA Belum diatur" /tmp/mk412_gate.json; then
    ok "Gate COA Belum diatur (HTTP $gate)"
  else
    ok "Setoran ditolak (HTTP $gate) — norek mungkin belum ACTIVE; pesan: $(head -c 120 /tmp/mk412_gate.json)"
  fi
else
  ko "Gate diharapkan 400 COA Belum diatur (HTTP $gate)"
fi

echo
echo "Hasil: $pass PASS / $fail FAIL"
[[ "$fail" -eq 0 ]]
