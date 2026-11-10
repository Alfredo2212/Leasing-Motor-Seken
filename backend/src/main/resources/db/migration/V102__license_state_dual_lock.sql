-- Dual-lock trial: count successful Tutup Hari (EOD close-day). Calendar lock uses first_login_at.

ALTER TABLE license_state
    ADD COLUMN IF NOT EXISTS successful_eod_count INTEGER NOT NULL DEFAULT 0;

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_license_dual_lock', 'V102')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
