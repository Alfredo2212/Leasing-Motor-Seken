-- Section 3.3 — Setuju → ACTIVE: penomoran, jadwal, balances, stub jurnal, seed PPKA%

-- Sequence nomor kontrak: global per tahun kalender
CREATE TABLE penomoran_kontrak_seq (
    tahun       INT    PRIMARY KEY,
    next_value  BIGINT NOT NULL DEFAULT 1,
    CONSTRAINT ck_penomoran_kontrak_seq_next CHECK (next_value >= 1)
);

-- Sequence rekening kredit: global seumur hidup (5 digit)
CREATE TABLE penomoran_rekening_seq (
    id          SMALLINT PRIMARY KEY DEFAULT 1,
    next_value  BIGINT   NOT NULL DEFAULT 1,
    CONSTRAINT ck_penomoran_rekening_seq_singleton CHECK (id = 1),
    CONSTRAINT ck_penomoran_rekening_seq_next CHECK (next_value >= 1)
);

INSERT INTO penomoran_rekening_seq (id, next_value)
VALUES (1, 1)
ON CONFLICT (id) DO NOTHING;

-- Kolom aktivasi di loan_contracts
ALTER TABLE loan_contracts
    ADD COLUMN IF NOT EXISTS kol_saat_ini SMALLINT NULL,
    ADD COLUMN IF NOT EXISTS saldo_ppka_tercatat NUMERIC(18, 2) NULL;

ALTER TABLE loan_contracts
    DROP CONSTRAINT IF EXISTS ck_loan_contracts_kol;

ALTER TABLE loan_contracts
    ADD CONSTRAINT ck_loan_contracts_kol CHECK (
        kol_saat_ini IS NULL OR (kol_saat_ini BETWEEN 1 AND 5)
    );

-- Saldo titipan + snapshot thresh/mode denda (1:1 kontrak)
CREATE TABLE contract_balances (
    loan_contract_id   BIGINT         PRIMARY KEY
        REFERENCES loan_contracts (id),
    saldo_titipan      NUMERIC(18, 2) NOT NULL DEFAULT 0,
    saldo_berjalan     NUMERIC(18, 2) NOT NULL DEFAULT 0,
    thresh_denda_pct   NUMERIC(8, 4)  NOT NULL,
    mode_denda         VARCHAR(64)    NOT NULL,
    created_at         TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_contract_balances_mode CHECK (
        mode_denda IN (
            'SISA_PB',
            'FULL_SAMPAI_SALAH_SATU_NOL',
            'FULL_SAMPAI_KEDUANYA_NOL'
        )
    )
);

-- Jadwal angsuran flat — generate hanya saat Setuju
CREATE TABLE installment_schedules (
    id                  BIGSERIAL      PRIMARY KEY,
    loan_contract_id    BIGINT         NOT NULL REFERENCES loan_contracts (id),
    no_angsuran         INT            NOT NULL,
    tgl_jatuh_tempo     DATE           NOT NULL,
    pokok               NUMERIC(18, 2) NOT NULL,
    bunga               NUMERIC(18, 2) NOT NULL,
    total               NUMERIC(18, 2) NOT NULL,
    denda               NUMERIC(18, 2) NOT NULL DEFAULT 0,
    hari_tunggak        INT            NOT NULL DEFAULT 0,
    hari_tunggak_libur  INT            NOT NULL DEFAULT 0,
    status              VARCHAR(16)    NOT NULL,
    created_at          TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_installment_loan_no UNIQUE (loan_contract_id, no_angsuran),
    CONSTRAINT ck_installment_no CHECK (no_angsuran >= 1),
    CONSTRAINT ck_installment_status CHECK (
        status IN ('BEFOREDUE', 'DUE', 'OVERDUE', 'PARTIAL', 'PAID')
    ),
    CONSTRAINT ck_installment_tunggak CHECK (hari_tunggak >= 0 AND hari_tunggak_libur >= 0)
);

CREATE INDEX idx_installment_loan ON installment_schedules (loan_contract_id);
CREATE INDEX idx_installment_jt ON installment_schedules (tgl_jatuh_tempo);

-- Stub jurnal aktivasi (bukan GL penuh — Module 6)
CREATE TABLE activation_stub_journals (
    id                      BIGSERIAL      PRIMARY KEY,
    loan_contract_id        BIGINT         NOT NULL REFERENCES loan_contracts (id),
    otorisasi_request_id    BIGINT         NULL,
    jenis                   VARCHAR(32)    NOT NULL,
    keterangan              VARCHAR(255)   NULL,
    nominal                 NUMERIC(18, 2) NOT NULL,
    coa_debet_id            BIGINT         NULL,
    coa_kredit_id           BIGINT         NULL,
    meta_json               TEXT           NULL,
    created_at              TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_activation_stub_jenis CHECK (
        jenis IN ('PPKA_AWAL', 'PAIR1_BIAYA')
    ),
    CONSTRAINT ck_activation_stub_nominal CHECK (nominal >= 0)
);

CREATE INDEX idx_activation_stub_loan ON activation_stub_journals (loan_contract_id);

-- Seed PPKA % default (arah operasional; SA boleh ubah di Master Parameter)
UPDATE kolektibilitas SET ppka_pct = 1,    updated_at = NOW() WHERE kol = 1 AND ppka_pct IS NULL;
UPDATE kolektibilitas SET ppka_pct = 5,    updated_at = NOW() WHERE kol = 2 AND ppka_pct IS NULL;
UPDATE kolektibilitas SET ppka_pct = 15,   updated_at = NOW() WHERE kol = 3 AND ppka_pct IS NULL;
UPDATE kolektibilitas SET ppka_pct = 50,   updated_at = NOW() WHERE kol = 4 AND ppka_pct IS NULL;
UPDATE kolektibilitas SET ppka_pct = 100,  updated_at = NOW() WHERE kol = 5 AND ppka_pct IS NULL;

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_dropping_aktivasi', '3.3')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
