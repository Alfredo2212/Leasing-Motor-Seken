-- Histori penarikan teller → potong saldo titipan
CREATE TABLE teller_withdrawals (
    id                      BIGSERIAL PRIMARY KEY,
    loan_contract_id        BIGINT         NOT NULL REFERENCES loan_contracts (id),
    user_teller_id          BIGINT         NOT NULL REFERENCES users (id),
    nomor_rekening_kredit   VARCHAR(32)    NOT NULL,
    nominal                 NUMERIC(18, 2) NOT NULL,
    metode                  VARCHAR(16)    NOT NULL,
    keterangan              VARCHAR(1000)  NOT NULL,
    tanggal_tarik           DATE           NOT NULL,
    status                  VARCHAR(16)    NOT NULL,
    coa_debit_id            BIGINT         NULL REFERENCES chart_of_accounts (id),
    coa_credit_id           BIGINT         NULL REFERENCES chart_of_accounts (id),
    otorisasi_request_id    BIGINT         NULL,
    created_at              TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_teller_withdrawals_nominal CHECK (nominal > 0),
    CONSTRAINT ck_teller_withdrawals_metode CHECK (metode IN ('TUNAI', 'NON_TUNAI')),
    CONSTRAINT ck_teller_withdrawals_status CHECK (status IN ('POSTED', 'REVERSED'))
);

CREATE INDEX idx_teller_withdrawals_loan ON teller_withdrawals (loan_contract_id);
CREATE INDEX idx_teller_withdrawals_teller_tgl ON teller_withdrawals (user_teller_id, tanggal_tarik);
CREATE INDEX idx_teller_withdrawals_norek ON teller_withdrawals (nomor_rekening_kredit);
CREATE INDEX idx_teller_withdrawals_status ON teller_withdrawals (status);

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_teller_penarikan', 'V43')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
