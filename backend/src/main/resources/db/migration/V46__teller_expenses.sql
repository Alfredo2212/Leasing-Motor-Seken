-- Histori transaksi biaya teller
CREATE TABLE teller_expenses (
    id                      BIGSERIAL PRIMARY KEY,
    loan_contract_id        BIGINT         NULL REFERENCES loan_contracts (id),
    user_teller_id          BIGINT         NOT NULL REFERENCES users (id),
    nomor_rekening_kredit   VARCHAR(32)    NULL,
    nominal                 NUMERIC(18, 2) NOT NULL,
    channel                 VARCHAR(16)    NOT NULL,
    keterangan              VARCHAR(1000)  NOT NULL,
    tanggal_transaksi       DATE           NOT NULL,
    status                  VARCHAR(16)    NOT NULL,
    coa_debit_id            BIGINT         NULL REFERENCES chart_of_accounts (id),
    coa_credit_id           BIGINT         NULL REFERENCES chart_of_accounts (id),
    otorisasi_request_id    BIGINT         NULL,
    created_at              TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_teller_expenses_nominal CHECK (nominal > 0),
    CONSTRAINT ck_teller_expenses_channel CHECK (
        channel IN ('TITIPAN', 'TUNAI', 'NON_TUNAI')
    ),
    CONSTRAINT ck_teller_expenses_status CHECK (status IN ('POSTED', 'REVERSED')),
    CONSTRAINT ck_teller_expenses_titipan_norek CHECK (
        (channel = 'TITIPAN' AND loan_contract_id IS NOT NULL
            AND nomor_rekening_kredit IS NOT NULL)
        OR (channel <> 'TITIPAN')
    )
);

CREATE INDEX idx_teller_expenses_loan ON teller_expenses (loan_contract_id);
CREATE INDEX idx_teller_expenses_teller_tgl ON teller_expenses (user_teller_id, tanggal_transaksi);
CREATE INDEX idx_teller_expenses_status ON teller_expenses (status);

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_teller_biaya', 'V46')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
