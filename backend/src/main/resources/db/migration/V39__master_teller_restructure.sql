-- Master Teller restructure:
-- - Rename TRANSFER → NON_TUNAI; Biaya* → Pendapatan/Biaya
-- - Hapus PEMINDAHBUKUAN mapping
-- - Titipan Nasabah global; Kas Kasanah per user
-- - Bersihkan sisi titipan di Setoran/Penarikan/Pendapatan-Biaya titipan

ALTER TABLE master_teller_coa_maps DROP CONSTRAINT IF EXISTS ck_master_teller_mapping_code;

ALTER TABLE master_teller_coa_maps
    ALTER COLUMN mapping_code TYPE VARCHAR(40);

-- Seed Titipan Nasabah global dari Kredit Setoran yang sudah ada (jika ada)
CREATE TABLE master_teller_globals (
    id                      SMALLINT PRIMARY KEY DEFAULT 1,
    titipan_nasabah_coa_id  BIGINT NULL REFERENCES chart_of_accounts (id),
    updated_at              TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_by              BIGINT NULL REFERENCES users (id),
    CONSTRAINT ck_master_teller_globals_singleton CHECK (id = 1)
);

INSERT INTO master_teller_globals (id, titipan_nasabah_coa_id, updated_at)
SELECT
    1,
    (
        SELECT m.coa_credit_id
        FROM master_teller_coa_maps m
        WHERE m.mapping_code IN ('SETORAN_TUNAI', 'SETORAN_TRANSFER')
          AND m.coa_credit_id IS NOT NULL
        ORDER BY m.updated_at DESC
        LIMIT 1
    ),
    NOW()
ON CONFLICT (id) DO NOTHING;

-- Rename kode mapping
UPDATE master_teller_coa_maps SET mapping_code = 'SETORAN_NON_TUNAI'
WHERE mapping_code = 'SETORAN_TRANSFER';

UPDATE master_teller_coa_maps SET mapping_code = 'PENARIKAN_NON_TUNAI'
WHERE mapping_code = 'PENARIKAN_TRANSFER';

UPDATE master_teller_coa_maps SET mapping_code = 'PENDAPATAN_TUNAI'
WHERE mapping_code = 'BIAYA_TUNAI_PENERIMAAN';

UPDATE master_teller_coa_maps SET mapping_code = 'PENDAPATAN_NON_TUNAI'
WHERE mapping_code = 'BIAYA_NON_TUNAI_PENERIMAAN';

UPDATE master_teller_coa_maps SET mapping_code = 'PENDAPATAN_DEBET_TITIPAN'
WHERE mapping_code = 'BIAYA_NON_TUNAI_DEBET_TITIPAN';

UPDATE master_teller_coa_maps SET mapping_code = 'BIAYA_TUNAI'
WHERE mapping_code = 'BIAYA_TUNAI_PENGELUARAN';

UPDATE master_teller_coa_maps SET mapping_code = 'BIAYA_NON_TUNAI'
WHERE mapping_code = 'BIAYA_NON_TUNAI_PENGELUARAN';

UPDATE master_teller_coa_maps SET mapping_code = 'BIAYA_KREDIT_TITIPAN'
WHERE mapping_code = 'BIAYA_NON_TUNAI_KREDIT_TITIPAN';

-- Hapus Pemindahbukuan
DELETE FROM master_teller_coa_maps WHERE mapping_code = 'PEMINDAHBUKUAN';

-- Setoran: sisi Kredit diganti Titipan Nasabah global
UPDATE master_teller_coa_maps
SET coa_credit_id = NULL, updated_at = NOW()
WHERE mapping_code IN ('SETORAN_TUNAI', 'SETORAN_NON_TUNAI');

-- Penarikan: sisi Debet diganti Titipan Nasabah global
UPDATE master_teller_coa_maps
SET coa_debit_id = NULL, updated_at = NOW()
WHERE mapping_code IN ('PENARIKAN_TUNAI', 'PENARIKAN_NON_TUNAI');

-- Pendapatan/Biaya dari titipan: kosongkan sisi titipan
UPDATE master_teller_coa_maps
SET coa_debit_id = NULL, updated_at = NOW()
WHERE mapping_code = 'PENDAPATAN_DEBET_TITIPAN';

UPDATE master_teller_coa_maps
SET coa_credit_id = NULL, updated_at = NOW()
WHERE mapping_code = 'BIAYA_KREDIT_TITIPAN';

-- Seed Kas Kasanah untuk setiap user yang sudah punya mapping teller
-- NULL harus di-cast: PostgreSQL menginfer NULL tanpa tipe sebagai text.
INSERT INTO master_teller_coa_maps (user_id, mapping_code, coa_debit_id, coa_credit_id, updated_at)
SELECT DISTINCT m.user_id, 'KAS_KASANAH', NULL::BIGINT, NULL::BIGINT, NOW()
FROM master_teller_coa_maps m
WHERE NOT EXISTS (
    SELECT 1
    FROM master_teller_coa_maps x
    WHERE x.user_id = m.user_id
      AND x.mapping_code = 'KAS_KASANAH'
);

ALTER TABLE master_teller_coa_maps
    ADD CONSTRAINT ck_master_teller_mapping_code CHECK (
        mapping_code IN (
            'SETORAN_TUNAI',
            'SETORAN_NON_TUNAI',
            'PENARIKAN_TUNAI',
            'PENARIKAN_NON_TUNAI',
            'KAS_KASANAH',
            'PENDAPATAN_TUNAI',
            'PENDAPATAN_NON_TUNAI',
            'PENDAPATAN_DEBET_TITIPAN',
            'BIAYA_TUNAI',
            'BIAYA_NON_TUNAI',
            'BIAYA_KREDIT_TITIPAN'
        )
    );

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_master_teller_restructure', 'V39')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
