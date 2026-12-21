-- PHASE 1 Denominasi Kas Kasanah: pecahan global, stok qty per cabang,
-- baris pecahan transaksi, snapshot EOD. Daftar pecahan awal kosong (tanpa seed).

CREATE TABLE kas_kasanah_denominasi (
    id          BIGSERIAL      PRIMARY KEY,
    nilai       INTEGER        NOT NULL,
    created_at  TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_kas_kasanah_denominasi_nilai UNIQUE (nilai),
    CONSTRAINT ck_kas_kasanah_denominasi_nilai CHECK (nilai > 0)
);

CREATE TABLE kas_kasanah_denominasi_stok (
    id             BIGSERIAL      PRIMARY KEY,
    kode_cabang    VARCHAR(3)     NOT NULL REFERENCES master_cabang (kode_cabang),
    denominasi_id  BIGINT         NOT NULL REFERENCES kas_kasanah_denominasi (id),
    qty            INTEGER        NOT NULL DEFAULT 0,
    updated_at     TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_kas_kasanah_denominasi_stok UNIQUE (kode_cabang, denominasi_id),
    CONSTRAINT ck_kas_kasanah_denominasi_stok_qty CHECK (qty >= 0)
);

CREATE INDEX idx_kas_kasanah_denominasi_stok_cabang
    ON kas_kasanah_denominasi_stok (kode_cabang);

CREATE TABLE transaksi_kas_kasanah_denominasi (
    id            BIGSERIAL      PRIMARY KEY,
    transaksi_id  BIGINT         NOT NULL REFERENCES transaksi_kas_kasanah (id),
    pecahan       INTEGER        NOT NULL,
    qty           INTEGER        NOT NULL,
    CONSTRAINT uq_transaksi_kas_kasanah_denominasi UNIQUE (transaksi_id, pecahan),
    CONSTRAINT ck_transaksi_kas_kasanah_denominasi_pecahan CHECK (pecahan > 0),
    CONSTRAINT ck_transaksi_kas_kasanah_denominasi_qty CHECK (qty >= 0)
);

CREATE INDEX idx_transaksi_kas_kasanah_denominasi_trx
    ON transaksi_kas_kasanah_denominasi (transaksi_id);

CREATE TABLE kas_kasanah_denominasi_eod_snapshots (
    id             BIGSERIAL      PRIMARY KEY,
    business_date  DATE           NOT NULL,
    kode_cabang    VARCHAR(3)     NOT NULL REFERENCES master_cabang (kode_cabang),
    pecahan        INTEGER        NOT NULL,
    qty            INTEGER        NOT NULL,
    created_at     TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_kas_kasanah_denominasi_eod_snap UNIQUE (business_date, kode_cabang, pecahan),
    CONSTRAINT ck_kas_kasanah_denominasi_eod_pecahan CHECK (pecahan > 0),
    CONSTRAINT ck_kas_kasanah_denominasi_eod_qty CHECK (qty >= 0)
);

CREATE INDEX idx_kas_kasanah_denominasi_eod_date_cabang
    ON kas_kasanah_denominasi_eod_snapshots (business_date, kode_cabang);

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_kas_kasanah_denominasi', 'V147')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
