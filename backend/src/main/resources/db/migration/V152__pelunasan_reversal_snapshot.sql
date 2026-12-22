-- Phase R4 — snapshot pelunasan dipercepat + status REVERSED + tautan Pair 2 payoff.
-- Data lama tanpa snapshot: reverse ditolak di aplikasi.
-- Jangan edit V21 / V150 / V151.

ALTER TABLE transaksi_early_payoffs
    DROP CONSTRAINT IF EXISTS ck_transaksi_ep_status;

ALTER TABLE transaksi_early_payoffs
    ADD CONSTRAINT ck_transaksi_ep_status CHECK (
        status IN ('MENUNGGU_OTOR', 'POSTED', 'DITOLAK', 'REVISI', 'DIBATALKAN', 'REVERSED')
    );

ALTER TABLE transaksi_reversals
    ALTER COLUMN source_kode_transaksi TYPE VARCHAR(64);

CREATE TABLE IF NOT EXISTS transaksi_early_payoff_snapshots (
    early_payoff_id         BIGINT PRIMARY KEY REFERENCES transaksi_early_payoffs (id),
    loan_contract_id        BIGINT         NOT NULL REFERENCES loan_contracts (id),
    saldo_titipan           NUMERIC(18, 2) NOT NULL,
    saldo_berjalan          NUMERIC(18, 2) NOT NULL,
    saldo_ppka_tercatat     NUMERIC(18, 2) NOT NULL,
    status_kontrak          VARCHAR(40)    NOT NULL,
    kol_saat_ini            SMALLINT       NULL,
    kol_cif                 SMALLINT       NULL,
    jadwal_json             TEXT           NOT NULL,
    amort_json              TEXT           NOT NULL,
    created_at              TIMESTAMPTZ    NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_transaksi_ep_snap_loan
    ON transaksi_early_payoff_snapshots (loan_contract_id);

ALTER TABLE loan_fee_amort_steps
    ADD COLUMN IF NOT EXISTS early_payoff_id BIGINT NULL REFERENCES transaksi_early_payoffs (id);

CREATE INDEX IF NOT EXISTS idx_loan_fee_amort_steps_early_payoff
    ON loan_fee_amort_steps (early_payoff_id);

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_pelunasan_reversal_snapshot', 'V152')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
