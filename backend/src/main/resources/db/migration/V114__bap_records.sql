-- PHASE 4.2 — salinan BAP yang ditarik Core←Edge. Idempoten pada bap_edge_id.

CREATE TABLE IF NOT EXISTS bap_records (
    id                          BIGSERIAL PRIMARY KEY,
    bap_edge_id                 BIGINT NOT NULL,
    core_user_id                BIGINT NOT NULL,
    nama_debitur                VARCHAR(160) NOT NULL,
    jenis_kendaraan             VARCHAR(64),
    merk                        VARCHAR(64),
    tipe                        VARCHAR(64),
    tahun_pembuatan             VARCHAR(16),
    nomor_polisi                VARCHAR(32),
    nomor_mesin                 VARCHAR(64),
    nomor_rangka                VARCHAR(64),
    warna                       VARCHAR(32),
    nomor_stnk                  VARCHAR(64),
    tanggal_berlaku_stnk_mulai  DATE,
    tanggal_berlaku_stnk_akhir  DATE,
    bpkb_atas_nama              VARCHAR(160),
    bpkb_nomor                  VARCHAR(64),
    bpkb_tanggal_dikeluarkan    DATE,
    pemilik                     VARCHAR(160),
    nilai_taksasi_harga_pasar   NUMERIC(18, 2),
    nilai_taksasi_internet      NUMERIC(18, 2),
    nilai_taksasi_showroom      NUMERIC(18, 2),
    nama_showroom               VARCHAR(160),
    nilai_taksasi_penjual       NUMERIC(18, 2),
    keterangan_lainnya          TEXT,
    submitted_at                TIMESTAMPTZ NOT NULL,
    imported_at                 TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_bap_records_edge_id UNIQUE (bap_edge_id)
);

CREATE INDEX IF NOT EXISTS idx_bap_records_submitted ON bap_records (submitted_at);

CREATE TABLE IF NOT EXISTS bap_record_files (
    id             BIGSERIAL PRIMARY KEY,
    bap_id         BIGINT NOT NULL REFERENCES bap_records (id),
    edge_file_id   BIGINT NOT NULL,
    original_name  VARCHAR(255) NOT NULL,
    sha256         CHAR(64) NOT NULL,
    size_bytes     BIGINT NOT NULL,
    relative_path  VARCHAR(512) NOT NULL,
    CONSTRAINT uq_bap_record_files_edge UNIQUE (bap_id, edge_file_id),
    CONSTRAINT chk_bap_record_files_size CHECK (size_bytes > 0 AND size_bytes <= 256000)
);

CREATE INDEX IF NOT EXISTS idx_bap_record_files_bap ON bap_record_files (bap_id);

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_bap_records', 'V114')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
