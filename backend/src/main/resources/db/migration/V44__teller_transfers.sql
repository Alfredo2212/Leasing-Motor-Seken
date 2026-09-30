-- Histori pemindahbukuan titipan antar rekening kredit
CREATE TABLE teller_transfers (
    id                          BIGSERIAL PRIMARY KEY,
    loan_contract_id_sumber     BIGINT         NOT NULL REFERENCES loan_contracts (id),
    loan_contract_id_tujuan     BIGINT         NOT NULL REFERENCES loan_contracts (id),
    user_teller_id              BIGINT         NOT NULL REFERENCES users (id),
    nomor_rekening_sumber       VARCHAR(32)    NOT NULL,
    nomor_rekening_tujuan       VARCHAR(32)    NOT NULL,
    nominal                     NUMERIC(18, 2) NOT NULL,
    keterangan                  VARCHAR(1000)  NOT NULL,
    tanggal_transfer            DATE           NOT NULL,
    status                      VARCHAR(16)    NOT NULL,
    coa_titipan_id              BIGINT         NULL REFERENCES chart_of_accounts (id),
    otorisasi_request_id        BIGINT         NULL,
    created_at                  TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at                  TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_teller_transfers_nominal CHECK (nominal > 0),
    CONSTRAINT ck_teller_transfers_status CHECK (status IN ('POSTED', 'REVERSED')),
    CONSTRAINT ck_teller_transfers_beda_rekening CHECK (
        loan_contract_id_sumber <> loan_contract_id_tujuan
    )
);

CREATE INDEX idx_teller_transfers_sumber ON teller_transfers (loan_contract_id_sumber);
CREATE INDEX idx_teller_transfers_tujuan ON teller_transfers (loan_contract_id_tujuan);
CREATE INDEX idx_teller_transfers_teller_tgl ON teller_transfers (user_teller_id, tanggal_transfer);
CREATE INDEX idx_teller_transfers_status ON teller_transfers (status);

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_teller_pemindahbukuan', 'V44')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
