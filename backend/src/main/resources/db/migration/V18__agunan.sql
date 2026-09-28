-- Section 3.4.1 — Agunan (1 kredit : banyak agunan; foto tanpa GPS)

CREATE TABLE agunan (
    id                        BIGSERIAL PRIMARY KEY,
    loan_contract_id          BIGINT       NOT NULL REFERENCES loan_contracts (id),

    -- Informasi kendaraan
    jenis_kendaraan           VARCHAR(64)  NULL,
    merk                      VARCHAR(64)  NULL,
    tipe                      VARCHAR(64)  NULL,
    tahun_pembuatan           INT          NULL,
    nomor_polisi              VARCHAR(32)  NULL,
    nomor_mesin               VARCHAR(64)  NULL,
    nomor_rangka              VARCHAR(64)  NULL,
    warna                     VARCHAR(64)  NULL,

    -- STNK
    stnk_nomor                VARCHAR(64)  NULL,
    stnk_berlaku_mulai        DATE         NULL,
    stnk_berlaku_sampai       DATE         NULL,

    -- BPKB
    bpkb_atas_nama            VARCHAR(255) NULL,
    bpkb_nomor                VARCHAR(64)  NULL,
    bpkb_tanggal_dikeluarkan  DATE         NULL,
    bpkb_pemilik              VARCHAR(255) NULL,

    -- Nilai taksasi & keterangan
    nilai_taksasi             NUMERIC(18, 2) NULL,
    keterangan                TEXT         NULL,

    created_at                TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at                TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_agunan_loan_contract ON agunan (loan_contract_id);

CREATE TABLE agunan_foto (
    id                 BIGSERIAL PRIMARY KEY,
    agunan_id          BIGINT       NOT NULL REFERENCES agunan (id) ON DELETE CASCADE,
    file_path          VARCHAR(512) NOT NULL,
    original_filename  VARCHAR(255) NULL,
    urutan             INT          NOT NULL DEFAULT 0,
    created_at         TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_agunan_foto_agunan ON agunan_foto (agunan_id);
