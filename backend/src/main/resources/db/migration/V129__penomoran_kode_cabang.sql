-- PHASE 11.1 — Penomoran multi-cabang: PREFIX boleh kosong; kolom nomor longgar.
-- Pola baru: kontrak XXXX/{KODE}/{KODE_CABANG}/YYYY ; rekening {KODE_CABANG}{PREFIX}{YYYYY}
-- Backfill nomor lama → 001 = V130 (PHASE 11.2).

-- Prefix: digit saja ATAU kosong (Cabang §5 no.52).
ALTER TABLE penomoran_settings
  DROP CONSTRAINT IF EXISTS ck_penomoran_prefix_digit;

ALTER TABLE penomoran_settings
  ADD CONSTRAINT ck_penomoran_prefix_digit
  CHECK (prefix_rekening ~ '^[0-9]*$');

-- Cadangan panjang: {KODE} max 32 → kontrak ~46; PREFIX max 32 → rekening ~40.
ALTER TABLE loan_contracts
  ALTER COLUMN nomor_kontrak TYPE VARCHAR(64),
  ALTER COLUMN nomor_rekening_kredit TYPE VARCHAR(64);

ALTER TABLE transaksi_deposits
  ALTER COLUMN nomor_rekening_kredit TYPE VARCHAR(64);

ALTER TABLE transaksi_withdrawals
  ALTER COLUMN nomor_rekening_kredit TYPE VARCHAR(64);

ALTER TABLE transaksi_early_payoffs
  ALTER COLUMN nomor_rekening_kredit TYPE VARCHAR(64);

ALTER TABLE transaksi_incomes
  ALTER COLUMN nomor_rekening_kredit TYPE VARCHAR(64);

ALTER TABLE transaksi_expenses
  ALTER COLUMN nomor_rekening_kredit TYPE VARCHAR(64);

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('phase_11_1_penomoran_kode_cabang', 'V129')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
