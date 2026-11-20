-- PHASE 9.2 — Tabel Persediaan (Kendaraan / Lainnya) + foto.

CREATE TABLE transaksi_persediaan (
    id                      BIGSERIAL PRIMARY KEY,
    jenis                   VARCHAR(32)    NOT NULL,
    status                  VARCHAR(32)    NOT NULL DEFAULT 'AKTIF',
    user_transaksi_id       BIGINT         NOT NULL REFERENCES users (id),
    kode_cabang             VARCHAR(8)     NOT NULL DEFAULT '001',
    harga                   NUMERIC(18, 2) NOT NULL,
    coa_debet_id            BIGINT         NOT NULL REFERENCES chart_of_accounts (id),
    coa_kredit_id           BIGINT         NOT NULL REFERENCES chart_of_accounts (id),
    master_parent_coa_id    BIGINT         NOT NULL REFERENCES chart_of_accounts (id),
    journal_entry_id        BIGINT         NULL REFERENCES journal_entries (id),
    tanggal_set             DATE           NOT NULL,

    -- Kendaraan (katalog Agunan tanpa loan/taksasi)
    jenis_kendaraan         VARCHAR(64)    NULL,
    merk                    VARCHAR(64)    NULL,
    tipe                    VARCHAR(64)    NULL,
    tahun_pembuatan         INT            NULL,
    nomor_polisi            VARCHAR(32)    NULL,
    nomor_mesin             VARCHAR(64)    NULL,
    nomor_rangka            VARCHAR(64)    NULL,
    warna                   VARCHAR(64)    NULL,
    stnk_nomor              VARCHAR(64)    NULL,
    stnk_berlaku_mulai      DATE           NULL,
    stnk_berlaku_sampai     DATE           NULL,
    bpkb_atas_nama          VARCHAR(255)   NULL,
    bpkb_nomor              VARCHAR(64)    NULL,
    bpkb_tanggal_dikeluarkan DATE          NULL,
    bpkb_pemilik            VARCHAR(255)   NULL,
    keterangan              TEXT           NULL,

    -- Lainnya
    nama                    VARCHAR(255)   NULL,
    kuantitas               INT            NULL,

    created_at              TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ    NOT NULL DEFAULT NOW(),

    CONSTRAINT ck_persediaan_jenis CHECK (jenis IN ('KENDARAAN', 'LAINNYA')),
    CONSTRAINT ck_persediaan_status CHECK (status IN ('AKTIF', 'DIPINDAHKAN_AGUNAN')),
    CONSTRAINT ck_persediaan_harga_pos CHECK (harga > 0),
    CONSTRAINT ck_persediaan_coa_beda CHECK (coa_debet_id <> coa_kredit_id)
);

CREATE INDEX idx_persediaan_jenis_status ON transaksi_persediaan (jenis, status);
CREATE INDEX idx_persediaan_user ON transaksi_persediaan (user_transaksi_id);
CREATE INDEX idx_persediaan_tanggal ON transaksi_persediaan (tanggal_set);

CREATE TABLE transaksi_persediaan_foto (
    id                 BIGSERIAL PRIMARY KEY,
    persediaan_id      BIGINT       NOT NULL REFERENCES transaksi_persediaan (id) ON DELETE CASCADE,
    file_path          VARCHAR(512) NOT NULL,
    original_filename  VARCHAR(255) NULL,
    urutan             INT          NOT NULL DEFAULT 0,
    created_at         TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_persediaan_foto_parent ON transaksi_persediaan_foto (persediaan_id);

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_transaksi_persediaan', 'V124')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
