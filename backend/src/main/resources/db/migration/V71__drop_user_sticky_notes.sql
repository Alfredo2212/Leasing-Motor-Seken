-- Hapus catatan tempel Dashboard; sisakan hanya catatan tanggal (user_calendar_notes)

DROP TABLE IF EXISTS user_sticky_notes;

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_dashboard_notes', '2')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
