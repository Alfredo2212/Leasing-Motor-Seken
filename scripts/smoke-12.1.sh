#!/usr/bin/env bash
# PHASE 12.1 — RAK leaf + gate §3.1 (Cabang aktif tanpa pasangan → EOD/trx diblok)
set -euo pipefail
API_BASE="${API_BASE:-http://127.0.0.1:8080}"
COOKIE_JAR="$(mktemp)"
trap 'rm -f "$COOKIE_JAR"' EXIT

ok() { echo "  OK  $*"; }
ko() { echo "  FAIL $*"; exit 1; }

psql_q() {
  PGPASSWORD="${PGPASSWORD:-motokredit}" psql \
    -h "${PGHOST:-localhost}" -p "${PGPORT:-8888}" \
    -U "${PGUSER:-motokredit}" -d "${PGDATABASE:-motokredit}" \
    -v ON_ERROR_STOP=1 -t -A "$@"
}

echo "== smoke-12.1 RAK flag + gate =="

echo "[1] Login SA"
login_code="$(curl -sS -c "$COOKIE_JAR" -o /tmp/mk121_login.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/auth/login" \
  -d '{"username":"admin","password":"Admin@123"}' || true)"
[[ "$login_code" == "200" ]] || ko "Login (HTTP $login_code)"

echo "[2] Pastikan migrasi V133 + seed leaf RAK 001 (psql)"
if ! command -v psql >/dev/null 2>&1; then
  ko "psql wajib untuk smoke-12.1"
fi
marker="$(psql_q -c "SELECT meta_value FROM app_meta WHERE meta_key='phase_12_1_coa_rak';" || true)"
[[ "$marker" == "V133" ]] || ko "app_meta phase_12_1_coa_rak != V133 (got: ${marker:-empty})"

psql_q <<'SQL' >/dev/null
-- Leaf RAK smoke untuk 001 (loncat hierarki OK di DB; hanya untuk uji gate)
INSERT INTO chart_of_accounts (
  kode, nama, keterangan, level, parent_id,
  is_root_locked, is_amortisasi, is_coa_laba_rugi, is_coa_laba_rugi_tahun_lalu,
  is_rak, rak_kode_cabang, used_flag, is_aktif
)
SELECT '109901', 'RAK Pusat Aktiva (smoke)', NULL, 5, r.id,
       FALSE, FALSE, FALSE, FALSE, TRUE, '001', FALSE, TRUE
FROM chart_of_accounts r WHERE r.kode = '100000'
ON CONFLICT (kode) DO UPDATE
SET is_rak = TRUE, rak_kode_cabang = '001', is_aktif = TRUE, nama = EXCLUDED.nama;

INSERT INTO chart_of_accounts (
  kode, nama, keterangan, level, parent_id,
  is_root_locked, is_amortisasi, is_coa_laba_rugi, is_coa_laba_rugi_tahun_lalu,
  is_rak, rak_kode_cabang, used_flag, is_aktif
)
SELECT '209901', 'RAK Pusat Passiva (smoke)', NULL, 5, r.id,
       FALSE, FALSE, FALSE, FALSE, TRUE, '001', FALSE, TRUE
FROM chart_of_accounts r WHERE r.kode = '200000'
ON CONFLICT (kode) DO UPDATE
SET is_rak = TRUE, rak_kode_cabang = '001', is_aktif = TRUE, nama = EXCLUDED.nama;

-- Slot 002 aktif ber-nama TANPA RAK
INSERT INTO master_cabang (kode_cabang, nama, aktif)
VALUES ('002', 'Cabang Smoke 12.1', TRUE)
ON CONFLICT (kode_cabang) DO UPDATE
SET nama = EXCLUDED.nama, aktif = TRUE, updated_at = NOW();

-- Pastikan tidak ada RAK untuk 002
UPDATE chart_of_accounts
SET is_rak = FALSE, rak_kode_cabang = NULL
WHERE rak_kode_cabang = '002';
SQL
ok "Seed RAK 001 + cabang 002 aktif tanpa RAK"

echo "[3] EOD ditolak karena RAK 002 belum lengkap"
eod_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk121_eod.json -w "%{http_code}" \
  -X POST "$API_BASE/api/eod/run" || true)"
if [[ "$eod_code" == "400" ]] \
  && grep -q 'RAK belum lengkap' /tmp/mk121_eod.json \
  && grep -q '002' /tmp/mk121_eod.json; then
  ok "EOD 400 + pesan RAK menyebut 002"
else
  ko "EOD gate (HTTP $eod_code) body=$(cat /tmp/mk121_eod.json)"
fi

echo "[4] COA tree memuat field rak"
tree_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk121_coa.json -w "%{http_code}" \
  "$API_BASE/api/master/coa/tree" || true)"
[[ "$tree_code" == "200" ]] || ko "GET coa/tree (HTTP $tree_code)"
if grep -q '"rak":true' /tmp/mk121_coa.json \
  && grep -q '"rakKodeCabang":"001"' /tmp/mk121_coa.json; then
  ok "Response COA punya rak + rakKodeCabang=001"
else
  ko "Field rak hilang di tree body=$(head -c 400 /tmp/mk121_coa.json)"
fi

echo "[5] Cleanup: nonaktifkan 002 agar lab single-office bisa lanjut"
psql_q -c "UPDATE master_cabang SET aktif=FALSE, updated_at=NOW() WHERE kode_cabang='002';" >/dev/null
ok "Cabang 002 dinonaktifkan; RAK 001 tetap"

echo "== smoke-12.1 PASS =="
