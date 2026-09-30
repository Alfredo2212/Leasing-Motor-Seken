-- Transaksi Kas Kasanah (Penerimaan / Pengembalian) + limit + keterangan teller di jurnal
ALTER TABLE user_limits
    ADD COLUMN IF NOT EXISTS limit_kas_kasanah NUMERIC(18, 2) NULL;

ALTER TABLE journal_entries
    ADD COLUMN IF NOT EXISTS keterangan_teller VARCHAR(1000) NULL;

CREATE TABLE teller_kas_kasanah (
    id                      BIGSERIAL PRIMARY KEY,
    user_teller_id          BIGINT         NOT NULL REFERENCES users (id),
    jenis                   VARCHAR(16)    NOT NULL,
    txn_code                VARCHAR(2)     NOT NULL,
    nominal                 NUMERIC(18, 2) NOT NULL,
    keterangan              VARCHAR(1000)  NOT NULL,
    tanggal_transaksi       DATE           NOT NULL,
    status                  VARCHAR(16)    NOT NULL,
    coa_debit_id            BIGINT         NULL REFERENCES chart_of_accounts (id),
    coa_credit_id           BIGINT         NULL REFERENCES chart_of_accounts (id),
    otorisasi_request_id    BIGINT         NULL,
    created_at              TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_teller_kas_kasanah_nominal CHECK (nominal > 0),
    CONSTRAINT ck_teller_kas_kasanah_jenis CHECK (
        jenis IN ('PENERIMAAN', 'PENGEMBALIAN')
    ),
    CONSTRAINT ck_teller_kas_kasanah_txn CHECK (
        txn_code IN ('14', '15')
    ),
    CONSTRAINT ck_teller_kas_kasanah_status CHECK (status IN ('POSTED', 'REVERSED'))
);

CREATE INDEX idx_teller_kas_kasanah_teller_tgl
    ON teller_kas_kasanah (user_teller_id, tanggal_transaksi);
CREATE INDEX idx_teller_kas_kasanah_status ON teller_kas_kasanah (status);

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_teller_kas_kasanah', 'V47')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
