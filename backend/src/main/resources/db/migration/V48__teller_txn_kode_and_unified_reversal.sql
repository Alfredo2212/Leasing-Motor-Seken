-- Renumber Kas Kasanah XX 14/15 → 12/13; REVERSAL = 14
-- Persist txn_code + kode_transaksi; journal created_by; tabel teller_reversals

-- 1) Wipe Kas Kasanah (belum production) lalu constraint baru
TRUNCATE TABLE teller_kas_kasanah RESTART IDENTITY;

ALTER TABLE teller_kas_kasanah DROP CONSTRAINT IF EXISTS ck_teller_kas_kasanah_txn;
ALTER TABLE teller_kas_kasanah
    ADD CONSTRAINT ck_teller_kas_kasanah_txn CHECK (txn_code IN ('12', '13'));

ALTER TABLE teller_kas_kasanah
    ADD COLUMN IF NOT EXISTS kode_transaksi VARCHAR(16) NULL;

CREATE UNIQUE INDEX IF NOT EXISTS uq_teller_kas_kasanah_kode
    ON teller_kas_kasanah (kode_transaksi)
    WHERE kode_transaksi IS NOT NULL;

-- 2) txn_code + kode_transaksi pada transaksi teller in-scope
ALTER TABLE teller_deposits
    ADD COLUMN IF NOT EXISTS txn_code VARCHAR(2) NULL,
    ADD COLUMN IF NOT EXISTS kode_transaksi VARCHAR(16) NULL;

CREATE UNIQUE INDEX IF NOT EXISTS uq_teller_deposits_kode
    ON teller_deposits (kode_transaksi)
    WHERE kode_transaksi IS NOT NULL;

ALTER TABLE teller_withdrawals
    ADD COLUMN IF NOT EXISTS txn_code VARCHAR(2) NULL,
    ADD COLUMN IF NOT EXISTS kode_transaksi VARCHAR(16) NULL;

CREATE UNIQUE INDEX IF NOT EXISTS uq_teller_withdrawals_kode
    ON teller_withdrawals (kode_transaksi)
    WHERE kode_transaksi IS NOT NULL;

ALTER TABLE teller_transfers
    ADD COLUMN IF NOT EXISTS txn_code VARCHAR(2) NULL,
    ADD COLUMN IF NOT EXISTS kode_transaksi VARCHAR(16) NULL;

CREATE UNIQUE INDEX IF NOT EXISTS uq_teller_transfers_kode
    ON teller_transfers (kode_transaksi)
    WHERE kode_transaksi IS NOT NULL;

ALTER TABLE teller_incomes
    ADD COLUMN IF NOT EXISTS txn_code VARCHAR(2) NULL,
    ADD COLUMN IF NOT EXISTS kode_transaksi VARCHAR(16) NULL;

CREATE UNIQUE INDEX IF NOT EXISTS uq_teller_incomes_kode
    ON teller_incomes (kode_transaksi)
    WHERE kode_transaksi IS NOT NULL;

ALTER TABLE teller_expenses
    ADD COLUMN IF NOT EXISTS txn_code VARCHAR(2) NULL,
    ADD COLUMN IF NOT EXISTS kode_transaksi VARCHAR(16) NULL;

CREATE UNIQUE INDEX IF NOT EXISTS uq_teller_expenses_kode
    ON teller_expenses (kode_transaksi)
    WHERE kode_transaksi IS NOT NULL;

-- 3) Journal: siapa yang memposting
ALTER TABLE journal_entries
    ADD COLUMN IF NOT EXISTS created_by_user_id BIGINT NULL REFERENCES users (id);

CREATE INDEX IF NOT EXISTS idx_journal_entries_created_by
    ON journal_entries (created_by_user_id);

-- 4) Unified reversal bukti
CREATE TABLE teller_reversals (
    id                      BIGSERIAL PRIMARY KEY,
    txn_code                VARCHAR(2)     NOT NULL DEFAULT '14',
    kode_transaksi          VARCHAR(16)    NULL,
    source_txn_code         VARCHAR(2)     NOT NULL,
    source_table            VARCHAR(32)    NOT NULL,
    source_id               BIGINT         NOT NULL,
    source_kode_transaksi   VARCHAR(16)    NOT NULL,
    user_pengaju_id         BIGINT         NOT NULL REFERENCES users (id),
    loan_contract_id        BIGINT         NULL,
    nominal                 NUMERIC(18, 2) NOT NULL,
    alasan                  VARCHAR(1000)  NOT NULL,
    status                  VARCHAR(16)    NOT NULL,
    coa_debit_id            BIGINT         NULL REFERENCES chart_of_accounts (id),
    coa_credit_id           BIGINT         NULL REFERENCES chart_of_accounts (id),
    otorisasi_request_id    BIGINT         NULL,
    created_at              TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_teller_reversals_nominal CHECK (nominal > 0),
    CONSTRAINT ck_teller_reversals_txn CHECK (txn_code = '14'),
    CONSTRAINT ck_teller_reversals_status CHECK (
        status IN ('MENUNGGU_OTOR', 'POSTED', 'DITOLAK', 'REVISI', 'DIBATALKAN')
    ),
    CONSTRAINT uq_teller_reversals_kode UNIQUE (kode_transaksi)
);

CREATE INDEX idx_teller_reversals_pengaju ON teller_reversals (user_pengaju_id);
CREATE INDEX idx_teller_reversals_source ON teller_reversals (source_table, source_id);
CREATE INDEX idx_teller_reversals_status ON teller_reversals (status);
CREATE INDEX idx_teller_reversals_otor ON teller_reversals (otorisasi_request_id);
CREATE INDEX idx_teller_reversals_source_kode ON teller_reversals (source_kode_transaksi);

CREATE UNIQUE INDEX uq_teller_rev_posted_source
    ON teller_reversals (source_table, source_id)
    WHERE status = 'POSTED';

CREATE UNIQUE INDEX uq_teller_rev_menunggu_source
    ON teller_reversals (source_table, source_id)
    WHERE status = 'MENUNGGU_OTOR';

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_teller_unified_reversal', 'V48')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
