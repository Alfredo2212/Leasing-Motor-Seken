-- Master Teller: tambah mapping Biaya Tunai / Biaya Non Tunai (satu sisi di master).

ALTER TABLE master_teller_coa_maps DROP CONSTRAINT IF EXISTS ck_master_teller_mapping_code;

ALTER TABLE master_teller_coa_maps
    ADD CONSTRAINT ck_master_teller_mapping_code CHECK (
        mapping_code IN (
            'SETORAN_TUNAI',
            'SETORAN_TRANSFER',
            'PENARIKAN_TUNAI',
            'PENARIKAN_TRANSFER',
            'PEMINDAHBUKUAN',
            'BIAYA_TUNAI_PENERIMAAN',
            'BIAYA_TUNAI_PENGELUARAN',
            'BIAYA_NON_TUNAI_PENERIMAAN',
            'BIAYA_NON_TUNAI_PENGELUARAN',
            'BIAYA_NON_TUNAI_DEBET_TITIPAN',
            'BIAYA_NON_TUNAI_KREDIT_TITIPAN'
        )
    );

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_master_teller_biaya', 'V38')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
