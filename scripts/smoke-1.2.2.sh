#!/usr/bin/env bash
# Smoke Phase 1.2.2 — shell skeleton + dashboard kosong + route guard (API-level)
# Prasyarat: sama seperti 1.2.1 + frontend optional (cek manual UI)
# Usage:
#   chmod +x scripts/smoke-1.2.2.sh && ./scripts/smoke-1.2.2.sh
#
# Catatan UI (manual di browser http://localhost:5173):
#   1) Login → masuk shell (sidebar + Dashboard), bukan halaman login
#   2) Dashboard hanya welcome banner (tanpa KPI/chart/tabel)
#   3) Sidebar stub terlihat (Setting/Master/... disabled)
#   4) Keluar → kembali ke /login

set -euo pipefail

API_BASE="${API_BASE:-http://localhost:8080}"
FE_BASE="${FE_BASE:-http://localhost:5173}"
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

echo "== Smoke 1.2.2 — Shell + Dashboard =="
echo "API_BASE=$API_BASE"
echo "FE_BASE=$FE_BASE"
echo

# --- 1) Login → sesi untuk shell ---
echo "[1] Login → sesi siap untuk shell"
login_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk122_login.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/auth/login" \
  -d '{"username":"admin","password":"Admin@123"}' || true)"
if [[ "$login_code" == "200" ]] && grep -qi 'MOTOSESSION' "$COOKIE_JAR"; then
  ok "Login OK + cookie sesi"
else
  ko "Login gagal (HTTP $login_code)"
fi

# --- 2) /api/me = user login (guard backend) ---
echo "[2] Sesi aktif (/api/me)"
me_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk122_me.json -w "%{http_code}" \
  "$API_BASE/api/me" || true)"
if [[ "$me_code" == "200" ]] && grep -q '"username":"admin"' /tmp/mk122_me.json; then
  ok "Guard: user terautentikasi"
else
  ko "/api/me (HTTP $me_code)"
fi

# --- 3) Tanpa cookie → protected ditolak (belum login) ---
echo "[3] Tanpa sesi → protected ditolak"
anon_code="$(curl -sS -o /tmp/mk122_anon.json -w "%{http_code}" "$API_BASE/api/me" || true)"
if [[ "$anon_code" == "401" ]]; then
  ok "Belum login → 401"
else
  ko "Anonim harus 401 (got HTTP $anon_code)"
fi

# --- 4) Logout dari shell (API) ---
echo "[4] Logout dari shell"
logout_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk122_logout.json -w "%{http_code}" \
  -X POST "$API_BASE/api/auth/logout" || true)"
me_after="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk122_me_after.json -w "%{http_code}" \
  "$API_BASE/api/me" || true)"
if [[ "$logout_code" == "200" ]] && [[ "$me_after" == "401" ]]; then
  ok "Logout → sesi hilang (kembali ke login di FE)"
else
  ko "Logout/sesi (logout=$logout_code me=$me_after)"
fi

# --- 5) FE up (opsional) ---
echo "[5] Frontend (opsional)"
fe_code="$(curl -sS -o /dev/null -w "%{http_code}" "$FE_BASE/" || true)"
if [[ "$fe_code" == "200" ]]; then
  ok "FE http://localhost:5173 merespons 200 — cek manual shell/dashboard"
else
  echo "  SKIP — FE belum jalan (HTTP $fe_code). Jalankan: cd frontend && npm run dev"
  echo "         Lalu cek manual: login → shell/sidebar → dashboard kosong → logout → login"
fi

echo
echo "Checklist manual UI 1.2.2:"
echo "  [ ] Setelah login masuk shell (bukan form login)"
echo "  [ ] Dashboard = welcome MotoKredit saja (tanpa KPI)"
echo "  [ ] Sidebar stub terlihat (item Setting/Master disabled)"
echo "  [ ] Tombol Keluar → kembali ke halaman login"
echo
echo "== Ringkasan Smoke 1.2.2: PASS=$pass FAIL=$fail =="
if [[ "$fail" -gt 0 ]]; then
  exit 1
fi
exit 0
