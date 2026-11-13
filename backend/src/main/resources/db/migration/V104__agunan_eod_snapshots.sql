-- Saldo titipan, saldo PPKA, dan salinan agunan COMPLETE pada snapshot EOD.
-- Baris yang sudah ada tetap NULL / false. Tidak ada backfill dari data live.

ALTER TABLE contract_eod_snapshots
    ADD COLUMN saldo_titipan NUMERIC(18, 2) NULL,
    ADD COLUMN saldo_ppka NUMERIC(18, 2) NULL,
    ADD COLUMN agunan_disalin BOOLEAN NOT NULL DEFAULT FALSE;

CREATE TABLE agunan_eod_snapshots (
    id                  BIGSERIAL      PRIMARY KEY,
    eod_run_id          BIGINT         NOT NULL REFERENCES eod_runs (id),
    business_date       DATE           NOT NULL,
    loan_contract_id    BIGINT         NOT NULL REFERENCES loan_contracts (id),
    agunan_id           BIGINT         NOT NULL REFERENCES agunan (id),
    jenis_kendaraan     VARCHAR(64),
    merk                VARCHAR(64),
    tipe                VARCHAR(64),
    tahun_pembuatan     INT,
    nomor_polisi        VARCHAR(32),
    nomor_mesin         VARCHAR(64),
    nomor_rangka        VARCHAR(64),
    nilai_taksasi       NUMERIC(18, 2),
    created_at          TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_agunan_eod_snap UNIQUE (eod_run_id, agunan_id)
);

CREATE INDEX idx_agunan_eod_snap_date ON agunan_eod_snapshots (business_date);
CREATE INDEX idx_agunan_eod_snap_loan ON agunan_eod_snapshots (loan_contract_id);
