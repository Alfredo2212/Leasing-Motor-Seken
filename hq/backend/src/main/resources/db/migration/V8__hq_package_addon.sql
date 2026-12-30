-- Paket add-on (ADDON) di luar rantai patch DELTA / FULL.
ALTER TABLE hq_package_requests
    ADD COLUMN addon_paket VARCHAR(32);

ALTER TABLE hq_package_requests DROP CONSTRAINT ck_hq_package_kind;
ALTER TABLE hq_package_requests
    ADD CONSTRAINT ck_hq_package_kind CHECK (kind IN ('DELTA', 'FULL', 'ADDON'));
ALTER TABLE hq_package_requests
    ADD CONSTRAINT ck_hq_package_addon CHECK (
        (kind = 'ADDON' AND addon_paket IS NOT NULL)
        OR (kind <> 'ADDON' AND addon_paket IS NULL)
    );
