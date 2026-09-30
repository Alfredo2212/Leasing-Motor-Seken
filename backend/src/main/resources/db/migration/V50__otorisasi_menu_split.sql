-- Split menu OTORISASI → Pending / Inbox / Outbox.
-- Setting hanya menampilkan Inbox & Outbox; Pending di-inject bila salah satunya ada.

INSERT INTO user_menus (user_id, menu_code)
SELECT user_id, 'OTORISASI_PENDING'
FROM user_menus
WHERE menu_code = 'OTORISASI'
ON CONFLICT (user_id, menu_code) DO NOTHING;

INSERT INTO user_menus (user_id, menu_code)
SELECT user_id, 'OTORISASI_INBOX'
FROM user_menus
WHERE menu_code = 'OTORISASI'
ON CONFLICT (user_id, menu_code) DO NOTHING;

INSERT INTO user_menus (user_id, menu_code)
SELECT user_id, 'OTORISASI_OUTBOX'
FROM user_menus
WHERE menu_code = 'OTORISASI'
ON CONFLICT (user_id, menu_code) DO NOTHING;

DELETE FROM user_menus WHERE menu_code = 'OTORISASI';

-- Pastikan SA admin punya ketiga menu (idempotent).
INSERT INTO user_menus (user_id, menu_code)
SELECT u.id, m.menu_code
FROM users u
CROSS JOIN (
    VALUES
        ('OTORISASI_PENDING'),
        ('OTORISASI_INBOX'),
        ('OTORISASI_OUTBOX')
) AS m(menu_code)
WHERE u.username = 'admin'
ON CONFLICT (user_id, menu_code) DO NOTHING;
