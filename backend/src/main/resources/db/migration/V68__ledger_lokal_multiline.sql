-- Phase 2 — Ledger Lokal header + detail lines (forward reshape; no legacy posts)
CREATE TABLE transaksi_ledger_lokal_lines (
    id           BIGSERIAL PRIMARY KEY,
    ledger_id    BIGINT         NOT NULL REFERENCES transaksi_ledger_lokal (id) ON DELETE CASCADE,
    line_no      INT            NOT NULL,
    side         CHAR(1)        NOT NULL,
    coa_id       BIGINT         NOT NULL REFERENCES chart_of_accounts (id),
    nominal      NUMERIC(18, 2) NOT NULL,
    keterangan   VARCHAR(1000)  NOT NULL,
    created_at   TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_transaksi_ledger_lokal_lines_side CHECK (side IN ('D', 'C')),
    CONSTRAINT ck_transaksi_ledger_lokal_lines_nominal CHECK (nominal > 0),
    CONSTRAINT uq_transaksi_ledger_lokal_lines_no UNIQUE (ledger_id, line_no)
);

CREATE INDEX idx_transaksi_ledger_lokal_lines_ledger
    ON transaksi_ledger_lokal_lines (ledger_id);

ALTER TABLE transaksi_ledger_lokal
    DROP COLUMN IF EXISTS keterangan,
    DROP COLUMN IF EXISTS coa_debit_id,
    DROP COLUMN IF EXISTS coa_credit_id;

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_ledger_lokal_multiline', 'V68')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
