-- Non Tunai global: 3 induk L2–L4 (Tabungan / Giro / Deposito) di master_transaksi_globals.
-- Hapus mapping per-user NON_TUNAI lama (tidak dimigrasi nilainya).

ALTER TABLE master_transaksi_globals
    ADD COLUMN IF NOT EXISTS non_tunai_tabungan_coa_id BIGINT NULL
        REFERENCES chart_of_accounts (id),
    ADD COLUMN IF NOT EXISTS non_tunai_giro_coa_id BIGINT NULL
        REFERENCES chart_of_accounts (id),
    ADD COLUMN IF NOT EXISTS non_tunai_deposito_coa_id BIGINT NULL
        REFERENCES chart_of_accounts (id);

ALTER TABLE master_transaksi_coa_maps DROP CONSTRAINT IF EXISTS ck_master_transaksi_mapping_code;

DELETE FROM master_transaksi_coa_maps
WHERE mapping_code = 'NON_TUNAI';

ALTER TABLE master_transaksi_coa_maps
    ADD CONSTRAINT ck_master_transaksi_mapping_code CHECK (
        mapping_code IN (
            'KAS_KASANAH',
            'KAS_TELLER'
        )
    );

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_master_transaksi_global_non_tunai_3_parents', 'V72')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
