-- PHASE 4.1 — staging BAP Edge. Tidak ada status DRAFT.
-- File fisik di luar path publik; baris ini menyimpan sha256 + ukuran.

CREATE TABLE IF NOT EXISTS edge_bap (
    id                          BIGSERIAL PRIMARY KEY,
    core_user_id                BIGINT NOT NULL REFERENCES edge_users (core_user_id),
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
    sync_status                 VARCHAR(32) NOT NULL DEFAULT 'SUBMITTED',
    auto_retry_count            INTEGER NOT NULL DEFAULT 0,
    CONSTRAINT chk_edge_bap_sync CHECK (sync_status IN ('SUBMITTED', 'IMPORTED', 'IMPORT_FAILED')),
    CONSTRAINT chk_edge_bap_retry CHECK (auto_retry_count >= 0)
);

CREATE INDEX IF NOT EXISTS idx_edge_bap_user_submitted
    ON edge_bap (core_user_id, submitted_at DESC);

CREATE INDEX IF NOT EXISTS idx_edge_bap_sync_submitted
    ON edge_bap (sync_status, submitted_at);

CREATE TABLE IF NOT EXISTS edge_bap_files (
    id             BIGSERIAL PRIMARY KEY,
    bap_id         BIGINT NOT NULL REFERENCES edge_bap (id) ON DELETE CASCADE,
    original_name  VARCHAR(255) NOT NULL,
    sha256         CHAR(64) NOT NULL,
    size_bytes     BIGINT NOT NULL,
    relative_path  VARCHAR(512) NOT NULL,
    CONSTRAINT chk_edge_bap_files_size CHECK (size_bytes > 0 AND size_bytes <= 256000)
);

CREATE INDEX IF NOT EXISTS idx_edge_bap_files_bap ON edge_bap_files (bap_id);

INSERT INTO edge_meta (meta_key, meta_value)
VALUES ('schema_edge_bap', 'V6')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
