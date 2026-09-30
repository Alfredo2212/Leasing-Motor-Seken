-- Kas Teller per user; hapus mapping Tunai & varian titipan pendapatan/biaya dari master.
-- Setoran/Penarikan/Pendapatan/Biaya Tunai memakai Kas Teller + Titipan global.

ALTER TABLE master_teller_coa_maps DROP CONSTRAINT IF EXISTS ck_master_teller_mapping_code;

-- Seed Kas Teller: prefer Debet Setoran Tunai lama, fallback Kredit Penarikan Tunai
INSERT INTO master_teller_coa_maps (user_id, mapping_code, coa_debit_id, coa_credit_id, updated_at)
SELECT
    u.user_id,
    'KAS_TELLER',
    COALESCE(
        (SELECT s.coa_debit_id
         FROM master_teller_coa_maps s
         WHERE s.user_id = u.user_id AND s.mapping_code = 'SETORAN_TUNAI'
         LIMIT 1),
        (SELECT p.coa_credit_id
         FROM master_teller_coa_maps p
         WHERE p.user_id = u.user_id AND p.mapping_code = 'PENARIKAN_TUNAI'
         LIMIT 1),
        (SELECT t.coa_debit_id
         FROM master_teller_coa_maps t
         WHERE t.user_id = u.user_id AND t.mapping_code = 'PENDAPATAN_TUNAI'
         LIMIT 1),
        (SELECT b.coa_credit_id
         FROM master_teller_coa_maps b
         WHERE b.user_id = u.user_id AND b.mapping_code = 'BIAYA_TUNAI'
         LIMIT 1)
    ),
    NULL,
    NOW()
FROM (SELECT DISTINCT user_id FROM master_teller_coa_maps) u
WHERE NOT EXISTS (
    SELECT 1
    FROM master_teller_coa_maps x
    WHERE x.user_id = u.user_id
      AND x.mapping_code = 'KAS_TELLER'
);

DELETE FROM master_teller_coa_maps
WHERE mapping_code IN (
    'SETORAN_TUNAI',
    'PENARIKAN_TUNAI',
    'PENDAPATAN_TUNAI',
    'PENDAPATAN_DEBET_TITIPAN',
    'BIAYA_TUNAI',
    'BIAYA_KREDIT_TITIPAN'
);

ALTER TABLE master_teller_coa_maps
    ADD CONSTRAINT ck_master_teller_mapping_code CHECK (
        mapping_code IN (
            'SETORAN_NON_TUNAI',
            'PENARIKAN_NON_TUNAI',
            'KAS_KASANAH',
            'KAS_TELLER',
            'PENDAPATAN_NON_TUNAI',
            'BIAYA_NON_TUNAI'
        )
    );

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_master_teller_kas_teller', 'V41')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
