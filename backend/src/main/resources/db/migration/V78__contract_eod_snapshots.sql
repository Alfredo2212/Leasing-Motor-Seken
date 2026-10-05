-- Snapshot baki + KOL per kontrak ACTIVE pada EOD (langkah 6).
-- Dipakai laporan Kolek/NPL as-of backdate; tidak backfill tanggal lama.

CREATE TABLE contract_eod_snapshots (
    id                  BIGSERIAL      PRIMARY KEY,
    eod_run_id          BIGINT         NOT NULL REFERENCES eod_runs (id),
    business_date       DATE           NOT NULL,
    loan_contract_id    BIGINT         NOT NULL REFERENCES loan_contracts (id),
    baki_debet          NUMERIC(18, 2) NOT NULL,
    kol_saat_itu        SMALLINT,
    created_at          TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_contract_eod_snap UNIQUE (eod_run_id, loan_contract_id)
);

CREATE INDEX idx_contract_eod_snap_date ON contract_eod_snapshots (business_date);
CREATE INDEX idx_contract_eod_snap_loan ON contract_eod_snapshots (loan_contract_id);
CREATE INDEX idx_contract_eod_snap_eod ON contract_eod_snapshots (eod_run_id);
