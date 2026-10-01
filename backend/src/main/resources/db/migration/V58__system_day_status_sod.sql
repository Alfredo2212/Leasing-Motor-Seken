-- Start of Day / End of Day — status hari operasional sistem (global).
-- OPEN  = transaksi & jurnal boleh
-- CLOSED = setelah EOD sukses; wajib SOD sebelum transaksi

ALTER TABLE system_business_date
    ADD COLUMN IF NOT EXISTS day_status VARCHAR(16) NOT NULL DEFAULT 'OPEN';

ALTER TABLE system_business_date
    DROP CONSTRAINT IF EXISTS ck_system_business_date_day_status;

ALTER TABLE system_business_date
    ADD CONSTRAINT ck_system_business_date_day_status
        CHECK (day_status IN ('OPEN', 'CLOSED'));

UPDATE system_business_date
SET day_status = 'OPEN'
WHERE day_status IS NULL OR day_status = '';

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_sod_eod', '4B.SOD.1')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
