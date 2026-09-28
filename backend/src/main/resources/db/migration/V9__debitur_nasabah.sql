-- Phase 2.1.1 — Debitur (Nasabah Perorangan) + master wilayah (seed menyusul)

-- Hierarki wilayah: 1=PROVINSI, 2=KABKOTA, 3=KECAMATAN, 4=KELURAHAN
CREATE TABLE wilayah (
    id          BIGSERIAL PRIMARY KEY,
    kode        VARCHAR(16)  NOT NULL,
    nama        VARCHAR(128) NOT NULL,
    level       SMALLINT     NOT NULL,
    parent_id   BIGINT       NULL REFERENCES wilayah (id),
    kode_pos    VARCHAR(10)  NULL,
    aktif       BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_wilayah_kode UNIQUE (kode),
    CONSTRAINT ck_wilayah_level CHECK (level BETWEEN 1 AND 4),
    CONSTRAINT ck_wilayah_root_parent CHECK (
        (level = 1 AND parent_id IS NULL) OR (level > 1 AND parent_id IS NOT NULL)
    )
);

CREATE INDEX idx_wilayah_parent ON wilayah (parent_id);
CREATE INDEX idx_wilayah_level ON wilayah (level);

-- Sequence CIF (5 digit: 00001, 00002, …)
CREATE TABLE debitur_cif_seq (
    id          SMALLINT PRIMARY KEY DEFAULT 1,
    next_value  BIGINT NOT NULL DEFAULT 1,
    CONSTRAINT ck_debitur_cif_seq_singleton CHECK (id = 1)
);

INSERT INTO debitur_cif_seq (id, next_value) VALUES (1, 1);

CREATE TABLE debitur (
    id                        BIGSERIAL PRIMARY KEY,
    cif                       VARCHAR(5)   NOT NULL,
    jenis_nasabah             VARCHAR(16)  NOT NULL DEFAULT 'PERORANGAN',
    nik                       VARCHAR(16)  NOT NULL,
    nomor_kk                  VARCHAR(16)  NULL,
    nama_lengkap              VARCHAR(255) NOT NULL,
    nama_panggilan            VARCHAR(128) NULL,
    tempat_lahir              VARCHAR(128) NULL,
    tanggal_lahir             DATE         NULL,
    jenis_kelamin             VARCHAR(16)  NULL,
    status_perkawinan         VARCHAR(32)  NULL,
    kewarganegaraan           VARCHAR(8)   NULL,
    nama_gadis_ibu_kandung    VARCHAR(255) NULL,
    agama                     VARCHAR(32)  NULL,
    pendidikan_terakhir       VARCHAR(64)  NULL,
    npwp_pribadi              VARCHAR(20)  NULL,
    email                     VARCHAR(255) NULL,
    nomor_handphone           VARCHAR(32)  NULL,

    -- Alamat KTP
    ktp_provinsi_id           BIGINT       NULL REFERENCES wilayah (id),
    ktp_kabkota_id            BIGINT       NULL REFERENCES wilayah (id),
    ktp_kecamatan_id          BIGINT       NULL REFERENCES wilayah (id),
    ktp_kelurahan_id          BIGINT       NULL REFERENCES wilayah (id),
    ktp_kode_pos              VARCHAR(10)  NULL,
    ktp_rt                    VARCHAR(4)   NULL,
    ktp_rw                    VARCHAR(4)   NULL,
    ktp_alamat_lengkap        TEXT         NULL,

    domisili_berbeda_ktp      BOOLEAN      NOT NULL DEFAULT FALSE,

    -- Alamat Domisili
    dom_provinsi_id           BIGINT       NULL REFERENCES wilayah (id),
    dom_kabkota_id            BIGINT       NULL REFERENCES wilayah (id),
    dom_kecamatan_id          BIGINT       NULL REFERENCES wilayah (id),
    dom_kelurahan_id          BIGINT       NULL REFERENCES wilayah (id),
    dom_kode_pos              VARCHAR(10)  NULL,
    dom_rt                    VARCHAR(4)   NULL,
    dom_rw                    VARCHAR(4)   NULL,
    dom_alamat_lengkap        TEXT         NULL,

    status_kepemilikan_rumah  VARCHAR(64)  NULL,
    lama_tinggal_tahun        INT          NULL,
    lama_tinggal_bulan        INT          NULL,

    telepon_rumah             VARCHAR(32)  NULL,

    -- Pekerjaan & kapasitas
    status_pekerjaan          VARCHAR(64)  NULL,
    nama_perusahaan           VARCHAR(255) NULL,
    bidang_usaha              VARCHAR(128) NULL,
    jabatan                   VARCHAR(64)  NULL,
    tanggal_masuk_kerja       DATE         NULL,
    status_kepegawaian        VARCHAR(32)  NULL,
    telepon_kantor            VARCHAR(32)  NULL,
    npwp_perusahaan           VARCHAR(20)  NULL,
    alamat_kantor             TEXT         NULL,

    penghasilan_pokok         NUMERIC(18, 2) NULL,
    tunjangan_tetap           NUMERIC(18, 2) NULL,
    tunjangan_tidak_tetap     NUMERIC(18, 2) NULL,
    penghasilan_lainnya       NUMERIC(18, 2) NULL,
    biaya_rumah_tangga        NUMERIC(18, 2) NULL,
    cicilan_kredit_lain       NUMERIC(18, 2) NULL,
    biaya_pendidikan          NUMERIC(18, 2) NULL,
    biaya_lainnya             NUMERIC(18, 2) NULL,

    foto_nasabah_path         VARCHAR(512) NULL,
    foto_ktp_path             VARCHAR(512) NULL,
    foto_npwp_path            VARCHAR(512) NULL,

    aktif                     BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at                TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at                TIMESTAMPTZ  NOT NULL DEFAULT NOW(),

    CONSTRAINT uq_debitur_cif UNIQUE (cif),
    CONSTRAINT uq_debitur_nik UNIQUE (nik),
    CONSTRAINT ck_debitur_jenis CHECK (jenis_nasabah = 'PERORANGAN')
);

CREATE INDEX idx_debitur_nama ON debitur (nama_lengkap);
CREATE INDEX idx_debitur_aktif ON debitur (aktif);
CREATE INDEX idx_debitur_created ON debitur (created_at DESC);

CREATE TABLE debitur_kontak_darurat (
    id           BIGSERIAL PRIMARY KEY,
    debitur_id   BIGINT       NOT NULL REFERENCES debitur (id) ON DELETE CASCADE,
    nama         VARCHAR(255) NOT NULL,
    hubungan     VARCHAR(64)  NULL,
    nomor_hp     VARCHAR(32)  NULL,
    urutan       SMALLINT     NOT NULL DEFAULT 1
);

CREATE INDEX idx_debitur_kontak_debitur ON debitur_kontak_darurat (debitur_id);

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_debitur', '2.1.1')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
