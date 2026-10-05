-- Rename label parent UI: "Menu Admin Kredit" / "Proses Pinjam" → "Admin Kredit".
-- menu_code dan route tidak berubah; seed MANUAL_DEBET_ANGSURAN sudah di V80.

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_admin_kredit_label_rename', '1')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
