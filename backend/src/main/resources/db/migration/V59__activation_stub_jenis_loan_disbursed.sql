-- Allow LOAN_DISBURSED stub jenis (written by DroppingAktivasiService on Setuju).
-- V17 only allowed PPKA_AWAL + PAIR1_BIAYA.

ALTER TABLE activation_stub_journals
    DROP CONSTRAINT IF EXISTS ck_activation_stub_jenis;

ALTER TABLE activation_stub_journals
    ADD CONSTRAINT ck_activation_stub_jenis CHECK (
        jenis IN ('PPKA_AWAL', 'PAIR1_BIAYA', 'LOAN_DISBURSED')
    );

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_activation_stub_loan_disbursed', '3.3.1')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
