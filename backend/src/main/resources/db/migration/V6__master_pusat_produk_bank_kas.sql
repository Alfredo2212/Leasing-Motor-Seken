-- Phase 1.4.2 — Master Pusat + Produk + Bank & Kas (CRUD skeleton)
-- Satu pusat saja (seed); produk kosong; bank_kas tipe BANK|KAS

CREATE TABLE organization_units (
    id           BIGSERIAL PRIMARY KEY,
    kode         VARCHAR(32)  NOT NULL,
    nama         VARCHAR(128) NOT NULL,
    aktif        BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_organization_units_kode UNIQUE (kode)
);

CREATE INDEX idx_organization_units_aktif ON organization_units (aktif);

-- Seed TEPAT 1 pusat (idempotent)
INSERT INTO organization_units (kode, nama, aktif)
VALUES ('PUSAT', 'Pusat', TRUE)
ON CONFLICT (kode) DO NOTHING;

CREATE TABLE products (
    id           BIGSERIAL PRIMARY KEY,
    kode         VARCHAR(32)  NOT NULL,
    nama         VARCHAR(128) NOT NULL,
    aktif        BOOLEAN      NOT NULL DEFAULT TRUE,
    keterangan   VARCHAR(255) NULL,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_products_kode UNIQUE (kode)
);

CREATE INDEX idx_products_aktif ON products (aktif);

CREATE TABLE bank_kas (
    id           BIGSERIAL PRIMARY KEY,
    kode         VARCHAR(32)  NOT NULL,
    nama         VARCHAR(128) NOT NULL,
    tipe         VARCHAR(8)   NOT NULL,
    aktif        BOOLEAN      NOT NULL DEFAULT TRUE,
    keterangan   VARCHAR(255) NULL,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_bank_kas_kode UNIQUE (kode),
    CONSTRAINT ck_bank_kas_tipe CHECK (tipe IN ('BANK', 'KAS'))
);

CREATE INDEX idx_bank_kas_tipe ON bank_kas (tipe);
CREATE INDEX idx_bank_kas_aktif ON bank_kas (aktif);

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_master_basic', '1.4.2')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
