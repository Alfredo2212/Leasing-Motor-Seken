-- Izinkan metode NON_TUNAI (ganti label TRANSFER); histori TRANSFER tetap valid.
ALTER TABLE teller_deposits DROP CONSTRAINT IF EXISTS ck_teller_deposits_metode;
ALTER TABLE teller_deposits
    ADD CONSTRAINT ck_teller_deposits_metode CHECK (
        metode IN ('TUNAI', 'TRANSFER', 'NON_TUNAI')
    );

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_teller_setoran_metode_non_tunai', 'V42')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
