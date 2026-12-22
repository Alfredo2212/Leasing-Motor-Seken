-- Phase R5 — reverse dropping/aktivasi.
-- Status kontrak REVERSED; stub aktivasi ditandai reversed, jejak tidak dihapus.
-- Jangan edit V12 / V17 / V59 / V152.

ALTER TABLE loan_contracts
    DROP CONSTRAINT IF EXISTS ck_loan_contracts_status;

ALTER TABLE loan_contracts
    ADD CONSTRAINT ck_loan_contracts_status CHECK (status IN (
        'DRAFT_INPUT',
        'MENUNGGU_OTORISASI_DROPPING',
        'ACTIVE',
        'DITOLAK',
        'PAID_OFF',
        'REVERSED'
    ));

ALTER TABLE activation_stub_journals
    ADD COLUMN IF NOT EXISTS reversed BOOLEAN NOT NULL DEFAULT FALSE;

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_dropping_reversal', 'V153')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
