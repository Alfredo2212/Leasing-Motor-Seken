-- Phase 1.3.1 — alokasi menu per user (menu-based access, bukan RBAC)
-- HAK OTORISASI + Limit User → V4 (Phase 1.3.2)

CREATE TABLE user_menus (
    id          BIGSERIAL PRIMARY KEY,
    user_id     BIGINT       NOT NULL,
    menu_code   VARCHAR(64)  NOT NULL,
    CONSTRAINT fk_user_menus_user
        FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT uq_user_menus_user_menu UNIQUE (user_id, menu_code)
);

CREATE INDEX idx_user_menus_user_id ON user_menus (user_id);
CREATE INDEX idx_user_menus_menu_code ON user_menus (menu_code);

-- Seed SA: assign SEMUA menu assignable ke admin (idempotent).
-- DASHBOARD tidak di sini — selalu tersedia setelah login.
INSERT INTO user_menus (user_id, menu_code)
SELECT u.id, m.menu_code
FROM users u
CROSS JOIN (
    VALUES
        ('SETTING_USER'),
        ('SETTING_MENU'),
        ('SETTING_LIMIT_USER'),
        ('SETTING_PENOMORAN'),
        ('MASTER_PUSAT'),
        ('MASTER_PRODUK'),
        ('MASTER_PARAMETER'),
        ('MASTER_BANK_KAS'),
        ('MASTER_COA'),
        ('MASTER_TRANSAKSI'),
        ('MASTER_KREDIT'),
        ('TRANSAKSI_SETORAN'),
        ('TRANSAKSI_REVERSAL'),
        ('TRANSAKSI_PELUNASAN_DIPERCEPAT'),
        ('NASABAH'),
        ('KREDIT'),
        ('DROPPING'),
        ('OTORISASI'),
        ('AGUNAN'),
        ('JADWAL'),
        ('PEMBUKUAN_COA'),
        ('PEMBUKUAN_JURNAL'),
        ('PEMBUKUAN_GL'),
        ('COLLECTION_JTO'),
        ('COLLECTION_KOLEK'),
        ('COLLECTION_PTP'),
        ('LAPORAN'),
        ('NOTIFIKASI'),
        ('BANTUAN'),
        ('LOG_AKTIVITAS')
) AS m(menu_code)
WHERE u.username = 'admin'
ON CONFLICT (user_id, menu_code) DO NOTHING;

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_access_menu', '1.3.1')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
