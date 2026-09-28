-- Phase 3.2.3 — Keterangan Otorisasi terakhir pada kredit (setelah Revisi/Tolak)
ALTER TABLE loan_contracts
    ADD COLUMN IF NOT EXISTS last_otor_keterangan VARCHAR(1000) NULL;

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_loan_last_otor_keterangan', '3.2.3')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
