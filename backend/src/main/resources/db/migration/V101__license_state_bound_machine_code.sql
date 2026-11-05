-- Bind an offline unlock to the buyer PC request code. Null until that PC unlocks.

ALTER TABLE license_state
    ADD COLUMN IF NOT EXISTS bound_machine_code VARCHAR(25);

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_license_bound_machine_code', 'V101')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
