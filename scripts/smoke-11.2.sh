#!/usr/bin/env bash
# PHASE 11.2 — Backfill nomor → 001 + seq sync
set -euo pipefail
API_BASE="${API_BASE:-http://127.0.0.1:8080}"
COOKIE_JAR="$(mktemp)"
trap 'rm -f "$COOKIE_JAR"' EXIT

ok() { echo "  OK  $*"; }
ko() { echo "  FAIL $*"; exit 1; }

echo "== smoke-11.2 Penomoran backfill 001 =="

echo "[1] Login SA"
login_code="$(curl -sS -c "$COOKIE_JAR" -o /tmp/mk112_login.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/auth/login" \
  -d '{"username":"admin","password":"Admin@123"}' || true)"
[[ "$login_code" == "200" ]] || ko "Login (HTTP $login_code) body=$(cat /tmp/mk112_login.json)"

echo "[2] Cek DB: kontrak berakhiran /001/YYYY + norek diawali 001"
PGPASSWORD="${PGPASSWORD:-motokredit}" psql -h "${PGHOST:-localhost}" -p "${PGPORT:-8888}" \
  -U "${PGUSER:-motokredit}" -d "${PGDATABASE:-motokredit}" -v ON_ERROR_STOP=1 <<'SQL' >/tmp/mk112_db.txt
SELECT
  COUNT(*) FILTER (WHERE nomor_kontrak IS NOT NULL) AS total_kontrak,
  COUNT(*) FILTER (
    WHERE nomor_kontrak IS NOT NULL AND nomor_kontrak !~ '/[0-9]{3}/[0-9]{4}$'
  ) AS kontrak_belum_cabang,
  COUNT(*) FILTER (WHERE nomor_rekening_kredit IS NOT NULL) AS total_norek,
  COUNT(*) FILTER (
    WHERE nomor_rekening_kredit IS NOT NULL AND nomor_rekening_kredit NOT LIKE '001%'
  ) AS norek_belum_001
FROM loan_contracts;

SELECT meta_value FROM app_meta WHERE meta_key = 'phase_11_2_penomoran_backfill_001';

SELECT next_value FROM penomoran_rekening_seq WHERE id = 1;
SELECT tahun, next_value FROM penomoran_kontrak_seq ORDER BY tahun;
SQL

if grep -q 'phase_11_2\|V132' /tmp/mk112_db.txt \
  || PGPASSWORD="${PGPASSWORD:-motokredit}" psql -h localhost -p 8888 -U motokredit -d motokredit -tAc \
       "SELECT meta_value FROM app_meta WHERE meta_key='phase_11_2_penomoran_backfill_001'" | grep -q V132; then
  ok "Marker app_meta phase_11_2 ada"
else
  ko "Marker app_meta 11.2 tidak ada — migrasi V132 belum jalan?"
fi

belum_k="$(PGPASSWORD=motokredit psql -h localhost -p 8888 -U motokredit -d motokredit -tAc \
  "SELECT COUNT(*) FROM loan_contracts WHERE nomor_kontrak IS NOT NULL AND nomor_kontrak !~ '/[0-9]{3}/[0-9]{4}$'")"
belum_r="$(PGPASSWORD=motokredit psql -h localhost -p 8888 -U motokredit -d motokredit -tAc \
  "SELECT COUNT(*) FROM loan_contracts WHERE nomor_rekening_kredit IS NOT NULL AND nomor_rekening_kredit NOT LIKE '001%'")"

[[ "$belum_k" == "0" ]] || ko "Masih ada $belum_k kontrak tanpa /{KODE_CABANG}/YYYY"
[[ "$belum_r" == "0" ]] || ko "Masih ada $belum_r norek tanpa awalan 001"
ok "Semua kontrak/rekening existing parseable ke pola 001"

echo "[3] Denorm teller sinkron awalan 001"
orphan="$(PGPASSWORD=motokredit psql -h localhost -p 8888 -U motokredit -d motokredit -tAc \
  "SELECT COUNT(*) FROM (
     SELECT nomor_rekening_kredit FROM transaksi_deposits WHERE nomor_rekening_kredit NOT LIKE '001%'
     UNION ALL
     SELECT nomor_rekening_kredit FROM transaksi_withdrawals WHERE nomor_rekening_kredit NOT LIKE '001%'
     UNION ALL
     SELECT nomor_rekening_kredit FROM transaksi_early_payoffs WHERE nomor_rekening_kredit NOT LIKE '001%'
   ) t")"
[[ "$orphan" == "0" ]] || ko "Denorm teller belum 001: $orphan baris"
ok "Denorm deposits/withdrawals/early_payoffs diawali 001"

echo "[4] GET penomoran preview tetap slot 001"
YEAR_NOW="$(date +%Y)"
get_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk112_get.json -w "%{http_code}" \
  "$API_BASE/api/penomoran" || true)"
if [[ "$get_code" == "200" ]] && grep -q "/001/${YEAR_NOW}" /tmp/mk112_get.json; then
  ok "Preview API masih memuat /001/"
else
  ko "GET penomoran (HTTP $get_code) body=$(cat /tmp/mk112_get.json)"
fi

echo "== smoke-11.2 PASS =="
