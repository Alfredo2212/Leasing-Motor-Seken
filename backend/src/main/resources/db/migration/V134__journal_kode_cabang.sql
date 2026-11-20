-- PHASE 12.2 — Tag kode_cabang di baris jurnal + kolom kontrak (Cabang §2 no.21; §13.12 Gate A).
-- Nullable diizinkan di jalur historis; posting baru mengisi via engine. Backfill sedapatnya → 001.

ALTER TABLE journal_lines
    ADD COLUMN IF NOT EXISTS kode_cabang VARCHAR(3);

ALTER TABLE journal_lines
    DROP CONSTRAINT IF EXISTS fk_journal_lines_kode_cabang;

ALTER TABLE journal_lines
    ADD CONSTRAINT fk_journal_lines_kode_cabang
        FOREIGN KEY (kode_cabang) REFERENCES master_cabang (kode_cabang);

CREATE INDEX IF NOT EXISTS idx_journal_lines_kode_cabang
    ON journal_lines (kode_cabang);

CREATE INDEX IF NOT EXISTS idx_journal_lines_untagged
    ON journal_lines (id)
    WHERE kode_cabang IS NULL OR btrim(kode_cabang) = '';

-- Backfill histori → pusat (playbook 12.2; tool perbaikan tag kosong menyusul untuk kasus ambigu)
UPDATE journal_lines
SET kode_cabang = '001'
WHERE kode_cabang IS NULL OR btrim(kode_cabang) = '';

ALTER TABLE loan_contracts
    ADD COLUMN IF NOT EXISTS kode_cabang VARCHAR(3);

UPDATE loan_contracts
SET kode_cabang = '001'
WHERE kode_cabang IS NULL OR btrim(kode_cabang) = '';

ALTER TABLE loan_contracts
    ALTER COLUMN kode_cabang SET DEFAULT '001';

ALTER TABLE loan_contracts
    DROP CONSTRAINT IF EXISTS fk_loan_contracts_kode_cabang;

ALTER TABLE loan_contracts
    ADD CONSTRAINT fk_loan_contracts_kode_cabang
        FOREIGN KEY (kode_cabang) REFERENCES master_cabang (kode_cabang);

CREATE INDEX IF NOT EXISTS idx_loan_contracts_kode_cabang
    ON loan_contracts (kode_cabang);

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('phase_12_2_journal_kode_cabang', 'V134')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
