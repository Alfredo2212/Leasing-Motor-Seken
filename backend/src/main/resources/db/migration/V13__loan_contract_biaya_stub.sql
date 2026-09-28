-- Phase 3.1.2 — Stub biaya kredit (nama + nominal) pada draft
-- Tanpa COA / Master Kredit; live mapping = Module 6

CREATE TABLE loan_contract_biaya (
    id                  BIGSERIAL PRIMARY KEY,
    loan_contract_id    BIGINT         NOT NULL REFERENCES loan_contracts (id) ON DELETE CASCADE,
    nama                VARCHAR(128)   NOT NULL,
    nominal             NUMERIC(18, 2) NOT NULL DEFAULT 0,
    urutan              INT            NOT NULL DEFAULT 0,
    created_at          TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_loan_contract_biaya_nama CHECK (char_length(trim(nama)) > 0)
);

CREATE INDEX idx_loan_contract_biaya_loan ON loan_contract_biaya (loan_contract_id);

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_loan_biaya_stub', '3.1.2')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
