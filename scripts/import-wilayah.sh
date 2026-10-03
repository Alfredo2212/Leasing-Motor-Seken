#!/usr/bin/env bash
# Import master wilayah nasional (Option A, offline) ke Postgres.
#
# - Null-kan FK wilayah di debitur (baris debitur tetap ada)
# - Hapus semua baris wilayah (sample V10 undotted ikut hilang)
# - COPY batch dari wilayah_master.csv.gz → staging → promote level 1..4
# - Idempotent / aman di-re-run (akan null FK + reload penuh lagi)
#
# Prasyarat:
#   - Postgres jalan (default localhost:8888 / docker compose)
#   - Artifact: backend/src/main/resources/wilayah/wilayah_master.csv.gz
#     (regenerate: python3 scripts/wilayah/transform_wilayah.py)
#
# Usage (PC baru / re-import):
#   docker compose up -d
#   # opsi A — lewat Flyway saat backend start (V70 Java migration)
#   cd backend && mvn spring-boot:run
#   # opsi B — skrip ini (tanpa / setelah Flyway; re-run aman)
#   ./scripts/import-wilayah.sh
#
# Env override:
#   PGHOST PGPORT PGUSER PGPASSWORD PGDATABASE
#   WILAYAH_GZ  (path ke .csv.gz)

set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
GZ="${WILAYAH_GZ:-$ROOT_DIR/backend/src/main/resources/wilayah/wilayah_master.csv.gz}"

PGHOST="${PGHOST:-localhost}"
PGPORT="${PGPORT:-8888}"
PGUSER="${PGUSER:-motokredit}"
PGDATABASE="${PGDATABASE:-motokredit}"
export PGPASSWORD="${PGPASSWORD:-motokredit}"

EXPECTED_TOTAL=91599
EXPECTED_L1=38
EXPECTED_L2=514
EXPECTED_L3=7285
EXPECTED_L4=83762

if [[ ! -f "$GZ" ]]; then
  echo "ERROR: artifact tidak ditemukan: $GZ" >&2
  echo "Jalankan: python3 scripts/wilayah/transform_wilayah.py" >&2
  exit 1
fi

TMP_DIR="$(mktemp -d)"
trap 'rm -rf "$TMP_DIR"' EXIT
CSV="$TMP_DIR/wilayah_master.csv"
SQL="$TMP_DIR/load_wilayah.sql"

echo "== Import wilayah nasional (offline) =="
echo "DB=${PGUSER}@${PGHOST}:${PGPORT}/${PGDATABASE}"
echo "GZ=$GZ"
gunzip -ck "$GZ" > "$CSV"
ROWS=$(($(wc -l < "$CSV") - 1))
echo "CSV rows (ex header)=$ROWS"
if [[ "$ROWS" -ne "$EXPECTED_TOTAL" ]]; then
  echo "ERROR: jumlah baris CSV=$ROWS expected=$EXPECTED_TOTAL" >&2
  exit 1
fi

# Absolute path for psql \copy (no quotes issues: path under mktemp)
cat > "$SQL" <<EOSQL
\\set ON_ERROR_STOP on
BEGIN;

-- 1) Lepas FK debitur → wilayah (preserve debitur rows)
UPDATE debitur SET
  ktp_provinsi_id = NULL,
  ktp_kabkota_id = NULL,
  ktp_kecamatan_id = NULL,
  ktp_kelurahan_id = NULL,
  ktp_kode_pos = NULL,
  dom_provinsi_id = NULL,
  dom_kabkota_id = NULL,
  dom_kecamatan_id = NULL,
  dom_kelurahan_id = NULL,
  dom_kode_pos = NULL;

-- 2) Wipe sample / data lama (jangan TRUNCATE CASCADE — bisa menyapu debitur)
DELETE FROM wilayah;
ALTER SEQUENCE wilayah_id_seq RESTART WITH 1;

-- VARCHAR(16) cukup (max kode dotted = 13); pastikan lebar minimum
DO \$\$
BEGIN
  IF EXISTS (
    SELECT 1 FROM information_schema.columns
    WHERE table_schema = 'public' AND table_name = 'wilayah' AND column_name = 'kode'
      AND character_maximum_length < 16
  ) THEN
    ALTER TABLE wilayah ALTER COLUMN kode TYPE VARCHAR(16);
  END IF;
END
\$\$;

CREATE TEMP TABLE wilayah_stg (
  kode         VARCHAR(16)  NOT NULL,
  nama         VARCHAR(128) NOT NULL,
  level        SMALLINT     NOT NULL,
  parent_kode  VARCHAR(16),
  kode_pos     VARCHAR(10),
  aktif        BOOLEAN      NOT NULL
) ON COMMIT DROP;

\\copy wilayah_stg (kode, nama, level, parent_kode, kode_pos, aktif) FROM '${CSV}' WITH (FORMAT csv, HEADER true, NULL '')

-- Normalisasi string kosong → NULL (parent level-1, kode_pos non-L4)
UPDATE wilayah_stg SET parent_kode = NULL WHERE parent_kode IS NULL OR btrim(parent_kode) = '';
UPDATE wilayah_stg SET kode_pos = NULL WHERE kode_pos IS NULL OR btrim(kode_pos) = '';

INSERT INTO wilayah (kode, nama, level, parent_id, kode_pos, aktif)
SELECT s.kode, s.nama, s.level, NULL, s.kode_pos, s.aktif
FROM wilayah_stg s
WHERE s.level = 1;

INSERT INTO wilayah (kode, nama, level, parent_id, kode_pos, aktif)
SELECT s.kode, s.nama, s.level, p.id, s.kode_pos, s.aktif
FROM wilayah_stg s
JOIN wilayah p ON p.kode = s.parent_kode
WHERE s.level = 2;

INSERT INTO wilayah (kode, nama, level, parent_id, kode_pos, aktif)
SELECT s.kode, s.nama, s.level, p.id, s.kode_pos, s.aktif
FROM wilayah_stg s
JOIN wilayah p ON p.kode = s.parent_kode
WHERE s.level = 3;

INSERT INTO wilayah (kode, nama, level, parent_id, kode_pos, aktif)
SELECT s.kode, s.nama, s.level, p.id, s.kode_pos, s.aktif
FROM wilayah_stg s
JOIN wilayah p ON p.kode = s.parent_kode
WHERE s.level = 4;

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_wilayah_national', '2.1.3-national')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_wilayah_sample', 'replaced-by-national')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();

COMMIT;

-- Verifikasi
SELECT level, COUNT(*) AS cnt FROM wilayah GROUP BY level ORDER BY level;
SELECT COUNT(*) AS total FROM wilayah;
SELECT COUNT(*) AS orphans
FROM wilayah w
WHERE w.parent_id IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM wilayah p WHERE p.id = w.parent_id);
SELECT COUNT(*) AS dup_kode
FROM (SELECT kode FROM wilayah GROUP BY kode HAVING COUNT(*) > 1) d;
SELECT COUNT(*) AS kelurahan_with_kode_pos
FROM wilayah WHERE level = 4 AND kode_pos IS NOT NULL AND btrim(kode_pos) <> '';
SELECT kode, nama, level, kode_pos FROM wilayah
WHERE kode IN ('31','31.71','31.71.01','31.71.01.1001')
ORDER BY level;
EOSQL

echo "Menjalankan load via psql..."
psql -h "$PGHOST" -p "$PGPORT" -U "$PGUSER" -d "$PGDATABASE" -v ON_ERROR_STOP=1 -f "$SQL"

echo
echo "Cek assert counts..."
psql -h "$PGHOST" -p "$PGPORT" -U "$PGUSER" -d "$PGDATABASE" -v ON_ERROR_STOP=1 <<EOSQL
DO \$\$
DECLARE
  c1 int; c2 int; c3 int; c4 int; tot int; orphans int; dups int; with_pos int; old_sample int;
BEGIN
  SELECT COUNT(*) INTO c1 FROM wilayah WHERE level = 1;
  SELECT COUNT(*) INTO c2 FROM wilayah WHERE level = 2;
  SELECT COUNT(*) INTO c3 FROM wilayah WHERE level = 3;
  SELECT COUNT(*) INTO c4 FROM wilayah WHERE level = 4;
  SELECT COUNT(*) INTO tot FROM wilayah;
  SELECT COUNT(*) INTO orphans FROM wilayah w
    WHERE w.parent_id IS NOT NULL
      AND NOT EXISTS (SELECT 1 FROM wilayah p WHERE p.id = w.parent_id);
  SELECT COUNT(*) INTO dups FROM (SELECT kode FROM wilayah GROUP BY kode HAVING COUNT(*) > 1) d;
  SELECT COUNT(*) INTO with_pos FROM wilayah
    WHERE level = 4 AND kode_pos IS NOT NULL AND btrim(kode_pos) <> '';
  SELECT COUNT(*) INTO old_sample FROM wilayah WHERE kode = '3171';

  IF c1 <> ${EXPECTED_L1} OR c2 <> ${EXPECTED_L2} OR c3 <> ${EXPECTED_L3}
     OR c4 <> ${EXPECTED_L4} OR tot <> ${EXPECTED_TOTAL} THEN
    RAISE EXCEPTION 'Count mismatch: L1=% L2=% L3=% L4=% total=%', c1, c2, c3, c4, tot;
  END IF;
  IF orphans <> 0 THEN RAISE EXCEPTION 'Orphan parent_id=%', orphans; END IF;
  IF dups <> 0 THEN RAISE EXCEPTION 'Duplicate kode=%', dups; END IF;
  IF with_pos < 1 THEN RAISE EXCEPTION 'Tidak ada kelurahan ber-kode_pos'; END IF;
  IF old_sample <> 0 THEN RAISE EXCEPTION 'Sample undotted lama masih ada'; END IF;
  RAISE NOTICE 'VERIFY OK — L1=% L2=% L3=% L4=% total=% kode_pos_L4=%', c1, c2, c3, c4, tot, with_pos;
END
\$\$;
EOSQL

echo
echo "PASS — master wilayah nasional ter-load (offline)."
echo "API smoke: GET /api/wilayah?level=1 → harus ~${EXPECTED_L1} provinsi"
echo "Catatan re-run: skrip ini aman diulang; akan null-kan FK alamat debitur lagi."
