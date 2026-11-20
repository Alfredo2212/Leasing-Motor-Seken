#!/usr/bin/env bash
# Smoke Phase 1.4.1 — Pengaturan Penomoran (seed + validasi + kunci edit)
# Prasyarat (Mac/Linux atau Git Bash):
#   1) docker compose up -d
#   2) backend jalan: cd backend && mvn spring-boot:run
# Usage (dari root repo):
#   chmod +x scripts/smoke-1.4.1.sh && ./scripts/smoke-1.4.1.sh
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

echo "== Smoke 1.4.1 — Penomoran =="
echo "API_BASE=$API_BASE"
echo

# --- 0) Health ---
echo "[0] Health"
health="$(curl -sS -o /tmp/mk141_health.json -w "%{http_code}" "$API_BASE/actuator/health" || true)"
if [[ "$health" == "200" ]] && grep -q '"status":"UP"' /tmp/mk141_health.json; then
  ok "GET /actuator/health → 200 UP"
else
  ko "GET /actuator/health (got HTTP $health). Pastikan backend + Postgres jalan."
fi

# --- 1) Login SA ---
echo "[1] Login SA admin"
login_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk141_login.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/auth/login" \
  -d '{"username":"admin","password":"Admin@123"}' || true)"
if [[ "$login_code" == "200" ]] && grep -qi 'MOTOSESSION' "$COOKIE_JAR"; then
  ok "Login SA sukses"
else
  ko "Login SA (HTTP $login_code)"
fi

# --- Fixture: buka kunci penomoran agar path edit idempotent di suite penuh ---
# (Setelah smoke 3.3+ nomor kontrak sudah terbit; step 6 tetap uji path terkunci.)
if command -v docker >/dev/null 2>&1 \
  && docker compose -f "$ROOT_DIR/docker-compose.yml" ps --status running 2>/dev/null | grep -q db; then
  docker compose -f "$ROOT_DIR/docker-compose.yml" exec -T db \
    psql -U motokredit -d motokredit -c \
    "UPDATE penomoran_settings SET kontrak_pernah_terbit=FALSE, rekening_pernah_terbit=FALSE, kode_tengah_kontrak='KRD', prefix_rekening='01' WHERE id=1;" \
    >/dev/null 2>&1 || true
fi

# --- 2) Seed terbaca ---
echo "[2] GET /api/penomoran — seed KRD + 01"
get_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk141_get.json -w "%{http_code}" \
  "$API_BASE/api/penomoran" || true)"
if [[ "$get_code" == "200" ]] \
  && grep -q '"kodeTengahKontrak":"KRD"' /tmp/mk141_get.json \
  && grep -q '"prefixRekening":"01"' /tmp/mk141_get.json \
  && grep -q '"kodeTengahLocked":false' /tmp/mk141_get.json \
  && grep -q '"prefixLocked":false' /tmp/mk141_get.json; then
  ok "Seed penomoran KRD + 01, belum terkunci"
else
  ko "GET penomoran seed (HTTP $get_code). Body: $(cat /tmp/mk141_get.json 2>/dev/null || true)"
fi

# --- 3) Ubah kode/prefix saat belum terkunci ---
echo "[3] PUT ubah kode/prefix (belum terkunci)"
put_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk141_put.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X PUT "$API_BASE/api/penomoran" \
  -d '{"kodeTengahKontrak":"MTR","prefixRekening":"02"}' || true)"
if [[ "$put_code" == "200" ]] \
  && grep -q 'Pengaturan penomoran disimpan' /tmp/mk141_put.json \
  && grep -q '"kodeTengahKontrak":"MTR"' /tmp/mk141_put.json \
  && grep -q '"prefixRekening":"02"' /tmp/mk141_put.json; then
  ok "PUT penomoran tersimpan (MTR / 02)"
else
  ko "PUT penomoran (HTTP $put_code). Body: $(cat /tmp/mk141_put.json 2>/dev/null || true)"
fi

# Restore seed agar idempotent untuk run berikutnya
curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk141_restore.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X PUT "$API_BASE/api/penomoran" \
  -d '{"kodeTengahKontrak":"KRD","prefixRekening":"01"}' >/dev/null || true

# --- 4) Prefix huruf ditolak ---
echo "[4] Prefix non-digit → 400"
bad_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk141_bad.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X PUT "$API_BASE/api/penomoran" \
  -d '{"kodeTengahKontrak":"KRD","prefixRekening":"AB"}' || true)"
if [[ "$bad_code" == "400" ]] && grep -qi 'digit' /tmp/mk141_bad.json; then
  ok "Prefix huruf ditolak 400 + pesan ID"
else
  ko "Prefix huruf (HTTP $bad_code). Body: $(cat /tmp/mk141_bad.json 2>/dev/null || true)"
fi

# --- 4b) Preview slot {KODE_CABANG} + PREFIX kosong diizinkan (PHASE 11.1) ---
echo "[4b] GET preview memuat /001/ + PUT prefix kosong"
prev_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk141_prev.json -w "%{http_code}" \
  "$API_BASE/api/penomoran" || true)"
YEAR_NOW="$(date +%Y)"
if [[ "$prev_code" == "200" ]] \
  && grep -q "\"previewKontrak\":\"0001/KRD/001/${YEAR_NOW}\"" /tmp/mk141_prev.json \
  && grep -q '"previewRekening":"0010100001"' /tmp/mk141_prev.json; then
  ok "Preview kontrak/rekening memuat slot 001"
else
  ko "Preview (HTTP $prev_code). Body: $(cat /tmp/mk141_prev.json 2>/dev/null || true)"
fi

empty_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk141_empty.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X PUT "$API_BASE/api/penomoran" \
  -d '{"kodeTengahKontrak":"KRD","prefixRekening":""}' || true)"
if [[ "$empty_code" == "200" ]] \
  && grep -q '"prefixRekening":""' /tmp/mk141_empty.json \
  && grep -q '"previewRekening":"00100001"' /tmp/mk141_empty.json; then
  ok "PUT prefix kosong diizinkan"
else
  ko "PUT prefix kosong (HTTP $empty_code). Body: $(cat /tmp/mk141_empty.json 2>/dev/null || true)"
fi
# Kembalikan seed prefix
curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /dev/null -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X PUT "$API_BASE/api/penomoran" \
  -d '{"kodeTengahKontrak":"KRD","prefixRekening":"01"}' >/dev/null || true

# --- 5) User tanpa menu → 403 ---
echo "[5] User tanpa SETTING_PENOMORAN → 403"
# Buat user minimal via SA (password >= 6)
create_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk141_user.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/users" \
  -d '{"username":"smoke141","password":"Smoke@141","fullName":"Smoke 141","active":true,"menuCodes":[]}' || true)"
# Jika sudah ada dari run sebelumnya, ignore. Create sukses = 200 atau 201.
if [[ "$create_code" == "200" || "$create_code" == "201" ]] \
  || grep -qi 'sudah dipakai' /tmp/mk141_user.json 2>/dev/null; then
  ok "User smoke141 siap (create HTTP $create_code)"
else
  ko "Create user smoke141 (HTTP $create_code). Body: $(cat /tmp/mk141_user.json 2>/dev/null || true)"
fi

ulogin="$(curl -sS -c "$USER_JAR" -b "$USER_JAR" \
  -o /tmp/mk141_ulogin.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/auth/login" \
  -d '{"username":"smoke141","password":"Smoke@141"}' || true)"
deny_code="$(curl -sS -c "$USER_JAR" -b "$USER_JAR" \
  -o /tmp/mk141_deny.json -w "%{http_code}" \
  "$API_BASE/api/penomoran" || true)"
if [[ "$ulogin" == "200" ]] && [[ "$deny_code" == "403" ]] && grep -qi 'tidak memiliki akses' /tmp/mk141_deny.json; then
  ok "Tanpa menu → 403 penomoran"
else
  ko "Gate menu (login=$ulogin deny=$deny_code). Body: $(cat /tmp/mk141_deny.json 2>/dev/null || true)"
fi

# --- 6) Opsional: kunci via SQL + PUT ditolak ---
echo "[6] (Opsional) Flag terkunci via SQL → PUT ditolak"
if command -v docker >/dev/null 2>&1 \
  && docker compose -f "$ROOT_DIR/docker-compose.yml" ps --status running 2>/dev/null | grep -q db; then
  docker compose -f "$ROOT_DIR/docker-compose.yml" exec -T db \
    psql -U motokredit -d motokredit -c \
    "UPDATE penomoran_settings SET kontrak_pernah_terbit=TRUE, rekening_pernah_terbit=TRUE WHERE id=1;" \
    >/dev/null 2>&1 || true

  lock_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
    -o /tmp/mk141_lock.json -w "%{http_code}" \
    -H "Content-Type: application/json" \
    -X PUT "$API_BASE/api/penomoran" \
    -d '{"kodeTengahKontrak":"XXX","prefixRekening":"99"}' || true)"
  if [[ "$lock_code" == "400" ]] && grep -Eqi 'nomor kontrak yang terpakai|rekening kredit yang terpakai' /tmp/mk141_lock.json; then
    ok "Flag terkunci → PUT ditolak + pesan ID"
  else
    ko "Lock PUT (HTTP $lock_code). Body: $(cat /tmp/mk141_lock.json 2>/dev/null || true)"
  fi

  # Reset flags + restore seed
  docker compose -f "$ROOT_DIR/docker-compose.yml" exec -T db \
    psql -U motokredit -d motokredit -c \
    "UPDATE penomoran_settings SET kontrak_pernah_terbit=FALSE, rekening_pernah_terbit=FALSE, kode_tengah_kontrak='KRD', prefix_rekening='01' WHERE id=1;" \
    >/dev/null 2>&1 || true
  ok "Reset flag + seed setelah tes kunci"
else
  echo "  SKIP — docker/db tidak siap (tes kunci via SQL ditunda)"
  SKIP_DOCKER=1
fi

# --- 7) Flyway V5 (opsional) ---
echo "[7] Flyway V5 / seed DB (opsional)"
if command -v docker >/dev/null 2>&1 \
  && docker compose -f "$ROOT_DIR/docker-compose.yml" ps --status running 2>/dev/null | grep -q db; then
  fly_out="$(
    docker compose -f "$ROOT_DIR/docker-compose.yml" exec -T db \
      psql -U motokredit -d motokredit -Atc \
      "SELECT version FROM flyway_schema_history WHERE version='5' AND success;" 2>/dev/null || true
  )"
  seed_out="$(
    docker compose -f "$ROOT_DIR/docker-compose.yml" exec -T db \
      psql -U motokredit -d motokredit -Atc \
      "SELECT kode_tengah_kontrak||'|'||prefix_rekening FROM penomoran_settings WHERE id=1;" 2>/dev/null || true
  )"
  if [[ "$fly_out" == "5" ]] && [[ "$seed_out" == "KRD|01" ]]; then
    ok "Flyway V5 + seed KRD|01 di DB"
  else
    ko "Flyway V5 / seed (fly='$fly_out' seed='$seed_out')"
  fi
else
  echo "  SKIP — docker tidak ada di PATH"
  SKIP_DOCKER=1
fi

echo
echo "Checklist manual UI 1.4.1:"
echo "  [ ] SA → Setting → Penomoran: field KRD + 01 + preview"
echo "  [ ] Ubah kode/prefix → Simpan → pesan sukses ID"
echo "  [ ] Prefix huruf → validasi FE/BE ditolak"
echo "  [ ] User tanpa SETTING_PENOMORAN: sidebar hide; URL /setting/penomoran → redirect"
echo
echo "== Ringkasan Smoke 1.4.1: PASS=$pass FAIL=$fail SKIP_DOCKER=$SKIP_DOCKER =="
if [[ "$fail" -gt 0 ]]; then
  exit 1
fi
exit 0
