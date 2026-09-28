#!/usr/bin/env bash
# Smoke Phase 2.1.2 — Debitur detail / edit / nonaktif
# Prasyarat: docker compose up -d + backend mvn spring-boot:run
# Usage: ./scripts/smoke-2.1.2.sh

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

echo "== Smoke 2.1.2 — Debitur detail / edit / nonaktif =="
echo "API_BASE=$API_BASE"
echo

# --- 0) Health ---
echo "[0] Health"
health="$(curl -sS -o /tmp/mk212_health.json -w "%{http_code}" "$API_BASE/actuator/health" || true)"
if [[ "$health" == "200" ]] && grep -q '"status":"UP"' /tmp/mk212_health.json; then
  ok "Health UP"
else
  ko "Health (HTTP $health)"
fi

# --- 1) Login ---
echo "[1] Login SA"
login_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk212_login.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/auth/login" \
  -d '{"username":"admin","password":"Admin@123"}' || true)"
if [[ "$login_code" == "200" ]]; then
  ok "Login SA"
else
  ko "Login (HTTP $login_code)"
fi

# --- 2) Create for edit ---
echo "[2] Create debitur uji"
NIK="4$(date +%s | tail -c 15)"
NIK="$(printf '%s' "$NIK" | cut -c1-16)"
while [[ ${#NIK} -lt 16 ]]; do NIK="${NIK}0"; done

create_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk212_create.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/debitur" \
  -d "{\"nik\":\"$NIK\",\"namaLengkap\":\"Debitur Edit Smoke\",\"nomorHandphone\":\"08111111111\"}" || true)"
ID="$(grep -o '"id":[0-9]*' /tmp/mk212_create.json | head -1 | cut -d: -f2 || true)"
CIF="$(grep -o '"cif":"[0-9]*"' /tmp/mk212_create.json | head -1 | cut -d'"' -f4 || true)"
if [[ "$create_code" == "201" ]] && [[ -n "${ID:-}" ]]; then
  ok "Create id=$ID CIF=$CIF"
else
  ko "Create (HTTP $create_code). Body: $(cat /tmp/mk212_create.json 2>/dev/null || true)"
fi

# --- 3) GET detail ---
echo "[3] GET /api/debitur/$ID"
get_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk212_get.json -w "%{http_code}" \
  "$API_BASE/api/debitur/${ID:-0}" || true)"
if [[ "$get_code" == "200" ]] \
  && grep -q "\"cif\":\"$CIF\"" /tmp/mk212_get.json \
  && grep -q "Debitur Edit Smoke" /tmp/mk212_get.json; then
  ok "Detail OK"
else
  ko "Detail (HTTP $get_code). Body: $(cat /tmp/mk212_get.json 2>/dev/null || true)"
fi

# --- 4) PUT edit ---
echo "[4] PUT edit nama"
put_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk212_put.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X PUT "$API_BASE/api/debitur/${ID:-0}" \
  -d "{\"nik\":\"$NIK\",\"namaLengkap\":\"Debitur Edit Smoke UPDATED\",\"nomorHandphone\":\"08222222222\",\"aktif\":true}" || true)"
if [[ "$put_code" == "200" ]] \
  && grep -q 'Debitur berhasil diubah' /tmp/mk212_put.json \
  && grep -q 'UPDATED' /tmp/mk212_put.json; then
  ok "Edit tersimpan"
else
  ko "Edit (HTTP $put_code). Body: $(cat /tmp/mk212_put.json 2>/dev/null || true)"
fi

# CIF harus tetap
if grep -q "\"cif\":\"$CIF\"" /tmp/mk212_put.json; then
  ok "CIF tidak berubah ($CIF)"
else
  ko "CIF berubah setelah edit"
fi

# --- 5) Nonaktif ---
echo "[5] PUT /aktif false"
off_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk212_off.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X PUT "$API_BASE/api/debitur/${ID:-0}/aktif" \
  -d '{"aktif":false}' || true)"
if [[ "$off_code" == "200" ]] \
  && grep -qi 'dinonaktifkan' /tmp/mk212_off.json \
  && grep -q '"aktif":false' /tmp/mk212_off.json; then
  ok "Nonaktif OK"
else
  ko "Nonaktif (HTTP $off_code). Body: $(cat /tmp/mk212_off.json 2>/dev/null || true)"
fi

# --- 6) Masih di list (tidak hilang) ---
echo "[6] List masih berisi debitur nonaktif"
list_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk212_list.json -w "%{http_code}" \
  "$API_BASE/api/debitur" || true)"
if [[ "$list_code" == "200" ]] \
  && grep -q "\"id\":$ID" /tmp/mk212_list.json \
  && grep -q "\"cif\":\"$CIF\"" /tmp/mk212_list.json; then
  ok "Debitur nonaktif tetap di list"
else
  ko "List (HTTP $list_code)"
fi

# --- 7) DB row masih ada (opsional) ---
echo "[7] Row DB masih ada (opsional docker)"
if command -v docker >/dev/null 2>&1 \
  && docker compose -f "$ROOT_DIR/docker-compose.yml" ps --status running 2>/dev/null | grep -q db; then
  db_aktif="$(
    docker compose -f "$ROOT_DIR/docker-compose.yml" exec -T db \
      psql -U motokredit -d motokredit -Atc \
      "SELECT aktif FROM debitur WHERE id=${ID:-0};" 2>/dev/null || true
  )"
  if [[ "$db_aktif" == "f" ]] || [[ "$db_aktif" == "false" ]]; then
    ok "DB: row ada, aktif=false"
  else
    ko "DB aktif='$db_aktif' (harus false)"
  fi
else
  echo "  SKIP — docker/db tidak siap"
fi

# --- 8) Aktifkan kembali ---
echo "[8] Aktifkan kembali"
on_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk212_on.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X PUT "$API_BASE/api/debitur/${ID:-0}/aktif" \
  -d '{"aktif":true}' || true)"
if [[ "$on_code" == "200" ]] && grep -q '"aktif":true' /tmp/mk212_on.json; then
  ok "Aktifkan kembali OK"
else
  ko "Aktifkan (HTTP $on_code)"
fi

echo
echo "Checklist manual UI 2.1.2:"
echo "  [ ] List: tombol Edit + Nonaktif/Aktifkan"
echo "  [ ] Edit: CIF read-only, ubah field, Simpan Perubahan"
echo "  [ ] Nonaktif: konfirmasi → status Tidak, row tetap di list"
echo
echo "== Ringkasan Smoke 2.1.2: PASS=$pass FAIL=$fail =="
if [[ "$fail" -gt 0 ]]; then
  exit 1
fi
exit 0
