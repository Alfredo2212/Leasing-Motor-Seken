-- Section 4B.3 — Amortisasi biaya: state per biaya kontrak + audit step Pair 2
-- Jurnal Pair 2 COA = Phase 6 (skip). Mode live Master Kredit = Module 6 (sementara semua state = mode amor).

CREATE TABLE loan_fee_amort_states (
    id                        BIGSERIAL      PRIMARY KEY,
    loan_contract_id          BIGINT         NOT NULL REFERENCES loan_contracts (id),
    loan_contract_biaya_id    BIGINT         NOT NULL REFERENCES loan_contract_biaya (id),
    nama_biaya                VARCHAR(128)   NOT NULL,
    nominal_awal              NUMERIC(18, 2) NOT NULL,
    tenor                     INT            NOT NULL,
    jumlah_step_sudah         INT            NOT NULL DEFAULT 0,
    sisa_belum_diamor         NUMERIC(18, 2) NOT NULL,
    baris_jto_terakhir_amor   INT            NOT NULL DEFAULT 0,
    created_at                TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at                TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_loan_fee_amort_biaya UNIQUE (loan_contract_biaya_id),
    CONSTRAINT ck_loan_fee_amort_nominal CHECK (nominal_awal >= 0),
    CONSTRAINT ck_loan_fee_amort_tenor CHECK (tenor >= 1),
    CONSTRAINT ck_loan_fee_amort_step CHECK (jumlah_step_sudah >= 0),
    CONSTRAINT ck_loan_fee_amort_sisa CHECK (sisa_belum_diamor >= 0),
    CONSTRAINT ck_loan_fee_amort_baris CHECK (baris_jto_terakhir_amor >= 0)
);

CREATE INDEX idx_loan_fee_amort_loan ON loan_fee_amort_states (loan_contract_id);
CREATE INDEX idx_loan_fee_amort_sisa ON loan_fee_amort_states (loan_contract_id)
    WHERE sisa_belum_diamor > 0;

CREATE TABLE loan_fee_amort_steps (
    id                        BIGSERIAL      PRIMARY KEY,
    eod_run_id                BIGINT         REFERENCES eod_runs (id),
    business_date             DATE           NOT NULL,
    loan_contract_id          BIGINT         NOT NULL REFERENCES loan_contracts (id),
    loan_fee_amort_state_id   BIGINT         NOT NULL REFERENCES loan_fee_amort_states (id),
    loan_contract_biaya_id    BIGINT         NOT NULL REFERENCES loan_contract_biaya (id),
    no_angsuran               INT,
    step_nominal              NUMERIC(18, 2) NOT NULL,
    sisa_sebelum              NUMERIC(18, 2) NOT NULL,
    sisa_sesudah              NUMERIC(18, 2) NOT NULL,
    jenis                     VARCHAR(32)    NOT NULL,
    created_at                TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_loan_fee_amort_step_jenis CHECK (
        jenis IN ('JTO_STEP', 'PENUTUP_STOP_AMOR', 'PENUTUP_PELUNASAN')
    ),
    CONSTRAINT ck_loan_fee_amort_step_nom CHECK (
        step_nominal >= 0 AND sisa_sebelum >= 0 AND sisa_sesudah >= 0
    )
);

CREATE INDEX idx_loan_fee_amort_steps_eod ON loan_fee_amort_steps (eod_run_id);
CREATE INDEX idx_loan_fee_amort_steps_loan ON loan_fee_amort_steps (loan_contract_id);
CREATE INDEX idx_loan_fee_amort_steps_date ON loan_fee_amort_steps (business_date);

-- Backfill ACTIVE: setiap biaya stub → state amor penuh (step masa lalu tidak di-catch-up;
-- hanya JTO mendatang yang memicu step). Module 6 nanti filter mode dari flag COA.
INSERT INTO loan_fee_amort_states (
    loan_contract_id,
    loan_contract_biaya_id,
    nama_biaya,
    nominal_awal,
    tenor,
    jumlah_step_sudah,
    sisa_belum_diamor,
    baris_jto_terakhir_amor
)
SELECT
    b.loan_contract_id,
    b.id,
    b.nama,
    b.nominal,
    lc.tenor_bulan,
    0,
    b.nominal,
    0
FROM loan_contract_biaya b
JOIN loan_contracts lc ON lc.id = b.loan_contract_id
WHERE lc.status = 'ACTIVE'
  AND b.nominal > 0
  AND lc.tenor_bulan IS NOT NULL
  AND lc.tenor_bulan >= 1
  AND NOT EXISTS (
      SELECT 1 FROM loan_fee_amort_states s WHERE s.loan_contract_biaya_id = b.id
  );

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_eod_4b3', '4B.3.1')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
