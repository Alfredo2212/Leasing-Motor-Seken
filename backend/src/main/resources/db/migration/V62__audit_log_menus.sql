-- Migrate stub LOG_AKTIVITAS → tiga menu Audit Log berbasis file.

-- 1) User yang punya LOG_AKTIVITAS mendapat ketiga kode baru
INSERT INTO user_menus (user_id, menu_code)
SELECT um.user_id, 'AUDIT_LOG_INTERFACE'
FROM user_menus um
WHERE um.menu_code = 'LOG_AKTIVITAS'
ON CONFLICT (user_id, menu_code) DO NOTHING;

INSERT INTO user_menus (user_id, menu_code)
SELECT um.user_id, 'AUDIT_LOG_DATABASE'
FROM user_menus um
WHERE um.menu_code = 'LOG_AKTIVITAS'
ON CONFLICT (user_id, menu_code) DO NOTHING;

INSERT INTO user_menus (user_id, menu_code)
SELECT um.user_id, 'AUDIT_LOG_BACKEND'
FROM user_menus um
WHERE um.menu_code = 'LOG_AKTIVITAS'
ON CONFLICT (user_id, menu_code) DO NOTHING;

DELETE FROM user_menus WHERE menu_code = 'LOG_AKTIVITAS';

-- 2) Seed SA admin (idempotent) — SA runtime juga auto-all via flag sa
INSERT INTO user_menus (user_id, menu_code)
SELECT u.id, m.menu_code
FROM users u
CROSS JOIN (
    VALUES
        ('AUDIT_LOG_INTERFACE'),
        ('AUDIT_LOG_DATABASE'),
        ('AUDIT_LOG_BACKEND')
) AS m(menu_code)
WHERE u.username = 'admin'
ON CONFLICT (user_id, menu_code) DO NOTHING;

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_audit_log_menus', '1')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
