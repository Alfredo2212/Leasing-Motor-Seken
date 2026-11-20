#!/usr/bin/env bash
# PHASE 11.1 — Penomoran {KODE_CABANG} + PREFIX kosong
set -euo pipefail
API_BASE="${API_BASE:-http://127.0.0.1:8080}"
COOKIE_JAR="$(mktemp)"
trap 'rm -f "$COOKIE_JAR"' EXIT

ok() { echo "  OK  $*"; }
ko() { echo "  FAIL $*"; exit 1; }

echo "== smoke-11.1 Penomoran kode cabang =="

echo "[1] Login SA"
login_code="$(curl -sS -c "$COOKIE_JAR" -o /tmp/mk111_login.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/auth/login" \
  -d '{"username":"admin","password":"Admin@123"}' || true)"
[[ "$login_code" == "200" ]] || ko "Login (HTTP $login_code)"

echo "[2] Unlock penomoran untuk uji edit"
if command -v psql >/dev/null 2>&1 && [[ -n "${DATABASE_URL:-}" || -n "${PGDATABASE:-}" ]]; then
  PGPASSWORD="${PGPASSWORD:-postgres}" psql "${DATABASE_URL:-postgresql://postgres:postgres@127.0.0.1:5432/motokredit}" -c \
    "UPDATE penomoran_settings SET kontrak_pernah_terbit=FALSE, rekening_pernah_terbit=FALSE, kode_tengah_kontrak='KRD', prefix_rekening='01' WHERE id=1;" \
    >/dev/null || true
fi

echo "[3] GET preview slot 001"
YEAR_NOW="$(date +%Y)"
get_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk111_get.json -w "%{http_code}" \
  "$API_BASE/api/penomoran" || true)"
if [[ "$get_code" == "200" ]] \
  && grep -q "\"previewKontrak\":\"0001/KRD/001/${YEAR_NOW}\"" /tmp/mk111_get.json \
  && grep -q '"previewRekening":"0010100001"' /tmp/mk111_get.json; then
  ok "Preview kontrak …/001/… dan rekening 001…"
else
  ko "GET preview (HTTP $get_code) body=$(cat /tmp/mk111_get.json)"
fi

echo "[4] PUT prefix kosong"
# Skip jika terkunci
if grep -q '"prefixLocked":true' /tmp/mk111_get.json; then
  ok "Prefix terkunci — skip uji kosong (expected setelah nomor terbit)"
else
  empty_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk111_empty.json -w "%{http_code}" \
    -H "Content-Type: application/json" \
    -X PUT "$API_BASE/api/penomoran" \
    -d '{"kodeTengahKontrak":"KRD","prefixRekening":""}' || true)"
  if [[ "$empty_code" == "200" ]] && grep -q '"previewRekening":"00100001"' /tmp/mk111_empty.json; then
    ok "Prefix kosong → preview 00100001"
  else
    ko "PUT kosong (HTTP $empty_code) body=$(cat /tmp/mk111_empty.json)"
  fi
  curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /dev/null \
    -H "Content-Type: application/json" \
    -X PUT "$API_BASE/api/penomoran" \
    -d '{"kodeTengahKontrak":"KRD","prefixRekening":"01"}' >/dev/null || true
fi

echo "[5] PUT prefix huruf ditolak"
bad_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk111_bad.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X PUT "$API_BASE/api/penomoran" \
  -d '{"kodeTengahKontrak":"KRD","prefixRekening":"AB"}' || true)"
if [[ "$bad_code" == "400" ]] || grep -q '"prefixLocked":true' /tmp/mk111_get.json; then
  ok "Prefix huruf ditolak atau field terkunci"
else
  ko "Prefix huruf (HTTP $bad_code) body=$(cat /tmp/mk111_bad.json)"
fi

echo "== smoke-11.1 PASS =="
