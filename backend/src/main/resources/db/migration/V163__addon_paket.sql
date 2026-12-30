-- Paket add-on yang terpasang. Tidak ikut factory wipe dan tanpa FK ke tabel yang dihapus.
-- Manifest dan tanda tangannya disimpan utuh supaya isi paket bisa diperiksa ulang.
CREATE TABLE addon_paket (
    nama           VARCHAR(32)   PRIMARY KEY,
    versi          VARCHAR(32)   NOT NULL,
    min_xentrix    VARCHAR(32)   NOT NULL,
    manifest       BYTEA         NOT NULL,
    tanda_tangan   BYTEA         NOT NULL,
    dipasang_pada  TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    dipasang_oleh  VARCHAR(255)  NULL
);

-- Satu fitur hanya boleh disediakan oleh satu paket.
CREATE TABLE addon_fitur (
    fitur  VARCHAR(32)  PRIMARY KEY,
    paket  VARCHAR(32)  NOT NULL REFERENCES addon_paket (nama) ON DELETE CASCADE
);

CREATE INDEX idx_addon_fitur_paket ON addon_fitur (paket);

-- Isi paket per fitur, misalnya template Excel dan default mapping Surat PK.
CREATE TABLE addon_berkas (
    paket   VARCHAR(32)   NOT NULL REFERENCES addon_paket (nama) ON DELETE CASCADE,
    path    VARCHAR(128)  NOT NULL,
    fitur   VARCHAR(32)   NOT NULL,
    sha256  VARCHAR(64)   NOT NULL,
    isi     BYTEA         NOT NULL,
    PRIMARY KEY (paket, path)
);
