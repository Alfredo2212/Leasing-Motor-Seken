-- Satu COA bank Non Tunai bersama untuk Setoran / Penarikan / Pendapatan / Biaya.
-- Disimpan di mapping_code NON_TUNAI (coa_debit_id = induk L4).

ALTER TABLE master_transaksi_coa_maps DROP CONSTRAINT IF EXISTS ck_master_transaksi_mapping_code;

-- Seed NON_TUNAI dari mapping lama (prioritas: Setoran Debet → Penarikan Kredit → Pendapatan Debet → Biaya Kredit)
INSERT INTO master_transaksi_coa_maps (user_id, mapping_code, coa_debit_id, coa_credit_id, updated_at, updated_by)
SELECT
    u.user_id,
    'NON_TUNAI',
    COALESCE(
        (SELECT s.coa_debit_id
         FROM master_transaksi_coa_maps s
         WHERE s.user_id = u.user_id AND s.mapping_code = 'SETORAN_NON_TUNAI'
         LIMIT 1),
        (SELECT p.coa_credit_id
         FROM master_transaksi_coa_maps p
         WHERE p.user_id = u.user_id AND p.mapping_code = 'PENARIKAN_NON_TUNAI'
         LIMIT 1),
        (SELECT d.coa_debit_id
         FROM master_transaksi_coa_maps d
         WHERE d.user_id = u.user_id AND d.mapping_code = 'PENDAPATAN_NON_TUNAI'
         LIMIT 1),
        (SELECT b.coa_credit_id
         FROM master_transaksi_coa_maps b
         WHERE b.user_id = u.user_id AND b.mapping_code = 'BIAYA_NON_TUNAI'
         LIMIT 1)
    ),
    NULL,
    NOW(),
    COALESCE(
        (SELECT s.updated_by
         FROM master_transaksi_coa_maps s
         WHERE s.user_id = u.user_id AND s.mapping_code = 'SETORAN_NON_TUNAI'
         LIMIT 1),
        (SELECT p.updated_by
         FROM master_transaksi_coa_maps p
         WHERE p.user_id = u.user_id AND p.mapping_code = 'PENARIKAN_NON_TUNAI'
         LIMIT 1)
    )
FROM (SELECT DISTINCT user_id FROM master_transaksi_coa_maps) u
WHERE NOT EXISTS (
    SELECT 1
    FROM master_transaksi_coa_maps x
    WHERE x.user_id = u.user_id
      AND x.mapping_code = 'NON_TUNAI'
);

DELETE FROM master_transaksi_coa_maps
WHERE mapping_code IN (
    'SETORAN_NON_TUNAI',
    'PENARIKAN_NON_TUNAI',
    'PENDAPATAN_NON_TUNAI',
    'BIAYA_NON_TUNAI'
);

ALTER TABLE master_transaksi_coa_maps
    ADD CONSTRAINT ck_master_transaksi_mapping_code CHECK (
        mapping_code IN (
            'NON_TUNAI',
            'KAS_KASANAH',
            'KAS_TELLER'
        )
    );

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_master_transaksi_shared_non_tunai', 'V56')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
