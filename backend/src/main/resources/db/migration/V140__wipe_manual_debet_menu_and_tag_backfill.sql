-- PHASE 18.1 — Wipe Manual Debet produksi + backfill tag histori (CORE §0 no.42h; Cabang §13.12 Gate A).
-- Histori alokasi sumber=MANUAL_DEBET tetap; menu/API dihapus di kode aplikasi.
-- V134 sudah backfill global; migrasi ini menjamin sisa null/blank (termasuk jurnal MD) = 001.

DELETE FROM user_menus
WHERE menu_code = 'MANUAL_DEBET_ANGSURAN';

UPDATE journal_lines jl
SET kode_cabang = '001'
FROM journal_entries je
WHERE jl.journal_entry_id = je.id
  AND (jl.kode_cabang IS NULL OR btrim(jl.kode_cabang) = '')
  AND (
    je.keterangan ILIKE 'Manual Debet%'
    OR je.keterangan ILIKE 'PPKA muntah Manual Debet%'
  );

-- Safety Gate A: sisa baris tanpa tag (bukan hanya MD) juga diisi 001.
UPDATE journal_lines
SET kode_cabang = '001'
WHERE kode_cabang IS NULL OR btrim(kode_cabang) = '';

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('phase_18_1_wipe_manual_debet', 'V140')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
