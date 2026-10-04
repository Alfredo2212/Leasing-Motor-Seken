-- Nominatif jadwal berjalan + pelunasan dipercepat (Phase 1 schema):
-- eod_run_id nullable (early payoff has no EOD run); sumber + keterangan.

ALTER TABLE auto_debet_allocations
    ALTER COLUMN eod_run_id DROP NOT NULL;

ALTER TABLE auto_debet_allocations
    ADD COLUMN IF NOT EXISTS sumber VARCHAR(32) NOT NULL DEFAULT 'AUTO_DEBET';

UPDATE auto_debet_allocations
SET sumber = 'AUTO_DEBET'
WHERE sumber IS NULL OR TRIM(sumber) = '';

ALTER TABLE auto_debet_allocations
    DROP CONSTRAINT IF EXISTS ck_auto_debet_alloc_sumber;

ALTER TABLE auto_debet_allocations
    ADD CONSTRAINT ck_auto_debet_alloc_sumber CHECK (
        sumber IN ('AUTO_DEBET', 'PELUNASAN_DIPERCEPAT')
    );

ALTER TABLE auto_debet_allocations
    ADD COLUMN IF NOT EXISTS keterangan VARCHAR(255) NULL;
