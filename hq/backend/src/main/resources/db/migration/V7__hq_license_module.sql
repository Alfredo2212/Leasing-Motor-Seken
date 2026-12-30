-- Lisensi MODULE untuk paket add-on: nama paket dan daftar fitur (dipisah koma).
ALTER TABLE hq_license_issues
    ADD COLUMN addon_paket VARCHAR(32),
    ADD COLUMN addon_fitur VARCHAR(700);

ALTER TABLE hq_license_issues DROP CONSTRAINT ck_hq_license_kind;
ALTER TABLE hq_license_issues
    ADD CONSTRAINT ck_hq_license_kind CHECK (kind IN ('CORE', 'EDGE', 'BRANCH', 'MODULE'));
ALTER TABLE hq_license_issues
    ADD CONSTRAINT ck_hq_license_addon CHECK (
        (kind = 'MODULE' AND addon_paket IS NOT NULL AND addon_fitur IS NOT NULL)
        OR (kind <> 'MODULE' AND addon_paket IS NULL AND addon_fitur IS NULL)
    );

CREATE INDEX idx_hq_license_addon ON hq_license_issues (company_id, addon_paket)
    WHERE kind = 'MODULE';
