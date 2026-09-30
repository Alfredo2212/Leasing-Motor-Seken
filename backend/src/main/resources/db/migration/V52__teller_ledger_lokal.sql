-- Transaksi Ledger Lokal (jurnal Dr/Cr COA leaf bebas) + limit_ledger; kode XX=15
ALTER TABLE user_limits
    ADD COLUMN IF NOT EXISTS limit_ledger NUMERIC(18, 2) NULL;

CREATE TABLE teller_ledger_lokal (
    id                      BIGSERIAL PRIMARY KEY,
    user_teller_id          BIGINT         NOT NULL REFERENCES users (id),
    txn_code                VARCHAR(2)     NOT NULL,
    kode_transaksi          VARCHAR(16)    NULL,
    nominal                 NUMERIC(18, 2) NOT NULL,
    keterangan              VARCHAR(1000)  NOT NULL,
    tanggal_transaksi       DATE           NOT NULL,
    status                  VARCHAR(16)    NOT NULL,
    coa_debit_id            BIGINT         NOT NULL REFERENCES chart_of_accounts (id),
    coa_credit_id           BIGINT         NOT NULL REFERENCES chart_of_accounts (id),
    otorisasi_request_id    BIGINT         NULL,
    created_at              TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_teller_ledger_lokal_nominal CHECK (nominal > 0),
    CONSTRAINT ck_teller_ledger_lokal_txn CHECK (txn_code = '15'),
    CONSTRAINT ck_teller_ledger_lokal_status CHECK (status IN ('POSTED', 'REVERSED'))
);

CREATE UNIQUE INDEX uq_teller_ledger_lokal_kode
    ON teller_ledger_lokal (kode_transaksi)
    WHERE kode_transaksi IS NOT NULL;

CREATE INDEX idx_teller_ledger_lokal_teller_tgl
    ON teller_ledger_lokal (user_teller_id, tanggal_transaksi);
CREATE INDEX idx_teller_ledger_lokal_status ON teller_ledger_lokal (status);

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_teller_ledger_lokal', 'V52')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
