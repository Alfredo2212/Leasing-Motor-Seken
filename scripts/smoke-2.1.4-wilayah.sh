#!/usr/bin/env bash
# Smoke Phase 2.1.4 — Master wilayah nasional offline (Option A)
# Prasyarat: docker compose up -d + backend (Flyway V70 / import wilayah selesai)
# Usage: ./scripts/smoke-2.1.4-wilayah.sh
#
# Jalur cascade yang diuji (kode Kemendagri bertitik):
#   31 → 31.71 → 31.71.01 → 31.71.01.1001 (kodePos diharapkan)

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

json_count_objects() {
  # Hitung objek JSON level-atas dalam array (tanpa jq).
  python3 -c 'import json,sys; print(len(json.load(sys.stdin)))' <"$1" 2>/dev/null || echo 0
}

json_find_id_by_kode() {
  local file="$1"
  local kode="$2"
  python3 -c '
import json,sys
kode=sys.argv[1]
rows=json.load(open(sys.argv[2]))
for r in rows:
    if str(r.get("kode"))==kode:
        print(r.get("id") or "")
        break
' "$kode" "$file" 2>/dev/null || true
}

json_field_by_kode() {
  local file="$1"
  local kode="$2"
  local field="$3"
  python3 -c '
import json,sys
kode, field = sys.argv[1], sys.argv[2]
rows=json.load(open(sys.argv[3]))
for r in rows:
    if str(r.get("kode"))==kode:
        v=r.get(field)
        print("" if v is None else v)
        break
' "$kode" "$field" "$file" 2>/dev/null || true
}

echo "== Smoke 2.1.4 — Master wilayah nasional (offline) =="
echo "API_BASE=$API_BASE"
echo

echo "[0] Health"
health="$(curl -sS -o /tmp/mk214_health.json -w "%{http_code}" "$API_BASE/actuator/health" || true)"
if [[ "$health" == "200" ]] && grep -q '"status":"UP"' /tmp/mk214_health.json; then
  ok "Health UP"
else
  ko "Health (HTTP $health)"
fi

echo "[1] Login SA"
login_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk214_login.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/auth/login" \
  -d '{"username":"admin","password":"Admin@123"}' || true)"
if [[ "$login_code" == "200" ]]; then
  ok "Login SA"
else
  ko "Login (HTTP $login_code)"
fi

echo "[2] GET /api/wilayah?level=1 — provinsi nasional (>=30)"
wil1="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk214_l1.json -w "%{http_code}" \
  "$API_BASE/api/wilayah?level=1" || true)"
L1_COUNT="$(json_count_objects /tmp/mk214_l1.json)"
if [[ "$wil1" == "200" ]] && [[ "${L1_COUNT:-0}" -ge 30 ]]; then
  ok "level=1 count=$L1_COUNT (>=30)"
else
  ko "level=1 (HTTP $wil1, count=$L1_COUNT)"
fi

# Pastikan bukan sample undotted lama (kode harus bertitik / 2 digit Kemendagri).
if [[ "$wil1" == "200" ]] && grep -q '"kode":"31"' /tmp/mk214_l1.json; then
  ok "Provinsi kode bertitik/Kemendagri ada (31)"
else
  ko "Provinsi kode 31 tidak ditemukan (sample lama / data belum impor?)"
fi

echo "[3] Cascade bertitik: 31 → 31.71 → 31.71.01 → 31.71.01.1001"
PROV_ID="$(json_find_id_by_kode /tmp/mk214_l1.json 31)"
wil2="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk214_l2.json -w "%{http_code}" \
  "$API_BASE/api/wilayah?parentId=${PROV_ID:-0}" || true)"
if [[ "$wil2" == "200" ]] && grep -q '"kode":"31.71"' /tmp/mk214_l2.json; then
  ok "parentId=$PROV_ID → kab/kota memuat 31.71"
else
  ko "Cascade L2 (HTTP $wil2, provId=$PROV_ID)"
fi

KAB_ID="$(json_find_id_by_kode /tmp/mk214_l2.json 31.71)"
wil3="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk214_l3.json -w "%{http_code}" \
  "$API_BASE/api/wilayah?parentId=${KAB_ID:-0}" || true)"
if [[ "$wil3" == "200" ]] && grep -q '"kode":"31.71.01"' /tmp/mk214_l3.json; then
  ok "parentId=$KAB_ID → kecamatan memuat 31.71.01"
else
  ko "Cascade L3 (HTTP $wil3, kabId=$KAB_ID)"
fi

KEC_ID="$(json_find_id_by_kode /tmp/mk214_l3.json 31.71.01)"
wil4="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk214_l4.json -w "%{http_code}" \
  "$API_BASE/api/wilayah?parentId=${KEC_ID:-0}" || true)"
if [[ "$wil4" == "200" ]] && grep -q '"kode":"31.71.01.1001"' /tmp/mk214_l4.json; then
  ok "parentId=$KEC_ID → kelurahan memuat 31.71.01.1001"
else
  ko "Cascade L4 (HTTP $wil4, kecId=$KEC_ID)"
fi

echo "[4] kodePos pada kelurahan (opsional tapi diharapkan pada jalur Gambir)"
KODE_POS="$(json_field_by_kode /tmp/mk214_l4.json 31.71.01.1001 kodePos)"
if [[ -n "${KODE_POS:-}" ]]; then
  ok "Kelurahan 31.71.01.1001 kodePos=$KODE_POS"
else
  ko "Kelurahan 31.71.01.1001 tanpa kodePos (autofill FE tidak akan terisi)"
fi

echo "[5] Flyway V70 (opsional — master nasional)"
if command -v docker >/dev/null 2>&1 \
  && docker compose -f "$ROOT_DIR/docker-compose.yml" ps --status running 2>/dev/null | grep -q db; then
  fly_out="$(
    docker compose -f "$ROOT_DIR/docker-compose.yml" exec -T db \
      psql -U motokredit -d motokredit -Atc \
      "SELECT version FROM flyway_schema_history WHERE version='70' AND success;" 2>/dev/null || true
  )"
  row_count="$(
    docker compose -f "$ROOT_DIR/docker-compose.yml" exec -T db \
      psql -U motokredit -d motokredit -Atc \
      "SELECT COUNT(*) FROM wilayah WHERE level=1;" 2>/dev/null || true
  )"
  if [[ "$fly_out" == "70" ]] && [[ "${row_count:-0}" -ge 30 ]]; then
    ok "Flyway V70 sukses; wilayah L1=$row_count"
  else
    ko "Flyway V70 / count (fly='$fly_out' L1='$row_count')"
  fi
else
  echo "  SKIP — docker/db tidak siap"
fi

echo
echo "Checklist manual UI (Nasabah — bahasa Indonesia):"
echo "  [ ] Proses Pinjam → Nasabah → Tambah: Alamat KTP cascade 4 level di luar DKI/Gambir"
echo "  [ ] Kab/Kota disabled hingga Provinsi dipilih (placeholder: Pilih provinsi terlebih dahulu)"
echo "  [ ] Kecamatan / Kelurahan disabled hingga induk dipilih"
echo "  [ ] showSearch: ketik nama wilayah → opsi tersaring"
echo "  [ ] Pilih kelurahan ber-kodePos → Kode Pos terisi otomatis; tetap bisa diedit manual"
echo "  [ ] Clear kelurahan → Kode Pos dikosongkan"
echo "  [ ] Centang 'Alamat domisili berbeda…' → cascade Domisili sama perilakunya"
echo "  [ ] Offline: tidak ada request ke wilayah.id / domain eksternal saat pilih alamat"
echo "  [ ] Simpan debitur dengan FK wilayah id (bukan kode) berhasil"
echo
echo "== Ringkasan Smoke 2.1.4: PASS=$pass FAIL=$fail =="
if [[ "$fail" -gt 0 ]]; then
  exit 1
fi
exit 0
