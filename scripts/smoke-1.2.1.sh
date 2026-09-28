#!/usr/bin/env bash
# Smoke Phase 1.2.1 — session cookie login/logout + seed SA
# Prasyarat (Mac):
#   1) docker compose up -d
#   2) backend jalan: cd backend && mvn spring-boot:run
# Usage (dari root repo):
#   chmod +x scripts/smoke-1.2.1.sh && ./scripts/smoke-1.2.1.sh

set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
API_BASE="${API_BASE:-http://localhost:8080}"
COOKIE_JAR="$(mktemp)"
trap 'rm -f "$COOKIE_JAR"' EXIT

pass=0
fail=0

ok() {
  echo "  PASS — $1"
  pass=$((pass + 1))
}

ko() {
  echo "  FAIL — $1"
  fail=$((fail + 1))
}

echo "== Smoke 1.2.1 — Auth session cookie =="
echo "API_BASE=$API_BASE"
echo

# --- 0) Health ---
echo "[0] Health"
health="$(curl -sS -o /tmp/mk_health.json -w "%{http_code}" "$API_BASE/actuator/health" || true)"
if [[ "$health" == "200" ]] && grep -q '"status":"UP"' /tmp/mk_health.json; then
  ok "GET /actuator/health → 200 UP"
else
  ko "GET /actuator/health (got HTTP $health). Pastikan backend + Postgres jalan."
fi

# --- 1) Login SA ---
echo "[1] Login admin / Admin@123"
login_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk_login.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/auth/login" \
  -d '{"username":"admin","password":"Admin@123"}' || true)"

if [[ "$login_code" == "200" ]] \
  && grep -q 'Login berhasil' /tmp/mk_login.json \
  && grep -q '"username":"admin"' /tmp/mk_login.json \
  && grep -qi 'MOTOSESSION' "$COOKIE_JAR"; then
  ok "Login sukses + cookie MOTOSESSION ada"
else
  ko "Login SA (HTTP $login_code). Body: $(cat /tmp/mk_login.json 2>/dev/null || true)"
fi

# --- 2) /api/me saat sesi aktif ---
echo "[2] GET /api/me (sesi aktif)"
me_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk_me.json -w "%{http_code}" \
  "$API_BASE/api/me" || true)"
if [[ "$me_code" == "200" ]] && grep -q '"username":"admin"' /tmp/mk_me.json; then
  ok "/api/me → 200 admin"
else
  ko "/api/me sesi aktif (HTTP $me_code)"
fi

# --- 3) Password salah ---
echo "[3] Password salah"
bad_jar="$(mktemp)"
bad_code="$(curl -sS -c "$bad_jar" -b "$bad_jar" \
  -o /tmp/mk_bad.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/auth/login" \
  -d '{"username":"admin","password":"Salah@999"}' || true)"
rm -f "$bad_jar"
if [[ "$bad_code" == "401" ]] && grep -q 'Username atau password salah' /tmp/mk_bad.json; then
  ok "Password salah → 401 + pesan ID"
else
  ko "Password salah (HTTP $bad_code). Body: $(cat /tmp/mk_bad.json 2>/dev/null || true)"
fi

# --- 4) Logout ---
echo "[4] Logout"
logout_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk_logout.json -w "%{http_code}" \
  -X POST "$API_BASE/api/auth/logout" || true)"
if [[ "$logout_code" == "200" ]] && grep -q 'Logout berhasil' /tmp/mk_logout.json; then
  ok "Logout sukses"
else
  ko "Logout (HTTP $logout_code)"
fi

# --- 5) Protected ditolak setelah logout ---
echo "[5] Protected setelah logout"
me2_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk_me2.json -w "%{http_code}" \
  "$API_BASE/api/me" || true)"
if [[ "$me2_code" == "401" ]]; then
  ok "/api/me → 401 setelah logout"
else
  ko "/api/me setelah logout harus 401 (got HTTP $me2_code)"
fi

# --- 6) Seed SA di DB ---
echo "[6] Seed SA di Postgres"
if command -v docker >/dev/null 2>&1; then
  seed_out="$(
    docker compose -f "$ROOT_DIR/docker-compose.yml" exec -T db \
      psql -U motokredit -d motokredit -Atc \
      "SELECT username || '|' || is_sa::text FROM users WHERE username='admin';" 2>/dev/null || true
  )"
  if [[ "$seed_out" == "admin|t" ]] || [[ "$seed_out" == "admin|true" ]]; then
    ok "users.admin is_sa=true ada di DB"
  else
    ko "Seed SA tidak ditemukan (got: '$seed_out'). Cek Flyway V2."
  fi

  fly_out="$(
    docker compose -f "$ROOT_DIR/docker-compose.yml" exec -T db \
      psql -U motokredit -d motokredit -Atc \
      "SELECT version FROM flyway_schema_history WHERE version='2' AND success;" 2>/dev/null || true
  )"
  if [[ "$fly_out" == "2" ]]; then
    ok "Flyway V2 terpasang"
  else
    ko "Flyway V2 belum sukses (got: '$fly_out')"
  fi
else
  echo "  SKIP — docker tidak ada di PATH (jalankan di Mac dengan Compose)"
fi

echo
echo "== Ringkasan Smoke 1.2.1: PASS=$pass FAIL=$fail =="
if [[ "$fail" -gt 0 ]]; then
  exit 1
fi
exit 0
