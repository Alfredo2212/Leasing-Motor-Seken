#!/usr/bin/env bash
# Smoke Phase 1.3.1 — User CRUD + Aktifkan Menu + gate menu
# Prasyarat (Mac/Linux atau Git Bash):
#   1) docker compose up -d
#   2) backend jalan: cd backend && mvn spring-boot:run
# Usage (dari root repo):
#   chmod +x scripts/smoke-1.3.1.sh && ./scripts/smoke-1.3.1.sh
#
# Catatan: Runtime Docker boleh SKIP jika env belum siap — assert API tetap dijalankan.

set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
API_BASE="${API_BASE:-http://localhost:8080}"
COOKIE_JAR="$(mktemp)"
USER_JAR="$(mktemp)"
trap 'rm -f "$COOKIE_JAR" "$USER_JAR"' EXIT

pass=0
fail=0
SKIP_DOCKER=0

ok() {
  echo "  PASS — $1"
  pass=$((pass + 1))
}

ko() {
  echo "  FAIL — $1"
  fail=$((fail + 1))
}

echo "== Smoke 1.3.1 — User CRUD + Aktifkan Menu =="
echo "API_BASE=$API_BASE"
echo

# --- 0) Health ---
echo "[0] Health"
health="$(curl -sS -o /tmp/mk131_health.json -w "%{http_code}" "$API_BASE/actuator/health" || true)"
if [[ "$health" == "200" ]] && grep -q '"status":"UP"' /tmp/mk131_health.json; then
  ok "GET /actuator/health → 200 UP"
else
  ko "GET /actuator/health (got HTTP $health). Pastikan backend + Postgres jalan."
fi

# --- 1) Login SA ---
echo "[1] Login SA admin"
login_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk131_login.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/auth/login" \
  -d '{"username":"admin","password":"Admin@123"}' || true)"
if [[ "$login_code" == "200" ]] && grep -qi 'MOTOSESSION' "$COOKIE_JAR"; then
  ok "Login SA OK"
else
  ko "Login SA (HTTP $login_code)"
fi

# --- 2) /api/me menus (SA = semua assignable) ---
echo "[2] GET /api/me menus SA"
me_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk131_me.json -w "%{http_code}" \
  "$API_BASE/api/me" || true)"
if [[ "$me_code" == "200" ]] \
  && grep -q '"username":"admin"' /tmp/mk131_me.json \
  && grep -q 'SETTING_USER' /tmp/mk131_me.json \
  && grep -q 'TELLER_SETORAN' /tmp/mk131_me.json \
  && grep -q 'MASTER_COA' /tmp/mk131_me.json; then
  ok "/api/me SA punya menu Setting/Master/Teller"
else
  ko "/api/me menus SA (HTTP $me_code). Body: $(cat /tmp/mk131_me.json 2>/dev/null || true)"
fi

# --- 3) Stub gate SA boleh buka ---
echo "[3] Stub gate SA → MASTER_PUSAT"
stub_sa="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk131_stub_sa.json -w "%{http_code}" \
  "$API_BASE/api/stubs/MASTER_PUSAT" || true)"
if [[ "$stub_sa" == "200" ]]; then
  ok "SA akses stub MASTER_PUSAT → 200"
else
  ko "SA stub MASTER_PUSAT (HTTP $stub_sa)"
fi

# --- 4) Buat user non-SA tanpa menu ---
echo "[4] Create user uji tanpa menu"
UNAME="uji131_$(date +%s)"
create_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk131_create.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/users" \
  -d "{\"username\":\"$UNAME\",\"password\":\"Uji@1234\",\"fullName\":\"User Uji 131\",\"active\":true,\"menuCodes\":[]}" || true)"
USER_ID="$(grep -o '"id":[0-9]*' /tmp/mk131_create.json | head -1 | cut -d: -f2 || true)"
if [[ "$create_code" == "201" ]] && [[ -n "${USER_ID:-}" ]]; then
  ok "Create user $UNAME id=$USER_ID"
else
  ko "Create user (HTTP $create_code). Body: $(cat /tmp/mk131_create.json 2>/dev/null || true)"
fi

# --- 5) User tanpa menu → stub 403 ---
echo "[5] Login user uji → stub MASTER_PUSAT harus 403"
login_u="$(curl -sS -c "$USER_JAR" -b "$USER_JAR" \
  -o /tmp/mk131_login_u.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/auth/login" \
  -d "{\"username\":\"$UNAME\",\"password\":\"Uji@1234\"}" || true)"
stub_deny="$(curl -sS -c "$USER_JAR" -b "$USER_JAR" \
  -o /tmp/mk131_stub_deny.json -w "%{http_code}" \
  "$API_BASE/api/stubs/MASTER_PUSAT" || true)"
if [[ "$login_u" == "200" ]] && [[ "$stub_deny" == "403" ]] \
  && grep -qi 'tidak memiliki akses' /tmp/mk131_stub_deny.json; then
  ok "Tanpa menu MASTER_PUSAT → 403 + pesan ID"
else
  ko "Gate tanpa menu (login=$login_u stub=$stub_deny). Body: $(cat /tmp/mk131_stub_deny.json 2>/dev/null || true)"
fi

# --- 6) Assign menu → bisa buka ---
echo "[6] Assign MASTER_PUSAT ke user uji"
assign_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk131_assign.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X PUT "$API_BASE/api/users/${USER_ID:-0}/menus" \
  -d '{"menuCodes":["MASTER_PUSAT"]}' || true)"
# re-login agar /api/me segar (gate stub baca DB, tidak perlu re-login; tetap cek stub)
stub_ok="$(curl -sS -c "$USER_JAR" -b "$USER_JAR" \
  -o /tmp/mk131_stub_ok.json -w "%{http_code}" \
  "$API_BASE/api/stubs/MASTER_PUSAT" || true)"
if [[ "$assign_code" == "200" ]] && [[ "$stub_ok" == "200" ]]; then
  ok "Setelah assign menu → stub 200"
else
  ko "Assign/buka menu (assign=$assign_code stub=$stub_ok)"
fi

# --- 7) User tanpa SETTING_USER tidak boleh list users ---
echo "[7] User uji tanpa SETTING_USER → GET /api/users 403"
users_deny="$(curl -sS -c "$USER_JAR" -b "$USER_JAR" \
  -o /tmp/mk131_users_deny.json -w "%{http_code}" \
  "$API_BASE/api/users" || true)"
if [[ "$users_deny" == "403" ]]; then
  ok "Kelola user ditolak tanpa SETTING_USER"
else
  ko "GET /api/users harus 403 (got HTTP $users_deny)"
fi

# --- 8) DB seed menus SA (opsional docker) ---
echo "[8] DB seed user_menus SA (docker opsional)"
if command -v docker >/dev/null 2>&1; then
  menu_count="$(
    docker compose -f "$ROOT_DIR/docker-compose.yml" exec -T db \
      psql -U motokredit -d motokredit -Atc \
      "SELECT COUNT(*) FROM user_menus um JOIN users u ON u.id=um.user_id WHERE u.username='admin';" 2>/dev/null || true
  )"
  fly_out="$(
    docker compose -f "$ROOT_DIR/docker-compose.yml" exec -T db \
      psql -U motokredit -d motokredit -Atc \
      "SELECT version FROM flyway_schema_history WHERE version='3' AND success;" 2>/dev/null || true
  )"
  if [[ "$fly_out" == "3" ]] && [[ "${menu_count:-0}" -ge 20 ]]; then
    ok "Flyway V3 + SA menus count=$menu_count"
  else
    ko "Flyway V3 / seed menus (fly='$fly_out' count='$menu_count')"
  fi
else
  echo "  SKIP — docker tidak ada di PATH (jalankan di mesin dengan Compose)"
  SKIP_DOCKER=1
fi

echo
echo "Checklist manual UI 1.3.1:"
echo "  [ ] SA login → sidebar Setting/Master/Teller stub relevan terlihat"
echo "  [ ] Setting → User: list + tambah/edit + checklist Aktifkan Menu"
echo "  [ ] User tanpa menu X: sidebar hide X; URL /stub/... → pesan + redirect Dashboard"
echo "  [ ] Alias Aktifkan Menu / Limit User → tab di form User"
echo
echo "== Ringkasan Smoke 1.3.1: PASS=$pass FAIL=$fail SKIP_DOCKER=$SKIP_DOCKER =="
if [[ "$fail" -gt 0 ]]; then
  exit 1
fi
exit 0
