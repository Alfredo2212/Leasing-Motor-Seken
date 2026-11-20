-- PHASE 9.1 — Persediaan: menu seed, OTOR_PERSEDIAAN, Master induk COA.

ALTER TABLE master_pembukuan_globals
    ADD COLUMN IF NOT EXISTS persediaan_kendaraan_coa_id BIGINT NULL
        REFERENCES chart_of_accounts (id),
    ADD COLUMN IF NOT EXISTS persediaan_lainnya_coa_id BIGINT NULL
        REFERENCES chart_of_accounts (id);

ALTER TABLE user_hak_otorisasi DROP CONSTRAINT IF EXISTS ck_user_hak_jenis;
ALTER TABLE user_hak_otorisasi
    ADD CONSTRAINT ck_user_hak_jenis CHECK (
        jenis_otorisasi IN (
            'DROPPING_KREDIT',
            'OTOR_TRANSAKSI',
            'OTOR_REVERSAL',
            'OTOR_PELUNASAN_DIPERCEPAT',
            'PENGKINIAN_DATA',
            'OTOR_PERSEDIAAN'
        )
    );

ALTER TABLE otorisasi_requests DROP CONSTRAINT IF EXISTS ck_otor_req_jenis;
ALTER TABLE otorisasi_requests
    ADD CONSTRAINT ck_otor_req_jenis CHECK (
        jenis IN (
            'DROPPING_KREDIT',
            'OTOR_TRANSAKSI',
            'OTOR_REVERSAL',
            'OTOR_PELUNASAN_DIPERCEPAT',
            'PENGKINIAN_DATA',
            'OTOR_PERSEDIAAN'
        )
    );

-- Seed menu: admin + user yang sudah punya Inventaris (pola V85).
INSERT INTO user_menus (user_id, menu_code)
SELECT u.id, m.menu_code
FROM users u
CROSS JOIN (
    VALUES
        ('PEMBUKUAN_PERSEDIAAN'),
        ('LAPORAN_PERSEDIAAN')
) AS m(menu_code)
WHERE u.username = 'admin'
ON CONFLICT (user_id, menu_code) DO NOTHING;

INSERT INTO user_menus (user_id, menu_code)
SELECT DISTINCT um.user_id, 'PEMBUKUAN_PERSEDIAAN'
FROM user_menus um
WHERE um.menu_code = 'PEMBUKUAN_INVENTARIS'
ON CONFLICT (user_id, menu_code) DO NOTHING;

INSERT INTO user_menus (user_id, menu_code)
SELECT DISTINCT um.user_id, 'LAPORAN_PERSEDIAAN'
FROM user_menus um
WHERE um.menu_code IN ('LAPORAN_INVENTARIS', 'PEMBUKUAN_INVENTARIS')
ON CONFLICT (user_id, menu_code) DO NOTHING;

-- Seed hak OTOR_PERSEDIAAN ke admin (pola hak lain di V4).
INSERT INTO user_hak_otorisasi (user_id, jenis_otorisasi)
SELECT u.id, 'OTOR_PERSEDIAAN'
FROM users u
WHERE u.username = 'admin'
ON CONFLICT (user_id, jenis_otorisasi) DO NOTHING;

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_persediaan_menu_hak_master', 'V123')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
