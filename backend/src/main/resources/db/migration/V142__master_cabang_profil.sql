-- Profil cabang di Master Operasional (selain nama): pengurus, no SK, telp kantor, alamat.
-- Kolom nullable supaya slot lama (001 Pusat dan cabang yang sudah ada) tidak pecah.

ALTER TABLE master_cabang
    ADD COLUMN pengurus        VARCHAR(128),
    ADD COLUMN no_sk_pengurus  VARCHAR(64),
    ADD COLUMN telp_kantor     VARCHAR(100),
    ADD COLUMN alamat          VARCHAR(300);

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_master_cabang_profil', 'V142')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
