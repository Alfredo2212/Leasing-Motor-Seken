-- PHASE 2.1 — entitlement Lisensi EDGE (tanpa trial; ikat MID sama dengan CORE).

ALTER TABLE license_state
    ADD COLUMN IF NOT EXISTS edge_unlocked_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS edge_redeemed_nonce VARCHAR(256);

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_license_state_edge', 'V107')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
