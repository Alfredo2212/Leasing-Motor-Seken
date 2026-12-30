-- Pengaturan mapping Surat PK (Master Kredit / Surat PK), berlaku untuk seluruh perusahaan.
-- Baris yang tidak ada di surat_pk_mapping memakai default paket. Default paket disimpan terpisah
-- dan kedua tabel ini ikut factory wipe, jadi setelah wipe mapping kembali ke default paket.

-- Satu baris saja, menyimpan versi dan pengubah terakhir.
CREATE TABLE surat_pk_mapping_versi (
    id                  SMALLINT     PRIMARY KEY DEFAULT 1,
    versi               BIGINT       NOT NULL DEFAULT 1,
    updated_by_user_id  BIGINT       NULL REFERENCES users (id),
    updated_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_surat_pk_mapping_versi_tunggal CHECK (id = 1),
    CONSTRAINT ck_surat_pk_mapping_versi CHECK (versi >= 1)
);

CREATE TABLE surat_pk_mapping (
    kode       VARCHAR(64)   PRIMARY KEY,
    sumber     VARCHAR(64)   NOT NULL,
    konstanta  VARCHAR(200)  NULL
);
