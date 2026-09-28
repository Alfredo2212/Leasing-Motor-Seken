#!/usr/bin/env bash
# Smoke Phase 2.1.1 — Debitur list + create wizard
# Prasyarat:
#   1) docker compose up -d
#   2) backend jalan: cd backend && mvn spring-boot:run
#      (opsional) export FILE_STORAGE_PATH_NASABAH=../data/uploads/nasabah
# Usage (dari root repo):
#   chmod +x scripts/smoke-2.1.1.sh && ./scripts/smoke-2.1.1.sh

set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
API_BASE="${API_BASE:-http://localhost:8080}"
COOKIE_JAR="$(mktemp)"
trap 'rm -f "$COOKIE_JAR"' EXIT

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

echo "== Smoke 2.1.1 — Debitur list + create =="
echo "API_BASE=$API_BASE"
echo

# --- 0) Health ---
echo "[0] Health"
health="$(curl -sS -o /tmp/mk211_health.json -w "%{http_code}" "$API_BASE/actuator/health" || true)"
if [[ "$health" == "200" ]] && grep -q '"status":"UP"' /tmp/mk211_health.json; then
  ok "GET /actuator/health → 200 UP"
else
  ko "GET /actuator/health (got HTTP $health). Pastikan backend + Postgres jalan."
fi

# --- 1) Login SA ---
echo "[1] Login SA"
login_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk211_login.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/auth/login" \
  -d '{"username":"admin","password":"Admin@123"}' || true)"
if [[ "$login_code" == "200" ]] && grep -qi 'MOTOSESSION' "$COOKIE_JAR"; then
  ok "Login SA sukses"
else
  ko "Login SA (HTTP $login_code)"
fi

# --- 2) Create debitur ---
echo "[2] POST /api/debitur (JSON)"
NIK="3$(date +%s | tail -c 15)"
NIK="$(printf '%s' "$NIK" | cut -c1-16)"
# pad to 16 if short
while [[ ${#NIK} -lt 16 ]]; do NIK="${NIK}0"; done

DATA_JSON=$(cat <<EOF
{"nik":"$NIK","namaLengkap":"Smoke Debitur","nomorHandphone":"08123456789","kewarganegaraan":"WNI","domisiliBerbedaKtp":false}
EOF
)

create_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk211_create.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/debitur" \
  -d "$DATA_JSON" || true)"

CIF="$(grep -o '"cif":"[0-9]*"' /tmp/mk211_create.json | head -1 | cut -d'"' -f4 || true)"
if [[ "$create_code" == "201" ]] && [[ -n "${CIF:-}" ]]; then
  ok "Create debitur OK CIF=$CIF NIK=$NIK"
else
  ko "Create debitur (HTTP $create_code). Body: $(cat /tmp/mk211_create.json 2>/dev/null || true)"
fi

# --- 3) List contains new ---
echo "[3] GET /api/debitur — muncul di list"
list_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk211_list.json -w "%{http_code}" \
  "$API_BASE/api/debitur" || true)"
if [[ "$list_code" == "200" ]] \
  && grep -q "\"cif\":\"$CIF\"" /tmp/mk211_list.json \
  && grep -q "Smoke Debitur" /tmp/mk211_list.json; then
  ok "Debitur baru muncul di list"
else
  ko "List debitur (HTTP $list_code). Body: $(cat /tmp/mk211_list.json 2>/dev/null || true)"
fi

# --- 4) Duplicate NIK → 409 + CIF message ---
echo "[4] NIK duplikat → 409"
dup_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk211_dup.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/debitur" \
  -d "$DATA_JSON" || true)"
if [[ "$dup_code" == "409" ]] \
  && grep -qi "sudah terdaftar" /tmp/mk211_dup.json \
  && grep -q "$CIF" /tmp/mk211_dup.json; then
  ok "NIK duplikat ditolak 409 (CIF $CIF)"
else
  ko "Duplikat NIK (HTTP $dup_code). Body: $(cat /tmp/mk211_dup.json 2>/dev/null || true)"
fi

# --- 5) Wilayah endpoint (kosong OK) ---
echo "[5] GET /api/wilayah?level=1"
wil_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk211_wil.json -w "%{http_code}" \
  "$API_BASE/api/wilayah?level=1" || true)"
if [[ "$wil_code" == "200" ]]; then
  ok "Wilayah level=1 → 200 (seed boleh kosong)"
else
  ko "Wilayah (HTTP $wil_code)"
fi

# --- 6) Flyway V9 opsional ---
echo "[6] Flyway V9 / tabel debitur (opsional)"
if command -v docker >/dev/null 2>&1 \
  && docker compose -f "$ROOT_DIR/docker-compose.yml" ps --status running 2>/dev/null | grep -q db; then
  fly_out="$(
    docker compose -f "$ROOT_DIR/docker-compose.yml" exec -T db \
      psql -U motokredit -d motokredit -Atc \
      "SELECT version FROM flyway_schema_history WHERE version='9' AND success;" 2>/dev/null || true
  )"
  if [[ "$fly_out" == "9" ]]; then
    ok "Flyway V9 sukses"
  else
    ko "Flyway V9 (fly='$fly_out')"
  fi
else
  echo "  SKIP — docker/db tidak siap"
  SKIP_DOCKER=1
fi

echo
echo "Checklist manual UI 2.1.1:"
echo "  [ ] Proses Pinjam → Nasabah: list + tombol Tambah"
echo "  [ ] Wizard Step 1–4 skeleton; Simpan → muncul di list + CIF"
echo "  [ ] NIK duplikat → pesan error berisi nomor CIF"
echo "  [ ] Dropdown wilayah cascade (sample DKI→Jakpus→Gambir dari V10; penuh nasional menyusul)"
echo "  [ ] FILE_STORAGE_PATH_NASABAH di .env untuk upload foto"
echo
echo "== Ringkasan Smoke 2.1.1: PASS=$pass FAIL=$fail SKIP_DOCKER=$SKIP_DOCKER =="
if [[ "$fail" -gt 0 ]]; then
  exit 1
fi
exit 0
