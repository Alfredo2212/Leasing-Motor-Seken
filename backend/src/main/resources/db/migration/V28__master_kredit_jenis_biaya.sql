-- Phase 6.2.2 — Master Kredit jenis biaya dinamis + Pair 1/2 (§12.15)
-- Binding loan_contract_biaya → master jenis; PPKA tetap di master_kredit_ppka_coa

CREATE TABLE master_kredit_jenis_biaya (
    id                      BIGSERIAL PRIMARY KEY,
    nama                    VARCHAR(128)   NOT NULL,
    pair1_coa_debit_id      BIGINT         REFERENCES chart_of_accounts (id),
    pair1_coa_credit_id     BIGINT         REFERENCES chart_of_accounts (id),
    pair2_coa_debit_id      BIGINT         REFERENCES chart_of_accounts (id),
    pair2_coa_credit_id     BIGINT         REFERENCES chart_of_accounts (id),
    used_flag               BOOLEAN        NOT NULL DEFAULT FALSE,
    created_at              TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_master_kredit_jenis_nama CHECK (char_length(trim(nama)) > 0)
);

CREATE UNIQUE INDEX uq_master_kredit_jenis_nama_ci
    ON master_kredit_jenis_biaya (lower(trim(nama)));

ALTER TABLE loan_contract_biaya
    ADD COLUMN master_kredit_jenis_biaya_id BIGINT
        REFERENCES master_kredit_jenis_biaya (id);

CREATE INDEX idx_loan_contract_biaya_jenis
    ON loan_contract_biaya (master_kredit_jenis_biaya_id);

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_master_kredit_jenis_biaya', '6.2.2')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
