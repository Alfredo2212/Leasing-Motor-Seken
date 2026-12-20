-- From versi untuk request Update (From → To); Full init boleh NULL.

ALTER TABLE hq_package_requests
    ADD COLUMN from_version VARCHAR(64);

INSERT INTO hq_meta (meta_key, meta_value)
VALUES ('phase_17_3b', 'hq_package_from_version')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
