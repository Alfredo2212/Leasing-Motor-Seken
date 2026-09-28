-- Section 4B.5 — PPKA EOD (stub jurnal domain) + snapshot angsuran post-EOD
-- Jurnal GL PPKA = Phase 6. Stub = audit arah Dr/Cr 3 leaf sampai Module 6.

CREATE TABLE eod_ppka_stub_journals (
    id                      BIGSERIAL      PRIMARY KEY,
    eod_run_id              BIGINT         REFERENCES eod_runs (id),
    business_date           DATE           NOT NULL,
    loan_contract_id        BIGINT         NOT NULL REFERENCES loan_contracts (id),
    kol_saat_itu            SMALLINT       NOT NULL,
    baki_debet              NUMERIC(18, 2) NOT NULL,
    ppka_pct                NUMERIC(8, 4)  NOT NULL,
    sigma_taksasi           NUMERIC(18, 2),
    target_ppka             NUMERIC(18, 2) NOT NULL,
    saldo_sebelum           NUMERIC(18, 2) NOT NULL,
    delta                   NUMERIC(18, 2) NOT NULL,
    jenis                   VARCHAR(32)    NOT NULL,
    coa_debet_id            BIGINT,
    coa_kredit_id           BIGINT,
    created_at              TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_eod_ppka_jenis CHECK (jenis IN ('PPKA_FORM', 'PPKA_ADJUST')),
    CONSTRAINT ck_eod_ppka_delta CHECK (delta <> 0)
);

CREATE INDEX idx_eod_ppka_stub_eod ON eod_ppka_stub_journals (eod_run_id);
CREATE INDEX idx_eod_ppka_stub_loan ON eod_ppka_stub_journals (loan_contract_id);
CREATE INDEX idx_eod_ppka_stub_date ON eod_ppka_stub_journals (business_date);

CREATE TABLE installment_eod_snapshots (
    id                          BIGSERIAL      PRIMARY KEY,
    eod_run_id                  BIGINT         NOT NULL REFERENCES eod_runs (id),
    business_date               DATE           NOT NULL,
    loan_contract_id            BIGINT         NOT NULL REFERENCES loan_contracts (id),
    installment_schedule_id     BIGINT         NOT NULL REFERENCES installment_schedules (id),
    no_angsuran                 INT            NOT NULL,
    tgl_jatuh_tempo             DATE           NOT NULL,
    pokok                       NUMERIC(18, 2) NOT NULL,
    bunga                       NUMERIC(18, 2) NOT NULL,
    total                       NUMERIC(18, 2) NOT NULL,
    sisa_pokok                  NUMERIC(18, 2) NOT NULL,
    sisa_bunga                  NUMERIC(18, 2) NOT NULL,
    denda                       NUMERIC(18, 2) NOT NULL,
    hari_tunggak                INT            NOT NULL,
    hari_tunggak_libur          INT            NOT NULL,
    status                      VARCHAR(16)    NOT NULL,
    kol_saat_itu                SMALLINT,
    created_at                  TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_installment_eod_snap UNIQUE (eod_run_id, installment_schedule_id)
);

CREATE INDEX idx_installment_eod_snap_date ON installment_eod_snapshots (business_date);
CREATE INDEX idx_installment_eod_snap_loan ON installment_eod_snapshots (loan_contract_id);
CREATE INDEX idx_installment_eod_snap_eod ON installment_eod_snapshots (eod_run_id);

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_eod_4b5', '4B.5.1')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
