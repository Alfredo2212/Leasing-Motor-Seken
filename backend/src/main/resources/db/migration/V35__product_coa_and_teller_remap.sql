-- Produk: COA pokok/bunga/denda (Dr+Cr) + setting pelunasan per produk + subset biaya
-- Master Teller: hapus PELUNASAN_*; tambah PENARIKAN_* + PEMINDAHBUKUAN

ALTER TABLE products
    ADD COLUMN IF NOT EXISTS pokok_coa_debit_id BIGINT NULL REFERENCES chart_of_accounts (id),
    ADD COLUMN IF NOT EXISTS pokok_coa_credit_id BIGINT NULL REFERENCES chart_of_accounts (id),
    ADD COLUMN IF NOT EXISTS bunga_coa_debit_id BIGINT NULL REFERENCES chart_of_accounts (id),
    ADD COLUMN IF NOT EXISTS bunga_coa_credit_id BIGINT NULL REFERENCES chart_of_accounts (id),
    ADD COLUMN IF NOT EXISTS denda_coa_debit_id BIGINT NULL REFERENCES chart_of_accounts (id),
    ADD COLUMN IF NOT EXISTS denda_coa_credit_id BIGINT NULL REFERENCES chart_of_accounts (id),
    ADD COLUMN IF NOT EXISTS mode_bunga_pelunasan VARCHAR(64) NULL,
    ADD COLUMN IF NOT EXISTS penalty_pct_default NUMERIC(8, 4) NULL,
    ADD COLUMN IF NOT EXISTS penalty_coa_debit_id BIGINT NULL REFERENCES chart_of_accounts (id),
    ADD COLUMN IF NOT EXISTS penalty_coa_credit_id BIGINT NULL REFERENCES chart_of_accounts (id),
    ADD COLUMN IF NOT EXISTS suku_bunga_flat_default NUMERIC(8, 4) NULL;

ALTER TABLE products DROP CONSTRAINT IF EXISTS ck_products_mode_bunga_pelunasan;
ALTER TABLE products
    ADD CONSTRAINT ck_products_mode_bunga_pelunasan CHECK (
        mode_bunga_pelunasan IS NULL
        OR mode_bunga_pelunasan IN (
            'BUNGA_SAMPAI_JTO_LEWAT',
            'BUNGA_SAMPAI_AKHIR_KONTRAK',
            'BUNGA_PROPORSIONAL'
        )
    );

-- Seed mode/penalty dari singleton global (jika ada) ke produk yang belum diisi
UPDATE products p
SET
    mode_bunga_pelunasan = COALESCE(p.mode_bunga_pelunasan, s.mode_bunga),
    penalty_pct_default = COALESCE(p.penalty_pct_default, s.penalty_pct_default)
FROM pelunasan_dipercepat_settings s
WHERE s.id = 1
  AND (p.mode_bunga_pelunasan IS NULL OR p.penalty_pct_default IS NULL);

CREATE TABLE IF NOT EXISTS product_jenis_biaya (
    id               BIGSERIAL PRIMARY KEY,
    product_id       BIGINT         NOT NULL REFERENCES products (id) ON DELETE CASCADE,
    jenis_biaya_id   BIGINT         NOT NULL REFERENCES master_kredit_jenis_biaya (id),
    nominal_default  NUMERIC(18, 2) NOT NULL DEFAULT 0,
    created_at       TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_product_jenis_biaya UNIQUE (product_id, jenis_biaya_id),
    CONSTRAINT ck_product_jenis_biaya_nominal CHECK (nominal_default >= 0)
);

CREATE INDEX IF NOT EXISTS idx_product_jenis_biaya_product ON product_jenis_biaya (product_id);

-- Remap Master Teller codes
ALTER TABLE master_teller_coa_maps DROP CONSTRAINT IF EXISTS ck_master_teller_mapping_code;

DELETE FROM master_teller_coa_maps
WHERE mapping_code IN (
    'PELUNASAN_POKOK',
    'PELUNASAN_BUNGA',
    'PELUNASAN_PENALTY',
    'PELUNASAN_DENDA'
);

ALTER TABLE master_teller_coa_maps
    ADD CONSTRAINT ck_master_teller_mapping_code CHECK (
        mapping_code IN (
            'SETORAN_TUNAI',
            'SETORAN_TRANSFER',
            'PENARIKAN_TUNAI',
            'PENARIKAN_TRANSFER',
            'PEMINDAHBUKUAN'
        )
    );

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_product_coa_teller_remap', 'V35')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
