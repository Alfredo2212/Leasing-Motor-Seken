-- Phase 3.1.1 — Kredit draft (loan_contracts)
-- FK debtor_id → debitur(id); No. Referensi Internal unik (tidak di-recycle)

CREATE TABLE loan_ref_seq (
    id          SMALLINT PRIMARY KEY DEFAULT 1,
    next_value  BIGINT NOT NULL DEFAULT 1,
    CONSTRAINT ck_loan_ref_seq_singleton CHECK (id = 1)
);

INSERT INTO loan_ref_seq (id, next_value) VALUES (1, 1);

CREATE TABLE loan_contracts (
    id                      BIGSERIAL PRIMARY KEY,
    no_referensi_internal   VARCHAR(32)    NOT NULL,
    debtor_id               BIGINT         NOT NULL REFERENCES debitur (id),
    product_id              BIGINT         NULL REFERENCES products (id),
    status                  VARCHAR(40)    NOT NULL DEFAULT 'DRAFT_INPUT',
    metode_bunga            VARCHAR(16)    NOT NULL DEFAULT 'FLAT',
    tujuan_penggunaan       VARCHAR(255)   NULL,
    harga_kendaraan         NUMERIC(18, 2) NULL,
    uang_muka               NUMERIC(18, 2) NULL,
    plafon                  NUMERIC(18, 2) NULL,
    tenor_bulan             INT            NULL,
    suku_bunga_flat         NUMERIC(8, 4)  NULL,
    tanggal_pengajuan       DATE           NULL,
    target_pencairan        DATE           NULL,
    tanggal_mulai           DATE           NULL,
    keterangan              VARCHAR(500)   NULL,
    nomor_kontrak           VARCHAR(32)    NULL,
    nomor_rekening_kredit   VARCHAR(32)    NULL,
    created_at              TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_loan_contracts_no_ref UNIQUE (no_referensi_internal),
    CONSTRAINT uq_loan_contracts_nomor_kontrak UNIQUE (nomor_kontrak),
    CONSTRAINT uq_loan_contracts_norek UNIQUE (nomor_rekening_kredit),
    CONSTRAINT ck_loan_contracts_status CHECK (status IN (
        'DRAFT_INPUT',
        'MENUNGGU_OTORISASI_DROPPING',
        'ACTIVE',
        'DITOLAK',
        'PAID_OFF'
    )),
    CONSTRAINT ck_loan_contracts_metode_bunga CHECK (metode_bunga = 'FLAT'),
    CONSTRAINT ck_loan_contracts_tenor CHECK (tenor_bulan IS NULL OR tenor_bulan > 0)
);

CREATE INDEX idx_loan_contracts_debtor ON loan_contracts (debtor_id);
CREATE INDEX idx_loan_contracts_status ON loan_contracts (status);
CREATE INDEX idx_loan_contracts_product ON loan_contracts (product_id);
CREATE INDEX idx_loan_contracts_created ON loan_contracts (created_at DESC);

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_loan_contracts', '3.1.1')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
